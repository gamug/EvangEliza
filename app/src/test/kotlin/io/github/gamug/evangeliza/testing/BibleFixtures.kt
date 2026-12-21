package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.bible.BibleSource
import io.github.gamug.evangeliza.domain.bible.BundledAsset
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.security.MessageDigest

/** Test helper: invented verse text that must never appear in a log. */
const val VERSE_MARKER = "Frase inventada"

/** Test helper: an invented license line that must never appear in a log. */
const val LICENSE_MARKER = "Licencia inventada"

/** Test helper: a CSV file with [versesPerBook] invented verses in chapter 1 of each book. */
fun bibleCsv(books: IntRange, versesPerBook: Int = 1): ByteArray {
    val text = StringBuilder("\"Biblia de prueba\"\n\n\n\"$LICENSE_MARKER\"\n\n")
    text.append("\"Verse ID\",\"Book Name\",\"Book Number\",Chapter,Verse,Text\n")
    var id = 0
    for (book in books) {
        for (verse in 1..versesPerBook) {
            id++
            text.append("$id,\"Libro $book\",$book,1,$verse,\"$VERSE_MARKER $id de María.\"\n")
        }
    }
    return text.toString().toByteArray()
}

/** Test helper: the manifest entry that the build would write for [content]. */
fun assetOf(content: ByteArray): BundledAsset {
    val digest = MessageDigest.getInstance("SHA-256").digest(content)
    return BundledAsset(content.size.toLong(), digest.joinToString("") { "%02x".format(it) })
}

/** Test helper: bundled files held in memory. [declared] replaces the computed manifest entries. */
class FakeBibleSource(
    private val files: Map<String, ByteArray>,
    private val declared: Map<String, BundledAsset> = emptyMap()
) : BibleSource {
    override fun manifest(): Map<String, BundledAsset> =
        files.mapValues { (code, content) -> declared[code] ?: assetOf(content) }

    override fun open(code: String): InputStream = ByteArrayInputStream(files.getValue(code))
}
