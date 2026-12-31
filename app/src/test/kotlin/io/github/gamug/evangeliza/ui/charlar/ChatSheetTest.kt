package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.testing.versionInfo
import io.github.gamug.evangeliza.ui.navigation.CharlarArrival
import io.github.gamug.evangeliza.ui.navigation.PassageLink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val FIRST = Verse(VerseId(43, 3, 16), "Porque de tal manera amó Dios")
private val SECOND = Verse(VerseId(43, 3, 17), "Porque no envió Dios a su Hijo")
private val ONE = Citation(listOf(FIRST))
private val RANGE = Citation(listOf(FIRST, SECOND))
private val ANSWER = CheckedAnswer(
    versionCode = RV1909,
    sections = listOf(
        AnswerSection(
            AnswerPart.EXPLANATION,
            listOf(AnswerBlock.Paragraph("Dios amó.", listOf(ONE)))
        )
    ),
    dropped = 0,
    truncated = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatSheetTest : CharlarViewModelFixture() {
    private fun TestScope.asked(): CharlarViewModel {
        router.answer = { _, version ->
            EffortAnswer.Detalle(
                versionInfo(version.code),
                ANSWER,
                mapOf(43 to "Juan"),
                ChatAnswer("Dios amó.")
            )
        }
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        send(viewModel, "¿Qué es la fe?")
        return viewModel
    }

    @Test
    fun aChipOpensItsPreview() = runTest {
        val viewModel = asked()
        val block = viewModel.block()

        viewModel.sheet.preview(ONE, block)

        assertEquals(ChatSheet.Preview(block.id, ONE), viewModel.state.value.sheet)
    }

    @Test
    fun theActionsButtonOpensTheAnswer() = runTest {
        val viewModel = asked()
        val block = viewModel.block()

        viewModel.sheet.answer(block)

        assertEquals(ChatSheet.Answer(block.id), viewModel.state.value.sheet)
    }

    @Test
    fun closeLeavesTheChatAsItWas() = runTest {
        val viewModel = asked()
        val before = viewModel.state.value
        viewModel.sheet.answer(viewModel.block())

        viewModel.sheet.close()

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun aBlockWithoutAnAnswerOpensNothing() = runTest {
        val viewModel = viewModel()
        send(viewModel, "luz")
        val block = viewModel.block()

        viewModel.sheet.preview(ONE, block)
        viewModel.sheet.answer(block)

        assertNull(viewModel.state.value.sheet)
    }

    @Test
    fun openingTheChapterClosesTheSheetAndFlashesInTheSameVersion() = runTest {
        val viewModel = asked()
        val block = viewModel.block()
        val seen = events(viewModel)
        viewModel.sheet.preview(ONE, block)

        viewModel.openPassage(ONE.verses.first().id, block)
        advanceUntilIdle()

        assertNull(viewModel.state.value.sheet)
        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(PassageTarget(43, 3, 16), flash = true))
            ),
            seen.filterIsInstance<CharlarEvent.OpenPassage>()
        )
    }

    @Test
    fun openingTheChapterInAnotherActiveVersionDoesNotFlash() = runTest {
        val viewModel = asked()
        val block = viewModel.block()
        active.select(RV1909)
        advanceUntilIdle()
        val seen = events(viewModel)
        viewModel.sheet.preview(ONE, block)

        viewModel.openPassage(ONE.verses.first().id, block)
        advanceUntilIdle()

        assertNull(viewModel.state.value.sheet)
        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(PassageTarget(43, 3, 16), flash = false))
            ),
            seen.filterIsInstance<CharlarEvent.OpenPassage>()
        )
    }

    @Test
    fun aRangeOpensAtItsFirstVerse() = runTest {
        val viewModel = asked()
        val block = viewModel.block()
        val seen = events(viewModel)

        viewModel.openPassage(RANGE.verses.first().id, block)
        advanceUntilIdle()

        assertEquals(
            PassageTarget(43, 3, 16),
            seen.filterIsInstance<CharlarEvent.OpenPassage>().single().link.target
        )
    }

    @Test
    fun anArrivalClosesTheSheet() = runTest {
        val viewModel = asked()
        viewModel.sheet.answer(viewModel.block())

        viewModel.arrive(CharlarArrival(EffortMode.BUSCAR, "luz"))
        advanceUntilIdle()

        assertNull(viewModel.state.value.sheet)
    }

    @Test
    fun aNewAnswerDoesNotCloseTheSheet() = runTest {
        val viewModel = asked()
        val first = viewModel.block()
        viewModel.sheet.preview(ONE, first)

        send(viewModel, "¿Y la gracia?")

        assertEquals(ChatSheet.Preview(first.id, ONE), viewModel.state.value.sheet)
    }
}
