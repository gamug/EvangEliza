# Search quality evaluation (WI-026)

Status: **model decided (adr-020) and implemented in WI-041; the final numbers are in "Base model with the shipped indexes (TASK-145)". The tables up to "Candidate recall and cross-encoder rerank" use the first query set, with one expected verse per query; the section "Broadened expected passages" and the ones after it have the final numbers. The AC-FR013-02 threshold is not met.** This report holds counts, verse IDs and the approved query strings only, never Bible text. It is the TASK-091 report; the calibration of the relevance indicator is still open.

## Method

- Query set: 40 Spanish queries approved on 2026-12-19 (TASK-089), file `index-builder/src/test/resources/eval/search-queries-es.tsv`. A query is a hit when any expected verse that the version contains is in the top 5. `rv_1858` has the New Testament only, so 32 queries are scored there.
- Harness: `./gradlew :index-builder:evaluateSearch` (TASK-090), local only, over the real indexes, model and Bible files. Three modes: semantic (int8 cosine scan, as the app), exact (whole words, Bible order, as the app) and hybrid (core `ReciprocalRankFusion` over semantic top 15 and exact 15). Hybrid is the headline mode for AC-FR013-02.
- Pass threshold (Q19): 100% of the set in the top 5.

## Baseline (preprocessing version 1, adr-019, k = 60)

| Version | Scored | Hybrid | Semantic | Exact |
| --- | --- | --- | --- | --- |
| rvg_2004 | 40 | 45.0% | 42.5% | 17.5% |
| rv_1909 | 40 | 45.0% | 47.5% | 15.0% |
| rv_1858 | 32 | 53.1% | 53.1% | 18.8% |

## Fusion constant (TASK-091)

`rrfK` 1, 10, 30, 60 and 100, `exactRanks` TIED and IN_ORDER, and candidate pools of 15 and 50 give the same hybrid result (45.0%, 45.0%, 53.1%; with IN_ORDER rv_1909 gets 47.5%). The constant does not limit the quality. It stays at the default 60 with TIED.

## Preprocessing experiments (local only, nothing shipped)

Command: `./gradlew :index-builder:evaluatePreprocessing` (docs/ENVIRONMENT.md, "Preprocessing experiments"). The variants change only how the text is prepared before the E5 tokenizer, or how the vectors are scored. `v1` is the control and reproduces the baseline exactly. Only `rv_1858` and `rv_1909` were run.

| Variant | Version | Scored | Semantic top-5 | Hybrid top-5 | Semantic vs v1 | Hybrid vs v1 |
| --- | --- | --- | --- | --- | --- | --- |
| v1 | rv_1858 | 32 | 53.1% | 53.1% | 0.0 pp | 0.0 pp |
| v1 | rv_1909 | 40 | 47.5% | 45.0% | 0.0 pp | 0.0 pp |
| v1-float | rv_1858 | 32 | 53.1% | 53.1% | 0.0 pp | 0.0 pp |
| v1-float | rv_1909 | 40 | 47.5% | 45.0% | 0.0 pp | 0.0 pp |
| query-as-passage | rv_1858 | 32 | 43.8% | 40.6% | -9.4 pp | -12.5 pp |
| query-as-passage | rv_1909 | 40 | 37.5% | 35.0% | -10.0 pp | -10.0 pp |
| both-query | rv_1858 | 32 | 40.6% | 50.0% | -12.5 pp | -3.1 pp |
| both-query | rv_1909 | 40 | 40.0% | 45.0% | -7.5 pp | 0.0 pp |
| normalized | rv_1858 | 32 | 53.1% | 56.3% | 0.0 pp | +3.1 pp |
| normalized | rv_1909 | 40 | 47.5% | 50.0% | 0.0 pp | +5.0 pp |
| context-1 | rv_1858 | 32 | 31.3% | 40.6% | -21.9 pp | -12.5 pp |
| context-1 | rv_1909 | 40 | 27.5% | 35.0% | -20.0 pp | -10.0 pp |

Findings:

- **Int8 quantization costs nothing** here: `v1-float` equals `v1`.
- **The query and passage prefixes of v1 are the right ones.** Both swaps lose 7 to 12 points of semantic hit rate.
- **Verse windows hurt a lot** (-20 points semantic): the neighbours blur the vectors.
- **Normalizing the text** leaves the semantic rate unchanged and adds 3 to 5 points to the hybrid rate, which is still about 50%.
- **The misses are real misses, not near misses.** For `rv_1909` hybrid, 22 of 40 queries miss, and in only 1 of them does the top 5 hold a verse within 3 verses of an expected one.
- No variant comes close to 100%. Preprocessing alone cannot meet the threshold with this model.

## Candidate recall and cross-encoder rerank (local measurement, nothing shipped)

A throwaway Python script (outside the repo) reused the cached `raw` float embeddings of `rv_1858` and `rv_1909` and the same 40-query set. Its recall at 5 equals the harness exactly (53.1% and 47.5%), which confirms the script. A larger embedding model was not tried at this stage, to keep the app light; see "Larger model and int8 vectors".

Recall of the current model (`multilingual-e5-small`): a query counts when any expected verse is among the top K semantic results.

| Version | @5 | @10 | @20 | @50 | @100 |
| --- | --- | --- | --- | --- | --- |
| rv_1858 (32 scored) | 53.1% | 62.5% | 68.8% | 78.1% | 84.4% |
| rv_1909 (40 scored) | 47.5% | 50.0% | 60.0% | 72.5% | 75.0% |

Cross-encoder rerank: `cross-encoder/mmarco-mMiniLMv2-L12-H384-v1` (multilingual, int8 ONNX, 118 MB, files in the git-ignored `models/reranker-mmarco-mminilm-l12/`) re-orders the top N semantic candidates.

| Version | N = 10 | N = 20 | N = 50 |
| --- | --- | --- | --- |
| rv_1858 top-5 | 59.4% | 62.5% | 62.5% |
| rv_1909 top-5 | 50.0% | 57.5% | 65.0% |

Findings:

- A reranker helps (+10 to +17 points at top-5 with 50 candidates) but reaches only about 65%.
- The candidate pool is the ceiling: even the top 100 holds an expected verse for only 75% (rv_1909) to 84% (rv_1858) of the queries, so about a fifth of the queries cannot be fixed by reranking.
- Most remaining misses are story or topic titles ("El hijo pródigo", "Nacer de nuevo", "Las bienaventuranzas", "El Padre Nuestro", "Jesús calma la tormenta") with one expected verse. The verse text often does not contain the title words, and the passage has several verses that answer it equally well, so a single expected verse is a narrow target.
- A 118 MB reranker would double the model download and add a second on-device model for about +15 points.

## Broadened expected passages (final set)

Many queries are story or topic titles, so on 2026-12-19 the user asked to broaden each expected verse to the whole passage (for example Lucas 15:11-32 for the prodigal son). The query file now accepts ranges (`43-11-33..38`) and holds 506 expected verse IDs in total. The assistant chose the passages (listed in the file as IDs) and the user can review them in the pull request. `rv_1858` scores 33 of the 40 queries.

| Version | Hybrid | Semantic | Exact |
| --- | --- | --- | --- |
| rvg_2004 | 57.5% | 52.5% | 22.5% |
| rv_1909 | 55.0% | 55.0% | 20.0% |
| rv_1858 (33 scored) | 66.7% | 60.6% | 30.3% |

Candidate recall and cross-encoder rerank on the broadened set (same local script, int8 `mmarco-mMiniLMv2-L12`):

| Version | Recall @5 | @20 | @50 | @100 | Rerank top-20, top-5 | Rerank top-50, top-5 |
| --- | --- | --- | --- | --- | --- | --- |
| rv_1858 | 60.6% | 75.8% | 78.8% | 84.8% | 69.7% | 66.7% |
| rv_1909 | 55.0% | 67.5% | 82.5% | 87.5% | 65.0% | 70.0% |

Findings: broadening lifts the hybrid rate by about 10 points (to 55-67%) and a reranker by about 10 more, but no setting gets near 100%. Even 100 candidates miss 12-15% of the queries, so the embedding model does not find the passage at all for those. The remaining misses are mostly abstract topic queries ("Dar con alegría", "Ayudar a los pobres y necesitados", "Cómo ser humilde con los demás") where the vectors of a small model do not connect the wording to the verses. The 100% threshold (Q19) is not reachable without a stronger model.

## Larger model and int8 vectors (developer machine)

Semantic search only, broadened set, float32 vectors, the same local script for both models. Recall @5 is the share of queries with an expected verse in the top 5. Rerank means the cross-encoder above over the first 20 or 50 candidates.

| Setup | rv_1858 (33) | rv_1909 (40) | rvg_2004 (40) | Mean |
| --- | --- | --- | --- | --- |
| small | 60.6% | 55.0% | 55.0% | 56.9% |
| small + rerank 20 | 69.7% | 65.0% | 52.5% | 62.4% |
| small + rerank 50 | 66.7% | 70.0% | 60.0% | 65.6% |
| base | 72.7% | 65.0% | 70.0% | 69.2% |
| base + rerank 20 | 75.8% | 72.5% | 72.5% | 73.6% |
| base + rerank 50 | 75.8% | 75.0% | 72.5% | 74.4% |

The `evaluateSearch` harness, which uses int8 vectors, gives 52.5% for the small model on rvg_2004 (21 of 40, against 22 of 40 with float32). Quantizing the vectors to int8 as the app does changes the top-5 count by at most one query for either model, and the top 5 overlaps the float32 top 5 by 94% to 98%. Both ONNX models have int8 weights; a float32-weight model was not tested.

## On-phone time and memory

Device: Samsung SM-S721B (S24 FE), debug instrumented benchmarks, USB powered (docs/ENVIRONMENT.md, "Search latency benchmark"). 81 queries; 5 rounds, except the cool reranker reruns (1 round). Search time is tokenize, embed, quantize and scan. Rerank time is embed, tokenize and inference of each call plus the median scan time of the matching search run, so it is an estimate. Peak memory is the process high-water mark of the benchmark, not of the app.

| Setup | p95, 2 threads | p95, 1 thread | p95, default threads | Peak memory |
| --- | --- | --- | --- | --- |
| small | 61 ms | 47 ms | 43 ms | 377-457 MB |
| base | 70 ms | 75 ms | 68 ms | 591-697 MB |
| small + rerank 20 | 800 ms | 1213 ms | 396 ms | 292-648 MB |
| base + rerank 20 | 845 ms | 1061 ms | 425 ms | 730-826 MB |
| small + rerank 50 | 1941 ms | 2985 ms | 1296 ms | 292-648 MB |
| base + rerank 50 | 1963 ms | 2991 ms | 1309 ms | 730-826 MB |

Default-thread rerank values are the cool reruns; the first runs reached thermal status 2 or 3. Memory readings varied between runs of the same setup, so read them as ranges.

Other measurements:

- First search after a cold start: about 64 ms (small) and 103 ms (base), after a model load of 0.5 s and 0.7 s and a tokenizer load of about 1.5 s.
- Sustained run (300 searches): p95 44 ms (small), 71 ms (base) and 1.32 s (base with rerank 50).
- With free memory reduced to about 1500 MB, base search p95 rose to about 247 ms. Base with the reranker passed one such run, and in a second one Android's low-memory killer killed the app.
- The proposed limits for this comparison (approved by the user for the test design) were, at 2 threads: warm p95 up to 500 ms, first search up to 3 s, peak memory up to 800 MB above the baseline and no thermal throttling. The rerank setups miss the time limit. Product requirement AC-FR013-05 is 2000 ms.

Findings:

- **The base model alone is the best trade**: about 12 points more than small for under 10 ms more at 2 threads.
- **Reranking adds about 4 to 5 points over base** and costs 0.8 s to 2 s at 2 threads.
- **50 candidates are not worth it over 20** for base: about twice the time for under 1 point.
- **Small plus rerank loses to base alone**: slower and on average less accurate.

## Base model with the shipped indexes (TASK-145)

Measured on 2026-12-26 with `./gradlew :index-builder:evaluateSearch` (defaults: k = 60, TIED, semantic top 15, exact 15), on the final broadened set of 40 queries, with `multilingual-e5-base` (int8 weights, int8 vectors, 768 dimensions) and the three rebuilt indexes. Counts only; no verse text. The threshold and the query set are unchanged.

| Version | Scored | Hybrid, small | Hybrid, base | Semantic, base | Exact | Misses, base hybrid |
| --- | --- | --- | --- | --- | --- | --- |
| rvg_2004 | 40 | 57.5% | 72.5% (29) | 72.5% (29) | 22.5% | 11 |
| rv_1909 | 40 | 55.0% | 65.0% (26) | 65.0% (26) | 20.0% | 14 |
| rv_1858 | 33 | 66.7% | 78.8% (26) | 75.8% (25) | 30.3% | 7 |

- **Against adr-020.** The ADR quotes 65.0% to 72.7% for semantic search with float32 vectors (rvg_2004 70.0%, rv_1909 65.0%, rv_1858 72.7%). The harness with int8 vectors gives 72.5%, 65.0% and 75.8%: one query more on rvg_2004 and one more on rv_1858. That is inside the one-query change that int8 vectors cause (see the section above), so the report matches the ADR and nothing needs correcting.
- **Hybrid ranking, not measured before.** Fusing the exact-text list adds one query on rv_1858 (25 to 26, +3.0 points) and none on the two large versions: the exact list hits only 20% to 30% of these topic-style queries, so it rarely adds a new passage. Hybrid is still the headline mode and is never worse than semantic here.
- **Gain over the small model.** Hybrid goes up by 15.0, 10.0 and 12.1 points (rvg_2004, rv_1909, rv_1858), about 12 points on average, as the ADR predicted.
- **Threshold.** The 100% target of Q19 is still not met: 11, 14 and 7 queries miss in the top 5. The misses are the same kind as before (story titles such as the Ten Commandments or the prodigal son, and abstract topics such as "Dar con alegría"). The decision on the threshold stays with the user in TASK-091.
- **Not done here.** No rerank, no change to the fusion settings, no change to the expected passages (they still wait for the user review).

## Shipped app on the phone, base model (TASK-146, 2026-12-26)

Samsung SM-S721B (S24 FE, 7224 MB RAM reported, so the 4 GB case is simulated), debug build of `master` after PR #120, USB powered, battery 45%. `SearchLatencyBenchmarkTest` with `-e rounds 5 -e ballastTargetAvailMb 1500 -e ortThreads 2` (the ballast held free memory at 1496 MB, the 4 GB stand-in), 81 queries, 405 warm samples; the log and `files/bench/W41.txt` hold numbers only.

| Measure | Result | Limit |
| --- | --- | --- |
| Warm search p95, vectors on the heap | 82 ms (p50 57 ms, max 107 ms) | 2000 ms (AC-FR013-05) |
| Warm search p95, vectors memory-mapped | 85 ms (p50 59 ms, max 110 ms) | 2000 ms |
| Warm embedding p95 | 38 ms | none |
| Model load, tokenizer load | 948 ms, 1586 ms | none |
| First search after the load | 99 ms (heap), 84 ms (mapped) | 3000 ms (comparison limit) |
| Peak memory | peak RSS 1884 MB with a 1216 MB ballast, so about 670 MB for the app (native 477 MB, Java heap 95 MB, PSS 504 MB) | 800 MB above the baseline (comparison limit) |
| Low-memory kill, thermal status | none; thermal status 1 at start and at end | none |
| Embedder correctness (`OnnxEmbedderDeviceTest`) | OK; 768 values, unit norm, cosine 0.9958 with the RSK-014 reference | at least 0.99 |

- The four model files on the phone match the adr-020 hashes, the first start installed the five search files, and the user confirmed that Buscar returns verses in `rvg_2004`, `rv_1909` and `rv_1858`, including the two downloaded indexes (the hosted files replaced in TASK-144 were accepted).
- Compared with WI-026 (base, 2 threads, no ballast): p95 70 ms there, 82 ms here; with free memory near 1500 MB WI-026 saw about 247 ms and here it is 82 ms. The difference was not investigated; both are far below the 2000 ms limit.
- Verdict: the 4 GB stand-in check passes. The cosine is lower than on the emulator (0.99999999) because the phone runs other kernels; the 0.99 limit is unchanged.
- A real 4 GB phone was not available. The ballast is a stand-in for its free memory, not its CPU or memory bandwidth.

## Decision (2026-12-21)

The user approved adr-020: `multilingual-e5-base` (int8) without a rerank step. The constitution amendment (2.0.0) and WI-041 followed; the app, the tokenizer, the indexes and the hosted files now use the base model.

## Still open

- The 100% threshold (Q19, decided on 2026-12-15) is not met by any measured setup. The user has not revised it, so AC-FR013-02 stays unmet.
- The relevance indicator calibration (AC-FR015-01, DESIGN W-7).
- Measured with the base model in WI-041: hybrid ranking (TASK-145), Kotlin tokenizer parity (TASK-141), the Play download size and the 4 GB stand-in on the phone (TASK-146). A real 4 GB device has not been tested.
- The broadened expected passages still wait for the user's review, so the quality numbers can move.
