# SDD Tasks

Task register for the hierarchy `FR > WI > Task` defined in [`PLAN.md`](./PLAN.md). Every Work Item names one parent requirement, and every task has exactly one parent Work Item. `Depends on` lists one or more task IDs separated by commas; a task starts only when all of them are done.

`$SKILL_DIR` is the directory containing the `sdd-init` skill's `SKILL.md` (see "Running the tooling" there); commands run from the project root.

**Completed Work Items:** WI-001, WI-002, WI-003, WI-004, WI-005, WI-006, WI-007, WI-008, WI-009, WI-010, WI-011, WI-012, WI-013, WI-014, WI-015, WI-016, WI-017, WI-018, WI-019, WI-020, WI-021, WI-022, WI-023, WI-024, WI-025, WI-027, WI-028, WI-037, WI-038, WI-039, WI-041, WI-042

Every Work Item and task carries a checkbox: `[ ]` is the template value and `[x]` means done. The change that finishes a Work Item's last task also closes the Work Item: it moves the section to `.sdd/CHANGELOG.md` in the shape shown there, adds the ID to the `Completed Work Items` line, and sets the `Status` in `.sdd/PLAN.md` to `done`. A Work Item whose tasks are all checked therefore never stays in `.sdd/TASKS.md`. Work Items and tasks added to this register carry the same boxes and fields and follow the same rule. Every task added to `.sdd/TASKS.md` for `FR-002` onward also carries: `- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.`

When `.sdd/constitution.md` has an "Agent tiers" section, every task added for `FR-002` onward also carries the two lines below once its Work Item is designed; they are not filled in before the design. Without that section, leave both out. Tasks of a Work Item that had already started when the section was turned on do not carry them.

```text
- **Tier:** cheap, medium, or strong (`medium` when Trivial is yes); one-line reason
- **Trivial:** yes or no; one-line reason
```

## WI-026 — Search quality evaluation and relevance calibration

- [ ] **Done** (checked only when every task below is checked)

### TASK-089 — Define the Spanish test query set

- [x] **Done**
- **Work Item:** WI-026
- **Depends on:** TASK-082
- **Acceptance criteria:** AC-FR013-02
- **Action:** With the user, write the query set and its expected verse IDs, including "El perdón de los enemigos" and "Jesús lloró", and the pass threshold (Q19: the assistant drafts about 30 queries, the user approves the set here, and the threshold is 100% of the set, decided on 2026-12-15). Commit it as `index-builder/src/test/resources/eval/search-queries-es.tsv` (queries and verse IDs only, no Bible text). Then re-run `./gradlew :core:tokenizerParity` on the approved query set (regenerate the oracle output with `--queries` pointing at the approved queries first, see `docs/ENVIRONMENT.md`); it must report zero mismatches. Verify: the file parses in a unit test; `./gradlew :core:tokenizerParity` passes on the approved set; the gate passes.

### TASK-090 — Write the evaluation harness

- [x] **Done**
- **Work Item:** WI-026
- **Depends on:** TASK-089
- **Acceptance criteria:** AC-FR013-02
- **Action:** Add a local Gradle task `:index-builder:evaluateSearch`. It reuses the `core` tokenizer, scan, normalizer, and ranking over the local indexes and `bible/`, and prints the top-5 hit rate per version and the misses. Verify: the task runs on the developer machine; the gate passes.

### TASK-091 — Tune, calibrate, and report

- [ ] **Done**
- **Work Item:** WI-026
- **Depends on:** TASK-090
- **Acceptance criteria:** AC-FR013-02, AC-FR015-01
- **Action:** Tune the fusion constant. If needed, change the embedding preprocessing (a new preprocessing version, the TASK-072 ADR updated, and the indexes rebuilt with approval). Calibrate the relevance indicator in the designed form. Write `docs/evaluation/search-quality.md` with the per-version results and the verdict. Verify: `./gradlew :index-builder:evaluateSearch` output is in the report; the gate passes.

## WI-029 — Charlar retrieval, Buscar en detalle, and Análisis bíblico instructions

- [ ] **Done** (checked only when every task below is checked)

### TASK-100 — Store the approved retrieval limits and the Análisis bíblico instructions

- [x] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-082, TASK-095, TASK-131
- **Acceptance criteria:** AC-FR018-01, AC-FR022-01
- **Tier:** medium; small code whose values and texts the user already approved
- **Trivial:** no; it adds several files and rests on the user's approval
- **Action:** The user approved the limits (Q17) and the two Spanish texts on 2026-12-28; they are recorded in the WI-029 section of `.sdd/PLAN.md`. Add `RetrievalLimits` and the two approved texts, word for word, as resource files, with `CharlarInstructions` to read them (UTF-8, CRLF read as LF, a clear error when a file is missing). Set the Work Item to `in progress`. Tests: each text is not blank and its hash matches the approved one; a CRLF copy reads the same. The debug APK was checked once by hand with `unzip -l` (the three files are inside); no automated test reads the APK. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-101 — Write the retrieval with context and tags

- [x] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-082, TASK-095, TASK-100
- **Acceptance criteria:** AC-FR018-01
- **Tier:** medium; the design fixes the rules, the types and the tests
- **Trivial:** no; it changes `core` and `app` and other tasks depend on its types
- **Action:** Add `ReciprocalRankFusion.merge` in `core`, and `VerseTag`, `SentVerses`, `RetrieveVerses` and `BuildPassages` in `domain/charlar`, as the WI-029 design says: K per query from the S-20 setting, the approved number of passages and surrounding verses in the active version, the character limit, exact text only when the vectors are not installed, a cut-off exact list left out of the fusion, and each verse tagged `[v:b-c-v]` (adr-008). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-152 — Include the verses named in the question

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-101
- **Acceptance criteria:** AC-FR018-01
- **Tier:** medium; it reuses `ResolveReference` with a fixed rule
- **Trivial:** no; it adds a rule that decides which verses are sent
- **Action:** Add `QuestionReferences`, which finds references such as "Juan 3:16", "1 Juan 4:7-8" or "Salmo 23" inside a question and returns their verses in the active version, at most the approved number. `BuildPassages` puts them first. Tests: a reference at the start, in the middle and at the end; "1 Juan 4:7" is not read as "Juan 4:7"; a trailing "?"; a book the version lacks; a number that is not a reference; a chapter longer than the limit. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-102 — Add the Análisis bíblico instructions and the request builder

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-101
- **Acceptance criteria:** AC-FR022-01, AC-FR026-01
- **Tier:** medium; a small builder with an exact expected output
- **Trivial:** no; it decides what leaves the device
- **Action:** Add `CharlarRequests` with the expansion and synthesis requests of the WI-029 design. The synthesis request contains only the Spanish instructions approved in TASK-100, the question, and the tagged verses; the expansion request contains only its approved text and the question. Tests compare each whole payload with the expected text. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-133 — Write the Buscar en detalle pipeline

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-102, TASK-132, TASK-152
- **Acceptance criteria:** AC-FR049-02, AC-FR022-01, AC-FR021-02
- **Tier:** medium; the design fixes the steps, limits, outcomes and tests
- **Trivial:** no; it joins several parts under a time limit
- **Action:** Add `ExpandedQueries` (reads the queries from the provider's answer) and `AskInDetail`, which asks the provider for at most 3 expanded queries per round, runs each on the local indexes, merges and dedupes the `[v:b-c-v]` verses with their context within the limits approved in TASK-100, and builds one synthesis request under the Análisis bíblico instructions. One round is one provider call that returns at most 3 expanded queries; the run has at most 3 rounds plus exactly one synthesis request, so at most 4 provider calls per question, and the whole run follows the time budget of the WI-029 design (60 s clock, rounds end by 40 s, at least 20 s for the answer; AC-FR021-02 closes in WI-031 with the screen). The single-pass answer of FR-018 is round 1. A failure is returned as an outcome with its error code; keeping the question for retry is TASK-107. Tests assert every payload sent to the provider, the call counts, the time limit with virtual time, each outcome, cancellation, and that no log holds the question, a verse or the answer. This is the last task of WI-029, so it closes the Work Item. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

## WI-030 — Citation verification and integrity test

- [ ] **Done** (checked only when every task below is checked)

### TASK-103 — Extract and validate citation tags

- [ ] **Done**
- **Work Item:** WI-030
- **Depends on:** TASK-102
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR051-02
- **Action:** Parse the tags in the answer and keep only the tags that were sent. Build an answer model of text segments and verified citations. Drop every other tag and count the dropped ones for the designed notice. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-104 — Build the citation integrity test set

- [ ] **Done**
- **Work Item:** WI-030
- **Depends on:** TASK-103
- **Acceptance criteria:** AC-FR020-02, AC-FR051-02
- **Action:** Add hermetic fixtures of provider answers: valid tags, invented tags, malformed tags, tags outside the sent set, and tags valid in another version. Add a test asserting that 100% of the rendered citations were sent. One manual live run per provider is recorded in the release report of TASK-115 (Q23, approved by the user on 2026-12-15). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-031 — Charlar: AI modes, citations, and Crear prédica

- [ ] **Done** (checked only when every task below is checked)

### TASK-105 — Add the AI effort modes to the Charlar screen

- [ ] **Done**
- **Work Item:** WI-031
- **Depends on:** TASK-083, TASK-099, TASK-104
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR049-02, AC-FR049-03
- **Action:** On the Charlar screen of TASK-083, enable Buscar en detalle (TASK-133) and show Pensamiento profundo disabled with "llega en una versión posterior" until Release 4, and add a UI test that selecting it sends nothing. Build the designed sending state and the answer, with verified citations as interactive elements. The distinction of quotation, explanation, and interpretation follows the design. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-106 — Add the citation preview

- [ ] **Done**
- **Work Item:** WI-031
- **Depends on:** TASK-105
- **Acceptance criteria:** AC-FR019-01
- **Action:** Tapping a citation shows the designed preview with an open-chapter button (US-005 SCENARIO 1). Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-107 — Handle failures, the timeout, and retry

- [ ] **Done**
- **Work Item:** WI-031
- **Depends on:** TASK-106
- **Acceptance criteria:** AC-FR021-01, AC-FR021-02, AC-FR021-03
- **Action:** Show the reason in Spanish (designed copy), keep the question for retry, time out after 60 s, and send authentication errors to the Settings AI screen. Offline, Buscar still works and the AI modes show the error of US-005 SCENARIO 3. Manually check offline and with a real provider. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-108 — Wire Preguntar a la IA

- [ ] **Done**
- **Work Item:** WI-031
- **Depends on:** TASK-107
- **Acceptance criteria:** AC-FR018-01
- **Action:** The verse-menu action opens Charlar with the designed prefill for that verse. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-138 — Select messages and Crear prédica

- [ ] **Done**
- **Work Item:** WI-031
- **Depends on:** TASK-106
- **Acceptance criteria:** AC-FR051-01, AC-FR051-02
- **Action:** A long-press starts the designed message-selection state. Crear prédica sends the selected messages and their verified verses under the Análisis bíblico instructions, verifies the citations as in TASK-103, and shows the text as a chat message with Copiar and Compartir. A failure keeps the selection for a retry (FR-021). No sermon project is created. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification connectedDebugAndroidTest`; the gate passes.

## WI-032 — Saved chats and history controls

- [ ] **Done** (checked only when every task below is checked)

### TASK-109 — Store conversations while saving is on

- [ ] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-108, TASK-138
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Action:** Store conversations (with their effort mode), messages, and prédicas in Room only while "Guardar historial" is on. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-110 — Build the saved chats list and deletion

- [ ] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-109
- **Acceptance criteria:** AC-FR035-01, AC-FR035-02, AC-FR035-03
- **Action:** Build the designed list, opening a conversation, deleting one, and Borrar todo with confirmation, plus the "Guardar historial" toggle. A failed deletion keeps the data and shows the designed error. Measure deletion on the reference device: under 1 second. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `./gradlew connectedDebugAndroidTest`; the gate passes.

## WI-033 — Privacy, Spanish UI, and API 26 conformance

- [ ] **Done** (checked only when every task below is checked)

### TASK-111 — Audit privacy and network use

- [ ] **Done**
- **Work Item:** WI-033
- **Depends on:** TASK-110, TASK-088
- **Acceptance criteria:** AC-FR026-01, AC-FR014-02
- **Action:** Check and test that:
  - the manifest asks only for the permissions the design lists
  - there is no account and no analytics or crash SDK
  - the only hosts are the provider presets and the vector host
  - the request payload holds only the question and the verses
  - search uses no network

  Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; the gate passes.

### TASK-112 — Audit the Spanish UI and run the API 26 smoke test

- [ ] **Done**
- **Work Item:** WI-033
- **Depends on:** TASK-111
- **Acceptance criteria:** AC-FR027-01, AC-FR027-02
- **Action:** Check that every visible string comes from the approved copy inventory. On an API 26 emulator, run the end-to-end smoke path: install, import, read, search, annotate, and ask. Verify: `./gradlew connectedDebugAndroidTest` on an API 26 image; the gate passes.

## WI-034 — Release build, signing, and install delivery

- [ ] **Done** (checked only when every task below is checked)

### TASK-113 — Configure the release build

- [ ] **Done**
- **Work Item:** WI-034
- **Depends on:** TASK-112, TASK-091
- **Acceptance criteria:** AC-FR027-02
- **Action:** Add the R8 rules (ONNX Runtime, kotlinx.serialization), the version code and name, and the asset delivery from WI-011 (the base module, no asset pack, per RSK-018; build config approval). Add a check that fails when `HF_TOKEN` or an `hf_` token is in the bundle (`RSK-008`). Verify: `./gradlew bundleRelease`; `gitleaks detect --no-git --source <unzipped bundle>`; the gate passes.

### TASK-114 — Set up signing

- [ ] **Done**
- **Work Item:** WI-034
- **Depends on:** TASK-113
- **Acceptance criteria:** AC-FR027-02
- **Action:** The signing configuration and the procedure were set up in TASK-119. Verify them on the final release build (R8 rules, assets) and record any change in `docs/ENVIRONMENT.md`. Verify: a signed `./gradlew bundleRelease` on the developer machine; `gitleaks detect`; the gate passes.

### TASK-115 — Verify the release candidate

- [ ] **Done**
- **Work Item:** WI-034
- **Depends on:** TASK-114
- **Acceptance criteria:** AC-FR003-01, AC-FR013-01, AC-FR013-02, AC-FR020-02, AC-FR027-02
- **Action:** On the reference device and an API 26 emulator, measure the chapter render (1 s) and search (2 s), rerun the top-5 evaluation and the citation integrity test, do one manual live citation run per provider (Q23, approved by the user on 2026-12-15), and run the smoke path. Write `docs/releases/release-1.md`. Verify: `./gradlew ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug && gitleaks detect`; `./gradlew connectedDebugAndroidTest`; `./gradlew :index-builder:evaluateSearch`.

## WI-035 — Google Play listing and Release 1 launch

- [ ] **Done** (checked only when every task below is checked)

### TASK-116 — Prepare the store listing, privacy policy, and Data safety

- [ ] **Done**
- **Work Item:** WI-035
- **Depends on:** TASK-115
- **Acceptance criteria:** AC-FR008-02
- **Action:** The user approves the Spanish listing text, which includes each version's license note. The user writes or approves and hosts the privacy policy, and fills in the Data safety form (provider requests). Store the approved texts under `docs/releases/`. Verify: the gate passes.

### TASK-117 — Check the default key and the license compliance

- [ ] **Done**
- **Work Item:** WI-035
- **Depends on:** TASK-116
- **Acceptance criteria:** AC-FR008-01, AC-FR008-02
- **Action:** The user caps the provider's spending, issues a fresh default key for this release (`RSK-009`), and confirms that the free, ad-free, non-profit distribution satisfies the Gómez 2004 license and Play policy (`RSK-010`). Record the confirmations, without key values, in the release report. Verify: `gitleaks detect`; the gate passes.

### TASK-118 — Publish Release 1

- [ ] **Done**
- **Work Item:** WI-035
- **Depends on:** TASK-117
- **Acceptance criteria:** AC-FR008-02
- **Action:** Upload to internal testing, run the smoke path on a phone, then promote to production with the user's rollout percentage. Record the release in the CHANGELOG and mark Release 1 released in the PLAN.md delivery table. Verify: the Play Console status is recorded; the gate passes.

## WI-036 — Testing strategy and Google Play internal testing channel

- [ ] **Done** (checked only when every task below is checked)

### TASK-119 — Set up the Play internal testing channel (manual upload)

- [ ] **Done**
- **Status:** paused since 2026-12-16 until the Play Console identity verification finishes. The signing configuration and the procedure were merged through PR #34 on 2026-12-21; resume from a new branch off `master`.
- **Work Item:** WI-036
- **Depends on:** TASK-044
- **Acceptance criteria:** AC-FR027-02
- **Action:** With approval of the secrets handling, create the upload keystore outside the repository and read its path and passwords from the environment. Add a `release` signing configuration that reads them (build config approval). In the Play Console, create the app with the application ID `io.github.gamug.evangeliza` (it cannot change after the first upload), enroll in Play App Signing, and add the user as an internal tester. Build a signed bundle, which the user uploads to internal testing and installs from the Play Store on the Galaxy S24 FE. Document the procedure, the version code rule and the device checklist in `docs/ENVIRONMENT.md`. Verify: a signed `./gradlew bundleRelease` on the developer machine; the build is installed from internal testing and opens on the phone; `gitleaks detect`; the gate passes. The user confirms before any upload that contains licensed Bible text.

### TASK-120 — Automate the internal testing upload from CI

- [ ] **Done**
- **Work Item:** WI-036
- **Depends on:** TASK-119
- **Acceptance criteria:** AC-FR027-02
- **Action:** Propose an ADR for automating the upload (a Gradle publishing plugin, fastlane, or a direct Play API call, a new dependency and tool), the secrets (the keystore and the Play service account key as repository secrets) and the trigger (for example a version tag, never every merge), and wait for the user's approval of the ADR, the CI change and the secrets. Then implement it. Promotion from internal testing to production stays manual, because the user chooses the rollout percentage. Verify: a tagged build reaches internal testing without a manual upload; `gitleaks detect`; no secret appears in a log; the gate passes.

## WI-040 — Offline Bible knowledge graph for Pensamiento profundo

- [ ] **Done** (checked only when every task below is checked)

### TASK-134 — Choose the knowledge-graph dataset and its license

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-047
- **Acceptance criteria:** AC-FR050-01
- **Action:** Release 4. This is a user-approval gate. No Release 4 dataset or license spike task exists yet, so this task depends on the WI-015 task TASK-047 only (the Bible text storage and verse numbering) and reuses the license and numbering decisions of `RSK-011`, `RSK-012`, and `RSK-013` as recorded when Release 4 starts, instead of repeating them. Compare the candidates STEPBible TIPNR, Nave's Topical Bible, and the OpenBible.info cross-references: license and attribution, the Spanish naming approach, the verse-numbering mapping to the Reina Valera files (`RSK-012`), and the size on the device and in the Play bundle (`RSK-018`). Record the approved decision in the WI-040 section of `.sdd/PLAN.md`. Verify: the approval is recorded; the gate passes.

### TASK-135 — Propose adr-018 for the knowledge-graph store

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-134
- **Acceptance criteria:** AC-FR050-01
- **Action:** Add adr-018 with `Status: Proposed` for the graph store: SQLite `WITH RECURSIVE` traversal, with a separate read-only asset database built by `index-builder` as the preferred option and Room schema v3 as the alternative. State the node and edge schema linked to verse IDs, the maximum traversal depth, the migration plan if Room changes, and the size budget. Stop until the user accepts it. Verify: the approval is recorded; the gate passes.

### TASK-136 — Build the graph store, importer, and traversal queries

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-135
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Action:** Implement the store accepted in adr-018, the importer for the TASK-134 dataset, and the traversal queries, with tests of offline multi-hop traversal and verse-ID linkage. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-137 — Write the Pensamiento profundo mode

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-133, TASK-136, TASK-105, TASK-103
- **Acceptance criteria:** AC-FR050-02
- **Action:** Combine the graph traversal results with retrieved `[v:b-c-v]` verses of the active version and build the request under the Análisis bíblico instructions, so that every reference in the request is backed by a sent verse. Enable the mode in the effort selector created by TASK-105, and verify its citations with the extraction of TASK-103. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-043 — Bring the screens of the AI modes to the v2 design shape

- [ ] **Done** (checked only when every task below is checked)

### TASK-148 — Collect the UX stories of the AI modes

- [ ] **Done**
- **Work Item:** WI-043
- **Depends on:** TASK-147
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR023-01, AC-FR024-01, AC-FR025-02, AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03, AC-FR049-02, AC-FR049-03, AC-FR051-01
- **Action:** Set up `docs/design/` for the v2 shape and write `ux-stories.md` as step 1 of `$SKILL_DIR/references/07-ux-ui-design.md` describes, never copying over an existing file. Write one block for every story that touches the screens this Work Item converts (charlar, citation-preview, answer-sheet, settings-ai, saved-chats, settings-privacy, and the Preguntar a la IA entry of the verse menu), keeping each story's `US-nnn` ID and adding its acceptance-criteria IDs. Add nothing that is already approved in `docs/DESIGN.md` unless the user asks.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-149 — Hold the design session for the AI-mode screens

- [ ] **Done**
- **Work Item:** WI-043
- **Depends on:** TASK-148
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR023-01, AC-FR024-01, AC-FR025-02, AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03, AC-FR049-02, AC-FR049-03, AC-FR051-01
- **Action:** Ask the user about every item in step 2 of the guide for these screens, one decision at a time, and record each answer in `docs/design/decisions.md`. Start from the decisions already approved in `docs/DESIGN.md` (gamug, 2026-12-16 and 2026-12-18) and ask only what the v2 shape adds. Draft pages made during the session may be part of this pull request, with `pending` rows.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-150 — Build the v2 pages of the AI-mode screens

- [ ] **Done**
- **Work Item:** WI-043
- **Depends on:** TASK-149
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR023-01, AC-FR024-01, AC-FR025-02, AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03, AC-FR049-02, AC-FR049-03, AC-FR051-01
- **Action:** Build `docs/design/screens/`, `design.css`, `design-choices.html` and the screen views charlar, citation-preview, answer-sheet, settings-ai, saved-chats, settings-privacy and verse-menu (Preguntar a la IA), each naming the requirements it covers in its `sdd-covers` element and each with a `pending` row in `docs/design/decisions.md`. Update `docs/design/index.html`. Use invented data in the new pages, or record the documented exception for the public-domain Reina Valera verses that adr-022 keeps. Ask the user about anything the answers do not settle.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

### TASK-151 — Get the user's approval of the AI-mode pages

- [ ] **Done**
- **Work Item:** WI-043
- **Depends on:** TASK-150
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR023-01, AC-FR024-01, AC-FR025-02, AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03, AC-FR049-02, AC-FR049-03, AC-FR051-01
- **Action:** Present the pages, change what the user rejects, and record the approval of every page as step 4 of the guide describes. This task is not done while any row in `docs/design/decisions.md` is `pending`. No approval is recorded before the user has seen the page and answered.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.

## WI-044 — Settings AI screen

- [ ] **Done** (checked only when every task below is checked)

### TASK-099 — Build the Settings AI screen

- [ ] **Done**
- **Work Item:** WI-044
- **Depends on:** TASK-098, TASK-151
- **Acceptance criteria:** AC-FR023-01, AC-FR024-01
- **Action:** Build the designed provider list and masked key field, with confirmation and an entry point that an authentication error can open. Verify: `./gradlew connectedDebugAndroidTest`; manual check of US-006 SCENARIO 1 on an emulator; the gate passes.
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
