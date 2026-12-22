package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class HomeGridItemType {
    APP,
    SHORTCUT,
    WIDGET,
    WIDGET_STACK,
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

@Immutable
data class HomeGridSpec(
    val columns: Int,
    val rows: Int,
) {
    companion object {
        fun forPage(
            isMainHub: Boolean,
            isWideLayout: Boolean,
        ): HomeGridSpec = HomeGridSpec(
            columns = if (isWideLayout) 6 else 4,
            rows = if (isMainHub) 5 else 6,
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
)
