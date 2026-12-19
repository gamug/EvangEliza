package io.github.gamug.evangeliza.ui.charlar

private const val BYTES_PER_MEGABYTE = 1_000_000L
private const val HALF_MEGABYTE = 500_000L
private const val BYTES_PER_TENTH = 100_000L
private const val HALF_TENTH = 50_000L
private const val TENTHS_PER_MEGABYTE = 10L
private const val TEN_MEGABYTES_IN_TENTHS = 100L
private const val FULL_PERCENT = 100L

/** The size in whole megabytes (1 MB = 1,000,000 bytes), rounded to the nearest; "12" for 12,205,312 bytes. */
internal fun approxMegabytes(bytes: Long): String =
    ((bytes + HALF_MEGABYTE) / BYTES_PER_MEGABYTE).toString()

/** The size in megabytes with one decimal below 10 MB ("4,8") and whole above ("12"). */
internal fun megabytes(bytes: Long): String {
    val tenths = (bytes + HALF_TENTH) / BYTES_PER_TENTH
    return if (tenths >= TEN_MEGABYTES_IN_TENTHS) {
        approxMegabytes(bytes)
    } else {
        "${tenths / TENTHS_PER_MEGABYTE},${tenths % TENTHS_PER_MEGABYTE}"
    }
}

/** The whole percent done, rounded down; 100 only when everything is done. */
internal fun percent(done: Long, total: Long): Int =
    if (total <= 0) 0 else (done * FULL_PERCENT / total).coerceIn(0L, FULL_PERCENT).toInt()
