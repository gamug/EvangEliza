# Search quality evaluation (WI-026)

Status: **measurement in progress. The tables up to "Candidate recall and cross-encoder rerank" use the first query set, with one expected verse per query; the section "Broadened expected passages" has the final numbers. The AC-FR013-02 threshold is not met.** This report holds counts, verse IDs and the approved query strings only, never Bible text. It is the base of the TASK-091 report; the verdict and the calibration of the relevance indicator wait for the decision at the end.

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

A throwaway Python script (outside the repo) reused the cached `raw` float embeddings of `rv_1858` and `rv_1909` and the same 40-query set. Its recall at 5 equals the harness exactly (53.1% and 47.5%), which confirms the script. A larger embedding model was deliberately not tried, to keep the app light.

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

## Not measured yet

- `rvg_2004` for the variants and the rerank (only the baseline was run).
- `reference` and `context-2` variants (not run: `context-1` lost, and no approved query uses a reference).
- The relevance indicator calibration (AC-FR015-01, DESIGN W-7) and a final verdict: they depend on the decision below.

## Decision needed (user)

The 100% threshold (Q19, decided on 2026-12-15) is not reachable with `multilingual-e5-small` and verse-level vectors. Options: keep the threshold and change the model or the retrieval design (ADR, dependency, larger files), or revise the threshold and the set with a documented verdict. TASK-091 stays open until this is decided.
