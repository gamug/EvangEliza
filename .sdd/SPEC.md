# Specification

## Functional requirements

### FR-001 — Discover and initialize the project

The project must complete the ordered Work Items in [`PLAN.md`](./PLAN.md). The hierarchy is strictly:

```text
FR-001
└── Work Items
    └── Tasks
```

FR-001 does not define the project's purpose, scope, product, stack, or architecture in advance. Those decisions are discovered through WI-001 and then applied by the remaining Work Items. FR-001 is reserved for initialization: the product requirements discovered in WI-001 are numbered from `FR-002`, and `validate_discovery.py` rejects an `FR-001` row in `docs/PRODUCT.md`.

### Product requirements (FR-002 to FR-051)

The product requirements come from section 3 of [`docs/PRODUCT.md`](../docs/PRODUCT.md), which holds the authoritative EARS statements, and are numbered from `FR-002`. The table repeats them with their release from the roadmap in section 7. Their Work Items are planned in [`PLAN.md`](./PLAN.md): WI-008 to WI-039 cover Phase 0 and Release 1, WI-043 designs the screens of the AI modes and WI-044 builds the Settings AI screen, and the Work Items of later releases are added when each release starts.

| Requirement | Statement | Priority | Use case | Release | Acceptance scenarios |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FR-002` | The system shall store the Bible text of every installed version in a local database so that reading works without internet. | Must Have | `UC-001` | Release 1 | `US-001` |
| `FR-003` | WHEN the Reader selects a book and chapter, the system shall display that chapter with verse numbers in the selected version within 1 second. | Must Have | `UC-001` | Release 1 | `US-001` |
| `FR-004` | The system shall offer light, dark, and sepia themes and a configurable font size for the reader. | Must Have | `UC-001` | Release 1 | `US-002` |
| `FR-005` | WHEN the Reader leaves a passage, the system shall record it in the reading history and restore the last position at the next launch. | Must Have | `UC-001` | Release 1 | `US-002` |
| `FR-006` | WHEN the Reader selects a Bible version in Settings, the system shall apply it to the reader, search, chat citations, and sermon verses and keep it across restarts. | Must Have | `UC-002` | Release 1 | `US-001` |
| `FR-007` | WHEN the Reader selects Reina Valera 1858, the system shall show an alert that it contains only the New Testament and list only the available books in every book picker. | Must Have | `UC-002` | Release 1 | `US-001` |
| `FR-008` | The system shall display the license note of each Bible version in the app. | Must Have | `UC-002` | Release 1 | `AC-FR008-01`, `AC-FR008-02` |
| `FR-009` | IF the data of a selected version cannot be loaded, THEN the system shall keep the previous version and display "No se pudo cargar esta versión". | Must Have | `UC-002` | Release 1 | `AC-FR009-01` |
| `FR-010` | WHEN the Reader taps a verse, the system shall show a menu with Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, and Añadir a sermón. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-011` | WHEN the Reader saves a bookmark, highlight, or note, the system shall store it locally against verse identifiers that do not depend on the version; a highlight shall keep the exact selected words and the version where it was made, show those words in that version and the whole verses in every other version; a note shall belong to one verse or one contiguous range and highlight its words. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-012` | IF a local write fails, THEN the system shall display "No se pudo guardar" and leave no partial data. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-013` | WHEN the local retrieval of `Buscar en detalle` or `Pensamiento profundo` (FR-049) receives a query, the system shall embed it on the device and return up to the configured maximum results (default 15) within 2 seconds. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-014` | The system shall run reference, exact-text, and semantic retrieval without network access, and the `Buscar` mode and the semantic retrieval shall never send the query to any network service; the AI modes (`Buscar en detalle`, `Pensamiento profundo`, FR-049) send data only to the provider the user selected, after the S-14 privacy notice. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-015` | WHEN a `Buscar` result is shown, the system shall display its reference, the verse text with the matched words marked, and a button to open the chapter. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-016` | WHEN the query is a valid Bible reference, the system shall open that passage in addition to listing exact-text results. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-017` | IF the embedding model or index cannot be loaded, THEN the AI modes shall display "La búsqueda no está disponible" and reading and the `Buscar` mode shall keep working. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-018` | WHEN the Reader submits a question in `Buscar en detalle` mode, the system shall retrieve relevant verses with their surrounding context from the local database and send them to the selected provider with stable verse identifiers. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-019` | WHEN the provider returns an answer, the system shall check every citation against the retrieved verses and render only verified citations as interactive references. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-020` | IF a citation is not among the retrieved verses, THEN the system shall not render it as a link. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-021` | IF a provider request fails, or an answer takes more than 60 seconds in `Buscar en detalle` or `Crear prédica`, or more than 180 seconds in total in `Pensamiento profundo`, THEN the system shall display the reason in Spanish and keep the question for retry. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-022` | The system shall present AI answers under the "Análisis bíblico" rules: prioritize the biblical text, label interpretations as interpretations, acknowledge significant disagreements, and never present a denominational position as a universal biblical fact. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-023` | WHEN the Reader selects a provider from the list (DeepSeek, OpenAI, Google Gemini, Anthropic Claude), the system shall set its URL and model automatically. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-024` | WHERE the Reader enters their own API key, the system shall use it instead of the default key and store it encrypted on the device. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-025` | The system shall never write an API key to logs or show it in chat. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-026` | The system shall keep bookmarks, highlights, notes, chats, sermons, and settings only on the device and shall not require an account. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-027` | The system shall provide its user interface in Spanish and run on Android 8.0 (API 26) or later. | Must Have | `UC-001` | Release 1 | `AC-FR027-01`, `AC-FR027-02`, `AC-FR027-03` |
| `FR-028` | WHEN the Preacher creates a sermon from a theme, passage, or question, the system shall create a project with title, main text, theme, goal, type, and duration, using Settings defaults for type and duration. | Should Have | `UC-009` | Release 2 | `US-007` |
| `FR-029` | The system shall store each sermon as separate editable sections so that editing one section does not alter the others. | Should Have | `UC-010` | Release 2 | `US-007` |
| `FR-030` | WHEN the Preacher uses Añadir a sermón on a verse, the system shall add it to the chosen section of the active project. | Should Have | `UC-010` | Release 2 | `US-007` |
| `FR-031` | WHEN the Preacher requests a suggested outline, the system shall ask the provider for sections citing only retrieved verses, verify the citations, and show them as "Sugerido por IA" within 90 seconds. | Should Have | `UC-011` | Release 2 | `US-008` |
| `FR-032` | WHEN the Preacher accepts a suggested section, the system shall store only the accepted sections and leave the other sections unchanged. | Should Have | `UC-011` | Release 2 | `US-008` |
| `FR-033` | WHEN the Preacher selects Explorar contexto, the system shall show the surrounding verses and the full chapter from the local database and list related passages found by semantic search (`FR-013`), with the curated cross-references added when they ship (`FR-036`). | Should Have | `UC-007` | Release 3 | `US-009` |
| `FR-034` | WHILE "Guardar historial" is on, the system shall save each Charlar conversation locally, in any mode. | Should Have | `UC-013` | Release 1 | `US-010` |
| `FR-035` | WHEN the Reader deletes one conversation or chooses Borrar todo, the system shall remove the selected data permanently after confirmation. | Should Have | `UC-013` | Release 1 | `US-010` |
| `FR-036` | The system shall label every cross-reference as "Verificada" or "Sugerida por IA" and link only to verses in the loaded Bible. | Should Have | `UC-008` | Release 4 | `US-009` |
| `FR-037` | WHEN the Preacher starts Modo Predicación, the system shall show the sermon in large high-contrast type with expandable supporting verses, notes, and a timer, keep the screen on, and work without network. | Should Have | `UC-012` | Release 4 | `US-011` |
| `FR-038` | WHEN the query matches words in the text, the system shall list those verses marked "coincidencia exacta", ignoring accents, capitalization, and old spellings of the 1858 and 1909 versions. | Must Have | `UC-004` | Release 1 | `AC-FR038-01`, `AC-FR038-02` |
| `FR-039` | The system shall show the attribution "Referencias cruzadas de OpenBible.info, CC BY" wherever verified cross-references are displayed. | Should Have | `UC-008` | Release 4 | to be written at release planning |
| `FR-040` | WHEN the Reader selects a scope (whole Bible, a testament, or a book), the system shall restrict semantic and exact-text results to that scope and offer only the books available in the selected version. | Should Have | `UC-014` | Release 4 | `US-012` |
| `FR-041` | WHEN the Reader opens Temas y personajes, the system shall list topics from Nave's Topical Bible and people from STEPBible TIPNR with names in Spanish and searchable by Spanish or original English text. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-042` | WHEN the Reader opens a topic or person, the system shall list its linked verses from the selected version and state how many linked verses are not available in that version. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-043` | The system shall label every translated topic or person name "Traducido por IA" and keep the original English name available. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-044` | The system shall show the attribution required by the Nave's and STEPBible TIPNR datasets wherever their data is displayed. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-045` | WHEN the Reader selects a Bible version whose vectors are not installed, the system shall offer to download them from the hosting repository and keep semantic search for that version off until the download completes and passes the metadata check. | Must Have | `UC-002` | Release 1 | `AC-FR045-01`, `AC-FR045-02` |
| `FR-046` | IF the vector download fails or is interrupted, THEN the system shall keep reading and exact-text search available, resume or retry the download, and display the reason. | Must Have | `UC-002` | Release 1 | `AC-FR046-01` |
| `FR-047` | WHEN the Reader swipes horizontally across the open chapter, the system shall open the next chapter of the same book on a swipe to the left and the previous chapter on a swipe to the right, and shall keep the open chapter when that chapter does not exist in the book. | Should Have | `UC-001` | Release 1 | `AC-FR047-01`, `AC-FR047-02`, `AC-FR047-03` |
| `FR-048` | WHEN the Reader long-presses the chapter text, the system shall let the Reader select any part of the chapter and offer Copiar and Compartir for the selection, and Buscar, which opens Charlar in Buscar mode (`WI-024`), without network access. | Should Have | `UC-001` | Release 1 | `AC-FR048-01` to `AC-FR048-04` |
| `FR-049` | WHEN the Reader uses Charlar, the system shall provide one chat screen, named Charlar in the bottom bar, with an effort mode selected from a list below the chat box: `Buscar` (local reference and exact-text search, with no vectors and no network request, the default), `Buscar en detalle` (the selected provider expands the query, with at most 3 rounds and 60 seconds in total, over the local indexes before the answer), and `Pensamiento profundo` (offline Bible knowledge-graph traversal combined with retrieved verses, which is shown disabled until Release 4). | Must Have | `UC-005` | Release 1 | `AC-FR049-01`, `AC-FR049-02`, `AC-FR049-03`, `AC-FR049-04`, `AC-FR049-05` |
| `FR-050` | The system shall store on the device, after a download the Reader accepts, a Bible knowledge graph of concepts, characters, and theological relationships and traverse it without network access to supply structured context alongside `[v:b-c-v]` verses in `Pensamiento profundo` mode. | Should Have | `UC-005` | Release 4 | `AC-FR050-01` to `AC-FR050-06` |
| `FR-051` | WHEN the Reader selects one or more messages in Charlar, the system shall offer Copiar, Compartir, and `Crear prédica` for them; WHEN the Reader chooses `Crear prédica`, the system shall generate a structured preaching text in Spanish grounded in the selected messages and their verified `[v:b-c-v]` citations and show it as a message in the chat with Copiar and Compartir, without creating a sermon project. | Should Have | `UC-005` | Release 2 | `AC-FR051-01` to `AC-FR051-03` |

`FR-047` and `FR-048` were added by the user on 2026-12-17, after discovery. They are recorded here only; `docs/PRODUCT.md` does not contain `FR-047` or `FR-048`.

`FR-049`, `FR-050`, and `FR-051` were added by the user on 2026-12-18 (WI-038) to merge the Buscar tab and the AI chat into one Charlar screen with effort modes and to add `Crear prédica`. `docs/PRODUCT.md` was amended accordingly on the same day (the user approved it). `FR-050` ships in Release 4; until then `Pensamiento profundo` is shown disabled. On 2026-12-30 the user moved `FR-051` (selecting messages, and `Crear prédica`) from Release 1 to Release 2 (WI-050); until then messages cannot be selected and `Crear prédica` is not shown. The parts of other requirements that name `Crear prédica`, such as the 60 seconds of `FR-021`, apply from that release.

`FR-011` was amended by the user on 2026-12-17 (WI-019); the `FR-011` text in `docs/PRODUCT.md` was not changed. On the same day (WI-020/TASK-068) the user decided that `US-003` SCENARIO 1, "highlighted in every version", is read with that rule: the selected words are highlighted in the version where they were selected, and the verses that hold them in the other versions. `AC-FR010-01` was changed to "the seven actions of FR-010 and Compartir".

Acceptance scenarios for the product requirements are the GIVEN-WHEN-THEN scenarios of the user stories `US-001` to `US-013` in section 3 of `docs/PRODUCT.md` and the `AC-FRnnn-nn` criteria defined below. `FR-039` (Release 4) has no scenario yet and needs one before its release is accepted.

Each requirement below carries `**Interface:** yes` when a person sees or uses it through the interface and `**Interface:** no` otherwise (constitution, Interface design). `FR-026` and `FR-050` are `no`: the first is a rule about where data is kept and the second is the offline graph, whose only screen is the `Pensamiento profundo` mode that `FR-049` covers.

### FR-002 — Local Bible text

**Interface:** yes

### FR-003 — Open a book and chapter

**Interface:** yes

### FR-004 — Reading themes and font size

**Interface:** yes

### FR-005 — Reading history and last position

**Interface:** yes

### FR-006 — Active Bible version

**Interface:** yes

### FR-007 — Reina Valera 1858 is New Testament only

**Interface:** yes

### FR-008 — License notes

**Interface:** yes

### FR-009 — Version load failure

**Interface:** yes

### FR-010 — Verse menu

**Interface:** yes

### FR-011 — Bookmarks, highlights and notes

**Interface:** yes

### FR-012 — Failed local write

**Interface:** yes

### FR-013 — On-device semantic retrieval

**Interface:** yes

### FR-014 — Offline search and privacy

**Interface:** yes

### FR-015 — Buscar results

**Interface:** yes

### FR-016 — Bible reference queries

**Interface:** yes

### FR-017 — Search unavailable

**Interface:** yes

### FR-018 — Questions in Buscar en detalle

**Interface:** yes

### FR-019 — Verified citations

**Interface:** yes

### FR-020 — Unverified citations

**Interface:** yes

### FR-021 — Provider failures and retry

**Interface:** yes

### FR-022 — Análisis bíblico rules

**Interface:** yes

### FR-023 — AI provider selection

**Interface:** yes

### FR-024 — Own API key

**Interface:** yes

### FR-025 — API key secrecy

**Interface:** yes

### FR-026 — Data stays on the device

**Interface:** no

### FR-027 — Spanish interface on Android 8.0

**Interface:** yes

### FR-028 — Create a sermon

**Interface:** yes

### FR-029 — Sermon sections

**Interface:** yes

### FR-030 — Añadir a sermón

**Interface:** yes

### FR-031 — Suggested outline

**Interface:** yes

### FR-032 — Accept suggested sections

**Interface:** yes

### FR-033 — Explorar contexto

**Interface:** yes

### FR-034 — Save Charlar conversations

**Interface:** yes

### FR-035 — Delete conversations

**Interface:** yes

### FR-036 — Cross-reference labels

**Interface:** yes

### FR-037 — Modo Predicación

**Interface:** yes

### FR-038 — Exact-text matches

**Interface:** yes

### FR-039 — Cross-reference attribution

**Interface:** yes

### FR-040 — Search scope

**Interface:** yes

### FR-041 — Temas y personajes

**Interface:** yes

### FR-042 — Verses of a topic or person

**Interface:** yes

### FR-043 — Traducido por IA label

**Interface:** yes

### FR-044 — Dataset attribution

**Interface:** yes

### FR-045 — Vector download

**Interface:** yes

### FR-046 — Vector download failure

**Interface:** yes

### FR-047 — Chapter swipe

**Interface:** yes

### FR-048 — Free text selection

**Interface:** yes

### FR-049 — Charlar effort modes

**Interface:** yes

### FR-050 — Offline knowledge graph

**Interface:** no

### FR-051 — Message selection and Crear prédica

**Interface:** yes

## Acceptance criteria

Each criterion uses the constitution's executable GIVEN-WHEN-THEN form. A criterion may have several scenarios under the same ID.

- **AC-FR001-01:**

  ```gherkin
  SCENARIO: Discovery package approved
    GIVEN the discovery phases are complete
    WHEN the user approves `docs/PRODUCT.md`
    THEN it contains the complete discovery package
    AND it has no unresolved decisions
    AND it records the user's approval
    AND `validate_discovery.py` passes without `--draft`
  ```

  ```gherkin
  SCENARIO: Discovery ADRs accepted
    GIVEN `docs/PRODUCT.md` is approved
    WHEN the seeded ADRs are accepted
    THEN the root `adr.md` holds the discovery ADRs
    AND each is `Accepted` with `Approved by` and `Approved on` filled from the approver and first approval date recorded in `docs/PRODUCT.md`
  ```

- **AC-FR001-02:**

  ```gherkin
  SCENARIO: Configuration built
    GIVEN an approved `docs/PRODUCT.md`
    WHEN root `config.yaml` is built
    THEN it defines every key the constitution template requires
    AND each value's source (`PRODUCT.md § <section>` or `user, YYYY-MM-DD`) is recorded in the `Configuration Decisions` table of `docs/PRODUCT.md`
    AND `validate_config.py check` passes
  ```

- **AC-FR001-03:**

  ```gherkin
  SCENARIO: Constitution rendered
    GIVEN a `config.yaml` that passes `validate_config.py check`
    WHEN `validate_config.py render` runs
    THEN `.sdd/constitution.md` has no placeholders left
  ```

  ```gherkin
  SCENARIO: SDD objects synchronized
    GIVEN a rendered `.sdd/constitution.md`
    WHEN the other canonical `.sdd/` artifacts are created
    THEN they are synchronized with `docs/PRODUCT.md`
  ```

- **AC-FR001-04:**

  ```gherkin
  SCENARIO: Project structure created
    GIVEN the approved constitution and `docs/PRODUCT.md`
    WHEN the project structure is created
    THEN the approved project structure and non-programmatic dependencies exist
    AND no product source code has been implemented
  ```

- **AC-FR001-05:**

  ```gherkin
  SCENARIO: Environment created
    GIVEN the approved project structure exists
    WHEN the selected development environment is created
    THEN its documented baseline checks pass without committed secrets
  ```

- **AC-FR001-06:**

  ```gherkin
  SCENARIO: Environment reproduced
    GIVEN a clean checkout and every documented prerequisite
    WHEN the environment initialization is run
    THEN it reproduces the documented setup
  ```

  ```gherkin
  SCENARIO: Missing prerequisite reported
    GIVEN a clean checkout missing a documented prerequisite
    WHEN the environment initialization is run
    THEN it reports an actionable error
  ```

### Product acceptance criteria (Phase 0 and Release 1)

Product criteria use the IDs `AC-FRnnn-nn`, numbered per requirement: `FRnnn` is the requirement a criterion checks, and a Work Item may implement criteria of several requirements. A criterion either cites a user-story scenario of section 3 of `docs/PRODUCT.md`, which is not copied, or is a new scenario written only from the use-case flows of that document, with Spanish strings only where it gives them. The new scenarios and the Phase 0 thresholds are drafted with the defaults of the decisions table in [`PLAN.md`](./PLAN.md) and were approved by the user on 2026-12-15 in WI-007 (`TASK-018`, `TASK-019`). `AC-FR013-03` to `AC-FR013-06` are the Phase 0 pass criteria: each spike report in `docs/spikes/` carries a `Verdict: PASS` or `Verdict: FAIL` line.

- **AC-FR002-01:**

  ```gherkin
  SCENARIO: Reading works offline
    GIVEN the app is installed and the device is offline
    WHEN the Reader opens any chapter of an installed version
    THEN the text is shown from the local database
  ```

- **AC-FR003-01:** `US-001` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR003-02:**

  ```gherkin
  SCENARIO: Passage not available
    GIVEN a passage that does not exist in the selected version
    WHEN the Reader chooses it
    THEN a message and the available books or chapters are shown
    AND the reading position is unchanged
  ```

- **AC-FR004-01:** `US-002` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR004-02:**

  ```gherkin
  SCENARIO: Font size applied
    GIVEN the Reader is reading
    WHEN they change the font size
    THEN the reader uses it immediately and after a restart
  ```

- **AC-FR005-01:** `US-002` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR005-02:**

  ```gherkin
  SCENARIO: History entry opens
    GIVEN a reading history entry
    WHEN the Reader picks it
    THEN that passage is shown
  ```

- **AC-FR006-01:** `US-001` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written. Limit decided by the user on 2026-12-17: the switch takes 2 seconds (TASK-060), not the 1 second of US-001; the `US-001` text in `docs/PRODUCT.md` was not changed.

- **AC-FR006-02:**

  ```gherkin
  SCENARIO: Version kept across restarts
    GIVEN a selected version
    WHEN the app restarts and the Reader searches or asks
    THEN the version is still active
    AND results and citations use it
  ```

- **AC-FR007-01:** `US-001` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR007-02:**

  ```gherkin
  SCENARIO: Old Testament passage in a New Testament version
    GIVEN the Reader is on an Old Testament passage
    WHEN they confirm Reina Valera 1858
    THEN the first available book opens
  ```

- **AC-FR008-01:**

  ```gherkin
  SCENARIO: License note in the version list
    GIVEN the version list
    WHEN it is opened
    THEN each installed version shows its license note
  ```

- **AC-FR008-02:**

  ```gherkin
  SCENARIO: License note in the store listing
    GIVEN the Google Play listing
    WHEN it is published
    THEN it carries the license note of each version
  ```

- **AC-FR009-01:**

  ```gherkin
  SCENARIO: Version load failure
    GIVEN version A is active
    WHEN the Reader selects version B whose data cannot be loaded
    THEN version A stays active
    AND "No se pudo cargar esta versión" is displayed
  ```

- **AC-FR010-01:**

  ```gherkin
  SCENARIO: Verse menu
    GIVEN a visible verse
    WHEN the Reader taps it
    THEN the menu shows the seven actions of FR-010 and Compartir within 200 ms
  ```

- **AC-FR010-02:**

  ```gherkin
  SCENARIO: Copy a verse
    GIVEN the verse menu
    WHEN the Reader picks Copiar versículo
    THEN the verse is on the clipboard in the format of `docs/DESIGN.md`
  ```

- **AC-FR011-01:** `US-003` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR011-02:**

  ```gherkin
  SCENARIO: Remove a mark
    GIVEN a marked verse
    WHEN the Reader picks the applied action and confirms
    THEN the mark is removed
  ```

- **AC-FR011-03:** A highlight is shown on the exact selected words in the version where they were selected, and on the whole verses in every other version.

- **AC-FR011-04:** Saving a note highlights its words in Amarillo, and removing the note removes that highlight and no other.

- **AC-FR012-01:** `US-003` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR013-01:** `US-005` SCENARIO 5 in section 3 of `docs/PRODUCT.md` (the local retrieval step), as written.

- **AC-FR013-02:**

  ```gherkin
  SCENARIO: Search quality on the Spanish test query set
    GIVEN the approved Spanish test query set
    WHEN the evaluation runs on each version
    THEN the expected reference is in the top 5 for every query of the approved set
  ```

  Decided by the user on 2026-12-15 (Q19): the assistant drafts a small set of about 30 queries with expected verse IDs, the user approves it in WI-026/TASK-089, and the pass threshold is 100% of that set.

- **AC-FR013-03:**

  ```gherkin
  SCENARIO: ONNX Runtime on 16 KB pages (Phase 0, RSK-014)
    GIVEN the APK with ONNX Runtime and the pinned model
    WHEN alignment is checked and one embedding runs on a 16 KB page emulator
    THEN every native library is 16 KB aligned
    AND the embedding returns a vector of the model dimension
  ```

  Approved by the user on 2026-12-15. The emulator uses a 16 KB page system image (Q2).

- **AC-FR013-04:**

  ```gherkin
  SCENARIO: Tokenizer parity (Phase 0, RSK-006)
    GIVEN the oracle output
    WHEN the Kotlin tokenizer encodes every verse of the three versions and every test query
    THEN there are 0 token-ID mismatches
  ```

  Approved by the user on 2026-12-15. Zero mismatches is the approved tolerance (Q4).

- **AC-FR013-05:**

  ```gherkin
  SCENARIO: Search latency on a 4 GB device (Phase 0, RSK-001)
    GIVEN the reference device
    WHEN the test queries run warm
    THEN the p95 is within 2 seconds
    AND model load and peak memory are reported
    AND the cold first query is reported
  ```

  Approved by the user on 2026-12-15. The reference device is a Samsung Galaxy S24 FE (8 GB) with the memory of the app limited to simulate a 4 GB phone (Q2, amended by the user on 2026-12-15), and the pass rule is a warm p95 within 2 seconds with the model preloaded off the UI thread (Q3).

- **AC-FR013-06:**

  ```gherkin
  SCENARIO: Google Play install size (Phase 0, RSK-018)
    GIVEN the release bundle with the model, the Reina Valera Gómez 2004 text, and the vectors
    WHEN bundletool measures it
    THEN it fits the documented Google Play limits for the chosen delivery
  ```

  Approved by the user on 2026-12-15. Only the documented hard limits count, with no extra download-size target (Q5).

- **AC-FR013-07:**

  ```gherkin
  SCENARIO: A hit names its verse (Release 1, WI-021)
    GIVEN the index of a Bible version
    WHEN a meaning search returns a hit
    THEN the hit shows the verse whose text produced that vector
  ```

  Approved by the user on 2026-12-18 with the index file format (adr-019). The determinism of the index build is traced to RSK-004 and TASK-075.

- **AC-FR014-01:** `US-004` SCENARIO 1 in section 3 of `docs/PRODUCT.md` (the airplane-mode condition), as written.

- **AC-FR014-02:**

  ```gherkin
  SCENARIO: Search makes no network request
    GIVEN a search
    WHEN it runs
    THEN no network request is made
  ```

- **AC-FR014-03:**

  ```gherkin
  SCENARIO: Privacy notice before the first question
    GIVEN an AI mode is selected and the notice was never acknowledged
    WHEN the Reader looks at Charlar, with or without earlier messages
    THEN the notice says that the question and the verses found are sent to the chosen provider
    AND nothing is sent before the notice was shown
  ```

- **AC-FR015-01:** `US-004` SCENARIO 1 in section 3 of `docs/PRODUCT.md` (reference and text shown), as written.

- **AC-FR015-02:**

  ```gherkin
  SCENARIO: Open the chapter from a result
    GIVEN a search result
    WHEN the Reader taps its open-chapter button
    THEN the reader opens at that verse
  ```

- **AC-FR016-01:** `US-004` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR017-01:**

  ```gherkin
  SCENARIO: Search unavailable
    GIVEN the embedding model or the index cannot be loaded
    WHEN the Reader uses "Buscar en detalle"
    THEN "La búsqueda no está disponible" is displayed
    AND reading and the "Buscar" mode keep working
  ```

- **AC-FR018-01:**

  ```gherkin
  SCENARIO: Request content
    GIVEN a question in Charlar mode
    WHEN it is submitted
    THEN the request holds only the question and the retrieved verses with their context
    AND each retrieved verse carries a verse-ID tag
  ```

- **AC-FR019-01:** `US-005` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR020-01:** `US-005` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR020-02:**

  ```gherkin
  SCENARIO: Citation integrity
    GIVEN the citation integrity test set
    WHEN it runs
    THEN 100% of the rendered citations are among the sent verses
  ```

  Approved by the user on 2026-12-15: the hermetic test set is the gate, plus one manual live run per provider recorded in the release report (Q23).

- **AC-FR021-01:** `US-005` SCENARIO 3 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR021-02:**

  ```gherkin
  SCENARIO: Provider timeout
    GIVEN the provider does not answer within 60 seconds
    WHEN the timeout is reached
    THEN the reason is shown in Spanish
    AND the question stays for retry
  ```

- **AC-FR021-03:**

  ```gherkin
  SCENARIO: Authentication error
    GIVEN the provider returns an authentication error
    WHEN the answer fails
    THEN the Reader is pointed to the AI settings
  ```

- **AC-FR021-04:**

  ```gherkin
  SCENARIO: Pensamiento profundo time limit
    GIVEN a question sent in Pensamiento profundo
    WHEN 180 seconds pass from the first provider call without an answer
    THEN the calls stop and the reason is shown in Spanish
    AND the question stays for retry
  ```

- **AC-FR022-01:**

  ```gherkin
  SCENARIO: Análisis bíblico instructions
    GIVEN any question
    WHEN the request is built
    THEN it carries the approved Análisis bíblico instructions
  ```

  The plan, query-expansion and clarification requests, which produce no answer, carry their own approved text.

- **AC-FR023-01:** `US-006` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR024-01:** `US-006` SCENARIO 2 in section 3 of `docs/PRODUCT.md` (the request uses their key), as written.

- **AC-FR024-02:**

  ```gherkin
  SCENARIO: Key storage and default key
    GIVEN a key entered or left blank
    WHEN it is saved
    THEN a key is stored only encrypted
    AND a blank field uses the default key
  ```

- **AC-FR025-01:** `US-006` SCENARIO 2 in section 3 of `docs/PRODUCT.md` (the key is not written to logs), as written.

- **AC-FR025-02:**

  ```gherkin
  SCENARIO: Key never shown
    GIVEN any request or error
    WHEN it is shown
    THEN no key appears in the chat or in a message
  ```

- **AC-FR026-01:**

  ```gherkin
  SCENARIO: No account and local data
    GIVEN the app in use
    WHEN any feature runs
    THEN no account is asked for
    AND only provider and vector-host requests leave the device
  ```

- **AC-FR027-01:**

  ```gherkin
  SCENARIO: Spanish interface
    GIVEN any screen
    WHEN it is shown
    THEN every visible string is Spanish and comes from the approved copy inventory
  ```

- **AC-FR027-02:**

  ```gherkin
  SCENARIO: API 26 smoke path
    GIVEN an API 26 emulator
    WHEN the smoke path runs
    THEN install, import, read, search, annotate, and ask work
  ```

- **AC-FR027-03:**

  ```gherkin
  SCENARIO: UX/UI design approved (process gate for WI-013)
    GIVEN the brainstorming decisions, `docs/DESIGN.md`, and the HTML mockups under `docs/design/`
    WHEN they are presented to the user
    THEN the user approves them
    AND the approval is recorded in `docs/DESIGN.md`
  ```

- **AC-FR034-01:** `US-010` SCENARIO 2 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR034-02:**

  ```gherkin
  SCENARIO: Conversation stored
    GIVEN "Guardar historial" is on
    WHEN a reply is shown in the conversation
    THEN the conversation is stored and listed
  ```

- **AC-FR035-01:** `US-010` SCENARIO 1 in section 3 of `docs/PRODUCT.md`, as written.

- **AC-FR035-02:**

  ```gherkin
  SCENARIO: Delete one conversation
    GIVEN saved conversations
    WHEN the Reader deletes one and confirms
    THEN only that one is removed
  ```

- **AC-FR035-03:**

  ```gherkin
  SCENARIO: Deletion fails
    GIVEN a deletion fails
    WHEN it is attempted
    THEN the data is kept
    AND an error is shown
  ```

- **AC-FR038-01:**

  ```gherkin
  SCENARIO: Exact match marked
    GIVEN the Reader searches "Jesús lloró"
    WHEN results are shown
    THEN the matching verse carries "coincidencia exacta"
  ```

- **AC-FR038-02:**

  ```gherkin
  SCENARIO: Accents, case, and old spellings ignored
    GIVEN queries that differ only in accents, capitalization, or the old spellings of the 1858 and 1909 versions ("fue" and "fué", "a" and "á")
    WHEN they run
    THEN they return the same exact matches
  ```

- **AC-FR045-01:**

  ```gherkin
  SCENARIO: Vector download offered
    GIVEN Reina Valera 1909 is selected and its vectors are not installed
    WHEN the Reader confirms the download
    THEN semantic search for 1909 stays off until the file is downloaded and passes the metadata check
  ```

- **AC-FR045-02:**

  ```gherkin
  SCENARIO: Index header mismatch
    GIVEN an index whose header does not match the model
    WHEN it is loaded
    THEN it is rejected
    AND semantic search for that version stays off
  ```

- **AC-FR046-01:**

  ```gherkin
  SCENARIO: Download interrupted
    GIVEN a vector download is interrupted
    WHEN the failure occurs
    THEN reading and exact search stay available
    AND the reason is shown
    AND the download can resume or retry
  ```

- **AC-FR047-01:**

  ```gherkin
  SCENARIO: Swipe to a neighbour chapter
    GIVEN the Reader has chapter N of a book open and chapter N+1 exists in that book
    WHEN the Reader swipes left on the reading area
    THEN chapter N+1 of the same book opens at its top
    AND a swipe to the right on chapter N+1 opens chapter N
  ```

- **AC-FR047-02:**

  ```gherkin
  SCENARIO: No swipe past the book
    GIVEN the Reader has the first or the last chapter of a book open
    WHEN the Reader swipes right on the first chapter or left on the last chapter
    THEN the open chapter and its scroll position stay as they were
  ```

- **AC-FR047-03:**

  ```gherkin
  SCENARIO: Swipe does not fight other gestures
    GIVEN the Reader has a chapter open
    WHEN the Reader scrolls vertically or drags a selection handle
    THEN the chapter does not change
    AND the Anterior and Siguiente buttons still change the chapter
  ```

- **AC-FR048-01:**

  ```gherkin
  SCENARIO: Free selection
    GIVEN the Reader has a chapter open
    WHEN the Reader long-presses a word
    THEN the word is selected with two handles
    AND a toolbar offers Copiar and Compartir
    AND dragging a handle extends the selection across verses
  ```

- **AC-FR048-02:**

  ```gherkin
  SCENARIO: Copy a selection
    GIVEN the Reader has selected part of a chapter
    WHEN the Reader taps Copiar
    THEN the clipboard holds the selected text without verse numbers
    AND a line feed follows, then the reference with the short version name in the format of docs/DESIGN.md
  ```

- **AC-FR048-03:**

  ```gherkin
  SCENARIO: Share a selection
    GIVEN the Reader has selected part of a chapter
    WHEN the Reader taps Compartir
    THEN the share sheet opens with the same text that Copiar puts on the clipboard
  ```

- **AC-FR048-04:**

  ```gherkin
  SCENARIO: Search a selection
    GIVEN the Reader has selected part of a chapter and the Charlar screen is available
    WHEN the Reader taps Buscar
    THEN Charlar opens in Buscar mode with the selected text in its input
    AND no request leaves the device
  ```

- **AC-FR049-01:**

  ```gherkin
  SCENARIO: Buscar mode in Charlar
    GIVEN the Charlar screen with the effort mode set to "Buscar"
    WHEN the Reader submits a query or a Bible reference
    THEN the system runs the local reference and exact-text search without network access, vectors, a provider, or an API key
    AND shows the matching passages as result cards in the chat, each with its reference, the text with the matched words marked, and an open-chapter button
  ```

- **AC-FR049-02:**

  ```gherkin
  SCENARIO: Buscar en detalle mode
    GIVEN the Charlar screen with the effort mode set to "Buscar en detalle" and a provider and key configured
    WHEN the Reader submits a topic query
    THEN the selected provider is asked to expand the query, and each expanded query runs on the local Bible indexes, in at most 3 rounds and 60 seconds in total (one round is one provider call that returns at most 3 expanded queries, plus exactly one synthesis request, so at most 4 provider calls per question)
    AND the answer cites only verified `[v:b-c-v]` verses that were sent
  ```

- **AC-FR049-03:**

  ```gherkin
  SCENARIO: Pensamiento profundo before Release 4
    GIVEN a release before Release 4
    WHEN the Reader opens the effort selector
    THEN "Pensamiento profundo" is shown disabled with the text "llega en una versión posterior"
    AND selecting it sends nothing
  ```

- **AC-FR049-04:**

  ```gherkin
  SCENARIO: Graph download on first use (Release 4)
    GIVEN the graph is not on the device
    WHEN the Reader chooses Pensamiento profundo
    THEN the app offers the download with its size and downloads nothing before the Reader accepts
    AND the other modes keep working
  ```

- **AC-FR049-05:**

  ```gherkin
  SCENARIO: Provider not checked for Pensamiento profundo (Release 4)
    GIVEN the selected provider has not passed the live check of this mode
    WHEN the Reader uses Pensamiento profundo
    THEN nothing is sent and the reason is shown in Spanish
  ```

- **AC-FR050-01:**

  ```gherkin
  SCENARIO: Offline knowledge graph traversal (Release 4)
    GIVEN the device has no network connection
    WHEN Pensamiento profundo queries concepts, characters, or theological relationships
    THEN the local knowledge graph returns related entities and linked verse IDs without network access
  ```

- **AC-FR050-02:**

  ```gherkin
  SCENARIO: Pensamiento profundo mode (Release 4)
    GIVEN the knowledge graph has shipped and Charlar has the effort mode set to "Pensamiento profundo"
    WHEN the Reader submits a conceptual, character, or theological question
    THEN the system traverses the offline Bible knowledge graph and retrieves `[v:b-c-v]` verses
    AND sends the combined context to the provider under the approved Análisis bíblico instructions for this mode

  SCENARIO: Knowledge graph citation grounding (Release 4)
    GIVEN context nodes and edges returned by the offline knowledge graph
    WHEN Pensamiento profundo builds the AI request
    THEN every biblical reference in the request is backed by a retrieved `[v:b-c-v]` verse from the active version
  ```

- **AC-FR050-03:**

  ```gherkin
  SCENARIO: Data sent in Pensamiento profundo (Release 4)
    GIVEN a question in Pensamiento profundo
    WHEN its requests are built
    THEN they hold only the approved instructions, the question, the plan part texts, the retrieved verses, and graph fact lines without identifiers, routes or sources
    AND the clarification request holds only its instructions, the question and the texts of the parts not found
  ```

- **AC-FR050-04:**

  ```gherkin
  SCENARIO: Limits per question (Release 4)
    GIVEN a question in Pensamiento profundo
    WHEN a call would be the fourth, or could take the question past 70,000 tokens
    THEN that call is not made
  ```

- **AC-FR050-05:**

  ```gherkin
  SCENARIO: Clarification (Release 4)
    GIVEN no verse was found, or a literal part of the question was not found
    WHEN the run ends
    THEN the Reader gets suggestions to narrow the question
    AND a theme that was not found does not cause them on its own
  ```

- **AC-FR050-06:**

  ```gherkin
  SCENARIO: Verified graph files (Release 4)
    GIVEN a graph download that is incomplete or does not match its SHA-256
    WHEN it is checked
    THEN it is not used and any earlier graph stays in use
  ```

- **AC-FR051-01:**

  ```gherkin
  SCENARIO: Crear prédica from selected chat messages (Release 2)
    GIVEN one or more messages selected in the Charlar chat
    WHEN the Reader looks at the selection actions
    THEN Copiar, Compartir, and "Crear prédica" are offered
    AND "Crear prédica" is disabled until the selection holds a checked verse or a Buscar result
    WHEN the Reader taps "Crear prédica"
    THEN the system generates a structured preaching text in Spanish grounded in the selected messages and their verified `[v:b-c-v]` citations
    AND shows it as a message in the chat with Copiar and Compartir, and creates no sermon project
  ```

- **AC-FR051-02:**

  ```gherkin
  SCENARIO: Crear prédica citation verification (Release 2)
    GIVEN a "Crear prédica" generation response
    WHEN citations are rendered
    THEN 100% of the interactive citations match the sent `[v:b-c-v]` verses and unverified tags are dropped
  ```

- **AC-FR051-03:**

  ```gherkin
  SCENARIO: Data sent by Crear prédica (Release 2)
    GIVEN the Reader taps "Crear prédica" for the first time
    WHEN the notice is shown
    THEN nothing is sent before the Reader accepts it, and it is not shown again after that
    AND the request holds only the approved instructions, the selected messages, and the verses they cite or show
  ```

## Traceability

- FR-001 contains WI-001 through WI-007.
- WI-001 through WI-006 implement `AC-FR001-01` through `AC-FR001-06`, respectively, and WI-007 implements `AC-FR001-03` by planning Phase 0 and Release 1.
- The product requirements `FR-002` to `FR-051` map to releases as in the table above; each is traced to a use case, and to user-story scenarios where they exist. Product acceptance criteria use `AC-FRnnn-nn` IDs, numbered per requirement.
- Each WI contains its own implementation tasks in [`TASKS.md`](./TASKS.md).
- Every task must identify exactly one parent WI.
- Every task must reference the acceptance-criteria ID it implements.
- Each product Work Item names one parent requirement in [`PLAN.md`](./PLAN.md).
- No task may exist without a WI, and no WI without a parent FR.
