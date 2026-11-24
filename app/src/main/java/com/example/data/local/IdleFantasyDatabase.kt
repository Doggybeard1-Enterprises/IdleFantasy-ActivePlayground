package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QueuedSessionEntity::class,
        PlayerProfileEntity::class,
        SkillProgressEntity::class,
        InventoryItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IdleFantasyDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        /**
         * Explicit Room migration upgrading legacy static-timestamp sessions to support
         * Active Assist burst progress, bonus drop rolls, and resource/food preservation.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN bonusProgressMs INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN bonusActionsCompleted INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN bonusDropRolls INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN assistCombo INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN preservedIngredientsCount INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE queued_sessions ADD COLUMN foodSavedCount INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile
        private var INSTANCE: IdleFantasyDatabase? = null

        fun getInstance(context: Context): IdleFantasyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IdleFantasyDatabase::class.java,
                    "idle_fantasy.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
