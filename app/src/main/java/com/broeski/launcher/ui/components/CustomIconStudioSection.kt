package com.broeski.launcher.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.iconpack.WallpaperIconPalette
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.BUILT_IN_ICON_PALETTES
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.IconPriorityMode
import com.broeski.launcher.data.model.LegacyIconFallback
import kotlin.math.roundToInt

private enum class EditingColorTarget {
    FOREGROUND,
    BACKGROUND,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomIconStudioSection(
    config: CustomIconPackConfig,
    savedPresets: List<CustomIconPackPreset>,
    previewApps: List<AppInfo>,
    wallpaperPalette: WallpaperIconPalette,
    resolveColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    composePreviewIcons: suspend (List<AppInfo>, CustomIconPackConfig) -> Map<String, ImageBitmap>,
    onUpdateConfig: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullFromWallpaper: () -> Unit,
    onApplyPreset: (CustomIconPackPreset) -> Unit,
    onSavePreset: (name: String) -> Unit,
    onDeletePreset: (presetId: String) -> Unit,
    onExportThemeJson: () -> Unit,
) {
    var draftScale by remember { mutableFloatStateOf(config.foregroundScale) }
    LaunchedEffect(config.foregroundScale) {
        draftScale = config.foregroundScale
    }

    var draftIconSizeDp by remember { mutableFloatStateOf(config.iconSizeDp) }
    LaunchedEffect(config.iconSizeDp) {
        draftIconSizeDp = config.iconSizeDp
    }

    var draftExtractionContrast by remember { mutableFloatStateOf(config.extractionContrast) }
    LaunchedEffect(config.extractionContrast) {
        draftExtractionContrast = config.extractionContrast
    }

    var editingColorTarget by remember { mutableStateOf<EditingColorTarget?>(null) }
    var isSavePresetDialogOpen by remember { mutableStateOf(false) }

    val resolvedFgArgb = remember(config.foregroundColorHex, wallpaperPalette) {
        resolveColorArgb(config.foregroundColorHex, AndroidColor.WHITE)
    }
    val resolvedBgArgb = remember(config.backgroundColorHex, wallpaperPalette) {
        resolveColorArgb(
            config.backgroundColorHex,
            AndroidColor.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX),
        )
    }

    val effectivePreviewConfig = remember(config, draftScale, draftExtractionContrast) {
        config.copy(
            isEnabled = true,
            foregroundScale = draftScale,
            extractionContrast = draftExtractionContrast,
        )
    }

    var previewBitmaps by remember { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    LaunchedEffect(previewApps, effectivePreviewConfig, wallpaperPalette) {
        if (previewApps.isNotEmpty()) {
            previewBitmaps = composePreviewIcons(previewApps, effectivePreviewConfig)
        } else {
            previewBitmaps = emptyMap()
        }
    }

    val previewBackdrop = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1D2234), Color(0xFF2B2244), Color(0xFF151822)),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Enable toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Enable Custom Icon Pack",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = "Generate cohesive Material 3 icons using monochrome layers or smart logo extraction.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
            Switch(
                checked = config.isEnabled,
                onCheckedChange = { enabled ->
                    onUpdateConfig { it.copy(isEnabled = enabled) }
                },
            )
        }

        // Live 5-icon preview row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(previewBackdrop)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Preview (${previewApps.size} Installed Apps)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (config.isEnabled) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                    ) {
                        Text(
                            text = if (config.isEnabled) "Active" else "Preview Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.isEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                if (previewApps.isEmpty()) {
                    Text(
                        text = "Loading installed apps for preview...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val maxPreviewIconDp = ((maxWidth / previewApps.size.coerceAtLeast(1)) - 4.dp)
                            .coerceAtLeast(36.dp)
                        val previewIconSize = draftIconSizeDp.dp.coerceAtMost(maxPreviewIconDp)
                        val fallbackCorner = (previewIconSize * 0.24f).coerceIn(10.dp, 16.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top,
                        ) {
                            previewApps.forEach { app ->
                                val composedBitmap = previewBitmaps[app.appKey] ?: app.icon
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.height(68.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (composedBitmap != null) {
                                            Image(
                                                bitmap = composedBitmap,
                                                contentDescription = app.label,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(previewIconSize)
                                                    .then(
                                                        if (config.isEnabled) {
                                                            Modifier
                                                        } else {
                                                            Modifier.clip(RoundedCornerShape(fallbackCorner))
                                                        },
                                                    ),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(previewIconSize)
                                                    .clip(CircleShape)
                                                    .background(Color(resolvedBgArgb)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = app.firstLetter.toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color(resolvedFgArgb),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Foreground & Background color selectors + swap
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorSelectorCard(
                label = "Foreground",
                colorSpec = config.foregroundColorHex,
                resolvedArgb = resolvedFgArgb,
                onClick = { editingColorTarget = EditingColorTarget.FOREGROUND },
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(
                    onClick = {
                        onUpdateConfig { current ->
                            current.copy(
                                foregroundColorHex = current.backgroundColorHex,
                                backgroundColorHex = current.foregroundColorHex,
                            )
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Swap foreground and background",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            ColorSelectorCard(
                label = "Background",
                colorSpec = config.backgroundColorHex,
                resolvedArgb = resolvedBgArgb,
                onClick = { editingColorTarget = EditingColorTarget.BACKGROUND },
                modifier = Modifier.weight(1f),
            )
        }

        // Pull from wallpaper button
        OutlinedButton(
            onClick = onPullFromWallpaper,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            Color(
                                resolveColorArgb(
                                    wallpaperPalette.suggestedBackgroundHex,
                                    resolvedBgArgb,
                                ),
                            ),
                        )
                        .border(
                            2.dp,
                            Color(
                                resolveColorArgb(
                                    wallpaperPalette.suggestedForegroundHex,
                                    resolvedFgArgb,
                                ),
                            ),
                            CircleShape,
                        ),
                )
                Text("Pull from Wallpaper (Material You)")
            }
        }

        // Quick preset palettes
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Quick Palettes",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BUILT_IN_ICON_PALETTES.forEach { palette ->
                    val fgArgb = remember(palette.foregroundHex, wallpaperPalette) {
                        resolveColorArgb(palette.foregroundHex, AndroidColor.WHITE)
                    }
                    val bgArgb = remember(palette.backgroundHex, wallpaperPalette) {
                        resolveColorArgb(palette.backgroundHex, AndroidColor.BLACK)
                    }
                    val isSelected =
                        config.foregroundColorHex.equals(palette.foregroundHex, ignoreCase = true) &&
                            config.backgroundColorHex.equals(palette.backgroundHex, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        } else {
                            Color.White.copy(alpha = 0.06f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                onUpdateConfig { current ->
                                    current.copy(
                                        foregroundColorHex = palette.foregroundHex,
                                        backgroundColorHex = palette.backgroundHex,
                                    )
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(bgArgb))
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(fgArgb)),
                                )
                            }
                            Text(
                                text = palette.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        // Icon Shape selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Icon Shape",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CustomIconShape.entries.forEach { shape ->
                    val selected = config.iconShape == shape
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateConfig { it.copy(iconShape = shape) } },
                        leadingIcon = {
                            IconShapePreviewGlyph(
                                shape = shape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.78f)
                                },
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        label = { Text(shape.displayName) },
                    )
                }
            }
        }

        // App Icon Size slider
        Column {
            val sizePercent = ((draftIconSizeDp / CustomIconPackConfig.DEFAULT_ICON_SIZE_DP) * 100f).roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "App Icon Size",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = "${draftIconSizeDp.roundToInt()} dp ($sizePercent%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "Applies across Home, folders, Dock, and App List even when custom icon colors are off.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
            )
            Slider(
                value = draftIconSizeDp,
                onValueChange = { draftIconSizeDp = it },
                onValueChangeFinished = {
                    onUpdateConfig { it.copy(iconSizeDp = draftIconSizeDp.roundToInt().toFloat()) }
                },
                valueRange = CustomIconPackConfig.MIN_ICON_SIZE_DP..CustomIconPackConfig.MAX_ICON_SIZE_DP,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("icon_size_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Compact (44dp)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Text(
                    text = "Default (56dp)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Text(
                    text = "Large (68dp)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }

        // Foreground Scale slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Foreground Scale (Padding)",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                Text(
                    text = "${(draftScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = draftScale,
                onValueChange = { draftScale = it },
                onValueChangeFinished = {
                    onUpdateConfig { it.copy(foregroundScale = draftScale) }
                },
                valueRange = CustomIconPackConfig.MIN_FOREGROUND_SCALE..CustomIconPackConfig.MAX_FOREGROUND_SCALE,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "More padding (56%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
                Text(
                    text = "Larger glyph (84%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }

        // Icon source priority
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Icon Source Priority",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconPriorityMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.iconPriorityMode == mode,
                        onClick = { onUpdateConfig { it.copy(iconPriorityMode = mode) } },
                        label = { Text(mode.displayName) },
                    )
                }
            }
            Text(
                text = when (config.iconPriorityMode) {
                    IconPriorityMode.AUTO ->
                        "Uses validated Android 13+ monochrome layers first, automatically falling back to Smart Extract if missing or blank."
                    IconPriorityMode.PREFER_SMART_EXTRACT ->
                        "Skips monochrome layers and always extracts logos from adaptive foregrounds or flat icons."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
            )
        }

        // Fallback mode
        if (config.iconPriorityMode == IconPriorityMode.AUTO) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Fallback Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LegacyIconFallback.entries.forEach { mode ->
                        FilterChip(
                            selected = config.fallbackForLegacyIcons == mode,
                            onClick = { onUpdateConfig { it.copy(fallbackForLegacyIcons = mode) } },
                            label = { Text(mode.displayName) },
                        )
                    }
                }
                Text(
                    text = when (config.fallbackForLegacyIcons) {
                        LegacyIconFallback.SMART_EXTRACT ->
                            "Isolates logos from adaptive foregrounds or flat icons by stripping solid backgrounds and boosting contrast."
                        LegacyIconFallback.GRAYSCALE_TINT ->
                            "Desaturates and tints icons that lack an Android 13+ monochrome layer."
                        LegacyIconFallback.KEEP_ORIGINAL ->
                            "Keeps original full-color artwork for apps without a monochrome layer."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }
        }

        if (config.iconPriorityMode == IconPriorityMode.PREFER_SMART_EXTRACT ||
            config.fallbackForLegacyIcons == LegacyIconFallback.SMART_EXTRACT
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Fill / Detail Threshold",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "${(draftExtractionContrast * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = draftExtractionContrast,
                    onValueChange = { draftExtractionContrast = it },
                    onValueChangeFinished = {
                        onUpdateConfig { it.copy(extractionContrast = draftExtractionContrast) }
                    },
                    valueRange = CustomIconPackConfig.MIN_EXTRACTION_CONTRAST..
                        CustomIconPackConfig.MAX_EXTRACTION_CONTRAST,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "More Fill (Softer)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                    Text(
                        text = "More Detail (Sharper)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        // Saved presets + JSON export
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Saved Presets (${savedPresets.size})",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            if (savedPresets.isEmpty()) {
                Text(
                    text = "Save your favorite color & shape setups here. Presets are automatically included when exporting your theme JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
            } else {
                savedPresets.forEach { preset ->
                    val presetFg = resolveColorArgb(preset.config.foregroundColorHex, AndroidColor.WHITE)
                    val presetBg = resolveColorArgb(
                        preset.config.backgroundColorHex,
                        AndroidColor.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX),
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onApplyPreset(preset) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(presetBg))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                IconShapePreviewGlyph(
                                    shape = preset.config.iconShape,
                                    color = Color(presetFg),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${preset.config.iconShape.displayName} • ${preset.config.iconSizeDp.roundToInt()}dp • ${(preset.config.foregroundScale * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                            }
                            IconButton(
                                onClick = { onDeletePreset(preset.id) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete preset",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { isSavePresetDialogOpen = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Preset")
                }
                OutlinedButton(
                    onClick = onExportThemeJson,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON")
                }
            }
        }
    }

    editingColorTarget?.let { target ->
        val isFg = target == EditingColorTarget.FOREGROUND
        HsvHexColorPickerDialog(
            title = if (isFg) "Foreground Color" else "Background Color",
            initialColorSpec = if (isFg) config.foregroundColorHex else config.backgroundColorHex,
            resolvedInitialArgb = if (isFg) resolvedFgArgb else resolvedBgArgb,
            wallpaperPalette = wallpaperPalette,
            onDismiss = { editingColorTarget = null },
            onConfirm = { newColorSpec ->
                onUpdateConfig { current ->
                    if (isFg) {
                        current.copy(foregroundColorHex = newColorSpec)
                    } else {
                        current.copy(backgroundColorHex = newColorSpec)
                    }
                }
                editingColorTarget = null
            },
        )
    }

    if (isSavePresetDialogOpen) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { isSavePresetDialogOpen = false },
            title = { Text("Save Icon Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(40) },
                    singleLine = true,
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g., Night Sage") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { isSavePresetDialogOpen = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePreset(presetName.trim())
                        isSavePresetDialogOpen = false
                    },
                    enabled = presetName.trim().isNotEmpty(),
                ) {
                    Text("Save")
                }
            },
        )
    }
}

@Composable
private fun ColorSelectorCard(
    label: String,
    colorSpec: String,
    resolvedArgb: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(resolvedArgb))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Text(
                    text = CustomIconPackConfig.displayLabelForColorSpec(colorSpec),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun IconShapePreviewGlyph(
    shape: CustomIconShape,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        when (shape) {
            CustomIconShape.CIRCLE -> {
                drawCircle(color = color, radius = s / 2f)
            }

            CustomIconShape.ROUNDED_SQUARE -> {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
                )
            }

            CustomIconShape.SQUIRCLE -> {
                val ctrl = s * 0.08f
                val half = s / 2f
                val path = Path().apply {
                    moveTo(half, 0f)
                    cubicTo(s - ctrl, 0f, s, ctrl, s, half)
                    cubicTo(s, s - ctrl, s - ctrl, s, half, s)
                    cubicTo(ctrl, s, 0f, s - ctrl, 0f, half)
                    cubicTo(0f, ctrl, ctrl, 0f, half, 0f)
                    close()
                }
                drawPath(path = path, color = color)
            }

            CustomIconShape.TEARDROP -> {
                val path = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = 0f,
                            top = 0f,
                            right = s,
                            bottom = s,
                            topLeftCornerRadius = CornerRadius(s / 2f, s / 2f),
                            topRightCornerRadius = CornerRadius(s / 2f, s / 2f),
                            bottomRightCornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                            bottomLeftCornerRadius = CornerRadius(s / 2f, s / 2f),
                        ),
                    )
                }
                drawPath(path = path, color = color)
            }
        }
    }
}
