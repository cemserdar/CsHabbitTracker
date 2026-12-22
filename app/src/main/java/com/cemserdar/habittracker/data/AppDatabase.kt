package com.cemserdar.habittracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Habit::class, HabitLog::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN icon TEXT NOT NULL DEFAULT 'star'")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderMinutes INTEGER")
            }
        }

        // Earlier versions left a habit's logs behind when it was deleted.
        private val removeOrphanedLogs = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM habit_logs WHERE habitId NOT IN (SELECT id FROM habits)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "habit_database"
                )
                .addMigrations(MIGRATION_2_3)
                // Only version 1 may be wiped. A missing migration must fail instead of erasing records.
                .fallbackToDestructiveMigrationFrom(1)
                .addCallback(removeOrphanedLogs)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
