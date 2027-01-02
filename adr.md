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

- **Status**: Superseded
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
- **Superseded By**: adr-020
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

- **Status**: Superseded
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
- **Superseded By**: `adr-022`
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

- **Status**: Superseded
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
- **Superseded By**: adr-020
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

### `adr-016`: Add Room with KSP and the Room Gradle plugin, define Room schema v1, deliver the Bible text as build-time assets with a first-launch import, and set normalizer v1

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
- **Context**:
  - adr-003 chose Room over SQLite, but Room is not in `gradle/libs.versions.toml`.
  - adr-015 left three things to WI-015: Room's code generator, the Robolectric version and its SDK jar in CI, and the persistent settings store.
  - adr-009 identifies verses as `b-c-v`. The CSV "Verse ID" is a running number within each file, so verse identity comes from Book Number, Chapter and Verse.
  - The three CSVs in the git-ignored `bible/` folder share one layout:
    - title on line 1, license on line 4, header on line 6;
    - UTF-8 without BOM, LF line endings;
    - text always quoted, with `""` escapes; Book Name quoted when it has a space.
    - `rv_1858` has 7957 rows, books 40 to 66. `rv_1909` and `rvg_2004` have 31102 rows each.
  - The text has acute, circumflex and diaeresis accents, ñ, ¿, ¡, brackets, and soft hyphens.
  - PLAN.md leaves Q8 (text delivery) and Q18 (ñ) to TASK-047.
  - The constitution requires: migration-driven schema changes (:120), explicit timeouts and limits (:123), persistence behind repositories (:125), structured logs with error codes (:126), and lockfiles enforced in CI (:15).
- **Decision Drivers**:
  - **Business goal**: reading works offline from the first launch, and annotations survive a change of version (FR-002, FR-011).
  - **Technical constraint**:
    - Kotlin 2.5.0 and AGP 9.5.3 with built-in Kotlin; JDK 17; minSdk 26.
    - `lockAllConfigurations()` in every module.
    - `domain` imports no Android and no ORM.
    - The licensed text never enters git.
  - **Quality attribute**:
    - An import is transactional and idempotent and leaves no partial version.
    - DAO tests count toward the 80 % gate.
    - The build is reproducible.
- **Considered Options**:
  1. Room 2.8.x with KSP and the Room Gradle plugin, one database, and CSV assets generated at build time and imported on first launch.
  2. The same, with a prebuilt SQLite asset loaded through `createFromAsset`.
  3. The same, with the text downloaded on first launch.
  4. Two database files, one for the Bible and one for user data.
  5. Room 3.x.
- **Decision**: Adopt option 1.
  - **Libraries** (all in the catalog; versions verified on the Google Maven and Maven Central metadata on 2026-12-16):
    - `androidx.room:room-runtime` 2.8.5, Apache 2.0; plus `room-ktx` 2.8.5 if `withTransaction` still lives there.
    - `androidx.room:room-compiler` 2.8.5, through `ksp`.
    - Gradle plugins `androidx.room` 2.8.5 and `com.google.devtools.ksp` 2.3.16, Apache 2.0, declared `apply false` at the root and applied in `app`.
    - `org.robolectric:robolectric` 4.18.1, MIT, `testImplementation` only.
    - KSP option `room.generateKotlin=true`.
    - `core` gets none of these.
  - **Robolectric**:
    - Tests pin `sdk=35`, the highest level that Robolectric 4.18.1 runs on the JDK 17 toolchain (its SDK 36 and 37 need JDK 21). This corrects the `sdk=36` of adr-015.
    - The matching `org.robolectric:android-all-instrumented` 15-robolectric-14663667-2-i7 jar is a locked dependency in a `robolectricSdk` configuration.
    - Tests run with `robolectric.offline=true` and point at that jar, so it is in the lockfile and the existing Gradle cache. CI is unchanged.
  - **Schema export**: `room { schemaDirectory("$projectDir/schemas") }`. `app/schemas/.../1.json` is committed.
  - **Schema v1**, database `evangeliza.db`, version 1.
    - Common rules:
      - Times are INTEGER UTC epoch milliseconds.
      - Every `verse_id` is TEXT in canonical `b-c-v` form: decimal, no leading zeros, book 1 to 66.
      - Enumerations are stored as fixed lowercase TEXT codes, never as ordinals.
      - User tables have no foreign key to Bible tables, so a re-import never touches user data.
    - `bible_version`. Its row is written last in the import transaction and marks a complete import; a version without a row is not available.
      - `code` TEXT PK: the CSV file stem, `rvg_2004`, `rv_1909` or `rv_1858`.
      - `name` TEXT NOT NULL: display name from the app's catalog.
      - `coverage` TEXT NOT NULL: `full` or `new_testament`.
      - `license_note` TEXT NOT NULL: CSV line 4, verbatim.
      - `normalization_version` INTEGER NOT NULL.
      - `verse_count` INTEGER NOT NULL.
      - `source_sha256` TEXT NOT NULL.
      - `imported_at` INTEGER NOT NULL.
    - `bible_book`:
      - `version_code` TEXT NOT NULL.
      - `book_number` INTEGER NOT NULL.
      - `name` TEXT NOT NULL: CSV Book Name.
      - `testament` TEXT NOT NULL: `old` for books 1 to 39, `new` for 40 to 66.
      - `chapter_count` INTEGER NOT NULL.
      - PK (`version_code`, `book_number`).
      - FK `version_code` → `bible_version.code`, ON DELETE CASCADE, DEFERRABLE INITIALLY DEFERRED.
    - `verse`:
      - `version_code` TEXT NOT NULL.
      - `book` INTEGER NOT NULL.
      - `chapter` INTEGER NOT NULL.
      - `verse` INTEGER NOT NULL.
      - `verse_id` TEXT NOT NULL.
      - `text` TEXT NOT NULL: verbatim.
      - `normalized_text` TEXT NOT NULL: normalizer output.
      - PK (`version_code`, `book`, `chapter`, `verse`). Its index returns a chapter, book or testament as one contiguous range in verse order, and the importer inserts rows in that order. SQLite does not otherwise guarantee row order, so every query that needs it says `ORDER BY`.
      - UNIQUE INDEX `index_verse_version_code_verse_id` (`version_code`, `verse_id`), for lookups by verse ID.
      - FK `version_code` → `bible_version.code`, CASCADE, DEFERRED.
      - No index on `normalized_text`. WI-022 chooses a scan or FTS, and FTS needs schema approval.
    - `setting`: `key` TEXT PK, `value` TEXT NOT NULL. The repository serializes and validates typed values.
    - `reading_position`: a single row.
      - `slot` INTEGER PK, always 0.
      - `version_code` TEXT NOT NULL.
      - `verse_id` TEXT NOT NULL.
      - `updated_at` INTEGER NOT NULL.
    - `reading_history`:
      - `id` INTEGER PK AUTOINCREMENT.
      - `version_code` TEXT NOT NULL.
      - `verse_id` TEXT NOT NULL.
      - `visited_at` INTEGER NOT NULL.
      - INDEX (`visited_at`).
      - WI-017 caps the number of rows.
    - `bookmark`: `verse_id` TEXT PK, `created_at` INTEGER NOT NULL.
    - `highlight`:
      - `verse_id` TEXT PK.
      - `color` TEXT NOT NULL: `yellow`, `green`, `blue` or `pink`.
      - `created_at` INTEGER NOT NULL.
      - `updated_at` INTEGER NOT NULL.
    - `note` (one per verse):
      - `verse_id` TEXT PK.
      - `body` TEXT NOT NULL.
      - `created_at` INTEGER NOT NULL.
      - `updated_at` INTEGER NOT NULL.
    - `conversation`:
      - `id` INTEGER PK AUTOINCREMENT.
      - `title` TEXT NOT NULL.
      - `created_at` INTEGER NOT NULL.
      - `updated_at` INTEGER NOT NULL.
      - INDEX (`updated_at`).
    - `message`:
      - `id` INTEGER PK AUTOINCREMENT.
      - `conversation_id` INTEGER NOT NULL.
      - `position` INTEGER NOT NULL.
      - `role` TEXT NOT NULL: `user` or `assistant`.
      - `content` TEXT NOT NULL: the raw answer, with `[v:b-c-v]` tags.
      - `created_at` INTEGER NOT NULL.
      - UNIQUE INDEX (`conversation_id`, `position`).
      - FK `conversation_id` → `conversation.id`, CASCADE.
    - `message_verse`: the verses sent with a question, used to re-verify citations under FR-019.
      - `message_id` INTEGER NOT NULL.
      - `verse_id` TEXT NOT NULL.
      - `version_code` TEXT NOT NULL.
      - PK (`message_id`, `verse_id`).
      - FK `message_id` → `message.id`, CASCADE.
  - **Text delivery (Q8)**:
    - A `copy<Variant>BibleAssets` task copies `rvg_2004.csv`, `rv_1909.csv` and `rv_1858.csv`, if present, from `bible/` into a generated assets folder under `build/`.
    - It writes `bible/manifest.properties` with `format=1`, `<code>.bytes` and `<code>.sha256`, sorted, with no timestamp.
    - A missing file makes that version unavailable in debug builds. The release variant fails with an explicit message.
    - The app imports on first launch: one transaction per version, off the UI thread, with progress as a Flow. It skips versions already stored with the current normalization version.
  - **Normalizer v1 (Q18)**: `NORMALIZATION_VERSION = 1`.
    - Lowercase with the root locale.
    - Decompose to NFD. Drop every nonspacing mark, except that n followed by a combining tilde becomes ñ (ñ stays distinct).
    - Remove format characters, such as the soft hyphen and zero-width characters.
    - Map every other non-letter, non-digit character to a space.
    - Collapse spaces and trim.
    - The output is idempotent.
    - The old-spelling map comes in WI-022, as normalizer v2.
  - **Errors**: new `ErrorCode` values `STORAGE_FULL("storage_full")`, `DATA_DAMAGED("data_damaged")` and `TIMEOUT("timeout")`.
    - The data layer turns SQLite and IO exceptions into `DomainException`.
    - On the first-run screen, `storage_full` shows the "no hay espacio" reason and `data_damaged` the "datos dañados" reason. `timeout`, `storage` and `unknown` show the error banner without a reason line.
    - The screen's second step, "Preparando el índice", runs `PRAGMA optimize` and reads back the version rows; search indexing arrives with WI-021 and WI-022.
    - Logs carry the error code, version code, CSV line and reason, row and byte counts, elapsed time and a run ID. They never carry verse or license text.
  - **Limits**:
    - Reads and single writes: 5 s.
    - One version import: 120 s, checked against the TASK-052 measurement.
    - Batches of 500 rows, with cancellation checks between batches.
    - No automatic retry; the user's "Reintentar" is the bounded retry.
    - Circuit breakers do not apply to a database inside the app.
  - **Migrations**:
    - Every change after v1 is a numbered migration with a migration test. Destructive fallback is never used.
    - Bible tables may be rebuilt inside a migration and re-imported. User tables are always migrated.
  - **Settings**: the `setting` table is created in v1. The `SettingsRepository` interface and its Room implementation arrive in WI-017. This records that WI-014 missed adr-015:498.
- **Consequences (Positive)**:
  - Reading works offline from the first launch, and no licensed text is in git or in CI.
  - Annotations survive a version change or a re-import.
  - One schema JSON is the baseline for every later migration.
  - The Robolectric SDK jar is locked and cached like any other dependency.
  - Damaged or truncated assets are detected.
  - Imports are atomic per version.
- **Consequences (Trade-offs)**:
  - KSP adds a code-generation step to the build.
  - Each verse is stored twice (text and normalized text) plus a verse-ID index. The on-device database is estimated at 25 to 35 MB, not measured.
  - First launch parses about 70k rows. The time is measured in TASK-052.
  - Debug APKs built locally contain the licensed text.
  - Robolectric runs SDK 35, not targetSdk 36.
  - User tables designed now may need migrations when WI-017, WI-019 and WI-032 are designed.
- **Mitigation**:
  - The import time is measured on an API 26 emulator.
  - The timeouts are revised against that measurement, with your approval.
  - A local-only check parses the real files and validates verse order and uniqueness.
  - The release build fails without the files.
  - WI-036 requires your license confirmation before a Play upload.
- **Rejected Options**:
  - Prebuilt SQLite asset: the build would need a JDBC dependency and a schema copy that must stay in sync with Room.
  - Download on first launch: contradicts offline use and adr-006.
  - Two databases: more code for little gain before release.
  - Room 3.x: stable (3.0.3) on 2026-12-16, but it moves to the `androidx.room3` package and a driver-based API, and adr-003 and this design assume the 2.x API. Moving to it later is its own decision.
- **Traceability**: `FR-002`, `FR-005`, `FR-009`, `FR-011`, `FR-034`, `FR-038`, `WI-015`, `TASK-047`, `AC-FR002-01`, `AC-FR011-01`, `AC-FR038-02`, adr-003, adr-006, adr-009, adr-015, Q8, Q9, Q10, Q18
- **External Docs**: https://developer.android.com/jetpack/androidx/releases/room, https://github.com/google/ksp/releases, https://robolectric.org/, https://github.com/robolectric/robolectric/releases

### `adr-017`: Room schema v2: verse-range notes and exact-word highlights

- **Status**: Accepted
- **Proposed on**: 2026-12-17
- **Approved by**: gamug
- **Approved on**: 2026-12-17
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A

#### Context

Schema v1 (adr-016) keys `note` and `highlight` by one `verse_id`. The user decided that a note belongs to one verse range (DESIGN V-5) and that highlights cover exactly the selected words of one version, shown as whole verses in the other versions.

#### Decision

- `note`: `id`, `first_verse_id`, `last_verse_id`, `body`, `created_at`, `updated_at`; unique on the verse range.
- `highlight`: `id`, `version_code`, `first_verse_id`, `start_offset`, `last_verse_id`, `end_offset`, `text_hash` (SHA-256 of the highlighted words, no verse text), `color`, `note_id` (cascade on delete), `created_at`, `updated_at`.
- Offsets are UTF-16 units into the verbatim verse text of that version. When the fingerprint no longer matches (for example after a corrected CSV), the whole verses are shown.
- `bookmark` is unchanged.
- Migration 1 to 2 rebuilds `note` and `highlight` and copies every row. No destructive fallback.

#### Options considered

1. Exact words with a fingerprint and a whole-verse fallback (chosen).
2. Whole-verse highlights: rejected by the user.
3. Store the quoted words and re-anchor them: keeps licensed text in user rows and can match wrongly.
4. Map offsets across versions: not possible without an alignment of the texts.

#### Consequences

- Other versions, and changed texts, show whole verses.
- Verse numbering differences between versions can move a whole-verse mark.
- Traceability: FR-011, FR-012, adr-009, adr-016.

### `adr-019`: Index file format v1 for the int8 verse vectors

- **Status**: Accepted
- **Proposed on**: 2026-12-18
- **Approved by**: gamug
- **Approved on**: 2026-12-18
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**:
  - adr-004 requires one int8 index per Bible version, in memory-mapped files, with a metadata header (model ID, dimension, preprocessing version) that the app checks. Its title says "in-memory vector scan". This ADR reads that as "scanned in the app process with no vector database", which is what its decision says. It is a clarification of adr-004, not a change, and adr-004 is not edited.
  - The RSK-001 spike (`docs/spikes/rsk-001-search-latency.md`) recommends memory-mapped access. Its benchmark used a throwaway layout with no header, no verse list and no stored scales.
  - Reina Valera Gómez 2004 and Reina Valera 1909 have 31102 verses each. Reina Valera 1858 has 7957 verses, all in the New Testament (adr-016). Each index therefore carries its own verse list in row order.
  - The model is pinned by adr-012 (repository, revision, file SHA-256). The tokenizer is the Kotlin tokenizer in `core` (adr-005, adr-013). The e5 prefixes are `passage: ` and `query: `.
  - Gómez 2004 ships in the base module. The 1909 and 1858 vectors are downloaded (adr-006, FR-045). AC-FR045-02 requires an index with a mismatched header to be rejected.
  - The reference phone uses 4096-byte pages. Android 15 and later devices may use 16 KB pages (RSK-014).
  - Buscar uses no vectors (FR-049, amended 2026-12-18). Only Buscar en detalle and Pensamiento profundo read these indexes.
- **Decision Drivers**:
  - **Business goal**: Semantic search never runs on vectors from another model or preprocessing, and a damaged download is never used.
  - **Technical constraint**: `core` is pure Kotlin/JVM with no dependencies. The vector block must be usable as a read-only `ByteBuffer` view for `BufferInt8Vectors` with no copy. Every multi-byte value has a fixed byte order. The format must work from a mapped file whose start is not page-aligned (an uncompressed APK asset).
  - **Quality attribute**: The build is deterministic. Load-time checks are cheap and complete. The format can evolve with explicit versions.
- **Considered Options**:
  1. One self-describing file: a fixed 4096-byte little-endian header, a packed int32 verse-ID table, float32 scales, and a 16384-byte-aligned int8 vector block, memory-mapped, with a SHA-256 of the payload in the header.
  2. A raw vector file plus a separate JSON metadata file.
  3. A container format (FlatBuffers, Protocol Buffers, or an SQLite blob).
  4. The same as option 1, but with verse IDs as three int32 values or as `b-c-v` strings.
- **Decision**: Adopt option 1, index format 1.0. Raw CSV text is embedded without normalization (user decision, 2026-12-18).
  - Byte order: little-endian for every multi-byte field. Readers set `ByteOrder.LITTLE_ENDIAN` explicitly. Int8 data has no byte order.
  - Header: exactly 4096 bytes at offset 0. Fields, as offset, type and meaning:
    - `0`, 8 bytes, magic: ASCII `EVZIDX` followed by CR LF (`45 56 5A 49 44 58 0D 0A`). The CR LF detects text-mode transfer damage.
    - `8`, uint16, format major: `1`.
    - `10`, uint16, format minor: `0`.
    - `12`, uint32, header size: `4096`.
    - `16`, uint32, flags: `0`.
    - `20`, uint32, dimension: `384` for the pinned model (allowed range 1 to 4096).
    - `24`, uint32, vector count: 1 to 100000.
    - `28`, uint16, quantization: `1` = symmetric int8, one float32 scale per vector, scale = max abs / 127, values clamped to -127..127 (`Int8Quantizer`).
    - `30`, uint16, preprocessing version: `1` (defined below).
    - `32`, uint16, normalization version: `0` = verse text as read from the CSV.
    - `34`, uint16, verse-ID encoding: `1` = packed int32.
    - `36`, 4 bytes, reserved, zero.
    - `40`, uint64, verse-ID table offset: `4096`.
    - `48`, uint64, scales offset: `4096 + 4 x count`.
    - `56`, uint64, vectors offset: `scalesOffset + 4 x count`, rounded up to a multiple of 16384.
    - `64`, uint64, file size: `vectorsOffset + count x dimension`. Nothing follows the vectors.
    - `72`, 32 bytes, payload SHA-256: the SHA-256 of bytes `[4096, file size)`, which includes the padding.
    - `104`, 32 bytes, model file SHA-256: the raw bytes of the adr-012 model file hash.
    - `136`, 128 bytes, model ID: UTF-8, zero-padded, `hotchpotch/vespa-onnx-intfloat-multilingual-e5-small@fae64dd042f95db0eaafb81a7ee69b23357a9095`.
    - `264`, 32 bytes, Bible version code: UTF-8, zero-padded, one of `rvg_2004`, `rv_1909`, `rv_1858`.
    - `296`, 32 bytes, passage prefix: UTF-8, zero-padded, `passage: `.
    - `328`, 32 bytes, query prefix: UTF-8, zero-padded, `query: `.
    - `360` to `4095`, reserved, zero.
  - String fields: the value is the bytes before the first zero byte, and every byte after it must be zero. A value may fill the whole field.
  - Verse-ID table: `count` int32 values, one per row in row order, packed as `book x 1000000 + chapter x 1000 + verse`. Book is 1 to 66 (adr-009), chapter and verse are 1 to 999. Values must be strictly increasing, which is the canonical book, chapter, verse order. Row `i` names the verse of vector `i`, so a search hit's row index maps to its verse ID.
  - Scales: `count` float32 values, finite and at least 0.
  - Vectors: `count x dimension` int8 values, row-major, starting at a 16384-byte boundary of the file. Padding bytes are zero. All offsets are relative to the file start, so a reader never assumes that the file itself starts on a page boundary.
  - Preprocessing version 1 means:
    - The text is the CSV verse text exactly as `BibleCsvReader` returns it, with no normalization.
    - The input is `passage: ` followed by the text.
    - It is tokenized by the `core` E5 tokenizer with the adr-012 tokenizer files, including its special tokens and truncation.
    - One sequence per run, with no padding. The int64 inputs are `input_ids`, `attention_mask` (all 1) and `token_type_ids` (all 0). The output is `last_hidden_state`.
    - The output is mean-pooled over the attention mask and L2-normalized (`MeanPooling`), then quantized as described above.
    - Queries use `query: ` and the same pipeline.
    - Any change to any of these steps, including a fix that changes the tokenizer's output, increments the preprocessing version and requires a rebuild.
  - Model identity: the repository and revision identify the model and tokenizer files, and the file SHA-256 identifies the exact ONNX file. The builder hashes the model file and refuses to build if the hash differs from adr-012. The app compares both fields with its pinned constants and does not hash the model at run time.
  - Integrity checks, and who checks what and when:
    - Build: the builder writes the payload SHA-256, reads the file back with full checks, and records the full-file SHA-256 and size in a `.vec.sha256` sidecar and in the CHANGELOG.
    - Download (WI-025): the downloader checks the full-file SHA-256 against the manifest, then runs the full reader check with payload verification, before the atomic move.
    - Load (WI-023): every load checks the header and the structure, not the payload hash. The payload is verified at download and after any copy. The bundled index is protected by the APK signature (user decision, 2026-12-18).
    - The payload hash does not cover the header. A damaged identity field fails the identity checks. Reserved bytes are not interpreted.
  - Rejection: the reader raises `IndexRejectedException` with exactly one reason. Every rejection keeps semantic search for that version off (AC-FR045-02). The checks run in this order:
    - `TRUNCATED`: fewer than 4096 bytes, or fewer bytes than the file size.
    - `BAD_MAGIC`.
    - `UNSUPPORTED_VERSION`: format major other than 1.
    - `BAD_HEADER`: header size other than 4096, flags not zero, unknown quantization or verse-ID encoding, count or dimension out of range, offsets or file size other than the canonical values, or a malformed string field.
    - `SIZE_MISMATCH`: bytes after the file size.
    - `PAYLOAD_HASH_MISMATCH`: only when verification is requested.
    - `MODEL_MISMATCH`: model ID or model SHA-256 differs.
    - `PREPROCESSING_MISMATCH`: preprocessing version, normalization version, or either prefix differs.
    - `DIMENSION_MISMATCH`.
    - `BIBLE_VERSION_MISMATCH`.
    - `BAD_VERSE_IDS`: an invalid packed value, or values not strictly increasing.
    - `BAD_SCALES`: a scale that is not finite or is negative.
  - Evolution: a reader rejects any unknown major version. A minor version may only give meaning to reserved bytes, never changes a 1.0 field and never sets flags. A reader of major 1 accepts any minor version and ignores fields it does not know. Anything else needs major 2 and a new ADR.
  - Access mode: memory-mapped read-only (RSK-001). The verse-ID table and the scales (4 x count bytes each) are copied to the heap. The vector block stays a mapped `ByteBuffer` view.
  - Sizes: 31102 verses give 12205312 bytes (the vector block starts at 262144). 7957 verses give 3137408 bytes (the vector block starts at 81920).
- **Consequences (Positive)**: One file per version that describes itself, so it cannot drift from separate metadata. A cheap load check. No copy of the vectors. No new dependency in `core`. A deterministic writer. Reina Valera 1858's partial canon is handled by its own verse table.
- **Consequences (Trade-offs)**:
  - Up to 16 KB of padding and 4 KB of header per file. A full version is 9232 bytes larger than the RSK-018 stand-in (12196080 bytes).
  - The header is not hashed inside the file.
  - A model or preprocessing change requires rebuilding and re-hosting every index.
  - Raw text means spelling variants of old versions are not folded; WI-026 measures the quality and a later preprocessing version can change it (RSK-003).
- **Mitigation**: The full-file SHA-256 is checked at download. The writer has golden-byte tests. Each rejection has its own test. A determinism test rebuilds a fixture (RSK-004).
- **Rejected Options**:
  - Separate JSON metadata: two files that must stay in step, and a non-atomic download.
  - Container formats: they add a dependency or a parser, or they lose the direct mapped view.
  - Three-int or string verse IDs: three times larger or more, with parsing cost and no benefit.
- **Traceability**: `FR-013`, `FR-045`, `AC-FR045-02`, `AC-FR013-07`, `TASK-072`, `TASK-073`, `TASK-074`, `TASK-075`
- **External Docs**: adr-004 (clarified), adr-005, adr-006, adr-009, adr-012, adr-013; `docs/spikes/rsk-001-search-latency.md`, `docs/spikes/rsk-018-play-size.md`; risks `RSK-001`, `RSK-003`, `RSK-004`, `RSK-014`, `RSK-018`

### `adr-020`: Replace multilingual-e5-small with multilingual-e5-base (int8) for on-device semantic search, without a rerank step

- **Status**: Accepted
- **Proposed on**: 2026-12-21
- **Approved by**: gamug
- **Approved on**: 2026-12-21
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: adr-004, adr-012
- **Superseded By**: N/A
- **Context**: With `multilingual-e5-small` the search-quality threshold of AC-FR013-02 is not met: semantic search puts a correct passage in the top 5 for 52.5% to 60.6% of the approved queries (WI-026). A larger model and a cross-encoder rerank step were measured for quality on the developer machine and for time and memory on the reference phone (`docs/evaluation/search-quality.md`).
- **Decision Drivers**:
  - **Business goal**: Find the right passage from an idea more often, with no network.
  - **Technical constraint**: On device with ONNX Runtime; the Kotlin tokenizer; the Google Play base module limit.
  - **Quality attribute**: Better top-5 relevance while search stays within 2 seconds.
- **Considered Options**:
  1. `multilingual-e5-base` int8, semantic search with no rerank step
  2. `multilingual-e5-small` plus a cross-encoder rerank of 20 or 50 candidates
  3. `multilingual-e5-base` plus the rerank step
  4. Keep `multilingual-e5-small` and lower the quality threshold
- **Decision**: Adopt option 1.
  - Embed the query on the device with `multilingual-e5-base` (int8, 768 dimensions) through ONNX Runtime and the Kotlin tokenizer. Keep one int8 index per Bible version in memory-mapped files and scan it with cosine similarity. Each index file carries a metadata header (model ID, dimension, preprocessing version) that the app checks. No rerank step is added.
  - Model repository: `Xenova/multilingual-e5-base` on Hugging Face, revision `1ec9243030a27d1a115d5c340572074c125b58b2`, an ONNX export of `intfloat/multilingual-e5-base` (MIT license; the export repository declares no license of its own).
  - Model file: `onnx/model_quantized.onnx`, 278647662 bytes, SHA-256 `df7a9a29309e3ad491e1783adf8baee710262cc06079c7cbab63c630277fac94`.
  - Tokenizer and config files at the same revision:
    - `tokenizer.json`, 17082660 bytes, SHA-256 `62c24cdc13d4c9952d63718d6c9fa4c287974249e16b7ade6d5a85e7bbb75626`
    - `sentencepiece.bpe.model`, 5069051 bytes, SHA-256 `cfc8146abe2a0488e9e2a0c56de7952f7c11ab059eca145a0a727afce0db2865`
    - `special_tokens_map.json`, 280 bytes, SHA-256 `06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f`
    - `tokenizer_config.json`, 418 bytes, SHA-256 `efb5c0d09722e5fe59a462cd2a9976ee216d55b037597d997cd3fe833216da15`
    - `config.json`, 686 bytes, SHA-256 `4c27930e59106027abab56f7531c1fa6b14bbf31e8229ec36d68affa4e869bcd`
  - Libraries, unchanged from adr-012: `com.microsoft.onnxruntime:onnxruntime-android:1.32.0` (MIT), `androidx.test:runner:1.7.0` and `androidx.test.ext:junit:1.3.0`, pinned in `gradle/libs.versions.toml`.
  - The model files live in the git-ignored `/models/` folder. The file format of adr-019 and preprocessing version 1 are unchanged; the model identity and dimension that adr-019 takes from adr-012 now come from this ADR.
  - Model inputs: the base export declares only `input_ids` and `attention_mask` (`config.json` has `type_vocab_size` 1), while adr-019 and adr-012 list `token_type_ids` for the small model. The app and the index builder send only the two declared inputs. All token types are 0 in both models, so preprocessing version 1 and the vector meaning are unchanged.
  - Implementation waits for the constitution amendment that replaces `multilingual-e5-small` in "Search and Embeddings", and for planned tasks.
- **Consequences (Positive)**: A correct passage is in the top 5 for 65.0% to 72.7% of the queries, about 12 points more than the small model; warm search p95 on the reference phone goes from 61 ms to 70 ms at 2 threads; no second model and no rerank code.
- **Consequences (Trade-offs)**: The model grows from 118 MB to 279 MB and each full version's index from about 12 MB to 24 MB; peak memory in the benchmark rises from about 380-460 MB to about 590-700 MB; every index is rebuilt and uploaded again, and installed indexes of the old model are rejected; the export is third-party. The Play download size, a 4 GB device, the hybrid ranking with this model and Kotlin tokenizer parity with its `tokenizer.json` are not yet measured. The quality threshold of 100% is still not met.
- **Mitigation**: Before release, rerun the tokenizer parity, search latency (including a 4 GB device), Play size and search-quality checks with the new model. If the base module or the 4 GB device check fails, propose a new ADR (asset pack, or a return to the small model).
- **Rejected Options**: Small plus rerank: slower and on average less accurate than the base model alone. Base plus rerank: 4 to 5 more points, but p95 of about 0.8 s to 2 s at 2 threads, a further 119 MB, and Android killed the app once under memory pressure. Lowering the threshold only: leaves quality as it is (the threshold itself is still open).
- **Traceability**: `FR-013`, `FR-015`, `WI-026`, `TASK-091`, `AC-FR013-02`, `RSK-001`, `RSK-005`, `RSK-018`
- **External Docs**: https://huggingface.co/Xenova/multilingual-e5-base, https://huggingface.co/intfloat/multilingual-e5-base; `docs/evaluation/search-quality.md`

### `adr-021`: Add kotlinx.serialization and its Gradle plugin for the LLM provider adapters

- **Status**: Accepted
- **Proposed on**: 2026-12-27
- **Approved by**: gamug
- **Approved on**: 2026-12-27
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: adr-007 already decides to call LLM providers with OkHttp and kotlinx.serialization, but the library and its compiler plugin are not in the project yet (`gradle/libs.versions.toml` has OkHttp only). WI-027 needs them to build and read the JSON of the provider requests and answers.
- **Decision Drivers**:
  - **Business goal**: Let the Reader ask one question to any of four providers without writing four JSON parsers by hand.
  - **Technical constraint**: Kotlin 2.5.0 and Gradle lockfiles; no annotation processor beyond what exists; no network library change; all versions in `gradle/libs.versions.toml`.
  - **Quality attribute**: Typed, tested request and response shapes, with unknown JSON fields ignored so a provider adding a field does not break the app.
- **Considered Options**:
  1. kotlinx.serialization (JSON) with its Kotlin compiler plugin
  2. The hand-written JSON reader of `core` (`JsonReader`), extended for the provider answers
  3. Moshi or Gson (reflection or code generation)
- **Decision**: Adopt option 1.
  - Library: `org.jetbrains.kotlinx:kotlinx-serialization-json` 1.13.0, Apache 2.0, the latest stable release on Maven Central on 2026-12-27.
  - Gradle plugin: `org.jetbrains.kotlin.plugin.serialization` 2.5.0, the same version as the Kotlin plugin in the catalog (adr-013: the Kotlin plugins stay on one version). Apache 2.0.
  - Both go in `gradle/libs.versions.toml` and the lockfiles (TASK-093). The JSON is configured to ignore unknown keys and never to encode defaults that carry a key.
  - Only the provider code (the `domain` interface models and the adapters) uses it; `core` keeps its own reader for the tokenizer files, and no existing code changes.
  - The app build is checked after the change: the lockfiles, `./gradlew dependencies`, and the full gate. If 1.13.0 and Kotlin 2.5.0 do not build together, the next lower stable version is used and this ADR is amended.
- **Consequences (Positive)**: Typed models and tests for the four request and answer formats; one JSON configuration for all adapters; adding a provider needs no new parser. The library is first-party Kotlin (JetBrains) and has no reflection at run time.
- **Consequences (Trade-offs)**: A new compiler plugin and one runtime dependency (about 1 MB before shrinking) in the app; a small increase of the build time; the lockfiles change.
- **Mitigation**: The plugin uses the Kotlin version of the catalog, so a Kotlin upgrade updates both. Contract tests with recorded answers (WI-027) catch provider format changes; unknown keys are ignored.
- **Rejected Options**: Extending `JsonReader`: no typed encoding and every new field is more hand-written code to test. Moshi or Gson: reflection or an annotation processor (KSP or kapt) for a small gain, against the adr-007 decision.
- **Traceability**: `FR-021`, `FR-023`, `FR-024`, `FR-025`, `UC-005`, `UC-006`, `WI-027`, `TASK-092`, `TASK-093`, `adr-007`, `adr-013`
- **External Docs**: https://github.com/Kotlin/kotlinx.serialization, https://kotlinlang.org/docs/serialization.html, https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml

### `adr-022`: Upgrade the SDD template to v2.0.1 and replace the staged workflow with agent tiers

- **Status**: Accepted
- **Proposed on**: 2026-12-27
- **Approved by**: gamug
- **Approved on**: 2026-12-27
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: `adr-011`
- **Superseded By**: N/A
- **Context**: The project was initialized with template v1 and amended to constitution 2.0.0, including its own staged workflow (adr-011). Template v2.0.1 redefines guarantees on approvals, delivery, reviews, long processes, agent roles and interface design, and adds a CI check of the SDD files (`validate_sdd.py`).
- **Decision Drivers**:
  - **Business goal**: Traceable changes, at a controlled cost, that the user can overturn.
  - **Technical constraint**: The constitution is rendered from `config.yaml` and the skill's template; v2 has new required keys.
  - **Quality attribute**: The state of Work Items and page approvals is checked by CI, not by memory.
- **Considered Options**:
  1. Upgrade to v2.0.1 with agent tiers and the Interface design section on
  2. Upgrade with agent tiers off and keep adr-011 as a local template edit
  3. Stay on v1
- **Decision**: Option 1, by the user's answers of 2026-12-27. The constitution becomes 3.0.0 (MAJOR). Agent tiers replace the stages of adr-011: cheap = haiku, medium = sonnet, strong = opus. The interface section is on, and the existing pages in `docs/design` are kept. At least 2 review rounds on every pull request (`review.min_rounds` = 2). The commit and pull request trailers are empty. `long_running.progress_library` is `none` as the user answered; the index builder takes several minutes and has no resume, so its next change must add progress and resume or the answer must be revisited. `validate_sdd.py tracking` and `design` run in CI. One local template edit stays: the shared source and test folders in the Source line.
- **Consequences (Positive)**: Only the user's own answer approves an ADR; choices the documents do not state are listed in each pull request; finished work has one checked record; reviews have a separate role; models can change without an amendment.
- **Consequences (Trade-offs)**: A planning pull request per Work Item and at least two review rounds each; every upload needs approval; screens changed by later Work Items need v2 screen views and a new approval; the savings of the tiers are not measured; the staged workflow's rule that a one-line fix may skip Design is gone.
- **Mitigation**: Cost lines in each pull request; Work Items already in progress finish without tiers and interface rules; the pre-commit gate stays in the hooks and CI; the preservation list of the project's own rules is recorded in this ADR before it is accepted.
- **Preservation list**: Every project rule below keeps a home after the upgrade.
  - **Kept in `config.yaml` keys that the constitution renders, unchanged**: the six domain sections, the eight known constraints, the approval list (dependency, architecture or ADR, data or schema, CI, hooks or secrets), no force-push and no hard reset or discarding of changes without approval, the instruction-file rules, leaving the tree on the pushed pull request branch, no direct commits to `master`, unrelated work in its own pull request, the commands, hooks, gitleaks and lockfile rules, the Spanish naming map, and the amendment log in `.sdd/CHANGELOG.md`. The six quality gates stay in their order, and the two SDD gates are appended.
  - **Kept as a local edit of the template**: the shared `core` source and test folders in the Source line of `skills/sdd-init/memory/constitution.md`, guarded by `tests/test_local_template_edits.py`.
  - **Kept outside the template**: the discovery sample check and the Markdown format test in CI, the hook self-test, the lockfile check, SHA-pinned actions, the Dependabot rule that Gradle updates need an ADR, the 16 KB alignment and tokenizer oracle tests, the rule that `.env` is never read and `HF_TOKEN` is for uploads only (each upload now needs its own approval), the paused TASK-119 note, the device checklist for each interface pull request, phone tests once at the end of a Work Item, and the uppercase decision comment.
  - **Carried into the new agent files**: the reader cites `path:line`, the designer names the files it re-reads, and the developer stops and reports a gap instead of redesigning.
  - **Exception to "invented data"**: short public-domain Reina Valera excerpts stay allowed in fixtures and design pages, because the tokenizer and search tests need real spelling. This is recorded in `project_structure.tests` and was approved by gamug on 2026-12-27.
  - **Lost or weakened, accepted by gamug on 2026-12-27**: (1) "a typo, comment or one-line fix may skip Design": now only a `Trivial` task skips the Manager, and it still gets two review rounds; (2) changing models or agent files was a constitution amendment, and now needs only the user's decision; (3) the explicit Verify stage is no longer a constitution stage, and the gate stays in the hooks and in CI; (4) the `Action` texts of finished tasks leave `.sdd/TASKS.md` and stay in Git history.
  - **Known conflicts to resolve in later Work Items**: `long_running.progress_library` is `none` as the user answered, but the index builder takes several minutes, shows only a count and has no resume, so its next change must add progress and resume or the answer must be revisited; `docs/DESIGN.md` cites line numbers of `.sdd/` files that become stale.
- **Rejected Options**: Option 2: two overlapping workflows and a larger local difference from the template. Option 3: no check of the SDD files and no further template updates.
- **Traceability**: `FR-001`, `WI-042`, `TASK-147`, `AC-FR001-03`, `AC-FR001-06`, `adr-011`
- **External Docs**: https://github.com/gamug/sdd-template/releases/tag/v2.0.1, template commit 14f19e95efc52c8d2fba8c5aa64d46aaed8942c9

### `adr-023`: Store the Reader's API keys encrypted with the Android Keystore and inject the default key at release build time

- **Status**: Accepted
- **Proposed on**: 2026-12-27
- **Approved by**: gamug
- **Approved on**: 2026-12-27
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: FR-024 lets the Reader use an included key or their own key for each AI provider, and FR-025 forbids a key in logs, errors or the chat. The provider adapters of WI-027 take a `Secret` and put it only in a header. Nothing stores keys yet, no default key reaches the app, and `RedactingLogger` knows no secret. The security boundary and secrets handling need an ADR (Q14, Q15). The risk RSK-009 (an included key can be extracted from a release app) is accepted in `docs/PRODUCT.md`.
- **Decision Drivers**:
  - **Business goal**: The Reader can try the AI chat with no setup (included key) or use their own key without it leaving the phone.
  - **Technical constraint**: No new dependency; no Room schema change; domain code imports no Android class; the manifest already excludes the app from backup; `HF_TOKEN` and `.env` are never read by the app or the build.
  - **Quality attribute**: A key is never in the database, a log, an error message, the chat or the repository in plain text; a failed save keeps the previous key; a build that would ship without a working included key does not complete.
- **Considered Options**:
  1. Android Keystore AES-256-GCM through `javax.crypto`, ciphertext in rows of the existing `setting` table, one key per provider, default key from `LLM_API_KEY` for release builds only
  2. Google Tink with a Keystore master key
  3. Ciphertext in a new Room table, or in a private file per provider
  4. One key field for all providers
  5. The default key also in debug builds, or from a git-ignored properties file
- **Decision**: Option 1, by the user's answers of 2026-12-27 (accepted by the user on 2026-12-27).
  - **Encryption (Q14)**: AES-256-GCM without padding, a new IV for each encryption, and the provider code as associated data, so a row copied to another provider does not decrypt. The stored text is `1:` and the Base64 of the IV and the ciphertext. One Keystore key, alias `evangeliza.api_keys.v1`, serves every provider; it needs no user authentication; its creation is serialized with one lock; decryption never creates a key. The cipher is a `domain` interface (`SecretCipher`) and the Keystore code sits in `data/keys`.
  - **Storage**: rows `ai.user_key.<provider code>` of the existing `setting` table hold ciphertext only; the key is encrypted first and written in one statement, so a failed save keeps the previous key. There is no schema change or migration.
  - **Scope (X-15)**: one key per provider, so a key is never sent to another company. A blank save removes the stored key and the default applies.
  - **Unreadable key**: a stored key that cannot be decrypted is kept, is never replaced by the included key, and makes the request fail with the authentication error that leads to Ajustes > IA.
  - **Default key (Q15)**: `BuildConfig.DEFAULT_LLM_KEY`, generated from the environment variable `LLM_API_KEY` for the release variant only and read through a Gradle provider when the release `BuildConfig` is generated. Debug and CI builds get an empty string even when the variable is set. The value is trimmed and must be printable ASCII without quote or backslash. A release build without a valid value stops with a message that names the variable and never its value. The included key belongs to the default provider only (X-16).
  - **Redaction**: `RedactingLogger` receives every key it has seen (the default key and each saved or resolved user key); guard tests keep the Android log, HTTP logging interceptors and `Secret.reveal()` inside an explicit list of places.
- **Consequences (Positive)**: No dependency or schema change; the encryption key never leaves the Keystore; the real AES-GCM code runs in JVM tests with an ordinary key; a release without an included key cannot be published by mistake.
- **Consequences (Trade-offs)**: The Keystore round trip can only be tested on an emulator or a device; every release build, including the Play bundle of TASK-119 and the measurement builds, needs `LLM_API_KEY` (an unpublished measurement build can use a dummy value); an included key can still be extracted from a release app (RSK-009); a Reader whose phone loses the Keystore key must enter their key again; enabling `buildConfig` is a build change.
- **Mitigation**: The included key is capped at the provider and rotated each release (TASK-117); the user caps it before the TASK-119 upload; the gate does not generate the release `BuildConfig` and is proved so in TASK-096; leftover rows hold only ciphertext and can be ignored on rollback.
- **Rejected Options**: Tink: a new dependency for a few short strings. A new Room table: schema version 3 and a migration for no gain over the `setting` table. A private file: a second storage mechanism with its own atomic-write code. One key for all providers: it sends a key to the wrong company when the provider changes and the approved screen S-21 would need a new approval. A debug default key: it puts the key in APKs that are copied around. A properties file: a second plain-text copy of the key on disk. An empty key with a warning for a release build: a warning is easy to miss.
- **Traceability**: `FR-024`, `FR-025`, `UC-006`, `RSK-008`, `RSK-009`, `WI-028`, `TASK-096`, `TASK-097`, `TASK-098`, `adr-007`, `adr-021`
- **External Docs**: https://developer.android.com/privacy-and-security/keystore, https://developer.android.com/reference/javax/crypto/Cipher

### `adr-024`: Limit what Buscar en detalle sends to the AI provider, with no automatic retry

- **Status**: Accepted
- **Proposed on**: 2026-12-30
- **Approved by**: gamug
- **Approved on**: 2026-12-30
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Buscar en detalle is the first mode that sends the Reader's words to an outside service. The constitution limits data sent to an outside service to what an Accepted ADR lists for it, and lets only the question and the retrieved verse text go to the chosen provider. adr-007 chose the providers and adr-008 the verse tags, but no ADR lists the content of a request. The constitution also asks for circuit breakers and bounded retries with exponential backoff on network calls, while FR-049 allows at most 4 provider calls per question. The requests are built and tested (WI-029, TASK-185), and the mode stays off until TASK-107.
- **Decision Drivers**:
  - **Business goal**: The Reader knows what leaves the phone before asking, and one question has a known highest cost.
  - **Technical constraint**: At most 4 provider calls and 60 seconds per question (FR-049, AC-FR049-02); the same content for the four providers.
  - **Quality attribute**: Privacy: one builder decides the content, and tests compare each whole request, so an extra field fails.
- **Considered Options**:
  1. Send only the approved instructions, the question and the tagged verses, with no automatic retry
  2. The same data, with automatic retries and exponential backoff
  3. Also send earlier messages of the chat, so the Reader can ask follow-up questions
- **Decision**: Option 1. It covers Buscar en detalle only. Any other feature that sends data to a provider needs its own ADR.
  - **Recipient**: only the provider chosen in Ajustes > IA (DeepSeek, OpenAI, Google Gemini or Anthropic Claude), at the address in the preset table of adr-007, over HTTPS. Redirects are not followed.
  - **Expansion request (1 to 3 per question)**: the approved query-expansion instructions and the question. Rounds 2 and 3 repeat the same approved text and add one approved line that asks for other words. It holds no verse. The queries the provider returns run only on the phone and are not sent back.
  - **Synthesis request (at most 1 per question)**: the approved Análisis bíblico instructions, the question, and the verses, each with its tag such as `[v:49-2-8]`. The verses are at most 20 found ones, each with up to 2 verses before and 2 after it in its chapter, and at most 20 named in the question. The verse block is limited to 18,000 characters, counted as one line per verse (tag, space, text and line break); the blank lines between passages are not counted, so the block can exceed 18,000 by up to one character per gap. The text comes from the version being read.
  - **Question**: as the Reader typed it, with each line trimmed, empty lines dropped and the lines joined by one space. The app does not filter it. The approved instructions are app text, not user data, so the privacy rule does not cover them; the question and the verse text are the only user-related content.
  - **Technical fields**: the model name, the system and user messages (a top-level `system` field for Claude), `stream` set to false (DeepSeek, OpenAI and Gemini) or `max_tokens` (Claude), the API version header (Claude), the standard HTTP headers, and the `User-Agent` header. The `User-Agent` carries the app's own name `Evangeliza`, with no version and no device data. The constitution asks for a generic client name, and this ADR lists the app name as the exception, decided by the user on 2026-12-30.
  - **Key**: the Reader's own key or the included key (adr-023) goes only in the authentication header, only to its own provider. It is never in the content, a log or an error message.
  - **Not sent**: earlier messages or answers, notes, highlights, bookmarks, history, settings, the name or code of the Bible version, and any name, email, or user or device identifier. No cookies are kept.
  - **When nothing is sent**: the local search cannot run, the key is missing or unreadable, or the notice state is not known yet. When no verse is found, the question was already sent for expansion, but no synthesis request is made.
  - **Notice**: "Antes de preguntar" is shown in every AI mode before the first question, and says that the question and the verses found go to the chosen provider. Entendido or the first AI question acknowledges it once, in the setting `onboarding.ai_notice`. If the setting cannot be read, the notice shows again. The same information stays in Ajustes > IA.
  - **Logs**: only codes, counts and times, never the question, the queries, the verses, the answer or the key.
  - **Exception to the retry rule**: provider calls of this mode have no automatic retry, no backoff and no circuit breaker, as an exception to the constitution's rule for network calls that the user chose on 2026-12-30. A failed call ends the run and shows its reason. Reintentar is the Reader's action and starts a new run with the same limits. Calls start only when the Reader sends or retries, and one run makes at most 4, so there is no repeated calling to stop. The other limits stay: 60 seconds per call and per run, counted from the end of the first local search, with the expansion rounds ended by 40 seconds.
- **Consequences (Positive)**: The data sent has one approved list and one place in the code; a failure never multiplies cost or quota; the Reader decides whether to ask again; the constitution text does not change.
- **Consequences (Trade-offs)**: A short network or provider failure is shown to the Reader instead of being hidden by a retry; each Reintentar can make up to 4 more calls; follow-up questions have no memory of the chat; personal details the Reader types in a question are sent; the provider sees the phone's IP address and handles the data under its own terms.
- **Mitigation**: The notice before the first question and the text in Ajustes > IA; tests that compare the whole text of each request and count the calls; a clear reason and Reintentar for every failure (TASK-107); a change to the data listed here needs the user's approval first.
- **Rejected Options**: Option 2: it breaks the limit of 4 calls, uses up the 60 seconds and spends the Reader's quota without asking. Option 3: it sends more personal data than the constitution allows and would need an amendment.
- **Traceability**: `FR-014`, `FR-018`, `FR-021`, `FR-022`, `FR-025`, `FR-049`, `AC-FR014-03`, `AC-FR018-01`, `AC-FR049-02`, `WI-029`, `WI-031`, `TASK-185`, `TASK-190`, `TASK-107`, `adr-007`, `adr-008`, `adr-023`
- **External Docs**: N/A

### `adr-025`: Room schema v3: saved chats keep their mode, and answers keep only the references they name

- **Status**: Accepted
- **Proposed on**: 2026-12-31
- **Approved by**: gamug
- **Approved on**: 2026-12-31
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**: Schema v1 (adr-016) created `conversation`, `message` and `message_verse` before the chat was designed, and nothing writes them yet. The approved design stores the mode of each chat (U-3, U-15). A reopened reply also needs its Bible version and whether it was cut. adr-016 keeps every verse sent with a question, up to about 120 per answer.
- **Decision Drivers**:
  - **Business goal**: The Reader finds a chat again as it was, and controls and deletes it (FR-034, FR-035).
  - **Technical constraint**: No licensed verse text in user rows (adr-017); every citation is checked against verses that were sent (adr-008); data is migrated, never wiped (adr-016).
  - **Quality attribute**: Deletion ends in under 1 second; an unknown value never makes a chat unreadable.
- **Considered Options**:
  1. Three added columns, the raw answer, and only the verse ids that the tags of the answer name
  2. The same columns with every sent verse id
  3. The rendered answer with its verse text
- **Decision**: Option 1.
  - `conversation.mode` TEXT NOT NULL DEFAULT 'buscar': `buscar`, `buscar_en_detalle` or `pensamiento_profundo`; the mode of the last saved message.
  - `message.version_code` TEXT, null for a question: the Bible version of the reply.
  - `message.truncated` INTEGER NOT NULL DEFAULT 0: the provider cut the answer, or the result list was cut at the maximum.
  - `message.role`: `user`, `assistant`, and the new `results` (Buscar cards) and `empty` (a reply without verses). A reader skips a role it does not know and logs it.
  - `message.content`: the question as typed; the raw answer with its tags; `words` or `reference` for `results`; `no_results`, `too_many_words` or `no_verses` for `empty`.
  - `message.position`: the order in the chat; gaps are allowed.
  - `message_verse`: for an answer, the distinct sent verses that the tags of the answer name (the primary key is `(message_id, verse_id)`, so a verse cited twice is one row; the repeat stays in the raw answer text); for `results`, the verses shown. This narrows adr-016, which kept all the sent verses. Checking the raw answer again against this set, with the stored `truncated` flag, gives the same citations and the same number of dropped ones, because a tag whose verse was not sent is dropped in both checks.
  - The verse text is read from the stored version when the chat opens. If that version is no longer available on the phone, the chat does not open: the Reader sees "No se pudo abrir el chat" with Reintentar and can delete the chat (the user's decision of 2026-12-31). No verse text of a Bible version, key, provider name or error is added to these rows. The raw answer is stored as the provider wrote it and as the Reader saw it, so words of a verse that the model wrote without a tag (RSK-004) are stored with it; the user accepted this on 2026-12-31. `message_verse.version_code` of adr-016 keeps the same value as `message.version_code` when a row is written.
  - Migration 2 to 3 adds the columns with `ALTER TABLE`. No table is rebuilt and no row is lost.
- **Consequences (Positive)**: No licensed text in chats; few rows per answer; citations are checked again on every opening.
- **Consequences (Trade-offs)**: The sent verses that the answer did not name cannot be recovered; a corrected Bible text shows in old chats; chats are not encrypted beyond Android's own app storage.
- **Mitigation**: A test compares both checks on every citation-integrity fixture, repeated verses and truncated tails included; backup stays off in the manifest.
- **Rejected Options**: Option 2: many more rows and slower deletion for the same screen. Option 3: it keeps licensed text in user rows, which adr-017 rejected.
- **Traceability**: `FR-034`, `FR-035`, `AC-FR034-01`, `AC-FR034-02`, `AC-FR035-01`, `AC-FR035-02`, `AC-FR035-03`, `WI-032`, `TASK-109`, `TASK-193`, `TASK-110`, `TASK-194`, `TASK-195`, `adr-008`, `adr-016`, `adr-017`, `adr-024`
- **External Docs**: N/A

### `adr-026`: Keep the Bible knowledge graph in a read-only SQLite file and a node-vector file, downloaded on demand

- **Status**: Accepted
- **Proposed on**: 2027-01-01
- **Approved by**: gamug
- **Approved on**: 2027-01-01
- **Rejected by**: N/A
- **Rejected on**: N/A
- **Rejection reason**: N/A
- **Deprecated by**: N/A
- **Deprecated on**: N/A
- **Deprecation reason**: N/A
- **Supersedes**: N/A
- **Superseded By**: N/A
- **Context**:
  - `Pensamiento profundo` is a Kotlin port of the owner's tested Python agent (repository `gamug/bible-ontology`, commit `0ed5fbb`, called P here). It needs P's graph and P's semantic search on the phone, with no network during a query (FR-050, AC-FR050-01).
  - P keeps the graph in a SQLite index of 542 MB. It repeats the full address (IRI) of every node and the name of the source file in each row. P keeps its vectors in four Parquet files.
  - P sorts by IRI in every query, and most of its queries have a `LIMIT`. A different order of tied rows would choose different verses, so the order of the rows is part of the result.
  - P's vectors came from `model_int8.onnx` (SHA-256 `9ddfd8b4…`) of `Xenova/multilingual-e5-base` at revision `1ec92430…`, as P's `retrieval_vectors.py` pins it. The app uses another file of that repository and revision, `model_quantized.onnx` (`df7a9a29…`, adr-020). P also scales its int8 values per dimension over all the rows, and the app scales per vector (adr-019).
  - TASK-134 checked the licences and the verse numbers. The user's answers of 2027-01-01 are in section 6 of its report (`.sdd/PLAN.md`, WI-040).
  - The identifier adr-018 was named in earlier plans for this decision and was never written. This ADR takes its place.
- **Decision Drivers**:
  - **Business goal**: The Reader gets the results of the tested agent, and only a Reader who wants this mode downloads its files.
  - **Technical constraint**: The same order of rows as P; the SQLite of Android 8.0 (API 26); no new library; no token in the app; no Bible text in the files.
  - **Quality attribute**: A damaged or mixed download is never used, and its failure stays inside this mode. A published format changes only with an explicit version.
- **Considered Options**:
  1. A read-only SQLite file with integer ids, plus one node-vector file, downloaded on demand
  2. New tables in the Room database (a new Room schema version)
  3. P's index file as it is
  4. Option 1 with P's vectors instead of new ones
  5. Option 1 with recursive SQL for the graph walk
  6. Option 1 with a full-text (FTS) table of names
  7. Option 1 with the files inside the APK or the Play bundle
- **Decision**: Option 1. A release is two files, `graph.sqlite` and `nodes.vec`, and the app knows them through a manifest in its assets.
  - **1. `graph.sqlite`, schema 1.0.** The platform SQLite opens it read-only, outside Room. It uses no `STRICT` table, window function or generated column, because we believe that Android 8.0 (API 26) has SQLite 3.18. That version is not verified until TASK-136 runs the store on API 26. It is not left in WAL mode, so reading it creates no other file.
    - `meta` (key, value): `schema_version`, `release`, `base_iri`, `sqlite_version` (the one that wrote the file) and `sources` (the ones included), which are required; also the SHA-256 of each input and the counts of rows kept and dropped. It holds no date or time of the build.
    - `node` (id, kind, tail): everything that is not a passage, including the description nodes and the 94 ontology terms, because the vectors name them. Kind is the part of the IRI after `/id/`, and `term` for an ontology term. The IRI is rebuilt from the base IRI, the kind and the tail; the IRI of an ontology term is the base IRI, `ns#` and the tail.
    - `passage` (id, from_ordinal, to_ordinal): an ordinal is `book x 1000000 + chapter x 1000 + verse` in the English numbering. The IRI is rebuilt from the two ordinals. An end verse of 999 means a whole chapter only when the start verse is 1; any other combination stops the export.
    - `label` (node, text, folded): the English label and its folded form, which is P's fold computed at build time. The app folds only what it searches for.
    - `claim` (id, predicate, subject, object, votes, score, source): a statement of a source. An alignment claim is the one with the predicate `alignsTo`.
    - `backing` (claim, passage): the passages that support a claim.
    - `edge` (subject, predicate, object): the direct links between nodes.
    - `name_match` (subject, target, method, ambiguous, candidate_count, source): a TIPNR name and a Nave's topic that the rules matched.
    - `location` (node, latitude, longitude, confidence, tipnr_tag, source).
    - `place_match` (place, claims, source) and `place_match_location` (place, location): the geocoded places matched to a TIPNR place, with P's limit of 5 already applied.
    - `describes` (description, node): the node that a description is about. It is a link with no text.
    - `source` (id, iri, label, licence, attribution, url): the credits. The licence words are those approved in TASK-134, not those of P where they differ.
    - Opening: the store rejects the file with exactly one reason. The checks run in this order:
      - `CANNOT_OPEN`: the file is missing, is not SQLite, or gives an SQLite error while these checks run.
      - `UNSUPPORTED_SCHEMA`: `schema_version` is missing, is not `major.minor`, or has a major other than 1.
      - `MISSING_META`: another required key is missing or empty.
      - `RELEASE_MISMATCH`: `release` is not the name of the folder.
      - `MISSING_TABLE`: a table of schema 1.0 is missing.
  - **2. Order contract.** It is part of schema 1.0.
    - Nodes and passages share one range of ids, 1 to N, given in ascending order of their full IRI, compared as UTF-8 bytes. This is the order of Python and of SQLite's `BINARY`. Claims have their own range, by claim IRI, and sources have theirs. So `ORDER BY id` gives the same order as P's `ORDER BY iri`, and a dropped row does not change the order of the others.
    - Predicates are fixed codes in the order of their names: 1 `alignsTo`, 2 `ancestorOf`, 3 `childOf`, 4 `crossReference`, 5 `descendantOf`, 6 `hasForm`, 7 `hasLocation`, 8 `hasSubtopic`, 9 `memberOfTribe`, 10 `occursIn`, 11 `parentOf`, 12 `parentTopic`, 13 `partnerOf`, 14 `relevantTo`, 15 `seeAlso`, 16 `siblingOf`, 17 `topicPassage`. So `ORDER BY predicate` also equals P's.
    - An id is valid only inside its release. It is never stored in user data.
  - **3. What is dropped.** Claim IRIs, markers, descent kinds and the shard of each row; the `crossReference` edges (their claims stay); the sibling, partner and see-also claims (their edges stay); and the name table of P's full-text index. The store holds no Bible text and no description text. 391 claims lose the mark that TIPNR puts on an uncertain or special link, so the store cannot tell the app that such a link is uncertain. Of the 4,432 see-also claims, 1,259 have no target and so no edge, and they are lost completely.
  - **4. `nodes.vec`, format 1.0.** One file with the same rules as adr-019: little-endian, a 4096-byte header, offsets from the start of the file, and the vectors from a multiple of 16384 bytes.
    - Rows: one per embedded node, in P's four classes. The current graph gives 52,051 rows: 15,505 `AiDescription`, 6,714 `SearchTopic`, 94 `TBox` and 29,738 `Topic`. The count is read from the header and is not part of the format, because the sources and the Nave's entry that is still to be replaced can change it. The limit is 100,000 rows.
    - Blocks: node ids (int32), scales (float32), and 768 int8 values per row, quantized as in adr-019.
    - Row order: by class in the order above, then by node id. Ids rise strictly inside a class. Each class is searched on its own and equal scores keep the lower row first, which is P's rule.
    - Header, offsets 0 to 72 as in adr-019, with these differences: the magic is `EVZNOD` followed by CR LF; offset 34 (uint16) is the number of classes, 4; offset 40 (uint64) is the offset of the node-id table.
    - Header, other fields: `72`, 32 bytes, SHA-256 of the payload; `104`, 32 bytes, SHA-256 of the model file; `136`, 128 bytes, model ID with its revision; `264`, 32 bytes, **SHA-256 of `graph.sqlite`**, as raw bytes; `296`, 32 bytes, passage prefix; `328`, 32 bytes, query prefix; `360`, four entries of 16 bytes: class code (1 to 4, in the order above), first row, row count and zero, each uint32. The rest, up to 4095, is zero.
    - Preprocessing version 1 of adr-019 and the model of adr-020, over the text that P embeds for each node. `index-builder` makes the vectors with the app's own tokenizer and encoder.
    - The description texts and the texts of the ontology terms are not in `graph.sqlite`, so the exporter also writes `indexes/graph/node-texts.jsonl`, with the id, class and text of each row, and `index-builder` reads it. It is a build file: it is never committed, uploaded or put in the app. `/indexes/` is already ignored by Git. Another path would need a new `.gitignore` entry, which the user must approve.
    - The file is memory-mapped read-only. Only the ids and the scales are copied to the heap, about 0.4 MB.
    - Rejection: the reader rejects the file with exactly one reason, as adr-019 does. The checks run in this order:
      - `TRUNCATED`: fewer than 4096 bytes, or fewer bytes than the file size in the header.
      - `BAD_MAGIC`.
      - `UNSUPPORTED_VERSION`: format major other than 1.
      - `BAD_HEADER`: header size other than 4096, flags not zero, unknown quantization, a class count other than 4, a row count outside 1 to 100,000, a dimension outside 1 to 4096, offsets or file size other than the canonical values, or a malformed string field.
      - `BAD_CLASSES`: class codes other than 1, 2, 3 and 4 in that order, a first row that is not the sum of the row counts before it, or row counts whose sum is not the row count of the header. A class may have 0 rows, for example when a source is left out.
      - `SIZE_MISMATCH`: bytes after the file size.
      - `PAYLOAD_HASH_MISMATCH`: only when verification is requested, which is at build and at install.
      - `MODEL_MISMATCH`: model ID or model SHA-256 differs.
      - `PREPROCESSING_MISMATCH`: preprocessing version, normalization version, or either prefix differs.
      - `DIMENSION_MISMATCH`: a dimension other than 768.
      - `GRAPH_MISMATCH`: the graph hash in the header is not the SHA-256 of `graph.sqlite`. It is checked at build and at install.
      - `BAD_NODE_IDS`: an id below 1, or ids that do not rise strictly inside a class.
      - `BAD_SCALES`: a scale that is not finite or is negative.
    - Reserved bytes are not interpreted.
    - Why not adr-019: its id table accepts only packed verse numbers, with books 1 to 66 and one rising list, and its header names a Bible version. A node id is neither, there are four lists, and there is no field for the graph that the ids belong to. Changing the meaning of those fields needs a new major version there, and the verse indexes would have to change for a use that is not theirs. The quantizer, the scan and the download are reused; the codec is new.
  - **5. Hosting and manifest.** The two files are in a public Hugging Face dataset. The app holds no token.
    - `assets/graph/manifest.properties` has the manifest format, the release name, the schema version, and the URL, bytes and SHA-256 of each file. It is the only source of download addresses. A URL names a commit of the dataset, never a branch.
    - The download is an HTTPS GET with a `Range` header and a generic `User-Agent` with no app name, which the user chose on 2027-01-01. The value is `Android`, chosen by the user on 2027-01-01, with no version or device data. It sends no question, identifier, key or cookie. The host, and the Hugging Face content network that a redirect may lead to, see the phone's IP address.
    - Open item: `VectorHttpClient.kt` (verse indexes) and `ProviderHttp.kt` (AI providers) still send `Evangeliza`. adr-024 allows that name for the providers of Buscar en detalle, and no ADR allows it for the verse indexes. Neither is changed here, and the graph download must not take the header of `VectorHttpClient.kt`.
    - A published release is not changed or deleted. Each upload needs the user's approval.
  - **6. Download and install.** The download starts on first use, and only after the Reader accepts it.
    - The resumable download of the verse indexes is reused, with its own folder and its own checks. SHA-256 is computed as a stream, because today's check reads the whole file into memory.
    - Files go to `filesDir/graph/<release>/`. Before use, the size and SHA-256 of both files must equal the manifest, the headers and the schema version must be supported, and the graph hash in `nodes.vec` must be that of `graph.sqlite`. Opening the files later runs the checks of points 1 and 4 without the three hash checks (file, payload and graph).
    - The file `current` names the release in use. It changes in one atomic step, and only after both files pass. Until then the earlier release, if there is one, stays in use (AC-FR050-06). The folder of the earlier release is deleted after the change.
    - A file that does not pass or does not open is discarded, and only `Pensamiento profundo` is turned off. Reading, Buscar and Buscar en detalle do not use these files.
  - **7. Exception to byte-identical output, approved by the user on 2027-01-01.** The constitution says: "a rerun on the same pinned inputs gives byte-identical output", and "An exception needs the user's approval and is recorded in `.sdd/PLAN.md` with the parts that may differ." The WI-040 section of the PLAN records this one.
    - Condition: another SQLite version writes `graph.sqlite`. SQLite puts its own version number in the file and may lay out the pages in another way. `meta` records the version in `sqlite_version`.
    - What may differ: the bytes of `graph.sqlite`, with the `sqlite_version` row, and one header field of `nodes.vec`, the 32 bytes at offset 264 that hold the SHA-256 of `graph.sqlite`. The sizes and hashes that the manifest gives for the two files follow from these.
    - What may not differ: every other row of `graph.sqlite`, the ids and their order, and every other byte of `nodes.vec`, vectors included.
    - With the same SQLite version there is no exception: tests rerun the exporter with another hash seed, folder and line-ending setting, and after a stop.
    - Another type of processor is not covered. It can round some vector values in another way, which the determinism check of the verse indexes allows within a tolerance. So the rerun test and the release build of `nodes.vec` use one computer.
  - **8. Sizes.** All are estimates until TASK-156 measures the real release.

    | Item | Estimate | Basis |
    |---|---|---|
    | `graph.sqlite` | 20 to 30 MB | A throwaway file with these tables, made from P's index on 2027-01-01, had 27.8 MB. A first naive build had 49.6 MB. |
    | `nodes.vec` | About 40.4 MB | 52,051 rows give 40,401,152 bytes with this layout |
    | Download | About 60 to 70 MB, or about 90 MB if the naive size holds | The sum of the two files |
    | Update | About twice the space for a short time | Both releases are on the phone until `current` changes |
    | Play bundle | Only the manifest, under 2 KB | RSK-018 does not grow |

    If `graph.sqlite` is over 30 MB or the download is over 90 MB, TASK-156 stops and asks the user before the upload.
  - **9. Decisions of TASK-134 that shape the files.**
    - The TIPNR descriptions, which an AI model wrote, are used only to find people and places. Their vectors and links are in the release, their text is not, and the app never shows them. The credits say so.
    - The six wrong references of Nave's (EXO 3:29, 1CH 22:27, 1CH 22:30, MRK 18:42, MRK 18:43, LUK 109:8) are dropped by the exporter, with their claims, and counted in its report. Nothing is guessed.
    - The graph keeps its English numbering. The app maps it to each Reina Valera version by identity plus a reviewed exception table in `core`, so a correction needs an app update and not a new graph. The other side of an alignment claim is never used to fetch a verse.
    - Table B (moved verse breaks) is applied only after a person checks it against an English Bible and the check is recorded.
    - The exporter takes a list of allowed sources. A source that is not on it leaves no claim, edge, label or credit, and the matches made from it go too. So a source whose licence is not confirmed can be left out without a new format. Leaving out Nave's removes its topics, their parent topics and see-also links, its name matches, 29,738 rows of `nodes.vec` and most theme routes.
  - **10. Evolution.** The app accepts one major version of the schema and of the vector format and rejects any other. A minor version may only add tables or columns, or give meaning to zero bytes, and an older app ignores them. A new or reordered predicate code, another order, or another meaning of a field needs a new major version and a new ADR.
  - **11. Relation to other ADRs.** None is replaced, and adr-005 is extended.
    - adr-005: this ADR extends it. adr-005 keeps Python only as a test oracle and a build fallback, and lists "no Python in the toolchain" as a benefit. From this ADR on, one more use is allowed: the graph exporter, a script that runs on the developer's computer with the standard library only. It makes no vector and has no tokenizer. Every vector, with those of `nodes.vec`, is still made in Kotlin by `index-builder`. The text of adr-005 is not edited.
    - adr-006: the same rule (public Hugging Face dataset, download on demand, no token), applied to a new kind of file. What ships in the install does not change.
    - adr-010: it stays in force for the topics, people and cross-references that the Reader browses (FR-036, FR-039, FR-041 to FR-044), with its Room tables and its names "Traducido por IA". This graph serves only `Pensamiento profundo`, keeps the English labels and is not in Room. If those features later read this file instead, that needs its own decision.
    - adr-019: unchanged, and still the only format of the verse indexes. `nodes.vec` copies its rules and is a separate format with its own magic.
    - adr-020: it gives the model, the 768 dimensions and the model hash. A change of model makes `nodes.vec` invalid, as it does the verse indexes, and needs a new release.
    - adr-024 covers Buscar en detalle only. What `Pensamiento profundo` sends to a provider is decided in a later ADR (provisionally adr-027), not here.
- **Consequences (Positive)**: The order of P is kept by construction, with small integer keys. The file is about twenty times smaller than P's index. The user's database is not touched, so there is no migration and a bad graph cannot harm notes or chats. A graph and vectors of different releases cannot be mixed. No new library. The install does not grow.
- **Consequences (Trade-offs)**:
  - The mode needs a download of about 60 to 70 MB, or about 90 MB if the naive size holds, and a host that we do not control.
  - A new graph needs an app update, because the manifest is in the app.
  - There is a second vector format to maintain, and a second copy of some data when adr-010 is built.
  - New vectors can change scores and top results against P.
  - Integer ids are not readable, so a person needs the rebuilt IRI to examine a row.
  - The time of range and label queries on a 4 GB phone is not measured yet.
  - Some checks of the sources are still open (TASK-134 report, section 6), and a published release cannot be taken back from phones that already have it:
    - The licence of Nave's has two contradictory statements, and the question to Brady Stephenson has no answer yet.
    - The rights statement of CCEL was not read, and the user has not copied the entry `JESUS, THE CHRIST` from it yet. The real build waits for that copy.
    - The edition of Nave's (1896 or 1897) was not checked against a primary source.
    - No person has checked table B against an English Bible yet.
- **Mitigation**: Parity tests against records of P on an invented graph (TASK-178, TASK-136); a test for each rejection of `graph.sqlite` (TASK-136); golden bytes and a test for each rejection of `nodes.vec` (TASK-154); install tests for resume, a wrong hash, a stop before `current` changes and an earlier release (TASK-155); counts of every verse that cannot be mapped (TASK-177); and a real build with sizes, query times and the top-5 overlap with P before the user approves the upload (TASK-156). To go back, an app update names the earlier release.
- **Rejected Options**:
  - Option 2, Room tables: about 261,000 claims would be imported into the database of the Reader's notes and chats, with a slow first import, a migration for each new graph and a larger risk for user data. Room schema v3 is already used by adr-025.
  - Option 3, P's index as it is: 542 MB, most of it repeated text and build data that no query on the phone reads.
  - Option 4, P's vectors: they come from another ONNX file and another scaling, so a query embedded by the app would be compared with vectors that it cannot reproduce, and the model check of adr-019 would have to be weakened.
  - Option 5, recursive SQL: P walks the graph with limited queries of one step and decides in code between steps. A recursive query would give other results, and chaining links that are not transitive states relations that no source states.
  - Option 6, an FTS name table: P's gather finds names through the labels, with a fixed order (exact, prefix, contains, shorter first) that an FTS rank does not give. The table adds size and a dependency on the FTS version of each phone.
  - Option 7, in the APK: every Reader would download these files for an optional mode, and the install would grow (RSK-018).
- **Traceability**: `FR-050`, `AC-FR050-01`, `AC-FR050-02`, `AC-FR050-06`, `WI-040`, `TASK-134`, `TASK-135`, `TASK-153`, `TASK-178`, `TASK-136`, `TASK-177`, `TASK-154`, `TASK-155`, `TASK-156`, `RSK-012`, `RSK-018`, `adr-005`, `adr-006`, `adr-010`, `adr-019`, `adr-020`
- **External Docs**: the WI-040 section of `.sdd/PLAN.md`, with the TASK-134 report; `ontology/README.md`; https://github.com/gamug/bible-ontology
- **Amendment (2027-01-01)**: the exception is extended to the graph-hash field of `nodes.vec`; adr-005 is extended to the developer-side standard-library exporter; the rejection rules of both files and the generic `User-Agent` value `Android` are added; approved by gamug. The verse-index download keeps `Evangeliza` until a small task in TASK-111 changes it; AI providers keep `Evangeliza` under adr-024, and the later ADR for Pensamiento profundo (provisionally adr-027) decides for that mode.
- **Amendment (2027-01-01, TASK-153)**: the `meta` rows also hold `unicode_version` (the Unicode data version of the exporter's Python), approved by gamug on 2027-01-01 as part of B1; two clarifications of point 1, approved by gamug on 2027-01-01: the IRI of an ontology term is rebuilt as the base IRI, `ns#` and the tail; an end verse of 999 means a whole chapter only when the start verse is 1, and any other combination stops the export.
- **Amendment (2027-01-01, TASK-178)**: claim ids are numbered by claim IRI only among the kept claims; dropped claims (such as the see-also claims, or the six wrong references of Nave's) have no id; approved by gamug on 2027-01-01.
- **Amendment (2027-01-02, TASK-136)**: the store reports as chainable the fixed list of the ten predicates that the ontology of P marks `bo:chainable` (parentOf, childOf, ancestorOf, descendantOf, siblingOf, partnerOf, crossReference, parentTopic, hasSubtopic, seeAlso), with no change to schema 1.0; and the claims of a name match, with their passages, are not in the graph, so a bridge by name carries no passages, a loss added to the dropped list of point 3; both approved by gamug on 2027-01-02.
