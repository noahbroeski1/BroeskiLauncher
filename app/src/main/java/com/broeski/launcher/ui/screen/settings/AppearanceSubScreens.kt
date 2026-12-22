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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockBackgroundStyle
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.components.CustomIconStudioSection
import com.broeski.launcher.ui.components.HomeDockBar
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlin.math.roundToInt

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
                val currentSystemFont = (editingTheme.fontChoice as? FontChoice.System)?.family
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SystemFont.entries.forEach { systemFont ->
                        FilterChip(
                            selected = currentSystemFont == systemFont,
                            onClick = { onSelectSystemFont(systemFont) },
                            label = { Text(systemFont.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val customFont = editingTheme.fontChoice as? FontChoice.Custom
                if (customFont != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active Custom Font",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = customFont.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onSelectSystemFont(SystemFont.DEFAULT) },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear custom font",
                                    tint = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onLaunchFontPicker,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import .ttf / .otf Font")
                }
            }
        }

        item(key = "section_layout") {
            SettingsSectionCard(title = "Layout & Alignment") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Row spacing",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "${editingTheme.rowSpacingDp.roundToInt()} dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = editingTheme.rowSpacingDp,
                    onValueChange = onUpdateRowSpacing,
                    valueRange = LauncherTheme.MIN_ROW_SPACING_DP..LauncherTheme.MAX_ROW_SPACING_DP,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Text alignment",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LauncherTextAlignment.entries.forEach { alignment ->
                        FilterChip(
                            selected = editingTheme.textAlignment == alignment,
                            onClick = { onSelectTextAlignment(alignment) },
                            label = { Text(alignment.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Wave scrollbar side",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScrollbarSide.entries.forEach { side ->
                        FilterChip(
                            selected = editingTheme.scrollbarSide == side,
                            onClick = { onSelectScrollbarSide(side) },
                            label = { Text(side.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Home grid density",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeGridDensity.entries.forEach { density ->
                        FilterChip(
                            selected = editingTheme.homeGridDensity == density,
                            onClick = { onSelectHomeGridDensity(density) },
                            label = { Text(density.displayName) },
                        )
                    }
                }
            }
        }

        item(key = "section_icons") {
            SettingsSectionCard(title = "Icons & Icon Packs") {
                if (editingTheme.customIconPack.isEnabled) {
                    Text(
                        text = "Custom Icon Studio is active and overrides third-party icon packs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                Text(
                    text = "Icon style",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconStyle.entries.forEach { style ->
                        FilterChip(
                            selected = editingTheme.iconStyle == style,
                            onClick = { onSelectIconStyle(style) },
                            label = { Text(style.displayName) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Icon pack (ADW)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Queries org.adw.launcher.THEMES packs",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                    IconButton(onClick = onRefreshIconPacks) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh icon packs",
                            tint = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                IconPackRow(
                    label = "System Default",
                    packageName = null,
                    iconPack = null,
                    selected = editingTheme.iconPackPackageName == null,
                    onClick = { onSelectIconPack(null) },
                )

                if (uiState.installedIconPacks.isEmpty()) {
                    Text(
                        text = "No third-party icon packs detected on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    uiState.installedIconPacks.forEach { pack ->
                        IconPackRow(
                            label = pack.label,
                            packageName = pack.packageName,
                            iconPack = pack,
                            selected = editingTheme.iconPackPackageName == pack.packageName,
                            onClick = { onSelectIconPack(pack.packageName) },
                        )
                    }
                }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Enable Bottom Bar (Dock)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Show pinned quick-launch apps at the bottom of the Home screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                    Switch(
                        checked = dockConfig.isEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateDockConfig { it.copy(isEnabled = enabled) }
                        },
                    )
                }

                if (dockConfig.isEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1E2233), Color(0xFF2B2444)),
                                ),
                            )
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (dockConfig.useCustomPinnedEntries && uiState.dockApps.isEmpty()) {
                            Text(
                                text = "Dock collapsed (0 apps pinned)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        } else {
                            HomeDockBar(
                                dockApps = uiState.dockApps.ifEmpty { previewApps },
                                dockConfig = dockConfig,
                                iconStyle = editingTheme.iconStyle,
                                showAppListShortcut = !uiState.isExpandedLayout,
                                resolveUsageBadge = { null },
                                onLaunchApp = {},
                                onDockAppLongClick = { _, _ -> },
                                onOpenAppList = {},
                                isCustomIconPackEnabled = editingTheme.customIconPack.isEnabled,
                                applyNavigationBarsPadding = false,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Slots (${dockConfig.maxItems})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (DockConfig.MIN_ITEMS..DockConfig.MAX_ITEMS).forEach { count ->
                            FilterChip(
                                selected = dockConfig.maxItems == count,
                                onClick = {
                                    onUpdateDockConfig { it.copy(maxItems = count) }
                                },
                                label = { Text("$count") },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Show app labels",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                        Switch(
                            checked = dockConfig.showLabels,
                            onCheckedChange = { show ->
                                onUpdateDockConfig { it.copy(showLabels = show) }
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Background style",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DockBackgroundStyle.entries.forEach { style ->
                            FilterChip(
                                selected = dockConfig.backgroundStyle == style,
                                onClick = {
                                    onUpdateDockConfig { it.copy(backgroundStyle = style) }
                                },
                                label = { Text(style.displayName) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Corner radius",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "${dockConfig.cornerRadiusDp.roundToInt()} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = dockConfig.cornerRadiusDp,
                        onValueChange = { radius ->
                            onUpdateDockConfig { it.copy(cornerRadiusDp = radius) }
                        },
                        valueRange = DockConfig.MIN_CORNER_RADIUS_DP..DockConfig.MAX_CORNER_RADIUS_DP,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Pinned apps (${uiState.dockApps.size}/${dockConfig.maxItems})",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        if (dockConfig.useCustomPinnedEntries || dockConfig.pinnedEntries.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onUpdateDockConfig {
                                        it.copy(
                                            pinnedEntries = emptyList(),
                                            useCustomPinnedEntries = false,
                                        )
                                    }
                                },
                            ) {
                                Text("Use favorites")
                            }
                        }
                    }

                    uiState.dockApps.forEachIndexed { idx, app ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .then(
                                                if (editingTheme.customIconPack.isEnabled) {
                                                    Modifier
                                                } else {
                                                    Modifier.clip(RoundedCornerShape(7.dp))
                                                },
                                            ),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onMoveDockItem(app.appKey, true) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move earlier",
                                        tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveDockItem(app.appKey, false) },
                                    enabled = idx < uiState.dockApps.lastIndex,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move later",
                                        tint = if (idx < uiState.dockApps.lastIndex) {
                                            Color.White
                                        } else {
                                            Color.White.copy(alpha = 0.25f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveAppFromDock(app) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove from dock",
                                        tint = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenDockAppPicker,
                        enabled = uiState.dockApps.size < dockConfig.maxItems,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.dockApps.size >= dockConfig.maxItems) {
                                "Dock Full (${dockConfig.maxItems}/${dockConfig.maxItems})"
                            } else {
                                "Add App to Dock"
                            },
                        )
                    }
                }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Independent Cover & Inner Layouts",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Store separate themes, fonts, docks, and pages for compact and expanded screens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                    Switch(
                        checked = uiState.themeConfig.independentCoverAndInnerLayouts,
                        onCheckedChange = onToggleIndependentLayouts,
                    )
                }

                if (uiState.themeConfig.independentCoverAndInnerLayouts) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val currentDeviceLabel = if (uiState.isExpandedLayout) {
                        "Inner (Expanded)"
                    } else {
                        "Cover (Compact)"
                    }
                    Text(
                        text = "Currently active on this screen: $currentDeviceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeLayoutTarget.entries.forEach { target ->
                            FilterChip(
                                selected = uiState.editingLayoutTarget == target,
                                onClick = { onSelectEditingLayoutTarget(target) },
                                label = { Text(target.displayName) },
                                leadingIcon = if (uiState.editingLayoutTarget == target) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
