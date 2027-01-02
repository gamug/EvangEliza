"""Tests of scripts/long_progress.py, the shared progress output of the long processes."""

import argparse
import io
import os
import sys
import unittest

from fixtures import ROOT

sys.path.insert(0, os.path.join(ROOT, "scripts"))

import long_progress as lp  # noqa: E402


class Clock:
    def __init__(self):
        self.now = 100.0

    def __call__(self):
        return self.now


class Terminal(io.StringIO):
    def isatty(self):
        return True


def make(total=10, stream=None, **kwargs):
    clock = Clock()
    progress = lp.Progress("stage", total, stream or io.StringIO(), clock=clock, **kwargs)
    return progress, clock


class Lines(unittest.TestCase):
    def test_done_of_total_elapsed_time_left_and_item(self):
        progress, clock = make(10, bars=False)
        clock.now += 30
        progress.update(3, "claim")
        self.assertEqual(progress.text(), "[stage] 3/10 (30%), elapsed 0:30, left 1:10 - claim")

    def test_the_time_left_is_unknown_before_any_work(self):
        progress, clock = make(10, bars=False)
        self.assertIn("left unknown", progress.text())

    def test_an_unknown_total_says_so_and_invents_nothing(self):
        progress, clock = make(None, bars=False)
        clock.now += 5
        progress.update(1234, "reading")
        text = progress.text()
        self.assertEqual(text, "[stage] 1,234 done, total and time left unknown, elapsed 0:05 - reading")
        self.assertNotIn("%", text)

    def test_long_times_show_hours(self):
        self.assertEqual(lp.format_duration(3725), "1:02:05")
        self.assertEqual(lp.format_duration(59.6), "1:00")
        self.assertEqual(lp.format_duration(-3), "0:00")

    def test_plain_lines_come_at_a_steady_interval(self):
        progress, clock = make(100, bars=False, interval=10)
        progress.update(1, "a")
        clock.now += 3
        progress.update(2, "a")
        clock.now += 8
        progress.update(3, "a")
        lines = progress.stream.getvalue().splitlines()
        self.assertEqual(len(lines), 2)
        self.assertIn("1/100", lines[0])
        self.assertIn("3/100", lines[1])

    def test_a_new_item_is_printed_at_once(self):
        progress, clock = make(100, bars=False, interval=1000)
        progress.update(1, "a")
        progress.update(2, "a")
        progress.update(3, "b")
        lines = progress.stream.getvalue().splitlines()
        self.assertEqual(len(lines), 2)
        self.assertTrue(lines[1].endswith("- b"))

    def test_finish_prints_the_last_state(self):
        progress, clock = make(2, bars=False, interval=1000)
        progress.update(1, "a")
        progress.update(2, "b")
        progress.finish("done")
        self.assertIn("2/2 (100%)", progress.stream.getvalue().splitlines()[-1])

    def test_finish_does_not_print_the_same_state_twice(self):
        progress, clock = make(2, bars=False, interval=1000)
        progress.update(2, "b")
        progress.finish()
        self.assertEqual(len(progress.stream.getvalue().splitlines()), 1)

    def test_a_zero_total_does_not_divide(self):
        progress, clock = make(0, bars=False)
        progress.update(0)
        self.assertIn("(100%)", progress.text())

    def test_advance_adds_to_the_count(self):
        progress, clock = make(10, bars=False)
        progress.advance(2, "x")
        progress.advance()
        self.assertEqual(progress.done, 3)
        self.assertEqual(progress.item, "x")


class Bars(unittest.TestCase):
    def test_a_terminal_gets_a_bar_and_a_file_gets_lines(self):
        terminal = lp.Progress("s", 4, Terminal(), clock=Clock())
        plain = lp.Progress("s", 4, io.StringIO(), clock=Clock())
        self.assertTrue(terminal.bars)
        self.assertFalse(plain.bars)

    def test_the_switch_overrides_the_default(self):
        self.assertTrue(lp.Progress("s", 4, io.StringIO(), bars=True, clock=Clock()).bars)
        self.assertFalse(lp.Progress("s", 4, Terminal(), bars=False, clock=Clock()).bars)

    def test_the_bar_is_redrawn_on_one_line(self):
        progress, clock = make(4, Terminal())
        progress.update(2, "x")
        progress.finish()
        written = progress.stream.getvalue()
        self.assertIn("\r[stage] [############............] 2/4", written)
        self.assertTrue(written.endswith("\n"))
        self.assertEqual(written.count("\n"), 1)

    def test_the_arguments(self):
        parser = argparse.ArgumentParser()
        lp.add_bars_argument(parser)
        self.assertIsNone(parser.parse_args([]).bars)
        self.assertTrue(parser.parse_args(["--bars"]).bars)
        self.assertIs(parser.parse_args(["--no-bars"]).bars, False)
        with self.assertRaises(SystemExit), open(os.devnull, "w") as sink:
            import contextlib

            with contextlib.redirect_stderr(sink):
                parser.parse_args(["--bars", "--no-bars"])


if __name__ == "__main__":
    unittest.main()
