package io.github.gamug.evangeliza.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val labelStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.04.em
)

val evangelizaTextStyles = EvangelizaTextStyles(
    titleLg = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold
    ),
    title = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    subtitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    body = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySm = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    caption = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    label = labelStyle,
    labelActive = labelStyle.copy(fontWeight = FontWeight.Bold),
    readTitle = TextStyle(
        fontFamily = sourceSerif4,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold
    ),
    readQuote = TextStyle(
        fontFamily = sourceSerif4,
        fontSize = 17.sp,
        lineHeight = 1.5.em,
        fontWeight = FontWeight.Normal
    )
)

/** Display and headline roles keep the Material defaults; the design has no such token. */
fun EvangelizaTextStyles.toMaterialTypography(): Typography = Typography(
    titleLarge = titleLg,
    titleMedium = title,
    titleSmall = subtitle,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = bodySm,
    labelLarge = body,
    labelMedium = caption,
    labelSmall = label
)
