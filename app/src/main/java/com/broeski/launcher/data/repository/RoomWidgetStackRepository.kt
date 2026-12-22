package com.broeski.launcher.data.repository

import com.broeski.launcher.data.local.WidgetStackDao
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetItemEntity
import com.broeski.launcher.data.model.WidgetStackEntity
import com.broeski.launcher.data.model.WidgetStackItemUi
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.data.model.WidgetStackWithItems
import com.broeski.launcher.di.IoDispatcher
import com.broeski.launcher.system.LauncherWidgetHost
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomWidgetStackRepository @Inject constructor(
    private val widgetStackDao: WidgetStackDao,
    private val launcherWidgetHost: LauncherWidgetHost,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : WidgetStackRepository {

    override fun observeWidgetStacks(): Flow<List<WidgetStackUi>> =
        widgetStackDao.observeAllStacksWithItems()
            .map { stacks -> stacks.map { it.toUi() } }
            .flowOn(ioDispatcher)

    override suspend fun addWidgetToStack(
        stackId: String?,
        pageId: String,
        displayTarget: WidgetDisplayTarget,
        heightDp: Int,
        appWidgetId: Int,
    ): String = withContext(ioDispatcher) {
        val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
        val existingStack = stackId?.let { widgetStackDao.getStackById(it) }
        val resolvedStackId = if (existingStack != null) {
            existingStack.stackId
        } else {
            val newStackId = stackId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val nextSortOrder = (widgetStackDao.getMaxStackSortOrder(safePageId) ?: -1) + 1
            widgetStackDao.upsertStack(
                WidgetStackEntity(
                    stackId = newStackId,
                    pageIndex = 0,
                    sortOrder = nextSortOrder,
                    displayTarget = displayTarget,
                    heightDp = heightDp.coerceIn(
                        WidgetStackEntity.MIN_HEIGHT_DP,
                        WidgetStackEntity.MAX_HEIGHT_DP,
                    ),
                    pageId = safePageId,
                ),
            )
            newStackId
        }

        val nextItemOrder = (widgetStackDao.getMaxItemSortOrder(resolvedStackId) ?: -1) + 1
        widgetStackDao.upsertItem(
            WidgetItemEntity(
                appWidgetId = appWidgetId,
                stackId = resolvedStackId,
                sortOrder = nextItemOrder,
            ),
        )
        resolvedStackId
    }

    override suspend fun removeWidget(stackId: String, appWidgetId: Int) {
        withContext(ioDispatcher) {
            widgetStackDao.deleteItemByWidgetId(appWidgetId)
            val remaining = widgetStackDao.getWidgetIdsForStack(stackId)
            if (remaining.isEmpty()) {
                widgetStackDao.deleteStackById(stackId)
            }
            launcherWidgetHost.deleteAppWidgetId(appWidgetId)
        }
    }

    override suspend fun deleteStack(stackId: String) {
        withContext(ioDispatcher) {
            val widgetIds = widgetStackDao.getWidgetIdsForStack(stackId)
            widgetStackDao.deleteStackById(stackId)
            widgetIds.forEach { widgetId ->
                launcherWidgetHost.deleteAppWidgetId(widgetId)
            }
        }
    }

    override suspend fun reorderWidgetsInStack(stackId: String, orderedWidgetIds: List<Int>) {
        withContext(ioDispatcher) {
            widgetStackDao.reorderItems(stackId, orderedWidgetIds)
        }
    }

    override suspend fun updateStackHeight(stackId: String, heightDp: Int) {
        withContext(ioDispatcher) {
            widgetStackDao.updateStackHeight(
                stackId = stackId,
                heightDp = heightDp.coerceIn(
                    WidgetStackEntity.MIN_HEIGHT_DP,
                    WidgetStackEntity.MAX_HEIGHT_DP,
                ),
            )
        }
    }

    override suspend fun updateStackDisplayTarget(
        stackId: String,
        displayTarget: WidgetDisplayTarget,
    ) {
        withContext(ioDispatcher) {
            widgetStackDao.updateStackDisplayTarget(stackId, displayTarget)
        }
    }

    override suspend fun updateStackPageId(stackId: String, pageId: String) {
        withContext(ioDispatcher) {
            val safePageId = pageId.trim().ifEmpty { LauncherTheme.MAIN_HUB_PAGE_ID }
            widgetStackDao.updateStackPageId(stackId, safePageId)
        }
    }

    override suspend fun remapPageId(oldPageId: String, newPageId: String) {
        withContext(ioDispatcher) {
            if (oldPageId == newPageId) return@withContext
            widgetStackDao.remapPageId(oldPageId, newPageId)
        }
    }

    private fun WidgetStackWithItems.toUi(): WidgetStackUi {
        val sortedItems = items
            .sortedWith(compareBy<WidgetItemEntity> { it.sortOrder }.thenBy { it.appWidgetId })
            .map { item ->
                val info = launcherWidgetHost.getAppWidgetInfo(item.appWidgetId)
                WidgetStackItemUi(
                    appWidgetId = item.appWidgetId,
                    stackId = item.stackId,
                    sortOrder = item.sortOrder,
                    label = info?.let { launcherWidgetHost.resolveProviderLabel(it) }
                        ?: "Widget #${item.appWidgetId}",
                    providerPackage = info?.provider?.packageName,
                    isConfigurable = info != null && launcherWidgetHost.isReconfigurable(info),
                    isAvailable = info != null,
                )
            }
        return WidgetStackUi(
            stackId = stack.stackId,
            pageId = stack.pageId,
            sortOrder = stack.sortOrder,
            displayTarget = stack.displayTarget,
            heightDp = stack.heightDp.coerceIn(
                WidgetStackEntity.MIN_HEIGHT_DP,
                WidgetStackEntity.MAX_HEIGHT_DP,
            ),
            items = sortedItems,
        )
    }
}
