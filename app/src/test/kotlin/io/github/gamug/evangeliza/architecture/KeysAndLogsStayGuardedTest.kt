package io.github.gamug.evangeliza.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val APP_MAIN = "app/src/main/kotlin/io/github/gamug/evangeliza"

/** The only file that writes to the Android log or to standard output. */
private const val LOG_SINK = "data/AndroidLogSink.kt"

private val LOG_OUTPUT = listOf(
    Regex("""android\.util\.Log"""),
    Regex("""(?<![\w.])Log\."""),
    Regex("""\bprintln\("""),
    Regex("""System\.(out|err)\b"""),
    Regex("""printStackTrace\(""")
)

private val HTTP_LOGGING = listOf("HttpLoggingInterceptor", "okhttp3.logging")

/**
 * The only files that may call `Secret.reveal()`; every other file handles a [Secret] as a mask.
 * Adding a file here is a decision for the review, not a way to make this test pass.
 */
private val MAY_REVEAL = mapOf(
    "domain/Secret.kt" to "defines it",
    "domain/RedactingLogger.kt" to "masks the known values in the text",
    "domain/KnownSecrets.kt" to "keeps the values to compare them",
    "data/provider/ProviderErrors.kt" to "checks the key before it goes into a header",
    "data/keys/AesGcmSecretCipher.kt" to "encrypts the key",
    "ui/settings/TypedKey.kt" to
        "the typed key is shown in the field and passed to ProviderKeys.save"
)

private const val KEY_ROW_PREFIX = "ai.user_key."

/** The folder and the file that may name the prefix of the encrypted key rows. */
private val MAY_NAME_KEY_ROWS = listOf("data/keys/", "domain/settings/SettingKeys.kt")

/**
 * FR-025, structural part: a key cannot reach a log, because only one file writes logs, nothing
 * logs HTTP traffic, few files can read a key, and only the key store names its rows.
 */
class KeysAndLogsStayGuardedTest {
    private fun repositoryRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above the working directory" }
    }

    private fun mainRoot() = File(repositoryRoot(), APP_MAIN)

    /** The main sources, each with its path under the app package. */
    private fun sources(): List<Pair<String, String>> = mainRoot().walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .map { it.relativeTo(mainRoot()).invariantSeparatorsPath to it.readText() }
        .toList()

    @Test
    fun theGuardSeesTheMainSources() {
        val paths = sources().map { it.first }

        assertTrue(paths.size > 50)
        (listOf(LOG_SINK) + MAY_REVEAL.keys).forEach { assertTrue("missing $it", it in paths) }
    }

    @Test
    fun onlyTheLogSinkWritesToTheAndroidLogOrStandardOutput() {
        val offenders = sources().filter { it.first != LOG_SINK }.flatMap { (path, text) ->
            LOG_OUTPUT.filter { it.containsMatchIn(text) }.map { "$path: ${it.pattern}" }
        }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun theLogSinkIsStillTheWriter() {
        val text = sources().single { it.first == LOG_SINK }.second

        assertTrue(LOG_OUTPUT.any { it.containsMatchIn(text) })
    }

    @Test
    fun noSourceLogsHttpTraffic() {
        val offenders = sources().flatMap { (path, text) ->
            HTTP_LOGGING.filter { it in text }.map { "$path: $it" }
        }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun onlyTheListedFilesRevealASecret() {
        val offenders = sources().filter { (path, text) ->
            path !in MAY_REVEAL && "reveal(" in text
        }.map { it.first }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun everyListedFileStillRevealsASecret() {
        val sources = sources().toMap()

        MAY_REVEAL.forEach { (path, why) ->
            val text = sources[path]!!
            assertTrue("$path no longer needs reveal ($why): remove it", "reveal(" in text)
        }
    }

    @Test
    fun onlyTheKeyStoreNamesTheKeyRows() {
        val offenders = sources().filter { (path, text) ->
            KEY_ROW_PREFIX in text && MAY_NAME_KEY_ROWS.none { path.startsWith(it) }
        }.map { it.first }

        assertEquals(emptyList<String>(), offenders)
    }
}
