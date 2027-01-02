"""Tests of scripts/record_store_parity.py (TASK-178). Invented data only; no Bible text is used.

The tests do not need a `bible-ontology` checkout: a tiny stub of P's `GraphStore` stands in for it. The tests that
run the real P are skipped unless a checkout is named in the BIBLE_ONTOLOGY_CHECKOUT environment variable.
"""

import contextlib
import hashlib
import io
import json
import os
import sqlite3
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

from fixtures import ROOT

sys.path.insert(0, os.path.join(ROOT, "scripts"))
sys.path.insert(0, os.path.join(ROOT, "tests"))

import record_store_parity as parity  # noqa: E402
from graph_parity import cases  # noqa: E402

CHECKOUT = os.environ.get("BIBLE_ONTOLOGY_CHECKOUT", "")
COMMITTED = Path(ROOT) / "app" / "src" / "test" / "resources" / "graph-parity"

STUB = textwrap.dedent('''
    """A stand-in for P's graph store: every method answers from a fixed rule, no database is read."""
    import dataclasses
    import json
    import sqlite3
    from pathlib import Path

    VERSION = 3
    REPLY = Path(__file__).with_name("reply.json")


    @dataclasses.dataclass(frozen=True)
    class Edge:
        subject: str
        predicate: str
        object: str


    class GraphStoreError(Exception):
        pass


    class GraphStore:
        def __init__(self, db):
            self.db = sqlite3.connect(f"{Path(db).resolve().as_uri()}?mode=ro", uri=True)

        def close(self):
            self.db.close()
''')
METHOD_BODY = """
    def {name}(self, *args, **kwargs):
        return json.loads(REPLY.read_text(encoding="utf-8"))["{name}"]
"""


def make_stub(folder, reply=None):
    """A fake checkout whose `GraphStore` has every method of P that the recorder calls."""
    package = Path(folder) / "src" / "bible_ontology"
    package.mkdir(parents=True)
    (package / "__init__.py").write_text("", encoding="utf-8")
    body = STUB + "".join(METHOD_BODY.format(name=name) for name in cases.METHODS)
    (package / "graph_store.py").write_text(body, encoding="utf-8")
    replies = {name: [] for name in cases.METHODS}
    replies.update(reply or {})
    (package / "reply.json").write_text(json.dumps(replies), encoding="utf-8")
    return Path(folder)


def run_main(argv):
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        code = parity.main(argv)
    return code, out.getvalue(), err.getvalue()


class StubCase(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.tmp = Path(self._tmp.name)
        self.checkout = make_stub(self.tmp / "p")
        self.out = self.tmp / "out"

    def argv(self, *extra):
        return [str(self.checkout), "--out", str(self.out), "--no-commit-check", *extra]


class CaseListTests(unittest.TestCase):
    def test_every_public_method_of_p_has_a_case(self):
        self.assertEqual(set(cases.METHODS), {c.method for c in cases.CASES})

    def test_cases_cover_the_named_situations(self):
        text = json.dumps([[c.method, c.args] for c in cases.CASES], ensure_ascii=True)
        for needle in ("999", "1001999", "Ad\\u00e1n", "AD\\u00c1N", "PE\\u00d1A", "\\ufb01", "\\u00e6on", "STRA\\u00dfE", "%", "_"):
            self.assertIn(needle, text)
        limits = {c.args["limit"] for c in cases.CASES if "limit" in c.args}
        self.assertTrue({0, 1, 100} <= limits, limits)
        self.assertTrue(any(c.method == "find_labels" and c.args.get("kinds") for c in cases.CASES))
        self.assertTrue(any(c.method == "claims_to_object" and c.args.get("inside") for c in cases.CASES))
        self.assertTrue(any(c.method == "claims_to_range" and c.args["from_ordinal"] > c.args["to_ordinal"]
                            for c in cases.CASES))

    def test_the_invented_data_exports_without_a_stop(self):
        with tempfile.TemporaryDirectory() as tmp:
            graph = parity.export_invented_graph(Path(tmp), cases.invented_data())
            db = sqlite3.connect(graph)
            self.assertGreater(db.execute("SELECT count(*) FROM claim").fetchone()[0], 50)
            db.close()

    def test_the_claim_order_is_the_ranking_of_the_kept_claims(self):
        with tempfile.TemporaryDirectory() as tmp:
            graph = parity.export_invented_graph(Path(tmp), cases.invented_data())
            db = sqlite3.connect(graph)
            count = db.execute("SELECT count(*) FROM claim").fetchone()[0]
            db.close()
        order = cases.claim_order(cases.invented_data())
        self.assertEqual(len(order), count)
        self.assertEqual(order, sorted(order, key=lambda iri: iri.encode("utf-8")))


class RecordTests(StubCase):
    def test_it_writes_the_records_and_the_graph(self):
        code, out, err = run_main(self.argv())
        self.assertEqual(code, 0, err)
        self.assertTrue((self.out / "store-records.json").is_file())
        self.assertTrue((self.out / "graph.sqlite").is_file())
        data = json.loads((self.out / "store-records.json").read_text(encoding="utf-8"))
        self.assertEqual([r["method"] for r in data["records"]], [c.method for c in cases.CASES])
        self.assertEqual([r["args"] for r in data["records"]], [c.args for c in cases.CASES])
        self.assertIn("claim_order", data)

    def test_the_bytes_are_the_same_on_a_rerun(self):
        run_main(self.argv())
        first = (self.out / "store-records.json").read_bytes()
        other = self.tmp / "again"
        code, _, err = run_main([str(self.checkout), "--out", str(other), "--no-commit-check"])
        self.assertEqual(code, 0, err)
        self.assertEqual(first, (other / "store-records.json").read_bytes())
        self.assertNotIn(b"\r", first)
        self.assertTrue(first.endswith(b"\n"))

    def test_a_result_with_a_string_that_is_not_in_the_invented_data_is_refused(self):
        sentence = "In the beginning a long sentence that looks like the text of a verse of the Bible " * 2
        make_stub(self.tmp / "bad", {"label": sentence})
        out = self.tmp / "bad-out"
        code, _, err = run_main([str(self.tmp / "bad"), "--out", str(out), "--no-commit-check"])
        self.assertEqual(code, 1)
        self.assertIn("not in the invented data", err)
        self.assertFalse((out / "store-records.json").exists())
        self.assertNotIn(sentence[:30], err)

    def test_the_vocabulary_check_accepts_the_invented_strings_only(self):
        words = parity.vocabulary(cases.invented_data())
        parity.check_invented({"a": [next(iter(words))]}, words)
        with self.assertRaises(parity.ParityError):
            parity.check_invented({"a": ["a string nobody invented"]}, words)
        with self.assertRaises(parity.ParityError):
            parity.check_invented({"a": {"nested": [["x" * 500]]}}, words)

    def test_a_missing_method_of_p_is_reported(self):
        path = self.checkout / "src" / "bible_ontology" / "graph_store.py"
        path.write_text(path.read_text(encoding="utf-8").replace("def find_labels", "def renamed"), encoding="utf-8")
        code, _, err = run_main(self.argv())
        self.assertEqual(code, 2)
        self.assertIn("find_labels", err)

    def test_a_folder_without_p_is_refused(self):
        code, _, err = run_main([str(self.tmp / "nothing"), "--out", str(self.out), "--no-commit-check"])
        self.assertEqual(code, 2)
        self.assertIn("graph_store", err)

    def test_the_output_inside_the_checkout_is_refused(self):
        code, _, err = run_main([str(self.checkout), "--out", str(self.checkout / "x"), "--no-commit-check"])
        self.assertEqual(code, 2)
        self.assertIn("inside", err)
        self.assertFalse((self.checkout / "x").exists())

    def test_the_commit_is_checked_unless_the_check_is_turned_off(self):
        code, _, err = run_main([str(self.checkout), "--out", str(self.out)])
        self.assertEqual(code, 2)
        self.assertIn("commit", err)
        self.assertFalse(self.out.exists())

    def test_the_modules_of_p_are_not_left_loaded(self):
        run_main(self.argv())
        self.assertFalse([m for m in sys.modules if m.startswith("bible_ontology")])


class RealGraphTests(StubCase):
    def make_graph(self):
        with tempfile.TemporaryDirectory() as tmp:
            graph = parity.export_invented_graph(Path(tmp), cases.invented_data())
            target = self.tmp / "real" / "graph.sqlite"
            target.parent.mkdir()
            target.write_bytes(Path(graph).read_bytes())
        return target

    def test_the_report_holds_counts_and_hashes_only(self):
        graph = self.make_graph()
        code, out, err = run_main(self.argv("--graph", str(graph)))
        self.assertEqual(code, 0, err)
        report = json.loads(out)
        self.assertEqual(report["graph_sha256"], hashlib.sha256(graph.read_bytes()).hexdigest())
        self.assertGreater(report["tables"]["claim"], 0)

        def leaves(value):
            if isinstance(value, dict):
                for key, item in value.items():
                    yield key
                    yield from leaves(item)
            elif isinstance(value, list):
                for item in value:
                    yield from leaves(item)
            else:
                yield value

        for leaf in leaves(report):
            self.assertTrue(isinstance(leaf, (int, bool)) or isinstance(leaf, str), leaf)
        parity.check_counts_only(report)

    def test_the_report_checker_refuses_text(self):
        with self.assertRaises(parity.ParityError):
            parity.check_counts_only({"tables": {"label": "Adan"}})
        with self.assertRaises(parity.ParityError):
            parity.check_counts_only({"note": 3})
        with self.assertRaises(parity.ParityError):
            parity.check_counts_only({"graph_sha256": "abc"})

    def test_the_report_never_holds_a_label_of_the_graph(self):
        graph = self.make_graph()
        code, out, _ = run_main(self.argv("--graph", str(graph)))
        self.assertEqual(code, 0)
        for label in ("Faith", "Love", "Adam", "Hope"):
            self.assertNotIn(label, out)

    def test_a_graph_that_is_not_sqlite_is_refused(self):
        bad = self.tmp / "bad.sqlite"
        bad.write_bytes(b"not a database")
        code, _, err = run_main(self.argv("--graph", str(bad)))
        self.assertEqual(code, 1)
        self.assertIn("graph", err)


@unittest.skipUnless(CHECKOUT and os.path.isdir(CHECKOUT), "BIBLE_ONTOLOGY_CHECKOUT is not set")
class RealPTests(unittest.TestCase):
    def test_the_committed_records_are_what_p_gives(self):
        with tempfile.TemporaryDirectory() as tmp:
            code, _, err = run_main([CHECKOUT, "--out", tmp])
            self.assertEqual(code, 0, err)
            self.assertEqual((Path(tmp) / "store-records.json").read_bytes(), (COMMITTED / "store-records.json").read_bytes())


class CommittedFilesTests(unittest.TestCase):
    def test_the_committed_records_hold_only_invented_strings(self):
        path = COMMITTED / "store-records.json"
        self.assertTrue(path.is_file(), "run scripts/record_store_parity.py")
        data = json.loads(path.read_text(encoding="utf-8"))
        parity.check_invented([r["result"] for r in data["records"]], parity.vocabulary(cases.invented_data()))
        parity.check_invented(data["claim_order"], parity.vocabulary(cases.invented_data()))
        self.assertEqual({r["method"] for r in data["records"]}, set(cases.METHODS))

    def test_the_committed_graph_is_the_graph_of_the_invented_data(self):
        graph = COMMITTED / "graph.sqlite"
        self.assertTrue(graph.is_file())
        db = sqlite3.connect(f"{graph.as_uri()}?mode=ro", uri=True)
        try:
            self.assertEqual(db.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0], "1.0")
            self.assertEqual(db.execute("SELECT value FROM meta WHERE key='release'").fetchone()[0], "graph-parity")
        finally:
            db.close()


if __name__ == "__main__":
    unittest.main()
