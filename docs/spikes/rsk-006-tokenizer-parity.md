# RSK-006 spike: Kotlin tokenizer parity with the Python oracle

FR-013, WI-009, TASK-025, AC-FR013-04. Run on 2026-12-15.

Verdict: PASS

PASS means zero token-ID mismatches over every verse of the three versions and over the test queries, and no integrity failure (no MISSING, STALE, CORRUPT or INPUT message).

## Criteria

| Criterion | Evidence | Result |
| --- | --- | --- |
| The Kotlin tokenizer gives the same token IDs as the Python oracle for every verse of Reina Valera 1858, 1909 and Gonzalez 2004 ("passage: " prefix) | `rv_1858: compared 7957, mismatches 0`, `rv_1909: compared 31102, mismatches 0`, `rvg_2004: compared 31102, mismatches 0` | PASS |
| The same for every test query ("query: " prefix) | `queries: compared 43, mismatches 0` | PASS |
| The oracle output matches its inputs and the tokenizer (manifest, hashes, row counts, verse ids, versions, special ids, model files) | `./gradlew :core:tokenizerParity` passed all integrity checks; the checks fire on stale, corrupt and missing input (see Outputs) | PASS |
| The comparison detects a difference | The mutation check changed one id of `rv_1909.jsonl` and the task failed with `first difference at index 1` and `Verdict: FAIL` | PASS |
| The oracle is deterministic | Two `corpus` runs wrote the same `manifest.json` (SHA-256 `a0c561ceb27bd2205ca3ce17d97a9d7f384aafaaaae332d9d316128730f7ead6`) | PASS |
| The quality gate passes | `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug`, `./gradlew testDebugUnitTest jacocoCoverageVerification`, `gitleaks detect`, `python -m unittest discover -s tests` (172 tests), `validate_config.py check` and `render --verify` passed | PASS |

## Environment

- Host: Windows 11 Pro 10.0.26300, AMD Ryzen 7 7735HS with Radeon Graphics.
- Gradle 9.9.4; the launcher JVM is JetBrains Runtime 21.0.11; the daemon and the test JVM are Eclipse Temurin 17 (`jdk-17.0.20.8-hotspot`, build 17.0.20+8).
- Python 3.12.10 with the package `tokenizers` 0.23.3 (adr-014).
- The parity test ran with `maxHeapSize` 1g and needed no change.

## Versions

- `tokenizers` 0.23.3 (the oracle, adr-014); the manifest records it and the Kotlin test checks it.
- Model files from `hotchpotch/vespa-onnx-intfloat-multilingual-e5-small` at revision `fae64dd042f95db0eaafb81a7ee69b23357a9095` (adr-012); `max_length` 512, `bos_id` 0, `eos_id` 2.

## Hashes

- Base commit `a20cf65` on branch `chore/wi-009-task-025`; the TASK-025 changes were not yet committed when this report was written.
- Model files (SHA-256, then name):

```text
6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790  tokenizer.json
abb78061a3b9cc3aa7623520f08cc4c2d10942ca1531bdf8f303937b2e7a3b56  tokenizer_config.json
c1f0a8bd380f3e760f49f1a5afc96bd19e1fa33327d993e78dedfdd4d2fce291  config.json
06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f  special_tokens_map.json
```

- Inputs, oracle output and manifest (SHA-256, then name), as printed by the parity task:

```text
a0c561ceb27bd2205ca3ce17d97a9d7f384aafaaaae332d9d316128730f7ead6  manifest.json
5637b88bb980e0eb47d58922ab860a33dbe519e4c955f950854830ae72c67573  rv_1858.jsonl
32e47919008c507f7d9499e3e830891ac02864c6dd3985ac28a9c1c0e6567e45  rv_1858.csv
39a33a47059ae582b3621d1a8e1dfd75ebb05f31e889b41594b891bbddfdfc28  rv_1909.jsonl
cef28a421d1ce791354695c9a320dc889f8acdffa6065de0cfaaebda912bf7af  rv_1909.csv
14922fc1a92f53a75f6641cfc07aae376c92b9caf96e59e5693d7fc3abfe7078  rvg_2004.jsonl
b3f042f5592dbfe27020c97d2c54e2aaab77a1794d3bd04a98ca93d31b9efdbf  rvg_2004.csv
34063f7c64397f38ee12f7d812ad959dd9e8e5fd238ecf37a112a32c6b28b335  queries.jsonl
ab6a3399700c68ec7cebe9110933b1313e69342c8abbe34622cf86ce84b5876e  parity-queries.txt
```

## Counts

| Source | Rows compared | Mismatches | Lines at max_length (512) |
| --- | --- | --- | --- |
| rv_1858 | 7957 | 0 | 0 |
| rv_1909 | 31102 | 0 | 0 |
| rvg_2004 | 31102 | 0 | 0 |
| queries | 43 | 0 | 0 |

No verse or query reaches 512 tokens, so the truncation path is covered by the TASK-023 fixture (`:core:tokenizerFixture`, the 17th fixture line is cut from 817 tokens to 512), not by this run.

## Commands

```text
python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt
python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt
./gradlew :core:tokenizerParity
./gradlew :core:tokenizerParity -Pevangeliza.oracleDir=<copy with one changed id and a rewritten manifest hash>
./gradlew :core:tokenizerParity -Pevangeliza.oracleDir=<copy with one changed id and the old manifest>
./gradlew :core:tokenizerParity -Pevangeliza.bibleDir=<missing folder>
./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug
./gradlew testDebugUnitTest jacocoCoverageVerification
gitleaks detect
python -m unittest discover -s tests
python skills/sdd-init/scripts/validate_config.py check
python skills/sdd-init/scripts/validate_config.py render --verify
```

## Outputs

### Stale oracle output (before regenerating)

The folder `tokenizer-oracle/` of an older script version (manifest key `tokenizer_files`, no `model_files`) made the task fail before any comparison:

```text
STALE: tokenizer-oracle\manifest.json: model_files missing
Fix: python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt
```

### Oracle corpus output (stdout of the first run; the second run printed the same text)

```text
queries.jsonl: 43 lines, sha256 34063f7c64397f38ee12f7d812ad959dd9e8e5fd238ecf37a112a32c6b28b335
rv_1858.jsonl: 7957 lines, sha256 5637b88bb980e0eb47d58922ab860a33dbe519e4c955f950854830ae72c67573
rv_1909.jsonl: 31102 lines, sha256 39a33a47059ae582b3621d1a8e1dfd75ebb05f31e889b41594b891bbddfdfc28
rvg_2004.jsonl: 31102 lines, sha256 14922fc1a92f53a75f6641cfc07aae376c92b9caf96e59e5693d7fc3abfe7078
manifest.json sha256 a0c561ceb27bd2205ca3ce17d97a9d7f384aafaaaae332d9d316128730f7ead6
```

### Parity report (`core/build/reports/tokenizer-parity/parity.txt`, verbatim)

```text
Kotlin tokenizer parity (FR-013, WI-009, TASK-025)
tokenizers 0.23.3, max_length 512, bos_id 0, eos_id 2
a0c561ceb27bd2205ca3ce17d97a9d7f384aafaaaae332d9d316128730f7ead6  manifest.json
5637b88bb980e0eb47d58922ab860a33dbe519e4c955f950854830ae72c67573  rv_1858.jsonl
32e47919008c507f7d9499e3e830891ac02864c6dd3985ac28a9c1c0e6567e45  rv_1858.csv
39a33a47059ae582b3621d1a8e1dfd75ebb05f31e889b41594b891bbddfdfc28  rv_1909.jsonl
cef28a421d1ce791354695c9a320dc889f8acdffa6065de0cfaaebda912bf7af  rv_1909.csv
14922fc1a92f53a75f6641cfc07aae376c92b9caf96e59e5693d7fc3abfe7078  rvg_2004.jsonl
b3f042f5592dbfe27020c97d2c54e2aaab77a1794d3bd04a98ca93d31b9efdbf  rvg_2004.csv
34063f7c64397f38ee12f7d812ad959dd9e8e5fd238ecf37a112a32c6b28b335  queries.jsonl
ab6a3399700c68ec7cebe9110933b1313e69342c8abbe34622cf86ce84b5876e  parity-queries.txt
rv_1858: compared 7957, mismatches 0, at max_length 0
rv_1909: compared 31102, mismatches 0, at max_length 0
rvg_2004: compared 31102, mismatches 0, at max_length 0
queries: compared 43, mismatches 0, at max_length 0
Verdict: PASS
```

### Mutation check

The throwaway copy of `tokenizer-oracle/` had 1 added to the second id of line 1 of `rv_1909.jsonl`, and the `rv_1909.jsonl` SHA-256 in the copied manifest was rewritten. The task failed with exit code 1:

```text
rv_1858: compared 7957, mismatches 0, at max_length 0
rv_1909: compared 31102, mismatches 1, at max_length 0
MISMATCH rv_1909 verse_id 1 (Génesis 1:1): first difference at index 1 (expected 17 ids, actual 17)
  expected: [0, 46693, 12, 7338, 88, 37004, 13625, 849]
  actual:   [0, 46692, 12, 7338, 88, 37004, 13625, 849]
rvg_2004: compared 31102, mismatches 0, at max_length 0
queries: compared 43, mismatches 0, at max_length 0
Verdict: FAIL
java.lang.AssertionError: 1 of 70204 lines differ; Verdict: FAIL
```

With the same change and the manifest left alone, the task failed with the integrity message:

```text
CORRUPT: <oracle-mut>\rv_1909.jsonl has SHA-256 00777d5ffed5f37f399d930f86802361ac730d01b45e299e0598c070bdf16e93; the manifest says 39a33a47059ae582b3621d1a8e1dfd75ebb05f31e889b41594b891bbddfdfc28
Fix: python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt
```

With a missing bible folder:

```text
MISSING: bible folder at <missing>
Fix: put the licensed bible CSV files in bible/ (docs/ENVIRONMENT.md, Tokenizer oracle)
```

The committed report of a PASS run has no mismatch lines. A mismatch in Reina Valera 1858 or 1909 prints the label, the index and a window of 13 token IDs around it; for Gonzalez 2004 (licensed) the committed report prints `[redacted, licensed]` instead of the windows. No output contains verse text.

## Limits

- The 43 queries of `core/src/test/resources/tokenizer/parity-queries.txt` are provisional: 7 come from the TASK-023 fixture and the rest were drafted by the assistant. The user approves the final query set in TASK-089, which re-runs `./gradlew :core:tokenizerParity` on it.

  Update 2026-12-19: TASK-089 approved a 40-query set. The 38 queries not already present were appended (81 lines) and `./gradlew :core:tokenizerParity` reported 0 mismatches on all four sources.
- The Python oracle (`tokenizers` 0.23.3) is the reference, not ground truth: parity shows the Kotlin tokenizer agrees with it, not that either one equals the original training tokenizer.
- Truncation at 512 tokens is not exercised by the corpus (no line reaches it); the fixture covers it.
- The Kotlin CSV reader is stricter than the Python one on purpose (a quote inside an unquoted field, text after a closing quote, or the end of the file inside quotes fails); the `texts_sha256` of the manifest proves both readers extracted the same texts from the three CSV files.
- The parity run is local only: it needs the licensed `bible/` folder and the model files, so it is not part of CI or the gate.

## Sources

- adr-005 (the Python oracle), adr-012 (model revision and files), adr-013 (core module), adr-014 (`tokenizers` 0.23.3).
- `docs/ENVIRONMENT.md`, sections Tokenizer oracle and Kotlin tokenizer parity check.
- Model repository: https://huggingface.co/hotchpotch/vespa-onnx-intfloat-multilingual-e5-small/tree/fae64dd042f95db0eaafb81a7ee69b23357a9095 (revision from adr-012).
