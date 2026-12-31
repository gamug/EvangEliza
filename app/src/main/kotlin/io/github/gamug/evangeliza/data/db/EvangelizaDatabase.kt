package io.github.gamug.evangeliza.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.BookmarkEntity
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.HighlightEntity
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity
import io.github.gamug.evangeliza.data.db.entities.NoteEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingPositionEntity
import io.github.gamug.evangeliza.data.db.entities.SettingEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity

/**
 * Schema v3 (adr-016, adr-017, adr-025). Every later change is a numbered migration; data is never
 * wiped.
 */
@Database(
    entities = [
        BibleVersionEntity::class,
        BibleBookEntity::class,
        VerseEntity::class,
        SettingEntity::class,
        ReadingPositionEntity::class,
        ReadingHistoryEntity::class,
        BookmarkEntity::class,
        HighlightEntity::class,
        NoteEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        MessageVerseEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class EvangelizaDatabase : RoomDatabase() {
    abstract fun bibleDao(): BibleDao

    abstract fun readingDao(): ReadingDao

    abstract fun readingProgressDao(): ReadingProgressDao

    abstract fun settingDao(): SettingDao

    abstract fun bookmarkDao(): BookmarkDao

    abstract fun highlightDao(): HighlightDao

    abstract fun noteDao(): NoteDao

    abstract fun chatDao(): ChatDao

    abstract fun chatReadDao(): ChatReadDao
}
