package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class HomeGridItemType {
    APP,
    SHORTCUT,
    WIDGET,
    WIDGET_STACK,
    HOME_FOLDER,
}

@Entity(
    tableName = "home_grid_items",
    indices = [Index(value = ["pageId"])],
)
data class HomeGridItem(
    @PrimaryKey val id: String,
    val pageId: String = LauncherTheme.MAIN_HUB_PAGE_ID,
    val itemType: HomeGridItemType,
    val packageOrStackId: String,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val displayTarget: WidgetDisplayTarget = WidgetDisplayTarget.BOTH,
)

@Entity(tableName = "home_folders")
data class HomeFolderEntity(
    @PrimaryKey val folderId: String,
    val name: String = "Folder",
)

@Entity(
    tableName = "home_folder_items",
    primaryKeys = ["folderId", "packageOrKey"],
    foreignKeys = [
        ForeignKey(
            entity = HomeFolderEntity::class,
            parentColumns = ["folderId"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["packageOrKey"]),
    ],
)
data class HomeFolderItemEntity(
    val folderId: String,
    val packageOrKey: String,
    val isShortcut: Boolean = false,
    val sortOrder: Int = 0,
)

data class HomeFolderWithItems(
    @Embedded val folder: HomeFolderEntity,
    @Relation(
        parentColumn = "folderId",
        entityColumn = "folderId",
    )
    val items: List<HomeFolderItemEntity>,
)

@Immutable
data class HomeFolderItemUi(
    val packageOrKey: String,
    val isShortcut: Boolean,
    val sortOrder: Int,
    val app: AppInfo,
)

@Immutable
data class HomeFolderUi(
    val folderId: String,
    val name: String,
    val items: List<HomeFolderItemUi>,
)

@Immutable
data class HomeGridSpec(
    val columns: Int,
    val rows: Int,
) {
    companion object {
        fun forPage(
            isMainHub: Boolean,
            isWideLayout: Boolean,
            density: HomeGridDensity = HomeGridDensity.COMFORTABLE,
        ): HomeGridSpec = HomeGridSpec(
            columns = if (isWideLayout) density.expandedColumns else density.compactColumns,
            rows = if (isMainHub) density.mainHubRows else density.secondaryRows,
        )
    }
}

@Immutable
data class HomeGridItemUi(
    val id: String,
    val pageId: String,
    val itemType: HomeGridItemType,
    val packageOrStackId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    val displayTarget: WidgetDisplayTarget,
    val app: AppInfo? = null,
    val widgetStack: WidgetStackUi? = null,
    val singleWidget: WidgetStackItemUi? = null,
    val homeFolder: HomeFolderUi? = null,
)
