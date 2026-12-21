package io.github.gamug.evangeliza.data.search.semantic

import android.os.StatFs
import java.io.File

/** Data layer: the bytes an app can still write under [directory], which must exist. */
internal fun availableBytes(directory: File): Long = StatFs(directory.path).availableBytes
