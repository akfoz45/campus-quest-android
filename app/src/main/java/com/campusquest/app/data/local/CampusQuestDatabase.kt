package com.campusquest.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GameSessionEntity::class,
        TaskProgressEntity::class,
        ClueEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class CampusQuestDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        private const val DATABASE_NAME = "campus_quest.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_sessions_active_lookup` " +
                        "ON `game_sessions` (`scenarioId`, `isCompleted`, `startedAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_sessions_started_at` " +
                        "ON `game_sessions` (`startedAtMillis`)"
                )
            }
        }

        @Volatile
        private var instance: CampusQuestDatabase? = null

        fun getInstance(context: Context): CampusQuestDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CampusQuestDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
