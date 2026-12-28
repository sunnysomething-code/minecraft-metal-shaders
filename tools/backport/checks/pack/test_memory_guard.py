# SPDX-License-Identifier: Apache-2.0
import io
from contextlib import redirect_stdout
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from frame_report import memory_window
from active_route import require_guard
from lifecycle_report import guard_summary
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

    def test_route_respects_guard_during_command_delays(self):
        with tempfile.TemporaryDirectory() as folder:
            log = Path(folder) / '18.log'
            journal = log.with_suffix('.memory.jsonl')
            pulse = log.with_suffix('.pulse')
            journal.write_text('{"reason":""}\n{"elap')
            with self.assertRaises(RuntimeError):
                require_guard(log)
            pulse.touch()
            require_guard(log)
            os.utime(pulse, (1, 1))
            with self.assertRaises(RuntimeError):
                require_guard(log)
            pulse.touch()
            for stop in [dict(exit=0), dict(stop='time limit'), dict(reason='memory headroom'), dict(unresponsive=26)]:
                journal.write_text('{"reason":""}\n' + json.dumps(stop) + '\n')
                with self.assertRaises(RuntimeError):
                    require_guard(log)

    def test_benchmark_requires_healthy_matching_samples(self):
        with tempfile.TemporaryDirectory() as folder:
            journal = Path(folder) / "timed.memory.jsonl"
            start, end = dict(pid="17", wall="1000"), dict(wall="11000")
            self.assertIn("No system pressure", memory_window(journal, start, end))
            samples = [dict(self.initial, pid=17, elapsed=t, wall=t, state="ok", footprint=7200, free=200)
                       for t in [2, 5, 8, 11]]
            final = dict(pid=17, exit=0, reason="", probe=dict(stopping=True))

            def check(rows, result):
                journal.write_text("".join(json.dumps(x) + "\n" for x in rows + [result]))
                return memory_window(journal, start, end)

            self.assertIn("7200 MiB", check(samples, final))
            with self.assertRaises(ValueError):
                check(samples[:1], final)
            with self.assertRaises(ValueError):
                check(samples, dict(final, reason="memory headroom"))
            with self.assertRaises(ValueError):
                check(samples, dict(final, pid=16))
            samples[2]["pressure"] = 2
            with self.assertRaises(ValueError):
                check(samples, final)

    def test_counters_without_activity(self):
        data = {}
        telemetry(io.StringIO('PROBE lifecycle wall=1 frames=127 heapMiB=2300 directMiB=17 gpuMiB=1050\n'), data)
        self.assertEqual(data['gpuMiB'], 1050)
        self.assertNotIn('activity', data)
        telemetry(io.StringIO('PROBE command shot\nAll dimensions are saved\nStopping!\n'), data)
        self.assertIn('activity', data)
        self.assertTrue(data['saved'] and data['stopping'])

    def test_rejoin_needs_its_own_save(self):
        data = {}
        start = 'Starting integrated minecraft server version 1.20.1\n'
        save = 'All dimensions are saved\n'
        telemetry(io.StringIO(start + save + save + start), data)
        self.assertEqual((data['worlds'], data['saves'], data['saved']), (2, 1, False))
        tail = io.StringIO(('reload log\n' * 30000) + save + 'Stopping!\n')
        self.assertTrue(telemetry(tail, data))
        self.assertFalse(data['saved'])
        self.assertTrue(telemetry(tail, data))
        self.assertFalse(telemetry(tail, data))
        self.assertEqual((data['worlds'], data['saves'], data['saved']), (2, 2, True))

    def test_lifecycle_requires_continuous_pressure_and_every_save(self):
        with tempfile.TemporaryDirectory() as folder, redirect_stdout(io.StringIO()):
            path = Path(folder) / '1.memory.jsonl'
            rows = [dict(self.initial, elapsed=t, wall=t, pid=7, footprint=6490, rss=5100,
                         monitor=10, state='ok') for t in (1, 4, 7, 10)]
            end = dict(pid=7, exit=0, reason='', probe=dict(worlds=2, saves=2, saved=True, stopping=True))

            def check(samples, final):
                path.write_text(''.join(json.dumps(r) + '\n' for r in [*samples, final]))
                return guard_summary(path, 3000, 11000, 2)

            self.assertEqual(check(rows, end)['footprint'], 6490)
            for final in (dict(end, reason='memory headroom'), dict(end, pid=8),
                          dict(end, probe=dict(end['probe'], saves=1))):
                with self.assertRaises(ValueError):
                    check(rows, final)
            with self.assertRaises(ValueError):
                check(rows[::3], end)
            rows[1]['state'] = 'warn'
            with self.assertRaises(ValueError):
                check(rows, end)


if __name__ == '__main__':
    unittest.main()
