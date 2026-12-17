package io.github.gamug.evangeliza.domain.bible

private const val FIRST_BOOK = 1
private const val FIRST_NEW_TESTAMENT_BOOK = 40
private const val LAST_BOOK = 66

/** Domain layer: how much of the Bible a version holds, with the stored code (adr-016). */
enum class Coverage(val code: String, val books: IntRange) {
    FULL("full", FIRST_BOOK..LAST_BOOK),
    NEW_TESTAMENT("new_testament", FIRST_NEW_TESTAMENT_BOOK..LAST_BOOK)
}

/** Domain layer: a version the app ships; [code] is the CSV file name without its extension. */
data class BundledVersion(
    val code: String,
    val name: String,
    /** The name used in a copied passage (docs/DESIGN.md, Formato de Copiar versículo, V-3). */
    val shortName: String,
    val coverage: Coverage
)

/** Domain layer: the catalog of versions (docs/PRODUCT.md), in the order they are imported. */
object BundledVersions {
    val all: List<BundledVersion> = listOf(
        BundledVersion("rvg_2004", "Reina Valera Gómez 2004", "RVG 2004", Coverage.FULL),
        BundledVersion("rv_1909", "Reina Valera 1909", "RV 1909", Coverage.FULL),
        BundledVersion("rv_1858", "Reina Valera 1858", "RV 1858", Coverage.NEW_TESTAMENT)
    )

    /** The short name of the version with [code], or null when the code is not bundled. */
    fun shortNameOf(code: String): String? = all.firstOrNull { it.code == code }?.shortName
}
