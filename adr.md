# Architecture Decision Records (ADRs)

Live ADR log. Rules: the constitution's Architecture decisions section. Discovery snapshot: `docs/PRODUCT.md` § 5.

### `adr-001`: Build a native Android app with Kotlin and Jetpack Compose

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: The product is a Bible reader with custom typography, verse-level interaction, and interactive citation components, delivered as a free Android app on Google Play. The team knows Kotlin and Compose.
- **Decision Drivers**:
  - **Business goal**: Deliver a polished reading experience on Android only.
  - **Technical constraint**: Min SDK 26 (Android 8.0); on-device ONNX inference and local storage.
  - **Quality attribute**: Smooth rendering of long text and fast verse interaction.
- **Considered Options**:
  1. Kotlin with Jetpack Compose
  2. Android Views (XML) with Kotlin
  3. React Native with Expo
- **Decision**: Use Kotlin with Jetpack Compose. It scored highest in the stack matrix (118 against 102 and 85) and matches the team's skills.
- **Consequences (Positive)**: Direct access to Android APIs and ONNX Runtime; strong typography and custom components; team already productive.
- **Consequences (Trade-offs)**: Android only; no iOS version.
- **Mitigation**: iOS is out of scope; shared business logic can be separated later if needed.
- **Rejected Options**: Android Views: mature but slower to build custom UI (score 102). React Native: cross-platform but weaker native inference and typography fit (score 85).
- **Traceability**: `UC-001`, `UC-003`, `FR-004`, `FR-010`, `FR-027`
- **External Docs**: Section 4 MCDM matrix, UI Framework

### `adr-002`: Local-first architecture without an application server

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: The app must work in church services without connectivity, user data must stay private, and the product is free with no budget for servers. Only AI answers and AI outlines need the internet. A hosted backend would add cost, an account system, and a point of failure.
- **Decision Drivers**:
  - **Business goal**: Free app with no operating cost; privacy of notes and sermons.
  - **Technical constraint**: No account or backend; calls to LLM providers go directly from the device.
  - **Quality attribute**: Offline reading, search, notes, and sermon editing.
- **Considered Options**:
  1. Local-first app, direct provider calls, no accounts
  2. FastAPI and PostgreSQL backend with accounts and sync
  3. Local-first now, backend later for a key proxy
- **Decision**: Run everything on the device. All user data (bookmarks, highlights, notes, chats, sermons, settings) is stored locally with no accounts. AI features call the selected provider directly. A key-hiding proxy remains a later phase.
- **Consequences (Positive)**: No server cost or maintenance; works offline; user data stays on the device.
- **Consequences (Trade-offs)**: No cross-device sync or backup; the default API key sits in the app and can be extracted; AI cannot be centrally rate-limited.
- **Mitigation**: Provider-side spending cap and key rotation; user key override; planned proxy; export or backup can be added later.
- **Rejected Options**: Backend with accounts: central control and sync, but cost, maintenance, and a conflict with the offline requirement. Proxy now: hides the key but adds the server the project avoids.
- **Traceability**: `FR-002`, `FR-024`, `FR-026`, `UC-005`, `UC-006`
- **External Docs**: Section 1 boundaries; risks `RSK-008`, `RSK-009`

### `adr-003`: Store Bible text and user data in Room over SQLite

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: The app holds three Bible versions (about 31,000 verses each, one New Testament only) and user data, and needs exact-text search that ignores accents and old spellings, book and testament filters, and verse links for topics, people, and cross-references.
- **Decision Drivers**:
  - **Business goal**: Fast reading, search, and filtering with no extra dependency.
  - **Technical constraint**: Android-native storage; text normalization for exact search.
  - **Quality attribute**: Chapter render under 1 second; exact-text search without network.
- **Considered Options**:
  1. Room over SQLite with a normalized text column and verse-ordered rows
  2. SQLDelight
  3. ObjectBox
- **Decision**: Use Room over SQLite. Each verse row also stores a normalized form (no accents, lowercase, modern spelling mapping) used for exact-text matching, and rows are ordered so a book or testament is a contiguous range for scope filters.
- **Consequences (Positive)**: No dependency beyond Jetpack; simple filters and joins for topics, people, and cross-references; well-known tooling.
- **Consequences (Trade-offs)**: Exact-text search quality depends on a hand-built normalization map for the old spellings.
- **Mitigation**: Test the normalization with a list of spelling pairs from the 1858 and 1909 text.
- **Rejected Options**: SQLDelight: good SQL typing but adds a library for no clear gain. ObjectBox: not needed for this relational data.
- **Traceability**: `FR-002`, `FR-003`, `FR-011`, `FR-038`, `FR-040`, `UC-004`, `UC-014`
- **External Docs**: Section 4 matrix, Local Data category

### `adr-004`: Run semantic search on the device with e5-small, ONNX Runtime, and an in-memory vector scan

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Semantic search is a Must Have and must work offline and send no queries to any service. Each version has about 31,000 verses (the 1858 version about 8,000). The product owner prefers no extra dependencies.
- **Decision Drivers**:
  - **Business goal**: Find a passage from an idea with no network and no extra dependency.
  - **Technical constraint**: Spanish coverage; ONNX export available; Kotlin tokenizer; 4 GB RAM reference device.
  - **Quality attribute**: Search within 2 seconds; top-5 relevance success metric.
- **Considered Options**:
  1. multilingual-e5-small (int8) with ONNX Runtime Mobile and an in-memory cosine scan
  2. EmbeddingGemma with a vector database
  3. Embeddings through the provider API (online search)
- **Decision**: Embed the query on the device with multilingual-e5-small (int8) through ONNX Runtime Mobile and a Kotlin tokenizer. Keep one int8 index per Bible version in memory-mapped files and scan it with cosine similarity. Each index file carries a metadata header (model ID, dimension, preprocessing version) that the app checks.
- **Consequences (Positive)**: Offline and private; exact nearest neighbours; no vector database; about 12 MB of vectors per full version.
- **Consequences (Trade-offs)**: Linear scan cost, int8 accuracy loss, a roughly 113 to 118 MB model, uncalibrated scores, and the need to keep vectors and model in step (see the limitations table in section 4).
- **Mitigation**: Spikes measure latency, memory, and quality. Switch triggers to an approximate index are defined in section 4. Metadata header and parity tests guard mismatches.
- **Rejected Options**: EmbeddingGemma: stronger in general but larger, with an unverified on-device size. Provider embeddings: needs internet and sends queries out. Vector database: adds a native dependency for a scale not yet reached.
- **Traceability**: `FR-013`, `FR-014`, `FR-015`, `FR-016`, `FR-017`, `UC-004`
- **External Docs**: Section 4 matrices and limitations; risks `RSK-001`, `RSK-003`, `RSK-004`, `RSK-005`

### `adr-005`: Build the vector indexes offline with a Kotlin/JVM module

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Vectors for each Bible version must be produced from the verse text before release, and the phone must tokenize queries in Kotlin. A build tokenizer that differs from the app's tokenizer would silently degrade search.
- **Decision Drivers**:
  - **Business goal**: No second language toolchain.
  - **Technical constraint**: Same tokenizer and ONNX Runtime on both sides.
  - **Quality attribute**: Identical tokenization in the build and in the app.
- **Considered Options**:
  1. Kotlin/JVM Gradle module reusing the app's tokenizer
  2. Python script with sentence-transformers
  3. Python build with a Kotlin app tokenizer and a parity test
- **Decision**: Build the indexes with a Kotlin/JVM Gradle module that shares the app's tokenizer and ONNX Runtime code. Python is kept only as a test oracle for tokenizer parity and as a build fallback if the Kotlin tokenizer cannot match the reference.
- **Consequences (Positive)**: One tokenizer to maintain; no Python in the toolchain; index build is repeatable.
- **Consequences (Trade-offs)**: More effort on the Kotlin tokenizer; fewer ready-made evaluation tools than Python.
- **Mitigation**: Parity test against the reference tokenizer early; Python fallback.
- **Rejected Options**: Python only: easy build but a second toolchain and a second tokenizer implementation. Hybrid: tolerable, held as the fallback.
- **Traceability**: `FR-013`, `FR-014`, `UC-004`
- **External Docs**: Section 4 matrix, Index Build Tooling; risk `RSK-006`

### `adr-006`: Ship the default version in the install and fetch other vectors on demand

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Reina Valera Gómez 2004 is the default version. The embedding model and vectors are large, and the other versions are optional. A token inside the app can be extracted, and Google Drive is unreliable for app assets.
- **Decision Drivers**:
  - **Business goal**: A working offline search right after install; a modest install otherwise.
  - **Technical constraint**: Google Play size limits; public hosting with no credentials in the app.
  - **Quality attribute**: Search offline from first launch for the default version.
- **Considered Options**:
  1. Default version, model, and vectors in the Play install; other vectors downloaded on selection from Hugging Face
  2. Everything downloaded on first run
  3. Bundle all three versions' vectors
- **Decision**: Include the Gómez 2004 text and vectors and the embedding model in the Google Play install (using an install-time asset pack if needed). Bundle the text of 1909 and 1858 and download their vectors from a public Hugging Face dataset repository when the Reader selects them. The Hugging Face token is for uploads only and never ships in the app.
- **Consequences (Positive)**: Offline semantic search from the first launch; small downloads; no credentials in the app.
- **Consequences (Trade-offs)**: A large install; semantic search for 1909 and 1858 depends on a download; reliance on a third-party host.
- **Mitigation**: Resumable downloads with a metadata check, exact-text search and reading available meanwhile, and a check of the install against Play limits.
- **Rejected Options**: First-run download: leaves search unavailable at first. Bundle all: simplest but a larger install for versions many users never select.
- **Traceability**: `FR-006`, `FR-008`, `FR-045`, `FR-046`, `UC-002`
- **External Docs**: Risks `RSK-007`, `RSK-008`, `RSK-010`, `RSK-018`

### `adr-007`: Call LLM providers through one interface with an adapter per provider

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: The user can pick DeepSeek, OpenAI, Google Gemini, or Anthropic Claude. Their request formats differ, and the default API key comes from build configuration with a user override.
- **Decision Drivers**:
  - **Business goal**: Let the user choose a provider without the app depending on one.
  - **Technical constraint**: Three providers expose OpenAI-compatible endpoints; Claude has its own format.
  - **Quality attribute**: Provider changes need no UI changes; keys never leak into logs.
- **Considered Options**:
  1. OkHttp with kotlinx.serialization and a provider interface with adapters
  2. Ktor Client
  3. One SDK per provider
- **Decision**: Define a provider interface with one adapter per provider and a preset table (URL and model) set when the user picks a provider. Use OkHttp with kotlinx.serialization. A user-entered key is stored encrypted and overrides the default key; keys are never logged.
- **Consequences (Positive)**: Small dependency footprint; adding a provider is one adapter; the preset hides URL and model from the user.
- **Consequences (Trade-offs)**: Adapters must follow provider API changes; streaming and error handling are written per adapter.
- **Mitigation**: Contract tests per adapter with recorded responses; default model names in one preset table.
- **Rejected Options**: Ktor Client: similar but a larger dependency. Provider SDKs: more dependencies and different versions to track.
- **Traceability**: `FR-021`, `FR-023`, `FR-024`, `FR-025`, `UC-005`, `UC-006`
- **External Docs**: Section 4 matrix, Provider HTTP Client

### `adr-008`: Enforce citations with verse-ID tags validated by the app

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: AI answers must never show a Bible reference that is not in the loaded Bible. The four providers differ in structured-output support, so the mechanism cannot rely on JSON mode.
- **Decision Drivers**:
  - **Business goal**: Trust in AI answers; Scripture is never invented.
  - **Technical constraint**: Works the same with all four providers.
  - **Quality attribute**: 100% of rendered citations exist in the retrieved verses (success metric).
- **Considered Options**:
  1. Verse-ID tags in plain text, parsed and validated by the app
  2. Provider JSON mode with a citations array
  3. Parse written references after the answer
- **Decision**: Send each retrieved verse with a tag such as `[v:19-23-1]` and instruct the model to cite only those tags. The app extracts tags from the answer, keeps only tags it sent, renders them as interactive references, and drops the rest. Interpretations are labeled under the Análisis bíblico rules.
- **Consequences (Positive)**: Provider-independent; the check is deterministic and testable; invented references never become links.
- **Consequences (Trade-offs)**: The model can still misuse a valid tag (cite a verse that does not support the claim); answers may omit citations.
- **Mitigation**: The success metric counts only existence, so the limit is documented; the sermon reviewer (a later phase) can check support.
- **Rejected Options**: JSON mode: cleaner but uneven across providers. Parsing written references: fragile with Spanish book names and ranges.
- **Traceability**: `FR-018`, `FR-019`, `FR-020`, `FR-022`, `UC-005`, `UC-011`
- **External Docs**: Section 1 success metrics; risks `RSK-004`

### `adr-009`: Identify verses with a version-independent identifier

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Bookmarks, highlights, notes, sermons, topic links, and citations must survive a change of Bible version, and the three CSV files share Book Number, Chapter, and Verse columns.
- **Decision Drivers**:
  - **Business goal**: Switching version does not lose the user's data.
  - **Technical constraint**: The files carry Book Number (1 to 66), Chapter, and Verse; the 1858 file is New Testament only.
  - **Quality attribute**: Stable references across versions.
- **Considered Options**:
  1. Identifier made of book number, chapter, and verse, for example 19-23-1
  2. Per-version row IDs from the files
  3. Reference text such as Salmos 23:1
- **Decision**: Identify every verse as book number, chapter, and verse (for example 19-23-1) and store user data against it. Version-specific text is looked up by this identifier and a version code.
- **Consequences (Positive)**: Data is portable across versions; the same identifier works for vectors, topic links, and citations.
- **Consequences (Trade-offs)**: A verse missing in a version has no text there (for example, Old Testament verses in 1858); numbering differences between versions break the match.
- **Mitigation**: Validate numbering across the three files and the link datasets; show how many linked verses are hidden (`FR-042`).
- **Rejected Options**: Per-version IDs: tie data to one version. Reference text: depends on language and book names.
- **Traceability**: `FR-011`, `FR-019`, `FR-042`, `UC-002`, `UC-003`
- **External Docs**: Risk `RSK-012`

### `adr-010`: Load topics, people, and cross-references as offline verse-link tables

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Topics (Nave's Topical Bible), people (STEPBible TIPNR), and verified cross-references (OpenBible.info) are English datasets keyed by verse. The Spanish user needs Spanish names, and no curated Spanish source was found.
- **Decision Drivers**:
  - **Business goal**: Topic and people search and verified connections without a server.
  - **Technical constraint**: Datasets are English; licenses need attribution or verification.
  - **Quality attribute**: Browsing works offline; names marked when AI-translated.
- **Considered Options**:
  1. Convert the datasets offline into Room tables with AI-translated Spanish names labeled as such
  2. Show English names only
  3. Query an LLM at runtime for topics
- **Decision**: Convert the datasets offline into Room tables of verse links. Translate topic and person names once at build time with an LLM, store the English name beside them, and label them "Traducido por IA". Show the required attributions in the app.
- **Consequences (Positive)**: Works offline; no runtime AI cost; verified links stay separate from AI-suggested ones.
- **Consequences (Trade-offs)**: Translation errors; dataset licenses and verse numbering must be verified; no curated Spanish names.
- **Mitigation**: Spanish reviewer samples the translations; license checks and numbering validation before use.
- **Rejected Options**: English names only: a weaker experience. Runtime LLM topics: unverified and needs internet.
- **Traceability**: `FR-036`, `FR-039`, `FR-041`, `FR-042`, `FR-043`, `FR-044`, `UC-008`, `UC-015`
- **External Docs**: Risks `RSK-011`, `RSK-012`, `RSK-013`

### `adr-011`: Run every development through a staged agent workflow with Haiku, Opus, and Sonnet

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Development is done with a coding agent. Reading files, designing, and writing code need different strengths, and one model doing all three spends the most expensive model on bulk reading and the cheapest on design decisions.
- **Decision Drivers**:
  - **Business goal**: Reliable, reviewable changes at a controlled cost for a free app.
  - **Technical constraint**: Subagents cannot start other subagents, so the main session must orchestrate; the constitution is rendered from a template.
  - **Quality attribute**: Each stage has one owner and leaves a written output that can be reviewed.
- **Considered Options**:
  1. Staged workflow with committed subagents: Haiku reads, Opus designs, Sonnet codes, then the pre-commit gate verifies
  2. The same workflow described in rules text only
  3. One model for every stage
- **Decision**: Adopt option 1. The constitution (Coding-agent conduct) requires every Work Item and task that changes code or configuration to follow Read, Design, Code, Verify. The subagents `sdd-reader` (Haiku), `sdd-designer` (Opus), and `sdd-coder` (Sonnet) live in `.claude/agents/` and are tracked in Git. A typo, comment, or one-line fix may skip Design and says so in the commit or pull request. `CLAUDE.md` repeats the workflow for the agent.
- **Consequences (Positive)**: The model is fixed per stage; designs and read summaries can be reviewed; cheap reading keeps the expensive model's context small.
- **Consequences (Trade-offs)**: More handoffs and tokens per small change; a poor read summary can mislead the design; the template of the constitution now differs from the upstream SDD template.
- **Mitigation**: The tiny-fix exception; the designer may re-read files it names; the coder stops when the design is incomplete; the constitution version is 1.1.0.
- **Rejected Options**: Rules text only: nothing fixes the model per stage. One model: no cost or role separation.
- **Traceability**: `FR-001`
- **External Docs**: Constitution 1.1.0, Coding-agent conduct

### `adr-012`: Pin the multilingual-e5-small int8 export, ONNX Runtime Android 1.32.0, and AndroidX Test for the Phase 0 spike

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: adr-004 chose multilingual-e5-small int8 with ONNX Runtime Mobile but did not pin an export, a runtime version, or the instrumented-test tooling. WI-008 (RSK-014) needs fixed artifacts to check 16 KB page support.
- **Decision Drivers**:
  - **Business goal**: Reproducible spike results before Release 1 depends on the stack.
  - **Technical constraint**: The model file is never committed; native libraries must be 16 KB aligned.
  - **Quality attribute**: Every artifact is pinned by version, revision, and SHA-256.
- **Considered Options**:
  1. The hotchpotch/vespa-onnx export at a pinned revision with onnxruntime-android 1.32.0
  2. Exporting and quantizing the model ourselves (adds a Python export toolchain)
  3. LiteRT (the fallback if the 16 KB check in TASK-021 fails)
- **Decision**: Adopt option 1.
  - Model repository: `hotchpotch/vespa-onnx-intfloat-multilingual-e5-small` on Hugging Face, revision `fae64dd042f95db0eaafb81a7ee69b23357a9095`, MIT license.
  - Model file: `intfloat-multilingual-e5-small_quantized.onnx`, 118322512 bytes, SHA-256 `4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38`.
  - Tokenizer and config files at the same revision:
    - `tokenizer.json`, 17082821 bytes, SHA-256 `6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790`
    - `sentencepiece.bpe.model`, 5069051 bytes, SHA-256 `cfc8146abe2a0488e9e2a0c56de7952f7c11ab059eca145a0a727afce0db2865`
    - `special_tokens_map.json`, 280 bytes, SHA-256 `06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f`
    - `tokenizer_config.json`, 1172 bytes, SHA-256 `abb78061a3b9cc3aa7623520f08cc4c2d10942ca1531bdf8f303937b2e7a3b56`
    - `config.json`, 681 bytes, SHA-256 `c1f0a8bd380f3e760f49f1a5afc96bd19e1fa33327d993e78dedfdd4d2fce291`
  - Libraries: `com.microsoft.onnxruntime:onnxruntime-android:1.32.0` (MIT), `androidx.test:runner:1.7.0`, and `androidx.test.ext:junit:1.3.0`, pinned in `gradle/libs.versions.toml`.
  - The package `onnxruntime-android` is the "ONNX Runtime Mobile" of adr-004 and the constitution; no guarantee changes.
  - The model files live in the git-ignored `/models/` folder and are downloaded as described in `docs/ENVIRONMENT.md`.
- **Consequences (Positive)**: Reproducible downloads checked by checksum; nothing large enters the repository; the debug APK carries the real native libraries for the alignment check.
- **Consequences (Trade-offs)**: The debug APK grows by the ONNX Runtime native libraries for four ABIs; the export comes from a third-party repository.
- **Mitigation**: The revision and SHA-256 pins make the files immutable; a change of revision or file needs a new ADR and approval.
- **Rejected Options**: Own export: needs a Python export toolchain. LiteRT: kept as the fallback if TASK-021 fails.
- **Traceability**: `FR-013`, `WI-008`, `TASK-020`, `AC-FR013-03`, `RSK-014`
- **External Docs**: https://huggingface.co/hotchpotch/vespa-onnx-intfloat-multilingual-e5-small, https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-android

### `adr-013`: Add a pure Kotlin/JVM `core` Gradle module for the tokenizer and the search core

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: adr-005 requires the index build and the app to share one Kotlin tokenizer, and the constitution (Search and Embeddings) repeats it. The Release 1 architecture in `.sdd/PLAN.md` places the tokenizer, CSV parser, text normalizer, index file format, vector scan, and hybrid ranking in a shared module that `app` and `index-builder` depend on, and leaves the module to this ADR (Q7). WI-009 (RSK-006) needs the module before the Kotlin tokenizer is written. The constitution's Project structure names only `app/src/main/` and `app/src/test/`, and the Android Gradle Plugin 9 compiles Kotlin only in Android modules (built-in Kotlin), so a JVM module needs its own Kotlin plugin.
- **Decision Drivers**:
  - **Business goal**: One tokenizer and one search core for the app and the offline index build, with no second toolchain.
  - **Technical constraint**: `index-builder` runs on the desktop JVM and cannot use Android libraries; the gate command `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect` stays unchanged.
  - **Quality attribute**: The shared code passes the same ktlint, detekt, unit test, and 80% coverage gates as the app.
- **Considered Options**:
  1. A pure Kotlin/JVM Gradle module `core` built with the Kotlin JVM plugin
  2. An Android library module (`com.android.library`) shared by both
  3. A Kotlin Multiplatform module
  4. The code in `app` with a copy in `index-builder`
- **Decision**: Adopt option 1.
  - Module: `core`, included in `settings.gradle.kts`, package root `io.github.gamug.evangeliza.core`; code in `core/src/main/kotlin`, tests in `core/src/test/kotlin`, fixtures in `core/src/test/resources`. It holds the tokenizer and the search core named in `.sdd/PLAN.md` (Release 1 architecture). `app` and later `index-builder` depend on it; `core` depends on neither.
  - Boundary: no Android dependency. The module does not apply the Android Gradle Plugin, so Android APIs do not compile in it, and it adds no `android`, `androidx`, or `com.android` artifact. Any library it needs goes through the approval list and an ADR.
  - Kotlin: the plugin `org.jetbrains.kotlin.jvm`, added to `gradle/libs.versions.toml` as `kotlin-jvm` with `version.ref = "kotlin"` (2.5.0, the Kotlin Gradle Plugin the root already pins) and declared `apply false` in the root `build.gradle.kts`. JVM toolchain 17 (Temurin), as in `app`.
  - Static analysis: ktlint (canonical configuration `.editorconfig`) and detekt (`config/detekt/detekt.yml`, `buildUponDefaultConfig`, jvmTarget 17), applied as in `app`. Android Lint does not apply to a module without Android code.
  - Tests: JUnit 4 from the catalog. A task `testDebugUnitTest` in `core` depends on `test`, so the unchanged gate command and CI gate 5 run the core tests.
  - Coverage: a `jacocoCoverageVerification` task in `core` requires 80% line coverage of every class under `io/github/gamug/evangeliza/core/**`, with the catalog JaCoCo version. The whole module counts because it holds domain logic and no UI code (`docs/PRODUCT.md` section 6). The rule is per module: `core` passes on its own, independent of `app`. The task fails when no class matches, so a package move cannot pass silently.
  - Locking: `lockAllConfigurations()` writes `core/gradle.lockfile`; the CI lockfile step and the documented `--write-locks` command name `:core:dependencies`.
  - Constitution 1.1.1 (Project structure) names `core/src/main/` and `core/src/test/`.
- **Consequences (Positive)**: One implementation of the tokenizer and the search core for the app and the index build; the code is tested on the JVM without an emulator; the unchanged gate command covers the module; Android APIs cannot compile in the shared code.
- **Consequences (Trade-offs)**: One more Gradle module and lockfile; the Kotlin JVM plugin compiles Kotlin next to the built-in Kotlin of the Android Gradle Plugin, and both must stay on the catalog Kotlin version; `testDebugUnitTest` is a gate alias in a module without build variants.
- **Mitigation**: Both Kotlin paths read `version.ref = "kotlin"`; the CI lockfile check catches drift; the coverage guard fails on an empty class set.
- **Rejected Options**: Android library: the desktop index build cannot consume it without Android tooling, and it would admit Android dependencies into shared code. Kotlin Multiplatform: more plugins and configuration than a JVM-only target needs. A copy in each module: two tokenizers, against adr-005.
- **Traceability**: `FR-013`, `WI-009`, `TASK-022`, `AC-FR013-04`, `RSK-006`, Q7
- **External Docs**: `.sdd/PLAN.md` (Release 1 architecture; Decisions and defaults, Q7); constitution 1.1.1, Project structure

### `adr-014`: Pin the Python tokenizers package 0.23.3 as the developer-only tokenizer test oracle

- **Status**: Accepted
- **Proposed on**: 2026-12-15
- **Approved by**: gamug
- **Approved on**: 2026-12-15
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: adr-005 allows Python only as a test oracle on the developer machine, never in the app, the hooks or CI. TASK-023 (WI-009, RSK-006) needs reference token IDs from the pinned export's tokenizer files (adr-012) to test the Kotlin tokenizer, and the approved Q6 default was a Python tokenizer package that the user approves in that task. The first candidate, `tokenizers` 1.0.0, has no stable release (only release candidates exist), so the user approved the latest stable version, 0.23.3.
- **Decision Drivers**:
  - **Business goal**: Reference IDs that match what the pinned model was exported with, so the Kotlin tokenizer can be proven equal.
  - **Technical constraint**: The package must read `tokenizer.json` directly and must not enter the app, the hooks or CI.
  - **Quality attribute**: An exact version pin, so two runs on two machines give identical IDs.
- **Considered Options**:
  1. `tokenizers==0.23.3` from Hugging Face, reading `tokenizer.json`
  2. `transformers` (pulls in many more packages)
  3. `sentencepiece` (reads `sentencepiece.bpe.model`, not the `tokenizer.json` that the export uses at runtime)
- **Decision**: Adopt option 1.
  - The package `tokenizers` is pinned to the exact version 0.23.3. It needs Python 3.10 or later, on the developer machine only.
  - It is never added to CI, the Git hooks or the app. The CI unit tests of `scripts/tokenizer_oracle.py` use fakes and run without the package.
  - The pin is recorded in the constant `PINNED_TOKENIZERS_VERSION` of `scripts/tokenizer_oracle.py` and in `docs/ENVIRONMENT.md`. There is no requirements file and no Dependabot entry.
- **Consequences (Positive)**: Reference IDs come from the same tokenizer definition that the model export ships; one small package; no change to the app, the hooks or CI.
- **Consequences (Trade-offs)**: A developer must install the package by hand to regenerate the fixture or the full-corpus output; the pin does not update by itself.
- **Mitigation**: The script refuses any other version and prints the install command; the fixture manifest records the version and the SHA-256 of the tokenizer files, so a different oracle shows up as a diff in `fixture --check`.
- **Rejected Options**: `transformers`: a much larger dependency set for no gain. `sentencepiece`: reads a different file than the one the runtime tokenizer is defined by, so it would not prove parity with `tokenizer.json`.
- **Traceability**: `FR-013`, `WI-009`, `TASK-023`, `AC-FR013-04`, `RSK-006`, Q6
- **External Docs**: https://pypi.org/project/tokenizers/0.23.3/, https://huggingface.co/docs/tokenizers

### `adr-015`: Add the app foundation libraries, manual dependency injection through an `AppContainer`, the settings storage, and the test runners

- **Status**: Accepted
- **Proposed on**: 2026-12-16
- **Approved by**: gamug
- **Approved on**: 2026-12-16
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: WI-014 builds the app foundation: the `ui`, `domain`, and `data` packages, an `AppContainer`, a dispatcher provider, the navigation shell, and the theme tokens from the approved design (WI-013). The catalog `gradle/libs.versions.toml` today holds only the Compose BOM 2026.12.00, Compose Foundation, Activity Compose 1.13.0, JUnit 4.13.2, ONNX Runtime Android 1.32.0, and the AndroidX test runner and ext-junit. Material 3, Navigation Compose, the lifecycle Compose artifacts, kotlinx-coroutines, and the Compose UI test artifacts are missing as direct dependencies; lifecycle 2.10.0 and kotlinx-coroutines 1.9.0 resolve only transitively. The constitution requires an ADR and the user's approval for each new library, keeps every version in the catalog, and has no library license policy, so this ADR records each license. `.sdd/PLAN.md` leaves three defaults to this task: the settings storage (Q9), the unit-test database runner (Q10), and whether instrumented and Compose UI tests run in CI (Q20). adr-003 chose Room, but Room is not yet in the catalog, so a Room settings table is not "no new dependency" as the Q9 default said. The user answered Q9, Q10, and Q20 on 2026-12-16.
- **Decision Drivers**:
  - **Business goal**: A Spanish Material 3 interface built from the approved design, with as few dependencies as possible (`docs/PRODUCT.md`, dependency minimalism).
  - **Technical constraint**: Compose BOM 2026.12.00, Kotlin 2.5.0, AGP 9.5.3, compileSdk 37.1, targetSdk 36, minSdk 26, JVM 17, no KSP or kapt, `lockAllConfigurations()` in `app` and `core`, and Clean Architecture boundaries in which `domain` imports no `android.`, `androidx.`, `data`, or `ui`.
  - **Quality attribute**: Domain and data code testable on the JVM under the 80% coverage gate, a reproducible build checked by the CI lockfile step, and an unchanged CI gate.
- **Considered Options**:
  1. Jetpack Compose libraries pinned through the BOM or the catalog, manual dependency injection through an `AppContainer`, a domain settings interface with an in-memory implementation now and a Room table in WI-015, Robolectric as the unit-test database runner, and instrumented and Compose UI tests local only
  2. The same libraries with Hilt for dependency injection
  3. The same libraries with Koin for dependency injection
  4. The settings in Jetpack DataStore Preferences
  5. Instrumented and Compose UI tests on an emulator in CI
- **Decision**: Adopt option 1.
  - Libraries, all in `gradle/libs.versions.toml`:
    - `androidx.compose.material3:material3`, version 1.5.0 managed by Compose BOM 2026.12.00 (no explicit version), Apache 2.0: the Material 3 components and the color, type, and shape slots for the theme tokens of `docs/DESIGN.md`.
    - `androidx.navigation:navigation-compose` 2.10.2, Apache 2.0: the navigation shell and back stack between the top-level screens. Routes are string constants in `ui`, so no kotlinx-serialization plugin or runtime is added.
    - `androidx.lifecycle:lifecycle-viewmodel-compose` and `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1 (one catalog version, `lifecycle`), Apache 2.0: screen `ViewModel`s created through a factory that reads the `AppContainer`, and `collectAsStateWithLifecycle` for state flows. The direct pin lifts the transitive lifecycle from 2.10.0 to 2.11.1.
    - `org.jetbrains.kotlinx:kotlinx-coroutines-core` and `kotlinx-coroutines-android` 1.11.0 (one catalog version, `coroutines`), Apache 2.0: flows and suspend functions in `domain` and `data`, and `Dispatchers.Main` in `ui`. `domain` uses only `kotlinx-coroutines-core`, which has no Android API. The direct pin lifts the transitive 1.9.0 to 1.11.0.
    - `org.jetbrains.kotlinx:kotlinx-coroutines-test` 1.11.0, Apache 2.0, `testImplementation` only.
    - `androidx.compose.ui:ui-test-junit4`, version 1.13.1 managed by the BOM, Apache 2.0, `androidTestImplementation` only; and `androidx.compose.ui:ui-test-manifest`, version 1.13.1 managed by the BOM, Apache 2.0, `debugImplementation` only, because it must merge a test activity into the debug manifest.
    - All of them go to `app`; `core` gets none (adr-013).
  - Dependency injection: manual. One `AppContainer` interface and its default implementation are created once in the `Application` class and hold the dispatcher provider, the repositories, and the logger. `ViewModel` factories read from it, and tests build a container with fakes. No annotation processor, no code generation, and no injection library.
  - Coroutines in tests: a `DispatcherProvider` interface in `domain` (`main`, `io`, `default`) is injected through the `AppContainer`, so domain and data code never names `Dispatchers` directly. Unit tests pass a provider backed by one `StandardTestDispatcher` and run inside `runTest` on that dispatcher's scheduler. `ViewModel` tests use a JUnit 4 rule that calls `Dispatchers.setMain` before each test and `Dispatchers.resetMain` after it. `UnconfinedTestDispatcher` is used only where a test must collect a hot flow eagerly.
  - Settings storage (Q9, user answer 2026-12-16): a `SettingsRepository` interface in `domain`, with an in-memory implementation in `data` for WI-014. The persistent store is a Room table added with the Room library in WI-015 (TASK-047 and TASK-048), under adr-003, which already chose Room. WI-014 adds no Room dependency. Room's build tooling (KSP or another code generator) is a new build plugin, so it needs the user's approval in WI-015.
  - Unit-test database runner (Q10, user answer 2026-12-16): Robolectric (`org.robolectric:robolectric`, MIT; 4.18.1 is the latest stable version today, not the 4.19 beta). It runs the Room DAO tests as JVM unit tests under `testDebugUnitTest`, so they count toward the 80% coverage gate in CI. It is added to the catalog in WI-015, together with Room, at the latest stable version on that date. Nothing in WI-014 uses it, and an unused library would only grow the lockfile.
  - Robolectric runtime behavior, which WI-015 must handle:
    - At test run time it downloads the `android-all-instrumented` jar of each SDK level a test runs against from Maven Central, outside Gradle dependency resolution. The jar is therefore not in the lockfile and not covered by the CI lockfile step.
    - In CI each run needs network access to Maven Central unless the jars are cached. On an offline developer machine the tests fail on the first run of a new SDK level unless the jars are already cached or pre-fetched in Robolectric's offline mode.
    - Tests pin the SDK level with `sdk=36` (the targetSdk) in `app/src/test/resources/robolectric.properties`, or with `@Config(sdk = [36])`, so one known jar is fetched. They do not use compileSdk 37.1. Before relying on the pin, the WI-015 coder checks the release notes of the chosen version for the highest supported SDK level.
    - A CI cache for these jars is a CI change and needs the user's approval in WI-015.
  - Instrumented and Compose UI tests (Q20, user answer 2026-12-16): they run on a local device or emulator only, through `connectedDebugAndroidTest`. CI and the gate command `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect` are unchanged. Compose UI tests are not run under Robolectric, so they never run inside `testDebugUnitTest` in CI.
- **Consequences (Positive)**: Every library is a Jetpack or Kotlin project library under Apache 2.0, and three take their version from the BOM. Manual injection keeps the build free of annotation processors and makes the object graph plain Kotlin that tests can replace. Injected dispatchers make coroutine tests deterministic. The settings interface lets WI-014 move on without Room. CI stays unchanged.
- **Consequences (Trade-offs)**: The `AppContainer` and the `ViewModel` factories are written and maintained by hand. Navigation uses string routes with no compile-time argument types. Until WI-015, settings are lost when the process ends. Compose UI tests depend on someone running them locally. When Robolectric arrives, it downloads jars at test time that the lockfile does not pin, which needs network access in CI.
- **Mitigation**: The container stays one small class, reviewed with each Work Item. Routes and their arguments are constants in one file, with a unit test of the route strings. The in-memory store implements the same interface the Room store will, so WI-015 swaps only the binding. The release checklist runs `connectedDebugAndroidTest` locally. Robolectric is pinned to one SDK level, and the CI cache decision is deferred to WI-015 with the user. Dependabot covers the new catalog entries monthly.
- **Rejected Options**: Hilt: compile-time checked graph and scoping, but it needs KSP or kapt and a Gradle plugin, which is too heavy for one small graph. Koin: no code generation, but a runtime library whose graph errors show up only at run time, with no gain over a hand-written container. DataStore Preferences: suited to key-value settings, but a second storage library next to the Room that adr-003 already chose. Emulator tests in CI: they catch UI regressions, but they slow CI and change it, which the user declined for Release 1. Type-safe Navigation routes: they need the kotlinx-serialization plugin and runtime. Navigation 3 (`androidx.navigation3`): a different API from the Navigation Compose that `.sdd/TASKS.md` TASK-043 names.
- **Traceability**: `FR-027`, `WI-014`, `TASK-043`, `AC-FR027-01`, adr-003, Q9, Q10, Q20
- **External Docs**: https://developer.android.com/develop/ui/compose/bom/bom-mapping, https://developer.android.com/jetpack/androidx/releases/navigation, https://developer.android.com/jetpack/androidx/releases/lifecycle, https://github.com/Kotlin/kotlinx.coroutines, https://robolectric.org/
