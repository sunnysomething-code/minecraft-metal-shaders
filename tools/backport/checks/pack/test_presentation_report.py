# SPDX-License-Identifier: Apache-2.0
import contextlib
import io
from pathlib import Path
import tempfile
import unittest

from presentation_report import delays, presentation_stats, report


class PresentationChecks(unittest.TestCase):
    def test_lag_pairs_use_same_drawable(self):
        events = [
            {"submit": 1000000, "display": 10000000},
            {"submit": 4000000, "display": 0},
            {"submit": 7000000, "display": 12000000},
            {"submit": 0, "display": 15000000},
            {"submit": 11000000, "display": 17000000},
        ]
        self.assertEqual(delays(events, "submit", "display"), (3, 6, 6, 6))
        self.assertIsNone(delays(events, "poll", "display"))
        with self.assertRaisesRegex(ValueError, "Reversed"):
            delays(events, "display", "submit")

    def test_absent_times(self):
        self.assertIsNone(presentation_stats([0, 0, 0]))
        self.assertIsNone(presentation_stats([0, 2, 0]))
        self.assertEqual(presentation_stats([1, 0, 10000001]), (100, 10, 10, 10, 10))
        with self.assertRaises(ValueError):
            presentation_stats([2, 0, 1])

    def test_extra_gpu_submits_and_missing_swaps(self):
        with tempfile.TemporaryDirectory() as folder:
            path, cadence, frames = (Path(folder) / name for name in ("path", "cadence", "frames"))
            path.write_text("submit\n1\n4\n")
            cadence.write_text("i,queued,display\n1,1,10\n2,0,0\n3,1,5000010\n4,1,9000010\n")
            frames.write_text("submit,drainUs\n1,1500\n3,0\n4,12000\n")
            out = io.StringIO()
            with contextlib.redirect_stdout(out):
                report(path, cadence, frames)
            self.assertIn("2 presents", out.getvalue())
            self.assertIn("1.500 ms total", out.getvalue())
            self.assertIn("200.00 Hz", out.getvalue())
            frames.write_text("submit,drainUs\n1,1500\n")
            with self.assertRaisesRegex(ValueError, "Incomplete"):
                report(path, cadence, frames)
