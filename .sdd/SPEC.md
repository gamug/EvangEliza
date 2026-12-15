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

### Product requirements (FR-002 to FR-046)

The product requirements come from section 3 of [`docs/PRODUCT.md`](../docs/PRODUCT.md), which holds the authoritative EARS statements, and are numbered from `FR-002`. The table repeats them with their release from the roadmap in section 7. Their Work Items are created when each release starts (see [`PLAN.md`](./PLAN.md)).

| Requirement | Statement | Priority | Use case | Release | Acceptance scenarios |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `FR-002` | The system shall store the Bible text of every installed version in a local database so that reading works without internet. | Must Have | `UC-001` | Release 1 | `US-001` |
| `FR-003` | WHEN the Reader selects a book and chapter, the system shall display that chapter with verse numbers in the selected version within 1 second. | Must Have | `UC-001` | Release 1 | `US-001` |
| `FR-004` | The system shall offer light, dark, and sepia themes and a configurable font size for the reader. | Must Have | `UC-001` | Release 1 | `US-002` |
| `FR-005` | WHEN the Reader leaves a passage, the system shall record it in the reading history and restore the last position at the next launch. | Must Have | `UC-001` | Release 1 | `US-002` |
| `FR-006` | WHEN the Reader selects a Bible version in Settings, the system shall apply it to the reader, search, chat citations, and sermon verses and keep it across restarts. | Must Have | `UC-002` | Release 1 | `US-001` |
| `FR-007` | WHEN the Reader selects Reina Valera 1858, the system shall show an alert that it contains only the New Testament and list only the available books in every book picker. | Must Have | `UC-002` | Release 1 | `US-001` |
| `FR-008` | The system shall display the license note of each Bible version in the app. | Must Have | `UC-002` | Release 1 | to be written at release planning |
| `FR-009` | IF the data of a selected version cannot be loaded, THEN the system shall keep the previous version and display "No se pudo cargar esta versión". | Must Have | `UC-002` | Release 1 | to be written at release planning |
| `FR-010` | WHEN the Reader taps a verse, the system shall show a menu with Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, and Añadir a sermón. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-011` | WHEN the Reader saves a bookmark, highlight, or note, the system shall store it locally against a verse identifier that does not depend on the version. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-012` | IF a local write fails, THEN the system shall display "No se pudo guardar" and leave no partial data. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-013` | WHEN the Reader submits a search query, the system shall embed it on the device and show up to the configured maximum results (default 15) within 2 seconds. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-014` | The system shall run semantic search without network access and shall not send search queries to any network service. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-015` | WHEN a search result is shown, the system shall display its reference, verse text, relevance indicator, and a button to open the chapter. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-016` | WHEN the query is a valid Bible reference, the system shall open that passage in addition to listing semantic results. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-017` | IF the embedding model or index cannot be loaded, THEN the system shall display "La búsqueda no está disponible" and keep reading available. | Must Have | `UC-004` | Release 1 | `US-004` |
| `FR-018` | WHEN the Reader submits a question in Argumentar mode, the system shall retrieve relevant verses with their surrounding context from the local database and send them to the selected provider with stable verse identifiers. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-019` | WHEN the provider returns an answer, the system shall check every citation against the retrieved verses and render only verified citations as interactive references. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-020` | IF a citation is not among the retrieved verses, THEN the system shall not render it as a link. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-021` | IF a provider request fails or exceeds 60 seconds, THEN the system shall display the reason in Spanish and keep the question for retry. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-022` | The system shall present AI answers under the "Análisis bíblico" rules: prioritize the biblical text, label interpretations as interpretations, acknowledge significant disagreements, and never present a denominational position as a universal biblical fact. | Must Have | `UC-005` | Release 1 | `US-005` |
| `FR-023` | WHEN the Reader selects a provider from the list (DeepSeek, OpenAI, Google Gemini, Anthropic Claude), the system shall set its URL and model automatically. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-024` | WHERE the Reader enters their own API key, the system shall use it instead of the default key and store it encrypted on the device. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-025` | The system shall never write an API key to logs or show it in chat. | Must Have | `UC-006` | Release 1 | `US-006` |
| `FR-026` | The system shall keep bookmarks, highlights, notes, chats, sermons, and settings only on the device and shall not require an account. | Must Have | `UC-003` | Release 1 | `US-003` |
| `FR-027` | The system shall provide its user interface in Spanish and run on Android 8.0 (API 26) or later. | Must Have | `UC-001` | Release 1 | to be written at release planning |
| `FR-028` | WHEN the Preacher creates a sermon from a theme, passage, or question, the system shall create a project with title, main text, theme, goal, type, and duration, using Settings defaults for type and duration. | Should Have | `UC-009` | Release 2 | `US-007` |
| `FR-029` | The system shall store each sermon as separate editable sections so that editing one section does not alter the others. | Should Have | `UC-010` | Release 2 | `US-007` |
| `FR-030` | WHEN the Preacher uses Añadir a sermón on a verse, the system shall add it to the chosen section of the active project. | Should Have | `UC-010` | Release 2 | `US-007` |
| `FR-031` | WHEN the Preacher requests a suggested outline, the system shall ask the provider for sections citing only retrieved verses, verify the citations, and show them as "Sugerido por IA" within 90 seconds. | Should Have | `UC-011` | Release 2 | `US-008` |
| `FR-032` | WHEN the Preacher accepts a suggested section, the system shall store only the accepted sections and leave the other sections unchanged. | Should Have | `UC-011` | Release 2 | `US-008` |
| `FR-033` | WHEN the Preacher selects Explorar contexto, the system shall show the surrounding verses and the full chapter from the local database and list related passages found by semantic search (`FR-013`), with the curated cross-references added when they ship (`FR-036`). | Should Have | `UC-007` | Release 3 | `US-009` |
| `FR-034` | WHILE "Guardar historial" is on, the system shall save each AI conversation locally. | Should Have | `UC-013` | Release 1 | `US-010` |
| `FR-035` | WHEN the Reader deletes one conversation or chooses Borrar todo, the system shall remove the selected data permanently after confirmation. | Should Have | `UC-013` | Release 1 | `US-010` |
| `FR-036` | The system shall label every cross-reference as "Verificada" or "Sugerida por IA" and link only to verses in the loaded Bible. | Should Have | `UC-008` | Release 4 | `US-009` |
| `FR-037` | WHEN the Preacher starts Modo Predicación, the system shall show the sermon in large high-contrast type with expandable supporting verses, notes, and a timer, keep the screen on, and work without network. | Should Have | `UC-012` | Release 4 | `US-011` |
| `FR-038` | WHEN the query matches words in the text, the system shall list those verses marked "coincidencia exacta", ignoring accents, capitalization, and old spellings of the 1858 and 1909 versions. | Must Have | `UC-004` | Release 1 | to be written at release planning |
| `FR-039` | The system shall show the attribution "Referencias cruzadas de OpenBible.info, CC BY" wherever verified cross-references are displayed. | Should Have | `UC-008` | Release 4 | to be written at release planning |
| `FR-040` | WHEN the Reader selects a scope (whole Bible, a testament, or a book), the system shall restrict semantic and exact-text results to that scope and offer only the books available in the selected version. | Should Have | `UC-014` | Release 4 | `US-012` |
| `FR-041` | WHEN the Reader opens Temas y personajes, the system shall list topics from Nave's Topical Bible and people from STEPBible TIPNR with names in Spanish and searchable by Spanish or original English text. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-042` | WHEN the Reader opens a topic or person, the system shall list its linked verses from the selected version and state how many linked verses are not available in that version. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-043` | The system shall label every translated topic or person name "Traducido por IA" and keep the original English name available. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-044` | The system shall show the attribution required by the Nave's and STEPBible TIPNR datasets wherever their data is displayed. | Should Have | `UC-015` | Release 4 | `US-013` |
| `FR-045` | WHEN the Reader selects a Bible version whose vectors are not installed, the system shall offer to download them from the hosting repository and keep semantic search for that version off until the download completes and passes the metadata check. | Must Have | `UC-002` | Release 1 | to be written at release planning |
| `FR-046` | IF the vector download fails or is interrupted, THEN the system shall keep reading and exact-text search available, resume or retry the download, and display the reason. | Must Have | `UC-002` | Release 1 | to be written at release planning |

Acceptance scenarios for the product requirements are the GIVEN-WHEN-THEN scenarios of the user stories `US-001` to `US-013` in section 3 of `docs/PRODUCT.md`. These requirements have no user-story scenario yet and need one before their release is accepted: `FR-008`, `FR-009`, `FR-027`, `FR-038`, `FR-039`, `FR-045`, `FR-046`.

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

## Traceability

- FR-001 contains WI-001 through WI-006.
- WI-001 through WI-006 implement `AC-FR001-01` through `AC-FR001-06`, respectively.
- The product requirements `FR-002` to `FR-046` map to releases as in the table above; each is traced to a use case, and to user-story scenarios where they exist.
- Each WI contains its own implementation tasks in [`TASKS.md`](./TASKS.md).
- Every task must identify exactly one parent WI.
- Every task must reference the acceptance-criteria ID it implements.
- No task may exist without a WI, and no WI may exist without FR-001.
