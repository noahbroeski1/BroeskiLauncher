package com.broeski.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SystemFont(val displayName: String) {
    DEFAULT("System Default"),
    SANS_SERIF("Sans Serif"),
    SERIF("Serif"),
    MONOSPACE("Monospace"),
    CURSIVE("Cursive"),
}

@Immutable
@Serializable
sealed interface FontChoice {
    @Serializable
    @SerialName("system")
    data class System(val family: SystemFont = SystemFont.DEFAULT) : FontChoice

    @Serializable
    @SerialName("custom")
    data class Custom(
        val uri: String,
        val displayName: String = "Custom Font",
    ) : FontChoice
}

@Serializable
enum class LauncherTextAlignment(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

@Serializable
enum class ScrollbarSide(val displayName: String) {
    LEFT("Left"),
    RIGHT("Right"),
}

@Serializable
enum class IconStyle(val displayName: String) {
    FULL_COLOR("Full Color"),
    MONOCHROME("Monochrome"),
    TEXT_ONLY_DOT("Text + Dot"),
}

@Serializable
enum class ThemeLayoutTarget(val displayName: String) {
    COMPACT("Cover (Compact)"),
    EXPANDED("Inner (Expanded)"),
}

@Serializable
enum class LauncherPageType(val displayName: String) {
    WIDGET_HUB("Widget Hub"),
    APP_LIST("App List"),
}

@Immutable
@Serializable
data class LauncherPage(
    val pageId: String,
    val pageType: LauncherPageType = LauncherPageType.WIDGET_HUB,
    val title: String,
)

@Immutable
@Serializable
data class AppOverride(
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isPinnedFavorite: Boolean = false,
    val iconOverrideMode: AppIconOverrideMode = AppIconOverrideMode.AUTO,
) {
    val isDefault: Boolean
        get() = customLabel.isNullOrBlank() &&
            !isHidden &&
            !isPinnedFavorite &&
            iconOverrideMode == AppIconOverrideMode.AUTO
}

@Serializable
enum class DrawerSortMode(val displayName: String) {
    ALPHABETICAL("Alphabetical"),
    RECENTLY_USED("Recently Used"),
    MOST_USED("Most Used"),
    CUSTOM_ORDER("Custom Order"),
}

@Serializable
enum class DockBackgroundStyle(val displayName: String) {
    TRANSPARENT("Transparent"),
    FROSTED_GLASS("Frosted Glass"),
    SOLID_SURFACE("Solid Surface"),
}

@Serializable
enum class HeaderWidgetStyle(
    val displayName: String,
    val shortDescription: String,
) {
    MINIMAL_STACK("Minimal Stack", "Vertical time, date & battery"),
    SPLIT_BAR("Split Bar", "Time left, date & battery pill right"),
    EDITORIAL_SERIF("Editorial Serif", "Large expressive serif clock"),
    COMPACT_PILL("Compact Pill", "Single-line status pill"),
}

@Serializable
enum class HeaderWidgetFont(val displayName: String) {
    SYSTEM_SANS("System Sans"),
    SERIF("Serif"),
    MONOSPACE("Monospace"),
    ROUNDED("Rounded"),
    CUSTOM("Custom Font"),
}

@Immutable
@Serializable
data class HeaderWidgetConfig(
    val isEnabled: Boolean = true,
    val style: HeaderWidgetStyle = HeaderWidgetStyle.MINIMAL_STACK,
    val font: HeaderWidgetFont = HeaderWidgetFont.SYSTEM_SANS,
    val alignment: LauncherTextAlignment = LauncherTextAlignment.LEFT,
    val showBattery: Boolean = true,
    val customFontUri: String? = null,
    val customFontDisplayName: String? = null,
) {
    fun sanitized(): HeaderWidgetConfig = copy(
        customFontUri = customFontUri?.trim()?.takeIf { it.isNotEmpty() },
        customFontDisplayName = customFontDisplayName?.trim()?.takeIf { it.isNotEmpty() },
    )
}

@Serializable
enum class HomeGridDensity(
    val displayName: String,
    val compactColumns: Int,
    val expandedColumns: Int,
    val mainHubRows: Int,
    val secondaryRows: Int,
) {
    COMFORTABLE("4×5 Cozy", compactColumns = 4, expandedColumns = 6, mainHubRows = 5, secondaryRows = 6),
    BALANCED("5×5 Balanced", compactColumns = 5, expandedColumns = 7, mainHubRows = 5, secondaryRows = 6),
    COMPACT("5×6 Dense", compactColumns = 5, expandedColumns = 8, mainHubRows = 6, secondaryRows = 7);

    fun labelForLayout(isExpanded: Boolean): String =
        if (isExpanded) "${expandedColumns}×$mainHubRows" else "${compactColumns}×$mainHubRows"
}

@Immutable
@Serializable
data class DockConfig(
    val isEnabled: Boolean = true,
    val maxItems: Int = DEFAULT_MAX_ITEMS,
    val showLabels: Boolean = false,
    val backgroundStyle: DockBackgroundStyle = DockBackgroundStyle.FROSTED_GLASS,
    val cornerRadiusDp: Float = DEFAULT_CORNER_RADIUS_DP,
    val pinnedEntries: List<String> = emptyList(),
    val useCustomPinnedEntries: Boolean = false,
) {
    fun sanitized(): DockConfig {
        val cleanedEntries = pinnedEntries
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_ITEMS)
        return copy(
            maxItems = maxItems.coerceIn(MIN_ITEMS, MAX_ITEMS),
            cornerRadiusDp = cornerRadiusDp.coerceIn(MIN_CORNER_RADIUS_DP, MAX_CORNER_RADIUS_DP),
            pinnedEntries = cleanedEntries,
            useCustomPinnedEntries = useCustomPinnedEntries || cleanedEntries.isNotEmpty(),
        )
    }

    companion object {
        const val MIN_ITEMS = 3
        const val MAX_ITEMS = 6
        const val DEFAULT_MAX_ITEMS = 5
        const val MIN_CORNER_RADIUS_DP = 0f
        const val MAX_CORNER_RADIUS_DP = 36f
        const val DEFAULT_CORNER_RADIUS_DP = 28f
    }
}

@Immutable
@Serializable
data class LauncherTheme(
    val fontChoice: FontChoice = FontChoice.System(),
    val rowSpacingDp: Float = 4f,
    val textAlignment: LauncherTextAlignment = LauncherTextAlignment.LEFT,
    val scrollbarSide: ScrollbarSide = ScrollbarSide.RIGHT,
    val iconStyle: IconStyle = IconStyle.FULL_COLOR,
    val iconPackPackageName: String? = null,
    val appOverrides: Map<String, AppOverride> = emptyMap(),
    val pages: List<LauncherPage> = defaultPages(),
    val showHomeDock: Boolean = true,
    val drawerSortMode: DrawerSortMode = DrawerSortMode.ALPHABETICAL,
    val dockConfig: DockConfig = DockConfig(),
    val customIconPack: CustomIconPackConfig = CustomIconPackConfig(),
    val homePageId: String = MAIN_HUB_PAGE_ID,
    val showDailyUsageBadges: Boolean = true,
    val headerWidget: HeaderWidgetConfig = HeaderWidgetConfig(),
    val homeGridDensity: HomeGridDensity = HomeGridDensity.COMFORTABLE,
) {
    val widgetHubPages: List<LauncherPage>
        get() = pages.filter { it.pageType == LauncherPageType.WIDGET_HUB }

    val appListPageIndex: Int
        get() = pages.indexOfFirst { it.pageType == LauncherPageType.APP_LIST }.coerceAtLeast(0)

    val homePageIndex: Int
        get() = pages.indexOfFirst { it.pageId == homePageId }.coerceAtLeast(0)

    val primaryHubPageId: String?
        get() = pages.firstOrNull {
            it.pageType == LauncherPageType.WIDGET_HUB && it.pageId == MAIN_HUB_PAGE_ID
        }?.pageId
            ?: pages.firstOrNull {
                it.pageType == LauncherPageType.WIDGET_HUB && it.pageId == homePageId
            }?.pageId
            ?: pages.firstOrNull { it.pageType == LauncherPageType.WIDGET_HUB }?.pageId

    fun sanitized(): LauncherTheme {
        val cleanedOverrides = buildMap {
            for ((key, override) in appOverrides) {
                val trimmedKey = key.trim()
                if (trimmedKey.isEmpty()) continue
                val cleaned = override.copy(
                    customLabel = override.customLabel?.trim()?.takeIf { it.isNotEmpty() },
                )
                if (!cleaned.isDefault) {
                    put(trimmedKey, cleaned)
                }
            }
        }

        val seenIds = mutableSetOf<String>()
        val cleanedPages = mutableListOf<LauncherPage>()
        var hasAppList = false
        var widgetHubCount = 0
        var widgetCounter = 1

        for (page in pages) {
            when (page.pageType) {
                LauncherPageType.APP_LIST -> {
                    if (hasAppList) continue
                    hasAppList = true
                    var candidateId = page.pageId.trim().takeIf { it.isNotEmpty() } ?: APP_LIST_PAGE_ID
                    if (!seenIds.add(candidateId)) {
                        var suffix = 1
                        while (!seenIds.add("${APP_LIST_PAGE_ID}_$suffix")) {
                            suffix++
                        }
                        candidateId = "${APP_LIST_PAGE_ID}_$suffix"
                    }
                    val cleanedTitle = page.title.trim().takeIf { it.isNotEmpty() } ?: "App List"
                    cleanedPages.add(
                        LauncherPage(
                            pageId = candidateId,
                            pageType = LauncherPageType.APP_LIST,
                            title = cleanedTitle,
                        ),
                    )
                }

                LauncherPageType.WIDGET_HUB -> {
                    if (widgetHubCount >= MAX_PAGES - 1) continue
                    var candidateId = page.pageId.trim().takeIf { it.isNotEmpty() }
                        ?: if (widgetCounter == 1 && MAIN_HUB_PAGE_ID !in seenIds) {
                            MAIN_HUB_PAGE_ID
                        } else {
                            "widget_$widgetCounter"
                        }
                    if (!seenIds.add(candidateId)) {
                        var suffix = widgetCounter
                        while (!seenIds.add("widget_$suffix")) {
                            suffix++
                        }
                        candidateId = "widget_$suffix"
                    }
                    val cleanedTitle = page.title.trim().takeIf { it.isNotEmpty() }
                        ?: if (candidateId == MAIN_HUB_PAGE_ID) "Home" else "Widget Page $widgetCounter"
                    cleanedPages.add(
                        LauncherPage(
                            pageId = candidateId,
                            pageType = LauncherPageType.WIDGET_HUB,
                            title = cleanedTitle,
                        ),
                    )
                    widgetHubCount++
                    widgetCounter++
                }
            }
        }

        if (!hasAppList) {
            var candidateId = APP_LIST_PAGE_ID
            if (!seenIds.add(candidateId)) {
                var suffix = 1
                while (!seenIds.add("${APP_LIST_PAGE_ID}_$suffix")) {
                    suffix++
                }
                candidateId = "${APP_LIST_PAGE_ID}_$suffix"
            }
            cleanedPages.add(
                LauncherPage(
                    pageId = candidateId,
                    pageType = LauncherPageType.APP_LIST,
                    title = "App List",
                ),
            )
        }

        val finalPages = cleanedPages.ifEmpty { defaultPages() }
        val normalizedHomePageId = homePageId.trim().takeIf { candidate ->
            candidate.isNotEmpty() && finalPages.any { it.pageId == candidate }
        }
            ?: finalPages.firstOrNull { it.pageId == MAIN_HUB_PAGE_ID }?.pageId
            ?: finalPages.firstOrNull { it.pageType == LauncherPageType.WIDGET_HUB }?.pageId
            ?: finalPages.first().pageId

        val cleanedDockConfig = dockConfig.sanitized()
        return copy(
            rowSpacingDp = rowSpacingDp.coerceIn(MIN_ROW_SPACING_DP, MAX_ROW_SPACING_DP),
            iconPackPackageName = iconPackPackageName?.trim()?.takeIf { it.isNotEmpty() },
            appOverrides = cleanedOverrides,
            pages = finalPages,
            dockConfig = cleanedDockConfig,
            showHomeDock = cleanedDockConfig.isEnabled,
            customIconPack = customIconPack.sanitized(),
            homePageId = normalizedHomePageId,
            headerWidget = headerWidget.sanitized(),
        )
    }

    companion object {
        const val MIN_ROW_SPACING_DP = 0f
        const val MAX_ROW_SPACING_DP = 24f
        const val MIN_PAGES = 1
        const val MAX_PAGES = 7
        const val MAIN_HUB_PAGE_ID = "main_hub"
        const val APP_LIST_PAGE_ID = "app_list"
        const val LEGACY_PAGE_ID_PREFIX = "legacy_page_"

        fun defaultPages(): List<LauncherPage> = listOf(
            LauncherPage(
                pageId = MAIN_HUB_PAGE_ID,
                pageType = LauncherPageType.WIDGET_HUB,
                title = "Home",
            ),
            LauncherPage(
                pageId = APP_LIST_PAGE_ID,
                pageType = LauncherPageType.APP_LIST,
                title = "App List",
            ),
        )
    }
}

@Immutable
@Serializable
data class LauncherThemeConfig(
    val schemaVersion: Int = 1,
    val independentCoverAndInnerLayouts: Boolean = false,
    val compactTheme: LauncherTheme = LauncherTheme(),
    val expandedTheme: LauncherTheme = LauncherTheme(),
    val savedIconPackPresets: List<CustomIconPackPreset> = emptyList(),
    val calendarPackageOverride: String? = null,
    val clockPackageOverride: String? = null,
) {
    fun themeFor(isExpandedLayout: Boolean): LauncherTheme =
        if (independentCoverAndInnerLayouts && isExpandedLayout) expandedTheme else compactTheme

    fun sanitized(): LauncherThemeConfig {
        val cleanedPresets = savedIconPackPresets
            .map { it.sanitized() }
            .filter { it.id.isNotEmpty() && it.name.isNotEmpty() }
            .distinctBy { it.id }
        return copy(
            compactTheme = compactTheme.sanitized(),
            expandedTheme = expandedTheme.sanitized(),
            savedIconPackPresets = cleanedPresets,
            calendarPackageOverride = calendarPackageOverride?.trim()?.takeIf { it.isNotEmpty() },
            clockPackageOverride = clockPackageOverride?.trim()?.takeIf { it.isNotEmpty() },
        )
    }
}
