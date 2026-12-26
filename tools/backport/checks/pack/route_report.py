#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Check the active single-player route journal against game evidence.
Run lifecycle_report separately for whole-session and OS metrics.
"""
import argparse
import csv
from pathlib import Path
import re
from struct import unpack
from active_route import route, PANELS


def retirement(log, endpoints):
    """Compare the same powered belt view after every world reopen."""
    with log.with_name(log.stem + "-activity.csv").open() as stream:
        os_samples = [(int(r["wall_ns"]) // 1_000_000, r["pid"], int(r["rss_KiB"]))
                      for r in csv.DictReader(stream) if r.get("wall_ns")]
    if len({pid for _, pid, _ in os_samples}) != 1:
        raise ValueError("Expected one sampled JVM")
    seen = {}
    submitted = completed = peak_pending = peak_deferred = 0
    with log.open(errors="replace") as stream:
        for line in stream:
            if "PROBE retirement image=" not in line:
                continue
            image = line.split("image=", 1)[1].split()[0]
            s = {k: int(v) for k, v in re.findall(r"(\w+)=(\d+)\b", line)}
            if (image in seen or s["completed"] < completed or s["submitted"] < submitted
                    or s["submitted"] - s["completed"] != s["pending"]):
                raise ValueError("Invalid retirement sequence at " + image)
            submitted, completed = s["submitted"], s["completed"]
            peak_pending = max(peak_pending, s["pending"])
            peak_deferred = max(peak_deferred, s["deferred"])
            seen[image] = s
    if not seen:
        raise ValueError("Missing retirement instrumentation")
    print(len(seen), "snapshots, peak pending", peak_pending, "peak deferred", peak_deferred)
    print("cycle image size pending deferred gpu_MiB direct_MiB heap_MiB rss_MiB sample_offset_ms")
    for i, image in enumerate(endpoints):
        s = seen[image]
        with (log.parent / image).open("rb") as stream:
            header = stream.read(24)
        if header[:8] != b"\x89PNG\r\n\x1a\n" or header[12:16] != b"IHDR":
            raise ValueError("Bad PNG header at " + image)
        dims = "%dx%d" % unpack(">II", header[16:])
        wall, _, rss = min(os_samples, key=lambda row: abs(row[0] - s["wall"]))
        offset = wall - s["wall"]
        print(i, image, dims, s["pending"], s["deferred"],
              *(round(s[k] / 2**20, 3) for k in ("gpu", "direct", "heap")),
              round(rss / 1024, 1) if abs(offset) <= 1500 else "missing", offset)


def report(log, journal, live):
    data = log.read_text(errors="replace")
    start = "PROBE command " + next(route(0)) + "\n"
    if start not in data:
        raise ValueError("Missing corrected start position")
    data = data[data.index(start):]
    lines = journal.read_text().splitlines()
    interfaces = bool(lines and lines[0] == "Interfaces enabled")
    if interfaces:
        lines.pop(0)
    steps = iter(route(0, interfaces))
    index = elapsed = previous = count = offset = 0
    complete = False
    endpoints = []
    print("cycle elapsed_s last_shot direct_MiB gpu_MiB peak_gpu_MiB peak_thermal min_heap_MiB")
    for line in lines:
        if line == "Stopped by operator" and live:
            break
        if line.startswith("Complete "):
            if count or line != f"Complete {index} cycles":
                raise ValueError("Incorrect cycle count")
            complete = True
            break
        number, seconds, action = line.split(" ", 2)
        elapsed = float(seconds)
        if int(number) != index or action != next(steps) or not previous <= elapsed <= previous + 190:
            raise ValueError("Out of sequence or prolonged inactivity at " + line)
        previous = elapsed
        count += 1
        if action in PANELS:
            open_ui, capture, tag, close_ui = PANELS[action]
            begin = data.index("PROBE control " + open_ui + "\n", offset)
            begin = data.index("PROBE control " + capture + "\n", begin)
            offset = data.index("PROBE control " + close_ui + "\n", begin)
            frame = re.search(r"PROBE screenshot (\d+-\d+-" + tag + r"\.png)", data[begin:offset])
            if not frame or not (log.parent / frame[1]).is_file():
                raise ValueError("Missing panel at " + line)
        elif action == "speed":
            for y in (131, 134, 137):
                for x in (632, 638, 644, 650):
                    speed = f"{x}, {y}, -526 has the following block data: -16.0f"
                    offset = data.index(speed, offset) + len(speed)
        elif action == "beltcheck":
            belt = "PROBE 7 belt segments, shared controller, speed 0.033333335"
            offset = data.index(belt, offset) + len(belt)
        else:
            offset = data.index("PROBE command " + action + "\n", offset)
            end = data.index("PROBE command shot\n", offset)
            # Some commands reset the gate before logging the action. Require the
            # final ready record before the helper allows the screenshot.
            segment = data[offset:end]
            if "PROBE READY #" not in segment:
                raise ValueError("Missing readiness at " + line)
            pic = re.search(r"PROBE screenshot (\d+-\d+-inspect.png)", data[end:end+8192])
            if not pic or not (log.parent / pic[1]).is_file():
                raise ValueError("Missing frame at " + line)
            offset = end + pic.end()
        if count == len(list(route(index, interfaces))):
            endpoints.append(pic[1])
            windows = [dict(re.findall(r"(\w+)=([\d.]+)", row))
                       for row in re.findall("PROBE lifecycle wall=.*", data[:offset])]
            if not windows:
                raise ValueError("Missing telemetry")
            print(index, elapsed, pic[1], windows[-1]["directMiB"], windows[-1]["gpuMiB"],
                  max(int(w["gpuMiB"]) for w in windows), max(int(w["thermal"]) for w in windows),
                  min(int(w["heapMiB"]) for w in windows))
            data = data[offset:]
            offset = count = 0
            index += 1
            steps = iter(route(index, interfaces))
    if not live and (not complete or elapsed < 7200):
        raise ValueError("Incomplete two-hour route")
    print(index, "complete cycles,", elapsed, "seconds logged,", count, "steps in partial cycle")
    return endpoints


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("journal", type=Path)
    parser.add_argument("--live", action="store_true")
    parser.add_argument("--retirement", action="store_true", help="Include pack105 Metal and OS samples")
    args = parser.parse_args()
    endpoints = report(args.log, args.journal, args.live)
    if args.retirement:
        retirement(args.log, endpoints)
