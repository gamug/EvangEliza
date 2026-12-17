package io.github.gamug.evangeliza.data.versions

import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.domain.versions.VersionRepository

/** Data layer: [VersionRepository] over Room. An unknown stored coverage is damaged data. */
class RoomVersionRepository(database: EvangelizaDatabase) : VersionRepository {
    private val dao = database.readingDao()

    override suspend fun installed(): List<InstalledVersion> = limitedQuery {
        dao.versionNotes().map { row ->
            val coverage = Coverage.entries.firstOrNull { it.code == row.coverage }
                ?: throw DomainException(ErrorCode.DATA_DAMAGED, "unknown coverage code")
            InstalledVersion(VersionInfo(row.code, row.name, coverage), row.licenseNote)
        }
    }
}
