package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.graphics.Color
import java.io.File

/** Reads the approved tables of docs/DESIGN.md. The unit-test working directory is app/. */
object DesignDoc {
    data class ContrastRow(
        val theme: String,
        val foreground: String,
        val foregroundHex: String,
        val background: String,
        val backgroundHex: String,
        val ratio: Double,
        val target: Double
    )

    private val lines: List<String> by lazy {
        val file = File(System.getProperty("user.dir"), "../docs/DESIGN.md")
        check(file.isFile) { "Design document not found: ${file.absolutePath}" }
        file.readLines()
    }

    /** Theme name to (css token name to hex), including --page. */
    fun colorTokens(): Map<String, Map<String, String>> {
        val rows = tableAfter("### Color tokens")
        return listOf("light", "dark", "sepia").withIndex().associate { (index, theme) ->
            theme to rows.associate { it[0] to it[index + 1] }
        }
    }

    fun contrastRows(): List<ContrastRow> = tableAfter("### Contrast").map { cells ->
        val (fgName, fgHex) = cells[1].split(" ")
        val (bgName, bgHex) = cells[2].split(" ")
        ContrastRow(
            theme = cells[0],
            foreground = fgName,
            foregroundHex = fgHex,
            background = bgName,
            backgroundHex = bgHex,
            ratio = cells[3].toDouble(),
            target = cells[4].toDouble()
        )
    }

    /** Font size in sp to the computed line heights at 1.3, 1.5 and 1.7. */
    fun lineHeights(): Map<Int, List<Double>> = tableAfter("Reader font-size steps")
        .associate { cells -> cells[0].toInt() to cells.drop(1).map(String::toDouble) }

    fun cssHexToColor(css: String): Color {
        val digits = css.removePrefix("#")
        val argb = when (digits.length) {
            6 -> "ff$digits"
            8 -> digits.takeLast(2) + digits.dropLast(2)
            else -> error("Not a CSS hex color: $css")
        }
        return Color(argb.toLong(radix = 16).toInt())
    }

    private fun tableAfter(headingPrefix: String): List<List<String>> {
        val start = lines.indexOfFirst { it.startsWith(headingPrefix) }
        check(start >= 0) { "Heading not found in DESIGN.md: $headingPrefix" }
        return lines.drop(start + 1)
            .dropWhile { !it.startsWith("|") }
            .takeWhile { it.startsWith("|") }
            .drop(2)
            .map { row -> row.trim().trim('|').split("|").map(String::trim) }
    }
}
