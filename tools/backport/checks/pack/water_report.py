#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Read a single completed diagnostic pool route. Keep stalls and separate CPU frames from pipeline elapsed times."""
import argparse
import csv
from pathlib import Path
import re


def report(log, framelog):
    text = log.read_text(errors='replace')
    markers = [(wet == 'true', int(n)) for wet, n in re.findall(r'PROBE crossing t=\S+ wet=(true|false) submit=(\d+)', text)]
    if [wet for wet, _ in markers] != [True, False] * 4 or 'PROBE INVALID' in text:
        raise ValueError('Need four complete entry/exit pairs')
    if 'All dimensions are saved' not in text or 'absentCentreChunk=0 absent=0' not in text:
        raise ValueError('Missing save or route coverage')
    with log.with_name(log.stem + '-marks.csv').open() as f:
        marks = list(csv.DictReader(f))
    first, last = int(marks[0]['submit']), int(marks[-1]['submit'])
    with framelog.open() as f:
        frames = {int(r['submit']): r for r in csv.DictReader(f) if first < int(r['submit']) <= last}
    if len(frames) != last - first or not first < markers[0][1] < markers[-1][1] <= last:
        raise ValueError('Incomplete frame log or crossing outside route')
    print('Route submissions', first + 1, 'to', last, 'max wall ms', max(int(r['wallUs']) for r in frames.values()) / 1000)
    # The camera marker is sampled at 20 Hz, after presentation. Include the surrounding
    # ticks and report every interval > 20 ms separately, even outside marker windows.
    for wet, marker in markers:
        window = range(marker - 15, marker + 16)
        peak = max((frames[n] for n in window), key=lambda r: int(r['wallUs']))
        print('in ' if wet else 'out', marker, 'local max ms', int(peak['wallUs']) / 1000, 'at', peak['submit'])
    for r in frames.values():
        if int(r['wallUs']) > 20000:
            print('long frame', *(k + '=' + r[k] for k in
                  ('submit', 'wallUs', 'renderUs', 'cpuUs', 'gcMs', 'inflightUs', 'drainUs', 'drawableUs')))
    for stage, ms in re.findall(r'terrain PSO key=(\w+) kind=00040003 formats=\S+ ms=([0-9.]+)', text):
        print('full fog translucent', stage, 'ms', ms)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('log', type=Path)
    parser.add_argument('framelog', type=Path)
    args = parser.parse_args()
    report(args.log, args.framelog)
