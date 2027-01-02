"""Progress output shared by the long processes of this project (constitution, Long processes).

Own code, standard library only (user decision of 2026-12-28). A process makes one `Progress`, calls
`update` as it works and `finish` at the end. The output says how much is done and of how much, the
elapsed time, the time left and the item in progress. When the total is not known it says so and shows
neither a percentage nor a time left: it never invents them.

By default a bar is drawn when the stream is a terminal and plain lines are printed at a steady interval
when it is not. `add_bars_argument` gives a command the `--bars` and `--no-bars` switches that override this.
"""

import sys
import time

BAR_WIDTH = 24
LINE_INTERVAL = 10.0


def add_bars_argument(parser):
    """Add `--bars` and `--no-bars` to an argparse parser; `args.bars` is True, False or None (decide by the stream)."""
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--bars", dest="bars", action="store_true", default=None,
                       help="always draw a progress bar")
    group.add_argument("--no-bars", dest="bars", action="store_false",
                       help="print plain progress lines, even on a terminal")


def format_duration(seconds):
    """Seconds as H:MM:SS, or M:SS under an hour."""
    seconds = max(0, int(round(seconds)))
    hours, rest = divmod(seconds, 3600)
    minutes, seconds = divmod(rest, 60)
    return f"{hours}:{minutes:02d}:{seconds:02d}" if hours else f"{minutes}:{seconds:02d}"


class Progress:
    """Shows the progress of one phase of a long process.

    `total` is None when it cannot be known in advance. `bars` is True, False or None (None: a bar only when
    `stream` is a terminal). `interval` is the least number of seconds between two plain lines. `clock` is
    injectable so that tests do not wait.
    """

    def __init__(self, label, total=None, stream=None, bars=None, interval=LINE_INTERVAL, clock=time.monotonic):
        self.label = label
        self.total = total
        self.stream = sys.stderr if stream is None else stream
        self.bars = self._isatty() if bars is None else bars
        self.interval = interval
        self._clock = clock
        self._start = clock()
        self._last_print = None
        self.done = 0
        self.item = ""
        self._open_bar = False
        self._printed = None

    def _isatty(self):
        isatty = getattr(self.stream, "isatty", None)
        return bool(isatty and isatty())

    def update(self, done, item=""):
        """Record that `done` units are finished and `item` is being worked on.

        A bar is redrawn at every call. Plain lines are printed at the first call, whenever the item changes and
        otherwise at most every `interval` seconds.
        """
        new_item = bool(item) and item != self.item
        self.done, self.item = done, item
        now = self._clock()
        if self._last_print is None or self.bars or new_item or now - self._last_print >= self.interval:
            self._print(now)

    def advance(self, count=1, item=None):
        self.update(self.done + count, self.item if item is None else item)

    def finish(self, item=None):
        """Print the last state once and end the bar line."""
        item = self.item if item is None else item
        if (self.done, item) != self._printed:
            self.item = item
            self._print(self._clock())
        if self._open_bar:
            self.stream.write("\n")
            self._open_bar = False
        self.stream.flush()

    def text(self):
        """The line for the current state."""
        elapsed = self._clock() - self._start
        where = f" - {self.item}" if self.item else ""
        if self.total is None:
            return (f"[{self.label}] {self.done:,} done, total and time left unknown, "
                    f"elapsed {format_duration(elapsed)}{where}")
        left = "unknown"
        if self.done > 0:
            left = format_duration(elapsed * max(self.total - self.done, 0) / self.done)
        percent = 100 * self.done // self.total if self.total else 100
        return (f"[{self.label}] {self._bar()}{self.done:,}/{self.total:,} ({percent}%), "
                f"elapsed {format_duration(elapsed)}, left {left}{where}")

    def _bar(self):
        if not self.bars or not self.total:
            return ""
        filled = min(BAR_WIDTH, BAR_WIDTH * self.done // self.total)
        return "[" + "#" * filled + "." * (BAR_WIDTH - filled) + "] "

    def _print(self, now):
        self._last_print = now
        self._printed = (self.done, self.item)
        if self.bars:
            self.stream.write("\r" + self.text() + "\x1b[K")
            self._open_bar = True
        else:
            self.stream.write(self.text() + "\n")
        self.stream.flush()
