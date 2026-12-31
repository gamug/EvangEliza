package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.CheckCitations
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.SentVerses
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.testing.versionInfo
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RVG = "rvg_2004"
private const val OTHER = "rv_1909"
private val version = versionInfo(RVG)
private val JOHN_3_16 = VerseId(43, 3, 16)
private val JOHN_3_17 = VerseId(43, 3, 17)

private fun asked(mode: EffortMode = EffortMode.BUSCAR_EN_DETALLE, text: String = "la fe") =
    AskedQuestion(position = 4, replyPosition = 5, text = text, mode = mode)

private fun card(id: VerseId) = BuscarItem(id, "Juan 3", "texto", emptyList(), exactMatch = true)

private fun detalle(text: String, truncated: Boolean = false): EffortAnswer.Detalle {
    val sent = SentVerses(
        RVG,
        listOf(Verse(JOHN_3_16, "Dios amó"), Verse(JOHN_3_17, "no envió"))
    )
    val raw = ChatAnswer(text, truncated)
    return EffortAnswer.Detalle(version, CheckCitations(raw, sent), mapOf(43 to "Juan"), raw)
}

private fun exchange(answer: EffortAnswer, asked: AskedQuestion = asked()) =
    requireNotNull(exchangeOf(asked, answer, RVG))

class ExchangeOfTest {
    @Test
    fun anAnswerIsTheQuestionAndTheRawAnswerWithTheDistinctCitedVerses() {
        val text = "Dios amó [v:43-3-16] y [v:43-3-17].\n\nDe nuevo [v:43-3-16] y [v:1-1-1]."

        val saved = exchange(detalle(text, truncated = true))

        assertEquals(
            listOf(
                ChatMessage(4, MessageRole.USER, "la fe"),
                ChatMessage(
                    position = 5,
                    role = MessageRole.ASSISTANT,
                    content = text,
                    versionCode = RVG,
                    truncated = true,
                    verses = listOf(JOHN_3_16, JOHN_3_17)
                )
            ),
            saved.messages
        )
    }

    @Test
    fun theTitleIsTheQuestionOnOneLineAndTheTextOfTheQuestionStaysAsTyped() {
        val saved = exchange(detalle("Dios amó."), asked(text = "  la fe\n\n y la gracia "))

        assertEquals("la fe y la gracia", saved.title)
        assertEquals("  la fe\n\n y la gracia ", saved.messages.first().content)
    }

    @Test
    fun theModeIsTheModeOfTheRunThatReplied() {
        val buscar = EffortAnswer.Buscar(words(items = listOf(card(JOHN_3_16))))

        val saved = exchange(buscar, asked(EffortMode.BUSCAR))

        assertEquals(EffortMode.BUSCAR, saved.mode)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, exchange(detalle("Dios amó.")).mode)
    }

    @Test
    fun theVersionIsOnTheReplyOnly() {
        val saved = exchange(detalle("Dios amó."))

        assertNull(saved.messages[0].versionCode)
        assertEquals(RVG, saved.messages[1].versionCode)
    }

    @Test
    fun wordCardsAreResultsWithTheirVersesAndTheCutOffFlag() {
        val cards = listOf(card(JOHN_3_16), card(JOHN_3_17))
        val answer = EffortAnswer.Buscar(words(cards, cutOff = true))

        val reply = exchange(answer, asked(EffortMode.BUSCAR)).messages[1]

        assertEquals(
            ChatMessage(
                5,
                MessageRole.RESULTS,
                ChatContent.WORDS,
                RVG,
                truncated = true,
                verses = listOf(JOHN_3_16, JOHN_3_17)
            ),
            reply
        )
    }

    @Test
    fun referenceCardsAreResultsOfTheReferenceKind() {
        val answer = EffortAnswer.Buscar(
            BuscarResult.Reference(
                version,
                PassageTarget(43, 3, 16),
                listOf(card(JOHN_3_16)),
                cutOff = false,
                limit = 15
            )
        )

        val reply = exchange(answer, asked(EffortMode.BUSCAR)).messages[1]

        assertEquals(MessageRole.RESULTS, reply.role)
        assertEquals(ChatContent.REFERENCE, reply.content)
        assertEquals(listOf(JOHN_3_16), reply.verses)
    }

    @Test
    fun aSearchWithoutCardsIsAnEmptyReplyThatKeepsTheVersion() {
        val none = EffortAnswer.Buscar(words(emptyList()))

        val reply = exchange(none, asked(EffortMode.BUSCAR)).messages[1]

        assertEquals(ChatMessage(5, MessageRole.EMPTY, ChatContent.NO_RESULTS, RVG), reply)
    }

    @Test
    fun tooManyWordsAndNoVersesAreEmptyReplies() {
        val tooMany = exchange(EffortAnswer.Buscar(BuscarResult.TooManyWords(version))).messages[1]
        val none = exchange(EffortAnswer.NoVerses).messages[1]

        assertEquals(ChatMessage(5, MessageRole.EMPTY, ChatContent.TOO_MANY_WORDS, RVG), tooMany)
        assertEquals(ChatMessage(5, MessageRole.EMPTY, ChatContent.NO_VERSES, RVG), none)
    }

    @Test
    fun aMissingReferenceIsSavedAsTheQuestionAlone() {
        val missing = BuscarResult.MissingReference(version, PassageTarget(43, 99, null))
        val answer = EffortAnswer.Buscar(missing)

        val saved = exchange(answer, asked(EffortMode.BUSCAR, "Juan 99"))

        assertEquals(listOf(ChatMessage(4, MessageRole.USER, "Juan 99")), saved.messages)
        assertEquals("Juan 99", saved.title)
    }

    @Test
    fun failuresAndTheUnavailableBannerAreNotSaved() {
        val failures = listOf(
            EffortAnswer.Failed(ErrorCode.NETWORK),
            EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE),
            EffortAnswer.Buscar(BuscarResult.Failed(version))
        )

        failures.forEach { assertNull("$it", exchangeOf(asked(), it, RVG)) }
    }

    @Test
    fun theVersionOfTheRunIsUsedForRepliesThatNameNone() {
        val reply = requireNotNull(exchangeOf(asked(), EffortAnswer.NoVerses, OTHER)).messages[1]

        assertEquals(OTHER, reply.versionCode)
    }

    // adr-025: checking the raw answer again against only the saved verses gives the same answer.
    @Test
    fun checkingTheRawAnswerAgainstTheSavedVersesEqualsTheOriginalForEveryFixture() {
        val sent = SentVerses(
            "kjv_fixture",
            listOf(
                verse(1, 1, 1, "In the beginning God created the heaven and the earth."),
                verse(1, 1, 2, "And the earth was without form, and void."),
                verse(1, 1, 3, "And God said, Let there be light: and there was light."),
                verse(19, 23, 1, "The LORD is my shepherd; I shall not want."),
                verse(19, 23, 2, "He maketh me to lie down in green pastures."),
                verse(43, 1, 1, "In the beginning was the Word, and the Word was with God."),
                verse(49, 2, 8, "For by grace are ye saved through faith.")
            )
        )
        val directory = File(
            requireNotNull(ExchangeOfTest::class.java.getResource("/charlar/integrity")).toURI()
        )
        val files = directory.listFiles { file -> file.extension == "txt" }.orEmpty()
        assertTrue(files.size >= 10)
        var withCitations = 0
        files.forEach { file ->
            val truncated = file.nameWithoutExtension == "truncated"
            val raw = ChatAnswer(file.readText(), truncated)
            val original = CheckCitations(raw, sent)
            val answer = EffortAnswer.Detalle(version, original, emptyMap(), raw)

            val reply = requireNotNull(exchangeOf(asked(), answer, RVG)).messages[1]
            val again = CheckCitations(
                ChatAnswer(reply.content, reply.truncated),
                SentVerses(sent.versionCode, sent.verses.filter { it.id in reply.verses })
            )

            assertEquals(file.name, original, again)
            val cited = original.citations.flatMap { c -> c.verses.map { it.id } }.distinct()
            assertEquals(file.name, cited, reply.verses)
            if (original.citations.isNotEmpty()) withCitations++
        }
        assertTrue(withCitations > 0)
    }

    private fun verse(book: Int, chapter: Int, verse: Int, text: String) =
        Verse(VerseId(book, chapter, verse), text)

    private fun words(items: List<BuscarItem>, cutOff: Boolean = false) =
        BuscarResult.Words(version, items, cutOff, limit = 15)
}
