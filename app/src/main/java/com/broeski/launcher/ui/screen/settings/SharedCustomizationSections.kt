package com.broeski.launcher.ui.screen.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.iconpack.WallpaperIconPalette
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockBackgroundStyle
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetFont
import com.broeski.launcher.data.model.HeaderWidgetStyle
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.components.CustomIconStudioSection
import com.broeski.launcher.ui.components.HomeDockBar
import com.broeski.launcher.ui.components.HomeHeaderWidget
import com.broeski.launcher.ui.theme.rememberWallpaperPreviewSnapshot
import kotlin.math.roundToInt

fun launchSystemWallpaperPicker(context: Context) {
    val baseIntent = Intent(Intent.ACTION_SET_WALLPAPER)
    val chooser = Intent.createChooser(baseIntent, "Choose Wallpaper").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching {
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
    if (!launched) {
        runCatching {
            context.startActivity(baseIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
fun WallpaperSettingsCard(
    onOpenSystemWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wallpaperPreview = rememberWallpaperPreviewSnapshot()
    val wallpaperSummary = if (wallpaperPreview.isLiveWallpaper) {
        wallpaperPreview.liveWallpaperLabel?.let { "Live • $it" }
            ?: "Live wallpaper active"
    } else {
        "Current • ${if (wallpaperPreview.isLight) "Light" else "Dark"} wallpaper"
    }
    val wallpaperThumbBrush = remember(wallpaperPreview.colors) {
        Brush.linearGradient(colors = wallpaperPreview.colors)
    }

    SettingsSectionCard(title = "Wallpaper", modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenSystemWallpaper),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 78.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(wallpaperThumbBrush)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                    ) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f),
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.22f, size.height * 0.26f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = size.minDimension * 0.34f,
                            center = Offset(size.width * 0.80f, size.height * 0.72f),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .padding(horizontal = 7.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 22.dp, height = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.72f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 30.dp, height = 5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.48f)),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Change Wallpaper",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = wallpaperSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Tap to open system wallpaper picker",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.58f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        wallpaperPreview.colors.take(3).forEach { swatchColor ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderWidgetPreviewBanner(
    headerConfig: HeaderWidgetConfig,
    headerFontFamily: FontFamily,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1D2234), Color(0xFF2B2244), Color(0xFF151822)),
                ),
            )
            .padding(horizontal = 16.dp, vertical = if (compactPreview) 14.dp else 18.dp),
    ) {
        if (headerConfig.isEnabled) {
            HomeHeaderWidget(
                config = headerConfig,
                fontFamily = headerFontFamily,
                interactive = false,
                compactPreview = compactPreview,
            )
        } else {
            Text(
                text = "Built-in header widget is hidden.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.62f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderWidgetControlsContent(
    headerConfig: HeaderWidgetConfig,
    onUpdateHeaderWidgetConfig: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onLaunchHeaderFontPicker: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = "Show Built-In Header Widget",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            Text(
                text = "Turn off for a blank Home canvas or a third-party clock widget.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.68f),
            )
        }
        Switch(
            checked = headerConfig.isEnabled,
            onCheckedChange = { enabled ->
                onUpdateHeaderWidgetConfig { it.copy(isEnabled = enabled) }
            },
        )
    }

    if (headerConfig.isEnabled) {
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Show Live Battery",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = "Displays live percentage and charging indicator.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.68f),
                )
            }
            Switch(
                checked = headerConfig.showBattery,
                onCheckedChange = { show ->
                    onUpdateHeaderWidgetConfig { it.copy(showBattery = show) }
                },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Design Preset",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeaderWidgetStyle.entries.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPresets.forEach { preset ->
                        HeaderPresetTile(
                            style = preset,
                            selected = headerConfig.style == preset,
                            onClick = {
                                onUpdateHeaderWidgetConfig { current ->
                                    if (preset == HeaderWidgetStyle.EDITORIAL_SERIF) {
                                        current.copy(
                                            style = preset,
                                            font = HeaderWidgetFont.SERIF,
                                        )
                                    } else {
                                        current.copy(style = preset)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Font Family",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeaderWidgetFont.entries.forEach { fontOption ->
                val label = if (fontOption == HeaderWidgetFont.CUSTOM &&
                    !headerConfig.customFontDisplayName.isNullOrBlank()
                ) {
                    headerConfig.customFontDisplayName
                } else {
                    fontOption.displayName
                }
                FilterChip(
                    selected = headerConfig.font == fontOption,
                    onClick = {
                        if (fontOption == HeaderWidgetFont.CUSTOM &&
                            headerConfig.customFontUri.isNullOrBlank()
                        ) {
                            onLaunchHeaderFontPicker()
                        } else {
                            onUpdateHeaderWidgetConfig { it.copy(font = fontOption) }
                        }
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onLaunchHeaderFontPicker,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import .ttf / .otf Header Font")
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Alignment",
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
                    selected = headerConfig.alignment == alignment,
                    onClick = {
                        onUpdateHeaderWidgetConfig { it.copy(alignment = alignment) }
                    },
                    label = { Text(alignment.displayName) },
                )
            }
        }
    }
}

@Composable
private fun HeaderPresetTile(
    style: HeaderWidgetStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.05f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                Color.White.copy(alpha = 0.12f)
            },
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val barColor = if (selected) Color.White else Color.White.copy(alpha = 0.72f)
            val subColor = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.42f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                when (style) {
                    HeaderWidgetStyle.MINIMAL_STACK -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(width = 28.dp, height = 7.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Box(Modifier.size(width = 46.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                            Box(Modifier.size(width = 20.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor.copy(alpha = 0.7f)))
                        }
                    }

                    HeaderWidgetStyle.SPLIT_BAR -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(width = 28.dp, height = 9.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.size(width = 30.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                                Box(Modifier.size(width = 22.dp, height = 6.dp).clip(RoundedCornerShape(999.dp)).background(subColor.copy(alpha = 0.55f)))
                            }
                        }
                    }

                    HeaderWidgetStyle.EDITORIAL_SERIF -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(width = 34.dp, height = 10.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Box(Modifier.size(width = 14.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(subColor))
                            Box(Modifier.size(width = 48.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor.copy(alpha = 0.72f)))
                        }
                    }

                    HeaderWidgetStyle.COMPACT_PILL -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = subColor.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, subColor.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(width = 16.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(barColor))
                                Box(Modifier.size(width = 22.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                                Box(Modifier.size(width = 10.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(barColor.copy(alpha = 0.75f)))
                            }
                        }
                    }
                }
            }
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeFontSelectionContent(
    theme: LauncherTheme,
    onSelectSystemFont: (SystemFont) -> Unit,
    onLaunchFontPicker: () -> Unit,
) {
    val currentSystemFont = (theme.fontChoice as? FontChoice.System)?.family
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

    val customFont = theme.fontChoice as? FontChoice.Custom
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconStyleAndPackContent(
    theme: LauncherTheme,
    installedIconPacks: List<IconPackInfo>,
    onSelectIconStyle: (IconStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
) {
    if (theme.customIconPack.isEnabled) {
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
                selected = theme.iconStyle == style,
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
        selected = theme.iconPackPackageName == null,
        onClick = { onSelectIconPack(null) },
    )

    if (installedIconPacks.isEmpty()) {
        Text(
            text = "No third-party icon packs detected on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 8.dp),
        )
    } else {
        installedIconPacks.forEach { pack ->
            IconPackRow(
                label = pack.label,
                packageName = pack.packageName,
                iconPack = pack,
                selected = theme.iconPackPackageName == pack.packageName,
                onClick = { onSelectIconPack(pack.packageName) },
            )
        }
    }
}

@Composable
fun HomeGridDensityContent(
    selectedDensity: HomeGridDensity,
    isExpandedLayout: Boolean,
    onSelectHomeGridDensity: (HomeGridDensity) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeGridDensity.entries.forEach { density ->
            val selected = selectedDensity == density
            val cols = if (isExpandedLayout) density.expandedColumns else density.compactColumns
            val rows = density.mainHubRows
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    Color.White.copy(alpha = 0.05f)
                },
                border = BorderStroke(
                    1.dp,
                    if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    } else {
                        Color.White.copy(alpha = 0.12f)
                    },
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectHomeGridDensity(density) },
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MiniDotGridGlyph(
                        columns = cols.coerceAtMost(6),
                        rows = rows.coerceAtMost(6),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.62f)
                        },
                    )
                    Text(
                        text = "${cols}×$rows",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniDotGridGlyph(
    columns: Int,
    rows: Int,
    tint: Color,
) {
    Canvas(modifier = Modifier.size(width = 34.dp, height = 26.dp)) {
        val cols = columns.coerceAtLeast(1)
        val rws = rows.coerceAtLeast(1)
        val stepX = size.width / cols
        val stepY = size.height / rws
        val dotSize = (minOf(stepX, stepY) * 0.52f).coerceAtLeast(2.dp.toPx())
        for (r in 0 until rws) {
            for (c in 0 until cols) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(
                        x = c * stepX + (stepX - dotSize) / 2f,
                        y = r * stepY + (stepY - dotSize) / 2f,
                    ),
                    size = Size(dotSize, dotSize),
                    cornerRadius = CornerRadius(dotSize * 0.3f, dotSize * 0.3f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockSettingsContent(
    dockConfig: DockConfig,
    dockApps: List<AppInfo>,
    previewApps: List<AppInfo>,
    iconStyle: IconStyle,
    iconSizeDp: Dp,
    isCustomIconPackEnabled: Boolean,
    isExpandedLayout: Boolean,
    onUpdateDockConfig: ((DockConfig) -> DockConfig) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onResetDockToDefaults: () -> Unit,
    onOpenDockAppPicker: () -> Unit,
    showPinnedAppsList: Boolean = true,
) {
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
            if (dockConfig.useCustomPinnedEntries && dockApps.isEmpty()) {
                Text(
                    text = "Dock collapsed (0 apps pinned)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            } else {
                HomeDockBar(
                    dockApps = dockApps.ifEmpty { previewApps },
                    dockConfig = dockConfig,
                    iconStyle = iconStyle,
                    showAppListShortcut = !isExpandedLayout,
                    resolveUsageBadge = { null },
                    onLaunchApp = {},
                    onDockAppLongClick = { _, _ -> },
                    onOpenAppList = {},
                    iconSizeDp = iconSizeDp,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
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

        if (showPinnedAppsList) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pinned apps (${dockApps.size}/${dockConfig.maxItems})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                TextButton(onClick = onResetDockToDefaults) {
                    Text("Reset defaults")
                }
            }

            dockApps.forEachIndexed { idx, app ->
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
                                        if (isCustomIconPackEnabled) {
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
                            enabled = idx < dockApps.lastIndex,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move later",
                                tint = if (idx < dockApps.lastIndex) {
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
                enabled = dockApps.size < dockConfig.maxItems,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (dockApps.size >= dockConfig.maxItems) {
                        "Dock Full (${dockConfig.maxItems}/${dockConfig.maxItems})"
                    } else {
                        "Add App to Dock"
                    },
                )
            }
        }
    }
}

@Composable
fun DockAppPickerDialog(
    dockApps: List<AppInfo>,
    allApps: List<AppInfo>,
    onAddAppToDock: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val dockedKeys = remember(dockApps) { dockApps.map { it.appKey }.toSet() }
    val availableApps = remember(allApps, dockedKeys) {
        allApps.filterNot { it.appKey in dockedKeys }
    }
    var pickerQuery by remember { mutableStateOf("") }
    val filtered = remember(availableApps, pickerQuery) {
        val q = pickerQuery.trim()
        if (q.isEmpty()) availableApps
        else availableApps.filter { it.label.contains(q, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add App to Dock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search apps...") },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = filtered,
                        key = { "dockpick_${it.appKey}" },
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddAppToDock(app)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerSortOrderContent(
    sortMode: DrawerSortMode,
    isUsageAccessGranted: Boolean,
    onSelectDrawerSortMode: (DrawerSortMode) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenCustomOrderDialog: (() -> Unit)? = null,
) {
    Text(
        text = "Sort order",
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrawerSortMode.entries.forEach { mode ->
            FilterChip(
                selected = sortMode == mode,
                onClick = { onSelectDrawerSortMode(mode) },
                label = { Text(mode.displayName) },
            )
        }
    }

    if ((sortMode == DrawerSortMode.RECENTLY_USED || sortMode == DrawerSortMode.MOST_USED) &&
        !isUsageAccessGranted
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Usage Access permission is required for ${sortMode.displayName}. Falling back to alphabetical order.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onOpenUsageAccessSettings,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Enable Usage Access")
        }
    }

    if (sortMode == DrawerSortMode.CUSTOM_ORDER && onOpenCustomOrderDialog != null) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenCustomOrderDialog,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reorder Apps")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlphabetSliderPositionContent(
    selectedPosition: AlphabetSliderPosition,
    onSelectAlphabetSliderPosition: (AlphabetSliderPosition) -> Unit,
) {
    Text(
        text = "Slider Position",
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Compact thumb-zone slider for one-handed reach, or full height.",
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.65f),
    )
    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AlphabetSliderPosition.entries.forEach { position ->
            FilterChip(
                selected = selectedPosition == position,
                onClick = { onSelectAlphabetSliderPosition(position) },
                label = { Text(position.displayName) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppListTypographyLayoutContent(
    theme: LauncherTheme,
    onUpdateRowSpacing: (Float) -> Unit,
    onSelectTextAlignment: (LauncherTextAlignment) -> Unit,
    onSelectScrollbarSide: (ScrollbarSide) -> Unit,
) {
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
            text = "${theme.rowSpacingDp.roundToInt()} dp",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Slider(
        value = theme.rowSpacingDp,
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
                selected = theme.textAlignment == alignment,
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
                selected = theme.scrollbarSide == side,
                onClick = { onSelectScrollbarSide(side) },
                label = { Text(side.displayName) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoldableLayoutsContent(
    independentLayouts: Boolean,
    editingLayoutTarget: ThemeLayoutTarget,
    isExpandedLayout: Boolean,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
) {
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
            checked = independentLayouts,
            onCheckedChange = onToggleIndependentLayouts,
        )
    }

    if (independentLayouts) {
        Spacer(modifier = Modifier.height(14.dp))
        val currentDeviceLabel = if (isExpandedLayout) {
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
                    selected = editingLayoutTarget == target,
                    onClick = { onSelectEditingLayoutTarget(target) },
                    label = { Text(target.displayName) },
                    leadingIcon = if (editingLayoutTarget == target) {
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

@Composable
fun PageManagerShortcutCard(
    theme: LauncherTheme,
    onOpenPageManager: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        SettingsHubRow(
            icon = Icons.Rounded.Home,
            title = "Page Manager",
            subtitle = "Home: ${theme.displayTitleForPageId(theme.homePageId)} • ${theme.pages.size} ${if (theme.pages.size == 1) "page" else "pages"}",
            onClick = onOpenPageManager,
        )
    }
}

@Composable
fun AppearanceCustomizationSection(
    theme: LauncherTheme,
    headerFontFamily: FontFamily,
    savedPresets: List<CustomIconPackPreset>,
    previewApps: List<AppInfo>,
    installedIconPacks: List<IconPackInfo>,
    wallpaperPalette: WallpaperIconPalette,
    resolveColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    composePreviewIcons: suspend (List<AppInfo>, CustomIconPackConfig) -> Map<String, ImageBitmap>,
    onUpdateHeaderWidgetConfig: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onLaunchHeaderFontPicker: () -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onApplyPreset: (CustomIconPackPreset) -> Unit,
    onSavePreset: (name: String) -> Unit,
    onDeletePreset: (presetId: String) -> Unit,
    onExportThemeJson: () -> Unit,
    onSelectSystemFont: (SystemFont) -> Unit,
    onLaunchThemeFontPicker: () -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var iconsExpanded by rememberSaveable { mutableStateOf(true) }
    var headerExpanded by rememberSaveable { mutableStateOf(false) }
    var themeExpanded by rememberSaveable { mutableStateOf(false) }

    val iconConfig = theme.customIconPack
    val iconsSubtitle = if (iconConfig.isEnabled) {
        "Active • ${iconConfig.iconShape.displayName} • ${iconConfig.iconSizeDp.roundToInt()}dp"
    } else {
        "${iconConfig.iconSizeDp.roundToInt()}dp • Custom colors off"
    }
    val headerSubtitle = if (theme.headerWidget.isEnabled) {
        "On • ${theme.headerWidget.style.displayName}" +
            if (theme.headerWidget.showBattery) " • Battery" else ""
    } else {
        "Hidden"
    }
    val fontLabel = when (val choice = theme.fontChoice) {
        is FontChoice.System -> choice.family.displayName
        is FontChoice.Custom -> choice.displayName
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WallpaperSettingsCard(
            onOpenSystemWallpaper = { launchSystemWallpaperPicker(context) },
        )

        ExpandableSettingsSectionCard(
            title = "Custom Icon Studio",
            subtitle = iconsSubtitle,
            expanded = iconsExpanded,
            onToggle = { iconsExpanded = !iconsExpanded },
        ) {
            CustomIconStudioSection(
                config = iconConfig,
                savedPresets = savedPresets,
                previewApps = previewApps,
                wallpaperPalette = wallpaperPalette,
                resolveColorArgb = resolveColorArgb,
                composePreviewIcons = composePreviewIcons,
                onUpdateConfig = onUpdateCustomIconPack,
                onPullFromWallpaper = onPullIconColorsFromWallpaper,
                onApplyPreset = onApplyPreset,
                onSavePreset = onSavePreset,
                onDeletePreset = onDeletePreset,
                onExportThemeJson = onExportThemeJson,
            )
        }

        ExpandableSettingsSectionCard(
            title = "Clock & Header Widget",
            subtitle = headerSubtitle,
            expanded = headerExpanded,
            onToggle = { headerExpanded = !headerExpanded },
        ) {
            HeaderWidgetPreviewBanner(
                headerConfig = theme.headerWidget,
                headerFontFamily = headerFontFamily,
                compactPreview = true,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HeaderWidgetControlsContent(
                headerConfig = theme.headerWidget,
                onUpdateHeaderWidgetConfig = onUpdateHeaderWidgetConfig,
                onLaunchHeaderFontPicker = onLaunchHeaderFontPicker,
            )
        }

        ExpandableSettingsSectionCard(
            title = "Theme & Typography",
            subtitle = "$fontLabel • ${theme.iconStyle.displayName}",
            expanded = themeExpanded,
            onToggle = { themeExpanded = !themeExpanded },
        ) {
            ThemeFontSelectionContent(
                theme = theme,
                onSelectSystemFont = onSelectSystemFont,
                onLaunchFontPicker = onLaunchThemeFontPicker,
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))
            IconStyleAndPackContent(
                theme = theme,
                installedIconPacks = installedIconPacks,
                onSelectIconStyle = onSelectIconStyle,
                onSelectIconPack = onSelectIconPack,
                onRefreshIconPacks = onRefreshIconPacks,
            )
        }
    }
}

@Composable
fun FunctionalityLayoutSection(
    theme: LauncherTheme,
    dockApps: List<AppInfo>,
    previewApps: List<AppInfo>,
    isExpandedLayout: Boolean,
    isUsageAccessGranted: Boolean,
    independentCoverAndInnerLayouts: Boolean,
    editingLayoutTarget: ThemeLayoutTarget,
    onOpenPageManager: () -> Unit,
    onSelectHomeGridDensity: (HomeGridDensity) -> Unit,
    onUpdateDockConfig: ((DockConfig) -> DockConfig) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onResetDockToDefaults: () -> Unit,
    onOpenDockAppPicker: () -> Unit,
    onSelectAlphabetSliderPosition: (AlphabetSliderPosition) -> Unit,
    onSelectDrawerSortMode: (DrawerSortMode) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onUpdateRowSpacing: (Float) -> Unit,
    onSelectTextAlignment: (LauncherTextAlignment) -> Unit,
    onSelectScrollbarSide: (ScrollbarSide) -> Unit,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onToggleDailyUsageBadges: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dockExpanded by rememberSaveable { mutableStateOf(true) }
    var appListExpanded by rememberSaveable { mutableStateOf(false) }

    val dockSubtitle = if (theme.dockConfig.isEnabled) {
        "On • ${dockApps.size}/${theme.dockConfig.maxItems} slots • ${theme.dockConfig.backgroundStyle.displayName}"
    } else {
        "Off"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageManagerShortcutCard(
            theme = theme,
            onOpenPageManager = onOpenPageManager,
        )

        SettingsSectionCard(title = "Grid Density") {
            HomeGridDensityContent(
                selectedDensity = theme.homeGridDensity,
                isExpandedLayout = isExpandedLayout,
                onSelectHomeGridDensity = onSelectHomeGridDensity,
            )
        }

        ExpandableSettingsSectionCard(
            title = "Bottom Bar (Dock)",
            subtitle = dockSubtitle,
            expanded = dockExpanded,
            onToggle = { dockExpanded = !dockExpanded },
        ) {
            DockSettingsContent(
                dockConfig = theme.dockConfig,
                dockApps = dockApps,
                previewApps = previewApps,
                iconStyle = theme.iconStyle,
                iconSizeDp = theme.customIconPack.iconSizeDp.dp,
                isCustomIconPackEnabled = theme.customIconPack.isEnabled,
                isExpandedLayout = isExpandedLayout,
                onUpdateDockConfig = onUpdateDockConfig,
                onMoveDockItem = onMoveDockItem,
                onRemoveAppFromDock = onRemoveAppFromDock,
                onResetDockToDefaults = onResetDockToDefaults,
                onOpenDockAppPicker = onOpenDockAppPicker,
            )
        }

        ExpandableSettingsSectionCard(
            title = "App List & Slider",
            subtitle = "${theme.alphabetSliderPosition.displayName} • ${theme.drawerSortMode.displayName}",
            expanded = appListExpanded,
            onToggle = { appListExpanded = !appListExpanded },
        ) {
            AlphabetSliderPositionContent(
                selectedPosition = theme.alphabetSliderPosition,
                onSelectAlphabetSliderPosition = onSelectAlphabetSliderPosition,
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))
            DrawerSortOrderContent(
                sortMode = theme.drawerSortMode,
                isUsageAccessGranted = isUsageAccessGranted,
                onSelectDrawerSortMode = onSelectDrawerSortMode,
                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))
            AppListTypographyLayoutContent(
                theme = theme,
                onUpdateRowSpacing = onUpdateRowSpacing,
                onSelectTextAlignment = onSelectTextAlignment,
                onSelectScrollbarSide = onSelectScrollbarSide,
            )
        }

        SettingsSectionCard(title = "Layout Options") {
            FoldableLayoutsContent(
                independentLayouts = independentCoverAndInnerLayouts,
                editingLayoutTarget = editingLayoutTarget,
                isExpandedLayout = isExpandedLayout,
                onToggleIndependentLayouts = onToggleIndependentLayouts,
                onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Daily Usage Badges",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "Show screen-time pills on guarded apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
                Switch(
                    checked = theme.showDailyUsageBadges,
                    onCheckedChange = onToggleDailyUsageBadges,
                )
            }
        }
    }
}
