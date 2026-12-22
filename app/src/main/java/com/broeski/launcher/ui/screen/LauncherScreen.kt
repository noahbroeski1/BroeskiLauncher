package com.broeski.launcher.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.HomePageType
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.PromoOffenderItem
import com.broeski.launcher.ui.components.AppContextMenuDialog
import com.broeski.launcher.ui.components.AppListPage
import com.broeski.launcher.ui.components.AppPolicyConfigDialog
import com.broeski.launcher.ui.components.EditWidgetStackDialog
import com.broeski.launcher.ui.components.HomeHubPage
import com.broeski.launcher.ui.components.RenameAppDialog
import com.broeski.launcher.ui.components.WidgetCanvasPage
import com.broeski.launcher.ui.components.swipeDownNotificationGesture
import com.broeski.launcher.ui.theme.rememberIsLightWallpaper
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
    onOpenAppContextMenu: (AppInfo) -> Unit,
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
    onAddWidgetToStack: (stackId: String?, pageIndex: Int) -> Unit,
    onOpenEditWidgetStack: (WidgetStackUi) -> Unit,
    onDismissEditWidgetStack: () -> Unit,
    onRemoveWidgetFromStack: (stackId: String, appWidgetId: Int) -> Unit,
    onReorderWidgetsInStack: (stackId: String, orderedWidgetIds: List<Int>) -> Unit,
    onReconfigureWidget: (appWidgetId: Int) -> Unit,
    onUpdateWidgetStackHeight: (stackId: String, heightDp: Int) -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val activeTheme = uiState.activeTheme
    val homePages = activeTheme.homePages
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isLightWallpaper = rememberIsLightWallpaper()
    var appForRename by remember { mutableStateOf<AppInfo?>(null) }
    var appForPolicyConfig by remember { mutableStateOf<AppInfo?>(null) }
    var searchFocusNonce by remember { mutableIntStateOf(0) }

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
            .swipeDownNotificationGesture(onTrigger = onExpandNotificationShade)
            .pointerInput(onOpenSettings) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .imePadding(),
    ) {
        when (windowSizeClass.widthSizeClass) {
            WindowWidthSizeClass.Expanded -> {
                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { homePages.size },
                )

                LaunchedEffect(homePages.size) {
                    if (pagerState.currentPage >= homePages.size) {
                        pagerState.scrollToPage((homePages.size - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.homeResetNonce) {
                    if (uiState.homeResetNonce > 0 && pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
                    }
                }

                BackHandler(enabled = true) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    when {
                        uiState.isSearching -> onClearSearch()
                        pagerState.currentPage != 0 || pagerState.targetPage != 0 -> {
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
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
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { pageIndex ->
                            val page = homePages[pageIndex]
                            val pageStacks = uiState.activeWidgetStacks.filter {
                                it.pageIndex == pageIndex
                            }
                            if (page.type == HomePageType.MAIN_HUB) {
                                HomeHubPage(
                                    favoriteApps = uiState.favoriteApps,
                                    promoOffenders = uiState.promoOffenders,
                                    widgetStacks = pageStacks,
                                    widgetHost = widgetHost,
                                    activeTheme = activeTheme,
                                    isWideLayout = true,
                                    showAppListShortcut = false,
                                    totalAppCount = uiState.allApps.size,
                                    onLaunchApp = onLaunchApp,
                                    onAppLongClick = onOpenAppContextMenu,
                                    onOpenAppList = {},
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    onTurnOffPromoChannel = onTurnOffPromoChannel,
                                    onKeepPromoChannel = onKeepPromoChannel,
                                    onAddWidgetStack = { onAddWidgetToStack(null, pageIndex) },
                                    onEditWidgetStack = onOpenEditWidgetStack,
                                    resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                )
                            } else {
                                WidgetCanvasPage(
                                    page = page,
                                    pageIndex = pageIndex,
                                    widgetStacks = pageStacks,
                                    widgetHost = widgetHost,
                                    isWideLayout = true,
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    onAddWidgetStack = { onAddWidgetToStack(null, pageIndex) },
                                    onEditWidgetStack = onOpenEditWidgetStack,
                                )
                            }
                        }

                        if (homePages.size > 1) {
                            PagerIndicatorBar(
                                pageCount = homePages.size,
                                currentPage = pagerState.currentPage,
                                appListPageIndex = null,
                                onSelectPage = { target ->
                                    coroutineScope.launch { pagerState.animateScrollToPage(target) }
                                },
                                onSwipeDown = onExpandNotificationShade,
                            )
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
                        onAppLongClick = onOpenAppContextMenu,
                        onOpenSettings = onOpenSettings,
                        onSwipeDown = onExpandNotificationShade,
                        searchFocusNonce = searchFocusNonce,
                        isSearchFocusAllowed = true,
                        onRequestSearchFocus = { searchFocusNonce++ },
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
                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { totalPages },
                )

                LaunchedEffect(totalPages) {
                    if (pagerState.currentPage >= totalPages) {
                        pagerState.scrollToPage((totalPages - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.homeResetNonce) {
                    if (uiState.homeResetNonce > 0 && pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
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
                        uiState.isSearching -> onClearSearch()
                        pagerState.currentPage != 0 || pagerState.targetPage != 0 -> {
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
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
                                val pageStacks = uiState.activeWidgetStacks.filter {
                                    it.pageIndex == pageIndex
                                }
                                if (page.type == HomePageType.MAIN_HUB) {
                                    HomeHubPage(
                                        favoriteApps = uiState.favoriteApps,
                                        promoOffenders = uiState.promoOffenders,
                                        widgetStacks = pageStacks,
                                        widgetHost = widgetHost,
                                        activeTheme = activeTheme,
                                        isWideLayout = isMedium,
                                        showAppListShortcut = true,
                                        totalAppCount = uiState.allApps.size,
                                        onLaunchApp = onLaunchApp,
                                        onAppLongClick = onOpenAppContextMenu,
                                        onOpenAppList = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(appListPageIndex)
                                            }
                                        },
                                        onOpenSettings = onOpenSettings,
                                        onSwipeDown = onExpandNotificationShade,
                                        onTurnOffPromoChannel = onTurnOffPromoChannel,
                                        onKeepPromoChannel = onKeepPromoChannel,
                                        onAddWidgetStack = { onAddWidgetToStack(null, pageIndex) },
                                        onEditWidgetStack = onOpenEditWidgetStack,
                                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                        modifier = pageModifier,
                                    )
                                } else {
                                    WidgetCanvasPage(
                                        page = page,
                                        pageIndex = pageIndex,
                                        widgetStacks = pageStacks,
                                        widgetHost = widgetHost,
                                        isWideLayout = isMedium,
                                        onOpenSettings = onOpenSettings,
                                        onSwipeDown = onExpandNotificationShade,
                                        onAddWidgetStack = { onAddWidgetToStack(null, pageIndex) },
                                        onEditWidgetStack = onOpenEditWidgetStack,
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
                                    onAppLongClick = onOpenAppContextMenu,
                                    onOpenSettings = onOpenSettings,
                                    onSwipeDown = onExpandNotificationShade,
                                    searchFocusNonce = searchFocusNonce,
                                    isSearchFocusAllowed = pagerState.settledPage == appListPageIndex,
                                    onRequestSearchFocus = { searchFocusNonce++ },
                                    modifier = pageModifier,
                                )
                            }
                        }
                    }

                    PagerIndicatorBar(
                        pageCount = totalPages,
                        currentPage = pagerState.currentPage,
                        appListPageIndex = appListPageIndex,
                        onSelectPage = { target ->
                            coroutineScope.launch { pagerState.animateScrollToPage(target) }
                        },
                        onSwipeDown = onExpandNotificationShade,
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
        AppContextMenuDialog(
            menuState = menuState,
            iconStyle = activeTheme.iconStyle,
            isPinnedFavorite = isPinnedFavorite,
            isHidden = isHidden,
            activePolicy = uiState.appPolicies[app.policyKey],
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

    uiState.editingWidgetStack?.let { stack ->
        EditWidgetStackDialog(
            stack = stack,
            homePages = homePages,
            onDismiss = onDismissEditWidgetStack,
            onAddWidget = { onAddWidgetToStack(stack.stackId, stack.pageIndex) },
            onRemoveWidget = { appWidgetId ->
                onRemoveWidgetFromStack(stack.stackId, appWidgetId)
            },
            onReorderWidgets = { orderedIds ->
                onReorderWidgetsInStack(stack.stackId, orderedIds)
            },
            onReconfigureWidget = onReconfigureWidget,
            onUpdateHeight = { heightDp ->
                onUpdateWidgetStackHeight(stack.stackId, heightDp)
            },
            onUpdateDisplayTarget = { target ->
                onUpdateWidgetStackDisplayTarget(stack.stackId, target)
            },
            onUpdatePageIndex = { pageIndex ->
                onUpdateWidgetStackPageIndex(stack.stackId, pageIndex)
            },
            onDeleteStack = { onDeleteWidgetStack(stack.stackId) },
        )
    }
}

@Composable
private fun PagerIndicatorBar(
    pageCount: Int,
    currentPage: Int,
    appListPageIndex: Int?,
    onSelectPage: (Int) -> Unit,
    onSwipeDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .swipeDownNotificationGesture(onTrigger = onSwipeDown)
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
