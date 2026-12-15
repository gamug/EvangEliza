#!/bin/sh
# scripts/test-hooks.sh: regression cases for .githooks/commit-msg and the custom rules in .gitleaks.toml.
# Run: sh scripts/test-hooks.sh (CI runs it after the gates; sh scripts/init.sh --verify runs it too).
# Test secrets are random, generated at run time, written only to a temporary folder and never committed or printed.
set -eu
cd "$(git rev-parse --show-toplevel)"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
failures=0
pass() { printf 'ok   %s\n' "$1"; }
fail() { printf 'FAIL %s\n' "$1" >&2; failures=$((failures + 1)); }

check_msg() { # check_msg accept|reject <message>
  printf '%s\n' "$2" > "$tmp/msg"
  if sh .githooks/commit-msg "$tmp/msg" > /dev/null 2>&1; then got=accept; else got=reject; fi
  if [ "$got" = "$1" ]; then pass "commit-msg $1: $2"; else fail "commit-msg expected $1, got $got: $2"; fi
}

S='[FR-001][WI-006][TASK-015]'
check_msg accept "build(hooks): add the commit-msg hook $S"
check_msg accept "fix(build)!: drop the old task $S"
check_msg accept "docs(sdd): record WI-006 verification [FR-001][WI-006][TASK-016]"
check_msg accept "Merge pull request #8 from owner/chore/wi-006-init-automation"
check_msg accept "Merge branch 'master' into chore/wi-006-init-automation"
check_msg accept "Revert \"build(hooks): add the commit-msg hook $S\""
check_msg accept "fixup! build(hooks): add the commit-msg hook $S"
check_msg accept "squash! fixup! build(hooks): add the commit-msg hook $S"
check_msg accept "$(printf '# comment line\n\nbuild(hooks): add the commit-msg hook %s\r\n\nBody text.' "$S")"
check_msg reject "add the commit-msg hook"
check_msg reject "build: add the commit-msg hook $S"
check_msg reject "Build(hooks): add the commit-msg hook $S"
check_msg reject "feature(hooks): add the commit-msg hook $S"
check_msg reject "build(hooks): add the commit-msg hook"
check_msg reject "build(hooks): add the commit-msg hook [FR-001][WI-006]"
check_msg reject "build(hooks): add the commit-msg hook [WI-006][FR-001][TASK-015]"
check_msg reject "build(hooks): add the commit-msg hook [FR-1][WI-6][TASK-15]"
check_msg reject "build(hooks): add the commit-msg hook $S trailing"
check_msg reject "build(hooks):add the commit-msg hook $S"
check_msg reject "fixup! add the commit-msg hook"
check_msg reject "Revert \"add the commit-msg hook\""
check_msg reject ""

command -v gitleaks > /dev/null 2>&1 || { fail "gitleaks is not on PATH"; exit 1; }
rand() { LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c "$1"; }

check_scan() { # check_scan <rule-id>|clean <content> <label>
  rm -rf "$tmp/scan" "$tmp/report.json"
  mkdir "$tmp/scan"
  printf '%s\n' "$2" > "$tmp/scan/sample.txt"
  set +e
  gitleaks detect --no-git --source "$tmp/scan" --config .gitleaks.toml --redact --no-banner \
    --exit-code 3 --report-format json --report-path "$tmp/report.json" > /dev/null 2>&1
  code=$?
  set -e
  case $1:$code in
    clean:0) pass "gitleaks clean: $3" ;;
    clean:3) fail "gitleaks flagged a clean case: $3" ;;
    *:3) if grep -q "\"$1\"" "$tmp/report.json"; then pass "gitleaks $1: $3"; else fail "rule $1 did not fire: $3"; fi ;;
    *:0) fail "gitleaks missed $1: $3" ;;
    *) fail "gitleaks exited with $code (configuration or tool error): $3" ;;
  esac
}

check_scan evangeliza-env-secret "LLM_API_KEY=$(rand 40)" "dotenv LLM_API_KEY"
check_scan evangeliza-env-secret "export HF_TOKEN=\"hf_$(rand 34)\"" "shell HF_TOKEN"
check_scan evangeliza-env-secret "  \"LLM_API_KEY\": \"sk-$(rand 32)\"," "JSON LLM_API_KEY"
check_scan evangeliza-env-secret "const val LLM_API_KEY = \"$(rand 32)\"" "Kotlin constant"
check_scan evangeliza-hf-token "token = hf_$(rand 34)" "bare hf_ token"
check_scan clean "LLM_API_KEY=" "empty LLM_API_KEY"
check_scan clean "HF_TOKEN=" "empty HF_TOKEN"
check_scan clean 'val key = System.getenv("LLM_API_KEY")' "environment lookup"
check_scan clean 'LLM_API_KEY: ${{ secrets.LLM_API_KEY }}' "workflow secret reference"
check_scan clean "$(cat .env.example)" ".env.example"

if [ "$failures" -gt 0 ]; then
  printf '%d hook self-test case(s) failed.\n' "$failures" >&2
  exit 1
fi
printf 'All hook self-test cases passed.\n'
