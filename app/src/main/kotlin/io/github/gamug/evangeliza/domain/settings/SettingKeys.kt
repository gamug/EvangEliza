package io.github.gamug.evangeliza.domain.settings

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
}
