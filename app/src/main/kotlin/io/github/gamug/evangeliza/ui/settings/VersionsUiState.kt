package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.versions.InstalledVersion

/**
 * What S-18 shows. [activeCode] is the version being read; [loadingCode] is the one being
 * switched to, and [showSpinner] turns on once the switch has taken longer than a moment.
 * [listFailed] is true when the stored versions could not be read; [dialog] is the open
 * New Testament question, if any.
 */
data class VersionsUiState(
    val versions: List<InstalledVersion> = emptyList(),
    val activeCode: String? = null,
    val loadingCode: String? = null,
    val showSpinner: Boolean = false,
    val listFailed: Boolean = false,
    val dialog: NewTestamentDialog? = null
)

/**
 * The question before switching to the version [code], which holds only the New Testament;
 * [moves] is true when the saved reading place would move to another chapter.
 */
data class NewTestamentDialog(val code: String, val moves: Boolean)

/** A one-time message of S-18. */
sealed interface VersionNotice {
    /** The version called [name] is now the one to read. */
    data class Switched(val name: String) : VersionNotice

    /** The switch failed and the previous version stays active. */
    data object Failed : VersionNotice
}
