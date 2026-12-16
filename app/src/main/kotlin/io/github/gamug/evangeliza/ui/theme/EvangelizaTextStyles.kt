package io.github.gamug.evangeliza.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle

/** Text styles of docs/DESIGN.md "Typography". */
@Immutable
data class EvangelizaTextStyles(
    val titleLg: TextStyle,
    val title: TextStyle,
    val subtitle: TextStyle,
    val body: TextStyle,
    val bodySm: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val labelActive: TextStyle,
    val readTitle: TextStyle,
    val readQuote: TextStyle
)
