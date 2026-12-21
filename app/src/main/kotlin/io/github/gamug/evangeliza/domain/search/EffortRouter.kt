package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.domain.reading.VersionInfo

/** Domain layer: what a mode answers for a query. */
sealed interface EffortAnswer {
    data class Buscar(val result: BuscarResult) : EffortAnswer

    /** The mode needs the AI provider, which is not available yet; nothing was sent or searched. */
    data class Unavailable(val mode: EffortMode) : EffortAnswer
}

/** Domain layer: sends a query to the mode the user chose. */
fun interface EffortRouting {
    suspend fun route(mode: EffortMode, query: String, version: VersionInfo): EffortAnswer
}

/** Domain layer (FR-049): Buscar runs on the device; the AI modes answer [EffortAnswer.Unavailable] for now. */
class EffortRouter(private val buscar: SearchBuscar) : EffortRouting {
    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo
    ): EffortAnswer = when (mode) {
        EffortMode.BUSCAR -> EffortAnswer.Buscar(buscar(query, version))

        EffortMode.BUSCAR_EN_DETALLE, EffortMode.PENSAMIENTO_PROFUNDO -> EffortAnswer.Unavailable(
            mode
        )
    }
}
