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
from active_route import route, PANELS, EDITOR


def owners(log, endpoints):
    """Pair renderer counters with the last dispatcher drain at each repeat view.

    Server counts use weak references. Only post-collection diagnostics establish
    reachability. The arena is a reservation, not a measurement of resident pages.
    """
    samples = {image: {} for image in endpoints}
    arena = native = None
    with log.open(errors="replace") as stream:
        for line in stream:
            if "mcopt-own reset:" in line:
                drain = re.search(r"arena [\d.]+ -> [\d.]+ of (\d+) MB .*own Metal buffers \d+, ([\d.]+) MB", line)
                if not drain:
                    raise ValueError("Missing arena capacity in reset record")
                arena, native = drain.groups()
            match = re.search(r"PROBE (live|resources|retirement) (?:image=)?(\S+\.png) ", line)
            if not match or match[2] not in samples:
                continue
            row = samples[match[2]]
            if match[1] in row:
                raise ValueError("Duplicate owner record at " + match[2])
            row[match[1]] = True
            row.update(dict(re.findall(r"(\w+)=(\d+)\b", line.split(" delta")[0])))
            row["arena"] = arena
            row["native"] = native
    names = "arena native filesystems streams cached servers tex fbo programs pipelines arrays buffers bytes".split()
    print("image gpu_MiB arena_MiB_at_reset own_MiB_at_reset filesystems streams idle_inflaters",
          "weak_servers textures framebuffers programs pipelines arrays buffers bytes")
    for image, row in samples.items():
        if not all(row.get(k) is not None for k in [*names, "gpu"]):
            raise ValueError("Incomplete resource counters at " + image)
        print(image, round(int(row["gpu"]) / 2**20, 3), *(row[k] for k in names))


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
    extended = bool(lines and lines[0] == "Extended route")
    if extended:
        lines.pop(0)
    updated = bool(lines and lines[0] == "December pack")
    if updated:
        lines.pop(0)
    steps = iter(route(0, interfaces, extended, updated))
    index = elapsed = previous = count = offset = 0
    complete = False
    endpoints = []
    print("cycle elapsed_s last_shot direct_MiB gpu_MiB peak_gpu_MiB peak_thermal min_heap_MiB")
    for line in lines:
        if line.startswith("Traceback ("):
            if not live:
                raise ValueError("Driver failed after " + str(elapsed) + " seconds")
            print("Driver failed, reporting only the preceding evidence")
            break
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
        elif action == "checklist":
            begin = data.index("PROBE control key key.noodlechecklist.open\n", offset)
            screen = data.index(" ClipboardScreen", begin)
            begin = data.index("PROBE control present\n", screen)
            offset = data.index("PROBE control back\n", begin)
            frame = re.search(r"PROBE composite (\d+-\d+-present\.png)", data[begin:offset])
            if not frame or not (log.parent / frame[1]).is_file():
                raise ValueError("Missing clipboard at " + line)
        elif action == "editor":
            for control, expected in EDITOR:
                marker = "PROBE control " + control + "\n"
                begin = data.index(marker, offset) + len(marker)
                end = data.find("PROBE control ", begin)
                if end == -1:
                    end = len(data)
                if expected:
                    data.index(expected, begin, end)
                if control == "present":
                    frame = re.search(r"PROBE composite (\d+-\d+-present\.png)", data[begin:end])
                    if not frame or not (log.parent / frame[1]).is_file():
                        raise ValueError("Missing editor composite at " + line)
                offset = begin
        elif action == "bearing":
            angles = set()
            for _ in range(3):
                begin = data.index("PROBE command local data get block 29 101 -82 Angle\n", offset)
                angle = re.search(r"29, 101, -82 has the following block data: (-?[\d.]+)f", data[begin:begin+8192])
                if not angle:
                    raise ValueError("Missing contraption reading at " + line)
                angles.add(float(angle[1]))
                offset = begin + angle.end()
            if len(angles) < 2:
                raise ValueError("Bearing did not rotate at " + line)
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
            if action.startswith("fullscreen ") and "PROBE confirmed " + action + "\n" not in segment:
                raise ValueError("No window state confirmation at " + line)
            if "PROBE READY #" not in segment:
                raise ValueError("Missing readiness at " + line)
            pic = re.search(r"PROBE screenshot (\d+-\d+-inspect.png)", data[end:end+8192])
            if not pic or not (log.parent / pic[1]).is_file():
                raise ValueError("Missing frame at " + line)
            offset = end + pic.end()
        if count == len(list(route(index, interfaces, extended, updated))):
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
            steps = iter(route(index, interfaces, extended, updated))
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
    parser.add_argument("--owners", action="store_true", help="Include combined ZIP, renderer and arena counters")
    args = parser.parse_args()
    endpoints = report(args.log, args.journal, args.live)
    if args.retirement:
        retirement(args.log, endpoints)
    if args.owners:
        owners(args.log, endpoints)
