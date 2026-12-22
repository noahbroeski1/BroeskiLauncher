package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetStackEntity
import com.broeski.launcher.data.model.WidgetStackUi
import kotlinx.coroutines.flow.Flow

interface WidgetStackRepository {
    fun observeWidgetStacks(): Flow<List<WidgetStackUi>>

    suspend fun addWidgetToStack(
        stackId: String?,
        pageIndex: Int = 0,
        displayTarget: WidgetDisplayTarget = WidgetDisplayTarget.BOTH,
        heightDp: Int = WidgetStackEntity.DEFAULT_HEIGHT_DP,
        appWidgetId: Int,
    ): String

    suspend fun removeWidget(stackId: String, appWidgetId: Int)

    suspend fun deleteStack(stackId: String)

    suspend fun reorderWidgetsInStack(stackId: String, orderedWidgetIds: List<Int>)

    suspend fun updateStackHeight(stackId: String, heightDp: Int)

    suspend fun updateStackDisplayTarget(stackId: String, displayTarget: WidgetDisplayTarget)

    suspend fun updateStackPageIndex(stackId: String, pageIndex: Int)
}
