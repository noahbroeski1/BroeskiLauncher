package com.broeski.launcher.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.broeski.launcher.data.font.FontLoader
import com.broeski.launcher.data.iconpack.IconComposer
import com.broeski.launcher.data.iconpack.IconPackManager
import com.broeski.launcher.data.iconpack.ResolvedIconPackSpec
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppOverride
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconPackPreset
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.DrawerFolderWithApps
import com.broeski.launcher.data.model.DrawerSortMode
import com.broeski.launcher.data.model.FontChoice
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetFont
import com.broeski.launcher.data.model.HomeFolderItemUi
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeFolderWithItems
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.HomeGridItem
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.LauncherThemeConfig
import com.broeski.launcher.data.model.NotificationStats
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.SystemFont
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetStackEntity
import com.broeski.launcher.data.model.WidgetStackItemUi
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.data.repository.AppPolicyRepository
import com.broeski.launcher.data.repository.AppRepository
import com.broeski.launcher.data.repository.DrawerRepository
import com.broeski.launcher.data.repository.HomeGridRepository
import com.broeski.launcher.data.repository.LaunchDecision
import com.broeski.launcher.data.repository.NotificationStatsRepository
import com.broeski.launcher.data.repository.OnboardingRepository
import com.broeski.launcher.data.repository.PinnedShortcutRepository
import com.broeski.launcher.data.repository.ThemeRepository
import com.broeski.launcher.data.repository.WidgetStackRepository
import com.broeski.launcher.system.AppUsageMetrics
import com.broeski.launcher.system.DefaultLauncherController
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.system.NotificationShadeController
import com.broeski.launcher.system.PromoNotificationController
import com.broeski.launcher.system.UsageStatsHelper
import com.broeski.launcher.ui.challenge.ActiveChallengeSession
import com.broeski.launcher.ui.challenge.LaunchChallengeRegistry
import com.broeski.launcher.ui.screen.settings.SettingsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LauncherViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val pinnedShortcutRepository: PinnedShortcutRepository,
    private val themeRepository: ThemeRepository,
    private val appPolicyRepository: AppPolicyRepository,
    private val widgetStackRepository: WidgetStackRepository,
    private val homeGridRepository: HomeGridRepository,
    private val drawerRepository: DrawerRepository,
    private val launcherWidgetHost: LauncherWidgetHost,
    private val challengeRegistry: LaunchChallengeRegistry,
    private val iconPackManager: IconPackManager,
    private val iconComposer: IconComposer,
    private val fontLoader: FontLoader,
    private val notificationShadeController: NotificationShadeController,
    private val notificationStatsRepository: NotificationStatsRepository,
    private val promoNotificationController: PromoNotificationController,
    private val onboardingRepository: OnboardingRepository,
    private val defaultLauncherController: DefaultLauncherController,
    private val usageStatsHelper: UsageStatsHelper,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    data class PendingWidgetAddRequest(
        val stackId: String?,
        val promoteGridItemId: String?,
        val pageId: String,
        val displayTarget: WidgetDisplayTarget,
        val preferredCellX: Int?,
        val preferredCellY: Int?,
        val spanX: Int,
        val spanY: Int,
        val appWidgetId: Int,
    )

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var cachedRawSystemApps: List<AppInfo> = emptyList()
    private var cachedPinnedShortcuts: List<AppInfo> = emptyList()
    private var cachedHomeFolders: List<HomeFolderWithItems> = emptyList()
    private var cachedPromoOffenderStats: List<NotificationStats> = emptyList()
    private var cachedFoldersWithApps: List<DrawerFolderWithApps> = emptyList()
    private var cachedCustomOrderByKey: Map<String, Int> = emptyMap()
    private var cachedUsageMetrics: Map<String, AppUsageMetrics> = emptyMap()
    private data class CustomIconPackSignature(
        val baseSpec: ResolvedIconPackSpec,
        val appIconOverrides: Map<String, AppIconOverrideMode>,
    )

    private var loadedIconPackPackage: String? = null
    private var loadedCustomIconPackSignature: CustomIconPackSignature? = null
    private var loadAppsJob: Job? = null
    private var hasLoadedAppsOnce: Boolean = false
    private var hasLoadedPinnedShortcuts: Boolean = false
    private var hasLoadedThemeConfig: Boolean = false
    private var nextChallengeSessionId: Long = 1L
    private var pendingWidgetAdd: PendingWidgetAddRequest? = null

    init {
        val restoredPendingWidget = restorePendingWidgetAddFromSavedState()
        val restoredPickerOpen = savedStateHandle.get<Boolean>(KEY_IS_WIDGET_PICKER_OPEN) == true &&
            restoredPendingWidget != null
        val restoredPendingAddPageId = restoredPendingWidget?.pageId
            ?: savedStateHandle.get<String>(KEY_PENDING_ADD_PAGE_ID)?.trim()?.takeIf { it.isNotEmpty() }
        if (restoredPendingWidget != null) {
            pendingWidgetAdd = restoredPendingWidget
        }
        if (restoredPendingAddPageId != null || restoredPickerOpen) {
            _uiState.update { state ->
                state.copy(
                    pendingAddPageId = restoredPendingAddPageId,
                    isWidgetPickerOpen = restoredPickerOpen,
                )
            }
        }
        viewModelScope.launch {
            themeRepository.seedDefaultDockIfNeeded()
        }
        viewModelScope.launch {
            themeRepository.themeConfig.collect { config ->
                applyThemeConfig(config)
            }
        }
        viewModelScope.launch {
            appPolicyRepository.observePolicies().collect { policies ->
                _uiState.update { state ->
                    state.copy(appPolicies = policies)
                }
            }
        }
        viewModelScope.launch {
            pinnedShortcutRepository.observePinnedShortcuts().collect { shortcuts ->
                cachedPinnedShortcuts = shortcuts
                hasLoadedPinnedShortcuts = true
                if (hasLoadedAppsOnce) {
                    reapplyOverrides(_uiState.value.activeTheme)
                }
            }
        }
        viewModelScope.launch {
            drawerRepository.observeFoldersWithApps().collect { folders ->
                cachedFoldersWithApps = folders
                if (hasLoadedAppsOnce) {
                    reapplyOverrides(_uiState.value.activeTheme)
                }
            }
        }
        viewModelScope.launch {
            drawerRepository.observeCustomAppOrders().collect { orders ->
                cachedCustomOrderByKey = orders
                if (hasLoadedAppsOnce) {
                    reapplyOverrides(_uiState.value.activeTheme)
                }
            }
        }
        viewModelScope.launch {
            appRepository.observeAppChanges().collect {
                val activeTheme = _uiState.value.activeTheme
                loadApps(
                    forceRefresh = true,
                    iconPackPackageName = activeTheme.iconPackPackageName,
                    customIconPackConfig = activeTheme.customIconPack,
                    appIconOverrides = extractIconOverrides(activeTheme),
                )
                refreshIconPacks()
            }
        }
        viewModelScope.launch {
            notificationStatsRepository.observePromoOffenders().collect { offenders ->
                cachedPromoOffenderStats = offenders
                val resolved = resolvePromoOffenders(offenders, _uiState.value.rawApps)
                _uiState.update { state ->
                    state.copy(promoOffenders = resolved)
                }
            }
        }
        viewModelScope.launch {
            widgetStackRepository.observeWidgetStacks().collect { stacks ->
                _uiState.update { state ->
                    val nextEditingId = state.editingWidgetStackId?.takeIf { id ->
                        stacks.any { it.stackId == id }
                    }
                    state.copy(
                        widgetStacks = stacks,
                        editingWidgetStackId = nextEditingId,
                        resolvedHomeGridItems = resolveHomeGridItems(
                            gridItems = state.homeGridItems,
                            rawApps = state.rawApps,
                            widgetStacks = stacks,
                        ),
                    )
                }
                migrateLegacyPageIdsIfNeeded()
            }
        }
        viewModelScope.launch {
            homeGridRepository.observeGridItems().collect { gridItems ->
                _uiState.update { state ->
                    val nextResizingId = state.resizingGridItemId?.takeIf { id ->
                        gridItems.any { it.id == id }
                    }
                    val nextMovingId = state.movingGridItemId?.takeIf { id ->
                        gridItems.any { it.id == id }
                    }
                    val nextWidgetMenuId = state.widgetContextMenuGridItemId?.takeIf { id ->
                        gridItems.any { it.id == id }
                    }
                    val nextFolderMenuId = state.folderContextMenuGridItemId?.takeIf { id ->
                        gridItems.any { it.id == id }
                    }
                    state.copy(
                        homeGridItems = gridItems,
                        resizingGridItemId = nextResizingId,
                        movingGridItemId = nextMovingId,
                        widgetContextMenuGridItemId = nextWidgetMenuId,
                        folderContextMenuGridItemId = nextFolderMenuId,
                        resolvedHomeGridItems = resolveHomeGridItems(
                            gridItems = gridItems,
                            rawApps = state.rawApps,
                            widgetStacks = state.widgetStacks,
                            homeFolders = cachedHomeFolders,
                        ),
                    )
                }
                migrateLegacyPageIdsIfNeeded()
            }
        }
        viewModelScope.launch {
            homeGridRepository.observeHomeFolders().collect { folders ->
                cachedHomeFolders = folders
                _uiState.update { state ->
                    val nextFolderMenuId = state.folderContextMenuGridItemId?.takeIf { id ->
                        val gridItem = state.homeGridItems.firstOrNull { it.id == id }
                        gridItem != null && folders.any { it.folder.folderId == gridItem.packageOrStackId }
                    }
                    state.copy(
                        folderContextMenuGridItemId = nextFolderMenuId,
                        resolvedHomeGridItems = resolveHomeGridItems(
                            gridItems = state.homeGridItems,
                            rawApps = state.rawApps,
                            widgetStacks = state.widgetStacks,
                            homeFolders = folders,
                        ),
                    )
                }
                pruneMissingHomeFolderItemsIfReady()
            }
        }
        viewModelScope.launch {
            onboardingRepository.hasCompletedOnboarding.collect { completed ->
                _uiState.update { state ->
                    if (!state.isOnboardingChecked) {
                        state.copy(
                            isOnboardingChecked = true,
                            hasCompletedOnboarding = completed,
                            isOnboardingOpen = !completed,
                        )
                    } else {
                        state.copy(hasCompletedOnboarding = completed)
                    }
                }
            }
        }
        refreshIconPacks()
        onRefreshWallpaperPalette()
        onRefreshAccessibilityStatus()
        onRefreshNotificationListenerStatus()
        onRefreshDefaultLauncherStatus()
        onRefreshUsageStats()
    }

    private suspend fun applyThemeConfig(config: LauncherThemeConfig) {
        val state = _uiState.value
        val activeTheme = config.themeFor(state.isExpandedLayout)
        val effectiveEditingTarget = if (config.independentCoverAndInnerLayouts) {
            state.editingLayoutTarget
        } else {
            ThemeLayoutTarget.COMPACT
        }
        val editingTheme = if (
            config.independentCoverAndInnerLayouts &&
            effectiveEditingTarget == ThemeLayoutTarget.EXPANDED
        ) {
            config.expandedTheme
        } else {
            config.compactTheme
        }

        val activeFontFamily = fontLoader.resolveFontFamily(activeTheme.fontChoice)
        val editingFontFamily = if (editingTheme.fontChoice == activeTheme.fontChoice) {
            activeFontFamily
        } else {
            fontLoader.resolveFontFamily(editingTheme.fontChoice)
        }
        val activeHeaderFontFamily = fontLoader.resolveHeaderFontFamily(
            headerConfig = activeTheme.headerWidget,
            themeFontChoice = activeTheme.fontChoice,
        )
        val editingHeaderFontFamily = if (
            editingTheme.headerWidget == activeTheme.headerWidget &&
            editingTheme.fontChoice == activeTheme.fontChoice
        ) {
            activeHeaderFontFamily
        } else {
            fontLoader.resolveHeaderFontFamily(
                headerConfig = editingTheme.headerWidget,
                themeFontChoice = editingTheme.fontChoice,
            )
        }

        val resolvedCustomSpec = if (activeTheme.customIconPack.isEnabled) {
            iconComposer.resolveSpec(activeTheme.customIconPack)
        } else {
            null
        }
        hasLoadedThemeConfig = true
        _uiState.update { current ->
            current.copy(
                themeConfig = config,
                isThemeLoaded = true,
                editingLayoutTarget = effectiveEditingTarget,
                activeFontFamily = activeFontFamily,
                activeHeaderFontFamily = activeHeaderFontFamily,
                editingFontFamily = editingFontFamily,
                editingHeaderFontFamily = editingHeaderFontFamily,
                customIconBackgroundArgb = resolvedCustomSpec?.backgroundArgb,
                customIconForegroundArgb = resolvedCustomSpec?.foregroundArgb,
            )
        }
        migrateLegacyPageIdsIfNeeded()

        val targetIconPack = activeTheme.iconPackPackageName
        val targetCustomPack = activeTheme.customIconPack
        val targetIconOverrides = extractIconOverrides(activeTheme)
        val targetCustomPackSignature = if (targetCustomPack.isEnabled) {
            CustomIconPackSignature(
                baseSpec = iconComposer.resolveSpec(targetCustomPack).baseSpec(),
                appIconOverrides = targetIconOverrides,
            )
        } else {
            null
        }
        if (!hasLoadedAppsOnce ||
            targetIconPack != loadedIconPackPackage ||
            targetCustomPackSignature != loadedCustomIconPackSignature
        ) {
            loadApps(
                forceRefresh = false,
                iconPackPackageName = targetIconPack,
                customIconPackConfig = targetCustomPack,
                appIconOverrides = targetIconOverrides,
            )
        } else {
            reapplyOverrides(activeTheme)
        }
    }

    private fun extractIconOverrides(theme: LauncherTheme): Map<String, AppIconOverrideMode> =
        theme.appOverrides.mapNotNull { (key, override) ->
            override.iconOverrideMode
                .takeIf { it != AppIconOverrideMode.AUTO }
                ?.let { key to it }
        }.toMap()

    private fun loadApps(
        forceRefresh: Boolean,
        iconPackPackageName: String?,
        customIconPackConfig: CustomIconPackConfig? = _uiState.value.activeTheme.customIconPack,
        appIconOverrides: Map<String, AppIconOverrideMode> = extractIconOverrides(_uiState.value.activeTheme),
    ) {
        val shouldDebounce = hasLoadedAppsOnce && !forceRefresh && customIconPackConfig?.isEnabled == true
        loadAppsJob?.cancel()
        loadAppsJob = viewModelScope.launch {
            if (shouldDebounce) {
                delay(120L)
            }
            val effectiveSignature = customIconPackConfig
                ?.takeIf { it.isEnabled }
                ?.let {
                    CustomIconPackSignature(
                        baseSpec = iconComposer.resolveSpec(it).baseSpec(),
                        appIconOverrides = appIconOverrides,
                    )
                }
            val apps = appRepository.getInstalledApps(
                forceRefresh = forceRefresh,
                iconPackPackageName = iconPackPackageName,
                customIconPackConfig = customIconPackConfig,
                appIconOverrides = appIconOverrides,
            )
            cachedRawSystemApps = apps
            loadedIconPackPackage = iconPackPackageName
            loadedCustomIconPackSignature = effectiveSignature
            hasLoadedAppsOnce = true
            reapplyOverrides(_uiState.value.activeTheme)
        }
    }

    private fun reapplyOverrides(activeTheme: LauncherTheme) {
        val overrides = activeTheme.appOverrides
        val transformed = (cachedRawSystemApps + cachedPinnedShortcuts).map { app ->
            val override = overrides[app.appKey]
            val effectiveLabel = override?.customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: app.originalLabel
            app.copy(
                label = effectiveLabel,
                firstLetter = AppInfo.computeFirstLetter(effectiveLabel),
                isHidden = override?.isHidden ?: false,
                isPinnedFavorite = override?.isPinnedFavorite ?: false,
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

        val visibleApps = transformed.filterNot { it.isHidden }
        val sortedVisibleApps = sortApps(
            apps = visibleApps,
            sortMode = activeTheme.drawerSortMode,
            usageMetrics = cachedUsageMetrics,
            customOrderByKey = cachedCustomOrderByKey,
        )
        val pinnedFavorites = visibleApps.filter { it.isPinnedFavorite }
        val favorites = if (pinnedFavorites.isNotEmpty()) {
            pinnedFavorites
        } else {
            visibleApps.take(DEFAULT_FAVORITES_COUNT)
        }

        val appsByKey = visibleApps.associateBy { it.appKey }
        val appsByPackage = visibleApps
            .filterNot { it.isPinnedShortcut }
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.first() }

        val folderIdByAppKey = mutableMapOf<String, String>()
        val resolvedFolders = cachedFoldersWithApps.map { folderWithApps ->
            val memberApps = folderWithApps.appRefs
                .mapNotNull { ref ->
                    appsByKey[ref.packageName] ?: appsByPackage[ref.packageName]
                }
                .distinctBy { it.appKey }
            val sortedMembers = sortApps(
                apps = memberApps,
                sortMode = activeTheme.drawerSortMode,
                usageMetrics = cachedUsageMetrics,
                customOrderByKey = cachedCustomOrderByKey,
            )
            for (member in sortedMembers) {
                folderIdByAppKey[member.appKey] = folderWithApps.folder.folderId
            }
            DrawerFolderUi(
                folderId = folderWithApps.folder.folderId,
                name = folderWithApps.folder.name,
                sortOrder = folderWithApps.folder.sortOrder,
                iconOverride = folderWithApps.folder.iconOverride,
                isExpanded = folderWithApps.folder.isExpanded,
                apps = sortedMembers,
            )
        }

        val ungroupedApps = sortedVisibleApps.filterNot { it.appKey in folderIdByAppKey }

        val letters = if (activeTheme.drawerSortMode == DrawerSortMode.ALPHABETICAL) {
            ungroupedApps
                .map { it.firstLetter }
                .distinct()
                .sortedWith(
                    compareBy<Char> { if (it == '#') 1 else 0 }.thenBy { it },
                )
        } else {
            emptyList()
        }

        val dockConfig = activeTheme.dockConfig
        val resolvedDockApps = if (dockConfig.useCustomPinnedEntries || dockConfig.pinnedEntries.isNotEmpty()) {
            dockConfig.pinnedEntries
                .mapNotNull { entry ->
                    appsByKey[entry] ?: appsByPackage[entry]
                }
                .distinctBy { it.appKey }
                .take(dockConfig.maxItems)
        } else {
            favorites.take(dockConfig.maxItems)
        }

        _uiState.update { state ->
            val updatedContextMenu = state.contextMenu?.let { menu ->
                val refreshedApp = transformed.firstOrNull {
                    it.appKey == menu.app.appKey && it.userHandle == menu.app.userHandle
                }
                if (refreshedApp != null) menu.copy(app = refreshedApp) else menu
            }
            state.copy(
                isLoading = false,
                rawApps = transformed,
                allApps = sortedVisibleApps,
                favoriteApps = favorites,
                availableLetters = letters,
                drawerFolders = resolvedFolders,
                ungroupedDrawerApps = ungroupedApps,
                appFolderIdByKey = folderIdByAppKey,
                customOrderByKey = cachedCustomOrderByKey,
                appUsageMetricsByPackage = cachedUsageMetrics,
                dockApps = resolvedDockApps,
                contextMenu = updatedContextMenu,
                promoOffenders = resolvePromoOffenders(cachedPromoOffenderStats, transformed),
                resolvedHomeGridItems = resolveHomeGridItems(
                    gridItems = state.homeGridItems,
                    rawApps = transformed,
                    widgetStacks = state.widgetStacks,
                    homeFolders = cachedHomeFolders,
                ),
            )
        }
        pruneMissingHomeFolderItemsIfReady()
    }

    private fun sortApps(
        apps: List<AppInfo>,
        sortMode: DrawerSortMode,
        usageMetrics: Map<String, AppUsageMetrics>,
        customOrderByKey: Map<String, Int>,
    ): List<AppInfo> = when (sortMode) {
        DrawerSortMode.ALPHABETICAL -> {
            apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        }

        DrawerSortMode.RECENTLY_USED -> {
            apps.sortedWith(
                compareByDescending<AppInfo> { app ->
                    if (app.isPinnedShortcut) 0L else usageMetrics[app.packageName]?.lastTimeUsed ?: 0L
                }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
        }

        DrawerSortMode.MOST_USED -> {
            apps.sortedWith(
                compareByDescending<AppInfo> { app ->
                    if (app.isPinnedShortcut) 0L else usageMetrics[app.packageName]?.totalTimeInForeground ?: 0L
                }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
        }

        DrawerSortMode.CUSTOM_ORDER -> {
            apps.sortedWith(
                compareBy<AppInfo> { app ->
                    customOrderByKey[app.appKey]
                        ?: if (!app.isPinnedShortcut) customOrderByKey[app.packageName] else null
                        ?: Int.MAX_VALUE
                }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
        }
    }

    private fun resolveHomeGridItems(
        gridItems: List<HomeGridItem>,
        rawApps: List<AppInfo>,
        widgetStacks: List<WidgetStackUi>,
        homeFolders: List<HomeFolderWithItems> = cachedHomeFolders,
    ): List<HomeGridItemUi> {
        val appsByKey = rawApps.associateBy { it.appKey }
        val stacksById = widgetStacks.associateBy { it.stackId }
        val foldersById = homeFolders.associateBy { it.folder.folderId }
        return gridItems.mapNotNull { item ->
            when (item.itemType) {
                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> {
                    val app = appsByKey[item.packageOrStackId] ?: return@mapNotNull null
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        app = app,
                    )
                }

                HomeGridItemType.HOME_FOLDER -> {
                    val folderWithItems = foldersById[item.packageOrStackId] ?: return@mapNotNull null
                    val resolvedItems = folderWithItems.items
                        .sortedBy { it.sortOrder }
                        .mapNotNull { entity ->
                            val app = appsByKey[entity.packageOrKey] ?: return@mapNotNull null
                            HomeFolderItemUi(
                                packageOrKey = entity.packageOrKey,
                                isShortcut = entity.isShortcut,
                                sortOrder = entity.sortOrder,
                                app = app,
                            )
                        }
                    if (resolvedItems.isEmpty()) return@mapNotNull null
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        homeFolder = HomeFolderUi(
                            folderId = folderWithItems.folder.folderId,
                            name = folderWithItems.folder.name,
                            items = resolvedItems,
                        ),
                    )
                }

                HomeGridItemType.WIDGET_STACK -> {
                    val stack = stacksById[item.packageOrStackId] ?: return@mapNotNull null
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        widgetStack = stack,
                    )
                }

                HomeGridItemType.WIDGET -> {
                    val appWidgetId = item.packageOrStackId.toIntOrNull() ?: return@mapNotNull null
                    val info = launcherWidgetHost.getAppWidgetInfo(appWidgetId)
                    val singleWidget = WidgetStackItemUi(
                        appWidgetId = appWidgetId,
                        stackId = item.id,
                        sortOrder = 0,
                        label = info?.let { launcherWidgetHost.resolveProviderLabel(it) }
                            ?: "Widget #$appWidgetId",
                        providerPackage = info?.provider?.packageName,
                        isConfigurable = info != null && launcherWidgetHost.isReconfigurable(info),
                        isAvailable = info != null,
                    )
                    HomeGridItemUi(
                        id = item.id,
                        pageId = item.pageId,
                        itemType = item.itemType,
                        packageOrStackId = item.packageOrStackId,
                        cellX = item.cellX,
                        cellY = item.cellY,
                        spanX = item.spanX,
                        spanY = item.spanY,
                        displayTarget = item.displayTarget,
                        singleWidget = singleWidget,
                    )
                }
            }
        }
    }

    private fun pruneMissingHomeFolderItemsIfReady() {
        if (!hasLoadedAppsOnce || !hasLoadedPinnedShortcuts || cachedRawSystemApps.isEmpty()) return
        val folders = cachedHomeFolders
        if (folders.isEmpty()) return
        val validKeys = _uiState.value.rawApps.mapTo(mutableSetOf()) { it.appKey }
        val hasMissing = folders.any { folder ->
            folder.items.any { it.packageOrKey !in validKeys }
        }
        if (!hasMissing) return
        viewModelScope.launch {
            homeGridRepository.pruneMissingFolderItems(validKeys)
        }
    }

    private fun resolvePromoOffenders(
        stats: List<NotificationStats>,
        rawApps: List<AppInfo>,
    ): List<PromoOffenderItem> = stats.map { stat ->
        val appName = rawApps.firstOrNull {
            it.packageName == stat.packageName && !it.isPinnedShortcut
        }?.label ?: promoNotificationController.resolveAppLabel(stat.packageName)
        PromoOffenderItem(
            packageName = stat.packageName,
            channelId = stat.channelId,
            appName = appName,
            promoCount = stat.promoCount,
            lastSeenTimestamp = stat.lastSeenTimestamp,
        )
    }

    fun onWindowSizeClassChanged(isExpandedLayout: Boolean) {
        if (_uiState.value.isExpandedLayout == isExpandedLayout) return
        val config = _uiState.value.themeConfig
        _uiState.update { state ->
            state.copy(isExpandedLayout = isExpandedLayout)
        }
        viewModelScope.launch {
            applyThemeConfig(config)
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
    }

    fun onClearSearch() {
        _uiState.update { state ->
            state.copy(searchQuery = "")
        }
    }

    fun onHomePressed() {
        if (_uiState.value.isWidgetPickerOpen) {
            onWidgetAddCancelled()
        }
        _uiState.update { state ->
            state.copy(
                isSettingsOpen = false,
                settingsInitialDestination = SettingsDestination.HUB,
                activeChallenge = null,
                contextMenu = null,
                editingWidgetStackId = null,
                resizingGridItemId = null,
                movingGridItemId = null,
                widgetContextMenuGridItemId = null,
                folderContextMenuGridItemId = null,
                isWidgetPickerOpen = false,
                searchQuery = "",
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
                homeResetNonce = state.homeResetNonce + 1,
            )
        }
    }

    fun onExpandNotificationShade() {
        notificationShadeController.expandNotificationShade()
    }

    fun onRefreshAccessibilityStatus() {
        val enabled = notificationShadeController.isAccessibilityFallbackEnabled()
        _uiState.update { state ->
            if (state.isAccessibilityFallbackEnabled == enabled) {
                state
            } else {
                state.copy(isAccessibilityFallbackEnabled = enabled)
            }
        }
    }

    fun onOpenAccessibilitySettings() {
        notificationShadeController.openAccessibilitySettings()
    }

    fun onRefreshNotificationListenerStatus() {
        val enabled = promoNotificationController.isNotificationListenerEnabled()
        notificationStatsRepository.refreshOffenderWindow()
        _uiState.update { state ->
            if (state.isNotificationListenerEnabled == enabled) {
                state
            } else {
                state.copy(isNotificationListenerEnabled = enabled)
            }
        }
    }

    fun onOpenNotificationListenerSettings() {
        promoNotificationController.openNotificationListenerSettings()
    }

    fun onOpenOnboarding() {
        onRefreshDefaultLauncherStatus()
        onRefreshNotificationListenerStatus()
        onRefreshUsageStats()
        _uiState.update { state ->
            state.copy(
                isSettingsOpen = false,
                settingsInitialDestination = SettingsDestination.HUB,
                isOnboardingOpen = true,
            )
        }
    }

    fun onCompleteOnboarding() {
        _uiState.update { state ->
            state.copy(
                isOnboardingOpen = false,
                hasCompletedOnboarding = true,
                isOnboardingChecked = true,
            )
        }
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(true)
        }
        onRefreshUsageStats()
    }

    fun onDismissOnboarding() {
        if (_uiState.value.hasCompletedOnboarding) {
            _uiState.update { state ->
                state.copy(isOnboardingOpen = false)
            }
        } else {
            onCompleteOnboarding()
        }
    }

    fun onRefreshDefaultLauncherStatus() {
        val isDefault = defaultLauncherController.isDefaultLauncher()
        _uiState.update { state ->
            if (state.isDefaultLauncher == isDefault) {
                state
            } else {
                state.copy(isDefaultLauncher = isDefault)
            }
        }
    }

    fun createDefaultLauncherRoleIntent(): Intent? =
        defaultLauncherController.createRoleRequestIntent()

    fun onOpenFallbackHomeSettings() {
        defaultLauncherController.openFallbackHomeSettings()
    }

    fun onRefreshUsageStats() {
        val granted = usageStatsHelper.hasUsageAccessPermission()
        if (!granted) {
            cachedUsageMetrics = emptyMap()
            _uiState.update { state ->
                if (!state.isUsageAccessGranted && state.todayUsageMillisByPackage.isEmpty() && state.appUsageMetricsByPackage.isEmpty()) {
                    state
                } else {
                    state.copy(
                        isUsageAccessGranted = false,
                        todayUsageMillisByPackage = emptyMap(),
                        appUsageMetricsByPackage = emptyMap(),
                    )
                }
            }
            if (hasLoadedAppsOnce) {
                reapplyOverrides(_uiState.value.activeTheme)
            }
            return
        }
        _uiState.update { state ->
            if (state.isUsageAccessGranted) state else state.copy(isUsageAccessGranted = true)
        }
        viewModelScope.launch {
            val totals = usageStatsHelper.queryTodayUsageMillis()
            val metrics = usageStatsHelper.queryAppUsageMetrics()
            cachedUsageMetrics = metrics
            _uiState.update { state ->
                if (!state.isUsageAccessGranted) {
                    state
                } else {
                    state.copy(
                        todayUsageMillisByPackage = totals,
                        appUsageMetricsByPackage = metrics,
                    )
                }
            }
            if (hasLoadedAppsOnce) {
                reapplyOverrides(_uiState.value.activeTheme)
            }
        }
    }

    fun onOpenUsageAccessSettings() {
        usageStatsHelper.openUsageAccessSettings()
    }

    fun onTurnOffPromoChannel(offender: PromoOffenderItem) {
        promoNotificationController.openChannelNotificationSettings(
            packageName = offender.packageName,
            channelId = offender.channelId,
        )
    }

    fun onKeepPromoChannel(offender: PromoOffenderItem) {
        viewModelScope.launch {
            notificationStatsRepository.dismissChannelFor30Days(
                packageName = offender.packageName,
                channelId = offender.channelId,
            )
        }
    }

    fun onAlphabetScrub(letter: Char) {
        _uiState.update { state ->
            state.copy(
                searchQuery = "",
                activeAlphabetLetter = letter,
                isScrubbingAlphabet = true,
            )
        }
    }

    fun onAlphabetScrubEnd() {
        _uiState.update { state ->
            state.copy(isScrubbingAlphabet = false)
        }
    }

    fun onLaunchApp(app: AppInfo) {
        if (_uiState.value.activeChallenge != null) return
        viewModelScope.launch {
            when (val decision = appPolicyRepository.evaluateLaunch(app.policyKey)) {
                LaunchDecision.AllowImmediate -> {
                    appRepository.launchApp(app)
                    _uiState.update { state ->
                        state.copy(
                            contextMenu = null,
                            searchQuery = "",
                            activeAlphabetLetter = null,
                            isScrubbingAlphabet = false,
                        )
                    }
                }

                is LaunchDecision.RequireChallenge -> {
                    val challenge = challengeRegistry.createChallenge(decision.policy)
                    if (challenge == null) {
                        appRepository.launchApp(app)
                        _uiState.update { state ->
                            state.copy(
                                contextMenu = null,
                                searchQuery = "",
                                activeAlphabetLetter = null,
                                isScrubbingAlphabet = false,
                            )
                        }
                    } else {
                        val session = ActiveChallengeSession(
                            sessionId = nextChallengeSessionId++,
                            app = app,
                            policy = decision.policy,
                            challenge = challenge,
                        )
                        _uiState.update { state ->
                            state.copy(
                                contextMenu = null,
                                activeChallenge = session,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onOpenAppContextMenu(
        app: AppInfo,
        homeGridItemId: String? = null,
        homeGridPageId: String? = null,
        isFromDock: Boolean = false,
        dockIndex: Int? = null,
        homeFolderId: String? = null,
        homeFolderName: String? = null,
    ) {
        if (_uiState.value.activeChallenge != null) return
        val shouldLoadShortcuts = !app.isPinnedShortcut
        _uiState.update { state ->
            val folderId = state.appFolderIdByKey[app.appKey]
            val folderName = folderId?.let { id ->
                state.drawerFolders.firstOrNull { it.folderId == id }?.name
            }
            val resolvedDockIndex = dockIndex ?: state.dockApps.indexOfFirst { it.appKey == app.appKey }
                .takeIf { it >= 0 }
            state.copy(
                movingGridItemId = null,
                contextMenu = AppContextMenuState(
                    app = app,
                    shortcuts = emptyList(),
                    isLoadingShortcuts = shouldLoadShortcuts,
                    homeGridItemId = homeGridItemId,
                    homeGridPageId = homeGridPageId,
                    isFromDock = isFromDock || resolvedDockIndex != null,
                    dockIndex = resolvedDockIndex,
                    currentFolderId = folderId,
                    currentFolderName = folderName,
                    homeFolderId = homeFolderId,
                    homeFolderName = homeFolderName,
                ),
            )
        }
        if (!shouldLoadShortcuts) return

        viewModelScope.launch {
            val shortcuts = appRepository.getAppShortcuts(app)
            _uiState.update { state ->
                val current = state.contextMenu ?: return@update state
                if (current.app.appKey == app.appKey &&
                    current.app.userHandle == app.userHandle
                ) {
                    state.copy(
                        contextMenu = current.copy(
                            shortcuts = shortcuts,
                            isLoadingShortcuts = false,
                        ),
                    )
                } else {
                    state
                }
            }
        }
    }

    fun onDismissAppContextMenu() {
        _uiState.update { state ->
            if (state.contextMenu == null) state else state.copy(contextMenu = null)
        }
    }

    fun onLaunchShortcut(app: AppInfo, shortcut: AppShortcutItem) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update { state -> state.copy(contextMenu = null) }
        viewModelScope.launch {
            when (val decision = appPolicyRepository.evaluateLaunch(app.policyKey)) {
                LaunchDecision.AllowImmediate -> {
                    appRepository.launchShortcut(shortcut)
                    _uiState.update { state ->
                        state.copy(
                            searchQuery = "",
                            activeAlphabetLetter = null,
                            isScrubbingAlphabet = false,
                        )
                    }
                }

                is LaunchDecision.RequireChallenge -> {
                    val challenge = challengeRegistry.createChallenge(decision.policy)
                    if (challenge == null) {
                        appRepository.launchShortcut(shortcut)
                        _uiState.update { state ->
                            state.copy(
                                searchQuery = "",
                                activeAlphabetLetter = null,
                                isScrubbingAlphabet = false,
                            )
                        }
                    } else {
                        val session = ActiveChallengeSession(
                            sessionId = nextChallengeSessionId++,
                            app = app,
                            policy = decision.policy,
                            challenge = challenge,
                            shortcut = shortcut,
                        )
                        _uiState.update { state ->
                            state.copy(activeChallenge = session)
                        }
                    }
                }
            }
        }
    }

    fun onOpenAppInfo(app: AppInfo) {
        _uiState.update { state -> state.copy(contextMenu = null) }
        appRepository.openAppInfo(app)
    }

    fun onUninstallApp(app: AppInfo) {
        _uiState.update { state -> state.copy(contextMenu = null) }
        appRepository.requestUninstallApp(app)
    }

    fun onRemovePinnedShortcut(app: AppInfo) {
        val shortcutKey = app.pinnedShortcutKey ?: return
        _uiState.update { state -> state.copy(contextMenu = null) }
        val activeTarget = currentActiveTarget()
        viewModelScope.launch {
            pinnedShortcutRepository.deletePinnedShortcut(shortcutKey)
            homeGridRepository.removeItemsForKey(app.appKey)
            drawerRepository.removeAppFromAllFolders(app.appKey)
            appPolicyRepository.deletePolicy(app.policyKey)
            themeRepository.updateTheme(activeTarget) { theme ->
                val updatedOverrides = theme.appOverrides.toMutableMap()
                updatedOverrides.remove(app.appKey)
                val updatedDock = theme.dockConfig.copy(
                    pinnedEntries = theme.dockConfig.pinnedEntries.filterNot { it == app.appKey },
                )
                theme.copy(
                    appOverrides = updatedOverrides,
                    dockConfig = updatedDock,
                )
            }
            postStatus("Removed \"${app.label}\"")
        }
    }

    fun onChallengePassed() {
        val session = _uiState.value.activeChallenge ?: return
        _uiState.update { state ->
            state.copy(
                activeChallenge = null,
                searchQuery = "",
                activeAlphabetLetter = null,
                isScrubbingAlphabet = false,
            )
        }
        viewModelScope.launch {
            appPolicyRepository.recordChallengePassed(session.app.policyKey)
            val shortcut = session.shortcut
            if (shortcut != null) {
                appRepository.launchShortcut(shortcut)
            } else {
                appRepository.launchApp(session.app)
            }
        }
    }

    fun onChallengeCancelled() {
        _uiState.update { state ->
            state.copy(activeChallenge = null)
        }
    }

    fun onSaveAppPolicy(policy: AppPolicy) {
        viewModelScope.launch {
            if (!policy.isRestricted) {
                appPolicyRepository.deletePolicy(policy.packageName)
            } else {
                appPolicyRepository.savePolicy(policy)
            }
        }
    }

    fun onResetAppPolicyCooldown(packageName: String) {
        viewModelScope.launch {
            appPolicyRepository.resetCooldown(packageName)
        }
    }

    fun onSubmitSearch() {
        val firstMatch = _uiState.value.filteredApps.firstOrNull() ?: return
        onLaunchApp(firstMatch)
    }

    fun onOpenSettings() {
        openSettingsAt(SettingsDestination.HUB)
    }

    fun onOpenPageManager() {
        openSettingsAt(SettingsDestination.PAGE_MANAGER)
    }

    private fun openSettingsAt(initialDestination: SettingsDestination) {
        val state = _uiState.value
        val initialTarget = if (
            state.themeConfig.independentCoverAndInnerLayouts &&
            state.isExpandedLayout
        ) {
            ThemeLayoutTarget.EXPANDED
        } else {
            ThemeLayoutTarget.COMPACT
        }
        _uiState.update { current ->
            current.copy(
                isSettingsOpen = true,
                settingsInitialDestination = initialDestination,
                editingLayoutTarget = initialTarget,
            )
        }
        refreshIconPacks()
        onRefreshWallpaperPalette()
        viewModelScope.launch {
            applyThemeConfig(_uiState.value.themeConfig)
        }
    }

    fun onCloseSettings() {
        _uiState.update { state ->
            state.copy(
                isSettingsOpen = false,
                settingsInitialDestination = SettingsDestination.HUB,
            )
        }
    }

    fun onSelectEditingLayoutTarget(target: ThemeLayoutTarget) {
        val config = _uiState.value.themeConfig
        val resolvedTarget = if (config.independentCoverAndInnerLayouts) {
            target
        } else {
            ThemeLayoutTarget.COMPACT
        }
        _uiState.update { state ->
            state.copy(editingLayoutTarget = resolvedTarget)
        }
        viewModelScope.launch {
            applyThemeConfig(config)
        }
    }

    fun onToggleIndependentLayouts(enabled: Boolean) {
        viewModelScope.launch {
            themeRepository.setIndependentLayouts(enabled)
            if (!enabled) {
                _uiState.update { it.copy(editingLayoutTarget = ThemeLayoutTarget.COMPACT) }
            }
        }
    }

    private fun updateThemeFor(
        useActiveLayout: Boolean,
        transform: (LauncherTheme) -> LauncherTheme,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target, transform)
        }
    }

    fun onSelectSystemFont(systemFont: SystemFont, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(fontChoice = FontChoice.System(systemFont))
        }
    }

    fun onImportCustomFont(uri: Uri, useActiveLayout: Boolean = false) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            fontLoader.importFontFromUri(uri)
                .onSuccess { customFont ->
                    themeRepository.updateTheme(target) { theme ->
                        theme.copy(fontChoice = customFont)
                    }
                    postStatus("Imported font: ${customFont.displayName}")
                }
                .onFailure { error ->
                    postStatus(error.message ?: "Failed to import font.")
                }
        }
    }

    fun onUpdateRowSpacing(spacingDp: Float, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(rowSpacingDp = spacingDp)
        }
    }

    fun onSelectTextAlignment(alignment: LauncherTextAlignment, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(textAlignment = alignment)
        }
    }

    fun onSelectScrollbarSide(side: ScrollbarSide, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            val updatedPosition = when (theme.alphabetSliderPosition) {
                AlphabetSliderPosition.FULL_HEIGHT -> AlphabetSliderPosition.FULL_HEIGHT
                AlphabetSliderPosition.BOTTOM_LEFT,
                AlphabetSliderPosition.BOTTOM_RIGHT,
                -> if (side == ScrollbarSide.LEFT) {
                    AlphabetSliderPosition.BOTTOM_LEFT
                } else {
                    AlphabetSliderPosition.BOTTOM_RIGHT
                }

                AlphabetSliderPosition.CENTER_LEFT,
                AlphabetSliderPosition.CENTER_RIGHT,
                -> if (side == ScrollbarSide.LEFT) {
                    AlphabetSliderPosition.CENTER_LEFT
                } else {
                    AlphabetSliderPosition.CENTER_RIGHT
                }
            }
            theme.copy(
                scrollbarSide = side,
                alphabetSliderPosition = updatedPosition,
            )
        }
    }

    fun onSelectAlphabetSliderPosition(position: AlphabetSliderPosition, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            val updatedSide = when (position) {
                AlphabetSliderPosition.BOTTOM_LEFT,
                AlphabetSliderPosition.CENTER_LEFT,
                -> ScrollbarSide.LEFT

                AlphabetSliderPosition.BOTTOM_RIGHT,
                AlphabetSliderPosition.CENTER_RIGHT,
                -> ScrollbarSide.RIGHT

                AlphabetSliderPosition.FULL_HEIGHT -> theme.scrollbarSide
            }
            theme.copy(
                alphabetSliderPosition = position,
                scrollbarSide = updatedSide,
            )
        }
    }

    fun onSelectIconStyle(iconStyle: IconStyle, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(iconStyle = iconStyle)
        }
    }

    fun onSelectIconPack(packageName: String?, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(iconPackPackageName = packageName)
        }
    }

    fun onUpdateCustomIconPack(
        useActiveLayout: Boolean = false,
        transform: (CustomIconPackConfig) -> CustomIconPackConfig,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                theme.copy(customIconPack = transform(theme.customIconPack).sanitized())
            }
        }
    }

    fun onApplyCustomIconPackPreset(preset: CustomIconPackPreset, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(customIconPack = preset.config.copy(isEnabled = true).sanitized())
        }
        postStatus("Applied icon preset \"${preset.name}\"")
    }

    fun onSaveCustomIconPackPreset(name: String, useActiveLayout: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val currentConfig = if (useActiveLayout) {
            _uiState.value.activeTheme.customIconPack
        } else {
            _uiState.value.editingTheme.customIconPack
        }
        viewModelScope.launch {
            themeRepository.saveCustomIconPackPreset(trimmed, currentConfig)
            postStatus("Saved icon preset \"$trimmed\"")
        }
    }

    fun onDeleteCustomIconPackPreset(presetId: String) {
        viewModelScope.launch {
            themeRepository.deleteCustomIconPackPreset(presetId)
            postStatus("Deleted icon preset")
        }
    }

    fun onRefreshWallpaperPalette() {
        val palette = iconComposer.extractWallpaperPalette()
        _uiState.update { it.copy(wallpaperIconPalette = palette) }
    }

    fun onPullIconColorsFromWallpaper(
        useActiveLayout: Boolean = false,
        enableCustomIconPack: Boolean = false,
    ) {
        val palette = iconComposer.extractWallpaperPalette()
        _uiState.update { it.copy(wallpaperIconPalette = palette) }
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                theme.copy(
                    customIconPack = theme.customIconPack.copy(
                        isEnabled = if (enableCustomIconPack) true else theme.customIconPack.isEnabled,
                        foregroundColorHex = palette.suggestedForegroundHex,
                        backgroundColorHex = palette.suggestedBackgroundHex,
                    ).sanitized(),
                )
            }
        }
        postStatus("Pulled Material You colors from wallpaper")
    }

    suspend fun composeCustomIconPreviews(
        apps: List<AppInfo>,
        config: CustomIconPackConfig,
        useActiveLayout: Boolean = false,
    ): Map<String, ImageBitmap> = iconComposer.composePreviewIcons(
        apps = apps,
        config = config,
        appIconOverrides = extractIconOverrides(
            if (useActiveLayout) _uiState.value.activeTheme else _uiState.value.editingTheme,
        ),
    )

    fun resolveCustomColorArgb(colorSpec: String, fallbackArgb: Int): Int =
        iconComposer.resolveColorArgb(colorSpec, fallbackArgb)

    fun onToggleShowHomeDock(enabled: Boolean) {
        onUpdateDockConfig(useActiveLayout = false) { config ->
            config.copy(isEnabled = enabled)
        }
    }

    fun onSelectDrawerSortMode(mode: DrawerSortMode, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(drawerSortMode = mode)
        }
        if (mode == DrawerSortMode.RECENTLY_USED || mode == DrawerSortMode.MOST_USED) {
            onRefreshUsageStats()
        }
    }

    fun onSaveCustomAppOrder(orderedAppKeys: List<String>) {
        viewModelScope.launch {
            drawerRepository.saveCustomAppOrder(orderedAppKeys)
            postStatus("Saved custom app order")
        }
    }

    fun onResetCustomAppOrder() {
        viewModelScope.launch {
            drawerRepository.clearCustomAppOrder()
            postStatus("Reset custom app order to A–Z")
        }
    }

    fun onCreateDrawerFolder(
        name: String,
        iconOverride: String? = null,
        initialAppKey: String? = null,
    ) {
        viewModelScope.launch {
            val folderId = drawerRepository.createFolder(name = name, iconOverride = iconOverride)
            if (initialAppKey != null) {
                drawerRepository.moveAppToFolder(appKey = initialAppKey, folderId = folderId)
            }
            postStatus("Created folder \"${name.trim().ifEmpty { "Folder" }}\"")
        }
    }

    fun onUpdateDrawerFolder(
        folderId: String,
        name: String,
        iconOverride: String? = null,
    ) {
        viewModelScope.launch {
            drawerRepository.updateFolder(
                folderId = folderId,
                name = name,
                iconOverride = iconOverride,
            )
            postStatus("Updated folder \"${name.trim().ifEmpty { "Folder" }}\"")
        }
    }

    fun onToggleDrawerFolderExpanded(folderId: String, isExpanded: Boolean) {
        viewModelScope.launch {
            drawerRepository.setFolderExpanded(folderId, isExpanded)
        }
    }

    fun onDeleteDrawerFolder(folderId: String) {
        val folderName = _uiState.value.drawerFolders
            .firstOrNull { it.folderId == folderId }
            ?.name
        viewModelScope.launch {
            drawerRepository.deleteFolder(folderId)
            if (folderName != null) {
                postStatus("Deleted folder \"$folderName\"")
            }
        }
    }

    fun onReorderDrawerFolders(orderedFolderIds: List<String>) {
        viewModelScope.launch {
            drawerRepository.reorderFolders(orderedFolderIds)
        }
    }

    fun onMoveAppToFolder(app: AppInfo, folderId: String?) {
        val folderName = folderId?.let { id ->
            _uiState.value.drawerFolders.firstOrNull { it.folderId == id }?.name
        }
        viewModelScope.launch {
            drawerRepository.moveAppToFolder(appKey = app.appKey, folderId = folderId)
            if (folderName != null) {
                postStatus("Moved \"${app.label}\" to $folderName")
            } else {
                postStatus("Removed \"${app.label}\" from folder")
            }
        }
    }

    fun onUpdateDockConfig(
        useActiveLayout: Boolean = false,
        transform: (DockConfig) -> DockConfig,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                val updated = transform(theme.dockConfig).sanitized()
                theme.copy(
                    dockConfig = updated,
                    showHomeDock = updated.isEnabled,
                )
            }
        }
    }

    fun onDateClick() {
        if (_uiState.value.activeChallenge != null) return
        val overridePkg = _uiState.value.themeConfig.calendarPackageOverride
        if (!overridePkg.isNullOrBlank()) {
            val matchedApp = _uiState.value.rawApps.firstOrNull {
                !it.isPinnedShortcut && it.packageName == overridePkg
            }
            if (matchedApp != null) {
                onLaunchApp(matchedApp)
                return
            }
        }
        if (!appRepository.launchCalendarApp(overridePkg)) {
            postStatus("No calendar app found")
        }
    }

    fun onClockClick() {
        if (_uiState.value.activeChallenge != null) return
        val overridePkg = _uiState.value.themeConfig.clockPackageOverride
        if (!overridePkg.isNullOrBlank()) {
            val matchedApp = _uiState.value.rawApps.firstOrNull {
                !it.isPinnedShortcut && it.packageName == overridePkg
            }
            if (matchedApp != null) {
                onLaunchApp(matchedApp)
                return
            }
        }
        if (!appRepository.launchClockApp(overridePkg)) {
            postStatus("No clock app found")
        }
    }

    fun onBatteryClick() {
        if (_uiState.value.activeChallenge != null) return
        if (!appRepository.openBatterySettings()) {
            postStatus("Unable to open battery settings")
        }
    }

    fun onUpdateHeaderWidgetConfig(
        useActiveLayout: Boolean = false,
        transform: (HeaderWidgetConfig) -> HeaderWidgetConfig,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                theme.copy(headerWidget = transform(theme.headerWidget).sanitized())
            }
        }
    }

    fun onImportHeaderCustomFont(
        uri: Uri,
        useActiveLayout: Boolean = false,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            fontLoader.importFontFromUri(uri)
                .onSuccess { customFont ->
                    themeRepository.updateTheme(target) { theme ->
                        theme.copy(
                            headerWidget = theme.headerWidget.copy(
                                font = HeaderWidgetFont.CUSTOM,
                                customFontUri = customFont.uri,
                                customFontDisplayName = customFont.displayName,
                            ).sanitized(),
                        )
                    }
                    postStatus("Header font set: ${customFont.displayName}")
                }
                .onFailure { error ->
                    postStatus(error.message ?: "Failed to import font.")
                }
        }
    }

    fun onSelectHomeGridDensity(
        density: HomeGridDensity,
        useActiveLayout: Boolean = false,
    ) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                theme.copy(homeGridDensity = density)
            }
        }
    }

    fun onSetCalendarPackageOverride(packageName: String?) {
        viewModelScope.launch {
            themeRepository.setCalendarPackageOverride(packageName)
        }
    }

    fun onSetClockPackageOverride(packageName: String?) {
        viewModelScope.launch {
            themeRepository.setClockPackageOverride(packageName)
        }
    }

    fun onAddAppToDock(app: AppInfo, useActiveLayout: Boolean = true) {
        val state = _uiState.value
        val theme = if (useActiveLayout) state.activeTheme else state.editingTheme
        val config = theme.dockConfig
        val currentEntries = if (config.useCustomPinnedEntries || config.pinnedEntries.isNotEmpty()) {
            config.pinnedEntries.toMutableList()
        } else {
            state.dockApps.map { it.appKey }.toMutableList()
        }
        if (app.appKey in currentEntries || (!app.isPinnedShortcut && app.packageName in currentEntries)) {
            postStatus("\"${app.label}\" is already in the Dock")
            return
        }
        if (currentEntries.size >= config.maxItems) {
            postStatus("Dock is full (${config.maxItems}/${config.maxItems} slots)")
            return
        }
        currentEntries.add(app.appKey)
        onUpdateDockConfig(useActiveLayout = useActiveLayout) { current ->
            current.copy(
                pinnedEntries = currentEntries,
                useCustomPinnedEntries = true,
            )
        }
        postStatus("Added \"${app.label}\" to Dock")
    }

    fun onRemoveAppFromDock(app: AppInfo, useActiveLayout: Boolean = true) {
        val state = _uiState.value
        val theme = if (useActiveLayout) state.activeTheme else state.editingTheme
        val config = theme.dockConfig
        val baseEntries = if (config.useCustomPinnedEntries || config.pinnedEntries.isNotEmpty()) {
            config.pinnedEntries
        } else {
            state.dockApps.map { it.appKey }
        }
        val updatedEntries = baseEntries.filterNot { entry ->
            entry == app.appKey || (!app.isPinnedShortcut && entry == app.packageName)
        }
        onUpdateDockConfig(useActiveLayout = useActiveLayout) { current ->
            current.copy(
                pinnedEntries = updatedEntries,
                useCustomPinnedEntries = true,
            )
        }
        postStatus("Removed \"${app.label}\" from Dock")
    }

    fun onMoveDockItem(
        appKey: String,
        moveLeft: Boolean,
        useActiveLayout: Boolean = true,
    ) {
        val state = _uiState.value
        val theme = if (useActiveLayout) state.activeTheme else state.editingTheme
        val config = theme.dockConfig
        val entries = (if (config.useCustomPinnedEntries || config.pinnedEntries.isNotEmpty()) {
            config.pinnedEntries
        } else {
            state.dockApps.map { it.appKey }
        }).toMutableList()
        val matchingApp = state.dockApps.firstOrNull { it.appKey == appKey }
            ?: state.rawApps.firstOrNull { it.appKey == appKey }
        val index = entries.indexOfFirst { entry ->
            entry == appKey || (matchingApp != null && !matchingApp.isPinnedShortcut && entry == matchingApp.packageName)
        }
        if (index < 0) return
        val targetIndex = if (moveLeft) index - 1 else index + 1
        if (targetIndex !in entries.indices) return
        val tmp = entries[index]
        entries[index] = entries[targetIndex]
        entries[targetIndex] = tmp
        onUpdateDockConfig(useActiveLayout = useActiveLayout) { current ->
            current.copy(
                pinnedEntries = entries,
                useCustomPinnedEntries = true,
            )
        }
    }

    fun onReorderDockEntries(orderedKeys: List<String>, useActiveLayout: Boolean = false) {
        onUpdateDockConfig(useActiveLayout = useActiveLayout) { current ->
            current.copy(
                pinnedEntries = orderedKeys,
                useCustomPinnedEntries = true,
            )
        }
    }

    fun onResetDockToDefaults(useActiveLayout: Boolean = false) {
        val target = if (useActiveLayout) currentActiveTarget() else currentEditingTarget()
        viewModelScope.launch {
            val defaults = themeRepository.resetDockToDefaults(target)
            if (defaults.isNotEmpty()) {
                postStatus("Dock reset to default apps")
            } else {
                postStatus("No default Phone, SMS, or Browser apps found")
            }
        }
    }

    fun onAddPage() {
        updateEditingTheme { theme ->
            if (theme.pages.size >= LauncherTheme.MAX_PAGES) {
                return@updateEditingTheme theme
            }
            val existingCount = theme.pages.count { it.pageType == LauncherPageType.WIDGET_HUB }
            val nextNumber = existingCount + 1
            val newPage = LauncherPage(
                pageId = "widget_${System.currentTimeMillis()}_$nextNumber",
                pageType = LauncherPageType.WIDGET_HUB,
                title = "Page $nextNumber",
                isCustomTitle = false,
            )
            theme.copy(pages = theme.pages + newPage)
        }
    }

    fun onRenamePage(pageId: String, newTitle: String?) {
        updateEditingTheme { theme ->
            val trimmed = newTitle?.trim().orEmpty()
            val updated = theme.pages.map { page ->
                if (page.pageId != pageId) {
                    page
                } else if (trimmed.isEmpty()) {
                    page.copy(title = "", isCustomTitle = false)
                } else {
                    page.copy(title = trimmed, isCustomTitle = true)
                }
            }
            theme.copy(pages = updated)
        }
    }

    fun onSetHomePage(pageId: String) {
        updateEditingTheme { theme -> theme.withHomePage(pageId) }
    }

    fun onToggleDailyUsageBadges(enabled: Boolean, useActiveLayout: Boolean = false) {
        updateThemeFor(useActiveLayout) { theme ->
            theme.copy(showDailyUsageBadges = enabled)
        }
    }

    fun onDeletePage(pageId: String) {
        val state = _uiState.value
        val editingTheme = state.editingTheme
        if (!editingTheme.canDeletePage(pageId)) {
            return
        }
        val target = currentEditingTarget()
        viewModelScope.launch {
            var shouldDeleteItems = false
            themeRepository.updateTheme(target) { theme ->
                if (!theme.canDeletePage(pageId)) {
                    return@updateTheme theme
                }
                shouldDeleteItems = true
                theme.deletePage(pageId)
            }
            if (shouldDeleteItems) {
                val config = _uiState.value.themeConfig
                val otherStillUsesPage = if (config.independentCoverAndInnerLayouts) {
                    val otherTheme = if (target == ThemeLayoutTarget.EXPANDED) {
                        config.compactTheme
                    } else {
                        config.expandedTheme
                    }
                    otherTheme.pages.any { it.pageId == pageId }
                } else {
                    false
                }
                if (!otherStillUsesPage) {
                    homeGridRepository.removeItemsForPage(pageId)
                }
            }
        }
    }

    fun onMovePage(pageId: String, moveEarlier: Boolean) {
        updateEditingTheme { theme -> theme.movePage(pageId, moveEarlier) }
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            val packs = iconPackManager.getInstalledIconPacks()
            _uiState.update { state ->
                state.copy(installedIconPacks = packs)
            }
        }
    }

    fun onUpdateAppOverride(
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
        useActiveLayout: Boolean = false,
    ) {
        val target = if (useActiveLayout) {
            currentActiveTarget()
        } else {
            currentEditingTarget()
        }
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                val updatedOverrides = theme.appOverrides.toMutableMap()
                val existingIconMode = updatedOverrides[appKey]?.iconOverrideMode
                    ?: AppIconOverrideMode.AUTO
                val override = AppOverride(
                    customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                    isHidden = isHidden,
                    isPinnedFavorite = isPinnedFavorite,
                    iconOverrideMode = existingIconMode,
                )
                if (override.isDefault) {
                    updatedOverrides.remove(appKey)
                } else {
                    updatedOverrides[appKey] = override
                }
                theme.copy(appOverrides = updatedOverrides)
            }
        }
    }

    fun onSetAppIconOverrideMode(
        appKey: String,
        mode: AppIconOverrideMode,
        useActiveLayout: Boolean = true,
    ) {
        val packageName = appKey.substringBefore('/').takeIf { it.isNotBlank() }
        if (packageName != null) {
            iconComposer.invalidateForPackage(packageName)
        }
        val target = if (useActiveLayout) {
            currentActiveTarget()
        } else {
            currentEditingTarget()
        }
        viewModelScope.launch {
            themeRepository.updateTheme(target) { theme ->
                val updatedOverrides = theme.appOverrides.toMutableMap()
                val existing = updatedOverrides[appKey] ?: AppOverride()
                val updated = existing.copy(iconOverrideMode = mode)
                if (updated.isDefault) {
                    updatedOverrides.remove(appKey)
                } else {
                    updatedOverrides[appKey] = updated
                }
                theme.copy(appOverrides = updatedOverrides)
            }
        }
    }

    fun onResetCurrentTheme() {
        viewModelScope.launch {
            val target = currentEditingTarget()
            iconComposer.clearCache()
            themeRepository.resetTheme(target)
            postStatus("Reset ${target.displayName} theme to defaults")
        }
    }

    fun onExportThemeToUri(uri: Uri) {
        viewModelScope.launch {
            themeRepository.exportThemeToUri(uri)
                .onSuccess { postStatus("Theme exported as JSON") }
                .onFailure { error -> postStatus(error.message ?: "Failed to export theme.") }
        }
    }

    fun onImportThemeFromUri(uri: Uri) {
        viewModelScope.launch {
            themeRepository.importThemeFromUri(uri)
                .onSuccess {
                    iconComposer.clearCache()
                    postStatus("Theme imported successfully")
                }
                .onFailure { error -> postStatus(error.message ?: "Failed to import theme JSON.") }
        }
    }

    fun onClearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun onOpenEditWidgetStack(stackId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update {
            it.copy(
                widgetContextMenuGridItemId = null,
                resizingGridItemId = null,
                movingGridItemId = null,
                editingWidgetStackId = stackId,
            )
        }
    }

    fun onDismissEditWidgetStack() {
        _uiState.update { it.copy(editingWidgetStackId = null) }
    }

    fun onOpenWidgetContextMenu(gridItemId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update {
            it.copy(
                contextMenu = null,
                folderContextMenuGridItemId = null,
                resizingGridItemId = null,
                movingGridItemId = null,
                widgetContextMenuGridItemId = gridItemId,
            )
        }
    }

    fun onDismissWidgetContextMenu() {
        _uiState.update { it.copy(widgetContextMenuGridItemId = null) }
    }

    fun onOpenFolderContextMenu(gridItemId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update {
            it.copy(
                contextMenu = null,
                widgetContextMenuGridItemId = null,
                resizingGridItemId = null,
                movingGridItemId = null,
                folderContextMenuGridItemId = gridItemId,
            )
        }
    }

    fun onDismissFolderContextMenu() {
        _uiState.update { it.copy(folderContextMenuGridItemId = null) }
    }

    fun onDismissMenusForDrag() {
        _uiState.update { state ->
            if (state.contextMenu == null &&
                state.widgetContextMenuGridItemId == null &&
                state.folderContextMenuGridItemId == null
            ) {
                state
            } else {
                state.copy(
                    contextMenu = null,
                    widgetContextMenuGridItemId = null,
                    folderContextMenuGridItemId = null,
                )
            }
        }
    }

    fun onStartResizeGridItem(gridItemId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update {
            it.copy(
                contextMenu = null,
                widgetContextMenuGridItemId = null,
                folderContextMenuGridItemId = null,
                editingWidgetStackId = null,
                movingGridItemId = null,
                resizingGridItemId = gridItemId,
            )
        }
    }

    fun onFinishResizeGridItem() {
        _uiState.update { it.copy(resizingGridItemId = null) }
    }

    fun onStartMoveGridItem(gridItemId: String) {
        if (_uiState.value.activeChallenge != null) return
        _uiState.update {
            it.copy(
                contextMenu = null,
                widgetContextMenuGridItemId = null,
                folderContextMenuGridItemId = null,
                editingWidgetStackId = null,
                resizingGridItemId = null,
                movingGridItemId = gridItemId,
            )
        }
    }

    fun onFinishMoveGridItem() {
        _uiState.update { it.copy(movingGridItemId = null) }
    }

    fun onSetPendingAddPageId(pageId: String?) {
        val cleaned = pageId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleaned != null) {
            savedStateHandle[KEY_PENDING_ADD_PAGE_ID] = cleaned
            _uiState.update { it.copy(pendingAddPageId = cleaned) }
        } else {
            val preserved = pendingWidgetAdd?.pageId
            if (preserved != null) {
                savedStateHandle[KEY_PENDING_ADD_PAGE_ID] = preserved
            } else {
                savedStateHandle.remove<String>(KEY_PENDING_ADD_PAGE_ID)
            }
            _uiState.update { it.copy(pendingAddPageId = preserved) }
        }
    }

    fun onAddAppToHomePage(
        app: AppInfo,
        pageId: String,
        preferredCellX: Int? = null,
        preferredCellY: Int? = null,
    ) {
        val state = _uiState.value
        val resolvedPageId = resolveTargetWidgetHubPageId(pageId, state.themeConfig, state.isExpandedLayout)
        if (resolvedPageId == null) {
            postStatus("No Home page available")
            return
        }
        val spec = gridSpecForPage(resolvedPageId, state)
        val pageTitle = state.activeTheme.displayTitleForPageId(resolvedPageId)
        viewModelScope.launch {
            homeGridRepository.addAppOrShortcut(
                packageOrKey = app.appKey,
                isShortcut = app.isPinnedShortcut,
                pageId = resolvedPageId,
                preferredCellX = preferredCellX,
                preferredCellY = preferredCellY,
                columns = spec.columns,
                baseRows = spec.rows,
            )
            postStatus("Added \"${app.label}\" to $pageTitle")
        }
    }

    fun onRemoveHomeGridItem(gridItemId: String) {
        _uiState.update { state ->
            state.copy(
                contextMenu = if (state.contextMenu?.homeGridItemId == gridItemId) null else state.contextMenu,
                widgetContextMenuGridItemId = if (state.widgetContextMenuGridItemId == gridItemId) null else state.widgetContextMenuGridItemId,
                folderContextMenuGridItemId = if (state.folderContextMenuGridItemId == gridItemId) null else state.folderContextMenuGridItemId,
                resizingGridItemId = if (state.resizingGridItemId == gridItemId) null else state.resizingGridItemId,
                movingGridItemId = if (state.movingGridItemId == gridItemId) null else state.movingGridItemId,
            )
        }
        viewModelScope.launch {
            homeGridRepository.removeGridItem(gridItemId)
        }
    }

    fun onResizeHomeGridItem(
        gridItemId: String,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
    ) {
        viewModelScope.launch {
            homeGridRepository.updateItemGeometry(gridItemId, cellX, cellY, spanX, spanY)
        }
    }

    fun onMoveHomeGridItem(
        gridItemId: String,
        targetPageId: String,
        cellX: Int,
        cellY: Int,
    ) {
        val state = _uiState.value
        val existing = state.homeGridItems.firstOrNull { it.id == gridItemId } ?: return
        if (!existing.displayTarget.matchesLayout(state.isExpandedLayout)) return
        val resolvedPageId = resolveTargetWidgetHubPageId(targetPageId, state.themeConfig, state.isExpandedLayout)
            ?: return
        viewModelScope.launch {
            homeGridRepository.moveItem(
                id = gridItemId,
                targetPageId = resolvedPageId,
                cellX = cellX.coerceAtLeast(0),
                cellY = cellY.coerceAtLeast(0),
            )
        }
    }

    fun onSwapHomeGridItems(
        firstGridItemId: String,
        secondGridItemId: String,
    ) {
        val state = _uiState.value
        val first = state.homeGridItems.firstOrNull { it.id == firstGridItemId } ?: return
        val second = state.homeGridItems.firstOrNull { it.id == secondGridItemId } ?: return
        if (!first.displayTarget.matchesLayout(state.isExpandedLayout) ||
            !second.displayTarget.matchesLayout(state.isExpandedLayout)
        ) {
            return
        }
        viewModelScope.launch {
            homeGridRepository.swapItems(
                firstId = firstGridItemId,
                secondId = secondGridItemId,
            )
        }
    }

    fun onMergeHomeGridItems(
        draggedGridItemId: String,
        targetGridItemId: String,
    ) {
        val state = _uiState.value
        val dragged = state.homeGridItems.firstOrNull { it.id == draggedGridItemId } ?: return
        val target = state.homeGridItems.firstOrNull { it.id == targetGridItemId } ?: return
        if (!dragged.displayTarget.matchesLayout(state.isExpandedLayout) ||
            !target.displayTarget.matchesLayout(state.isExpandedLayout)
        ) {
            return
        }
        viewModelScope.launch {
            homeGridRepository.mergeItemsIntoFolder(
                draggedItemId = draggedGridItemId,
                targetItemId = targetGridItemId,
            )
        }
    }

    fun onRenameHomeFolder(
        folderId: String,
        name: String,
    ) {
        viewModelScope.launch {
            homeGridRepository.renameHomeFolder(folderId, name)
        }
    }

    fun onRemoveItemFromHomeFolder(
        folderId: String,
        app: AppInfo,
    ) {
        _uiState.update { state ->
            if (state.contextMenu?.homeFolderId == folderId && state.contextMenu.app.appKey == app.appKey) {
                state.copy(contextMenu = null)
            } else {
                state
            }
        }
        viewModelScope.launch {
            homeGridRepository.removeItemFromHomeFolder(
                folderId = folderId,
                packageOrKey = app.appKey,
            )
        }
    }

    fun onExtractItemFromHomeFolder(
        folderId: String,
        app: AppInfo,
        isShortcut: Boolean,
        targetPageId: String,
        preferredCellX: Int?,
        preferredCellY: Int?,
    ) {
        val state = _uiState.value
        val resolvedPageId = resolveTargetWidgetHubPageId(targetPageId, state.themeConfig, state.isExpandedLayout)
            ?: return
        val spec = gridSpecForPage(resolvedPageId, state)
        viewModelScope.launch {
            homeGridRepository.extractItemFromHomeFolderToGrid(
                folderId = folderId,
                packageOrKey = app.appKey,
                isShortcut = isShortcut,
                targetPageId = resolvedPageId,
                preferredCellX = preferredCellX,
                preferredCellY = preferredCellY,
                columns = spec.columns,
                baseRows = spec.rows,
            )
        }
    }

    fun onMergeExternalAppWithHomeGridItem(
        app: AppInfo,
        targetGridItemId: String,
    ) {
        val target = _uiState.value.homeGridItems.firstOrNull { it.id == targetGridItemId } ?: return
        val isFolderTarget = target.itemType == HomeGridItemType.HOME_FOLDER
        val folderName = if (isFolderTarget) {
            cachedHomeFolders.firstOrNull { it.folder.folderId == target.packageOrStackId }?.folder?.name ?: "Folder"
        } else {
            "Folder"
        }
        viewModelScope.launch {
            val resultFolderId = homeGridRepository.mergeExternalAppWithGridItem(
                packageOrKey = app.appKey,
                isShortcut = app.isPinnedShortcut,
                targetItemId = targetGridItemId,
            )
            if (resultFolderId != null) {
                if (isFolderTarget) {
                    postStatus("Added \"${app.label}\" to $folderName")
                } else {
                    postStatus("Created folder with \"${app.label}\"")
                }
            }
        }
    }

    fun onExtractItemFromHomeFolderToMergeTarget(
        sourceFolderId: String,
        app: AppInfo,
        isShortcut: Boolean,
        targetGridItemId: String,
    ) {
        viewModelScope.launch {
            homeGridRepository.extractItemFromHomeFolderToMergeTarget(
                sourceFolderId = sourceFolderId,
                packageOrKey = app.appKey,
                isShortcut = isShortcut,
                targetItemId = targetGridItemId,
            )
        }
    }

    fun onAddAppToHomeFolder(
        app: AppInfo,
        folderId: String,
    ) {
        val folderName = cachedHomeFolders.firstOrNull { it.folder.folderId == folderId }?.folder?.name
            ?: "Folder"
        viewModelScope.launch {
            val added = homeGridRepository.addAppOrShortcutToHomeFolder(
                folderId = folderId,
                packageOrKey = app.appKey,
                isShortcut = app.isPinnedShortcut,
            )
            if (added) {
                postStatus("Added \"${app.label}\" to $folderName")
            } else {
                postStatus("\"${app.label}\" is already in $folderName")
            }
        }
    }

    fun onMoveHomeGridItemToPage(
        gridItemId: String,
        targetPageId: String,
    ) {
        val state = _uiState.value
        val resolvedPageId = resolveTargetWidgetHubPageId(targetPageId, state.themeConfig, state.isExpandedLayout)
            ?: return
        val spec = gridSpecForPage(resolvedPageId, state)
        viewModelScope.launch {
            homeGridRepository.moveItemToPage(
                id = gridItemId,
                targetPageId = resolvedPageId,
                columns = spec.columns,
                baseRows = spec.rows,
            )
        }
    }

    fun onUpdateHomeGridItemDisplayTarget(
        gridItemId: String,
        displayTarget: WidgetDisplayTarget,
    ) {
        viewModelScope.launch {
            homeGridRepository.updateItemDisplayTarget(gridItemId, displayTarget)
        }
    }

    fun prepareAddWidget(
        stackId: String?,
        pageId: String,
        promoteGridItemId: String? = null,
        preferredCellX: Int? = null,
        preferredCellY: Int? = null,
    ): PendingWidgetAddRequest? {
        getPendingWidgetAdd()?.let { stale ->
            launcherWidgetHost.deleteAppWidgetId(stale.appWidgetId)
        }
        val state = _uiState.value
        val existingStack = stackId?.let { id ->
            state.widgetStacks.firstOrNull { it.stackId == id }
        }
        val promotedItem = promoteGridItemId?.let { id ->
            state.homeGridItems.firstOrNull { it.id == id }
        }
        val resolvedPageId = resolveTargetWidgetHubPageId(
            candidatePageId = existingStack?.pageId ?: promotedItem?.pageId ?: pageId,
            themeConfig = state.themeConfig,
            isExpandedLayout = state.isExpandedLayout,
        )
        if (resolvedPageId == null) {
            persistPendingWidgetAdd(null, isPickerOpen = false)
            postStatus("No Home page available for widgets")
            return null
        }
        val appWidgetId = launcherWidgetHost.allocateAppWidgetId()
        val request = PendingWidgetAddRequest(
            stackId = existingStack?.stackId,
            promoteGridItemId = promotedItem?.id,
            pageId = resolvedPageId,
            displayTarget = existingStack?.displayTarget ?: promotedItem?.displayTarget ?: WidgetDisplayTarget.BOTH,
            preferredCellX = preferredCellX,
            preferredCellY = preferredCellY,
            spanX = promotedItem?.spanX ?: 2,
            spanY = promotedItem?.spanY ?: 2,
            appWidgetId = appWidgetId,
        )
        persistPendingWidgetAdd(request, isPickerOpen = true)
        _uiState.update {
            it.copy(
                widgetContextMenuGridItemId = null,
                folderContextMenuGridItemId = null,
                editingWidgetStackId = null,
                resizingGridItemId = null,
                movingGridItemId = null,
                isWidgetPickerOpen = true,
                pendingAddPageId = resolvedPageId,
            )
        }
        return request
    }

    fun onSelectWidgetProvider(info: AppWidgetProviderInfo): PendingWidgetAddRequest? {
        val pending = getPendingWidgetAdd() ?: return null
        val state = _uiState.value
        val spec = gridSpecForPage(pending.pageId, state)
        val (cellWidthPx, cellHeightPx) = launcherWidgetHost.getDefaultCellSizePx()
        val bounds = HomeGridLayoutEngine.computeWidgetSpanBounds(
            providerInfos = listOf(info),
            cellWidthPx = cellWidthPx,
            cellHeightPx = cellHeightPx,
            gridColumns = spec.columns,
            gridRows = spec.rows,
        )
        val updated = pending.copy(
            spanX = bounds.defaultSpanX,
            spanY = bounds.defaultSpanY,
        )
        persistPendingWidgetAdd(updated, isPickerOpen = false)
        _uiState.update {
            it.copy(
                isWidgetPickerOpen = false,
                pendingAddPageId = updated.pageId,
            )
        }
        return updated
    }

    fun getPendingWidgetAdd(): PendingWidgetAddRequest? =
        pendingWidgetAdd ?: restorePendingWidgetAddFromSavedState()?.also { pendingWidgetAdd = it }

    fun onWidgetAddCancelled(appWidgetId: Int? = null) {
        val pending = getPendingWidgetAdd()
        val idToDelete = appWidgetId ?: pending?.appWidgetId
        if (idToDelete != null && idToDelete != AppWidgetManager.INVALID_APPWIDGET_ID) {
            launcherWidgetHost.deleteAppWidgetId(idToDelete)
        }
        if (appWidgetId == null || pending == null || pending.appWidgetId == appWidgetId) {
            persistPendingWidgetAdd(null, isPickerOpen = false)
            _uiState.update {
                it.copy(
                    isWidgetPickerOpen = false,
                    pendingAddPageId = null,
                )
            }
        } else {
            savedStateHandle[KEY_IS_WIDGET_PICKER_OPEN] = false
            _uiState.update { it.copy(isWidgetPickerOpen = false) }
        }
    }

    fun onWidgetAddCompleted(appWidgetId: Int) {
        val pending = getPendingWidgetAdd()
        val resolvedStackId = pending?.stackId
        val resolvedPromoteId = pending?.promoteGridItemId
        val savedPageId = pending?.pageId ?: savedStateHandle.get<String>(KEY_PENDING_ADD_PAGE_ID)
        val resolvedDisplayTarget = pending?.displayTarget ?: WidgetDisplayTarget.BOTH
        val resolvedSpanX = pending?.spanX ?: 2
        val resolvedSpanY = pending?.spanY ?: 2
        val resolvedPreferredX = pending?.preferredCellX
        val resolvedPreferredY = pending?.preferredCellY
        persistPendingWidgetAdd(null, isPickerOpen = false)
        _uiState.update {
            it.copy(
                isWidgetPickerOpen = false,
                pendingAddPageId = null,
            )
        }

        viewModelScope.launch {
            val config = if (hasLoadedThemeConfig) {
                _uiState.value.themeConfig
            } else {
                themeRepository.themeConfig.first()
            }
            val isExpanded = _uiState.value.isExpandedLayout
            val resolvedPageId = resolveTargetWidgetHubPageId(savedPageId, config, isExpanded)
            if (resolvedPageId == null) {
                launcherWidgetHost.deleteAppWidgetId(appWidgetId)
                postStatus("No Home page available for widgets")
                return@launch
            }
            val activeTheme = config.themeFor(isExpanded)
            val spec = HomeGridSpec.forPage(
                isMainHub = resolvedPageId == activeTheme.primaryHubPageId,
                isWideLayout = isExpanded,
                density = activeTheme.homeGridDensity,
            )
            when {
                resolvedPromoteId != null -> {
                    homeGridRepository.promoteWidgetToStack(
                        gridItemId = resolvedPromoteId,
                        newAppWidgetId = appWidgetId,
                    )
                }

                resolvedStackId != null -> {
                    homeGridRepository.addWidgetToStack(
                        stackId = resolvedStackId,
                        pageId = resolvedPageId,
                        displayTarget = resolvedDisplayTarget,
                        appWidgetId = appWidgetId,
                        spanX = resolvedSpanX,
                        spanY = resolvedSpanY,
                        columns = spec.columns,
                        baseRows = spec.rows,
                    )
                    postStatus("Added widget to ${activeTheme.displayTitleForPageId(resolvedPageId)}")
                }

                else -> {
                    homeGridRepository.addSingleWidget(
                        appWidgetId = appWidgetId,
                        pageId = resolvedPageId,
                        preferredCellX = resolvedPreferredX,
                        preferredCellY = resolvedPreferredY,
                        spanX = resolvedSpanX,
                        spanY = resolvedSpanY,
                        columns = spec.columns,
                        baseRows = spec.rows,
                        displayTarget = resolvedDisplayTarget,
                    )
                    postStatus("Added widget to ${activeTheme.displayTitleForPageId(resolvedPageId)}")
                }
            }
        }
    }

    fun onRemoveWidgetFromStack(stackId: String, appWidgetId: Int) {
        viewModelScope.launch {
            homeGridRepository.removeWidgetFromStack(stackId, appWidgetId)
        }
    }

    fun onDeleteWidgetStack(stackId: String) {
        _uiState.update { state ->
            if (state.editingWidgetStackId == stackId) {
                state.copy(editingWidgetStackId = null)
            } else {
                state
            }
        }
        viewModelScope.launch {
            homeGridRepository.deleteStack(stackId)
        }
    }

    fun onReorderWidgetsInStack(stackId: String, orderedWidgetIds: List<Int>) {
        viewModelScope.launch {
            widgetStackRepository.reorderWidgetsInStack(stackId, orderedWidgetIds)
        }
    }

    fun onUpdateWidgetStackDisplayTarget(
        stackId: String,
        displayTarget: WidgetDisplayTarget,
    ) {
        val gridItem = _uiState.value.homeGridItems.firstOrNull { it.packageOrStackId == stackId }
        viewModelScope.launch {
            if (gridItem != null) {
                homeGridRepository.updateItemDisplayTarget(gridItem.id, displayTarget)
            } else {
                widgetStackRepository.updateStackDisplayTarget(stackId, displayTarget)
            }
        }
    }

    fun onUpdateWidgetStackPageId(stackId: String, pageId: String) {
        val state = _uiState.value
        val resolvedPageId = resolveTargetWidgetHubPageId(pageId, state.themeConfig, state.isExpandedLayout)
            ?: return
        val gridItem = state.homeGridItems.firstOrNull { it.packageOrStackId == stackId }
        if (gridItem != null) {
            onMoveHomeGridItemToPage(gridItem.id, resolvedPageId)
        } else {
            viewModelScope.launch {
                widgetStackRepository.updateStackPageId(stackId, resolvedPageId)
            }
        }
    }

    private fun migrateLegacyPageIdsIfNeeded() {
        if (!hasLoadedThemeConfig) return
        val state = _uiState.value
        val legacyIds = buildSet {
            for (item in state.homeGridItems) {
                if (item.pageId.startsWith(LauncherTheme.LEGACY_PAGE_ID_PREFIX)) {
                    add(item.pageId)
                }
            }
            for (stack in state.widgetStacks) {
                if (stack.pageId.startsWith(LauncherTheme.LEGACY_PAGE_ID_PREFIX)) {
                    add(stack.pageId)
                }
            }
        }
        if (legacyIds.isEmpty()) return

        val compactHubs = state.themeConfig.compactTheme.widgetHubPages
        val expandedHubs = state.themeConfig.expandedTheme.widgetHubPages
        val fallbackId = state.themeConfig.compactTheme.primaryHubPageId
            ?: expandedHubs.firstOrNull()?.pageId
            ?: LauncherTheme.MAIN_HUB_PAGE_ID

        viewModelScope.launch {
            for (legacyId in legacyIds) {
                val legacyIndex = legacyId.removePrefix(LauncherTheme.LEGACY_PAGE_ID_PREFIX).toIntOrNull()
                val targetPageId = if (legacyIndex != null) {
                    compactHubs.getOrNull(legacyIndex)?.pageId
                        ?: expandedHubs.getOrNull(legacyIndex)?.pageId
                        ?: fallbackId
                } else {
                    fallbackId
                }
                homeGridRepository.remapPageId(legacyId, targetPageId)
            }
        }
    }

    private fun gridSpecForPage(pageId: String, state: LauncherUiState): HomeGridSpec {
        val isMainHub = pageId == state.activeTheme.primaryHubPageId
        return HomeGridSpec.forPage(
            isMainHub = isMainHub,
            isWideLayout = state.isExpandedLayout,
            density = state.activeTheme.homeGridDensity,
        )
    }

    private fun updateEditingTheme(transform: (LauncherTheme) -> LauncherTheme) {
        val target = currentEditingTarget()
        viewModelScope.launch {
            themeRepository.updateTheme(target, transform)
        }
    }

    private fun currentEditingTarget(): ThemeLayoutTarget {
        val state = _uiState.value
        return if (state.themeConfig.independentCoverAndInnerLayouts) {
            state.editingLayoutTarget
        } else {
            ThemeLayoutTarget.COMPACT
        }
    }

    private fun currentActiveTarget(): ThemeLayoutTarget {
        val state = _uiState.value
        return if (state.themeConfig.independentCoverAndInnerLayouts && state.isExpandedLayout) {
            ThemeLayoutTarget.EXPANDED
        } else {
            ThemeLayoutTarget.COMPACT
        }
    }

    private fun postStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private fun resolveTargetWidgetHubPageId(
        candidatePageId: String?,
        themeConfig: LauncherThemeConfig = _uiState.value.themeConfig,
        isExpandedLayout: Boolean = _uiState.value.isExpandedLayout,
    ): String? {
        val activeTheme = themeConfig.themeFor(isExpandedLayout)
        val activeHubs = activeTheme.widgetHubPages
        val trimmed = candidatePageId?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmed != null) {
            if (activeHubs.any { it.pageId == trimmed }) {
                return trimmed
            }
            if (themeConfig.independentCoverAndInnerLayouts) {
                val existsInAnyLayout = themeConfig.compactTheme.widgetHubPages.any { it.pageId == trimmed } ||
                    themeConfig.expandedTheme.widgetHubPages.any { it.pageId == trimmed }
                if (existsInAnyLayout) {
                    return trimmed
                }
            }
        }
        return activeTheme.primaryHubPageId?.takeIf { primary -> activeHubs.any { it.pageId == primary } }
            ?: activeHubs.firstOrNull()?.pageId
    }

    private fun persistPendingWidgetAdd(
        request: PendingWidgetAddRequest?,
        isPickerOpen: Boolean,
    ) {
        pendingWidgetAdd = request
        savedStateHandle[KEY_IS_WIDGET_PICKER_OPEN] = isPickerOpen && request != null
        if (request == null) {
            savedStateHandle.remove<String>(KEY_PENDING_ADD_PAGE_ID)
            savedStateHandle.remove<String>(KEY_PENDING_WIDGET_STACK_ID)
            savedStateHandle.remove<String>(KEY_PENDING_WIDGET_PROMOTE_ID)
            savedStateHandle.remove<String>(KEY_PENDING_WIDGET_PAGE_ID)
            savedStateHandle.remove<String>(KEY_PENDING_WIDGET_DISPLAY_TARGET)
            savedStateHandle.remove<Int>(KEY_PENDING_WIDGET_CELL_X)
            savedStateHandle.remove<Int>(KEY_PENDING_WIDGET_CELL_Y)
            savedStateHandle.remove<Int>(KEY_PENDING_WIDGET_SPAN_X)
            savedStateHandle.remove<Int>(KEY_PENDING_WIDGET_SPAN_Y)
            savedStateHandle.remove<Int>(KEY_PENDING_WIDGET_APP_WIDGET_ID)
        } else {
            savedStateHandle[KEY_PENDING_ADD_PAGE_ID] = request.pageId
            savedStateHandle[KEY_PENDING_WIDGET_STACK_ID] = request.stackId
            savedStateHandle[KEY_PENDING_WIDGET_PROMOTE_ID] = request.promoteGridItemId
            savedStateHandle[KEY_PENDING_WIDGET_PAGE_ID] = request.pageId
            savedStateHandle[KEY_PENDING_WIDGET_DISPLAY_TARGET] = request.displayTarget.name
            savedStateHandle[KEY_PENDING_WIDGET_CELL_X] = request.preferredCellX
            savedStateHandle[KEY_PENDING_WIDGET_CELL_Y] = request.preferredCellY
            savedStateHandle[KEY_PENDING_WIDGET_SPAN_X] = request.spanX
            savedStateHandle[KEY_PENDING_WIDGET_SPAN_Y] = request.spanY
            savedStateHandle[KEY_PENDING_WIDGET_APP_WIDGET_ID] = request.appWidgetId
        }
    }

    private fun restorePendingWidgetAddFromSavedState(): PendingWidgetAddRequest? {
        val appWidgetId = savedStateHandle.get<Int>(KEY_PENDING_WIDGET_APP_WIDGET_ID) ?: return null
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val pageId = savedStateHandle.get<String>(KEY_PENDING_WIDGET_PAGE_ID)?.trim()?.takeIf { it.isNotEmpty() }
            ?: savedStateHandle.get<String>(KEY_PENDING_ADD_PAGE_ID)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val targetName = savedStateHandle.get<String>(KEY_PENDING_WIDGET_DISPLAY_TARGET)
        val displayTarget = WidgetDisplayTarget.entries.firstOrNull { it.name == targetName }
            ?: WidgetDisplayTarget.BOTH
        return PendingWidgetAddRequest(
            stackId = savedStateHandle.get<String>(KEY_PENDING_WIDGET_STACK_ID),
            promoteGridItemId = savedStateHandle.get<String>(KEY_PENDING_WIDGET_PROMOTE_ID),
            pageId = pageId,
            displayTarget = displayTarget,
            preferredCellX = savedStateHandle.get<Int>(KEY_PENDING_WIDGET_CELL_X),
            preferredCellY = savedStateHandle.get<Int>(KEY_PENDING_WIDGET_CELL_Y),
            spanX = (savedStateHandle.get<Int>(KEY_PENDING_WIDGET_SPAN_X) ?: 2).coerceAtLeast(1),
            spanY = (savedStateHandle.get<Int>(KEY_PENDING_WIDGET_SPAN_Y) ?: 2).coerceAtLeast(1),
            appWidgetId = appWidgetId,
        )
    }

    private companion object {
        const val DEFAULT_FAVORITES_COUNT = 6
        const val KEY_PENDING_ADD_PAGE_ID = "pending_add_page_id"
        const val KEY_PENDING_WIDGET_STACK_ID = "pending_widget_stack_id"
        const val KEY_PENDING_WIDGET_PROMOTE_ID = "pending_widget_promote_id"
        const val KEY_PENDING_WIDGET_PAGE_ID = "pending_widget_page_id"
        const val KEY_PENDING_WIDGET_DISPLAY_TARGET = "pending_widget_display_target"
        const val KEY_PENDING_WIDGET_CELL_X = "pending_widget_cell_x"
        const val KEY_PENDING_WIDGET_CELL_Y = "pending_widget_cell_y"
        const val KEY_PENDING_WIDGET_SPAN_X = "pending_widget_span_x"
        const val KEY_PENDING_WIDGET_SPAN_Y = "pending_widget_span_y"
        const val KEY_PENDING_WIDGET_APP_WIDGET_ID = "pending_widget_app_widget_id"
        const val KEY_IS_WIDGET_PICKER_OPEN = "is_widget_picker_open"
    }
}
