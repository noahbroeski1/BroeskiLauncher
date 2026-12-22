package com.broeski.launcher.data.repository

import android.content.pm.ShortcutInfo
import com.broeski.launcher.data.model.AppInfo
import kotlinx.coroutines.flow.Flow

interface PinnedShortcutRepository {
    fun observePinnedShortcuts(): Flow<List<AppInfo>>
    suspend fun savePinnedShortcut(shortcutInfo: ShortcutInfo): String
    suspend fun deletePinnedShortcut(shortcutKey: String)
}
