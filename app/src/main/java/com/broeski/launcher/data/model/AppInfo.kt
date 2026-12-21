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
) {
    companion object {
        fun computeFirstLetter(label: String): Char {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
            return if (first in 'A'..'Z') first else '#'
        }
    }
}
