package io.github.gamug.evangeliza.ui.navigation

/** Navigation route strings. */
object Routes {
    const val LEER = "leer"
    const val LEER_READER = "leer/reader"
    const val LEER_PICKER = "leer/picker"
    const val LEER_READING = "leer/lectura"
    const val CHARLAR = "charlar"

    /** A graph: the root list of Ajustes and its sub-screens. */
    const val AJUSTES = "ajustes"
    const val AJUSTES_ROOT = "ajustes/root"
    const val AJUSTES_READING = "ajustes/lectura"
    const val AJUSTES_VERSIONS = "ajustes/versiones"
    const val AJUSTES_PRIVACY = "ajustes/privacidad"

    /**
     * The AI settings. [AJUSTES_AI_PATTERN] adds two optional arguments: "key rejected" shows the
     * banner, and "from Charlar" names the back button after the chat; they live in the route, so
     * a tab change that saves and restores the screen keeps them.
     */
    const val AJUSTES_AI = "ajustes/ia"
    const val AJUSTES_AI_REJECTED_ARG = "keyRejected"
    const val AJUSTES_AI_CHARLAR_ARG = "fromCharlar"
    const val AJUSTES_AI_PATTERN =
        "$AJUSTES_AI?$AJUSTES_AI_REJECTED_ARG={$AJUSTES_AI_REJECTED_ARG}" +
            "&$AJUSTES_AI_CHARLAR_ARG={$AJUSTES_AI_CHARLAR_ARG}"

    fun ajustesAi(keyRejected: Boolean = false, fromCharlar: Boolean = false) =
        "$AJUSTES_AI?$AJUSTES_AI_REJECTED_ARG=$keyRejected&$AJUSTES_AI_CHARLAR_ARG=$fromCharlar"
}
