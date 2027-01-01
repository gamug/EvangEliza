# Development environment

This document explains how to reproduce the Evangeliza development environment from a clean checkout, what the Git hooks and continuous integration (CI) check, and how to recover when a step fails. It implements WI-006 (AC-FR001-06) and, for the embedding model download, WI-008/TASK-020 (AC-FR013-03) and, for the 16 KB check, WI-008/TASK-021 and, for the tokenizer oracle, WI-009/TASK-023 and, for the Play size measurement, WI-011/TASK-029 of `.sdd/PLAN.md`; the decisions behind it are in `docs/PRODUCT.md` sections 6 and 8.

## Prerequisites

| Prerequisite | Version | Notes |
| --- | --- | --- |
| Git | 2.9 or later | Git for Windows (Git Bash) on Windows 11, the only supported development platform. CI uses GitHub-hosted Linux. |
| JDK | 17 or later | On PATH or in `JAVA_HOME`, to start Gradle. Install Eclipse Temurin 17. Gradle runs its daemon and the Kotlin compiler on Temurin 17 (`gradle/gradle-daemon-jvm.properties`, `app/build.gradle.kts`) and downloads it through the foojay resolver when it is missing. |
| Android SDK | Accepted licenses | `D:\Android\Sdk` on the developer machine, found through `sdk.dir` in the git-ignored `local.properties` or through `ANDROID_HOME`. The Android Gradle Plugin downloads platform 37.1 and build-tools 36.0.0 on the first build. |
| gitleaks | 8.x | The `GITLEAKS_VERSION` in `.github/workflows/validators.yml`. |
| Network | Needed on the first run | Gradle distribution, dependencies, JDK and SDK packages. |
| Python 3.10+ and uv | Only for the SDD tooling, the 16 KB check and the tokenizer oracle | Used by `skills/sdd-init` (template v2.0.1), by `scripts/validate_sdd.py` and by `scripts/check_16kb_alignment.py` (standard library only), not by the app. `scripts/tokenizer_oracle.py` also needs the package `tokenizers` 0.23.3 on Python 3.10+, on the developer machine only and never in CI or the hooks (adr-014, Q6). |
| bundletool | 1.18.3 | Only for the Play size measurement (WI-011), on the developer machine only, never in CI, the hooks or the app. Optional: the app builds and every gate passes without it. Needs the JDK above. See the section `Play size measurement (bundletool)`. |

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

## Bible text in the build

The three CSV files in `bible/` (git-ignored) are copied into generated assets under `app/build/` by the `copy<Variant>BibleAssets` task, together with `bible/manifest.properties` (size and SHA-256 of each file). The app imports them into its database on first launch (adr-016).

- The text never goes into git. Do not copy it into `app/src/`.
- Debug builds and CI pass without `bible/`; the missing versions are unavailable in the app.
- The release variant fails when any of `rvg_2004.csv`, `rv_1909.csv` or `rv_1858.csv` is missing.
- A debug APK built on a machine that has `bible/` contains the licensed text; do not share it.
- To check the missing-file behaviour without touching `bible/`, point the build at another folder: `./gradlew :app:copyReleaseBibleAssets -Pevangeliza.bibleDir=<folder>`.

## Search model and index in the build

The meaning-search files are copied into generated assets under `app/build/` by two tasks per variant, next to the Bible files (adr-016, adr-019):

- `copy<Variant>SearchModelAssets` copies `model_quantized.onnx`, `tokenizer.json`, `tokenizer_config.json` and `config.json` from `models/multilingual-e5-base/` to `assets/search/model/`.
- `copy<Variant>SearchIndexAssets` copies `rvg_2004.vec` from `indexes/` to `assets/search/index/`. When `indexes/rvg_2004.vec.sha256` exists, the file must match it, in every build type; a mismatch fails the build.
- Each folder gets a `manifest.properties` with the size and SHA-256 of each file. The app copies the files once to its private storage on first use and checks them against that manifest.
- Debug builds and CI pass without these folders; meaning search is then unavailable in the app. The release variant fails when any of the five files is missing.
- `models/` and `indexes/` are git-ignored: the files are never committed and never go into `app/src/`. `sentencepiece.bpe.model`, `special_tokens_map.json`, `rv_1909.vec` and `rv_1858.vec` are not bundled (WI-025 downloads the other versions).
- Assets stay compressed in the APK. With both folders present the debug APK holds the 279 MB model, so do not share it. A device that installed other model files replaces them on first use; a build without a usable model removes them.
- To check the missing-file behaviour without touching the real folders: `./gradlew :app:copyReleaseSearchModelAssets -Pevangeliza.modelDir=<folder>` and `./gradlew :app:copyReleaseSearchIndexAssets -Pevangeliza.indexDir=<folder>`.
- The unit tests read the merged debug and release manifests (`MergedManifestPrivacyTest`): they allow no ONNX Runtime component and only the listed permissions (TASK-140, FR-014).

## Embedding model

The embedding model is never committed. It is downloaded into the git-ignored `models/` folder, the app builds and every gate pass without it, and the files are pinned by revision and SHA-256 in adr-020.

| Item | Value |
| --- | --- |
| Repository | `Xenova/multilingual-e5-base` on Hugging Face |
| Revision | `1ec9243030a27d1a115d5c340572074c125b58b2` |
| Model file | `model_quantized.onnx`, 278647662 bytes |
| Tokenizer files | `tokenizer.json` (17082660 bytes), `sentencepiece.bpe.model` (5069051 bytes), `special_tokens_map.json` (280 bytes), `tokenizer_config.json` (418 bytes), `config.json` (686 bytes) |
| License | MIT (the export repository declares none) |
| Runtime | `onnxruntime-android` 1.32.0 |

```bash
(
  set -euo pipefail
  mkdir -p models/multilingual-e5-base
  cd models/multilingual-e5-base
  base=https://huggingface.co/Xenova/multilingual-e5-base/resolve/1ec9243030a27d1a115d5c340572074c125b58b2
  curl --fail --location --retry 3 --connect-timeout 30 --output model_quantized.onnx "$base/onnx/model_quantized.onnx"
  for f in tokenizer.json sentencepiece.bpe.model special_tokens_map.json tokenizer_config.json config.json; do
    curl --fail --location --retry 3 --connect-timeout 30 --output "$f" "$base/$f"
  done
  sha256sum -c <<'EOF'
df7a9a29309e3ad491e1783adf8baee710262cc06079c7cbab63c630277fac94  model_quantized.onnx
62c24cdc13d4c9952d63718d6c9fa4c287974249e16b7ade6d5a85e7bbb75626  tokenizer.json
cfc8146abe2a0488e9e2a0c56de7952f7c11ab059eca145a0a727afce0db2865  sentencepiece.bpe.model
06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f  special_tokens_map.json
efb5c0d09722e5fe59a462cd2a9976ee216d55b037597d997cd3fe833216da15  tokenizer_config.json
4c27930e59106027abab56f7531c1fa6b14bbf31e8229ec36d68affa4e869bcd  config.json
EOF
)
```

Every line must print `OK`. Changing the revision or any file needs a new ADR.

The small model of adr-012 (`hotchpotch/vespa-onnx-intfloat-multilingual-e5-small`) is superseded by adr-020; its files in `models/multilingual-e5-small/` are needed only for the benchmark's `small` profile (download pins in adr-012).

## Tokenizer oracle

The tokenizer oracle gives the reference token IDs that the Kotlin tokenizer is compared with (WI-009, adr-005, adr-014). It runs on the developer machine only, never in CI or the Git hooks, and the app and every gate work without it. It needs Python 3.10 or later and the package `tokenizers`, pinned to 0.23.3. The script refuses any other version.

```bash
python -m pip install tokenizers==0.23.3
```

It reads four small files of the model folder, which the script checks by size and SHA-256 before it loads them. If you have not downloaded the model yet, download only these four files (not the 279 MB model file). The oracle and the two Kotlin checks below use the base files (adr-020, TASK-141):

```bash
(
  set -euo pipefail
  mkdir -p models/multilingual-e5-base
  cd models/multilingual-e5-base
  base=https://huggingface.co/Xenova/multilingual-e5-base/resolve/1ec9243030a27d1a115d5c340572074c125b58b2
  for f in tokenizer.json special_tokens_map.json tokenizer_config.json config.json; do
    curl --fail --location --retry 3 --connect-timeout 30 --output "$f" "$base/$f"
  done
  sha256sum -c <<'EOF'
62c24cdc13d4c9952d63718d6c9fa4c287974249e16b7ade6d5a85e7bbb75626  tokenizer.json
06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f  special_tokens_map.json
efb5c0d09722e5fe59a462cd2a9976ee216d55b037597d997cd3fe833216da15  tokenizer_config.json
4c27930e59106027abab56f7531c1fa6b14bbf31e8229ec36d68affa4e869bcd  config.json
EOF
)
```

The three commands (the global option `--model-dir DIR` goes before the command):

```bash
python scripts/tokenizer_oracle.py encode --input lines.txt --output ids.jsonl --prefix none
python scripts/tokenizer_oracle.py fixture --check
python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt
```

- `encode` reads strict UTF-8 lines (no byte order mark, no carriage return, no empty line) and writes one JSON array of token IDs per line. `--prefix` is `none` (the default), `query` or `passage`. `--input` and `--output` default to standard input and output.
- `fixture` regenerates `expected.jsonl` and `manifest.json` in `core/src/test/resources/tokenizer/` from the hand-written `input.txt`. `fixture --check` writes nothing and exits 1 when the committed files differ. The fixture must contain a line longer than the maximum length; otherwise it exits 1.
- `corpus` encodes every verse of every `*.csv` in `bible/` with the `passage: ` prefix, and with `--queries FILE` also the queries with the `query: ` prefix. Output goes to the git-ignored `tokenizer-oracle/` folder: one `<name>.jsonl` per CSV (lines `{"verse_id":1,"ids":[...]}`), `queries.jsonl`, and `manifest.json`. The text of `bible/` is licensed, so this output is never committed. The manifest lists for each file the `rows`, the `sha256` of the output, the `source` file name, the `input_sha256` of the source file bytes and (for the CSV files) the `texts_sha256` of the verse texts without prefix, each followed by a line feed. Regenerate the folder after every change to `bible/` or to the queries file, because the Kotlin parity check below rejects output that does not match its inputs.
- Padding is off, truncation is explicit (`longest_first`, right side, stride 0, at the `model_max_length` of `tokenizer_config.json`), and special tokens are added. The text is encoded as it is, with no trimming or normalization in the script.

To regenerate the fixture after a deliberate change of `input.txt`, run `python scripts/tokenizer_oracle.py fixture`, review the diff, then run `python scripts/tokenizer_oracle.py fixture --check`. The fixture uses only public domain verses (Reina Valera 1858 and 1909).

Kotlin tokenizer fixture check: `./gradlew :core:tokenizerFixture` (local only, never part of CI or the gate) runs `TokenizerFixtureTest`, which needs the four model files in `models/multilingual-e5-base/` (or another folder given with `-Pevangeliza.modelDir=DIR`), checks their size and SHA-256, loads the Kotlin tokenizer from them, and compares its token IDs line by line with `expected.jsonl` and with `edge-expected.jsonl` (the edge fixture, generated with `python scripts/tokenizer_oracle.py encode --input edge-input.txt --output edge-expected.jsonl`); it fails with `MISSING: ...` when a file or the folder is absent and prints the first mismatching lines otherwise.

Bible CSV check: `./gradlew :core:bibleCsvCheck` (local only, not part of CI or the gate) runs `BibleCsvRealFilesTest`, which parses `rvg_2004.csv`, `rv_1909.csv` and `rv_1858.csv` in `bible/` (or another folder given with `-Pevangeliza.bibleDir=DIR`) with the app's reader, so it also checks that the verses are in order and unique, and that every verse has a stable, non-empty normalized form. It fails with `MISSING: ...` when a file is absent and prints counts only, never verse text.

Kotlin tokenizer parity check: `./gradlew :core:tokenizerParity` (local only, not part of CI or the gate) runs `TokenizerParityTest`, which loads the Kotlin tokenizer, reads `bible/` and the queries file `core/src/test/resources/tokenizer/parity-queries.txt`, checks that the oracle output of the section above matches them, and compares the token IDs of every verse and query with the oracle output. The queries file holds the 43 edge-case queries of TASK-025 followed by the queries of the approved search evaluation set `index-builder/src/test/resources/eval/search-queries-es.tsv` (TASK-089) that are not already in it; `SearchQuerySetTest` in `:index-builder:test` fails when an approved query is missing from the queries file. After a change to either file, regenerate the oracle output with the `corpus` command above.

The task reads five Gradle properties, each with a default: `-Pevangeliza.modelDir=DIR` (default `models/multilingual-e5-base`), `-Pevangeliza.bibleDir=DIR` (default `bible`), `-Pevangeliza.oracleDir=DIR` (default `tokenizer-oracle`), `-Pevangeliza.parityQueries=FILE` (default the queries file above) and `-Pevangeliza.parityReport=FILE` (default `core/build/reports/tokenizer-parity/parity.txt`).

The task fails loudly with one of four messages: `MISSING:` (an input file or folder is absent), `STALE:` (the oracle manifest lacks a field or an entry, which means an older script version or another set of sources wrote it; regenerate with the `corpus` command above), `CORRUPT:` (an oracle file does not match the SHA-256 or the row count of the manifest) and `INPUT:` (a source file or its parsed texts no longer match the `input_sha256` or `texts_sha256` of the manifest, or the verse ids differ). Each message ends with a `Fix:` line.

The console output and the report `core/build/reports/tokenizer-parity/parity.txt` end with `Verdict: PASS` or `Verdict: FAIL`. They hold hashes, labels, counts, indices and token IDs, never verse text. The report file replaces the ID windows of the licensed version RVG 2004 with `[redacted, licensed]`; the console output of a local run shows them.

Exit codes:

- 0: the command succeeded.
- 1: `fixture --check` found a difference or no fixture line is truncated.
- 2: a setup or input error (package or model file missing or wrong, invalid input, or encoded lines that do not share one start and end token).

## Instrumented tests and the 16 KB check

This section is not part of the quality gates, the Git hooks or CI. It needs an emulator with a 16 KB page size and the embedding model on the device, so you run it by hand.

Create the emulator once:

```bash
sdkmanager "system-images;android-35;google_apis_ps16k;x86_64"
avdmanager create avd --name evangeliza-16k --package "system-images;android-35;google_apis_ps16k;x86_64"
emulator -avd evangeliza-16k
```

Hosts without KVM need `ANDROID_I_WANT_MY_TCG=yes` in the environment and `-accel off` on the `emulator` command; the emulator is then very slow.

Check the page size, then push the model (see the Embedding model section for the download):

```bash
adb shell getconf PAGE_SIZE
adb shell mkdir -p /data/local/tmp/evangeliza-models-base
MSYS_NO_PATHCONV=1 adb push models/multilingual-e5-base/model_quantized.onnx /data/local/tmp/evangeliza-models-base/
adb shell chmod 755 /data/local/tmp/evangeliza-models-base
adb shell chmod 644 /data/local/tmp/evangeliza-models-base/model_quantized.onnx
adb shell sha256sum /data/local/tmp/evangeliza-models-base/model_quantized.onnx
```

- `getconf PAGE_SIZE` must print `16384`.
- The `sha256sum` output must match the model file hash pinned in adr-020 and listed above.

Run the instrumented test and read the result. Connect only that emulator, or set `ANDROID_SERIAL`; never run it on a phone.

The instrumented tests that need no phone (for example the Keystore round trip, `AndroidKeystoreKeySourceTest`) run on the read-only emulator on port 5580: `ANDROID_SERIAL=emulator-5580 ./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.gamug.evangeliza.data.keys.AndroidKeystoreKeySourceTest`. Never use the phone or `emulator-5554` for them.

```bash
./gradlew connectedDebugAndroidTest
adb logcat -d -s Rsk014Spike
```

The log line carries the page size, the embedding dimension (768), the norm and the first four values.

Then check the debug APK for 16 KB alignment:

```bash
./gradlew assembleDebug
python3 scripts/check_16kb_alignment.py
```

The script runs `zipalign -c -P 16 -v 4` and an ELF check of every `lib/<abi>/*.so`, and always runs both. Exit codes:

- 0: both checks pass.
- 1: a check failed, or the APK has no `.so` file.
- 2: a setup step failed (APK, SDK or zipalign missing, or zipalign did not run).

## Building the vector indexes

This section is local only. It is not part of CI, the gate or the Git hooks. `:index-builder` embeds every verse of the real Bible CSV files with the real model and writes one index file per version (format: adr-019). The files come from licensed text, so they go to the git-ignored `indexes/` folder at the repository root and are never committed.

Prerequisites: the model and tokenizer files in `models/multilingual-e5-base/` (see "Embedding model"; the builder refuses to run if the model file hash differs from adr-020) and the CSV files `rvg_2004.csv`, `rv_1909.csv` and `rv_1858.csv` in `bible/`.

```bash
./gradlew :index-builder:buildIndexes
```

Options, each as `-Pname=value`:

| Property | Default | Meaning |
| --- | --- | --- |
| `evangeliza.bibleDir` | `bible/` | Folder with the CSV files |
| `evangeliza.modelDir` | `models/multilingual-e5-base/` | Folder with the model and tokenizer files |
| `evangeliza.indexOutDir` | `indexes/` | Output folder |
| `evangeliza.indexVersions` | `rvg_2004,rv_1909,rv_1858` | Versions to build, comma-separated |

For each version the task writes `<version>.vec` and `<version>.vec.sha256` (the full-file SHA-256 in `sha256sum` format). A file is written under a temporary name, read back with every check including the payload hash, and only then moved into place. The log shows versions, counts and sizes, never verse text. A full version takes about 6 minutes on the PC. Expected sizes: 24148480 bytes for `rvg_2004` and `rv_1909`, 6192896 bytes for `rv_1858`.

Hosting (TASK-144): `rv_1909.vec` and `rv_1858.vec` are downloaded from the public dataset `gamug/evangeliza-vectors`, and the app accepts a file only if its size and SHA-256 match `app/src/main/assets/vectors/manifest.properties`. After a rebuild, the owner replaces the two hosted files (the assistant never uploads without approval; the token is read from `.env` only inside an upload script and never printed), then the manifest takes the new sizes and the `.vec.sha256` hashes from `indexes/`. `rvg_2004.vec` is bundled and is not hosted. An app build older than WI-041 rejects the new files and a newer build rejects the old ones (`MODEL_MISMATCH`).

Determinism check (RSK-004):

```bash
./gradlew :index-builder:indexDeterminism
```

It builds a small invented excerpt (`index-builder/src/test/resources/determinism/excerpt.csv`) twice with the real model and fails if the two builds differ. It then compares the result with `excerpt-real-model.sha256` in the same folder: the hash must match, or the file must be within tolerance of the stored reference file `excerpt-real-model.vec` (int8 values differ by at most 1, scales by at most 0.1%), because floating-point kernels can differ between CPU types. If no hash is stored yet, it prints the hash and skips the comparison. The gate runs a hermetic version of this test with a fake encoder and the stored `excerpt-fake.sha256`.

Real-model embedding check (TASK-142): `./gradlew :index-builder:realModelEmbedding` embeds three invented sentences with the base model and checks the input names, 768 values, finite values and unit length. Local only, like the determinism check. `realModelEmbedding` also writes the RSK-014 device reference (`index-builder/build/reports/rsk014/reference-embedding.txt`).

## Evaluating search quality (TASK-090)

This section is local only. It is not part of CI, the gate or the Git hooks. `:index-builder:evaluateSearch` runs the approved Spanish query set (`index-builder/src/test/resources/eval/search-queries-es.tsv`, TASK-089) against the real indexes with the real model and prints the top-5 hit rate of each version (AC-FR013-02).

Expected verses in the query file may be ranges inside one chapter, `book-chapter-first..last` (for example `43-11-33..38`), separated by `;` like single ids; see the file header.

Prerequisites: the `models/multilingual-e5-base/` folder (checked against adr-020), the CSV files in `bible/` and the index files in `indexes/` built by `buildIndexes`.

```bash
./gradlew :index-builder:evaluateSearch
```

Options, each as `-Pname=value`:

| Property | Default | Meaning |
| --- | --- | --- |
| `evangeliza.evalQueries` | the approved query set | Tab separated query file |
| `evangeliza.bibleDir` | `bible/` | Folder with the CSV files |
| `evangeliza.modelDir` | `models/multilingual-e5-base/` | Folder with the model and tokenizer files |
| `evangeliza.indexDir` | `indexes/` | Folder with the index files |
| `evangeliza.evalVersions` | `rvg_2004,rv_1909,rv_1858` | Versions to evaluate, comma-separated |
| `evangeliza.rrfK` | `60` | Reciprocal rank fusion constant |
| `evangeliza.exactRanks` | `TIED` | `TIED` or `IN_ORDER` |
| `evangeliza.semanticTopN` | `15` | Semantic list length fed to the fusion |
| `evangeliza.exactLimit` | `15` | Exact-text list length fed to the fusion |
| `evangeliza.evalFailOnMiss` | `false` | Exit nonzero when the hybrid mode has a miss |

Three modes are scored: hybrid (semantic and exact text fused, the AC-FR013-02 headline), semantic only and exact text only. Semantic and exact text are informational. Scoring: an expected id that a version lacks (for example an Old Testament id in `rv_1858`) is skipped, and a query with no expected id left is not scored for that version. A query is a hit when any remaining expected id is in the top 5.

The report is written to `index-builder/build/reports/search-eval/search-eval.md` and printed. It holds counts, verse ids and the approved query strings only, never verse text. The task exits 0 when there are misses (TASK-091 tunes them); it exits nonzero on setup errors (missing file, wrong model hash, index that does not fit the CSV file) or with `-Pevangeliza.evalFailOnMiss=true` when the hybrid mode has a miss. To try another setting, for example: `./gradlew :index-builder:evaluateSearch -Pevangeliza.rrfK=30`.

## Preprocessing experiments (TASK-091)

This section is local only. It is not part of CI, the gate or the Git hooks. `:index-builder:evaluatePreprocessing` compares experimental ways of preparing the verse text and the query before embedding, using the approved Spanish query set and the same evaluator as `evaluateSearch`. Nothing it builds is an index: float embeddings are cached under `index-builder/build/experiments/` in a private `.f32` and `.key` format that the app cannot load. The cache is never committed, uploaded or shipped, and production stays on preprocessing version 1 (adr-019).

Prerequisites: the `models/multilingual-e5-base/` folder (checked against adr-020) and the CSV files in `bible/`. The `indexes/` folder is not needed.

```bash
./gradlew :index-builder:evaluatePreprocessing
```

Options, each as `-Pname=value`:

| Property | Default | Meaning |
| --- | --- | --- |
| `evangeliza.experimentVariants` | `v1,v1-float,query-as-passage,both-query,normalized,context-1` | Variants to compare, comma-separated |
| `evangeliza.experimentVersions` | `rv_1858,rv_1909` | Versions to evaluate, comma-separated |

The other properties are the ones of `evaluateSearch`: `evangeliza.evalQueries`, `evangeliza.bibleDir`, `evangeliza.modelDir`, `evangeliza.rrfK`, `evangeliza.exactRanks`, `evangeliza.semanticTopN` and `evangeliza.exactLimit`.

Variants:

- `v1`: the production recipe. `passage: ` plus the verse text, `query: ` plus the trimmed query, int8 scan.
- `v1-float`: as `v1`, with a float scan instead of the int8 scan (shows what the int8 rounding costs).
- `query-as-passage`: as `v1`, but the query gets the `passage: ` prefix.
- `both-query`: the verses and the query both get the `query: ` prefix.
- `normalized`: verse and query text go through the text normalizer before embedding.
- `context-1`: each verse input holds the previous verse, the verse and the next verse of the same chapter.
- `reference` (not in the default list): each verse input starts with its book name, chapter and verse.
- `context-2` (not in the default list): as `context-1`, with two verses on each side.

Outputs, in `index-builder/build/reports/search-eval/`: `preprocessing-experiments.md` (ids, counts and percentages only, with the change against `v1` for each version) and `preprocessing/<variant>.md` (the full report of one variant, with its misses, in the format of `search-eval.md`). The task exits 0 whatever the scores; it exits nonzero on setup errors (missing file, wrong model hash).

The cache key is the passage format plus the SHA-256 of the CSV file and of the model, so a changed file is embedded again. After a change to the tokenizer code, delete `index-builder/build/experiments/` by hand. Durations: a new passage format takes about 1 minute for `rv_1858` and about 4 minutes for `rv_1909` (`context-1` about three times longer); a run that finds everything cached takes under 1 minute.

## Old-spelling candidates

This section is local only. It is not part of CI, the gate or the Git hooks. `:core:spellingCandidates` reads the real CSV files in `bible/` and lists the word forms of `rv_1858` and `rv_1909` that `rvg_2004` does not have, with a proposed modern form for each. The output goes to the git-ignored `spelling-candidates/` folder at the repository root. It holds word forms and counts only, never verse text, and is never committed because the forms come from licensed text.

```bash
./gradlew :core:spellingCandidates
```

Options, each as `-Pname=value`: `evangeliza.bibleDir` (default `bible/`) and `evangeliza.spellingOutDir` (default `spelling-candidates/`). The task fails if one of `rvg_2004.csv`, `rv_1909.csv` and `rv_1858.csv` is missing. The console shows counts only.

Output files:

- `review.tsv`: one row per candidate, with a blank `decision` column. `class` A means a spelling rule proposed an attested modern word, B the nearest word by edit distance, C no proposal. Rows are sorted by class, then by total uses. `cap_pct` is the percent of uses that start with a capital letter (a high value points to a proper name).
- `summary.md`: candidate counts per version, per class and per rule.
- `joins.tsv`: forms joined by a hyphen or an apostrophe (for example `aa-bb`). The normalizer splits them, so the map cannot fix them; they are only reported.

Review: write `y` in `decision` for each row to accept. Class A: review all rows if there are at most 1500, otherwise the 500 most used plus every 10th of the rest; a rule whose sample is accepted at 95% or more may be accepted in bulk, otherwise review it fully or drop it. Class B: review the 300 most used only. Class C is never mapped; scan the 100 most used to find missing rules. Check false merges, such as different words that differ only by a leading `h`, `f`, `b` or `v`. Only accepted rows go into `core/src/main/resources/io/github/gamug/evangeliza/core/text/spelling/old-spelling-map.tsv` (`variant`, a tab, `modern`; sorted by variant, normalized, one word each; the parser in `OldSpellingMapParser` rejects a bad file).

## Search latency benchmark (RSK-001)

This section is not part of the quality gates, the Git hooks or CI. It measures end-to-end search latency and memory (tokenize, embed, int8 scan, top 15) with the real model and a throwaway synthetic vector file, once with the vectors on the Java heap and once memory-mapped. `SearchLatencyBenchmarkTest` is skipped unless `-e rsk001 true` is given, so a plain `connectedDebugAndroidTest` still runs. The synthetic file (`cacheDir/rsk001/synthetic-vectors.i8`, raw int8, no header) is not the WI-021 index format and is deleted after the run. The debug APK must carry `assets/bible/rvg_2004.csv` (see "Bible text in the build"), because the verse count comes from it.

Push the model, the three tokenizer files and the queries file, and check the hashes against adr-020 and the host files (Git Bash needs `MSYS_NO_PATHCONV=1` before `adb push`, or it rewrites the device paths):

```bash
adb shell mkdir -p /data/local/tmp/evangeliza-models-base
MSYS_NO_PATHCONV=1 adb push models/multilingual-e5-base/model_quantized.onnx /data/local/tmp/evangeliza-models-base/
MSYS_NO_PATHCONV=1 adb push models/multilingual-e5-base/tokenizer.json /data/local/tmp/evangeliza-models-base/
MSYS_NO_PATHCONV=1 adb push models/multilingual-e5-base/tokenizer_config.json /data/local/tmp/evangeliza-models-base/
MSYS_NO_PATHCONV=1 adb push models/multilingual-e5-base/config.json /data/local/tmp/evangeliza-models-base/
MSYS_NO_PATHCONV=1 adb push core/src/test/resources/tokenizer/parity-queries.txt /data/local/tmp/evangeliza-models-base/
adb shell chmod 755 /data/local/tmp/evangeliza-models-base
adb shell chmod 644 /data/local/tmp/evangeliza-models-base/*
adb shell sha256sum /data/local/tmp/evangeliza-models-base/*
```

Correctness of the embedder on the device (cosine of at least 0.99 with the RSK-014 reference), the percentile test, and the benchmark smoke run on an emulator (timings are not meaningful there):

```bash
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.gamug.evangeliza.data.embedding.OnnxEmbedderDeviceTest
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.gamug.evangeliza.spike.LatencyStatsTest
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.gamug.evangeliza.spike.SearchLatencyBenchmarkTest -Pandroid.testInstrumentationRunnerArguments.rsk001=true -Pandroid.testInstrumentationRunnerArguments.rounds=1
```

On a phone, do not use `connectedDebugAndroidTest`: AGP uninstalls the APKs afterwards, which deletes the data of the debug install. Install with `./gradlew :app:installDebug :app:installDebugAndroidTest` and run:

```bash
adb logcat -c
adb shell am instrument -w -r -e class io.github.gamug.evangeliza.spike.SearchLatencyBenchmarkTest -e rsk001 true -e rounds 5 -e ballastTargetAvailMb 1500 -e runLabel B1 io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s Rsk001Spike
```

Arguments (all optional except `rsk001`): `modelDir` (default the folder of the chosen profile, `/data/local/tmp/evangeliza-models-base` for `base`), `rounds` (default 5), `ballastTargetAvailMb` (default 0, no ballast; the run command above chooses 1500), `ballastMaxMb` (default 3072), `ortThreads` (default 0, the ORT default), `seed` (default 20261218) and `runLabel` (default `run`). The ballast allocates incompressible 64 MB direct buffers until the available memory reaches the target, before the model and the vectors are loaded.

The log carries one `key=value` line per result and one `raw,...` line per sample (numbers and query indices only, never query or verse text). The test fails on a missing precondition or when the heap and memory-mapped hits differ, never on latency.

If SELinux on a production device blocks reads of `/data/local/tmp`, push the same files to `/sdcard/Android/data/io.github.gamug.evangeliza/files/evangeliza-models-base` and add `-e modelDir /sdcard/Android/data/io.github.gamug.evangeliza/files/evangeliza-models-base`. The emulator allowed the first folder in RSK-014; a physical device is not verified.

### Result files on the phone

Each run also writes its results to `/sdcard/Android/data/io.github.gamug.evangeliza/files/bench/<runLabel>.txt` (characters outside letters, digits, `.`, `_` and `-` in the label become `_`). The file holds the same `key=value` and `raw,...` lines as the log (numbers and query indices only, never query or verse text), and ends with `complete=true` only when the run finished; a failed or aborted run has no `complete=` line. A new run with the same label replaces the file.

List and pull the files:

```bash
adb shell ls /sdcard/Android/data/io.github.gamug.evangeliza/files/bench/
adb pull /sdcard/Android/data/io.github.gamug.evangeliza/files/bench/ app/build/bench/phone
```

After a USB drop (for example Samsung Auto Blocker under an organization policy), a run that finished while the phone was disconnected can be recovered from this file instead of being rerun. An uninstall or `pm clear` deletes the files.

### Model profiles

The search benchmark loads one of two embedding models (WI-026, TASK-143). `-e model base` (the default) is the shipped model (adr-020: `multilingual-e5-base`, 768 dimensions, `model_quantized.onnx`, 278647662 bytes) and loads through the app embedder. `-e model small` (384 dimensions, `/data/local/tmp/evangeliza-models`, its own four files) is kept for comparison through the test-only embedder; its files come from `models/multilingual-e5-small/` (see "Embedding model").

Each profile tokenizes with the files in its own folder (`tokenizerDir` defaults to `modelDir`); the reranker reuses that tokenizer, so its ids are a stand-in. The run fails when that tokenizer has more than 250002 pieces.

### Rerank benchmark

`RerankLatencyBenchmarkTest` times a cross-encoder (`reranker-mmarco-mminilm-l12`, `model_quint8_avx2.onnx`, 118620016 bytes) over the first N passages for each query, with an optional query embedding in the same process. It is skipped unless `-e rerank true` is given. It fails on a missing precondition or a wrong model output (shape, non-finite score), never on latency. The pairs are built as `<s> query </s></s> passage </s>` from the token ids and cut to `rerankMaxLength`; the query has no `query: ` prefix.

```bash
adb shell mkdir -p /data/local/tmp/evangeliza-rerank
MSYS_NO_PATHCONV=1 adb push models/reranker-mmarco-mminilm-l12/model_quint8_avx2.onnx /data/local/tmp/evangeliza-rerank/
MSYS_NO_PATHCONV=1 adb push models/reranker-mmarco-mminilm-l12/tokenizer.json /data/local/tmp/evangeliza-rerank/
MSYS_NO_PATHCONV=1 adb push models/reranker-mmarco-mminilm-l12/config.json /data/local/tmp/evangeliza-rerank/
adb shell chmod 755 /data/local/tmp/evangeliza-rerank
adb shell chmod 644 /data/local/tmp/evangeliza-rerank/*
adb shell sha256sum /data/local/tmp/evangeliza-rerank/*
```

Arguments added by WI-026 (the existing ones are unchanged; `ortThreads` applies to both ONNX sessions):

| Argument | Default | Meaning |
| --- | --- | --- |
| `model` | `base` | `base` or `small`; the embedding model of the search benchmark and of `alsoLoadEmbedder` |
| `modelDir` | the folder of the chosen model | `/data/local/tmp/evangeliza-models` or `/data/local/tmp/evangeliza-models-base` |
| `tokenizerDir` | the folder of the chosen model | where `tokenizer.json`, `tokenizer_config.json`, `config.json` and `parity-queries.txt` are read |
| `sustained` | 0 (off) | number of queries of the sustained run; at least twice `sustainedWindow` |
| `sustainedWindow` | 50 | queries in the first and the last window that are compared |
| `sustainedRerank` | 0 (off) | candidates reranked after every sustained query; needs `sustained` |
| `rerank` | off | `true` runs `RerankLatencyBenchmarkTest` |
| `rerankDir` | `/data/local/tmp/evangeliza-rerank` | folder of the reranker files |
| `candidates` | `20,50` | candidate counts to measure, comma separated |
| `rerankBatch` | 0 | pairs per ONNX run; 0 puts all candidates in one batch |
| `rerankMaxLength` | 256 | maximum ids of a pair |
| `passageStride` | 1 | every n-th verse is a passage; 1 takes the first verses, a larger value spreads them |
| `alsoLoadEmbedder` | `false` | `true` also loads the embedding model and times one query embedding before each rerank |

### Sustained run

`-e sustained 300` makes `SearchLatencyBenchmarkTest` run 300 queries back to back after the cold query, instead of the 5 warm rounds, with `mode=sustained` in the log. It reports whole-run summaries and the p95 of the first and last `sustainedWindow` queries (`sustained.first.*`, `sustained.last.*`) with their ratio (`sustained.<name>.p95DriftRatio`), for the search (`search` = e2e mmap plus rerank), `embed`, `e2eMmap` and, with `-e sustainedRerank 50`, `rerank`. A ratio above 1 means the phone slowed down. The thermal status is read every 10 queries, outside the timings, and the battery level, thermal status and thermal headroom at the start and the end. Battery drain is not meaningful while the phone charges over USB.

### Trade-off matrix (A-H)

Recorded for WI-026 when the default was `small`; from TASK-143 the default is `base`, so A, Ds, G-small and H-small need `-e model small`.

Run on the phone through the path that does not uninstall (`:app:installDebug :app:installDebugAndroidTest`). Start with a larger log buffer, because logcat can drop lines; the helper waits 180 seconds after each run so the phone cools down.

```bash
export ANDROID_SERIAL=R5CY3216GCT
R=io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner
S=io.github.gamug.evangeliza.spike.SearchLatencyBenchmarkTest
K=io.github.gamug.evangeliza.spike.RerankLatencyBenchmarkTest
mkdir -p app/build/bench; adb logcat -G 16M
bench() { label=$1; shift; adb logcat -c; adb shell am instrument -w -r "$@" -e runLabel "$label" $R; adb logcat -d -s Rsk001Spike > "app/build/bench/$label.log"; sleep 180; }
```

- A (small embedder, the baseline): `bench A-t$t -e class $S -e rsk001 true -e rounds 5 -e ortThreads $t` for `t` in 0, 2, 1.
- B (base embedder): the same with `-e model base`, labelled `B-t$t`.
- C (reranker alone): `bench C-t$t -e class $K -e rerank true -e rounds 5 -e candidates 20,50 -e passageStride 600 -e ortThreads $t`.
- D (embedder and reranker in one process): C plus `-e alsoLoadEmbedder true`, labelled `Ds-t$t` (small) and `Db-t$t` (with `-e model base`).
- F (memory pressure): `F-B`, `F-Ds` and `F-Db` repeat B and the two D runs with `-e ballastTargetAvailMb 1500`.
- G (cold start): before each run force-stop `io.github.gamug.evangeliza` and `io.github.gamug.evangeliza.test` with `adb shell am force-stop`. `G-small` and `G-base` are the search benchmark with `-e rounds 1`; `G-rr` is `-e class $K -e rerank true -e candidates 50`.
- H (sustained): `H-small` and `H-base` use `-e sustained 300`; `H-base-r50` adds `-e model base -e sustainedRerank 50 -e passageStride 600`.

Limits to keep in mind when reading the results:

- Tokenization is a stand-in: the small model tokenizer, pairs joined by concatenation and cut to 256. Lengths are realistic, the ids are not exact, so only latency is valid.
- The passages are the first N verses unless `passageStride` spreads them.
- The model files are in the file cache in run G, so it is a warm-cache cold start, not a first read from storage.
- Battery drain is not meaningful while the phone charges over USB.
- `model_quint8_avx2.onnx` is tuned for x86 and runs on ARM here, so the rerank numbers may be pessimistic.
- Two ONNX sessions in one process each keep their own thread pool.
- The log keys are the same for every profile; compare `model.profile`, `modelBytes` and the SHA-256 keys (`modelSha256`, `rerank.modelSha256`, computed after the measurement) before comparing numbers.

## Exact-text scan benchmark (TASK-078)

This section is not part of the quality gates, the Git hooks or CI. It measures the exact-text search (FR-038) on invented text: a scan of `verse.normalized_text` (the shipped design) and, for comparison, an FTS4 index created only in a throwaway database. `ExactScanBenchmarkTest` is skipped unless `-e exactScan true` is given. It builds the database `exact-scan-benchmark.db` (never the app database) with three invented versions of 31102, 31102 and 7957 verses, and deletes it before and after the run. It fails on a wrong precondition or a wrong result, never on latency. The log tag is `ExactScanBench`; it holds `key=value` numbers only, never text.

Decision rule: the scan wins when the p95 of query Q0 (two words that are never found, a full scan) is 150 ms or less. Otherwise an FTS4 proposal (schema v3) is written for approval.

Emulator run. Always set `ANDROID_SERIAL`: without it `connectedDebugAndroidTest` runs on every connected device, including the phone (R5CY3216GCT), and uninstalls its debug app.

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.gamug.evangeliza.data.search.ExactScanBenchmarkTest -Pandroid.testInstrumentationRunnerArguments.exactScan=true
adb -s emulator-5554 logcat -d -s ExactScanBench
```

Phone run, only at the end of the WI checklist and only through the path that does not uninstall:

```bash
./gradlew :app:installDebug :app:installDebugAndroidTest
adb logcat -c
adb shell am instrument -w -r -e class io.github.gamug.evangeliza.data.search.ExactScanBenchmarkTest -e exactScan true io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s ExactScanBench
```

## Vector downloads (WI-025)

The indexes of the versions that are not bundled (`rv_1909`, `rv_1858`) are downloaded by the app (FR-045).

- The only source of addresses is `app/src/main/assets/vectors/manifest.properties` (TASK-086). A manifest entry is used only if its URL starts with `https://huggingface.co/datasets/`, its size is above zero, its SHA-256 is 64 lower-case hex digits and its index format has major version 1.
- The files live in the app's private storage: `files/vectors/<code>.vec` (verified) and `files/vectors/<code>.vec.part` (partial). To start over on a phone, run `adb shell run-as io.github.gamug.evangeliza rm -r files/vectors` (a debug build).
- A download resumes from the partial file with a `Range` request. A file is installed only after the size, the SHA-256 and the adr-019 header and payload checks pass; it is then moved into place in one step.
- `android.permission.INTERNET` is declared for this download and the AI provider requests (WI-027). `ACCESS_NETWORK_STATE` stays removed (TASK-088 decides). The code that names network APIs lives only in `data/download` and `data/provider` (`NetworkCodeStaysInNetworkPackagesTest`).
- A download sends no token and no authorization header: the dataset is public. `HF_TOKEN` is for uploads only and never ships in the app.
- Timeouts and retries: 15 s to connect, 30 s without data, 4 attempts, with 1, 2 and 4 s between them. When the attempts run out because of the connection, the download is "interrupted" and the partial file is kept; after server errors the partial file is deleted.
- Downloads run only while the app process lives; there is no background service.
- The phone check (airplane mode, pause, resume, interrupted connection) is on the WI-025 end-of-WI checklist.

## AI provider presets (WI-027)

The addresses and models of the four AI providers (DeepSeek, OpenAI, Gemini, Claude) are in one table, `ProviderPresets.kt` (`domain/provider`), approved in TASK-092.

- Changing a model is a one-line edit of that table plus its test (`ProviderPresetsTest`). The names change often: recheck them before each release.
- The default provider is DeepSeek, a constant tested against `DEFAULT_LLM_PROVIDER` in `.env.example`. The build does not read `.env`. From TASK-096 the included (default) key is injected into `BuildConfig.DEFAULT_LLM_KEY` for release builds only, from the `LLM_API_KEY` environment variable (adr-023). Debug and CI builds always get an empty string, even when the variable is set. Before any upload, cap the included key at the provider (RSK-009). Never print or commit its value.
- The adapters parse answers with kotlinx.serialization 1.13.0 and its Gradle plugin (adr-021).
- The adapters live in `data/provider` with their own HTTP client: 60 s for the whole call, no redirects and no resend. Only that package may name the key headers (`Authorization` and `x-api-key`).
- `OpenAiCompatibleProvider` serves DeepSeek, OpenAI and Gemini. `AnthropicProvider` serves Claude: it sends the key in `x-api-key`, the header `anthropic-version: 2026-10-21`, the instructions in the top-level `system` field and `max_tokens` 4096 (a constant in that file). It returns the joined text blocks and ignores the others, such as thinking.
- Error mapping: offline or a failed connection is NETWORK, no answer in 60 s is TIMEOUT, 401 and 403 are AUTHENTICATION, 429 is RATE_LIMIT, and any other status or an unreadable or empty answer is SERVER. An answer that was cut off is returned with `truncated` set. Both adapters use this mapping. SERVER therefore includes 402 (billing) and 529 (overloaded), so its Spanish text must not promise that waiting helps.
- The test fixtures in `app/src/test/resources/provider` are hand-written from the documented shapes of each provider. They are not live recordings.

## Testing on the phone over USB

Until the Play internal testing channel works (TASK-119 is paused while the Play Console verifies the account), UI tasks are checked with the debug APK.

1. Build it: `./gradlew :app:assembleDebug`. The file is `app/build/outputs/apk/debug/app-debug.apk`.
2. Copy route: connect the phone by USB, choose file transfer on the phone, copy the APK to the Downloads folder, open it with the Files app and allow that app to install unknown apps.
3. adb route (faster for repeated builds): enable Developer options and USB debugging on the phone, accept the prompt, and run `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
4. The pull request lists what to check, and the CHANGELOG records the device and the build. A debug build is signed with the debug key, so it must be uninstalled before installing a build from Play.

### Confirming ONNX Runtime telemetry is off (TASK-140)

ONNX Runtime's Android library declares the INTERNET permission, the ACCESS_NETWORK_STATE permission and a telemetry provider. The app removes all three in its manifest and also calls `setTelemetry(false)` on the environment. To confirm on a device or emulator:

1. Install the debug APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. Clear the log: `adb logcat -c`.
3. Start the app and run one meaning search, or just start it (the environment is created when the model loads).
4. `adb logcat -d -s ORTTelemetry:*` must print no log lines, only the `beginning of` headers. A native line such as `telemetry_1ds.cc ... HttpClient was not initialized` is acceptable.
5. `adb shell "dumpsys package io.github.gamug.evangeliza | grep -i -e permission -e onnxruntime"` must show neither `android.permission.INTERNET`, nor `android.permission.ACCESS_NETWORK_STATE`, nor anything named onnxruntime.

## Play size measurement (bundletool)

This section is not part of the quality gates, the Git hooks or CI. It measures how large the release bundle is for Google Play (WI-011, FR-013, AC-FR013-06, RSK-018) and runs by hand on the developer machine only. The bundletool jar is git-ignored (`/tools/bundletool/`) and never committed. The user approved the version on 2026-12-15.

| Item | Value |
| --- | --- |
| Release | bundletool 1.18.3 (GitHub `google/bundletool`, published 2025-12-15) |
| Asset | `bundletool-all-1.18.3.jar`, 32520401 bytes |
| SHA-256 | `a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29` |
| GitHub digest | `sha256:a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29` (`assets[].digest` of the release API), identical to the SHA-256 above |

```bash
(
  set -euo pipefail
  mkdir -p tools/bundletool
  cd tools/bundletool
  curl --fail --location --retry 3 --connect-timeout 30 --output bundletool-all-1.18.3.jar https://github.com/google/bundletool/releases/download/1.18.3/bundletool-all-1.18.3.jar
  sha256sum -c <<'EOF'
a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29  bundletool-all-1.18.3.jar
EOF
)
```

The line must print `OK`, and `java -jar tools/bundletool/bundletool-all-1.18.3.jar version` must print `1.18.3`.

The procedure, with the experiment kept out of the repository tree:

From TASK-146 the measurement uses the real files, not a stand-in: the base model, the real `rvg_2004.vec` and the three Bible texts, as the release build copies them (adr-020). The first measurement, with the small model and a random stand-in vectors file, is kept in `docs/spikes/rsk-018-play-size.md`.

- Create a detached worktree outside the repository, for example `git worktree add --detach ../evangeliza-rsk018 master`, and copy `local.properties` into it (or set `ANDROID_HOME`).
- Run the release bundle in the worktree with the real folders of the main checkout: `./gradlew bundleRelease -Pevangeliza.bibleDir=<repo>/bible -Pevangeliza.modelDir=<repo>/models/multilingual-e5-base -Pevangeliza.indexDir=<repo>/indexes`. The release build copies the files itself and refuses to build when one is missing, so no manual copy is needed.
- The bundle then holds the model (278647662 bytes), the tokenizer files, the three Bible texts and the real `rvg_2004.vec` (24148480 bytes). It is licensed text: never commit it or upload it.
- Measure, then remove the scratch files and the worktree (`git worktree remove --force ../evangeliza-rsk018`).

```bash
BT="java -jar tools/bundletool/bundletool-all-1.18.3.jar"
AAB=app/build/outputs/bundle/release/app-release.aab
$BT help get-size
$BT help build-apks
$BT build-apks --bundle=$AAB --output=app.apks --overwrite
$BT get-size total --apks=app.apks
$BT get-size total --apks=app.apks --dimensions=ABI,SCREEN_DENSITY,LANGUAGE,SDK
$BT get-size total --apks=app.apks --device-spec=arm64-4gb.json
$BT build-apks --bundle=$AAB --output=universal.apks --mode=universal --overwrite
```

Notes:

- `get-size total` takes `--apks` (an APK set from `build-apks`), not `--bundle`, so the `build-apks` step is needed first.
- The device spec file is hand-written: `{"supportedAbis":["arm64-v8a"],"supportedLocales":["es-ES"],"screenDensity":420,"sdkVersion":34}`. The device spec has no RAM field.
- `build-apks` without `--ks` uses the debug keystore if it exists, and prints a warning that the APKs are not signed otherwise. No release key is created.
- The bundle holds the licensed Bible text. Never commit it, never upload it, and delete it and the APK sets after the measurement.

## Phone checklist for WI-041 (TASK-146, run once on the S24 FE)

Run this one pass after the WI-041 code is merged (done on 2026-12-26, results in `docs/evaluation/search-quality.md`, "Shipped app on the phone"). Use the debug install over USB, and never `connectedDebugAndroidTest` on the phone (it uninstalls the app). Record the numbers, then the assistant writes them into `docs/evaluation/search-quality.md` ("On-phone time and memory") and the CHANGELOG. Limits: AC-FR013-05 warm p95 up to 2000 ms with free memory limited to about 1500 MB (the 4 GB case); the earlier comparison limits (warm p95 up to 500 ms at 2 threads, first search up to 3 s, peak memory up to 800 MB above the baseline, no thermal throttling) are the stricter reference.

1. Build and install: `./gradlew :app:installDebug :app:installDebugAndroidTest` with `ANDROID_SERIAL=R5CY3216GCT` (the phone). The first start copies the model and the index (about 300 MB) into the app storage, so keep free space for them.
2. Push the base model as in "Search latency benchmark" (the four files and `parity-queries.txt`) and check the three hashes there against adr-020.
3. Open the app, wait for the first start to finish and check that Buscar returns verses for the three versions (`rvg_2004` is bundled; `rv_1909` and `rv_1858` are downloaded by the app and must be accepted, because the hosted files were replaced). Note any message about the search being unavailable.
4. Correctness of the embedder: run `OnnxEmbedderDeviceTest` with `adb shell am instrument -w -r -e class io.github.gamug.evangeliza.data.embedding.OnnxEmbedderDeviceTest io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner`. It must print `OK (1 test)`; `adb logcat -d -s Rsk001Spike` shows dimension 768 and a cosine of at least 0.99.
5. Latency and memory (4 GB case): `adb shell am instrument -w -r -e class io.github.gamug.evangeliza.spike.SearchLatencyBenchmarkTest -e rsk001 true -e rounds 5 -e ballastTargetAvailMb 1500 -e ortThreads 2 -e runLabel W41 io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner`, then `adb logcat -d -s Rsk001Spike` or pull the file in `files/bench/W41.txt`. Report the warm p95, the first search, the model load time and the peak memory.
6. If the phone drops the USB link (Auto Blocker), the run result stays in `files/bench/W41.txt`; ask for the file instead of a rerun.

If the warm p95 is above 2000 ms under the 1500 MB limit, or the app is killed, stop and propose a new ADR (an asset pack, or a return to the small model). The Play size part of TASK-146 is done and recorded in `docs/spikes/rsk-018-play-size.md`.

## Phone checklist for WI-031 (Buscar en detalle, run once at the end of the Work Item)

Run this one pass after TASK-192 is merged. Use the debug install over USB, and never `connectedDebugAndroidTest` on the phone (it uninstalls the app). A real provider key is needed, and each question sends the text and verses to the provider and spends quota.

1. Scenarios 1 and 5 with the real provider: ask the US-005 question about faith and works. The answer arrives within 60 seconds, and a citation opens its preview with the open-chapter button.
2. Scenario 2: no reference without a verified citation is a link. An invented citation cannot be forced with a real provider, so the automated tests are the proof; note whether the dropped-citation line appears.
3. Scenario 3, airplane mode: the connection reason shows and the question stays. Retry works once back online, and the offline search button works while offline.
4. Preguntar a la IA from the verse menu with one verse, a range and separate verses: a new chat, the reference in the box, the keyboard open, nothing sent.
5. Wrong key: the rejected-key banner opens the AI settings. Fix the key, go back to the same chat, and retry works.
6. Light, sepia and dark themes: contrast of the notice, answer, banners and sheets.
7. 200 % text: nothing is cut off or unreachable in the verse menu, chat, banners and sheets.
8. TalkBack: focus returns to a sensible place after the citation preview and the answer sheet close.
9. TalkBack: a failure banner is read once.
10. Real rotation: with an answer, with a sheet open, and while waiting.
11. Open chapter when the active version lacks the book: get an answer citing an Old Testament verse, switch to RV 1858, then open the chapter from the preview.
12. TASK-191, no space: start from a fresh install with storage almost full (this erases the app's data, so agree it with the user first). Ask a question, free the space and tap retry: search works without a restart.
13. TASK-191, damaged file: with RV 1909 downloaded, stop the app and damage its `.vec` file (the folder is in `VectorFileLayout.kt`; reach it with `adb shell run-as`). Reopen, ask and tap retry: the download restarts, the question is answered with exact words meanwhile, and meaning search works afterwards.

## Phone checklist for WI-032 (saved chats, run once at the end of the Work Item)

Run this one pass after TASK-195 is merged. Use the debug or the signed release install over USB, and never `connectedDebugAndroidTest` on the phone (it uninstalls the app). Prefer an older phone as well as the reference phone for the focus and keyboard items, because `FocusManager.clearFocus` does nothing on Android 8 and 9.

1. Save and reopen: with "Guardar historial" on, ask in Charlar, open the drawer (menu button "Abrir chats guardados"), open the chat from the list, and continue it. The chat is the same after closing and reopening the app.
2. The switch: turn it off in the drawer and in Ajustes > Privacidad; both show the same value and the drawer says new chats will not be saved. A chat already saved stays in the list.
3. Rename: Cambiar nombre opens the field at once with the keyboard and the cursor at the end; the keyboard Listo key saves; an empty name keeps the check off; Atrás leaves the field first and a second Atrás closes the drawer; after saving, the focus is on the button that reads "Opciones de <new name>". Check that the keyboard never hides the field of the last chat (`imePadding`; its emulator test does not prove it).
4. Delete one chat: the dialog shows the name (cut at about 80 characters), Cancelar has the focus, the buttons go off while it runs, the list keeps the other chats, and the drawer stays open. Delete the open chat: Charlar shows a new empty chat.
5. Borrar todo in the drawer and in Ajustes > Privacidad: the count is right for one and for several chats, the result is "Se borraron todos los chats", and the open saved chat becomes a new empty chat.
6. Deletion time on the reference phone: install the test APK with `./gradlew :app:installDebug :app:installDebugAndroidTest` and run `adb shell am instrument -w -e class io.github.gamug.evangeliza.data.chats.ChatDeletionTimingTest io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner`. It uses its own database file with 300 chats of 10 exchanges. Deleting one chat and all chats must each take less than 1 second; note both times from the `ChatDeletionTiming` log (the emulator gave 1.73 ms and 13.98 ms).
7. Failures: with no space left or a full disk it is hard to force one, so note only whether "No se pudo guardar" and "No se pudo borrar" appear with Reintentar if you meet them.
8. Light, sepia and dark themes: the drawer, the options menu, both dialogs, the rename field, the notices and Ajustes > Privacidad (the contrast of Borrar todo and of the disabled row at 45 %).
9. 200 % text and landscape: the notice stays in view between the list and the footer; the footer scrolls; nothing is cut off.
10. TalkBack: "Chat borrado" and "Se borraron todos los chats" are read once; the field reads its label and the current name (its `contentDescription` may hide the text); after a delete the focus is on the title "Chats guardados", after Cancelar on the button that opened the dialog, and after a rename on the button of that chat.
11. Real rotation: with the delete dialog open, with the rename field open (the typed text stays), and with the drawer open; Cancelar after the rotation returns the focus to the right button.
12. The date format in the list ("12 dic.") and the order of the day sections (row 64), with the phone language set to Spanish.
13. Ajustes > Privacidad has no sentence about prédicas, and neither has Ajustes > IA.
14. Back on a reopened settings page (WI-051, not reproduced on the emulator): open Ajustes > IA, tap "Volver a Ajustes", open IA again and press system Back; the Ajustes list must show, not Leer. Repeat with Privacidad. From the list, system Back goes to Leer. Then from Charlar: save a wrong key in Ajustes > IA, send a message in Charlar, tap the button "Abrir ajustes de IA", tap "Volver a Charlar", open IA again and press system Back; the chat must show. If any step fails, note which tab you used before and whether you came from Charlar.

## Play internal testing (manual upload)

Development builds reach the reference phone through Google Play internal testing (TASK-119). The upload key stays outside the repository and the build reads it from the environment. No password is ever typed into a file, a command that is kept in history, or a chat.

### One-time setup

1. Create the upload keystore in a folder outside the repository, and back it up outside this machine too. The tool asks for the passwords; choose them yourself and keep them in a password manager. Losing the upload key is recoverable through Play support, but it takes days.

```powershell
New-Item -ItemType Directory -Force C:\Users\User\keys
keytool -genkeypair -v -keystore C:\Users\User\keys\evangeliza-upload.jks -alias evangeliza-upload -keyalg RSA -keysize 2048 -validity 10000
```

2. Set four user-level environment variables, by Windows Settings (Environment Variables) or by PowerShell with a prompt so the password never enters the command line. Restart every terminal and Claude Code session afterwards.

| Variable | Value |
| :--- | :--- |
| `EVANGELIZA_UPLOAD_STORE_FILE` | `C:\Users\User\keys\evangeliza-upload.jks` |
| `EVANGELIZA_UPLOAD_STORE_PASSWORD` | the keystore password |
| `EVANGELIZA_UPLOAD_KEY_ALIAS` | `evangeliza-upload` |
| `EVANGELIZA_UPLOAD_KEY_PASSWORD` | the same password as the keystore (a PKCS12 keystore, the `keytool` default, has one password) |

3. In the Play Console, create the app with the application ID `io.github.gamug.evangeliza`. The ID cannot change after the first upload. Keep Play App Signing on, which is the default for new apps: Google keeps the app signing key and the keystore above is only the upload key.
4. In the Play Console, open Testing, then Internal testing, create the testers list, and add the Google account used on the phone.

### Each upload

1. Raise `versionCode` in `app/build.gradle.kts` by one. Play rejects a repeated version code. `versionName` stays `0.1.0` until a release. Commit the change with the task that needs the build.
2. Build the signed bundle: `./gradlew :app:bundleRelease`. The release build also needs the Bible files in `bible/`, the model files and the index (see "Bible text in the build" and "Search model and index in the build"); it fails when one is missing. Without the four variables the task stops with "Keystore file not set", so an unsigned bundle cannot be produced by mistake. The output is `app/build/outputs/bundle/release/app-release.aab`. It is never committed. The release bundle also needs `LLM_API_KEY` set in the same terminal session (PowerShell: `$env:LLM_API_KEY = '<the included key>'`; Bash: `export LLM_API_KEY=...`; it lasts for that session only, and the build does not read `.env`). A missing, blank or malformed value (a character that is not printable ASCII, a double quote or a backslash) stops `:app:generateReleaseBuildConfig` with a message that names the variable and the reason, and never prints the value. Cap the included key at the provider before any upload (RSK-009), and never print or commit its value.
3. Check the download size before the upload. The bundle now holds the Bible text, the embedding model and the index, and Play limits the size of the base module. If Play rejects it, moving files to an install-time asset pack is an architecture change that needs an ADR (see adr-020, "Mitigation").
4. In the Play Console, open Internal testing, create a release, upload the bundle, and roll it out to the testers. The first install uses the opt-in link of the internal testing page; later builds update through the Play Store.
5. Before uploading a bundle that contains licensed Bible text (from WI-015), the user confirms that the license allows the testers' copies.

### The included key and the other Gradle tasks

`./gradlew test`, `check`, `build` and `assemble` plan the release tasks too, so they fail without `LLM_API_KEY`. Run the debug tasks instead, as the pre-commit gate does. No workflow or hook runs those four tasks, and neither the pre-commit gate nor CI needs the variable.

An unpublished measurement build (see `Play size measurement (bundletool)`) may use a dummy value (PowerShell: `$env:LLM_API_KEY = 'dummy-not-a-key'`; Bash: `export LLM_API_KEY=dummy-not-a-key`). The build accepts it, because it cannot tell a dummy from a real key, so never upload a bundle built with it. Keep the dummy under 16 characters or the gitleaks rule `evangeliza-env-secret` flags it in a commit. The generated release `BuildConfig` with the key stays under `app/build/`, which Git ignores, and Gradle may keep a copy in its local build cache (RSK-009).

### Device checklist

Each UI pull request lists what to check on the phone, for example each theme at the smallest and largest font step. The user installs the build, ticks the list, and the CHANGELOG entry records the device and the version code. Until the first internal testing build exists, install the debug APK with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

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
- The lockfile check: `./gradlew dependencies :app:dependencies :core:dependencies :index-builder:dependencies --write-locks` must leave the five `*.lockfile` files unchanged. The `:app`, `:core` and `:index-builder` tasks are needed because the root task does not resolve the module projects.
- The hook and secret-rule self-test: `sh scripts/test-hooks.sh`.

The `test` job stays from the SDD template, on Python 3.10 and 3.x. It validates the discovery sample, runs the regression tests (including the one-paragraph-per-line Markdown check), and then runs `python scripts/validate_sdd.py tracking` and `python scripts/validate_sdd.py design` as gates 7 and 8 of the constitution. `docs/PRODUCT.md` section 8 keeps these checks; they are not app quality gates and never run in the hooks.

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
- **FAILED: dependency resolution failed**: usually a lockfile mismatch. Lockfiles change only with an approved dependency change: run `./gradlew dependencies :app:dependencies :core:dependencies :index-builder:dependencies --write-locks`, then commit all five `*.lockfile` files.
- **Daemon JDK provisioning failed offline**: install Eclipse Temurin 17 locally so Gradle finds it without the foojay download.
- **commit-msg rejection**: fix the message, or use `git commit --amend` before pushing. The message is saved; reuse it with `git commit -e -F <file>` as the hook prints.
- **pre-commit or pre-push gate failure**: fix the code the gate reports. Never suppress a rule, add a baseline or weaken a check.
- **gitleaks finding in the staged changes**: run `git restore --staged <file>` and remove the value. If the value was ever pushed, rotate the key at the provider. History is never rewritten or force-pushed without the owner's approval.
- **CI-only failure**: run `sh scripts/init.sh --verify` locally, which runs the same gates in the same order.
- **sha256sum FAILED or curl error 22 on a model file**: delete the file and download it again with the block above. A 404 means the URL does not match the pinned revision: report it, and do not switch revision without an approved ADR.
- **Model not found or not readable at /data/local/tmp/...**: the instrumented test could not open the model. Push the file and set the permissions again with the commands in the section Instrumented tests and the 16 KB check, and confirm the `sha256sum` matches adr-020.
- **MISSING zipalign**: install build-tools 36.0.0 (`sdkmanager "build-tools;36.0.0"`), or pass `--build-tools VERSION` for an installed version.
- **MISSING: the Python package tokenizers**: run `python -m pip install tokenizers==0.23.3`. The package is for the developer machine only; do not add it to CI or the hooks.
- **FAILED: tokenizers X is installed; the oracle is pinned to 0.23.3**: run `python -m pip install tokenizers==0.23.3`. Do not change the pin without an approved ADR.
- **FAILED: the tokenizer files do not match adr-020**: delete the named files in `models/multilingual-e5-base/` and download them again with the block in the Tokenizer oracle section.
- **sha256sum FAILED or curl error 22 on the bundletool jar**: delete `tools/bundletool/bundletool-all-1.18.3.jar` and download it again with the block in the section `Play size measurement (bundletool)`. A 404 means the URL does not match the pinned release. Do not change the pin without an approved change.
- **`bundleRelease` fails in the measurement worktree**: check that `local.properties` or `ANDROID_HOME` is set in the worktree and that the assets are in `app/src/main/assets/`. If `lintVitalRelease` or the signing step fails for another reason, stop and report it; do not skip the task with `-x` and do not change the build files in `master`.
