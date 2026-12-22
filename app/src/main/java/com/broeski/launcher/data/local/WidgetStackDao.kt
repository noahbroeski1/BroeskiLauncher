package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetItemEntity
import com.broeski.launcher.data.model.WidgetStackEntity
import com.broeski.launcher.data.model.WidgetStackWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface WidgetStackDao {
    @Transaction
    @Query("SELECT * FROM widget_stacks ORDER BY pageId ASC, sortOrder ASC, stackId ASC")
    fun observeAllStacksWithItems(): Flow<List<WidgetStackWithItems>>

    @Query("SELECT * FROM widget_stacks WHERE stackId = :stackId LIMIT 1")
    suspend fun getStackById(stackId: String): WidgetStackEntity?

    @Query("SELECT MAX(sortOrder) FROM widget_stacks WHERE pageId = :pageId")
    suspend fun getMaxStackSortOrder(pageId: String): Int?

    @Query("SELECT MAX(sortOrder) FROM widget_items WHERE stackId = :stackId")
    suspend fun getMaxItemSortOrder(stackId: String): Int?

    @Query("SELECT * FROM widget_items WHERE stackId = :stackId ORDER BY sortOrder ASC, appWidgetId ASC")
    suspend fun getItemsForStack(stackId: String): List<WidgetItemEntity>

    @Query("SELECT appWidgetId FROM widget_items WHERE stackId = :stackId")
    suspend fun getWidgetIdsForStack(stackId: String): List<Int>

    @Upsert
    suspend fun upsertStack(stack: WidgetStackEntity)

    @Upsert
    suspend fun upsertItem(item: WidgetItemEntity)

    @Upsert
    suspend fun upsertItems(items: List<WidgetItemEntity>)

    @Query("DELETE FROM widget_items WHERE appWidgetId = :appWidgetId")
    suspend fun deleteItemByWidgetId(appWidgetId: Int)

    @Query("DELETE FROM widget_stacks WHERE stackId = :stackId")
    suspend fun deleteStackById(stackId: String)

    @Query("UPDATE widget_stacks SET heightDp = :heightDp WHERE stackId = :stackId")
    suspend fun updateStackHeight(stackId: String, heightDp: Int)

    @Query("UPDATE widget_stacks SET displayTarget = :displayTarget WHERE stackId = :stackId")
    suspend fun updateStackDisplayTarget(stackId: String, displayTarget: WidgetDisplayTarget)

    @Query("UPDATE widget_stacks SET pageId = :pageId WHERE stackId = :stackId")
    suspend fun updateStackPageId(stackId: String, pageId: String)

    @Query("UPDATE widget_stacks SET pageId = :newPageId WHERE pageId = :oldPageId")
    suspend fun remapPageId(oldPageId: String, newPageId: String)

    @Transaction
    suspend fun reorderItems(stackId: String, orderedWidgetIds: List<Int>) {
        val currentItems = getItemsForStack(stackId).associateBy { it.appWidgetId }
        val updated = mutableListOf<WidgetItemEntity>()
        orderedWidgetIds.forEachIndexed { index, widgetId ->
            val existing = currentItems[widgetId] ?: return@forEachIndexed
            updated.add(existing.copy(sortOrder = index))
        }
        val remaining = currentItems.values.filter { it.appWidgetId !in orderedWidgetIds }
        remaining.forEach { item ->
            updated.add(item.copy(sortOrder = updated.size))
        }
        if (updated.isNotEmpty()) {
            upsertItems(updated)
        }
    }
}
