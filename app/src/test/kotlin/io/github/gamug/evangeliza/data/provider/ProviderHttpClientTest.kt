package io.github.gamug.evangeliza.data.provider

import okhttp3.CookieJar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProviderHttpClientTest {
    private val client = ProviderHttpClient.create()

    @Test
    fun onlyTheCallTimeoutApplies() {
        assertEquals(60_000, client.callTimeoutMillis)
        assertEquals(0, client.connectTimeoutMillis)
        assertEquals(0, client.readTimeoutMillis)
        assertEquals(0, client.writeTimeoutMillis)
    }

    @Test
    fun theCallTimeoutCanBeChanged() {
        assertEquals(200, ProviderHttpClient.create(callTimeoutMillis = 200).callTimeoutMillis)
    }

    @Test
    fun noRedirectIsFollowedAndNothingIsResent() {
        assertFalse(client.followRedirects)
        assertFalse(client.followSslRedirects)
        assertFalse(client.retryOnConnectionFailure)
    }

    @Test
    fun nothingIsCachedOrStoredAndNothingIsIntercepted() {
        assertNull(client.cache)
        assertEquals(CookieJar.NO_COOKIES, client.cookieJar)
        assertTrue(client.interceptors.isEmpty())
        assertTrue(client.networkInterceptors.isEmpty())
    }
}
