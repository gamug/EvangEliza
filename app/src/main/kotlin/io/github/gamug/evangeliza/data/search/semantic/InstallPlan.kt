package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import java.io.File

internal const val MODEL_ASSETS = "search/model"
internal const val INDEX_ASSETS = "search/index"
internal const val MODEL_FILE = "intfloat-multilingual-e5-small_quantized.onnx"

private val TOKENIZER_FILES = listOf("tokenizer.json", "tokenizer_config.json", "config.json")
private val INDEX_FILES = listOf("rvg_2004.vec")

/** Data layer: one bundled file, where it goes, and what a wrong copy of it means. */
internal class PlannedFile(
    val assetPath: String,
    val target: File,
    val entry: AssetEntry,
    val onMismatch: LoadOutcome.Failed
)

/** Data layer: every file to install. [indexFailure] is set when no index is bundled; the model still installs. */
internal class InstallPlan(
    val stamp: String,
    val files: List<PlannedFile>,
    val indexFailure: LoadOutcome.Failed?
) {
    companion object {
        private val BAD_INDEX = LoadOutcome.Failed(
            UnavailableReason.INDEX_REJECTED,
            IndexRejection.PAYLOAD_HASH_MISMATCH
        )

        /** Plans the installation under [searchDir], or fails when the model is missing or is not the pinned one. */
        fun build(
            model: AssetManifest?,
            index: AssetManifest?,
            searchDir: File,
            modelSha256: String
        ): LoadOutcome<InstallPlan> {
            val modelEntry = model?.entry(MODEL_FILE)
            val tokenizerEntries = TOKENIZER_FILES.map { name -> model?.entry(name) }
            return when {
                model == null || modelEntry == null || tokenizerEntries.any { it == null } ->
                    LoadOutcome.Failed(UnavailableReason.MODEL_MISSING)

                modelEntry.sha256 != modelSha256 -> LoadOutcome.Failed(
                    UnavailableReason.MODEL_DAMAGED
                )

                else -> LoadOutcome.Loaded(plan(model, index, searchDir, modelEntry))
            }
        }

        private fun plan(
            model: AssetManifest,
            index: AssetManifest?,
            searchDir: File,
            modelEntry: AssetEntry
        ): InstallPlan {
            val modelDir = File(searchDir, "model")
            val damagedModel = LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED)
            val damagedTokenizer = LoadOutcome.Failed(UnavailableReason.TOKENIZER_DAMAGED)
            val files =
                mutableListOf(planned(MODEL_ASSETS, modelDir, MODEL_FILE, modelEntry, damagedModel))
            TOKENIZER_FILES.forEach { name ->
                model.entry(name)?.let {
                    files.add(planned(MODEL_ASSETS, modelDir, name, it, damagedTokenizer))
                }
            }
            val indexFiles = INDEX_FILES.mapNotNull { name ->
                index?.entry(name)?.let {
                    planned(INDEX_ASSETS, File(searchDir, "index"), name, it, BAD_INDEX)
                }
            }
            val missing = LoadOutcome.Failed(UnavailableReason.INDEX_MISSING)
            return InstallPlan(
                stamp = model.text + index?.text.orEmpty(),
                files = files + indexFiles,
                indexFailure = if (indexFiles.isEmpty()) missing else null
            )
        }

        private fun planned(
            assetDirectory: String,
            targetDirectory: File,
            name: String,
            entry: AssetEntry,
            onMismatch: LoadOutcome.Failed
        ) = PlannedFile("$assetDirectory/$name", File(targetDirectory, name), entry, onMismatch)
    }
}
