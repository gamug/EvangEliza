# Changelog

## Usage

Record completed Work Items and their associated tasks here after verification. Include the relevant WI/task identifiers, a concise summary of the delivered change, and the verification result. Keep active work in `TASKS.md`; this file is the historical record of completed work.

## 2026-12-15

### WI-001 — Run the discovery skill and create PRODUCT.md (TASK-001 to TASK-004)

- Wrote and approved `docs/PRODUCT.md` (45 product requirements, 13 user stories, 15 use cases, 19 risks, phased roadmap, environment and governance) and accepted the ten discovery ADRs in `adr.md`.
- Verification: `validate_discovery.py docs/PRODUCT.md` passes without `--draft`. The ADR blocks in `adr.md` match section 5 apart from the status fields.

### WI-002 — Create config.yaml (TASK-005 to TASK-008)

- Built `config.yaml` with its 41 keys. Values stated in `docs/PRODUCT.md` cite their section; the others, including the six domain sections and the eight project constraints, were confirmed by the user on 2026-12-15 and are recorded in the `Configuration Decisions` table.
- Verification: `validate_config.py check` passes.

### WI-003 — Render constitution.md and synchronize SDD objects (TASK-009, TASK-010)

- Rendered `.sdd/constitution.md` version 1.0.0 from `config.yaml` and created `.sdd/SPEC.md`, `.sdd/PLAN.md`, `.sdd/TASKS.md` and this changelog from `docs/PRODUCT.md`. The product requirements are listed in the specification with their releases; product Work Items are added when each release starts.
- Verification: `validate_config.py render --verify` passes.


### Constitution amendment 1.1.0 — staged agent workflow (adr-011)

- Section: Coding-agent conduct. Change: every Work Item and task that changes code or configuration follows Read (Haiku), Design (Opus), Code (Sonnet), Verify (pre-commit gate), delegated to the subagents in `.claude/agents/`; a typo, comment, or one-line fix may skip Design. Rationale: one owner and one written output per stage, and the expensive model is not spent on bulk reading. Migration: none for existing work; later Work Items follow the workflow. Until WI-006 creates the Gradle project, Verify runs the repository checks (`validate_config.py check`, `render --verify`, and `python -m unittest discover -s tests`) because `./gradlew` does not exist yet.
- Added the bullets to the SDD constitution template (`skills/sdd-init/memory/constitution.md`) because the section is fixed text there, re-rendered `.sdd/constitution.md`, raised `governance.version` to 1.1.0, accepted `adr-011`, and added the three subagent files and the local `CLAUDE.md`, which is not tracked.
- `docs/PRODUCT.md` section 8 is unchanged and stays as approved; only its `Configuration Decisions` row for `governance.version` changed.
- Verification: `validate_config.py check` and `render --verify` pass; the repository tests pass.

### WI-004 — Create folders and non-programmatic dependencies (TASK-011, TASK-012)

- Created the `app/` and `index-builder/` source and test folders with `.gitkeep` files only, the `.githooks/` folder (hooks come in WI-006), `.env.example` with placeholder values, and the canonical configuration files `config/detekt/detekt.yml`, `lint.xml`, `gradle/libs.versions.toml`, and `.gitleaks.toml` without versions or custom rules (filled in WI-005 and WI-006). Extended `.gitignore` for Android, Gradle, Android Studio (`.idea/`), signing files, the local `bible/` source files, and every `.env.*` variant except `.env.example`, and `.gitattributes` for line endings.
- Verification: the TASK-012 path, ignore-rule and no-source-code checks pass; `validate_config.py check`, `render --verify`, and the repository tests pass. Gradle and gitleaks gates are not available until WI-005 and WI-006.

### WI-005 — Set up the system environment (TASK-013, TASK-014)

- Environment: host-only on Windows with JBR 21 as the launcher JVM. Gradle 9.9.4 (wrapper with `distributionSha256Sum`), Gradle daemon JVM pinned to Eclipse Temurin 17 in `gradle/gradle-daemon-jvm.properties`, Kotlin toolchain Temurin 17, and the foojay-resolver-convention 1.0.0 settings plugin.
- Pinned in `gradle/libs.versions.toml`: Android Gradle Plugin 9.5.3 (built-in Kotlin, so `org.jetbrains.kotlin.android` 2.5.0 is only declared `apply false` to pin the Kotlin Gradle Plugin), Kotlin Compose plugin 2.5.0, Compose BOM 2026.12.00, activity-compose 1.13.0 (latest stable), JUnit 4.13.2, ktlint Gradle plugin 15.0.1 with ktlint 1.8.0, detekt 1.23.8 (no Kotlin override was needed), JaCoCo 0.8.16. Dependency locking is on for the app, the build script classpath and the settings classpath (`app/gradle.lockfile`, `buildscript-gradle.lockfile`, `settings-gradle.lockfile`).
- SDK levels: compileSdk 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), targetSdk 36, minSdk 26. compileSdk is higher than targetSdk because the approved Compose 1.13.1 artifacts (from Compose BOM 2026.12.00) and androidx.core 1.19.0 fail `checkDebugAarMetadata` when compiled against API 36 or 37.0; raising compileSdk does not change runtime behaviour, which stays at targetSdk 36.
- SDK installed by command line into `D:\Android\Sdk` (the same location as the Android Studio wizard of `docs/PRODUCT.md`, but not through the wizard): Android command-line tools 24.0 (build 17093898, `commandlinetools-win_latest.zip`), platform-tools 37.0.3, platform android-36. Google publishes only a SHA-1 for the zip (967ec3b35648fec8bb5720e2745b04073767a1ce in `repository2-3.xml`), which matched; the observed SHA-256 is 38b020bc7228564ced7ca5657410569f2528e1a64d4987d9a3eb5ca19c2fdf4a. The 24.0 `sdkmanager.bat` fails on package ids with a semicolon, so platform 36 was installed with the bundled `android.exe sdk install`; build-tools 36.0.0 and platforms android-37.0 and android-37.1 were fetched by the Android Gradle Plugin on the first build. `local.properties` (git-ignored) holds `sdk.dir`.
- Minimal skeleton: `ui/MainActivity.kt` (Compose `BasicText`), manifest with `allowBackup=false` plus `dataExtractionRules` and `fullBackupContent` resources that exclude everything (lint required both), adaptive launcher icon, and `SmokeTest.kt`. Lint warnings fail the build; `lint.xml` ignores only the four issues that depend on releases published after the pins.
- JaCoCo gate: the `jacocoCoverageVerification` task requires 80% line coverage of `domain/` and `data/` classes only (UI is excluded), reading `app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes` and `app/build/outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec`. With no domain or data classes yet it passes. The gate is not in CI or in a hook until WI-006.
- Verification: `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug jacocoCoverageVerification` is BUILD SUCCESSFUL and produces `app/build/outputs/apk/debug/app-debug.apk`; `dependencies` and the lock files are stable on a second `--write-locks` run. Mutation checks: a trailing space in `MainActivity.kt` fails ktlint, an unused private function fails detekt, a covered-nothing class in `domain/` fails the coverage rule (0.00 against 0.80), and the same class in `ui/` passes. `validate_config.py check`, `render --verify` and the repository tests pass; gitleaks finds no leaks in the staged changes and in the history. No `.env` value was read.
- Gradle 10 deprecation warnings: `ReportingExtension.file(String)` is called by `DetektPlugin.apply` (detekt 1.23.8) and `Configuration.setVisible` is deprecated for Gradle 11; neither is in project code, and both are left for a later dependency update.

### WI-006 — Automate environment reproduction (TASK-015, TASK-016)

- Hooks (`.githooks/`, enabled per clone with `core.hooksPath`): `commit-msg` checks `type(scope): summary [FR-###][WI-###][TASK-###]` with a required scope, and accepts Git's default merge subjects and unwraps `Revert`, `fixup!`, `squash!` and `amend!` subjects; `pre-commit` scans the staged changes with gitleaks, then runs the configured gate `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect`; `pre-push` runs the CI gates in CI order, including `jacocoCoverageVerification`. The hooks check the working tree. `config.yaml` is unchanged.
- `scripts/init.sh` checks Git (2.9 or later), a JDK 17 or later to launch Gradle, the Android SDK with accepted licenses and gitleaks 8.x, lists every missing prerequisite with a Fix line, sets `core.hooksPath`, starts the wrapper and resolves the locked dependencies. `--verify` also runs the CI gates and the hook self-test. Exit codes: 0 ready, 1 missing or invalid prerequisite, 2 setup step failed, 64 usage error. It never reads `.env`, installs tools, changes global Git configuration, writes `local.properties` or regenerates lockfiles. There is no PowerShell equivalent: Git Bash is the approved Windows shell.
- CI (`.github/workflows/validators.yml`): the `quality-gates` job runs on ubuntu in constitution order: gitleaks (gate 1), ktlint, detekt, Android Lint, unit tests with the JaCoCo coverage check, the debug APK build, then the lockfile check and `scripts/test-hooks.sh`. The template `test` job stays unchanged as a separate non-gate job and never runs in the hooks. Actions are pinned to commit SHAs: actions/setup-java v6.3.0, gradle/actions v6.5.0, and the existing checkout, setup-python and setup-uv pins.
- gitleaks 8.30.1, installed in CI by pinned version and SHA-256 (551f6fc83ea457d62a0d98237cbad105af8d557003051f41f3e7ca7b3f2470eb, matching the release checksums file and a local `sha256sum`). `.gitleaks.toml` extends the built-in rules with `evangeliza-env-secret` (a literal value assigned to `LLM_API_KEY` or `HF_TOKEN`) and `evangeliza-hf-token` (an `hf_` token). There is no allowlist.
- Dependabot: a monthly, grouped `gradle` entry next to the existing actions and pip entries. Each Gradle update is an architecture change that needs an ADR, approval and regenerated lockfiles.
- Documents: `docs/ENVIRONMENT.md` (prerequisites, reproduction, hooks, CI, secrets, recovery) and a README rewritten for Evangeliza.
- Verification: in a fresh clone with `ANDROID_HOME` set, `sh scripts/init.sh` and `sh scripts/init.sh --verify` exit 0, and a rerun exits 0 with a clean `git status` and an unchanged hooks path. Missing JDK, SDK location, SDK folder, licenses and gitleaks each exit 1 with MISSING and a Fix line, the three together are all listed, `core.hooksPath` set to another value exits 2 and an unknown flag exits 64. Hook mutations: a bad commit message is rejected, a valid one accepted; staged `HF_TOKEN` and `LLM_API_KEY` values block the commit with redacted findings; a trailing space in `MainActivity.kt` fails ktlint in pre-commit; a ktlint violation committed with `--no-verify` in the throwaway clone is blocked by pre-push, and a clean push passes. `scripts/test-hooks.sh` passes, gitleaks finds no leaks in the history, and the Gradle gate, `validate_config.py check`, `render --verify` and the repository tests pass. CI on the pull request is checked after the push. No `.env` value was read.
- The Verify fallback in the 1.1.0 amendment entry above ended with WI-005, which created the Gradle project; Verify runs the Gradle gate and gitleaks.
