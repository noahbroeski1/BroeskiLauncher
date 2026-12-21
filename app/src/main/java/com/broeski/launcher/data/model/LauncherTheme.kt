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
        return copy(
            rowSpacingDp = rowSpacingDp.coerceIn(MIN_ROW_SPACING_DP, MAX_ROW_SPACING_DP),
            iconPackPackageName = iconPackPackageName?.trim()?.takeIf { it.isNotEmpty() },
            appOverrides = cleanedOverrides,
        )
    }

    companion object {
        const val MIN_ROW_SPACING_DP = 0f
        const val MAX_ROW_SPACING_DP = 24f
    }
}

@Immutable
@Serializable
data class LauncherThemeConfig(
    val schemaVersion: Int = 1,
    val independentCoverAndInnerLayouts: Boolean = false,
    val compactTheme: LauncherTheme = LauncherTheme(),
    val expandedTheme: LauncherTheme = LauncherTheme(),
) {
    fun themeFor(isExpandedLayout: Boolean): LauncherTheme =
        if (independentCoverAndInnerLayouts && isExpandedLayout) expandedTheme else compactTheme

    fun sanitized(): LauncherThemeConfig = copy(
        compactTheme = compactTheme.sanitized(),
        expandedTheme = expandedTheme.sanitized(),
    )
}
