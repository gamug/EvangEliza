package io.github.gamug.evangeliza.data.provider

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val USER_AGENT = "Evangeliza"
private val JSON_TYPE = "application/json".toMediaType()
private const val FIRST_SUCCESS = 200
private const val LAST_SUCCESS = 299
private val SUCCESS_STATUSES = FIRST_SUCCESS..LAST_SUCCESS

/** Data layer: sends one JSON request to a provider. Cancelling the coroutine cancels the call. */
internal class ProviderHttp(
    private val client: Lazy<OkHttpClient>,
    private val io: CoroutineDispatcher
) {
    private class Reply(val status: Int, val body: String)

    /** Returns the body of a 2xx answer; any failure is a DomainException with a fixed message. */
    suspend fun post(url: String, headers: Map<String, String>, body: String): String {
        val builder = Request.Builder().url(url).header("User-Agent", USER_AGENT)
        headers.forEach { (name, value) -> builder.header(name, value) }
        val reply = send(builder.post(body.encodeToByteArray().toRequestBody(JSON_TYPE)).build())
        if (reply.status !in SUCCESS_STATUSES) throw statusFailure(reply.status)
        return reply.body
    }

    private suspend fun send(request: Request): Reply = coroutineScope {
        val call = client.value.newCall(request)
        val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }
        try {
            withContext(io) {
                call.execute().use { Reply(it.code, if (it.isSuccessful) it.body.string() else "") }
            }
        } catch (error: IOException) {
            // A cancelled call also ends in an IOException; cancellation must win.
            currentCoroutineContext().ensureActive()
            throw connectionFailure(error)
        } finally {
            watcher.cancel()
        }
    }
}
