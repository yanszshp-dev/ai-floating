package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalUserEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        ScanEntity::class,
        TranslationEntity::class,
        ClipboardEntryEntity::class,
        QuickNoteEntity::class,
        CalculationHistoryEntity::class,
        DocumentCacheEntity::class,
        PinnedAppEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun localUserDao(): LocalUserDao
    abstract fun chatDao(): ChatDao
    abstract fun scanDao(): ScanDao
    abstract fun translationDao(): TranslationDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun quickNoteDao(): QuickNoteDao
    abstract fun calculatorDao(): CalculatorDao
    abstract fun documentDao(): DocumentDao
    abstract fun pinnedAppDao(): PinnedAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "floating_bubble_ai_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
