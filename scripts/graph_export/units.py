"""The rows of each table of `graph.sqlite`, in the order of their ids (adr-026). Pure functions of the plan."""

import unicodedata

from . import schema


def fold(text):
    """P's fold (`graph_store.fold`): lower case without accents, so that "Moisés" and "moises" compare equal."""
    plain = unicodedata.normalize("NFKD", text.casefold())
    return unicodedata.normalize("NFC", "".join(c for c in plain if not unicodedata.combining(c)))


def source_rows(plan):
    rows = []
    for key in plan.effective:
        row = plan.sources[key]
        rows.append([plan.source_ids[key], row["iri"], row["label"], schema.LICENCE_WORDS.get(key, row["licence"]),
                     row["attribution"], row["url"]])
    return sorted(rows)


def node_rows(plan):
    return [[plan.ids[iri], kind, tail] for iri, (kind, tail) in sorted(plan.nodes.items(), key=lambda i: plan.ids[i[0]])]


def passage_rows(plan):
    return [[plan.ids[iri], first, last] for iri, (first, last) in sorted(plan.passages.items(), key=lambda i: plan.ids[i[0]])]


def label_rows(plan):
    ordered = sorted(plan.labels.items(), key=lambda item: (plan.ids[item[0][0]], item[1], item[0][1]))
    return [[plan.ids[iri], text, fold(text)] for (iri, text), _ in ordered]


def claim_rows(plan):
    rows = [[plan.claim_ids[iri], code, plan.ids[subject], plan.ids[obj], votes, score, plan.source_ids[key]]
            for iri, (code, subject, obj, votes, score, key) in plan.claims.items()]
    return sorted(rows)


def backing_rows(plan):
    return sorted([plan.claim_ids[claim], plan.ids[passage]] for claim, passage in plan.backing)


def edge_rows(plan):
    return sorted([plan.ids[s], code, plan.ids[o]] for s, code, o in plan.edges)


def name_match_rows(plan):
    rows = [[plan.ids[subject], plan.ids[target], method, ambiguous, count, plan.source_ids[key]]
            for subject, target, method, ambiguous, count, key in plan.name_matches]
    return sorted(rows)


def location_rows(plan):
    rows = [[plan.ids[iri], lat, lon, confidence, tag, plan.source_ids[key]]
            for iri, (lat, lon, confidence, tag, key) in plan.locations.items()]
    return sorted(rows, key=lambda row: row[0])


def place_match_rows(plan):
    return sorted([plan.ids[place], claims, plan.source_ids[key]] for place, (claims, key, _) in plan.places.items())


def place_match_location_rows(plan):
    return sorted([plan.ids[place], plan.ids[location]] for place, (_, _, found) in plan.places.items()
                  for location in found)


def describes_rows(plan):
    return sorted([plan.ids[description], plan.ids[target]] for description, target in plan.describes)


UNITS = {
    "source": source_rows, "node": node_rows, "passage": passage_rows, "label": label_rows, "claim": claim_rows,
    "backing": backing_rows, "edge": edge_rows, "name_match": name_match_rows, "location": location_rows,
    "place_match": place_match_rows, "place_match_location": place_match_location_rows,
    "describes": describes_rows,
}


def compute_rows(name, plan):
    return UNITS[name](plan)


def text_lines(plan):
    """The rows of `node-texts.jsonl` as dicts: by class in the order of nodes.vec, then by node id."""
    rows = []
    for name in schema.CLASSES:
        rows += sorted(({"class": name, "id": plan.ids[iri], "text": text} for iri, text in plan.texts[name]),
                       key=lambda row: row["id"])
    return rows
