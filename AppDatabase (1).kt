package com.pyqbymanvi.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuestionEntity::class,
        SyncStagingHashEntity::class,
        TranslationCacheEntity::class,
        TestAttemptEntity::class,
        AttemptAnswerEntity::class,
        BookmarkEntity::class,
        MistakeEntity::class,
        FlaggedQuestionEntity::class,
        DailyActivityEntity::class,
        SyncLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun translationCacheDao(): TranslationCacheDao
    abstract fun testAttemptDao(): TestAttemptDao
    abstract fun attemptAnswerDao(): AttemptAnswerDao
    abstract fun userLibraryDao(): UserLibraryDao
    abstract fun syncLogDao(): SyncLogDao

    companion object {
        const val DB_NAME = "pyq_by_manvi.db"

        /**
         * Explicit non-destructive migrations list.
         * Never use fallbackToDestructiveMigration() so user history, bookmarks,
         * mistakes, streaks, and flagged questions are always preserved across updates.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            // Future migrations (1 -> 2, etc.) will be registered here safely.
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    // Reserved non-destructive migration scaffold
                }
            }
        )

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
