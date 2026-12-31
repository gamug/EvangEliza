package io.github.gamug.evangeliza.data.db

import android.content.Context
import androidx.room.Room

/** Builds the database. No destructive fallback is configured, so a missing migration fails. */
object DatabaseFactory {
    private const val FILE_NAME = "evangeliza.db"

    fun build(context: Context): EvangelizaDatabase = Room
        .databaseBuilder(context, EvangelizaDatabase::class.java, FILE_NAME)
        .addMigrations(Migration1To2, Migration2To3)
        .build()

    fun inMemory(context: Context): EvangelizaDatabase = Room
        .inMemoryDatabaseBuilder(context, EvangelizaDatabase::class.java)
        .addMigrations(Migration1To2, Migration2To3)
        .build()
}
