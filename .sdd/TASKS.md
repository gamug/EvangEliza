# SDD Tasks

Task register for the hierarchy `FR > WI > Task` defined in [`PLAN.md`](./PLAN.md). Every Work Item names one parent requirement, and every task has exactly one parent Work Item. `Depends on` lists one or more task IDs separated by commas; a task starts only when all of them are done.

`$SKILL_DIR` is the directory containing the `sdd-init` skill's `SKILL.md` (see "Running the tooling" there); commands run from the project root.

**Completed Work Items:** WI-001, WI-002, WI-003, WI-004, WI-005, WI-006, WI-007, WI-008, WI-009, WI-010, WI-011, WI-012, WI-013, WI-014, WI-015, WI-016, WI-017, WI-018, WI-019, WI-020, WI-021, WI-022, WI-023, WI-024, WI-025, WI-027, WI-028, WI-029, WI-030, WI-031, WI-037, WI-038, WI-039, WI-041, WI-042, WI-043, WI-044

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

## WI-032 — Saved chats and history controls

- [ ] **Done** (checked only when every task below is checked)

### TASK-109 — Store and read conversations in Room

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-108
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Tier:** medium; adr-025 fixes the schema and Migration1To2 is the pattern
- **Trivial:** no; a schema change and several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: the migration from the exported version 2 with rows in every chat table, the exported `3.json`, cascade deletion, one transaction per save, a failed write that leaves no partial data, the cascade deleting `message` and `message_verse` rows through the real database with foreign keys on, an answer that cites the same verse twice saving without a key error, the chain test that a version 1 database opens as version 3 through `DatabaseFactory`, logs with codes and counts only (never a question, an answer or a verse), adding to a deleted chat, an unknown role and an unknown mode, and `HistorySetting` (no row, off, failed read, failed change). Build the migration (`ALTER TABLE` only; the entities declare the defaults of adr-025, `defaultValue = "'buscar'"` and `"0"`, or Room's schema check fails after the migration; commit the exported `3.json`), the DAO, `ChatRepository`, `RoomChatRepository`, `HistorySetting` and `SavedChats`. Nothing calls them yet. Set WI-032 to `in progress`. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; the gate passes.

### TASK-193 — Save the open chat

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-109
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Tier:** medium; the design fixes the rules
- **Trivial:** no; the view model, the router and new files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Split by the Manager on 2026-12-31: this task saves, TASK-196 reopens. Tests first, in new files (`CharlarViewModelTest` and `CharlarAiViewModelTest` are near the 600-line limit): `ExchangeOfTest` (each kind of reply becomes the right rows: `Detalle` as ASSISTANT with the raw text, `truncated` and the distinct cited verses; `Words` and `Reference` as RESULTS; empty, `too_many_words` and `no_verses` as EMPTY; `MissingReference` as the question alone; failures and `Unavailable` not saved; title from `QuestionText.oneLine`; the mode of the run that replied; the version on replies only; checking the raw answer against only the saved verses equals the original for every citation-integrity fixture), `OpenChatSessionTest` (two saves share one chat; a failed one is tried with the next; one that keeps failing does not block the others; order; switch off drops it; Gone never recreates the chat), `SavedChatsTest` additions (20 deletions and a save complete even with a collector that never finishes; `isStored`), `CharlarSavingTest` (every kind of reply saved; failures and banners not saved; a retry and "Buscar sin conexión" saved at their original positions; the switch turned off while an answer is awaited; two quick replies in one chat; Nuevo chat or an arrival during a run saves nothing and empties the field; a save running when the chat changes goes to the old chat; deleting the open chat, another chat and all chats, also during the first save; the notice "No se pudo guardar" appears, Reintentar saves the missing messages into the chat they belong to, it clears when a later save succeeds and shows again on a second failure), `EffortRouterTest` (`raw` is the provider's answer). Move the private `FakeChats` of `SavedChatsTest` to `testing/FakeChatRepository.kt` and make it keep messages. Code: `EffortAnswer.Detalle` gains `raw: ChatAnswer` (no default); `domain/chats/ExchangeOf.kt` (`AskedQuestion`, `exchangeOf`, the content codes of adr-025 as constants); `domain/chats/OpenChatSession.kt`; `SavedChats` announces deletions with `tryEmit` and `DROP_OLDEST` inside the lock, so it never suspends, and gets `isStored(id)`; `ui/charlar/CurrentVersion.kt` replaces two constructor parameters of `CharlarViewModel`, which ends with 6 constructor parameters and at most 9 functions and only forwards to `OpenChatModel` (state, `SavedChats`, scope, cancel; owns the session, the message ids, which only grow, and one queue for saves and deletions); `run` takes the question and the block id, and a retry keeps its ids; `CharlarUiState.failure` (`ChatFailure.Save(attempt)`); `ChatFailureNotice.kt` shows the notice above the text field, 10 seconds or until closed with TalkBack, reusing `MarkSnackbar`; `NoticeActions`; strings `charlar_save_failed` = "No se pudo guardar" and the existing `charlar_retry`. The androidTest `NoChats` of `FakeAppContainer` returns `AddResult.Added(conversationId ?: 1L)` and `exists = true`; one new `ChatFailureNoticeTest`. User answers: decisions.md rows 72 to 74. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest` on the emulator for the Charlar tests; the gate passes.

### TASK-196 — Reopen a saved chat

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-193
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Tier:** medium; the design fixes the rules
- **Trivial:** no; a use case, the store and the view model
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: `OpenSavedChatTest` (the round trip `exchangeOf`, store, open gives an equal answer for each kind and every integrity fixture, comparing `limit` only when the list was cut; marks; a missing version; an absent chat; failed reads; an unknown content code; one read per version), `RoomChatRepositoryTest` additions (`lastPosition` with an unknown last role, then an add that succeeds), `CharlarReopeningTest` (opening makes no router call and no `OpenPassage`; continuing with another active version keeps the old labels; new positions come after the last one; a failed open keeps the current chat; leaving a chat and reopening it while its save runs shows the last reply; two quick opens show the second; a mode that cannot be selected opens as Buscar). Code: `domain/search/QueryWords.kt` taken out of `SearchExactText`; `OpenedChat.lastPosition` computed from all rows, unknown roles included; `domain/chats/OpenSavedChat.kt` (the chat is read alone first, the Bible after; every stored version must be on the phone; each reply rebuilt as an `EffortAnswer`, `CheckCitations` for answers with the stored verses and `truncated`); `ui/charlar/RestoredMessages.kt`; `OpenChatModel.open(id)` (waits on the queue; on success cancels the running question, starts the session with that id, continues the ids after the last position, restores the mode, empties the field, closes the sheet, raises `openings` and sends `CharlarEvent.ChatOpened`; on failure sets `ChatFailure.Open(id)` and keeps the current chat; tapping the open chat only sends the event); `ChatLog` scrolls when `openings` changes; the string `charlar_open_failed` = "No se pudo abrir el chat". Nothing in the app calls it until TASK-110. User answers: decisions.md rows 75 and 76. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest` for the Charlar tests; the gate passes.

### TASK-197 — Build the list of saved chats

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-196
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Tier:** medium; an approved page and the reading history as pattern
- **Trivial:** no; a view model, a domain signal and new views
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Split by the Manager on 2026-12-31: this task builds the list and its panel, TASK-110 puts it in the shell. The design is in PLAN WI-032, "Drawer: build". Tests first: `SavedChatsTest` and `HistoryGroupsTest` additions, `SavedChatsViewModelTest`, `OpenChatIdTest`, `SavedChatsPanelTest`. Code: `SavedChats.changes`; `CharlarUiState.conversationId`; `groupByDay` generic with `groupHistory` over it; `ui/chats` with `SavedChatsViewModel`, `SavedChatsPanel`, `SavedChatsRows` and `SaveHistoryRow`; `DrawerHead` and `SkeletonBlock` shared. States: waiting, loading after 300 ms, empty (switch on and off), load error "No se pudieron cargar tus chats" with Reintentar, filled, and the switch "Guardar historial" with its failure state (the notice is drawn by TASK-110). Leave out the options button and Borrar todo. Nothing in the app opens the panel until TASK-110. User answers: decisions rows 83 to 85. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest` for the panel and `HistoryDrawerTest`; the gate passes.

### TASK-110 — Build the saved chats drawer

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-197
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02
- **Tier:** medium; the Leer drawer as pattern and a fixed design
- **Trivial:** no; the shell, the chat screen and the notices
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: `SavedChatsDrawerTest` in the shell and a menu button test (design in PLAN WI-032, "Drawer: build"). Code: `ui/ShellDrawer.kt` (one drawer whose content depends on the tab, closed at once by a change of tab, gestures only while open, Back closes it first; the Leer drawer and the chapter swipe do not change and their tests pass unedited); `CharlarDrawer` in `CharlarNavigation` and `ShellScreens`; `CharlarScreens.Drawer`; the menu button "Abrir chats guardados" in the Charlar top bar; `SavedChatsRoute` over the view model of the chat; `CharlarRoute` closes the drawer on `ChatOpened` (only it collects the events); Nuevo chat without keyboard; opening a chat and its failure "No se pudo abrir el chat" with Reintentar; the shared `FailureNotice`, shown in the drawer or over the text field, never in both. User answers: decisions rows 79 to 82. Verify: `connectedDebugAndroidTest`; the gate passes. The switch failure ("No se pudo guardar" with Reintentar, above the switch) is drawn here with the shared `FailureNotice` in the panel notice slot, and its test is part of `SavedChatsDrawerTest`; TASK-197 keeps only the state, `retrySaving` and `dismissFailure`.

### TASK-194 — Delete chats in the drawer

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-110
- **Acceptance criteria:** AC-FR035-01, AC-FR035-02, AC-FR035-03
- **Tier:** medium; an approved page
- **Trivial:** no; a menu, dialogs, a state class and failures
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Split by the Manager on 2026-12-31: this task deletes, TASK-198 renames. The design is in PLAN WI-032, "Drawer: delete and rename". Tests first: `ChatDeletionTest`, `CharlarDeletionTest`, `ChatDeleteDialogsTest`, `SavedChatsDrawerDeleteTest` and additions to `SavedChatsPanelTest` (the harness `row(title)` must not match "Opciones de <título>"; `thePanelHasNoOptionsButtonAndNoBorrarTodo` is replaced). Code: `ChatDeletion`; the sealed `DrawerFailure`; the options button and its menu, with only Borrar until TASK-198; both dialogs with Cancelar focused and singular and plural counts; Borrar todo, off with no chats, while loading and after a failed read; "Chat borrado" and "Se borraron todos los chats" for a screen reader; "No se pudo borrar" with Reintentar; the notice slot out of the scrolling footer; the notices of a deleted chat removed in `OpenChatModel.onDeletion`; `CancelFocusButton` taken out of `AiRemoveKeyDialog` (its tests pass unedited). Deleting the open chat shows a new one; every other chat stays. No build goes to testers between TASK-193 and this task. User answers: decisions rows 86 to 93. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest` for `ui/chats`, `ui/charlar` and the AI settings; the gate passes.

### TASK-198 — Rename a chat in the drawer

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-194
- **Acceptance criteria:** AC-FR034-02
- **Tier:** medium; an approved page and a fixed design
- **Trivial:** no; a state class, a field with keyboard and focus, and a failure
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** The design is in PLAN WI-032, "Drawer: delete and rename". Tests first: `ChatRenamingTest`, `ChatRenameRowTest` and `SavedChatsDrawerRenameTest`. Code: `ChatRenaming`; Cambiar nombre as the first item of the menu; the row as a field with Guardar nombre and Cancelar el cambio de nombre; `RenameFailure` with "No se pudo guardar" and Reintentar; `ic_edit`; `imePadding` on the panel; Back leaves the field before it closes the drawer. User answers: decisions rows 94 to 99. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest` for `ui/chats`; the gate passes.

### TASK-195 — Build Ajustes > Privacidad and measure deletion

- [x] **Done**
- **Work Item:** WI-032
- **Depends on:** TASK-194, TASK-198
- **Acceptance criteria:** AC-FR034-01, AC-FR035-01, AC-FR035-03
- **Tier:** medium; an approved page and existing settings screens
- **Trivial:** no; a screen, a route and a measurement
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first. Build `screens/settings-privacy.html`: the row Privacidad after IA, the card, the switch, Borrar todo with its count ("Borra el chat guardado." for one), dialog, the snackbar "Se borraron todos los chats", notices and disabled state. Leave out "Al crear una prédica, también se envían los mensajes que elijas." and check that Ajustes > IA leaves it out too (answer 52). Borrar todo here also closes the open saved chat. Add an instrumented test on its own database file with 300 chats of 10 exchanges that times deleting one and all. Give the user the phone checklist of the Work Item, with the deletion time under 1 second on the reference device, and close WI-032. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `connectedDebugAndroidTest`; the gate passes.

## WI-033 — Privacy, Spanish UI, and API 26 conformance

- [ ] **Done** (checked only when every task below is checked)

### TASK-111 — Audit privacy and network use

- [ ] **Done**
- **Work Item:** WI-033
- **Depends on:** TASK-195, TASK-088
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

## WI-040 — Bible knowledge graph: data, store, and delivery

- [ ] **Done** (checked only when every task below is checked)

### TASK-134 — Verify the licences and the verse numbering

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-047, TASK-108
- **Acceptance criteria:** AC-FR050-01
- **Tier:** strong; a decision that every export depends on, and a licence is hard to undo
- **Trivial:** no; it ends in user decisions
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** User-approval gate, before any export. For each source in the graph, record the edition, the licence with its official page and date, and the attribution text; Nave's and the OpenBible cross-references first. Start from the notes in `ontology/`. Compare the numbering chapter by chapter for the 45 and 5 missing ordinals, the ranges and the alignment claims, and propose the exception table. If a licence cannot be verified, stop and ask the user. Record the decision in the WI-040 section of `.sdd/PLAN.md`. Verify: the approval is recorded; the gate passes.

### TASK-135 — Propose adr-026 for the graph files and store

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-134
- **Acceptance criteria:** AC-FR050-01
- **Tier:** strong; the format is hard to change once published
- **Trivial:** no; an architecture decision
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Add adr-026, including the one exception to byte-identical output (the same SQLite version only, recorded in `meta`) for the user to approve, (it replaces the adr-018 that earlier text cited and that was never written) with `Status: Proposed`: the schema, the vector file, the hosting, the size budget, and its relation to adr-005, adr-006, adr-010 and adr-019. The design draft is in the conversation of 2026-12-28: a read-only SQLite file plus a node-vector file, downloaded on demand; Room schema v3, P's index as it is, and P's vectors are rejected. Stop until the user accepts it. Verify: the approval is recorded; the gate passes.

### TASK-153 — Write the graph exporter

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-135
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; clear design with listed checks
- **Trivial:** no; a new format and several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first, on invented data: each stop check, the allowed-source list, stop and resume equal to an uninterrupted run, changed inputs refused, `--restart`, and byte identity across hash seed, folder and line endings. Then write the exporter with the standard library only, and the shared progress helper (the user chose own progress code on 2026-12-28). Set the progress library to `own code` in `config.yaml`, with its `Configuration Decisions` row and a new render. Verify: `python -m unittest discover -s tests`; the gate passes.

### TASK-178 — Write the parity recorder for the store

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-153
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; a script with a fixed output
- **Trivial:** no; it defines the fixtures later tasks rely on
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first. Write a script in `scripts/` that takes the path of a `bible-ontology` checkout, runs each store method on an invented small graph, and saves arguments and results, including ties, limits and fold cases. On the real graph it writes counts and hashes only. It refuses to write Bible text. Verify: `python -m unittest discover -s tests`; the gate passes.

### TASK-136 — Build the graph store and its queries

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-178
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; the queries and their order are given by P
- **Trivial:** no; a new interface other Work Items use
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first, from the TASK-178 records. Build `GraphStore`, `SqliteGraphStore` with platform SQLite opened read-only, and the label fold. Confirm that no dropped column changes a tool result that P cuts at 4,000 characters. Verify: `connectedDebugAndroidTest` on an API 26 emulator, reported in the pull request; the gate passes.

### TASK-177 — Map graph verses to the Reina Valera versions

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-136
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Tier:** strong; an error shows a wrong verse without any sign
- **Trivial:** no; it changes which verses are used
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: every row of the approved exception table, both directions, ranges, end verse 999, and Old Testament verses in Reina Valera 1858. Build `GraphVersification` in `core`; count what cannot be mapped. Verify: a local run on the three real versions, with counts committed; the gate passes.

### TASK-154 — Build the node vectors and their search

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-136
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; it follows the adr-019 codec and the existing scan
- **Trivial:** no; a new file format
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: golden bytes, a rejected header, a graph hash that differs, stop and resume equal to an uninterrupted run, changed inputs refused, byte identity across working folder and line-ending setting, and tie order. The embedding step is a long process (constitution, Long processes): it shows done and total, elapsed and time left, and the item in progress, has a status view, writes atomically, and records the input hashes and the model identity in its saved progress. Build the `nodes.vec` codec in `core`, the resumable embedding step in `index-builder` with the app's encoder, and `NodeSearch`. Verify: the gate passes.

### TASK-155 — Download, verify, and install the graph

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-154
- **Acceptance criteria:** AC-FR050-06
- **Tier:** medium; it reuses the vector download
- **Trivial:** no; several files and shared download code
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: resume, wrong size or hash, a stop before the pointer change, an update, an earlier release, too little space, and no network during queries. Add the manifest, the injected layout, and a hash computed as a stream. The vector download tests stay green. No screen is built. Verify: the gate passes.

### TASK-156 — Build, measure, and publish the real graph

- [ ] **Done**
- **Work Item:** WI-040
- **Depends on:** TASK-091, TASK-155, TASK-177
- **Acceptance criteria:** AC-FR050-01, AC-FR050-06
- **Tier:** medium; it runs finished tools and reports
- **Trivial:** no; it needs a user approval to upload
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Measure one embedding batch and tell the user the expected duration, then run the exporter and the embedding on the pinned inputs. Commit the report: commands, hashes, counts, sizes, query times, and top-5 overlap with P. Then ask the user to approve the upload, naming the dataset and the files; upload, and set the manifest. `HF_TOKEN` is never printed. Verify: a clean install downloads and opens the release; the gate passes.

## WI-045 — Design of Pensamiento profundo

- [ ] **Done** (checked only when every task below is checked)

### TASK-157 — Design and approve the Pensamiento profundo pages

- [ ] **Done**
- **Work Item:** WI-045
- **Depends on:** TASK-107, TASK-108
- **Acceptance criteria:** AC-FR021-04, AC-FR049-04, AC-FR049-05, AC-FR050-05
- **Tier:** medium; it writes pages from recorded answers
- **Trivial:** no; every point is a user decision
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Ask the interface questions one at a time and record each answer. Update `charlar.html`, `settings-ai.html`, `settings-privacy.html`, the attribution page, `ux-stories.md`, `index.html` and `docs/DESIGN.md`. Then show the pages and record each approval. Verify: `python scripts/validate_sdd.py design`; the gate passes.

## WI-046 — Pensamiento profundo: provider options, plan, budget, and clarification

- [ ] **Done** (checked only when every task below is checked)

### TASK-183 — Record adr-027 and amend the privacy rule

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-108, TASK-190
- **Acceptance criteria:** AC-FR050-03
- **Tier:** strong; a decision that WI-046 to WI-048 depend on, and it changes a guarantee
- **Trivial:** no; an architecture and constitution change
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Add adr-027 (per-call provider options and the data Pensamiento profundo sends) as `Proposed`, present it with the exact constitution text (graph fact lines and plan part texts may be sent in this mode only), and stop until the user approves both. Then update `config.yaml`, its `Configuration Decisions` row and the rendered constitution. Add adr-027 only after checking the number is still free (it is provisional). If TASK-186 is merged first, start from the text it left. Verify: `validate_config.py check` and `render --verify`; the gate passes.

### TASK-158 — Extend the provider contract

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-183
- **Acceptance criteria:** AC-FR021-04, AC-FR050-04
- **Tier:** medium; the types are specified
- **Trivial:** no; it changes a public contract
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: a golden body of today's request for every provider, then the per-call time limit. Add `ChatOptions`, `TokenUsage`, `FinishReason`, and the time limit in `ProviderHttp`. Verify: default bodies are byte-identical; the gate passes.

### TASK-179 — Map the options for DeepSeek, OpenAI, and Gemini

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-158
- **Acceptance criteria:** AC-FR050-04
- **Tier:** medium; one adapter with three variants
- **Trivial:** no; outside contracts that are not verified yet
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Confirm each field in the official documentation and record the page and date. Tests first with recorded bodies: thinking on and off, JSON, output limit, usage, and each finish reason. A field that cannot be confirmed goes back to the Manager. Verify: the gate passes.

### TASK-180 — Map the options for Anthropic

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-158
- **Acceptance criteria:** AC-FR050-04
- **Tier:** medium; one adapter
- **Trivial:** no; an outside contract that is not verified yet
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** As TASK-179 for the Anthropic adapter: thinking, output limit, JSON asked for in the prompt, usage, and stop reasons. Today's default limit of 4,096 stays. Verify: the gate passes.

### TASK-159 — Store the three approved prompts

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-183
- **Acceptance criteria:** AC-FR022-01, AC-FR050-02, AC-FR050-05
- **Tier:** medium; text files and hash tests
- **Trivial:** no; three files that need the user's approval
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Present the plan, `profundo.txt` and clarify texts to the user, with each Análisis bíblico rule kept, changed or dropped. After approval, tests first: a pinned hash per text. Verify: the gate passes.

### TASK-161 — Limit calls, tokens, and time per question

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-158
- **Acceptance criteria:** AC-FR021-04, AC-FR050-04
- **Tier:** medium; small and fully specified
- **Trivial:** no; more than one file
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first with a fake clock: a fourth call refused, a call over 70,000 tokens refused before sending, real usage replacing the estimate, missing usage keeping it, and the 180-second limit. Build `QuestionBudget` and `BudgetedCalls`. Verify: the gate passes.

### TASK-160 — Write the plan call

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-159, TASK-161, TASK-179, TASK-180
- **Acceptance criteria:** AC-FR050-02, AC-FR050-03
- **Tier:** medium; a port with test vectors
- **Trivial:** no; several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first from P's vectors: caps, exact keys, duplicates, references, tag characters, and every fallback reason. The request holds only the prompt and the question. Verify: the gate passes.

### TASK-162 — Write the clarification call

- [ ] **Done**
- **Work Item:** WI-046
- **Depends on:** TASK-160
- **Acceptance criteria:** AC-FR050-03, AC-FR050-05
- **Tier:** medium; a port with test vectors
- **Trivial:** no; several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: when it runs and does not, each validation rule, the list built by code, and a request with only the question and the not-found texts (no label, kind, reason or coverage). Verify: the gate passes.

## WI-047 — Pensamiento profundo: evidence gather and filter

- [ ] **Done** (checked only when every task below is checked)

### TASK-163 — Port the Python text primitives

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-178
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; small functions with recorded vectors
- **Trivial:** no; later tasks depend on its exactness
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first from a Python dump: the folds, patterns, split, code-point order, floor division, number format, and JSON length. The store fold of TASK-136 is reused. Verify: the gate passes.

### TASK-164 — Port the gather types, references, and pivots

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-163
- **Acceptance criteria:** AC-FR050-02
- **Tier:** medium; a port with P's tests
- **Trivial:** no; it adds shared types
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first from P's reference and pivot tests. Build the data types, `GatherConstants`, the scanner for references inside a text, the book tables checked against a Python dump, and the question pivots. Verify: the gate passes.

### TASK-165 — Port the text search, session, and tools

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-136, TASK-154, TASK-164, TASK-177
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; large, with a clear source
- **Trivial:** no; large, with behaviour that decides the evidence
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: call budgets, duplicate calls, the hard stop, the 4,000-character cut, and each of the 7 tools. Verse text comes only from the active version. Verify: the gate passes.

### TASK-166 — Port the first gather round

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-165
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Tier:** strong; many ordered steps that share state
- **Trivial:** no; the core of the port
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first from P: each step, weights, bridge budgets, seeds, the three selection passes, ties, and reading. Verify: the gate passes.

### TASK-182 — Port the guarded second round

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-166
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Tier:** strong; a partial rollback that must be reproduced
- **Trivial:** no; subtle state
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: the second-round sources and caps, a failure in the middle that restores only the facts, the counters that stay used, and cancellation passed on. Verify: the gate passes.

### TASK-167 — Port the plan phase

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-160, TASK-182
- **Acceptance criteria:** AC-FR050-02
- **Tier:** strong; budgets and shares across parts
- **Trivial:** no; it decides the evidence of each part
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: skipped without a valid plan, literal parts first, the 20-verse and 6-fact share, one part never using another's budget, the call cache, and first-round evidence unchanged. Verify: the gate passes.

### TASK-181 — Port the subgraph routes

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-167
- **Acceptance criteria:** AC-FR050-01
- **Tier:** medium; separate routes with fixed caps
- **Trivial:** no; several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: for each route, the kinds it serves, its query and fact caps, and its order; also the numbering note and a missing place match. Verify: the gate passes.

### TASK-168 — Port the evidence filter

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-181
- **Acceptance criteria:** AC-FR050-02
- **Tier:** medium; a pure function with vectors
- **Trivial:** no; it decides what is sent
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first from P's 16 cases: duplicates, unrouted facts, the 80 and 92 fact caps, theme quotas, the 60,000-character cap, and the last of tied chunks. Verify: the gate passes.

### TASK-169 — Prove the parity of the gather

- [ ] **Done**
- **Work Item:** WI-047
- **Depends on:** TASK-156, TASK-168
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Tier:** medium; it extends the TASK-178 recorder
- **Trivial:** no; it accepts or rejects the port
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Extend the recorder to whole gather runs. Commit recordings from the invented graph only, and add the CI replay (ids, order, call counts). Run the real graph locally with invented questions; commit counts, hashes and an explanation of every difference. Verify: a changed constant makes the replay fail; the gate passes.

## WI-048 — Pensamiento profundo: answer, citations, and orchestration

- [ ] **Done** (checked only when every task below is checked)

### TASK-170 — Build the evidence request

- [ ] **Done**
- **Work Item:** WI-048
- **Depends on:** TASK-159, TASK-168
- **Acceptance criteria:** AC-FR050-02, AC-FR050-03
- **Tier:** medium; fully specified
- **Trivial:** no; it decides what leaves the phone
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: the whole request compared; no reference outside a tagged line; no id, route, source or reason; a fact emptied by the clean-up is dropped; a text that imitates the fence. Verify: the gate passes.

### TASK-171 — Check the structured answer

- [ ] **Done**
- **Work Item:** WI-048
- **Depends on:** TASK-159, TASK-104
- **Acceptance criteria:** AC-FR050-02
- **Tier:** medium; it builds on the WI-030 code
- **Trivial:** no; large, with many rules
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: the last coverage line wins, unknown values, heading variants, unknown or repeated themes, unsent tags dropped, and a part without a citation. Move the shared mark clean-up out of `CheckCitations` without changing it. Verify: the WI-030 tests pass unchanged; the gate passes.

### TASK-172 — Build the evidence section and related topics

- [ ] **Done**
- **Work Item:** WI-048
- **Depends on:** TASK-171, TASK-181
- **Acceptance criteria:** AC-FR050-01, AC-FR050-02
- **Tier:** medium; code-built lists with fixed caps
- **Trivial:** no; two components
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first: cited and other sent verses per part, a verse listed once, the 8-topic and 6-query caps, order, and nodes already sent left out. Verify: the gate passes.

### TASK-173 — Run the whole question

- [ ] **Done**
- **Work Item:** WI-048
- **Depends on:** TASK-162, TASK-170, TASK-172
- **Acceptance criteria:** AC-FR021-04, AC-FR050-02, AC-FR050-04, AC-FR050-05
- **Tier:** strong; time, budget, cancellation and fallbacks together
- **Trivial:** no; it joins every part
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first with a fake clock and provider: nothing sent when search is unavailable, plan failure, gather cut-off, no verse gives clarification without a thinking call, the time floor, each outcome, cancellation, at most three calls on every path, and logs without text. Verify: the gate passes.

## WI-049 — Pensamiento profundo on the Charlar screen

- [ ] **Done** (checked only when every task below is checked)

### TASK-174 — Wire the mode

- [ ] **Done**
- **Work Item:** WI-049
- **Depends on:** TASK-193, TASK-196, TASK-155, TASK-157, TASK-173
- **Acceptance criteria:** AC-FR049-05, AC-FR050-01
- **Tier:** medium; it follows the WI-031 wiring
- **Trivial:** no; several files
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Outline, replaced by the second planning pull request after WI-045. Tests first: routing to `AskProfundo`, a provider that is not checked sends nothing, and the mode stays disabled until Release 4. Verify: the gate passes.

### TASK-176 — Build the graph offer, notices, and attributions

- [ ] **Done**
- **Work Item:** WI-049
- **Depends on:** TASK-156, TASK-174
- **Acceptance criteria:** AC-FR049-04, AC-FR050-03
- **Tier:** medium; approved pages
- **Trivial:** no; several screens
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Outline, replaced by the second planning pull request after WI-045. UI tests first: offer, progress, cancel, failure, retry, the privacy notice shown before the first question in this mode, and the approved attributions. Verify: `connectedDebugAndroidTest`; the gate passes.

### TASK-175 — Build the progress and answer screens

- [ ] **Done**
- **Work Item:** WI-049
- **Depends on:** TASK-174
- **Acceptance criteria:** AC-FR021-04, AC-FR050-02, AC-FR050-05
- **Tier:** medium; approved pages
- **Trivial:** no; several states
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Outline, replaced by the second planning pull request after WI-045. UI tests first for each approved state and each outcome, including saving the conversation (FR-034). Every link is a verified citation. A need for a Room change stops the task and goes to the user. Verify: `connectedDebugAndroidTest`; the gate passes.

### TASK-137 — Check the providers live and enable the mode

- [ ] **Done**
- **Work Item:** WI-049
- **Depends on:** TASK-133, TASK-136, TASK-105, TASK-103, TASK-169, TASK-175, TASK-176
- **Acceptance criteria:** AC-FR049-05, AC-FR050-01, AC-FR050-02
- **Tier:** medium; a written procedure
- **Trivial:** no; it spends money and enables a feature
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Outline, replaced by the second planning pull request after WI-045. Write the live check in `docs/ENVIRONMENT.md`: four providers, three kinds of call, with time, tokens and citations. Ask the user to approve the spending, then run it with their keys. Offer only the providers that pass. Give the user one phone checklist: the parity run, times, memory, airplane mode, and US-005 SCENARIO 6. Then enable the mode. Verify: the results are in the CHANGELOG; the gate passes.

## WI-050 — Selecting messages and Crear prédica

- [ ] **Done** (checked only when every task below is checked)

### TASK-186 — Record the ADR and amend the privacy rule for Crear prédica

- [ ] **Done**
- **Work Item:** WI-050
- **Depends on:** TASK-118, TASK-184, TASK-190
- **Acceptance criteria:** AC-FR051-03
- **Tier:** strong; it changes a guarantee and later tasks depend on it
- **Trivial:** no; an ADR and a constitution change
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Add an ADR with the next free number as `Proposed`: the data a Crear prédica request holds (instructions, selected messages, the verses they cite or show), the notice shown first, and no automatic retry. Present it with the exact amendment and the proposed version (the next MAJOR one), and stop until the user approves both. Then update `config.yaml`, its `Configuration Decisions` row, the rendered constitution and the amendment log. If TASK-183 is merged first, start from the text it left. Verify: `validate_config.py check` and `render --verify`; the gate passes.

### TASK-187 — Build the Crear prédica request and reader

- [ ] **Done**
- **Work Item:** WI-050
- **Depends on:** TASK-106, TASK-185, TASK-186
- **Acceptance criteria:** AC-FR022-01, AC-FR051-02, AC-FR051-03
- **Tier:** medium; it follows the WI-029 and WI-030 patterns
- **Trivial:** no; new files and a text the user approves
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** First ask the user to approve the instruction text and the reading of AC-FR022-01, and record both (the draft is in the Work Item section of `.sdd/PLAN.md`; its rule 6 is to be raised). Then, tests first: the text pinned by hash, `PredicaRequests` compared as a whole string, the 30,000-character limit, the version rule, `CreatePredica` with one call and a 60-second limit, `PredicaReader`, a table-driven citation test, and the copy format. Nothing calls it yet. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; the gate passes.

### TASK-138 — Select messages and show the prédica

- [ ] **Done**
- **Work Item:** WI-050
- **Depends on:** TASK-107, TASK-193, TASK-196, TASK-187
- **Acceptance criteria:** AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR034-02, AC-FR051-01, AC-FR051-02, AC-FR051-03
- **Tier:** medium; approved pages and a clear design
- **Trivial:** no; several files and new states
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Tests first. Build the selection (long-press and the TalkBack action; allowed while a question is answered, with Crear prédica disabled until it ends), the top bar with Copiar, Compartir and Crear prédica, the one-time dialog, "Creando la prédica…", the failure banners with the selection kept, and the prédica message with Copiar and Compartir. Add the prédica sentence to the Ajustes > IA and Ajustes > Privacidad screens of the app (the pages are TASK-184) and the `predica.notice` row. Store the prédica with its chat while "Guardar historial" is on; a Room change stops the task and goes to the user. Until TASK-189, Back does nothing while a prédica is being made. Verify: `connectedDebugAndroidTest` on the emulator; the gate passes.

### TASK-188 — Propose the ADR for the finished-prédica notification

- [ ] **Done**
- **Work Item:** WI-050
- **Depends on:** TASK-186
- **Acceptance criteria:** AC-FR051-01
- **Tier:** strong; a new platform concept with no precedent in the repository
- **Trivial:** no; an architecture decision
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Start only when the notification questions are answered and recorded. Check the current Android and Play rules in the official documentation. Add an ADR with the next free number as `Proposed`: the permissions, whether a service keeps the app running, the notification channel and its content, and what happens without permission. Stop until the user accepts it. Verify: the approval is recorded; the gate passes.

### TASK-189 — Let the Reader leave while a prédica is made

- [ ] **Done**
- **Work Item:** WI-050
- **Depends on:** TASK-108, TASK-138, TASK-188
- **Acceptance criteria:** AC-FR051-01
- **Tier:** medium; the ADR of TASK-188 fixes the design
- **Trivial:** no; manifest, new component and page change
- **Done when:** its pull request is merged after the review rounds the constitution requires, the last one with no blockers.
- **Action:** Add the new criterion for this behaviour to `.sdd/SPEC.md`, to the criteria of this Work Item and of this task. Update `screens/charlar.html` with the leaving dialog and get the page approved again. Then, tests first, build the dialog, the permission request, the notification and its tap, as the ADR of TASK-188 says. Prepare the end-of-Work-Item phone checklist. Verify: `connectedDebugAndroidTest` on the emulator, on API 26 and on API 33 or later; the gate passes.
