package com.broeski.launcher.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.iconpack.WallpaperIconPalette
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.screen.settings.AppearanceCustomizationSection
import com.broeski.launcher.ui.screen.settings.DockAppPickerDialog
import com.broeski.launcher.ui.screen.settings.FunctionalityLayoutSection

data class HomeCustomizationCallbacks(
    val onSelectSystemFont: (SystemFont) -> Unit = {},
    val onImportCustomFont: (Uri) -> Unit = {},
    val onUpdateRowSpacing: (Float) -> Unit = {},
    val onSelectTextAlignment: (LauncherTextAlignment) -> Unit = {},
    val onSelectScrollbarSide: (ScrollbarSide) -> Unit = {},
    val onSelectAlphabetSliderPosition: (AlphabetSliderPosition) -> Unit = {},
    val onSelectIconStyle: (IconStyle) -> Unit = {},
    val onSelectIconPack: (String?) -> Unit = {},
    val onRefreshIconPacks: () -> Unit = {},
    val onUpdateDockConfig: ((DockConfig) -> DockConfig) -> Unit = {},
    val onResetDockToDefaults: () -> Unit = {},
    val onSelectDrawerSortMode: (DrawerSortMode) -> Unit = {},
    val onToggleIndependentLayouts: (Boolean) -> Unit = {},
    val onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit = {},
    val onToggleDailyUsageBadges: (Boolean) -> Unit = {},
    val onApplyCustomIconPackPreset: (CustomIconPackPreset) -> Unit = {},
    val onSaveCustomIconPackPreset: (String) -> Unit = {},
    val onDeleteCustomIconPackPreset: (String) -> Unit = {},
    val composeCustomIconPreviews: suspend (List<AppInfo>, CustomIconPackConfig) -> Map<String, ImageBitmap> = { _, _ -> emptyMap() },
    val onExportThemeToUri: (Uri) -> Unit = {},
)

private enum class HomeEditorTab(val label: String) {
    APPEARANCE("Appearance"),
    LAYOUT("Layout"),
}

private val WidgetsGridIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "WidgetsGridIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(4f, 4f)
            horizontalLineTo(11f)
            verticalLineTo(11f)
            horizontalLineTo(4f)
            close()

            moveTo(13f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(9f)
            horizontalLineTo(13f)
            close()

            moveTo(13f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(13f)
            close()

            moveTo(4f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
        }
    }.build()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSpaceActionSheet(
    pageTitle: String,
    activeTheme: LauncherTheme,
    activeHeaderFontFamily: FontFamily,
    isExpandedLayout: Boolean,
    isUsageAccessGranted: Boolean,
    independentCoverAndInnerLayouts: Boolean,
    editingLayoutTarget: ThemeLayoutTarget,
    savedIconPackPresets: List<CustomIconPackPreset>,
    installedIconPacks: List<IconPackInfo>,
    wallpaperIconPalette: WallpaperIconPalette,
    allApps: List<AppInfo>,
    dockApps: List<AppInfo>,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onAddApp: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onUpdateHeaderWidget: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onImportHeaderCustomFont: (Uri) -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onSelectGridDensity: (HomeGridDensity) -> Unit,
    onAddAppToDock: (AppInfo) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    customizationCallbacks: HomeCustomizationCallbacks = HomeCustomizationCallbacks(),
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by rememberSaveable { mutableStateOf(HomeEditorTab.APPEARANCE) }
    var isDockAppPickerOpen by remember { mutableStateOf(false) }

    val themeFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            customizationCallbacks.onImportCustomFont(uri)
        }
    }

    val headerFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportHeaderCustomFont(uri)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            customizationCallbacks.onExportThemeToUri(uri)
        }
    }

    val studioPreviewApps = remember(allApps) {
        allApps.filterNot { it.isPinnedShortcut }.take(5)
    }
    val dockPreviewApps = remember(allApps) {
        allApps.take(4)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (isExpandedLayout) 620.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xF2121318),
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(if (isExpandedLayout) 0.90f else 0.88f),
        ) {
            // Pinned top header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Home Screen Editor",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "All Home Settings",
                            tint = Color.White.copy(alpha = 0.82f),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }

                // Top Quick-Action Pills: Add App & Add Widget
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WizardQuickActionPill(
                        icon = Icons.Rounded.Add,
                        title = "Add App",
                        subtitle = "Apps & shortcuts",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onAddApp,
                        modifier = Modifier.weight(1f),
                    )
                    WizardQuickActionPill(
                        icon = WidgetsGridIcon,
                        title = "Add Widget",
                        subtitle = "Widgets & stacks",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onAddWidget,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Segmented Appearance | Layout Tabs
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HomeEditorTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val tag = if (tab == HomeEditorTab.APPEARANCE) {
                                "home_editor_tab_appearance"
                            } else {
                                "home_editor_tab_layout"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    Color.Transparent
                                },
                                border = if (selected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag(tag)
                                    .clickable { activeTab = tab },
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.72f)
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Scrollable shared sections
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "homeEditorTabContent",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    when (tab) {
                        HomeEditorTab.APPEARANCE -> {
                            AppearanceCustomizationSection(
                                theme = activeTheme,
                                headerFontFamily = activeHeaderFontFamily,
                                savedPresets = savedIconPackPresets,
                                previewApps = studioPreviewApps,
                                installedIconPacks = installedIconPacks,
                                wallpaperPalette = wallpaperIconPalette,
                                resolveColorArgb = resolveCustomColorArgb,
                                composePreviewIcons = customizationCallbacks.composeCustomIconPreviews,
                                onUpdateHeaderWidgetConfig = onUpdateHeaderWidget,
                                onLaunchHeaderFontPicker = { headerFontPickerLauncher.launch(arrayOf("*/*")) },
                                onUpdateCustomIconPack = onUpdateCustomIconPack,
                                onPullIconColorsFromWallpaper = onPullIconColorsFromWallpaper,
                                onApplyPreset = customizationCallbacks.onApplyCustomIconPackPreset,
                                onSavePreset = customizationCallbacks.onSaveCustomIconPackPreset,
                                onDeletePreset = customizationCallbacks.onDeleteCustomIconPackPreset,
                                onExportThemeJson = {
                                    exportJsonLauncher.launch("broeski-launcher-theme.json")
                                },
                                onSelectSystemFont = customizationCallbacks.onSelectSystemFont,
                                onLaunchThemeFontPicker = { themeFontPickerLauncher.launch(arrayOf("*/*")) },
                                onSelectIconStyle = customizationCallbacks.onSelectIconStyle,
                                onSelectIconPack = customizationCallbacks.onSelectIconPack,
                                onRefreshIconPacks = customizationCallbacks.onRefreshIconPacks,
                            )
                        }

                        HomeEditorTab.LAYOUT -> {
                            FunctionalityLayoutSection(
                                theme = activeTheme,
                                dockApps = dockApps,
                                previewApps = dockPreviewApps,
                                isExpandedLayout = isExpandedLayout,
                                isUsageAccessGranted = isUsageAccessGranted,
                                independentCoverAndInnerLayouts = independentCoverAndInnerLayouts,
                                editingLayoutTarget = editingLayoutTarget,
                                onOpenPageManager = onOpenPageManager,
                                onSelectHomeGridDensity = onSelectGridDensity,
                                onUpdateDockConfig = customizationCallbacks.onUpdateDockConfig,
                                onMoveDockItem = onMoveDockItem,
                                onRemoveAppFromDock = onRemoveAppFromDock,
                                onResetDockToDefaults = customizationCallbacks.onResetDockToDefaults,
                                onOpenDockAppPicker = { isDockAppPickerOpen = true },
                                onSelectAlphabetSliderPosition = customizationCallbacks.onSelectAlphabetSliderPosition,
                                onSelectDrawerSortMode = customizationCallbacks.onSelectDrawerSortMode,
                                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                                onUpdateRowSpacing = customizationCallbacks.onUpdateRowSpacing,
                                onSelectTextAlignment = customizationCallbacks.onSelectTextAlignment,
                                onSelectScrollbarSide = customizationCallbacks.onSelectScrollbarSide,
                                onToggleIndependentLayouts = customizationCallbacks.onToggleIndependentLayouts,
                                onSelectEditingLayoutTarget = customizationCallbacks.onSelectEditingLayoutTarget,
                                onToggleDailyUsageBadges = customizationCallbacks.onToggleDailyUsageBadges,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (isDockAppPickerOpen) {
        DockAppPickerDialog(
            dockApps = dockApps,
            allApps = allApps,
            onAddAppToDock = onAddAppToDock,
            onDismiss = { isDockAppPickerOpen = false },
        )
    }
}

@Composable
private fun WizardQuickActionPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.34f)),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAddAppPickerSheet(
    pageTitle: String,
    apps: List<AppInfo>,
    isCustomIconPackEnabled: Boolean,
    isExpandedLayout: Boolean = false,
    onSelectApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    val sortedApps = remember(apps) {
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }
    val filteredApps = remember(sortedApps, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            sortedApps
        } else {
            sortedApps.filter { app ->
                app.label.contains(query, ignoreCase = true) ||
                    app.originalLabel.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (isExpandedLayout) 520.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xF0151822),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add App to $pageTitle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${filteredApps.size} apps & shortcuts",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.58f),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.82f),
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search apps or shortcuts…",
                        color = Color.White.copy(alpha = 0.5f),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedContainerColor = Color.White.copy(alpha = 0.06f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No apps match \"$searchQuery\""
                        } else {
                            "No apps available."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(
                        items = filteredApps,
                        key = { "homeadd_${it.appKey}:${it.userHandle.hashCode()}" },
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .then(
                                            if (isCustomIconPackEnabled) {
                                                Modifier
                                            } else {
                                                Modifier.clip(RoundedCornerShape(10.dp))
                                            },
                                        ),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.firstLetter.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (app.isPinnedShortcut) {
                                    Text(
                                        text = "Pinned shortcut",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.55f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
