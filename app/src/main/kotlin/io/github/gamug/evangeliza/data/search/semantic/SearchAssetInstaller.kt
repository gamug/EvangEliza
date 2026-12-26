package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.data.bible.AssetOpener
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.info
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import java.io.File
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "SearchAssets"
private const val HEADROOM_BYTES = 32L * 1024 * 1024
private const val STAMP_NAME = "installed.properties"

/**
 * Data layer: what [SearchAssetInstaller.ensureInstalled] found. [fresh] is true when files were copied this time.
 * A null failure means that part is installed.
 */
internal data class Installation(
    val fresh: Boolean,
    val modelFailure: LoadOutcome.Failed? = null,
    val indexFailure: LoadOutcome.Failed? = null
)

/** Data layer: the installed search files, for the loaders. */
internal interface SearchAssetStore {
    val modelDir: File

    fun indexFile(name: String): File

    /** Installs when needed; one install runs at a time and the answer is kept until [repair] asks for a new one. */
    suspend fun ensureInstalled(repair: Boolean): Installation
}

/**
 * Data layer: copies the bundled model, tokenizer files and index from the assets to `filesDir/search/` once, because
 * ONNX Runtime and the memory map need real files. A stamp, written last, says the copy is complete. A file is only
 * moved into place after its size and SHA-256 match the manifest, so a half copy is never used.
 * When the bundled model is missing or is not the pinned one, an earlier copy is deleted, so an older model never
 * stays installed.
 */
internal class SearchAssetInstaller(
    private val assets: AssetOpener,
    root: File,
    private val freeSpace: (File) -> Long,
    private val logger: AppLogger,
    private val modelSha256: String = PinnedIndexIdentity.MODEL_SHA256
) : SearchAssetStore {
    private val searchDir = File(root, "search")
    private val stamp = File(searchDir, STAMP_NAME)
    private val tmpDir = File(searchDir, "tmp")
    private val lock = Mutex()
    private var cached: Installation? = null

    override val modelDir: File = File(searchDir, "model")

    override fun indexFile(name: String): File = File(File(searchDir, "index"), name)

    override suspend fun ensureInstalled(repair: Boolean): Installation = lock.withLock {
        val known = cached
        if (known != null && !repair) known else install(repair).also { cached = it }
    }

    private fun install(repair: Boolean): Installation {
        val model = AssetManifest.read(assets, MODEL_ASSETS)
        val index = AssetManifest.read(assets, INDEX_ASSETS)
        return when (val planned = InstallPlan.build(model, index, searchDir, modelSha256)) {
            is LoadOutcome.Failed -> {
                clean()
                Installation(fresh = false, modelFailure = planned)
            }

            is LoadOutcome.Loaded -> {
                val plan = planned.value
                if (!repair && upToDate(plan)) {
                    Installation(fresh = false, indexFailure = plan.indexFailure)
                } else {
                    copyAll(plan)
                }
            }
        }
    }

    private fun upToDate(plan: InstallPlan): Boolean = stamp.isFile &&
        stamp.readText() == plan.stamp &&
        plan.files.all { it.target.isFile && it.target.length() == it.entry.bytes }

    private fun copyAll(plan: InstallPlan): Installation {
        clean()
        val needed = plan.files.sumOf { it.entry.bytes } + HEADROOM_BYTES
        if (freeSpace(searchDir.parentFile ?: searchDir) < needed) {
            return everythingFailed(UnavailableReason.STORAGE_FULL)
        }
        val result = runCatching { copyFiles(plan.files) }
        val error = result.exceptionOrNull()
        val mismatch = result.getOrNull()
        val installation = when {
            error != null -> everythingFailed(reasonOf(error, plan))

            mismatch != null && mismatch.onMismatch.reason == UnavailableReason.INDEX_REJECTED ->
                Installation(fresh = true, indexFailure = mismatch.onMismatch)

            mismatch != null -> Installation(fresh = false, modelFailure = mismatch.onMismatch)

            else -> finish(plan)
        }
        tmpDir.deleteRecursively()
        if (installation.modelFailure != null) clean()
        return installation
    }

    // Returns the first file whose bytes differ from the manifest, or null when all were copied.
    private fun copyFiles(files: List<PlannedFile>): PlannedFile? = files.firstOrNull { file ->
        val part = File(tmpDir, "${file.target.name}.part")
        !VerifiedCopy.copy(assets.open(file.assetPath), part, file.target, file.entry)
    }

    private fun finish(plan: InstallPlan): Installation {
        val part = File(tmpDir, "$STAMP_NAME.part")
        part.writeText(plan.stamp)
        VerifiedCopy.move(part, stamp)
        logger.info(TAG, "search files installed", mapOf("files" to plan.files.size))
        return Installation(fresh = true, indexFailure = plan.indexFailure)
    }

    private fun everythingFailed(reason: UnavailableReason): Installation {
        val failed = LoadOutcome.Failed(reason)
        return Installation(fresh = false, modelFailure = failed, indexFailure = failed)
    }

    private fun reasonOf(error: Throwable, plan: InstallPlan): UnavailableReason {
        val needed = plan.files.sumOf { it.entry.bytes }
        val full = error is IOException && freeSpace(searchDir.parentFile ?: searchDir) < needed
        return if (full) UnavailableReason.STORAGE_FULL else UnavailableReason.UNKNOWN
    }

    private fun clean() {
        modelDir.deleteRecursively()
        File(searchDir, "index").deleteRecursively()
        tmpDir.deleteRecursively()
        stamp.delete()
    }
}
