#!/usr/bin/env python3
"""Record what P's graph store answers on an invented small graph (adr-026, TASK-178).

P is the tested Python agent in the `bible-ontology` repository (commit `0ed5fbb`). The Kotlin store of WI-040 must
give the same results, in the same row order. This script runs each method of P's `GraphStore` on an invented small
index with a fixed list of calls (`scripts/graph_parity/cases.py`: ties, limits, fold cases, ranges, end verse 999) and
saves the arguments and the results as JSON for the store tests (TASK-136). It also builds the same facts as a
`graph.sqlite` of schema 1.0 with the exporter, so that both stores hold the same facts.

  python scripts/record_store_parity.py <bible-ontology checkout> [--out app/src/test/resources/graph-parity]
                                        [--graph <graph.sqlite of a real export>]

It writes into `--out`:

  store-records.json  the arguments and the results of every call, in P's words (IRIs, not ids)
  graph.sqlite        the invented facts as the exporter writes them (the bytes depend on the SQLite version)

The checkout is only read, and P is run with the Python that runs this script: P needs `rdflib` and its own package,
so use the Python of the checkout's virtual environment if this one lacks them. The script itself uses only the
standard library. It needs a checkout, so it never runs in CI.

No text is written. Every string of a result must be one of the invented strings of the facts (so an index of the
real graph, or a change of P that returns other text, is refused before anything is written). With `--graph` it prints
to standard output a report of counts and SHA-256 hashes only, and refuses to print anything else.

Exit status: 0 done, 1 a check failed (nothing is written), 2 bad use.
"""

import argparse
import contextlib
import dataclasses
import hashlib
import importlib
import io
import json
import os
import re
import sqlite3
import subprocess
import sys
import tempfile
import unicodedata
from pathlib import Path

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "scripts"))

import export_graph  # noqa: E402
from graph_parity import cases  # noqa: E402

DEFAULT_OUT = os.path.join(ROOT, "app", "src", "test", "resources", "graph-parity")
P_COMMIT = "0ed5fbb"
RELEASE = "graph-parity"
FORMAT = 1
HEX64 = re.compile(r"[0-9a-f]{64}")
TABLE_NAME = re.compile(r"[a-z_]{1,40}")


class ParityError(Exception):
    """A check failed; the message never holds the text that failed it."""


class UsageError(Exception):
    """The command line, or the checkout, does not make sense (exit 2)."""


def jsonable(value):
    """The value as JSON types: dataclasses are dicts, tuples and sets are lists (sets sorted)."""
    if dataclasses.is_dataclass(value) and not isinstance(value, type):
        return {field.name: jsonable(getattr(value, field.name)) for field in dataclasses.fields(value)}
    if isinstance(value, (list, tuple)):
        return [jsonable(item) for item in value]
    if isinstance(value, (set, frozenset)):
        return sorted(jsonable(item) for item in value)
    if isinstance(value, dict):
        return {str(key): jsonable(item) for key, item in value.items()}
    if value is None or isinstance(value, (bool, int, float, str)):
        return value
    raise ParityError(f"a result of type {type(value).__name__} cannot be written")


# -- the strings that may be written ----------------------------------------------------------------------------

def _strings(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, dict):
        for item in value.values():
            yield from _strings(item)
    elif isinstance(value, (list, tuple)):
        for item in value:
            yield from _strings(item)


def _kind_of(iri):
    _, found, rest = iri.partition("/id/")
    kind = rest.partition("/")[0] if found and "/" in rest else ""
    return kind or "other"


def vocabulary(data):
    """Every string of the invented facts that a store can return. The texts of the description rows are left out:
    P does not index them, so a result that holds one is an error."""
    words = set()
    for table in ("passage", "label", "claim", "backed", "edge", "source", "location", "describes"):
        for row in data[table]:
            words.update(s for s in _strings(list(row.values())))
    words.update(cases.NS + name for name in export_graph.schema.PREDICATES)  # the chainable set
    words.update(_kind_of(word) for word in list(words))
    return words


def check_invented(value, words):
    """Refuse a value that holds a string which is not in `words`. The error gives a length, never the string."""
    for text in _strings(value):
        if text not in words:
            raise ParityError(f"a result holds a string of {len(text)} characters that is not in the invented data")


def check_counts_only(report):
    """Refuse a report that holds anything but counts and SHA-256 hashes under fixed names."""
    hashes, counts = ("graph_sha256", "p_index_sha256"), ("tables", "p_index_tables")
    for name, value in report.items():
        if name in hashes and isinstance(value, str) and HEX64.fullmatch(value):
            continue
        if name in counts and isinstance(value, dict):
            for table, number in value.items():
                if not (TABLE_NAME.fullmatch(str(table)) and isinstance(number, int) and not isinstance(number, bool)):
                    raise ParityError("the report holds something that is not a count of a plain table name")
            continue
        raise ParityError("the report holds something that is not a count or a SHA-256 hash")


# -- P ---------------------------------------------------------------------------------------------------------

@contextlib.contextmanager
def p_module(checkout):
    """Import `bible_ontology.graph_store` from the checkout, and leave sys.modules and sys.path as they were."""
    source = os.path.join(checkout, "src")
    if not os.path.isfile(os.path.join(source, "bible_ontology", "graph_store.py")):
        raise UsageError(f"{checkout}: src/bible_ontology/graph_store.py is not there; give a bible-ontology checkout")
    saved = {name: module for name, module in sys.modules.items() if name.split(".")[0] == "bible_ontology"}
    for name in saved:
        del sys.modules[name]
    sys.path.insert(0, source)
    write_bytecode, sys.dont_write_bytecode = sys.dont_write_bytecode, True
    try:
        try:
            module = importlib.import_module("bible_ontology.graph_store")
        except ImportError as error:
            raise UsageError(f"P cannot be imported with this Python ({error}); run this script with the Python of "
                             f"the checkout's virtual environment") from None
        yield module
    finally:
        sys.dont_write_bytecode = write_bytecode
        sys.path.remove(source)
        for name in [n for n in sys.modules if n.split(".")[0] == "bible_ontology"]:
            del sys.modules[name]
        sys.modules.update(saved)


def check_commit(checkout, expected):
    try:
        found = subprocess.run(["git", "-C", checkout, "rev-parse", "--short=7", "HEAD"], capture_output=True,
                               text=True, timeout=60, check=True).stdout.strip()
    except (OSError, subprocess.SubprocessError):
        raise UsageError(f"{checkout}: the commit cannot be read; use --no-commit-check for a checkout without git") \
            from None
    if found != expected:
        raise UsageError(f"{checkout}: the commit is {found}, not {expected}; pass --commit to record another one")
    try:
        changed = subprocess.run(["git", "-C", checkout, "status", "--porcelain", "--", "src/bible_ontology"],
                                 capture_output=True, text=True, timeout=60, check=True).stdout.strip()
    except (OSError, subprocess.SubprocessError):
        raise UsageError(f"{checkout}: the state of src/bible_ontology cannot be read") from None
    if changed:
        raise UsageError(f"{checkout}: src/bible_ontology has changed files, so the records would not be P's "
                         f"commit {expected}; restore them or use --no-commit-check")


def p_chainable(module, checkout):
    """The properties that P's ontology marks `bo:chainable true`, read by P's own `read_chainable`."""
    ontology = os.path.join(checkout, "ontology")
    if not os.path.isdir(ontology) or not callable(getattr(module, "read_chainable", None)):
        raise UsageError(f"{checkout}: the ontology folder or P's read_chainable is missing; give a full checkout")
    try:
        return sorted(module.read_chainable(ontology))
    except Exception as error:  # noqa: BLE001 - P's error class is its own
        raise ParityError(f"P's read_chainable failed ({type(error).__name__})") from None


def write_p_index(path, data, version, chainable):
    """P's index of the invented facts: the exporter's fixture, with the two meta rows P's store needs."""
    from graph_parity.facts import write_index
    write_index(path, data)
    db = sqlite3.connect(path)
    db.execute("INSERT INTO meta VALUES ('stamp', ?)", (json.dumps({"version": version, "chainable": chainable}),))
    db.commit()
    db.close()


def run_cases(module, data, folder, checkout):
    """Call each method of P on the invented index; return the records."""
    missing = [name for name in cases.METHODS if not callable(getattr(module.GraphStore, name, None))]
    if missing:
        raise UsageError(f"P's GraphStore has no method {', '.join(missing)}; is this the commit the recorder knows?")
    index = os.path.join(folder, "index.sqlite")
    write_p_index(index, data, getattr(module, "VERSION", 0), p_chainable(module, checkout))
    store = module.GraphStore(index)
    records = []
    try:
        for case in cases.CASES:
            try:
                result = jsonable(getattr(store, case.method)(**case.args))
            except Exception as error:  # noqa: BLE001 - anything P raises is either expected or a stop
                if type(error).__name__ != case.expect_error:
                    raise ParityError(f"P's {case.method} raised {type(error).__name__} on a call that is not "
                                      f"expected to fail") from None
                result = {"error": type(error).__name__}
            records.append({"method": case.method, "args": case.args, "result": result})
    finally:
        store.close()
    return records


# -- the new side ----------------------------------------------------------------------------------------------

def export_invented_graph(folder, data):
    """Run the exporter on the invented facts; return the path of the `graph.sqlite` it writes under `folder`."""
    from graph_parity.facts import make_inputs
    folder = os.fspath(folder)
    index, rows = make_inputs(os.path.join(folder, "in"), data)
    out = os.path.join(folder, "out")
    errors = io.StringIO()
    with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(errors):
        code = export_graph.main(["--index", str(index), "--rows", str(rows), "--release", RELEASE, "--out", out,
                                  "--no-bars"])
    if code != 0:
        raise ParityError(f"the exporter stopped on the invented facts (exit {code}): {errors.getvalue().strip()[:300]}")
    return os.path.join(out, "graph.sqlite")


def encode(records, data):
    """The records file, as bytes: the same on every run."""
    document = {"format": FORMAT, "p_commit": P_COMMIT, "unicode_version": unicodedata.unidata_version,
                "base_iri": cases.BASE_IRI, "claim_order": cases.claim_order(data), "records": records}
    text = json.dumps(document, ensure_ascii=True, sort_keys=True, indent=1) + "\n"
    return text.encode("ascii")


# -- the real graph: counts and hashes only ---------------------------------------------------------------------

def file_sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for block in iter(lambda: handle.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def table_counts(path):
    try:
        db = sqlite3.connect(f"{Path(path).resolve().as_uri()}?mode=ro", uri=True)
        try:
            names = [row[0] for row in db.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")]
            return {name: db.execute(f'SELECT count(*) FROM "{name}"').fetchone()[0]
                    for name in names if TABLE_NAME.fullmatch(name)}
        finally:
            db.close()
    except sqlite3.Error:
        raise ParityError(f"{os.path.basename(path)}: the graph cannot be read as a SQLite file") from None


def real_report(graph, checkout):
    report = {"graph_sha256": file_sha256(graph), "tables": table_counts(graph)}
    index = os.path.join(checkout, ".cache", "graph", "index.sqlite")
    if os.path.isfile(index):
        report["p_index_sha256"] = file_sha256(index)
        report["p_index_tables"] = table_counts(index)
    check_counts_only(report)
    return report


# -- the command -----------------------------------------------------------------------------------------------

def build_parser():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("checkout", help="a checkout of the bible-ontology repository (only read)")
    parser.add_argument("--out", default=DEFAULT_OUT, help="the folder for store-records.json and graph.sqlite")
    parser.add_argument("--graph", help="a graph.sqlite of a real export: print its counts and hashes only")
    parser.add_argument("--commit", default=P_COMMIT, help="the commit of the checkout that the records are for")
    parser.add_argument("--no-commit-check", action="store_true", help="do not read the commit of the checkout")
    return parser


def inside(path, folder):
    path, folder = os.path.realpath(path), os.path.realpath(folder)
    try:
        return os.path.commonpath([path, folder]) == folder
    except ValueError:  # another drive
        return False


def atomic_write(path, content):
    temporary = path + ".part"
    with open(temporary, "wb") as handle:
        handle.write(content)
    os.replace(temporary, path)


def run(args):
    checkout = os.path.abspath(args.checkout)
    out = os.path.abspath(args.out)
    if not os.path.isdir(checkout):
        raise UsageError(f"{checkout}: the checkout is not a folder; the module graph_store cannot be found")
    if inside(out, checkout):
        raise UsageError(f"{out}: the output is inside the checkout, which is only read")
    if not args.no_commit_check:
        check_commit(checkout, args.commit)
    data = cases.invented_data()
    words = vocabulary(data)
    with tempfile.TemporaryDirectory() as folder, p_module(checkout) as module:
        records = run_cases(module, data, folder, checkout)
        check_invented([record["result"] for record in records], words)
        graph = export_invented_graph(folder, data)
        with open(graph, "rb") as handle:
            graph_bytes = handle.read()
        counts = table_counts(graph)
        if "claim" not in counts:
            raise ParityError("the exported graph has no claim table")
        count = counts["claim"]
    order = cases.claim_order(data)
    if len(order) != count:
        raise ParityError(f"the claim order has {len(order)} claims but the exported graph has {count}")
    report = real_report(os.path.abspath(args.graph), checkout) if args.graph else None
    content = encode(records, data)
    os.makedirs(out, exist_ok=True)
    atomic_write(os.path.join(out, "store-records.json"), content)
    atomic_write(os.path.join(out, "graph.sqlite"), graph_bytes)
    print(f"store-records.json: {len(records)} calls, {len(content)} bytes, sha256 {hashlib.sha256(content).hexdigest()}",
          file=sys.stderr)
    if report is not None:
        print(json.dumps(report, indent=1, sort_keys=True))


def main(argv=None):
    args = build_parser().parse_args(argv)
    try:
        run(args)
    except UsageError as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 2
    except (ParityError, export_graph.ExportError, OSError, sqlite3.Error) as error:
        print(f"ERROR: {error}. Nothing was written.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
