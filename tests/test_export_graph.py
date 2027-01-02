"""Tests of scripts/export_graph.py on invented data (TASK-153). No Bible text is used."""

import contextlib
import copy
import hashlib
import io
import json
import os
import shutil
import sqlite3
import subprocess
import sys
import tempfile
import unicodedata
import unittest
from pathlib import Path
from unittest import mock

from fixtures import ROOT
from graph_export_fixtures import (ADAM, ADAM_TOPIC, BASE, EDEN, EVE, FAITH, GEO_LOCATION, HOPE, LOVE, NS,
                                   claim_iri, claim_row, default_data, make_inputs, node, passage, shard, write_index,
                                   write_rows)

sys.path.insert(0, os.path.join(ROOT, "scripts"))

import export_graph as export  # noqa: E402
from graph_export import files  # noqa: E402

SCRIPT = os.path.join(ROOT, "scripts", "export_graph.py")
ADR_PREDICATES = ("alignsTo ancestorOf childOf crossReference descendantOf hasForm hasLocation hasSubtopic "
                  "memberOfTribe occursIn parentOf parentTopic partnerOf relevantTo seeAlso siblingOf topicPassage")
ALL_SOURCES = "cross-references,geocoding,name-match,nave,place-match,tipnr,topic-scores,tvtms"


def run_cli(argv, after_unit=None):
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        code = export.main(argv, after_unit=after_unit)
    return code, out.getvalue(), err.getvalue()


def sha256(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()


class GraphCase(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.tmp = Path(self._tmp.name)
        self.data = default_data()
        self.index, self.rows = make_inputs(self.tmp / "in", self.data)
        self.out = self.tmp / "out"

    def argv(self, out=None, index=None, rows=None, *extra):
        return ["--index", str(index or self.index), "--rows", str(rows or self.rows), "--release", "test-release",
                "--out", str(out or self.out), "--no-bars", *extra]

    def export(self, *extra, **kwargs):
        return run_cli(self.argv(None, None, None, *extra), **kwargs)

    def rebuild(self, data, name="changed"):
        """Write other invented inputs and return the matching arguments."""
        index, rows = make_inputs(self.tmp / name, data)
        return self.argv(self.tmp / f"out-{name}", index, rows)

    def graph(self):
        return sqlite3.connect(f"{(self.out / 'graph.sqlite').as_uri()}?mode=ro", uri=True)

    def query(self, sql, params=()):
        db = self.graph()
        try:
            return db.execute(sql, params).fetchall()
        finally:
            db.close()

    def iri_of(self, graph_id):
        """Rebuild the IRI of a node or a passage from the exported rows, with this test's own rules."""
        node_row = self.query("SELECT kind, tail FROM node WHERE id = ?", (graph_id,))
        if node_row:
            kind, tail = node_row[0]
            return BASE + ("ns#" + tail if kind == "term" else f"id/{kind}/{tail}")
        first, last = self.query("SELECT from_ordinal, to_ordinal FROM passage WHERE id = ?", (graph_id,))[0]
        return passage(ref_of(first, last))

    def id_of(self, iri):
        for (graph_id,) in self.query("SELECT id FROM node UNION SELECT id FROM passage"):
            if self.iri_of(graph_id) == iri:
                return graph_id
        raise AssertionError(f"{iri} is not in the graph")

    def assert_stops(self, data, words):
        argv = self.rebuild(data)
        code, out, err = run_cli(argv)
        self.assertNotEqual(code, 0, out + err)
        self.assertIn(words, err)
        out_dir = Path(argv[argv.index("--out") + 1])
        self.assertFalse((out_dir / "graph.sqlite").exists())
        self.assertFalse((out_dir / "node-texts.jsonl").exists())
        self.assertFalse(out_dir.exists() and any(out_dir.iterdir()), "a stop at a check leaves no file")


BOOKS = (
    "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SNG ISA JER LAM EZK "
    "DAN HOS JOL AMO OBA JON MIC NAM HAB ZEP HAG ZEC MAL MAT MRK LUK JHN ACT ROM 1CO 2CO GAL EPH PHP COL 1TH "
    "2TH 1TI 2TI TIT PHM HEB JAS 1PE 2PE 1JN 2JN 3JN JUD REV"
).split()


def ref_of(first, last):
    """The reference text of an ordinal range, as the tests of this file expect it (few books only)."""

    def one(ordinal):
        return f"{BOOKS[ordinal // 1000000 - 1]}.{ordinal // 1000 % 1000}.{ordinal % 1000}"

    if first // 1000 == last // 1000 and first % 1000 == 1 and last % 1000 == 999:
        return one(first).rsplit(".", 1)[0]
    return one(first) if first == last else f"{one(first)}-{one(last)}"


class SchemaAndContent(GraphCase):
    def test_exports_the_tables_of_schema_1_0(self):
        code, out, err = self.export()
        self.assertEqual(code, 0, out + err)
        tables = {name for (name,) in self.query("SELECT name FROM sqlite_master WHERE type = 'table'")}
        self.assertEqual(tables, {"meta", "node", "passage", "label", "claim", "backing", "edge", "name_match",
                                  "location", "place_match", "place_match_location", "describes", "source"})
        columns = {table: [c[1] for c in self.query(f"PRAGMA table_info({table})")] for table in tables}
        self.assertEqual(columns["claim"], ["id", "predicate", "subject", "object", "votes", "score", "source"])
        self.assertEqual(columns["label"], ["node", "text", "folded"])
        self.assertEqual(columns["name_match"], ["subject", "target", "method", "ambiguous", "candidate_count", "source"])
        self.assertEqual(columns["location"], ["node", "latitude", "longitude", "confidence", "tipnr_tag", "source"])
        self.assertEqual(columns["source"], ["id", "iri", "label", "licence", "attribution", "url"])
        self.assertEqual(self.query("PRAGMA journal_mode"), [("delete",)])

    def test_the_indexes_for_the_queries_of_p(self):
        self.export()
        names = {n for (n,) in self.query("SELECT name FROM sqlite_master WHERE type = 'index' AND sql IS NOT NULL")}
        self.assertEqual(names, {"passage_ordinals", "label_node", "claim_subject", "claim_object", "backing_passage",
                                 "name_match_subject", "name_match_target", "location_tag"})

    def test_the_meta_rows(self):
        self.export()
        meta = dict(self.query("SELECT key, value FROM meta"))
        self.assertEqual(meta["schema_version"], "1.0")
        self.assertEqual(meta["release"], "test-release")
        self.assertEqual(meta["base_iri"], BASE)
        self.assertEqual(meta["sqlite_version"], sqlite3.sqlite_version)
        self.assertEqual(meta["unicode_version"], unicodedata.unidata_version)
        self.assertEqual(meta["sources"], ALL_SOURCES)
        self.assertEqual(meta["input.index.sha256"], sha256(self.index))
        self.assertEqual(meta["input.rows.Topic.sha256"], sha256(self.rows / "Topic.jsonl"))
        self.assertEqual(meta["dropped.nave_wrong_passages"], "2")
        self.assertEqual(meta["dropped.nave_wrong_claims"], "2")
        self.assertEqual(meta["dropped.claims.siblingOf"], "1")
        self.assertEqual(meta["dropped.claims.seeAlso"], "2")
        self.assertEqual(meta["dropped.seealso_without_target"], "1")
        self.assertEqual(meta["dropped.edges.crossReference"], "1")
        self.assertEqual(meta["dropped.markers_read"], "2")
        self.assertEqual(meta["rows.claim"], "10")
        self.assertFalse([key for key in meta if "date" in key or "time" in key])

    def test_predicate_codes_follow_adr_026(self):
        self.assertEqual(" ".join(export.schema.PREDICATES), ADR_PREDICATES)
        self.assertEqual(export.schema.PREDICATE_CODE["topicPassage"], 17)
        self.assertEqual(export.schema.PREDICATE_CODE["alignsTo"], 1)

    def test_ids_rise_with_the_full_iri_in_utf8_bytes(self):
        self.export()
        ids = sorted(i for (i,) in self.query("SELECT id FROM node UNION SELECT id FROM passage"))
        self.assertEqual(ids, list(range(1, 23)))
        iris = [self.iri_of(i).encode("utf-8") for i in ids]
        self.assertEqual(iris, sorted(iris))
        self.assertEqual(len(set(iris)), 22)

    def test_claims_are_ranked_by_claim_iri_and_use_predicate_codes(self):
        self.export()
        rows = self.query("SELECT id, predicate, subject, object, votes, score FROM claim ORDER BY id")
        self.assertEqual([r[0] for r in rows], list(range(1, 11)))
        self.assertEqual([r[1] for r in rows], [17, 17, 4, 14, 6, 10, 7, 11, 12, 1])
        self.assertEqual(rows[2][4], 30)
        self.assertEqual(rows[3][5], 41.5)
        self.assertEqual(self.iri_of(rows[0][2]), FAITH)
        self.assertEqual(self.iri_of(rows[0][3]), passage("GEN.1.2"))
        self.assertEqual(self.iri_of(rows[9][2]), passage("GEN.1.4"))

    def test_sources_are_ranked_by_iri_and_the_credit_words_are_the_approved_ones(self):
        self.export()
        rows = self.query("SELECT id, iri, licence, attribution, url FROM source ORDER BY id")
        self.assertEqual([r[0] for r in rows], list(range(1, 9)))
        self.assertEqual([r[1] for r in rows], sorted(r[1] for r in rows))
        licence = {r[1].rsplit("/", 1)[1]: r[2] for r in rows}
        self.assertEqual(licence["cross-references"], "Creative Commons Attribution License")
        self.assertEqual(licence["topic-scores"], "Creative Commons Attribution License")
        self.assertEqual(licence["nave"], "CC BY 4.0")
        self.assertEqual(licence["tvtms"], "CC BY 4.0")

    def test_backing_edges_and_dropped_claims(self):
        self.export()
        self.assertEqual(len(self.query("SELECT * FROM backing")), 5)
        backing = self.query("SELECT claim, passage FROM backing ORDER BY claim, passage")
        self.assertEqual(backing, sorted(backing))
        pairs = [(claim, self.iri_of(p)) for claim, p in backing]
        self.assertEqual(pairs, [(1, passage("GEN.1.2")), (2, passage("GEN.1")), (3, passage("GEN.1.1-GEN.1.3")),
                                 (4, passage("ROM.12.2")), (6, passage("MAT.1.1"))])
        edges = {(self.iri_of(s), p, self.iri_of(o)) for s, p, o in self.query("SELECT subject, predicate, object FROM edge")}
        codes = export.schema.PREDICATE_CODE
        self.assertEqual(edges, {(FAITH, codes["parentTopic"], LOVE), (FAITH, codes["seeAlso"], LOVE),
                                 (ADAM, codes["siblingOf"], EVE), (ADAM, codes["parentOf"], EVE)})
        predicates = {p for (p,) in self.query("SELECT DISTINCT predicate FROM claim")}
        for name in ("siblingOf", "partnerOf", "seeAlso"):
            self.assertNotIn(codes[name], predicates)

    def test_nodes_kinds_and_terms(self):
        self.export()
        kinds = dict(self.query("SELECT kind, count(*) FROM node GROUP BY kind"))
        self.assertEqual(kinds, {"topic": 3, "person": 2, "form": 1, "searchtopic": 1, "place": 1, "location": 2,
                                 "description": 1, "term": 2})
        self.assertIn(("term", "Topic"), self.query("SELECT kind, tail FROM node"))
        self.assertIn(("description", "Adam%40Gen.1.1/Brief"), self.query("SELECT kind, tail FROM node"))

    def test_passages_and_chapter_ends(self):
        self.export()
        refs = sorted(ref_of(f, t) for f, t in self.query("SELECT from_ordinal, to_ordinal FROM passage"))
        self.assertEqual(refs, sorted(["GEN.1.1", "GEN.1.2", "GEN.1.3", "GEN.1.1-GEN.1.3", "GEN.1", "GEN.1.4", "GEN.1.5",
                                       "ROM.12.2", "MAT.1.1"]))
        self.assertIn((1001001, 1001999), self.query("SELECT from_ordinal, to_ordinal FROM passage"))

    def test_labels_are_deduplicated_and_folded(self):
        self.export()
        rows = {(self.iri_of(n), t, f) for n, t, f in self.query("SELECT node, text, folded FROM label")}
        self.assertEqual(len(rows), 7)
        self.assertIn((ADAM, "Adán", "adan"), rows)
        self.assertIn((EDEN, "Edén", "eden"), rows)
        self.assertIn((FAITH, "Faith", "faith"), rows)

    def test_matches_locations_and_descriptions(self):
        self.export()
        name = self.query("SELECT subject, target, method, ambiguous, candidate_count, source FROM name_match")
        self.assertEqual(len(name), 1)
        self.assertEqual((self.iri_of(name[0][0]), self.iri_of(name[0][1])), (ADAM_TOPIC, ADAM))
        self.assertEqual(name[0][2:5], ("exact-normalised", 0, 1))
        place = self.query("SELECT place, claims, source FROM place_match")
        self.assertEqual((self.iri_of(place[0][0]), place[0][1]), (EDEN, 1))
        links = self.query("SELECT place, location FROM place_match_location")
        self.assertEqual([(self.iri_of(p), self.iri_of(l)) for p, l in links], [(EDEN, GEO_LOCATION)])
        self.assertEqual(len(self.query("SELECT * FROM location")), 2)
        self.assertEqual([self.iri_of(n) for (n,) in self.query("SELECT node FROM location")].count(GEO_LOCATION), 1)
        source_iri = self.query("SELECT iri FROM source WHERE id = ?", (place[0][2],))[0][0]
        self.assertTrue(source_iri.endswith("/place-match"))
        described = self.query("SELECT description, node FROM describes")
        self.assertEqual(self.iri_of(described[0][1]), ADAM)

    def test_place_matches_keep_the_first_five_geocoded_places_only(self):
        for n in range(7):
            geo = node("geocoded-place", f"g{n + 2}")
            self.data["claim"].append(claim_row(f"hh0{n}", None, geo, EDEN, "place-match", kind="PlaceMatch",
                                                ambiguous=0, method="name-match", candidate_count=1))
            self.data["location"].append({"iri": node("location", f"openbible-g{n + 2}-1"), "latitude": 1.0,
                                          "longitude": 2.0, "confidence": 0.1, "tipnr_tag": None,
                                          "shard": shard("geocoding", "location")})
        argv = self.rebuild(self.data)
        self.assertEqual(run_cli(argv)[0], 0)
        out = Path(argv[argv.index("--out") + 1])
        db = sqlite3.connect(out / "graph.sqlite")
        self.assertEqual(db.execute("SELECT claims FROM place_match").fetchall(), [(5,)])
        self.assertEqual(db.execute("SELECT count(*) FROM place_match_location").fetchone(), (5,))
        db.close()

    def test_a_place_match_of_another_method_is_not_used_and_is_counted(self):
        self.data["claim"].append(claim_row("hh99", None, node("geocoded-place", "g9"), EDEN, "place-match",
                                            kind="PlaceMatch", ambiguous=0, method="ai", candidate_count=1))
        argv = self.rebuild(self.data)
        self.assertEqual(run_cli(argv)[0], 0)
        db = sqlite3.connect(Path(argv[argv.index("--out") + 1]) / "graph.sqlite")
        self.assertEqual(dict(db.execute("SELECT key, value FROM meta"))["dropped.place_matches_not_used"], "1")
        self.assertEqual(db.execute("SELECT claims FROM place_match").fetchall(), [(1,)])
        db.close()


class NodeTexts(GraphCase):
    def read(self, path=None):
        raw = (path or self.out / "node-texts.jsonl").read_bytes()
        return raw, [json.loads(line) for line in raw.decode("utf-8").split("\n") if line]

    def test_content_and_order(self):
        self.export()
        raw, rows = self.read()
        self.assertNotIn(b"\r", raw)
        self.assertTrue(raw.endswith(b"\n"))
        self.assertEqual([r["class"] for r in rows],
                         ["AiDescription", "SearchTopic", "TBox", "TBox", "Topic", "Topic", "Topic"])
        self.assertEqual([sorted(r) for r in rows][0], ["class", "id", "text"])
        ids = [r["id"] for r in rows]
        for first, second in zip(rows, rows[1:]):
            if first["class"] == second["class"]:
                self.assertLess(first["id"], second["id"])
        expected = {self.iri_of(r["id"]): r["text"] for r in rows}
        self.assertEqual(expected[FAITH], "Faith")
        self.assertEqual(expected[NS + "Topic"], "Topic. An invented class comment.")
        self.assertEqual(len(ids), 7)

    def test_a_rerun_gives_the_same_bytes(self):
        self.export()
        first = (self.out / "node-texts.jsonl").read_bytes()
        code, _, _ = run_cli(self.argv(self.tmp / "other"))
        self.assertEqual(code, 0)
        self.assertEqual((self.tmp / "other" / "node-texts.jsonl").read_bytes(), first)

    def test_a_text_whose_node_is_not_in_the_graph_stops_and_names_only_the_iri(self):
        self.data["rows"]["Topic"].append((node("topic", "ORPHAN"), "Orphan wording"))
        argv = self.rebuild(self.data)
        code, out, err = run_cli(argv)
        self.assertEqual(code, 1)
        self.assertIn(node("topic", "ORPHAN"), err)
        self.assertNotIn("Orphan wording", err)
        self.assertFalse(Path(argv[argv.index("--out") + 1]).exists())

    def test_a_line_separator_inside_a_text_does_not_split_the_row(self):
        self.data["rows"]["Topic"][0] = (FAITH, "Faith\u2028and more")
        argv = self.rebuild(self.data)
        self.assertEqual(run_cli(argv)[0], 0)
        out = Path(argv[argv.index("--out") + 1])
        texts = [json.loads(line)["text"] for line in (out / "node-texts.jsonl").read_text("utf-8").split("\n") if line]
        self.assertIn("Faith\u2028and more", texts)

    def test_a_class_file_may_be_missing(self):
        (self.rows / "SearchTopic.jsonl").unlink()
        code, out, err = self.export()
        self.assertEqual(code, 0, err)
        classes = {json.loads(line)["class"] for line in (self.out / "node-texts.jsonl").read_text("utf-8").splitlines()}
        self.assertNotIn("SearchTopic", classes)

    def test_a_row_with_another_class_or_an_empty_text_stops(self):
        path = self.rows / "Topic.jsonl"
        lines = path.read_text("utf-8").splitlines()
        bad = json.loads(lines[0])
        bad["text"] = ""
        path.write_text("\n".join([json.dumps(bad)] + lines[1:]) + "\n", encoding="utf-8")
        code, _, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("text", err)


class StopChecks(GraphCase):
    def test_a_passage_across_two_books_stops(self):
        self.data["passage"].append({"iri": passage("GEN.50.26-EXO.1.1"), "from_ordinal": 1050026, "to_ordinal": 2001001,
                                     "shard": shard("tipnr", "passage")})
        self.assert_stops(self.data, "crosses")

    def test_a_rebuilt_iri_that_differs_stops(self):
        self.data["passage"].append({"iri": passage("GEN.1.9"), "from_ordinal": 1001008, "to_ordinal": 1001008,
                                     "shard": shard("tipnr", "passage")})
        self.assert_stops(self.data, "rebuilt")

    def test_an_end_verse_of_999_with_a_start_verse_other_than_1_stops(self):
        self.data["passage"].append({"iri": passage("GEN.1.5-GEN.1.999"), "from_ordinal": 1001005,
                                     "to_ordinal": 1001999, "shard": shard("tipnr", "passage")})
        self.assert_stops(self.data, "999")

    def test_two_shards_that_give_a_passage_other_ordinals_stop(self):
        self.data["passage"].append({"iri": passage("GEN.1.2"), "from_ordinal": 1001003, "to_ordinal": 1001003,
                                     "shard": shard("tipnr", "passage")})
        self.assert_stops(self.data, "GEN.1.2")

    def test_conflicting_claim_rows_stop(self):
        other = copy.deepcopy(self.data["claim"][0])
        other.update(votes=99, shard=shard("nave", "other"))
        self.data["claim"].append(other)
        self.assert_stops(self.data, "conflicting")

    def test_the_same_claim_in_two_shards_is_one_claim(self):
        other = copy.deepcopy(self.data["claim"][0])
        other["shard"] = shard("nave", "other")
        self.data["claim"].append(other)
        argv = self.rebuild(self.data)
        self.assertEqual(run_cli(argv)[0], 0)
        db = sqlite3.connect(Path(argv[argv.index("--out") + 1]) / "graph.sqlite")
        self.assertEqual(db.execute("SELECT count(*) FROM claim").fetchone(), (10,))
        db.close()

    def test_a_label_on_a_passage_stops(self):
        self.data["label"].append({"iri": passage("GEN.1.2"), "text": "Invented", "shard": shard("nave", "label")})
        self.assert_stops(self.data, "labelled")

    def test_an_unknown_predicate_stops(self):
        self.data["claim"].append(claim_row("zz01", "invented", FAITH, LOVE, "nave"))
        self.assert_stops(self.data, "predicate")

    def test_a_predicate_outside_the_namespace_stops(self):
        row = claim_row("zz01", "x", FAITH, LOVE, "nave")
        row["predicate"] = "http://example.org/x"
        self.data["claim"].append(row)
        self.assert_stops(self.data, "predicate")

    def test_a_claim_without_a_predicate_stops(self):
        self.data["claim"].append(claim_row("zz01", None, FAITH, LOVE, "nave"))
        self.assert_stops(self.data, "predicate")

    def test_an_unknown_predicate_in_an_edge_stops(self):
        self.data["edge"].append({"subject": FAITH, "predicate": NS + "invented", "object": LOVE, "shard": shard("nave")})
        self.assert_stops(self.data, "predicate")

    def test_a_claim_object_that_is_not_a_passage_of_the_graph_stops(self):
        self.data["claim"].append(claim_row("zz01", "topicPassage", FAITH, passage("GEN.9.9"), "nave"))
        self.assert_stops(self.data, "dangling")

    def test_a_backing_passage_that_is_not_in_the_graph_stops(self):
        self.data["backed"].append({"claim": claim_iri("aa01"), "passage": passage("GEN.9.9"), "shard": shard("nave")})
        self.assert_stops(self.data, "dangling")

    def test_a_backing_of_a_claim_that_is_not_in_the_graph_stops(self):
        self.data["backed"].append({"claim": claim_iri("nope"), "passage": passage("GEN.1.2"), "shard": shard("nave")})
        self.assert_stops(self.data, "dangling")

    def test_a_claim_with_a_source_that_has_no_credit_stops(self):
        row = claim_row("zz01", "topicPassage", FAITH, passage("GEN.1.2"), "nave")
        row["source"] = node("source", "unknown")
        self.data["claim"].append(row)
        self.assert_stops(self.data, "dangling")

    def test_a_claim_of_a_kind_that_is_not_known_stops(self):
        self.data["claim"].append(claim_row("zz01", "topicPassage", FAITH, passage("GEN.1.2"), "nave", kind="Odd"))
        self.assert_stops(self.data, "kind")

    def test_conflicting_locations_stop(self):
        self.data["location"].append({"iri": GEO_LOCATION, "latitude": 1.0, "longitude": 2.0, "confidence": 0.5,
                                      "tipnr_tag": None, "shard": shard("tipnr", "location")})
        self.assert_stops(self.data, "conflicting")

    def test_an_iri_outside_the_base_stops(self):
        self.data["label"].append({"iri": "http://example.org/other", "text": "Invented", "shard": shard("nave", "label")})
        self.assert_stops(self.data, "rebuilt")

    def test_an_empty_list_of_sources_stops(self):
        code, _, err = self.export("--sources", "")
        self.assertEqual(code, 1)
        self.assertIn("source", err)


class AllowedSources(GraphCase):
    def test_a_source_that_is_not_listed_leaves_nothing_and_is_counted(self):
        sources = ALL_SOURCES.replace("nave,", "")
        code, out, err = self.export("--sources", sources)
        self.assertEqual(code, 0, err)
        meta = dict(self.query("SELECT key, value FROM meta"))
        self.assertEqual(meta["sources"], "cross-references,geocoding,place-match,tipnr,topic-scores,tvtms")
        keys = {iri.rsplit("/", 1)[1] for (iri,) in self.query("SELECT iri FROM source")}
        self.assertEqual(keys, set(meta["sources"].split(",")))
        self.assertEqual(self.query("SELECT count(*) FROM name_match"), [(0,)])
        found = {self.iri_of(n) for (n,) in self.query("SELECT id FROM node")}
        self.assertFalse({FAITH, LOVE, ADAM_TOPIC} & found)
        self.assertEqual(self.query("SELECT count(*) FROM describes"), [(1,)])
        claims = {self.iri_of(s) for (s,) in self.query("SELECT subject FROM claim")}
        self.assertNotIn(FAITH, claims)
        self.assertGreater(int(meta["dropped.left_out.nave"]), 0)
        self.assertGreater(int(meta["dropped.left_out.name-match"]), 0)
        classes = {json.loads(line)["class"] for line in (self.out / "node-texts.jsonl").read_text("utf-8").splitlines()}
        self.assertNotIn("Topic", classes)
        self.assertIn("SearchTopic", classes)
        self.assertEqual(meta["dropped.texts_of_left_out_sources"], "3")
        self.assertNotIn("dropped.texts_without_node", meta)

    def test_a_text_is_skipped_only_when_its_node_is_in_rows_of_left_out_sources(self):
        code, _, err = self.export("--sources", ALL_SOURCES.replace("nave,", ""))
        self.assertEqual(code, 0, err)
        self.data["claim"].append(claim_row("zz01", "siblingOf", node("person", "Lone"), EVE, "tipnr"))
        self.data["rows"]["SearchTopic"].append((node("person", "Lone"), "An invented text of a lone node"))
        argv = self.rebuild(self.data)
        code, _, err = run_cli([*argv, "--sources", ALL_SOURCES.replace("nave,", "")])
        self.assertEqual(code, 1)
        self.assertIn(node("person", "Lone"), err)
        self.assertNotIn("invented text", err)
        self.assertFalse(Path(argv[argv.index("--out") + 1]).exists())

    def test_the_credit_of_a_left_out_source_is_counted_apart_from_its_rows(self):
        self.export("--sources", ALL_SOURCES.replace("nave,", ""))
        meta = dict(self.query("SELECT key, value FROM meta"))
        self.assertEqual(meta["dropped.left_out_credit.nave"], "1")
        self.assertNotIn("dropped.left_out_credit.tipnr", meta)

    def test_the_database_is_not_auto_vacuum(self):
        self.export()
        self.assertEqual(self.query("PRAGMA auto_vacuum"), [(0,)])

    def test_a_match_goes_when_the_source_it_is_made_from_is_left_out(self):
        code, out, err = self.export("--sources", ALL_SOURCES.replace("geocoding,", ""))
        self.assertEqual(code, 0, err)
        self.assertEqual(self.query("SELECT count(*) FROM place_match"), [(0,)])
        self.assertEqual(self.query("SELECT count(*) FROM place_match_location"), [(0,)])

    def test_a_name_that_is_not_a_known_source_stops(self):
        code, out, err = self.export("--sources", ALL_SOURCES + ",invented")
        self.assertEqual(code, 1)
        self.assertIn("invented", err)
        self.assertFalse(self.out.exists() and any(self.out.iterdir()))

    def test_the_default_is_the_eight_sources_of_task_134(self):
        self.assertEqual(",".join(export.schema.DEFAULT_SOURCES), ALL_SOURCES)

    def test_a_source_of_the_index_that_is_not_listed_is_left_out(self):
        self.data["source"].append({"iri": node("source", "extra"), "label": "Extra", "licence": "x",
                                    "attribution": "x", "url": None, "shard": shard("extra", "source")})
        self.data["label"].append({"iri": node("topic", "EXTRA"), "text": "Extra", "shard": shard("extra", "label")})
        argv = self.rebuild(self.data)
        self.assertEqual(run_cli(argv)[0], 0)
        db = sqlite3.connect(Path(argv[argv.index("--out") + 1]) / "graph.sqlite")
        self.assertEqual(dict(db.execute("SELECT key, value FROM meta"))["dropped.left_out.extra"], "1")
        db.close()


class NaveWrongReferences(GraphCase):
    def test_the_six_are_dropped_with_their_claims_and_counted(self):
        six = ["EXO.3.29", "1CH.22.27", "1CH.22.30", "MRK.18.42", "MRK.18.43", "LUK.109.8"]
        self.assertEqual(list(export.schema.NAVE_WRONG_REFERENCES), six)
        for n, ref in enumerate(six[2:]):
            ordinal = {"1CH.22.30": 13022030, "MRK.18.42": 41018042, "MRK.18.43": 41018043, "LUK.109.8": 42109008}[ref]
            self.data["passage"].append({"iri": passage(ref), "from_ordinal": ordinal, "to_ordinal": ordinal,
                                         "shard": shard("nave", "passage")})
            self.data["claim"].append(claim_row(f"ab0{n}", "topicPassage", LOVE, passage(ref), "nave"))
            self.data["backed"].append({"claim": claim_iri(f"ab0{n}"), "passage": passage(ref), "shard": shard("nave")})
        argv = self.rebuild(self.data)
        code, out, err = run_cli(argv)
        self.assertEqual(code, 0, err)
        db = sqlite3.connect(Path(argv[argv.index("--out") + 1]) / "graph.sqlite")
        meta = dict(db.execute("SELECT key, value FROM meta"))
        self.assertEqual((meta["dropped.nave_wrong_passages"], meta["dropped.nave_wrong_claims"]), ("6", "6"))
        self.assertEqual(db.execute("SELECT count(*) FROM claim").fetchone(), (10,))
        self.assertEqual(db.execute("SELECT count(*) FROM passage").fetchone(), (9,))
        db.close()
        self.assertIn("6", out)

    def test_another_source_that_cites_one_of_them_is_not_fixed_silently(self):
        self.data["claim"].append(claim_row("zz01", "relevantTo", HOPE, passage("EXO.3.29"), "topic-scores", score=1.0))
        self.assert_stops(self.data, "EXO.3.29")


class ResumeAndState(GraphCase):
    UNITS = ["source", "node", "passage", "label", "claim", "backing", "edge", "name_match", "location",
             "place_match", "place_match_location", "describes", "graph.sqlite", "node-texts.jsonl"]

    def interrupt_after(self, name):
        def hook(done):
            if done == name:
                raise KeyboardInterrupt

        return hook

    def test_a_stop_and_a_resume_equal_an_uninterrupted_run(self):
        code, _, _ = run_cli(self.argv(self.tmp / "straight"))
        self.assertEqual(code, 0)
        for name in self.UNITS[:-1]:
            out = self.tmp / f"resumed-{name}"
            code, _, err = run_cli(self.argv(out), after_unit=self.interrupt_after(name))
            self.assertEqual(code, 130, err)
            self.assertIn("Run the same command again", err)
            self.assertIn(name, err)
            self.assertFalse((out / "graph.sqlite").exists() and name != "graph.sqlite")
            code, _, err = run_cli(self.argv(out))
            self.assertEqual(code, 0, err)
            for output in ("graph.sqlite", "node-texts.jsonl"):
                self.assertEqual((out / output).read_bytes(), (self.tmp / "straight" / output).read_bytes(), name)

    def test_a_resume_does_not_redo_a_finished_unit(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        calls = []
        real = export.compute_unit

        def counting(name, *args, **kwargs):
            calls.append(name)
            return real(name, *args, **kwargs)

        with mock.patch.object(export, "compute_unit", counting):
            code, _, err = run_cli(self.argv())
        self.assertEqual(code, 0, err)
        self.assertEqual(calls, self.UNITS[5:12])

    def test_a_finished_run_run_again_does_nothing(self):
        self.export()
        before = {p.name: p.stat().st_mtime_ns for p in self.out.iterdir() if p.is_file()}
        with mock.patch.object(export, "compute_unit", side_effect=AssertionError("redone")):
            code, out, err = self.export()
        self.assertEqual(code, 0, err)
        self.assertIn("nothing to do", out + err)
        self.assertEqual(before, {p.name: p.stat().st_mtime_ns for p in self.out.iterdir() if p.is_file()})

    def test_an_output_that_was_removed_is_made_again(self):
        self.export()
        first = (self.out / "graph.sqlite").read_bytes()
        (self.out / "graph.sqlite").unlink()
        self.assertEqual(self.export()[0], 0)
        self.assertEqual((self.out / "graph.sqlite").read_bytes(), first)

    def test_a_finished_unit_whose_work_file_changed_is_made_again(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("label"))
        work = self.out / "export-work" / "label.jsonl"
        work.write_bytes(b"[1]\n")
        self.assertEqual(self.export()[0], 0)
        self.assertEqual(self.query("SELECT count(*) FROM label"), [(7,)])

    def test_the_state_file_holds_the_input_hashes_and_the_settings(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        state = json.loads((self.out / "export-state.json").read_text("utf-8"))
        self.assertEqual(state["inputs"]["index"], sha256(self.index))
        self.assertEqual(state["inputs"]["rows"]["Topic"], sha256(self.rows / "Topic.jsonl"))
        self.assertEqual(state["settings"]["release"], "test-release")
        self.assertEqual(state["settings"]["sources"], ALL_SOURCES.split(","))
        self.assertEqual(list(state["units"]), self.UNITS[:5])
        self.assertFalse(state["complete"])

    def test_changed_inputs_are_refused_and_a_restart_is_explicit(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        before = (self.out / "export-state.json").read_bytes()
        self.data["label"].append({"iri": node("topic", "NEW"), "text": "New", "shard": shard("nave", "label")})
        Path(self.index).unlink()
        write_index(self.index, self.data)
        code, out, err = self.export()
        self.assertEqual(code, 2)
        self.assertIn("--restart", err)
        self.assertIn("index", err)
        self.assertEqual((self.out / "export-state.json").read_bytes(), before)
        self.assertFalse((self.out / "graph.sqlite").exists())
        code, out, err = self.export("--restart")
        self.assertEqual(code, 0, err)
        self.assertEqual(self.query("SELECT count(*) FROM label"), [(8,)])

    def test_changed_rows_a_changed_release_and_a_changed_source_list_are_refused(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        (self.rows / "Topic.jsonl").write_text('{"class": "Topic", "iri": "%s", "text": "Other"}\n' % FAITH, encoding="utf-8")
        code, _, err = self.export()
        self.assertEqual((code, "rows" in err), (2, True))
        write_rows(self.rows, self.data)
        code, _, err = run_cli([*self.argv()[:-1], "--sources", "tipnr", "--no-bars"])
        self.assertEqual((code, "sources" in err), (2, True))
        argv = self.argv()
        argv[argv.index("--release") + 1] = "other-release"
        code, _, err = run_cli(argv)
        self.assertEqual((code, "release" in err), (2, True))
        self.assertEqual(self.export()[0], 0)

    def test_a_resume_under_another_unicode_version_is_refused(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        with mock.patch.object(unicodedata, "unidata_version", "0.0.0"):
            code, _, err = self.export()
        self.assertEqual((code, "unicode_version" in err), (2, True))
        self.assertEqual(self.export()[0], 0)

    def test_a_state_file_that_is_not_a_saved_progress_is_refused(self):
        self.out.mkdir()
        for text in ("[]", '{"format": 2}', "not json"):
            (self.out / "export-state.json").write_text(text, encoding="utf-8")
            code, _, err = self.export()
            self.assertEqual((code, "--restart" in err), (2, True), text)

    def test_a_work_file_that_cannot_be_read_is_a_step_failure(self):
        with mock.patch.object(files, "load_rows", side_effect=ValueError("bad row")):
            code, _, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("the step 'graph.sqlite' failed", err)

    def test_a_failed_rename_of_each_output_leaves_no_partial_output(self):
        real = os.replace
        for name in ("graph.sqlite", "node-texts.jsonl"):
            out = self.tmp / f"fail-{name}"

            def replace(source, target, name=name):
                if str(target).endswith(name):
                    raise OSError("rename refused")
                real(source, target)

            with mock.patch.object(files.os, "replace", replace):
                code, _, err = run_cli(self.argv(out))
            self.assertEqual(code, 1, name)
            self.assertIn("rename refused", err)
            self.assertFalse((out / name).exists())
            self.assertEqual(run_cli(self.argv(out))[0], 0)
            self.assertTrue((out / name).is_file())

    def test_a_resume_after_the_last_step_gives_the_same_bytes(self):
        self.assertEqual(run_cli(self.argv(self.tmp / "straight"))[0], 0)
        out = self.tmp / "late"
        code, _, err = run_cli(self.argv(out), after_unit=self.interrupt_after("node-texts.jsonl"))
        self.assertEqual(code, 130, err)
        code, text, err = run_cli(self.argv(out))
        self.assertEqual(code, 0, err)
        self.assertIn("nothing to do", text)
        self.assertTrue(json.loads((out / "export-state.json").read_text("utf-8"))["complete"])
        for name in ("graph.sqlite", "node-texts.jsonl"):
            self.assertEqual((out / name).read_bytes(), (self.tmp / "straight" / name).read_bytes())

    def test_restart_removes_the_saved_progress_and_starts_over(self):
        run_cli(self.argv(), after_unit=self.interrupt_after("claim"))
        marker = self.out / "export-work" / "source.jsonl"
        marker.write_bytes(b"stale")
        self.assertEqual(self.export("--restart")[0], 0)
        self.assertNotEqual(marker.read_bytes(), b"stale")

    def test_a_restart_is_never_the_default(self):
        self.assertFalse(export.build_parser().parse_args(
            ["--index", "a", "--rows", "b", "--release", "c"]).restart)

    def test_the_output_is_written_atomically(self):
        with mock.patch.object(files.os, "replace", side_effect=OSError("disk full")):
            code, out, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("disk full", err)
        self.assertFalse((self.out / "graph.sqlite").exists())
        self.assertFalse((self.out / "node-texts.jsonl").exists())
        self.assertEqual(self.export()[0], 0)

    def test_an_error_names_the_step_and_how_to_resume(self):
        with mock.patch.object(files.os, "replace", side_effect=OSError("disk full")):
            code, out, err = self.export()
        self.assertRegex(err, r"the step '[^']+' failed")
        self.assertIn("Run the same command again", err)


class InputChecks(GraphCase):
    def test_an_index_that_is_not_marked_complete_stops(self):
        db = sqlite3.connect(self.index)
        db.execute("UPDATE meta SET value = '0' WHERE key = 'complete'")
        db.commit()
        db.close()
        code, _, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("complete", err)
        self.assertFalse(self.out.exists())

    def test_a_passage_with_chapter_or_verse_zero_stops(self):
        for ref, ordinal in (("GEN.0.1", 1000001), ("GEN.1.0", 1001000)):
            data = copy.deepcopy(self.data)
            data["passage"].append({"iri": passage(ref), "from_ordinal": ordinal, "to_ordinal": ordinal,
                                    "shard": shard("tipnr", "passage")})
            with self.subTest(ref):
                argv = self.rebuild(data, name=ref)
                code, _, err = run_cli(argv)
                self.assertEqual(code, 1)
                self.assertIn("chapter or verse", err)

    def test_an_edge_of_a_left_out_source_with_an_unknown_predicate_is_not_read(self):
        self.data["edge"].append({"subject": FAITH, "predicate": NS + "invented", "object": LOVE,
                                  "shard": shard("nave")})
        argv = self.rebuild(self.data)
        code, _, err = run_cli([*argv, "--sources", ALL_SOURCES.replace("nave,", "")])
        self.assertEqual(code, 0, err)

    def test_an_index_that_is_not_a_database_is_a_clean_error(self):
        self.index.write_bytes(b"this is not an sqlite file" * 100)
        code, _, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("ERROR", err)
        self.assertNotIn("Traceback", err)

    def test_an_input_that_changes_while_it_is_read_is_rejected(self):
        real = export.planning.load

        def load_and_change(*args, **kwargs):
            plan = real(*args, **kwargs)
            with open(self.rows / "Topic.jsonl", "ab") as file:
                file.write(b"\n")
            return plan

        with mock.patch.object(export.planning, "load", load_and_change):
            code, _, err = self.export()
        self.assertEqual(code, 1)
        self.assertIn("changed while", err)
        self.assertFalse((self.out / "graph.sqlite").exists())

    def test_control_characters_of_an_iri_are_not_printed(self):
        self.data["rows"]["Topic"].append((node("topic", "Bad\x1b[2Jname"), "Some text"))
        code, _, err = run_cli(self.rebuild(self.data))
        self.assertEqual(code, 1)
        self.assertNotIn("\x1b", err)
        self.assertIn("Bad", err)

    def test_a_state_with_missing_fields_is_refused_and_status_does_not_fail(self):
        self.out.mkdir()
        (self.out / "export-state.json").write_text('{"format": 1}', encoding="utf-8")
        code, _, err = self.export()
        self.assertEqual((code, "--restart" in err), (2, True))
        code, _, err = run_cli(["--status", "--out", str(self.out)])
        self.assertEqual(code, 2)
        self.assertNotIn("Traceback", err)


class StatusView(GraphCase):
    def test_status_does_not_call_a_removed_or_changed_output_complete(self):
        self.export()
        (self.out / "graph.sqlite").unlink()
        code, out, _ = run_cli(["--status", "--out", str(self.out)])
        self.assertIn("not complete", out)
        self.assertRegex(out, r"graph.sqlite\s+missing or changed")
        self.export()
        with open(self.out / "node-texts.jsonl", "ab") as file:
            file.write(b" ")
        self.assertIn("not complete", run_cli(["--status", "--out", str(self.out)])[1])

    def test_without_saved_progress(self):
        code, out, err = run_cli(["--status", "--out", str(self.out)])
        self.assertEqual(code, 0)
        self.assertIn("no saved progress", out)

    def test_partway_and_complete(self):
        def hook(done):
            if done == "claim":
                raise KeyboardInterrupt

        run_cli(self.argv(), after_unit=hook)
        code, out, err = run_cli(["--status", "--out", str(self.out)])
        self.assertEqual(code, 0)
        self.assertRegex(out, r"claim\s+done\s+10 rows")
        self.assertRegex(out, r"backing\s+left")
        self.assertIn("not complete", out)
        self.export()
        code, out, err = run_cli(["--status", "--out", str(self.out)])
        self.assertIn("complete", out)
        self.assertNotIn("not complete", out)
        self.assertRegex(out, r"graph.sqlite\s+done")

    def test_status_reads_nothing_of_the_inputs(self):
        self.export()
        shutil.rmtree(self.tmp / "in")
        self.assertEqual(run_cli(["--status", "--out", str(self.out)])[0], 0)


class Identity(GraphCase):
    def run_script(self, out, seed, cwd, index=None, rows=None):
        env = dict(os.environ, PYTHONHASHSEED=str(seed), PYTHONIOENCODING="utf-8")
        argv = [sys.executable, SCRIPT, *self.argv(out, index, rows)]
        done = subprocess.run(argv, cwd=cwd, env=env, capture_output=True, text=True, encoding="utf-8")
        self.assertEqual(done.returncode, 0, done.stderr)
        return done

    def outputs(self, out):
        return [Path(out, name).read_bytes() for name in ("graph.sqlite", "node-texts.jsonl")]

    def test_the_bytes_do_not_depend_on_the_hash_seed_the_folder_or_the_line_endings(self):
        elsewhere = self.tmp / "cwd"
        elsewhere.mkdir()
        self.run_script(self.tmp / "a" / "deep", 1, ROOT)
        self.run_script(self.tmp / "b", 2, elsewhere)
        crlf_index, crlf_rows = make_inputs(self.tmp / "crlf", self.data, newline="\r\n")
        self.run_script(self.tmp / "c", 3, elsewhere, crlf_index, crlf_rows)
        first = self.outputs(self.tmp / "a" / "deep")
        self.assertEqual(self.outputs(self.tmp / "b"), first)
        self.assertEqual(self.outputs(self.tmp / "c"), first)

    def test_no_folder_name_or_time_is_in_the_graph(self):
        self.export()
        raw = (self.out / "graph.sqlite").read_bytes()
        self.assertNotIn(str(self.tmp).encode(), raw)
        self.assertNotIn(self.tmp.name.encode(), raw)


class Report(GraphCase):
    def test_the_report_has_counts_and_hashes_and_no_text(self):
        code, out, err = self.export()
        self.assertEqual(code, 0, err)
        self.assertIn(sha256(self.out / "graph.sqlite"), out)
        self.assertIn(sha256(self.out / "node-texts.jsonl"), out)
        self.assertIn(sha256(self.index), out)
        self.assertRegex(out, r"claim\s+10")
        for word in ("Faith", "Adán", "invented description", "Invented", "hope", "Edén", "Eden"):
            self.assertNotIn(word, out)

    def test_progress_shows_done_of_total_elapsed_time_left_and_the_item(self):
        code, out, err = self.export()
        self.assertRegex(err, r"\d+/\d+ \(\d+%\), elapsed \d+:\d\d, left (unknown|\d+:\d\d)")
        for item in ("claim", "graph.sqlite"):
            self.assertIn(item, err)
        self.assertNotIn("\r", err)

    def test_the_bars_switch_is_accepted(self):
        argv = self.argv()
        argv[-1] = "--bars"
        code, out, err = run_cli(argv)
        self.assertEqual(code, 0, err)
        self.assertIn("\r", err)


class ConfigDecision(unittest.TestCase):
    def test_the_progress_library_is_own_code(self):
        text = Path(ROOT, "config.yaml").read_text(encoding="utf-8")
        self.assertRegex(text, r"(?m)^  progress_library: own code$")
        self.assertRegex(Path(ROOT, "docs", "PRODUCT.md").read_text(encoding="utf-8"),
                         r"\| `long_running.progress_library` \| own code \| user, 2026-12-28 \|")
        self.assertIn("`own code`", Path(ROOT, ".sdd", "constitution.md").read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
