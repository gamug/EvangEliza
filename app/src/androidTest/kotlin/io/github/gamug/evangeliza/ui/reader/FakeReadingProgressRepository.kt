package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgressRepository
import io.github.gamug.evangeliza.domain.reading.ReadingVisit

/** Test helper: position and history held in memory, whose reads and writes can be made to fail. */
class FakeReadingProgressRepository : ReadingProgressRepository {
    var position: ReadingPlace? = null
    var failReads = false
    var failWrites = false

    /** Every visit passed to [record], in order, failed calls excluded. */
    val recorded = mutableListOf<ReadingVisit>()

    private val visits = mutableListOf<ReadingVisit>()

    override suspend fun lastPosition(): ReadingPlace? {
        if (failReads) throw DomainException(ErrorCode.STORAGE, "read failed")
        return position
    }

    override suspend fun record(visit: ReadingVisit, historyLimit: Int) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "write failed")
        recorded.add(visit)
        position = visit.place
        visits.removeAll { it.place.ref == visit.place.ref }
        visits.add(0, visit)
        while (visits.size > historyLimit) visits.removeAt(visits.lastIndex)
    }

    override suspend fun history(limit: Int): List<ReadingVisit> {
        if (failReads) throw DomainException(ErrorCode.STORAGE, "read failed")
        return visits.take(limit)
    }
}
