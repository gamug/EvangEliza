"""What adr-026 fixes for `graph.sqlite` schema 1.0 and what the exporter decides around it."""

SCHEMA_VERSION = "1.0"
EXPORTER_VERSION = 1
BASE_IRI = "https://gamug.github.io/bible-ontology/"
NAMESPACE = BASE_IRI + "ns#"
NODE_PREFIX = BASE_IRI + "id/"
PASSAGE_PREFIX = NODE_PREFIX + "passage/"
SOURCE_PREFIX = NODE_PREFIX + "source/"

# Predicate codes are the 1-based positions of the names in this order (adr-026, point 2).
PREDICATES = ("alignsTo", "ancestorOf", "childOf", "crossReference", "descendantOf", "hasForm", "hasLocation",
              "hasSubtopic", "memberOfTribe", "occursIn", "parentOf", "parentTopic", "partnerOf", "relevantTo",
              "seeAlso", "siblingOf", "topicPassage")
PREDICATE_CODE = {name: code for code, name in enumerate(PREDICATES, 1)}
DROPPED_CLAIM_PREDICATES = ("partnerOf", "seeAlso", "siblingOf")  # their edges stay (adr-026, point 3)
DROPPED_EDGE_PREDICATES = ("crossReference",)  # their claims stay

# The vector classes, in the row order of nodes.vec (adr-026, point 4).
CLASSES = ("AiDescription", "SearchTopic", "TBox", "Topic")
TERM_CLASS = "TBox"

# The sources of TASK-134, all approved by the user on 2027-01-01.
DEFAULT_SOURCES = ("cross-references", "geocoding", "name-match", "nave", "place-match", "tipnr", "topic-scores",
                   "tvtms")
# A match is made from other sources and is kept only when they are all on the list (adr-026, point 9).
MADE_FROM = {"name-match": ("nave", "tipnr"), "place-match": ("geocoding", "tipnr")}
PLACE_MATCH_CLAIM_METHOD = "name-match"
PLACE_MATCH_LIMIT = 5  # P's limit for the places that a TIPNR place is matched to
# The exact words of the OpenBible page, approved in TASK-134 (decision 3); P's own words are "CC BY".
LICENCE_WORDS = {"cross-references": "Creative Commons Attribution License",
                 "topic-scores": "Creative Commons Attribution License"}
# Wrong references of Nave's (TASK-134, decision 4): dropped with their claims, never guessed.
NAVE_WRONG_REFERENCES = ("EXO.3.29", "1CH.22.27", "1CH.22.30", "MRK.18.42", "MRK.18.43", "LUK.109.8")

BOOKS = (
    "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SNG ISA JER LAM EZK "
    "DAN HOS JOL AMO OBA JON MIC NAM HAB ZEP HAG ZEC MAL MAT MRK LUK JHN ACT ROM 1CO 2CO GAL EPH PHP COL 1TH "
    "2TH 1TI 2TI TIT PHM HEB JAS 1PE 2PE 1JN 2JN 3JN JUD REV"
).split()
CHAPTER_END = 999

# The order of the tables is the order of the units of work. `place_match_location` follows `place_match`.
TABLE_UNITS = ("source", "node", "passage", "label", "claim", "backing", "edge", "name_match", "location",
               "place_match", "place_match_location", "describes")

# The indexes are not listed by adr-026; they serve the queries of P (TASK-136 may add more in a minor version).
DDL = """
CREATE TABLE meta (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE source (id INTEGER PRIMARY KEY, iri TEXT NOT NULL, label TEXT NOT NULL, licence TEXT NOT NULL,
    attribution TEXT NOT NULL, url TEXT);
CREATE TABLE node (id INTEGER PRIMARY KEY, kind TEXT NOT NULL, tail TEXT NOT NULL);
CREATE TABLE passage (id INTEGER PRIMARY KEY, from_ordinal INTEGER NOT NULL, to_ordinal INTEGER NOT NULL);
CREATE TABLE label (node INTEGER NOT NULL, text TEXT NOT NULL, folded TEXT NOT NULL);
CREATE TABLE claim (id INTEGER PRIMARY KEY, predicate INTEGER NOT NULL, subject INTEGER NOT NULL,
    object INTEGER NOT NULL, votes INTEGER, score REAL, source INTEGER NOT NULL);
CREATE TABLE backing (claim INTEGER NOT NULL, passage INTEGER NOT NULL,
    PRIMARY KEY (claim, passage)) WITHOUT ROWID;
CREATE TABLE edge (subject INTEGER NOT NULL, predicate INTEGER NOT NULL, object INTEGER NOT NULL,
    PRIMARY KEY (subject, predicate, object)) WITHOUT ROWID;
CREATE TABLE name_match (subject INTEGER NOT NULL, target INTEGER NOT NULL, method TEXT NOT NULL,
    ambiguous INTEGER NOT NULL, candidate_count INTEGER NOT NULL, source INTEGER NOT NULL);
CREATE TABLE location (node INTEGER PRIMARY KEY, latitude REAL NOT NULL, longitude REAL NOT NULL, confidence REAL,
    tipnr_tag TEXT, source INTEGER NOT NULL);
CREATE TABLE place_match (place INTEGER PRIMARY KEY, claims INTEGER NOT NULL, source INTEGER NOT NULL);
CREATE TABLE place_match_location (place INTEGER NOT NULL, location INTEGER NOT NULL,
    PRIMARY KEY (place, location)) WITHOUT ROWID;
CREATE TABLE describes (description INTEGER NOT NULL, node INTEGER NOT NULL,
    PRIMARY KEY (description, node)) WITHOUT ROWID;
"""

# Created after the rows are in, so that the pages of the indexes are filled in order (about 2 MB smaller).
INDEXES = """CREATE INDEX passage_ordinals ON passage (from_ordinal, to_ordinal);
CREATE INDEX label_node ON label (node);
CREATE INDEX claim_subject ON claim (subject, predicate, object);
CREATE INDEX claim_object ON claim (object, predicate, subject);
CREATE INDEX backing_passage ON backing (passage, claim);
CREATE INDEX name_match_subject ON name_match (subject);
CREATE INDEX name_match_target ON name_match (target);
CREATE INDEX location_tag ON location (tipnr_tag);
"""

INSERTS = {
    "source": "INSERT INTO source VALUES (?, ?, ?, ?, ?, ?)",
    "node": "INSERT INTO node VALUES (?, ?, ?)",
    "passage": "INSERT INTO passage VALUES (?, ?, ?)",
    "label": "INSERT INTO label VALUES (?, ?, ?)",
    "claim": "INSERT INTO claim VALUES (?, ?, ?, ?, ?, ?, ?)",
    "backing": "INSERT INTO backing VALUES (?, ?)",
    "edge": "INSERT INTO edge VALUES (?, ?, ?)",
    "name_match": "INSERT INTO name_match VALUES (?, ?, ?, ?, ?, ?)",
    "location": "INSERT INTO location VALUES (?, ?, ?, ?, ?, ?)",
    "place_match": "INSERT INTO place_match VALUES (?, ?, ?)",
    "place_match_location": "INSERT INTO place_match_location VALUES (?, ?)",
    "describes": "INSERT INTO describes VALUES (?, ?)",
}
