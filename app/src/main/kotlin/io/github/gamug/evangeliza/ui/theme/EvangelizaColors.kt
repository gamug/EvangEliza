package io.github.gamug.evangeliza.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Color tokens of docs/DESIGN.md "Color tokens", in the same order. */
@Immutable
data class EvangelizaColors(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val error: Color,
    val onError: Color,
    val success: Color,
    val warning: Color,
    val hlY: Color,
    val hlG: Color,
    val hlB: Color,
    val hlP: Color,
    val selection: Color,
    val inverseSurface: Color,
    val onInverse: Color,
    val scrim: Color
)

val lightColors = EvangelizaColors(
    bg = Color(color = 0xFFFBF7F0),
    surface = Color(color = 0xFFFFFDF8),
    ink = Color(color = 0xFF2A2220),
    muted = Color(color = 0xFF7A6C66),
    accent = Color(color = 0xFF7B1E2F),
    onAccent = Color(color = 0xFFFFF7EE),
    line = Color(color = 0xFFE8DFD2),
    error = Color(color = 0xFFB3261E),
    onError = Color(color = 0xFFFFF7EE),
    success = Color(color = 0xFF2E6B3A),
    warning = Color(color = 0xFF8A5A00),
    hlY = Color(color = 0xFFF7E7A1),
    hlG = Color(color = 0xFFCFE8C4),
    hlB = Color(color = 0xFFC9DEF2),
    hlP = Color(color = 0xFFF1CFE0),
    selection = Color(color = 0xFFE4D0CD),
    inverseSurface = Color(color = 0xFF2A2220),
    onInverse = Color(color = 0xFFFFF7EE),
    scrim = Color(color = 0x59140A05)
)

val darkColors = EvangelizaColors(
    bg = Color(color = 0xFF17120F),
    surface = Color(color = 0xFF211A16),
    ink = Color(color = 0xFFECE2D6),
    muted = Color(color = 0xFFA89A8E),
    accent = Color(color = 0xFFE08A97),
    onAccent = Color(color = 0xFF2A0D14),
    line = Color(color = 0xFF372C25),
    error = Color(color = 0xFFFFAB91),
    onError = Color(color = 0xFF2A0D14),
    success = Color(color = 0xFF9CCC9C),
    warning = Color(color = 0xFFE6C07A),
    hlY = Color(color = 0xFF403714),
    hlG = Color(color = 0xFF263B22),
    hlB = Color(color = 0xFF21384E),
    hlP = Color(color = 0xFF51293D),
    selection = Color(color = 0xFF3B2827),
    inverseSurface = Color(color = 0xFFECE2D6),
    onInverse = Color(color = 0xFF2A2220),
    scrim = Color(color = 0x99000000)
)

val sepiaColors = EvangelizaColors(
    bg = Color(color = 0xFFF1E4C8),
    surface = Color(color = 0xFFF7ECD4),
    ink = Color(color = 0xFF3B2D1E),
    muted = Color(color = 0xFF73624B),
    accent = Color(color = 0xFF7B1E2F),
    onAccent = Color(color = 0xFFFFF4E2),
    line = Color(color = 0xFFDCCAA4),
    error = Color(color = 0xFFB3261E),
    onError = Color(color = 0xFFFFF4E2),
    success = Color(color = 0xFF2E6B3A),
    warning = Color(color = 0xFF7A5000),
    hlY = Color(color = 0xFFECD37C),
    hlG = Color(color = 0xFFC3D9A6),
    hlB = Color(color = 0xFFB8CFDC),
    hlP = Color(color = 0xFFE3BFB8),
    selection = Color(color = 0xFFDCC0AC),
    inverseSurface = Color(color = 0xFF2A2220),
    onInverse = Color(color = 0xFFFFF7EE),
    scrim = Color(color = 0x59140A05)
)

fun colorsFor(theme: AppTheme): EvangelizaColors = when (theme) {
    AppTheme.Light -> lightColors
    AppTheme.Dark -> darkColors
    AppTheme.Sepia -> sepiaColors
}
