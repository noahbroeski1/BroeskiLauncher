package com.broeski.launcher.ui.screen

import android.content.ComponentName
import android.net.Uri
import android.os.Process
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.PromoOffenderItem
import com.broeski.launcher.ui.components.AppOverrideDialog
import com.broeski.launcher.ui.components.CreateOrEditFolderDialog
import com.broeski.launcher.ui.components.CustomAppOrderDialog
import com.broeski.launcher.ui.screen.settings.AppRulesChallengesSubScreen
import com.broeski.launcher.ui.screen.settings.BackupRestoreSubScreen
import com.broeski.launcher.ui.screen.settings.BottomBarSubScreen
import com.broeski.launcher.ui.screen.settings.CustomIconStudioSubScreen
import com.broeski.launcher.ui.screen.settings.DailyUsageBadgesSubScreen
import com.broeski.launcher.ui.screen.settings.DrawerSortFoldersSubScreen
import com.broeski.launcher.ui.screen.settings.EditingLayoutTargetBar
import com.broeski.launcher.ui.screen.settings.FoldableLayoutsSubScreen
import com.broeski.launcher.ui.screen.settings.HeaderWidgetSubScreen
import com.broeski.launcher.ui.screen.settings.PageManagerSubScreen
import com.broeski.launcher.ui.screen.settings.PermissionsStatusSubScreen
import com.broeski.launcher.ui.screen.settings.PromoDetectorSubScreen
import com.broeski.launcher.ui.screen.settings.SettingsCategory
import com.broeski.launcher.ui.screen.settings.SettingsCategoryGroupCard
import com.broeski.launcher.ui.screen.settings.SettingsDestination
import com.broeski.launcher.ui.screen.settings.SettingsHubItem
import com.broeski.launcher.ui.screen.settings.ThemeTypographySubScreen

@OptIn(ExperimentalMaterial3Api::class)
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
    onSelectAlphabetSliderPosition: (AlphabetSliderPosition) -> Unit,
    onSelectHomeGridDensity: (HomeGridDensity) -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onUpdateHeaderWidgetConfig: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onImportHeaderCustomFont: (Uri) -> Unit,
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
    onResetDockToDefaults: () -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    onSetHomePage: (String) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (String) -> Unit,
    onMovePage: (pageId: String, moveEarlier: Boolean) -> Unit,
    onRenamePage: (pageId: String, newTitle: String?) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    onToggleDailyUsageBadges: (Boolean) -> Unit,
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
    onSetCalendarPackageOverride: (String?) -> Unit,
    onSetClockPackageOverride: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentDestination by rememberSaveable(uiState.settingsInitialDestination) {
        mutableStateOf(uiState.settingsInitialDestination)
    }
    var hubSearchQuery by rememberSaveable { mutableStateOf("") }
    var appFilterQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    var isCustomOrderDialogOpen by remember { mutableStateOf(false) }
    var isCreateFolderDialogOpen by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<DrawerFolderUi?>(null) }
    var isDockAppPickerOpen by remember { mutableStateOf(false) }
    var isResetConfirmDialogOpen by remember { mutableStateOf(false) }

    val navigateBack: () -> Unit = {
        when {
            uiState.settingsInitialDestination != SettingsDestination.HUB &&
                currentDestination == uiState.settingsInitialDestination -> {
                onClose()
            }

            currentDestination != SettingsDestination.HUB -> {
                currentDestination = SettingsDestination.HUB
            }

            else -> {
                onClose()
            }
        }
    }

    BackHandler(onBack = navigateBack)

    val editingTheme = uiState.editingTheme
    val snackbarHostState = remember { SnackbarHostState() }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportCustomFont(uri)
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

    // Dynamic 1-line subtitles for the top-level Settings Hub
    val fontLabel = when (val choice = editingTheme.fontChoice) {
        is FontChoice.System -> choice.family.displayName
        is FontChoice.Custom -> choice.displayName
    }
    val presetCount = uiState.themeConfig.savedIconPackPresets.size
    val dockConfig = editingTheme.dockConfig
    val activePolicyCount = uiState.appPolicies.values.count { it.isActivePolicy }
    val corePermissionsGranted = listOf(
        uiState.isDefaultLauncher,
        uiState.isNotificationListenerEnabled,
        uiState.isUsageAccessGranted,
    ).count { it }
    val homePageTitle = editingTheme.pages
        .firstOrNull { it.pageId == editingTheme.homePageId }
        ?.let { editingTheme.displayTitleFor(it) }
        ?: "Page 1"
    val totalPageCount = editingTheme.pages.size
    val dateTapLabel = uiState.themeConfig.calendarPackageOverride?.let { pkg ->
        uiState.rawApps.firstOrNull { !it.isPinnedShortcut && it.packageName == pkg }?.label ?: pkg
    } ?: "System Default"
    val clockTapLabel = uiState.themeConfig.clockPackageOverride?.let { pkg ->
        uiState.rawApps.firstOrNull { !it.isPinnedShortcut && it.packageName == pkg }?.label ?: pkg
    } ?: "System Default"

    val headerWidget = editingTheme.headerWidget
    val headerWidgetSubtitle = if (headerWidget.isEnabled) {
        buildString {
            append("On • ")
            append(headerWidget.style.displayName)
            if (headerWidget.showBattery) append(" • Battery")
        }
    } else {
        "Hidden"
    }

    val hubItems = listOf(
        // Appearance & Customization
        SettingsHubItem(
            id = "theme_typography",
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.Edit,
            title = "Theme & Typography",
            subtitle = "$fontLabel • ${editingTheme.iconStyle.displayName}",
            keywords = "font custom ttf otf alignment spacing scrollbar grid density icons adw pack preview",
            onClick = { currentDestination = SettingsDestination.THEME_TYPOGRAPHY },
        ),
        SettingsHubItem(
            id = "header_widget",
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.DateRange,
            title = "Clock & Header Widget",
            subtitle = headerWidgetSubtitle,
            keywords = "clock calendar battery header widget style preset font alignment date tap app alarm time",
            onClick = { currentDestination = SettingsDestination.HEADER_WIDGET },
        ),
        SettingsHubItem(
            id = "custom_icon_studio",
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.Star,
            title = "Custom Icon Studio",
            subtitle = if (editingTheme.customIconPack.isEnabled) {
                "Active • ${editingTheme.customIconPack.iconShape.displayName}"
            } else {
                "Off • $presetCount ${if (presetCount == 1) "preset" else "presets"}"
            },
            keywords = "material 3 monochrome icon pack creator shape palette wallpaper color preset smart extract fallback contrast logo priority threshold detail fill",
            onClick = { currentDestination = SettingsDestination.CUSTOM_ICON_STUDIO },
        ),
        SettingsHubItem(
            id = "bottom_bar",
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.Menu,
            title = "Bottom Bar (Dock)",
            subtitle = if (dockConfig.isEnabled) {
                "On • ${uiState.dockApps.size}/${dockConfig.maxItems} slots"
            } else {
                "Off"
            },
            keywords = "dock pinned apps slots labels frosted glass corner radius",
            onClick = { currentDestination = SettingsDestination.BOTTOM_BAR },
        ),
        SettingsHubItem(
            id = "foldable_layouts",
            category = SettingsCategory.APPEARANCE,
            icon = Icons.Rounded.Settings,
            title = "Independent Cover & Inner Layouts",
            subtitle = if (uiState.themeConfig.independentCoverAndInnerLayouts) {
                "Independent • Editing ${uiState.editingLayoutTarget.displayName}"
            } else {
                "Shared Cover & Inner layout"
            },
            keywords = "foldable compact expanded dual screen layout toggle",
            onClick = { currentDestination = SettingsDestination.FOLDABLE_LAYOUTS },
        ),
        // Layout & Pages
        SettingsHubItem(
            id = "page_manager",
            category = SettingsCategory.LAYOUT_PAGES,
            icon = Icons.Rounded.Home,
            title = "Page Manager",
            subtitle = "Home: $homePageTitle • $totalPageCount ${if (totalPageCount == 1) "page" else "pages"}",
            keywords = "reorder add remove delete rename pages default home page app list move",
            onClick = { currentDestination = SettingsDestination.PAGE_MANAGER },
        ),
        SettingsHubItem(
            id = "drawer_sort_folders",
            category = SettingsCategory.LAYOUT_PAGES,
            icon = Icons.Rounded.List,
            title = "App List & Folders",
            subtitle = "Sorted: ${editingTheme.drawerSortMode.displayName} • ${uiState.drawerFolders.size} ${if (uiState.drawerFolders.size == 1) "folder" else "folders"}",
            keywords = "drawer sorting alphabetical recently used most used custom order folders overrides slider position thumb one-handed alphabet scrollbar",
            onClick = { currentDestination = SettingsDestination.DRAWER_SORT_FOLDERS },
        ),
        // Focus & Anti-Doomscrolling
        SettingsHubItem(
            id = "app_rules_challenges",
            category = SettingsCategory.FOCUS,
            icon = Icons.Rounded.Lock,
            title = "App Rules & Challenge Gates",
            subtitle = if (activePolicyCount == 0) {
                "No apps guarded"
            } else {
                "$activePolicyCount ${if (activePolicyCount == 1) "app" else "apps"} guarded"
            },
            keywords = "focus doomscrolling math quiz typing breathe pattern memory cooldown rename hide pin",
            onClick = { currentDestination = SettingsDestination.APP_RULES_CHALLENGES },
        ),
        SettingsHubItem(
            id = "promo_detector",
            category = SettingsCategory.FOCUS,
            icon = Icons.Rounded.Notifications,
            title = "Promotional Notification Detector",
            subtitle = when {
                !uiState.isNotificationListenerEnabled -> "Off • Needs Notification Access"
                uiState.promoOffenders.isNotEmpty() -> "Active • ${uiState.promoOffenders.size} flagged"
                else -> "Active • On-device (Option A)"
            },
            keywords = "promo spam notification listener option a mute channels",
            onClick = { currentDestination = SettingsDestination.PROMO_DETECTOR },
        ),
        SettingsHubItem(
            id = "daily_usage_badges",
            category = SettingsCategory.FOCUS,
            icon = Icons.Rounded.DateRange,
            title = "Daily Usage Badges",
            subtitle = when {
                !editingTheme.showDailyUsageBadges -> "Off"
                !uiState.isUsageAccessGranted -> "Needs Usage Access"
                else -> "On • Usage Access granted"
            },
            keywords = "screen time pills usage stats badges daily",
            onClick = { currentDestination = SettingsDestination.DAILY_USAGE_BADGES },
        ),
        // Data & System
        SettingsHubItem(
            id = "backup_restore",
            category = SettingsCategory.DATA_SYSTEM,
            icon = Icons.Rounded.Share,
            title = "Export / Import Theme JSON",
            subtitle = "Backup & restore • $presetCount icon ${if (presetCount == 1) "preset" else "presets"}",
            keywords = "json backup export import reset theme",
            onClick = { currentDestination = SettingsDestination.BACKUP_RESTORE },
        ),
        SettingsHubItem(
            id = "onboarding",
            category = SettingsCategory.DATA_SYSTEM,
            icon = Icons.Rounded.Info,
            title = "Re-run Onboarding",
            subtitle = "4-step setup & permissions guide",
            keywords = "setup guide tutorial welcome",
            onClick = onOpenOnboarding,
        ),
        SettingsHubItem(
            id = "permissions_status",
            category = SettingsCategory.DATA_SYSTEM,
            icon = Icons.Rounded.CheckCircle,
            title = "Permissions Status",
            subtitle = "$corePermissionsGranted/3 core permissions granted",
            keywords = "default launcher notification access usage access accessibility gesture swipe",
            onClick = { currentDestination = SettingsDestination.PERMISSIONS_STATUS },
        ),
    )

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
                    IconButton(onClick = navigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = currentDestination.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                    if (currentDestination == SettingsDestination.THEME_TYPOGRAPHY) {
                        IconButton(onClick = { isResetConfirmDialogOpen = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset current theme",
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                val forward = targetState != SettingsDestination.HUB
                if (forward) {
                    (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 8 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 8 } + fadeOut())
                }
            },
            label = "settingsNavigation",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { destination ->
            when (destination) {
                SettingsDestination.HUB -> {
                    val trimmedQuery = hubSearchQuery.trim()
                    val filteredItems = remember(hubItems, trimmedQuery) {
                        if (trimmedQuery.isEmpty()) {
                            hubItems
                        } else {
                            hubItems.filter { item ->
                                item.title.contains(trimmedQuery, ignoreCase = true) ||
                                    item.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                                    item.keywords.contains(trimmedQuery, ignoreCase = true) ||
                                    item.category.title.contains(trimmedQuery, ignoreCase = true)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        item(key = "hub_search") {
                            OutlinedTextField(
                                value = hubSearchQuery,
                                onValueChange = { hubSearchQuery = it },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = if (hubSearchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { hubSearchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                placeholder = { Text("Search settings...") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (uiState.themeConfig.independentCoverAndInnerLayouts && trimmedQuery.isEmpty()) {
                            item(key = "hub_layout_target_bar") {
                                EditingLayoutTargetBar(
                                    editingLayoutTarget = uiState.editingLayoutTarget,
                                    isExpandedLayout = uiState.isExpandedLayout,
                                    onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                                )
                            }
                        }

                        if (filteredItems.isEmpty()) {
                            item(key = "hub_search_empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "No settings match \"$trimmedQuery\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.72f),
                                    )
                                    TextButton(onClick = { hubSearchQuery = "" }) {
                                        Text("Clear search")
                                    }
                                }
                            }
                        } else {
                            SettingsCategory.entries.forEach { category ->
                                val categoryItems = filteredItems.filter { it.category == category }
                                if (categoryItems.isNotEmpty()) {
                                    item(key = "cat_${category.name}") {
                                        SettingsCategoryGroupCard(
                                            categoryTitle = category.title,
                                            items = categoryItems,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "hub_bottom_spacer") {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

                SettingsDestination.THEME_TYPOGRAPHY -> {
                    ThemeTypographySubScreen(
                        uiState = uiState,
                        previewApps = previewApps,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onSelectSystemFont = onSelectSystemFont,
                        onLaunchFontPicker = { fontPickerLauncher.launch(arrayOf("*/*")) },
                        onUpdateRowSpacing = onUpdateRowSpacing,
                        onSelectTextAlignment = onSelectTextAlignment,
                        onSelectScrollbarSide = onSelectScrollbarSide,
                        onSelectHomeGridDensity = onSelectHomeGridDensity,
                        onSelectIconStyle = onSelectIconStyle,
                        onSelectIconPack = onSelectIconPack,
                        onRefreshIconPacks = onRefreshIconPacks,
                    )
                }

                SettingsDestination.CUSTOM_ICON_STUDIO -> {
                    CustomIconStudioSubScreen(
                        uiState = uiState,
                        studioPreviewApps = studioPreviewApps,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onUpdateCustomIconPack = onUpdateCustomIconPack,
                        onPullIconColorsFromWallpaper = onPullIconColorsFromWallpaper,
                        onApplyCustomIconPackPreset = onApplyCustomIconPackPreset,
                        onSaveCustomIconPackPreset = onSaveCustomIconPackPreset,
                        onDeleteCustomIconPackPreset = onDeleteCustomIconPackPreset,
                        composeCustomIconPreviews = composeCustomIconPreviews,
                        resolveCustomColorArgb = resolveCustomColorArgb,
                        onExportThemeJson = {
                            exportJsonLauncher.launch("broeski-launcher-theme.json")
                        },
                    )
                }

                SettingsDestination.BOTTOM_BAR -> {
                    BottomBarSubScreen(
                        uiState = uiState,
                        previewApps = previewApps,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onUpdateDockConfig = onUpdateDockConfig,
                        onMoveDockItem = onMoveDockItem,
                        onRemoveAppFromDock = onRemoveAppFromDock,
                        onResetDockToDefaults = onResetDockToDefaults,
                        onOpenDockAppPicker = { isDockAppPickerOpen = true },
                    )
                }

                SettingsDestination.FOLDABLE_LAYOUTS -> {
                    FoldableLayoutsSubScreen(
                        uiState = uiState,
                        onToggleIndependentLayouts = onToggleIndependentLayouts,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                    )
                }

                SettingsDestination.PAGE_MANAGER -> {
                    PageManagerSubScreen(
                        uiState = uiState,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onSetHomePage = onSetHomePage,
                        onAddPage = onAddPage,
                        onDeletePage = onDeletePage,
                        onMovePage = onMovePage,
                        onRenamePage = onRenamePage,
                    )
                }

                SettingsDestination.DRAWER_SORT_FOLDERS -> {
                    DrawerSortFoldersSubScreen(
                        uiState = uiState,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onSelectDrawerSortMode = onSelectDrawerSortMode,
                        onSelectAlphabetSliderPosition = onSelectAlphabetSliderPosition,
                        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                        onOpenCustomOrderDialog = { isCustomOrderDialogOpen = true },
                        onReorderDrawerFolders = onReorderDrawerFolders,
                        onEditFolder = { editingFolder = it },
                        onDeleteDrawerFolder = onDeleteDrawerFolder,
                        onOpenCreateFolderDialog = { isCreateFolderDialogOpen = true },
                        onEditApp = { editingApp = it },
                        onOpenAllAppsRules = {
                            currentDestination = SettingsDestination.APP_RULES_CHALLENGES
                        },
                    )
                }

                SettingsDestination.HEADER_WIDGET -> {
                    HeaderWidgetSubScreen(
                        uiState = uiState,
                        onSelectEditingLayoutTarget = onSelectEditingLayoutTarget,
                        onUpdateHeaderWidgetConfig = onUpdateHeaderWidgetConfig,
                        onLaunchHeaderFontPicker = { headerFontPickerLauncher.launch(arrayOf("*/*")) },
                        onSetCalendarPackageOverride = onSetCalendarPackageOverride,
                        onSetClockPackageOverride = onSetClockPackageOverride,
                    )
                }

                SettingsDestination.APP_RULES_CHALLENGES -> {
                    AppRulesChallengesSubScreen(
                        uiState = uiState,
                        filteredApps = filteredApps,
                        appFilterQuery = appFilterQuery,
                        onAppFilterQueryChange = { appFilterQuery = it },
                        onEditApp = { editingApp = it },
                    )
                }

                SettingsDestination.PROMO_DETECTOR -> {
                    PromoDetectorSubScreen(
                        uiState = uiState,
                        onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                        onTurnOffPromoChannel = onTurnOffPromoChannel,
                        onKeepPromoChannel = onKeepPromoChannel,
                    )
                }

                SettingsDestination.DAILY_USAGE_BADGES -> {
                    DailyUsageBadgesSubScreen(
                        uiState = uiState,
                        onToggleDailyUsageBadges = onToggleDailyUsageBadges,
                        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                        onEditApp = { editingApp = it },
                    )
                }

                SettingsDestination.BACKUP_RESTORE -> {
                    BackupRestoreSubScreen(
                        presetCount = presetCount,
                        onExportThemeJson = {
                            exportJsonLauncher.launch("broeski-launcher-theme.json")
                        },
                        onImportThemeJson = {
                            importJsonLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*"),
                            )
                        },
                        onRequestResetTheme = { isResetConfirmDialogOpen = true },
                    )
                }

                SettingsDestination.PERMISSIONS_STATUS -> {
                    PermissionsStatusSubScreen(
                        uiState = uiState,
                        onRequestDefaultLauncher = onRequestDefaultLauncher,
                        onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    )
                }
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

    if (isResetConfirmDialogOpen) {
        AlertDialog(
            onDismissRequest = { isResetConfirmDialogOpen = false },
            title = { Text("Reset Current Theme?") },
            text = {
                Text("This resets fonts, spacing, dock, home pages, icons, and overrides for the currently edited layout. Your Room app rules and folders will stay intact.")
            },
            dismissButton = {
                TextButton(onClick = { isResetConfirmDialogOpen = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isResetConfirmDialogOpen = false
                        onResetCurrentTheme()
                    },
                ) {
                    Text("Reset")
                }
            },
        )
    }
}
