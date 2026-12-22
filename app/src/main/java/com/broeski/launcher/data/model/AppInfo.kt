package com.broeski.launcher.data.model

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val userHandle: UserHandle,
    val icon: ImageBitmap?,
    val firstLetter: Char = computeFirstLetter(label),
    val originalLabel: String = label,
    val isHidden: Boolean = false,
    val isPinnedFavorite: Boolean = false,
    val shortcutId: String? = null,
    val pinnedShortcutKey: String? = null,
) {
    val isPinnedShortcut: Boolean
        get() = shortcutId != null

    val appKey: String
        get() = pinnedShortcutKey?.let { "shortcut:$it" } ?: componentName.flattenToShortString()

    val policyKey: String
        get() = pinnedShortcutKey?.let { "shortcut:$it" } ?: packageName

    companion object {
        fun computeFirstLetter(label: String): Char {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
            return if (first in 'A'..'Z') first else '#'
        }
    }
}
