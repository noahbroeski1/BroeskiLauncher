package com.broeski.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.NotificationStats
import com.broeski.launcher.data.model.PinnedShortcutEntity
import com.broeski.launcher.data.model.WidgetItemEntity
import com.broeski.launcher.data.model.WidgetStackEntity

@Database(
    entities = [
        AppPolicy::class,
        PinnedShortcutEntity::class,
        NotificationStats::class,
        WidgetStackEntity::class,
        WidgetItemEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(PolicyTypeConverters::class, WidgetTypeConverters::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appPolicyDao(): AppPolicyDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao
    abstract fun notificationStatsDao(): NotificationStatsDao
    abstract fun widgetStackDao(): WidgetStackDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `NotificationStats` (
                        `packageName` TEXT NOT NULL,
                        `channelId` TEXT NOT NULL,
                        `promoCount` INTEGER NOT NULL,
                        `importantCount` INTEGER NOT NULL,
                        `lastSeenTimestamp` INTEGER NOT NULL,
                        `dismissedUntilTimestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`, `channelId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `widget_stacks` (
                        `stackId` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `displayTarget` TEXT NOT NULL,
                        `heightDp` INTEGER NOT NULL,
                        PRIMARY KEY(`stackId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `widget_items` (
                        `appWidgetId` INTEGER NOT NULL,
                        `stackId` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`appWidgetId`),
                        FOREIGN KEY(`stackId`) REFERENCES `widget_stacks`(`stackId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_widget_items_stackId` ON `widget_items` (`stackId`)",
                )
            }
        }
    }
}
