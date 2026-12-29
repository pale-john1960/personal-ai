package com.personalai.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ModelEntity::class,
        PersonaEntity::class,
        ChatEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        ScenarioEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun modelDao(): ModelDao
    abstract fun personaDao(): PersonaDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun scenarioDao(): ScenarioDao

    companion object {
        /** v3 → v4: per-companion scenario prompt override + reply language,
         *  per-message image attachments, and the custom scenarios table. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE personas ADD COLUMN scenarioPromptOverride TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE personas ADD COLUMN responseLanguage TEXT NOT NULL DEFAULT 'USER'")
                db.execSQL("ALTER TABLE messages ADD COLUMN imagePaths TEXT DEFAULT NULL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS scenarios (" +
                        "id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, " +
                        "tagline TEXT NOT NULL, framingPrompt TEXT NOT NULL, " +
                        "openingLine TEXT, createdAt INTEGER NOT NULL)",
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "personal-ai.db")
                .addMigrations(MIGRATION_3_4)
                // Destructive fallback only for pre-v3 debug installs.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
