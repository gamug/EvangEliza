package io.github.gamug.evangeliza.domain.provider

/** Domain layer: the API format a provider speaks; each one has its own adapter (adr-007). */
enum class AdapterKind { OPENAI_COMPATIBLE, ANTHROPIC }

/** Domain layer: what the app sets when the Reader picks a provider; [code] is stable. */
data class ProviderPreset(
    val code: String,
    val adapter: AdapterKind,
    /** The full address requests are sent to. */
    val url: String,
    val model: String
)

/** Domain layer (FR-023): the only table of URLs and models, approved in TASK-092. */
object ProviderPresets {
    /** The same provider as DEFAULT_LLM_PROVIDER in .env.example. */
    private const val DEFAULT_CODE = "deepseek"

    val all: List<ProviderPreset> = listOf(
        ProviderPreset(
            "deepseek",
            AdapterKind.OPENAI_COMPATIBLE,
            "https://api.deepseek.com/chat/completions",
            "deepseek-flash"
        ),
        ProviderPreset(
            "openai",
            AdapterKind.OPENAI_COMPATIBLE,
            "https://api.openai.com/v1/chat/completions",
            "gpt-6-luna"
        ),
        ProviderPreset(
            "gemini",
            AdapterKind.OPENAI_COMPATIBLE,
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            "gemini-3.8-flash"
        ),
        ProviderPreset(
            "anthropic",
            AdapterKind.ANTHROPIC,
            "https://api.anthropic.com/v1/messages",
            "claude-haiku-5-5"
        )
    )

    val default: ProviderPreset = all.first { it.code == DEFAULT_CODE }

    /** The preset with [code], or null when the code is not in the table. */
    fun byCode(code: String): ProviderPreset? = all.firstOrNull { it.code == code }
}
