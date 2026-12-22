package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.broeski.launcher.data.model.DrawerAppOrderEntity
import com.broeski.launcher.data.model.DrawerFolder
import com.broeski.launcher.data.model.DrawerFolderAppCrossRef
import com.broeski.launcher.data.model.DrawerFolderWithApps
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawerDao {
    @Transaction
    @Query("SELECT * FROM drawer_folders ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeFoldersWithApps(): Flow<List<DrawerFolderWithApps>>

    @Query("SELECT * FROM drawer_folders ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAllFolders(): List<DrawerFolder>

    @Query("SELECT MAX(sortOrder) FROM drawer_folders")
    suspend fun getMaxFolderSortOrder(): Int?

    @Upsert
    suspend fun upsertFolder(folder: DrawerFolder)

    @Upsert
    suspend fun upsertFolders(folders: List<DrawerFolder>)

    @Query("UPDATE drawer_folders SET name = :name, iconOverride = :iconOverride WHERE folderId = :folderId")
    suspend fun updateFolderMeta(folderId: String, name: String, iconOverride: String?)

    @Query("UPDATE drawer_folders SET isExpanded = :isExpanded WHERE folderId = :folderId")
    suspend fun setFolderExpanded(folderId: String, isExpanded: Boolean)

    @Query("DELETE FROM drawer_folders WHERE folderId = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Upsert
    suspend fun upsertFolderApp(ref: DrawerFolderAppCrossRef)

    @Query("DELETE FROM drawer_folder_apps WHERE packageName = :packageName")
    suspend fun removeAppFromAllFolders(packageName: String)

    @Transaction
    suspend fun moveAppToFolder(packageName: String, folderId: String?) {
        removeAppFromAllFolders(packageName)
        if (folderId != null) {
            upsertFolderApp(DrawerFolderAppCrossRef(folderId = folderId, packageName = packageName))
        }
    }

    @Transaction
    suspend fun reorderFolders(orderedFolderIds: List<String>) {
        val currentById = getAllFolders().associateBy { it.folderId }
        val updated = mutableListOf<DrawerFolder>()
        orderedFolderIds.forEachIndexed { index, folderId ->
            val existing = currentById[folderId] ?: return@forEachIndexed
            updated.add(existing.copy(sortOrder = index))
        }
        val remaining = currentById.values.filter { it.folderId !in orderedFolderIds }
        remaining.forEach { folder ->
            updated.add(folder.copy(sortOrder = updated.size))
        }
        if (updated.isNotEmpty()) {
            upsertFolders(updated)
        }
    }

    @Query("SELECT * FROM drawer_app_orders ORDER BY customOrderIndex ASC")
    fun observeCustomAppOrders(): Flow<List<DrawerAppOrderEntity>>

    @Upsert
    suspend fun upsertCustomAppOrders(orders: List<DrawerAppOrderEntity>)

    @Query("DELETE FROM drawer_app_orders")
    suspend fun clearCustomAppOrders()

    @Transaction
    suspend fun replaceCustomAppOrder(orderedPackageNames: List<String>) {
        clearCustomAppOrders()
        val entities = orderedPackageNames
            .distinct()
            .mapIndexed { index, pkg ->
                DrawerAppOrderEntity(packageName = pkg, customOrderIndex = index)
            }
        if (entities.isNotEmpty()) {
            upsertCustomAppOrders(entities)
        }
    }
}
