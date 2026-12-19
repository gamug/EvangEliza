package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NAME = "Reina Valera 1909"
private const val TOTAL = 1_000L

private val OFFER = DownloadCard.Offer(NAME, TOTAL)

private fun downloading(percent: Long) =
    DownloadCard.Downloading(NAME, percent * TOTAL / 100, TOTAL)

class DownloadCardTest {
    @Test
    fun everyStateMapsToItsCard() {
        assertNull(DownloadState.NotDownloadable.toCard(NAME, null))
        assertEquals(OFFER, DownloadState.Idle(TOTAL).toCard(NAME, null))
        assertEquals(
            DownloadCard.Downloading(NAME, 400, TOTAL),
            DownloadState.Downloading(400, TOTAL).toCard(NAME, null)
        )
        assertEquals(
            DownloadCard.Paused(NAME, 400, TOTAL),
            DownloadState.Paused(400, TOTAL).toCard(NAME, null)
        )
        assertEquals(DownloadCard.Verifying(NAME), DownloadState.Verifying.toCard(NAME, null))
    }

    @Test
    fun installedIsDoneOnlyWhenACardWasShownBefore() {
        assertNull(DownloadState.Installed.toCard(NAME, null))
        assertEquals(
            DownloadCard.Done(NAME),
            DownloadState.Installed.toCard(NAME, DownloadCard.Verifying(NAME))
        )
    }

    @Test
    fun everyInterruptReasonMapsToItsProblem() {
        val expected = mapOf(
            InterruptReason.CONNECTION_LOST to DownloadProblem.CONNECTION_LOST,
            InterruptReason.APP_CLOSED to DownloadProblem.APP_CLOSED
        )
        InterruptReason.entries.forEach { reason ->
            assertEquals(
                DownloadCard.Problem(NAME, expected.getValue(reason)),
                DownloadState.Interrupted(reason, 1, TOTAL).toCard(NAME, null)
            )
        }
    }

    @Test
    fun everyFailureReasonMapsToItsProblem() {
        val expected = mapOf(
            FailureReason.SERVER to DownloadProblem.SERVER,
            FailureReason.STORAGE_FULL to DownloadProblem.STORAGE_FULL,
            FailureReason.CHECK_FAILED to DownloadProblem.CHECK_FAILED,
            FailureReason.UNKNOWN to DownloadProblem.UNKNOWN
        )
        FailureReason.entries.forEach { reason ->
            assertEquals(
                DownloadCard.Problem(NAME, expected.getValue(reason)),
                DownloadState.Failed(reason).toCard(NAME, null)
            )
        }
    }

    @Test
    fun onlyTheInterruptionsCanBeResumed() {
        assertEquals(
            setOf(DownloadProblem.CONNECTION_LOST, DownloadProblem.APP_CLOSED),
            DownloadProblem.entries.filter { it.resumable }.toSet()
        )
    }

    @Test
    fun aCardThatAppearsIsNotAnnounced() {
        assertNull(announcementFor(null, downloading(percent = 50)))
        assertNull(announcementFor(null, DownloadCard.Problem(NAME, DownloadProblem.APP_CLOSED)))
        assertNull(announcementFor(null, OFFER))
    }

    @Test
    fun startingADownloadIsAnnounced() {
        assertEquals(
            DownloadAnnouncement.Started,
            announcementFor(OFFER, downloading(percent = 0))
        )
        assertEquals(
            DownloadAnnouncement.Started,
            announcementFor(DownloadCard.Paused(NAME, 100, TOTAL), downloading(percent = 10))
        )
    }

    @Test
    fun theProgressIsAnnouncedAtEachQuarterOnce() {
        assertEquals(
            DownloadAnnouncement.Percent(25),
            announcementFor(downloading(24), downloading(25))
        )
        assertEquals(
            DownloadAnnouncement.Percent(50),
            announcementFor(downloading(49), downloading(50))
        )
        assertEquals(
            DownloadAnnouncement.Percent(75),
            announcementFor(downloading(74), downloading(75))
        )
        assertNull(announcementFor(downloading(25), downloading(30)))
        assertNull(announcementFor(downloading(75), downloading(99)))
        assertNull(announcementFor(downloading(99), downloading(100)))
    }

    @Test
    fun aJumpOverSeveralQuartersAnnouncesTheHighest() {
        assertEquals(
            DownloadAnnouncement.Percent(75),
            announcementFor(downloading(10), downloading(80))
        )
    }

    @Test
    fun pausingCheckingAndFinishingAreAnnounced() {
        val paused = DownloadCard.Paused(NAME, 400, TOTAL)
        assertEquals(DownloadAnnouncement.Paused, announcementFor(downloading(40), paused))
        assertNull(announcementFor(paused, DownloadCard.Paused(NAME, 500, TOTAL)))
        assertEquals(
            DownloadAnnouncement.Verifying,
            announcementFor(downloading(100), DownloadCard.Verifying(NAME))
        )
        assertEquals(
            DownloadAnnouncement.Done,
            announcementFor(DownloadCard.Verifying(NAME), DownloadCard.Done(NAME))
        )
    }

    @Test
    fun aProblemIsAnnouncedOnlyWhenItChanges() {
        val lost = DownloadCard.Problem(NAME, DownloadProblem.CONNECTION_LOST)
        assertEquals(
            DownloadAnnouncement.Problem(DownloadProblem.CONNECTION_LOST),
            announcementFor(downloading(40), lost)
        )
        assertNull(announcementFor(lost, lost))
        assertEquals(
            DownloadAnnouncement.Problem(DownloadProblem.SERVER),
            announcementFor(lost, DownloadCard.Problem(NAME, DownloadProblem.SERVER))
        )
    }

    @Test
    fun theOfferAfterCancelAndAMissingCardAreNotAnnounced() {
        assertNull(announcementFor(downloading(40), OFFER))
        assertNull(announcementFor(downloading(40), null))
    }
}
