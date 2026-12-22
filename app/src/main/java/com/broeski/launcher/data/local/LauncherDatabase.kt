package com.broeski.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.HomeGridItem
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
        HomeGridItem::class,
    ],
    version = 5,
    exportSchema = false,
)
@TypeConverters(PolicyTypeConverters::class, WidgetTypeConverters::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appPolicyDao(): AppPolicyDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao
    abstract fun notificationStatsDao(): NotificationStatsDao
    abstract fun widgetStackDao(): WidgetStackDao
    abstract fun homeGridDao(): HomeGridDao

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

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `home_grid_items` (
                        `id` TEXT NOT NULL,
                        `pageIndex` INTEGER NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `packageOrStackId` TEXT NOT NULL,
                        `cellX` INTEGER NOT NULL,
                        `cellY` INTEGER NOT NULL,
                        `spanX` INTEGER NOT NULL,
                        `spanY` INTEGER NOT NULL,
                        `displayTarget` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_home_grid_items_pageIndex` ON `home_grid_items` (`pageIndex`)",
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `home_grid_items` (
                        `id`,
                        `pageIndex`,
                        `itemType`,
                        `packageOrStackId`,
                        `cellX`,
                        `cellY`,
                        `spanX`,
                        `spanY`,
                        `displayTarget`
                    )
                    SELECT
                        'stack_' || `stackId`,
                        `pageIndex`,
                        'WIDGET_STACK',
                        `stackId`,
                        0,
                        `sortOrder` * 2,
                        4,
                        CASE
                            WHEN `heightDp` >= 320 THEN 4
                            WHEN `heightDp` >= 230 THEN 3
                            WHEN `heightDp` >= 140 THEN 2
                            ELSE 1
                        END,
                        `displayTarget`
                    FROM `widget_stacks`
                    """.trimIndent(),
                )
            }
        }
    }
}
