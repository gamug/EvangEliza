# Development environment

This document explains how to reproduce the Evangeliza development environment from a clean checkout, what the Git hooks and continuous integration (CI) check, and how to recover when a step fails. It implements WI-006 (AC-FR001-06) of `.sdd/PLAN.md`; the decisions behind it are in `docs/PRODUCT.md` sections 6 and 8.

## Prerequisites

| Prerequisite | Version | Notes |
| --- | --- | --- |
| Git | 2.9 or later | Git for Windows (Git Bash) on Windows 11, the only supported development platform. CI uses GitHub-hosted Linux. |
| JDK | 17 or later | On PATH or in `JAVA_HOME`, to start Gradle. Install Eclipse Temurin 17. Gradle runs its daemon and the Kotlin compiler on Temurin 17 (`gradle/gradle-daemon-jvm.properties`, `app/build.gradle.kts`) and downloads it through the foojay resolver when it is missing. |
| Android SDK | Accepted licenses | `D:\Android\Sdk` on the developer machine, found through `sdk.dir` in the git-ignored `local.properties` or through `ANDROID_HOME`. The Android Gradle Plugin downloads platform 37.1 and build-tools 36.0.0 on the first build. |
| gitleaks | 8.x | The `GITLEAKS_VERSION` in `.github/workflows/validators.yml`. |
| Network | Needed on the first run | Gradle distribution, dependencies, JDK and SDK packages. |
| Python 3.10+ and uv | Only for the SDD tooling | Used by `skills/sdd-init`, not by the app. |

## Reproduce the environment

```bash
git clone https://github.com/gamug/EvangEliza.git
cd EvangEliza
sh scripts/init.sh
sh scripts/init.sh --verify
```

What `scripts/init.sh` does:

- Checks the prerequisites and lists every missing one with its fix.
- Sets `core.hooksPath` to `.githooks` for this clone.
- Starts the Gradle wrapper and resolves the locked dependencies.
- With `--verify`, also runs the CI gates in CI order and the hook self-test (`scripts/test-hooks.sh`).

What it never does:

- Read `.env`.
- Install tools.
- Change the global Git configuration.
- Write `local.properties`.
- Regenerate lockfiles.

Exit codes:

- 0: the environment is ready.
- 1: a prerequisite is missing or invalid.
- 2: a setup step failed.
- 64: usage error (unknown option).

Rerunning the script is safe and changes nothing once the environment is ready.

## Git hooks

The hooks live in `.githooks/` and `scripts/init.sh` enables them.

| Hook | What it runs |
| --- | --- |
| `commit-msg` | Checks the commit message format. |
| `pre-commit` | A gitleaks scan of the staged changes, then the configured gate `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect`. |
| `pre-push` | The CI gates in CI order: gitleaks, then `./gradlew ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug`. |

The commit format:

```text
type(scope): imperative summary [FR-###][WI-###][TASK-###]
```

- Types: build, chore, ci, docs, feat, fix, perf, refactor, revert, style, test.
- The scope is required, in lowercase, for example `fix(build)`. A `!` after the scope marks a breaking change.
- Git's default merge subjects (`Merge pull request #...`, `Merge branch '...'`) are accepted as they are.
- `Revert "<subject>"` and `fixup!`, `squash!` and `amend!` subjects are unwrapped, and the wrapped subject is checked.

The hooks check the working tree, so unstaged edits count too.

Never use `--no-verify`; CI runs the same gates, so a bypass only moves the failure to the pull request.

Commits from Android Studio run the hooks too, and need gitleaks and a JDK that the IDE can see.

## Continuous integration

`.github/workflows/validators.yml` has two jobs.

The `quality-gates` job runs on GitHub-hosted Ubuntu, in the order of the constitution:

- Install gitleaks 8.x by pinned version and SHA-256, then gate 1: gitleaks over the full history.
- Set up Temurin 17 and Gradle, and install the Android SDK packages the build needs.
- Gate 2: ktlint. Gate 3: detekt. Gate 4: Android Lint.
- Gate 5: unit tests with the JaCoCo coverage check.
- Gate 6: the debug APK build.
- The lockfile check: `./gradlew dependencies --write-locks` must leave the three `*.lockfile` files unchanged.
- The hook and secret-rule self-test: `sh scripts/test-hooks.sh`.

The `test` job stays from the SDD template. It validates the discovery sample and runs the regression tests, including the one-paragraph-per-line Markdown check. `docs/PRODUCT.md` section 8 keeps these checks; they are not app quality gates and never run in the hooks.

All actions are pinned to commit SHAs. Dependabot proposes updates to the actions, the Python tooling and the Gradle dependencies. A Gradle update is an architecture change: it needs an ADR and approval before merge, and the lockfiles must be regenerated.

## Secrets

- Copy `.env.example` to `.env` only when a task needs a value. `.env` is git-ignored and is never committed.
- `HF_TOKEN` is for uploads from the developer machine only and never ships in the app.
- `.gitleaks.toml` adds two rules to the built-in ones: `evangeliza-env-secret` (a literal value assigned to `LLM_API_KEY` or `HF_TOKEN`) and `evangeliza-hf-token` (an `hf_` token anywhere). There is no allowlist.
- gitleaks output is always redacted.

## Recovery

- **MISSING: a JDK 17 or later**: install Eclipse Temurin 17 and set `JAVA_HOME` to it, or put its `bin` folder on PATH. The script uses `JAVA_HOME` first, as `gradlew` does.
- **MISSING: the Android SDK location**: set `ANDROID_HOME` to the SDK folder, or add `sdk.dir` to the git-ignored `local.properties`.
- **MISSING: the Android SDK folder ... does not exist**: install the SDK in that folder, or correct `sdk.dir` or `ANDROID_HOME`.
- **MISSING: accepted Android SDK licenses**: accept them in Android Studio's SDK Manager. On Windows, `sdkmanager.bat` 24.0 fails on package ids that contain `;`, so install packages from the SDK Manager or let the build download them.
- **MISSING: gitleaks** and the version warning: install the version named in the message from the gitleaks GitHub releases page and put it on PATH, so local scans match CI.
- **FAILED: core.hooksPath is already set**: this clone points at another hooks folder. If it is not needed, run `git config --local --unset core.hooksPath` and rerun the script.
- **FAILED: the Gradle wrapper did not start**: check the network and proxy, and check for a checksum mismatch of the Gradle distribution. Do not edit `distributionSha256Sum`.
- **FAILED: dependency resolution failed**: usually a lockfile mismatch. Lockfiles change only with an approved dependency change: run `./gradlew dependencies --write-locks`, then commit all three `*.lockfile` files.
- **Daemon JDK provisioning failed offline**: install Eclipse Temurin 17 locally so Gradle finds it without the foojay download.
- **commit-msg rejection**: fix the message, or use `git commit --amend` before pushing. The message is saved; reuse it with `git commit -e -F <file>` as the hook prints.
- **pre-commit or pre-push gate failure**: fix the code the gate reports. Never suppress a rule, add a baseline or weaken a check.
- **gitleaks finding in the staged changes**: run `git restore --staged <file>` and remove the value. If the value was ever pushed, rotate the key at the provider. History is never rewritten or force-pushed without the owner's approval.
- **CI-only failure**: run `sh scripts/init.sh --verify` locally, which runs the same gates in the same order.
