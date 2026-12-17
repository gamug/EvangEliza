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

/** Schema v1 (adr-016). Every later change is a numbered migration; data is never wiped. */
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
    version = 1,
    exportSchema = true
)
abstract class EvangelizaDatabase : RoomDatabase() {
    abstract fun bibleDao(): BibleDao

    abstract fun readingDao(): ReadingDao

    abstract fun readingProgressDao(): ReadingProgressDao

    abstract fun settingDao(): SettingDao
}
