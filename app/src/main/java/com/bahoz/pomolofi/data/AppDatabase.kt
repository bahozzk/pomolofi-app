package com.bahoz.pomolofi.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SessionEntity::class],
    version = 3,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ],
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Create a temporary table with the new schema
                db.execSQL("""
                    CREATE TABLE sessions_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        tag TEXT,
                        timestamp INTEGER NOT NULL,
                        isSynced INTEGER NOT NULL
                    )
                """.trimIndent())

                // Copy data from the old table to the new one, converting minutes to seconds
                db.execSQL("""
                    INSERT INTO sessions_new (id, userId, durationSeconds, tag, timestamp, isSynced)
                    SELECT id, userId, durationMinutes * 60, tag, timestamp, isSynced FROM sessions
                """.trimIndent())

                // Drop the old table
                db.execSQL("DROP TABLE sessions")

                // Rename the new table to the original name
                db.execSQL("ALTER TABLE sessions_new RENAME TO sessions")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pomolofi_database"
                )
                .addMigrations(MIGRATION_2_3)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
