#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Summarize LifecycleProbe windows, including transitions and blocking loads.

Use the probe log and optionally its sibling <run>-activity.csv with wall_ns,
pid, rss_KiB and cpu_pct. No elapsed time here certifies active gameplay.
"""
import argparse
import csv
from pathlib import Path
import re
from statistics import median


def report(log, live):
    samples = []
    ready = []
    text = log.read_text(errors="replace")
    if any(s in text for s in ("Metal command failed", "failed assertion", "Game crashed!",
                               "Crash report saved", "FATAL ERROR in native", "OutOfMemoryError")):
        raise ValueError("Inspect failure in " + log.name)
    if not live and "Stopping!" not in text:
        raise ValueError("No shutdown logged")
    for line in text.splitlines():
        if "PROBE lifecycle wall=" in line:
            fields = dict(re.findall(r"(\w+)=([\d.]+)", line))
            samples.append({k: float(v) for k, v in fields.items()})
        elif "PROBE READY #" in line:
            ready.append(line)
    if len(samples) < 2:
        raise ValueError("Too few samples")
    times = [s["wall"] for s in samples]
    gaps = [b - a for a, b in zip(times, times[1:])]
    if min(gaps) <= 0:
        raise ValueError("Check wall clock or duplicate probe")
    print(log.name, "live" if live else "shutdown logged", len(samples), "windows",
          round((times[-1] - times[0]) / 1000, 1), "s between endpoints",
          "longest gap", max(gaps) / 1000, "s")
    print(len(ready), "ready events,", sum("transition=true" in s for s in ready),
          "with animation,", text.count("PROBE 7 belt segments"), "belt checks")
    print("metric min median max last")
    def summarize(name, values):
        print(name, *(round(v, 2) for v in (min(values), median(values), max(values), values[-1])))
    for name in ("heapMiB", "committedMiB", "directMiB", "gpuMiB", "thermal",
                 "gcMs", "p50Ms", "p99Ms", "maxMs"):
        summarize(name, [s[name] for s in samples])
    if all("collections" in s for s in samples):
        total = int(samples[-1]["collections"] - samples[0]["collections"])
        duration = int(samples[-1]["gcMs"] - samples[0]["gcMs"])
        print(total, "collections over sampled interval,", duration, "ms total,",
              round(total * 60000 / (times[-1] - times[0]), 2), "per minute")
    activity = log.with_name(log.stem + "-activity.csv")
    if activity.exists():
        with activity.open() as f:
            rows = [r for r in csv.DictReader(f) if r["wall_ns"] and
                    times[0] <= int(r["wall_ns"]) / 1e6 <= times[-1]]
        if len({r["pid"] for r in rows}) != 1:
            raise ValueError("Missing or mixed JVM samples")
        print(len(rows), "overlapping OS samples")
        summarize("rssMiB", [int(r["rss_KiB"]) / 1024 for r in rows])
        summarize("CPU%", [float(r["cpu_pct"]) for r in rows])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("--live", action="store_true")
    args = parser.parse_args()
    report(args.log, args.live)
