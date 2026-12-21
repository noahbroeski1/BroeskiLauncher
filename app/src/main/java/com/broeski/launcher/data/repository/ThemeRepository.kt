package com.broeski.launcher.data.repository

import android.net.Uri
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.ThemeLayoutTarget
import kotlinx.coroutines.flow.Flow

interface ThemeRepository {
    val themeConfig: Flow<LauncherThemeConfig>

    suspend fun setIndependentLayouts(enabled: Boolean)

    suspend fun updateTheme(
        target: ThemeLayoutTarget,
        transform: (LauncherTheme) -> LauncherTheme,
    )

    suspend fun resetTheme(target: ThemeLayoutTarget)

    suspend fun exportThemeJson(): String

    suspend fun importThemeJson(jsonString: String): Result<LauncherThemeConfig>

    suspend fun exportThemeToUri(uri: Uri): Result<Unit>

    suspend fun importThemeFromUri(uri: Uri): Result<LauncherThemeConfig>
}
