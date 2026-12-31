package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordMarker
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.charlar.CheckCitations
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.SentVerses
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.versionInfo
import java.io.File
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RVG = "rvg_2004"
private const val OTHER = "rv_1909"
private val version = versionInfo(RVG)
private val books = mapOf(1 to "Génesis", 19 to "Salmos", 43 to "Juan", 49 to "Efesios")
private val LIGHT = VerseId(1, 1, 3)
private val JOHN_3_1 = VerseId(43, 3, 1)
private val JOHN_3_16 = VerseId(43, 3, 16)
private val JOHN_3_17 = VerseId(43, 3, 17)

private val bibleVerses = listOf(
    Verse(VerseId(1, 1, 1), "In the beginning God created the heaven and the earth."),
    Verse(VerseId(1, 1, 2), "And the earth was without form, and void."),
    Verse(LIGHT, "And God said, Let there be light: and there was light."),
    Verse(VerseId(19, 23, 1), "The LORD is my shepherd; I shall not want."),
    Verse(VerseId(19, 23, 2), "He maketh me to lie down in green pastures."),
    Verse(JOHN_3_1, "Había un hombre de los fariseos."),
    Verse(JOHN_3_16, "Dios amó al mundo."),
    Verse(JOHN_3_17, "Dios no envió a su Hijo para condenar."),
    Verse(VerseId(43, 1, 1), "In the beginning was the Word, and the Word was with God."),
    Verse(VerseId(49, 2, 8), "For by grace are ye saved through faith.")
)

private fun bible(code: String) = FakeVersion(
    versionInfo(code),
    books.map { (number, name) -> bookInfo(number, chapterCount = 50, name = name) },
    bibleVerses.groupBy { ChapterRef(it.id.book, it.id.chapter) }
)

class OpenSavedChatTest {
    private val chats = FakeChatRepository()
    private val reading = FakeReadingRepository(bible(RVG), bible(OTHER))
    private val sink = RecordingLogSink()
    private val TestScope.opener: OpenSavedChat
        get() = OpenSavedChat(
            chats,
            reading,
            RedactingLogger(sink),
            StandardTestDispatcher(testScheduler)
        )

    private fun asked(mode: EffortMode, text: String) = AskedQuestion(4, 5, text, mode)

    private suspend fun store(exchange: SavedExchange?): Long =
        (chats.add(null, requireNotNull(exchange), 1L) as AddResult.Added).conversationId

    private suspend fun TestScope.reopened(id: Long): RestoredChat =
        (opener(id) as OpenOutcome.Opened).chat

    private fun item(id: VerseId, text: String, query: String?) = BuscarItem(
        id,
        "${books.getValue(id.book)} ${id.chapter}:${id.verse}",
        text,
        query?.let { WordMarker.marks(text, setOf(it)) }.orEmpty(),
        exactMatch = query != null
    )

    private fun textOf(id: VerseId) = bibleVerses.first { it.id == id }.text

    private fun words(items: List<BuscarItem>, cutOff: Boolean) =
        BuscarResult.Words(version, items, cutOff, limit = 15)

    @Test
    fun aRestoredAnswerEqualsTheOriginalForEveryIntegrityFixture() = runTest {
        val sent = SentVerses(RVG, bibleVerses)
        val directory = File(
            requireNotNull(OpenSavedChatTest::class.java.getResource("/charlar/integrity")).toURI()
        )
        val files = directory.listFiles { file -> file.extension == "txt" }.orEmpty()
        assertTrue(files.size >= 10)
        files.forEach { file ->
            val raw = ChatAnswer(file.readText(), file.nameWithoutExtension == "truncated")
            val original = EffortAnswer.Detalle(version, CheckCitations(raw, sent), books, raw)
            val id = store(exchangeOf(asked(EffortMode.BUSCAR_EN_DETALLE, "la fe"), original, RVG))

            val restored = reopened(id).exchanges.single()

            assertEquals(file.name, original, restored.reply?.answer)
            assertEquals(EffortMode.BUSCAR_EN_DETALLE, restored.mode)
        }
    }

    @Test
    fun wordCardsComeBackWithTheMarksOfTheQuestionAndTheirReferences() = runTest {
        val original = words(listOf(item(LIGHT, textOf(LIGHT), "light")), cutOff = false)
        val id = store(
            exchangeOf(asked(EffortMode.BUSCAR, "light"), EffortAnswer.Buscar(original), RVG)
        )

        val exchange = reopened(id).exchanges.single()

        val restored = (exchange.reply?.answer as EffortAnswer.Buscar).result as BuscarResult.Words
        assertEquals(original.items, restored.items)
        assertTrue(restored.items.single().marks.isNotEmpty())
        assertEquals(original.copy(limit = restored.limit), restored)
        assertEquals(EffortMode.BUSCAR, exchange.mode)
        assertEquals(RestoredReply(5, version, exchange.reply!!.answer), exchange.reply)
    }

    @Test
    fun aCutListComesBackCutWithItsLimitAtTheNumberOfCards() = runTest {
        val items =
            listOf(
                item(JOHN_3_16, textOf(JOHN_3_16), "dios"),
                item(JOHN_3_17, textOf(JOHN_3_17), "dios")
            )
        val id = store(
            exchangeOf(
                asked(EffortMode.BUSCAR, "dios"),
                EffortAnswer.Buscar(words(items, cutOff = true).copy(limit = 2)),
                RVG
            )
        )

        val answer = reopened(id).exchanges.single().reply?.answer as EffortAnswer.Buscar

        assertEquals(words(items, cutOff = true).copy(limit = 2), answer.result)
    }

    @Test
    fun referenceCardsComeBackWithoutMarks() = runTest {
        val items =
            listOf(
                item(JOHN_3_16, textOf(JOHN_3_16), null),
                item(JOHN_3_17, textOf(JOHN_3_17), null)
            )
        val original = BuscarResult.Reference(version, PassageTarget(43, 3, 16), items, false, 15)
        val id =
            store(
                exchangeOf(
                    asked(EffortMode.BUSCAR, "Juan 3:16-17"),
                    EffortAnswer.Buscar(original),
                    RVG
                )
            )

        val answer = reopened(id).exchanges.single().reply?.answer as EffortAnswer.Buscar
        val restored = answer.result as BuscarResult.Reference

        assertEquals(items, restored.items)
        assertFalse(restored.cutOff)
        assertEquals(version, restored.version)
    }

    @Test
    fun referenceCardsHaveNoMarksEvenWhenTheQuestionWordsAreInTheirText() = runTest {
        val items = listOf(item(JOHN_3_16, textOf(JOHN_3_16), null))
        val original = BuscarResult.Reference(version, PassageTarget(43, 3, 16), items, false, 15)
        val id = store(
            exchangeOf(asked(EffortMode.BUSCAR, "Dios amó"), EffortAnswer.Buscar(original), RVG)
        )

        val answer = reopened(id).exchanges.single().reply?.answer as EffortAnswer.Buscar
        val restored = answer.result as BuscarResult.Reference

        assertTrue(textOf(JOHN_3_16).contains("Dios"))
        assertTrue(restored.items.single().marks.isEmpty())
        assertFalse(restored.items.single().exactMatch)
    }

    @Test
    fun aChapterReferenceReopensAtItsFirstStoredVerse() = runTest {
        val first = item(JOHN_3_1, textOf(JOHN_3_1), null)
        val items = listOf(first, item(JOHN_3_16, textOf(JOHN_3_16), null))
        val original = BuscarResult.Reference(version, PassageTarget(43, 3, null), items, false, 15)
        val id = store(
            exchangeOf(asked(EffortMode.BUSCAR, "Juan 3"), EffortAnswer.Buscar(original), RVG)
        )

        val answer = reopened(id).exchanges.single().reply?.answer as EffortAnswer.Buscar
        val restored = answer.result as BuscarResult.Reference

        assertEquals(PassageTarget(43, 3, 1), restored.open)
        assertEquals(items, restored.items)
    }

    @Test
    fun emptyRepliesComeBackAsTheirKindAndMissingReferenceAsTheQuestionAlone() = runTest {
        val none =
            store(
                exchangeOf(
                    asked(EffortMode.BUSCAR, "zzz"),
                    EffortAnswer.Buscar(words(emptyList(), false)),
                    RVG
                )
            )
        val many = store(
            exchangeOf(
                asked(EffortMode.BUSCAR, "a b c"),
                EffortAnswer.Buscar(BuscarResult.TooManyWords(version)),
                RVG
            )
        )
        val nothing =
            store(
                exchangeOf(asked(EffortMode.BUSCAR_EN_DETALLE, "paz"), EffortAnswer.NoVerses, RVG)
            )
        val missing = BuscarResult.MissingReference(version, PassageTarget(43, 99, null))
        val alone =
            store(
                exchangeOf(asked(EffortMode.BUSCAR, "Juan 99"), EffortAnswer.Buscar(missing), RVG)
            )

        val noResults = reopened(none).exchanges.single().reply?.answer as EffortAnswer.Buscar
        assertEquals(emptyList<BuscarItem>(), (noResults.result as BuscarResult.Words).items)
        assertEquals(
            EffortAnswer.Buscar(BuscarResult.TooManyWords(version)),
            reopened(many).exchanges.single().reply?.answer
        )
        val noVerses = reopened(nothing).exchanges.single()
        assertEquals(EffortAnswer.NoVerses, noVerses.reply?.answer)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, noVerses.mode)
        val question = reopened(alone).exchanges.single()
        assertNull(question.reply)
        assertEquals(RestoredChat(alone, EffortMode.BUSCAR, 4, listOf(question)), reopened(alone))
    }

    @Test
    fun theChatKeepsItsIdItsModeAndTheHighestPosition() = runTest {
        val id = chats.seed(
            "Paz",
            EffortMode.BUSCAR_EN_DETALLE,
            listOf(
                ChatMessage(0, MessageRole.USER, "paz"),
                ChatMessage(1, MessageRole.EMPTY, ChatContent.NO_VERSES, RVG),
                ChatMessage(2, MessageRole.USER, "gracia"),
                ChatMessage(3, MessageRole.EMPTY, ChatContent.NO_VERSES, RVG)
            )
        )

        val chat = reopened(id)

        assertEquals(id, chat.conversationId)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, chat.mode)
        assertEquals(3, chat.lastPosition)
        assertEquals(listOf(0, 2), chat.exchanges.map { it.position })
        assertEquals(listOf(1, 3), chat.exchanges.map { it.reply?.position })
    }

    @Test
    fun aModeThatCannotBeSelectedOpensAsBuscar() = runTest {
        val id = chats.seed(
            "Hondo",
            EffortMode.PENSAMIENTO_PROFUNDO,
            listOf(ChatMessage(0, MessageRole.USER, "x"))
        )

        assertEquals(EffortMode.BUSCAR, reopened(id).mode)
    }

    @Test
    fun aVerseThatTheVersionLacksIsLeftOut() = runTest {
        val rows = listOf(
            ChatMessage(0, MessageRole.USER, "dios"),
            ChatMessage(
                1,
                MessageRole.RESULTS,
                ChatContent.WORDS,
                RVG,
                verses = listOf(JOHN_3_16, VerseId(43, 99, 99))
            )
        )
        val id = chats.seed("Dios", EffortMode.BUSCAR, rows)

        val answer = reopened(id).exchanges.single().reply?.answer as EffortAnswer.Buscar

        assertEquals(listOf(JOHN_3_16), (answer.result as BuscarResult.Words).items.map { it.id })
    }

    @Test
    fun aReplyWithAnUnknownContentCodeIsSkippedWithAWarningThatHoldsNoText() = runTest {
        val rows = listOf(
            ChatMessage(0, MessageRole.USER, "texto secreto"),
            ChatMessage(1, MessageRole.RESULTS, "mañana_nuevo", RVG, verses = listOf(JOHN_3_16))
        )
        val id = chats.seed("Secreto", EffortMode.BUSCAR, rows)

        val exchange = reopened(id).exchanges.single()

        assertNull(exchange.reply)
        assertEquals("texto secreto", exchange.text)
        val entry = sink.entries.single { it.level == LogLevel.WARN }
        assertTrue(entry.text, entry.text.contains("skipped=1"))
        assertFalse(entry.text.contains("secreto"))
        assertFalse(entry.text.contains("mañana"))
    }

    @Test
    fun aVersionThatIsNotOnThePhoneFailsTheOpening() = runTest {
        val rows = listOf(
            ChatMessage(0, MessageRole.USER, "paz"),
            ChatMessage(1, MessageRole.EMPTY, ChatContent.NO_VERSES, "ya_no_existe")
        )
        val id = chats.seed("Paz", EffortMode.BUSCAR_EN_DETALLE, rows)

        assertEquals(OpenOutcome.Failed(ErrorCode.DATA_DAMAGED), opener(id))
    }

    @Test
    fun anAbsentChatFailsWithoutReadingTheBible() = runTest {
        assertEquals(OpenOutcome.Failed(ErrorCode.VALIDATION), opener(99L))
        assertEquals(0, reading.calls)
    }

    @Test
    fun aFailedReadOfTheChatOrOfTheBibleFailsWithItsCode() = runTest {
        val id = chats.seed(
            "Paz",
            EffortMode.BUSCAR,
            listOf(
                ChatMessage(0, MessageRole.USER, "paz"),
                ChatMessage(1, MessageRole.EMPTY, ChatContent.NO_VERSES, RVG)
            )
        )
        chats.failOpen = ErrorCode.STORAGE
        assertEquals(OpenOutcome.Failed(ErrorCode.STORAGE), opener(id))

        chats.failOpen = null
        reading.failWith = DomainException(ErrorCode.DATA_DAMAGED, "damaged")
        assertEquals(OpenOutcome.Failed(ErrorCode.DATA_DAMAGED), opener(id))
        assertTrue(sink.entries.none { it.text.contains("paz") })
    }

    @Test
    fun theBibleIsReadOncePerVersion() = runTest {
        val rows = listOf(
            ChatMessage(0, MessageRole.USER, "a"),
            ChatMessage(1, MessageRole.RESULTS, ChatContent.WORDS, RVG, verses = listOf(JOHN_3_16)),
            ChatMessage(2, MessageRole.USER, "b"),
            ChatMessage(3, MessageRole.RESULTS, ChatContent.WORDS, RVG, verses = listOf(JOHN_3_17)),
            ChatMessage(4, MessageRole.USER, "c"),
            ChatMessage(5, MessageRole.RESULTS, ChatContent.WORDS, OTHER, verses = listOf(LIGHT))
        )
        val id = chats.seed("Tres", EffortMode.BUSCAR, rows)

        reopened(id)

        // the list of versions, then the books and the verse texts of each version
        assertEquals(1 + 2 * 2, reading.calls)
    }
}
