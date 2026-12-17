package io.github.gamug.evangeliza.ui.theme

import io.github.gamug.evangeliza.domain.settings.ReadingFontStep
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme

fun ReadingTheme.toAppTheme(): AppTheme = when (this) {
    ReadingTheme.LIGHT -> AppTheme.Light
    ReadingTheme.DARK -> AppTheme.Dark
    ReadingTheme.SEPIA -> AppTheme.Sepia
}

fun ReadingFontStep.toReaderFontSize(): ReaderFontSize = when (this) {
    ReadingFontStep.SP14 -> ReaderFontSize.Size14
    ReadingFontStep.SP16 -> ReaderFontSize.Size16
    ReadingFontStep.SP18 -> ReaderFontSize.Size18
    ReadingFontStep.SP19 -> ReaderFontSize.Size19
    ReadingFontStep.SP22 -> ReaderFontSize.Size22
    ReadingFontStep.SP26 -> ReaderFontSize.Size26
    ReadingFontStep.SP30 -> ReaderFontSize.Size30
}

fun ReadingLineSpacing.toReaderLineHeight(): ReaderLineHeight = when (this) {
    ReadingLineSpacing.TIGHT -> ReaderLineHeight.Tight
    ReadingLineSpacing.NORMAL -> ReaderLineHeight.Normal
    ReadingLineSpacing.WIDE -> ReaderLineHeight.Wide
}

fun ReadingStyle.toReaderType(): ReaderType = ReaderType(
    size = fontStep.toReaderFontSize(),
    lineHeight = lineSpacing.toReaderLineHeight()
)
