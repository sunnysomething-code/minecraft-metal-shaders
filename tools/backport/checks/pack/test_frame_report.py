# SPDX-License-Identifier: Apache-2.0
import contextlib
import io
import json
from pathlib import Path
import tempfile
import unittest

from frame_report import energy_window, pacing, report


class TimingChecks(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.log = Path(tmp.name) / "1.log"

    def test_pacing_strict_budgets_and_tail_rounding(self):
        budgets = [5560000, 6940000, 8330000, 16670000]
        self.assertEqual(pacing(budgets)[2], [3, 2, 1, 0])
        self.assertEqual(pacing([x + 1 for x in budgets])[2], [4, 3, 2, 1])
        low, tail, over = pacing([5000000] * 999 + [8000000, 12000000])
        self.assertEqual((low, tail, over), (100, 8, [2, 2, 1, 0]))
        with self.assertRaises(ValueError):
            pacing([])

    def test_whole_intervals_and_time_weighting(self):
        path = self.log.with_name("1-Energy Model.jsonl")
        # Two samples straddle the window. Only the middle 9 s belong to it.
        rows = [(0, 20), (1, 20), (3, 2), (5, 2), (7, 2), (9, 2), (10, 11), (11, 20)]
        path.write_text("".join(json.dumps([t * 10**9, {"GPU Energy;nJ": w * 10**9}]) + "\n" for t, w in rows))
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            energy_window(self.log, {"wall": "500"}, {"wall": "10500"})
        self.assertIn("3.00 W over 9.0 s", output.getvalue())
        with contextlib.redirect_stdout(output):
            energy_window(self.log, {"wall": "500"}, {"wall": "12500"})
        self.assertIn("Insufficient GPU energy coverage", output.getvalue())

    def test_interruption_never_supplies_a_result(self):
        prefix = ("Probe timing, validation off\nPROBE command bench 40\n"
                  "PROBE sample start wall=15\nPROBE INVALID timing ")
        for why in ("DH upload burst", "transition or active loading"):
            self.log.write_text(prefix + why + "\n")
            with self.assertRaisesRegex(ValueError, "Invalid timing session"):
                report(self.log)
            with contextlib.redirect_stdout(io.StringIO()):
                with self.assertRaisesRegex(ValueError, "Incomplete windows" if why == "DH upload burst"
                                            else "Invalid timing session"):
                    report(self.log, separate_streaming=True)

    def test_cancelled_countdown_cannot_discard_gameplay(self):
        head = "Probe timing, validation off\n"
        bench = "PROBE command bench 40\n"
        stop = "PROBE INVALID timing quiet\n"
        ready = "PROBE READY #2 totalMs=44592\n"
        with contextlib.redirect_stdout(io.StringIO()):
            self.log.write_text(head + bench + stop + ready)
            with self.assertRaisesRegex(ValueError, "Invalid timing session"):
                report(self.log)
            with self.assertRaisesRegex(ValueError, "Incomplete windows"):
                report(self.log, separate_warmups=True)
            for prefix in ("PROBE command route\n" + bench, bench + "PROBE sample start wall=10\n"):
                self.log.write_text(head + prefix + stop + ready)
                with self.assertRaisesRegex(ValueError, "Invalid timing session"):
                    report(self.log, separate_warmups=True)
            self.log.write_text(head + bench + stop + bench)
            with self.assertRaisesRegex(ValueError, "Overlapping timing requests"):
                report(self.log, separate_warmups=True)

    def test_movement_needs_completed_route(self):
        self.log.write_text("Probe timing, validation off\nPROBE command route\nPROBE command bench 40\n"
                            "PROBE sample start wall=10\nPROBE sample end wall=40010\n")
        with self.assertRaisesRegex(ValueError, "Incomplete timing request"):
            report(self.log)

    def test_renderer_error(self):
        self.log.write_text("Probe timing, validation off\nUnexpected Renderer error in render pass\n")
        with self.assertRaisesRegex(ValueError, "DH renderer failure"):
            report(self.log)


if __name__ == "__main__":
    unittest.main()
