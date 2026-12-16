package io.github.gamug.evangeliza.ui.themesample

import io.github.gamug.evangeliza.ui.theme.AppTheme
import io.github.gamug.evangeliza.ui.theme.ReaderFontSize
import io.github.gamug.evangeliza.ui.theme.ReaderLineHeight

data class SampleSelection(
    val theme: AppTheme,
    val size: ReaderFontSize,
    val lineHeight: ReaderLineHeight
)
