package com.broeski.launcher.data.repository

import com.broeski.launcher.data.local.HomeGridDao
import com.broeski.launcher.data.local.WidgetStackDao
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.di.IoDispatcher
import com.broeski.launcher.system.LauncherWidgetHost
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

@Singleton
class RoomHomeGridRepository @Inject constructor(
    private val homeGridDao: HomeGridDao,
    private val widgetStackDao: WidgetStackDao,
    private val widgetStackRepository: WidgetStackRepository,
    private val launcherWidgetHost: LauncherWidgetHost,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : HomeGridRepository {

    override fun observeGridItems(): Flow<List<HomeGridItem>> =
        homeGridDao.observeAllGridItems().flowOn(ioDispatcher)

    override suspend fun addAppOrShortcut(
        packageOrKey: String,
        isShortcut: Boolean,
        pageId: String,
        preferredCellX: Int?,
        preferredCellY: Int?,
        columns: Int,
        baseRows: Int,
        displayTarget: WidgetDisplayTarget,
    ): HomeGridItem = withContext(ioDispatcher) {
        val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
        val existingItems = homeGridDao.getItemsForPage(safePageId)
        val (cellX, cellY) = if (preferredCellX != null && preferredCellY != null) {
            HomeGridLayoutEngine.findNearestFreeCell(
                items = existingItems,
                ignoreId = null,
                targetX = preferredCellX,
                targetY = preferredCellY,
                spanX = 1,
                spanY = 1,
                columns = columns,
                baseRows = baseRows,
            )
        } else {
            HomeGridLayoutEngine.findNextFreeCell(
                items = existingItems,
                spanX = 1,
                spanY = 1,
                columns = columns,
                baseRows = baseRows,
            )
        }
        val item = HomeGridItem(
            id = "app_${UUID.randomUUID()}",
            pageId = safePageId,
            itemType = if (isShortcut) HomeGridItemType.SHORTCUT else HomeGridItemType.APP,
            packageOrStackId = packageOrKey,
            cellX = cellX,
            cellY = cellY,
            spanX = 1,
            spanY = 1,
            displayTarget = displayTarget,
        )
        homeGridDao.upsertItem(item)
        item
    }

    override suspend fun addSingleWidget(
        appWidgetId: Int,
        pageId: String,
        preferredCellX: Int?,
        preferredCellY: Int?,
        spanX: Int,
        spanY: Int,
        columns: Int,
        baseRows: Int,
        displayTarget: WidgetDisplayTarget,
    ): HomeGridItem = withContext(ioDispatcher) {
        val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
        val safeSpanX = spanX.coerceIn(1, columns.coerceAtLeast(1))
        val safeSpanY = spanY.coerceAtLeast(1)
        val existingItems = homeGridDao.getItemsForPage(safePageId)
        val (cellX, cellY) = if (preferredCellX != null && preferredCellY != null) {
            HomeGridLayoutEngine.findNearestFreeCell(
                items = existingItems,
                ignoreId = null,
                targetX = preferredCellX,
                targetY = preferredCellY,
                spanX = safeSpanX,
                spanY = safeSpanY,
                columns = columns,
                baseRows = baseRows,
            )
        } else {
            HomeGridLayoutEngine.findNextFreeCell(
                items = existingItems,
                spanX = safeSpanX,
                spanY = safeSpanY,
                columns = columns,
                baseRows = baseRows,
            )
        }
        val item = HomeGridItem(
            id = "widget_$appWidgetId",
            pageId = safePageId,
            itemType = HomeGridItemType.WIDGET,
            packageOrStackId = appWidgetId.toString(),
            cellX = cellX,
            cellY = cellY,
            spanX = safeSpanX,
            spanY = safeSpanY,
            displayTarget = displayTarget,
        )
        homeGridDao.upsertItem(item)
        item
    }

    override suspend fun promoteWidgetToStack(
        gridItemId: String,
        newAppWidgetId: Int,
    ): String? = withContext(ioDispatcher) {
        val existing = homeGridDao.getItemById(gridItemId) ?: return@withContext null
        if (existing.itemType != HomeGridItemType.WIDGET) return@withContext null
        val originalWidgetId = existing.packageOrStackId.toIntOrNull() ?: return@withContext null

        val newStackId = widgetStackRepository.addWidgetToStack(
            stackId = null,
            pageId = existing.pageId,
            displayTarget = existing.displayTarget,
            appWidgetId = originalWidgetId,
        )
        widgetStackRepository.addWidgetToStack(
            stackId = newStackId,
            pageId = existing.pageId,
            displayTarget = existing.displayTarget,
            appWidgetId = newAppWidgetId,
        )
        homeGridDao.upsertItem(
            existing.copy(
                itemType = HomeGridItemType.WIDGET_STACK,
                packageOrStackId = newStackId,
            ),
        )
        newStackId
    }

    override suspend fun addWidgetToStack(
        stackId: String,
        pageId: String,
        displayTarget: WidgetDisplayTarget,
        appWidgetId: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        baseRows: Int,
    ): String = withContext(ioDispatcher) {
        val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
        val resolvedStackId = widgetStackRepository.addWidgetToStack(
            stackId = stackId,
            pageId = safePageId,
            displayTarget = displayTarget,
            appWidgetId = appWidgetId,
        )
        val existingGridItem = homeGridDao.getItemByStackId(resolvedStackId)
        if (existingGridItem == null) {
            val safeSpanX = spanX.coerceIn(1, columns.coerceAtLeast(1))
            val safeSpanY = spanY.coerceAtLeast(1)
            val pageItems = homeGridDao.getItemsForPage(safePageId)
            val (cellX, cellY) = HomeGridLayoutEngine.findNextFreeCell(
                items = pageItems,
                spanX = safeSpanX,
                spanY = safeSpanY,
                columns = columns,
                baseRows = baseRows,
            )
            homeGridDao.upsertItem(
                HomeGridItem(
                    id = "stack_$resolvedStackId",
                    pageId = safePageId,
                    itemType = HomeGridItemType.WIDGET_STACK,
                    packageOrStackId = resolvedStackId,
                    cellX = cellX,
                    cellY = cellY,
                    spanX = safeSpanX,
                    spanY = safeSpanY,
                    displayTarget = displayTarget,
                ),
            )
        }
        resolvedStackId
    }

    override suspend fun updateItemGeometry(
        id: String,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
    ) {
        withContext(ioDispatcher) {
            homeGridDao.updateGeometry(
                id = id,
                cellX = cellX.coerceAtLeast(0),
                cellY = cellY.coerceAtLeast(0),
                spanX = spanX.coerceAtLeast(1),
                spanY = spanY.coerceAtLeast(1),
            )
        }
    }

    override suspend fun moveItem(
        id: String,
        targetPageId: String,
        cellX: Int,
        cellY: Int,
    ) {
        withContext(ioDispatcher) {
            val existing = homeGridDao.getItemById(id) ?: return@withContext
            val safePageId = targetPageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
            homeGridDao.updatePageAndPosition(
                id = id,
                pageId = safePageId,
                cellX = cellX.coerceAtLeast(0),
                cellY = cellY.coerceAtLeast(0),
            )
            if (existing.itemType == HomeGridItemType.WIDGET_STACK && existing.pageId != safePageId) {
                widgetStackRepository.updateStackPageId(existing.packageOrStackId, safePageId)
            }
        }
    }

    override suspend fun swapItems(
        firstId: String,
        secondId: String,
    ) {
        withContext(ioDispatcher) {
            if (firstId == secondId) return@withContext
            val first = homeGridDao.getItemById(firstId) ?: return@withContext
            val second = homeGridDao.getItemById(secondId) ?: return@withContext
            homeGridDao.updatePageAndPosition(
                id = first.id,
                pageId = second.pageId,
                cellX = second.cellX.coerceAtLeast(0),
                cellY = second.cellY.coerceAtLeast(0),
            )
            homeGridDao.updatePageAndPosition(
                id = second.id,
                pageId = first.pageId,
                cellX = first.cellX.coerceAtLeast(0),
                cellY = first.cellY.coerceAtLeast(0),
            )
            if (first.pageId != second.pageId) {
                if (first.itemType == HomeGridItemType.WIDGET_STACK) {
                    widgetStackRepository.updateStackPageId(first.packageOrStackId, second.pageId)
                }
                if (second.itemType == HomeGridItemType.WIDGET_STACK) {
                    widgetStackRepository.updateStackPageId(second.packageOrStackId, first.pageId)
                }
            }
        }
    }

    override suspend fun moveItemToPage(
        id: String,
        targetPageId: String,
        columns: Int,
        baseRows: Int,
    ) {
        withContext(ioDispatcher) {
            val existing = homeGridDao.getItemById(id) ?: return@withContext
            val safePageId = targetPageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
            if (existing.pageId == safePageId) return@withContext
            val pageItems = homeGridDao.getItemsForPage(safePageId)
            val (cellX, cellY) = HomeGridLayoutEngine.findNextFreeCell(
                items = pageItems,
                spanX = existing.spanX,
                spanY = existing.spanY,
                columns = columns,
                baseRows = baseRows,
            )
            homeGridDao.updatePageAndPosition(
                id = id,
                pageId = safePageId,
                cellX = cellX,
                cellY = cellY,
            )
            if (existing.itemType == HomeGridItemType.WIDGET_STACK) {
                widgetStackRepository.updateStackPageId(existing.packageOrStackId, safePageId)
            }
        }
    }

    override suspend fun remapPageId(oldPageId: String, newPageId: String) {
        withContext(ioDispatcher) {
            if (oldPageId == newPageId) return@withContext
            homeGridDao.remapPageId(oldPageId, newPageId)
            widgetStackRepository.remapPageId(oldPageId, newPageId)
        }
    }

    override suspend fun removeItemsForPage(pageId: String) {
        withContext(ioDispatcher) {
            val items = homeGridDao.getItemsForPage(pageId)
            for (item in items) {
                removeGridItem(item.id)
            }
        }
    }

    override suspend fun updateItemDisplayTarget(
        id: String,
        displayTarget: WidgetDisplayTarget,
    ) {
        withContext(ioDispatcher) {
            val existing = homeGridDao.getItemById(id) ?: return@withContext
            homeGridDao.updateDisplayTarget(id, displayTarget)
            if (existing.itemType == HomeGridItemType.WIDGET_STACK) {
                widgetStackRepository.updateStackDisplayTarget(
                    existing.packageOrStackId,
                    displayTarget,
                )
            }
        }
    }

    override suspend fun removeGridItem(id: String) {
        withContext(ioDispatcher) {
            val existing = homeGridDao.getItemById(id) ?: return@withContext
            when (existing.itemType) {
                HomeGridItemType.WIDGET -> {
                    existing.packageOrStackId.toIntOrNull()?.let { appWidgetId ->
                        launcherWidgetHost.deleteAppWidgetId(appWidgetId)
                    }
                }

                HomeGridItemType.WIDGET_STACK -> {
                    widgetStackRepository.deleteStack(existing.packageOrStackId)
                }

                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> Unit
            }
            homeGridDao.deleteItemById(id)
        }
    }

    override suspend fun removeWidgetFromStack(
        stackId: String,
        appWidgetId: Int,
    ) {
        withContext(ioDispatcher) {
            widgetStackRepository.removeWidget(stackId, appWidgetId)
            val remaining = widgetStackDao.getWidgetIdsForStack(stackId)
            if (remaining.isEmpty()) {
                homeGridDao.deleteByPackageOrStackId(stackId)
            }
        }
    }

    override suspend fun deleteStack(stackId: String) {
        withContext(ioDispatcher) {
            widgetStackRepository.deleteStack(stackId)
            homeGridDao.deleteByPackageOrStackId(stackId)
        }
    }

    override suspend fun removeItemsForKey(packageOrKey: String) {
        withContext(ioDispatcher) {
            homeGridDao.deleteByPackageOrStackId(packageOrKey)
        }
    }
}
