package com.broeski.launcher.data.repository

import androidx.room.withTransaction
import com.broeski.launcher.data.local.HomeFolderDao
import com.broeski.launcher.data.local.HomeGridDao
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.local.WidgetStackDao
import com.broeski.launcher.data.model.HomeFolderEntity
import com.broeski.launcher.data.model.HomeFolderItemEntity
import com.broeski.launcher.data.model.HomeFolderWithItems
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
    private val launcherDatabase: LauncherDatabase,
    private val homeGridDao: HomeGridDao,
    private val homeFolderDao: HomeFolderDao,
    private val widgetStackDao: WidgetStackDao,
    private val widgetStackRepository: WidgetStackRepository,
    private val launcherWidgetHost: LauncherWidgetHost,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : HomeGridRepository {

    override fun observeGridItems(): Flow<List<HomeGridItem>> =
        homeGridDao.observeAllGridItems().flowOn(ioDispatcher)

    override fun observeHomeFolders(): Flow<List<HomeFolderWithItems>> =
        homeFolderDao.observeHomeFoldersWithItems().flowOn(ioDispatcher)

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
        val safeCols = columns.coerceAtLeast(1)
        val safeRows = baseRows.coerceAtLeast(1)
        val existingItems = homeGridDao.getItemsForPage(safePageId)
        val (cellX, cellY) = if (preferredCellX != null && preferredCellY != null) {
            HomeGridLayoutEngine.findNearestFreeCell(
                items = existingItems,
                ignoreId = null,
                targetX = preferredCellX,
                targetY = preferredCellY,
                spanX = 1,
                spanY = 1,
                columns = safeCols,
                baseRows = safeRows,
            )
        } else {
            HomeGridLayoutEngine.findNextFreeCell(
                items = existingItems,
                spanX = 1,
                spanY = 1,
                columns = safeCols,
                baseRows = safeRows,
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
        val safeCols = columns.coerceAtLeast(1)
        val safeRows = baseRows.coerceAtLeast(1)
        val safeSpanX = spanX.coerceIn(1, safeCols)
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
                columns = safeCols,
                baseRows = safeRows,
            )
        } else {
            HomeGridLayoutEngine.findNextFreeCell(
                items = existingItems,
                spanX = safeSpanX,
                spanY = safeSpanY,
                columns = safeCols,
                baseRows = safeRows,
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
        launcherDatabase.withTransaction {
            val existing = homeGridDao.getItemById(gridItemId) ?: return@withTransaction null
            if (existing.itemType != HomeGridItemType.WIDGET) return@withTransaction null
            val originalWidgetId = existing.packageOrStackId.toIntOrNull() ?: return@withTransaction null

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
        launcherDatabase.withTransaction {
            val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
            val safeCols = columns.coerceAtLeast(1)
            val safeRows = baseRows.coerceAtLeast(1)
            val resolvedStackId = widgetStackRepository.addWidgetToStack(
                stackId = stackId,
                pageId = safePageId,
                displayTarget = displayTarget,
                appWidgetId = appWidgetId,
            )
            val existingGridItem = homeGridDao.getItemByStackId(resolvedStackId)
            if (existingGridItem == null) {
                val safeSpanX = spanX.coerceIn(1, safeCols)
                val safeSpanY = spanY.coerceAtLeast(1)
                val pageItems = homeGridDao.getItemsForPage(safePageId)
                val (cellX, cellY) = HomeGridLayoutEngine.findNextFreeCell(
                    items = pageItems,
                    spanX = safeSpanX,
                    spanY = safeSpanY,
                    columns = safeCols,
                    baseRows = safeRows,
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
            launcherDatabase.withTransaction {
                val existing = homeGridDao.getItemById(id) ?: return@withTransaction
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
    }

    override suspend fun swapItems(
        firstId: String,
        secondId: String,
    ) {
        withContext(ioDispatcher) {
            if (firstId == secondId) return@withContext
            launcherDatabase.withTransaction {
                val first = homeGridDao.getItemById(firstId) ?: return@withTransaction
                val second = homeGridDao.getItemById(secondId) ?: return@withTransaction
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
    }

    override suspend fun moveItemToPage(
        id: String,
        targetPageId: String,
        columns: Int,
        baseRows: Int,
    ) {
        withContext(ioDispatcher) {
            launcherDatabase.withTransaction {
                val existing = homeGridDao.getItemById(id) ?: return@withTransaction
                val safePageId = targetPageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
                if (existing.pageId == safePageId) return@withTransaction
                val safeCols = columns.coerceAtLeast(1)
                val safeRows = baseRows.coerceAtLeast(1)
                val pageItems = homeGridDao.getItemsForPage(safePageId)
                val (cellX, cellY) = HomeGridLayoutEngine.findNextFreeCell(
                    items = pageItems,
                    spanX = existing.spanX,
                    spanY = existing.spanY,
                    columns = safeCols,
                    baseRows = safeRows,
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

                HomeGridItemType.HOME_FOLDER -> {
                    homeFolderDao.deleteFolder(existing.packageOrStackId)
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
            launcherDatabase.withTransaction {
                homeGridDao.deleteByPackageOrStackId(packageOrKey)
                val affectedFolders = homeFolderDao.getFolderIdsContainingKey(packageOrKey)
                homeFolderDao.deleteItemsByKey(packageOrKey)
                for (folderId in affectedFolders) {
                    reconcileFolderInTransaction(folderId)
                }
            }
        }
    }

    override suspend fun mergeItemsIntoFolder(
        draggedItemId: String,
        targetItemId: String,
        defaultName: String,
    ): String? = withContext(ioDispatcher) {
        if (draggedItemId == targetItemId) return@withContext null
        launcherDatabase.withTransaction {
            val dragged = homeGridDao.getItemById(draggedItemId) ?: return@withTransaction null
            val target = homeGridDao.getItemById(targetItemId) ?: return@withTransaction null

            val isDraggedMergeable =
                dragged.itemType == HomeGridItemType.APP || dragged.itemType == HomeGridItemType.SHORTCUT
            if (!isDraggedMergeable) return@withTransaction null

            when (target.itemType) {
                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> {
                    if (dragged.packageOrStackId == target.packageOrStackId) {
                        return@withTransaction null
                    }
                    val folderId = createFolderFromTargetAndAppInTransaction(
                        target = target,
                        packageOrKey = dragged.packageOrStackId,
                        isShortcut = dragged.itemType == HomeGridItemType.SHORTCUT,
                        defaultName = defaultName,
                    )
                    homeGridDao.deleteItemById(dragged.id)
                    folderId
                }

                HomeGridItemType.HOME_FOLDER -> {
                    val folderId = target.packageOrStackId
                    val existingItems = homeFolderDao.getFolderItems(folderId)
                    if (existingItems.none { it.packageOrKey == dragged.packageOrStackId }) {
                        val nextOrder = (homeFolderDao.getMaxSortOrder(folderId) ?: -1) + 1
                        homeFolderDao.upsertFolderItem(
                            HomeFolderItemEntity(
                                folderId = folderId,
                                packageOrKey = dragged.packageOrStackId,
                                isShortcut = dragged.itemType == HomeGridItemType.SHORTCUT,
                                sortOrder = nextOrder,
                            ),
                        )
                    }
                    homeGridDao.deleteItemById(dragged.id)
                    folderId
                }

                HomeGridItemType.WIDGET,
                HomeGridItemType.WIDGET_STACK,
                -> null
            }
        }
    }

    override suspend fun mergeExternalAppWithGridItem(
        packageOrKey: String,
        isShortcut: Boolean,
        targetItemId: String,
        defaultName: String,
    ): String? = withContext(ioDispatcher) {
        launcherDatabase.withTransaction {
            val target = homeGridDao.getItemById(targetItemId) ?: return@withTransaction null
            when (target.itemType) {
                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> {
                    if (target.packageOrStackId == packageOrKey) {
                        return@withTransaction null
                    }
                    createFolderFromTargetAndAppInTransaction(
                        target = target,
                        packageOrKey = packageOrKey,
                        isShortcut = isShortcut,
                        defaultName = defaultName,
                    )
                }

                HomeGridItemType.HOME_FOLDER -> {
                    val folderId = target.packageOrStackId
                    val folderWithItems = homeFolderDao.getFolderWithItems(folderId)
                        ?: return@withTransaction null
                    if (folderWithItems.items.none { it.packageOrKey == packageOrKey }) {
                        val nextOrder = (homeFolderDao.getMaxSortOrder(folderId) ?: -1) + 1
                        homeFolderDao.upsertFolderItem(
                            HomeFolderItemEntity(
                                folderId = folderId,
                                packageOrKey = packageOrKey,
                                isShortcut = isShortcut,
                                sortOrder = nextOrder,
                            ),
                        )
                    }
                    folderId
                }

                HomeGridItemType.WIDGET,
                HomeGridItemType.WIDGET_STACK,
                -> null
            }
        }
    }

    override suspend fun extractItemFromHomeFolderToMergeTarget(
        sourceFolderId: String,
        packageOrKey: String,
        isShortcut: Boolean,
        targetItemId: String,
        defaultName: String,
    ): String? = withContext(ioDispatcher) {
        launcherDatabase.withTransaction {
            val target = homeGridDao.getItemById(targetItemId) ?: return@withTransaction null
            when (target.itemType) {
                HomeGridItemType.HOME_FOLDER -> {
                    val targetFolderId = target.packageOrStackId
                    if (targetFolderId == sourceFolderId) return@withTransaction null
                    homeFolderDao.getFolderWithItems(targetFolderId) ?: return@withTransaction null

                    homeFolderDao.deleteFolderItem(sourceFolderId, packageOrKey)
                    reconcileFolderInTransaction(sourceFolderId)

                    val targetItems = homeFolderDao.getFolderItems(targetFolderId)
                    if (targetItems.none { it.packageOrKey == packageOrKey }) {
                        val nextOrder = (homeFolderDao.getMaxSortOrder(targetFolderId) ?: -1) + 1
                        homeFolderDao.upsertFolderItem(
                            HomeFolderItemEntity(
                                folderId = targetFolderId,
                                packageOrKey = packageOrKey,
                                isShortcut = isShortcut,
                                sortOrder = nextOrder,
                            ),
                        )
                    }
                    targetFolderId
                }

                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> {
                    if (target.packageOrStackId == packageOrKey) return@withTransaction null

                    homeFolderDao.deleteFolderItem(sourceFolderId, packageOrKey)
                    reconcileFolderInTransaction(sourceFolderId)

                    createFolderFromTargetAndAppInTransaction(
                        target = target,
                        packageOrKey = packageOrKey,
                        isShortcut = isShortcut,
                        defaultName = defaultName,
                    )
                }

                HomeGridItemType.WIDGET,
                HomeGridItemType.WIDGET_STACK,
                -> null
            }
        }
    }

    private suspend fun createFolderFromTargetAndAppInTransaction(
        target: HomeGridItem,
        packageOrKey: String,
        isShortcut: Boolean,
        defaultName: String,
    ): String {
        val folderId = "hfolder_${UUID.randomUUID()}"
        val cleanedName = defaultName.trim().ifEmpty { "Folder" }
        homeFolderDao.upsertFolder(
            HomeFolderEntity(
                folderId = folderId,
                name = cleanedName,
            ),
        )
        homeFolderDao.upsertFolderItems(
            listOf(
                HomeFolderItemEntity(
                    folderId = folderId,
                    packageOrKey = target.packageOrStackId,
                    isShortcut = target.itemType == HomeGridItemType.SHORTCUT,
                    sortOrder = 0,
                ),
                HomeFolderItemEntity(
                    folderId = folderId,
                    packageOrKey = packageOrKey,
                    isShortcut = isShortcut,
                    sortOrder = 1,
                ),
            ),
        )
        homeGridDao.deleteItemById(target.id)
        homeGridDao.upsertItem(
            HomeGridItem(
                id = "folder_$folderId",
                pageId = target.pageId,
                itemType = HomeGridItemType.HOME_FOLDER,
                packageOrStackId = folderId,
                cellX = target.cellX,
                cellY = target.cellY,
                spanX = 1,
                spanY = 1,
                displayTarget = target.displayTarget,
            ),
        )
        return folderId
    }

    override suspend fun renameHomeFolder(
        folderId: String,
        name: String,
    ) {
        withContext(ioDispatcher) {
            val cleaned = name.trim().ifEmpty { "Folder" }
            homeFolderDao.updateFolderName(folderId, cleaned)
        }
    }

    override suspend fun removeItemFromHomeFolder(
        folderId: String,
        packageOrKey: String,
    ) {
        withContext(ioDispatcher) {
            launcherDatabase.withTransaction {
                homeFolderDao.deleteFolderItem(folderId, packageOrKey)
                reconcileFolderInTransaction(folderId)
            }
        }
    }

    override suspend fun extractItemFromHomeFolderToGrid(
        folderId: String,
        packageOrKey: String,
        isShortcut: Boolean,
        targetPageId: String,
        preferredCellX: Int?,
        preferredCellY: Int?,
        columns: Int,
        baseRows: Int,
    ): HomeGridItem? = withContext(ioDispatcher) {
        launcherDatabase.withTransaction {
            val folderGridItem = homeGridDao.getItemByStackId(folderId)
            val inheritedDisplayTarget = folderGridItem?.displayTarget ?: WidgetDisplayTarget.BOTH

            homeFolderDao.deleteFolderItem(folderId, packageOrKey)
            reconcileFolderInTransaction(folderId)

            val safePageId = targetPageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
            val safeCols = columns.coerceAtLeast(1)
            val safeRows = baseRows.coerceAtLeast(1)
            val pageItems = homeGridDao.getItemsForPage(safePageId)
            val (cellX, cellY) = if (preferredCellX != null && preferredCellY != null) {
                HomeGridLayoutEngine.findNearestFreeCell(
                    items = pageItems,
                    ignoreId = null,
                    targetX = preferredCellX,
                    targetY = preferredCellY,
                    spanX = 1,
                    spanY = 1,
                    columns = safeCols,
                    baseRows = safeRows,
                )
            } else {
                HomeGridLayoutEngine.findNextFreeCell(
                    items = pageItems,
                    spanX = 1,
                    spanY = 1,
                    columns = safeCols,
                    baseRows = safeRows,
                )
            }
            val extracted = HomeGridItem(
                id = "app_${UUID.randomUUID()}",
                pageId = safePageId,
                itemType = if (isShortcut) HomeGridItemType.SHORTCUT else HomeGridItemType.APP,
                packageOrStackId = packageOrKey,
                cellX = cellX,
                cellY = cellY,
                spanX = 1,
                spanY = 1,
                displayTarget = inheritedDisplayTarget,
            )
            homeGridDao.upsertItem(extracted)
            extracted
        }
    }

    override suspend fun addAppOrShortcutToHomeFolder(
        folderId: String,
        packageOrKey: String,
        isShortcut: Boolean,
    ): Boolean = withContext(ioDispatcher) {
        launcherDatabase.withTransaction {
            val folderWithItems = homeFolderDao.getFolderWithItems(folderId)
                ?: return@withTransaction false
            if (folderWithItems.items.any { it.packageOrKey == packageOrKey }) {
                return@withTransaction false
            }
            val nextOrder = (homeFolderDao.getMaxSortOrder(folderId) ?: -1) + 1
            homeFolderDao.upsertFolderItem(
                HomeFolderItemEntity(
                    folderId = folderId,
                    packageOrKey = packageOrKey,
                    isShortcut = isShortcut,
                    sortOrder = nextOrder,
                ),
            )
            true
        }
    }

    override suspend fun pruneMissingFolderItems(validKeys: Set<String>) {
        withContext(ioDispatcher) {
            launcherDatabase.withTransaction {
                val allFolders = homeFolderDao.getAllFoldersWithItems()
                for (folderWithItems in allFolders) {
                    val missing = folderWithItems.items.filter { it.packageOrKey !in validKeys }
                    if (missing.isEmpty()) continue
                    for (entry in missing) {
                        homeFolderDao.deleteFolderItem(
                            folderId = folderWithItems.folder.folderId,
                            packageOrKey = entry.packageOrKey,
                        )
                    }
                    reconcileFolderInTransaction(folderWithItems.folder.folderId)
                }
            }
        }
    }

    private suspend fun reconcileFolderInTransaction(folderId: String) {
        val gridItem = homeGridDao.getItemByStackId(folderId)
        val remaining = homeFolderDao.getFolderItems(folderId).sortedBy { it.sortOrder }
        when {
            remaining.isEmpty() -> {
                homeFolderDao.deleteFolder(folderId)
                if (gridItem != null) {
                    homeGridDao.deleteItemById(gridItem.id)
                }
            }

            remaining.size == 1 -> {
                val sole = remaining.first()
                homeFolderDao.deleteFolder(folderId)
                if (gridItem != null) {
                    homeGridDao.deleteItemById(gridItem.id)
                    homeGridDao.upsertItem(
                        HomeGridItem(
                            id = "app_${UUID.randomUUID()}",
                            pageId = gridItem.pageId,
                            itemType = if (sole.isShortcut) HomeGridItemType.SHORTCUT else HomeGridItemType.APP,
                            packageOrStackId = sole.packageOrKey,
                            cellX = gridItem.cellX,
                            cellY = gridItem.cellY,
                            spanX = 1,
                            spanY = 1,
                            displayTarget = gridItem.displayTarget,
                        ),
                    )
                }
            }

            else -> {
                val reindexed = remaining.mapIndexedNotNull { index, entity ->
                    if (entity.sortOrder == index) null else entity.copy(sortOrder = index)
                }
                if (reindexed.isNotEmpty()) {
                    homeFolderDao.upsertFolderItems(reindexed)
                }
            }
        }
    }
}
