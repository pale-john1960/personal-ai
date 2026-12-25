package com.personalai.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "personal-ai.db")
                // Destructive migration is acceptable pre-1.0 (no released installs);
                // replace with explicit migrations before the first public release.
                .fallbackToDestructiveMigration()
                .build()
    }
}
