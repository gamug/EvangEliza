"""Invented input for the graph exporter tests and the parity recorder (TASK-153, TASK-178).

A small index in the shape of the `bible-ontology` index.

No Bible text is here. The labels, descriptions and topic names are invented words.
"""

import json
import sqlite3
from pathlib import Path

BASE = "https://gamug.github.io/bible-ontology/"
NS = BASE + "ns#"

INDEX_DDL = """
CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE shard (path TEXT PRIMARY KEY, sha256 TEXT NOT NULL, rdflib TEXT NOT NULL);
CREATE TABLE edge (subject TEXT NOT NULL, predicate TEXT NOT NULL, object TEXT NOT NULL, shard TEXT NOT NULL,
    PRIMARY KEY (subject, predicate, object, shard)) WITHOUT ROWID;
CREATE TABLE claim (iri TEXT NOT NULL, predicate TEXT, subject TEXT NOT NULL, object TEXT, kind TEXT NOT NULL,
    ambiguous INTEGER, method TEXT, marker TEXT, descent_kind TEXT, votes INTEGER, score REAL, source TEXT,
    candidate_count INTEGER, shard TEXT NOT NULL, PRIMARY KEY (iri, shard)) WITHOUT ROWID;
CREATE TABLE backed (claim TEXT NOT NULL, passage TEXT NOT NULL, shard TEXT NOT NULL,
    PRIMARY KEY (claim, passage, shard)) WITHOUT ROWID;
CREATE TABLE passage (iri TEXT NOT NULL, book_order INTEGER NOT NULL, from_ordinal INTEGER NOT NULL,
    to_ordinal INTEGER NOT NULL, shard TEXT NOT NULL, PRIMARY KEY (iri, shard)) WITHOUT ROWID;
CREATE TABLE label (iri TEXT NOT NULL, text TEXT NOT NULL, shard TEXT NOT NULL,
    PRIMARY KEY (iri, shard)) WITHOUT ROWID;
CREATE TABLE source (iri TEXT NOT NULL, label TEXT NOT NULL, licence TEXT NOT NULL, attribution TEXT NOT NULL,
    url TEXT, shard TEXT NOT NULL, PRIMARY KEY (iri, shard)) WITHOUT ROWID;
CREATE TABLE location (iri TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL, confidence REAL,
    tipnr_tag TEXT, shard TEXT NOT NULL, PRIMARY KEY (iri, shard)) WITHOUT ROWID;
CREATE TABLE describes (description TEXT NOT NULL, target TEXT NOT NULL, shard TEXT NOT NULL,
    PRIMARY KEY (description, target, shard)) WITHOUT ROWID;
"""

SOURCE_KEYS = ("cross-references", "geocoding", "name-match", "nave", "place-match", "tipnr", "topic-scores", "tvtms")
CLASSES = ("AiDescription", "SearchTopic", "TBox", "Topic")


def node(kind, tail):
    return f"{BASE}id/{kind}/{tail}"


def passage(ref):
    return node("passage", ref)


def source(key):
    return node("source", key)


def claim_iri(name):
    return node("claim", name)


def shard(key, name="x"):
    return f"{key}/{name}-0001.ttl"


def claim_row(name, predicate, subject, obj, key, *, kind="Claim", **more):
    """A row of the `claim` table. `more` may give ambiguous, method, marker, votes, score, candidate_count."""
    row = {"iri": claim_iri(name), "predicate": None if predicate is None else NS + predicate, "subject": subject,
           "object": obj, "kind": kind, "ambiguous": None, "method": None, "marker": None, "descent_kind": None,
           "votes": None, "score": None, "source": source(key), "candidate_count": None, "shard": shard(key)}
    row.update(more)
    return row


FAITH, LOVE, ADAM_TOPIC = node("topic", "FAITH"), node("topic", "LOVE"), node("topic", "ADAM")
ADAM, EVE = node("person", "Adam%40Gen.1.1"), node("person", "Eve%40Gen.2.1")
FORM = node("form", "Adam%40Gen.1.1-form")
HOPE = node("searchtopic", "hope")
EDEN, EDEN_LOCATION = node("place", "Eden%40Gen.2.8"), node("location", "Eden%40Gen.2.8")
GEO_PLACE, GEO_LOCATION = node("geocoded-place", "g1"), node("location", "openbible-g1-1")
DESCRIPTION = node("description", "Adam%40Gen.1.1/Brief")


def default_data():
    """The rows of every table of the invented index, as lists of dicts, and the rows of the retrieval files."""
    passages = [("GEN.1.1", 1001001, 1001001, "tipnr"), ("GEN.1.1", 1001001, 1001001, "nave"),
                ("GEN.1.2", 1001002, 1001002, "nave"), ("GEN.1.3", 1001003, 1001003, "cross-references"),
                ("GEN.1.1-GEN.1.3", 1001001, 1001003, "cross-references"), ("GEN.1", 1001001, 1001999, "nave"),
                ("GEN.1.4", 1001004, 1001004, "tvtms"), ("GEN.1.5", 1001005, 1001005, "tvtms"),
                ("ROM.12.2", 45012002, 45012002, "topic-scores"), ("MAT.1.1", 40001001, 40001001, "tipnr"),
                ("EXO.3.29", 2003029, 2003029, "nave"), ("1CH.22.27", 13022027, 13022027, "nave")]
    labels = [(FAITH, "Faith", "nave"), (LOVE, "Love", "nave"), (ADAM_TOPIC, "Adam", "nave"),
              (ADAM, "Adán", "tipnr"), (ADAM, "Adán", "name-match"), (EVE, "Eve", "tipnr"),
              (HOPE, "hope", "topic-scores"), (EDEN, "Edén", "tipnr"), (EDEN, "Edén", "place-match")]
    claims = [
        claim_row("aa01", "topicPassage", FAITH, passage("GEN.1.2"), "nave"),
        claim_row("aa02", "topicPassage", FAITH, passage("GEN.1"), "nave"),
        claim_row("aa03", "topicPassage", LOVE, passage("EXO.3.29"), "nave"),
        claim_row("aa04", "topicPassage", LOVE, passage("1CH.22.27"), "nave"),
        claim_row("bb01", "crossReference", passage("GEN.1.1"), passage("GEN.1.1-GEN.1.3"), "cross-references", votes=30),
        claim_row("cc01", "relevantTo", HOPE, passage("ROM.12.2"), "topic-scores", score=41.5),
        claim_row("dd01", "hasForm", ADAM, FORM, "tipnr"),
        claim_row("dd02", "occursIn", FORM, passage("MAT.1.1"), "tipnr"),
        claim_row("dd03", "hasLocation", EDEN, EDEN_LOCATION, "tipnr"),
        claim_row("dd04", "siblingOf", ADAM, EVE, "tipnr", marker="?"),
        claim_row("dd05", "parentOf", ADAM, EVE, "tipnr", marker="?"),
        claim_row("ee01", "parentTopic", FAITH, LOVE, "nave"),
        claim_row("ee02", "seeAlso", FAITH, LOVE, "nave"),
        claim_row("ee03", "seeAlso", LOVE, None, "nave"),
        claim_row("ff01", "alignsTo", passage("GEN.1.4"), passage("GEN.1.5"), "tvtms", kind="AlignmentClaim"),
        claim_row("gg01", None, ADAM_TOPIC, ADAM, "name-match", kind="NameMatch", ambiguous=0,
                  method="exact-normalised", candidate_count=1),
        claim_row("gg02", None, GEO_PLACE, EDEN, "place-match", kind="PlaceMatch", ambiguous=0, method="name-match",
                  candidate_count=1),
    ]
    backed = [("aa01", "GEN.1.2", "nave"), ("aa02", "GEN.1", "nave"), ("aa03", "EXO.3.29", "nave"),
              ("aa04", "1CH.22.27", "nave"), ("bb01", "GEN.1.1-GEN.1.3", "cross-references"),
              ("cc01", "ROM.12.2", "topic-scores"), ("dd02", "MAT.1.1", "tipnr")]
    edges = [(FAITH, "parentTopic", LOVE, "nave"), (FAITH, "seeAlso", LOVE, "nave"),
             (ADAM, "siblingOf", EVE, "tipnr"), (ADAM, "parentOf", EVE, "tipnr"),
             (passage("GEN.1.1"), "crossReference", passage("GEN.1.1-GEN.1.3"), "cross-references")]
    licences = {"nave": "CC BY 4.0", "cross-references": "CC BY", "topic-scores": "CC BY"}
    sources = [{"iri": source(key), "label": f"Invented {key}", "licence": licences.get(key, "CC BY 4.0"),
                "attribution": f"Invented credit of {key}", "url": f"https://example.org/{key}",
                "shard": shard(key, "source")} for key in SOURCE_KEYS]
    locations = [(EDEN_LOCATION, 31.5, 35.25, None, "Eden", "tipnr"), (GEO_LOCATION, 30.5, 34.75, 0.5, None, "geocoding")]
    return {
        "passage": [{"iri": passage(r), "from_ordinal": f, "to_ordinal": t, "shard": shard(k, "passage")}
                    for r, f, t, k in passages],
        "label": [{"iri": i, "text": t, "shard": shard(k, "label")} for i, t, k in labels],
        "claim": claims,
        "backed": [{"claim": claim_iri(c), "passage": passage(p), "shard": shard(k)} for c, p, k in backed],
        "edge": [{"subject": s, "predicate": NS + p, "object": o, "shard": shard(k)} for s, p, o, k in edges],
        "source": sources,
        "location": [{"iri": i, "latitude": a, "longitude": b, "confidence": c, "tipnr_tag": g, "shard": shard(k, "location")}
                     for i, a, b, c, g, k in locations],
        "describes": [{"description": DESCRIPTION, "target": ADAM, "shard": shard("tipnr", "description")}],
        "rows": {
            "AiDescription": [(DESCRIPTION, "An invented description of the first man.")],
            "SearchTopic": [(HOPE, "hope")],
            "TBox": [(NS + "Topic", "Topic. An invented class comment."), (NS + "Person", "Person. Another comment.")],
            "Topic": [(FAITH, "Faith"), (LOVE, "Love"), (ADAM_TOPIC, "Adam")],
        },
    }


def write_index(path, data):
    db = sqlite3.connect(path)
    db.executescript(INDEX_DDL)
    for table in ("passage", "label", "claim", "backed", "edge", "source", "location", "describes"):
        for row in data[table]:
            row = dict(row)
            if table == "passage":
                row["book_order"] = row["from_ordinal"] // 1000000
            marks = ",".join("?" * len(row))
            db.execute(f"INSERT OR REPLACE INTO {table} ({','.join(row)}) VALUES ({marks})", tuple(row.values()))
    db.execute("INSERT INTO meta VALUES ('complete', '1')")
    db.commit()
    db.close()


def write_rows(folder, data, newline="\n"):
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    for name, rows in data["rows"].items():
        lines = [json.dumps({"class": name, "id": f"{n:016x}", "iri": iri, "text": text}, ensure_ascii=False,
                            sort_keys=True) for n, (iri, text) in enumerate(rows)]
        (folder / f"{name}.jsonl").write_bytes("".join(line + newline for line in lines).encode("utf-8"))


def make_inputs(folder, data=None, newline="\n"):
    """Write index.sqlite and retrieval/*.jsonl into `folder`; return (index path, rows folder)."""
    folder = Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    data = default_data() if data is None else data
    write_index(folder / "index.sqlite", data)
    write_rows(folder / "retrieval", data, newline)
    return folder / "index.sqlite", folder / "retrieval"
