#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Cross-check completed combined-pack timings with raw frame intervals and device samples."""
import argparse
from bisect import bisect_right
import csv
import json
from math import ceil
from pathlib import Path
import re
from statistics import mean


def require(ok, reason):
    if not ok:
        raise ValueError(reason)


def memory_window(journal, start, end):
    """Match the same client and wall clock. Missing historical data stays unknown."""
    if not journal.exists():
        return "No system pressure record for this historical window"
    begin, finish = int(start["wall"]), int(end["wall"])
    rows = []
    final = {}
    with journal.open() as stream:
        for line in stream:
            entry = json.loads(line)
            if "exit" in entry:
                final = entry
            if "elapsed" not in entry or str(entry["pid"]) != start["pid"]:
                continue
            if begin <= entry["wall"] * 1000 <= finish:
                rows.append(entry)
    require(str(final.get("pid")) == start["pid"] and final.get("exit") == 0 and not final.get("reason")
            and final["probe"].get("stopping"), "Incomplete or interrupted memory guard session")
    stamps = [begin] + [x["wall"] * 1000 for x in rows] + [finish]
    require(rows and all(0 <= b - a <= 6000 for a, b in zip(stamps, stamps[1:])), "Missing memory samples")
    require(all(x["pressure"] == 1 and x["state"] == "ok" for x in rows), "Memory warning during timing")
    peak = max(x["footprint"] for x in rows)
    occupied = max(x["capacity"] - x["free"] for x in rows)
    return (f'Normal pressure, peak footprint {peak} MiB, physical pages in use including cache '
            f'{occupied}/{rows[0]["capacity"]} MiB peak, compressor {max(x["compressed"] for x in rows)} MiB peak, '
            f'swap {rows[0]["swap"]}/{rows[-1]["swap"]} MiB start/end')


def energy_window(log, start, end):
    """Device energy rates in nJ/s, including only intervals wholly inside the frame window."""
    path = log.with_name(log.stem + "-Energy Model.jsonl")
    if not path.exists():
        return
    begin, finish = int(start["wall"]) * 1000000, int(end["wall"]) * 1000000
    prev = None
    seconds = joules = 0.0
    with path.open() as stream:
        for line in stream:
            stamp, rates = json.loads(line)
            if prev is not None and begin <= prev < stamp <= finish:
                dt = (stamp - prev) / 1e9
                rate = rates.get("GPU Energy;nJ", 0)
                if rate > 0 and dt <= 2:
                    seconds += dt
                    joules += dt * rate / 1e9
            prev = stamp
    if seconds >= .9 * (finish - begin) / 1e9:
        print(f"Device GPU energy model {joules/seconds:.2f} W over {seconds:.1f} s")
    else:
        print("Insufficient GPU energy coverage")


def pacing(ordered):
    """Use the probe's upper median and reciprocal mean of the slowest ceil(N/1000) intervals."""
    n = len(ordered)
    require(n and ordered[0] > 0, "Empty or nonpositive frame intervals")
    over = [n - bisect_right(ordered, t) for t in (5560000, 6940000, 8330000, 16670000)]
    return 1e9 / mean(ordered[-ceil(n / 1000):]), ordered[999*n//1000] / 1e6, over


def report(log, *, separate_streaming=False, show_pacing=False, separate_warmups=False):
    data = log.read_text(errors="replace")
    require("Probe timing, validation off" in data and "Metal API Validation Enabled" not in data,
            "Expected a timing launch with Metal API validation off")
    require("Metal command failed" not in data, "Metal command failure")
    require("Unexpected Renderer error" not in data, "DH renderer failure")
    starts, ends, timings, cpus = [], [], [], []
    phase = "idle"
    route = False
    for line in data.splitlines():
        if phase == "resettle" and "PROBE READY " in line:
            phase = "idle"
        elif line.endswith("PROBE command route"):
            require(phase == "idle" and not route, "Unexpected route request")
            route = True
        elif "PROBE command bench " in line:
            require(phase == "idle", "Overlapping timing requests")
            phase = "warmup"
        elif "PROBE INVALID" in line:
            # A pose change can cancel a stationary countdown before the
            # first clock read. Require a fresh gate before another request.
            if (separate_warmups and phase == "warmup" and not route
                    and line.endswith("PROBE INVALID timing quiet")):
                print(log.name, "stationary warmup cancelled before sampling, awaiting readiness")
                phase = "resettle"
                continue
            # Keep strict session checks by default. In a mixed streaming run
            # the probe aborts the whole sample without writing any intervals.
            if separate_streaming and phase == "active" and line.endswith("PROBE INVALID timing DH upload burst"):
                interrupted = starts.pop()
                print(log.name, "excluded interrupted DH streaming window at", interrupted["wall"])
                phase = "idle"
                continue
            require(phase == "warmup" and "PROBE INVALID timing DH upload burst" in line,
                    "Invalid timing session")
            print(log.name, "excluded warmup interrupted by DH uploads")
            phase = "idle"
        elif "PROBE sample " in line:
            fields = dict(re.findall(r"(\w+)=(\[[^\]]+\]|\S+)", line))
            if "PROBE sample start " in line:
                require(phase == "warmup", "Unexpected sample start")
                starts.append(fields)
                phase = "active"
            else:
                require(phase == "active" and "PROBE sample end " in line, "Unexpected sample end")
                ends.append(fields)
                phase = "route" if route else "idle"
        elif "PROBE route ticks=" in line:
            require(phase == "route", "Unexpected movement summary")
            ends[-1]["route"] = line.split("PROBE route ", 1)[1]
            phase = "idle"
            route = False
        elif "PROBE TIMING " in line:
            timings.append(dict(re.findall(r"(\w+)=([.\d]+)", line)))
        elif "PROBE process CPU " in line:
            cpus.append(float(line.split("CPU ")[1].split("%")[0]))
    require(phase == "idle" and not route, "Incomplete timing request")
    files = sorted(log.parent.glob(log.stem + "-*-frames.ns"),
                   key=lambda p: int(p.name.split("-")[-2]))
    require(len(files) == len(starts) == len(ends) == len(timings) == len(cpus) > 0, "Incomplete windows")
    with log.with_name(log.stem + "-activity.csv").open(newline="") as f:
        activity = list(csv.DictReader(f))
    for path, start, end, logged, cpu in zip(files, starts, ends, timings, cpus):
        gl = start.get("renderer") == "GL"
        for key in ("pid", "framebuffer", "renderer" if gl else "worldSize"):
            require(start[key] == end[key], "Window changed " + key)
        dt = json.loads(path.read_text())
        n = len(dt)
        require(n == int(logged["frames"]) and n > 0 and min(dt) > 0, "Wrong frame interval file")
        # The probe timestamps samples inside the reporting call, just after its
        # frame clock read. Allow one millisecond of reporting skew.
        elapsed = int(end["ns"]) - int(start["ns"])
        require(abs(sum(dt) - elapsed) <= 1_000_000, "Frame clock mismatch")
        ordered = sorted(dt)
        values = dict(fps=1e9 / mean(dt), median=1e9 / ordered[n // 2],
                      slowest1pct=1e9 / mean(ordered[-ceil(n / 100):]))
        for key, value in values.items():
            require(abs(float(logged[key]) - value) <= .0051, "Summary mismatch for " + key)
        tails = [ordered[i] / 1e6 for i in (n // 2, 95*n//100, 99*n//100, n - 1)]
        rows = [r for r in activity if r["pid"] == start["pid"]
                and int(start["wall"]) <= int(r["wall_ns"]) / 1e6 <= int(end["wall"])]
        require(len(rows) >= .9 * sum(dt) / 1e9, "Insufficient device samples")
        rss = [int(r["rss_KiB"]) / 1024 for r in rows]
        gpu = mean(float(r["Device Utilization %"]) for r in rows)
        quarters = [round(1e9 / mean(dt[i*n//4:(i+1)*n//4])) for i in range(4)]
        print(memory_window(log.with_suffix(".memory.jsonl"), start, end))
        if "route" in end:
            print("Movement including streaming", end["route"], "DH uploads", int(end["dhUploads"]) - int(start["dhUploads"]))
        print(path.name, start["framebuffer"], "GL" if gl else start["worldSize"], n, "frames",
              *(f"{k}={v:.2f}" for k, v in values.items()))
        print("p50/p95/p99/max ms", *(f"{t:.3f}" for t in tails))
        print(f'CPU {cpu:.1f}% GPU {gpu:.1f}% RSS {mean(rss):.0f}/{max(rss):.0f} MiB',
              "GL" if gl else f'Metal {start["gpuMiB"]}/{end["gpuMiB"]} MiB thermal peak {end["thermalPeak"]}',
              "quarters", quarters, "over 1/60 s", sum(t > 1e9 / 60 for t in dt))
        energy_window(log, start, end)
        if show_pacing:
            low, tail, over = pacing(ordered)
            print(f"0.1% low {low:.2f} FPS ({ceil(n/1000)} frames), p99.9 {tail:.3f} ms, "
                  "over 5.56/6.94/8.33/16.67 ms", *(f"{k/n:.2%}" for k in over))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pacing", action="store_true", help="Include 0.1%% low and frame budget misses")
    parser.add_argument("--separate-warmups", action="store_true",
                        help="Separate cancelled stationary quiet countdowns followed by a fresh READY gate")
    parser.add_argument("--separate-streaming", action="store_true",
                        help="Report aborted DH upload windows separately from complete stationary windows")
    parser.add_argument("logs", type=Path, nargs="+")
    args = parser.parse_args()
    for log in args.logs:
        report(log, separate_streaming=args.separate_streaming, show_pacing=args.pacing,
               separate_warmups=args.separate_warmups)
