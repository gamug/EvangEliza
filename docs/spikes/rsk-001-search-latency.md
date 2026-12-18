# RSK-001 spike: search latency and memory on the reference device

FR-013, WI-010, TASK-028, AC-FR013-05. Run on 2026-12-18.

Verdict: PASS

PASS means the worst warm end-to-end p95 over the four constrained runs (B1, B2, B3, C) is at most 2000 ms for the access mode recommended for WI-021 (memory-mapped), with both modes reported, and no correctness failure (the heap and memory-mapped scans return identical hits on the cold query; the embedder matches the RSK-014 reference).

Recommendation for WI-021: **memory-mapped** vector access (the adr-004 decision text). Heap access is not needed. See "Heap vs memory-mapped".

## Criteria

| Criterion | Evidence | Result |
| --- | --- | --- |
| Warm end-to-end p95 (tokenize, embed, quantize, scan, top-k 15) is at most 2000 ms in the constrained runs, for the recommended mode | Memory-mapped worst p95 is 46.427 ms (B3); heap worst is 44.548 ms (B3). Every `am instrument` run printed `OK (1 test)` and `e2eMmapP95WithinTarget=true` | PASS |
| The embedder runs off the UI thread | The harness loads it with `loadOnnxEmbedder(modelFile, Dispatchers.Default)` and runs inside the instrumentation thread, not the main thread | PASS |
| Cold first query reported | 63.2 to 93.8 ms memory-mapped, 70.4 to 99.5 ms heap (table "Load and cold query") | PASS |
| Model load reported | Tokenizer 1486 to 1543 ms, model 429 to 573 ms | PASS |
| Peak memory reported | VmHWM 456 MB without ballast; 434 to 441 MB above the ballast with it; peak Java heap at most 70 MB | PASS |
| Heap and memory-mapped hits are identical | The test asserts equal hits on the cold first query (`Heap and memory-mapped hits differ on the cold query`); all five runs ended `OK (1 test)`. The 215 warm queries per run record `hitsEqual` but do not assert it | PASS (cold query only) |
| The embedder output is correct on the device | `OnnxEmbedderDeviceTest` on the phone: `OK (1 test)` (cosine against the RSK-014 reference, 0.9976 on the emulator run of TASK-027) | PASS |
| The quality gate passes | `./gradlew ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug`, `gitleaks detect`, and the three SDD document checks passed | PASS |

## Environment

- Device: Samsung SM-S721B (Galaxy S24 FE), Android 17 (SDK 37), One UI 9 (`ro.build.version.oneui=90000`), fingerprint `samsung/r12sxxx/r12s:17/CP2A.260605.016/S721BXXSFEZJ1:user/release-keys`.
- arm64-v8a, page size 4096, 10 CPUs, `MemTotal` 7397716 kB (7224 MB reported to the app), `dalvik.vm.heapgrowthlimit` 256m, `dalvik.vm.heapsize` 512m, `memoryClass` 256 MB, large 512 MB.
- Build: debug (`app.debuggable=true`), so ART runs the Kotlin code slower than a release build. ONNX Runtime is native and is not affected. The numbers are pessimistic.
- Battery: 97% at the start, charging by USB; `settings get global low_power` is 0 (battery saver off). Thermal status was 0 at the start and at the end of every run.
- The performance profile (requested Standard) and RAM Plus (requested off) were prepared by the user on the phone and were not read back by a script, so they are not verified here. The phone was not rebooted by this session; the user prepared it, and run B1 was not the first run after a reboot (a deviation from the design).
- Host: Windows 11 Pro 10.0.26300; adb from the Android SDK platform-tools; both a phone and an emulator were attached, so every command set `ANDROID_SERIAL=R5CY3216GCT`.

## Method for the 4 GB limit

The phone has 8 GB. The app cannot be capped to 4 GB without root, so the harness applies memory pressure from inside the test process (design of WI-010, approved 2026-12-18):

- A ballast of native memory is allocated before the measurement until `ActivityManager.MemoryInfo.availMem` falls to the target `ballastTargetAvailMb=1500` (an assumption about what a 4 GB Android phone has free; the harness stops earlier on `lowMemory`, on the cap, or on an allocation failure).
- The ballast uses `SharedMemory.create` and `mapReadWrite()` on API 27 and later, and `ByteBuffer.allocateDirect` on API 26. The first version used only direct buffers, and it stopped at 192 MB with `OutOfMemoryError` on this phone (direct buffers count against the Java heap limit here), so no pressure was applied. That run is listed below as a discarded defect and the ballast was fixed in this task (`MemoryBallast.kt`).
- The reached ballast and the availMem after it are in the tables. `availMem` after the ballast is 1448 to 1498 MB in the four constrained runs. The ballast size differs between runs (960 to 1664 MB) because the phone had a different amount of free memory at the start of each run (2390 to 3023 MB).
- The Java heap is compared with a 4 GB-class budget of 192 MB (`dalvik.vm.heapgrowthlimit` in AOSP `phone-xhdpi-4096-dalvik-heap.mk`; see Sources). The peak Java heap was at most 70 MB in every run.
- Run A has no ballast. B1, B2 and B3 are constrained runs separated by 180 s of cooling. C is constrained and uses two ONNX Runtime threads (`ortThreads=2`), as a rough stand-in for a slower CPU; it is informational but is included in the worst case of the verdict.

## Versions

- ONNX Runtime Android 1.32.0 (`gradle/libs.versions.toml`, adr-012, RSK-014).
- Model `hotchpotch/vespa-onnx-intfloat-multilingual-e5-small`, revision `fae64dd042f95db0eaafb81a7ee69b23357a9095` (adr-012), quantized file, 384 dimensions.

## Hashes

- Base commit `5edce6a` (master after PR #71) plus the change to `app/src/androidTest/kotlin/io/github/gamug/evangeliza/spike/MemoryBallast.kt` that this task commits.
- APKs installed on the phone (SHA-256, read from the phone with `sha256sum` after the runs):

```text
011cdeeaa0d6333c67bae67b35c082aafbf5fabb19ef9febe69863a537cc0e4f  io.github.gamug.evangeliza (debug app)
e13f81430ee59c59bf231e1f23dfcebc646f8b4bb36ed24065329f55a08df518  io.github.gamug.evangeliza.test (androidTest APK)
```

- Files on the phone (equal to the host hashes):

```text
4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38  intfloat-multilingual-e5-small_quantized.onnx
6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790  tokenizer.json
abb78061a3b9cc3aa7623520f08cc4c2d10942ca1531bdf8f303937b2e7a3b56  tokenizer_config.json
c1f0a8bd380f3e760f49f1a5afc96bd19e1fa33327d993e78dedfdd4d2fce291  config.json
ab6a3399700c68ec7cebe9110933b1313e69342c8abbe34622cf86ce84b5876e  parity-queries.txt
```

The model files were pushed to `/data/local/tmp/evangeliza-models` for the runs and removed afterwards. The debug app stays installed.

## Inputs

- 31102 verses (the RVG 2004 CSV in the debug APK; no verse text is logged or stored in this report), dimension 384, so 11,943,168 bytes per index (about 11.4 MiB).
- Vectors are synthetic (seed 20261218), int8, and use the benchmark's own layout. They are not the WI-021 index format.
- 43 queries (`parity-queries.txt`, the same set as `tokenizer-oracle/queries.jsonl`), 5 rounds, so 215 warm samples per mode and run; k = 15.
- The query set is provisional until TASK-089.

## Commands

```text
adb -s R5CY3216GCT shell getprop ... ; getconf PAGE_SIZE ; head -3 /proc/meminfo     (device.txt)
adb -s R5CY3216GCT push <four model files and parity-queries.txt> /data/local/tmp/evangeliza-models/
adb -s R5CY3216GCT shell sha256sum /data/local/tmp/evangeliza-models/*              (device-hashes.txt)
ANDROID_SERIAL=R5CY3216GCT ./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w -r -e class io.github.gamug.evangeliza.data.embedding.OnnxEmbedderDeviceTest io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -r -e class io.github.gamug.evangeliza.spike.SearchLatencyBenchmarkTest -e rsk001 true -e rounds 5 -e runLabel A io.github.gamug.evangeliza.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument ... -e rsk001 true -e rounds 5 -e ballastTargetAvailMb 1500 -e runLabel B1 (and B2, B3 after 180 s)
adb shell am instrument ... -e ballastTargetAvailMb 1500 -e ortThreads 2 -e runLabel C
adb logcat -d -s Rsk001Spike
./gradlew ktlintCheck detekt lint testDebugUnitTest jacocoCoverageVerification assembleDebug
gitleaks detect
python skills/sdd-init/scripts/validate_config.py check
python skills/sdd-init/scripts/validate_config.py render --verify
python -m unittest discover -s tests
```

`connectedDebugAndroidTest` was not used on the phone, because it would uninstall the debug app and delete its data. The run order was: embedder test, A, discarded B1 (first ballast), the ballast fix, B1, B2, B3, C.

## Results

All numbers are in milliseconds unless the unit is stated. Every run ended with `OK (1 test)`.

### Load and cold query

| Metric | A (no ballast) | B1 | B2 | B3 | C (2 ORT threads) |
| --- | --- | --- | --- | --- | --- |
| Ballast reached (MB) | - | 1280 | 960 | 1344 | 1664 |
| availMem after ballast (MB) | - | 1448 | 1473 | 1498 | 1450 |
| availMem at start (MB) | 2654 | 2489 | 2390 | 2442 | 3023 |
| availMem at end (MB) | 2492 | 1575 | 1400 | 1879 | 1368 |
| lowMemory at end | false | false | false | false | false |
| Thermal status start / end (0 = none) | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 |
| Tokenizer load (ms) | 1486.399 | 1515.225 | 1508.735 | 1502.285 | 1542.777 |
| Model load (ms) | 428.570 | 523.873 | 536.098 | 572.190 | 573.317 |
| Vectors load, heap (ms) | 22.203 | 25.188 | 23.127 | 21.246 | 23.049 |
| Vectors load, mmap (ms) | 14.109 | 16.059 | 12.880 | 15.563 | 17.617 |
| Cold first query, end to end, heap (ms) | 78.579 | 87.619 | 92.248 | 99.521 | 70.404 |
| Cold first query, end to end, mmap (ms) | 75.842 | 79.969 | 89.932 | 93.777 | 63.210 |
| Cold first query, embed (ms) | 33.060 | 36.763 | 46.494 | 48.482 | 17.352 |
| Cold first query, scan heap (ms) | 28.340 | 31.761 | 28.503 | 31.810 | 33.870 |
| Cold first query, scan mmap (ms) | 26.122 | 26.557 | 26.784 | 28.692 | 29.029 |

### Warm queries (215 samples per mode and run)

| Metric | A (no ballast) | B1 | B2 | B3 | C (2 ORT threads) |
| --- | --- | --- | --- | --- | --- |
| Tokenize p95 (ms) | 0.739 | 0.720 | 0.720 | 0.727 | 0.749 |
| Embed p50 (ms) | 18.382 | 11.037 | 12.502 | 11.954 | 11.591 |
| Embed p95 (ms) | 23.810 | 18.420 | 19.163 | 25.066 | 23.500 |
| Scan heap p95 (ms) | 17.607 | 17.708 | 17.688 | 19.282 | 19.410 |
| Scan mmap p95 (ms) | 20.171 | 20.121 | 19.425 | 22.003 | 21.426 |
| End to end heap p50 (ms) | 36.407 | 28.971 | 30.516 | 30.181 | 30.496 |
| End to end heap p95 (ms) | 42.108 | 37.164 | 37.657 | 44.548 | 44.102 |
| End to end heap max (ms) | 46.481 | 47.539 | 41.988 | 72.084 | 47.447 |
| End to end mmap p50 (ms) | 38.432 | 31.042 | 32.583 | 32.307 | 32.487 |
| End to end mmap p95 (ms) | 44.646 | 38.872 | 39.771 | 46.427 | 46.072 |
| End to end mmap max (ms) | 50.168 | 49.617 | 43.539 | 77.071 | 50.629 |

### Memory

| Metric | A (no ballast) | B1 | B2 | B3 | C (2 ORT threads) |
| --- | --- | --- | --- | --- | --- |
| VmHWM (MB) | 456 | 1714 | 1401 | 1785 | 2098 |
| Peak RSS (MB) | 424 | 1700 | 1375 | 1747 | 2076 |
| PSS at end (MB) | 324 | 1369 | 1278 | 982 | 1988 |
| VmSwap (MB) | 20 | 33 | 20 | 90 | 20 |
| Peak Java heap (MB) | 65 | 70 | 56 | 70 | 67 |
| Peak native heap (MB) | 230 | 230 | 230 | 230 | 230 |
| VmHWM minus ballast (MB) | 456 | 434 | 441 | 441 | 434 |

The process memory without the ballast is about 435 to 456 MB (VmHWM minus ballast). It is dominated by the ONNX model and its runtime (native heap 230 MB), not by the vectors. PSS of the ballast depends on how the kernel accounts shared memory, so PSS is not used for any conclusion.

### Discarded run: first ballast (defective)

The first ballast version reached only `ballastMb=192` and stopped with `outOfMemory: OutOfMemoryError`, so no memory pressure was applied. Its numbers (warm end-to-end p95 44.412 ms heap and 46.881 ms memory-mapped; scan p95 20.889 ms heap and 23.245 ms memory-mapped; VmHWM 645 MB) are kept only as evidence of the defect. The log is `app/build/rsk001/B1-unfixed-ballast.*` on the test machine and is not part of the verdict.

## Heap vs memory-mapped

Rule (approved with the design): recommend memory-mapped unless its constrained warm scan p95 is more than max(10%, 5 ms) above the heap p95, or its cold scan exceeds 100 ms. Otherwise recommend heap, which costs about 11.9 MB of Java heap per loaded version.

| Run | Heap scan p95 | Mmap scan p95 | Difference | Allowed (max of 10% and 5 ms) | Mmap cold scan | Memory-mapped passes |
| --- | --- | --- | --- | --- | --- | --- |
| A | 17.607 | 20.171 | 2.564 | 5.000 | 26.122 | yes |
| B1 | 17.708 | 20.121 | 2.413 | 5.000 | 26.557 | yes |
| B2 | 17.688 | 19.425 | 1.737 | 5.000 | 26.784 | yes |
| B3 | 19.282 | 22.003 | 2.721 | 5.000 | 28.692 | yes |
| C | 19.410 | 21.426 | 2.016 | 5.000 | 29.029 | yes |

Memory-mapped is 1.7 to 2.7 ms slower on the scan, which is about 0.1% of the 2000 ms budget and does not change the end-to-end result in any run. It passes the rule in all five runs, so the recommendation for WI-021 is **memory-mapped**. It keeps the Java heap free (the peak Java heap is already 56 to 70 MB of the 192 MB budget) and the load takes 13 to 18 ms. The scan reads all 11.4 MiB per query, so on a phone with a slow flash the first query after a cold file cache can be slower than measured here; the file cache was warm in every run (see Limits).

## Raw numbers

The per-query timings (microseconds, no text, only query indices) of all five runs are in `docs/spikes/rsk-001-raw-numbers.csv`: 1075 rows (5 runs of 5 rounds of 43 queries), with the columns `label,round,query,tokens,tokenizeUs,embedUs,quantizeUs,heapScanUs,heapTopKUs,mmapScanUs,mmapTopKUs`. They come from the `raw,...` lines of `adb logcat -s Rsk001Spike`.

## Limits

- The CPU is not simulated. The S24 FE is much faster than a 2021 4 GB phone, so the absolute times are optimistic; the debug build and the ballast work against that. Run C (two ORT threads) is only a rough probe: the embed p95 was not slower than B3 in a way that changes the verdict (23.5 ms against 25.1 ms). A phone about 10 times slower would still be under 2000 ms in the warm case (worst p95 46.4 ms), but this is arithmetic, not a measurement.
- The vectors are synthetic and use the benchmark's layout, not the WI-021 index format; the scan cost depends only on the count, the dimension and the access mode, but the real file layout is decided in WI-021 (TASK-072).
- The ballast runs in the same process. A 4 GB phone also runs other apps and the system, which are not present here.
- The file cache was warm: the vectors file is created and read by the test in the same process, so a cold flash read of a memory-mapped file is not measured. WI-021 should measure the first query after the app starts on a real index.
- Hit equality is asserted only on the cold first query; the warm queries are not compared, so heap and memory-mapped agreement over all 43 queries is not shown. The scan code is the same for both modes (the access mode only changes the `Int8Vectors` source), and TASK-026 unit tests compare the two sources.
- The query set is provisional until TASK-089; with 43 queries and 5 rounds the p95 rests on 215 samples per mode.
- Performance profile and RAM Plus were set by the user and not verified by a script; the phone was not rebooted by this session.
- The ballast targets a value of free memory (1500 MB) that is an assumption about a 4 GB phone, not a measured figure.

## Sources

- AOSP `platform/frameworks/native`, `build/phone-xhdpi-4096-dalvik-heap.mk`: `dalvik.vm.heapsize?=512m`, `dalvik.vm.heapgrowthlimit?=192m`, `dalvik.vm.heapstartsize?=8m`. URL: https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/build/phone-xhdpi-4096-dalvik-heap.mk. Accessed 2026-12-18 (the file content was decoded by hand from the base64 text response and was not checked a second time).
- `docs/spikes/rsk-014-onnx-16kb.md`, `docs/spikes/rsk-006-tokenizer-parity.md`, adr-004, adr-012.
