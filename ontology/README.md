# Knowledge graph for Evangeliza: conclusions

Written 2026-12-18 from the owner's answers to the open questions of the four research notes in this folder. This is the **summary of what was concluded**; the detail and the evidence are in the notes. Nothing here changes `.sdd/` or `adr.md`. Everything marked **Needs approval** must still pass the gates of TASK-134 and TASK-135 (user approval, adr-018) before any code.

| Note | Subject | Verdict in one line |
|---|---|---|
| [`stepbible-data.md`](stepbible-data.md) | STEPBible-Data (Tyndale House) | **Use TIPNR** (people, places, genealogy) and TVTMS (verse numbering) |
| [`naves-topical-bible.md`](naves-topical-bible.md) | Nave's Topical Bible (via `BradyStephenson/bible-data`) | **Use** for concepts; fix one truncated entry |
| [`openbible-info.md`](openbible-info.md) | OpenBible.info (three separate datasets) | **Use** cross references, topical Bible and geocoding, labelled |
| [`bible-ontology.md`](bible-ontology.md) | Bible Ontology (bibleontology.org) | **Design reference only**; not used as data (largely AI-drafted) |

---

## 1. What was found

- **There is no ready-made ontology that is both human-made and complete.** The Bible Ontology is a real ontology (typed relations, certainty, voice) but most of its graph was drafted by AI, which the owner does not want as the base.
- **STEPBible-Data, Nave's and OpenBible.info are data, not ontologies.** STEPBible is tab-separated datasets, Nave's is a topical index, and OpenBible.info is a site that hosts three unrelated datasets plus experiments. None has typed relations beyond family links.
- Combined, they cover what FR-050 asks for ("concepts, characters, and theological relationships"), but the "relationships" are **links and groupings**, not typed theological claims. The Bible Ontology's typed layer is what would be missing, and it is deliberately left out.
- The three data sources are mostly human-made and open. The exceptions (AI-written parts) are named in section 4.

---

## 2. Decisions (the owner's answers)

| # | Question | Decision |
|---|---|---|
| 1 | Source mix for the Release 4 graph | **TIPNR + Nave's + OpenBible cross references.** The Bible Ontology stays a design reference only. |
| 2 | AI-written content | **Show TIPNR descriptions with an AI label**, kept in a separate field and shown **only when Interpretación IA is on** (decision 10). The Bible Ontology data and the OpenBible Labs items are not used. |
| 3 | Source of the Nave's text | **Brady CSV, with the cut entry patched.** Get the complete `JESUS, THE CHRIST` entry once by hand from CCEL in a browser and store it as a small patch. |
| 4 | Spanish labels | **English label plus the Spanish verse text of the active version.** No translation task in Release 4. |
| 5 | Which cross references to import | **The most voted: 10 votes or more** (about 46,000 links). An Adventist selection comes later (section 5). |
| 6 | Cross references with a verse range as target (26%) | **Store ranges as from-to**; the query returns every verse in the range. |
| 7 | OpenBible Topical Bible and Geocoding | **Include both, labelled.** Topics go in a separate table marked "what people search for", never merged with Nave's. Geocoding adds place confidence and joins to TIPNR by ID. |
| 8 | Licences | **Accept the declared licences** (CC BY 4.0 statements and file headers) and record attribution. No extra verification step. |
| 9 | Verse mapping to Reina Valera | **Use TVTMS (STEPBible) as the method**, tested on the real files with invented fixtures under RSK-012; the final choice is confirmed with those results. |
| 10 | Interpretación IA | A proposed setting, defined in section 3 (**off by default, global, in Ajustes > IA, for Pensamiento profundo and Buscar en detalle**). |
| 11 | Nave's headings types | **Join to TIPNR by name; every other heading stays an untyped topic.** No AI, no guessing. |

Consequences worth keeping in view:

- Decision 2 keeps AI-written text in the app (only the TIPNR person descriptions, in a separate, labelled field). The field can still be switched off without losing any link or reference.
- Decision 8 accepts risks the notes flagged and that were **not** verified: Nave's 1896 text is only said to be public domain by secondary sources; the Brady CSV contains some edited wording; the cross-reference file's public-domain Treasury of Scripture Knowledge origin was not checked; TIPNR has no `LICENSE` file; OpenBible.info has no terms page. These stay recorded as **accepted risks**, to be revisited if the app is ever sold.
- Decision 7 brings in two noisy sources. The topic list reflects web searches (it contains items such as a film title), so the labelling and the separate table are not optional.

---

## 3. The planned graph

### Sources and what each supplies

| Source | Supplies | Rows (counted in the notes) | AI content | Licence as declared |
|---|---|---|---|---|
| **TIPNR** (STEPBible) | People, places, other proper nouns; parents, siblings, partners, offspring; all references; place map links | about 4,250 records | `@Brief`, `@Short`, `@Article` descriptions (Claude 3 Opus, 2024): **kept, labelled** | CC BY 4.0, credit STEP Bible and Tyndale House |
| **TVTMS** (STEPBible) | Verse-numbering rules between traditions | 5.8 MB file | None | CC BY 4.0 |
| **Nave's** (Brady CSV) | Concepts: 5,319 headings, nested subtopics, 4,511 "See" links, about 41,000 verse references | 5,319 headings | None | CC BY 4.0 on the CSV; underlying 1896 work believed public domain |
| **OpenBible cross references** | Verse → verse links with votes | 344,799 pairs, **about 46,000 imported** (10+ votes) | None | CC BY (file header) |
| **OpenBible Topical Bible** | Topic → passage with a score | 6,714 topics, 71,409 rows | None (vote and search based) | CC BY |
| **OpenBible Geocoding** | Place coordinates, confidence, links to Wikidata and TIPNR | 1,342 places | None | CC BY 4.0 (OpenStreetMap parts ODbL, images vary) |
| Bible Ontology | Nothing imported; design ideas only (certainty, voice, claim with verse) | | Mostly AI-drafted | CC BY 4.0 |

### Tables (a proposal for adr-018, not a decision)

The default of the plan stands: a **read-only asset database built by `index-builder`**, queried with SQLite `WITH RECURSIVE`.

| Table | Purpose | Key columns |
|---|---|---|
| `person_place` | TIPNR individuals | tag, category, type, label_en, brief/short/article (AI) in a separate table |
| `family_edge` | TIPNR family links | from_tag, to_tag, kind (parent, sibling, partner, offspring), marker (`?`, `d`, `a`, `f`) |
| `name_ref` | TIPNR references | tag, form, b, c, v (adr-009 `b-c-v`) |
| `place_geo` | Geocoding | tag, lat, lon, confidence, wikidata_id |
| `topic` | Nave's headings | id, label_en, section |
| `topic_edge` | Nave's structure | parent, child, kind (`sub` or `see`) |
| `topic_verse` | Nave's references | topic, b, c, v_from, v_to |
| `xref` | Cross references (10+ votes) | from verse, to verse range, votes |
| `search_topic`, `search_topic_verse` | OpenBible topical Bible, **separate and labelled** | topic, passage, score |
| `meta` | Provenance | source name, pinned commit or file date, licence, attribution text |

Query rules proposed: recursion only along family edges, `sub` and `see` edges and cross references; a maximum depth; a visited-set against "See" loops; every result returns the verses of the edges used and the **source label** (so the model and the user can tell Nave's from "what people search for"). A path is treated as no stronger than its weakest link (the Bible Ontology's rule, kept as a design idea).

### What the graph can and cannot answer

- **Can:** who a person is and their family; where a place is; which verses name them; which topics a verse is filed under; related verses by cross reference; related topics by "See" links.
- **Cannot:** typed claims ("X fulfils Y", "A accuses B"), certainty per link, who said what. Pensamiento profundo must describe results as "indexed under ... by Nave", "cross-referenced (TSK / OpenBible votes)", never as a theological conclusion.

### How insight is produced

The graph does not draw theological conclusions; the AI model does. The graph decides **what the model reads**:

1. It chains connected material: a concept (a Nave's topic) to its subtopics, "See" links and verses; those verses to strongly voted cross references; and the people and places in them (TIPNR).
2. It can report **overlaps** between two concepts, for example that two topics list the same passages. This is a computed fact about the indexes, not a statement about what the Bible teaches.
3. The model receives the outline, the verses of the active version and the links, and writes the synthesis. That synthesis is **interpretation**. Under FR-022 (Análisis bíblico) the app must prioritise the verses, label interpretations as interpretations and acknowledge disagreement.

Because the graph has no typed relations and no certainty per link, it cannot say *why* two things are connected or how sound a connection is. Richer machine-made suggestions would need typed links, which this selection of sources does not contain (see section 5 for a possible curated layer).

### Interpretación IA (requested feature, proposed)

The owner asked that AI interpretation of the presented facts be an explicit, separate feature, so that it is never mistaken for a confirmed fact:

- A new switch in Ajustes called **"Interpretación IA"**.
- When it is **on**, the two AI modes, **Pensamiento profundo and Buscar en detalle**, add a **summarising text at the end** of their answer. Buscar (exact words) never does.
- That text is **clearly flagged as AI-generated** (a visible label, not only a footnote), and is kept apart from the facts above it (verses, topics, links, people), which keep their source labels.
- When it is **off**, Buscar en detalle keeps its retrieval (the AI expands the query, the search runs on the device) and lists the verses found, with no written answer, and Pensamiento profundo is unavailable: tapping it explains, step by step, how to turn the switch on (owner, 2026-12-21).

Decisions taken (2026-12-18):

| Point | Decision |
|---|---|
| Default | **Off.** By default Buscar en detalle answers with verses only and Pensamiento profundo is unavailable. |
| Off: Buscar en detalle (2026-12-21) | It still works as retrieval-augmented search (FR-049): the provider expands the query and each expanded query runs on the local Bible indexes, so **a provider and key are still needed**. It lists the **n verses retrieved** and writes no answer (no synthesis request). n is the existing setting in Ajustes > Buscar (5 to 30, default 15). |
| Off: Pensamiento profundo (2026-12-21) | **Unavailable.** Tapping it sends nothing and shows how to turn the switch on, step by step. |
| Scope | **One global setting** in **Ajustes > IA**, next to the other AI settings. It is not stored per chat, so no chat schema change is needed. |
| Modes | **Pensamiento profundo and Buscar en detalle.** Buscar (exact words) never shows it. |
| Label | A visible tag **"Interpretación generada por IA"** above the text, plus a short line: **"No es un hecho confirmado; contrasta con los versículos."** |
| Rules for the summary | **Cite only verses sent in the request** (AC-FR049-02, checked by the TASK-103 extraction); **keep it proportionate to the connections found** (see the Length row), with a maximum set in the design; **keep it separate** from the facts above it. |
| Other AI-written text | The **TIPNR person descriptions** (Claude 3 Opus, 2024) appear **only behind the same switch**, with the same AI label. The same switch controls these descriptions and the summary. It does not govern other AI features such as Crear prédica (FR-051). |
| Length | **It depends on the connections found.** If the graph shows little interconnectivity for the question, the summary is short; if it shows many connections, it is longer. The measure of interconnectivity and the limits are set in the design (section 3, proposed FR). |
| Disagreements | Not listed as a rule of this feature by the owner, but **FR-022 still applies** (acknowledge significant disagreements), so the summary prompt must keep it. |

This is a **proposal recorded here, not yet a requirement.** It still needs a new FR number with acceptance criteria, a settings item (a change to the Ajustes design, WI-039 style), the measure of interconnectivity that sets the length, and the exact prompt wording; it touches TASK-137 and FR-022. No code before those are approved. A draft of the FR follows.

### Draft FR for Interpretación IA (proposal for approval; not in `.sdd/`)

Written in the format of `.sdd/SPEC.md`. **The number is a placeholder** (the next free number there is FR-052; confirm when amending SPEC). Priority and release are proposals. **Release is an open choice:** Release 4 fits Pensamiento profundo (it needs the graph), but Buscar en detalle (FR-049, Release 1) does not need the graph, so its part could ship earlier as a separate FR.

| ID | Requirement | Priority | UC | Release | Acceptance |
|---|---|---|---|---|---|
| `FR-052` | WHERE the Reader has turned on "Interpretación IA" in Ajustes > IA, the system shall end an AI answer in `Pensamiento profundo` or `Buscar en detalle` with a short summary text that is visibly flagged as AI-generated, kept apart from the sourced material, citing only verses sent in the request, and sized by how interconnected the retrieved graph material is. WHILE the switch is off, `Buscar en detalle` shall list only the verses retrieved by its expanded queries, without a written answer, and `Pensamiento profundo` shall be unavailable and, when tapped, show the steps to turn the switch on. | Should Have | `UC-005` | Release 4 | `AC-FR052-01`, `AC-FR052-02`, `AC-FR052-03` |

```gherkin
- AC-FR052-01:
  SCENARIO: The setting is off by default
    GIVEN a new installation
    WHEN the Reader opens Ajustes > IA
    THEN "Interpretación IA" is off
    AND no answer contains an AI summary or an AI-written person description

  SCENARIO: Buscar en detalle with the setting off
    GIVEN "Interpretación IA" is off
    WHEN the Reader submits a query in Buscar en detalle
    THEN the provider is asked to expand the query and each expanded query runs on the local Bible indexes (AC-FR049-02)
    AND the app lists the retrieved verses, at most the configured maximum (default 15)
    AND no synthesis request is made and no written answer is shown

  SCENARIO: Pensamiento profundo with the setting off
    GIVEN "Interpretación IA" is off and the knowledge graph has shipped
    WHEN the Reader taps Pensamiento profundo
    THEN the mode is not selected and nothing is sent
    AND the app shows the steps to turn it on

  SCENARIO: The summary is flagged and separate
    GIVEN "Interpretación IA" is on
    WHEN a Pensamiento profundo or Buscar en detalle answer completes
    THEN the answer ends with a block labelled "Interpretación generada por IA"
    AND the block carries the line "No es un hecho confirmado; contrasta con los versículos."
    AND the sourced material above it keeps its source labels
    AND Buscar (exact words) never shows the block

- AC-FR052-02:
  SCENARIO: The summary cites only sent verses
    GIVEN "Interpretación IA" is on and the request carried the verses V
    WHEN the summary is generated
    THEN every biblical reference in the summary is in V
    AND a reference not in V is not shown

  SCENARIO: The summary follows Análisis bíblico
    GIVEN "Interpretación IA" is on
    WHEN the summary is generated
    THEN it labels interpretation as interpretation and acknowledges significant disagreements (FR-022)

- AC-FR052-03:
  SCENARIO: Length follows the connections found
    GIVEN the graph returns few connections for the question
    WHEN the summary is generated
    THEN it is short

  SCENARIO: A richly connected question gets a longer summary
    GIVEN the graph returns many connections for the question
    WHEN the summary is generated
    THEN it is longer, within a maximum set in the design
```

Open points for the design stage: the connection measure and the length bands (for example number of distinct topics, cross references and people linked to the sent verses); the Ajustes > IA mockup; the exact prompt; the state of the setting in an exported or restored backup (a schema question, needs approval if stored in the database).

---

## 4. Known problems to fix in the importer

| Problem | Source | Plan |
|---|---|---|
| `JESUS, THE CHRIST` is cut off at 32,767 characters, mid-reference | Brady CSV | Apply the hand-made CCEL patch |
| 69 lines with scan artefacts (`[2601]GOD`, `-0F MAN`) | Brady CSV | Cleaning rules, with tests |
| References are free text, about 1,040 to whole chapters, some cross-chapter ranges | Nave's | A reference parser with tests; keep ranges as ranges |
| Only 3,184 of 4,511 "See" targets match a heading exactly | Nave's | Resolution rules and a review pass for the rest |
| Headings mix people, places, objects and ideas with no type | Nave's | Join to TIPNR by name where possible; leave the rest untyped |
| English versification | TIPNR, Nave's, cross references | Verse mapping (decision 9, open) |
| Odd record format, byte-order mark, mixed lines | TIPNR | A tested parser in `index-builder`, pinned commit |
| The raw TIPNR file must not be reposted | TIPNR header | The importer downloads a pinned commit; the repository keeps no raw copy |
| `TTESV` is CC BY-NC and carries ESV text | STEPBible repository | Never imported |
| Geocoding data frozen since 2021 | OpenBible | Accept; pin the commit |
| Topical Bible mixes news and culture items | OpenBible | Separate labelled table; do not mix with Nave's |

---

## 5. The Adventist selection (future design)

The owner asked for an Adventist-related selection, and clarified it in two parts:

1. **Release 4 imports the most voted** cross references (10 votes or more), as in decision 5.
2. **The Adventist "depuration" comes in a later release: the second release of the knowledge graph** (confirmed by the owner on 2026-12-18; not Release 2 of the app).
3. **How it will be built is future design.** The idea is to **provide Adventist bibliography** and use it to set up the selection. The sources, the selection rule and who defines it are **not decided**.

Points to settle before that design starts:

- **FR-022** says AI answers must never present a denominational position as the only one, and the product aims at no denominational bias. An Adventist selection must therefore be a **labelled, switchable lens** or an amendment of the product documents; it cannot be a silent filter of the neutral graph. **Needs approval**, with a new FR.
- The sources chosen for Release 4 are **not** Adventist-specific, so the lens needs its own input (the bibliography the owner will provide) and a rule that is reviewable by a person, not guessed by AI.
- Nothing about it should be written into `.sdd/` documents until this is confirmed.

---

## 6. Steps ahead

Each follows the Evangeliza workflow (Read, Design, Code, Verify). None has started.

| Step | Task | What happens | Gate |
|---|---|---|---|
| 1 | **TASK-134** | Record in WI-040 of `.sdd/PLAN.md`: the source mix (decision 1), AI labelling (2), the Nave's source and patch (3), Spanish labels (4), the vote threshold and ranges (5, 6), the OpenBible parts (7), accepted licences (8). Add the Bible Ontology as a rejected-as-data candidate with the reason. Add the owner's Adventist note as a future item. | **User approval** |
| 2 | Measurement | Outside the repository, import the sources into a scratch database; count rows, resolvable "See" targets, unparseable references and verses that fail the mapping; measure the file size against RSK-018. | None |
| 3 | **RSK-012 / verse mapping** | Test TVTMS on the three Reina Valera files with invented fixtures; decide the method (decision 9). | Decision |
| 4 | **TASK-135** | Propose adr-018 with the tables above, the maximum depth, the "See" loop guard, the size budget and the migration plan. | **User approval** (adr-018 stays Proposed until then) |
| 5 | **TASK-136** | Importer in `index-builder` and traversal queries, with tests on invented data only (never the raw files or licensed Bible text). A new dependency (for example a CSV reader) needs approval. | Gate |
| 6 | **TASK-137** | Pensamiento profundo: traverse the graph, fetch the verses of the **active version**, label each result with its source, show TIPNR descriptions with the AI label, add attribution in Ajustes > Acerca de. If the owner confirms it, the optional **Interpretación IA** summary (section 3) is added here or in its own task, and it must also cover the Buscar en detalle answer, which is built by a different task. | Gate |
| 7 | Later | The Adventist lens (section 5) as its own work item after the owner provides the bibliography and approves the product change. | **User approval** |

### Attribution lines the app will need

STEP Bible (www.STEPBible.org) and Tyndale House, Cambridge; Orville J. Nave (1896) as transcribed in Brady Stephenson's *BibleData* (CC BY 4.0); OpenBible.info (cross references, topical Bible, geocoding), with OpenStreetMap contributors where its data is used.

---

## 7. Still open

1. **Confirming TVTMS** as the verse-mapping method once RSK-012 gives results (decision 9).
2. **Whether the Adventist selection needs its own FR** (section 5); it is the second release of the graph.
3. **Who supplies the Adventist bibliography**, and the rule that turns it into a selection.
4. Whether to **ask STEPBible and the other authors for written confirmation** of the licences later (the owner chose not to verify now).
5. The **size** of the final database (not measured).
6. **Interpretación IA design**: the Ajustes > IA mockup and how the flagged block looks in the chat.
7. **Approval of the draft FR for Interpretación IA** (section 3): its number, acceptance criteria, the connection measure and length bands, and the exact prompt wording.
8. **SPEC amendment for the off state** (needs approval): the switch is off by default, so Buscar en detalle, shipped in Release 1 with a written answer (FR-049, AC-FR049-02), would by default list the retrieved verses only. `.sdd/SPEC.md` and the Charlar design must change before any code.
9. **Wording of the Pensamiento profundo steps** (proposal): "1. Abre Ajustes. 2. Entra en IA. 3. Elige un proveedor y guarda tu clave, si aún no lo hiciste. 4. Activa «Interpretación IA». 5. Vuelve a Charlar y elige Pensamiento profundo." Before Release 4 the mode keeps the text of AC-FR049-03.
10. **Off state without a vector index**: only the index of RVG 2004 ships in the app; the others are downloaded (adr-019). Decide what Buscar en detalle shows when the active version has none.
