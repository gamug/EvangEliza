package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val VERSE_NUMBER_EM = 0.55f
private const val VERSE_NUMBER_MIN_SP = 10f
private const val INITIAL_EM = 4.1f
private const val INITIAL_LINE_HEIGHT_EM = 0.78f

/** Reading font-size steps (AC-FR004-02). */
enum class ReaderFontSize(val sizeSp: Int) {
    Size14(sizeSp = 14),
    Size16(sizeSp = 16),
    Size18(sizeSp = 18),
    Size19(sizeSp = 19),
    Size22(sizeSp = 22),
    Size26(sizeSp = 26),
    Size30(sizeSp = 30);

    val fontSize: TextUnit get() = sizeSp.sp

    companion object {
        val Default = Size19
    }
}

/** Reading line-height steps, as a multiple of the font size. */
enum class ReaderLineHeight(val multiplier: Float) {
    Tight(multiplier = 1.3f),
    Normal(multiplier = 1.5f),
    Wide(multiplier = 1.7f);

    val lineHeight: TextUnit get() = multiplier.em

    companion object {
        val Default = Normal
    }
}

/** The reading size and line height in force, from the reading style the user chose. */
data class ReaderType(
    val size: ReaderFontSize = ReaderFontSize.Default,
    val lineHeight: ReaderLineHeight = ReaderLineHeight.Default
) {
    companion object {
        val Default = ReaderType()
    }
}

fun readerBodyStyle(size: ReaderFontSize, lineHeight: ReaderLineHeight): TextStyle = TextStyle(
    fontFamily = sourceSerif4,
    fontWeight = FontWeight.Normal,
    fontSize = size.fontSize,
    lineHeight = lineHeight.lineHeight,
    hyphens = Hyphens.Auto
)

fun verseNumberFontSize(size: ReaderFontSize): TextUnit =
    maxOf(size.sizeSp * VERSE_NUMBER_EM, VERSE_NUMBER_MIN_SP).sp

fun verseNumberStyle(size: ReaderFontSize): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = verseNumberFontSize(size),
    baselineShift = BaselineShift.Superscript
)

fun initialStyle(size: ReaderFontSize): TextStyle = TextStyle(
    fontFamily = unifrakturCook,
    fontWeight = FontWeight.Bold,
    fontSize = (size.sizeSp * INITIAL_EM).sp,
    lineHeight = INITIAL_LINE_HEIGHT_EM.em
)
