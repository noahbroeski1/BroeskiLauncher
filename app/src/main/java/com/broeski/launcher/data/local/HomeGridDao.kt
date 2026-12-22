package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.WidgetDisplayTarget
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeGridDao {
    @Query("SELECT * FROM home_grid_items ORDER BY pageId ASC, cellY ASC, cellX ASC, id ASC")
    fun observeAllGridItems(): Flow<List<HomeGridItem>>

    @Query("SELECT * FROM home_grid_items WHERE pageId = :pageId ORDER BY cellY ASC, cellX ASC, id ASC")
    suspend fun getItemsForPage(pageId: String): List<HomeGridItem>

    @Query("SELECT * FROM home_grid_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): HomeGridItem?

    @Query("SELECT * FROM home_grid_items WHERE packageOrStackId = :stackId LIMIT 1")
    suspend fun getItemByStackId(stackId: String): HomeGridItem?

    @Upsert
    suspend fun upsertItem(item: HomeGridItem)

    @Query("DELETE FROM home_grid_items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("DELETE FROM home_grid_items WHERE packageOrStackId = :packageOrStackId")
    suspend fun deleteByPackageOrStackId(packageOrStackId: String)

    @Query(
        """
        UPDATE home_grid_items
        SET cellX = :cellX, cellY = :cellY, spanX = :spanX, spanY = :spanY
        WHERE id = :id
        """,
    )
    suspend fun updateGeometry(id: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int)

    @Query(
        """
        UPDATE home_grid_items
        SET pageId = :pageId, cellX = :cellX, cellY = :cellY
        WHERE id = :id
        """,
    )
    suspend fun updatePageAndPosition(id: String, pageId: String, cellX: Int, cellY: Int)

    @Query("UPDATE home_grid_items SET pageId = :newPageId WHERE pageId = :oldPageId")
    suspend fun remapPageId(oldPageId: String, newPageId: String)

    @Query("UPDATE home_grid_items SET displayTarget = :displayTarget WHERE id = :id")
    suspend fun updateDisplayTarget(id: String, displayTarget: WidgetDisplayTarget)
}
