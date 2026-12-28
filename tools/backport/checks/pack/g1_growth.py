#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Attribute actual HotSpot 17 capacity changes in -Xlog:gc+ergo+heap=debug,gc=info.

Only parse the client's own log. Ignore proposals until an actual expansion
appears. GC ids can interleave during concurrent marking and repeat at remark.
"""
import argparse
from collections import Counter
from pathlib import Path
import re


def growth(lines):
    pending = {}
    for line in lines:
        if '[gc,ergo,heap]' not in line:
            continue
        record = re.match(r'^\[([\d.]+)s\].*? GC\((\d+)\) (.*)', line)
        if not record:
            continue
        stamp, gc, body = record.groups()
        if body.startswith('Heap expansion:'):
            match = re.search(r'resize by (\d+)B', body)
            if match and int(match[1]):
                pending[gc] = ('pause ratio', int(match[1]))
        elif body.startswith('Attempt heap expansion'):
            match = re.search(r'Capacity: (\d+)B .*min_desired_capacity: (\d+)B \((\d+) %\)', body)
            if match:
                pending[gc] = (f'min free {match[3]}%', int(match[2]) - int(match[1]))
        elif body.startswith('Expand the heap.'):
            match = re.search(r'requested expansion amount: (\d+)B expansion amount: (\d+)B', body)
            if not match:
                raise ValueError(body)
            label, proposed = pending.pop(gc, ('unattributed', None))
            if proposed != int(match[1]):
                label = 'unattributed'
            yield float(stamp), gc, label, int(match[2])
        elif body.startswith('Shrink the heap.'):
            # Attempted shrinkage can differ from the change in committed
            # space. Report it separately and never net it against expansion.
            match = re.search(r'attempted shrinking amount: (\d+)B', body)
            if not match:
                raise ValueError(body)
            yield float(stamp), gc, 'shrink requested', int(match[1])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('log', type=Path, nargs='+')
    parser.add_argument('--details', action='store_true')
    args = parser.parse_args()
    for log in args.log:
        totals = Counter()
        with log.open(errors='replace') as source:
            for seconds, number, reason, size in growth(source):
                if args.details:
                    print(f'{seconds:8.3f} s GC {number:>4} {reason:>18} {size / 2**20:7.1f} MiB')
                totals[reason] += size
        if not totals:
            raise ValueError(f'{log.name}: no logged G1 size changes')
        print(log.name, ', '.join(f'{k} {v / 2**20:.1f} MiB' for k, v in sorted(totals.items())))


if __name__ == '__main__':
    main()
