#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Check the active single-player route journal against game evidence.
Run lifecycle_report separately for whole-session and OS metrics.
"""
import argparse
from pathlib import Path
import re
from active_route import route


def report(log, journal, live):
    data = log.read_text(errors="replace")
    start = "PROBE command " + next(route(0)) + "\n"
    if start not in data:
        raise ValueError("Missing corrected start position")
    data = data[data.index(start):]
    steps = iter(route(0))
    index = elapsed = previous = count = offset = 0
    complete = False
    print("cycle elapsed_s last_shot direct_MiB gpu_MiB peak_gpu_MiB peak_thermal min_heap_MiB")
    for line in journal.read_text().splitlines():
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
        if action == "speed":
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
        if count == len(list(route(index))):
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
            steps = iter(route(index))
    if not live and (not complete or elapsed < 7200):
        raise ValueError("Incomplete two-hour route")
    print(index, "complete cycles,", elapsed, "seconds logged,", count, "steps in partial cycle")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("journal", type=Path)
    parser.add_argument("--live", action="store_true")
    args = parser.parse_args()
    report(args.log, args.journal, args.live)
