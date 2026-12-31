package io.github.gamug.evangeliza.ui.reader

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.formatPassageCopy
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.domain.reading.shortVersionName
import io.github.gamug.evangeliza.domain.warn
import io.github.gamug.evangeliza.ui.reader.menu.runsOf

private const val CLIP_LABEL = "Versículo"
private const val MIME_TEXT = "text/plain"
private const val TAG = "PassageSharing"
private const val RUN_GAP = " … "

// From Android 13 the system shows its own confirmation when the clipboard changes.
private const val SYSTEM_CONFIRMS_FROM = Build.VERSION_CODES.TIRAMISU

/** What Copiar and Compartir do with the words of the selection. */
internal class SelectionHandlers(
    val onCopy: (SelectedText) -> Unit,
    val onShare: (SelectedText) -> Unit,
    /** Opens the verse menu on the selected words; null where the toolbar has no Más button. */
    val onMore: (() -> Unit)? = null,
    /** Sends the selected words to Buscar; null where the toolbar has no Buscar button. */
    val onSearch: ((SelectedText) -> Unit)? = null
)

/** Puts [text] on the clipboard as plain text, under the clip [label]. */
suspend fun Clipboard.copyPassage(text: String, label: String = CLIP_LABEL) {
    setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
}

/**
 * Opens the share sheet with [text]. False, after a log entry, when no app can show it.
 */
fun Context.sharePassage(text: String, logger: AppLogger): Boolean {
    val send = Intent(Intent.ACTION_SEND).setType(MIME_TEXT).putExtra(Intent.EXTRA_TEXT, text)
    return try {
        startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        logger.warn(TAG, "no app can share a passage", error = e)
        false
    }
}

/** True when the app must confirm a copy itself: Android 13 and later do it. */
internal fun showsCopiedNotice(sdk: Int): Boolean = sdk < SYSTEM_CONFIRMS_FROM

/** The two lines of a copied or shared [picked]: its words, then the reference with the version. */
internal fun passageText(chapter: Chapter, picked: SelectedText): String = formatPassageCopy(
    body = picked.text,
    reference = passageReference(
        chapter.book.name,
        chapter.number,
        listOf(picked.firstVerse..picked.lastVerse)
    ),
    shortVersion = shortVersionName(chapter.version)
)

/**
 * The two lines of copied or shared tapped [verses]: the texts verbatim, one space inside a run
 * and " … " between runs, then the reference with the version.
 */
internal fun versesText(chapter: Chapter, verses: Set<Int>): String {
    val texts = chapter.verses.associate { it.id.verse to it.text }
    val runs = runsOf(verses)
    val body = runs.joinToString(RUN_GAP) { run -> run.mapNotNull { texts[it] }.joinToString(" ") }
    return formatPassageCopy(
        body = body,
        reference = passageReference(chapter.book.name, chapter.number, runs),
        shortVersion = shortVersionName(chapter.version)
    )
}
