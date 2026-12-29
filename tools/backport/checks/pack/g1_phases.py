#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Group Java 17 and 25 unified G1 log pauses by command and readiness.

Keep log order. World disconnects include Minecraft-requested System.gc().
Post-collection observations include objects outside that collection's scope.
Mixed is a subset of young pauses. A pinned region is not a failed allocation.
Use lifecycle_report.py --guarded separately for safety and save checks.
"""
import argparse
from math import ceil
from pathlib import Path
import re


PAUSE = re.compile(r'^\[[\d.]+s\].*?\[gc *\] GC\(\d+\) Pause (.+?) (\d+)M->(\d+)M\((\d+)M\) ([\d.]+)ms$')
COMMAND = re.compile(r'PROBE command (reload|rejoin|dimension|scale|bench|packs)\b')


def phases(lines):
    label = 'startup'
    samples = []
    for line in lines:
        cmd = COMMAND.search(line)
        if cmd:
            stage = cmd[1]
        elif 'PROBE READY #' in line:
            stage = 'ready'
        elif 'PROBE control stop' in line or 'Stopping server' in line and label == 'ready':
            stage = 'shutdown'
        else:
            match = PAUSE.match(line)
            if match:
                samples.append((match[1], int(match[3]), int(match[4]), float(match[5])))
            continue
        yield label, samples
        samples = []
        label = stage
    yield label, samples


def report(log):
    print(log.name, 'phase count p95_ms max_ms sum_ms full post_young_min_MiB peak_commit_MiB'
          ' post_young_max_MiB mixed pinned')
    count = 0
    with log.open(errors='replace') as source:
        for label, group in phases(source):
            if not group:
                continue
            count += len(group)
            times = sorted(row[3] for row in group)
            young = [row[1] for row in group if row[0].startswith('Young')]
            full = sum(row[0].startswith('Full') for row in group)
            mixed = sum(row[0].startswith('Young (Mixed)') for row in group)
            pinned = sum('Evacuation Failure: Pinned' in row[0] for row in group)
            print(label, len(group), times[ceil(.95 * len(group)) - 1], max(times),
                  round(sum(times), 2), full, min(young, default='-'), max(row[2] for row in group),
                  max(young, default='-'), mixed, pinned)
    if not count:
        raise ValueError(f'{log.name}: no GC pause records')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('logs', nargs='+', type=Path)
    for path in parser.parse_args().logs:
        report(path)
