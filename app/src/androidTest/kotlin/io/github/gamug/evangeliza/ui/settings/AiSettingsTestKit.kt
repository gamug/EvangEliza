package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.provider.UserKeyRepository
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.ui.reader.FakeSettingsRepository
import io.github.gamug.evangeliza.ui.reader.quietLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking

internal const val FAKE_DEFAULT_KEY = "fake-default-key-for-tests"
internal const val FAKE_SAVED_KEY = "fake-saved-key-for-tests"
internal const val FAKE_TYPED_KEY = "fake-typed-key"

/** Test helper: a settings store whose reads and writes can fail and whose reads can wait. */
internal class SwitchableProviderSettings : SettingsRepository {
    private val inner = FakeSettingsRepository()
    var failReads = false
    var failWrites = false
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun <T> get(key: SettingKey<T>): T? {
        gate?.await()
        if (failReads) throw DomainException(ErrorCode.STORAGE, "read failed")
        return inner.get(key)
    }

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "write failed")
        inner.set(key, value)
    }
}

/** Test helper: the saved keys in memory; a key can be made unreadable and a write can fail. */
internal class MemoryUserKeys : UserKeyRepository {
    val keys = mutableMapOf<String, String>()
    val unreadable = mutableSetOf<String>()
    var failWrites = false

    override suspend fun get(providerCode: String): Secret? {
        if (providerCode in unreadable) {
            throw DomainException(ErrorCode.AUTHENTICATION, "The saved key cannot be read")
        }
        return keys[providerCode]?.let(::Secret)
    }

    override suspend fun put(providerCode: String, key: Secret) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "keystore failed")
        unreadable.remove(providerCode)
        keys[providerCode] = key.reveal()
    }

    override suspend fun remove(providerCode: String) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "keystore failed")
        unreadable.remove(providerCode)
        keys.remove(providerCode)
    }
}

/** Test helper: the stores of one S-21 test and a view model over them. */
internal class AiSettingsFixture {
    val settings = SwitchableProviderSettings()
    val keys = MemoryUserKeys()

    /** Stores [code] as the chosen provider, as an earlier visit would have. */
    fun choose(code: String) = runBlocking {
        ProviderSelection(settings).choose(ProviderPresets.byCode(code)!!)
    }

    fun viewModel(keyRejected: Boolean = false) = AiSettingsViewModel(
        selection = ProviderSelection(settings),
        keys = ProviderKeys(
            repository = keys,
            defaultKey = FAKE_DEFAULT_KEY,
            logger = quietLogger(),
            knownSecrets = KnownSecrets()
        ),
        dispatchers = DefaultDispatcherProvider(),
        logger = quietLogger(),
        keyRejected = keyRejected
    )
}
