"""Write `graph.sqlite` from the work files of the units, in one transaction, and check it (adr-026)."""

import os
import sqlite3
import unicodedata

from . import files, schema
from .plan import ExportError

CHUNK = 20000
FIXED_DROPPED = ("claims.partnerOf", "claims.seeAlso", "claims.siblingOf", "edges.crossReference", "markers_read",
                 "nave_wrong_claims", "nave_wrong_passages", "place_matches_not_used", "seealso_without_target",
                 "texts_of_left_out_sources")
# Every id column and the table that it must point to: a dangling id in the finished file stops the export.
REFERENCES = (
    ("claim", "subject", "SELECT id FROM node UNION SELECT id FROM passage"),
    ("claim", "object", "SELECT id FROM node UNION SELECT id FROM passage"),
    ("claim", "source", "SELECT id FROM source"),
    ("backing", "claim", "SELECT id FROM claim"),
    ("backing", "passage", "SELECT id FROM passage"),
    ("edge", "subject", "SELECT id FROM node UNION SELECT id FROM passage"),
    ("edge", "object", "SELECT id FROM node UNION SELECT id FROM passage"),
    ("label", "node", "SELECT id FROM node"),
    ("location", "node", "SELECT id FROM node"),
    ("location", "source", "SELECT id FROM source"),
    ("name_match", "subject", "SELECT id FROM node"),
    ("name_match", "target", "SELECT id FROM node"),
    ("name_match", "source", "SELECT id FROM source"),
    ("place_match", "place", "SELECT id FROM node"),
    ("place_match", "source", "SELECT id FROM source"),
    ("place_match_location", "place", "SELECT place FROM place_match"),
    ("place_match_location", "location", "SELECT node FROM location"),
    ("describes", "description", "SELECT id FROM node"),
    ("describes", "node", "SELECT id FROM node"),
)


def meta_rows(plan, release, hashes, sizes):
    """The rows of `meta`, sorted by key. It holds no date, time or folder name."""
    meta = {
        "schema_version": schema.SCHEMA_VERSION, "release": release, "base_iri": schema.BASE_IRI,
        "sqlite_version": sqlite3.sqlite_version, "unicode_version": unicodedata.unidata_version,
        "sources": ",".join(plan.effective),
        "input.index.sha256": hashes["index"],
    }
    for name, digest in hashes["rows"].items():
        meta[f"input.rows.{name}.sha256"] = digest
    for table in schema.TABLE_UNITS:
        meta[f"rows.{table}"] = str(sizes[table])
    for key in sorted(set(FIXED_DROPPED) | set(plan.dropped)):
        meta[f"dropped.{key}"] = str(plan.dropped[key])
    return sorted(meta.items(), key=lambda item: item[0].encode("utf-8"))


def build(final, plan, release, hashes, sizes, work, progress, done_before):
    """Write the file next to `final` and move it into place; return nothing. Raises ExportError on a dangling id."""
    temp = f"{final}.tmp"
    files.remove_file(temp)
    db = sqlite3.connect(temp, isolation_level=None)
    try:
        db.execute("PRAGMA auto_vacuum = 0")  # explicit: the file is never auto-vacuumed
        db.execute("PRAGMA page_size = 4096")
        db.execute("PRAGMA journal_mode = OFF")
        db.execute("PRAGMA synchronous = OFF")
        db.executescript("BEGIN;\n" + schema.DDL)
        db.executemany("INSERT INTO meta VALUES (?, ?)", meta_rows(plan, release, hashes, sizes))
        done = done_before
        for table in schema.TABLE_UNITS:
            rows = files.load_rows(os.path.join(work, f"{table}.jsonl"))
            for start in range(0, len(rows), CHUNK):
                chunk = rows[start:start + CHUNK]
                db.executemany(schema.INSERTS[table], chunk)
                done += len(chunk)
                progress.update(done, f"graph.sqlite: {table}")
        for statement in (part.strip() for part in schema.INDEXES.split(";")):
            if statement:
                db.execute(statement)
        db.execute("COMMIT")
        verify(db)
    except BaseException:
        db.close()
        files.remove_file(temp)
        raise
    db.close()
    files.publish(temp, final)


def verify(db):
    for table, column, target in REFERENCES:
        (lost,) = db.execute(
            f"SELECT count(*) FROM {table} WHERE {column} IS NOT NULL AND {column} NOT IN ({target})").fetchone()
        if lost:
            raise ExportError(f"dangling id: {lost} rows of {table}.{column} point to no row")
    (bad,) = db.execute("PRAGMA integrity_check").fetchone()
    if bad != "ok":
        raise ExportError(f"the finished file fails the SQLite integrity check: {bad}")
