#!/usr/bin/env python3
"""Export the Bible knowledge graph files for the app (adr-026, TASK-153).

Reads the SQLite index that the `bible-ontology` repository builds (`.cache/graph/index.sqlite`) and the rows it
extracts for the vectors (`.cache/retrieval/<Class>.jsonl`), both read-only, and writes into `--out`:

  graph.sqlite        schema 1.0 of adr-026: integer ids ranked by IRI, predicate codes, no Bible text
  node-texts.jsonl    the id, class and text of each node that gets a vector: build-only, never committed or uploaded
  export-state.json   the saved progress: the input hashes, the settings and the finished steps
  export-work/        the rows of each finished table, so that a stopped run continues where it stopped

It is a long process: each table is one step of work that is marked finished only after its file is in place,
every file is written to a temporary name and renamed, and the same command run again resumes. Saved progress
made with other inputs or settings is refused; `--restart` starts over and is never the default. `--status`
shows the saved progress. Standard library only, no network. The report prints counts and hashes only.

Exit status: 0 done, 1 a check failed or a step failed (nothing half-written is kept), 2 bad use or saved
progress that does not fit the inputs, 130 interrupted.
"""

import argparse
import json
import os
import re
import sqlite3
import sys
import unicodedata

from graph_export import assemble, files, plan as planning, schema, units
from graph_export.plan import ExportError
from long_progress import Progress, add_bars_argument

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STATE_NAME, WORK_NAME = "export-state.json", "export-work"
OUTPUTS = ("graph.sqlite", "node-texts.jsonl")
STEPS = (*schema.TABLE_UNITS, *OUTPUTS)
RELEASE_PATTERN = re.compile(r"[A-Za-z0-9][A-Za-z0-9._-]*")


class UsageError(Exception):
    """The command line does not make sense, or the saved progress does not fit the inputs (exit 2)."""


def build_parser():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--index", help="index.sqlite of a bible-ontology checkout")
    parser.add_argument("--rows", help="the folder of the retrieval rows (<Class>.jsonl) of the same checkout")
    parser.add_argument("--release", help="the release name: it is written to `meta` and must be the folder name")
    parser.add_argument("--out", default=os.path.join(ROOT, "indexes", "graph"), help="the output folder")
    parser.add_argument("--sources", default=",".join(schema.DEFAULT_SOURCES),
                        help="the allowed sources, separated by commas; a source that is not listed is left out")
    parser.add_argument("--restart", action="store_true",
                        help="delete the saved progress and the outputs, and start over")
    parser.add_argument("--status", action="store_true", help="show the saved progress of --out and stop")
    add_bars_argument(parser)
    return parser


# -- saved progress ------------------------------------------------------------------------------------------


def state_path(out):
    return os.path.join(out, STATE_NAME)


def well_formed(state):
    """True for a saved progress with the fields that this exporter reads."""
    if not isinstance(state, dict) or state.get("format") != 1:
        return False
    inputs, settings = state.get("inputs"), state.get("settings")
    return (isinstance(inputs, dict) and isinstance(inputs.get("index"), str) and isinstance(inputs.get("rows"), dict)
            and isinstance(settings, dict) and isinstance(settings.get("release"), str)
            and isinstance(settings.get("sources"), list)
            and isinstance(state.get("units"), dict) and isinstance(state.get("outputs"), dict)
            and isinstance(state.get("complete"), bool)
            and all(isinstance(e, dict) for e in (*state["units"].values(), *state["outputs"].values())))


def read_state(out):
    try:
        with open(state_path(out), "rb") as file:
            state = json.loads(file.read().decode("utf-8"))
        if well_formed(state):
            return state
    except FileNotFoundError:
        return None
    except ValueError:
        pass
    raise UsageError(f"{state_path(out)} is not a saved progress of this exporter; use --restart to start over")


def save_state(out, state):
    files.atomic_write(state_path(out), (json.dumps(state, indent=1, ensure_ascii=False) + "\n").encode("utf-8"))


def new_state(hashes, settings):
    return {"format": 1, "inputs": hashes, "settings": settings, "units": {}, "outputs": {}, "running": None,
            "complete": False}


def differences(state, hashes, settings):
    found = []
    if state.get("inputs", {}).get("index") != hashes["index"]:
        found.append("index")
    if state.get("inputs", {}).get("rows") != hashes["rows"]:
        found.append("rows")
    found += [name for name in settings if state.get("settings", {}).get(name) != settings[name]]
    return found


def remove_outputs(out):
    files.remove_tree(os.path.join(out, WORK_NAME))
    for name in (STATE_NAME, *OUTPUTS):
        for suffix in ("", ".tmp"):
            files.remove_file(os.path.join(out, name + suffix))


def status(out):
    state = read_state(out)
    if state is None:
        print(f"no saved progress in {out}")
        return 0
    intact = all(output_is_valid(state, out, name) for name in OUTPUTS)
    print(f"export of release {state['settings']['release']}: "
          f"{'complete' if state['complete'] and intact else 'not complete'}")
    print(f"inputs: index {state['inputs']['index'][:12]}, {len(state['inputs']['rows'])} row files; "
          f"sources: {','.join(state['settings']['sources'])}")
    for name in STEPS:
        done = state["units"].get(name) or state["outputs"].get(name)
        if name in OUTPUTS and done and not output_is_valid(state, out, name):
            line = "missing or changed"
        elif state.get("running") == name:
            line = "running (stopped here if no run is active)"
        elif done:
            line = "done  " + (f"{done['rows']} rows" if "rows" in done else f"{done['bytes']} bytes")
        else:
            line = "left"
        print(f"  {name:<24}{line}")
    return 0


# -- the run -------------------------------------------------------------------------------------------------


def parse_sources(text):
    names = sorted({name.strip() for name in text.split(",") if name.strip()})
    if not names:
        raise ExportError("no source is allowed: --sources is empty")
    return names


def check_arguments(args):
    for name in ("index", "rows", "release"):
        if not getattr(args, name):
            raise UsageError(f"--{name} is required (or use --status)")
    if not os.path.isfile(args.index):
        raise UsageError(f"--index {args.index} is not a file")
    if not os.path.isdir(args.rows):
        raise UsageError(f"--rows {args.rows} is not a folder")
    if not RELEASE_PATTERN.fullmatch(args.release):
        raise UsageError("--release must be a folder name: letters, digits, dot, dash and underscore")


def hash_inputs(args, bars, show=True):
    """SHA-256 of the index and of each retrieval file (line ends read as LF)."""
    present = [name for name in schema.CLASSES if os.path.isfile(os.path.join(args.rows, f"{name}.jsonl"))]
    quiet = None if show else open(os.devnull, "w")
    progress = Progress("inputs", 1 + len(present), stream=None if show else quiet, bars=bars)
    progress.update(0, "index")
    hashes = {"index": files.sha256_file(args.index), "rows": {}}
    for number, name in enumerate(present, 1):
        progress.update(number, f"{name}.jsonl")
        hashes["rows"][name] = files.sha256_text_file(os.path.join(args.rows, f"{name}.jsonl"))
    progress.update(progress.total, "done")
    progress.finish()
    if quiet is not None:
        quiet.close()
    return hashes


def load_plan(args, allowed, bars):
    progress = Progress("read", planning.count_index_rows(args.index, args.rows), bars=bars)

    def tick(count, item):
        progress.advance(count, item)

    loaded = planning.load(args.index, args.rows, allowed, tick)
    progress.finish("checked")
    return loaded


def unit_is_valid(state, work, name, rows):
    entry = state["units"].get(name)
    path = os.path.join(work, f"{name}.jsonl")
    return bool(entry) and entry["rows"] == rows and os.path.isfile(path) and files.sha256_file(path) == entry["sha256"]


def output_is_valid(state, out, name):
    entry = state["outputs"].get(name)
    path = os.path.join(out, name)
    return bool(entry) and os.path.isfile(path) and files.sha256_file(path) == entry["sha256"]


class Run:
    """One run of the exporter over a plan that has passed every check."""

    def __init__(self, args, plan, hashes, state, after_unit, bars):
        self.args, self.plan, self.hashes, self.state = args, plan, hashes, state
        self.out, self.work = args.out, os.path.join(args.out, WORK_NAME)
        self.after_unit, self.step, self.worked = after_unit, None, False
        self.sizes = planning.expected_rows(plan)
        self.texts = units.text_lines(plan)
        total = 2 * sum(self.sizes.values()) + len(self.texts)
        self.progress = Progress("write", max(total, 1), bars=bars)

    def begin(self, name):
        """Mark a step as running before its work starts, and the export as not complete."""
        self.step, self.worked = name, True
        self.state["running"], self.state["complete"] = name, False
        save_state(self.out, self.state)
        self.progress.update(self.progress.done, name)

    def finish_step(self, name, table, entry):
        table[name] = entry
        self.state["running"] = None
        save_state(self.out, self.state)
        if self.after_unit:
            self.after_unit(name)

    def tables(self):
        for name in schema.TABLE_UNITS:
            if unit_is_valid(self.state, self.work, name, self.sizes[name]):
                self.progress.update(self.progress.done + self.sizes[name], name)
                continue
            self.state["units"].pop(name, None)
            self.begin(name)
            data = files.dump_rows(compute_unit(name, self.plan))
            files.atomic_write(os.path.join(self.work, f"{name}.jsonl"), data)
            self.progress.update(self.progress.done + self.sizes[name], name)
            self.finish_step(name, self.state["units"], {"rows": self.sizes[name], "sha256": files.sha256_bytes(data)})

    def graph(self):
        name, rows = "graph.sqlite", sum(self.sizes.values())
        path = os.path.join(self.out, name)
        if output_is_valid(self.state, self.out, name):
            self.progress.update(self.progress.done + rows, name)
            return
        self.state["outputs"].pop(name, None)
        self.begin(name)
        assemble.build(path, self.plan, self.args.release, self.hashes, self.sizes, self.work, self.progress,
                       self.progress.done)
        entry = {"bytes": os.path.getsize(path), "sha256": files.sha256_file(path)}
        self.finish_step(name, self.state["outputs"], entry)

    def texts_file(self):
        name = "node-texts.jsonl"
        path = os.path.join(self.out, name)
        if output_is_valid(self.state, self.out, name):
            self.progress.update(self.progress.done + len(self.texts), name)
            return
        self.state["outputs"].pop(name, None)
        self.begin(name)
        lines = (json.dumps(row, ensure_ascii=False, sort_keys=True, separators=(",", ":")) for row in self.texts)
        data = "".join(line + "\n" for line in lines).encode("utf-8")
        files.atomic_write(path, data)
        self.progress.update(self.progress.done + len(self.texts), name)
        self.finish_step(name, self.state["outputs"], {"bytes": len(data), "sha256": files.sha256_bytes(data)})

    def execute(self):
        self.tables()
        self.graph()
        self.texts_file()
        if not self.state["complete"]:
            self.state["complete"] = True
            save_state(self.out, self.state)
        self.progress.finish("done")


def compute_unit(name, plan):
    """The rows of one table (kept as a function of this module so that tests can watch which steps run)."""
    return units.compute_rows(name, plan)


def report(run, nothing_to_do):
    state, plan = run.state, run.plan
    print("nothing to do: the export is complete and its files are as recorded" if nothing_to_do
          else "export finished")
    print(f"release {run.args.release}, SQLite {sqlite3.sqlite_version}, sources {','.join(plan.effective)}")
    for name in OUTPUTS:
        print(f"{name:<22}{state['outputs'][name]['bytes']} bytes  sha256 {state['outputs'][name]['sha256']}")
    print(f"{'index':<22}sha256 {state['inputs']['index']}")
    for name, digest in state["inputs"]["rows"].items():
        print(f"{'rows ' + name:<22}sha256 {digest}")
    print("rows kept")
    for name in schema.TABLE_UNITS:
        print(f"  {name:<22}{run.sizes[name]}")
    for name in schema.CLASSES:
        print(f"  {'texts ' + name:<22}{len(plan.texts[name])}")
    print("rows dropped")
    for key, count in sorted((k, plan.dropped[k]) for k in set(assemble.FIXED_DROPPED) | set(plan.dropped)):
        print(f"  {key:<30}{count}")


def run_export(args, after_unit):
    check_arguments(args)
    out = os.path.abspath(args.out)
    args.out = out
    allowed = parse_sources(args.sources)
    bars = args.bars
    hashes = hash_inputs(args, bars)
    settings = {"exporter": schema.EXPORTER_VERSION, "schema": schema.SCHEMA_VERSION, "release": args.release,
                "sources": allowed, "sqlite_version": sqlite3.sqlite_version,
                "unicode_version": unicodedata.unidata_version}
    if args.restart:
        remove_outputs(out)
    state = read_state(out)
    if state is not None:
        other = differences(state, hashes, settings)
        if other:
            raise UsageError(f"the saved progress in {out} was made with other inputs or settings ({', '.join(other)}); "
                             "restore them, or run again with --restart to start over")
    plan = load_plan(args, allowed, bars)
    if hash_inputs(args, False, show=False) != hashes:
        raise ExportError("an input changed while it was read; run the command again")
    state = state or new_state(hashes, settings)
    run = Run(args, plan, hashes, state, after_unit, bars)
    try:
        run.execute()
    except KeyboardInterrupt:
        print(f"stopped at the step '{run.step}'; the finished steps are kept. Run the same command again to resume.",
              file=sys.stderr)
        return 130
    except (OSError, ValueError, ExportError, sqlite3.Error) as error:
        print(f"ERROR: the step '{run.step}' failed: {files.clean(error)}. Run the same command again to resume.", file=sys.stderr)
        return 1
    report(run, nothing_to_do=not run.worked)
    return 0


def main(argv=None, after_unit=None):
    """Run the command; `after_unit(name)` is called after each finished step (tests use it to stop a run)."""
    args = build_parser().parse_args(argv)
    try:
        if args.status:
            return status(os.path.abspath(args.out))
        return run_export(args, after_unit)
    except UsageError as error:
        print(f"ERROR: {files.clean(error)}", file=sys.stderr)
        return 2
    except (ExportError, OSError, ValueError, sqlite3.Error) as error:
        print(f"ERROR: {files.clean(error)}. Nothing was written.", file=sys.stderr)
        return 1
    except KeyboardInterrupt:
        print("stopped; run the same command again to resume.", file=sys.stderr)
        return 130


if __name__ == "__main__":
    sys.exit(main())
