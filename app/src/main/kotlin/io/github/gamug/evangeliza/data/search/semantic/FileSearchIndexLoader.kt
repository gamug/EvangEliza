package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.IndexRejectedException
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.SearchIndexLoader
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Data layer: memory-maps and checks the index of one version. Nothing here throws. */
internal class FileSearchIndexLoader(
    private val store: SearchAssetStore,
    private val indexFiles: IndexFileProvider,
    private val dispatcher: CoroutineDispatcher,
    private val downloads: () -> VectorDownloads
) : SearchIndexLoader {
    override suspend fun load(versionCode: String, repair: Boolean): LoadOutcome<LoadedIndex> =
        withContext(dispatcher) {
            val bundled = versionCode in BUNDLED_INDEX_CODES
            val outcome = find(versionCode, store.ensureInstalled(repair && bundled))
            val damaged =
                (outcome as? LoadOutcome.Failed)?.reason == UnavailableReason.INDEX_REJECTED
            if (repair && !bundled && damaged) replaceDownload(versionCode) else outcome
        }

    private fun find(versionCode: String, installation: Installation): LoadOutcome<LoadedIndex> {
        val file = indexFiles.fileFor(versionCode)
        return when {
            versionCode in BUNDLED_INDEX_CODES && installation.indexFailure != null ->
                installation.indexFailure

            file == null -> LoadOutcome.Failed(missingReason(versionCode))

            else -> read(file, versionCode, installation.fresh)
        }
    }

    // Only a tap on Reintentar gets here: the damaged file is deleted and downloaded again.
    private fun replaceDownload(versionCode: String): LoadOutcome<LoadedIndex> {
        with(downloads()) {
            discard(versionCode)
            start(versionCode)
        }
        return LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED)
    }

    private fun missingReason(versionCode: String) = if (versionCode in BUNDLED_INDEX_CODES) {
        UnavailableReason.INDEX_MISSING
    } else {
        UnavailableReason.INDEX_NOT_INSTALLED
    }

    // The payload hash costs a pass over the whole file, so it is checked only right after a copy.
    private fun read(file: File, versionCode: String, verify: Boolean): LoadOutcome<LoadedIndex> {
        val expected =
            IndexExpectation(PinnedIndexIdentity.V1, PinnedIndexIdentity.DIMENSION, versionCode)
        return runCatching {
            val mapped = FileChannel.open(file.toPath(), StandardOpenOption.READ).use {
                it.map(FileChannel.MapMode.READ_ONLY, 0, it.size())
            }
            IndexReader.read(mapped, expected, verify)
        }.fold(
            { LoadOutcome.Loaded(it) },
            { error ->
                val rejected = error as? IndexRejectedException
                LoadOutcome.Failed(
                    if (rejected !=
                        null
                    ) {
                        UnavailableReason.INDEX_REJECTED
                    } else {
                        UnavailableReason.UNKNOWN
                    },
                    rejected?.reason
                )
            }
        )
    }
}
