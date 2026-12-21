package io.github.gamug.evangeliza.ui.theme

enum class AppTheme {
    Light,
    Dark,
    Sepia;

    val isDark: Boolean get() = this == Dark

    companion object {
        val Default = Light
    }
}
