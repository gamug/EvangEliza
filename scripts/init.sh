#!/bin/sh
# scripts/init.sh: reproduce the Evangeliza development environment from a clean checkout (WI-006, AC-FR001-06).
# Checks the prerequisites (Git, a JDK to launch Gradle, the Android SDK, gitleaks), enables the committed
# hooks (core.hooksPath=.githooks, this clone only) and resolves the locked Gradle dependencies.
# It never reads .env, never installs system tools and never changes global Git configuration.
# Exit codes: 0 ready, 1 missing or invalid prerequisite, 2 a setup step failed, 64 usage error.
# Recovery for every message: docs/ENVIRONMENT.md.
set -eu

DOC=docs/ENVIRONMENT.md

usage() {
  cat <<EOF
Usage: sh scripts/init.sh [--verify]
  --verify  after setup, also run the CI gates in CI order and the hook self-test.
EOF
}

verify=0
for arg in "$@"; do
  case $arg in
    --verify) verify=1 ;;
    -h | --help) usage; exit 0 ;;
    *) printf 'init: unknown option: %s\n' "$arg" >&2; usage >&2; exit 64 ;;
  esac
done

problems=0
missing() { problems=$((problems + 1)); printf 'MISSING: %s\n    Fix: %s\n' "$1" "$2" >&2; }
failed() { printf 'FAILED: %s\n    Fix: %s\n' "$1" "$2" >&2; exit 2; }
ok() { printf 'ok: %s\n' "$1"; }
# Git Bash: turn D:\path or D:/path into /d/path; elsewhere return the input.
unix_path() { if command -v cygpath > /dev/null 2>&1; then cygpath -u "$1"; else printf '%s\n' "$1"; fi; }

# Git: everything else needs the repository root.
if ! command -v git > /dev/null 2>&1; then
  missing "git on PATH" "install Git 2.9 or later (Git for Windows on Windows), then rerun sh scripts/init.sh"
  exit 1
fi
root=$(git rev-parse --show-toplevel 2> /dev/null) \
  || { missing "an Evangeliza Git checkout" "clone the repository (see $DOC) and run the script inside it"; exit 1; }
cd "$root"

git_version=$(git --version | sed -n 's/^git version \([0-9][0-9]*\)\.\([0-9][0-9]*\).*/\1 \2/p')
git_major=${git_version%% *}
git_minor=${git_version#* }
if [ -z "$git_version" ] || [ "$git_major" -lt 2 ] || { [ "$git_major" -eq 2 ] && [ "$git_minor" -lt 9 ]; }; then
  missing "Git 2.9 or later, needed for core.hooksPath (found: $(git --version))" "update Git, then rerun"
else
  ok "$(git --version)"
fi

# JDK that launches Gradle: JAVA_HOME first, then PATH, as gradlew does.
if [ -n "${JAVA_HOME-}" ]; then
  java_cmd="$(unix_path "$JAVA_HOME")/bin/java"
  java_source="JAVA_HOME ($JAVA_HOME)"
else
  java_cmd=$(command -v java 2> /dev/null || true)
  java_source="PATH"
fi
java_version=""
if [ -n "$java_cmd" ] && [ -x "$java_cmd" ]; then
  java_version=$("$java_cmd" -version 2>&1 | sed -n 's/.* version "\([^"]*\)".*/\1/p' | head -n 1)
fi
case $java_version in
  1.*) java_major=$(printf '%s' "$java_version" | cut -d. -f2) ;;
  *) java_major=${java_version%%[!0-9]*} ;;
esac
if [ "${java_major:-0}" -ge 17 ] 2> /dev/null; then
  ok "Java $java_version from $java_source"
else
  missing "a JDK 17 or later to launch Gradle (found: ${java_version:-none} from $java_source)" "install Eclipse Temurin 17 and set JAVA_HOME to it, or put its bin folder on PATH; see $DOC"
fi

# Android SDK: local.properties sdk.dir first, then ANDROID_HOME, as the Android Gradle Plugin does.
sdk_dir=""
sdk_source=""
if [ -f local.properties ]; then
  raw=$(sed -n 's/^[[:space:]]*sdk\.dir[[:space:]]*[=:][[:space:]]*//p' local.properties | tail -n 1 | tr -d '\r')
  if [ -n "$raw" ]; then
    sdk_dir=$(printf '%s' "$raw" | sed 's/\\\(.\)/\1/g')
    sdk_source="local.properties sdk.dir"
  fi
fi
if [ -z "$sdk_dir" ] && [ -n "${ANDROID_HOME-}" ]; then
  sdk_dir=$ANDROID_HOME
  sdk_source="ANDROID_HOME"
fi
if [ -z "$sdk_dir" ]; then
  missing "the Android SDK location" "set ANDROID_HOME to the SDK folder or add sdk.dir to the git-ignored local.properties; see $DOC"
else
  sdk_path=$(unix_path "$sdk_dir")
  if [ ! -d "$sdk_path" ]; then
    missing "the Android SDK folder from $sdk_source: $sdk_dir does not exist" "install the SDK there or correct $sdk_source; see $DOC"
  elif [ ! -f "$sdk_path/licenses/android-sdk-license" ]; then
    missing "accepted Android SDK licenses in $sdk_dir" "accept them in Android Studio's SDK Manager or with sdkmanager --licenses; see $DOC"
  else
    ok "Android SDK at $sdk_dir ($sdk_source)"
  fi
fi

# gitleaks: version 8.x; CI pins GITLEAKS_VERSION in the workflow.
expected_gitleaks=$(sed -n 's/^[[:space:]]*GITLEAKS_VERSION:[[:space:]]*"\{0,1\}\([0-9][0-9.]*\)"\{0,1\}.*/\1/p' .github/workflows/validators.yml | head -n 1)
if command -v gitleaks > /dev/null 2>&1; then
  gl_version=$(gitleaks version 2> /dev/null | head -n 1 | tr -d '\r' | sed 's/^v//')
  case $gl_version in
    8.*)
      ok "gitleaks $gl_version"
      if [ -n "$expected_gitleaks" ] && [ "$gl_version" != "$expected_gitleaks" ]; then
        printf 'warning: CI uses gitleaks %s and this machine has %s; install %s so local and CI scans match (see %s).\n' "$expected_gitleaks" "$gl_version" "$expected_gitleaks" "$DOC" >&2
      fi
      ;;
    *) missing "gitleaks 8.x (found: ${gl_version:-unknown})" "install gitleaks ${expected_gitleaks:-8.x} from its GitHub releases page and put it on PATH; see $DOC" ;;
  esac
else
  missing "gitleaks on PATH" "install gitleaks ${expected_gitleaks:-8.x} from its GitHub releases page and put it on PATH; see $DOC"
fi

if [ "$problems" -gt 0 ]; then
  printf '\n%d prerequisite(s) missing or invalid. Fix them and rerun: sh scripts/init.sh\n' "$problems" >&2
  exit 1
fi

# Hooks.
for hook in commit-msg pre-commit pre-push; do
  [ -f ".githooks/$hook" ] || failed ".githooks/$hook is missing from this checkout" "restore it from Git with git restore .githooks/$hook"
  [ -x ".githooks/$hook" ] || failed ".githooks/$hook is not executable" "run chmod +x .githooks/$hook"
done
current=$(git config --local --get core.hooksPath || true)
case $current in
  .githooks) ok "core.hooksPath is already .githooks" ;;
  '')
    git config --local core.hooksPath .githooks || failed "could not set core.hooksPath" "run git config --local core.hooksPath .githooks"
    ok "core.hooksPath set to .githooks"
    ;;
  *) failed "core.hooksPath is already set to '$current' in this clone" "if that hooks folder is not needed, run git config --local --unset core.hooksPath and rerun" ;;
esac

# Gradle: wrapper (checksum-verified distribution), then the locked dependencies (config.yaml commands.dependency_install).
[ -f gradlew ] || failed "gradlew is missing from this checkout" "restore it from Git with git restore gradlew"
printf 'Running ./gradlew --version (downloads the pinned Gradle distribution on first use)...\n'
sh ./gradlew --version || failed "the Gradle wrapper did not start" "check network access and the JDK above; see $DOC, Recovery"
mkdir -p build
printf 'Resolving the locked dependencies with ./gradlew dependencies (report: build/init-dependencies.txt)...\n'
sh ./gradlew dependencies > build/init-dependencies.txt \
  || failed "dependency resolution failed (output above)" "see $DOC, Recovery: lockfile mismatch; never regenerate lockfiles without approval"
ok "locked dependencies resolved"

if [ "$verify" -eq 1 ]; then
  printf '\nRunning the CI gates in CI order...\n'
  gitleaks detect --redact --no-banner --config .gitleaks.toml \
    || failed "gate 1, gitleaks, reported a possible secret (value redacted above)" "see $DOC, Recovery: secret found"
  sh ./gradlew ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug \
    || failed "a Gradle quality gate failed (output above)" "fix the reported code; never weaken a check (see $DOC, Recovery)"
  sh scripts/test-hooks.sh || failed "the hook self-test failed (output above)" "see $DOC, Recovery"
  ok "all gates pass"
fi

printf '\nEnvironment ready. Hooks enabled: commit-msg, pre-commit, pre-push.\n'
[ "$verify" -eq 1 ] || printf 'Next: sh scripts/init.sh --verify, or the full gate: ./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect\n'
