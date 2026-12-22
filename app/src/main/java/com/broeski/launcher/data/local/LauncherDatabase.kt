package com.broeski.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.DrawerAppOrderEntity
import com.broeski.launcher.data.model.DrawerFolder
import com.broeski.launcher.data.model.DrawerFolderAppCrossRef
import com.broeski.launcher.data.model.HomeFolderEntity
import com.broeski.launcher.data.model.HomeFolderItemEntity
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
        HomeFolderEntity::class,
        HomeFolderItemEntity::class,
        DrawerFolder::class,
        DrawerFolderAppCrossRef::class,
        DrawerAppOrderEntity::class,
    ],
    version = 9,
    exportSchema = false,
)
@TypeConverters(PolicyTypeConverters::class, WidgetTypeConverters::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun appPolicyDao(): AppPolicyDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao
    abstract fun notificationStatsDao(): NotificationStatsDao
    abstract fun widgetStackDao(): WidgetStackDao
    abstract fun homeGridDao(): HomeGridDao
    abstract fun homeFolderDao(): HomeFolderDao
    abstract fun drawerDao(): DrawerDao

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

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `drawer_folders` (
                        `folderId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `iconOverride` TEXT,
                        `isExpanded` INTEGER NOT NULL,
                        PRIMARY KEY(`folderId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `drawer_folder_apps` (
                        `folderId` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        PRIMARY KEY(`folderId`, `packageName`),
                        FOREIGN KEY(`folderId`) REFERENCES `drawer_folders`(`folderId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_drawer_folder_apps_folderId` ON `drawer_folder_apps` (`folderId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_drawer_folder_apps_packageName` ON `drawer_folder_apps` (`packageName`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `drawer_app_orders` (
                        `packageName` TEXT NOT NULL,
                        `customOrderIndex` INTEGER NOT NULL,
                        PRIMARY KEY(`packageName`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `app_policies` ADD COLUMN `difficulty` TEXT NOT NULL DEFAULT 'EASY'",
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `home_grid_items_new` (
                        `id` TEXT NOT NULL,
                        `pageId` TEXT NOT NULL,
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
                    """
                    INSERT INTO `home_grid_items_new` (
                        `id`,
                        `pageId`,
                        `itemType`,
                        `packageOrStackId`,
                        `cellX`,
                        `cellY`,
                        `spanX`,
                        `spanY`,
                        `displayTarget`
                    )
                    SELECT
                        `id`,
                        CASE
                            WHEN `pageIndex` <= 0 THEN 'main_hub'
                            ELSE 'legacy_page_' || `pageIndex`
                        END,
                        `itemType`,
                        `packageOrStackId`,
                        `cellX`,
                        `cellY`,
                        `spanX`,
                        `spanY`,
                        `displayTarget`
                    FROM `home_grid_items`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `home_grid_items`")
                db.execSQL("ALTER TABLE `home_grid_items_new` RENAME TO `home_grid_items`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_home_grid_items_pageId` ON `home_grid_items` (`pageId`)",
                )

                db.execSQL(
                    "ALTER TABLE `widget_stacks` ADD COLUMN `pageId` TEXT NOT NULL DEFAULT 'main_hub'",
                )
                db.execSQL(
                    """
                    UPDATE `widget_stacks`
                    SET `pageId` = CASE
                        WHEN `pageIndex` <= 0 THEN 'main_hub'
                        ELSE 'legacy_page_' || `pageIndex`
                    END
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `home_folders` (
                        `folderId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        PRIMARY KEY(`folderId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `home_folder_items` (
                        `folderId` TEXT NOT NULL,
                        `packageOrKey` TEXT NOT NULL,
                        `isShortcut` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`folderId`, `packageOrKey`),
                        FOREIGN KEY(`folderId`) REFERENCES `home_folders`(`folderId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_home_folder_items_folderId` ON `home_folder_items` (`folderId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_home_folder_items_packageOrKey` ON `home_folder_items` (`packageOrKey`)",
                )
            }
        }
    }
}
