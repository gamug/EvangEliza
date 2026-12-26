# RSK-018 spike: Google Play install size

FR-013, WI-011, TASK-029 and TASK-030, AC-FR013-06. Run on 2026-12-15.

Verdict: PASS

## Criteria

| Criterion | Evidence | Result |
| --- | --- | --- |
| The release bundle with the model, the Reina Valera Gómez 2004 text and the vectors is measured with bundletool | `get-size total` over the `.apks` built from the release bundle, variants A and B, tables below | PASS |
| The compressed download fits the documented Google Play limit for the base module (500MB) | At most 120718544 bytes, about 24% of the limit, in the worst device configuration | PASS |
| The install total fits the documented limit for all modules and install-time asset packs (4GB) | The same figure, because everything is in the base module | PASS |
| No delivery change is needed to meet the documented limits | No asset pack is prototyped, because the base module is far below its limit | PASS |
| The quality gate passes | `ktlintCheck detekt lint testDebugUnitTest assembleDebug` and `gitleaks detect` passed on the commit hooks | PASS |

The pass rule is the one the user approved (Q5): the documented hard limits of Google Play and no extra target.

## Google Play limits

Read from the official pages on 2026-12-15. The pages do not disagree. The quoted wording and the page dates are in `.sdd/CHANGELOG.md` (WI-011, from TASK-029).

| Limit | Value | Source |
| --- | --- | --- |
| Base module | 500MB | Play Console Help, "Optimize your app's size and stay within Google Play app size limits" |
| Individual feature modules | 500MB | The same page |
| Individual asset packs | 1.5GB | The same page |
| All modules and install-time asset packs, cumulative | 4GB | The same page |
| On-demand and fast-follow asset packs, cumulative | 30GB | The same page |
| Total maximum compressed download size | 34 GB | The same page |
| Asset packs per app bundle | 100 | The same page |

- Sources: https://support.google.com/googleplay/android-developer/answer/9859372 (no last-updated date in the static text), https://developer.android.com/guide/playcore/asset-delivery (last updated 2026-10-06 UTC), https://developer.android.com/guide/app-bundle (last updated 2026-11-16 UTC) and https://developer.android.com/tools/bundletool (last updated 2026-08-28 UTC).
- What is measured: "All Google Play size limits are based on the compressed download size, as calculated by Play Console upon uploading your app bundle". bundletool "uses a similar (but not identical) calculation", so the measured figure is an estimate.
- Other notes from the pages: apps larger than 1GB must target minimum SDK 21 or higher, and above 200MB users on a mobile data connection see a non-blocking dialog. Install-time asset packs count in the size shown on Google Play, while fast-follow and on-demand packs do not.

## Environment

- Windows 11 Pro 10.0.26300, developer machine, Gradle 9.9.4, JDK 17 (Temurin) for the Gradle daemon.
- bundletool 1.18.3 (`bundletool-all-1.18.3.jar`, 32520401 bytes), approved by the user on 2026-12-15 and used on the developer machine only.
- The experiment ran in a detached git worktree of `master` outside the repository, which was removed afterwards. No build file in `master` changed.

## Hashes

```
a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29  bundletool-all-1.18.3.jar
4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38  intfloat-multilingual-e5-small_quantized.onnx
2b4c2733711d0ffa519ce259a6b5df11905adb0b108cdbb442cae44d419c6235  rvg_2004.vec (synthetic stand-in, seed 20261215)
```

The jar hash equals the digest that GitHub publishes for the release asset. No hash of the licensed texts is recorded.

## Inputs

The release bundle held these files in `app/src/main/assets/`. They were never committed or uploaded.

| File | Bytes |
| --- | --- |
| `intfloat-multilingual-e5-small_quantized.onnx` | 118322512 |
| `tokenizer.json` | 17082821 |
| `special_tokens_map.json` | 280 |
| `tokenizer_config.json` | 1172 |
| `config.json` | 681 |
| `rvg_2004.csv` (31102 verse rows) | 4710840 |
| `rv_1909.csv` | 4688310 |
| `rv_1858.csv` | 1115562 |
| `rvg_2004.vec` (stand-in for the vectors) | 12196080 |

- Total of the assets: 152314386 bytes with the RVG 2004 text only, and 158118258 bytes with all three texts.
- The vectors file is an upper bound for a possible index layout, because the index format is decided in WI-021: 31102 verses x 384 dimensions x 1 byte (int8) is 11943168, plus one float32 scale per vector (124408), plus a verse-id table of int32 (124408), plus 4096 bytes of header reserve, which gives 12196080 bytes. It holds pseudo-random bytes, so it does not compress and the measurement is not understated.

## Measured sizes

Both variants were built with `./gradlew bundleRelease` on the release build type of `master`: no R8, no resource shrinking and no signing configuration. The build succeeded and `lintVitalRelease` passed. Sizes are compressed bytes from `get-size total`.

| Measure | Variant A (`master` unchanged) | Variant B (A plus `noCompress` for onnx and vec) |
| --- | --- | --- |
| `.aab` file | 163239086 | 163239099 |
| `get-size total`, minimum over all configurations | 116644771 | 116625506 |
| `get-size total`, maximum over all configurations | 120718544 | 120700681 |
| arm64-v8a, es-ES, 420 dpi, SDK 34 (hand-written device spec) | 117964781 | 117946918 |
| Universal APK, uncompressed file size, for information | 255306710 | 295627734 |

- The per-dimension run (`--dimensions=ABI,SCREEN_DENSITY,LANGUAGE,SDK`) gave 6216 rows with the same minimum and maximum. The smallest configuration is armeabi-v7a and the largest is x86_64.
- RAM is not a field of a device spec, so "4 GB" does not change which splits are selected.
- Variant C (R8 and resource shrinking) was not run. The largest base size, 120718544 bytes, is about 24% of the 500MB limit, which is not within 10% of it.
- Storing the model and vectors uncompressed (variant B) leaves the download size essentially unchanged, because bundletool measures the compressed download.

## Commands

```
BT="java -jar tools/bundletool/bundletool-all-1.18.3.jar"
./gradlew bundleRelease
$BT build-apks --bundle=$AAB --output=app.apks --overwrite
$BT get-size total --apks=app.apks
$BT get-size total --apks=app.apks --dimensions=ABI,SCREEN_DENSITY,LANGUAGE,SDK
$BT get-size total --apks=app.apks --device-spec=arm64-4gb.json
$BT build-apks --bundle=$AAB --output=universal.apks --mode=universal --overwrite
```

`get-size total` takes `--apks` and not `--bundle`, so TASK-029 gained the `build-apks` step.

## Re-measurement with the base model (TASK-146, 2026-12-26)

adr-020 replaced the small model with `multilingual-e5-base`, so the bundle was measured again. This time it holds the real files, not a stand-in: the base model, the real `rvg_2004.vec` and the three Bible texts, built with `./gradlew bundleRelease` in a detached worktree of `master` (after PR #119), with the release signing variables of the machine; the `.aab` and the worktree were deleted afterwards. bundletool 1.18.3, the same commands as above.

| Asset in the bundle | Bytes |
| --- | --- |
| `search/model/model_quantized.onnx` | 278647662 |
| `search/model/tokenizer.json` | 17082660 |
| `search/model/tokenizer_config.json` | 418 |
| `search/model/config.json` | 686 |
| `search/index/rvg_2004.vec` | 24148480 |
| `bible/rvg_2004.csv`, `rv_1909.csv`, `rv_1858.csv` | 4710840, 4688310, 1115562 |

| Measure | Small model (2026-12-15, stand-in vectors) | Base model (real files) |
| --- | --- | --- |
| `.aab` file | 163239086 | 313053411 |
| `get-size total`, minimum over all configurations | 116644771 | 266319192 |
| `get-size total`, maximum over all configurations | 120718544 | 270417804 |
| arm64-v8a, es-ES, 420 dpi, SDK 34 (hand-written device spec) | 117964781 | 267662008 |
| Share of the 500MB base-module limit (maximum) | about 24% | about 54% |

- Per ABI, the maximum is 266378931 (armeabi-v7a), 267665384 (arm64-v8a), 270051918 (x86) and 270417804 (x86_64) bytes.
- The base module still fits the documented limits (500MB for the base module, 4GB for all modules), about 230 MB below the first. The Play Console figure is known only after an upload (WI-034), because bundletool is an estimate.
- The model is int8 and does not compress, so the download grows by about 150 MB (the larger model and the larger index). Above 200MB, users on a mobile data connection see a non-blocking dialog (Play page, quoted above). No asset pack is needed yet. If the base module grows past the limit, the new delivery needs a new ADR.
- R8 and resource shrinking were not run. They only shrink code, so they can only lower the figure.
- The 4 GB device latency and memory checks are on the phone and are not part of this section; see "Phone checklist for WI-041" in `docs/ENVIRONMENT.md`.

## Delivery chosen

- The model, the tokenizer files, the RVG 2004 text and its vectors go in the base module of the install, which is the delivery of adr-006. No asset pack is needed to meet the documented limits, so none is prototyped, and the rest of TASK-030 (the asset-pack prototype) is not applicable.
- The other versions (RV 1909 and RV 1858) and their vectors follow adr-006. Their texts fit in the install too (about 5.8 MB), and their vectors are fetched on demand.
- If a later Work Item grows the base module, an install-time asset pack stays available: the limit for one pack is 1.5GB and for all install-time packs 4GB. Any such change is a build configuration change that needs the user's approval.

## Limits of this spike

- The figure is an estimate. bundletool's calculation is "similar (but not identical)" to Play Console, so the final size is known only after an upload, which is WI-034.
- The vectors file is a synthetic upper bound until the index format of WI-021 exists. Its size is about 12 MB, so a different layout cannot change the verdict.
- The measurement used no R8 and no signing configuration. R8 only shrinks code, which is small next to the assets, so release minification can only lower the figure.
- The device spec was hand-written and not read from a device.
- Nothing licensed left the machine: the bundle and its assets were deleted with the worktree.

## Sources

- https://support.google.com/googleplay/android-developer/answer/9859372
- https://developer.android.com/guide/playcore/asset-delivery
- https://developer.android.com/guide/app-bundle
- https://developer.android.com/tools/bundletool
- https://github.com/google/bundletool/releases/tag/1.18.3
- adr-006 and adr-012 in `adr.md`, and the CHANGELOG entry of WI-011 for the quoted wording of the limits.
