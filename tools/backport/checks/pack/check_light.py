#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Validate the disposable rotating-log lamp or adjacent-block A/B/A test from the probe log."""
import argparse
from pathlib import Path
import re


def check(path, profile):
    marker = "Better class_638 29, 102, -82 " if profile == "pack" else "Catnip class_638 28, 102, -80 "
    values, seen, total, missed, count = [], set(), 0, 0, 0
    for line in path.read_text(errors="replace").splitlines():
        if "FATAL ERROR" in line or "Metal command failed" in line or "failed assertion" in line:
            raise ValueError("Runtime failure in probe log")
        if "PROBE light cell " + marker in line:
            actual, expected, n = re.search(r" ([0-9a-f]+)/([0-9a-f]+) x(\d+)$", line).groups()
            seen.add(int(expected, 16))
            count += int(n)
        if "PROBE light samples=" in line:
            samples, zeros, mismatches = map(int, re.search(r"samples=(\d+) zero=(\d+) mismatch=(\d+)", line).groups())
            if not 0 < count <= samples or len(seen) != 1:
                raise ValueError("Expected one settled light value in the fixture cell")
            value = seen.pop()
            if profile == "create" and zeros != (count if value == 0 else 0):
                raise ValueError("Unexpected zero-light source")
            if not values or values[-1] != value:
                values.append(value)
            total += samples
            missed += mismatches
            count = 0
    if missed:
        raise ValueError(f"{missed} of {total} light samples disagreed with vanilla")
    expected = [0xf00000, 0xf000c0, 0xf00000] if profile == "pack" else [0, 0xf00000, 0]
    if count or values != expected:
        raise ValueError(f"Expected the complete settled A/B/A sequence, got {values}")
    print(f"{profile} passed {total} comparisons, fixture sequence", *(hex(v) for v in values))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("profile", choices=["create", "pack"])
    parser.add_argument("log", type=Path)
    args = parser.parse_args()
    check(args.log, args.profile)
