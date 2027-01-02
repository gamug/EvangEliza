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
import subprocess
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path
from unittest import mock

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
    NS = "https://gamug.github.io/bible-ontology/ns#"


    def read_chainable(ontology):
        """P reads the properties annotated `bo:chainable true`; the stub names two and needs the folder."""
        if not Path(ontology).is_dir():
            raise GraphStoreError(f"{ontology}: no ontology folder")
        return frozenset([NS + "parentOf", NS + "hasSubtopic"])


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

        def chainable(self):
            stamp = self.db.execute("SELECT value FROM meta WHERE key = 'stamp'").fetchone()[0]
            return frozenset(json.loads(stamp)["chainable"])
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
    (Path(folder) / "ontology").mkdir()
    body = STUB + "".join(METHOD_BODY.format(name=name) for name in cases.METHODS if name != "chainable")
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

    def test_the_chainable_result_is_the_set_that_the_ontology_of_p_gives(self):
        code, _, err = run_main(self.argv())
        self.assertEqual(code, 0, err)
        data = json.loads((self.out / "store-records.json").read_text(encoding="utf-8"))
        chainable = [r for r in data["records"] if r["method"] == "chainable"][0]["result"]
        self.assertEqual(chainable, [cases.NS + "hasSubtopic", cases.NS + "parentOf"])

    def test_a_checkout_without_an_ontology_folder_is_refused(self):
        (self.checkout / "ontology").rmdir()
        code, _, err = run_main(self.argv())
        self.assertEqual(code, 2, err)
        self.assertFalse((self.out / "store-records.json").exists())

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
        self.assertNotIn("Faith", err)
        self.assertNotIn("Adam", err)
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
        code, out, err = run_main(self.argv("--graph", str(graph)))
        self.assertEqual(code, 0)
        db = sqlite3.connect(f"{graph.resolve().as_uri()}?mode=ro", uri=True)
        labels = [row[0] for row in db.execute("SELECT text FROM label")] + ["Faith", "Love", "Adam", "Hope"]
        db.close()
        for label in labels:
            self.assertNotIn(label, out)
            self.assertNotIn(label, err)
        json.loads(out)  # standard output is the report and nothing else

    def test_a_graph_that_is_not_sqlite_is_refused(self):
        bad = self.tmp / "bad.sqlite"
        bad.write_bytes(b"not a database")
        code, _, err = run_main(self.argv("--graph", str(bad)))
        self.assertEqual(code, 1)
        self.assertIn("graph", err)


class GitCheckoutTests(StubCase):
    def git(self, *args):
        subprocess.run(["git", "-C", str(self.checkout), "-c", "user.name=t", "-c", "user.email=t@example.org", *args],
                       check=True, capture_output=True)

    def committed(self):
        self.git("init", "-q")
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "stub")
        head = subprocess.run(["git", "-C", str(self.checkout), "rev-parse", "--short=7", "HEAD"],
                              capture_output=True, text=True, check=True).stdout.strip()
        return head

    def test_a_clean_checkout_at_the_named_commit_is_accepted(self):
        head = self.committed()
        code, _, err = run_main([str(self.checkout), "--out", str(self.out), "--commit", head])
        self.assertEqual(code, 0, err)

    def test_another_commit_is_refused(self):
        self.committed()
        code, _, err = run_main([str(self.checkout), "--out", str(self.out), "--commit", "abcdefg"])
        self.assertEqual(code, 2)
        self.assertIn("commit", err)
        self.assertFalse(self.out.exists())

    def test_a_changed_source_file_is_refused(self):
        head = self.committed()
        path = self.checkout / "src" / "bible_ontology" / "graph_store.py"
        path.write_text(path.read_text(encoding="utf-8") + "\n# changed\n", encoding="utf-8")
        code, _, err = run_main([str(self.checkout), "--out", str(self.out), "--commit", head])
        self.assertEqual(code, 2)
        self.assertIn("changed", err)
        self.assertFalse(self.out.exists())


class ErrorResultTests(StubCase):
    def test_an_error_result_that_is_not_expected_is_refused(self):
        path = self.checkout / "src" / "bible_ontology" / "graph_store.py"
        path.write_text(path.read_text(encoding="utf-8").replace(
            "    def counts(self, *args, **kwargs):", "    def counts(self, *args, **kwargs):\n        raise ValueError('x')\n"
            "    def counts_old(self, *args, **kwargs):"), encoding="utf-8")
        code, _, err = run_main(self.argv())
        self.assertEqual(code, 1)
        self.assertIn("counts", err)
        self.assertFalse((self.out / "store-records.json").exists())

    def raising(self, name):
        path = self.checkout / "src" / "bible_ontology" / "graph_store.py"
        path.write_text(path.read_text(encoding="utf-8").replace(
            "    def counts(self, *args, **kwargs):", f"    def counts(self, *args, **kwargs):\n        raise {name}('x')\n"
            "    def counts_old(self, *args, **kwargs):"), encoding="utf-8")

    def run_counts(self, expect):
        self.raising("ValueError")
        only = (cases.Case("counts", {}, expect_error=expect),)
        with mock.patch.object(cases, "CASES", only), tempfile.TemporaryDirectory() as folder:
            with parity.p_module(str(self.checkout)) as module:
                return parity.run_cases(module, cases.invented_data(), folder, str(self.checkout))

    def test_an_expected_error_is_recorded(self):
        self.assertEqual(self.run_counts("ValueError"),
                         [{"method": "counts", "args": {}, "result": {"error": "ValueError"}}])

    def test_another_error_than_the_expected_one_is_refused(self):
        with self.assertRaises(parity.ParityError):
            self.run_counts("TypeError")


class FreshnessTests(unittest.TestCase):
    """The committed files are what the recorder would write now, as far as this needs no checkout of P."""

    @staticmethod
    def table_hashes(path):
        db = sqlite3.connect(f"{Path(path).resolve().as_uri()}?mode=ro", uri=True)
        try:
            result = {}
            for (name,) in db.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name").fetchall():
                rows = db.execute(f'SELECT * FROM "{name}"').fetchall()
                if name == "meta":
                    # the written index has other bytes with another SQLite, so its hash differs too
                    rows = [r for r in rows if r[0] not in ("sqlite_version", "unicode_version", "input.index.sha256")]
                digest = hashlib.sha256()
                for row in sorted(repr(r) for r in rows):
                    digest.update(row.encode("utf-8"))
                result[name] = (len(rows), digest.hexdigest())
            return result
        finally:
            db.close()

    @classmethod
    def differing_tables(cls, first, second):
        one, two = cls.table_hashes(first), cls.table_hashes(second)
        return sorted(name for name in set(one) | set(two) if one.get(name) != two.get(name))

    def test_the_committed_graph_has_the_tables_the_exporter_makes_now(self):
        with tempfile.TemporaryDirectory() as tmp:
            fresh = parity.export_invented_graph(Path(tmp), cases.invented_data())
            self.assertEqual(self.differing_tables(COMMITTED / "graph.sqlite", fresh), [],
                             "these tables differ from the committed graph: run scripts/record_store_parity.py")

    def changed_copy(self, tmp, sql):
        copy = Path(tmp) / "copy.sqlite"
        copy.write_bytes((COMMITTED / "graph.sqlite").read_bytes())
        db = sqlite3.connect(copy)
        db.execute(sql)
        db.commit()
        db.close()
        return copy

    def test_the_hash_of_the_input_index_does_not_count_because_it_depends_on_the_sqlite_version(self):
        with tempfile.TemporaryDirectory() as tmp:
            copy = self.changed_copy(tmp, "UPDATE meta SET value = 'x' WHERE key IN "
                                          "('input.index.sha256', 'sqlite_version', 'unicode_version')")
            self.assertEqual(self.differing_tables(COMMITTED / "graph.sqlite", copy), [])

    def test_a_changed_row_is_named_by_its_table(self):
        with tempfile.TemporaryDirectory() as tmp:
            copy = self.changed_copy(tmp, "UPDATE label SET text = text || 'x' WHERE rowid = 1")
            self.assertEqual(self.differing_tables(COMMITTED / "graph.sqlite", copy), ["label"])
            copy = self.changed_copy(tmp, "UPDATE meta SET value = 'x' WHERE key = 'release'")
            self.assertEqual(self.differing_tables(COMMITTED / "graph.sqlite", copy), ["meta"])

    def test_the_committed_calls_are_the_case_list(self):
        data = json.loads((COMMITTED / "store-records.json").read_text(encoding="utf-8"))
        self.assertEqual([(r["method"], r["args"]) for r in data["records"]],
                         [(c.method, json.loads(json.dumps(c.args))) for c in cases.CASES])

    def test_the_committed_claim_order_is_the_order_of_now(self):
        data = json.loads((COMMITTED / "store-records.json").read_text(encoding="utf-8"))
        self.assertEqual(data["claim_order"], cases.claim_order(cases.invented_data()))


class ClaimIdTests(unittest.TestCase):
    def test_claim_k_is_the_kth_iri_of_the_claim_order(self):
        from graph_export import plan, schema
        data = cases.invented_data()
        by_iri = {row["iri"]: row for row in data["claim"]}
        order = cases.claim_order(data)
        with tempfile.TemporaryDirectory() as tmp:
            db = sqlite3.connect(parity.export_invented_graph(Path(tmp), data))
            try:
                names = {}
                for ident, kind, tail in db.execute("SELECT id, kind, tail FROM node"):
                    names[ident] = schema.NAMESPACE + tail if kind == "term" else f"{schema.NODE_PREFIX}{kind}/{tail}"
                for ident, first, last in db.execute("SELECT id, from_ordinal, to_ordinal FROM passage"):
                    names[ident] = plan.passage_iri(first, last)
                rows = db.execute("SELECT id, predicate, subject, object FROM claim ORDER BY id").fetchall()
            finally:
                db.close()
        self.assertEqual([row[0] for row in rows], list(range(1, len(order) + 1)))
        for (ident, predicate, subject, obj), iri in zip(rows, order):
            source = by_iri[iri]
            self.assertEqual(schema.PREDICATES[predicate - 1], source["predicate"][len(schema.NAMESPACE):], ident)
            self.assertEqual((names[subject], names[obj]), (source["subject"], source["object"]), ident)


class SharedFactsTests(unittest.TestCase):
    def test_scripts_do_not_import_from_tests(self):
        for path in (Path(ROOT) / "scripts").rglob("*.py"):
            text = path.read_text(encoding="utf-8")
            self.assertNotIn("graph_export_fixtures", text, path)
            self.assertNotIn('"tests"', text, path)


class NewCaseTests(unittest.TestCase):
    def find(self, method, **match):
        return [c for c in cases.CASES if c.method == method and all(c.args.get(k) == v for k, v in match.items())]

    def test_the_gaps_of_round_one_are_covered(self):
        for limit in (0, -5):
            self.assertTrue(self.find("claims_from", limit=limit), limit)
            self.assertTrue(self.find("passages_in", limit=-1 if limit else 0), limit)
        self.assertTrue(self.find("find_labels", kinds=[]))
        for method in ("claims_to_range", "claims_to_object"):
            self.assertTrue(self.find(method, predicates=[]), method)
            self.assertTrue([c for c in self.find(method) if c.args["from_ordinal"] < -2 ** 63], method)
        self.assertTrue(self.find("locations_by_tag", tag="Cap", limit=100))

    def test_the_tied_label_rows_are_in_two_shards(self):
        rows = [r for r in cases.invented_data()["label"] if r["iri"] == cases.GRACE_A]
        self.assertEqual(len(rows), 2)
        self.assertEqual(len({r["shard"] for r in rows}), 2)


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
