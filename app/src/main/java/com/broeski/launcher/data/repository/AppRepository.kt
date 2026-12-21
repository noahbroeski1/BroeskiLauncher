package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.AppInfo
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    suspend fun getInstalledApps(
        forceRefresh: Boolean = false,
        iconPackPackageName: String? = null,
    ): List<AppInfo>
    fun observeAppChanges(): Flow<Unit>
    fun launchApp(app: AppInfo): Boolean
}
