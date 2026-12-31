package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.bible.BundledVersions
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.search.SearchLimits

/** Where the one-time "Tres pestañas" card (S-03) stands. */
enum class TabsCardState(val code: String) {
    PENDING("pending"),
    DISMISSED("dismissed")
}

/** What the store keeps about the "Antes de preguntar" notice (FR-014); no row means not seen. */
enum class AiNoticeRecord(val code: String) { SEEN("seen") }

/**
 * Every key of the settings store. Rows named `ai.user_key.*` hold encrypted API keys; they belong to
 * the key store (data/keys) and no key here may use that prefix.
 */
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

    /** The most results a search returns; a value outside [SearchLimits.RANGE] reads as absent. */
    val SearchMaxResultsKey = SettingKey<Int>(
        name = "search.max_results",
        encode = { it.toString() },
        decode = { stored -> stored.toIntOrNull()?.takeIf { it in SearchLimits.RANGE } }
    )

    /** The code of the version the reader shows; a code the catalog does not know reads as absent. */
    val ReadingVersionKey = SettingKey<String>(
        name = "reading.version",
        encode = { it },
        decode = { stored -> stored.takeIf { code -> BundledVersions.all.any { it.code == code } } }
    )

    /** The AI provider the Reader chose (FR-023); a code the table does not know reads as absent. */
    val AiProviderKey = SettingKey<ProviderPreset>(
        name = "ai.provider",
        encode = ProviderPreset::code,
        decode = ProviderPresets::byCode
    )

    /** Any other stored value reads as absent, so the notice shows again. */
    val AiNoticeKey = SettingKey<AiNoticeRecord>(
        name = "onboarding.ai_notice",
        encode = AiNoticeRecord::code,
        decode = { stored -> AiNoticeRecord.entries.firstOrNull { it.code == stored } }
    )

    /** "Guardar historial" (FR-035): `on` or `off`; no row, or any other value, means on. */
    val SaveHistoryKey = SettingKey<Boolean>(
        name = "chat.save_history",
        encode = { if (it) "on" else "off" },
        decode = { stored ->
            when (stored) {
                "on" -> true
                "off" -> false
                else -> null
            }
        }
    )
}
