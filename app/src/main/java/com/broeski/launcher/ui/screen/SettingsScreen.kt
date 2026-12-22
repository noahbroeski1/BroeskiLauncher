package com.broeski.launcher.ui.screen

import android.content.ComponentName
import android.net.Uri
import android.os.Process
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeType
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockBackgroundStyle
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HomePageType
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.components.AppOverrideDialog
import com.broeski.launcher.ui.components.AppRowItem
import com.broeski.launcher.ui.components.CreateOrEditFolderDialog
import com.broeski.launcher.ui.components.CustomAppOrderDialog
import com.broeski.launcher.ui.components.CustomIconStudioSection
import com.broeski.launcher.ui.components.HomeDockBar
import com.broeski.launcher.ui.components.ScreenTimeBadge
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: LauncherUiState,
    onClose: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onSelectSystemFont: (SystemFont) -> Unit,
    onImportCustomFont: (Uri) -> Unit,
    onUpdateRowSpacing: (Float) -> Unit,
    onSelectTextAlignment: (LauncherTextAlignment) -> Unit,
    onSelectScrollbarSide: (ScrollbarSide) -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onApplyCustomIconPackPreset: (CustomIconPackPreset) -> Unit,
    onSaveCustomIconPackPreset: (String) -> Unit,
    onDeleteCustomIconPackPreset: (String) -> Unit,
    composeCustomIconPreviews: suspend (List<AppInfo>, CustomIconPackConfig) -> Map<String, ImageBitmap>,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onToggleShowHomeDock: (Boolean) -> Unit,
    onSelectDrawerSortMode: (DrawerSortMode) -> Unit,
    onSaveCustomAppOrder: (orderedAppKeys: List<String>) -> Unit,
    onResetCustomAppOrder: () -> Unit,
    onCreateDrawerFolder: (name: String, iconOverride: String?) -> Unit,
    onUpdateDrawerFolder: (folderId: String, name: String, iconOverride: String?) -> Unit,
    onDeleteDrawerFolder: (folderId: String) -> Unit,
    onReorderDrawerFolders: (orderedFolderIds: List<String>) -> Unit,
    onUpdateDockConfig: ((DockConfig) -> DockConfig) -> Unit,
    onAddAppToDock: (AppInfo) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    onAddWidgetPage: () -> Unit,
    onRemoveWidgetPage: (String) -> Unit,
    onMoveWidgetPage: (pageId: String, moveEarlier: Boolean) -> Unit,
    onSetExtraWidgetPageCount: (Int) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onUpdateAppOverride: (
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
    ) -> Unit,
    onSaveAppPolicy: (AppPolicy) -> Unit,
    onResetAppPolicyCooldown: (String) -> Unit,
    onResetCurrentTheme: () -> Unit,
    onExportThemeToUri: (Uri) -> Unit,
    onImportThemeFromUri: (Uri) -> Unit,
    onClearStatusMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val editingTheme = uiState.editingTheme
    val snackbarHostState = remember { SnackbarHostState() }
    var appFilterQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    var isCustomOrderDialogOpen by remember { mutableStateOf(false) }
    var isCreateFolderDialogOpen by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<DrawerFolderUi?>(null) }
    var isDockAppPickerOpen by remember { mutableStateOf(false) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportCustomFont(uri)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onExportThemeToUri(uri)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportThemeFromUri(uri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onClearStatusMessage()
    }

    val filteredApps = remember(uiState.rawApps, appFilterQuery) {
        val query = appFilterQuery.trim()
        if (query.isEmpty()) {
            uiState.rawApps
        } else {
            uiState.rawApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.originalLabel.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    val previewApps = remember(uiState.rawApps, editingTheme.appOverrides) {
        val source = uiState.rawApps.takeIf { it.isNotEmpty() }
            ?: listOf("Camera", "Messages", "Music", "Settings").mapIndexed { index, name ->
                AppInfo(
                    label = name,
                    packageName = "com.example.${name.lowercase()}",
                    componentName = ComponentName("com.example.${name.lowercase()}", ".Main$index"),
                    userHandle = Process.myUserHandle(),
                    icon = null,
                    originalLabel = name,
                )
            }
        source.take(4).map { app ->
            val override = editingTheme.appOverrides[app.appKey]
            val label = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: app.originalLabel
            app.copy(
                label = label,
                firstLetter = AppInfo.computeFirstLetter(label),
                isHidden = override?.isHidden ?: false,
                isPinnedFavorite = override?.isPinnedFavorite ?: false,
            )
        }
    }

    val studioPreviewApps = remember(uiState.rawApps) {
        uiState.rawApps.filterNot { it.isPinnedShortcut }.take(5)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF2121318))
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
        containerColor = Color(0xF2121318),
        contentColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        val activeLabel = if (uiState.themeConfig.independentCoverAndInnerLayouts) {
                            "Editing ${uiState.editingLayoutTarget.displayName}"
                        } else {
                            "Shared Cover & Inner layout"
                        }
                        Text(
                            text = activeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onResetCurrentTheme) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset current theme",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0. Setup & Permissions (Re-openable Onboarding)
            item(key = "section_setup_permissions") {
                SettingsSectionCard(title = "Setup & Permissions") {
                    Text(
                        text = "Re-open the 4-step setup guide anytime to configure your default launcher and optional privacy-first permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PermissionStatusPill(
                            label = "Default Launcher",
                            enabled = uiState.isDefaultLauncher,
                        )
                        PermissionStatusPill(
                            label = "Notifications",
                            enabled = uiState.isNotificationListenerEnabled,
                        )
                        PermissionStatusPill(
                            label = "Usage Access",
                            enabled = uiState.isUsageAccessGranted,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenOnboarding,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Setup Guide")
                    }
                    if (!uiState.isDefaultLauncher) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRequestDefaultLauncher,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Set as Default Launcher")
                        }
                    }
                }
            }

            // 1. Independent Cover & Inner Layouts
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
                                text = "Store separate themes for compact and expanded screens.",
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
                        Spacer(modifier = Modifier.height(12.dp))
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

            // 2. Live Preview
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

            // 2b. Bottom Bar (Dock)
            item(key = "section_bottom_bar") {
                val dockConfig = editingTheme.dockConfig
                SettingsSectionCard(title = "Bottom Bar") {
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
                        ) {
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
                            if (dockConfig.pinnedEntries.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        onUpdateDockConfig { it.copy(pinnedEntries = emptyList()) }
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
                            onClick = { isDockAppPickerOpen = true },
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

            // 2c. App Drawer Sorting & Folders
            item(key = "section_drawer_sort_folders") {
                val sortMode = editingTheme.drawerSortMode
                SettingsSectionCard(title = "App Drawer & Folders") {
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
                        !uiState.isUsageAccessGranted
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

                    if (sortMode == DrawerSortMode.CUSTOM_ORDER) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { isCustomOrderDialogOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reorder Apps")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Folders (${uiState.drawerFolders.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Folders appear at the top of the App Drawer. Long-press any app to move it into a folder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    uiState.drawerFolders.forEachIndexed { idx, folder ->
                        val folderIds = uiState.drawerFolders.map { it.folderId }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = folder.iconOverride?.takeIf { it.isNotBlank() } ?: "📁",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.58f),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val next = folderIds.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx - 1, moved)
                                            onReorderDrawerFolders(next)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move folder up",
                                        tint = if (idx > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < uiState.drawerFolders.lastIndex) {
                                            val next = folderIds.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx + 1, moved)
                                            onReorderDrawerFolders(next)
                                        }
                                    },
                                    enabled = idx < uiState.drawerFolders.lastIndex,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move folder down",
                                        tint = if (idx < uiState.drawerFolders.lastIndex) {
                                            Color.White
                                        } else {
                                            Color.White.copy(alpha = 0.25f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { editingFolder = folder },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit folder",
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteDrawerFolder(folder.folderId) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete folder",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.88f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { isCreateFolderDialogOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("New Folder")
                    }
                }
            }

            // 2d. Home Pages
            item(key = "section_home_pages") {
                SettingsSectionCard(title = "Home Pages") {
                    val homePages = editingTheme.homePages
                    val extraCount = homePages.count { it.type == HomePageType.WIDGET_PAGE }
                    val totalPages = homePages.size + 1

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Pages: $totalPages",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                            Text(
                                text = "1 Home + $extraCount Widget + 1 App List",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSetExtraWidgetPageCount(extraCount - 1) },
                                enabled = extraCount > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Decrease page count",
                                    tint = if (extraCount > 0) Color.White else Color.White.copy(alpha = 0.3f),
                                )
                            }
                            Text(
                                text = totalPages.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            IconButton(
                                onClick = { onSetExtraWidgetPageCount(extraCount + 1) },
                                enabled = homePages.size < LauncherTheme.MAX_HOME_PAGES,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowRight,
                                    contentDescription = "Increase page count",
                                    tint = if (homePages.size < LauncherTheme.MAX_HOME_PAGES) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.3f)
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Locked Page 1: Home Hub
                    val mainHub = homePages.firstOrNull { it.type == HomePageType.MAIN_HUB }
                    LockedPageRow(
                        icon = Icons.Rounded.Home,
                        title = mainHub?.title ?: "Home Hub",
                        badge = "Page 1 • Main",
                    )

                    // Extra customizable widget pages
                    val widgetPages = homePages.filter { it.type == HomePageType.WIDGET_PAGE }
                    widgetPages.forEachIndexed { idx, page ->
                        val pageNumber = idx + 2
                        val canMoveUp = idx > 0
                        val canMoveDown = idx < widgetPages.lastIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = page.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Page $pageNumber • Widget Canvas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.58f),
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveWidgetPage(page.id, true) },
                                    enabled = canMoveUp,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move page up",
                                        tint = if (canMoveUp) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveWidgetPage(page.id, false) },
                                    enabled = canMoveDown,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move page down",
                                        tint = if (canMoveDown) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveWidgetPage(page.id) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Remove page",
                                        tint = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Locked Rightmost Page: App List
                    LockedPageRow(
                        icon = Icons.Rounded.List,
                        title = "App List",
                        badge = "Rightmost • Drawer",
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddWidgetPage,
                        enabled = homePages.size < LauncherTheme.MAX_HOME_PAGES,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Widget Page")
                    }
                }
            }

            // 3. Font choice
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
                        onClick = { fontPickerLauncher.launch(arrayOf("*/*")) },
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

            // 4. Layout & Alignment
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
                }
            }

            // 5a. Custom Icon Studio (In-App Material 3 Icon Pack Creator)
            item(key = "section_custom_icon_studio") {
                SettingsSectionCard(title = "Custom Icon Studio") {
                    CustomIconStudioSection(
                        config = editingTheme.customIconPack,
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
                        onExportThemeJson = {
                            exportJsonLauncher.launch("broeski-launcher-theme.json")
                        },
                    )
                }
            }

            // 5. Icon Style & Third-Party Icon Packs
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

            // 5b. Gestures (Swipe-Down Notification Shade)
            item(key = "section_gestures") {
                SettingsSectionCard(title = "Gestures") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Swipe-Down Notification Shade",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Swiping down on any page (including the App List when scrolled to the top) expands the notification shade using StatusBarManager reflection, with an optional AccessibilityService fallback if restricted by Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val fallbackActive = uiState.isAccessibilityFallbackEnabled
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (fallbackActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (fallbackActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                        ),
                    ) {
                        Text(
                            text = if (fallbackActive) {
                                "Accessibility fallback: Active"
                            } else {
                                "Accessibility fallback: Optional / Off"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (fallbackActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.78f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Accessibility Settings")
                    }
                }
            }

            // 5c. Promo Notification Detector
            item(key = "section_promo_detector") {
                SettingsSectionCard(title = "Promo Notification Detector") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "On-Device Promo Detection",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Monitors notification categories and promo keywords locally on-device. Messages, calls, alarms, and navigation are never flagged. When a channel sends 5+ promo alerts in 7 days with zero important ones, a prompt card appears on Page 0.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val listenerActive = uiState.isNotificationListenerEnabled
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (listenerActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (listenerActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                        ),
                    ) {
                        Text(
                            text = if (listenerActive) {
                                "Notification access: Active"
                            } else {
                                "Notification access: Off"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (listenerActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.78f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenNotificationListenerSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Notification Access Settings")
                    }
                }
            }

            // 6. Backup & Restore (JSON)
            item(key = "section_json") {
                SettingsSectionCard(title = "Backup & Restore (JSON)") {
                    Text(
                        text = "Export or import your full launcher customization config as a JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { exportJsonLauncher.launch("broeski-launcher-theme.json") },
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

                        OutlinedButton(
                            onClick = {
                                importJsonLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*"),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }

            // 6b. Focus & Anti-Doom-Scrolling Summary
            item(key = "section_focus_policies") {
                val activePolicies = uiState.appPolicies.values.filter { it.isActivePolicy }
                SettingsSectionCard(title = "Focus & Anti-Doom-Scrolling") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (activePolicies.isEmpty()) {
                                "No apps restricted yet"
                            } else {
                                "${activePolicies.size} app${if (activePolicies.size == 1) "" else "s"} guarded by Challenge Gate"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap any app below (or long-press an app on the launcher) to enable a breathing delay, math quiz, typing intention, or pattern memory gate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionStatusPill(
                        label = "Daily screen-time badges (Usage Access)",
                        enabled = uiState.isUsageAccessGranted,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenUsageAccessSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Usage Access Settings")
                    }
                    if (activePolicies.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        activePolicies.forEach { policy ->
                            val matchingApp = uiState.rawApps.firstOrNull {
                                it.policyKey == policy.packageName
                            }
                            val usageBadge = matchingApp?.let { uiState.restrictedUsageBadgeFor(it) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = matchingApp != null) {
                                        if (matchingApp != null) {
                                            editingApp = matchingApp
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = matchingApp?.label ?: policy.packageName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val policyLabel = if (policy.challengeType == ChallengeType.MATH_QUIZ) {
                                            "${policy.challengeType.displayName} (${policy.difficulty.displayName})"
                                        } else {
                                            policy.challengeType.displayName
                                        }
                                        Text(
                                            text = "$policyLabel • ${policy.cooldownMinutes}m cooldown",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (usageBadge != null) {
                                        ScreenTimeBadge(
                                            label = usageBadge,
                                            modifier = Modifier.padding(end = 8.dp),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit policy",
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Per-App Overrides Header & Search
            item(key = "section_overrides_header") {
                SettingsSectionCard(title = "Per-App Overrides") {
                    Text(
                        text = "Tap an app below (or long-press it on the home screen) to rename, hide, or pin as a favorite.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = appFilterQuery,
                        onValueChange = { appFilterQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = if (appFilterQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { appFilterQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear filter",
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        placeholder = { Text("Filter apps...") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            items(
                items = filteredApps,
                key = { "override_${it.appKey}:${it.userHandle.hashCode()}" },
            ) { app ->
                val override = editingTheme.appOverrides[app.appKey]
                val policy = uiState.appPolicies[app.policyKey]
                val effectiveLabel = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                    ?: app.originalLabel
                val badges = buildList {
                    if (app.isPinnedShortcut) add("Web Shortcut")
                    if (policy?.isActivePolicy == true) add("Gate: ${policy.challengeType.displayName}")
                    if (override?.isPinnedFavorite == true) add("Pinned")
                    if (override?.isHidden == true) add("Hidden")
                    if (!override?.customLabel.isNullOrBlank()) add("Renamed")
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { editingApp = app },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = effectiveLabel,
                                modifier = Modifier
                                    .size(36.dp)
                                    .then(
                                        if (editingTheme.customIconPack.isEnabled) {
                                            Modifier
                                        } else {
                                            Modifier.clip(RoundedCornerShape(8.dp))
                                        },
                                    ),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = app.firstLetter.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (badges.isEmpty()) {
                                    app.packageName
                                } else {
                                    "${badges.joinToString(" • ")} • ${app.originalLabel}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (badges.isEmpty()) {
                                    Color.White.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit override",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    editingApp?.let { app ->
        val override = editingTheme.appOverrides[app.appKey]
        AppOverrideDialog(
            app = app,
            initialCustomLabel = override?.customLabel,
            initialHidden = override?.isHidden ?: false,
            initialPinnedFavorite = override?.isPinnedFavorite ?: false,
            initialPolicy = uiState.appPolicies[app.policyKey],
            onDismiss = { editingApp = null },
            onSave = { customLabel, isHidden, isPinnedFavorite ->
                onUpdateAppOverride(app.appKey, customLabel, isHidden, isPinnedFavorite)
            },
            onSavePolicy = onSaveAppPolicy,
            onResetPolicyCooldown = onResetAppPolicyCooldown,
        )
    }

    if (isCustomOrderDialogOpen) {
        CustomAppOrderDialog(
            apps = uiState.ungroupedDrawerApps,
            onSave = onSaveCustomAppOrder,
            onReset = onResetCustomAppOrder,
            onDismiss = { isCustomOrderDialogOpen = false },
        )
    }

    if (isCreateFolderDialogOpen) {
        CreateOrEditFolderDialog(
            title = "New Folder",
            confirmLabel = "Create",
            onConfirm = { name, iconOverride ->
                onCreateDrawerFolder(name, iconOverride)
            },
            onDismiss = { isCreateFolderDialogOpen = false },
        )
    }

    editingFolder?.let { folder ->
        CreateOrEditFolderDialog(
            title = "Edit Folder",
            initialName = folder.name,
            initialIconOverride = folder.iconOverride,
            confirmLabel = "Save",
            onConfirm = { name, iconOverride ->
                onUpdateDrawerFolder(folder.folderId, name, iconOverride)
            },
            onDismiss = { editingFolder = null },
        )
    }

    if (isDockAppPickerOpen) {
        val dockedKeys = uiState.dockApps.map { it.appKey }.toSet()
        val availableApps = uiState.allApps.filterNot { it.appKey in dockedKeys }
        var pickerQuery by remember { mutableStateOf("") }
        val filtered = remember(availableApps, pickerQuery) {
            val q = pickerQuery.trim()
            if (q.isEmpty()) availableApps
            else availableApps.filter { it.label.contains(q, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { isDockAppPickerOpen = false },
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
                                        isDockAppPickerOpen = false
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
                TextButton(onClick = { isDockAppPickerOpen = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun LiveThemePreviewCard(
    theme: LauncherTheme,
    previewApps: List<AppInfo>,
) {
    val previewBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1F2235),
                Color(0xFF2B2444),
                Color(0xFF171A24),
            ),
        )
    }
    val scrollbarOnLeft = theme.scrollbarSide == ScrollbarSide.LEFT

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(previewBrush)
            .padding(vertical = 12.dp, horizontal = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (scrollbarOnLeft) 24.dp else 0.dp,
                    end = if (scrollbarOnLeft) 0.dp else 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(theme.rowSpacingDp.dp),
        ) {
            previewApps.forEach { app ->
                AppRowItem(
                    app = app,
                    iconStyle = theme.iconStyle,
                    textAlignment = theme.textAlignment,
                    isCustomIconPackEnabled = theme.customIconPack.isEnabled,
                    onClick = {},
                )
            }
        }

        Column(
            modifier = Modifier
                .align(if (scrollbarOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf('A', 'F', 'M', 'S', 'Z').forEachIndexed { index, letter ->
                val isSelected = index == 2
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (isSelected) {
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    } else {
                        Modifier
                    },
                ) {
                    Text(
                        text = letter.toString(),
                        fontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.65f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusPill(
    label: String,
    enabled: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (enabled) {
            Color(0xFF1F3B2C)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        border = BorderStroke(
            1.dp,
            if (enabled) {
                Color(0xFF66D19E).copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.14f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (enabled) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF66D19E),
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = if (enabled) "$label: On" else "$label: Off",
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun LockedPageRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.03f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun IconPackRow(
    label: String,
    packageName: String?,
    iconPack: IconPackInfo?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconPack?.icon != null) {
                Image(
                    bitmap = iconPack.icon,
                    contentDescription = label,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!packageName.isNullOrBlank()) {
                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
