package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.charlar.SelectedProvider
import io.github.gamug.evangeliza.domain.provider.AdapterKind
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

private const val FACTORY_KEY = "fake-factory-key-for-tests"

class DefaultAiProviderFactoryTest {
    private val server = MockWebServer().also { it.start() }
    private var built = 0
    private val factory = DefaultAiProviderFactory(Dispatchers.IO) {
        built++
        ProviderHttpClient.create()
    }
    private val request = ChatRequest("instrucciones", "contenido")

    @After
    fun stop() = server.shutdown()

    private fun local(preset: ProviderPreset) =
        preset.copy(url = server.url(preset.url.toHttpUrl().encodedPath).toString())

    private fun body(preset: ProviderPreset) = ProviderFixture::class.java
        .getResourceAsStream("/provider/${preset.code}/success.json")!!
        .use { it.readBytes().decodeToString() }

    private fun enqueue(preset: ProviderPreset) =
        server.enqueue(MockResponse().setResponseCode(200).setBody(body(preset)))

    @Test
    fun noClientIsBuiltBeforeTheFirstRequest() = runBlocking {
        val adapters = ProviderPresets.all.map { factory.create(local(it)) }

        assertEquals(0, built)

        enqueue(ProviderPresets.all.first())
        adapters.first().ask(request, Secret(FACTORY_KEY))
        assertEquals(1, built)
    }

    @Test
    fun everyAdapterSharesOneClient() = runBlocking {
        val openai = ProviderPresets.all.first { it.adapter == AdapterKind.OPENAI_COMPATIBLE }
        val anthropic = ProviderPresets.all.first { it.adapter == AdapterKind.ANTHROPIC }
        enqueue(openai)
        enqueue(anthropic)

        factory.create(local(openai)).ask(request, Secret(FACTORY_KEY))
        factory.create(local(anthropic)).ask(request, Secret(FACTORY_KEY))

        assertEquals(1, built)
    }

    private fun selectedOver(keys: FakeUserKeyRepository): SelectedProvider {
        val toServer = AiProviderFactory { preset -> factory.create(local(preset)) }
        val providerKeys = ProviderKeys(
            keys,
            defaultKey = "",
            logger = RecordingAppLogger(),
            knownSecrets = KnownSecrets()
        )
        val selection = ProviderSelection(FakeSettingsRepository())
        return SelectedProvider(selection, providerKeys, toServer, Dispatchers.IO)
    }

    @Test
    fun aMissingKeyBuildsNoClientAndSendsNothing() = runBlocking {
        val run = selectedOver(FakeUserKeyRepository()).forRun()

        try {
            run(request)
            fail("expected a DomainException")
        } catch (e: DomainException) {
            assertEquals(ErrorCode.AUTHENTICATION, e.code)
        }

        assertEquals(0, built)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun theChosenKeyGoesInTheHeader() = runBlocking {
        val keys = FakeUserKeyRepository().also { it.keys["deepseek"] = FACTORY_KEY }
        enqueue(ProviderPresets.default)

        selectedOver(keys).forRun()(request)

        val header = server.takeRequest().getHeader("Authorization")
        assertEquals("Bearer $FACTORY_KEY", header)
    }
}
