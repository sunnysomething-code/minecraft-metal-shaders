#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Join a diagnostic movement trace to presents and frame waits by submission ID.
The route interval runs from the first movement tick to just before the last.
Metal may return zero for a scheduled drawable. Never infer a refresh from it.
"""
import argparse
import csv
from pathlib import Path
from statistics import mean

from frame_report import require


def rows(path):
    with path.open() as f:
        yield from csv.DictReader(f)


def presentation_stats(stamps):
    positive = [t for t in stamps if t > 0]
    if len(positive) < 2:
        return None
    dt = sorted((b - a) / 1e6 for a, b in zip(positive, positive[1:]))
    require(dt[0] > 0, "Presented timestamps out of order")
    return (1000 / mean(dt), *(dt[p * len(dt) // 100] for p in (50, 95, 99)), dt[-1])


def delays(events, start, end):
    """Matched endpoints only. A missing presentation must never shift later pairs."""
    values = sorted((row[end] - row[start]) / 1e6 for row in events
                    if row.get(start, 0) > 0 and row.get(end, 0) > 0)
    if not values:
        return None
    require(values[0] >= 0, f"Reversed timestamps for {start} to {end}")
    return len(values), *(values[p * (len(values) - 1) // 100] for p in (50, 95, 99))


def report(path, cadence, frames):
    steps = [int(r["submit"]) for r in rows(path)]
    require(len(steps) > 1 and steps[0] < steps[-1] and steps == sorted(steps), "Invalid route")
    window = range(steps[0], steps[-1])
    # Snapshot/download operations can submit extra command buffers between swaps.
    events = [{k: int(v) for k, v in r.items()} for r in rows(cadence)
              if int(r["i"]) in window and int(r["queued"])]
    waits = [(int(r["submit"]), int(r["drainUs"])) for r in rows(frames) if int(r["submit"]) in window]
    require(waits and [r["i"] for r in events] == [i for i, _ in waits], "Incomplete present/wait join")
    stamps = [r["display"] for r in events]
    timing = presentation_stats(stamps)
    print(f"{len(steps)} ticks, {len(waits)} presents, {stamps.count(0)} missing drawable timestamps")
    print(f"GPU drains in {sum(t > 0 for _, t in waits)} frames, {sum(t for _, t in waits)/1000:.3f} ms total")
    if timing:
        print("Positive timestamps only, rate %.2f Hz, p50/p95/p99/max %.3f/%.3f/%.3f/%.3f ms" % timing)
    else:
        print("Insufficient positive drawable timestamps")
    for key, name in (("submit", "CPU submit"), ("end", "GPU completion")):
        if all(key in r for r in events):
            cadence_stats = presentation_stats([r[key] for r in events])
            if cadence_stats:
                print(name + " positive rate %.2f Hz, p50/p95/p99/max %.3f/%.3f/%.3f/%.3f ms" % cadence_stats)
    for start, end in (("submit", "start"), ("submit", "end"), ("end", "display"),
                       ("submit", "display"), ("poll", "display")):
        lag = delays(events, start, end)
        if lag:
            print(f"{start} to {end}, " + "%d pairs, p50/p95/p99 %.3f/%.3f/%.3f ms" % lag)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("path", "cadence", "frames"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    report(args.path, args.cadence, args.frames)
