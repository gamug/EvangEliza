"""The invented facts and the fixed list of calls that the parity recorder makes on P's store.

Everything here is invented: the words are made up and no Bible text is in it. The facts extend the invented index of
the exporter tests (`facts.py`), so that the same rows feed P's store and the exporter, and both
hold the same facts. The extras add what the calls need: ties, limits above 50, fold cases, several places for one
geocoded place and more than five geocoded places for one TIPNR place.
"""

import os
import sys
from dataclasses import dataclass

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.join(ROOT, "scripts"))

from graph_parity.facts import (ADAM, ADAM_TOPIC, BASE, EDEN, EVE, FAITH, GEO_PLACE, HOPE, LOVE,  # noqa: E402
                                   NS, claim_iri, claim_row, default_data, node, passage, shard)
from graph_export import schema  # noqa: E402

# The methods of P's `GraphStore` that the recorder calls, in the order of its source.
METHODS = ("chainable", "neighbours", "claims_for", "claims_from", "claims_to_node", "claim_backing", "name_matches",
           "passage_range", "passages_in", "find_labels", "claims_to_range", "claims_to_object", "source", "label",
           "location", "locations_by_tag", "place_match_locations", "location_source", "described_node", "counts")

BIG = 9223372036854775807  # the largest ordinal that P keeps; a larger one is clamped to it
MANY = 55  # more than the 50 that a limit can reach


@dataclass(frozen=True)
class Case:
    method: str
    args: dict
    expect_error: str = ""  # the name of the exception that P is expected to raise; a run that raises another stops


def ns(name):
    return NS + name


PENA = node("person", "Pena%40Gen.3.1")
STRASSE, FIDELITY, AEON = node("topic", "STRASSE"), node("topic", "FIDELITY"), node("topic", "AEON")
GRACE_A, GRACE_B, GRACE_C = node("topic", "GRACE_A"), node("topic", "GRACE_B"), node("topic", "GRACE_C")
WILD, PADDED, LEVITES = node("topic", "WILD"), node("topic", "PADDED"), node("group", "Levites")
EDEN_TWO = node("location", "Eden2%40Gen.2.9")
DESCRIPTION_TWO = node("description", "Eve%40Gen.2.1/Brief")
TAGS = [node("searchtopic", f"tag{n:02d}") for n in range(MANY)]
GEO_IDS = ("g1", "g2", "g3", "g4", "g5", "g6", "g7", "g10")


def invented_data():
    """The rows of every table of the invented index: the exporter's fixture plus the extras of the recorder."""
    data = default_data()
    passages = [("GEN.1.1-GEN.1.2", 1001001, 1001002, "cross-references"), ("ROM.12.3", 45012003, 45012003, "topic-scores"),
                ("PRO.3.5", 20003005, 20003005, "topic-scores")]
    data["passage"] += [{"iri": passage(r), "from_ordinal": f, "to_ordinal": t, "shard": shard(k, "passage")}
                        for r, f, t, k in passages]
    labels = [(PENA, "Peña", "tipnr"), (STRASSE, "Straße", "nave"), (FIDELITY, "\ufb01delity", "nave"),
              (AEON, "Æon", "nave"), (GRACE_A, "Grace", "nave"), (GRACE_A, "Grace Abounding", "topic-scores"),
              (GRACE_B, "Grace", "nave"), (GRACE_C, "Graceful", "nave"), (WILD, "50% sure_thing", "nave"),
              (PADDED, "  Padded ", "nave"), (LEVITES, "Levites", "tipnr"), (HOPE, "Hope and Faith", "topic-scores"),
              (ADAM, "ADAN", "name-match")]
    labels += [(tag, f"Tag {n:02d}", "topic-scores") for n, tag in enumerate(TAGS)]
    data["label"] += [{"iri": i, "text": t, "shard": shard(k, "label")} for i, t, k in labels]
    claims = [
        claim_row("aa01b", "topicPassage", FAITH, passage("GEN.1.2"), "nave"),
        claim_row("aa05", "topicPassage", FAITH, passage("GEN.1.1-GEN.1.2"), "nave"),
        claim_row("cc02", "relevantTo", LOVE, passage("ROM.12.2"), "topic-scores", score=41.5, votes=5),
        claim_row("cc03", "relevantTo", FAITH, passage("ROM.12.2"), "topic-scores", score=41.5, votes=5),
        claim_row("cc04", "relevantTo", STRASSE, passage("ROM.12.2"), "topic-scores", votes=9),
        claim_row("cc05", "relevantTo", FIDELITY, passage("ROM.12.2"), "topic-scores"),
        claim_row("cc06", "relevantTo", FAITH, passage("ROM.12.3"), "topic-scores", score=10.0, votes=1),
        claim_row("cc07", "relevantTo", AEON, passage("ROM.12.2"), "topic-scores", score=41.5, votes=2),
        claim_row("dd06", "occursIn", PENA, passage("GEN.1.1"), "tipnr"),
        claim_row("dd07", "hasLocation", EDEN, EDEN_TWO, "tipnr"),
        claim_row("dd08", "topicPassage", GRACE_A, passage("GEN.1"), "nave"),
        claim_row("dd09", "topicPassage", GRACE_B, passage("GEN.1"), "nave"),
        claim_row("dd10", "topicPassage", GRACE_C, passage("GEN.1"), "nave"),
        claim_row("dd11", "topicPassage", WILD, passage("GEN.1"), "nave"),
        claim_row("dd12", "topicPassage", PADDED, passage("GEN.1"), "nave"),
        claim_row("dd13", "hasForm", LEVITES, node("form", "Levites-form"), "tipnr"),
        claim_row("dd14", "parentOf", ADAM, PENA, "tipnr"),
        claim_row("gg03", None, ADAM_TOPIC, EVE, "name-match", kind="NameMatch", ambiguous=1,
                  method="exact-normalised", candidate_count=2),
        claim_row("gg04", None, ADAM_TOPIC, ADAM, "name-match", kind="NameMatch", ambiguous=0,
                  method="initial", candidate_count=1),
    ]
    backed = [("aa01b", "GEN.1.2", "nave"), ("aa05", "GEN.1.1-GEN.1.2", "nave"), ("cc02", "ROM.12.2", "topic-scores"),
              ("cc03", "ROM.12.2", "topic-scores"), ("cc04", "ROM.12.2", "topic-scores"),
              ("cc05", "ROM.12.2", "topic-scores"), ("cc06", "ROM.12.3", "topic-scores"),
              ("cc07", "ROM.12.2", "topic-scores"), ("cc07", "ROM.12.3", "topic-scores"),
              ("aa01", "GEN.1.3", "nave")]
    for n, tag in enumerate(TAGS):
        name = f"tg{n:02d}"
        claims.append(claim_row(name, "relevantTo", tag, passage("PRO.3.5"), "topic-scores", score=float(n % 5),
                                votes=n % 7))
        backed.append((name, "PRO.3.5", "topic-scores"))
    for geo in GEO_IDS:
        if geo != "g1":
            claims.append(claim_row(f"pm-{geo}", None, node("geocoded-place", geo), EDEN, "place-match",
                                    kind="PlaceMatch", ambiguous=0, method="name-match", candidate_count=1))
    data["claim"] += claims
    data["backed"] += [{"claim": claim_iri(c), "passage": passage(p), "shard": shard(k)}
                       for c, p, k in backed]
    data["edge"] += [{"subject": ADAM, "predicate": ns("parentOf"), "object": PENA, "shard": shard("tipnr")},
                     {"subject": FAITH, "predicate": ns("hasSubtopic"), "object": GRACE_A, "shard": shard("nave")},
                     {"subject": FAITH, "predicate": ns("hasSubtopic"), "object": GRACE_B, "shard": shard("nave")},
                     {"subject": FAITH, "predicate": ns("hasSubtopic"), "object": STRASSE, "shard": shard("nave")},
                     {"subject": FAITH, "predicate": ns("parentTopic"), "object": HOPE, "shard": shard("nave")}]
    locations = [(EDEN_TWO, 31.75, 35.5, None, "Eden", "tipnr")]
    for n, geo in enumerate(GEO_IDS):
        locations.append((node("location", f"openbible-{geo}-1"), 30.0 + n, 34.0 + n, (0.5, 0.9)[n % 2] if n < 6 else None,
                          "Eden" if n in (2, 3) else None, "geocoding"))
    locations += [(node("location", f"openbible-g2-{n}"), 40.0 + n, 30.0, 0.25, None, "geocoding") for n in range(2, 9)]
    locations += [(node("location", f"cap-{n:02d}"), 20.0 + n, 20.0, (None, 0.5, 0.75)[n % 3], "Cap", "tipnr")
                  for n in range(12)]
    locations.append((node("location", "openbible-g1-2"), 30.25, 34.25, 0.5, None, "geocoding"))
    data["location"] = [row for row in data["location"] if row["iri"] != node("location", "openbible-g1-1")]
    data["location"] += [{"iri": i, "latitude": a, "longitude": b, "confidence": c, "tipnr_tag": g,
                          "shard": shard(k, "location")} for i, a, b, c, g, k in locations]
    data["describes"] += [{"description": DESCRIPTION_TWO, "target": EVE, "shard": shard("tipnr", "description")}]
    data["rows"]["AiDescription"].append((DESCRIPTION_TWO, "Another invented description."))
    return data


def claim_order(data):
    """The IRIs of the claims that the exporter keeps in `claim`, in the order of their ids (ranked by IRI bytes)."""
    wrong = {passage(ref) for ref in schema.NAVE_WRONG_REFERENCES}  # Nave's wrong references go with their claims
    kept = [row["iri"] for row in data["claim"]
            if not (row["source"] == node("source", "nave") and {row["subject"], row["object"]} & wrong)
            and row["kind"] in ("Claim", "AlignmentClaim") and row["predicate"] is not None
            and row["predicate"][len(schema.NAMESPACE):] not in schema.DROPPED_CLAIM_PREDICATES
            and row["predicate"][len(schema.NAMESPACE):] in schema.PREDICATE_CODE]
    return sorted(set(kept), key=lambda iri: iri.encode("utf-8"))


def _case(method, **args):
    return Case(method, args)


_TOPIC_PREDICATES = [ns("topicPassage"), ns("relevantTo")]
_EDGE_PREDICATES = [ns("parentTopic"), ns("seeAlso"), ns("hasSubtopic"), ns("siblingOf"), ns("parentOf")]

CASES = (
    _case("chainable"),
    _case("neighbours", iri=FAITH, properties=_EDGE_PREDICATES),
    _case("neighbours", iri=FAITH, properties=[ns("hasSubtopic"), ns("hasSubtopic")]),
    _case("neighbours", iri=ADAM, properties=_EDGE_PREDICATES),
    _case("neighbours", iri=FAITH, properties=[]),
    _case("neighbours", iri=passage("GEN.1.1"), properties=[ns("crossReference")]),
    _case("neighbours", iri=node("topic", "NOBODY"), properties=_EDGE_PREDICATES),
    _case("claims_for", subject=FAITH, predicate=ns("topicPassage"), obj=passage("GEN.1.2")),
    _case("claims_for", subject=ADAM_TOPIC, predicate=None, obj=ADAM),
    _case("claims_for", subject=FAITH, predicate=ns("topicPassage"), obj=passage("PRO.3.5")),
    _case("claims_from", subject=FAITH, predicates=_TOPIC_PREDICATES),
    _case("claims_from", subject=FAITH, predicates=_TOPIC_PREDICATES, limit=1),
    _case("claims_from", subject=FAITH, predicates=_TOPIC_PREDICATES, limit=2),
    _case("claims_from", subject=FAITH, predicates=_TOPIC_PREDICATES, limit=0),
    _case("claims_from", subject=FAITH, predicates=_TOPIC_PREDICATES, limit=-5),
    _case("claims_from", subject=FAITH, predicates=[]),
    _case("claims_from", subject=LOVE, predicates=[ns("topicPassage")]),
    _case("claims_from", subject=ADAM, predicates=[ns("siblingOf"), ns("parentOf")]),
    _case("claims_to_node", obj=passage("ROM.12.2"), predicates=[ns("relevantTo")]),
    _case("claims_to_node", obj=passage("PRO.3.5"), predicates=[ns("relevantTo")], limit=100),
    _case("claims_to_node", obj=passage("PRO.3.5"), predicates=[ns("relevantTo")], limit=0),
    _case("claims_to_node", obj=passage("PRO.3.5"), predicates=[ns("relevantTo")], limit=1),
    _case("claims_to_node", obj=EVE, predicates=[ns("siblingOf"), ns("parentOf")]),
    _case("claims_to_node", obj=EVE, predicates=[]),
    _case("claim_backing", claim_iri=claim_iri("cc07")),
    _case("claim_backing", claim_iri=claim_iri("aa01b")),
    _case("claim_backing", claim_iri=claim_iri("nothing")),
    _case("name_matches", iri=ADAM_TOPIC),
    _case("name_matches", iri=ADAM),
    _case("name_matches", iri=EVE),
    _case("name_matches", iri=FAITH),
    _case("passage_range", iri=passage("GEN.1.1")),
    _case("passage_range", iri=passage("GEN.1")),
    _case("passage_range", iri=passage("GEN.9.9")),
    _case("passages_in", from_ordinal=1001001, to_ordinal=1001001, limit=10),
    _case("passages_in", from_ordinal=1001001, to_ordinal=1001003, limit=10),
    _case("passages_in", from_ordinal=1001001, to_ordinal=1001003, limit=3),
    _case("passages_in", from_ordinal=1001002, to_ordinal=1001999, limit=100),
    _case("passages_in", from_ordinal=1001001, to_ordinal=1001003, limit=0),
    _case("passages_in", from_ordinal=1001001, to_ordinal=1001003, limit=-1),
    _case("passages_in", from_ordinal=1001999, to_ordinal=1001001, limit=10),
    _case("passages_in", from_ordinal=0, to_ordinal=BIG, limit=4),
    _case("find_labels", text="adan"),
    _case("find_labels", text="ADÁN"),
    _case("find_labels", text="Adán", kinds=["person"]),
    _case("find_labels", text="Adan", kinds="topic"),
    _case("find_labels", text="ad", kinds=["topic", "person"], limit=1),
    _case("find_labels", text="pena"),
    _case("find_labels", text="PEÑA"),
    _case("find_labels", text="strasse"),
    _case("find_labels", text="STRAßE"),
    _case("find_labels", text="fidelity"),
    _case("find_labels", text="\ufb01delity"),
    _case("find_labels", text="aeon"),
    _case("find_labels", text="æon"),
    _case("find_labels", text="grace"),
    _case("find_labels", text="grace", limit=2),
    _case("find_labels", text="grace", limit=0),
    _case("find_labels", text="ace"),
    _case("find_labels", text="%"),
    _case("find_labels", text="_"),
    _case("find_labels", text="50%"),
    _case("find_labels", text="sure_thing"),
    _case("find_labels", text="padded"),
    _case("find_labels", text="  PADDED  "),
    _case("find_labels", text=""),
    _case("find_labels", text="   "),
    _case("find_labels", text="hope"),
    _case("find_labels", text="hope", kinds=["searchtopic"]),
    _case("find_labels", text="hope", kinds=["SEARCHTOPIC"]),
    _case("find_labels", text="hope", kinds=["group"]),
    _case("find_labels", text="levites", kinds=["group"]),
    _case("find_labels", text="hope", kinds=[]),
    _case("find_labels", text=None),
    _case("find_labels", text="tag", limit=100),
    _case("find_labels", text="tag", limit=-3),
    _case("find_labels", text="tag 07"),
    _case("find_labels", text="nothing like this"),
    _case("claims_to_range", from_ordinal=45012002, to_ordinal=45012002),
    _case("claims_to_range", from_ordinal=45012002, to_ordinal=45012003),
    _case("claims_to_range", from_ordinal=45012002, to_ordinal=45012003, limit=2),
    _case("claims_to_range", from_ordinal=45012002, to_ordinal=45012003, predicates=[ns("relevantTo")], limit=3),
    _case("claims_to_range", from_ordinal=45012002, to_ordinal=45012003, predicates=[ns("topicPassage")]),
    _case("claims_to_range", from_ordinal=1001001, to_ordinal=1001999),
    _case("claims_to_range", from_ordinal=1001001, to_ordinal=1001003, predicates=[ns("topicPassage")], limit=1),
    _case("claims_to_range", from_ordinal=1001003, to_ordinal=1001001),
    _case("claims_to_range", from_ordinal=20003005, to_ordinal=20003005, limit=100),
    _case("claims_to_range", from_ordinal=20003005, to_ordinal=20003005, limit=0),
    _case("claims_to_range", from_ordinal=0, to_ordinal=BIG, limit=5),
    _case("claims_to_range", from_ordinal=-2 ** 63 - 1, to_ordinal=1001003, predicates=[], limit=3),
    _case("claims_to_range", from_ordinal=1001001, to_ordinal=1001003, predicates=[]),
    _case("claims_to_object", from_ordinal=45012002, to_ordinal=45012003),
    _case("claims_to_object", from_ordinal=45012002, to_ordinal=45012002, inside=True),
    _case("claims_to_object", from_ordinal=45012002, to_ordinal=45012003, inside=True, limit=3),
    _case("claims_to_object", from_ordinal=1001001, to_ordinal=1001003, predicates=[ns("topicPassage")]),
    _case("claims_to_object", from_ordinal=1001001, to_ordinal=1001003, predicates=[ns("topicPassage")], inside=True),
    _case("claims_to_object", from_ordinal=1001001, to_ordinal=1001999, inside=True, limit=4),
    _case("claims_to_object", from_ordinal=1001003, to_ordinal=1001001),
    _case("claims_to_object", from_ordinal=20003005, to_ordinal=20003005, limit=100),
    _case("claims_to_object", from_ordinal=20003005, to_ordinal=20003005, limit=1),
    _case("claims_to_object", from_ordinal=-2 ** 63 - 1, to_ordinal=1001003, predicates=[], limit=3),
    _case("claims_to_object", from_ordinal=1001001, to_ordinal=1001003, predicates=[]),
    _case("source", iri=node("source", "nave")),
    _case("source", iri=node("source", "cross-references")),
    _case("source", iri=node("source", "nothing")),
    _case("label", iri=ADAM),
    _case("label", iri=GRACE_A),
    _case("label", iri=PADDED),
    _case("label", iri=node("topic", "NOBODY")),
    _case("location", iri=EDEN_TWO),
    _case("location", iri=node("location", "openbible-g1-2")),
    _case("location", iri=node("location", "openbible-g7-1")),
    _case("location", iri=node("location", "nowhere")),
    _case("locations_by_tag", tag="Eden"),
    _case("locations_by_tag", tag="Eden", limit=1),
    _case("locations_by_tag", tag="Eden", limit=100),
    _case("locations_by_tag", tag="Eden", limit=0),
    _case("locations_by_tag", tag="Cap", limit=100),
    _case("locations_by_tag", tag="Cap", limit=10),
    _case("locations_by_tag", tag="eden"),
    _case("locations_by_tag", tag=""),
    _case("locations_by_tag", tag="Nowhere"),
    _case("place_match_locations", place=EDEN),
    _case("place_match_locations", place=EDEN, limit=1),
    _case("place_match_locations", place=EDEN, limit=2),
    _case("place_match_locations", place=EDEN, limit=100),
    _case("place_match_locations", place=EDEN, limit=10),
    _case("place_match_locations", place=ADAM),
    _case("place_match_locations", place=GEO_PLACE),
    _case("location_source", iri=EDEN_TWO),
    _case("location_source", iri=node("location", "openbible-g2-1")),
    _case("location_source", iri=node("location", "nowhere")),
    _case("described_node", description=node("description", "Adam%40Gen.1.1/Brief")),
    _case("described_node", description=DESCRIPTION_TWO),
    _case("described_node", description=node("description", "none")),
    _case("counts"),
)

BASE_IRI = BASE  # the base of the invented IRIs, for the vocabulary check
