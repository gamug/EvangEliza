package io.github.gamug.evangeliza.domain.settings

/** The colour theme of the reading (AC-FR004-01). */
enum class ReadingTheme(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SEPIA("sepia")
}

/** The seven font-size steps of the reading, in sp (AC-FR004-02). */
enum class ReadingFontStep(val sp: Int) {
    SP14(sp = 14),
    SP16(sp = 16),
    SP18(sp = 18),
    SP19(sp = 19),
    SP22(sp = 22),
    SP26(sp = 26),
    SP30(sp = 30);

    /** The place of this step among all of them, from 1. */
    val position: Int get() = ordinal + 1

    /** The next smaller step; null at the smallest. */
    fun smaller(): ReadingFontStep? = entries.getOrNull(ordinal - 1)

    /** The next larger step; null at the largest. */
    fun larger(): ReadingFontStep? = entries.getOrNull(ordinal + 1)

    companion object {
        val Default = SP19
        val COUNT = entries.size
    }
}

/** The space between lines of the reading. */
enum class ReadingLineSpacing(val code: String) {
    TIGHT("tight"),
    NORMAL("normal"),
    WIDE("wide")
}

/** How the reading looks; a field the store does not know keeps its default. */
data class ReadingStyle(
    val theme: ReadingTheme = ReadingTheme.LIGHT,
    val fontStep: ReadingFontStep = ReadingFontStep.Default,
    val lineSpacing: ReadingLineSpacing = ReadingLineSpacing.NORMAL
) {
    companion object {
        val Default = ReadingStyle()
    }
}
