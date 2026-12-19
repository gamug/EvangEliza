package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.testing.TestIndexes
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

internal const val TEST_CODE = "rv_1909"
internal const val ROOMY = Long.MAX_VALUE
private const val TIMEOUT_MILLIS = 30_000L

/** Test helper: a server, an entry for [content], a file layout and a downloader that records its back-off. */
internal class DownloadFixture(
    root: File,
    val content: ByteArray = TestIndexes.bytes(bibleVersion = TEST_CODE)
) {
    val server = RangeServer(content)
    val layout = VectorFileLayout(root)
    val delays = CopyOnWriteArrayList<Long>()
    val entry = entryFor(content)
    val part: File get() = layout.partFile(TEST_CODE)
    val final: File get() = layout.finalFile(TEST_CODE)

    fun entryFor(bytes: ByteArray) =
        VectorEntry(TEST_CODE, server.url, bytes.size.toLong(), Sha256.hex(Sha256.digest(bytes)))

    fun downloader(freeSpace: (File) -> Long = { ROOMY }) = VectorDownloader(
        OkHttpRangeSource(lazy { VectorHttpClient.create() }, Dispatchers.IO),
        layout,
        freeSpace,
        RetryPolicy(delay = { delays.add(it) })
    )

    fun leftover(bytes: Int) {
        layout.dir.mkdirs()
        part.writeBytes(content.copyOf(bytes))
    }

    fun run(
        entry: VectorEntry = this.entry,
        downloader: VectorDownloader = downloader()
    ): RunOutcome = runBlocking { withTimeout(TIMEOUT_MILLIS) { downloader.run(entry, {}, {}) } }
}
