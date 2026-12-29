package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.provider.KeySource
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val TYPED = "typed-fake-key-for-tests"
private const val SAVED = "saved-fake-key-for-tests"
private const val DEFAULT_KEY = "default-fake-key-for-tests"

@OptIn(ExperimentalCoroutinesApi::class)
class AiSettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val repository = FakeUserKeyRepository()
    private val logger = RecordingAppLogger()
    private val deepseek = ProviderPresets.byCode("deepseek")!!
    private val openai = ProviderPresets.byCode("openai")!!
    private val gemini = ProviderPresets.byCode("gemini")!!

    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher get() = mainDispatcherRule.testDispatcher
        override val io: CoroutineDispatcher get() = mainDispatcherRule.testDispatcher
        override val default: CoroutineDispatcher get() = mainDispatcherRule.testDispatcher
    }

    private fun viewModel(defaultKey: String = DEFAULT_KEY, keyRejected: Boolean = false) =
        AiSettingsViewModel(
            selection = ProviderSelection(settings),
            keys = ProviderKeys(
                repository,
                defaultKey,
                logger = logger,
                knownSecrets = KnownSecrets()
            ),
            dispatchers = dispatchers,
            logger = logger,
            keyRejected = keyRejected
        )

    private fun AiSettingsViewModel.ready() = state.value as AiSettingsState.Ready

    private fun TestScope.collect(viewModel: AiSettingsViewModel): List<AiSettingsEvent> {
        val events = mutableListOf<AiSettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { events.add(it) }
        }
        return events
    }

    @Test
    fun nothingShowsUntilTheFirstReadEnds() = runTest {
        val viewModel = viewModel()

        assertEquals(AiSettingsState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertTrue(viewModel.state.value is AiSettingsState.Ready)
    }

    @Test
    fun anAbsentProviderShowsDeepSeekWithTheIncludedKey() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(deepseek, viewModel.ready().selected)
        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
    }

    @Test
    fun aStoredProviderWithoutAnyKeyIsMissing() = runTest {
        settings.stored["ai.provider"] = "openai"
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(openai, viewModel.ready().selected)
        assertEquals(KeySource.MISSING, viewModel.ready().keySource)
        assertFalse(viewModel.ready().canRemove)
    }

    @Test
    fun theEmptyFieldHintFollowsTheKeySource() = runTest {
        val included = viewModel()
        advanceUntilIdle()
        assertEquals(KeyHint.LEAVE_EMPTY, included.ready().keyHint)

        included.choose(openai)
        advanceUntilIdle()
        assertEquals(KeyHint.TYPE_KEY, included.ready().keyHint)

        included.onKeyChange(TYPED)
        included.save()
        advanceUntilIdle()
        assertEquals(KeyHint.REPLACE, included.ready().keyHint)
    }

    @Test
    fun aDeepSeekWithoutAnyKeyAndAnUnreadableKeyAskForTheKey() = runTest {
        val debugBuild = viewModel(defaultKey = "")
        advanceUntilIdle()
        assertEquals(KeyHint.TYPE_KEY, debugBuild.ready().keyHint)

        repository.keys["deepseek"] = SAVED
        repository.unreadable.add("deepseek")
        val unreadable = viewModel()
        advanceUntilIdle()
        assertEquals(KeyHint.TYPE_KEY, unreadable.ready().keyHint)
    }

    @Test
    fun noHintWhileTheKeySourceIsUnknown() = runTest {
        settings.failReads = true
        val viewModel = viewModel()
        advanceUntilIdle()

        assertNull(viewModel.ready().keyHint)
    }

    @Test
    fun aSavedReadableKeyIsUsedAndCanBeRemoved() = runTest {
        repository.keys["deepseek"] = SAVED
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(KeySource.USER, viewModel.ready().keySource)
        assertTrue(viewModel.ready().canRemove)
        assertEquals("", viewModel.ready().typedKey.fieldText())
    }

    @Test
    fun anUnreadableKeyIsReportedAndCanStillBeRemoved() = runTest {
        repository.keys["deepseek"] = SAVED
        repository.unreadable.add("deepseek")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(KeySource.UNREADABLE, viewModel.ready().keySource)
        assertTrue(viewModel.ready().canRemove)
        assertEquals("", viewModel.ready().typedKey.fieldText())
    }

    @Test
    fun aProviderThatCannotBeReadMarksNoneAndDisablesTheKeyControls() = runTest {
        settings.failReads = true
        val viewModel = viewModel()
        advanceUntilIdle()

        val ready = viewModel.ready()
        assertNull(ready.selected)
        assertNull(ready.keySource)
        assertFalse(ready.controlsEnabled)
        assertFalse(ready.canRemove)
        assertTrue(logger.calls.any { it.level == LogLevel.WARN && it.tag == "AiSettings" })
    }

    @Test
    fun tappingAProviderAfterAFailedReadTriesAgain() = runTest {
        settings.failReads = true
        val viewModel = viewModel()
        advanceUntilIdle()
        settings.failReads = false

        viewModel.choose(deepseek)
        advanceUntilIdle()

        assertEquals(deepseek, viewModel.ready().selected)
        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
        assertEquals("deepseek", settings.stored["ai.provider"])
    }

    @Test
    fun aProviderIsMarkedOnlyAfterItsSaveSucceeds() = runTest {
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()

        viewModel.choose(gemini)
        assertEquals(deepseek, viewModel.ready().selected)
        advanceUntilIdle()

        assertEquals(gemini, viewModel.ready().selected)
        assertEquals(KeySource.MISSING, viewModel.ready().keySource)
        assertEquals(listOf<AiSettingsEvent>(AiSettingsEvent.ProviderChosen(gemini)), events)
    }

    @Test
    fun aFailedProviderSaveKeepsTheMarkAndTheTypedKey() = runTest {
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        settings.failWrites = true

        viewModel.choose(gemini)
        advanceUntilIdle()

        assertEquals(deepseek, viewModel.ready().selected)
        assertEquals(TYPED, viewModel.ready().typedKey.fieldText())
        assertEquals(listOf<AiSettingsEvent>(AiSettingsEvent.SaveFailed), events)
    }

    @Test
    fun retryRepeatsTheFailedProviderChange() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        settings.failWrites = true
        viewModel.choose(gemini)
        advanceUntilIdle()
        settings.failWrites = false

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(gemini, viewModel.ready().selected)
    }

    @Test
    fun aLaterSuccessEndsTheFailureThatRetryWouldRepeat() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        repository.failPuts = true
        viewModel.save()
        advanceUntilIdle()
        repository.failPuts = false
        viewModel.choose(openai)
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertNull(repository.keys["openai"])
        assertNull(repository.keys["deepseek"])
    }

    @Test
    fun tappingTheCurrentProviderDoesNothing() = runTest {
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()
        val writes = settings.writes

        viewModel.choose(deepseek)
        advanceUntilIdle()

        assertEquals(writes, settings.writes)
        assertTrue(events.isEmpty())
    }

    @Test
    fun twoQuickChoicesAreSavedInOrder() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.choose(openai)
        viewModel.choose(gemini)
        advanceUntilIdle()

        assertEquals("gemini", settings.stored["ai.provider"])
        assertEquals(gemini, viewModel.ready().selected)
    }

    @Test
    fun guardarIsOffUntilSomethingIsTyped() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertFalse(viewModel.ready().canSave)

        viewModel.onKeyChange("   ")
        assertFalse(viewModel.ready().canSave)

        viewModel.onKeyChange(TYPED)
        assertTrue(viewModel.ready().canSave)
    }

    @Test
    fun savingStoresTheKeyAndClearsTheTypedTextAndMasksItAgain() = runTest {
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        viewModel.toggleReveal()
        assertTrue(viewModel.ready().revealed)

        viewModel.save()
        advanceUntilIdle()

        assertEquals(TYPED, repository.keys["deepseek"])
        assertEquals(KeySource.USER, viewModel.ready().keySource)
        assertEquals("", viewModel.ready().typedKey.fieldText())
        assertFalse(viewModel.ready().revealed)
        assertEquals(listOf<AiSettingsEvent>(AiSettingsEvent.KeySaved), events)
    }

    @Test
    fun savingReplacesAKeyAndNeverReadsItBack() = runTest {
        repository.keys["deepseek"] = SAVED
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals("", viewModel.ready().typedKey.fieldText())

        viewModel.onKeyChange(TYPED)
        viewModel.save()
        advanceUntilIdle()

        assertEquals(TYPED, repository.keys["deepseek"])
        assertEquals("", viewModel.ready().typedKey.fieldText())
    }

    @Test
    fun aFailedSaveKeepsTheTypedKeyAndRetryRepeatsIt() = runTest {
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        repository.failPuts = true

        viewModel.save()
        advanceUntilIdle()

        assertEquals(TYPED, viewModel.ready().typedKey.fieldText())
        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
        assertEquals(listOf<AiSettingsEvent>(AiSettingsEvent.SaveFailed), events)

        repository.failPuts = false
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(TYPED, repository.keys["deepseek"])
        assertEquals("", viewModel.ready().typedKey.fieldText())
    }

    @Test
    fun aKeyWithCharactersNoProviderAcceptsIsSavedAsIs() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onKeyChange("clave con\nsalto y acentó")

        viewModel.save()
        advanceUntilIdle()

        assertEquals("clave con\nsalto y acentó", repository.keys["deepseek"])
    }

    @Test
    fun aSavedProviderChangeClearsTheTypedKey() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        viewModel.toggleReveal()

        viewModel.choose(openai)
        advanceUntilIdle()

        assertEquals("", viewModel.ready().typedKey.fieldText())
        assertFalse(viewModel.ready().revealed)
        assertNull(repository.keys["openai"])
        assertNull(repository.keys["deepseek"])
    }

    @Test
    fun removingAsksFirstAndCancelKeepsTheKey() = runTest {
        repository.keys["deepseek"] = SAVED
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.askRemove()
        assertTrue(viewModel.ready().confirmingRemove)
        viewModel.dismissRemove()
        advanceUntilIdle()

        assertFalse(viewModel.ready().confirmingRemove)
        assertEquals(SAVED, repository.keys["deepseek"])
    }

    @Test
    fun removingTheKeyOfDeepSeekFallsBackToTheIncludedKeyWithoutANotice() = runTest {
        repository.keys["deepseek"] = SAVED
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()

        viewModel.askRemove()
        viewModel.confirmRemove()
        advanceUntilIdle()

        assertNull(repository.keys["deepseek"])
        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
        assertFalse(viewModel.ready().confirmingRemove)
        assertTrue(events.isEmpty())
    }

    @Test
    fun removingTheKeyOfAnotherProviderLeavesItMissing() = runTest {
        settings.stored["ai.provider"] = "openai"
        repository.keys["openai"] = SAVED
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.askRemove()
        viewModel.confirmRemove()
        advanceUntilIdle()

        assertEquals(KeySource.MISSING, viewModel.ready().keySource)
    }

    @Test
    fun removingAnUnreadableKeyClearsTheRow() = runTest {
        repository.keys["deepseek"] = SAVED
        repository.unreadable.add("deepseek")
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.askRemove()
        viewModel.confirmRemove()
        advanceUntilIdle()

        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
    }

    @Test
    fun aFailedRemovalIsReportedAndRetryRepeatsIt() = runTest {
        repository.keys["deepseek"] = SAVED
        val viewModel = viewModel()
        val events = collect(viewModel)
        advanceUntilIdle()
        repository.failRemoves = true

        viewModel.askRemove()
        viewModel.confirmRemove()
        advanceUntilIdle()

        assertEquals(KeySource.USER, viewModel.ready().keySource)
        assertEquals(listOf<AiSettingsEvent>(AiSettingsEvent.SaveFailed), events)

        repository.failRemoves = false
        viewModel.retry()
        advanceUntilIdle()

        assertNull(repository.keys["deepseek"])
        assertEquals(KeySource.INCLUDED, viewModel.ready().keySource)
    }

    @Test
    fun theRejectedBannerShowsOnArrivalAndGoesAfterASave() = runTest {
        val viewModel = viewModel(keyRejected = true)
        advanceUntilIdle()
        assertTrue(viewModel.ready().keyRejected)

        viewModel.onKeyChange(TYPED)
        assertTrue(viewModel.ready().keyRejected)
        viewModel.save()
        advanceUntilIdle()

        assertFalse(viewModel.ready().keyRejected)
    }

    @Test
    fun theRejectedBannerGoesAfterARemovalOrAProviderChange() = runTest {
        repository.keys["deepseek"] = SAVED
        val removed = viewModel(keyRejected = true)
        advanceUntilIdle()
        removed.askRemove()
        removed.confirmRemove()
        advanceUntilIdle()
        assertFalse(removed.ready().keyRejected)

        val changed = viewModel(keyRejected = true)
        advanceUntilIdle()
        changed.choose(openai)
        advanceUntilIdle()
        assertFalse(changed.ready().keyRejected)
    }

    @Test
    fun theRejectedBannerStaysAfterAFailedSave() = runTest {
        val viewModel = viewModel(keyRejected = true)
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        repository.failPuts = true

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.ready().keyRejected)
    }

    @Test
    fun noStateTextAndNoLogHoldsTheTypedOrSavedKey() = runTest {
        repository.keys["openai"] = SAVED
        settings.stored["ai.provider"] = "openai"
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onKeyChange(TYPED)
        viewModel.toggleReveal()
        repository.failPuts = true
        viewModel.save()
        advanceUntilIdle()
        settings.failWrites = true
        viewModel.choose(gemini)
        advanceUntilIdle()

        val everything = viewModel.state.value.toString() + viewModel.ready().typedKey +
            logger.calls.joinToString { "${it.message} ${it.fields}" }
        assertFalse(TYPED in everything)
        assertFalse(SAVED in everything)
        assertFalse(DEFAULT_KEY in everything)
    }
}
