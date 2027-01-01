import contextlib
import hashlib
import io
import sqlite3
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "scripts"))

import compare_graph_numbering as cgn  # noqa: E402

BO = "https://example.org/ns#"
# Invented words only: no Bible text.
OLD = {
    1001001: "Uno dos tres",
    1001002: "cuatro cinco seis siete ocho nueve diez",
    40001001: "Perro gato casa",
    40001002: "mesa silla Zorobel",
}


def verses(texts):
    return {o: cgn.words(text) for o, text in texts.items()}


def write_version(folder, name, texts):
    rows = ["Invented version", "", '"Verse ID","Book Name","Book Number","Chapter","Verse","Text"']
    rows += [f'"{n}","Libro","{o // 1000000}","{o // 1000 % 1000}","{o % 1000}","{text}"'
             for n, (o, text) in enumerate(texts.items(), 1)]
    (folder / f"{name}.csv").write_text("\n".join(rows), encoding="utf-8", newline="")


def write_graph(path):
    graph = sqlite3.connect(path)
    graph.execute("CREATE TABLE passage (iri, from_ordinal, to_ordinal, shard)")
    graph.execute("CREATE TABLE claim (subject, object, kind, predicate)")
    graph.execute("CREATE TABLE label (iri, text)")
    graph.executemany("INSERT INTO passage VALUES (?, ?, ?, ?)", [
        ("p/GEN.1.1", 1001001, 1001001, "nave/p.ttl"),
        ("p/GEN.1.9", 1001009, 1001009, "nave/p.ttl"),
        ("p/GEN.1.7", 1001007, 1001007, "tvtms/p.ttl"),
        ("p/GEN.1.1-GEN.1.999", 1001001, 1001999, "nave/p.ttl"),
        ("p/MAT.1.1-MAT.1.5", 40001001, 40001005, "topic-scores/p.ttl"),
        ("p/MAT.1.1", 40001001, 40001001, "tipnr/p.ttl"),
        ("p/GEN.1.8", 1001008, 1001008, "tvtms/p.ttl"),
        ("p/GEN.1.8-GEN.1.9", 1001008, 1001009, "tvtms/p.ttl"),
    ])
    graph.executemany("INSERT INTO claim VALUES (?, ?, ?, ?)", [
        ("p/GEN.1.1", "p/GEN.1.7", "AlignmentClaim", BO + "alignsTo"),
        ("e/1", "f/1", "Claim", BO + "hasForm"),
        ("f/1", "p/MAT.1.1", "Claim", BO + "occursIn"),
    ])
    graph.execute("INSERT INTO label VALUES ('e/1', 'Zorobabel')")
    graph.commit()
    graph.close()

def write_sides_graph(path):
    """Five single verses that the invented versions lack, with the alignment claims that classify them."""
    graph = sqlite3.connect(path)
    graph.execute("CREATE TABLE passage (iri, from_ordinal, to_ordinal, shard)")
    graph.execute("CREATE TABLE claim (subject, object, kind, predicate)")
    graph.execute("CREATE TABLE label (iri, text)")
    graph.executemany("INSERT INTO passage VALUES (?, ?, ?, ?)", [
        ("p/only-object", 1001003, 1001003, "tvtms/p.ttl"),
        ("p/mixed-source", 1001004, 1001004, "nave/p.ttl"),
        ("p/mixed-source", 1001004, 1001004, "tvtms/p.ttl"),
        ("p/both-sides", 1001005, 1001005, "tvtms/p.ttl"),
        ("p/only-subject", 1001006, 1001006, "tvtms/p.ttl"),
    ])
    graph.executemany("INSERT INTO claim VALUES (?, ?, 'AlignmentClaim', ?)", [
        ("p/only-subject", "p/only-object", BO + "alignsTo"),
        ("p/only-subject", "p/mixed-source", BO + "alignsTo"),
        ("p/only-subject", "p/both-sides", BO + "alignsTo"),
        ("p/both-sides", "p/only-object", BO + "alignsTo"),
    ])
    graph.commit()
    graph.close()


def run_report(folder):
    out = io.TextIOWrapper(io.BytesIO(), encoding="utf-8")
    with contextlib.redirect_stdout(out):
        code = cgn.main(["--graph", str(folder / "index.sqlite"), "--bible", str(folder)])
    out.seek(0)
    return code, out.read()


class CompareGraphNumberingTest(unittest.TestCase):
    def test_missing_ignores_the_chapter_end_and_earlier_books(self):
        found = cgn.missing([1001001, 1001009, 1001999, 40001009], verses(OLD))
        self.assertEqual(found, [1001009, 40001009])
        self.assertEqual(cgn.missing([1001009, 40001009], verses(OLD), 40), [40001009])

    def test_a_moved_break_is_found_in_both_directions(self):
        new = dict(OLD)
        new[1001001] = "Uno dos tres cuatro cinco seis"
        new[1001002] = "siete ocho nueve diez"
        self.assertEqual(cgn.moved_boundaries(verses(OLD), verses(new)), [(1001001, "longer", 3)])
        self.assertEqual(cgn.moved_boundaries(verses(new), verses(OLD)), [(1001001, "shorter", 3)])

    def test_repeated_wording_is_not_a_moved_break(self):
        first = verses({1001001: "a b c d", 1001002: "a b c e"})
        second = verses({1001001: "x a b c", 1001002: "a b c e"})
        self.assertEqual(cgn.moved_boundaries(first, second), [])

    def test_a_name_in_the_neighbouring_verse_is_reported(self):
        self.assertEqual(cgn.shifted_names({"Zorobel": {40001001}}, verses(OLD)), (0, 0, {40001001: ["Zorobel"]}))
        self.assertEqual(cgn.shifted_names({"Zorobel": {40001002}}, verses(OLD)), (1, 0, {}))

    def test_a_name_that_moved_between_versions_is_reported_and_a_common_word_is_not(self):
        first = verses({1001001: "uno Zorobel Entonces", 1001002: "dos entonces"})
        second = verses({1001001: "uno", 1001002: "dos Zorobel Entonces"})
        self.assertEqual(cgn.moved_names(first, second), [1001001])
        self.assertEqual(cgn.moved_names(verses({1001001: "Entonces", 1001002: "entonces"}),
                                         verses({1001001: "uno", 1001002: "Entonces"})), [])

    def test_only_the_english_column_of_the_condensed_part_is_read(self):
        lines = ["TEST\tGen.9:9=Last", "#DataStart(Condensed)\t", "$Gen.1\tEnglish KJV\tHebrew",
                 "TEST: If...\tGen.1:2=Last\tGen.1:3=Last", "#DataEnd(Condensed)", "TEST\tGen.2:2=Last"]
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "tvtms.txt"
            path.write_text("\n".join(lines), encoding="utf-8", newline="")
            self.assertEqual(cgn.english_last_verse_tests(path), {1001: 2})

    def test_the_report_counts_and_prints_no_verse_text(self):
        with tempfile.TemporaryDirectory() as name:
            folder = Path(name)
            for version in cgn.VERSIONS:
                write_version(folder, version, {o: t for o, t in OLD.items() if version != "rv_1858" or o > 40000000})
            write_graph(folder / "index.sqlite")
            out = io.TextIOWrapper(io.BytesIO(), encoding="utf-8")
            with contextlib.redirect_stdout(out):
                code = cgn.main(["--graph", str(folder / "index.sqlite"), "--bible", name])
            out.seek(0)
            text = out.read()
        self.assertEqual(code, 0)
        self.assertIn("rv_1909: 3 of 5 single verses, 1 of them only on the other-tradition side", text)
        self.assertIn("1001009 GEN 1:9 nave\n", text)
        self.assertIn("1001007 GEN 1:7 tvtms (other side)", text)
        # In the TVTMS shard but in no alignment claim: missing, and not on the other side.
        self.assertIn("1001008 GEN 1:8 tvtms\n", text)
        self.assertIn("rv_1909: 2 ranges with a missing end, 0 of them only on the other-tradition side", text)
        self.assertIn("GEN.1.8-GEN.1.9 tvtms\n", text)
        self.assertIn("rv_1858: 0 of 1 single verses", text)
        self.assertIn("MAT.1.1-MAT.1.5 topic-scores", text)
        self.assertIn("alignment claims 1: English side missing in rv_1909 0, other side missing 1", text)
        # The name that section 5 prints is the label of the graph, not the word of the verse.
        self.assertIn("40001001 MAT 1:1: Zorobabel", text)
        printed = {word.lower() for word in cgn.words(text)}
        long_words = {word.lower() for line in OLD.values() for word in cgn.words(line) if len(word) > 3}
        self.assertEqual(len(long_words), 14)
        self.assertEqual(long_words & printed, set())

    def test_a_moved_break_needs_three_words(self):
        first = verses({1001001: "uno dos tres cuatro", 1001002: "cinco seis siete ocho"})
        two = verses({1001001: "uno dos tres cuatro cinco seis", 1001002: "siete ocho"})
        three = verses({1001001: "uno dos tres cuatro cinco seis siete", 1001002: "ocho"})
        self.assertEqual(cgn.moved_boundaries(first, two), [])
        self.assertEqual(cgn.moved_boundaries(first, three), [(1001001, "longer", 3)])

    def test_only_a_tvtms_passage_that_is_an_object_and_never_a_subject_is_the_other_side(self):
        with tempfile.TemporaryDirectory() as name:
            folder = Path(name)
            for version in cgn.VERSIONS:
                write_version(folder, version, OLD)
            write_sides_graph(folder / "index.sqlite")
            code, text = run_report(folder)
        self.assertEqual(code, 0)
        self.assertIn("rv_1909: 4 of 4 single verses, 1 of them only on the other-tradition side", text)
        self.assertIn("1001003 GEN 1:3 tvtms (other side)\n", text)
        # Object of a claim, but from two sources.
        self.assertIn("1001004 GEN 1:4 nave,tvtms\n", text)
        # Subject and object of claims.
        self.assertIn("1001005 GEN 1:5 tvtms\n", text)
        # Subject only.
        self.assertIn("1001006 GEN 1:6 tvtms\n", text)
        self.assertEqual(text.count("(other side)"), 3)

    def test_the_graph_is_opened_read_only_and_left_unchanged(self):
        with tempfile.TemporaryDirectory() as name:
            folder = Path(name)
            for version in cgn.VERSIONS:
                write_version(folder, version, OLD)
            path = folder / "index.sqlite"
            write_graph(path)
            before = (path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest())
            run_report(folder)

            def write_into_the_graph(graph, versions, tvtms=None):
                graph.execute("CREATE TABLE intruder (a)")

            stderr = io.StringIO()
            with mock.patch.object(cgn, "report", write_into_the_graph), contextlib.redirect_stderr(stderr):
                self.assertEqual(cgn.main(["--graph", str(path), "--bible", name]), 2)
            self.assertIn("readonly", stderr.getvalue())
            self.assertEqual((path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest()), before)

    def test_a_missing_file_is_a_setup_error(self):
        with tempfile.TemporaryDirectory() as folder, contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(cgn.main(["--graph", "none", "--bible", folder]), 2)


if __name__ == "__main__":
    unittest.main()
