#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Join settled factory screenshots to guard samples. Run lifecycle_report separately.

Guard wall times are in seconds. Direct, heap and GPU bytes come from the
retirement probe itself. Commitment is the latest probe reading in the guard
sample. These counters overlap and must not be added or subtracted as owners.
"""
import argparse
import json
from pathlib import Path
import re

BASE = re.compile(r'PROBE retirement image=(\S*baseline\.png) wall=(\d+) .*?'
                  r'pending=(\d+) deferred=(\d+) direct=(\d+) heap=(\d+) gpu=(\d+)')


def endpoints(log):
    with log.with_suffix('.memory.jsonl').open() as source:
        rows = [r for line in source if 'elapsed' in (r := json.loads(line)) and r.get('probe')]
    found = False
    with log.open(errors='replace') as source:
        for line in source:
            match = BASE.search(line)
            if not match:
                continue
            name, wall, pending, deferred, direct, heap, gpu = match.groups()
            if not name.startswith(log.stem + '-') or int(pending) or int(deferred):
                raise ValueError(f'{name} mismatched or unsettled')
            time = int(wall) / 1000
            row = min(rows, key=lambda r: abs(r['wall'] - time))
            offset = row['wall'] - time
            if abs(offset) > 2:
                raise ValueError(f'{name} lacks a nearby guard sample')
            found = True
            yield (name, round(offset, 2), row['footprint'], row['rss'],
                   row['probe']['committedMiB'], round(int(heap) / 2**20),
                   round(int(direct) / 2**20), round(int(gpu) / 2**20),
                   row['compressed'], row['state'])
    if not found:
        raise ValueError(f'{log} lacks baseline retirement samples')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('logs', type=Path, nargs='+')
    print('image offset_s footprint_MiB rss_MiB commit_MiB heap_MiB direct_MiB gpu_MiB compressor_MiB sample_state')
    for path in parser.parse_args().logs:
        for sample in endpoints(path):
            print(*sample)
