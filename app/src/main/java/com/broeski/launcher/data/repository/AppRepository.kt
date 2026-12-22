package com.broeski.launcher.data.repository

import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.CustomIconPackConfig
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    suspend fun getInstalledApps(
        forceRefresh: Boolean = false,
        iconPackPackageName: String? = null,
        customIconPackConfig: CustomIconPackConfig? = null,
        appIconOverrides: Map<String, AppIconOverrideMode> = emptyMap(),
    ): List<AppInfo>
    fun observeAppChanges(): Flow<Unit>
    fun launchApp(app: AppInfo): Boolean
    suspend fun getAppShortcuts(app: AppInfo): List<AppShortcutItem>
    fun launchShortcut(shortcut: AppShortcutItem): Boolean
    fun openAppInfo(app: AppInfo): Boolean
    fun requestUninstallApp(app: AppInfo): Boolean
    fun launchCalendarApp(overridePackage: String?): Boolean
    fun launchClockApp(overridePackage: String?): Boolean
    fun openBatterySettings(): Boolean
}
