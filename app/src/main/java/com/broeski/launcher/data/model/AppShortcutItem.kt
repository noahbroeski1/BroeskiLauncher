package com.broeski.launcher.data.model

import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val userHandle: UserHandle,
    val label: String,
    val icon: ImageBitmap?,
    val isPinned: Boolean = false,
    val isDynamic: Boolean = false,
    val isDeclaredInManifest: Boolean = false,
)
