package io.github.gamug.evangeliza.data.download

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer

/** Test helper: a local server that serves [content] the way a CDN does and records every request. */
internal class RangeServer(private val content: ByteArray) : Dispatcher() {
    private val server = MockWebServer()
    val requests = CopyOnWriteArrayList<RecordedRequest>()

    /** Decides the answer to request number `index`; the default honours Range. */
    @Volatile
    var script: (Int, RecordedRequest) -> MockResponse = { _, request -> honour(request) }

    init {
        server.dispatcher = this
        server.start()
    }

    val url: String = server.url("/rv_1909.vec").toString()

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests.add(request)
        return script(requests.size - 1, request)
    }

    fun rangeStart(request: RecordedRequest): Long? =
        request.getHeader("Range")?.removePrefix("bytes=")?.removeSuffix("-")?.toLongOrNull()

    fun honour(request: RecordedRequest): MockResponse {
        val start = rangeStart(request) ?: return ignore()
        return MockResponse()
            .setResponseCode(PARTIAL)
            .setHeader("Content-Range", "bytes $start-${content.size - 1}/${content.size}")
            .setBody(Buffer().write(content.copyOfRange(start.toInt(), content.size)))
    }

    fun ignore(): MockResponse = MockResponse().setBody(Buffer().write(content))

    fun wrongStart(request: RecordedRequest): MockResponse {
        val start = rangeStart(request) ?: return ignore()
        return MockResponse()
            .setResponseCode(PARTIAL)
            .setHeader("Content-Range", "bytes ${start + 1}-${content.size - 1}/${content.size}")
            .setBody(Buffer().write(content.copyOfRange(start.toInt(), content.size)))
    }

    fun cut(): MockResponse = ignore().setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)

    fun disconnect(): MockResponse =
        MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)

    fun status(code: Int): MockResponse = MockResponse().setResponseCode(code)

    fun redirect(): MockResponse =
        status(FOUND).setHeader("Location", server.url("/cdn/rv_1909.vec"))

    fun slow(response: MockResponse): MockResponse =
        response.throttleBody(SLOW_BYTES, SLOW_MILLIS, TimeUnit.MILLISECONDS)

    fun stop() = server.shutdown()

    private companion object {
        const val PARTIAL = 206
        const val FOUND = 302
        const val SLOW_BYTES = 300L
        const val SLOW_MILLIS = 100L
    }
}
