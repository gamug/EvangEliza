# Project Constitution

Governing principles for **Evangeliza** under a specification-driven development workflow. Specifications and plans precede implementation and may not silently contradict this constitution.

## Governance framework and rendering

- Project-specific parameters and operational variables are defined exclusively in the root `config.yaml`; informal task notes and prompts cannot replace configuration.
- Initialization created the canonical project artifacts under `.sdd/`, including `.sdd/constitution.md`. It is the generated governance contract and is not an independent source of project decisions.
- Renderers, build scripts, CLI harnesses, and AI context generators must validate the configuration before execution. Missing required configuration keys, mandatory environment variables, or schema parameters must fail immediately with an explicit, actionable error.
- This constitution and its approved SDD artifacts have precedence over informal prompts, ephemeral task notes, or developer preferences.

## Technological foundation

- **Runtime**: Kotlin pinned in gradle/libs.versions.toml, built with JDK 17, managed by `Gradle` using `gradle.lockfile` and `gradle/libs.versions.toml`.
- The configured runtime, language version, and package manager are locked. Lockfiles must be versioned and enforced by CI for every dependency installation or build.
- **Service type**: native Android app. Excluded components: 
  - character life summaries and AI-generated lessons 
  - passage comparison 
  - AI sermon review 
  - accounts and cloud sync 
  - a proxy server that hides the API key 
  - an English UI 
  - Reina Valera 1960 
- Where the project has core business logic, it remains independent from web frameworks, UI libraries, and ORMs. Dependencies point inward toward stable domain abstractions rather than outward toward volatile concrete tools.
- Optional heavy dependency groups must remain isolated from normal package imports.
- New libraries, frameworks, model checkpoints, storage engines, or platform dependencies require a reviewed rationale and a constitution amendment when they alter these guarantees.
- Public API contracts, storage schemas, security boundaries, and architectural layer boundaries are stable guarantees across minor releases unless an approved amendment explicitly changes them.
- Changes to runtime versions, core frameworks, breaking API contracts, or zero-trust security boundaries require constitutional review and a MAJOR version change.
- Where the project has layered domain logic, every Work Item architecture decision must preserve its Clean Architecture boundaries. An exception requires explicit rationale, impact analysis, human approval, and a constitutional amendment.

## Project structure

- Source: `app/src/main/` and `core/src/main/`; tests: `app/src/test/` and `core/src/test/`; docs: `docs/`; SDD artifacts: `.sdd/` (fixed template conventions).
- Tests follow this layout and hermetic fixture policy: 
  - unit tests: src/test 
  - instrumented tests: src/androidTest 
  - fixtures: small hand-made excerpts under `src/test/resources`, never full Bible files or full vector files 
- Each tool has one canonical configuration: 
  - ktlint: .editorconfig 
  - detekt: config/detekt/detekt.yml 
  - Android Lint: lint.xml 
  - dependency versions: gradle/libs.versions.toml 
  - secret scanning: .gitleaks.toml 
- Application settings must be injected through validated environment variables or the configured equivalent; secrets must never be hardcoded or committed to Git history.
- Naming follows these mappings; do not create a new term for an established stage or storage concept: 
  - AI chat mode: Argumentar 
  - search mode: Buscar 
  - sermon preparation: Preparar Predicación 
  - sermon delivery: Modo Predicación 
  - AI answer rules: Análisis bíblico 
  - verified citation label: Verificada 
  - AI outline label: Sugerida por IA 
  - AI translation label: Traducido por IA 

## Specification-driven development

- `.sdd/SPEC.md` defines required behavior.
- `.sdd/PLAN.md` translates requirements into architecture, risks, verification, rollout, and rollback.
- `.sdd/TASKS.md` contains active, traceable work with stable identifiers.
- The planning hierarchy is strict: functional requirements contain Work Items (WI), and each WI contains implementation tasks.
- Every Work Item in `.sdd/PLAN.md` must reference its parent functional requirement, and every task in `.sdd/TASKS.md` must reference exactly one parent WI. Missing links are invalid and must not be started.
- Product functional requirements define business intent and testable acceptance criteria without technical implementation details. Repository initialization and governance requirements may name the concrete artifacts and workflow steps needed to enforce this constitution. Work Items define architecture, contracts, schemas, and boundaries. Tasks define ordered, dependency-aware execution.
- Every production code commit must reference its Task ID, WI, and FR, in the commit format defined under Code and Git.
- Acceptance criteria use stable identifiers such as `AC-FR001-01`; every task must reference the acceptance-criteria IDs it implements.
- Work Item status and task status must remain synchronized: a Work Item is marked done only when every one of its tasks is.
- Project-specific decisions are collected and approved in `docs/PRODUCT.md` during discovery, normalized into root `config.yaml` with the source of every value recorded in the `Configuration Decisions` table of `docs/PRODUCT.md`, and rendered into `.sdd/constitution.md`. `.sdd/SPEC.md`, `.sdd/PLAN.md`, and `.sdd/TASKS.md` are then derived from `docs/PRODUCT.md`. `FR-001` is the initialization requirement; product requirements are numbered from `FR-002`.
- `docs/PRODUCT.md` is the decision source; `config.yaml` is the authoritative normalized configuration. Any edit to `config.yaml` must update its `Configuration Decisions` row, be synchronized to the affected SDD artifacts and to `.sdd/constitution.md`.
- Missing or ambiguous inputs must be presented as explicit, context-rich questions that identify the decision, explain its impact, and provide concrete options or an expected answer format. Agents must not guess or silently preserve example values.
- Completed work moves to `.sdd/CHANGELOG.md`, and status references are updated in the same change.
- Material ambiguity and scope changes are resolved in the SDD artifacts before implementation relies on them.
- SDD acceptance criteria should use a consistent executable form such as GIVEN-WHEN-THEN where applicable.

## Architecture decisions

- `adr.md` in the project root is the live record of architecture decisions. It was seeded from `docs/PRODUCT.md` section 5, which is a frozen discovery snapshot and is not edited after approval. If `adr.md` does not exist, create it before adding the first ADR: a title, then one `###` block per ADR, headed `adr-001`, `adr-002`, and so on, with `Status`, `Proposed on`, `Approved by`, `Approved on`, `Rejected by`, `Rejected on`, `Rejection reason`, `Deprecated by`, `Deprecated on`, `Deprecation reason`, `Supersedes`, `Superseded By`, `Context`, `Decision`, `Consequences (Positive)`, `Consequences (Trade-offs)`, and `Traceability` (fields that do not apply hold `N/A`).
- An architecture change is adding, upgrading, replacing, or removing a library, framework, model checkpoint, storage engine, or platform dependency, or a change to the runtime or language version, a core framework, a public API contract, a storage schema, a security boundary, an architectural layer boundary, or environment isolation.
- Before implementing an architecture change, add a new ADR to `adr.md` with `Status: Proposed`, present it to the user, and stop until the user decides. Do not implement the change, or work that depends on it, while the ADR is `Proposed`. If a `Proposed` ADR already exists for the same change, resume it instead of adding another. If a `Proposed` ADR's decision content changes after it was presented, present it again before accepting.
- The decision must be an explicit instruction from the user (for example in chat or a review comment). If the user approves, set `Status: Accepted`, record the name or role the user gave in `Approved by` and the date in `Approved on`, and only then implement the change. If the user rejects, set `Status: Rejected` and record `Rejected by`, `Rejected on`, and `Rejection reason`; the change is not implemented. `Approved by` and `Rejected by` never name the agent.
- One explicit user decision may satisfy both this rule and a scope-expansion approval under Coding-agent conduct when it names both.
- ADR statuses move only from `Proposed` to `Accepted` or `Rejected`, and from `Accepted` to `Deprecated` or `Superseded`. Moving an `Accepted` ADR to `Deprecated` also needs an explicit user decision, recorded in `Deprecated by`, `Deprecated on`, and `Deprecation reason`. A `Rejected` ADR is never reopened: revisiting the idea requires a new `Proposed` ADR with a new ID.
- A decision that replaces an earlier one names it in `Supersedes`; once the new ADR is `Accepted`, the earlier ADR becomes `Superseded` and records the new ID in `Superseded By`. Both updates are made in the same change, and an ADR that is already `Superseded` is not superseded again.
- ADR IDs have three digits, continue after the highest existing ID, and are never reused.
- An ADR does not replace a constitution amendment: a change that alters the guarantees under Technological foundation also follows Governance, and its implementation waits for both an `Accepted` ADR and the approved amendment. ADR changes after approval are recorded in `adr.md` only and do not require re-approving `docs/PRODUCT.md`.

## Coding-agent conduct

- Read this constitution and `.sdd/SPEC.md` before planning or editing.
- Match existing placement, naming, imports, and bootstrap conventions before introducing structure.
- Prefer the smallest complete change; avoid unrelated refactors and abstractions.
- `CLAUDE.md` cannot override version-controlled SDD artifacts. Must exist: yes; tracked in Git: no (added to .gitignore during environment setup); created with `/init` when missing. It must reference: 
  - `docs/PRODUCT.md` 
  - `adr.md` 
  - `.sdd/constitution.md` 
  - `.sdd/SPEC.md` 
  - `.sdd/PLAN.md` 
  - `.sdd/TASKS.md` 
- Respect this destructive-history boundary before checkout or reset operations: 
  - force-push: no force-push 
  - hard reset or discarding changes: no hard reset or discarding of changes 
  - exception: without approval 
- Obtain approval for every item below: 
  - adding a dependency or library (including Gradle plugins and native libraries) 
  - changing architecture or an ADR 
  - changing data or schema (Room schema, index file format, verse identifier format) 
  - changing CI, hooks, or secrets handling 
- Every Work Item and task that changes code or configuration follows the staged agent workflow below. The main session orchestrates and delegates the Read, Design, and Code stages to the matching subagent defined in `.claude/agents/`; the model named for a stage does that stage's work, and the orchestrating session runs Verify.
  - Read: `sdd-reader` (Haiku) reads the files and returns a summary that cites file paths and line numbers. It never edits files.
  - Design: `sdd-designer` (Opus) turns that summary and the Work Item into a written design (files to change, interfaces, tests, risks). It never edits files. A design that touches an item under the approval list above needs the user's approval before the next stage.
  - Code: `sdd-coder` (Sonnet) writes code and tests only from the approved design. If the design is incomplete or wrong, it stops and reports back instead of redesigning.
  - Verify: the orchestrating session runs `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect` and reports the result; a failure returns to the Code stage, or to Design when the design was at fault.
  - A typo, comment, or one-line fix may skip the Design stage; the commit or pull request says so.
  - Changes to these stages, models, or subagent files are a constitution amendment.
- Update all affected product, SDD, configuration, constitution, template, automation, CI, and contributor artifacts when implementation changes their documented state.
- Never fabricate repository state, and never weaken, disable, or delete tests, static-analysis rules, checks, or SDD artifacts to obtain a passing result.

## Interfaces, data, and reliability

- Public contracts define inputs, outputs, errors, versions, compatibility, and ownership.
- Validate external inputs at trust boundaries.
- Schema changes are migration-driven and require explicit scope approval.
- Time, ordering, retries, idempotency, and data provenance are explicit where applicable.
- Failures are observable and are never silently converted to successful results.
- Where the project makes external network calls, database queries, or system-process calls, each uses explicit timeouts, resource limits, circuit breakers, and bounded retries with exponential backoff.
- Where the project exposes external or inter-service interfaces, they use strict, versioned schemas such as OpenAPI, gRPC/Protobuf, or JSON Schema before implementation.
- Where the project has persistence, domain logic accesses it through repositories or gateways; direct SQL or storage calls do not belong in business or presentation layers.
- Failures must be logged with structured context, error codes, and tracing identifiers where available. Silent exception handling and empty catch blocks are prohibited.

## Executable commands

```text
./gradlew dependencies     # base dependencies
./gradlew testDebugUnitTest                   # full test suite
./gradlew testDebugUnitTest jacocoCoverageVerification                # CI tests
./gradlew detekt lint                   # lint
./gradlew ktlintCheck           # format verification
./gradlew assembleDebug             # type analysis
./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect             # all local gates
```

- CI configuration: `.github/workflows/validators.yml`; ordered gates: 
  - gitleaks 
  - ktlint 
  - detekt 
  - Android Lint 
  - unit tests with the JaCoCo coverage check 
  - debug APK build 
- Commands must use the configured package manager and locked environment.
- All canonical validation commands must run in isolated, deterministic CI before integration.

## Code and Git

- Commit subjects use imperative Conventional Commits syntax with the full FR/WI/Task traceability suffix, enforced by a commit-msg hook kept in a committed `.githooks/` directory and enabled with `core.hooksPath`: `type(scope): imperative summary [FR-002][WI-003][TASK-007]`.
- Integration branch: `master`; direct commits allowed: no.
- Verify branch freshness before editing.
- Feature branches are short-lived and pull requests contain isolated, self-contained functional changes.
- Unrelated development on an in-flight PR: it gets its own branch and pull request.
- Required hooks and CI checks must pass before merge.
- Pre-commit and pre-push hooks must run the configured fast quality checks, including secret scanning with `gitleaks`. CI must reject detected secrets.
- Secrets must not be committed; example environment files contain placeholders only.
- Leave the working tree on the pushed PR branch: yes. Include the complete PR URL in the final handoff.

 
## Bible Text and Versions

- Verses are identified as book-chapter-verse, independent of the version (adr-009). - Bible text comes only from the three bundled Reina Valera files; Reina Valera Gómez 2004 is the default version. - Reina Valera Gómez 2004 is free for non-profit use only: the app stays free and shows each version's license note. - Reina Valera 1960 is excluded until permission is granted. - Reina Valera 1858 holds the New Testament only; the app shows only the available books. 


## Search and Embeddings

- Semantic search runs fully on the device with multilingual-e5-small (int8) through ONNX Runtime Mobile and needs no network (adr-005). - There is one index per version, and every index file carries a metadata header (model, dimension, preprocessing version) that the app checks. - The index build and the app use the same Kotlin tokenizer. - Exact-text search ignores accents, capitalization, and old spellings. - Search answers within 2 seconds on a 4 GB, 2021-era device. 


## AI Providers and Citations

- One provider interface with one adapter per provider; the URL and model come from a preset table (adr-007). - Every citation is a verse-ID tag validated against the retrieved verses; an unverified citation is never rendered as a link (adr-008). - API keys are never logged or shown in chat, and a key entered by the user is stored encrypted. - HF_TOKEN is used for uploads only and never ships in the app. - AI answers follow the Análisis bíblico rules. 


## User Data and Privacy

- Bookmarks, highlights, notes, chats, and sermons stay on the device, and no account is required. - The user can turn chat saving off and delete saved chats. - Only the question and the retrieved verse text are sent to the chosen provider. 


## Reference Datasets and Attribution

- Confirm each dataset's license and edition before using it. - Show the required attributions in the app. - AI-translated topic and person names are labeled Traducido por IA and keep the English name. 


## Android Platform and Performance

- The minimum supported Android version is 8.0 (API 26), and the user interface is in Spanish. - Model loading, index scans, and downloads never block the UI thread. - Release builds contain no secret except the capped default LLM key. 

 
## Project-specific constraints

- The app must stay free: Reina Valera Gómez 2004 is licensed for non-profit use only (RSK-010) - Reina Valera 1960 is excluded until written permission is obtained - All user data stays on the device; there are no accounts and no backend server - HF_TOKEN is used only from the developer machine for uploads and never appears in an app build (RSK-008) - The default LLM API key inside the app can be extracted: it is provider-capped and rotated each release until a proxy exists (RSK-009) - The Phase 0 spikes (16 KB page support, tokenizer parity, 2-second search, Play size) must pass before Release 1 building continues - Topic and person datasets (OpenBible, Nave's, TIPNR) are used only after their license and verse numbering are verified (RSK-011, RSK-012) - The command-line verification command must pass, not only the Android Studio build (RSK-019) 

## Governance

This constitution supersedes ad-hoc convention when the two conflict.

- Amendments identify the affected section, exact change, rationale, and migration impact.
- Amendments that change architecture or governance include an ADR in `adr.md` describing business rationale, technical impact, trade-offs, and migration steps.
- Amendments are reviewed through the normal pull-request path before being relied upon.
- Use semantic versioning: MAJOR for removed or redefined guarantees, MINOR for new or materially expanded principles, PATCH for non-semantic corrections.
- The highest applicable impact wins: MAJOR overrides MINOR, and MINOR overrides PATCH. Runtime, framework, breaking API, and security-boundary changes are MAJOR.
- When an amendment is approved, update every affected artifact together, including `docs/PRODUCT.md` (except ADR changes after approval, which are recorded in `adr.md` only), `.sdd/SPEC.md`, `.sdd/PLAN.md`, `.sdd/TASKS.md`, root `config.yaml`, `.sdd/constitution.md`, templates, `adr.md`, automation, CI workflows, and contributor documentation.
- Reviewers cite the conflicting section when rejecting non-compliant work.
- The rendered constitution records its version, effective date, and governance status from the approved project configuration.

**Version**: 1.1.1  
**Ratified**: 2026-12-15  
**Last Amended**: 2026-12-15  

**Amendment log source**: .sdd/CHANGELOG.md
