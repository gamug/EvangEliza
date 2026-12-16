package io.github.gamug.evangeliza.ui.themesample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.ReaderFontSize
import io.github.gamug.evangeliza.ui.theme.ReaderLineHeight
import io.github.gamug.evangeliza.ui.theme.initialStyle
import io.github.gamug.evangeliza.ui.theme.readerBodyStyle
import io.github.gamug.evangeliza.ui.theme.unifrakturCook
import io.github.gamug.evangeliza.ui.theme.verseNumberStyle

private const val FIRST_VERSE = 1
private const val SECOND_VERSE = 2
private const val THIRD_VERSE = 3

@Composable
fun ThemeSampleContent(size: ReaderFontSize, lineHeight: ReaderLineHeight) {
    ReadingSample(size, lineHeight)
    HighlightedVerses(size, lineHeight)
    QuoteAndCoverage(size, lineHeight)
    TypeRamp()
    Swatches()
    StatusSamples()
}

@Composable
private fun ReadingSample(size: ReaderFontSize, lineHeight: ReaderLineHeight) {
    val colors = EvangelizaTheme.colors
    val body = readerBodyStyle(size, lineHeight).copy(color = colors.ink)
    val first = VERSE_1_TEXT
    Column {
        Text(
            text = stringResource(R.string.theme_sample_genesis),
            style = EvangelizaTheme.textStyles.readTitle.copy(color = colors.ink)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(space = 4.dp)) {
            Text(text = first.take(1), style = initialStyle(size).copy(color = colors.accent))
            Text(
                text = verses(size, FIRST_VERSE to first.drop(1)),
                style = body,
                modifier = Modifier.weight(weight = 1f)
            )
        }
        Text(
            text = verses(
                size,
                SECOND_VERSE to VERSE_2_TEXT,
                THIRD_VERSE to VERSE_3_TEXT
            ),
            style = body
        )
    }
}

@Composable
private fun verses(size: ReaderFontSize, vararg verses: Pair<Int, String>): AnnotatedString {
    val number = verseNumberStyle(size).toSpanStyle().copy(color = EvangelizaTheme.colors.accent)
    return buildAnnotatedString {
        verses.forEach { (verse, text) ->
            withStyle(number) { append("$verse ") }
            append("$text ")
        }
    }
}

@Composable
private fun HighlightedVerses(size: ReaderFontSize, lineHeight: ReaderLineHeight) {
    val colors = EvangelizaTheme.colors
    val text = verses(size, THIRD_VERSE to VERSE_3_TEXT)
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        listOf(colors.hlY, colors.hlG, colors.hlB, colors.hlP, colors.selection).forEach { fill ->
            Text(
                text = text,
                style = readerBodyStyle(size, lineHeight).copy(color = colors.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = fill)
                    .padding(all = 4.dp)
            )
        }
    }
}

@Composable
private fun QuoteAndCoverage(size: ReaderFontSize, lineHeight: ReaderLineHeight) {
    val ink = EvangelizaTheme.colors.ink
    val coverage = stringResource(R.string.theme_sample_coverage)
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        Text(
            text = VERSE_4_TEXT,
            style = EvangelizaTheme.textStyles.readQuote.copy(color = ink),
            modifier = Modifier.padding(start = 16.dp)
        )
        Text(text = coverage, style = readerBodyStyle(size, lineHeight).copy(color = ink))
        Text(
            text = coverage,
            style = TextStyle(
                color = ink,
                fontFamily = unifrakturCook,
                fontWeight = FontWeight.Bold,
                fontSize = size.fontSize
            )
        )
    }
}

@Composable
private fun TypeRamp() {
    val styles = EvangelizaTheme.textStyles
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        listOf(
            "title-lg" to styles.titleLg,
            "title" to styles.title,
            "subtitle" to styles.subtitle,
            "body" to styles.body,
            "body-sm" to styles.bodySm,
            "caption" to styles.caption,
            "label" to styles.label,
            "label-active" to styles.labelActive,
            "read-title" to styles.readTitle,
            "read-quote" to styles.readQuote
        ).forEach { (name, style) -> Text(text = name, style = style) }
    }
}

@Composable
private fun Swatches() {
    val colors = EvangelizaTheme.colors
    val tokens = listOf(
        "bg" to colors.bg,
        "surface" to colors.surface,
        "ink" to colors.ink,
        "muted" to colors.muted,
        "accent" to colors.accent,
        "on-accent" to colors.onAccent,
        "line" to colors.line,
        "error" to colors.error,
        "on-error" to colors.onError,
        "success" to colors.success,
        "warning" to colors.warning,
        "hl-y" to colors.hlY,
        "hl-g" to colors.hlG,
        "hl-b" to colors.hlB,
        "hl-p" to colors.hlP,
        "selection" to colors.selection,
        "inverse-surface" to colors.inverseSurface,
        "on-inverse" to colors.onInverse,
        "scrim" to colors.scrim
    )
    Column(modifier = Modifier.background(color = colors.surface)) {
        tokens.chunked(size = 2).forEach { pair ->
            Row {
                pair.forEach { (name, color) ->
                    Row(
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(all = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(size = 24.dp)
                                .background(color = color)
                        )
                        Text(text = name, color = colors.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusSamples() {
    val colors = EvangelizaTheme.colors
    val row = Modifier
        .fillMaxWidth()
        .padding(all = 8.dp)
    Column {
        Box(modifier = Modifier.background(color = colors.inverseSurface)) {
            Text(text = "inverse", color = colors.onInverse, modifier = row)
        }
        Column(modifier = Modifier.background(color = colors.surface)) {
            Text(text = "error", color = colors.error, modifier = row)
            Text(text = "success", color = colors.success, modifier = row)
            Text(text = "warning", color = colors.warning, modifier = row)
        }
        Box(modifier = Modifier.background(color = colors.surface)) {
            Text(
                text = "scrim",
                color = colors.ink,
                modifier = Modifier
                    .background(color = colors.scrim)
                    .then(row)
            )
        }
    }
}
