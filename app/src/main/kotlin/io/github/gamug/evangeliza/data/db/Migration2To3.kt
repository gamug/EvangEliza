package io.github.gamug.evangeliza.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema v2 to v3 (adr-025): saved chats keep their mode, and each reply its Bible version and
 * whether it was cut. Only columns are added; no table is rebuilt and no row is lost. The defaults
 * are the ones the entities declare, so that Room's schema check passes after the migration.
 */
object Migration2To3 : Migration(startVersion = 2, endVersion = 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `conversation` ADD COLUMN `mode` TEXT NOT NULL DEFAULT 'buscar'")
        db.execSQL("ALTER TABLE `message` ADD COLUMN `version_code` TEXT")
        db.execSQL("ALTER TABLE `message` ADD COLUMN `truncated` INTEGER NOT NULL DEFAULT 0")
    }
}
