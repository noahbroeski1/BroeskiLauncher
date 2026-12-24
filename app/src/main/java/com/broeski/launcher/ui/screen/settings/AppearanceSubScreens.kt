package com.broeski.launcher.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.components.CustomIconStudioSection
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeTypographySubScreen(
    uiState: LauncherUiState,
    previewApps: List<AppInfo>,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onSelectSystemFont: (SystemFont) -> Unit,
    onLaunchFontPicker: () -> Unit,
    onUpdateRowSpacing: (Float) -> Unit,
    onSelectTextAlignment: (LauncherTextAlignment) -> Unit,
    onSelectScrollbarSide: (ScrollbarSide) -> Unit,
    onSelectHomeGridDensity: (HomeGridDensity) -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_wallpaper") {
            WallpaperSettingsCard(
                onOpenSystemWallpaper = { launchSystemWallpaperPicker(context) },
            )
        }

        item(key = "section_live_preview") {
            SettingsSectionCard(title = "Live Preview") {
                BroeskiLauncherTheme(fontFamily = uiState.editingFontFamily) {
                    LiveThemePreviewCard(
                        theme = editingTheme,
                        previewApps = previewApps,
                    )
                }
            }
        }

        item(key = "section_font") {
            SettingsSectionCard(title = "Font") {
                ThemeFontSelectionContent(
                    theme = editingTheme,
                    onSelectSystemFont = onSelectSystemFont,
                    onLaunchFontPicker = onLaunchFontPicker,
                )
            }
        }

        item(key = "section_layout") {
            SettingsSectionCard(title = "Layout & Alignment") {
                AppListTypographyLayoutContent(
                    theme = editingTheme,
                    onUpdateRowSpacing = onUpdateRowSpacing,
                    onSelectTextAlignment = onSelectTextAlignment,
                    onSelectScrollbarSide = onSelectScrollbarSide,
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Home grid density",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                HomeGridDensityContent(
                    selectedDensity = editingTheme.homeGridDensity,
                    isExpandedLayout = uiState.editingLayoutTarget == ThemeLayoutTarget.EXPANDED,
                    onSelectHomeGridDensity = onSelectHomeGridDensity,
                )
            }
        }

        item(key = "section_icons") {
            SettingsSectionCard(title = "Icons & Icon Packs") {
                IconStyleAndPackContent(
                    theme = editingTheme,
                    installedIconPacks = uiState.installedIconPacks,
                    onSelectIconStyle = onSelectIconStyle,
                    onSelectIconPack = onSelectIconPack,
                    onRefreshIconPacks = onRefreshIconPacks,
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CustomIconStudioSubScreen(
    uiState: LauncherUiState,
    studioPreviewApps: List<AppInfo>,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onApplyCustomIconPackPreset: (CustomIconPackPreset) -> Unit,
    onSaveCustomIconPackPreset: (String) -> Unit,
    onDeleteCustomIconPackPreset: (String) -> Unit,
    composeCustomIconPreviews: suspend (List<AppInfo>, CustomIconPackConfig) -> Map<String, ImageBitmap>,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onExportThemeJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_custom_icon_studio") {
            SettingsSectionCard(title = "Material 3 Icon Pack Creator") {
                CustomIconStudioSection(
                    config = uiState.editingTheme.customIconPack,
                    savedPresets = uiState.themeConfig.savedIconPackPresets,
                    previewApps = studioPreviewApps,
                    wallpaperPalette = uiState.wallpaperIconPalette,
                    resolveColorArgb = resolveCustomColorArgb,
                    composePreviewIcons = composeCustomIconPreviews,
                    onUpdateConfig = onUpdateCustomIconPack,
                    onPullFromWallpaper = onPullIconColorsFromWallpaper,
                    onApplyPreset = onApplyCustomIconPackPreset,
                    onSavePreset = onSaveCustomIconPackPreset,
                    onDeletePreset = onDeleteCustomIconPackPreset,
                    onExportThemeJson = onExportThemeJson,
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomBarSubScreen(
    uiState: LauncherUiState,
    previewApps: List<AppInfo>,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onUpdateDockConfig: ((DockConfig) -> DockConfig) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onResetDockToDefaults: () -> Unit,
    onOpenDockAppPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val editingTheme = uiState.editingTheme
    val dockConfig = editingTheme.dockConfig

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.themeConfig.independentCoverAndInnerLayouts) {
            item(key = "layout_target_bar") {
                EditingLayoutTargetBar(
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "section_bottom_bar") {
            SettingsSectionCard(title = "Bottom Bar (Dock)") {
                DockSettingsContent(
                    dockConfig = dockConfig,
                    dockApps = uiState.dockApps,
                    previewApps = previewApps,
                    iconStyle = editingTheme.iconStyle,
                    iconSizeDp = editingTheme.customIconPack.iconSizeDp.dp,
                    isCustomIconPackEnabled = editingTheme.customIconPack.isEnabled,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onUpdateDockConfig = onUpdateDockConfig,
                    onMoveDockItem = onMoveDockItem,
                    onRemoveAppFromDock = onRemoveAppFromDock,
                    onResetDockToDefaults = onResetDockToDefaults,
                    onOpenDockAppPicker = onOpenDockAppPicker,
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoldableLayoutsSubScreen(
    uiState: LauncherUiState,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "section_foldable_layouts") {
            SettingsSectionCard(title = "Foldable Layouts") {
                FoldableLayoutsContent(
                    independentLayouts = uiState.themeConfig.independentCoverAndInnerLayouts,
                    editingLayoutTarget = uiState.editingLayoutTarget,
                    isExpandedLayout = uiState.isExpandedLayout,
                    onToggleIndependentLayouts = onToggleIndependentLayouts,
                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
