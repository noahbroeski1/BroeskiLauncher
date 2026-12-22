package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.broeski.launcher.data.model.HomeFolderEntity
import com.broeski.launcher.data.model.HomeFolderItemEntity
import com.broeski.launcher.data.model.HomeFolderWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeFolderDao {
    @Transaction
    @Query("SELECT * FROM home_folders ORDER BY folderId ASC")
    fun observeHomeFoldersWithItems(): Flow<List<HomeFolderWithItems>>

    @Transaction
    @Query("SELECT * FROM home_folders WHERE folderId = :folderId LIMIT 1")
    suspend fun getFolderWithItems(folderId: String): HomeFolderWithItems?

    @Transaction
    @Query("SELECT * FROM home_folders ORDER BY folderId ASC")
    suspend fun getAllFoldersWithItems(): List<HomeFolderWithItems>

    @Query("SELECT * FROM home_folder_items WHERE folderId = :folderId ORDER BY sortOrder ASC")
    suspend fun getFolderItems(folderId: String): List<HomeFolderItemEntity>

    @Query("SELECT DISTINCT folderId FROM home_folder_items WHERE packageOrKey = :packageOrKey")
    suspend fun getFolderIdsContainingKey(packageOrKey: String): List<String>

    @Upsert
    suspend fun upsertFolder(folder: HomeFolderEntity)

    @Query("UPDATE home_folders SET name = :name WHERE folderId = :folderId")
    suspend fun updateFolderName(folderId: String, name: String)

    @Query("DELETE FROM home_folders WHERE folderId = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Upsert
    suspend fun upsertFolderItem(item: HomeFolderItemEntity)

    @Upsert
    suspend fun upsertFolderItems(items: List<HomeFolderItemEntity>)

    @Query("DELETE FROM home_folder_items WHERE folderId = :folderId AND packageOrKey = :packageOrKey")
    suspend fun deleteFolderItem(folderId: String, packageOrKey: String)

    @Query("DELETE FROM home_folder_items WHERE packageOrKey = :packageOrKey")
    suspend fun deleteItemsByKey(packageOrKey: String)

    @Query("SELECT MAX(sortOrder) FROM home_folder_items WHERE folderId = :folderId")
    suspend fun getMaxSortOrder(folderId: String): Int?
}
