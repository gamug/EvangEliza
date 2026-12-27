package io.github.gamug.evangeliza.data.provider

import java.util.concurrent.TimeUnit
import okhttp3.CookieJar
import okhttp3.OkHttpClient

private const val CALL_TIMEOUT_MILLIS = 60_000L

/**
 * Data layer: the HTTP client for AI providers. It is separate from the download client because
 * its requests carry a key: no redirects, no logging, no cookies, no cache and no silent resend.
 */
internal object ProviderHttpClient {
    /** Only the call timeout applies (FR-021): an answer may send nothing for a long time. */
    fun create(callTimeoutMillis: Long = CALL_TIMEOUT_MILLIS): OkHttpClient = OkHttpClient.Builder()
        .callTimeout(callTimeoutMillis, TimeUnit.MILLISECONDS)
        .connectTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .followSslRedirects(false)
        .cache(null)
        .cookieJar(CookieJar.NO_COOKIES)
        .build()
}
