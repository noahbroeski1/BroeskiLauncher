package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.DrawerFolderWithApps
import kotlinx.coroutines.flow.Flow

interface DrawerRepository {
    fun observeFoldersWithApps(): Flow<List<DrawerFolderWithApps>>

    fun observeCustomAppOrders(): Flow<Map<String, Int>>

    suspend fun createFolder(name: String, iconOverride: String? = null): String

    suspend fun updateFolder(folderId: String, name: String, iconOverride: String? = null)

    suspend fun setFolderExpanded(folderId: String, isExpanded: Boolean)

    suspend fun deleteFolder(folderId: String)

    suspend fun reorderFolders(orderedFolderIds: List<String>)

    suspend fun moveAppToFolder(appKey: String, folderId: String?)

    suspend fun removeAppFromAllFolders(appKey: String)

    suspend fun saveCustomAppOrder(orderedAppKeys: List<String>)

    suspend fun clearCustomAppOrder()
}
