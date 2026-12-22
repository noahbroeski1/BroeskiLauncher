package com.broeski.launcher.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.broeski.launcher.data.model.PinnedShortcutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PinnedShortcutDao {
    @Query("SELECT * FROM pinned_shortcuts ORDER BY label COLLATE NOCASE ASC")
    fun observeAllPinnedShortcuts(): Flow<List<PinnedShortcutEntity>>

    @Upsert
    suspend fun upsertPinnedShortcut(shortcut: PinnedShortcutEntity)

    @Query("DELETE FROM pinned_shortcuts WHERE shortcutKey = :shortcutKey")
    suspend fun deletePinnedShortcut(shortcutKey: String)

    @Query("DELETE FROM pinned_shortcuts WHERE packageName = :packageName")
    suspend fun deletePinnedShortcutsForPackage(packageName: String)
}
