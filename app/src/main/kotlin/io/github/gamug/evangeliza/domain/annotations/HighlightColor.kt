package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: the four highlight colors; [code] is the stored value. */
enum class HighlightColor(val code: String) {
    YELLOW("yellow"),
    GREEN("green"),
    BLUE("blue"),
    PINK("pink");

    companion object {
        fun fromCode(code: String): HighlightColor? = entries.firstOrNull { it.code == code }
    }
}
