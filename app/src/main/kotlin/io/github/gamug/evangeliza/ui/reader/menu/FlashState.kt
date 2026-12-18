package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.gamug.evangeliza.ui.reader.VerseFlash
import kotlinx.coroutines.delay

private const val FLASH_MILLIS = 200

/** The verse that flashes after the list of bookmarks and notes opened it, and how bright it is. */
internal class FlashState {
    private var verse by mutableStateOf<Int?>(null)
    private val alpha = Animatable(1f)

    /** The flash to draw now; null when none runs. */
    fun current(): VerseFlash? = verse?.let { VerseFlash(it) { alpha.value } }

    /**
     * Flashes [number] for 200 ms: it fades out, or with [animated] false it just holds that long.
     */
    suspend fun run(number: Int, animated: Boolean) {
        alpha.snapTo(1f)
        verse = number
        try {
            if (animated) alpha.animateTo(0f, tween(FLASH_MILLIS)) else delay(FLASH_MILLIS.toLong())
        } finally {
            verse = null
        }
    }
}
