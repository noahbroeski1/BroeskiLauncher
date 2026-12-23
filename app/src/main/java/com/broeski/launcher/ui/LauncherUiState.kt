package com.broeski.launcher.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import com.broeski.launcher.data.iconpack.WallpaperIconPalette
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.system.AppUsageMetrics
import com.broeski.launcher.system.UsageStatsHelper
import com.broeski.launcher.ui.challenge.ActiveChallengeSession
import com.broeski.launcher.ui.screen.settings.SettingsDestination

@Immutable
data class AppContextMenuState(
    val app: AppInfo,
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val isLoadingShortcuts: Boolean = false,
    val homeGridItemId: String? = null,
    val homeGridPageId: String? = null,
    val isFromDock: Boolean = false,
    val dockIndex: Int? = null,
    val currentFolderId: String? = null,
    val currentFolderName: String? = null,
    val homeFolderId: String? = null,
    val homeFolderName: String? = null,
)

@Immutable
data class PromoOffenderItem(
    val packageName: String,
    val channelId: String,
    val appName: String,
    val promoCount: Int,
    val lastSeenTimestamp: Long,
)

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val rawApps: List<AppInfo> = emptyList(),
    val allApps: List<AppInfo> = emptyList(),
    val favoriteApps: List<AppInfo> = emptyList(),
    val searchQuery: String = "",
    val activeAlphabetLetter: Char? = null,
    val isScrubbingAlphabet: Boolean = false,
    val availableLetters: List<Char> = emptyList(),
    val themeConfig: LauncherThemeConfig = LauncherThemeConfig(),
    val isThemeLoaded: Boolean = false,
    val isExpandedLayout: Boolean = false,
    val activeFontFamily: FontFamily = FontFamily.Default,
    val activeHeaderFontFamily: FontFamily = FontFamily.SansSerif,
    val isSettingsOpen: Boolean = false,
    val settingsInitialDestination: SettingsDestination = SettingsDestination.HUB,
    val editingLayoutTarget: ThemeLayoutTarget = ThemeLayoutTarget.COMPACT,
    val editingFontFamily: FontFamily = FontFamily.Default,
    val editingHeaderFontFamily: FontFamily = FontFamily.SansSerif,
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val statusMessage: String? = null,
    val homeResetNonce: Int = 0,
    val isAccessibilityFallbackEnabled: Boolean = false,
    val isNotificationListenerEnabled: Boolean = false,
    val promoOffenders: List<PromoOffenderItem> = emptyList(),
    val appPolicies: Map<String, AppPolicy> = emptyMap(),
    val activeChallenge: ActiveChallengeSession? = null,
    val contextMenu: AppContextMenuState? = null,
    val widgetStacks: List<WidgetStackUi> = emptyList(),
    val editingWidgetStackId: String? = null,
    val homeGridItems: List<HomeGridItem> = emptyList(),
    val resolvedHomeGridItems: List<HomeGridItemUi> = emptyList(),
    val resizingGridItemId: String? = null,
    val movingGridItemId: String? = null,
    val widgetContextMenuGridItemId: String? = null,
    val folderContextMenuGridItemId: String? = null,
    val customIconBackgroundArgb: Int? = null,
    val customIconForegroundArgb: Int? = null,
    val isWidgetPickerOpen: Boolean = false,
    val pendingAddPageId: String? = null,
    val isOnboardingChecked: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val isOnboardingOpen: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val isUsageAccessGranted: Boolean = false,
    val todayUsageMillisByPackage: Map<String, Long> = emptyMap(),
    val drawerFolders: List<DrawerFolderUi> = emptyList(),
    val ungroupedDrawerApps: List<AppInfo> = emptyList(),
    val appFolderIdByKey: Map<String, String> = emptyMap(),
    val customOrderByKey: Map<String, Int> = emptyMap(),
    val appUsageMetricsByPackage: Map<String, AppUsageMetrics> = emptyMap(),
    val dockApps: List<AppInfo> = emptyList(),
    val wallpaperIconPalette: WallpaperIconPalette = WallpaperIconPalette(
        dynamicTokens = emptyList(),
        extractedSeeds = emptyList(),
        suggestedForegroundHex = CustomIconPackConfig.DEFAULT_FOREGROUND_HEX,
        suggestedBackgroundHex = CustomIconPackConfig.DEFAULT_BACKGROUND_HEX,
    ),
) {
    fun restrictedUsageBadgeFor(app: AppInfo): String? {
        if (!activeTheme.showDailyUsageBadges || !isUsageAccessGranted || app.isPinnedShortcut) return null
        if (appPolicies[app.policyKey]?.isRestricted != true) return null
        val millis = todayUsageMillisByPackage[app.packageName] ?: return null
        return UsageStatsHelper.formatDurationPill(millis)
    }

    val activeWidgetStacks: List<WidgetStackUi>
        get() = widgetStacks.filter { it.displayTarget.matchesLayout(isExpandedLayout) }

    val activeHomeGridItems: List<HomeGridItemUi>
        get() = resolvedHomeGridItems.filter { it.displayTarget.matchesLayout(isExpandedLayout) }

    val editingWidgetStack: WidgetStackUi?
        get() = editingWidgetStackId?.let { id -> widgetStacks.firstOrNull { it.stackId == id } }

    val editingWidgetStackGridItem: HomeGridItemUi?
        get() = editingWidgetStackId?.let { id ->
            resolvedHomeGridItems.firstOrNull { it.packageOrStackId == id }
        }

    val widgetContextMenuItem: HomeGridItemUi?
        get() = widgetContextMenuGridItemId?.let { id ->
            resolvedHomeGridItems.firstOrNull { it.id == id }
        }

    val folderContextMenuItem: HomeGridItemUi?
        get() = folderContextMenuGridItemId?.let { id ->
            resolvedHomeGridItems.firstOrNull { it.id == id }
        }

    val movingGridItem: HomeGridItemUi?
        get() = movingGridItemId?.let { id ->
            activeHomeGridItems.firstOrNull { it.id == id }
        }

    val activeTheme: LauncherTheme
        get() = themeConfig.themeFor(isExpandedLayout)

    val editingTheme: LauncherTheme
        get() = if (
            themeConfig.independentCoverAndInnerLayouts &&
            editingLayoutTarget == ThemeLayoutTarget.EXPANDED
        ) {
            themeConfig.expandedTheme
        } else {
            themeConfig.compactTheme
        }

    val isSearching: Boolean
        get() = searchQuery.isNotBlank()

    val filteredApps: List<AppInfo>
        get() {
            val query = searchQuery.trim()
            if (query.isEmpty()) return allApps
            val prefixMatches = mutableListOf<AppInfo>()
            val substringMatches = mutableListOf<AppInfo>()
            for (app in allApps) {
                when {
                    app.label.startsWith(query, ignoreCase = true) -> prefixMatches.add(app)
                    app.label.contains(query, ignoreCase = true) ||
                        app.originalLabel.contains(query, ignoreCase = true) -> {
                        substringMatches.add(app)
                    }
                }
            }
            return prefixMatches + substringMatches
        }
}
