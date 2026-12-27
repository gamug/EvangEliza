# SDD Tasks

Task register for the hierarchy `FR > WI > Task` defined in [`PLAN.md`](./PLAN.md). Every Work Item names one parent requirement, and every task has exactly one parent Work Item. `Depends on` lists one or more task IDs separated by commas; a task starts only when all of them are done.

`$SKILL_DIR` is the directory containing the `sdd-init` skill's `SKILL.md` (see "Running the tooling" there); commands run from the project root.

Every Work Item and task carries a checkbox: `[ ]` is the template value and `[x]` means done. A Work Item is checked only when every task under it is checked, in the same change as its last task. This register is immutable, so progress is not tracked before TASK-010: TASK-010 carries it into `.sdd/TASKS.md`, checks TASK-001 through TASK-009 and the Work Items they complete (WI-001 and WI-002), and WI-003 is checked when TASK-010 is. Progress is tracked there from then on. Work Items and tasks added to `.sdd/TASKS.md` carry the same boxes and follow the same rule.

## WI-001 — Run the discovery skill and create PRODUCT.md

- [x] **Done** (checked only when every task below is checked)

### TASK-001 — Execute the discovery workflow

- [x] **Done**
- **Work Item:** WI-001
- **Depends on:** none
- **Acceptance criteria:** AC-FR001-01
- **Action:** Run all six phases of `$SKILL_DIR/SKILL.md`, including the Governance & Workflow checklist, except that writing `docs/PRODUCT.md` and seeding `adr.md` are TASK-003, and approving PRODUCT.md and accepting the seeded ADRs are TASK-004. Nothing else in FR-001 may start before this task.

### TASK-002 — Collect discovery outputs

- [x] **Done**
- **Work Item:** WI-001
- **Depends on:** TASK-001
- **Acceptance criteria:** AC-FR001-01
- **Action:** Assemble use cases, requirements, user stories, stack evaluation, ADRs (seeded into the root `adr.md` in TASK-003), environment and governance decisions, risks, and roadmap.

### TASK-003 — Write PRODUCT.md

- [x] **Done**
- **Work Item:** WI-001
- **Depends on:** TASK-002
- **Acceptance criteria:** AC-FR001-01
- **Action:** Write `docs/PRODUCT.md` from `$SKILL_DIR/templates/product-template.md`, filling each numbered section from its phase fragment. Seed the root `adr.md` from the ADRs in section 5 as Phase 4 step 5 of `$SKILL_DIR/SKILL.md` describes, and keep it in sync while iterating. Use three-digit IDs, each defined once and every reference resolving; give each FR an EARS pattern that matches its statement and one MoSCoW priority; score risks as Impact × Probability. Mark every open decision with `UNRESOLVED:`, and run `python "$SKILL_DIR/scripts/validate_discovery.py" --draft docs/PRODUCT.md` until it passes. Draft mode lists the template placeholders still to replace; approval fails while any remain.

### TASK-004 — Resolve open decisions and record approval

- [x] **Done**
- **Work Item:** WI-001
- **Depends on:** TASK-003
- **Acceptance criteria:** AC-FR001-01
- **Action:** Ask the user about every `UNRESOLVED:` item and update `docs/PRODUCT.md`, applying any change to a section 5 ADR to its `adr.md` block in the same step. Present the document for approval and record it in its `## Approval` section (`Approved by:`, `First approved on: YYYY-MM-DD`, `Approved on: YYYY-MM-DD`, and `Approved content:` with the hash printed by `validate_discovery.py --hash docs/PRODUCT.md` once the user has approved). Run the validator without `--draft`; it must pass. Any later edit outside the Approval and Configuration Decisions sections invalidates the approval until the user approves again. This is the entry gate of WI-002, enforced by `validate_config.py`. Then accept the seeded ADRs as Phase 6 step 5 of `$SKILL_DIR/SKILL.md` describes (reconcile with section 5, accept, re-read). `validate_config.py` does not check the ADR acceptance; it is a manual gate. This task is not done, and TASK-005 does not start, until every seeded ADR in `adr.md` is `Accepted` with `Approved by` and `Approved on` filled.

## WI-002 — Create config.yaml

- [x] **Done** (checked only when every task below is checked)

### TASK-005 — Scaffold config.yaml and fill stated values

- [x] **Done**
- **Work Item:** WI-002
- **Depends on:** TASK-004
- **Acceptance criteria:** AC-FR001-02
- **Action:** Run `validate_config.py scaffold`. It writes the `config.yaml` skeleton, with the PRODUCT.md section each key usually comes from, and appends the `Configuration Decisions` table to `docs/PRODUCT.md`. Fill only values that `docs/PRODUCT.md` states explicitly, and record each one in the table with source `PRODUCT.md § <section>`; `check` verifies that the section exists, has no subsections, and contains the value (every item, for lists and maps) as a whole token, so `3.1` is not evidence for "3.12.2". The Approval and Configuration Decisions sections are never evidence. Record lists and maps as compact JSON and escape `|` in values as `\|`.

### TASK-006 — Define domain sections

- [x] **Done**
- **Work Item:** WI-002
- **Depends on:** TASK-005
- **Acceptance criteria:** AC-FR001-02
- **Action:** From the use cases, functional requirements, ADRs, and risks in `docs/PRODUCT.md`, propose the domain-specific constitution sections (for example models, services, storage, AI behavior, evaluation) as `domain_sections` entries with a `title` and `rules`. Confirm them with the user, write them to `config.yaml`, and record the `domain_sections` row as compact JSON with source `user, YYYY-MM-DD` (`check` rejects a `PRODUCT.md §` source here) so `check` detects any later change. An empty list is valid only when the user confirms the project needs none.

### TASK-007 — Ask the user for every remaining value

- [x] **Done**
- **Work Item:** WI-002
- **Depends on:** TASK-006
- **Acceptance criteria:** AC-FR001-02
- **Action:** This task is the only place configuration questions are asked. For every value `docs/PRODUCT.md` does not state, ask a context-rich question. A value the document only implies is proposed to the user and confirmed, never written silently. Record each answer in the table with source `user, YYYY-MM-DD`. Propose `.github/workflows/validators.yml` as `quality.ci_file`: the project's quality gates replace the template's maintenance steps in that workflow, so it stays the single CI file.

### TASK-008 — Validate config.yaml

- [x] **Done**
- **Work Item:** WI-002
- **Depends on:** TASK-007
- **Acceptance criteria:** AC-FR001-02
- **Action:** Run `validate_config.py check`. It fails on missing or empty keys, keys without a valid recorded source, and recorded values that differ from `config.yaml`. Return to TASK-007 for every reported key.

## WI-003 — Render constitution.md and synchronize SDD objects

- [x] **Done** (checked only when every task below is checked)

### TASK-009 — Render constitution.md

- [x] **Done**
- **Work Item:** WI-003
- **Depends on:** TASK-008
- **Acceptance criteria:** AC-FR001-03
- **Action:** Run `validate_config.py render` to create `.sdd/constitution.md` from root `config.yaml` and the immutable `$SKILL_DIR/memory/constitution.md`. Rendering re-runs `check` and fails on any missing value or leftover placeholder. Do not edit the rendered file by hand; re-run `render` after any `config.yaml` change.

### TASK-010 — Synchronize all SDD objects

- [x] **Done**
- **Work Item:** WI-003
- **Depends on:** TASK-009
- **Acceptance criteria:** AC-FR001-03
- **Action:** Create or update `.sdd/SPEC.md`, `.sdd/PLAN.md`, `.sdd/TASKS.md`, and `.sdd/CHANGELOG.md` to match the approved `docs/PRODUCT.md` and preserve traceability. Keep `FR-001` and its Work Items as the initialization requirement and add the product requirements from `docs/PRODUCT.md`, which are numbered from `FR-002`. Carry this task register into `.sdd/TASKS.md` with TASK-001 through TASK-009, WI-001, and WI-002 checked; progress is tracked there from now on. Finish with `validate_config.py render --verify`.

## WI-004 — Create folders and non-programmatic dependencies

- [x] **Done** (checked only when every task below is checked)

### TASK-011 — Create the approved project structure

- [x] **Done**
- **Work Item:** WI-004
- **Depends on:** TASK-010
- **Acceptance criteria:** AC-FR001-04
- **Action:** Create approved folders, configuration locations, documentation paths, environment templates, and other non-programmatic dependencies.

### TASK-012 — Verify non-programmatic dependencies

- [x] **Done**
- **Work Item:** WI-004
- **Depends on:** TASK-011
- **Acceptance criteria:** AC-FR001-04
- **Action:** Check that the structure matches PRODUCT.md and constitution.md without adding application source code.

## WI-005 — Set up the system environment

- [x] **Done** (checked only when every task below is checked)

### TASK-013 — Implement the selected environment setup

- [x] **Done**
- **Work Item:** WI-005
- **Depends on:** TASK-012
- **Acceptance criteria:** AC-FR001-05
- **Action:** Configure the approved devcontainer, Docker, host-only, or explicitly no-container environment.

### TASK-014 — Run baseline environment checks

- [x] **Done**
- **Work Item:** WI-005
- **Depends on:** TASK-013
- **Acceptance criteria:** AC-FR001-05
- **Action:** Create the environment and run the documented baseline checks without committing secrets.

## WI-006 — Automate environment reproduction

- [x] **Done** (checked only when every task below is checked)

### TASK-015 — Create initialization automation

- [x] **Done**
- **Work Item:** WI-006
- **Depends on:** TASK-014
- **Acceptance criteria:** AC-FR001-06
- **Action:** Create `scripts/init.sh` or the approved equivalent to reproduce the environment from a clean checkout. Configure the project's pre-commit hook (the configured `quality.commit_hook`, which also enforces the commit convention) and its CI workflow with the project's own quality gates. The discovery and configuration validators serve initialization only; they are run during WI-001 to WI-003 and are not part of the project's hook or CI.

### TASK-016 — Verify reproducibility and document recovery

- [x] **Done**
- **Work Item:** WI-006
- **Depends on:** TASK-015
- **Acceptance criteria:** AC-FR001-06
- **Action:** Re-run initialization, verify actionable failures, and document the recovery/reproduction procedure for contributors.

## WI-007 — Plan Phase 0 and Release 1 and define their acceptance criteria

- [x] **Done** (checked only when every task below is checked)

### TASK-017 — Record the Phase 0 and Release 1 plan

- [x] **Done**
- **Work Item:** WI-007
- **Depends on:** TASK-016
- **Acceptance criteria:** AC-FR001-03
- **Action:** Apply the approved plan. In `.sdd/PLAN.md`: the FR-001 introduction, the WI-007 section, the Product delivery plan with its Work Items column, Release 1 architecture, verification and rollout, the decisions and defaults table, and the WI-008 to WI-035 sections. In `.sdd/TASKS.md`: the hierarchy line, and WI-007 to WI-035 with their tasks, all unchecked except this one. In `.sdd/SPEC.md`: replace the Traceability bullets "FR-001 contains WI-001 through WI-006" and "no WI may exist without FR-001" with "FR-001 contains WI-001 through WI-007", "each product Work Item names one parent requirement in PLAN.md", and "no task may exist without a WI, and no WI without a parent FR". Add the AC ID scheme sentence: product criteria are `AC-FRnnn-nn`, numbered per requirement. Commit as `docs(sdd): plan Phase 0 and Release 1 [FR-001][WI-007][TASK-017]`. Verify: `validate_config.py render --verify` passes; `grep -c '^### TASK-' .sdd/TASKS.md` equals `grep -c '^- \*\*Work Item:\*\*' .sdd/TASKS.md`; the gate `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect` passes.

### TASK-018 — Write the Release 1 acceptance criteria

- [x] **Done**
- **Work Item:** WI-007
- **Depends on:** TASK-017
- **Acceptance criteria:** AC-FR001-03
- **Action:** The entries, the filled Acceptance scenarios column, and the shortened sentence of `.sdd/SPEC.md` are drafted in the TASK-017 change. This task is done when the user has approved the new scenarios (Q23 included, default, pending user approval in this task) and the approval date is recorded. Add to the Acceptance criteria section of `.sdd/SPEC.md` one entry per ID in the approved Release 1 AC table. An entry that reuses a user-story scenario cites it (for example "`US-001` SCENARIO 1") instead of copying it. A new scenario is written in GIVEN-WHEN-THEN only from the use-case flows of `docs/PRODUCT.md`, and uses Spanish strings only where PRODUCT.md gives them. Fill the Acceptance scenarios column for `FR-008`, `FR-009`, `FR-027`, `FR-038`, `FR-045`, and `FR-046`, and shorten the sentence at SPEC.md line 69 to `FR-039` (Release 4). Present the new scenarios to the user and record the approval date in the CHANGELOG. Verify: every ID printed by `grep -o 'AC-FR[0-9]*-[0-9]*' .sdd/TASKS.md | sort -u` is defined exactly once in `.sdd/SPEC.md`; `validate_config.py render --verify` and the gate pass.

### TASK-019 — Record the Phase 0 pass criteria

- [x] **Done**
- **Work Item:** WI-007
- **Depends on:** TASK-018
- **Acceptance criteria:** AC-FR001-03
- **Action:** The criteria are drafted in the TASK-017 change with the defaults of the decisions table in `.sdd/PLAN.md`. This task is done when the user has approved or changed each default (Q2 to Q6, Q19, and Q24), the criteria match the answers, and the approval date is recorded. Write `AC-FR013-03` to `AC-FR013-06` and `AC-FR013-02` in `.sdd/SPEC.md` with the thresholds, the reference device, and the measurement protocol the user chose (questions Q2 to Q6 and Q19 of the design). State that the spike reports go in `docs/spikes/` with a `Verdict: PASS` or `Verdict: FAIL` line. Verify: the IDs are defined once and the gate passes.

## WI-008 — Spike: ONNX Runtime Mobile on 16 KB pages (RSK-014)

- [x] **Done** (checked only when every task below is checked)

### TASK-020 — Pin the embedding model export and add ONNX Runtime Mobile

- [x] **Done**
- **Work Item:** WI-008
- **Depends on:** TASK-019
- **Acceptance criteria:** AC-FR013-03
- **Action:** The design names:
  - the multilingual-e5-small int8 ONNX export: repository, revision, file, size, SHA-256, license, and tokenizer files
  - the `onnxruntime-android` version
  - the `androidx.test` runner and `ext.junit` versions for instrumented tests

  The user approves them (dependency and model checkpoint, adr-004). Add the libraries to `gradle/libs.versions.toml` and `app`, and refresh the locks with `./gradlew dependencies --write-locks`. Do not commit the model. Document its download and checksum in `docs/ENVIRONMENT.md`, keep it in a git-ignored folder, and add the ignore rule. A build without the model still passes. Verify: `sha256sum` of the downloaded file matches the pinned value; `./gradlew dependencies` is stable on a second `--write-locks` run; the gate `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect` passes.

### TASK-021 — Check 16 KB page support and write the spike report

- [x] **Done**
- **Work Item:** WI-008
- **Depends on:** TASK-020
- **Acceptance criteria:** AC-FR013-03
- **Action:** Build the debug APK, then check the alignment of every native library with `zipalign -c -P 16 -v 4 app/build/outputs/apk/debug/app-debug.apk` and with the ELF alignment check described in the official Android 16 KB page size guide (cite its URL and the access date). Add an instrumented test that embeds one fixed sentence and asserts the output dimension. Run it on an emulator with a 16 KB page system image. Write `docs/spikes/rsk-014-onnx-16kb.md` with the environment, versions, hashes, commands, outputs, and verdict. On FAIL, stop: add an ADR with `Status: Proposed` for LiteRT and ask the user. Verify: `./gradlew connectedDebugAndroidTest` passes on the 16 KB emulator, and the gate passes.

## WI-009 — Spike: Kotlin tokenizer parity (RSK-006)

- [x] **Done** (checked only when every task below is checked)

### TASK-022 — Create the shared core module

- [x] **Done**
- **Work Item:** WI-009
- **Depends on:** TASK-020
- **Acceptance criteria:** AC-FR013-04
- **Action:** Add an ADR with `Status: Proposed` covering:
  - a pure Kotlin/JVM Gradle module `core` (Q7, approved by the user on 2026-12-15, adr-013), used by `app` and later by `index-builder`, holding the tokenizer and the search core
  - its boundaries: no Android dependency
  - ktlint and detekt applied to it
  - its tests run by the unchanged gate command, through a `testDebugUnitTest` task in `core` that depends on `test`
  - the JaCoCo 80% check extended to it

  Ask the user whether the constitution's project structure needs an amendment. Stop until the ADR is Accepted. Then create the module, include it in `settings.gradle.kts`, and write its lockfile. Verify: a deliberately failing test in `core` makes `./gradlew testDebugUnitTest` fail (revert it afterwards); `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-023 — Produce reference token IDs with the oracle

- [x] **Done**
- **Work Item:** WI-009
- **Depends on:** TASK-022
- **Acceptance criteria:** AC-FR013-04
- **Action:** With the Python package `tokenizers` 0.23.3 (Q6; the user approved the pin on 2026-12-15, recorded in adr-014), installed on the developer machine only and never in the hooks or CI (adr-005 test oracle), write `scripts/tokenizer_oracle.py`. It reads text lines and writes token IDs using the pinned export's tokenizer files. Commit a small hand-made fixture under `core/src/test/resources/tokenizer/` with its expected IDs. The fixture covers a few verses, queries with the "query: " and "passage: " prefixes, accents, ñ, punctuation, numbers, old spellings, and a verse longer than the maximum length. The full-corpus output stays in a git-ignored folder. Verify: two runs on the fixture produce identical output; `python -m unittest discover -s tests` and the gate pass.

### TASK-024 — Implement the Kotlin tokenizer

- [x] **Done**
- **Work Item:** WI-009
- **Depends on:** TASK-023
- **Acceptance criteria:** AC-FR013-04
- **Action:** In `core`, implement the tokenizer that the pinned tokenizer files define: normalization, pre-tokenization, model algorithm, special tokens, and truncation. The real vocabulary is loaded at runtime from the model folder. Unit tests use a tiny hand-made vocabulary to test the algorithm, plus the TASK-023 fixture. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass, and `./gradlew :core:tokenizerFixture` passes on the real model files (local only, not part of CI).

### TASK-025 — Run full parity and write the spike report

- [x] **Done**
- **Work Item:** WI-009
- **Depends on:** TASK-024
- **Acceptance criteria:** AC-FR013-04
- **Action:** Add a local-only Gradle task `:core:tokenizerParity`. It reads `bible/` and the oracle output, compares the token IDs of every verse of the three versions ("passage: ") and every test query ("query: "), and prints the counts and the first mismatches. Write `docs/spikes/rsk-006-tokenizer-parity.md` with the verdict. On FAIL, stop: propose the adr-005 Python build fallback as an ADR and ask the user. Verify: `./gradlew :core:tokenizerParity` output is attached to the report, and the gate passes.

## WI-010 — Spike: search latency and memory on a 4 GB device (RSK-001)

- [x] **Done** (checked only when every task below is checked)

### TASK-026 — Build the embedding wrapper and the vector scan

- [x] **Done**
- **Work Item:** WI-010
- **Depends on:** TASK-021, TASK-025
- **Acceptance criteria:** AC-FR013-05
- **Action:** In `app` `data`, write an ONNX session wrapper. It loads from a file path off the UI thread, builds the inputs the pinned export requires, and pools and normalizes as its model card states. In `core`, write an int8 cosine top-k scan over a heap `ByteArray` and over a memory-mapped `ByteBuffer`, with unit tests against a brute-force float reference. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-027 — Write the latency benchmark harness

- [x] **Done**
- **Work Item:** WI-010
- **Depends on:** TASK-026
- **Acceptance criteria:** AC-FR013-05
- **Action:** Add an instrumented test in `app/src/androidTest` that:
  - writes synthetic int8 vectors for the RVG 2004 verse count (counted from the local CSV) at the model dimension
  - measures model load (cold), tokenize plus embed, the heap and memory-mapped scans, and top-15 selection
  - reports peak memory, warm latency over the test query list, and p50 and p95, through instrumentation status

  Verify: `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<benchmark class>` runs on an emulator; the gate passes.

### TASK-028 — Measure on the reference device and write the spike report

- [x] **Done**
- **Work Item:** WI-010
- **Depends on:** TASK-027
- **Acceptance criteria:** AC-FR013-05
- **Action:** Run the harness on the reference device approved in TASK-019 on 2026-12-15 (Q2: a Samsung Galaxy S24 FE (8 GB) with the memory of the app limited to simulate a 4 GB phone, as the user amended Q2 on 2026-12-15; the way the limit is applied is designed in this task). Write `docs/spikes/rsk-001-search-latency.md` with the device, Android version, raw numbers, verdict, and a recommendation of heap or memory-mapped access for WI-021. On FAIL, stop: propose the section 4 switch trigger as an ADR and ask the user. Verify: the benchmark command passes on the device, and the gate passes.

## WI-011 — Spike: Google Play install size (RSK-018)

- [x] **Done** (checked only when every task below is checked)

### TASK-029 — Measure the release bundle against Play limits

- [x] **Done**
- **Work Item:** WI-011
- **Depends on:** TASK-021
- **Acceptance criteria:** AC-FR013-06
- **Action:** Record Google Play's current limits (base module, install-time asset packs, total) from the official documentation, with URLs and the access date. Build `./gradlew bundleRelease` with the pinned model, the RVG 2004 text, and a vectors file of the computed size, then build an APK set with `bundletool build-apks --bundle=app/build/outputs/bundle/release/app-release.aab --output=app.apks` and measure it with `bundletool get-size total --apks=app.apks` (the bundletool version is approved by the user; `get-size total` takes `--apks`, not `--bundle`). Keep the experiment's build changes out of `master` unless the user approves them. Verify: the measured sizes and commands are recorded; the gate passes.

### TASK-030 — Prototype an asset pack if needed and write the spike report

- [x] **Done**
- **Work Item:** WI-011
- **Depends on:** TASK-029
- **Acceptance criteria:** AC-FR013-06
- **Action:** If the base module is over the limit, prototype an install-time asset pack for the model and vectors (a build config change that needs approval) and measure again. Write `docs/spikes/rsk-018-play-size.md` with the limits, sizes, the chosen delivery, and the verdict. Verify: the gate passes.

## WI-012 — Phase 0 gate review

- [x] **Done** (checked only when every task below is checked)

### TASK-031 — Decide the Phase 0 gate

- [x] **Done**
- **Work Item:** WI-012
- **Depends on:** TASK-021, TASK-025, TASK-028, TASK-030
- **Acceptance criteria:** AC-FR013-03, AC-FR013-04, AC-FR013-05, AC-FR013-06
- **Action:** Summarize the four verdicts, confirm that every FAIL has a decided ADR, present them to the user, and record the go or no-go. Record it in the PLAN.md delivery table ("Phase 0 passed on YYYY-MM-DD" or the revised plan) and in the CHANGELOG. Revise WI-021 (index access mode) and WI-034 (asset delivery) with the results. Verify: `grep -H 'Verdict:' docs/spikes/*.md` lists four reports; the gate passes.

## WI-013 — Design the Release 1 UX/UI

- [x] **Done** (checked only when every task below is checked)

### TASK-032 — Brainstorm with the user before any design work

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-019
- **Acceptance criteria:** AC-FR027-03
- **Action:** This is a gate. No wireframe, mockup, token, copy, or screen specification is drafted before it ends. Hold the brainstorming session with the user, asking question groups A to M of the WI-013 section in PLAN.md one group at a time, each with options and a recommendation, and ask group M (visual direction) right after group A because it frames the others. Group B settles Q12 and group D settles Q11, which are confirmed again in TASK-068. Record every answer with its date in `docs/DESIGN.md` under `## Decisions`, the only section created in this task. An unanswered question is recorded as open, with the task it blocks. The user confirms the Decisions section before TASK-033 starts. Verify: every group has an answer or an open marker; the gate passes.

### TASK-033 — Write the screen inventory, navigation map, and first-run flow

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-032
- **Acceptance criteria:** AC-FR027-03, AC-FR002-01
- **Action:** In `docs/DESIGN.md`, list every Release 1 screen and sheet with an ID, its FR and AC IDs, its entry points, its back behavior, and the name of its mockup file under `docs/design/` (one file per view). Add a text navigation map for La Biblia, Buscar, Charlar, and the Settings tab label from TASK-032. Describe the first-run flow: the Bible import, default version Reina Valera Gómez 2004, and model loading. Map every Release 1 FR to a screen or mark it non-visual. Verify: each Release 1 FR from SPEC.md appears in the mapping; the gate passes.

### TASK-034 — Define the visual system and theme tokens

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-033
- **Acceptance criteria:** AC-FR027-03, AC-FR004-01, AC-FR004-02
- **Action:** Write the token tables in the visual direction decided in group M of TASK-032:
  - light, dark, and sepia color roles in hex, with the contrast ratio of every text and background pair against the target from TASK-032
  - the reading and UI typography scales
  - the reader font-size steps and line height
  - spacing, shapes, elevation, motion, highlight colors per theme, and the verse-number style

  Name the tokens so that the mockups use them as CSS custom properties and the Compose theme uses the same names and hex values. Use system fonts unless the user approved a bundled font, which is a dependency with a license. Verify: the contrast table is complete; the gate passes.

### TASK-035 — Specify and mock up the reader, picker, and history

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-034
- **Acceptance criteria:** AC-FR027-03, AC-FR003-01, AC-FR003-02, AC-FR005-02, AC-FR002-01
- **Action:** First write the mockup conventions in `docs/DESIGN.md`: the file naming, the inline style block that is copied into every file (its theme variables come from TASK-034), how the themes and states are switched as chosen in TASK-032, the device frame and width, and how elements are labelled with their AC IDs. Then specify in `docs/DESIGN.md` and build as self-contained files under `docs/design/`:
  - the chapter view (`reader.html`)
  - the book, chapter, and verse picker (`picker.html`)
  - the reading history (`history.html`)
  - the passage-not-available message

  Each file shows the three themes, the smallest and largest font step, and its key states. Verify: `grep -nEi 'https?:|@import|<link|<script[^>]*src|url\(' docs/design/*.html` prints nothing; each file opens offline in a browser at 360 and 412 px widths and the browser is recorded; every listed AC has an element in a mockup; the gate passes.

### TASK-036 — Specify and mock up the verse menu and annotations

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-035
- **Acceptance criteria:** AC-FR027-03, AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02, AC-FR012-01
- **Action:** Specify in `docs/DESIGN.md` and build as self-contained files under `docs/design/`:
  - the verse menu with the seven FR-010 labels in order, including the Release 1 behavior of Añadir a sermón (`verse-menu.html`)
  - the Copiar versículo format
  - the highlight, bookmark, and note indicators on a verse, the note editor, and the remove confirmation (`note-editor.html`)
  - the bookmarks and notes list, if the user wants it in Release 1 (`annotations.html`)
  - the write-failure state

  Each file shows the three themes and its key states. Verify: the external-request grep of TASK-035 prints nothing; each file opens offline in a browser; every listed AC has an element in a mockup; the gate passes.

### TASK-037 — Specify and mock up Buscar and the vector download

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-036
- **Acceptance criteria:** AC-FR027-03, AC-FR013-01, AC-FR015-01, AC-FR016-01, AC-FR017-01, AC-FR038-01, AC-FR045-01, AC-FR046-01
- **Action:** Specify in `docs/DESIGN.md` and build as self-contained files under `docs/design/`:
  - Buscar (`buscar.html`): the query box, the result row, the relevance indicator form, the "coincidencia exacta" mark, how semantic and exact results are arranged, direct references, and the loading, empty, and unavailable states
  - the vector download prompt, progress, and failure (`vector-download.html`)

  Each file shows the three themes and its key states. Verify: the external-request grep of TASK-035 prints nothing; each file opens offline in a browser; every listed AC has an element in a mockup; the gate passes.

### TASK-038 — Specify and mock up Charlar and the citation preview

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-037
- **Acceptance criteria:** AC-FR027-03, AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-03
- **Action:** Specify in `docs/DESIGN.md` and build as self-contained files under `docs/design/`:
  - Charlar (`charlar.html`): the message layout, the question input, the sending state, the distinction of quotation, explanation, and interpretation, the dropped-citation handling, and failure, retry, and timeout
  - the citation element and its preview with the open-chapter button (`citation-preview.html`)
  - the notice that the question and the verses are sent to the provider

  Each file shows the three themes and its key states. Verify: the external-request grep of TASK-035 prints nothing; each file opens offline in a browser; every listed AC has an element in a mockup; the gate passes.

### TASK-039 — Specify and mock up saved chats, Settings, and the first-run import

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-038
- **Acceptance criteria:** AC-FR027-03, AC-FR002-01, AC-FR006-01, AC-FR007-01, AC-FR008-01, AC-FR009-01, AC-FR023-01, AC-FR024-01, AC-FR034-01, AC-FR035-01
- **Action:** Specify in `docs/DESIGN.md` and build as self-contained files under `docs/design/`:
  - the first-run import with progress, error, and done states (`first-run.html`)
  - saved chats with deletion, Borrar todo, and the "Guardar historial" toggle (`saved-chats.html`)
  - Settings: the version list with license notes, the 1858 alert, and the load-failure message (`settings-versions.html`); theme and font (`settings-reading.html`); provider and masked key (`settings-ai.html`); and Guardar historial and Borrar todo (`settings-privacy.html`)

  Each file shows the three themes and its key states. Verify: the external-request grep of TASK-035 prints nothing; each file opens offline in a browser; every listed AC has an element in a mockup; the gate passes.

### TASK-040 — Define states, Spanish copy, and accessibility

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-039
- **Acceptance criteria:** AC-FR027-03, AC-FR027-01
- **Action:** Write a state matrix (loading, empty, error, offline) per screen and check that each mockup shows its states. Write the Spanish copy inventory: every visible string with its screen ID. Strings from SPEC.md are marked `SPEC` and used verbatim. All others are marked `propuesta` until TASK-042, in the register chosen in TASK-032. Write the accessibility requirements: touch targets, the contrast target, TalkBack labels for verse numbers, citations, and the relevance indicator, the largest font scale, and no information shown by color alone. Verify: every screen has a state row and every string has a status; the gate passes.

### TASK-041 — Complete the index page and check the mockups

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-040
- **Acceptance criteria:** AC-FR027-03
- **Action:** Complete `docs/design/index.html`, itself self-contained and offline and in the approved visual direction. It links every mockup of the inventory with its title, screen ID, and AC IDs, grouped by area. Then check the whole set and fix the gaps: every inventory view has a file and every file is in the index; the theme colors equal the TASK-034 tables; every visible string equals the copy inventory of TASK-040; each file shows the three themes and the key states of the state matrix. Verify: the external-request grep of TASK-035 prints nothing; the count of `docs/design/*.html` files equals the inventory count plus the index; the index opens offline in a browser and every link works; the gate passes.

### TASK-042 — Review and approve the design and the mockups

- [x] **Done**
- **Work Item:** WI-013
- **Depends on:** TASK-041
- **Acceptance criteria:** AC-FR027-03
- **Action:** Present `docs/DESIGN.md` and the mockups (open `docs/design/index.html` in a browser) to the user and revise them until approved. Record `Approved by` (the name the user gives), `Approved on`, and `Approved commit` in an `## Approval` section that names the mockups, and turn every approved `propuesta` into `aprobada`. A later change to the design or the mockups needs re-approval before a UI Work Item relies on it. Verify: `grep -c 'propuesta' docs/DESIGN.md` prints 0; the Approval section is filled; the external-request grep of TASK-035 prints nothing; the gate passes.

## WI-014 — App foundation: architecture skeleton, navigation shell, and theme tokens

- [x] **Done** (checked only when every task below is checked)

### TASK-043 — Propose the foundation ADR and add the libraries

- [x] **Done**
- **Work Item:** WI-014
- **Depends on:** TASK-031, TASK-042
- **Acceptance criteria:** AC-FR027-01
- **Action:** Add an ADR with `Status: Proposed` covering:
  - Compose Material 3, Navigation Compose, lifecycle-viewmodel-compose and lifecycle-runtime-compose, kotlinx-coroutines and coroutines-test, and Compose ui-test-junit4 and ui-test-manifest, each pinned to versions compatible with Compose BOM 2026.12.00, with license and rationale
  - manual dependency injection through an `AppContainer`
  - the settings storage (Q9; default, pending user approval in this task: a Room table, with no new dependency)
  - the unit-test database runner (Q10; default, pending user approval in this task: Robolectric, a new dependency)
  - that instrumented and Compose UI tests run locally only and CI is unchanged (Q20; default, pending user approval in this task)

  Stop until the ADR is Accepted. Then add the libraries to `gradle/libs.versions.toml` and write the locks. Verify: `./gradlew dependencies` is stable on a second `--write-locks` run; the gate passes.

### TASK-044 — Create the package skeleton and the boundary test

- [x] **Done**
- **Work Item:** WI-014
- **Depends on:** TASK-043
- **Acceptance criteria:** AC-FR027-01
- **Action:** Under `io.github.gamug.evangeliza`, create the `ui`, `domain`, and `data` packages. Add an `Application` class with an `AppContainer`, a dispatcher provider, a domain error type with error codes, and a logger wrapper that redacts values marked secret. Add a unit test that fails when a `domain` source file imports `android.`, `androidx.`, `data`, or `ui`. Verify: the boundary test fails on a deliberate bad import (revert it afterwards); `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-045 — Implement the theme tokens

- [x] **Done**
- **Work Item:** WI-014
- **Depends on:** TASK-044
- **Acceptance criteria:** AC-FR004-01
- **Action:** Implement the `docs/DESIGN.md` tokens in `ui/theme`: light, dark, and sepia schemes, the typography, and the reader font scale. Add a debug-only theme sample screen (no new dependency) with a theme switcher and selectors for the font step and the line height, so each theme can be seen on a phone at the smallest and largest step. Bundle the approved fonts under `res/font` with their SIL OFL texts (licenses verified 2026-12-16). Verify: unit tests of the tokens, the contrast ratios and the font scale pass; the device checklist (each theme at 14 sp and 30 sp, line heights 1.3, 1.5 and 1.7) is ticked on the phone, from the debug APK until TASK-119 is done; the gate passes. The Compose previews of the first plan were replaced by the device checklist on the user's decision of 2026-12-16.

### TASK-046 — Build the navigation shell

- [x] **Done**
- **Work Item:** WI-014
- **Depends on:** TASK-045
- **Acceptance criteria:** AC-FR027-01
- **Action:** Build the tab navigation and placeholder screens as designed, with every string in `app/src/main/res/values/strings.xml` in Spanish. Add a Compose UI test that switches tabs. Verify: `./gradlew connectedDebugAndroidTest` passes on an emulator; manual check on an API 26 emulator and on a phone; the gate passes.

## WI-015 — Bible text storage and first-launch import

- [x] **Done** (checked only when every task below is checked)

### TASK-047 — Propose Room schema v1 and the Bible text delivery

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-046
- **Acceptance criteria:** AC-FR002-01, AC-FR011-01
- **Action:** Present for approval (schema and dependency):
  - every Release 1 table: versions (code, name, coverage, license note, normalization version), books per version (number, name, testament), verses (version code, verse ID `b-c-v` per adr-009, book, chapter, verse, text, normalized text, in book, chapter, and verse order), settings, reading position and history, bookmarks, highlights, notes, conversations, and messages
  - the indexes
  - schema export to `app/schemas/`
  - the Bible text delivery (Q8; default, pending user approval in this task: copy the CSV files from the local `bible/` folder into the assets at build time and import them on first launch)
  - the normalization of ñ in normalizer v1 (Q18; default, pending user approval in this task: ñ stays distinct from n)
  - the Room, KSP, and Room Gradle plugin versions

  Record it as an ADR and stop until it is accepted. Verify: the gate passes.

### TASK-048 — Add Room and the Bible entities

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-047
- **Acceptance criteria:** AC-FR002-01
- **Action:** Add the approved libraries and locks. Add the entities and DAOs for versions, books, and verses, and the database class with `exportSchema`. Add DAO tests on an in-memory database with the approved runner. Verify: the schema JSON is generated and committed; `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass. Under adr-016 the schema v1 holds every Release 1 table, so this task defines all the entities (DAOs only for the Bible tables) and the locked Robolectric SDK jar. The `SettingsRepository` that adr-015 assigned to WI-014 was not added there; only the `setting` table is created here, and the interface and its Room implementation belong to WI-017.

### TASK-049 — Write the CSV parser in core

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-048
- **Acceptance criteria:** AC-FR002-01
- **Action:** In `core` (so `index-builder` reuses it), parse the title line, the license line, and the header row `Verse ID, Book Name, Book Number, Chapter, Verse, Text`, with quoted fields, UTF-8, and malformed-row errors that carry the line number. The design first confirms the layout against the local files. Fixtures are small hand-made excerpts, including a New Testament-only file. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass. Add a local-only check that parses the real files in `bible/` and validates verse order and uniqueness, printing counts only.

### TASK-050 — Write text normalizer v1 in core

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-049
- **Acceptance criteria:** AC-FR038-02
- **Action:** Lowercase, remove accents (keeping ñ distinct from n, as approved in TASK-047, Q18), handle punctuation, collapse whitespace, and expose a `NORMALIZATION_VERSION` constant. The old-spelling map comes in WI-022. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-051 — Write the first-launch importer

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-050
- **Acceptance criteria:** AC-FR002-01, AC-FR009-01
- **Action:** Import each bundled version in one transaction, off the UI thread, with progress as a `Flow`. Skip versions already imported with the current normalization version. A failure rolls back that version and reports an error code with structured logging. When `bible/` is absent at build time, the build passes and the app reports the version as unavailable. Tests use fixture assets and failure injection. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass. Under adr-016 this task also adds the Gradle task that copies the three files from `bible/` into generated assets with a manifest of sizes and SHA-256 values; the release build fails when a file is missing. A commit that fails on a deferred foreign key can leave the transaction open on that connection (found in TASK-048), so the importer rolls back explicitly and a test proves it.

### TASK-052 — Build the first-run import screen

- [x] **Done**
- **Work Item:** WI-015
- **Depends on:** TASK-051
- **Acceptance criteria:** AC-FR002-01
- **Action:** Build the import progress, error, and done states as designed, with a UI test that uses a fake importer. Import the real data on an API 26 emulator and record the time. Verify: `./gradlew connectedDebugAndroidTest`; manual check on an API 26 emulator; the gate passes.

## WI-016 — Reader: book, chapter, and verse navigation

- [x] **Done** (checked only when every task below is checked)

### TASK-053 — Write the reading domain

- [x] **Done**
- **Work Item:** WI-016
- **Depends on:** TASK-052
- **Acceptance criteria:** AC-FR003-01, AC-FR003-02
- **Action:** Add a `domain` reading repository interface and use cases: books of a version, chapter count, chapter verses, and passage availability with the available books and chapters. Add the `data` implementation. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-054 — Build the chapter screen

- [x] **Done**
- **Work Item:** WI-016
- **Depends on:** TASK-053
- **Acceptance criteria:** AC-FR003-01, AC-FR002-01
- **Action:** Show the chapter with verse numbers and previous and next chapter, as designed, with a UI test on a fake repository. Draw the decorative initial as the mockup does (`docs/design/reader.html`, `.dropcap`): its top aligns with the first line, and the text wraps beside it and then under it. The first version placed the letter in its own column and it sat too low (reported by the user on 2026-12-16). In debug builds only, log the time from selection to first frame, and record it on the reference device: at most 1 second. Check reading in airplane mode. Decided by the user on 2026-12-16: previous and next move only between the chapters of one book (disabled on the first and the last chapter), there was no swipe (reversed by the user on 2026-12-17: WI-037 adds the chapter swipe within one book), and the book is changed from the reader title through the picker; the drop cap goes on chapter 1 of every book; after the first import the reader opens at Génesis 1 and takes focus. Verify: `./gradlew connectedDebugAndroidTest`; the device measurement is recorded; the gate passes.

### TASK-055 — Build the picker and the not-available message

- [x] **Done**
- **Work Item:** WI-016
- **Depends on:** TASK-054
- **Acceptance criteria:** AC-FR003-02
- **Action:** Build the book, chapter, and optional verse picker and scroll to the chosen verse. For an unavailable passage, show the designed message with the available books or chapters and leave the position unchanged. Verify: `./gradlew connectedDebugAndroidTest`; manual check on an emulator; the gate passes.

### TASK-121 — Show the four-tabs card once

- [x] **Done**
- **Work Item:** WI-016
- **Depends on:** TASK-055
- **Acceptance criteria:** AC-FR027-01
- **Action:** Added by the user on 2026-12-16. Show the S-03 card under the reader after the first import, until the Reader closes it with its button; never again after that. Add the minimal settings repository over the existing `setting` table (no schema change), which TASK-056 extends. Installs that imported before this task never see the card. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification connectedDebugAndroidTest`; the gate passes.

## WI-037 — Reader: chapter swipe and free text selection

- [x] **Done** (checked only when every task below is checked)

### TASK-122 — Record WI-037 in the SDD documents

- [x] **Done**
- **Work Item:** WI-037
- **Depends on:** TASK-055
- **Acceptance criteria:** AC-FR047-01, AC-FR048-01
- **Action:** Added by the user on 2026-12-17. Document only, no code. Add `FR-047` and `FR-048` with their acceptance criteria to `.sdd/SPEC.md`, add WI-037 to `.sdd/PLAN.md`, add this section to `.sdd/TASKS.md`, and update `docs/DESIGN.md` to reverse the 2026-12-16 "no swipe" decision and describe the free selection. `docs/PRODUCT.md` stays unchanged. Verify: `validate_config.py check`, `validate_config.py render --verify`, `python -m unittest discover -s tests`; the gate passes.

### TASK-123 — Swipe between chapters

- [x] **Done**
- **Work Item:** WI-037
- **Depends on:** TASK-122
- **Acceptance criteria:** AC-FR047-01, AC-FR047-02, AC-FR047-03
- **Action:** Add a horizontal swipe on the reading area that opens the next chapter on a swipe to the left and the previous chapter on a swipe to the right, within one book. The text follows the finger and settles back in 250 ms where the neighbour does not exist. A swipe does nothing while a selection exists. Anterior and Siguiente stay. Add JVM tests for the direction and the damping, and UI tests for each swipe and for the book ends. Verify: `./gradlew testDebugUnitTest connectedDebugAndroidTest`; the gate passes.

### TASK-124 — Write the copy format and the selection-to-text logic

- [x] **Done**
- **Work Item:** WI-037
- **Depends on:** TASK-122
- **Acceptance criteria:** AC-FR048-02
- **Action:** Add the pure `domain` functions that build the passage reference and the short version name and format the copy text in the `docs/DESIGN.md` format (selected text, a line feed, then the reference and the short version name, with no trailing line feed). Add the short name to each bundled version. Add the verse spans to the chapter paragraph and the function that turns a selected range into text without verse numbers and with the decorative initial put back. Tests use made-up words, never real verse text. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; the gate passes.

### TASK-125 — Build the free text selection

- [x] **Done**
- **Work Item:** WI-037
- **Depends on:** TASK-123, TASK-124
- **Acceptance criteria:** AC-FR048-01, AC-FR047-03
- **Action:** A long-press on the chapter text selects a word, or the whole verse when it is on a verse number, and dragging extends the selection. Draw the highlight, the two handles, and the toolbar with Copiar, Compartir, and Buscar as designed. Buscar is hidden until WI-024. A tap, the back gesture, or a chapter change clears the selection. A free selection and a verse selection never coexist. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-126 — Wire Copiar and Compartir

- [x] **Done**
- **Work Item:** WI-037
- **Depends on:** TASK-125
- **Acceptance criteria:** AC-FR048-02, AC-FR048-03
- **Action:** Copiar puts the formatted text on the clipboard, clears the selection, and shows the "Versículo copiado" or "Versículos copiados" snackbar only below Android 13. Compartir opens the share sheet with the same text and shows a snackbar when no app can handle it. No manifest change and no network access. Verify: `./gradlew connectedDebugAndroidTest` on API 26 and on API 33 or later when available; the gate passes.

## WI-038 — Charlar: one screen with effort modes (record in the SDD documents)

- [x] **Done** (checked only when every task below is checked)

### TASK-128 — Record WI-038 in the SDD documents

- [x] **Done**
- **Work Item:** WI-038
- **Depends on:** TASK-122
- **Acceptance criteria:** AC-FR049-01, AC-FR050-01, AC-FR051-01
- **Action:** Added by the user on 2026-12-18. Document only, no code. Add `FR-049`, `FR-050` (Release 4), and `FR-051` with their acceptance criteria to `.sdd/SPEC.md`, amend `FR-048` and `AC-FR048-04` so that Buscar in the selection toolbar opens Charlar in Buscar mode, add WI-038 to WI-040 to `.sdd/PLAN.md` (the Release 1 row gains `FR-049` and `FR-051`, the Release 4 row gains `FR-050` and WI-040), add these sections to `.sdd/TASKS.md` with the re-scoped WI-024, WI-029, WI-031, and WI-032 tasks, add the CHANGELOG entry, and amend `docs/PRODUCT.md` with the user's approval (requirements, the US-005 scenarios, the Charlar and tab descriptions, and the roadmap). `docs/DESIGN.md` and `docs/design/` are not changed here: WI-039 does that. Verify: `validate_config.py check`, `validate_config.py render --verify`, `python -m unittest discover -s tests`; the gate passes.

## WI-039 — Charlar single-screen design (DESIGN.md and HTML mockups)

- [x] **Done** (checked only when every task below is checked)

### TASK-129 — Update DESIGN.md for the single Charlar screen

- [x] **Done**
- **Work Item:** WI-039
- **Depends on:** TASK-128, TASK-042
- **Acceptance criteria:** AC-FR027-03, AC-FR049-01, AC-FR051-01
- **Action:** Design only, no code. In `docs/DESIGN.md`, merge S-11 into S-13 (mark S-11 "retirada, fusionada en S-13"), move the S-12 download card into S-13 for the AI modes that use vectors (Buscar uses none), and add the effort list below the chat box (Buscar, Buscar en detalle, Pensamiento profundo disabled with "llega en una versión posterior"), the Buscar result cards (reference, text with the matched words marked, Abrir capítulo, the "coincidencia exacta" mark, no relevance bar), and the message-selection state with Copiar, Compartir, and Crear prédica, whose result appears as a chat message with Copiar and Compartir (no S-25 screen). The screen is named Charlar (decided 2026-12-18, WI-039). S-14 shows only before the first message in an AI mode. The bottom bar has three tabs (Leer, Charlar, Ajustes), and the S-03 card copy changes to match. Update the navigation tree (`docs/DESIGN.md:160-197`), Group B (`:24`), the screen rows (`:120-126`), Group E (`:46-51`), Group F (`:53-59`), the FR-to-screen table (`:241-255`), and the completeness count (`:257`), checking the line numbers first. State the loading, empty, error, and offline copy in Spanish for each mode. Verify: `validate_config.py check`; the gate passes.

### TASK-130 — Update the HTML mockups for the single Charlar screen

- [x] **Done**
- **Work Item:** WI-039
- **Depends on:** TASK-129
- **Acceptance criteria:** AC-FR027-03, AC-FR049-01, AC-FR051-01
- **Action:** Design only, no code. Under `docs/design/`, update `charlar.html` (effort selector, Buscar result cards, the vector download card, disabled Pensamiento profundo, message selection), `reader.html` (the S-03 card and the three-tab bar), and `vector-download.html` as needed, delete `buscar.html` (the S-11 row is retired), rename `argumentar.html` to `charlar.html`, and update `citation-preview.html`, `answer-sheet.html`, `saved-chats.html`, and `index.html` where they refer to the Buscar tab. Keep the existing mockup conventions of `docs/design/` (self-contained and offline, the approved visual direction, one file per view). Verify: `validate_config.py check`; every inventory view of `docs/DESIGN.md` has a file; the gate passes.

### TASK-131 — Approve the single-screen design

- [x] **Done**
- **Work Item:** WI-039
- **Depends on:** TASK-130
- **Acceptance criteria:** AC-FR027-03
- **Action:** This is a user-approval gate. Present `docs/DESIGN.md` and the updated mockups (open `docs/design/index.html`) and revise them until approved. Record `Approved by`, `Approved on`, and `Approved commit` for the single-screen design in `docs/DESIGN.md`. No UI or backend task of WI-024, WI-025 (the card parts), or WI-029 to WI-032 starts before this task is done. Verify: the approval is recorded; `validate_config.py check`; the gate passes.

## WI-017 — Reading preferences, position, and history

- [x] **Done** (checked only when every task below is checked)

### TASK-056 — Write the reader settings repository

- [x] **Done**
- **Work Item:** WI-017
- **Depends on:** TASK-121
- **Acceptance criteria:** AC-FR004-01, AC-FR004-02
- **Action:** Using the approved settings storage, expose theme and font size as a `Flow`, apply changes immediately, and persist them. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-057 — Build the theme and font-size controls

- [x] **Done**
- **Work Item:** WI-017
- **Depends on:** TASK-056
- **Acceptance criteria:** AC-FR004-01, AC-FR004-02
- **Action:** Build the designed Settings section, with a UI test. Manually check that the choice survives a restart (US-002 SCENARIO 1). Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-058 — Record the reading position and history

- [x] **Done**
- **Work Item:** WI-017
- **Depends on:** TASK-057
- **Acceptance criteria:** AC-FR005-01, AC-FR005-02
- **Action:** Record the passage when the Reader leaves it (chapter change, tab change, or the app going to the background), restore it at launch, and keep a bounded, de-duplicated history of the size set in `docs/DESIGN.md`. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-059 — Build the reading history UI

- [x] **Done**
- **Work Item:** WI-017
- **Depends on:** TASK-058
- **Acceptance criteria:** AC-FR005-02, AC-FR005-01
- **Action:** Build the designed history entry point and list, where opening an entry shows its passage. Manually check US-002 SCENARIO 2: close the app on Salmos 23 and reopen it. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

## WI-018 — Bible versions, license notes, and load failures

- [x] **Done** (checked only when every task below is checked)

### TASK-060 — Persist and propagate the active version

- [x] **Done**
- **Work Item:** WI-018
- **Depends on:** TASK-059
- **Acceptance criteria:** AC-FR006-01, AC-FR006-02
- **Action:** Add an active version setting exposed as a `Flow` and used by the reader. Keep the current passage when it exists in the new version, persist the setting, and keep the switch under 2 seconds (UC-002). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-061 — Approve the license note text

- [x] **Done**
- **Work Item:** WI-018
- **Depends on:** TASK-060
- **Acceptance criteria:** AC-FR008-01
- **Action:** This is a user-approval gate. Present the options for the in-app license note of each version: (a) the license header of each CSV, verbatim, which for Reina Valera Gómez 2004 includes the rights holder's contact details (default, pending user approval in this task, Q13), or (b) a Spanish summary the user approves, plus the verbatim text on a detail screen. Record the decision in the WI-018 section of `.sdd/PLAN.md`. No license note is displayed before this task is done. Verify: the decision is recorded; the gate passes.

### TASK-062 — Build the version list with license notes

- [x] **Done**
- **Work Item:** WI-018
- **Depends on:** TASK-060, TASK-061
- **Acceptance criteria:** AC-FR008-01
- **Action:** Build the designed version list, which shows each version's license note from the source approved in TASK-061 (Q13), with a UI test. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-063 — Add the Reina Valera 1858 alert and book filtering

- [x] **Done**
- **Work Item:** WI-018
- **Depends on:** TASK-062
- **Acceptance criteria:** AC-FR007-01, AC-FR007-02
- **Action:** Selecting 1858 shows the designed alert and asks for confirmation. Every book picker then lists only the available books, and an Old Testament passage opens the first available book. Add domain and UI tests. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-064 — Keep the previous version on a load failure

- [x] **Done**
- **Work Item:** WI-018
- **Depends on:** TASK-063
- **Acceptance criteria:** AC-FR009-01
- **Action:** Before switching, validate the selected version's data against its import record. On failure, keep the previous version, display "No se pudo cargar esta versión", and log an error code. Add a fault-injection test. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `./gradlew connectedDebugAndroidTest`; the gate passes.

## WI-019 — Bookmarks, highlights, and notes storage

- [x] **Done** (checked only when every task below is checked)

### TASK-065 — Store annotations by verse ID

- [x] **Done**
- **Work Item:** WI-019
- **Depends on:** TASK-052
- **Acceptance criteria:** AC-FR011-01, AC-FR011-03, AC-FR026-01
- **Action:** Schema v2 and Migration 1 to 2 with a migration test (adr-017). Add the bookmark, highlight and note entities and DAOs keyed by verse ID, a `domain` interface, and a `data` repository. Queries do not depend on the version. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-066 — Make writes atomic and map failures

- [x] **Done**
- **Work Item:** WI-019
- **Depends on:** TASK-065
- **Acceptance criteria:** AC-FR012-01, AC-FR011-04
- **Action:** Run each save in one transaction, and map `SQLiteException`, including `SQLiteFullException`, to a domain `SaveFailed` error with structured logging. Add a test that injects a failure and checks that no partial row exists. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-067 — Add removal and list queries

- [x] **Done**
- **Work Item:** WI-019
- **Depends on:** TASK-066
- **Acceptance criteria:** AC-FR011-02, AC-FR011-04
- **Action:** Add removal of a bookmark, highlight, or note (a note takes its own highlight with it), and list queries for bookmarks and notes. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-020 — Verse menu and annotation UI

- [x] **Done** (checked only when every task below is checked)

### TASK-068 — Confirm the Release 1 scope decisions

- [x] **Done**
- **Work Item:** WI-020
- **Depends on:** TASK-055, TASK-067
- **Acceptance criteria:** AC-FR010-01
- **Action:** This is a user-approval gate. Confirm with the user: for Añadir a sermón in Release 1, where FR-010 requires it but sermons arrive in Release 2, (a) shown and disabled with an explanation (default, pending user approval in this task, Q11), (b) hidden until Release 2, which means changing FR-010 first, or (c) shown and tapping it explains; and for a bookmarks and notes list screen, (a) yes, a simple list (default, pending user approval in this task, Q12), or (b) no. The answers agree with `docs/DESIGN.md` or the design is re-approved. Record them in the WI-020 section of `.sdd/PLAN.md`. Verify: the decisions are recorded; the gate passes.

### TASK-069 — Build the verse menu and Copiar versículo

- [x] **Done**
- **Work Item:** WI-020
- **Depends on:** TASK-055, TASK-067, TASK-068, TASK-126
- **Acceptance criteria:** AC-FR010-01, AC-FR010-02
- **Action:** Tapping a verse opens the designed menu with Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, and Añadir a sermón, in that order, followed by Compartir as the eighth action (screen decision Q1). Measure that it opens within 200 ms. Copiar versículo and Compartir use `formatPassageCopy` and the clipboard and share helpers from TASK-124 and TASK-126, in the designed format. Until their Work Items land, Preguntar a la IA, Buscar pasajes relacionados, and Añadir a sermón behave as `docs/DESIGN.md` states and as approved in TASK-068 (Q11). Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-070 — Wire Guardar, Resaltar, and Añadir nota

- [x] **Done**
- **Work Item:** WI-020
- **Depends on:** TASK-069
- **Acceptance criteria:** AC-FR011-01, AC-FR011-02, AC-FR011-03, AC-FR011-04, AC-FR012-01
- **Action:** Connect the three actions to the repository. Show the indicators on the verse in every version, offer removal when the action is already applied, and display "No se pudo guardar" on failure. Add UI tests with a failing fake. Manually check US-003 SCENARIO 1 across versions. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-071 — Build the bookmarks and notes list

- [x] **Done**
- **Work Item:** WI-020
- **Depends on:** TASK-070
- **Acceptance criteria:** AC-FR011-01
- **Action:** Build the designed list, where opening an entry opens the reader at that verse. Build it only if Q12 was approved as yes in TASK-068; otherwise remove this task from the plan before it starts. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

## WI-021 — Search core: index file format, index builder, and Release 1 indexes

- [x] **Done** (checked only when every task below is checked)

### TASK-072 — Propose index file format v1

- [x] **Done**
- **Work Item:** WI-021
- **Depends on:** TASK-031
- **Acceptance criteria:** AC-FR045-02
- **Action:** Add an ADR with `Status: Proposed` for index format v1:
  - the header: magic, format version, model ID, dimension, preprocessing version (the e5 prefixes, and whether the text is normalized), and vector count
  - the verse-ID table
  - the int8 vectors and their scales
  - the byte order
  - the access mode chosen from TASK-028: memory-mapped (RSK-001, `docs/spikes/rsk-001-search-latency.md`)
  - its relation to adr-004: a clarification, or a supersession if the decision changes

  Stop until it is accepted (data format approval). Verify: the gate passes.

### TASK-073 — Write the index reader, writer, and header check in core

- [x] **Done**
- **Work Item:** WI-021
- **Depends on:** TASK-072
- **Acceptance criteria:** AC-FR045-02, AC-FR013-01, AC-FR013-07
- **Action:** Implement the approved format in `core`. A header mismatch raises a typed error. Tests use a tiny fixture index. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-074 — Create the index-builder module

- [x] **Done**
- **Work Item:** WI-021
- **Depends on:** TASK-073, TASK-049
- **Acceptance criteria:** AC-FR013-01, AC-FR013-07
- **Action:** Include `index-builder` in `settings.gradle.kts` with the approved ONNX Runtime JVM version and locks. Add a local task that reads a CSV from `bible/` with the `core` parser, embeds each verse with the "passage: " prefix through the shared tokenizer, and writes the index file and its SHA-256 to a git-ignored output folder. Wire its tests into the gate as in TASK-022. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-075 — Build the three indexes and test determinism

- [x] **Done**
- **Work Item:** WI-021
- **Depends on:** TASK-074
- **Acceptance criteria:** AC-FR013-01, AC-FR045-02, AC-FR013-07
- **Action:** Build the RVG 2004, 1909, and 1858 indexes locally and record their sizes and SHA-256 values in the CHANGELOG entry. Add a test that rebuilds a fixture excerpt and compares it with a stored expectation (`RSK-004`). Verify: the index-builder task's output is recorded; the gate passes.

## WI-022 — Exact-text search

- [x] **Done** (checked only when every task below is checked)

### TASK-076 — Build the old-spelling map with the user

- [x] **Done**
- **Work Item:** WI-022
- **Depends on:** TASK-052
- **Acceptance criteria:** AC-FR038-02
- **Action:** Write a local task that lists candidate old-spelling variants in the 1858 and 1909 text that accent removal does not already cover. The user reviews the list. Commit the reviewed map in `core`. Verify: the gate passes.

### TASK-077 — Write normalizer v2 and re-normalize at launch

- [x] **Done**
- **Work Item:** WI-022
- **Depends on:** TASK-076
- **Acceptance criteria:** AC-FR038-02
- **Action:** Apply the map, bump `NORMALIZATION_VERSION`, and re-normalize stored versions with an older version off the UI thread. Add tests from the spelling pairs, including "fue" and "fué" and "a" and "á". Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-078 — Add the exact-text query

- [x] **Done**
- **Work Item:** WI-022
- **Depends on:** TASK-077
- **Acceptance criteria:** AC-FR038-01
- **Action:** Match the normalized query against the normalized column for the active version. Measure a scan against FTS, and if FTS is chosen, get schema approval first. Add a fixture test that "Jesús lloró" finds its verse. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-023 — On-device semantic search and reference parsing

- [x] **Done** (checked only when every task below is checked)

### TASK-079 — Load the model and index with the unavailable state

- [x] **Done**
- **Work Item:** WI-023
- **Depends on:** TASK-075, TASK-078
- **Acceptance criteria:** AC-FR017-01, AC-FR045-02
- **Action:** Ship the RVG 2004 model and index through the delivery chosen in WI-011, from git-ignored build inputs. Load them off the UI thread and check the header. If either cannot be loaded, the search state shows "La búsqueda no está disponible" and reading stays available. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-080 — Write the search use case and the offline test

- [x] **Done**
- **Work Item:** WI-023
- **Depends on:** TASK-079
- **Acceptance criteria:** AC-FR013-01, AC-FR014-01, AC-FR014-02
- **Action:** Embed the query with the "query: " prefix, scan, and return the top N for the active version, where N is the configured maximum (default 15). Add a test proving the search path has no network dependency. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-081 — Write the Spanish Bible reference parser

- [x] **Done**
- **Work Item:** WI-023
- **Depends on:** TASK-080
- **Acceptance criteria:** AC-FR016-01
- **Action:** Parse book (names from the version's book table plus an abbreviation list the user approves), chapter, verse, and ranges. Return no match for text that is not a reference. Add tests that include "Juan 3:16". Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-082 — Add hybrid ranking

- [x] **Done**
- **Work Item:** WI-023
- **Depends on:** TASK-081
- **Acceptance criteria:** AC-FR013-01, AC-FR038-01
- **Action:** In `core`, fuse the semantic and exact results with reciprocal rank fusion (the starting constant is set in the design and tuned in WI-026). Keep the exact-match flag; the ranking serves the retrieval of the AI modes (Buscar shows exact matches only and no relevance indicator, WI-039). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-024 — Charlar screen: Buscar mode

- [x] **Done** (checked only when every task below is checked)

### TASK-132 — Write the effort-mode router and the Buscar mode

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-082, TASK-131
- **Acceptance criteria:** AC-FR049-01, AC-FR014-01
- **Action:** Add the domain effort-mode type (Buscar, Buscar en detalle, Pensamiento profundo) and the router. Buscar uses the reference parser and exact-text search only, with no network request, provider, key, or vectors, and returns result items with the reference, the text with the matched words, and the exact-match flag, in Bible order. The AI modes report "no disponible" until WI-029 and, for Pensamiento profundo, the Release 4 graph (WI-040). Tests assert that Buscar makes no network call. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-083 — Build the Charlar screen with the Buscar mode

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-132, TASK-071
- **Acceptance criteria:** AC-FR015-01, AC-FR038-01, AC-FR017-01, AC-FR013-01, AC-FR049-01
- **Action:** Build the designed Charlar screen in Buscar mode: the query box and the effort selector, and the results as cards in the chat with the reference, verse text with the matched words marked, open-chapter button, and the "coincidencia exacta" mark, with the loading and empty states, and the effort list below the chat box as designed; the vector download card of WI-025 belongs to the AI modes. Add UI tests on a fake search. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-084 — Open direct references and results

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-083
- **Acceptance criteria:** AC-FR016-01, AC-FR015-02
- **Action:** A valid reference opens the passage and the result is shown in the chat as well. A result card opens the reader at its verse, or the verse menu, as designed. On the reference device in airplane mode, check US-004 SCENARIO 1 and SCENARIO 2 and record the time. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-085 — Wire Buscar pasajes relacionados

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-084
- **Acceptance criteria:** AC-FR013-01
- **Action:** The verse-menu action opens Charlar in the mode decided in TASK-131 (open question: Buscar has no meaning search) with the verse text as the query. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-127 — Open Buscar from the selection toolbar

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-083, TASK-125
- **Acceptance criteria:** AC-FR048-04
- **Action:** Added with WI-037 (2026-12-17) and amended with WI-038 (2026-12-18). Show Buscar in the reader's selection toolbar and open Charlar in Buscar mode with the selected text in its input, with no network request. Until this task is done Buscar stays hidden. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-139 — Show three tabs and update the S-03 card

- [x] **Done**
- **Work Item:** WI-024
- **Depends on:** TASK-083, TASK-121, TASK-131
- **Acceptance criteria:** AC-FR027-01
- **Action:** Remove the Buscar tab from the bottom bar so that it shows Leer, Charlar, and Ajustes, as designed in WI-039, and change the S-03 card copy to the approved text. Readers who closed the card do not see it again. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

## WI-025 — Vector downloads for Reina Valera 1909 and 1858

- [x] **Done** (checked only when every task below is checked)

### TASK-086 — Host the vectors and commit the download manifest

- [x] **Done**
- **Work Item:** WI-025
- **Depends on:** TASK-075
- **Acceptance criteria:** AC-FR045-02
- **Action:** The user uploads the 1909 and 1858 index files to the public Hugging Face dataset repository by hand (default, pending user approval in this task: through the web UI or CLI with no token handling code, and the user names the dataset repository, Q22). HF_TOKEN is never written to the repository, a script, or a build. Commit the approved manifest format (URL, size, SHA-256, format version per version). Verify: an anonymous `curl -I` on each URL returns the recorded size; `gitleaks detect` and the gate pass.

### TASK-140 — Disable ONNX Runtime telemetry before any network permission

- [x] **Done**
- **Work Item:** WI-025
- **Depends on:** TASK-075
- **Acceptance criteria:** AC-FR014-02
- **Action:** Added on 2026-12-19. ONNX Runtime for Android ships a telemetry component (a `TelemetryInitializer` content provider and a `HttpClient`, logged as `ORTTelemetry` at startup). The ORT AAR also merges the INTERNET and ACCESS_NETWORK_STATE permissions into the app (found on 2026-12-19; the earlier statement that the app had no INTERNET permission was wrong), so the component could send from the moment the app was installed, and search must never send data (FR-014). TASK-140 removes the component and both permissions; TASK-087 then declares INTERNET itself. Verify in the merged manifest and the ORT sources what the component is and does, then disable it for good (default, pending user approval: remove the provider from the merged manifest with `tools:node="remove"`, and call the ORT telemetry-disable API when the environment is created, whichever the verification shows works). Add a test that fails if the merged debug and release manifests still declare the provider. Record in `docs/ENVIRONMENT.md` how to confirm it on a device (no `ORTTelemetry` line at startup). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`, the gate passes, and the startup log on the emulator shows no telemetry initialization.

### TASK-087 — Write the resumable downloader

- [x] **Done**
- **Work Item:** WI-025
- **Depends on:** TASK-086, TASK-140
- **Acceptance criteria:** AC-FR045-01, AC-FR045-02, AC-FR046-01
- **Action:** Declare INTERNET in the app manifest, delete its `tools:node="remove"` line there, and add it to `ALLOWED_PERMISSIONS` in `MergedManifestPrivacyTest` (TASK-140). With the approved OkHttp and MockWebServer versions, download over Range requests with explicit connect and read timeouts and bounded retries with exponential backoff. Check the SHA-256 and the header, move the file atomically, and run off the UI thread. Test interruption, resume, a checksum mismatch, and a header mismatch. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-088 — Build the download offer, progress, and failure states

- [x] **Done**
- **Work Item:** WI-025
- **Depends on:** TASK-087, TASK-085
- **Acceptance criteria:** AC-FR045-01, AC-FR046-01
- **Action:** Selecting a version without vectors offers the download as the S-12 card pinned in S-13, between the chat and the compose field (U-6), in the AI modes that use vectors (the S-11 screen was retired on 2026-12-18; no S-11 card exists). Semantic search for that version stays off until the file is verified. Progress, failure reasons, resume, and retry follow the design, and reading and exact search stay available. On a phone, check a real download and an interrupted one. Verify: `./gradlew connectedDebugAndroidTest`; the gate passes.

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

## WI-027 — AI provider presets and adapters

- [x] **Done** (checked only when every task below is checked)

### TASK-092 — Approve the serialization library and the provider presets

- [x] **Done**
- **Work Item:** WI-027
- **Depends on:** TASK-087
- **Acceptance criteria:** AC-FR023-01
- **Action:** This is a user-approval gate. Add an ADR with `Status: Proposed` for kotlinx.serialization and its Gradle plugin (version, license, rationale). With the user, choose the preset values from each provider's current documentation, with the URLs and the access date: the base URL, the model, and the adapter for DeepSeek, OpenAI, Google Gemini, and Anthropic Claude (default, pending user approval in this task: the user chooses the model of each provider, Q16). Stop until the ADR is Accepted and the values are approved, and record the values in the WI-027 section of `.sdd/PLAN.md`. Verify: the gate passes.

### TASK-093 — Write the provider interface and preset table

- [x] **Done**
- **Work Item:** WI-027
- **Depends on:** TASK-087, TASK-092
- **Acceptance criteria:** AC-FR023-01
- **Action:** Add kotlinx.serialization and its Gradle plugin and the preset values (URL, model, and adapter per provider) as approved in TASK-092. Add a `domain` provider interface and one preset table. DeepSeek stays the default provider (`.env.example`). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-094 — Write the OpenAI-compatible adapter

- [x] **Done**
- **Work Item:** WI-027
- **Depends on:** TASK-093
- **Acceptance criteria:** AC-FR023-01, AC-FR021-01
- **Action:** One adapter serves DeepSeek, OpenAI, and Gemini, with a 60-second call timeout. Errors map to offline, authentication, rate limit, timeout, and server. Contract tests replay recorded responses that contain no key. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-095 — Write the Anthropic adapter

- [x] **Done**
- **Work Item:** WI-027
- **Depends on:** TASK-094
- **Acceptance criteria:** AC-FR023-01, AC-FR021-01
- **Action:** Same contract and tests as TASK-094, for the Anthropic message format. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

## WI-028 — API keys: encrypted storage, default key, and redaction

- [ ] **Done** (checked only when every task below is checked)

### TASK-096 — Propose the key storage and default key ADR

- [ ] **Done**
- **Work Item:** WI-028
- **Depends on:** TASK-095
- **Acceptance criteria:** AC-FR024-02
- **Action:** Add an ADR with `Status: Proposed` (security boundary and secrets handling) covering the key encryption (Q14; default, pending user approval in this task: Android Keystore AES-GCM, a platform API with no dependency) and the default key injection (Q15; default, pending user approval in this task: release builds read `LLM_API_KEY` from the environment, and debug and CI builds use an empty default). Stop until it is accepted. Verify: the gate passes.

### TASK-097 — Write the encrypted key store and key resolution

- [ ] **Done**
- **Work Item:** WI-028
- **Depends on:** TASK-096
- **Acceptance criteria:** AC-FR024-01, AC-FR024-02
- **Action:** A user key overrides the default key, and a blank field uses the default. Encryption sits behind a `domain` interface: JVM tests use a fake, and an instrumented test checks the Keystore round trip. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `./gradlew connectedDebugAndroidTest`; the gate passes.

### TASK-098 — Redact keys everywhere

- [ ] **Done**
- **Work Item:** WI-028
- **Depends on:** TASK-097
- **Acceptance criteria:** AC-FR025-01, AC-FR025-02
- **Action:** No HTTP body or header logging of `Authorization` or the key headers. Errors and exceptions carry no key. Tests format every error type with a fake key and assert that the key is absent from the logs, messages, and chat output. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification`; `gitleaks detect`; the gate passes.

### TASK-099 — Build the Settings AI screen

- [ ] **Done**
- **Work Item:** WI-028
- **Depends on:** TASK-098
- **Acceptance criteria:** AC-FR023-01, AC-FR024-01
- **Action:** Build the designed provider list and masked key field, with confirmation and an entry point that an authentication error can open. Verify: `./gradlew connectedDebugAndroidTest`; manual check of US-006 SCENARIO 1 on an emulator; the gate passes.

## WI-029 — Charlar retrieval, Buscar en detalle, and Análisis bíblico instructions

- [ ] **Done** (checked only when every task below is checked)

### TASK-100 — Approve the retrieval parameters and the Análisis bíblico instructions

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-082, TASK-095, TASK-131
- **Acceptance criteria:** AC-FR018-01, AC-FR022-01
- **Action:** This is a user-approval gate. Propose the top-K and the number of surrounding verses from the token budget of the selected providers (default, pending user approval in this task, Q17), and present the Spanish text of the Análisis bíblico instructions, which the user writes or approves. Record the approved values and text in the WI-029 section of `.sdd/PLAN.md`. Verify: the approval is recorded; the gate passes.

### TASK-101 — Write the retrieval with context and tags

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-082, TASK-095, TASK-100
- **Acceptance criteria:** AC-FR018-01
- **Action:** Take the top K verses for the question plus their surrounding verses in the active version (K and the window approved in TASK-100, Q17), each tagged `[v:b-c-v]` (adr-008). Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-102 — Add the Análisis bíblico instructions and the request builder

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-101
- **Acceptance criteria:** AC-FR022-01, AC-FR026-01
- **Action:** The Spanish instruction text approved in TASK-100 is stored as a resource. The request contains only the instructions, the question, and the tagged verses. Tests assert the payload. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

### TASK-133 — Write the Buscar en detalle pipeline

- [ ] **Done**
- **Work Item:** WI-029
- **Depends on:** TASK-102, TASK-132
- **Acceptance criteria:** AC-FR049-02, AC-FR022-01
- **Action:** A coordinator asks the provider for at most 3 expanded queries per round, runs each on the local indexes, merges and dedupes the `[v:b-c-v]` verses with their context, capped by the token budget approved in TASK-100, and builds one synthesis request under the Análisis bíblico instructions. One round is one provider call that returns at most 3 expanded queries; the run has at most 3 rounds plus exactly one synthesis request, so at most 4 provider calls per question, and the whole run stays within the 60-second limit of FR-021. The single-pass answer of FR-018 is round 1. On a failure the question is kept for retry. Tests assert every payload sent to the provider. Verify: `./gradlew testDebugUnitTest jacocoCoverageVerification` and the gate pass.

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

## WI-041 — Switch the search model to multilingual-e5-base (adr-020)

- [ ] **Done** (checked only when every task below is checked)

### TASK-141 — Check the base tokenizer against the oracle

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-090
- **Acceptance criteria:** AC-FR013-04
- **Action:** Download the three base files that are missing from `models/multilingual-e5-base/` (`tokenizer_config.json`, `special_tokens_map.json`, `sentencepiece.bpe.model`) and check every file against the sizes and SHA-256 values of adr-020. Update `scripts/tokenizer_oracle.py` (default folder, required files, sizes, hashes), regenerate the oracle fixtures and `core/src/test/resources/tokenizer/manifest.json`, and make the Kotlin tokenizer accept the base `tokenizer.json` (`docs/ENVIRONMENT.md` says it rejects it today; find out why first). Verify: the oracle comparison reports 0 mismatches on the fixture set, `python -m unittest discover -s tests` and the gate pass.

### TASK-142 — Pin the base model identity in core and the index builder

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-141
- **Acceptance criteria:** AC-FR013-03, AC-FR013-04
- **Action:** Change the pinned constants to the base model: `MODEL_SHA256`, `DIMENSION` 768 (`IndexIdentity`, `PinnedEncoder`), the model file name and the default folder `models/multilingual-e5-base` in `index-builder`, and the tests with literal sizes (`IndexLayoutTest`: 31102 and 7957 verses at 768, `EmbeddingCacheTest`, the int8 tests). `MODEL_ID` follows the existing convention `repo@revision`: `Xenova/multilingual-e5-base@1ec9243030a27d1a115d5c340572074c125b58b2`, because adr-020 does not write the string out; record it in the CHANGELOG. Update every unit test and fake of `core`, `index-builder` and `app` that uses these constants (for example `FileSearchModelLoaderTest`), so the gate passes at this step. Check that the encoder input and output names match the base export. Verify: the unit tests, a local embedding of a few invented sentences with the real model, and the gate pass. Existing small-model indexes are rejected from this task on, so the bundled `rvg_2004.vec` is rebuilt in TASK-144.

### TASK-143 — Switch the app build, installer and loader to the base files

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-142
- **Acceptance criteria:** AC-FR013-03, AC-FR013-05
- **Action:** In `app/build.gradle.kts` copy the base model folder and files into `assets/search/model/`; update `InstallPlan`, `SearchAssetInstaller`, `FileSearchModelLoader`, the unit-test fakes, the `androidTest` constants and spike profiles, and the documentation comments that name the small model. Update `docs/ENVIRONMENT.md` (model download and hashes, asset copy, 16 KB check push, expected index sizes 24148480 and 6192896 bytes, benchmark and Play size sections). Debug builds and CI still pass without the model. Verify: the gate passes, and on the API 26 emulator the app installs the base files once and the instrumented ONNX test returns 768 values (never on the physical phone).

### TASK-144 — Rebuild the three indexes, refresh the manifest, and upload them

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-142, TASK-143
- **Acceptance criteria:** AC-FR013-02, AC-FR013-05
- **Action:** Local only. Rebuild `rvg_2004.vec`, `rv_1909.vec` and `rv_1858.vec` with the base model (about 6 minutes per large version on the PC), refresh the `.sha256` sidecars, re-baseline the determinism excerpt hash (`excerpt-real-model.sha256`), and check the expected sizes. This is a user-approval gate before any upload: replacing the hosted files in the dataset `gamug/evangeliza-vectors` is outward-facing and the hosted small-model indexes are then no longer accepted by this app version. After approval, the user uploads the two downloadable files (or instructs the assistant to, with `HF_TOKEN` read inside a script and never printed). Then update the sizes and SHA-256 values in `app/src/main/assets/vectors/manifest.properties` and verify a download on the emulator. Verify: on the API 26 emulator an on-device search returns results with the new bundled index, the manifest test and the gate pass, and `gitleaks detect` finds nothing.

### TASK-145 — Re-run the search quality evaluation with the base model

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-144
- **Acceptance criteria:** AC-FR013-02
- **Action:** Run `:index-builder:evaluateSearch` on the 40-query approved set for the three versions, including the hybrid ranking that adr-020 lists as not yet measured, and update `docs/evaluation/search-quality.md` with the result next to the small-model numbers. Do not change the threshold or the set here: the Q19 threshold stays open in TASK-091, and the user decides it. Verify: the report matches the figures in adr-020 or explains the difference, and the gate passes.

### TASK-146 — Measure the Play size and the 4 GB device latency with the base model

- [x] **Done**
- **Work Item:** WI-041
- **Depends on:** TASK-145
- **Acceptance criteria:** AC-FR013-05, AC-FR013-06
- **Action:** Build the Play size stand-in again with the base model and record the base module size against the Play limits (`docs/spikes/rsk-018-play-size.md`, `docs/ENVIRONMENT.md`). Prepare one phone checklist for the S24 FE (warm p95 within 2 seconds under the 4 GB limit, model load time, peak memory) and run it with the user, one pass at the end of the Work Item. If the base module or the 4 GB check fails, stop and propose a new ADR (asset pack, or a return to the small model). Verify: the numbers are recorded in the documents above and in the CHANGELOG, and the gate passes.

## WI-042 — Upgrade the SDD skill from template v1 to v2.0.1

- [ ] **Done** (checked only when every task below is checked)

### TASK-147 — Upgrade the skill, the constitution, the SDD files and CI to v2.0.1

- [ ] **Done**
- **Work Item:** WI-042
- **Depends on:** TASK-019
- **Acceptance criteria:** AC-FR001-03, AC-FR001-06
- **Action:** Follow "Upgrading a v1 fork to v2" in the README of the template at v2.0.1, with the answers recorded in adr-022. Verify: the exit criteria of WI-042.
