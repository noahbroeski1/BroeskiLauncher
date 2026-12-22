package com.broeski.launcher.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils

@Immutable
data class WallpaperPreviewSnapshot(
    val colors: List<Color>,
    val isLight: Boolean,
    val isLiveWallpaper: Boolean,
    val liveWallpaperLabel: String?,
)

private val DEFAULT_WALLPAPER_PREVIEW_COLORS = listOf(
    Color(0xFF283558),
    Color(0xFF423063),
    Color(0xFF192033),
)

@Composable
fun rememberWallpaperPreviewSnapshot(): WallpaperPreviewSnapshot {
    val context = LocalContext.current
    val fallbackLight = !isSystemInDarkTheme()
    val wallpaperManager = remember(context) {
        runCatching { WallpaperManager.getInstance(context) }.getOrNull()
    }

    var snapshot by remember(wallpaperManager, fallbackLight) {
        val initialColors = if (wallpaperManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
        } else {
            null
        }
        mutableStateOf(
            buildWallpaperPreviewSnapshot(
                context = context,
                wallpaperManager = wallpaperManager,
                wallpaperColors = initialColors,
                fallbackLight = fallbackLight,
            ),
        )
    }

    if (wallpaperManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        DisposableEffect(wallpaperManager, fallbackLight) {
            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    snapshot = buildWallpaperPreviewSnapshot(
                        context = context,
                        wallpaperManager = wallpaperManager,
                        wallpaperColors = colors,
                        fallbackLight = fallbackLight,
                    )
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

    return snapshot
}

private fun buildWallpaperPreviewSnapshot(
    context: Context,
    wallpaperManager: WallpaperManager?,
    wallpaperColors: WallpaperColors?,
    fallbackLight: Boolean,
): WallpaperPreviewSnapshot {
    val liveInfo = runCatching { wallpaperManager?.wallpaperInfo }.getOrNull()
    val isLiveWallpaper = liveInfo != null
    val liveLabel = liveInfo?.let { info ->
        runCatching { info.loadLabel(context.packageManager)?.toString()?.trim() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
    }

    val isLight = if (wallpaperColors != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        wallpaperColors.isLightWallpaperColors()
    } else {
        fallbackLight
    }

    val paletteColors = if (wallpaperColors != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        val primaryArgb = wallpaperColors.primaryColor.toArgb()
        val secondaryArgb = wallpaperColors.secondaryColor?.toArgb()
        val tertiaryArgb = wallpaperColors.tertiaryColor?.toArgb()
        when {
            secondaryArgb != null && tertiaryArgb != null -> listOf(
                Color(primaryArgb),
                Color(secondaryArgb),
                Color(tertiaryArgb),
            )

            secondaryArgb != null -> listOf(
                Color(primaryArgb),
                Color(secondaryArgb),
                Color(ColorUtils.blendARGB(primaryArgb, AndroidColor.BLACK, 0.35f)),
            )

            else -> listOf(
                Color(ColorUtils.blendARGB(primaryArgb, AndroidColor.WHITE, 0.18f)),
                Color(primaryArgb),
                Color(ColorUtils.blendARGB(primaryArgb, AndroidColor.BLACK, 0.40f)),
            )
        }
    } else {
        DEFAULT_WALLPAPER_PREVIEW_COLORS
    }

    return WallpaperPreviewSnapshot(
        colors = paletteColors,
        isLight = isLight,
        isLiveWallpaper = isLiveWallpaper,
        liveWallpaperLabel = liveLabel,
    )
}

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
