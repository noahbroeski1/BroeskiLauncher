package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class WidgetDisplayTarget(val displayName: String) {
    COMPACT_COVER("Cover Only"),
    EXPANDED_INNER("Inner Only"),
    BOTH("Both"),
    ;

    fun matchesLayout(isExpandedLayout: Boolean): Boolean = when (this) {
        COMPACT_COVER -> !isExpandedLayout
        EXPANDED_INNER -> isExpandedLayout
        BOTH -> true
    }
}

@Entity(tableName = "widget_stacks")
data class WidgetStackEntity(
    @PrimaryKey val stackId: String,
    val pageIndex: Int = 0,
    val sortOrder: Int = 0,
    val displayTarget: WidgetDisplayTarget = WidgetDisplayTarget.BOTH,
    val heightDp: Int = DEFAULT_HEIGHT_DP,
    val pageId: String = LauncherTheme.MAIN_HUB_PAGE_ID,
) {
    companion object {
        const val DEFAULT_HEIGHT_DP = 180
        const val MIN_HEIGHT_DP = 110
        const val MAX_HEIGHT_DP = 420
    }
}

@Entity(
    tableName = "widget_items",
    foreignKeys = [
        ForeignKey(
            entity = WidgetStackEntity::class,
            parentColumns = ["stackId"],
            childColumns = ["stackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["stackId"])],
)
data class WidgetItemEntity(
    @PrimaryKey val appWidgetId: Int,
    val stackId: String,
    val sortOrder: Int = 0,
)

data class WidgetStackWithItems(
    @Embedded val stack: WidgetStackEntity,
    @Relation(
        parentColumn = "stackId",
        entityColumn = "stackId",
    )
    val items: List<WidgetItemEntity>,
)

@Immutable
data class WidgetStackItemUi(
    val appWidgetId: Int,
    val stackId: String,
    val sortOrder: Int,
    val label: String,
    val providerPackage: String?,
    val isConfigurable: Boolean,
    val isAvailable: Boolean,
)

@Immutable
data class WidgetStackUi(
    val stackId: String,
    val pageId: String,
    val sortOrder: Int,
    val displayTarget: WidgetDisplayTarget,
    val heightDp: Int,
    val items: List<WidgetStackItemUi>,
)
