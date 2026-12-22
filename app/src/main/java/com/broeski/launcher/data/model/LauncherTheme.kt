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
enum class HomePageType(val displayName: String) {
    MAIN_HUB("Home Hub"),
    WIDGET_PAGE("Widget Page"),
}

@Immutable
@Serializable
data class HomePageConfig(
    val id: String,
    val title: String,
    val type: HomePageType = HomePageType.WIDGET_PAGE,
)

@Immutable
@Serializable
data class AppOverride(
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isPinnedFavorite: Boolean = false,
) {
    val isDefault: Boolean
        get() = customLabel.isNullOrBlank() && !isHidden && !isPinnedFavorite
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

@Immutable
@Serializable
data class DockConfig(
    val isEnabled: Boolean = true,
    val maxItems: Int = DEFAULT_MAX_ITEMS,
    val showLabels: Boolean = false,
    val backgroundStyle: DockBackgroundStyle = DockBackgroundStyle.FROSTED_GLASS,
    val cornerRadiusDp: Float = DEFAULT_CORNER_RADIUS_DP,
    val pinnedEntries: List<String> = emptyList(),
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
    val homePages: List<HomePageConfig> = defaultHomePages(),
    val showHomeDock: Boolean = true,
    val drawerSortMode: DrawerSortMode = DrawerSortMode.ALPHABETICAL,
    val dockConfig: DockConfig = DockConfig(),
    val customIconPack: CustomIconPackConfig = CustomIconPackConfig(),
    val defaultHomePageIndex: Int = 0,
    val showDailyUsageBadges: Boolean = true,
) {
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

        val mainHub = homePages.firstOrNull { it.type == HomePageType.MAIN_HUB }
        val normalizedMainHub = HomePageConfig(
            id = mainHub?.id?.trim()?.takeIf { it.isNotEmpty() } ?: MAIN_HUB_PAGE_ID,
            title = mainHub?.title?.trim()?.takeIf { it.isNotEmpty() } ?: "Home",
            type = HomePageType.MAIN_HUB,
        )

        val seenIds = mutableSetOf(normalizedMainHub.id)
        val cleanedWidgetPages = mutableListOf<HomePageConfig>()
        var widgetCounter = 1
        for (page in homePages) {
            if (page.type != HomePageType.WIDGET_PAGE) continue
            if (cleanedWidgetPages.size >= MAX_HOME_PAGES - 1) break
            var candidateId = page.id.trim().takeIf { it.isNotEmpty() } ?: "widget_$widgetCounter"
            if (!seenIds.add(candidateId)) {
                var suffix = widgetCounter
                while (!seenIds.add("widget_$suffix")) {
                    suffix++
                }
                candidateId = "widget_$suffix"
            }
            val cleanedTitle = page.title.trim().takeIf { it.isNotEmpty() }
                ?: "Widget Page $widgetCounter"
            cleanedWidgetPages.add(
                HomePageConfig(
                    id = candidateId,
                    title = cleanedTitle,
                    type = HomePageType.WIDGET_PAGE,
                ),
            )
            widgetCounter++
        }

        val finalHomePages = listOf(normalizedMainHub) + cleanedWidgetPages
        val cleanedDockConfig = dockConfig.sanitized()
        return copy(
            rowSpacingDp = rowSpacingDp.coerceIn(MIN_ROW_SPACING_DP, MAX_ROW_SPACING_DP),
            iconPackPackageName = iconPackPackageName?.trim()?.takeIf { it.isNotEmpty() },
            appOverrides = cleanedOverrides,
            homePages = finalHomePages,
            dockConfig = cleanedDockConfig,
            showHomeDock = cleanedDockConfig.isEnabled,
            customIconPack = customIconPack.sanitized(),
            defaultHomePageIndex = defaultHomePageIndex.coerceIn(0, (finalHomePages.size - 1).coerceAtLeast(0)),
        )
    }

    companion object {
        const val MIN_ROW_SPACING_DP = 0f
        const val MAX_ROW_SPACING_DP = 24f
        const val MIN_HOME_PAGES = 1
        const val MAX_HOME_PAGES = 6 // Page 0 (Main Hub) + up to 5 extra widget pages; App List is always rightmost
        const val MAIN_HUB_PAGE_ID = "main_hub"

        fun defaultHomePages(): List<HomePageConfig> = listOf(
            HomePageConfig(
                id = MAIN_HUB_PAGE_ID,
                title = "Home",
                type = HomePageType.MAIN_HUB,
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
        )
    }
}
