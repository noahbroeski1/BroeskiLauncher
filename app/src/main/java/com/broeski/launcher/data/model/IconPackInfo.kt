package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)
