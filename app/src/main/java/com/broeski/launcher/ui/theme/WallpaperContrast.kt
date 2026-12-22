package com.broeski.launcher.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils

@Composable
fun rememberIsLightWallpaper(): Boolean {
    val context = LocalContext.current
    val fallbackLight = !isSystemInDarkTheme()
    val wallpaperManager = remember(context) {
        runCatching { WallpaperManager.getInstance(context) }.getOrNull()
    }

    var isLight by remember(wallpaperManager, fallbackLight) {
        val initial = if (wallpaperManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    ?.isLightWallpaperColors()
            }.getOrNull() ?: fallbackLight
        } else {
            fallbackLight
        }
        mutableStateOf(initial)
    }

    if (wallpaperManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        DisposableEffect(wallpaperManager) {
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0 && colors != null) {
                    isLight = colors.isLightWallpaperColors()
                }
            }
            val registered = runCatching {
                wallpaperManager.addOnColorsChangedListener(
                    listener,
                    Handler(Looper.getMainLooper()),
                )
                true
            }.getOrDefault(false)

            onDispose {
                if (registered) {
                    runCatching { wallpaperManager.removeOnColorsChangedListener(listener) }
                }
            }
        }
    }

    return isLight
}

private fun WallpaperColors.isLightWallpaperColors(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return (colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        ColorUtils.calculateLuminance(primaryColor.toArgb()) > 0.55
    } else {
        false
    }
}
