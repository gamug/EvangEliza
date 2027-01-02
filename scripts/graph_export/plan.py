"""Read the index of `bible-ontology`, check it, and keep what the graph holds (adr-026).

`load` reads everything once, applies the list of allowed sources, stops on the first failed check and gives
a `Plan`. Nothing is written here. Stop messages may name an IRI (a reference or a topic name) and never a
label, a description or any other text.
"""

import json
import sqlite3
from collections import Counter
from pathlib import Path

from . import files, schema

TICK_EVERY = 20000
TABLES = ("source", "passage", "claim", "backed", "edge", "label", "location", "describes")


class ExportError(Exception):
    """A check failed. The exporter writes nothing."""


class Plan:
    """What the graph keeps, in memory, before the ids are given."""

    def __init__(self):
        self.sources = {}  # key -> {"iri", "label", "licence", "attribution", "url"}
        self.effective = []  # keys of the sources that count, sorted
        self.passages = {}  # IRI -> (from ordinal, to ordinal)
        self.nodes = {}  # IRI -> (kind, tail)
        self.claims = {}  # IRI -> (predicate code, subject, object, votes, score, source key)
        self.backing = set()  # (claim IRI, passage IRI)
        self.edges = set()  # (subject, predicate code, object)
        self.labels = {}  # (node IRI, text) -> first shard
        self.locations = {}  # IRI -> (latitude, longitude, confidence, tag, source key)
        self.name_matches = set()  # (subject, target, method, ambiguous, candidate count, source key)
        self.place_claims = []  # (geocoded place IRI, TIPNR place IRI, source key)
        self.describes = set()  # (description IRI, node IRI)
        self.texts = {name: [] for name in schema.CLASSES}  # class -> [(node IRI, text)]
        self.dropped = Counter()
        self.ids = {}  # IRI of a node or a passage -> id
        self.claim_ids = {}
        self.source_ids = {}
        self.places = {}  # TIPNR place IRI -> (claims, source key, [location IRIs])


def ranked(iris):
    """{IRI: 1-based rank} with the IRIs in ascending order of their UTF-8 bytes (Python's and SQLite's BINARY)."""
    return {iri: n for n, iri in enumerate(sorted(iris, key=lambda iri: iri.encode("utf-8")), 1)}


def reference_text(ordinal):
    return f"{schema.BOOKS[ordinal // 1000000 - 1]}.{ordinal // 1000 % 1000}.{ordinal % 1000}"


def passage_iri(first, last):
    """The IRI rebuilt from two ordinals: one verse, a whole chapter, or a range."""
    if first == last:
        text = reference_text(first)
    elif first // 1000 == last // 1000 and first % 1000 == 1 and last % 1000 == schema.CHAPTER_END:
        text = reference_text(first).rsplit(".", 1)[0]
    else:
        text = f"{reference_text(first)}-{reference_text(last)}"
    return schema.PASSAGE_PREFIX + text


def node_parts(iri):
    """(kind, tail) of a node IRI, or ExportError when the IRI cannot be rebuilt from them."""
    if iri.startswith(schema.NAMESPACE) and len(iri) > len(schema.NAMESPACE):
        return "term", iri[len(schema.NAMESPACE):]
    if iri.startswith(schema.NODE_PREFIX):
        kind, slash, tail = iri[len(schema.NODE_PREFIX):].partition("/")
        if kind and slash and tail:
            return kind, tail
    raise ExportError(f"the IRI {iri} cannot be rebuilt from a base IRI, a kind and a tail (rebuilt IRI differs)")


def rebuilt_node_iri(kind, tail):
    return schema.NAMESPACE + tail if kind == "term" else f"{schema.NODE_PREFIX}{kind}/{tail}"


def source_key(iri):
    if not iri or not iri.startswith(schema.SOURCE_PREFIX) or "/" in iri[len(schema.SOURCE_PREFIX):]:
        raise ExportError(f"the source {iri} is not an IRI under {schema.SOURCE_PREFIX} (dangling id)")
    return iri[len(schema.SOURCE_PREFIX):]


def shard_key(shard):
    return shard.split("/", 1)[0]


def predicate_name(iri, where):
    if iri is None or not iri.startswith(schema.NAMESPACE) or iri[len(schema.NAMESPACE):] not in schema.PREDICATE_CODE:
        raise ExportError(f"unknown predicate {iri!r} in {where}")
    return iri[len(schema.NAMESPACE):]


class Loader:
    def __init__(self, path, rows_folder, allowed, tick):
        self.path = Path(path)
        self.rows_folder = Path(rows_folder)
        self.allowed = list(allowed)
        self.tick = tick
        self.plan = Plan()
        self.claim_status = {}  # claim IRI -> "kept" or "dropped"
        self.claim_rows = {}
        self.left_out_nodes = set()  # IRIs used by rows of left-out sources (texts of these may be skipped)

    def connect(self):
        return sqlite3.connect(f"{self.path.resolve().as_uri()}?mode=ro", uri=True)

    def table(self, db, name):
        """Yield the rows of one table, telling the progress helper every TICK_EVERY rows."""
        pending = 0
        for row in db.execute(f"SELECT * FROM {name}"):
            pending += 1
            if pending == TICK_EVERY:
                self.tick(pending, name)
                pending = 0
            yield row
        self.tick(pending, name)

    def count_rows(self):
        db = self.connect()
        try:
            return sum(db.execute(f"SELECT count(*) FROM {name}").fetchone()[0] for name in TABLES)
        finally:
            db.close()

    # -- sources ---------------------------------------------------------------------------------------------

    def load_sources(self, db):
        found = {}
        for iri, label, licence, attribution, url, shard in self.table(db, "source"):
            key = source_key(iri)
            row = {"iri": iri, "label": label, "licence": licence, "attribution": attribution, "url": url}
            if found.setdefault(key, row) != row:
                raise ExportError(f"conflicting rows for the source {iri}")
        missing = [key for key in self.allowed if key not in found]
        if missing:
            raise ExportError(f"the source {missing[0]} is on the list but is not in the index, so it would have no credit")
        allowed = set(self.allowed)
        effective = sorted(key for key in allowed if all(need in allowed for need in schema.MADE_FROM.get(key, ())))
        if not effective:
            raise ExportError("no source is left to export: the list of allowed sources is empty or every source "
                              "needs another one that is not on it")
        self.plan.sources = {key: found[key] for key in effective}
        self.plan.effective = effective
        self.all_keys = set(found)

    def keeps(self, key, count=1):
        """True when the source counts; otherwise the rows are counted as `left_out.<key>` (credit rows: `left_out_credit`)."""
        if key in self.plan.sources:
            return True
        if key not in self.all_keys:
            raise ExportError(f"dangling id: a row of the source {key} has no credit in the index")
        self.plan.dropped[f"left_out.{key}"] += count
        return False

    # -- references ------------------------------------------------------------------------------------------

    def reference(self, iri, where):
        """Record that a kept row uses this IRI. A passage must exist; anything else becomes a node."""
        if iri is None:
            raise ExportError(f"a row of {where} has no target (dangling id)")
        if iri.startswith(schema.PASSAGE_PREFIX):
            if iri not in self.plan.passages:
                raise ExportError(f"dangling id in {where}: the passage {iri} is not in the graph")
            return
        if iri not in self.plan.nodes:
            self.plan.nodes[iri] = node_parts(iri)

    # -- passages --------------------------------------------------------------------------------------------

    def load_passages(self, db):
        wrong = {schema.PASSAGE_PREFIX + ref for ref in schema.NAVE_WRONG_REFERENCES}
        wrong_seen = set()
        for iri, _, first, last, shard in self.table(db, "passage"):
            key = shard_key(shard)
            if not self.keeps(key):
                continue
            if key == "nave" and iri in wrong:
                wrong_seen.add(iri)
                continue
            self.check_passage(iri, first, last)
            if self.plan.passages.setdefault(iri, (first, last)) != (first, last):
                raise ExportError(f"the passage {iri} has other ordinals in another shard (conflicting rows)")
        self.wrong = wrong
        self.plan.dropped["nave_wrong_passages"] = len(wrong_seen)

    @staticmethod
    def check_passage(iri, first, last):
        ordinals = (first, last)
        if not all(isinstance(o, int) and 1 <= o // 1000000 <= len(schema.BOOKS) for o in ordinals):
            raise ExportError(f"the passage {iri} has an ordinal outside the books of the Bible (rebuilt IRI differs)")
        if last % 1000 == schema.CHAPTER_END and first % 1000 != 1:
            raise ExportError(f"the passage {iri} ends at verse 999 (a whole chapter) but does not start at verse 1")
        for ordinal in ordinals:
            if not (1 <= ordinal // 1000 % 1000 <= schema.CHAPTER_END and 1 <= ordinal % 1000 <= schema.CHAPTER_END):
                raise ExportError(f"the passage {iri} has a chapter or verse outside 1 to 999")
        if first // 1000000 != last // 1000000:
            raise ExportError(f"the passage {iri} crosses from one book to another")
        if first > last:
            raise ExportError(f"the passage {iri} ends before it starts (rebuilt IRI differs)")
        if passage_iri(first, last) != iri:
            raise ExportError(f"the rebuilt IRI differs for the passage {iri}: its ordinals give {passage_iri(first, last)}")

    # -- claims ----------------------------------------------------------------------------------------------

    def load_claims(self, db):
        for row in self.table(db, "claim"):
            iri, shard, body = row[0], row[13], row[:13]
            if self.claim_rows.setdefault(iri, body) != body:
                raise ExportError(f"conflicting rows for the claim {iri}")
            if iri in self.claim_status:
                continue
            kind, source_iri = row[4], row[11]
            if not self.keeps(source_key(source_iri)):
                self.claim_status[iri] = "dropped"
                self.left_out_nodes.update(row[2:4])
                continue
            self.claim_status[iri] = "dropped"
            if kind in ("Claim", "AlignmentClaim"):
                self.add_claim(row)
            elif kind == "NameMatch":
                self.add_name_match(row)
            elif kind == "PlaceMatch":
                self.add_place_match(row)
            else:
                raise ExportError(f"the claim {iri} has a kind that is not known ({kind!r})")

    def add_claim(self, row):
        iri, predicate, subject, obj, _, _, _, marker, _, votes, score, source_iri = row[:12]
        name = predicate_name(predicate, f"the claim {iri}")
        if marker is not None:
            self.plan.dropped["markers_read"] += 1
        if name in schema.DROPPED_CLAIM_PREDICATES:
            self.plan.dropped[f"claims.{name}"] += 1
            if name == "seeAlso" and obj is None:
                self.plan.dropped["seealso_without_target"] += 1
            return
        key = source_key(source_iri)
        if key == "nave" and (subject in self.wrong or obj in self.wrong):
            self.plan.dropped["nave_wrong_claims"] += 1
            return
        self.reference(subject, f"the claim {iri}")
        self.reference(obj, f"the claim {iri}")
        self.plan.claims[iri] = (schema.PREDICATE_CODE[name], subject, obj, votes, score, key)
        self.claim_status[iri] = "kept"

    def add_name_match(self, row):
        iri, _, subject, obj, _, ambiguous, method, _, _, _, _, source_iri, count, _ = row
        self.reference(subject, f"the name match {iri}")
        self.reference(obj, f"the name match {iri}")
        self.plan.name_matches.add((subject, obj, method or "", int(bool(ambiguous)), count or 0, source_key(source_iri)))

    def add_place_match(self, row):
        iri, _, subject, obj, _, _, method, _, _, _, _, source_iri, _, shard = row
        if method != schema.PLACE_MATCH_CLAIM_METHOD or shard_key(shard) != "place-match":
            self.plan.dropped["place_matches_not_used"] += 1
            return
        self.reference(obj, f"the place match {iri}")
        self.plan.place_claims.append((subject, obj, source_key(source_iri)))

    # -- the other tables ------------------------------------------------------------------------------------

    def load_backing(self, db):
        for claim, passage, shard in self.table(db, "backed"):
            if not self.keeps(shard_key(shard)):
                continue
            status = self.claim_status.get(claim)
            if status is None:
                raise ExportError(f"dangling id: {claim} is backed by a passage but is not a claim of the index")
            if status == "kept":
                self.reference(passage, f"the backing of {claim}")
                self.plan.backing.add((claim, passage))

    def load_edges(self, db):
        for subject, predicate, obj, shard in self.table(db, "edge"):
            if not self.keeps(shard_key(shard)):
                self.left_out_nodes.update((subject, obj))
                continue
            name = predicate_name(predicate, "an edge")
            if name in schema.DROPPED_EDGE_PREDICATES:
                self.plan.dropped[f"edges.{name}"] += 1
                continue
            self.reference(subject, "an edge")
            self.reference(obj, "an edge")
            self.plan.edges.add((subject, schema.PREDICATE_CODE[name], obj))

    def load_labels(self, db):
        for iri, text, shard in self.table(db, "label"):
            if not self.keeps(shard_key(shard)):
                self.left_out_nodes.add(iri)
                continue
            if iri.startswith(schema.PASSAGE_PREFIX) or iri in self.plan.passages:
                raise ExportError(f"labelled passage: {iri} is a passage and has a label")
            if not text:
                raise ExportError(f"the node {iri} has an empty label")
            self.reference(iri, "a label")
            self.plan.labels[(iri, text)] = min(shard, self.plan.labels.get((iri, text), shard))

    def load_locations(self, db):
        for iri, latitude, longitude, confidence, tag, shard in self.table(db, "location"):
            key = shard_key(shard)
            if not self.keeps(key):
                self.left_out_nodes.add(iri)
                continue
            row = (latitude, longitude, confidence, tag, key)
            self.reference(iri, "a location")
            known = self.plan.locations.get(iri)
            if known and known[:4] != row[:4]:
                raise ExportError(f"conflicting rows for the location {iri}")
            if not known or key < known[4]:
                self.plan.locations[iri] = row

    def load_describes(self, db):
        for description, target, shard in self.table(db, "describes"):
            if not self.keeps(shard_key(shard)):
                self.left_out_nodes.update((description, target))
                continue
            self.reference(description, "a description")
            self.reference(target, "a description")
            self.plan.describes.add((description, target))

    def count_source_rows(self):
        """The credit rows of the sources that are left out count as rows left out too."""
        for key in self.all_keys - set(self.plan.sources):
            self.plan.dropped[f"left_out_credit.{key}"] += 1

    # -- texts of the vector classes -------------------------------------------------------------------------

    def load_texts(self):
        for name in schema.CLASSES:
            path = self.rows_folder / f"{name}.jsonl"
            if not path.is_file():
                continue
            seen = set()
            for number, line in enumerate(files.read_lines(path), 1):
                iri, text = self.text_row(name, number, line)
                if iri in seen:
                    raise ExportError(f"{path.name} line {number}: the node {iri} has two texts")
                seen.add(iri)
                if name == schema.TERM_CLASS:
                    self.plan.nodes[iri] = node_parts(iri)
                elif iri.startswith(schema.PASSAGE_PREFIX):
                    raise ExportError(f"{path.name} line {number}: {iri} is a passage and has a text")
                elif iri not in self.plan.nodes:
                    if iri in self.left_out_nodes:
                        self.plan.dropped["texts_of_left_out_sources"] += 1
                        continue
                    raise ExportError(f"{path.name} line {number}: the node {iri} has a text but is not in the graph")
                self.plan.texts[name].append((iri, text))

    @staticmethod
    def text_row(name, number, line):
        try:
            row = json.loads(line)
            iri, text, row_class = row["iri"], row["text"], row.get("class", name)
        except (ValueError, KeyError, TypeError):
            raise ExportError(f"{name}.jsonl line {number} is not a row with an iri and a text") from None
        if row_class != name or not isinstance(iri, str) or not isinstance(text, str) or not text.strip():
            raise ExportError(f"{name}.jsonl line {number} has another class, or an empty text or an IRI that is not text")
        if name == schema.TERM_CLASS and not iri.startswith(schema.NAMESPACE):
            raise ExportError(f"{name}.jsonl line {number}: a term IRI must start with {schema.NAMESPACE}")
        return iri, text


def place_matches(plan):
    """{TIPNR place: (claims, source key, [location IRIs])} with P's rule: the first five geocoded places by IRI.

    A geocoded place `.../id/geocoded-place/x` owns the locations whose IRI starts with
    `.../id/location/openbible-x-`. The source is the least source IRI of the claims that are kept.
    """
    by_place = {}
    for subject, place, key in plan.place_claims:
        prefix = subject.replace("/id/geocoded-place/", "/id/location/openbible-") + "-"
        by_place.setdefault(place, {}).setdefault(prefix, []).append(key)
    by_iri = lambda key: plan.sources[key]["iri"]  # noqa: E731
    result = {}
    for place, prefixes in by_place.items():
        chosen = sorted(prefixes, key=lambda p: p.encode("utf-8"))[:schema.PLACE_MATCH_LIMIT]
        best = min((min(prefixes[p], key=by_iri) for p in chosen), key=by_iri)
        locations = sorted({loc for loc in plan.locations if any(loc.startswith(p) for p in chosen)})
        result[place] = (len(chosen), best, locations)
    return result


def finish(plan):
    """Give the ids: nodes and passages share one range by IRI, claims and sources have their own."""
    for iri, (kind, tail) in plan.nodes.items():
        if rebuilt_node_iri(kind, tail) != iri:
            raise ExportError(f"the rebuilt IRI differs for {iri}")
    plan.ids = ranked(set(plan.nodes) | set(plan.passages))
    plan.claim_ids = ranked(plan.claims)
    plan.source_ids = {key: n for n, key in enumerate(sorted(plan.sources, key=lambda k: plan.sources[k]["iri"]), 1)}
    plan.places = place_matches(plan)


def load(index, rows_folder, allowed, tick):
    """Read and check everything. `tick(count, item)` is called as rows are read."""
    loader = Loader(index, rows_folder, allowed, tick)
    db = loader.connect()
    try:
        marker = db.execute("SELECT value FROM meta WHERE key = 'complete'").fetchone()
        if marker is None or marker[0] != "1":
            raise ExportError("the index is not marked complete (meta key 'complete' is not 1); build it again")
        loader.load_sources(db)
        loader.load_passages(db)
        loader.load_claims(db)
        loader.load_backing(db)
        loader.load_edges(db)
        loader.load_labels(db)
        loader.load_locations(db)
        loader.load_describes(db)
    except sqlite3.Error as error:
        raise ExportError(f"the index cannot be read: {error}") from None
    finally:
        db.close()
    loader.count_source_rows()
    loader.load_texts()
    finish(loader.plan)
    return loader.plan


def expected_rows(plan):
    """The number of rows that each unit will hold (used for the progress total)."""
    return {
        "source": len(plan.sources), "node": len(plan.nodes), "passage": len(plan.passages),
        "label": len(plan.labels), "claim": len(plan.claims), "backing": len(plan.backing),
        "edge": len(plan.edges), "name_match": len(plan.name_matches), "location": len(plan.locations),
        "place_match": len(plan.places), "place_match_location": sum(len(v[2]) for v in plan.places.values()),
        "describes": len(plan.describes),
    }


def count_index_rows(index, rows_folder):
    """The number of rows that `load` will read (for its progress total)."""
    return Loader(index, rows_folder, (), lambda *_: None).count_rows()
