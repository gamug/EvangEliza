# Changelog

Closed Work Items, newest first. The change that finishes a Work Item's last task moves it here from `TASKS.md`, in this shape, with each field once, on one line (more bullets or text may follow):

```text
## WI-007 — Title

- **FR:** FR-002
- **Tasks:** TASK-017, TASK-018
- **Acceptance criteria:** AC-FR002-01, AC-FR002-02
- **PRs:** #12, #15
- **Completed:** YYYY-MM-DD
- **Evidence:** test counts, report files, or real-run results
```

The `Completed` date of the entries written for the v2 upgrade (WI-001 to WI-041) is the local merge date (UTC-5) of the pull request that finished the last task; GitHub shows UTC, which is one day later for some of them.

`PRs` may be `none` only for `FR-001` Work Items. Open the last pull request first, then add its number here in a follow-up commit. `validate_sdd.py tracking` fails on the commit before the number is added; only the head of the pull request has to pass. A closed Work Item is not reopened: further work gets a new one.

## WI-051 — Fix system Back on a reopened settings page

- **FR:** FR-024
- **Tasks:** TASK-199
- **Acceptance criteria:** AC-FR024-01, AC-FR035-01
- **PRs:** #167, #168
- **Completed:** 2027-01-01
- **Evidence:** Closed without an app code change, by the user's decision: the defect was not reproduced. Four guard tests in `SettingsReopenBackTest` (Back from a reopened IA page and from a reopened Privacidad page shows the Ajustes list, Back from that list goes to Leer, and Back from IA opened from Charlar shows the chat) pass on the API 26 emulator, together with `AjustesNavigationTest`, `AiSettingsNavigationTest`, `AppShellTest` and `PrivacySettingsFlowTest`. About 10 other sequences did not reproduce it either: a real key event, repeated reopening, tab round trips with the stack restored, leaving with system Back, a fast Back during the fade and an activity recreate. The real app driven with adb on the emulator did not reproduce it. The first sighting was in a TASK-195 test and may have been an artefact of that harness.
- Left open: point 14 of "Phone checklist for WI-032" in `docs/ENVIRONMENT.md` checks it on the phone, including IA opened from Charlar; if it fails, a new Work Item reopens it with the exact steps. The guard for IA opened from Charlar uses a stub chat (the navigation path is covered, the real Charlar screen is not); the real Charlar was not tried because it needs a rejected provider key.

## WI-032 — Saved chats and history controls

- **FR:** FR-034
- **Tasks:** TASK-109, TASK-193, TASK-196, TASK-197, TASK-110, TASK-194, TASK-198, TASK-195
- **Acceptance criteria:** AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03
- **PRs:** #159, #160, #161, #162, #163, #164, #165, #166
- **Completed:** 2027-01-01
- **Evidence:** Charlar saves each chat while "Guardar historial" is on; the drawer "Chats guardados" lists, opens, renames and deletes chats (one or all); Ajustes > Privacidad has the same switch and Borrar todo, which also closes the open saved chat. Deleting one chat takes 1.73 ms and all of 300 chats with 10 exchanges each 13.98 ms on the API 26 emulator (`ChatDeletionTimingTest`). Every pull request passed the gate, gitleaks and the three CI checks after two review rounds with mutation checks; the instrumented tests ran on the read-only AVD (API 26, port 5580).
- Left open: the phone checklist for WI-032 ("Phone checklist for WI-032" in `docs/ENVIRONMENT.md`, 14 points) is PENDING, not passed: the drawer in three themes, 200% text and landscape; TalkBack (the reading of "Chat borrado", "Se borraron todos los chats", the field label and "Opciones de <nombre>"); rotation with a dialog or the rename field open; focus and keyboard on an older Android (`FocusManager.clearFocus` does nothing on API 26/27), the real keyboard and Listo; the date format "12 dic." (row 64); `imePadding` (its emulator test does not discriminate). Known and not fixed: in the shell, leaving a settings sub-screen with "Volver a Ajustes", opening it again and pressing system Back went to Leer instead of the Ajustes list (found in TASK-195, also with IA); it was not reproduced in WI-051 (point 14 of the checklist still checks it on the phone); after a failed rename save the field has no focus or keyboard until tapped.

## WI-031 — Charlar: AI modes and citations

- **FR:** FR-021
- **Tasks:** TASK-184, TASK-185, TASK-105, TASK-106, TASK-190, TASK-107, TASK-191, TASK-108, TASK-192
- **Acceptance criteria:** AC-FR013-01, AC-FR014-03, AC-FR017-01, AC-FR018-01, AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR045-02, AC-FR049-02, AC-FR049-03, AC-FR051-01, AC-FR051-03
- **PRs:** #147, #148, #149, #150, #152, #153, #154, #155, #156, #157
- **Completed:** 2026-12-31
- **Evidence:** Buscar en detalle works end to end: the privacy notice, the three waiting phases, the checked answer, the citation preview, the answer sheet with Copiar and Compartir, every failure banner with its buttons, repair of a failed search install on Reintentar (TASK-191, adr-024 respected), and Preguntar a la IA from the verse menu (TASK-108). TASK-192 reads separate verses in a question. Each pull request passed the gate, gitleaks and the three CI checks after two review rounds; the instrumented tests ran on the read-only AVD (API 26, port 5580).
- Left open: the phone checklist ("Phone checklist for WI-031" in `docs/ENVIRONMENT.md`, 13 points) is PENDING, not passed; the live run with a real provider (TASK-115); selecting messages and Crear prédica moved to Release 2 (WI-050).

## WI-044 — Settings AI screen

- **FR:** FR-024
- **Tasks:** TASK-099
- **Acceptance criteria:** AC-FR023-01, AC-FR024-01
- **PRs:** #144, #145
- **Completed:** 2026-12-28
- **Evidence:** the planning pull request #144 (design, answers 18 to 28) and the build pull request #145. Gate and gitleaks pass; `connectedDebugAndroidTest` on the read-only AVD (API 26, port 5580): 261 of 263 pass, the two failures are the ONNX device tests whose model file is not pushed to that emulator. `ProviderSelection` (stored `ai.provider` row), `AiSettingsViewModel`, the screen with a masked key field, the IA row, the route `ajustes/ia` with a key-rejected argument and `CharlarNavigation.openAiSettings`. The changed `settings-ai` page was approved by gamug on 2026-12-28 (answers 18, 19, 21, 22, 28, 29). The typed key is held only in `TypedKey` (the one new `reveal(` file of the guard test) and is not in saved instance state. Manual US-006 SCENARIO 1 and the phone check are left to the checklist at the end of the Work Item.
- Left open: the Charlar banner that opens the screen is TASK-107 (WI-031); a possible lost keystroke when the IME commits between the ViewModel echo and the field resync (watch in the phone checklist); no JVM guard against `rememberSaveable` in the key field.

## WI-043 — Bring the screens of the AI modes to the v2 design shape

- **FR:** FR-019
- **Tasks:** TASK-148, TASK-149, TASK-150, TASK-151
- **Acceptance criteria:** AC-FR010-01, AC-FR013-01, AC-FR014-01, AC-FR014-02, AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR017-01, AC-FR018-01, AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR022-01, AC-FR023-01, AC-FR024-01, AC-FR025-02, AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03, AC-FR049-01, AC-FR049-02, AC-FR049-03, AC-FR051-01
- **PRs:** #140, #141, #142, #143
- **Completed:** 2026-12-28
- **Evidence:** design only, no app code. `docs/design/ux-stories.md` (US-004, US-005, US-006, US-010), `design.css`, `design-choices.html`, seven screen views in `docs/design/screens/` (charlar, citation-preview, answer-sheet, settings-ai, saved-chats, settings-privacy, verse-menu), the v2 section of `docs/design/index.html`, and 17 dated answers in `docs/design/decisions.md`. All nine pages are `approved` by gamug on 2026-12-28 after the user answered. `validate_sdd.py design` and `tracking` pass; three review rounds on PR #142 (two blockers fixed), two on #140, #141.
- Decided here and built later: the failure texts for SERVER, UNKNOWN, STORAGE and a truncated answer, the disabled send button for a blank question in every mode, no question length limit, collapsed line breaks in the request (WI-031), and the MISSING and UNREADABLE status of Settings AI (WI-044). The answer sheet has no Guardar button.
- Not settled here, left as the WI-030 plan words them for WI-031: `[v:49-2-8], es bueno.` leaves `, es bueno.`; `Dios [v:43-3-16](Juan 3:16)` gives `Dios(Juan 3:16)`; a tag repeated between consecutive verses is kept once; `Interpretación.` and `*Interpretación*` are paragraphs.

## WI-030 — Citation verification and integrity test

- **FR:** FR-019
- **Tasks:** TASK-103, TASK-104
- **Acceptance criteria:** AC-FR019-01, AC-FR020-01, AC-FR020-02, AC-FR051-02
- **PRs:** #137, #138, #139
- **Completed:** 2026-12-28
- **Evidence:** the gate with `jacocoCoverageVerification` and the androidTest compile pass on every task; about 100 JVM tests for the tag layer and the structure layer (`CitationTagsTest`, `CheckCitationsTest`) and a table-driven `CitationIntegrityTest` over 11 synthetic answers under `app/src/test/resources/charlar/integrity/` (valid, invented, malformed, outside the sent set, another version, the instruction examples, a full-format answer, a prose reference, a truncated answer, a sermon-like answer and `[v:049-2-8]`); every citation was sent and carries the sent text, and an independent scan of the raw tags finds each sent tag in a citation or seen earlier, and counts the tags that were not sent against `dropped`; the table checks the repeats exactly. Four review rounds on the code (mutation checks of every rule; the surviving mutants became tests) and four on the plan.
- AC-FR019-01, AC-FR020-01 and AC-FR051-02 are proven here at logic level only: they need the screen and are met fully in WI-031. AC-FR020-02 is met here. The manual live citation run per provider (Q23) is in TASK-115.
- Open points for the user, to confirm in WI-043 and left as the plan words them: a repeated heading starts a second section of the same part; `Interpretación.` and `*Interpretación*` are paragraphs, not headings; `[v:49-2-8], es bueno.` leaves `, es bueno.`; `Dios [v:43-3-16](Juan 3:16)` gives `Dios(Juan 3:16)` without a space; a tag repeated between consecutive verses is kept once.

## WI-029 — Charlar retrieval, Buscar en detalle, and Análisis bíblico instructions

- **FR:** FR-018
- **Tasks:** TASK-100, TASK-101, TASK-102, TASK-133, TASK-152
- **Acceptance criteria:** AC-FR018-01, AC-FR021-02, AC-FR022-01, AC-FR026-01, AC-FR049-02
- **PRs:** #131, #132, #133, #134, #135, #136
- **Completed:** 2026-12-28
- **Evidence:** the gate with `jacocoCoverageVerification` and the androidTest compile pass on every task; about 150 JVM tests in `domain/charlar` plus 10 merge tests in `core` (payloads compared as whole strings, call counts, the 40 s round cut-off and the 60 s limit with virtual time, every provider error code, cancellation, and a logger that never holds the question, a verse or the answer); the two approved Spanish texts are pinned by SHA-256 and were checked byte for byte against the plan; the debug APK holds the three resource files (checked by hand with `unzip -l`); each task had two review rounds with mutation checks, and real CI was green on all six pull requests. Nothing is wired to a screen yet: WI-031 connects `AskInDetail` and builds the provider factory.

Open choices for the user, recorded in the WI-029 section of the plan under "Open choices" and not decided here: whether to collapse line breaks in the question (a question can imitate the verse block), a cap on the words scanned for references, and the status texts for failures the design table lacks (`SERVER`, `STORAGE`, `UNKNOWN`, a truncated answer, for WI-043).

## WI-028 — API keys: encrypted storage, default key, and redaction

- **FR:** FR-024
- **Tasks:** TASK-096, TASK-097, TASK-098
- **Acceptance criteria:** AC-FR024-01, AC-FR024-02, AC-FR025-01, AC-FR025-02
- **PRs:** #127, #128, #129, #130
- **Completed:** 2026-12-27
- **Evidence:** the gate with `jacocoCoverageVerification` and the androidTest compile pass on each task with `LLM_API_KEY` unset; the instrumented Keystore test (3 tests) passed on the read-only emulator `evangeliza-api26` on port 5580; a release build without a valid `LLM_API_KEY` stops at `:app:generateReleaseBuildConfig` and a padded fake value builds, checked by hand; the redaction tests run both adapters and `ProviderKeys` through every error code; no live provider call was made (Q23 stays open).

### 2026-12-27 — Planning pull request (#127)

- Planned under constitution 3.0.0 with the Manager's design and the user's six answers: Keystore AES-256-GCM, ciphertext in `setting` rows, one key per provider (X-15), the default key from `LLM_API_KEY` for release builds only, a release build without a valid key stops, and an unreadable saved key fails with the authentication error. TASK-099 stays in WI-044.

### 2026-12-27 — Key ADR and default key injection (TASK-096, #128)

- adr-023 accepted by gamug on 2026-12-27. `buildFeatures.buildConfig` is on and `BuildConfig.DEFAULT_LLM_KEY` is read lazily through a Gradle provider for the release variant (trimmed, printable ASCII, no quote or backslash; the value is never printed); debug and CI builds get an empty key even when the variable is set. The full gate never reaches `generateReleaseBuildConfig`. `test`, `check`, `build` and `assemble` need the variable; no workflow or hook runs them.

### 2026-12-27 — Encrypted key store and key resolution (TASK-097, #129)

- `SecretCipher`, `UserKeyRepository`, `KeySource` and `ProviderKeys` in `domain`; `AesGcmSecretCipher`, `KeyGuard`, `AndroidKeystoreKeySource` and `RoomUserKeyRepository` in `data/keys` (rows `ai.user_key.<provider>` of the `setting` table; one new DAO delete query; no schema change, no dependency). An unreadable saved key is kept, reported as `UNREADABLE`, and never replaced by the included key. Unchecked Keystore failures map to `STORAGE` on encrypt and to unreadable on decrypt.

### 2026-12-27 — Redaction (TASK-098, #130)

- `KnownSecrets` (nothing is removed until the process ends) feeds `RedactingLogger` with the default key and each saved or resolved user key; `DefaultAppContainer` shares one registry and takes a `secretCipher` seam for tests. Guard tests keep the Android log, HTTP logging interceptors, `reveal()` and the key row prefix in known places. Passed on to WI-044 and WI-031: call `ProviderKeys` off the main thread, never log the key field, and decide whether the screen rejects control characters before saving.

## WI-042 — Upgrade the SDD skill from template v1 to v2.0.1

- **FR:** FR-001
- **Tasks:** TASK-147
- **Acceptance criteria:** AC-FR001-03, AC-FR001-06
- **PRs:** #126
- **Completed:** 2026-12-27
- **Evidence:** after the upgrade `validate_config.py check` (53 keys) and `render --verify` pass, `validate_sdd.py tracking` passes (31 closed, 13 open) and `design` passes with 39 `[SKIP]` lines read and listed in the pull request, and 321 regression tests pass (two new ones guard the local template edit and the copied script); two review rounds: round 1 no blockers, round 2 one blocker (`ui.kinds` was recorded as the user's answer before he gave it), resolved by his answer the same day.
- Template v2.0.1 (commit 14f19e95efc52c8d2fba8c5aa64d46aaed8942c9) taken into `skills/sdd-init`; adr-022 accepted by gamug on 2026-12-27 (constitution 3.0.0, agent tiers replace the staged workflow of adr-011, the two SDD gates run in CI); the 30 finished Work Items were converted to this changelog from the Git history; the design Work Items WI-043 and WI-044 are planned and no page approval is recorded.

## WI-027 — AI provider presets and adapters

- **FR:** FR-023
- **Tasks:** TASK-092, TASK-093, TASK-094, TASK-095
- **Acceptance criteria:** AC-FR023-01, AC-FR021-01
- **PRs:** #122, #123, #124, #125
- **Completed:** 2026-12-27
- **Evidence:** the gate with `jacocoCoverageVerification` and the androidTest compile pass, with 19 Anthropic and 18 OpenAI-compatible contract tests and the architecture test; no live provider call was made (Q23 stays open).

### 2026-12-27 — Serialization library and provider presets approved (TASK-092)

- adr-021 (Accepted 2026-12-27, approved by gamug): kotlinx.serialization 1.13.0 and its Gradle plugin 2.5.0, both Apache 2.0, for the provider adapters; nothing is added to the build yet (TASK-093).
- The preset values were read from the official pages on 2026-12-27 and approved by gamug (Q16 decided): DeepSeek `deepseek-flash` at `https://api.deepseek.com`, OpenAI `gpt-6-luna` at `https://api.openai.com/v1`, Gemini `gemini-3.8-flash` at `https://generativelanguage.googleapis.com/v1beta/openai/`, Claude `claude-haiku-5-5` at `https://api.anthropic.com/v1/messages` with `anthropic-version` 2026-10-21. The user chose one default per provider and the alternatives stay listed in the WI-027 section of `.sdd/PLAN.md`. Design stage skipped (documents only).

### 2026-12-27 — Provider interface, preset table and serialization (TASK-093)

- `gradle/libs.versions.toml` has `kotlinxSerialization` 1.13.0, the library `kotlinx-serialization-json` and the plugin `kotlin-serialization` (Kotlin version); the plugin is applied in `app` only. Lockfiles changed: `app/gradle.lockfile` (`kotlinx-serialization` 1.13.0 replaces the transitive 1.7.3 and 1.8.1 on the app classpaths) and `buildscript-gradle.lockfile`; `core` and `index-builder` have no content change, and a second `--write-locks` run changed nothing.
- `ErrorCode` has three new codes: `AUTHENTICATION`, `RATE_LIMIT` and `SERVER` (offline reuses `NETWORK`, timeout reuses `TIMEOUT`).
- New `domain/provider`: the `AiProvider` interface with `ChatRequest` and `ChatAnswer`, and the `ProviderPresets` table (four rows). The default provider (`deepseek`) is a constant tested against `DEFAULT_LLM_PROVIDER` in `.env.example`. There is no BuildConfig: the default key is TASK-096.
- Verified on 2026-12-27: the gate with jacocoCoverageVerification and the androidTest compile passes, including the architecture tests (no network or forbidden word in the new main files); the SDD checks pass. The values are the ones approved in TASK-092. The adapters and the place they live are for TASK-094, which needs the user's decision first.

### 2026-12-27 — OpenAI-compatible adapter (TASK-094)

- New package `data/provider` (the user's decision of 2026-12-27, no new ADR): `ProviderHttpClient` (60 s for the whole call, no redirects, no resend, no cache), `ProviderHttp`, shared error mapping, and `OpenAiCompatibleProvider` for DeepSeek, OpenAI and Gemini. The architecture test became `NetworkCodeStaysInNetworkPackagesTest`: network APIs only in `data/download` and `data/provider`, the key header only in `data/provider`, the upload token nowhere.
- Error mapping: offline or failed connection NETWORK, no answer in 60 s TIMEOUT, 401 and 403 AUTHENTICATION, 429 RATE_LIMIT, any other status or an unreadable or empty answer SERVER. `ChatAnswer` has a new `truncated` field, true when the finish reason is not `stop`. Errors carry no cause and no key, request or answer text.
- Contract tests use documented-shape fixtures, not live recordings (no key was available); the live run per provider stays open (Q23). Nothing is wired into `DefaultAppContainer` yet.
- Verified on 2026-12-27: the gate with jacocoCoverageVerification and the androidTest compile passes, with 18 contract tests of the adapter (three presets, statuses, timeouts, offline, cancellation, key checks), 4 tests of the HTTP client settings and the renamed architecture test. A first run found one test that changed its response after it was enqueued, so the stall was never applied; the test was fixed, not the adapter. The tests prove our side only: no live call was made, so each provider's real answer shape and statuses stay open for the live run (Q23).

### 2026-12-27 — Anthropic adapter (TASK-095)

- New `AnthropicProvider` for Claude: the key goes in `x-api-key`, with the `anthropic-version` 2026-10-21 header, the instructions in the top-level `system` field and `max_tokens` 4096. It joins the text blocks and ignores the others, sets `truncated` when the stop reason is not `end_turn`, and reuses the HTTP client and the error mapping of TASK-094.
- The contract tests moved to a shared `ProviderContractTest`, so the four presets meet the same contract. The Claude fixtures are documented-shape files, not live recordings. The architecture test keeps `x-api-key` inside `data/provider` and ignores case for the key headers.
- Nothing is wired into `DefaultAppContainer`; the live run per provider stays open (Q23).
- Verified on 2026-12-27: the gate with jacocoCoverageVerification and the androidTest compile passes, with 19 Anthropic contract tests (17 shared with the OpenAI-compatible adapter, whose 18 tests still pass, plus the request shape and the joining of text blocks) and the architecture test. The tests prove our side only: no live call was made, so the real answer shape and the version header stay open for the live run (Q23). With this task WI-027 is closed.

## WI-041 — Switch the search model to multilingual-e5-base (adr-020)

- **FR:** FR-013
- **Tasks:** TASK-141, TASK-142, TASK-143, TASK-144, TASK-145, TASK-146
- **Acceptance criteria:** AC-FR013-02, AC-FR013-03, AC-FR013-04, AC-FR013-05, AC-FR013-06
- **PRs:** #112, #113, #114, #115, #116, #117, #118, #119, #120, #121
- **Completed:** 2026-12-26
- **Evidence:** phone checklist on the S24 FE on 2026-12-26: warm search p95 82 ms (heap) and 85 ms (memory-mapped) against the 2000 ms of AC-FR013-05, model load 948 ms, cosine 0.9958 with the RSK-014 reference; the Play size is about 54% of the 500MB base-module limit; hybrid quality 72.5%, 65.0% and 78.8% on the three versions; hosted indexes match the manifest.

### 2026-12-26 — Plan for the switch to multilingual-e5-base (adr-020)

- Planned on 2026-12-26, documents only, at the user's request: WI-041 with TASK-141 to TASK-146 in `.sdd/PLAN.md` and `.sdd/TASKS.md` (tokenizer parity, pinned identity and index builder, app build and loader, index rebuild with upload and manifest, quality report, Play size and 4 GB device checks). WI-034 now depends on WI-041. No code changed. `MODEL_ID` is proposed as `Xenova/multilingual-e5-base@1ec9243030a27d1a115d5c340572074c125b58b2` (the `repo@revision` convention), because adr-020 does not write the string out. Waiting for the user's approval before TASK-141 starts.

### 2026-12-26 — Check the base tokenizer against the oracle (TASK-141)

- The Kotlin tokenizer accepts the multilingual-e5-base tokenizer.json (Precompiled, then WhitespaceSplit and Metaspace) next to the small layout, each checked strictly. The oracle script, fixture pins and local check defaults point to models/multilingual-e5-base (adr-020). The fixtures were regenerated and 15 whitespace and special-token edge cases were added. Five older edge lines changed ids because the base layout drops the stray ▁ for trailing and whitespace-only text; the 17 main fixture lines are unchanged. Verified on 2026-12-26: fixture --check OK, :core:tokenizerFixture 0 mismatches, :core:tokenizerParity Verdict PASS (local: 7957 + 31102 + 31102 verse lines and 81 queries, 0 mismatches, none at max length), the Python unit tests (175) and the gate pass. The model identity, dimension, index format and app assets are unchanged (TASK-142, TASK-143).

### 2026-12-26 — Pin the base model identity in core and the index builder (TASK-142)

- The pinned identity is now multilingual-e5-base (adr-020): `MODEL_ID` `Xenova/multilingual-e5-base@1ec9243030a27d1a115d5c340572074c125b58b2` (the repo@revision convention, because adr-020 does not write the string out), `MODEL_SHA256` `df7a9a29309e3ad491e1783adf8baee710262cc06079c7cbab63c630277fac94`, dimension 768. The encoder feeds only `input_ids` and `attention_mask`, the inputs the base export declares; adr-019 preprocessing version 1 lists `token_type_ids` (all 0), and the base export has `type_vocab_size` 1, so the vectors equal those with an all-zero token type (the ADR text is not edited; the wording is a question for the user). The output is `last_hidden_state` [1, n, 768]. The index builder reads `models/multilingual-e5-base/model_quantized.onnx`. Expected index sizes: 24148480 bytes (31102 verses) and 6192896 bytes (7957 verses). The hermetic `excerpt-fake.sha256` was re-baselined and the local check `:index-builder:realModelEmbedding` was added. From this task on every small-model index (bundled `rvg_2004.vec`, hosted and installed downloads) is rejected with MODEL_MISMATCH and the bundled small model with MODEL_DAMAGED, so semantic search stays off until TASK-143 and TASK-144. Verified on 2026-12-26: the gate with jacocoCoverageVerification and the androidTest compile passes; the local `:index-builder:realModelEmbedding` loads the real model through the Kotlin tokenizer and ONNX Runtime and returns 768 finite values of unit length, with a related sentence pair at cosine 0.838 and an unrelated pair at 0.701. Open question for the user: adr-019 (preprocessing version 1) still lists `token_type_ids`; a clarifying line in adr-020 needs approval.

### 2026-12-26 — Switch the app build, installer and loader to the base files (TASK-143)

- The app bundles `models/multilingual-e5-base/` (`model_quantized.onnx` 278647662 B, `tokenizer.json`, `tokenizer_config.json`, `config.json`) into `assets/search/model/`. The installer replaces any earlier model copy and now removes it when the build has no usable model. Device test constants and benchmark profiles use the base model (`small` stays as a comparison profile; the reranker profile still works). The RSK-014 reference is regenerated by `:index-builder:realModelEmbedding`. `docs/ENVIRONMENT.md` is updated; the Play size numbers are marked stale until TASK-146.
- The bundled and hosted indexes are still the small-model ones and are rejected (`MODEL_MISMATCH`) until TASK-144; do not build or upload a release bundle (TASK-119) before TASK-144.
- Verified on 2026-12-26: the gate with jacocoCoverageVerification and the androidTest compile passes; the debug APK manifest lists exactly the four base files (`model_quantized` 278647662 B, SHA-256 `df7a9a29…fac94`) and no `intfloat` key. On a separate read-only API 26 emulator (never the physical phone, never the user's emulator): the first start installs 5 files and keeps only the four base model files; the second start installs nothing; semantic search reports `MODEL_MISMATCH` for the old small-model index, as expected until TASK-144. `OnnxEmbedderDeviceTest` and `OnnxEmbeddingSpikeTest` pass with dimension 768, unit norm and cosine 0.99999999 against the host-generated reference (`reference-embedding.txt`, 768 values, regenerated by `:index-builder:realModelEmbedding`); `BenchmarkArgumentsTest` passes. The Play size and 4 GB phone checks remain TASK-146.

### 2026-12-26 — Rebuild the three indexes with the base model (TASK-144, local part)

- `rvg_2004.vec`, `rv_1909.vec` and `rv_1858.vec` were rebuilt with `multilingual-e5-base` at 768 dimensions: 24148480, 24148480 and 6192896 bytes, as adr-020 predicts; the `.sha256` sidecars match the files. The determinism check (`:index-builder:indexDeterminism`) shows two identical builds; `excerpt-real-model.vec` and `.sha256` were re-baselined (22528 bytes, `8c87b633…e321`), and the test can now write the excerpt with `-Pevangeliza.excerptOut=<file>`. The download manifest holds the new sizes and hashes of `rv_1909` and `rv_1858` (`VectorManifestTest` updated).
- The two hosted files in `gamug/evangeliza-vectors` still hold the small-model indexes until the owner uploads the new ones; until then the app rejects the downloads. TASK-144 stays unticked until the upload is verified.

### 2026-12-26 — The hosted indexes are replaced (TASK-144, upload)

- On 2026-12-26 the owner authorised the upload ("upload yourself the files now, use the hf token in the env file"). One commit to the public dataset `gamug/evangeliza-vectors` replaced `rv_1909.vec` and `rv_1858.vec` with the base-model indexes; the token was read from `.env` inside a one-off script and never printed or stored. Both files were then downloaded from the manifest URLs and match the manifest: `rv_1909` 24148480 B and `rv_1858` 6192896 B, with the recorded SHA-256 values. TASK-144 is ticked.
- The hosted small-model files are gone from the main branch; older app builds reject the new files, as adr-020 says. Next: TASK-145 (quality report) and TASK-146 (Play size and 4 GB phone checklist).

### 2026-12-26 — Search quality with the base model (TASK-145)

- `docs/evaluation/search-quality.md` has a new section with the `evaluateSearch` result for the base model: hybrid 72.5% (rvg_2004), 65.0% (rv_1909) and 78.8% (rv_1858, 33 scored), about 12 points above the small model, and the first hybrid measurement (it adds one query on rv_1858 only). The figures agree with adr-020 within the one-query effect of int8 vectors. The Q19 threshold of 100% is still not met (11, 14 and 7 misses) and is not changed here; the set and the settings are unchanged.

### 2026-12-26 — Play size with the base model (TASK-146, PC part)

- The release bundle was built again with the real files (base model, real `rvg_2004.vec`, three Bible texts) and measured with bundletool 1.18.3: `.aab` 313053411 bytes, `get-size total` 266319192 to 270417804 bytes (arm64-v8a, es-ES, 420 dpi, SDK 34: 267662008), about 54% of the 500MB base-module limit (24% with the small model). No asset pack is needed. The worktree and the bundle were deleted. The result is in `docs/spikes/rsk-018-play-size.md`; the procedure in `docs/ENVIRONMENT.md` now uses the real files.
- **Pending, on the phone:** the 4 GB checklist ("Phone checklist for WI-041" in `docs/ENVIRONMENT.md`: search works for the three versions, embedder cosine, warm p95 with free memory limited to 1500 MB, model load time, peak memory). TASK-146 stays unticked until the user runs it and the numbers are recorded.

### 2026-12-26 — Phone checklist done; WI-041 closed (TASK-146)

- Run on 2026-12-26 on the S24 FE with the debug build of `master` (PR #120), with the user: model hashes match adr-020; first start installs the five search files; `OnnxEmbedderDeviceTest` OK (768 values, cosine 0.9958 with the RSK-014 reference, above the 0.99 limit); `SearchLatencyBenchmarkTest` with free memory held near 1500 MB (the 4 GB stand-in): warm search p95 82 ms (heap) and 85 ms (memory-mapped) against the 2000 ms of AC-FR013-05, model load 948 ms, first search about 99 ms, about 670 MB peak for the app, no low-memory kill, thermal status 1. The user confirmed that Buscar returns verses in the three versions and that the two downloaded indexes are accepted.
- The numbers are in `docs/evaluation/search-quality.md`. The Play size was recorded in the PC part (about 54% of the 500MB base-module limit). No new ADR is needed. TASK-146 is ticked and WI-041 is complete. Still open outside WI-041: the Q19 threshold (TASK-091), the review of the broadened passages, TASK-119 (Play internal testing, paused), and a test on a real 4 GB device.

## WI-025 — Vector downloads for Reina Valera 1909 and 1858

- **FR:** FR-045
- **Tasks:** TASK-086, TASK-087, TASK-088, TASK-140
- **Acceptance criteria:** AC-FR045-01, AC-FR045-02, AC-FR046-01
- **PRs:** #92, #96, #97, #98, #99
- **Completed:** 2026-12-19
- **Evidence:** 49 new downloader unit tests (832 in total) and 11 new ViewModel tests; the hosted files answer anonymous requests with the recorded size and SHA-256 and Range requests with 206; 43 emulator tests pass and the full gate and gitleaks pass; a real download on a phone was not verified.

### 2026-12-19 — Disable ONNX Runtime telemetry before any network permission (TASK-140)

- ONNX Runtime telemetry is off (FR-014): the telemetry provider and the two permissions the onnxruntime-android library merged into the app (INTERNET and ACCESS_NETWORK_STATE) are removed through the app manifest, and the shared ORT environment is created with the library telemetry switch set to off (OrtEnvironments, public setTelemetry(false) in 1.32.0). The unit tests read the merged debug and release manifests and fail if an onnxruntime component or any permission outside an explicit allow-list returns; TASK-087 will add INTERNET to that list on purpose.
- Correction: the entry of 2026-12-16 saying the app declares no INTERNET permission was wrong. The merged manifest had INTERNET and ACCESS_NETWORK_STATE from onnxruntime-android since ONNX Runtime was added. Nothing in the app used them, and ORT telemetry failed to start on the API 26 emulator, but on other devices it may have been able to send. What the library client reads (from its sources): device manufacturer and model, OS version strings, an identifier derived from the Android ID, and the connectivity state. Its endpoint was not read.
- Verification: 4 new unit tests (merged-manifest privacy, environment seam); full gate passes; on the emulator the new device test passes, startup shows no ORTTelemetry log lines and the installed app requests no network permission (docs/ENVIRONMENT.md, Confirming ONNX Runtime telemetry is off). The same check on the phone goes on the end-of-WI checklist.

### 2026-12-19 — Host the vectors and commit the download manifest (TASK-086)

- The index files of Reina Valera 1909 and 1858 are hosted in a public Hugging Face dataset (gamug/evangeliza-vectors; embeddings only, no verse text; both texts are public domain). The assistant uploaded them on the user instruction, with the token read from .env inside a script and never printed; rvg_2004.vec (licensed text) and the Bible CSV files were not uploaded. Committed manifest app/src/main/assets/vectors/manifest.properties (format 1; URL, size, SHA-256 and index format per version).
- Verification: anonymous requests to both URLs return the recorded size, a full anonymous download matches the recorded SHA-256, and Range requests answer 206 (needed by the downloader); gitleaks detect and the gate pass. Default of Q22 (the user uploads by hand) was replaced by the user instruction to upload with the assistant.

### 2026-12-19 — Write the resumable downloader (TASK-087)

- Added the resumable vector downloader for Reina Valera 1909 and 1858 (FR-045, FR-046): OkHttp 5.5.1 (new dependency, user-approved, with MockWebServer 5.5.1 for tests), Range resume from the partial file, 15 s connect and 30 s read timeouts, 4 attempts with 1-2-4 s backoff, and a storage check. A finished file must match the manifest size and SHA-256 and then pass the full adr-019 check with payload verification before an atomic move into filesDir/vectors; a rejected file is never kept (AC-FR045-02). A server that cannot resume restarts the download from zero. The state is a per-version flow (DownloadState) behind the VectorDownloads interface; the screen that uses it is TASK-088. The app now declares INTERNET (only that permission); all network code lives in data/download and a new test fails if network APIs, HF_TOKEN or an Authorization header appear elsewhere in the app sources. The merged-manifest test allows INTERNET and still forbids any ONNX Runtime component.
- Dependency side effects: androidx.startup 1.1.1 -> 1.2.0 (okhttp requirement), okio 3.18.1, and mockwebserver3 5.5.1 as a test-only transitive of mockwebserver; okhttp adds one startup meta-data entry (PlatformInitializer) to the existing InitializationProvider. ACCESS_NETWORK_STATE stays removed: TASK-088 decides about Wi-Fi detection.
- Verification: 49 new unit tests (832 in total), the download tests passed 3 reruns in a row, full gate and gitleaks pass, and the app starts on the emulator with INTERNET as its only network permission. Not verified: a real download from Hugging Face and interruption behaviour on a phone (end-of-WI checklist).

### 2026-12-19 — Build the download offer, progress, and failure states (TASK-088)

- Added the S-12 vector download card to Charlar (FR-045, FR-046): in Buscar en detalle, while the active version has no vectors (Reina Valera 1909 or 1858), a card between the chat and the compose field offers the download ("unos 12 MB" / "unos 3 MB"), shows progress with pause, resume and cancel, "Comprobando el archivo…", the done notice (closed with "Cerrar aviso", the next message or a version change), and the interrupted and failed states with their reasons and Reanudar or Reintentar. Reading, Buscar and exact search stay available, and the card never shows in Buscar or for the bundled version. Announcements are polite and throttled to the start, 25, 50 and 75 %, and each state change; the bar is named "Descarga de la búsqueda por significado"; buttons are at least 48 dp and wrap at 200 % font.
- Deferred or new, for the user to decide: (1) without the ACCESS_NETWORK_STATE permission (kept removed by TASK-140) the Wi-Fi line, the mobile-data variant, the offline variant and the pause on Wi-Fi loss (DESIGN W-12, W-13) are not built; a lost connection shows the approved interruption card with Reanudar. (2) New copy: "Motivo: ocurrió un error inesperado." for an unknown failure. (3) The done notice and the "keep reading" line use the newer WI-039 mockup texts, which differ from DESIGN.md S-12 lines 1182-1183. (4) The "Búsqueda por significado: requiere descarga" status line in Ajustes > Versiones (S-18) is not built. (5) Sending in Buscar en detalle still ends in the unavailable banner until WI-029, because semantic search is not wired into Charlar yet; for the same reason the load-time rejection path (discard) is not wired, and a failed check shows only through the download itself.
- Verification: 12 + 4 new unit tests and 11 new ViewModel tests, full gate and gitleaks pass; on the emulator 43 tests pass (DownloadCardScreenTest 16, DownloadCardFlowTest 2, and CharlarFlowTest and CharlarScreenTest as regression). Not verified: a real download and interruption on a phone, TalkBack, 200 % font on a real device, reduced motion (end-of-WI checklist).

## WI-024 — Charlar screen: Buscar mode

- **FR:** FR-015
- **Tasks:** TASK-083, TASK-084, TASK-085, TASK-127, TASK-132, TASK-139
- **Acceptance criteria:** AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR038-01, AC-FR013-01, AC-FR017-01, AC-FR048-04, AC-FR049-01
- **PRs:** #89, #90, #91, #93, #94, #95
- **Completed:** 2026-12-19
- **Evidence:** 19 unit tests for the router and modes plus the offline-guard tests; 107 UI tests passed on the emulator in the last task and the full gate passes; the airplane-mode and phone checks went on the end-of-WI checklist.

### 2026-12-19 — Write the effort-mode router and the Buscar mode (TASK-132)

- Domain effort modes (Buscar, Buscar en detalle, Pensamiento profundo) and a router. Buscar (SearchBuscar) tries the Bible reference first (a verse, a range, a whole chapter, a chapter range) and otherwise runs the exact-word search (accents, case and old spellings ignored; more than 32 words is reported, not run), with verses in Bible order, the matched words marked and the exact-match flag; no network, provider, key or vectors. The two AI modes answer unavailable and call nothing until WI-029 and WI-040. A missing passage (book not in the version, chapter or verse out of range) is reported so the reader can open the picker.
- Verification: 19 new unit tests (search, router, modes) plus three offline-guard tests that route Buscar word queries, Buscar references and an AI mode and see no connection attempt (AC-FR014-02); the full gate passes.

### 2026-12-19 — Build the Charlar screen with the Buscar mode (TASK-083)

- Charlar screen in Buscar mode (FR-015, FR-038, FR-049), mounted in the existing tab slot (the rename to Charlar and the three-tab bar are TASK-139): chat log with the question bubble and a results block per query, the query field with its send button, and the mode list below it (Buscar, Buscar en detalle, Pensamiento profundo disabled with its reason). Result cards show the reference, the verse text with the matched words in bold, the coincidencia exacta mark and an Abrir capítulo button; loading skeleton after 300 ms, empty state, cut-off note, and the unavailable banner of the AI modes (Usar el modo Buscar, Reintentar). Opening a passage from a card or a reference, the selection and verse-menu entries and the Ajustes > Buscar screen are later tasks; the Ajustes de búsqueda button stays hidden until a screen exists.
- New copy proposed for review (not in the approved DESIGN): the too-many-words and failed-search blocks. Verification: 19 new ViewModel tests; 38 UI tests passed on the emulator (Charlar screen and flow, shell and Ajustes navigation); full gate passes. Phone checks (TalkBack, 200 % font) go on the end-of-WI checklist.

### 2026-12-19 — Open direct references and results (TASK-084)

- A valid reference typed in Charlar opens the passage in the reader at once (FR-016) and the verses are also listed in the chat; a result card Abrir capítulo opens the reader at that verse with the brief highlight (FR-015). A missing chapter or book opens the picker with the banner. Back from the reader returns to Charlar with the chat kept; a tab-bar tap clears that return path. A debug-only timer logs the milliseconds from search to the results block (no text) for the US-004 timings.
- Verification: new unit tests (ShellLinks, BuscarTiming); 48 UI tests passed on the emulator (reference, Abrir capítulo, missing chapter, tab-bar origin, plus the Charlar and shell regression classes). The airplane-mode timing on the phone (US-004 scenarios 1 and 2) goes on the end-of-WI checklist.

### 2026-12-19 — Wire Buscar pasajes relacionados (TASK-085)

- The verse-menu row Buscar pasajes relacionados is enabled and opens Charlar in Buscar en detalle with the field filled with Pasajes relacionados con <referencia>, nothing sent and the chat cleared (the mode decided in TASK-131, U-17). The row stays disabled where no hook exists. Preguntar a la IA stays disabled. Fixed a race in the Charlar field that could erase a draft arriving from another tab (the field reported its empty first value after the arrival).
- Open point for the user: Buscar en detalle answers with the unavailable banner until WI-029, so the row leads to a mode that cannot answer yet; the task text still calls the mode an open question (stale, left unchanged). Verification: 55 UI tests passed on the emulator (verse menu, Charlar flow, reader); full gate passes.

### 2026-12-19 — Open Buscar from the selection toolbar (TASK-127)

- Buscar now appears in the reader selection toolbar: it clears the selection and opens Charlar in Buscar mode with the selected words in the field, nothing run and no network (FR-048, AC-FR048-04). The button stays hidden where there is no Charlar to open.
- Verification: 46 UI tests passed on the emulator (selection toolbar, Charlar flow, reader). The flow test only checks that the field is not blank because the selected words depend on where the long press lands; the exact text is on the phone checklist.

### 2026-12-19 — Show three tabs and update the S-03 card (TASK-139)

- The bottom bar now shows Leer, Charlar and Ajustes (the Buscar tab is gone and Argumentar is renamed Charlar, route and label). The S-03 card says Tres pestañas with the approved text; readers who closed the card do not see it again (same setting).
- Verification: 107 UI tests passed on the emulator (shell, root, Ajustes, reader, Charlar, selection and verse menu); full gate passes. The optional Navegación principal description was not added.

## WI-023 — On-device semantic search and reference parsing

- **FR:** FR-013
- **Tasks:** TASK-079, TASK-080, TASK-081, TASK-082
- **Acceptance criteria:** AC-FR013-01, AC-FR014-01, AC-FR014-02, AC-FR016-01, AC-FR017-01
- **PRs:** #85, #86, #87, #88
- **Completed:** 2026-12-19
- **Evidence:** about 52, 21, 36 and 10 new unit tests in the four tasks; the full gate and core coverage pass; the phone checks went on the end-of-WI checklist.

### 2026-12-19 — Load the model and index with the unavailable state (TASK-079)

- Search model and index delivery: new Gradle asset tasks copy the E5 model, tokenizer files and the RVG 2004 index from the git-ignored models/ and indexes/ folders into assets/search/ with a manifest (size and SHA-256) and a sidecar hash check; debug builds skip missing inputs, release builds fail. Compression is kept (no noCompress).
- On first use the app copies them once to app storage (hash check, atomic move, storage-full check), opens the model with 2 ORT threads and maps the index, checking the adr-019 header (payload hash only after a copy). Every failure becomes the state La búsqueda no está disponible with a reason; reading and Buscar do not depend on it. Loading starts when the shell is shown.
- Verification: about 52 new unit tests (installer, both loaders, state machine, engine, query encoder); full gate passes; the Bible manifest is byte-identical; the phone checks (first-copy time, cold load, memory, onShellShown UI test) go on the end-of-WI checklist.

### 2026-12-19 — Write the search use case and the offline test (TASK-080)

- Meaning search use case (FR-013): SearchSemantic waits for the engine of the chosen version, searches with the maximum of results (default 15), reads the verse texts and returns them in hit order without any relevance value for the screen; when the engine is unavailable it returns the reason, any other failure becomes a result, never a crash. New setting search.max_results (one value for Buscar and Buscar en detalle, range 5 to 30, default 15; no schema change; its screen is WI-024).
- Offline proof (AC-FR014-02): a test installs a ProxySelector guard and runs the real search chain (loader, installer, use case, exact search) with no connection attempted, and a source scan fails if the search packages mention a network library. Limits: a JVM test cannot prove the OS sends nothing; airplane mode on the phone is on the end-of-WI checklist (AC-FR014-01).
- Verification: 21 new unit tests; the full gate passes.

### 2026-12-19 — Write the Spanish Bible reference parser (TASK-081)

- Reference parser (FR-016): core parses Spanish references such as Juan 3:16, Jn 3:16, 1 Corintios 13, Primera de Juan 4:8, Gén 1:1-3, Juan 3:16-4:2 and Juan 3-4, case and accent insensitive, using a 66-book alias table (book-aliases.tsv, 197 names and abbreviations, approved by the user: Jn=Juan, Jon=Jonás, Jud=Judas, Jue=Jueces, Fil=Filipenses, Flm=Filemón; Es, Na, Ag, Jdt and Mar left out) plus each version book names. A book name alone and a reference followed by other words are not references.
- ResolveReference checks the result against the version books, chapter counts and verse counts: Passage, BookNotInVersion (for example Génesis in the New Testament-only RV 1858), OutOfRange or NotAReference; in a one-chapter book a single number is a verse (Judas 5). The opening of the passage from Buscar is WI-024.
- Verification: 36 new unit tests; the full gate passes; core coverage passes.

### 2026-12-19 — Add hybrid ranking (TASK-082)

- Hybrid ranking in core: reciprocal rank fusion of the meaning list and the exact-text list (starting constant k=60, tuned in WI-026), one entry per verse, ordered by score then best rank then Bible order, keeping the exact-match flag. Decision by the user: all exact matches count as tied (exact search returns Bible order, not relevance). It feeds only the retrieval of Buscar en detalle and Pensamiento profundo; Buscar uses exact text and references only.
- Verification: 10 new unit tests (hand-computed example, tie-breaks, determinism, seeded property loop); the source scan now requires core/ranking; the full gate passes.

## WI-022 — Exact-text search

- **FR:** FR-038
- **Tasks:** TASK-076, TASK-077, TASK-078
- **Acceptance criteria:** AC-FR038-01, AC-FR038-02
- **PRs:** #82, #83, #84
- **Completed:** 2026-12-18
- **Evidence:** 39 old-spelling map tests, normalizer v2 tests and 30 exact-text tests; `ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug`, `validate_config.py` and the repository tests pass.

### 2026-12-18 — Build the old-spelling map (TASK-076)

- Local task :core:spellingCandidates lists candidate old spellings of rv_1858 and rv_1909 against the rvg_2004 vocabulary into the git-ignored spelling-candidates/ (6994 candidates: class A 794, B 5321, C 879). Reviewed by the assistant on the owner instruction (the owner dropped the manual review): 687 entries committed in core as old-spelling-map.tsv (proper-name and loanword digraph rules ph/th/ch/doubles, plus a short hand-picked list of common words and a few names). Joined forms (hyphen or apostrophe) are report-only.
- Verification: 39 new tests, map invariants enforced at load; ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug, validate_config and unittest pass.

### 2026-12-18 — Write normalizer v2 and re-normalize at launch (TASK-077)

- TextNormalizer v2: the v1 rules, then every word goes through the reviewed old-spelling map (OldSpellingMap); NORMALIZATION_VERSION is 2, so the existing launch import re-normalizes every stored Bible version from the bundled files, off the UI thread, while the first-run screen is shown. No schema or table change. The map parser accepts Windows line ends.
- Verification: new tests for reviewed pairs, fue/fué and a/á, every map entry, and a re-import of an older stored version; ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug pass. Known limit (unchanged): a stored version whose bundled file is missing keeps its old text.

### 2026-12-18 — Add the exact-text query (TASK-078)

- Exact-text search (FR-038): SearchExactText normalizes the query with TextNormalizer v2 and returns the verses of the active version that hold every word as a whole word, in any order, in Bible order, limit plus one to detect the cut-off; more than 32 distinct words returns no results and a flag. Room scan query (instr over normalized_text, bound words) behind a domain interface; core NormalizedWords and WordMarker give the spans of the verse words to mark. No schema change. Decision scan vs FTS (provisional): on the API 26 emulator with 31102 invented verses the worst case (two words never found, full scan) has p95 70.0 ms (p50 60.1, cold first query 81.4) against the 150 ms threshold; single frequent word p95 11.2 ms; four words p95 64.5 ms. The FTS4 probe in the throwaway benchmark database was not a fair comparison (the run was cut at the timeout, its query plan scanned the virtual table, p95 2886 ms) and is not a reason to change the scan. The same benchmark on the phone is on the end-of-WI checklist; if it misses 150 ms, return to Design for FTS (schema approval).
- Verification: 30 new unit tests (core NormalizedWords/WordMarker, SearchExactText, SQL builder, Room repository with the Jesús lloró fixture and fué/fue, á/a pairs); ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug pass; benchmark run on the emulator only, never the phone.

## WI-021 — Search core: index file format, index builder, and Release 1 indexes

- **FR:** FR-013
- **Tasks:** TASK-072, TASK-073, TASK-074, TASK-075
- **Acceptance criteria:** AC-FR013-01, AC-FR045-02
- **PRs:** #76, #78, #79, #81
- **Completed:** 2026-12-18
- **Evidence:** 47 index reader and writer tests in `core` and 36 `index-builder` tests; the full gate with `jacocoCoverageVerification`, gitleaks, `validate_config.py` and 172 repository tests pass; the three real indexes were built locally and the real-model determinism check matches its stored hash.

### 2026-12-18 — Propose index file format v1 (TASK-072)

- adr-019 (index file format v1) accepted by the user on 2026-12-18: little-endian 4096-byte header, packed verse-ID table, float32 scales, 16 KB-aligned int8 block, payload SHA-256, typed rejection reasons; clarifies adr-004. Added AC-FR013-07 to SPEC.md.
- Verification: validate_config.py check and render --verify pass; unittest 172 OK.

### 2026-12-18 — Index reader, writer and header check in core (TASK-073)

- core.index: IndexWriter (deterministic), IndexReader (header and structure checks, optional payload SHA-256, memory-mappable read-only vector view), 12 typed rejection reasons, VerseIdTable, PinnedIndexIdentity (adr-012 values), core.hash.Sha256.
- Verification: 47 new tests (every rejection reason, golden bytes, round trip against HeapInt8Vectors for heap, direct, offset and mapped buffers); ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug pass.

### 2026-12-18 — Create the index-builder module (TASK-074)

- New index-builder JVM module (ONNX Runtime JVM 1.32.0, approved): PassageIndexBuilder, IndexBuildRunner (checks the adr-012 model hash, atomic write, read-back with payload check, .vec.sha256 sidecar), local buildIndexes and indexDeterminism tasks, /indexes/ git-ignored, CI lockfile check extended, docs/ENVIRONMENT.md section. The shared encoder seam and SequenceEmbedder moved into core.
- Verification: 36 index-builder tests (fake encoder, invented CSV); ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug, gitleaks, validate_config and unittest pass. The real model and buildIndexes are not run until TASK-075.

### 2026-12-18 — Build the three indexes and test determinism (TASK-075)

- Built the three Release 1 indexes locally with :index-builder:buildIndexes (AMD Ryzen 7 7735HS, ONNX Runtime JVM 1.32.0, one thread, model SHA-256 checked against adr-012, about 13 minutes in total): rvg_2004.vec 12205312 bytes, 31102 rows, SHA-256 b0eaa99422e436c95a3a25a06222e6445bb0e1b0417390e4ccd489854aecee95; rv_1909.vec 12205312 bytes, 31102 rows, SHA-256 d49d605ef96aa3f1af3ac8cf460965dd8dc9041e431a3ca2aa687b487044f399; rv_1858.vec 3137408 bytes, 7957 rows, SHA-256 7423e06bc4a43847649202e56b659d7396a81161d7a358b7cff7c7aea8dcdd53. The files are in the git-ignored indexes/ folder, never committed. Each is 9232 bytes larger than the RSK-018 stand-in for the full versions (header and alignment).
- Determinism (RSK-004): the gate test rebuilds an invented excerpt with a fake encoder and matches the stored hash exactly; the local indexDeterminism task builds the same excerpt twice with the real model and matches the stored real-model hash 3058a589...cdaa exactly (19456 bytes). The stored reference excerpt-real-model.vec (invented text) allows the approved tolerance on other CPUs.

## WI-039 — Charlar single-screen design (DESIGN.md and HTML mockups)

- **FR:** FR-049
- **Tasks:** TASK-129, TASK-130, TASK-131
- **Acceptance criteria:** AC-FR027-03, AC-FR049-01, AC-FR051-01
- **PRs:** #75
- **Completed:** 2026-12-18
- **Evidence:** `validate_config.py check` and `render --verify` pass; the edited mockups keep the shared blocks identical to `reader.html`, pass `#audit=strict` and load no external resources; the user approved the single-screen design (TASK-131).

### 2026-12-18 — Amendments decided by the user before the design (TASK-129 to TASK-131)

- Renamed the chat screen and tab from Argumentar to Charlar in SPEC.md, PLAN.md, TASKS.md, `docs/PRODUCT.md`, `docs/DESIGN.md`, `config.yaml` (and the rendered constitution), the README, and the mockups (`argumentar.html` is now `charlar.html`). Earlier CHANGELOG entries keep the old name. The Kotlin code and strings still say Argumentar until TASK-139.
- Buscar is now exact words and references only, with no vectors. Meaning search (the on-device embedding and vector index) serves Buscar en detalle and Pensamiento profundo, so the vector download card belongs to those modes. Amended FR-013 to FR-017, FR-018, FR-049, AC-FR013-01, AC-FR015-01, AC-FR017-01, AC-FR049-01, UC-004, US-004 SCENARIO 1 (now "Exact words offline"), US-005 SCENARIO 4, the success metric, and WI-023 to WI-026 and their tasks. Buscar results have no relevance indicator.
- Crear prédica sits with Copiar and Compartir in the selection actions and its result is a message in the chat, so there is no S-25 screen and no `predica.html`. FR-051, AC-FR051-01, US-005 SCENARIO 7, TASK-138, and TASK-129/130 were amended. The effort mode is chosen from a list below the chat box. `buscar.html` is deleted in TASK-130.
- Re-recorded the content hash of `docs/PRODUCT.md` with the user's agreement to amend it inside this PR; the user's review of the PR is the approval.
- Open for TASK-131: what Buscar pasajes relacionados does now that Buscar has no meaning search.
- Verification: `validate_config.py check` and `render --verify` pass.

### 2026-12-18 — Update DESIGN.md for the single Charlar screen (TASK-129)

- DESIGN.md: three-tab bar, Buscar as exact words and references only, effort list below the chat box, Buscar en detalle, Pensamiento profundo disabled, selection bar with Copiar, Compartir and Crear prédica (the prédica is a chat message), new appended section, Correcciones table and a pending approval block.
- Verification: validate_config.py check and render --verify pass.

### 2026-12-18 — Update the HTML mockups for the single Charlar screen (TASK-130)

- charlar.html (27 states) and vector-download.html rebuilt; three-tab bar and routes swept in 15 mockups; saved-chats shows each chat mode; index.html has 19 cards; buscar.html deleted.
- Verification: shared blocks identical to reader.html, #audit=strict PASS on the edited files, no external resources, no buscar.html references.

### 2026-12-18 — Approve the single-screen design (TASK-131)

- The user approved the single-screen design on 2026-12-18; the approval block in docs/DESIGN.md records approver, date and commit, and every "(propuesta)" became "(aprobada)". WI-024, WI-025 (card parts) and WI-029 to WI-032 can now start.
- Verification: validate_config.py check and render --verify pass.

## WI-038 — Charlar: one screen with effort modes (record in the SDD documents)

- **FR:** FR-049
- **Tasks:** TASK-128
- **Acceptance criteria:** AC-FR049-01, AC-FR050-01, AC-FR051-01
- **PRs:** #74
- **Completed:** 2026-12-18
- **Evidence:** `validate_config.py check` and `render --verify` pass with the new PRODUCT.md content hash recorded; `python -m unittest discover -s tests`, the gate and gitleaks pass.

### 2026-12-18 — Argumentar: one screen with effort modes (TASK-128)

- Added FR-049 (one Argumentar screen with the Buscar, Buscar en detalle, and Pensamiento profundo modes), FR-050 (offline knowledge graph, Release 4), and FR-051 (Crear prédica) with their criteria to SPEC.md; FR-048 and AC-FR048-04 now open Argumentar in Buscar mode. The Buscar tab is removed
- Added WI-038 to WI-040 and TASK-128 to TASK-139 to PLAN.md and TASKS.md; WI-039 (design) must finish before any UI or backend task of WI-024, WI-029, and WI-031; WI-024, WI-025, WI-029, WI-030, WI-031, and WI-032 were re-scoped; WI-040 (graph, TASK-134 to TASK-137) is in Release 4
- Amended docs/PRODUCT.md with the user's approval (requirements, US-005 scenarios 4 to 7, the Argumentar descriptions, the roadmap). docs/DESIGN.md and docs/design are changed in WI-039
- Verification: `validate_config.py check` and `render --verify` pass with the new PRODUCT.md content hash recorded; `python -m unittest discover -s tests` passes; the gate and gitleaks pass.

## WI-012 — Phase 0 gate review

- **FR:** FR-013
- **Tasks:** TASK-031
- **Acceptance criteria:** AC-FR013-03, AC-FR013-04, AC-FR013-05, AC-FR013-06
- **PRs:** #73
- **Completed:** 2026-12-18
- **Evidence:** Phase 0 passed on 2026-12-18 (go approved by the user): `grep -H Verdict: docs/spikes/*.md` lists the four reports with PASS; the gate and document checks pass.

### 2026-12-18 — Decide the Phase 0 gate (TASK-031)

- Phase 0 passed on 2026-12-18 (go approved by the user): RSK-014, RSK-006, RSK-001 and RSK-018 all record `Verdict: PASS`; no FAIL, so no ADR was needed.
- WI-021 now names memory-mapped access (RSK-001: worst warm p95 46.4 ms against 2000 ms); WI-034 and its task name the base module with no asset pack (RSK-018: at most 120.7 MB of 500 MB).
- Verification: `grep -H Verdict: docs/spikes/*.md` lists the four reports with PASS; the gate and document checks pass.

## WI-010 — Spike: search latency and memory on a 4 GB device (RSK-001)

- **FR:** FR-013
- **Tasks:** TASK-026, TASK-027, TASK-028
- **Acceptance criteria:** AC-FR013-05
- **PRs:** #70, #71, #72
- **Completed:** 2026-12-18
- **Evidence:** `Verdict: PASS` in `docs/spikes/rsk-001-search-latency.md`: every `am instrument` run ended `OK (1 test)` on the reference device; the gate and gitleaks pass.

### 2026-12-18 — Embedding wrapper and int8 cosine scan (TASK-026)

- core: input building, masked mean pooling with unit length, int8 quantizer, heap and memory-mapped vector stores, top-k selection and the cosine scan, tested against a float reference.
- app: an ONNX embedder behind a small session interface, loaded off the UI thread; only the thin ONNX adapter has no unit test (the benchmark in TASK-027 runs it on a device).
- Checks: Gradle gate and gitleaks passed; 244 core and 628 app unit tests; app coverage 0.965.

### 2026-12-18 — Search latency benchmark harness (TASK-027)

- An instrumented benchmark that measures model load, the first query, warm p50 and p95 for tokenize, embed and both scans, and peak memory; it runs only with -e rsk001 true and can fill memory with incompressible ballast.
- A device test checks the embedder against the RSK-014 reference (cosine 0.9976). docs/ENVIRONMENT.md has the new "Search latency benchmark (RSK-001)" section.
- Checks: Gradle gate and gitleaks passed; emulator smoke run passed with identical heap and memory-mapped hits (emulator numbers are smoke only); 171 instrumented tests, 0 failures, 2 skipped (the known one and the benchmark without its flag).

### 2026-12-18 — Measure on the reference device and write the spike report (TASK-028)

- Ran the benchmark on the Samsung Galaxy S24 FE (Android 17): baseline A plus constrained runs B1, B2, B3 and C (2 ORT threads) with a 1500 MB availMem ballast. Worst warm end-to-end p95 is 46.4 ms memory-mapped and 44.5 ms heap, against 2000 ms.
- Verdict PASS in `docs/spikes/rsk-001-search-latency.md`. Recommendation for WI-021: memory-mapped access (scan p95 1.7 to 2.7 ms slower than heap, cold scan at most 29 ms).
- Fixed the benchmark ballast (SharedMemory on API 27 and later; direct buffers stopped at 192 MB on the phone). Raw per-query timings are in `docs/spikes/rsk-001-raw-numbers.csv`.
- Verification: every `am instrument` run ended `OK (1 test)`; the gate and gitleaks pass.

## WI-020 — Verse menu and annotation UI

- **FR:** FR-010
- **Tasks:** TASK-068, TASK-069, TASK-070, TASK-071
- **Acceptance criteria:** AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02, AC-FR012-01
- **PRs:** #66, #67, #68, #69
- **Completed:** 2026-12-18
- **Evidence:** Gradle gate and gitleaks passed; 618 app JVM tests; 167 instrumented tests, 0 failures, 1 skipped; fade timing, sheet position and the flash are left for the phone checklist.

### 2026-12-17 — Release 1 scope decisions (TASK-068)

- Approved by the user: Añadir a sermón is shown and disabled ("Llegará en una próxima versión"); a simple bookmarks and notes list is built.
- A plain tap on a verse opens the menu; a long press on a verse number still selects the whole verse.
- AC-FR010-01 now says seven actions and Compartir; US-003 SCENARIO 1 is read with the per-version highlight rule of FR-011 (recorded in SPEC; PRODUCT.md unchanged).

### 2026-12-17 — Verse menu, Copiar versículo and Compartir (TASK-069)

- A plain tap on a verse opens a bottom menu with the seven FR-010 actions and Compartir. Copiar versículo and Compartir work; the other rows are disabled for now.
- The selection toolbar has a new "Más" button that opens the menu on the selected words.
- Checks: Gradle gate and gitleaks passed; 572 app JVM tests; 141 instrumented tests, 0 failures, 1 skipped. The 200 ms budget is logged in debug builds, not asserted exactly; the sheet position is for the phone checklist.

### 2026-12-18 — Guardar, Resaltar, Añadir nota and their marks (TASK-070)

- The verse menu now saves a bookmark, highlights in four colors and adds a note; each can be removed, and a note can be edited.
- Bookmarks show as a ribbon, highlights as colors, notes as a dot, in every version (exact words in the version where selected, whole verses in the others).
- A failed save shows "No se pudo guardar" with Reintentar and leaves the screen as it was; an unreadable note shows "No se pudo abrir la nota".
- Checks: Gradle gate and gitleaks passed; 607 app JVM tests; 158 instrumented tests, 0 failures, 1 skipped. Fade timing and the ribbon line break are left for the phone checklist.

### 2026-12-18 — Bookmarks and notes list (TASK-071)

- The Leer drawer has a Marcadores y notas tab next to Historial, newest first, with book, chapter, verse and the start of each note. It opens on the last tab used.
- Tapping an entry opens that verse in the reader and flashes it; a verse missing from the active version offers the version picker.
- Checks: Gradle gate and gitleaks passed; 618 app JVM tests; 167 instrumented tests, 0 failures, 1 skipped. The flash is left for the phone checklist.

## WI-019 — Bookmarks, highlights, and notes storage

- **FR:** FR-011
- **Tasks:** TASK-065, TASK-066, TASK-067
- **Acceptance criteria:** AC-FR011-01, AC-FR011-02, AC-FR011-03, AC-FR011-04, AC-FR012-01, AC-FR026-01
- **PRs:** #63, #64, #65
- **Completed:** 2026-12-17
- **Evidence:** Gradle gate and gitleaks passed; 547 app JVM tests; 128 instrumented tests, 0 failures, 1 skipped; the database schema is unchanged by the last task.

### 2026-12-17 — Store annotations by verse ID, schema v2 (TASK-065)

- Database version 2 with Migration 1 to 2 (adr-017): a note belongs to a verse range and a highlight stores the exact words of one version with a fingerprint, never the text; bookmarks unchanged
- Highlights show the exact words in their version and the whole verses elsewhere or when the text changed (AC-FR011-03)
- Tests: migration, repository, fingerprint, planner and resolver; 495 JVM tests; instrumented run 128 tests, 0 failures, 1 skipped by design

### 2026-12-17 — Atomic saves and failure mapping (TASK-066)

- Each bookmark, highlight and note save is one transaction; a failure, including a full disk, returns SaveFailed and leaves no partial row (AC-FR012-01)
- Failures are logged with operation, error code and counts only, never note or verse text
- A new note highlights its words in yellow in the same transaction (AC-FR011-04); a note body is at most 200,000 characters

### 2026-12-17 — Removal, editing and the bookmarks and notes list (TASK-067)

- Removing a bookmark, highlight or note, and editing a note. Removing a highlight made in another version takes out only the selected verses.
- A list of bookmarks and notes, newest first; a bookmark and a note share a row only when the note is exactly that verse.
- An `Annotations` facade wired into the app container. No screen yet (WI-020), so no new phone check.
- Checks: Gradle gate and gitleaks passed; 547 app JVM tests; 128 instrumented tests, 0 failures, 1 skipped; database schema unchanged.

## WI-018 — Bible versions, license notes, and load failures

- **FR:** FR-006
- **Tasks:** TASK-060, TASK-061, TASK-062, TASK-063, TASK-064
- **Acceptance criteria:** AC-FR006-01, AC-FR006-02, AC-FR007-01, AC-FR007-02, AC-FR008-01, AC-FR009-01
- **PRs:** #58, #59, #60, #61, #62
- **Completed:** 2026-12-17
- **Evidence:** the instrumented run of the last task has 128 tests, 0 failures, 1 skipped by design; the gate passes for each task.

### 2026-12-17 — Active Bible version saved and used by the reader (TASK-060)

- The chosen Bible version is saved (setting 'reading.version') and kept after a restart (AC-FR006-02)
- The reader, the picker, the history and the reading preview follow the active version; a switch keeps the current book, chapter and verse when the new version has them, and otherwise opens the first chapter of its first book (AC-FR006-01)
- A saved version that is no longer installed falls back to the first stored version without erasing the choice
- The 2-second switch limit is recorded in SPEC, PLAN and DESIGN (user decision 2026-12-17); no hard timeout, the time is checked on the phone
- Tests: JVM and Robolectric tests for the setting, the switch and the reader; instrumented run 111 tests, 0 failures, 1 skipped by design

### 2026-12-17 — License note text approved (TASK-061)

- Decision (user, 2026-12-17, Q13): each version's license note in the app is the license header of its CSV, verbatim as stored, including the rights holder's contact details for Reina Valera Gómez 2004
- Recorded in PLAN (WI-018 and Q13) and DESIGN (S-18, Notas de licencia); no license note is shown before the version list is built (TASK-062)

### 2026-12-17 — Bible version list with license notes (TASK-062)

- Ajustes now has a Versiones row (first) that opens the version list (S-18): Reina Valera Gómez 2004, 1909 and 1858 with their coverage and the license note of each, shown in full as stored (AC-FR008-01)
- Choosing a version switches the reader to it and shows 'Ahora lees en <versión>'; a failure keeps the previous version and shows 'No se pudo cargar esta versión' with Reintentar
- If the list cannot be read, a block with 'No se pudieron cargar las versiones' and Reintentar is shown
- The status line on meaning search and 'Ver la descarga' wait for WI-025 (recorded in DESIGN)
- Tests: JVM and Robolectric tests for the list, the repository and the view model; instrumented run 121 tests, 0 failures, 1 skipped by design

### 2026-12-17 — Reina Valera 1858 alert and New Testament books (TASK-063)

- Choosing Reina Valera 1858 first shows 'Solo Nuevo Testamento' with Cancelar and 'Usar Reina Valera 1858'; when the saved reading is in the Old Testament it adds 'Tu lectura pasará a Mateo 1.' (AC-FR007-01)
- After confirming, the reader opens the first available book (Mateo 1) and the book picker lists only the 27 New Testament books with the note (AC-FR007-02)
- Cancelar keeps the current version and nothing is saved
- Tests: JVM tests for the reading move, the dialog state and the reader; instrumented run 127 tests, 0 failures, 1 skipped by design

### 2026-12-17 — Previous version kept when a new one cannot be loaded (TASK-064)

- Before switching, the stored verse count and book list of the version are compared with its import record; on a mismatch the previous version stays, 'No se pudo cargar esta versión' is shown with Reintentar and only an error code is logged (AC-FR009-01)
- Fault-injection tests at domain, database and UI level
- Check time on the emulator: 59 to 74 ms for the three versions; instrumented run 128 tests, 0 failures, 1 skipped by design

## WI-017 — Reading preferences, position, and history

- **FR:** FR-004
- **Tasks:** TASK-056, TASK-057, TASK-058, TASK-059
- **Acceptance criteria:** AC-FR004-01, AC-FR004-02, AC-FR005-01, AC-FR005-02
- **PRs:** #54, #55, #56, #57
- **Completed:** 2026-12-17
- **Evidence:** the gate passes with 349 JVM tests, and the instrumented run of the last task has 111 tests, 0 failures, 1 skipped by design.

### 2026-12-17 — Reader settings repository (TASK-056)

- Theme, text size and line spacing are stored in the settings table and exposed as a flow; a change applies at once and is reverted if the write fails
- The app theme and reading size come from the stored choice at launch; defaults are Claro, 19 sp and Normal

### 2026-12-17 — Settings screens and the Aa shortcut (TASK-057)

- Ajustes tab is now a graph: a list with the Lectura row (S-17) and the Lectura screen (S-19) with theme cards, a size stepper (7 steps, 14 to 30 sp) and line spacing; each choice applies at once and is saved
- An 'Aa' button in the reader top bar opens S-19; back from it reads 'Volver al lector' and returns to the chapter
- Fix: system Back from S-19 went to Leer instead of the list (stale value in AppShell)
- Tests: JVM view-model and preview tests; instrumented screen and navigation tests (99 run, 0 failures, 1 skipped by design); checked on the emulator with 200% font

### 2026-12-17 — Reading position and history recording (TASK-058)

- The app saves the chapter being read and reopens it at its top after a restart, in the active version (AC-FR005-01)
- A history of up to 100 chapters is kept in the local database, one entry for each chapter and the newest visit first (AC-FR005-02); recorded when a chapter is shown and when the reader stops
- No schema change (database stays at version 1)
- Tests: 349 JVM tests; instrumented run 101 tests, 0 failures, 1 skipped by design

### 2026-12-17 — Reading history drawer (TASK-059)

- A menu button in the reader top bar opens a drawer with the reading history grouped as Hoy, Ayer, Esta semana and Anteriores, each row with the passage, the time and a two-line snippet (AC-FR005-02)
- Tapping an entry opens that passage; a passage that is not in the active version shows 'No está en <version>' and opens the picker with the notice
- The drawer does not take the chapter swipe or the text selection when it is closed
- Tests: JVM and Robolectric tests for the history, groups, times and verse texts; instrumented run 111 tests, 0 failures, 1 skipped by design

## WI-037 — Reader: chapter swipe and free text selection

- **FR:** FR-047
- **Tasks:** TASK-122, TASK-123, TASK-124, TASK-125, TASK-126
- **Acceptance criteria:** AC-FR047-01, AC-FR047-02, AC-FR047-03, AC-FR048-01, AC-FR048-02, AC-FR048-03
- **PRs:** #48, #49, #50, #51, #52, #53
- **Completed:** 2026-12-17
- **Evidence:** closed with WI-016 after the user checked the app on the phone on 2026-12-17; the passage copy format and the selection-to-text mapping are domain code with no Android imports.
- Also covers FR-048 (the acceptance criteria above include AC-FR048-01 to AC-FR048-03).

### 2026-12-17 — Record WI-037 in the SDD documents (TASK-122)

- Added FR-047 (chapter swipe within a book) and FR-048 (free text selection with Copiar, Compartir, Buscar) with their criteria to SPEC.md
- Added WI-037 and TASK-122 to TASK-126 (TASK-127 under WI-024); WI-020 now reuses the copy and share code
- DESIGN.md reverses the 2026-12-16 no-swipe decision and describes the free selection

### 2026-12-17 — Swipe to the neighbouring chapter (TASK-123)

- A horizontal swipe on the reading area opens the next chapter (left) or previous chapter (right) of the same book; the buttons stay
- At the first or last chapter the text only bounces; vertical scrolling never changes the chapter
- The text follows the finger and settles in 250 ms, or snaps when animations are off

### 2026-12-17 — Copy format and selection-to-text mapping (TASK-124)

- Added the passage reference, short version names and the two-line copy format (domain, no Android imports)
- Added the mapping from a selected range to the text to copy: verse numbers left out, the decorative initial put back, verses joined by one space
- No UI change yet; the selection and the toolbar come in TASK-125 and TASK-126

### 2026-12-17 — Free text selection in the reader (TASK-125)

- Long-press selects a word (a verse number selects the whole verse); two handles extend the range across verses
- Floating toolbar with Copiar and Compartir (Buscar hidden until WI-024); tap or back clears; swipe is off while text is selected
- Copiar/Compartir only clear the selection for now (TASK-126 wires them)

### 2026-12-17 — Copiar and Compartir from the selection (TASK-126)

- Copiar puts the passage and its reference, with the short version, on the clipboard; snackbar "Versículo copiado"/"Versículos copiados" only on Android 12 and older
- Compartir opens the system share sheet with the same text; Buscar stays hidden until WI-024

## WI-016 — Reader: book, chapter, and verse navigation

- **FR:** FR-003
- **Tasks:** TASK-053, TASK-054, TASK-055, TASK-121
- **Acceptance criteria:** AC-FR003-01, AC-FR003-02, AC-FR002-01
- **PRs:** #44, #45, #46, #47, #53
- **Completed:** 2026-12-17
- **Evidence:** the gate with `jacocoCoverageVerification` passes (167 tests in `app`, 92.9% of its domain and data lines); 13 chapter loads on the API 26 emulator took at most 426 ms against the 1000 ms limit; the user checked the app on the phone on 2026-12-17.

### 2026-12-16 — Reading domain (TASK-053)

- Added `domain/reading` (repository, use cases, passage availability) and `RoomReadingRepository`, with read-only queries in a new `ReadingDao`; the Room schema is unchanged. The shared query limit and SQLite error mapping moved to `data/db/DbCalls`.
- Decided by the user on 2026-12-16 and recorded in TASKS.md, PLAN.md and DESIGN.md: previous and next stay within one book, no swipe; drop cap on every book; TASK-121 added for the four-tabs card. TASK-121 creates the first `SettingsRepository`, which adr-016 had placed in WI-017.
- Verification: the gate with `jacocoCoverageVerification` passes (167 tests in `app`, 92.9% of its domain and data lines).

### 2026-12-16 — Chapter screen (TASK-054)

- The Leer tab shows a chapter with verse numbers, a decorative first letter on chapter 1 of every book, and Anterior and Siguiente within the book.
- After the first import the reader opens at Génesis 1 with focus on the title; debug builds log the time from selection to first frame.
- Pending before TASK-054 is ticked: the reference-device timing (at most 1 second), the airplane-mode check and the drop cap check on the phone.

### 2026-12-16 — Book, chapter and verse picker (TASK-055)

- Tapping the reader title opens the picker: book, chapter, then an optional verse, or the whole chapter; the reader opens there and scrolls to the verse.
- A passage missing from the version shows the designed not-available message with the books or chapters that exist, and the reading position stays unchanged. Nothing in the app calls it yet; history, typed references and citations will.
- Reina Valera 1858 shows only the New Testament with a note.
- Checked on an emulator (API 26), including 200% font. TalkBack, other themes and the phone are on the end-of-WI checklist.

### 2026-12-17 — Show the four-tabs card once (TASK-121)

- Added the minimal settings repository over the existing setting table (no schema change)
- The Cuatro pestañas card shows under the reader after the first import until the Reader taps Entendido; it never returns
- Installs that imported before this task never see the card

### 2026-12-17 — Chapter screen timing recorded (TASK-054)

- Measured on the API 26 emulator, debug build: 13 chapter loads (Génesis 1 to 12 and Salmos 119), maximum 426 ms, Salmos 119 270 ms; the limit is 1000 ms. This is an emulator figure, not a phone measurement; on the phone the user found the app working properly
- The user checked the app on the phone on 2026-12-17; WI-016 and WI-037 are closed
- Reading works offline by construction: the app declares no INTERNET permission (FR-014)

## WI-015 — Bible text storage and first-launch import

- **FR:** FR-002
- **Tasks:** TASK-047, TASK-048, TASK-049, TASK-050, TASK-051, TASK-052
- **Acceptance criteria:** AC-FR002-01, AC-FR009-01
- **PRs:** #38, #39, #40, #41, #42, #43
- **Completed:** 2026-12-16
- **Evidence:** the gate with `jacocoCoverageVerification` passes (130 tests in `app`, 92.9% of its domain and data lines); `connectedDebugAndroidTest` passes 25 of 25 on API 26; the user confirmed on 2026-12-16 that the app works on the phone.

### 2026-12-16 — TASK-047: adr-016 proposed

- Proposed adr-016: Room 2.8.5 with KSP 2.3.16, Robolectric 4.18.1 on SDK 35, one database with every Release 1 table in schema v1, the Bible CSV files copied into generated assets and imported on first launch, normalizer v1 with ñ distinct from n, three new error codes, time limits without automatic retry, and numbered migrations that never delete user data. On 2026-12-16 the user chose these options; the ADR was proposed for review in PR #38, and the user accepted it the same day (approved by gamug).
- WI-014 closed without the `SettingsRepository` interface and in-memory implementation that adr-015 assigned to it. No screen needs it yet; adr-016 moves it to WI-017.

### 2026-12-16 — TASK-048: Room schema v1

- Added Room 2.8.5 with KSP 2.3.16 and the database `evangeliza.db` version 1 with the 12 tables of adr-016, DAOs for the Bible tables only, and the committed schema `app/schemas/`. Nothing in the app opens the database yet.
- Added Robolectric 4.18.1 on SDK 35 with its Android SDK jar as a locked dependency, so tests run offline. CI workflows are unchanged.
- JaCoCo now records classes without a source location (`isIncludeNoLocationClasses`, excluding only `jdk.internal.*`), approved by the user on 2026-12-16; without it Robolectric coverage reads as zero. The 80% gate is unchanged.
- A failed commit on a deferred foreign key can leave the transaction open on its connection; TASK-051 must roll back explicitly.
- Verification: the gate with `jacocoCoverageVerification` passes (98 tests in `app`, 90.7% of its domain and data lines) and gitleaks finds no leaks. No phone check: nothing on screen changed.

### 2026-12-16 — CSV parser in core (TASK-049)

- Added `core/bible`: `BibleCsvReader` reads the title, license, column line and verse rows of a Bible CSV as a stream, and rejects malformed input with the line number and a reason code, never field contents. Added `VerseId` and `Testament`. Test fixtures use invented text.
- Added the local-only `:core:bibleCsvCheck` task. On the real files it parses 31102, 31102 and 7957 verses (`rvg_2004`, `rv_1909`, `rv_1858`), in strictly increasing order with one name per book.
- Verification: the gate and `jacocoCoverageVerification` pass.

### 2026-12-16 — Text normalizer v1 (TASK-050)

- Added `core/text/TextNormalizer` (adr-016): lowercase, accents removed with ñ kept distinct from n, format characters removed, punctuation as word separators; `NORMALIZATION_VERSION = 1`.
- Verification: the gate and `jacocoCoverageVerification` pass.

### 2026-12-16 — First-launch Bible importer (TASK-051)

- The build copies the CSV files of `bible/` into generated assets with a manifest of sizes and SHA-256 values; the release variant fails when a file is missing, debug and CI pass without them. `.gitignore` and `docs/ENVIRONMENT.md` cover the text.
- Added `domain/bible` (importer, run state) and `data/bible` (asset source, Room store): one transaction per version, progress as a `Flow`, versions with the current normalization version skipped, error codes `storage_full`, `data_damaged` and `timeout`, logs without text. No new dependency.
- A failed commit cannot be rolled back on Android, so the store runs `PRAGMA foreign_key_check` before the commit. A commit that fails for another reason is not recovered until the process restarts (not observed, not tested).
- Verification: the gate with `jacocoCoverageVerification` passes (130 tests in `app`, 92.9% of its domain and data lines). Nothing calls the importer yet; TASK-052 adds the screen.

### 2026-12-16 — First-run import screen (TASK-052)

- Added S-01 (`ui/firstrun`, `ui/AppRoot`): the two steps with progress, the error banner with Reintentar, and the done state before the tabs. A later launch goes straight to the tabs.
- Real import on the API 26 x86_64 emulator (fresh install, debug build): rvg_2004 6.1 s, rv_1909 5.1 s, rv_1858 1.3 s, about 13 s in total; each version is far inside the 120 s limit. The database is about 24 MB plus its write-ahead log.
- Left to WI-016: focus moving to the reader after the import, the S-03 card and opening Génesis 1.
- Verification: the gate with `jacocoCoverageVerification` passes, and `connectedDebugAndroidTest` passes 25 of 25 on API 26. The user confirmed on 2026-12-16 that the app works correctly on the phone. This closes WI-015.

## WI-014 — App foundation: architecture skeleton, navigation shell, and theme tokens

- **FR:** FR-027
- **Tasks:** TASK-043, TASK-044, TASK-045, TASK-046
- **Acceptance criteria:** AC-FR027-01, AC-FR004-01
- **PRs:** #31, #32, #36, #37
- **Completed:** 2026-12-16
- **Evidence:** the gate with `jacocoCoverageVerification` passes (75 tests in `app`) and gitleaks finds no leaks; 10 UI tests pass on an API 26 emulator; the user ran the phone checklist over USB on 2026-12-16 and every item passed.

### 2026-12-16 — TASK-043: adr-015 accepted and the foundation libraries added

- The user started WI-014 on 2026-12-16 before WI-010 and WI-012 were done, so Phase 0 is still open. adr-015 was proposed, and the user accepted it on 2026-12-16 (approved by gamug).
- adr-015 records Compose Material 3 1.5.0 and the Compose UI test libraries 1.13.1 (managed by the Compose BOM), Navigation Compose 2.10.2, lifecycle-viewmodel-compose and lifecycle-runtime-compose 2.11.1, and kotlinx-coroutines (core, android, test) 1.11.0, each under Apache 2.0, plus these decisions: manual dependency injection through an `AppContainer`, string navigation routes, and local-only instrumented tests with CI unchanged (Q20).
- The user approved Q9 (the settings are behind an interface with an in-memory version in WI-014 and a Room table in WI-015, with no Room dependency now) and Q10 (Robolectric, added to the catalog in WI-015 together with Room). The Q9, Q10 and Q20 rows of `.sdd/PLAN.md` now say so.
- The libraries are in `gradle/libs.versions.toml` and `app/build.gradle.kts` (`core` is unchanged). `app/gradle.lockfile` was rewritten; a second `--write-locks` run left it unchanged.
- Verification: the lock is stable on a second run, the pre-commit gate passes, `validate_config.py check` and `render --verify` pass, and `python -m unittest discover -s tests` passes. The Code stage was done inline, because the change is a catalog and build edit that follows the accepted ADR line by line.

### 2026-12-16 — TASK-044: package skeleton, AppContainer and the domain boundary test

- Added the `domain`, `data` and root-package skeleton under `io.github.gamug.evangeliza`: `DispatcherProvider`, `ErrorCode` (unknown, validation, storage, network), `DomainException`, the `Secret` marker (its `toString` is always `***`), `AppLogger` with `RedactingLogger` (masks `Secret` values and registered secrets in tag, message, fields and stack traces, and adds an error code to every logged failure), `AndroidLogSink`, `AppContainer`, `DefaultAppContainer` and `EvangelizaApp` (registered in the manifest).
- Added the boundary test: `DomainBoundaryTest` scans the real `domain` tree and fails on any import of `android`, `androidx`, `data` or `ui`; `DomainImportCheckerTest` covers wildcard, aliased, backticked, indented and near-miss imports.
- The JaCoCo gate of `app` now fails when no `domain` or `data` class matches, like the `core` gate.
- Verification: a deliberate `import android.util.Log` in `ErrorCode.kt` made `domainImportsNoAndroidDataOrUi` fail and was removed by hand; the gate with `jacocoCoverageVerification` passes (50 unit tests in `app`) and gitleaks finds no leaks. No new dependency.

### 2026-12-16 — TASK-045: theme tokens, bundled fonts and the debug theme sample

- Added `ui/theme`: the light, dark and sepia palettes of `docs/DESIGN.md`, the Material 3 mapping (roles without a token reuse approved tokens, no dynamic color), the typography, the 7 reader font steps and 3 line heights, and `EvangelizaTheme`. `MainActivity` is unchanged until TASK-046.
- Added a debug-only theme sample activity with its own launcher icon; the release manifest does not contain it.
- Font license record. Both files come from github.com/google/fonts (main), are used unmodified and are SIL OFL 1.1; the license texts ship in `app/src/main/assets/licenses`.
- Source Serif 4, upstream `SourceSerif4[opsz,wght].ttf`, 1,209,508 bytes, SHA-256 `97b2d4da6e3cb494b5a1e66ae176914d852ccabef49e0c02c0df25f3e39aca0b`. Copyright 2014 The Source Serif 4 Project Authors (https://github.com/adobe-fonts/source-serif).
- UnifrakturCook, upstream `UnifrakturCook-Bold.ttf`, 42,688 bytes, SHA-256 `ea002fa9c65f1a612af100e00d87ab65f16381f450020ec3d021f3dbf79a6dcd`. Copyright (c) 2010, j. 'mach' wust, with Reserved Font Name UnifrakturCook. Copyright (c) 2009, Peter Wiegel.
- The stale placeholder-font sentence of the Typography section of `docs/DESIGN.md` was updated (approved by the user with the merge of this task, 2026-12-16).
- No new dependency. Verification: the gate with `jacocoCoverageVerification` passes (75 tests in `app`) and gitleaks finds no leaks. The user ran the device checklist over USB on the Galaxy S24 FE with the debug APK of commit `9cfc380` on 2026-12-16, and every item passed.

### 2026-12-16 — TASK-046: the navigation shell

- Added the four-tab shell (Leer, Buscar, Argumentar, Ajustes) with the mockup icons as vector drawables, a bottom bar that matches the mockups (accent and bold for the selected tab), title-only placeholder screens, Spanish string resources, and `EvangelizaTheme` with edge-to-edge in `MainActivity`.
- Back at the root of Buscar, Argumentar or Ajustes returns to Leer and keeps that tab's state (user's decision of 2026-12-16). `docs/DESIGN.md` now says that the bottom bar's selected tab is bold and accent colored, and that tabs inside a panel are underlined.
- No new dependency. Verification: the gate with `jacocoCoverageVerification` passes and gitleaks finds no leaks. On an API 26 emulator (google_apis x86_64) the 10 UI tests of the `ui` package pass, and a manual check of the launch screen, rotation, 200% font, Back and the debug theme sample passed. The user ran the phone checklist on the Galaxy S24 FE and every item passed.

- Removed the debug theme sample of TASK-045 on the user's decision of 2026-12-16: its second launcher icon could be started by the installer's Open button and hid the app. TASK-054 now records how the decorative initial must be drawn.
- The full instrumented suite passed on 2026-12-16 on an Android 17 (API 37.2, 16 KB pages) emulator after the removal: 11 tests, 0 failures, 0 skipped, including the ONNX spike test. TASK-046 is done, which completes WI-014.

## WI-013 — Design the Release 1 UX/UI

- **FR:** FR-027
- **Tasks:** TASK-032, TASK-033, TASK-034, TASK-035, TASK-036, TASK-037, TASK-038, TASK-039, TASK-040, TASK-041, TASK-042
- **Acceptance criteria:** AC-FR027-03
- **PRs:** #18, #21, #22, #23, #24, #25, #26, #27, #28, #29, #30
- **Completed:** 2026-12-16
- **Evidence:** the contrast script printed 75 rows with 0 failures; `docs/design` holds 21 HTML files and the check script printed FAILS 0 (4008 texts in 126 states of 20 mockups, 0 mismatches); the mockups open offline in headless Chromium with 0 external requests; 172 repository tests pass; the user approved the design at the TASK-042 review.

### 2026-12-15 — Design the Release 1 UX/UI (from TASK-032)

- TASK-032: the brainstorming session with the user ran on 2026-12-15 through groups A to M, and `docs/DESIGN.md` now holds only the Decisions section with every answer, plus the open items. The user confirmed the Decisions section on 2026-12-15, so TASK-032 is checked. The user also amended Q2: the reference device for WI-010 is a Samsung Galaxy S24 FE (8 GB) with the memory of the app limited to simulate a 4 GB phone, instead of a physical 4 GB phone of about 2021.

### 2026-12-16 — Design the Release 1 UX/UI (from TASK-033)

- TASK-033: `docs/DESIGN.md` now holds, after the unchanged Decisions section, the screen inventory S-01 to S-24 (each with its FR and AC IDs, entry points, back behavior and mockup file), the navigation map, the first-run flow and the mapping of the 31 Release 1 FRs (FR-002 to FR-027, FR-034, FR-035, FR-038, FR-045, FR-046). The inventory has 20 own-file views plus `index.html`, so TASK-041 must find 21 HTML files.
- The user answered Q1, Q2, Q5 and Q10 on 2026-12-16: eight verse-menu actions with Compartir added, one Leer drawer with two tabs, a settings list with six sub-screens, and two sheets for the citation preview and the answer. The other questions (Q1b, Q1c, Q3, Q4, Q6 to Q9, Q11, Q12) use defaults that are recorded in the Screen decisions subsection and are to be confirmed at the TASK-042 review. The Decisions section is unchanged.
- Verification: the Release 1 FR check found 31 FRs in SPEC.md and none missing from the mapping; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `validate_config.py check`, `render --verify` and `python -m unittest discover -s tests` pass (172 tests); the gate result is reported in the pull request.
- No .env value was read.

- TASK-034: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the Visual system: the light, dark and sepia colour tokens (CSS custom properties, reused by the Compose theme with the same names and hex values), the reading and UI typography scales, the 7 reader font steps (14, 16, 18, 19, 22, 26, 30 sp, default 19) and the 3 line-height steps (1.3, 1.5 default, 1.7), spacing, shapes, elevation, motion, touch targets (48 dp), the highlight colours per theme and the verse-number style. The palette is the reader preview the user approved on 2026-12-16, except the changes listed in 'Changes from the approved preview'. The contrast table has 75 pairs (25 per theme) computed with the WCAG 2.x formula by a script that was not committed; none fails and the lowest ratio is 4.65 (dark --accent on --hl-y). The three open design questions (dark snackbar colours, smallest verse-number size, selected-and-highlighted verse) use defaults to be confirmed at the TASK-042 review. The reading serif and the blackletter initial are system-font placeholders until TASK-042; the candidates are listed and no font or dependency was added.
- Verification: the contrast script printed 75 rows with 0 failures; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `validate_config.py check`, `render --verify`, `python -m unittest discover -s tests` and the pre-commit gate pass.
- No .env value was read.

- TASK-035: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the Mockup conventions (file naming; the shared style, icon and script blocks copied unchanged into every mockup, canonical in `docs/design/reader.html`; the theme, state, font-step, line-height, width, scale, annotation and compare controls of group K, also available as URL fragment parameters; the 412 dp frame with the 360 dp check; the numbered AC annotations; the audit; the Bible sample block) and the specifications of S-02 with S-03, S-04 with S-05 and S-06, with their states, copy (marked propuesta where not in SPEC.md) and AC coverage. `docs/design/reader.html`, `docs/design/picker.html` and `docs/design/history.html` are new, self-contained and offline, use only the Visual system tokens, and show the three themes, the 14 and 30 sp steps and their key states. The Bible sample text is Reina Valera 1909 and 1858 only, copied verbatim from `bible/`. The user had not answered the eight TASK-035 questions, so the recommended option of each was applied on 2026-12-16 and recorded in `docs/DESIGN.md` as "default, to be confirmed at the TASK-042 review". No dependency, font or image was added.
- Verification: the TASK-035 external-request grep prints nothing; the check script (not committed) found the shared blocks identical in the three files, the theme blocks equal to the Color tokens table, the HTML balanced with unique IDs, every sample verse equal to the CSV, and the five ACs (AC-FR027-03, AC-FR003-01, AC-FR003-02, AC-FR005-02, AC-FR002-01) on mockup elements; the files opened offline (network blocked) in Microsoft Edge 159.0.4402.55 headless with the frame at 360 and 412 dp (the headless window cannot be narrower than about 500 px, so the Ancho control was used) and the audit printed PASS for each file (0 warnings at 200 %, so none are left to TASK-040); `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `validate_config.py check`, `render --verify`, `python -m unittest discover -s tests` (172 tests) and the pre-commit gate pass.
- No .env value was read.

- TASK-036: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the specification of S-08 (the verse menu with eight actions, the Copiar versículo format, the highlight strip and the indicators on a verse), S-09 with S-10 (the note editor and the remove confirmations), the write failure of FR-012 and S-07 (the bookmarks and notes list), with their states, copy (marked propuesta where not in SPEC.md), accessibility notes, AC coverage and the defaults V-1 to V-14. `docs/design/verse-menu.html`, `docs/design/note-editor.html` and `docs/design/annotations.html` are new, self-contained and offline, use only the Visual system tokens and the shared blocks copied unchanged from `reader.html`, and show the three themes and every state. The Bible sample text is only rows already verbatim in `reader.html` and `history.html`, because `bible/` is absent from the checkout. The user had not answered the open TASK-036 questions, so the recommended option of each was applied and recorded in `docs/DESIGN.md` as a default to be confirmed at the TASK-042 review. No dependency, font or image was added.
- Verification: the external-request grep prints nothing; the three files opened offline (every non-file request blocked) in headless Chromium with 0 external requests and 0 console errors; the audit printed PASS for each file at 412 and 360 dp in the three themes; each of AC-FR027-03, AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02 and AC-FR012-01 has an annotated element; the shared blocks are byte-identical to `reader.html`; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `python -m unittest discover -s tests` passes (172 tests). The initial letter uses a font stack that falls back to Georgia where no blackletter font is installed, as in TASK-035.
- No .env value was read.

- TASK-037: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the specification of S-11 (Buscar: the query box, the result row, the relevance indicator, the "coincidencia exacta" mark, the arrangement of exact and meaning results, direct references, and the loading, empty and unavailable states) and S-12 (the vector download offer, progress, verification, interruption, failure and failed check), with their states, copy (marked propuesta where not in SPEC.md), accessibility notes, AC coverage and the defaults W-1 to W-21. `docs/design/buscar.html` and `docs/design/vector-download.html` are new, self-contained and offline, use only the Visual system tokens and the shared blocks copied unchanged from `reader.html`, and show the three themes and every state. The Bible sample text is only rows already verbatim in the existing mockups, so the AC queries "Jesús lloró" and "El perdón de los enemigos" are replaced by stand-in queries and the relevance labels are examples, not computed scores. No requirement limits the download to Wi-Fi, so the mobile-data notice is a proposal (W-12). The user had not answered the open TASK-037 questions, so the recommended option of each was applied and recorded in `docs/DESIGN.md` as a default to be confirmed at the TASK-042 review. No dependency, font or image was added.
- Verification: the external-request grep prints nothing; the two files opened offline (every non-file request blocked) in headless Chromium with 0 external requests and 0 console errors; the audit printed PASS for each file at 412 and 360 dp in the three themes; the shared blocks are byte-identical to `reader.html`; each of AC-FR027-03, AC-FR013-01, AC-FR014-01, AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR017-01, AC-FR038-01, AC-FR045-01, AC-FR045-02 and AC-FR046-01 has an annotated element; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `python -m unittest discover -s tests` passes (172 tests). At 200 % the shared tab bar labels run together, as in `reader.html`, and are left to a shared-CSS fix.
- No .env value was read.

- TASK-038: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the specification of S-13 (Argumentar: the top bar, the message layout, the input, sending, the answer structure with its label, quotes, verified chips, "Interpretación" and the "Tradiciones" note, the dropped-citation note with Detalles, and the four failure states offline, auth, rate-limit and timeout), S-14 (the one-time notice that the question and the verses go to the AI provider), S-15 (the citation preview, including the merged range chip) and S-24 (the answer sheet with Copiar, Compartir and Guardar, and the Copiar format), with their states, copy (marked propuesta where not in SPEC.md), accessibility notes, AC coverage and the defaults C-1 to C-20. `docs/design/argumentar.html`, `docs/design/citation-preview.html` and `docs/design/answer-sheet.html` are new, self-contained and offline, use only the Visual system tokens and the shared blocks copied unchanged from `reader.html`, and show the three themes and every state. The Bible text is only Efesios 2:8-10 and Santiago 2:17 from `bible/rv_1909.csv`, copied verbatim (Romanos 3:28 is only a chip); the sample answer is written for the mockup and is not model output. The user had not answered the open TASK-038 questions, so the recommended option of each was applied and recorded in `docs/DESIGN.md` as a default to be confirmed at the TASK-042 review; two points for the user are recorded there (Guardar with "Guardar historial" off, and references written without a tag). No dependency, font or image was added.
- Verification: the external-request grep prints nothing; the check script (not committed) found the shared blocks identical to `reader.html`, no hex or rgba in the per-file CSS, the HTML balanced with unique IDs, every sample verse equal to the CSV, the annotations equal to the legends, and each of AC-FR027-03, AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR025-02 and AC-FR027-01 on an annotated element; the three files opened offline (host resolution blocked) in Microsoft Edge 159.0.4402.55 headless with the frame at 360 and 412 dp (the headless window cannot be narrower than about 500 px, so the Ancho control was used) and `#audit=1` and `#audit=strict` printed PASS for each file at 100 % and 200 % with no warnings (11, 3 and 3 states); `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `validate_config.py check`, `render --verify` and `python -m unittest discover -s tests` (172 tests) pass; the pre-commit gate (`./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug` and `gitleaks detect`) passes. In the clipboard state of `answer-sheet.html` the box that stands for the clipboard covers part of the sheet, as in `verse-menu.html`.
- TASK-039: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the specification of S-01 (the first-run import with progress, error and done), S-16 (saved chats with deletion, Borrar todo and the "Guardar historial" toggle), S-18 (the version list with license notes, the 1858 alert and the load failure), S-19 (theme, font size and line spacing), S-21 (provider and masked key) and S-22 (Guardar historial and Borrar todo), with the common Settings controls, their states, copy (marked propuesta where not in SPEC.md), accessibility notes, AC coverage and the defaults X-1 to X-28. `docs/design/first-run.html`, `docs/design/saved-chats.html`, `docs/design/settings-versions.html`, `docs/design/settings-reading.html`, `docs/design/settings-ai.html` and `docs/design/settings-privacy.html` are new, self-contained and offline, use only the Visual system tokens and the shared blocks copied unchanged from `reader.html`, and show the three themes and every state. The only Bible sample text is Reina Valera 1909 Génesis 1:1-2 in the S-19 preview, copied verbatim from `reader.html`. The license notes are marked placeholders because `bible/` is absent from the checkout. S-17, S-20, S-23 and S-24 are in the inventory but no task builds them, so taps toward them show hints, and this is recorded for the user. The user had not answered the open TASK-039 questions, so the recommended option of each was applied and recorded in `docs/DESIGN.md` as a default to be confirmed at the TASK-042 review. No dependency, font or image was added.
- Verification: the external-request grep prints nothing; the six files opened offline (every non-file request blocked) in headless Chromium with 0 external requests and 0 console errors; the audit printed PASS for each file at 412 and 360 dp in the three themes; the shared blocks are byte-identical to `reader.html`; each listed AC and AC-FR027-03 has an annotated element; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `python -m unittest discover -s tests` passes (172 tests). At 200 % the shared tab bar labels run together, as in `reader.html`, and are left to a shared-CSS fix.
- No .env value was read.

- TASK-040: `docs/DESIGN.md` now holds, after the unchanged earlier sections, the state matrix of the 24 screens S-01 to S-24 (loading, empty, error and offline, each with the mockup state that shows it, "n/a" with the reason, or a proposed missing state), the check of the 17 existing mockups against it, the Spanish copy inventory (802 strings of the 17 mockups, plus 5 TalkBack-only strings, each with its screen ID and the status SPEC, propuesta or datos, generated by a script from the visible text of every state and not committed), the writing rules and the inconsistencies found, and the accessibility requirements A-1 to A-16 (touch targets, contrast, largest font scale, TalkBack labels for verse numbers, citations and the relevance indicator, no information by color alone, live regions, focus, reduced motion) with the checks that need a device. The defaults Y-1 to Y-16 are recorded as defaults to be confirmed at the TASK-042 review. The rows and strings of S-13, S-14, S-15 and S-24 come from the merged TASK-038 mockups; S-17, S-20 and S-23 have no task, so their rows and strings are not filled. Three status labels in the TASK-038 copy table (Verificada, Interpretación, Se omitieron…) are propuesta here, and the verse texts copied from `bible/` could not be checked because `bible/` is not in the repository. No mockup, dependency, font or image was changed or added.
- Verification: the matrix has one row for each of S-01 to S-24 and every inventory row has a status (checked by a script); the state ids were read from each mockup's state selector; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `python -m unittest discover -s tests` passes (172 tests).
- No .env value was read.

- TASK-041: `docs/design/index.html` is complete (the 21st file: self-contained, offline, the three theme blocks of `reader.html` and no other color; 20 cards in the five areas of the bottom bar, each with its screen IDs, title, file, AC IDs and a link per state; a Claro, Oscuro and Sepia switch that travels in the fragment). On 2026-12-16 the user widened the task to build the three Settings mockups that no task had: `settings.html` (S-17, six rows in the order of group G), `settings-search.html` (S-20, a stepper from 5 to 30 in steps of 5, with a write-error state) and `settings-about.html` (S-23, the about card and the license sections with marked placeholders). The user also chose option C: the links that were hints now open the mockups (every sub-screen back, the Aa button, "Ajustes de búsqueda", the settings link of Argumentar and the tab bars of the TASK-035 to TASK-039 files) AND the copy inconsistencies of TASK-040 are fixed (Y-5 times of saved-chats.html, Y-6 ellipses, Y-7 "Inténtalo de nuevo." removed, Y-8 close and cancel labels, Y-11 periods, Y-15 lowercase colour names, Y-16 one privacy sentence, the "(propuesta)" labels of history.html and the "coincidencia exacta" chip read right after the relevance label in buscar.html). The proposed gap states are built: `saving` and `remove-error` in note-editor.html, `loading`, `load-error` and `rename-error` in saved-chats.html and `write-error` in settings-ai.html; the failure of S-24 is skipped by the user's decision. `docs/DESIGN.md` now holds, after the unchanged earlier sections, the specification of S-17, S-20 and S-23, the added states and matrix rows, the index, the review procedure with its results, the inventory additions (89 textos) and the 23 replaced rows, a table of corrections to earlier lines, and the defaults Z-1 to Z-24 to confirm at the TASK-042 review (including Z-24: the license note is a Spanish note, not the English CSV header verbatim). No dependency, font, image, ADR, schema, CI, hook or secret changed; the shared CSS, sprite and JS blocks stay at v1 and are identical in the 20 mockups. The tab bar at 200 % (Y-10) and the overlap audit (Y-12) are not applied, because they need a shared v2.
- Verification: the external-request grep prints nothing and neither does the grep for the old texts; `docs/design` holds 21 HTML files; the check script (not committed) printed FAILS 0: the copy check read 4008 texts in 126 states of the 20 mockups with 0 mismatches and 3 WARN (inventory rows that no state shows), every BIBLE row (83) equals `bible/rv_1909.csv` or `bible/rv_1858.csv`, the shared blocks and the theme blocks of the 21 files are as required, the index equals the screen inventory, and every state is in the matrix; `#audit=1` and `#audit=strict` print PASS for the 20 files in Edge 159.0.4402.55 with every non-file request blocked; `git diff -U0 master -- docs/DESIGN.md` shows no removed line; `validate_config.py check` and `render --verify` pass, `python -m unittest discover -s tests` ran 172 tests OK, and the pre-commit gate (`ktlintCheck detekt lint testDebugUnitTest assembleDebug` and `gitleaks detect`) passed with no leaks found.
- No .env value was read.

### 2026-12-16 — TASK-042: the design and the mockups are approved

- On 2026-12-16 the user (gamug) reviewed the 21 mockups and `docs/DESIGN.md` and approved them. `docs/DESIGN.md` has a new `## Approval` section with Approved by, Approved on, Approved commit (`79a9249`), the list of approved mockups and the decisions of the review: UnifrakturCook for the initial, Source Serif 4 for the reading text, Guardar disabled with a hint when "Guardar historial" is off, references without a tag stay plain text, the tab bar at 200 % and the Spanish license note accepted as designed, and every default (Q, V, W, C, X, Y and Z series) approved as written.
- Every proposal status in `docs/DESIGN.md` and in the state labels of the mockups is now "aprobada". No font file, dependency, ADR, schema, CI, hook or secret changed. WI-013 is complete.
- Verification: `grep -c propuesta docs/DESIGN.md` prints 0; the external-request grep of TASK-035 prints nothing; `git diff -U0 master -- docs/DESIGN.md` removes only status wording; the gate and the SDD checks are in the pull request.

## WI-011 — Spike: Google Play install size (RSK-018)

- **FR:** FR-013
- **Tasks:** TASK-029, TASK-030
- **Acceptance criteria:** AC-FR013-06
- **PRs:** #19, #20
- **Completed:** 2026-12-15
- **Evidence:** `Verdict: PASS` in `docs/spikes/rsk-018-play-size.md`: the compressed download is at most 120718544 bytes against 500MB for the base module, so no asset pack was prototyped.

### 2026-12-15 — Spike: Google Play install size (from TASK-029)

- Google Play limits, read from the official pages on 2026-12-15 (access date for every row). The pages are `https://developer.android.com/guide/playcore/asset-delivery` ("Other Play guides | Android Developers", last updated 2026-10-06 UTC), `https://developer.android.com/guide/app-bundle` ("About Android App Bundles", last updated 2026-11-16 UTC), `https://developer.android.com/tools/bundletool` (last updated 2026-08-28 UTC) and the Play Console Help article `https://support.google.com/googleplay/android-developer/answer/9859372` ("Optimize your app's size and stay within Google Play app size limits"; the page shows no last-updated date in its static text). The pages do not disagree.
- L1 base module: 500MB. L2 individual asset packs: 1.5GB. L3 cumulative total for all modules and install-time asset packs: 4GB. L4 asset packs delivered on-demand or fast-follow: 30GB cumulative (the pack limit is the 1.5GB of L2); the total maximum compressed download size for apps on Google Play is 34 GB. L5 maximum total: 34 GB (4GB install plus 30GB on-demand or fast-follow). L6 number of asset packs: "The maximum number of asset packs in an individual app bundle is 100". L7 what is measured: "All Google Play size limits are based on the compressed download size, as calculated by Play Console upon uploading your app bundle", and bundletool "uses a similar (but not identical) calculation"; the app-bundle page says the "total size of the compressed APKs required to install your app (for example, the base APK + configuration APKs) must be no more than 4 GB" and "Asset packs don't contribute to this size limit, but they do have other size restrictions". Install-time asset packs count in the app size shown on Google Play; fast-follow and on-demand packs do not. L8 other notes: apps larger than 1GB must target minimum SDK 21 or higher; above 200MB users on mobile data see a non-blocking dialog; the asset-delivery page says the limits apply separately to each texture format when Texture Compression Format Targeting is used; the page does not list country, device or API differences for these limits.
- Pin: bundletool 1.18.3 (approved by the user on 2026-12-15, developer machine only, never CI, hooks or the app), `bundletool-all-1.18.3.jar`, 32520401 bytes, SHA-256 `a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29`, equal to the GitHub release `assets[].digest`. Git-ignored through the new rule `/tools/bundletool/`; the pin, the download block and the procedure are in `docs/ENVIRONMENT.md` (section `Play size measurement (bundletool)`).
- Experiment in a detached worktree of `master` outside the repository (removed afterwards, `git worktree list` shows only the main checkout), assets copied in `app/src/main/assets/`, never committed or uploaded. Input sizes in bytes: model `intfloat-multilingual-e5-small_quantized.onnx` 118322512 (SHA-256 `4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38`, `sha256sum -c` OK), `tokenizer.json` 17082821, `special_tokens_map.json` 280, `tokenizer_config.json` 1172, `config.json` 681 (model folder 135407466); `rvg_2004.csv` 4710840 (31102 verse rows, recounted), `rv_1909.csv` 4688310, `rv_1858.csv` 1115562 (three texts 10514712); vectors stand-in `rvg_2004.vec` 12196080 (31102 x 384 int8 = 11943168, plus scales 31102 x 4 = 124408, plus verse-id table 31102 x 4 = 124408, plus header reserve 4096; random bytes with seed 20261215, SHA-256 `2b4c2733711d0ffa519ce259a6b5df11905adb0b108cdbb442cae44d419c6235`). Assets total: 152314386 with the RVG text only, 158118258 with all three texts. No hashes of the licensed texts are recorded.
- Measured with `./gradlew bundleRelease` (unsigned release build type as in `master`, no R8, no resource shrinking; it built without a signing error and `lintVitalRelease` passed). Variant A (`master` unchanged): `.aab` 163239086 bytes; `get-size total` MIN 116644771, MAX 120718544 (compressed bytes); with `--dimensions=ABI,SCREEN_DENSITY,LANGUAGE,SDK` 6216 rows (SDK groups 26-28, 29-31, 32-) with the same MIN and MAX (armeabi-v7a smallest, x86_64 largest); with the device spec arm64-v8a, es-ES, 420 dpi, SDK 34 (hand-written; RAM is not a device-spec field): 117964781; universal APK 255306710 bytes (uncompressed file size, for information). Variant B (A plus `androidResources { noCompress += listOf("onnx", "vec") }`): `.aab` 163239099; MIN 116625506, MAX 120700681; 6216 rows with the same MIN and MAX; device spec 117946918; universal APK 295627734. Variant C (R8 and resource shrinking) was not run: the largest base size, 120718544, is about 24% of the 500MB limit L1, which is not within 10% of it.
- Commands (run from the worktree, the jar from the main checkout): `BT="java -jar tools/bundletool/bundletool-all-1.18.3.jar"`, `$BT help get-size`, `$BT help build-apks`, `$BT build-apks --bundle=$AAB --output=app.apks --overwrite`, `$BT get-size total --apks=app.apks` (also with `--dimensions=ABI,SCREEN_DENSITY,LANGUAGE,SDK` and with `--device-spec=arm64-4gb.json`), `$BT build-apks --bundle=$AAB --output=universal.apks --mode=universal --overwrite`. `bundletool help get-size` and the bundletool page show that `get-size total` takes `--apks`, not `--bundle`, so the TASK-029 command text in `.sdd/TASKS.md` was corrected to add the `build-apks` step.
- Provisional comparison for TASK-030 (the verdict is left to TASK-030): with the RVG text, the two other texts, the model and an upper-bound vectors file all in the base module, the compressed download is at most 120718544 bytes against 500MB for the base module (L1) and 4GB for the install total (L3), so the install fits Google Play's documented hard limits in both variants and no asset pack is needed to meet them. The bundletool figure is an estimate, "similar (but not identical)" to Play Console.
- No master build file changed (the `noCompress` edit existed only in the removed worktree), no Kotlin, Gradle or CI change. The user's untracked file and the four modified lockfiles are not part of this change.
- No .env value was read.

- TASK-030: no asset pack was prototyped, because the base module is far below its limit (at most 120718544 bytes against 500MB). `docs/spikes/rsk-018-play-size.md` records the limits, sizes, the chosen delivery (everything in the install, adr-006) and `Verdict: PASS`. WI-011 is complete.

## WI-009 — Spike: Kotlin tokenizer parity (RSK-006)

- **FR:** FR-013
- **Tasks:** TASK-022, TASK-023, TASK-024, TASK-025
- **Acceptance criteria:** AC-FR013-04
- **PRs:** #14, #15, #16, #17
- **Completed:** 2026-12-15
- **Evidence:** `Verdict: PASS` in `docs/spikes/rsk-006-tokenizer-parity.md`: the Kotlin tokenizer matches the oracle on 41 lines and `:core:tokenizerParity` passes on the full corpus, while a one-id mutation fails with `Verdict: FAIL`; 171 repository tests pass.

### 2026-12-15 — Spike: Kotlin tokenizer parity (from TASK-022)

- TASK-022: added the module `core` (plugin `org.jetbrains.kotlin.jvm` 2.5.0 as the catalog alias `kotlin-jvm`, `core/gradle.lockfile`, one new line in `buildscript-gradle.lockfile`), `app` depends on it, and the CI lockfile step names `:core:dependencies`. Mutation checks: a broken core test fails `testDebugUnitTest`, an untested class fails `jacocoCoverageVerification` (ratio 0.66 against 0.80), a no-match package fails the guard, a trailing space fails ktlint, an unused private function fails detekt. The runtime classpath of `core` has no Android artifact. The full gate and gitleaks pass.

### 2026-12-15 — TASK-023: Produce reference token IDs with the oracle

- Added `scripts/tokenizer_oracle.py` (commands `encode`, `fixture`, `corpus`) and its tests `tests/test_tokenizer_oracle.py`, which run in CI without the package. The oracle package is `tokenizers` 0.23.3 (Q6), pinned in adr-014, installed on the developer machine only. The first candidate, 1.0.0, has no stable release; the user approved 0.23.3 on 2026-12-15.
- Added the fixture `core/src/test/resources/tokenizer/` (`input.txt`, `expected.jsonl`, `manifest.json`): 17 lines from public domain verses (Reina Valera 1858 and 1909) and hand-written queries, with the `query: ` and `passage: ` prefixes, accents, ñ, punctuation, numbers, old spellings, and one line longer than the maximum length of 512 tokens.
- Other changes: the `/tokenizer-oracle/` rule in `.gitignore`, an `eol=lf` rule for the fixture folder in `.gitattributes`, the `Tokenizer oracle` section in `docs/ENVIRONMENT.md`, adr-014.
- Verification: `scripts/tokenizer_oracle.py` with `tokenizers` 0.23.3 on Python 3.12: `fixture --check` exits 0, two `encode` runs are byte-identical to `expected.jsonl` (SHA-256 `8aedac7f9f136b037d4a5d856d5945512e575464ad70c2b60311d77b45abdb55`), 171 repository tests pass with and without the package, the maximum length is 512, bos is 0 and eos is 2, the long fixture line has 817 tokens and is cut to 512, and a `corpus` smoke run wrote 7957, 31102 and 31102 verse lines. The full gate and gitleaks pass.

### 2026-12-15 — TASK-024: Implement the Kotlin tokenizer

- Added the pure Kotlin tokenizer to `core` (`E5Tokenizer`, `E5TokenizerLoader`, the strict JSON reader in `core.json`, the added-token splitter, the Precompiled charsmap normalizer with a darts-clone trie, the Metaspace pre-tokenizer and the Unigram model with fused unknown tokens). It loads the real vocabulary at runtime from the model folder, rejects any tokenizer.json feature it does not implement with an `UNSUPPORTED tokenizer.json` error, and adds no dependency.
- Tests: hand-made tiny vocabulary and tiny charsmap tests for each part, CI-safe fixture file checks (`FixtureFilesTest`), and the local-only `TokenizerFixtureTest`, run with `./gradlew :core:tokenizerFixture`, which compares the Kotlin ids with the TASK-023 fixture and the new edge fixture (`edge-input.txt`, `edge-expected.jsonl`, generated with `scripts/tokenizer_oracle.py encode`) on the real model files. The `test` task excludes that test, so CI is unchanged.
- Verification: the Kotlin tokenizer in `core` (no new dependency, `core/gradle.lockfile` unchanged) matches the oracle on all 41 lines (17 fixture lines and 24 edge lines, including accents, ñ, old spellings, digits, the double space, and the line cut to 512 ids) with `./gradlew :core:tokenizerFixture`; a missing model folder and a changed expected id both fail with a clear message; every `core` class is above 80% line coverage; the full gate, gitleaks and the 171 repository tests pass.

### 2026-12-15 — TASK-025: Run full parity and write the spike report

- Added the local-only task `./gradlew :core:tokenizerParity` and its test `TokenizerParityTest` (not run by `test`, so CI is unchanged), with a strict Kotlin CSV reader that mirrors `parse_bible_csv` (`BibleCsv`), the query reader (`QueryLines`), the oracle manifest and line parser (`OracleOutput`), the integrity checks (`OracleChecks`, messages `MISSING`, `STALE`, `CORRUPT` and `INPUT`) and the pure comparison and report code (`ParityCheck`). `scripts/tokenizer_oracle.py corpus` now also writes `input_sha256` and `texts_sha256` per file. The committed `parity-queries.txt` (43 provisional queries, no verse text) and the CSV golden files `csv-cases.csv` and `csv-cases-expected.jsonl` (read by both the Kotlin `BibleCsvTest` and the new Python `CsvCasesFixtureTest`) were added. The report redacts the token-ID windows of RVG 2004 as `[redacted, licensed]`.
- Counts: `rv_1858` 7957, `rv_1909` 31102, `rvg_2004` 31102 and `queries` 43 rows compared, 0 mismatches in each, 0 lines at the maximum length of 512.
- Verdict: PASS (`docs/spikes/rsk-006-tokenizer-parity.md`), so the adr-005 Python build fallback is not needed. WI-009 is complete.
- Other records: TASK-089 now re-runs `:core:tokenizerParity` on the approved query set; the PLAN WI-009 text records the approval of Q4; two line breaks in `.sdd/TASKS.md` (TASK-023 and TASK-024) were restored.
- Verification: the stale `tokenizer-oracle/` failed with `STALE ... model_files missing` before regeneration; two `corpus` runs wrote the same `manifest.json`; `:core:tokenizerParity` passed; a one-id mutation of `rv_1909.jsonl` failed with `first difference at index 1` and `Verdict: FAIL`, the same change without the manifest rewrite failed with `CORRUPT`, and a missing bible folder failed with `MISSING`. `ktlintCheck detekt lint testDebugUnitTest assembleDebug`, `testDebugUnitTest jacocoCoverageVerification`, `gitleaks detect`, `validate_config.py check` and `render --verify` passed, and `python -m unittest discover -s tests` ran 172 tests, OK (164 `core` tests, none skipped). No .env value was read.

## WI-006 — Automate environment reproduction

- **FR:** FR-001
- **Tasks:** TASK-015, TASK-016
- **Acceptance criteria:** AC-FR001-06
- **PRs:** #8, #13
- **Completed:** 2026-12-15
- **Evidence:** in a fresh clone `sh scripts/init.sh` and `--verify` exit 0 and a rerun leaves a clean `git status`; missing prerequisites exit 1 with a Fix line; hook mutations (bad commit message, staged secrets, ktlint violation) are blocked; `scripts/test-hooks.sh` passes, gitleaks finds no leaks in the history, and the Gradle gate, `validate_config.py check`, `render --verify` and the repository tests pass.

### 2026-12-15 — Automate environment reproduction (TASK-015, TASK-016)

- Hooks (`.githooks/`, enabled per clone with `core.hooksPath`): `commit-msg` checks `type(scope): summary [FR-###][WI-###][TASK-###]` with a required scope, and accepts Git's default merge subjects and unwraps `Revert`, `fixup!`, `squash!` and `amend!` subjects; `pre-commit` scans the staged changes with gitleaks, then runs the configured gate `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect`; `pre-push` runs the CI gates in CI order, including `jacocoCoverageVerification`. The hooks check the working tree. `config.yaml` is unchanged.
- `scripts/init.sh` checks Git (2.9 or later), a JDK 17 or later to launch Gradle, the Android SDK with accepted licenses and gitleaks 8.x, lists every missing prerequisite with a Fix line, sets `core.hooksPath`, starts the wrapper and resolves the locked dependencies. `--verify` also runs the CI gates and the hook self-test. Exit codes: 0 ready, 1 missing or invalid prerequisite, 2 setup step failed, 64 usage error. It never reads `.env`, installs tools, changes global Git configuration, writes `local.properties` or regenerates lockfiles. There is no PowerShell equivalent: Git Bash is the approved Windows shell.
- CI (`.github/workflows/validators.yml`): the `quality-gates` job runs on ubuntu in constitution order: gitleaks (gate 1), ktlint, detekt, Android Lint, unit tests with the JaCoCo coverage check, the debug APK build, then the lockfile check and `scripts/test-hooks.sh`. The template `test` job stays unchanged as a separate non-gate job and never runs in the hooks. Actions are pinned to commit SHAs: actions/setup-java v6.3.0, gradle/actions v6.5.0, and the existing checkout, setup-python and setup-uv pins.
- gitleaks 8.30.1, installed in CI by pinned version and SHA-256 (551f6fc83ea457d62a0d98237cbad105af8d557003051f41f3e7ca7b3f2470eb, matching the release checksums file and a local `sha256sum`). `.gitleaks.toml` extends the built-in rules with `evangeliza-env-secret` (a literal value assigned to `LLM_API_KEY` or `HF_TOKEN`) and `evangeliza-hf-token` (an `hf_` token). There is no allowlist.
- Dependabot: a monthly, grouped `gradle` entry next to the existing actions and pip entries. Each Gradle update is an architecture change that needs an ADR, approval and regenerated lockfiles.
- Documents: `docs/ENVIRONMENT.md` (prerequisites, reproduction, hooks, CI, secrets, recovery) and a README rewritten for Evangeliza.
- Verification: in a fresh clone with `ANDROID_HOME` set, `sh scripts/init.sh` and `sh scripts/init.sh --verify` exit 0, and a rerun exits 0 with a clean `git status` and an unchanged hooks path. Missing JDK, SDK location, SDK folder, licenses and gitleaks each exit 1 with MISSING and a Fix line, the three together are all listed, `core.hooksPath` set to another value exits 2 and an unknown flag exits 64. Hook mutations: a bad commit message is rejected, a valid one accepted; staged `HF_TOKEN` and `LLM_API_KEY` values block the commit with redacted findings; a trailing space in `MainActivity.kt` fails ktlint in pre-commit; a ktlint violation committed with `--no-verify` in the throwaway clone is blocked by pre-push, and a clean push passes. `scripts/test-hooks.sh` passes, gitleaks finds no leaks in the history, and the Gradle gate, `validate_config.py check`, `render --verify` and the repository tests pass. CI on the pull request is checked after the push. No `.env` value was read.
- The Verify fallback in the 1.1.0 amendment entry above ended with WI-005, which created the Gradle project; Verify runs the Gradle gate and gitleaks.

## WI-008 — Spike: ONNX Runtime Mobile on 16 KB pages (RSK-014)

- **FR:** FR-013
- **Tasks:** TASK-020, TASK-021
- **Acceptance criteria:** AC-FR013-03
- **PRs:** #11, #12
- **Completed:** 2026-12-15
- **Evidence:** `Verdict: PASS` against AC-FR013-03: `zipalign -c -P 16 -v 4` passed, all 12 native libraries have LOAD alignment 16384, and the emulator test embedded one sentence on a 16 KB page (dimension 384, norm 1.0, cosine 0.9993 against the Python reference); the gate, gitleaks and 67 repository tests pass.

### 2026-12-15 — Spike: ONNX Runtime Mobile on 16 KB pages (TASK-020, TASK-021)

- Pins, recorded in adr-012: model `hotchpotch/vespa-onnx-intfloat-multilingual-e5-small` at revision `fae64dd042f95db0eaafb81a7ee69b23357a9095` (MIT), the int8 model file and five tokenizer and config files with their sizes and SHA-256 hashes, `onnxruntime-android` 1.32.0, `androidx.test:runner` 1.7.0, and `androidx.test.ext:junit` 1.3.0.
- The user approved the pins and adr-012 on 2026-12-15.
- Changes: the three versions and libraries in `gradle/libs.versions.toml`; `implementation(libs.onnxruntime.android)`, the two `androidTestImplementation` entries, and `testInstrumentationRunner` in `app/build.gradle.kts`; the `/models/` rule in `.gitignore`; the `Embedding model` section (download, `sha256sum -c`, recovery) in `docs/ENVIRONMENT.md`; TASK-020 checked in `.sdd/TASKS.md`.
- Lock files changed: `app/gradle.lockfile` only. `./gradlew dependencies --write-locks` at the root does not resolve the `app` project and left all three lockfiles unchanged, so the locks were written with `./gradlew :app:dependencies --write-locks`, run twice with identical results.
- TASK-021 added the instrumented test `OnnxEmbeddingSpikeTest`, the alignment script `scripts/check_16kb_alignment.py` with its unit test, the "Instrumented tests and the 16 KB check" section of `docs/ENVIRONMENT.md`, and the report `docs/spikes/rsk-014-onnx-16kb.md`.
- Result: `Verdict: PASS` against `AC-FR013-03`. `zipalign -c -P 16 -v 4` passed, all 12 native libraries (4 ABIs) have LOAD alignment 16384, and the test embedded one sentence on a 16 KB page emulator (page size 16384, dimension 384, norm 1.0, cosine 0.9993 against the Python reference).
- The emulator is an x86_64 API 35 16 KB image running without hardware acceleration, because the machine has no KVM. arm64-v8a, armeabi-v7a and x86 libraries are checked statically only.
- The first run compared the first four values within 1e-3 and failed by about 1e-3 to 2e-3; the check became a cosine of at least 0.99 against the full reference, chosen after seeing that run. The report records all three runs.
- WI-008 is complete. Phase 0 continues with WI-009.
- Verification: the gate and `gitleaks detect` pass in the commit hooks, `./gradlew compileDebugAndroidTestKotlin` and `python3 -m unittest discover -s tests` pass, and `connectedDebugAndroidTest` passed on the emulator. The negative case (model missing on the device) was not run.
- Verification: with `models/` moved away, `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug` passed and `gitleaks detect` found no leaks. `sha256sum -c` printed OK for all six files. `git check-ignore -v` matched `.gitignore:/models/`. `python3 -m unittest discover -s tests` ran 67 tests, OK. `app/gradle.lockfile` lists onnxruntime-android 1.32.0, `androidx.test:runner` 1.7.0, and `androidx.test.ext:junit` 1.3.0.
- No .env value was read.

## WI-007 — Plan Phase 0 and Release 1 and define their acceptance criteria

- **FR:** FR-001
- **Tasks:** TASK-017, TASK-018, TASK-019
- **Acceptance criteria:** AC-FR001-03
- **PRs:** #9, #10
- **Completed:** 2026-12-15
- **Evidence:** `validate_config.py check` and `render --verify` pass, the repository tests including the Markdown format test pass, and a consistency script confirms that task IDs are unique and in order and every dependency and acceptance criterion resolves.

### 2026-12-15 — Plan Phase 0 and Release 1 and define their acceptance criteria (TASK-017 to TASK-019)

- Added the Phase 0 spike gate (WI-008 to WI-012) and the Release 1 Work Items (WI-013 to WI-035, tasks TASK-020 to TASK-118) to `.sdd/PLAN.md` and `.sdd/TASKS.md`. Every product Work Item names one parent requirement, and `Depends on` may list several IDs separated by commas. WI-013 designs the UX/UI in two parts, `docs/DESIGN.md` and one self-contained, offline HTML mockup per frontend view under `docs/design/` showing the light, dark, and sepia themes, after a brainstorming session with the user that includes the visual direction. The user approves both at the end, and every Release 1 UI Work Item depends on it. WI-013 may run during Phase 0 and is design only (Q21, decided by the user).
- A decisions and defaults table in `.sdd/PLAN.md` records the designer's recommended option for Q2 to Q20 and Q22 to Q24, each marked as a default pending user approval in the task that owns it. Four approval gate tasks were added for decisions that had none: the license note text (WI-018), the Release 1 scope decisions (WI-020), the serialization library and provider presets (WI-027), and the retrieval parameters and instructions (WI-029). Q19 has no default because the design gave no recommendation.
- The design referred to the Bible text delivery as Q7 in WI-015 and in its schema task, while its question list numbers it Q8. The plan uses Q8.
- `.sdd/SPEC.md`: the traceability rules require a parent requirement instead of FR-001, the Acceptance scenarios column is filled for `FR-008`, `FR-009`, `FR-027`, `FR-038`, `FR-045`, and `FR-046`, and the `AC-FRnnn-nn` criteria of Phase 0 and Release 1 are drafted, with `AC-FR013-03` to `AC-FR013-06` as the Phase 0 pass criteria. They use the defaults of the decisions table; the user approved them on 2026-12-15 (see the approval bullets below).
- Approved by the user on 2026-12-15 (TASK-018): the 58 product acceptance criteria drafted in `.sdd/SPEC.md` (19 cite a user-story scenario, 39 are new), including the citation-integrity rule of Q23: a hermetic test set as the gate plus one manual live run per provider.
- Approved by the user on 2026-12-15 (TASK-019): Q2 a physical 4 GB phone of about 2021 plus an emulator with a 16 KB page system image, Q3 a warm p95 within 2 seconds with the cold first query reported, Q4 zero token-ID mismatches, Q5 Google Play's documented hard limits only, Q6 a Python tokenizer oracle on the developer machine only, Q19 about 30 queries drafted by the assistant and approved by the user in WI-026 with a threshold of 100% of the set, Q24 the old-spelling quality check measured in WI-026.
- Still open: the user names the phone model before WI-010 starts. The decisions of Q7 to Q18, Q20, and Q22 stay defaults pending approval in their own gate tasks.
- TASK-017 to TASK-019 are complete, so WI-007 is complete and Phase 0 may start.
- Verification: `validate_config.py check` and `render --verify` pass, the repository tests pass, and the gate passes.
- `docs/PRODUCT.md` is unchanged.
- Verification: `validate_config.py check` and `render --verify` pass, the repository tests including the Markdown format test pass, and a consistency script confirms that task IDs are unique and in order, every dependency and acceptance criterion resolves, each task has one parent Work Item that matches its section, and every `.sdd/PLAN.md` Work Item has a `.sdd/TASKS.md` section. The Gradle gate runs in the pre-commit hook of the commit.

## WI-005 — Set up the system environment

- **FR:** FR-001
- **Tasks:** TASK-013, TASK-014
- **Acceptance criteria:** AC-FR001-05
- **PRs:** #7
- **Completed:** 2026-12-15
- **Evidence:** `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug jacocoCoverageVerification` is BUILD SUCCESSFUL and produces the debug APK; mutation checks fail ktlint, detekt and the coverage rule (0.00 against 0.80) as expected; lock files are stable on a second `--write-locks` run; `validate_config.py check`, `render --verify`, the repository tests and gitleaks pass.

### 2026-12-15 — Set up the system environment (TASK-013, TASK-014)

- Environment: host-only on Windows with JBR 21 as the launcher JVM. Gradle 9.9.4 (wrapper with `distributionSha256Sum`), Gradle daemon JVM pinned to Eclipse Temurin 17 in `gradle/gradle-daemon-jvm.properties`, Kotlin toolchain Temurin 17, and the foojay-resolver-convention 1.0.0 settings plugin.
- Pinned in `gradle/libs.versions.toml`: Android Gradle Plugin 9.5.3 (built-in Kotlin, so `org.jetbrains.kotlin.android` 2.5.0 is only declared `apply false` to pin the Kotlin Gradle Plugin), Kotlin Compose plugin 2.5.0, Compose BOM 2026.12.00, activity-compose 1.13.0 (latest stable), JUnit 4.13.2, ktlint Gradle plugin 15.0.1 with ktlint 1.8.0, detekt 1.23.8 (no Kotlin override was needed), JaCoCo 0.8.16. Dependency locking is on for the app, the build script classpath and the settings classpath (`app/gradle.lockfile`, `buildscript-gradle.lockfile`, `settings-gradle.lockfile`).
- SDK levels: compileSdk 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), targetSdk 36, minSdk 26. compileSdk is higher than targetSdk because the approved Compose 1.13.1 artifacts (from Compose BOM 2026.12.00) and androidx.core 1.19.0 fail `checkDebugAarMetadata` when compiled against API 36 or 37.0; raising compileSdk does not change runtime behaviour, which stays at targetSdk 36.
- SDK installed by command line into `D:\Android\Sdk` (the same location as the Android Studio wizard of `docs/PRODUCT.md`, but not through the wizard): Android command-line tools 24.0 (build 17093898, `commandlinetools-win_latest.zip`), platform-tools 37.0.3, platform android-36. Google publishes only a SHA-1 for the zip (967ec3b35648fec8bb5720e2745b04073767a1ce in `repository2-3.xml`), which matched; the observed SHA-256 is 38b020bc7228564ced7ca5657410569f2528e1a64d4987d9a3eb5ca19c2fdf4a. The 24.0 `sdkmanager.bat` fails on package ids with a semicolon, so platform 36 was installed with the bundled `android.exe sdk install`; build-tools 36.0.0 and platforms android-37.0 and android-37.1 were fetched by the Android Gradle Plugin on the first build. `local.properties` (git-ignored) holds `sdk.dir`.
- Minimal skeleton: `ui/MainActivity.kt` (Compose `BasicText`), manifest with `allowBackup=false` plus `dataExtractionRules` and `fullBackupContent` resources that exclude everything (lint required both), adaptive launcher icon, and `SmokeTest.kt`. Lint warnings fail the build; `lint.xml` ignores only the four issues that depend on releases published after the pins.
- JaCoCo gate: the `jacocoCoverageVerification` task requires 80% line coverage of `domain/` and `data/` classes only (UI is excluded), reading `app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes` and `app/build/outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec`. With no domain or data classes yet it passes. The gate is not in CI or in a hook until WI-006.
- Verification: `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug jacocoCoverageVerification` is BUILD SUCCESSFUL and produces `app/build/outputs/apk/debug/app-debug.apk`; `dependencies` and the lock files are stable on a second `--write-locks` run. Mutation checks: a trailing space in `MainActivity.kt` fails ktlint, an unused private function fails detekt, a covered-nothing class in `domain/` fails the coverage rule (0.00 against 0.80), and the same class in `ui/` passes. `validate_config.py check`, `render --verify` and the repository tests pass; gitleaks finds no leaks in the staged changes and in the history. No `.env` value was read.
- Gradle 10 deprecation warnings: `ReportingExtension.file(String)` is called by `DetektPlugin.apply` (detekt 1.23.8) and `Configuration.setVisible` is deprecated for Gradle 11; neither is in project code, and both are left for a later dependency update.

## WI-004 — Create folders and non-programmatic dependencies

- **FR:** FR-001
- **Tasks:** TASK-011, TASK-012
- **Acceptance criteria:** AC-FR001-04
- **PRs:** #6
- **Completed:** 2026-12-15
- **Evidence:** the TASK-012 path, ignore-rule and no-source-code checks pass; `validate_config.py check`, `render --verify` and the repository tests pass.

### 2026-12-15 — Create folders and non-programmatic dependencies (TASK-011, TASK-012)

- Created the `app/` and `index-builder/` source and test folders with `.gitkeep` files only, the `.githooks/` folder (hooks come in WI-006), `.env.example` with placeholder values, and the canonical configuration files `config/detekt/detekt.yml`, `lint.xml`, `gradle/libs.versions.toml`, and `.gitleaks.toml` without versions or custom rules (filled in WI-005 and WI-006). Extended `.gitignore` for Android, Gradle, Android Studio (`.idea/`), signing files, the local `bible/` source files, and every `.env.*` variant except `.env.example`, and `.gitattributes` for line endings.
- Verification: the TASK-012 path, ignore-rule and no-source-code checks pass; `validate_config.py check`, `render --verify`, and the repository tests pass. Gradle and gitleaks gates are not available until WI-005 and WI-006.

## WI-003 — Render constitution.md and synchronize SDD objects

- **FR:** FR-001
- **Tasks:** TASK-009, TASK-010
- **Acceptance criteria:** AC-FR001-03
- **PRs:** #4, #5
- **Completed:** 2026-12-15
- **Evidence:** `validate_config.py render --verify` passes for constitution 1.0.0 (amended to 1.1.0 in PR #5, with `check`, `render --verify` and the repository tests passing).

### 2026-12-15 — Render constitution.md and synchronize SDD objects (TASK-009, TASK-010)

- Rendered `.sdd/constitution.md` version 1.0.0 from `config.yaml` and created `.sdd/SPEC.md`, `.sdd/PLAN.md`, `.sdd/TASKS.md` and this changelog from `docs/PRODUCT.md`. The product requirements are listed in the specification with their releases; product Work Items are added when each release starts.
- Verification: `validate_config.py render --verify` passes.

## WI-002 — Create config.yaml

- **FR:** FR-001
- **Tasks:** TASK-005, TASK-006, TASK-007, TASK-008
- **Acceptance criteria:** AC-FR001-02
- **PRs:** #4
- **Completed:** 2026-12-15
- **Evidence:** `validate_config.py check` passes with the 41 keys of `config.yaml`.

### 2026-12-15 — Create config.yaml (TASK-005 to TASK-008)

- Built `config.yaml` with its 41 keys. Values stated in `docs/PRODUCT.md` cite their section; the others, including the six domain sections and the eight project constraints, were confirmed by the user on 2026-12-15 and are recorded in the `Configuration Decisions` table.
- Verification: `validate_config.py check` passes.

## WI-001 — Run the discovery skill and create PRODUCT.md

- **FR:** FR-001
- **Tasks:** TASK-001, TASK-002, TASK-003, TASK-004
- **Acceptance criteria:** AC-FR001-01
- **PRs:** #2
- **Completed:** 2026-12-15
- **Evidence:** `validate_discovery.py docs/PRODUCT.md` passes without `--draft`; the ADR blocks in `adr.md` match section 5 apart from the status fields.

### 2026-12-15 — Run the discovery skill and create PRODUCT.md (TASK-001 to TASK-004)

- Wrote and approved `docs/PRODUCT.md` (45 product requirements, 13 user stories, 15 use cases, 19 risks, phased roadmap, environment and governance) and accepted the ten discovery ADRs in `adr.md`.
- Verification: `validate_discovery.py docs/PRODUCT.md` passes without `--draft`. The ADR blocks in `adr.md` match section 5 apart from the status fields.

## Scope changes

### 2026-12-30 — Selecting messages and Crear prédica move from Release 1 to Release 2

- Decided by the user on 2026-12-30 to close the MVP sooner. `FR-051` and `US-005` SCENARIO 7 move to Release 2.
- New WI-050 holds TASK-186, TASK-187, TASK-138, TASK-188 and TASK-189, moved from WI-031 with their IDs. WI-031 keeps TASK-106, TASK-107 and TASK-108 and gains TASK-190 (adr-024: what Buscar en detalle sends, and no automatic retry).
- The constitution amendment for the selected messages is deferred with TASK-186; the constitution stays at 3.0.0.
- `AC-FR051-02`, proven at logic level in WI-030, is now met fully in WI-050, not in WI-031. The FR-051 row of `.sdd/SPEC.md` now lists `AC-FR051-01` to `AC-FR051-03`. The sentence "A joined selection ends once with Evangeliza" moved to WI-050 with the selection; the copy of one answer in TASK-106 does not need it.
- The dependencies of TASK-107, TASK-109, TASK-134, TASK-157 and TASK-183 were corrected. No approved page changed (answer 52 of `docs/design/decisions.md`).
- `docs/PRODUCT.md` was amended and its content hash recorded again after the user's approval (approved by gamug).

## Constitution amendments

The amendments of `.sdd/constitution.md`, newest first (`governance.amendment_log_source`). Each names the affected section, the exact change, the rationale and the migration.

### 2026-12-27 — Constitution amendment 3.0.0 — template v2.0.1, agent tiers replace the staged workflow (adr-022)

- adr-022 accepted by gamug on 2026-12-27; constitution 3.0.0 from template v2.0.1, agent tiers replace the staged workflow.
- Sections: the staged Read, Design, Code, Verify workflow of Coding-agent conduct (1.1.0, adr-011) is replaced by the Agent tiers section (cheap, medium and strong tiers on Haiku, Sonnet and Opus, with a planning pull request per Work Item); the Interface design section is turned on (`ui.has_interface`); the review, commit trailer and long-running process rules of template v2 are added. The rules adr-022 lists as lost or weakened, and the project rules it preserves, are in adr-022 in `adr.md`.
- Migration: `.sdd/CHANGELOG.md`, `.sdd/TASKS.md` and `.sdd/PLAN.md` take the v2 shape (WI-042, TASK-147); `validate_sdd.py` runs in CI; the interface design Work Item and the code Work Item of the AI screens are planned as WI-043 and WI-044.

### 2026-12-26 — adr-020 — Clarify the model inputs (approved by gamug, 2026-12-26)

- adr-020 now states that the base model declares only `input_ids` and `attention_mask`, so the app and the index builder send two inputs; adr-019 and adr-012 list `token_type_ids` for the small model. Token types are all 0, so preprocessing version 1 and the vectors keep their meaning. No code change.

### 2026-12-21 — Constitution amendment 2.0.0 — embedding model (adr-020)

- Section: Technological foundation, Search and Embeddings. Change: semantic search uses `multilingual-e5-base` (int8) instead of `multilingual-e5-small` (int8),; the decision is adr-020, which the rule does not cite because `docs/PRODUCT.md` may only reference the ADRs of its own snapshot. Rationale: a correct passage reaches the top 5 for about 12 points more of the approved queries (`docs/evaluation/search-quality.md`). Version: 2.0.0 (MAJOR, a stated guarantee is redefined).
- Migration: the indexes of every version are rebuilt with 768-dimension vectors and uploaded again; the app rejects indexes of the old model; the model and the index in the install grow. Tokenizer parity, search latency (including a 4 GB device), Play size and search quality are checked again with the new model before release. Nothing is implemented by this amendment.

### 2026-12-15 — Constitution amendment 1.1.0 — staged agent workflow (adr-011)

- Section: Coding-agent conduct. Change: every Work Item and task that changes code or configuration follows Read (Haiku), Design (Opus), Code (Sonnet), Verify (pre-commit gate), delegated to the subagents in `.claude/agents/`; a typo, comment, or one-line fix may skip Design. Rationale: one owner and one written output per stage, and the expensive model is not spent on bulk reading. Migration: none for existing work; later Work Items follow the workflow. Until WI-006 creates the Gradle project, Verify runs the repository checks (`validate_config.py check`, `render --verify`, and `python -m unittest discover -s tests`) because `./gradlew` does not exist yet.
- Added the bullets to the SDD constitution template (`skills/sdd-init/memory/constitution.md`) because the section is fixed text there, re-rendered `.sdd/constitution.md`, raised `governance.version` to 1.1.0, accepted `adr-011`, and added the three subagent files and the local `CLAUDE.md`, which is not tracked.
- `docs/PRODUCT.md` section 8 is unchanged and stays as approved; only its `Configuration Decisions` row for `governance.version` changed.
- Verification: `validate_config.py check` and `render --verify` pass; the repository tests pass.

### 2026-12-15 — Constitution amendment 1.1.1 — shared core module (adr-013)

- Section: Project structure. Change: the source entry names `core/src/main/` next to `app/src/main/`, and the tests entry names `core/src/test/` next to `app/src/test/`. Rationale: the user approved the pure Kotlin/JVM `core` module (Q7) on 2026-12-15, recorded in adr-013; the tokenizer and the search core live there so the app and the index build share one implementation (adr-005). Migration: none for existing code; `app` keeps its layout, and core code, tests, and fixtures go under `core/src/`.
- Added `project.shared_source_dir` and `project.shared_tests_dir` to the constitution template and to `config.yaml`, recorded both in the Configuration Decisions table of `docs/PRODUCT.md`, raised `governance.version` to 1.1.1 (PATCH, decided by the user), and re-rendered `.sdd/constitution.md`.
- Verification: `validate_config.py check` (43 keys) and `render --verify` pass, and the 97 repository tests pass.
