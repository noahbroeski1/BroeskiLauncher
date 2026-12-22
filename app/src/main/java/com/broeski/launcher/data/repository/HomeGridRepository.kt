package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.WidgetDisplayTarget
import kotlinx.coroutines.flow.Flow

interface HomeGridRepository {
    fun observeGridItems(): Flow<List<HomeGridItem>>

    suspend fun addAppOrShortcut(
        packageOrKey: String,
        isShortcut: Boolean,
        pageId: String,
        preferredCellX: Int? = null,
        preferredCellY: Int? = null,
        columns: Int = 4,
        baseRows: Int = 5,
        displayTarget: WidgetDisplayTarget = WidgetDisplayTarget.BOTH,
    ): HomeGridItem

    suspend fun addSingleWidget(
        appWidgetId: Int,
        pageId: String,
        preferredCellX: Int? = null,
        preferredCellY: Int? = null,
        spanX: Int = 2,
        spanY: Int = 2,
        columns: Int = 4,
        baseRows: Int = 5,
        displayTarget: WidgetDisplayTarget = WidgetDisplayTarget.BOTH,
    ): HomeGridItem

    suspend fun promoteWidgetToStack(
        gridItemId: String,
        newAppWidgetId: Int,
    ): String?

    suspend fun addWidgetToStack(
        stackId: String,
        pageId: String,
        displayTarget: WidgetDisplayTarget,
        appWidgetId: Int,
        spanX: Int = 2,
        spanY: Int = 2,
        columns: Int = 4,
        baseRows: Int = 5,
    ): String

    suspend fun updateItemGeometry(
        id: String,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
    )

    suspend fun moveItem(
        id: String,
        targetPageId: String,
        cellX: Int,
        cellY: Int,
    )

    suspend fun swapItems(
        firstId: String,
        secondId: String,
    )

    suspend fun moveItemToPage(
        id: String,
        targetPageId: String,
        columns: Int = 4,
        baseRows: Int = 5,
    )

    suspend fun remapPageId(oldPageId: String, newPageId: String)

    suspend fun removeItemsForPage(pageId: String)

    suspend fun updateItemDisplayTarget(
        id: String,
        displayTarget: WidgetDisplayTarget,
    )

    suspend fun removeGridItem(id: String)

    suspend fun removeWidgetFromStack(
        stackId: String,
        appWidgetId: Int,
    )

    suspend fun deleteStack(stackId: String)

    suspend fun removeItemsForKey(packageOrKey: String)
}
