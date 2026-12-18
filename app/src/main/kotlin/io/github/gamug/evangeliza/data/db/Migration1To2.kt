package io.github.gamug.evangeliza.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema v1 to v2 (adr-017): `note` and `highlight` are rebuilt for verse ranges and exact words.
 * Their rows are copied, never dropped; a v1 highlight becomes a whole-verse highlight. The CREATE
 * statements are the ones in the exported `2.json`.
 */
object Migration1To2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        migrateNotes(db)
        migrateHighlights(db)
    }

    private fun migrateNotes(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE note RENAME TO note_v1")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `note` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`first_verse_id` TEXT NOT NULL, `last_verse_id` TEXT NOT NULL, " +
                "`body` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_note_first_verse_id_last_verse_id` " +
                "ON `note` (`first_verse_id`, `last_verse_id`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_updated_at` ON `note` (`updated_at`)")
        db.execSQL(
            "INSERT INTO note(first_verse_id,last_verse_id,body,created_at,updated_at) " +
                "SELECT verse_id,verse_id,body,created_at,updated_at FROM note_v1"
        )
        db.execSQL("DROP TABLE note_v1")
    }

    private fun migrateHighlights(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE highlight RENAME TO highlight_v1")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `highlight` " +
                "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text_hash` TEXT, " +
                "`color` TEXT NOT NULL, `version_code` TEXT NOT NULL, " +
                "`first_verse_id` TEXT NOT NULL, `start_offset` INTEGER NOT NULL, " +
                "`last_verse_id` TEXT NOT NULL, `end_offset` INTEGER NOT NULL, " +
                "`note_id` INTEGER, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, FOREIGN KEY(`note_id`) REFERENCES `note`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_highlight_first_verse_id` " +
                "ON `highlight` (`first_verse_id`)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_highlight_note_id` " +
                "ON `highlight` (`note_id`)"
        )
        db.execSQL(
            "INSERT INTO highlight(version_code,first_verse_id,start_offset,last_verse_id," +
                "end_offset,text_hash,color,note_id,created_at,updated_at) " +
                "SELECT '',verse_id,0,verse_id,0,NULL,color,NULL,created_at,updated_at " +
                "FROM highlight_v1"
        )
        db.execSQL("DROP TABLE highlight_v1")
    }
}
