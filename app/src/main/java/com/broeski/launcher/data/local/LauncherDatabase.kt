package com.broeski.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.PinnedShortcutEntity

@Database(
    entities = [AppPolicy::class, PinnedShortcutEntity::class],
    version = 2,
    exportSchema = false,
)
@TypeConverters(PolicyTypeConverters::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appPolicyDao(): AppPolicyDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao

    companion object {
        const val DATABASE_NAME = "broeski_launcher.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pinned_shortcuts` (
                        `shortcutKey` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `shortcutId` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `activityComponent` TEXT,
                        `userSerialNumber` INTEGER NOT NULL,
                        `iconPng` BLOB,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`shortcutKey`)
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
