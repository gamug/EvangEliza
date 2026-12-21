package io.github.gamug.evangeliza.data.download

import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** Data layer: the answer to one request; [body] is only valid while the `read` callback runs. */
internal data class RangeReply(
    val status: Int,
    val contentRange: ContentRange?,
    val body: InputStream
)

/** Data layer: fetches a file from byte [offset] on. */
internal interface RangeSource {
    /** Runs [read] on the answer; [IOException][java.io.IOException] is thrown as it is. */
    suspend fun <T> fetch(url: String, offset: Long, read: (RangeReply) -> T): T
}

/** Data layer: [RangeSource] over OkHttp. Cancelling the coroutine cancels the call at once. */
internal class OkHttpRangeSource(
    private val client: Lazy<OkHttpClient>,
    private val io: CoroutineDispatcher
) : RangeSource {
    override suspend fun <T> fetch(url: String, offset: Long, read: (RangeReply) -> T): T =
        coroutineScope {
            val builder = Request.Builder().url(url)
            if (offset > 0) builder.header("Range", "bytes=$offset-")
            val call = client.value.newCall(builder.build())
            val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    call.cancel()
                }
            }
            try {
                withContext(io) { call.execute().use { read(it.toReply()) } }
            } finally {
                watcher.cancel()
            }
        }

    private fun Response.toReply() =
        RangeReply(code, ContentRange.parse(header("Content-Range")), body.byteStream())

    companion object {
        fun create(io: CoroutineDispatcher): RangeSource =
            OkHttpRangeSource(lazy { VectorHttpClient.create() }, io)
    }
}
