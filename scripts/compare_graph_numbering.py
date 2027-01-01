#!/usr/bin/env python3
"""Compare the verse numbering of the knowledge graph with the Reina Valera files (TASK-134).

Reads the SQLite index that the `bible-ontology` repository builds (`.cache/graph/index.sqlite`)
and the three files in `bible/`, all read-only. It prints counts, book codes, references, ordinals,
source names and word counts. Section 5 also prints names of people and places: they are the English
labels that the graph takes from TIPNR, not words read from a Bible file. It never prints verse text,
so its output can be committed. It writes nothing and uses no network.

An ordinal is book * 1000000 + chapter * 1000 + verse; verse 999 is the end of a chapter.

Checks:
  1. the shape of each version, and the chapters whose last verse differs between versions;
  2. graph verses that a version lacks, by source. "Other side" marks a passage that is the object of
     an alignment claim (a Hebrew, Latin or Greek number), is never the subject (the English number)
     and comes from no source but TVTMS. A TVTMS passage in no claim is not marked;
  3. ranges with an end that a version lacks, with the same mark, and alignment claims;
  4. verse boundaries that moved between two versions (words that sit in the neighbouring verse);
  5. names: a TIPNR name expected in a verse but found only in a neighbouring verse. It prints the
     reference and the TIPNR label;
  6. names that one version has in a verse and another only in the neighbouring verse. It prints the
     reference only;
  7. with --tvtms: the "last verse" tests of the English column of the TVTMS file.
"""

import argparse
import csv
import os
import re
import sqlite3
import sys
import unicodedata
from collections import Counter, defaultdict
from difflib import SequenceMatcher
from pathlib import Path

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = ("rv_1909", "rvg_2004", "rv_1858")
PAIRS = (("rvg_2004", "rv_1909"), ("rvg_2004", "rv_1858"), ("rv_1909", "rv_1858"))
BOOKS = (
    "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SNG ISA JER LAM EZK "
    "DAN HOS JOL AMO OBA JON MIC NAM HAB ZEP HAG ZEC MAL MAT MRK LUK JHN ACT ROM 1CO 2CO GAL EPH PHP COL 1TH "
    "2TH 1TI 2TI TIT PHM HEB JAS 1PE 2PE 1JN 2JN 3JN JUD REV"
).split()
CHAPTER_END = 999
FIRST_NT_BOOK = 40
MIN_MOVED_WORDS = 3


def ref(ordinal):
    return f"{BOOKS[ordinal // 1000000 - 1]} {ordinal // 1000 % 1000}:{ordinal % 1000}"


def words(text):
    plain = "".join(c for c in unicodedata.normalize("NFD", text) if not unicodedata.combining(c))
    return re.findall(r"[A-Za-z]+", plain)


def load_version(path):
    """Return {ordinal: words} of one Bible file."""
    verses = {}
    with open(path, encoding="utf-8", newline="") as file:
        for row in csv.reader(file):
            if len(row) >= 6 and row[0].isdigit():
                ordinal = int(row[2]) * 1000000 + int(row[3]) * 1000 + int(row[4])
                if ordinal in verses:
                    raise ValueError(f"{os.path.basename(path)}: {ref(ordinal)} appears twice")
                verses[ordinal] = words(row[5])
    if not verses:
        raise ValueError(f"{os.path.basename(path)}: no verse rows")
    return verses


def last_verses(verses):
    last = {}
    for ordinal in verses:
        last[ordinal // 1000] = max(last.get(ordinal // 1000, 0), ordinal % 1000)
    return last


def missing(ordinals, verses, first_book=1):
    return sorted(o for o in ordinals if o // 1000000 >= first_book and o % 1000 != CHAPTER_END and o not in verses)


def moved_boundaries(first, second):
    """Return (ordinal, direction, words moved) where the break after a verse differs between two versions.

    "longer" means that the verse of `second` also holds the start of the next verse of `first`;
    "shorter" means that its end is in the next verse of `second`.
    """
    found = []
    for o in sorted(first):
        if not all(x in version for x in (o, o + 1) for version in (first, second)):
            continue
        a, a2, b, b2 = ([w.lower() for w in v[x]] for v, x in ((first, o), (first, o + 1), (second, o), (second, o + 1)))
        if a == b and a2 == b2:
            continue
        blocks = SequenceMatcher(None, a + a2, b + b2, autojunk=False).get_matching_blocks()
        pairs = [(i + n, j + n) for i, j, size in blocks for n in range(size)]
        longer = sum(i >= len(a) and j < len(b) for i, j in pairs)
        shorter = sum(i < len(a) and j >= len(b) for i, j in pairs)
        # Repeated wording can match across the break; a real move also changes both verse lengths.
        if longer >= MIN_MOVED_WORDS and len(b) > len(a) and len(b2) < len(a2):
            found.append((o, "longer", longer))
        elif shorter >= MIN_MOVED_WORDS and len(b) < len(a) and len(b2) > len(a2):
            found.append((o, "shorter", shorter))
    return found


SOUNDS = (("ph", "f"), ("th", "t"), ("sh", "s"), ("ch", "c"), ("k", "c"), ("qu", "c"), ("z", "s"), ("j", "y"),
          ("i", "y"), ("w", "v"), ("v", "b"), ("h", ""))


def sound_key(name):
    name = "".join(words(name)).lower()
    for old, new in SOUNDS:
        name = name.replace(old, new)
    return re.sub(r"(.)\1", r"\1", name)


def shifted_names(names, verses):
    """Return (names found in their verse, names not matched, {ordinal: names found only in a neighbour})."""
    order = sorted(verses)
    index = {o: i for i, o in enumerate(order)}
    keys = {o: {sound_key(w) for w in verses[o] if w[0].isupper()} for o in order}
    where = defaultdict(set)
    for o, found in keys.items():
        for key in found:
            where[key].add(o)

    def neighbours(o):
        return [order[index[o] + d] for d in (-1, 1) if 0 <= index[o] + d < len(order)]

    same, unmatched, shifted = 0, 0, defaultdict(list)
    for name, expected in sorted(names.items()):
        expected = {o for o in expected if o in index}
        near = {key for o in expected for x in (o, *neighbours(o)) for key in keys[x]}
        target, best = sound_key(name.split(" ")[0]), (0.0, "")
        for key in near:
            shared = 2 * len(expected & where[key]) / (len(expected) + len(where[key]))
            likeness = SequenceMatcher(None, target, key).ratio()
            if likeness >= 0.7 or (shared >= 0.6 and len(expected) >= 4):
                best = max(best, (shared + likeness, key))
        if not best[1]:
            unmatched += len(expected)
            continue
        for o in expected:
            if o in where[best[1]]:
                same += 1
            elif any(x in where[best[1]] and x not in expected for x in neighbours(o)):
                shifted[o].append(name)
    return same, unmatched, dict(shifted)


def moved_names(first, second):
    """Return the verses of `first` with a name that `second` has only in a neighbouring verse of the chapter."""

    def name_keys(version):
        common = {w for found in version.values() for w in found if w.islower()}
        return {o: {sound_key(w) for w in found if len(w) > 2 and w[0].isupper() and w.lower() not in common}
                for o, found in version.items()}

    def holds(keys, name):
        return any(SequenceMatcher(None, name, key).ratio() >= 0.8 for key in keys)

    a, b = name_keys(first), name_keys(second)
    return [o for o in sorted(a) if o in b and any(
        not holds(b[o], name) and any(holds(b.get(x, ()), name) and not holds(a.get(x, ()), name) for x in (o - 1, o + 1))
        for name in a[o])]


def english_last_verse_tests(path):
    """Return {chapter: last verse} from the English KJV column of the condensed part of TVTMS."""
    books = {code.capitalize() if code[0].isalpha() else code[0] + code[1:].capitalize(): n
             for n, code in enumerate(BOOKS, 1)}
    tests, header, reading = {}, [], False
    with open(path, encoding="utf-8-sig", newline="") as file:
        for line in file:
            cells = [cell.strip() for cell in line.split("\t")]
            if cells[0].startswith("#Data"):
                reading = cells[0] == "#DataStart(Condensed)"
            elif reading and cells[0].startswith("$"):
                header = cells
            elif reading and cells[0].startswith("TEST"):
                for title, cell in zip(header[1:], cells[1:]):
                    match = re.fullmatch(r"(\w+)\.(\d+):(\d+)=Last", cell.replace(" ", ""))
                    if title.startswith("English KJV") and match and match[1] in books:
                        tests[books[match[1]] * 1000 + int(match[2])] = int(match[3])
    return tests


def show(title, items):
    print(f"{title}: {len(items)}")
    for item in items:
        print(f"    {item}")


def report(graph, versions, tvtms=None):
    print("== 1. Versions")
    last = {name: last_verses(verses) for name, verses in versions.items()}
    for name, verses in versions.items():
        gaps = sum(last[name].values()) - len(verses)
        print(f"{name}: {len(verses)} verses, {len(last[name])} chapters, {gaps} gaps inside chapters")
    base = VERSIONS[0]
    for name in VERSIONS[1:]:
        differ = [c for c in last[name] if last[name][c] != last[base].get(c)]
        show(f"chapters of {name} whose last verse differs from {base}",
             [f"{ref(c * 1000)[:-2]}: {last[name][c]} against {last[base].get(c)}" for c in differ])

    print("\n== 2. Graph verses that a version lacks")
    bounds, sources = {}, defaultdict(set)
    for iri, start, end, shard in graph.execute("SELECT iri, from_ordinal, to_ordinal, shard FROM passage"):
        bounds[iri] = (start, end)
        sources[iri].add(shard.split("/")[0])
    alignments = graph.execute("SELECT subject, object FROM claim WHERE kind = 'AlignmentClaim'").fetchall()
    subjects, objects = {s for s, _ in alignments}, {o for _, o in alignments}
    only_other_side = {iri for iri in objects - subjects if sources[iri] == {"tvtms"}}
    singles = {iri: pair[0] for iri, pair in bounds.items() if pair[0] == pair[1]}
    for name, verses in versions.items():
        first_book = min(verses) // 1000000
        total = sum(o // 1000000 >= first_book for o in singles.values())
        lacking = missing(singles.values(), verses, first_book)
        other = {o for iri, o in singles.items() if iri in only_other_side}
        print(f"{name}: {len(lacking)} of {total} single verses, {len(other & set(lacking))} of them only on the "
              "other-tradition side of TVTMS")
        for iri, o in sorted(singles.items(), key=lambda pair: pair[1]):
            if o in lacking:
                print(f"    {o} {ref(o)} {','.join(sorted(sources[iri]))}{' (other side)' if o in other else ''}")

    print("\n== 3. Ranges and alignment claims")
    ranges = {iri: pair for iri, pair in bounds.items() if pair[0] != pair[1]}
    print(f"passages {len(bounds)}, ranges {len(ranges)}, to the end of a chapter "
          f"{sum(end % 1000 == CHAPTER_END for _, end in ranges.values())}, across chapters "
          f"{sum(start // 1000 != end // 1000 for start, end in ranges.values())}")
    for name, verses in versions.items():
        first_book = min(verses) // 1000000
        lacking = [iri for iri, pair in ranges.items() if missing(pair, verses, first_book)]
        print(f"{name}: {len(lacking)} ranges with a missing end, "
              f"{sum(iri in only_other_side for iri in lacking)} of them only on the other-tradition side of TVTMS")
        for iri in sorted(set(lacking) - only_other_side):
            print(f"    {iri.rsplit('/', 1)[-1]} {','.join(sorted(sources[iri]))}")
    sides = Counter()
    for pair in alignments:
        sides[tuple(bool(missing(bounds[iri], versions[base])) for iri in pair)] += 1
    print(f"alignment claims {len(alignments)}: English side missing in {base} {sides[True, True] + sides[True, False]}, "
          f"other side missing {sides[True, True] + sides[False, True]}")

    print(f"\n== 4. Verse breaks that moved ({MIN_MOVED_WORDS} words or more)")
    for first, second in PAIRS:
        show(f"{second} against {first}", [f"{o} {ref(o)} is {direction} by {count} words"
                                           for o, direction, count in moved_boundaries(versions[first], versions[second])])

    print("\n== 5. TIPNR names")
    labels = dict(graph.execute("SELECT iri, min(text) FROM label GROUP BY iri"))
    entity = dict(graph.execute("SELECT object, subject FROM claim WHERE predicate LIKE '%#hasForm'"))
    names = defaultdict(set)
    for form, iri in graph.execute("SELECT subject, object FROM claim WHERE predicate LIKE '%#occursIn'"):
        if entity.get(form) in labels:
            names[labels[entity[form]]].add(bounds[iri][0])
    for name, verses in versions.items():
        same, unmatched, shifted = shifted_names(names, verses)
        print(f"{name}: {same} found in their verse, {unmatched} without a Spanish match")
        show("  verses with a name found only in a neighbour",
             [f"{o} {ref(o)}: {', '.join(found)}" for o, found in sorted(shifted.items())])

    print("\n== 6. Names in a neighbouring verse of another version")
    for first, second in PAIRS:
        show(f"{second} against {first}", [f"{o} {ref(o)}" for o in moved_names(versions[first], versions[second])])

    if tvtms:
        print("\n== 7. TVTMS tests of the last verse, English column")
        tests = english_last_verse_tests(tvtms)
        for name in versions:
            here = {c: v for c, v in tests.items() if c in last[name]}
            show(f"{name}: {sum(last[name][c] == v for c, v in here.items())} of {len(here)} hold, failing",
                 [ref(c * 1000 + v) for c, v in here.items() if last[name][c] != v])


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--graph", required=True, help="index.sqlite of a bible-ontology checkout")
    parser.add_argument("--bible", default=os.path.join(ROOT, "bible"), help="folder of the Reina Valera files")
    parser.add_argument("--tvtms", help="tvtms.txt of the same checkout (optional)")
    args = parser.parse_args(argv)
    sys.stdout.reconfigure(encoding="utf-8")
    try:
        versions = {name: load_version(os.path.join(args.bible, f"{name}.csv")) for name in VERSIONS}
        graph = sqlite3.connect(f"{Path(args.graph).resolve().as_uri()}?mode=ro", uri=True)
        try:
            report(graph, versions, args.tvtms)
        finally:
            graph.close()
    except (OSError, ValueError, sqlite3.Error) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
