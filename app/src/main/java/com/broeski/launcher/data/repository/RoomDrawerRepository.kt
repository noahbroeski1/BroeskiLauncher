package com.broeski.launcher.data.repository

import com.broeski.launcher.data.local.DrawerDao
import com.broeski.launcher.data.model.DrawerFolder
import com.broeski.launcher.data.model.DrawerFolderWithApps
import com.broeski.launcher.di.IoDispatcher
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomDrawerRepository @Inject constructor(
    private val drawerDao: DrawerDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DrawerRepository {

    override fun observeFoldersWithApps(): Flow<List<DrawerFolderWithApps>> =
        drawerDao.observeFoldersWithApps()

    override fun observeCustomAppOrders(): Flow<Map<String, Int>> =
        drawerDao.observeCustomAppOrders().map { entities ->
            entities.associate { it.packageName to it.customOrderIndex }
        }

    override suspend fun createFolder(name: String, iconOverride: String?): String =
        withContext(ioDispatcher) {
            val cleanedName = name.trim().ifEmpty { "Folder" }
            val cleanedIcon = iconOverride?.trim()?.takeIf { it.isNotEmpty() }
            val folderId = UUID.randomUUID().toString()
            val nextSortOrder = (drawerDao.getMaxFolderSortOrder() ?: -1) + 1
            drawerDao.upsertFolder(
                DrawerFolder(
                    folderId = folderId,
                    name = cleanedName,
                    sortOrder = nextSortOrder,
                    iconOverride = cleanedIcon,
                    isExpanded = false,
                ),
            )
            folderId
        }

    override suspend fun updateFolder(folderId: String, name: String, iconOverride: String?) =
        withContext(ioDispatcher) {
            val cleanedName = name.trim().ifEmpty { "Folder" }
            val cleanedIcon = iconOverride?.trim()?.takeIf { it.isNotEmpty() }
            drawerDao.updateFolderMeta(
                folderId = folderId,
                name = cleanedName,
                iconOverride = cleanedIcon,
            )
        }

    override suspend fun setFolderExpanded(folderId: String, isExpanded: Boolean) =
        withContext(ioDispatcher) {
            drawerDao.setFolderExpanded(folderId, isExpanded)
        }

    override suspend fun deleteFolder(folderId: String) = withContext(ioDispatcher) {
        drawerDao.deleteFolder(folderId)
    }

    override suspend fun reorderFolders(orderedFolderIds: List<String>) =
        withContext(ioDispatcher) {
            drawerDao.reorderFolders(orderedFolderIds)
        }

    override suspend fun moveAppToFolder(appKey: String, folderId: String?) =
        withContext(ioDispatcher) {
            drawerDao.moveAppToFolder(packageName = appKey, folderId = folderId)
        }

    override suspend fun removeAppFromAllFolders(appKey: String) = withContext(ioDispatcher) {
        drawerDao.removeAppFromAllFolders(appKey)
    }

    override suspend fun saveCustomAppOrder(orderedAppKeys: List<String>) =
        withContext(ioDispatcher) {
            drawerDao.replaceCustomAppOrder(orderedAppKeys)
        }

    override suspend fun clearCustomAppOrder() = withContext(ioDispatcher) {
        drawerDao.clearCustomAppOrders()
    }
}
