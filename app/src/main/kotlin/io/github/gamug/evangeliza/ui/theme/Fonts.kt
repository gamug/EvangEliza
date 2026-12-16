package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.R

/** Source Serif 4 variable font (SIL OFL 1.1, assets/licenses), the reading face. */
val sourceSerif4: FontFamily = FontFamily(
    sourceSerifFont(weight = FontWeight.Normal),
    sourceSerifFont(weight = FontWeight.SemiBold)
)

/** UnifrakturCook Bold (SIL OFL 1.1, assets/licenses), the decorative initial. */
val unifrakturCook: FontFamily = FontFamily(
    Font(resId = R.font.unifraktur_cook_bold, weight = FontWeight.Bold)
)

private fun sourceSerifFont(weight: FontWeight) = Font(
    resId = R.font.source_serif_4,
    weight = weight,
    variationSettings = FontVariation.Settings(weight, FontStyle.Normal)
)
