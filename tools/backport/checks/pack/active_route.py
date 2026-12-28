#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Drive a disposable production pack after workshop setup.

The probe gates 'shot' on completed animation, expected pose, chunk queues,
stable geometry and exposure. A pending command never counts as success.
Use a fresh run ID, or an idle command channel after manual fixture checks.
"""
import argparse
import json
import os
from pathlib import Path
import re
import time

ROOT = Path(".gradle/backport-local/launch.nosync")
WORKSHOP = "640 132 -518 180 0"
BELT = "24 101 -71 180 18"


PANELS = {
    "map": ("key gui.xaero_open_map", "mapshot", "worldmap", "back"),
    "railways": ("railconfig", "configshot", "catnip", "leaveui"),
    "ponder": ("ponder create:mechanical_bearing", "configshot", "catnip", "leaveui"),
}

EDITOR = (
    ("editor", None),
    ("axiom select", "PROBE editor select enabled=true selected=3 "),
    ("axiom paint", "PROBE editor paint enabled=true"),
    ("axiom schem", "PROBE editor schem enabled=true"),
    ("axiom preview", "placing=true clipboardEmpty=false"),
    ("present", "PROBE composite "),
    ("axiom cancel", "placing=false"),
    ("axiom clear", "PROBE editor clear enabled=true selected=0 "),
    ("axiom box", "PROBE editor box enabled=true"),
    ("editor", None),
)


def route(cycle, interfaces=False, extended=False, updated=False):
    if cycle == 0:
        yield "dimension the_nether 0 39 0 0 10"
        yield "dimension overworld " + WORKSHOP
    yield "local tp @p " + BELT
    yield "beltcheck"
    if interfaces:
        yield "map" if cycle % 2 == 0 else "railways"
    yield "local tp @p 20 100 -77 -146 12"
    if extended:
        yield "bearing"
        if cycle % 2 == 0:
            yield "local gamemode creative @p"
            if updated:
                yield "checklist"
            yield "editor"
            yield "local gamemode spectator @p"
        else:
            yield "ponder"
    yield "local tp @p 24 210 -89 90 13"
    yield "dh performance"
    yield "dh balanced"
    yield "local tp @p 430 146 -531 110 24"
    if extended:
        yield "local tp @p 640 147 -501 180 28"
    yield "local tp @p " + WORKSHOP
    yield "speed"
    yield "local time set 18000"
    yield "local tp @p 650 132 -529 90 3"
    yield "local time set 2000"
    yield "local tp @p " + WORKSHOP
    yield "scale native"
    if cycle % 2 == 0:
        yield "reload"
    yield "scale auto"
    if extended and cycle == 1:
        yield "fullscreen on"
        yield "fullscreen off"
    yield "dimension the_nether 0 39 0 0 10"
    yield "dimension the_end 15 98 15 135 28"
    yield "dimension overworld " + WORKSHOP
    yield "speed"
    yield "local tp @p " + BELT
    yield "beltcheck"
    if cycle % 2:
        yield "resize"
        yield "reload"
    yield "rejoin"
    yield "local tp @p " + BELT
    yield "beltcheck"


def require_guard(log):
    """Never dispatch after the guard starts saving, even before the game logs Stopping!"""
    pulse = log.with_suffix(".pulse")
    if not pulse.exists() or time.time() - pulse.stat().st_mtime >= 15:
        raise RuntimeError("Missing or expired memory guard heartbeat")
    with log.with_suffix(".memory.jsonl").open("rb") as journal:
        journal.seek(max(0, journal.seek(0, os.SEEK_END) - 65536))
        # Ignore an in-progress append. Each completed sample ends in a newline.
        lines = journal.read().split(b"\n")
        if len(lines) < 2:
            raise RuntimeError("Missing memory guard sample")
        row = json.loads(lines[-2])
    if "stop" in row or "exit" in row or "unresponsive" in row or row.get("reason"):
        raise RuntimeError("Memory guard warned or stopped, check the isolated run")


def run(n, minutes, interfaces, extended=False):
    log = ROOT / (n + ".log")
    require_guard(log)
    cmd = log.with_suffix(".cmd")
    text = log.read_text(errors="replace")
    if (not re.search(r"/noodlebox-test\.nosync/production/pack(?:-dec27)? JAR ", text.splitlines()[0])
            or "PROBE lifecycle wall=" not in text or "PROBE 7 belt segments" not in text
            or "Stopping!" in text or time.time() - log.stat().st_mtime > 30):
        raise ValueError("Expected live isolated pack with the powered test fixture")
    if interfaces:
        print("Interfaces enabled", flush=True)
    if extended:
        print("Extended route", flush=True)
    updated = extended and "/production/pack-dec27 JAR " in text.splitlines()[0]
    if updated:
        print("December pack", flush=True)
    start = time.monotonic()
    with log.open(errors="replace") as stream:
        stream.seek(0, os.SEEK_END)

        def request(line, evidence=None, control=False):
            require_guard(log)
            if cmd.exists() or log.with_suffix(".control").exists():
                raise RuntimeError("Probe channel busy")
            tmp = log.with_suffix(".pending")
            with tmp.open("x") as out:
                out.write(line)
            os.link(tmp, log.with_suffix(".control") if control else cmd)
            tmp.unlink()
            deadline = time.monotonic() + 180
            buf = ""
            while time.monotonic() < deadline:
                require_guard(log)
                buf += stream.read()
                if re.search(r"Stopping!|failed assertion|Metal command (?:buffer )?failed|OpenGL dispatch on a Metal window|Game crashed!|"
                             r"OutOfMemoryError|Crash report saved|FATAL ERROR in native|"
                             r"thermal=[23]\b|java.lang.AssertionError|PROBE editor issue|PROBE blocked ", buf):
                    raise RuntimeError("Inspect game log for failure or thermal pressure")
                ack = ("PROBE control " if control else "PROBE command ") + line + "\n"
                if ack in buf and (evidence is None or evidence in buf.split(ack, 1)[1]):
                    return
                time.sleep(.25)
            raise TimeoutError(line)

        cycle = 0
        while time.monotonic() - start < minutes * 60:
            for step in route(cycle, interfaces, extended, updated):
                if log.with_suffix(".end-route").exists():
                    print("Stopped by operator", flush=True)
                    return
                if step in PANELS:
                    open_ui, capture, tag, close_ui = PANELS[step]
                    request(open_ui, control=True)
                    request(capture, "PROBE screenshot " + n + "-", control=True)
                    request(close_ui, control=True)
                elif step == "checklist":
                    request("key key.noodlechecklist.open", " ClipboardScreen", control=True)
                    request("present", "PROBE composite " + n + "-", control=True)
                    request("back", control=True)
                elif step == "editor":
                    for action, expected in EDITOR:
                        request(action, expected, control=True)
                elif step == "bearing":
                    for _ in range(3):
                        request("local data get block 29 101 -82 Angle",
                                "29, 101, -82 has the following block data: ")
                elif step == "speed":
                    for y in (131, 134, 137):
                        for x in (632, 638, 644, 650):
                            request(f"local data get block {x} {y} -526 Speed",
                                    f"{x}, {y}, -526 has the following block data: -16.0f")
                elif step == "beltcheck":
                    request(step, "PROBE 7 belt segments, shared controller, speed 0.033333335")
                else:
                    request(step)
                    request("shot", "PROBE screenshot " + n + "-")
                print(cycle, round(time.monotonic() - start, 1), step, flush=True)
            cycle += 1
        print("Complete", cycle, "cycles", flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("run", type=int)
    parser.add_argument("--minutes", type=int, choices=range(1, 121), default=5, metavar="1..120")
    parser.add_argument("--interfaces", action="store_true", help="Requires control acknowledgements in pack105")
    parser.add_argument("--extended", action="store_true", help="Requires fullscreen commands in pack115")
    args = parser.parse_args()
    run(str(args.run), args.minutes, args.interfaces, args.extended)
