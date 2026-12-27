# SPDX-License-Identifier: Apache-2.0
import io
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from memory_guard import classify, shutdown, telemetry


class MemoryPolicy(unittest.TestCase):
    initial = dict(capacity=16384, pressure=1, compressed=850, swap=650, dev=[])

    def test_cutoffs(self):
        for change, expected in [
            ({}, 'ok'), ({'pressure': 2}, 'warn'), ({'pressure': 4}, 'stop'),
            ({'pressure': 0}, 'stop'), ({'footprint': 9050}, 'warn'),
            ({'rss': 1500, 'footprint': 10240}, 'stop'),
            ({'swap': 1200}, 'warn'), ({'swap': 1674}, 'stop'),
            ({'compressed': 5300}, 'stop'), ({'dev': [{'name': 'java'}]}, 'warn'),
            ({'footprint': 7500, 'heapMiB': 5000, 'gpuMiB': 2000, 'rss': 5500}, 'ok')
        ]:
            self.assertEqual(classify(dict(self.initial, **change), self.initial, True)[0], expected, change)

    def test_stop_overrides_pending_shot(self):
        with tempfile.TemporaryDirectory() as folder:
            base = Path(folder) / '1'
            control = base.with_suffix('.control')
            control.write_text('shot')
            shutdown(base)
            self.assertEqual(control.read_text().strip(), 'stop')
            self.assertEqual(next(base.parent.glob('1.interrupted-*')).read_text(), 'shot')

    def test_counters_without_activity(self):
        data = {}
        telemetry(io.StringIO('PROBE lifecycle wall=1 frames=127 heapMiB=2300 directMiB=17 gpuMiB=1050\n'), data)
        self.assertEqual(data['gpuMiB'], 1050)
        self.assertNotIn('activity', data)
        telemetry(io.StringIO('PROBE command shot\nAll dimensions are saved\nStopping!\n'), data)
        self.assertIn('activity', data)
        self.assertTrue(data['saved'] and data['stopping'])


if __name__ == '__main__':
    unittest.main()
