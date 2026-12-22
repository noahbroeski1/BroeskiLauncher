package com.broeski.launcher.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomePageType
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.PromoOffenderItem
import com.broeski.launcher.ui.components.AppContextMenuDialog
import com.broeski.launcher.ui.components.AppListPage
import com.broeski.launcher.ui.components.AppPolicyConfigDialog
import com.broeski.launcher.ui.components.CreateOrEditFolderDialog
import com.broeski.launcher.ui.components.CustomAppOrderDialog
import com.broeski.launcher.ui.components.DrawerFolderSheet
import com.broeski.launcher.ui.components.EditWidgetStackDialog
import com.broeski.launcher.ui.components.HomeDockBar
import com.broeski.launcher.ui.components.HomeGridDropMetrics
import com.broeski.launcher.ui.components.HomeHubPage
import com.broeski.launcher.ui.components.HomeWidgetContextMenuDialog
import com.broeski.launcher.ui.components.MoveToFolderDialog
import com.broeski.launcher.ui.components.RenameAppDialog
import com.broeski.launcher.ui.components.SelectHomePageDialog
import com.broeski.launcher.ui.components.WidgetCanvasPage
import com.broeski.launcher.ui.components.swipeDownNotificationGesture
import com.broeski.launcher.ui.theme.rememberIsLightWallpaper
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LauncherScreen(
    windowSizeClass: WindowSizeClass,
    uiState: LauncherUiState,
    widgetHost: LauncherWidgetHost,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAlphabetScrub: (Char) -> Unit,
    onAlphabetScrubEnd: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppContextMenu: (
        app: AppInfo,
        homeGridItemId: String?,
        homeGridPageIndex: Int?,
        isFromDock: Boolean,
        dockIndex: Int?,
    ) -> Unit,
    onDismissAppContextMenu: () -> Unit,
    onLaunchShortcut: (AppInfo, AppShortcutItem) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onRemovePinnedShortcut: (AppInfo) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onExpandNotificationShade: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    onAddWidget: (stackId: String?, pageIndex: Int, promoteGridItemId: String?) -> Unit,
    onOpenWidgetContextMenu: (gridItemId: String) -> Unit,
    onDismissWidgetContextMenu: () -> Unit,
    onStartResizeGridItem: (gridItemId: String) -> Unit,
    onFinishResizeGridItem: () -> Unit,
    onAddAppToHomePage: (app: AppInfo, pageIndex: Int, preferredCellX: Int?, preferredCellY: Int?) -> Unit,
    onRemoveHomeGridItem: (gridItemId: String) -> Unit,
    onResizeHomeGridItem: (gridItemId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onMoveHomeGridItem: (gridItemId: String, cellX: Int, cellY: Int) -> Unit,
    onMoveHomeGridItemToPage: (gridItemId: String, targetPageIndex: Int) -> Unit,
    onUpdateHomeGridItemDisplayTarget: (gridItemId: String, displayTarget: WidgetDisplayTarget) -> Unit,
    onOpenEditWidgetStack: (stackId: String) -> Unit,
    onDismissEditWidgetStack: () -> Unit,
    onRemoveWidgetFromStack: (stackId: String, appWidgetId: Int) -> Unit,
    onReorderWidgetsInStack: (stackId: String, orderedWidgetIds: List<Int>) -> Unit,
    onReconfigureWidget: (appWidgetId: Int) -> Unit,
    onUpdateWidgetStackDisplayTarget: (stackId: String, displayTarget: WidgetDisplayTarget) -> Unit,
    onUpdateWidgetStackPageIndex: (stackId: String, pageIndex: Int) -> Unit,
    onDeleteWidgetStack: (stackId: String) -> Unit,
    onUpdateAppOverride: (
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
    ) -> Unit,
    onSaveAppPolicy: (AppPolicy) -> Unit,
    onResetAppPolicyCooldown: (String) -> Unit,
    onToggleFolderExpanded: (folderId: String, isExpanded: Boolean) -> Unit,
    onCreateDrawerFolder: (name: String, iconOverride: String?, initialAppKey: String?) -> Unit,
    onUpdateDrawerFolder: (folderId: String, name: String, iconOverride: String?) -> Unit,
    onDeleteDrawerFolder: (folderId: String) -> Unit,
    onMoveAppToFolder: (app: AppInfo, folderId: String?) -> Unit,
    onSaveCustomAppOrder: (orderedAppKeys: List<String>) -> Unit,
    onResetCustomAppOrder: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onAddAppToDock: (AppInfo) -> Unit,
    onRemoveAppFromDock: (AppInfo) -> Unit,
    onMoveDockItem: (appKey: String, moveLeft: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTheme = uiState.activeTheme
    val homePages = activeTheme.homePages
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isLightWallpaper = rememberIsLightWallpaper()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val edgeHoverPx = with(density) { 48.dp.toPx() }

    var appForRename by remember { mutableStateOf<AppInfo?>(null) }
    var appForPolicyConfig by remember { mutableStateOf<AppInfo?>(null) }
    var appForAddToPage by remember { mutableStateOf<AppInfo?>(null) }
    var appForMoveFolder by remember { mutableStateOf<AppInfo?>(null) }
    var newFolderForApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderSheetId by remember { mutableStateOf<String?>(null) }
    var editingFolder by remember { mutableStateOf<DrawerFolderUi?>(null) }
    var isCustomOrderDialogOpen by remember { mutableStateOf(false) }
    var gridItemForMovePage by remember { mutableStateOf<HomeGridItemUi?>(null) }
    var searchFocusNonce by remember { mutableIntStateOf(0) }

    var draggedApp by remember { mutableStateOf<AppInfo?>(null) }
    var dragRootPosition by remember { mutableStateOf(Offset.Zero) }
    val gridMetricsByPage = remember { mutableStateMapOf<Int, HomeGridDropMetrics>() }

    val isExternalDragActive = draggedApp != null
    val isGlobalGestureBlocked = uiState.resizingGridItemId != null || isExternalDragActive

    fun computeDropCell(pageIndex: Int, rootPos: Offset): Pair<Int, Int>? {
        val metrics = gridMetricsByPage[pageIndex] ?: return null
        if (!metrics.boundsInRoot.contains(rootPos)) return null
        val relX = rootPos.x - metrics.boundsInRoot.left
        val relY = rootPos.y - metrics.boundsInRoot.top
        val cellX = floor(relX / metrics.cellWidthPx).toInt().coerceIn(0, (metrics.columns - 1).coerceAtLeast(0))
        val cellY = floor(relY / metrics.cellHeightPx).toInt().coerceIn(0, (metrics.rows - 1).coerceAtLeast(0))
        return cellX to cellY
    }

    val scrimBrush = remember(isLightWallpaper) {
        if (isLightWallpaper) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.38f),
                    Color.Black.copy(alpha = 0.50f),
                    Color.Black.copy(alpha = 0.62f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.18f),
                    Color.Black.copy(alpha = 0.30f),
                    Color.Black.copy(alpha = 0.44f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scrimBrush)
            .swipeDownNotificationGesture(enabled = !isGlobalGestureBlocked, onTrigger = onExpandNotificationShade)
            .pointerInput(onOpenSettings, isGlobalGestureBlocked) {
                if (!isGlobalGestureBlocked) {
                    detectTapGestures(onLongPress = { onOpenSettings() })
                }
            }
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
            )
            .imePadding(),
    ) {
        when (windowSizeClass.widthSizeClass) {
            WindowWidthSizeClass.Expanded -> {
                val defaultHomePageIndex = activeTheme.defaultHomePageIndex.coerceIn(
                    0,
                    (homePages.size - 1).coerceAtLeast(0),
                )
                val pagerState = rememberPagerState(
                    initialPage = defaultHomePageIndex,
                    pageCount = { homePages.size },
                )
                val activeHomePage = pagerState.currentPage.coerceIn(0, (homePages.size - 1).coerceAtLeast(0))
                val hoveredDropCell = if (isExternalDragActive) {
                    computeDropCell(activeHomePage, dragRootPosition)
                } else {
                    null
                }

                LaunchedEffect(homePages.size) {
                    if (pagerState.currentPage >= homePages.size) {
                        pagerState.scrollToPage((homePages.size - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.homeResetNonce, defaultHomePageIndex) {
                    if (uiState.homeResetNonce > 0 && pagerState.currentPage != defaultHomePageIndex) {
                        pagerState.animateScrollToPage(defaultHomePageIndex)
                    }
                }

                BackHandler(enabled = true) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    when {
                        uiState.resizingGridItemId != null -> onFinishResizeGridItem()
                        uiState.isSearching -> onClearSearch()
                        pagerState.currentPage != defaultHomePageIndex || pagerState.targetPage != defaultHomePageIndex -> {
                            coroutineScope.launch { pagerState.animateScrollToPage(defaultHomePageIndex) }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !isGlobalGestureBlocked,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { pageIndex ->
                            val page = homePages[pageIndex]
                            val pageItems = uiState.activeHomeGridItems.filter {
                                it.pageIndex == pageIndex
                            }
                            if (page.type == HomePageType.MAIN_HUB) {
                                HomeHubPage(
                                    pageIndex = pageIndex,
                                    favoriteApps = uiState.favoriteApps,
                                    promoOffenders = uiState.promoOffenders,
                                    gridItems = pageItems,
                                    appPolicies = uiState.appPolicies,
                                    widgetHost = widgetHost,
                                    activeTheme = activeTheme,
                                    isWideLayout = true,
                                    showAppListShortcut = false,
                                    totalAppCount = uiState.allApps.size,
                                    resizingGridItemId = uiState.resizingGridItemId,
                                    hoveredDropCell = if (pageIndex == activeHomePage) hoveredDropCell else null,
                                    isDraggingExternalApp = isExternalDragActive,
                                    onGridMetricsChanged = { metrics ->
                                        gridMetricsByPage[metrics.pageIndex] = metrics
                                    },
                                    onLaunchApp = onLaunchApp,
                                    onAppLongClick = { app -> onOpenAppContextMenu(app, null, null, false, null) },
                                    onOpenAppGridContextMenu = { item, app ->
                                        onOpenAppContextMenu(app, item.id, item.pageIndex, false, null)
                                    },
                                    onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                    onResizeItem = onResizeHomeGridItem,
                                    onMoveItem = onMoveHomeGridItem,
                                    onFinishResize = onFinishResizeGridItem,
                                    onOpenAppList = {},
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    onTurnOffPromoChannel = onTurnOffPromoChannel,
                                    onKeepPromoChannel = onKeepPromoChannel,
                                    onAddWidget = { onAddWidget(null, pageIndex, null) },
                                    resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                )
                            } else {
                                WidgetCanvasPage(
                                    page = page,
                                    pageIndex = pageIndex,
                                    gridItems = pageItems,
                                    activeTheme = activeTheme,
                                    appPolicies = uiState.appPolicies,
                                    widgetHost = widgetHost,
                                    isWideLayout = true,
                                    resizingGridItemId = uiState.resizingGridItemId,
                                    hoveredDropCell = if (pageIndex == activeHomePage) hoveredDropCell else null,
                                    isDraggingExternalApp = isExternalDragActive,
                                    onGridMetricsChanged = { metrics ->
                                        gridMetricsByPage[metrics.pageIndex] = metrics
                                    },
                                    onLaunchApp = onLaunchApp,
                                    onOpenAppGridContextMenu = { item, app ->
                                        onOpenAppContextMenu(app, item.id, item.pageIndex, false, null)
                                    },
                                    onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                    onResizeItem = onResizeHomeGridItem,
                                    onMoveItem = onMoveHomeGridItem,
                                    onFinishResize = onFinishResizeGridItem,
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    onAddWidget = { onAddWidget(null, pageIndex, null) },
                                    resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                )
                            }
                        }

                        if (homePages.size > 1) {
                            PagerIndicatorBar(
                                pageCount = homePages.size,
                                currentPage = pagerState.currentPage,
                                appListPageIndex = null,
                                applyNavigationBarsPadding = false,
                                onSelectPage = { target ->
                                    coroutineScope.launch { pagerState.animateScrollToPage(target) }
                                },
                                onSwipeDown = onExpandNotificationShade,
                            )
                        }

                        if (activeTheme.dockConfig.isEnabled && uiState.dockApps.isNotEmpty()) {
                            HomeDockBar(
                                dockApps = uiState.dockApps,
                                dockConfig = activeTheme.dockConfig,
                                iconStyle = activeTheme.iconStyle,
                                showAppListShortcut = false,
                                resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                onLaunchApp = onLaunchApp,
                                onDockAppLongClick = { app, idx ->
                                    onOpenAppContextMenu(app, null, null, true, idx)
                                },
                                onOpenAppList = {},
                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                applyNavigationBarsPadding = true,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        } else {
                            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 24.dp)
                            .width(1.dp)
                            .background(
                                Color.White.copy(alpha = if (isLightWallpaper) 0.16f else 0.08f),
                            ),
                    )

                    AppListPage(
                        uiState = uiState,
                        activeTheme = activeTheme,
                        onSearchQueryChange = onSearchQueryChange,
                        onClearSearch = onClearSearch,
                        onSubmitSearch = onSubmitSearch,
                        onAlphabetScrub = onAlphabetScrub,
                        onAlphabetScrubEnd = onAlphabetScrubEnd,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = { app -> onOpenAppContextMenu(app, null, null, false, null) },
                        onOpenSettings = onOpenSettings,
                        onSwipeDown = onExpandNotificationShade,
                        searchFocusNonce = searchFocusNonce,
                        isSearchFocusAllowed = true,
                        onRequestSearchFocus = { searchFocusNonce++ },
                        applyBottomNavBarPadding = true,
                        onToggleFolderExpanded = onToggleFolderExpanded,
                        onOpenFolderSheet = { folder -> openFolderSheetId = folder.folderId },
                        onOpenCustomOrder = { isCustomOrderDialogOpen = true },
                        onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                        onAppDragStart = { app, rootPos ->
                            draggedApp = app
                            dragRootPosition = rootPos
                        },
                        onAppDragMove = { rootPos ->
                            dragRootPosition = rootPos
                        },
                        onAppDragEnd = {
                            val app = draggedApp
                            val dropCell = if (app != null) {
                                computeDropCell(activeHomePage, dragRootPosition)
                            } else {
                                null
                            }
                            if (app != null && dropCell != null) {
                                onAddAppToHomePage(app, activeHomePage, dropCell.first, dropCell.second)
                            }
                            draggedApp = null
                        },
                        onAppDragCancel = {
                            draggedApp = null
                        },
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight(),
                    )
                }
            }

            WindowWidthSizeClass.Compact,
            WindowWidthSizeClass.Medium,
            -> {
                val isMedium = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Medium
                val appListPageIndex = homePages.size
                val totalPages = homePages.size + 1
                val defaultHomePageIndex = activeTheme.defaultHomePageIndex.coerceIn(
                    0,
                    (homePages.size - 1).coerceAtLeast(0),
                )
                val pagerState = rememberPagerState(
                    initialPage = defaultHomePageIndex,
                    pageCount = { totalPages },
                )
                val activeHomePage = pagerState.currentPage.coerceIn(0, (homePages.size - 1).coerceAtLeast(0))
                val hoveredDropCell = if (isExternalDragActive && pagerState.currentPage < homePages.size) {
                    computeDropCell(activeHomePage, dragRootPosition)
                } else {
                    null
                }

                // Auto-page left/right when dragging near screen edges
                LaunchedEffect(isExternalDragActive, dragRootPosition.x) {
                    if (!isExternalDragActive) return@LaunchedEffect
                    val x = dragRootPosition.x
                    when {
                        x < edgeHoverPx && pagerState.currentPage > 0 -> {
                            delay(550L)
                            if (draggedApp != null && pagerState.currentPage > 0) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }

                        x > screenWidthPx - edgeHoverPx && pagerState.currentPage < homePages.lastIndex -> {
                            delay(550L)
                            if (draggedApp != null && pagerState.currentPage < homePages.lastIndex) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    }
                }

                LaunchedEffect(totalPages) {
                    if (pagerState.currentPage >= totalPages) {
                        pagerState.scrollToPage((totalPages - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.homeResetNonce, defaultHomePageIndex) {
                    if (uiState.homeResetNonce > 0 && pagerState.currentPage != defaultHomePageIndex) {
                        pagerState.animateScrollToPage(defaultHomePageIndex)
                    }
                }

                LaunchedEffect(pagerState.settledPage, appListPageIndex) {
                    if (pagerState.settledPage != appListPageIndex) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                }

                BackHandler(enabled = true) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    when {
                        uiState.resizingGridItemId != null -> onFinishResizeGridItem()
                        uiState.isSearching -> onClearSearch()
                        pagerState.currentPage != defaultHomePageIndex || pagerState.targetPage != defaultHomePageIndex -> {
                            coroutineScope.launch { pagerState.animateScrollToPage(defaultHomePageIndex) }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !isGlobalGestureBlocked,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { pageIndex ->
                        Box(
                            modifier = if (isMedium) {
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            } else {
                                Modifier.fillMaxSize()
                            },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            val pageModifier = if (isMedium) {
                                Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                            } else {
                                Modifier.fillMaxSize()
                            }

                            if (pageIndex < homePages.size) {
                                val page = homePages[pageIndex]
                                val pageItems = uiState.activeHomeGridItems.filter {
                                    it.pageIndex == pageIndex
                                }
                                if (page.type == HomePageType.MAIN_HUB) {
                                    HomeHubPage(
                                        pageIndex = pageIndex,
                                        favoriteApps = uiState.favoriteApps,
                                        promoOffenders = uiState.promoOffenders,
                                        gridItems = pageItems,
                                        appPolicies = uiState.appPolicies,
                                        widgetHost = widgetHost,
                                        activeTheme = activeTheme,
                                        isWideLayout = isMedium,
                                        showAppListShortcut = true,
                                        totalAppCount = uiState.allApps.size,
                                        resizingGridItemId = uiState.resizingGridItemId,
                                        hoveredDropCell = if (pageIndex == activeHomePage) hoveredDropCell else null,
                                        isDraggingExternalApp = isExternalDragActive,
                                        onGridMetricsChanged = { metrics ->
                                            gridMetricsByPage[metrics.pageIndex] = metrics
                                        },
                                        onLaunchApp = onLaunchApp,
                                        onAppLongClick = { app -> onOpenAppContextMenu(app, null, null, false, null) },
                                        onOpenAppGridContextMenu = { item, app ->
                                            onOpenAppContextMenu(app, item.id, item.pageIndex, false, null)
                                        },
                                        onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                        onResizeItem = onResizeHomeGridItem,
                                        onMoveItem = onMoveHomeGridItem,
                                        onFinishResize = onFinishResizeGridItem,
                                        onOpenAppList = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(appListPageIndex)
                                            }
                                        },
                                        onOpenSettings = onOpenSettings,
                                        onSwipeDown = onExpandNotificationShade,
                                        onTurnOffPromoChannel = onTurnOffPromoChannel,
                                        onKeepPromoChannel = onKeepPromoChannel,
                                        onAddWidget = { onAddWidget(null, pageIndex, null) },
                                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                        modifier = pageModifier,
                                    )
                                } else {
                                    WidgetCanvasPage(
                                        page = page,
                                        pageIndex = pageIndex,
                                        gridItems = pageItems,
                                        activeTheme = activeTheme,
                                        appPolicies = uiState.appPolicies,
                                        widgetHost = widgetHost,
                                        isWideLayout = isMedium,
                                        resizingGridItemId = uiState.resizingGridItemId,
                                        hoveredDropCell = if (pageIndex == activeHomePage) hoveredDropCell else null,
                                        isDraggingExternalApp = isExternalDragActive,
                                        onGridMetricsChanged = { metrics ->
                                            gridMetricsByPage[metrics.pageIndex] = metrics
                                        },
                                        onLaunchApp = onLaunchApp,
                                        onOpenAppGridContextMenu = { item, app ->
                                            onOpenAppContextMenu(app, item.id, item.pageIndex, false, null)
                                        },
                                        onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                        onResizeItem = onResizeHomeGridItem,
                                        onMoveItem = onMoveHomeGridItem,
                                        onFinishResize = onFinishResizeGridItem,
                                        onOpenSettings = onOpenSettings,
                                        onSwipeDown = onExpandNotificationShade,
                                        onAddWidget = { onAddWidget(null, pageIndex, null) },
                                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                        modifier = pageModifier,
                                    )
                                }
                            } else {
                                AppListPage(
                                    uiState = uiState,
                                    activeTheme = activeTheme,
                                    onSearchQueryChange = onSearchQueryChange,
                                    onClearSearch = onClearSearch,
                                    onSubmitSearch = onSubmitSearch,
                                    onAlphabetScrub = onAlphabetScrub,
                                    onAlphabetScrubEnd = onAlphabetScrubEnd,
                                    onLaunchApp = onLaunchApp,
                                    onAppLongClick = { app -> onOpenAppContextMenu(app, null, null, false, null) },
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    searchFocusNonce = searchFocusNonce,
                                    isSearchFocusAllowed = pagerState.settledPage == appListPageIndex,
                                    onRequestSearchFocus = { searchFocusNonce++ },
                                    applyBottomNavBarPadding = false,
                                    onToggleFolderExpanded = onToggleFolderExpanded,
                                    onOpenFolderSheet = { folder -> openFolderSheetId = folder.folderId },
                                    onOpenCustomOrder = { isCustomOrderDialogOpen = true },
                                    onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                                    onAppDragStart = { app, rootPos ->
                                        draggedApp = app
                                        dragRootPosition = rootPos
                                        if (pagerState.currentPage == appListPageIndex) {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(homePages.lastIndex)
                                            }
                                        }
                                    },
                                    onAppDragMove = { rootPos ->
                                        dragRootPosition = rootPos
                                    },
                                    onAppDragEnd = {
                                        val app = draggedApp
                                        val targetPage = pagerState.currentPage.coerceIn(0, homePages.lastIndex)
                                        val dropCell = if (app != null) {
                                            computeDropCell(targetPage, dragRootPosition)
                                        } else {
                                            null
                                        }
                                        if (app != null && dropCell != null) {
                                            onAddAppToHomePage(app, targetPage, dropCell.first, dropCell.second)
                                        } else if (app != null) {
                                            onAddAppToHomePage(app, targetPage, null, null)
                                        }
                                        draggedApp = null
                                    },
                                    onAppDragCancel = {
                                        draggedApp = null
                                    },
                                    modifier = pageModifier,
                                )
                            }
                        }
                    }

                    val isOnHomePage = pagerState.currentPage < homePages.size
                    val showDock = isOnHomePage && activeTheme.dockConfig.isEnabled

                    PagerIndicatorBar(
                        pageCount = totalPages,
                        currentPage = pagerState.currentPage,
                        appListPageIndex = appListPageIndex,
                        applyNavigationBarsPadding = !showDock,
                        onSelectPage = { target ->
                            coroutineScope.launch { pagerState.animateScrollToPage(target) }
                        },
                        onSwipeDown = onExpandNotificationShade,
                    )

                    AnimatedVisibility(visible = showDock) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isMedium) 24.dp else 16.dp,
                                    end = if (isMedium) 24.dp else 16.dp,
                                    bottom = 8.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeDockBar(
                                dockApps = uiState.dockApps,
                                dockConfig = activeTheme.dockConfig,
                                iconStyle = activeTheme.iconStyle,
                                showAppListShortcut = true,
                                resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                onLaunchApp = onLaunchApp,
                                onDockAppLongClick = { app, idx ->
                                    onOpenAppContextMenu(app, null, null, true, idx)
                                },
                                onOpenAppList = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(appListPageIndex)
                                    }
                                },
                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                applyNavigationBarsPadding = true,
                                modifier = if (isMedium) {
                                    Modifier.widthIn(max = 600.dp)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }
        }

        // Floating drag ghost pill while dragging an app from the App List onto a Home grid
        draggedApp?.let { app ->
            val offsetX = (dragRootPosition.x - with(density) { 64.dp.toPx() }).roundToInt()
            val offsetY = (dragRootPosition.y - with(density) { 56.dp.toPx() }).roundToInt()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xEE1A1C24),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .zIndex(50f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(24.dp)
                                .then(
                                    if (activeTheme.customIconPack.isEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(6.dp))
                                    },
                                ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    uiState.contextMenu?.let { menuState ->
        val app = menuState.app
        val override = activeTheme.appOverrides[app.appKey]
        val isPinnedFavorite = override?.isPinnedFavorite ?: false
        val isHidden = override?.isHidden ?: false
        val dockIndex = menuState.dockIndex
        val isInDock = dockIndex != null
        AppContextMenuDialog(
            menuState = menuState,
            iconStyle = activeTheme.iconStyle,
            isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
            isPinnedFavorite = isPinnedFavorite,
            isHidden = isHidden,
            activePolicy = uiState.appPolicies[app.policyKey],
            homePageCount = homePages.size,
            currentFolderName = menuState.currentFolderName,
            isInDock = isInDock,
            canMoveDockLeft = isInDock && dockIndex > 0,
            canMoveDockRight = isInDock && dockIndex < uiState.dockApps.lastIndex,
            onDismiss = onDismissAppContextMenu,
            onLaunchShortcut = { shortcut -> onLaunchShortcut(app, shortcut) },
            onOpenAppInfo = { onOpenAppInfo(app) },
            onUninstallApp = { onUninstallApp(app) },
            onRemovePinnedShortcut = { onRemovePinnedShortcut(app) },
            onTogglePin = {
                val nextPinned = !isPinnedFavorite
                onUpdateAppOverride(
                    app.appKey,
                    override?.customLabel,
                    if (nextPinned) false else isHidden,
                    nextPinned,
                )
                onDismissAppContextMenu()
            },
            onRename = {
                onDismissAppContextMenu()
                appForRename = app
            },
            onToggleHide = {
                val nextHidden = !isHidden
                onUpdateAppOverride(
                    app.appKey,
                    override?.customLabel,
                    nextHidden,
                    if (nextHidden) false else isPinnedFavorite,
                )
                onDismissAppContextMenu()
            },
            onSetChallenge = {
                onDismissAppContextMenu()
                appForPolicyConfig = app
            },
            onMoveToFolder = {
                onDismissAppContextMenu()
                appForMoveFolder = app
            },
            onToggleDock = {
                onDismissAppContextMenu()
                if (isInDock) {
                    onRemoveAppFromDock(app)
                } else {
                    onAddAppToDock(app)
                }
            },
            onMoveDockLeft = if (isInDock && dockIndex > 0) {
                {
                    onMoveDockItem(app.appKey, true)
                    onDismissAppContextMenu()
                }
            } else {
                null
            },
            onMoveDockRight = if (isInDock && dockIndex < uiState.dockApps.lastIndex) {
                {
                    onMoveDockItem(app.appKey, false)
                    onDismissAppContextMenu()
                }
            } else {
                null
            },
            onAddToHomePage = {
                onDismissAppContextMenu()
                if (homePages.size <= 1) {
                    onAddAppToHomePage(app, 0, null, null)
                } else {
                    appForAddToPage = app
                }
            },
            onRemoveFromHomePage = menuState.homeGridItemId?.let { gridId ->
                { onRemoveHomeGridItem(gridId) }
            },
            onMoveHomePage = menuState.homeGridItemId?.let { gridId ->
                {
                    val item = uiState.resolvedHomeGridItems.firstOrNull { it.id == gridId }
                    onDismissAppContextMenu()
                    gridItemForMovePage = item
                }
            },
        )
    }

    appForMoveFolder?.let { app ->
        MoveToFolderDialog(
            app = app,
            folders = uiState.drawerFolders,
            currentFolderId = uiState.appFolderIdByKey[app.appKey],
            onSelectFolder = { folderId ->
                onMoveAppToFolder(app, folderId)
            },
            onCreateNewFolder = {
                newFolderForApp = app
            },
            onDismiss = { appForMoveFolder = null },
        )
    }

    newFolderForApp?.let { app ->
        CreateOrEditFolderDialog(
            title = "New Folder",
            confirmLabel = "Create",
            onConfirm = { name, iconOverride ->
                onCreateDrawerFolder(name, iconOverride, app.appKey)
            },
            onDismiss = { newFolderForApp = null },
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

    openFolderSheetId?.let { folderId ->
        val folder = uiState.drawerFolders.firstOrNull { it.folderId == folderId }
        if (folder != null) {
            DrawerFolderSheet(
                folder = folder,
                activeTheme = activeTheme,
                appPolicies = uiState.appPolicies,
                resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                onLaunchApp = onLaunchApp,
                onAppLongClick = { app -> onOpenAppContextMenu(app, null, null, false, null) },
                onEditFolder = {
                    openFolderSheetId = null
                    editingFolder = folder
                },
                onDeleteFolder = {
                    openFolderSheetId = null
                    onDeleteDrawerFolder(folder.folderId)
                },
                onDismiss = { openFolderSheetId = null },
            )
        } else {
            openFolderSheetId = null
        }
    }

    if (isCustomOrderDialogOpen) {
        CustomAppOrderDialog(
            apps = uiState.ungroupedDrawerApps,
            onSave = onSaveCustomAppOrder,
            onReset = onResetCustomAppOrder,
            onDismiss = { isCustomOrderDialogOpen = false },
        )
    }

    appForAddToPage?.let { app ->
        SelectHomePageDialog(
            title = "Add \"${app.label}\" to…",
            homePages = homePages,
            onSelectPage = { pageIndex ->
                onAddAppToHomePage(app, pageIndex, null, null)
                appForAddToPage = null
            },
            onDismiss = { appForAddToPage = null },
        )
    }

    gridItemForMovePage?.let { item ->
        SelectHomePageDialog(
            title = "Move to Page",
            homePages = homePages,
            currentPageIndex = item.pageIndex,
            onSelectPage = { pageIndex ->
                onMoveHomeGridItemToPage(item.id, pageIndex)
                gridItemForMovePage = null
            },
            onDismiss = { gridItemForMovePage = null },
        )
    }

    appForRename?.let { app ->
        val override = activeTheme.appOverrides[app.appKey]
        RenameAppDialog(
            app = app,
            initialCustomLabel = override?.customLabel,
            onDismiss = { appForRename = null },
            onSave = { customLabel ->
                onUpdateAppOverride(
                    app.appKey,
                    customLabel,
                    override?.isHidden ?: false,
                    override?.isPinnedFavorite ?: false,
                )
            },
        )
    }

    appForPolicyConfig?.let { app ->
        AppPolicyConfigDialog(
            app = app,
            initialPolicy = uiState.appPolicies[app.policyKey],
            onDismiss = { appForPolicyConfig = null },
            onSavePolicy = onSaveAppPolicy,
            onResetPolicyCooldown = onResetAppPolicyCooldown,
        )
    }

    uiState.widgetContextMenuItem?.let { item ->
        HomeWidgetContextMenuDialog(
            item = item,
            homePages = homePages,
            onDismiss = onDismissWidgetContextMenu,
            onStartResize = { onStartResizeGridItem(item.id) },
            onReconfigureWidget = { appWidgetId ->
                onDismissWidgetContextMenu()
                onReconfigureWidget(appWidgetId)
            },
            onAddWidgetToStack = {
                if (item.itemType == HomeGridItemType.WIDGET_STACK) {
                    onAddWidget(item.packageOrStackId, item.pageIndex, null)
                } else {
                    onAddWidget(null, item.pageIndex, item.id)
                }
            },
            onEditStack = {
                if (item.itemType == HomeGridItemType.WIDGET_STACK) {
                    onOpenEditWidgetStack(item.packageOrStackId)
                }
            },
            onUpdateDisplayTarget = { target ->
                onUpdateHomeGridItemDisplayTarget(item.id, target)
            },
            onMoveToPage = { pageIndex ->
                onMoveHomeGridItemToPage(item.id, pageIndex)
            },
            onRemoveItem = {
                onRemoveHomeGridItem(item.id)
            },
        )
    }

    uiState.editingWidgetStack?.let { stack ->
        val gridItem = uiState.editingWidgetStackGridItem
        EditWidgetStackDialog(
            stack = stack,
            homePages = homePages,
            onDismiss = onDismissEditWidgetStack,
            onAddWidget = { onAddWidget(stack.stackId, stack.pageIndex, null) },
            onRemoveWidget = { appWidgetId ->
                onRemoveWidgetFromStack(stack.stackId, appWidgetId)
            },
            onReorderWidgets = { orderedIds ->
                onReorderWidgetsInStack(stack.stackId, orderedIds)
            },
            onReconfigureWidget = onReconfigureWidget,
            onUpdateDisplayTarget = { target ->
                onUpdateWidgetStackDisplayTarget(stack.stackId, target)
            },
            onUpdatePageIndex = { pageIndex ->
                onUpdateWidgetStackPageIndex(stack.stackId, pageIndex)
            },
            onDeleteStack = { onDeleteWidgetStack(stack.stackId) },
            gridSpanLabel = gridItem?.let { "${it.spanX} × ${it.spanY}" },
            onStartResize = gridItem?.let { item ->
                { onStartResizeGridItem(item.id) }
            },
        )
    }
}

@Composable
private fun PagerIndicatorBar(
    pageCount: Int,
    currentPage: Int,
    appListPageIndex: Int?,
    applyNavigationBarsPadding: Boolean = true,
    onSelectPage: (Int) -> Unit,
    onSwipeDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .swipeDownNotificationGesture(onTrigger = onSwipeDown)
            .then(
                if (applyNavigationBarsPadding) {
                    Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                } else {
                    Modifier
                },
            )
            .padding(top = 2.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val isAppList = appListPageIndex != null && index == appListPageIndex
            val targetWidth = if (isSelected) 20.dp else 7.dp
            val width by animateDpAsState(targetValue = targetWidth, label = "pagerDotWidth")
            val color by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isAppList -> Color.White.copy(alpha = 0.55f)
                    else -> Color.White.copy(alpha = 0.32f)
                },
                label = "pagerDotColor",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(width = width, height = 7.dp)
                    .clip(if (isSelected) RoundedCornerShape(4.dp) else CircleShape)
                    .background(color)
                    .clickable { onSelectPage(index) },
            )
        }
    }
}
