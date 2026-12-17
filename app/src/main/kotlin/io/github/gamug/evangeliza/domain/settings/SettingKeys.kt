package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.bible.BundledVersions

/** Where the one-time "Cuatro pestañas" card (S-03) stands. */
enum class TabsCardState(val code: String) {
    PENDING("pending"),
    DISMISSED("dismissed")
}

/** Every key of the settings store. */
object SettingKeys {
    val TabsCard = SettingKey<TabsCardState>(
        name = "onboarding.tabs_card",
        encode = TabsCardState::code,
        decode = { stored -> TabsCardState.entries.firstOrNull { it.code == stored } }
    )

    val ReadingThemeKey = SettingKey<ReadingTheme>(
        name = "reading.theme",
        encode = ReadingTheme::code,
        decode = { stored -> ReadingTheme.entries.firstOrNull { it.code == stored } }
    )

    val ReadingFontSizeKey = SettingKey<ReadingFontStep>(
        name = "reading.font_size",
        encode = { it.sp.toString() },
        decode = { stored -> ReadingFontStep.entries.firstOrNull { it.sp.toString() == stored } }
    )

    val ReadingLineSpacingKey = SettingKey<ReadingLineSpacing>(
        name = "reading.line_spacing",
        encode = ReadingLineSpacing::code,
        decode = { stored -> ReadingLineSpacing.entries.firstOrNull { it.code == stored } }
    )

    /** The code of the version the reader shows; a code the catalog does not know reads as absent. */
    val ReadingVersionKey = SettingKey<String>(
        name = "reading.version",
        encode = { it },
        decode = { stored -> stored.takeIf { code -> BundledVersions.all.any { it.code == code } } }
    )
}
