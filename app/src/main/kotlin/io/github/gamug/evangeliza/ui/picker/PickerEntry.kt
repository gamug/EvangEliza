package io.github.gamug.evangeliza.ui.picker

import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.PassageAvailability
import io.github.gamug.evangeliza.domain.reading.VersionInfo

/** What the picker opens on: the version and place being read, and why it was opened. */
data class PickerEntry(
    val version: VersionInfo,
    val current: ChapterRef,
    val notAvailable: NotAvailable? = null
)

/** A requested passage that [PickerEntry.version] does not hold (S-05). */
data class NotAvailable(val availability: PassageAvailability, val currentLabel: String)
