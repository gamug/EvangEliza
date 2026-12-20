# Search quality evaluation (WI-026)

Status: **measurement in progress. The AC-FR013-02 threshold is not met.** This report holds counts, verse
IDs and the approved query strings only, never Bible text. It is the base of the TASK-091 report; the
verdict and the calibration of the relevance indicator wait for the decision at the end.

## Method

- Query set: 40 Spanish queries approved on 2026-12-19 (TASK-089), file
  `index-builder/src/test/resources/eval/search-queries-es.tsv`. A query is a hit when any expected verse
  that the version contains is in the top 5. `rv_1858` has the New Testament only, so 32 queries are scored
  there.
- Harness: `./gradlew :index-builder:evaluateSearch` (TASK-090), local only, over the real indexes, model and
  Bible files. Three modes: semantic (int8 cosine scan, as the app), exact (whole words, Bible order, as the
  app) and hybrid (core `ReciprocalRankFusion` over semantic top 15 and exact 15). Hybrid is the headline
  mode for AC-FR013-02.
- Pass threshold (Q19): 100% of the set in the top 5.

## Baseline (preprocessing version 1, adr-019, k = 60)

| Version | Scored | Hybrid | Semantic | Exact |
| --- | --- | --- | --- | --- |
| rvg_2004 | 40 | 45.0% | 42.5% | 17.5% |
| rv_1909 | 40 | 45.0% | 47.5% | 15.0% |
| rv_1858 | 32 | 53.1% | 53.1% | 18.8% |

## Fusion constant (TASK-091)

`rrfK` 1, 10, 30, 60 and 100, `exactRanks` TIED and IN_ORDER, and candidate pools of 15 and 50 give the same
hybrid result (45.0%, 45.0%, 53.1%; with IN_ORDER rv_1909 gets 47.5%). The constant does not limit the
quality. It stays at the default 60 with TIED.

## Preprocessing experiments (local only, nothing shipped)

Command: `./gradlew :index-builder:evaluatePreprocessing` (docs/ENVIRONMENT.md, "Preprocessing experiments").
The variants change only how the text is prepared before the E5 tokenizer, or how the vectors are scored.
`v1` is the control and reproduces the baseline exactly. Only `rv_1858` and `rv_1909` were run.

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
- **The query and passage prefixes of v1 are the right ones.** Both swaps lose 7 to 12 points of semantic
  hit rate.
- **Verse windows hurt a lot** (-20 points semantic): the neighbours blur the vectors.
- **Normalizing the text** leaves the semantic rate unchanged and adds 3 to 5 points to the hybrid rate,
  which is still about 50%.
- **The misses are real misses, not near misses.** For `rv_1909` hybrid, 22 of 40 queries miss, and in only
  1 of them does the top 5 hold a verse within 3 verses of an expected one.
- No variant comes close to 100%. Preprocessing alone cannot meet the threshold with this model.

## Not measured yet

- `rvg_2004` for the variants (only the baseline was run).
- `reference` and `context-2` variants (not run: `context-1` lost, and no approved query uses a reference).
- The relevance indicator calibration (AC-FR015-01, DESIGN W-7) and a final verdict: they depend on the
  decision below.

## Decision needed (user)

The 100% threshold (Q19, decided on 2026-12-15) is not reachable with `multilingual-e5-small` and verse-level
vectors. Options: keep the threshold and change the model or the retrieval design (ADR, dependency, larger
files), or revise the threshold and the set with a documented verdict. TASK-091 stays open until this is
decided.
