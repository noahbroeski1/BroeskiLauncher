package com.broeski.launcher.ui.screen

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.broeski.launcher.data.model.AppIconOverrideMode
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.AppShortcutItem
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.GridDropPreview
import com.broeski.launcher.data.model.GridDropStatus
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherPageType
import com.broeski.launcher.data.model.WidgetDisplayTarget
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.LauncherUiState
import com.broeski.launcher.ui.PromoOffenderItem
import com.broeski.launcher.ui.components.ActiveFolderExtractDragState
import com.broeski.launcher.ui.components.ActiveGridDragState
import com.broeski.launcher.ui.components.AppContextMenuDialog
import com.broeski.launcher.ui.components.AppListPage
import com.broeski.launcher.ui.components.AppPolicyConfigDialog
import com.broeski.launcher.ui.components.CreateOrEditFolderDialog
import com.broeski.launcher.ui.components.CustomAppOrderDialog
import com.broeski.launcher.ui.components.DrawerFolderSheet
import com.broeski.launcher.ui.components.EditWidgetStackDialog
import com.broeski.launcher.ui.components.HomeAddAppPickerSheet
import com.broeski.launcher.ui.components.HomeDockBar
import com.broeski.launcher.ui.components.HomeFolderContextMenuDialog
import com.broeski.launcher.ui.components.HomeFolderOverlay
import com.broeski.launcher.ui.components.HomeFolderPreviewIcon
import com.broeski.launcher.ui.components.HomeCustomizationCallbacks
import com.broeski.launcher.ui.components.HomeGridDropMetrics
import com.broeski.launcher.ui.components.HomeHubPage
import com.broeski.launcher.ui.components.HomeSpaceActionSheet
import com.broeski.launcher.ui.components.HomeWidgetContextMenuDialog
import com.broeski.launcher.ui.components.MoveGridIcon
import com.broeski.launcher.ui.components.MoveToFolderDialog
import com.broeski.launcher.ui.components.QuickMoveToFolderSheet
import com.broeski.launcher.ui.components.RenameAppDialog
import com.broeski.launcher.ui.components.RenameHomeFolderDialog
import com.broeski.launcher.ui.components.SelectHomePageDialog
import com.broeski.launcher.ui.components.WidgetCanvasPage
import com.broeski.launcher.ui.components.swipeDownNotificationGesture
import com.broeski.launcher.ui.theme.rememberIsLightWallpaper
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        homeGridPageId: String?,
        isFromDock: Boolean,
        dockIndex: Int?,
    ) -> Unit,
    onOpenHomeFolderAppContextMenu: (folderId: String, folderName: String, app: AppInfo) -> Unit,
    onDismissAppContextMenu: () -> Unit,
    onLaunchShortcut: (AppInfo, AppShortcutItem) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onRemovePinnedShortcut: (AppInfo) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPageManager: () -> Unit,
    onDateClick: () -> Unit,
    onClockClick: () -> Unit,
    onBatteryClick: () -> Unit,
    onUpdateHeaderWidget: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onImportHeaderCustomFont: (Uri) -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onSelectGridDensity: (HomeGridDensity) -> Unit,
    onToggleDockEnabled: (Boolean) -> Unit,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onExpandNotificationShade: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    onAddWidget: (stackId: String?, pageId: String, promoteGridItemId: String?) -> Unit,
    onSetPendingAddPageId: (String?) -> Unit,
    onOpenWidgetContextMenu: (gridItemId: String) -> Unit,
    onDismissWidgetContextMenu: () -> Unit,
    onOpenFolderContextMenu: (gridItemId: String) -> Unit,
    onDismissFolderContextMenu: () -> Unit,
    onStartResizeGridItem: (gridItemId: String) -> Unit,
    onFinishResizeGridItem: () -> Unit,
    onStartMoveGridItem: (gridItemId: String) -> Unit,
    onFinishMoveGridItem: () -> Unit,
    onDismissMenusForDrag: () -> Unit,
    onAddAppToHomePage: (app: AppInfo, pageId: String, preferredCellX: Int?, preferredCellY: Int?) -> Unit,
    onAddAppToHomeFolder: (app: AppInfo, folderId: String) -> Unit,
    onMergeExternalAppWithHomeGridItem: (app: AppInfo, targetGridItemId: String) -> Unit = { _, _ -> },
    onRemoveHomeGridItem: (gridItemId: String) -> Unit,
    onResizeHomeGridItem: (gridItemId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onMoveHomeGridItem: (gridItemId: String, targetPageId: String, cellX: Int, cellY: Int) -> Unit,
    onSwapHomeGridItems: (firstGridItemId: String, secondGridItemId: String) -> Unit,
    onMergeHomeGridItems: (draggedGridItemId: String, targetGridItemId: String) -> Unit,
    onRenameHomeFolder: (folderId: String, name: String) -> Unit,
    onRemoveItemFromHomeFolder: (folderId: String, app: AppInfo) -> Unit,
    onExtractItemFromHomeFolder: (
        folderId: String,
        app: AppInfo,
        isShortcut: Boolean,
        targetPageId: String,
        preferredCellX: Int?,
        preferredCellY: Int?,
    ) -> Unit,
    onExtractItemFromHomeFolderToMergeTarget: (
        sourceFolderId: String,
        app: AppInfo,
        isShortcut: Boolean,
        targetGridItemId: String,
    ) -> Unit = { _, _, _, _ -> },
    onMoveHomeGridItemToPage: (gridItemId: String, targetPageId: String) -> Unit,
    onUpdateHomeGridItemDisplayTarget: (gridItemId: String, displayTarget: WidgetDisplayTarget) -> Unit,
    onOpenEditWidgetStack: (stackId: String) -> Unit,
    onDismissEditWidgetStack: () -> Unit,
    onRemoveWidgetFromStack: (stackId: String, appWidgetId: Int) -> Unit,
    onReorderWidgetsInStack: (stackId: String, orderedWidgetIds: List<Int>) -> Unit,
    onReconfigureWidget: (appWidgetId: Int) -> Unit,
    onUpdateWidgetStackDisplayTarget: (stackId: String, displayTarget: WidgetDisplayTarget) -> Unit,
    onUpdateWidgetStackPageId: (stackId: String, pageId: String) -> Unit,
    onDeleteWidgetStack: (stackId: String) -> Unit,
    onUpdateAppOverride: (
        appKey: String,
        customLabel: String?,
        isHidden: Boolean,
        isPinnedFavorite: Boolean,
    ) -> Unit,
    onSetAppIconOverrideMode: (appKey: String, mode: AppIconOverrideMode) -> Unit,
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
    customizationCallbacks: HomeCustomizationCallbacks = HomeCustomizationCallbacks(),
    modifier: Modifier = Modifier,
) {
    val activeTheme = uiState.activeTheme
    val pages = activeTheme.pages
    val widgetHubPages = activeTheme.widgetHubPages
    val primaryHubPageId = activeTheme.primaryHubPageId
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isLightWallpaper = rememberIsLightWallpaper()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val edgeHoverPx = with(density) { 48.dp.toPx() }
    val edgeDwellPx = with(density) { 32.dp.toPx() }
    val folderExitBufferPx = with(density) { 12.dp.toPx() }

    var appForRename by remember { mutableStateOf<AppInfo?>(null) }
    var appForPolicyConfig by remember { mutableStateOf<AppInfo?>(null) }
    var appForAddToPage by remember { mutableStateOf<AppInfo?>(null) }
    var appForMoveFolder by remember { mutableStateOf<AppInfo?>(null) }
    var appForQuickFolderSheet by remember { mutableStateOf<AppInfo?>(null) }
    var newFolderForApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderSheetId by remember { mutableStateOf<String?>(null) }
    var editingFolder by remember { mutableStateOf<DrawerFolderUi?>(null) }
    var isCustomOrderDialogOpen by remember { mutableStateOf(false) }
    var gridItemForMovePage by remember { mutableStateOf<HomeGridItemUi?>(null) }
    var homeActionMenuPageId by rememberSaveable { mutableStateOf<String?>(null) }
    var appPickerTargetPageId by rememberSaveable { mutableStateOf<String?>(null) }
    var activePagerSettleCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var activeHubPageIdProvider by remember { mutableStateOf<() -> String?>({ null }) }
    var searchFocusNonce by remember { mutableIntStateOf(0) }

    var draggedApp by remember { mutableStateOf<AppInfo?>(null) }
    var dragRootPosition by remember { mutableStateOf(Offset.Zero) }
    val gridMetricsByPage = remember { mutableStateMapOf<String, HomeGridDropMetrics>() }
    val homeGridItemBoundsById = remember { mutableStateMapOf<String, TrackedRootBounds>() }
    val drawerFolderBoundsById = remember { mutableStateMapOf<String, TrackedRootBounds>() }
    var quickFolderDropBounds by remember { mutableStateOf(Rect.Zero) }
    var activeExternalEdgeZone by remember { mutableIntStateOf(0) }
    var lastExternalHoverTargetKey by remember { mutableStateOf<String?>(null) }
    var externalHoverLabel by remember { mutableStateOf<String?>(null) }
    var lastExtractHoverTargetKey by remember { mutableStateOf<String?>(null) }
    var extractHoverLabel by remember { mutableStateOf<String?>(null) }

    var activeGridDrag by remember { mutableStateOf<ActiveGridDragState?>(null) }
    var armedGridItemId by remember { mutableStateOf<String?>(null) }
    var activeVisibleHubPageId by remember { mutableStateOf<String?>(null) }
    var activeFolderExtractDrag by remember { mutableStateOf<ActiveFolderExtractDragState?>(null) }
    val liveFolderExtractDragRef = remember { arrayOfNulls<ActiveFolderExtractDragState>(1) }
    var openHomeFolderGridItemId by remember { mutableStateOf<String?>(null) }
    var lastOpenedFolder by remember { mutableStateOf<HomeGridItemUi?>(null) }
    var lastFolderOrigin by remember { mutableStateOf(TransformOrigin.Center) }
    var dismissedFolderByExtractDrag by remember { mutableStateOf(false) }
    var rootBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var renamingHomeFolder by remember { mutableStateOf<HomeFolderUi?>(null) }
    var lastMergeHapticTargetKey by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pagerBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var transientCollisionPreview by remember { mutableStateOf<GridDropPreview?>(null) }
    var moveDonePillNonce by remember { mutableIntStateOf(0) }
    var showMoveDonePill by remember { mutableStateOf(false) }
    var lastHapticSnapKey by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var activeEdgeGlowZone by remember { mutableIntStateOf(0) }

    val openHomeFolderItem = openHomeFolderGridItemId?.let { id ->
        uiState.activeHomeGridItems.firstOrNull {
            it.id == id && it.itemType == HomeGridItemType.HOME_FOLDER && it.homeFolder != null
        }
    }
    SideEffect {
        if (openHomeFolderItem != null) {
            lastOpenedFolder = openHomeFolderItem
        }
    }
    LaunchedEffect(openHomeFolderGridItemId, openHomeFolderItem) {
        if (openHomeFolderGridItemId != null && openHomeFolderItem == null) {
            openHomeFolderGridItemId = null
            if (activeFolderExtractDrag?.hasLeftFolderCard != true) {
                activeFolderExtractDrag = null
            }
        }
    }
    LaunchedEffect(uiState.activeHomeGridItems) {
        val validIds = uiState.activeHomeGridItems.mapTo(mutableSetOf()) { it.id }
        homeGridItemBoundsById.keys.retainAll(validIds)
    }
    LaunchedEffect(uiState.drawerFolders) {
        val validIds = uiState.drawerFolders.mapTo(mutableSetOf()) { it.folderId }
        drawerFolderBoundsById.keys.retainAll(validIds)
    }

    val allHomeFolders = remember(uiState.activeHomeGridItems) {
        uiState.activeHomeGridItems.mapNotNull { item ->
            val folder = item.homeFolder
            if (item.itemType == HomeGridItemType.HOME_FOLDER && folder != null) {
                item to folder
            } else {
                null
            }
        }
    }
    val hasAnyFolders = uiState.drawerFolders.isNotEmpty() || allHomeFolders.isNotEmpty()

    val isExternalDragActive = draggedApp != null
    val isFolderExtractOutside = activeFolderExtractDrag?.hasLeftFolderCard == true
    val isItemPointerOwned = armedGridItemId != null
    val isGridDragOrMoveActive = uiState.movingGridItem != null || activeGridDrag != null
    val isGlobalGestureBlocked = uiState.resizingGridItemId != null ||
        isExternalDragActive ||
        isGridDragOrMoveActive ||
        isItemPointerOwned ||
        openHomeFolderItem != null ||
        activeFolderExtractDrag != null
    val currentIsGlobalGestureBlocked by rememberUpdatedState(isGlobalGestureBlocked)
    val currentOnOpenSettings by rememberUpdatedState(onOpenSettings)

    fun computeFolderTransformOrigin(bounds: Rect, itemId: String? = null): TransformOrigin {
        val iconCenter = itemId?.let { id ->
            homeGridItemBoundsById[id]?.liveIconBoundsOrNull()?.center
        }
        if (bounds.width <= 0f || bounds.height <= 0f || rootBoundsInRoot.width <= 0f || rootBoundsInRoot.height <= 0f) {
            return TransformOrigin.Center
        }
        val anchorX = iconCenter?.x ?: bounds.center.x
        val anchorY = iconCenter?.y ?: (bounds.top + bounds.height * 0.42f)
        return TransformOrigin(
            pivotFractionX = ((anchorX - rootBoundsInRoot.left) / rootBoundsInRoot.width).coerceIn(0f, 1f),
            pivotFractionY = ((anchorY - rootBoundsInRoot.top) / rootBoundsInRoot.height).coerceIn(0f, 1f),
        )
    }

    fun closeHomeFolder(byExtractDrag: Boolean = false) {
        val openId = openHomeFolderGridItemId
        if (openId != null) {
            homeGridItemBoundsById[openId]?.liveBoundsOrNull()?.let { liveBounds ->
                lastFolderOrigin = computeFolderTransformOrigin(liveBounds, openId)
            }
        }
        dismissedFolderByExtractDrag = byExtractDrag
        openHomeFolderGridItemId = null
        activeFolderExtractDrag = null
    }

    LaunchedEffect(uiState.homeResetNonce) {
        if (uiState.homeResetNonce > 0) {
            if (homeActionMenuPageId != null || appPickerTargetPageId != null) {
                homeActionMenuPageId = null
                appPickerTargetPageId = null
                onSetPendingAddPageId(null)
            }
            activeGridDrag = null
            armedGridItemId = null
            closeHomeFolder()
            renamingHomeFolder = null
            activePagerSettleCallback?.invoke()
        }
    }

    LaunchedEffect(uiState.isThemeLoaded, widgetHubPages) {
        val validIds = widgetHubPages.mapTo(mutableSetOf()) { it.pageId }
        gridMetricsByPage.keys.retainAll(validIds)
        if (uiState.isThemeLoaded) {
            val currentMenuPageId = homeActionMenuPageId
            if (currentMenuPageId != null && currentMenuPageId !in validIds) {
                homeActionMenuPageId = null
                onSetPendingAddPageId(null)
            }
            val currentPickerPageId = appPickerTargetPageId
            if (currentPickerPageId != null && currentPickerPageId !in validIds) {
                appPickerTargetPageId = null
                onSetPendingAddPageId(null)
            }
        }
    }

    LaunchedEffect(transientCollisionPreview) {
        if (transientCollisionPreview != null) {
            delay(450L)
            transientCollisionPreview = null
        }
    }

    LaunchedEffect(moveDonePillNonce) {
        if (moveDonePillNonce > 0) {
            showMoveDonePill = true
            delay(1200L)
            showMoveDonePill = false
        }
    }

    LaunchedEffect(activeGridDrag?.item?.id) {
        if (activeGridDrag == null) {
            lastHapticSnapKey = null
            activeEdgeGlowZone = 0
            lastMergeHapticTargetKey = null
        }
    }

    LaunchedEffect(isExternalDragActive) {
        if (!isExternalDragActive) {
            activeExternalEdgeZone = 0
            lastExternalHoverTargetKey = null
            externalHoverLabel = null
        }
    }

    LaunchedEffect(isFolderExtractOutside) {
        if (!isFolderExtractOutside) {
            lastExtractHoverTargetKey = null
            extractHoverLabel = null
        }
    }

    fun openHomeSpaceMenu(pageId: String) {
        if (currentIsGlobalGestureBlocked) return
        val validPageId = widgetHubPages.firstOrNull { it.pageId == pageId }?.pageId
            ?: activeTheme.primaryHubPageId
            ?: widgetHubPages.firstOrNull()?.pageId
            ?: return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onSetPendingAddPageId(validPageId)
        homeActionMenuPageId = validPageId
    }

    fun updateHomeGridItemBounds(
        pageId: String,
        itemId: String,
        bounds: Rect,
        coords: LayoutCoordinates,
    ) {
        val existing = homeGridItemBoundsById[itemId]
        if (existing == null ||
            existing.pageId != pageId ||
            existing.boundsInRoot != bounds ||
            existing.coords !== coords
        ) {
            homeGridItemBoundsById[itemId] = TrackedRootBounds(
                pageId = pageId,
                boundsInRoot = bounds,
                coords = coords,
                iconBoundsInRoot = existing?.takeIf { it.pageId == pageId }?.iconBoundsInRoot,
                iconCoords = existing?.takeIf { it.pageId == pageId }?.iconCoords,
            )
        }
    }

    fun updateHomeGridItemIconBounds(
        pageId: String,
        itemId: String,
        iconBounds: Rect,
        iconCoords: LayoutCoordinates,
    ) {
        val existing = homeGridItemBoundsById[itemId]
        if (existing == null) {
            homeGridItemBoundsById[itemId] = TrackedRootBounds(
                pageId = pageId,
                boundsInRoot = iconBounds,
                coords = null,
                iconBoundsInRoot = iconBounds,
                iconCoords = iconCoords,
            )
        } else if (existing.pageId != pageId ||
            existing.iconBoundsInRoot != iconBounds ||
            existing.iconCoords !== iconCoords
        ) {
            homeGridItemBoundsById[itemId] = existing.copy(
                pageId = pageId,
                iconBoundsInRoot = iconBounds,
                iconCoords = iconCoords,
            )
        }
    }

    fun openHomeFolderFromBounds(item: HomeGridItemUi, bounds: Rect) {
        dismissedFolderByExtractDrag = false
        lastOpenedFolder = item
        val liveBounds = homeGridItemBoundsById[item.id]?.liveBoundsOrNull() ?: bounds
        lastFolderOrigin = computeFolderTransformOrigin(liveBounds, item.id)
        openHomeFolderGridItemId = item.id
    }

    fun computeDropCell(pageId: String, rootPos: Offset): Pair<Int, Int>? {
        val metrics = gridMetricsByPage[pageId] ?: return null
        if (metrics.cellWidthPx <= 0f || metrics.cellHeightPx <= 0f) return null
        if (!metrics.boundsInRoot.contains(rootPos)) return null
        val relX = rootPos.x - metrics.boundsInRoot.left
        val relY = rootPos.y - metrics.boundsInRoot.top
        val cellX = floor(relX / metrics.cellWidthPx).toInt().coerceIn(0, (metrics.columns - 1).coerceAtLeast(0))
        val cellY = floor(relY / metrics.cellHeightPx).toInt().coerceIn(0, (metrics.rows - 1).coerceAtLeast(0))
        return cellX to cellY
    }

    fun findHomeFolderAtPoints(
        pageId: String,
        points: List<Offset>,
        excludeItemId: String? = null,
        innerZoneFraction: Float = 0.70f,
    ): HomeGridItemUi? {
        if (points.isEmpty()) return null
        return uiState.activeHomeGridItems.firstOrNull { item ->
            if (item.pageId != pageId ||
                item.id == excludeItemId ||
                item.itemType != HomeGridItemType.HOME_FOLDER ||
                item.homeFolder == null
            ) {
                return@firstOrNull false
            }
            val entry = homeGridItemBoundsById[item.id]
                ?.takeIf { it.pageId == pageId }
                ?: return@firstOrNull false
            val liveBounds = entry.liveBoundsOrNull() ?: return@firstOrNull false
            if (pagerBoundsInRoot.width > 0f && !liveBounds.overlaps(pagerBoundsInRoot)) {
                return@firstOrNull false
            }
            val liveIconBounds = entry.liveIconBoundsOrNull()
            val hitZone = if (liveIconBounds != null) {
                liveIconBounds
                    .inflate(liveIconBounds.width * 0.12f)
                    .intersect(liveBounds)
                    .takeIf { it.width > 0f && it.height > 0f }
                    ?: liveBounds.innerHitZone(innerZoneFraction)
            } else {
                liveBounds.innerHitZone(innerZoneFraction)
            }
            points.any { hitZone.contains(it) }
        }
    }

    fun findAppMergeTargetAtPoints(
        pageId: String,
        points: List<Offset>,
        draggedItem: HomeGridItemUi,
        innerZoneFraction: Float = 0.58f,
    ): HomeGridItemUi? {
        if (points.isEmpty()) return null
        return uiState.activeHomeGridItems.firstOrNull { item ->
            if (item.pageId != pageId ||
                item.id == draggedItem.id ||
                item.packageOrStackId == draggedItem.packageOrStackId ||
                item.spanX != 1 ||
                item.spanY != 1 ||
                (item.itemType != HomeGridItemType.APP && item.itemType != HomeGridItemType.SHORTCUT)
            ) {
                return@firstOrNull false
            }
            val entry = homeGridItemBoundsById[item.id]
                ?.takeIf { it.pageId == pageId }
                ?: return@firstOrNull false
            val liveBounds = entry.liveBoundsOrNull() ?: return@firstOrNull false
            if (pagerBoundsInRoot.width > 0f && !liveBounds.overlaps(pagerBoundsInRoot)) {
                return@firstOrNull false
            }
            val liveIconBounds = entry.liveIconBoundsOrNull()
            val hitZone = liveIconBounds?.innerHitZone(0.92f)
                ?: liveBounds.innerHitZone(innerZoneFraction)
            points.any { hitZone.contains(it) }
        }
    }

    fun findExternalMergeTargetAtPoints(
        pageId: String,
        points: List<Offset>,
        draggedAppKey: String,
        excludeItemId: String? = null,
        innerZoneFraction: Float = 0.70f,
    ): HomeGridItemUi? {
        if (points.isEmpty()) return null
        return uiState.activeHomeGridItems.firstOrNull { item ->
            if (item.pageId != pageId || item.id == excludeItemId) {
                return@firstOrNull false
            }
            val isEligible = when (item.itemType) {
                HomeGridItemType.HOME_FOLDER -> item.homeFolder != null
                HomeGridItemType.APP,
                HomeGridItemType.SHORTCUT,
                -> item.spanX == 1 && item.spanY == 1 && item.packageOrStackId != draggedAppKey
                HomeGridItemType.WIDGET,
                HomeGridItemType.WIDGET_STACK,
                -> false
            }
            if (!isEligible) return@firstOrNull false
            val entry = homeGridItemBoundsById[item.id]
                ?.takeIf { it.pageId == pageId }
                ?: return@firstOrNull false
            val liveBounds = entry.liveBoundsOrNull() ?: return@firstOrNull false
            if (pagerBoundsInRoot.width > 0f && !liveBounds.overlaps(pagerBoundsInRoot)) {
                return@firstOrNull false
            }
            val liveIconBounds = entry.liveIconBoundsOrNull()
            val hitZone = when {
                liveIconBounds != null && item.itemType == HomeGridItemType.HOME_FOLDER -> {
                    liveIconBounds
                        .inflate(liveIconBounds.width * 0.12f)
                        .intersect(liveBounds)
                        .takeIf { it.width > 0f && it.height > 0f }
                        ?: liveBounds.innerHitZone(innerZoneFraction)
                }
                liveIconBounds != null -> {
                    liveIconBounds
                        .inflate(liveIconBounds.width * 0.08f)
                        .intersect(liveBounds)
                        .takeIf { it.width > 0f && it.height > 0f }
                        ?: liveBounds.innerHitZone(innerZoneFraction)
                }
                else -> liveBounds.innerHitZone(innerZoneFraction)
            }
            points.any { hitZone.contains(it) }
        }
    }

    fun triggerFolderCloseForExtractDrag() {
        val openId = openHomeFolderGridItemId ?: return
        homeGridItemBoundsById[openId]?.liveBoundsOrNull()?.let { liveBounds ->
            lastFolderOrigin = computeFolderTransformOrigin(liveBounds, openId)
        }
        dismissedFolderByExtractDrag = false
        openHomeFolderGridItemId = null
    }

    fun handleFolderExtractDragStart(dragState: ActiveFolderExtractDragState) {
        liveFolderExtractDragRef[0] = dragState
        activeFolderExtractDrag = dragState
        if (dragState.hasLeftFolderCard) {
            triggerFolderCloseForExtractDrag()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun handleFolderExtractDragMove(rootPos: Offset) {
        val drag = liveFolderExtractDragRef[0] ?: activeFolderExtractDrag ?: return
        val bufferedBounds = drag.folderCardBoundsInRoot
            .takeIf { it.width > 0f && it.height > 0f }
            ?.inflate(folderExitBufferPx)
        val justLeft = !drag.hasLeftFolderCard && bufferedBounds != null && !bufferedBounds.contains(rootPos)
        val hasLeft = drag.hasLeftFolderCard || justLeft
        val updated = drag.copy(
            currentRootPosition = rootPos,
            hasLeftFolderCard = hasLeft,
        )
        liveFolderExtractDragRef[0] = updated
        activeFolderExtractDrag = updated
        if (justLeft) {
            triggerFolderCloseForExtractDrag()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun handleFolderExtractDragCancel() {
        liveFolderExtractDragRef[0] = null
        activeFolderExtractDrag = null
        activeEdgeGlowZone = 0
        extractHoverLabel = null
        lastExtractHoverTargetKey = null
        activePagerSettleCallback?.invoke()
    }

    fun commitFolderExtractDragEnd(dropRootPos: Offset) {
        val drag = liveFolderExtractDragRef[0] ?: activeFolderExtractDrag
        try {
            if (drag == null || !drag.hasLeftFolderCard) return
            val targetPageId = activeHubPageIdProvider()
                ?: activeVisibleHubPageId?.takeIf { id -> widgetHubPages.any { it.pageId == id } }
                ?: gridMetricsByPage.keys.firstOrNull { key ->
                    gridMetricsByPage[key]?.boundsInRoot?.contains(dropRootPos) == true
                }
                ?: return

            val hitTarget = findExternalMergeTargetAtPoints(
                pageId = targetPageId,
                points = listOf(dropRootPos),
                draggedAppKey = drag.app.appKey,
                excludeItemId = null,
                innerZoneFraction = 0.70f,
            )
            if (hitTarget != null) {
                if (hitTarget.id == drag.folderGridItemId) {
                    return
                }
                onExtractItemFromHomeFolderToMergeTarget(
                    drag.folderId,
                    drag.app,
                    drag.isShortcut,
                    hitTarget.id,
                )
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }

            val dropCell = computeDropCell(targetPageId, dropRootPos) ?: return
            val sourceFolderItem = uiState.activeHomeGridItems.firstOrNull { it.id == drag.folderGridItemId }
            if (sourceFolderItem != null &&
                sourceFolderItem.pageId == targetPageId &&
                sourceFolderItem.cellX == dropCell.first &&
                sourceFolderItem.cellY == dropCell.second
            ) {
                return
            }
            onExtractItemFromHomeFolder(
                drag.folderId,
                drag.app,
                drag.isShortcut,
                targetPageId,
                dropCell.first,
                dropCell.second,
            )
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } finally {
            liveFolderExtractDragRef[0] = null
            activeFolderExtractDrag = null
            activeEdgeGlowZone = 0
            extractHoverLabel = null
            lastExtractHoverTargetKey = null
            activePagerSettleCallback?.invoke()
        }
    }

    fun findHoveredDrawerFolderId(app: AppInfo?, rootPos: Offset): String? {
        if (app == null) return null
        val currentFolderId = uiState.appFolderIdByKey[app.appKey]
        return drawerFolderBoundsById.entries.firstOrNull { (folderId, entry) ->
            folderId != currentFolderId && entry.liveBoundsOrNull()?.contains(rootPos) == true
        }?.key
    }

    fun isPointInQuickFolderDrop(rootPos: Offset): Boolean =
        hasAnyFolders &&
            quickFolderDropBounds.width > 0f &&
            quickFolderDropBounds.height > 0f &&
            quickFolderDropBounds.contains(rootPos)

    fun computeGridDropPreview(
        drag: ActiveGridDragState,
        targetPageId: String,
    ): GridDropPreview? {
        val draggedItem = drag.item
        val isSingleCellMergeableApp = draggedItem.spanX == 1 &&
            draggedItem.spanY == 1 &&
            (draggedItem.itemType == HomeGridItemType.APP || draggedItem.itemType == HomeGridItemType.SHORTCUT)
        val isDirectSamePage = !drag.startedFromMoveMode && targetPageId == draggedItem.pageId
        val visualCenter = if (isDirectSamePage) {
            drag.currentRootPosition - drag.fingerOffsetFromItemCenter
        } else {
            drag.currentRootPosition
        }
        val folderHitPoints = if (isDirectSamePage) {
            listOf(visualCenter, drag.currentRootPosition)
        } else {
            listOf(drag.currentRootPosition)
        }

        if (isSingleCellMergeableApp) {
            val hitFolder = findHomeFolderAtPoints(
                pageId = targetPageId,
                points = folderHitPoints,
                excludeItemId = draggedItem.id,
                innerZoneFraction = 0.70f,
            )
            if (hitFolder != null) {
                val safeCols = (gridMetricsByPage[targetPageId]?.columns ?: 4).coerceAtLeast(1)
                return GridDropPreview(
                    pageId = targetPageId,
                    cellX = hitFolder.cellX.coerceIn(0, safeCols - 1),
                    cellY = hitFolder.cellY.coerceAtLeast(0),
                    spanX = 1,
                    spanY = 1,
                    status = GridDropStatus.VALID_MERGE,
                    mergeTargetItemId = hitFolder.id,
                )
            }
            val hitApp = findAppMergeTargetAtPoints(
                pageId = targetPageId,
                points = listOf(visualCenter),
                draggedItem = draggedItem,
                innerZoneFraction = 0.58f,
            )
            if (hitApp != null) {
                val safeCols = (gridMetricsByPage[targetPageId]?.columns ?: 4).coerceAtLeast(1)
                return GridDropPreview(
                    pageId = targetPageId,
                    cellX = hitApp.cellX.coerceIn(0, safeCols - 1),
                    cellY = hitApp.cellY.coerceAtLeast(0),
                    spanX = 1,
                    spanY = 1,
                    status = GridDropStatus.VALID_MERGE,
                    mergeTargetItemId = hitApp.id,
                )
            }
        }

        val metrics = gridMetricsByPage[targetPageId] ?: return null
        if (metrics.cellWidthPx <= 0f || metrics.cellHeightPx <= 0f) return null
        val pageItems = uiState.activeHomeGridItems.filter { it.pageId == targetPageId }
        val effSpanX = draggedItem.spanX.coerceIn(1, metrics.columns.coerceAtLeast(1))
        val effSpanY = draggedItem.spanY.coerceAtLeast(1)
        val relCenterX = visualCenter.x - metrics.boundsInRoot.left
        val relCenterY = visualCenter.y - metrics.boundsInRoot.top
        val topLeftX = relCenterX - (effSpanX * metrics.cellWidthPx) / 2f
        val topLeftY = relCenterY - (effSpanY * metrics.cellHeightPx) / 2f
        val targetCellX = (topLeftX / metrics.cellWidthPx).roundToInt()
        val targetCellY = (topLeftY / metrics.cellHeightPx).roundToInt()
        return HomeGridLayoutEngine.evaluateDropTarget(
            draggedItem = draggedItem,
            targetPageId = targetPageId,
            targetPageItems = pageItems,
            targetCellX = targetCellX,
            targetCellY = targetCellY,
            columns = metrics.columns,
            maxRows = metrics.rows,
            isInMergeCenterZone = false,
        )
    }

    fun handleDirectDragStart(
        item: HomeGridItemUi,
        startRootPos: Offset,
        currentRootPos: Offset,
        itemBoundsInRoot: Rect,
        startedFromMoveMode: Boolean,
    ) {
        onDismissMenusForDrag()
        transientCollisionPreview = null
        activeGridDrag = ActiveGridDragState(
            item = item,
            startRootPosition = startRootPos,
            currentRootPosition = currentRootPos,
            itemBoundsInRoot = itemBoundsInRoot,
            startedFromMoveMode = startedFromMoveMode,
        )
    }

    fun handleDirectDragMove(currentRootPos: Offset) {
        val current = activeGridDrag ?: return
        activeGridDrag = current.copy(currentRootPosition = currentRootPos)
    }

    fun handleDirectDragCancel() {
        try {
            // Ensure drag cancellation always exits cleanly.
        } finally {
            activeGridDrag = null
            armedGridItemId = null
            activeEdgeGlowZone = 0
            lastHapticSnapKey = null
            lastMergeHapticTargetKey = null
            activePagerSettleCallback?.invoke()
        }
    }

    fun commitGridDragEnd(targetPageId: String?) {
        val drag = activeGridDrag ?: run {
            activePagerSettleCallback?.invoke()
            return
        }
        val preview = try {
            targetPageId?.let { computeGridDropPreview(drag, it) }
        } finally {
            activeGridDrag = null
            armedGridItemId = null
            activeEdgeGlowZone = 0
            lastHapticSnapKey = null
            lastMergeHapticTargetKey = null
            activePagerSettleCallback?.invoke()
        }
        if (preview == null) return

        when (preview.status) {
            GridDropStatus.VALID_OPEN -> {
                val changed = preview.pageId != drag.item.pageId ||
                    preview.cellX != drag.item.cellX ||
                    preview.cellY != drag.item.cellY
                if (changed) {
                    onMoveHomeGridItem(drag.item.id, preview.pageId, preview.cellX, preview.cellY)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    moveDonePillNonce++
                }
                if (drag.startedFromMoveMode) {
                    onFinishMoveGridItem()
                }
            }

            GridDropStatus.VALID_SWAP -> {
                val swapId = preview.swapTargetItemId
                if (swapId != null) {
                    onSwapHomeGridItems(drag.item.id, swapId)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    moveDonePillNonce++
                }
                if (drag.startedFromMoveMode) {
                    onFinishMoveGridItem()
                }
            }

            GridDropStatus.VALID_MERGE -> {
                val mergeTargetId = preview.mergeTargetItemId
                if (mergeTargetId != null) {
                    onMergeHomeGridItems(drag.item.id, mergeTargetId)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    moveDonePillNonce++
                }
                if (drag.startedFromMoveMode) {
                    onFinishMoveGridItem()
                }
            }

            GridDropStatus.COLLISION -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                transientCollisionPreview = preview
            }
        }
    }

    fun handleMoveModeTapCell(targetPageId: String, tapCellX: Int, tapCellY: Int) {
        val moving = uiState.movingGridItem ?: return
        val metrics = gridMetricsByPage[targetPageId] ?: return
        val pageItems = uiState.activeHomeGridItems.filter { it.pageId == targetPageId }
        val preview = HomeGridLayoutEngine.resolveTapTargetCell(
            draggedItem = moving,
            targetPageId = targetPageId,
            targetPageItems = pageItems,
            tapCellX = tapCellX,
            tapCellY = tapCellY,
            columns = metrics.columns,
            maxRows = metrics.rows,
        )
        when (preview.status) {
            GridDropStatus.VALID_OPEN -> {
                onMoveHomeGridItem(moving.id, preview.pageId, preview.cellX, preview.cellY)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                moveDonePillNonce++
                onFinishMoveGridItem()
            }

            GridDropStatus.VALID_SWAP -> {
                val swapId = preview.swapTargetItemId
                if (swapId != null) {
                    onSwapHomeGridItems(moving.id, swapId)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    moveDonePillNonce++
                }
                onFinishMoveGridItem()
            }

            GridDropStatus.VALID_MERGE -> {
                val mergeTargetId = preview.mergeTargetItemId
                if (mergeTargetId != null) {
                    onMergeHomeGridItems(moving.id, mergeTargetId)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    moveDonePillNonce++
                }
                onFinishMoveGridItem()
            }

            GridDropStatus.COLLISION -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                transientCollisionPreview = preview
            }
        }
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

    val currentOnFolderExtractDragMove by rememberUpdatedState(::handleFolderExtractDragMove)
    val currentOnFolderExtractDragEnd by rememberUpdatedState(::commitFolderExtractDragEnd)
    val currentOnFolderExtractDragCancel by rememberUpdatedState(::handleFolderExtractDragCancel)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootCoords = coords
                rootBoundsInRoot = coords.boundsInRoot()
            }
            .background(scrimBrush)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val drag = liveFolderExtractDragRef[0] ?: continue
                        val change = event.changes.firstOrNull { it.id == drag.pointerId }
                        if (change == null) {
                            if (event.changes.none { it.pressed }) {
                                currentOnFolderExtractDragCancel()
                            }
                            continue
                        }
                        val rootPos = rootCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                            ?: change.position
                        if (!change.pressed) {
                            if (change.isConsumed) {
                                currentOnFolderExtractDragCancel()
                            } else {
                                change.consume()
                                currentOnFolderExtractDragEnd(rootPos)
                            }
                        } else {
                            change.consume()
                            currentOnFolderExtractDragMove(rootPos)
                        }
                    }
                }
            }
            .swipeDownNotificationGesture(enabled = !isGlobalGestureBlocked, onTrigger = onExpandNotificationShade)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        if (!currentIsGlobalGestureBlocked) {
                            currentOnOpenSettings()
                        }
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
                )
                .imePadding(),
        ) {
        when (windowSizeClass.widthSizeClass) {
            WindowWidthSizeClass.Expanded -> {
                val expandedHomePageIndex = widgetHubPages
                    .indexOfFirst { it.pageId == activeTheme.homePageId }
                    .takeIf { it >= 0 }
                    ?: widgetHubPages.indexOfFirst { it.pageId == primaryHubPageId }
                        .takeIf { it >= 0 }
                    ?: 0
                val safeInitialExpandedIndex = if (widgetHubPages.isNotEmpty()) {
                    expandedHomePageIndex.coerceIn(0, widgetHubPages.lastIndex)
                } else {
                    0
                }
                val pagerState = rememberPagerState(
                    initialPage = safeInitialExpandedIndex,
                    pageCount = { widgetHubPages.size },
                )
                val currentExpandedHubPages by rememberUpdatedState(widgetHubPages)
                val currentExpandedHomePageIndex by rememberUpdatedState(expandedHomePageIndex)
                val pagerAutoScrollController = remember(pagerState, coroutineScope) {
                    PagerDragAutoScrollController(
                        pagerState = pagerState,
                        coroutineScope = coroutineScope,
                        pageCountProvider = { currentExpandedHubPages.size },
                    )
                }
                SideEffect {
                    activePagerSettleCallback = { pagerAutoScrollController.settleAfterDragRelease() }
                    activeHubPageIdProvider = {
                        val livePages = currentExpandedHubPages
                        val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                            .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                        livePages.getOrNull(resolvedIdx)?.pageId
                    }
                }
                var wasExpandedGestureBlocked by remember { mutableStateOf(isGlobalGestureBlocked) }
                LaunchedEffect(isGlobalGestureBlocked) {
                    if (wasExpandedGestureBlocked && !isGlobalGestureBlocked) {
                        pagerAutoScrollController.settleAfterDragRelease()
                    }
                    wasExpandedGestureBlocked = isGlobalGestureBlocked
                }
                var hasAppliedInitialHomePage by rememberSaveable { mutableStateOf(false) }
                var lastHandledExpandedResetNonce by rememberSaveable { mutableIntStateOf(uiState.homeResetNonce) }
                val activeHubPage = widgetHubPages.getOrNull(
                    pagerState.currentPage.coerceIn(0, (widgetHubPages.size - 1).coerceAtLeast(0)),
                )
                LaunchedEffect(activeHubPage?.pageId) {
                    activeVisibleHubPageId = activeHubPage?.pageId
                }
                val hoveredDropCell = when {
                    isExternalDragActive && activeHubPage != null -> computeDropCell(activeHubPage.pageId, dragRootPosition)
                    isFolderExtractOutside && activeHubPage != null -> {
                        activeFolderExtractDrag?.let { drag ->
                            computeDropCell(activeHubPage.pageId, drag.currentRootPosition)?.takeUnless { cell ->
                                val source = uiState.activeHomeGridItems.firstOrNull { it.id == drag.folderGridItemId }
                                source != null &&
                                    source.pageId == activeHubPage.pageId &&
                                    source.cellX == cell.first &&
                                    source.cellY == cell.second
                            }
                        }
                    }
                    else -> null
                }
                val hoveredHomeMergeTargetItem = when {
                    isExternalDragActive && activeHubPage != null && draggedApp != null -> {
                        findExternalMergeTargetAtPoints(
                            pageId = activeHubPage.pageId,
                            points = listOf(dragRootPosition),
                            draggedAppKey = draggedApp!!.appKey,
                            innerZoneFraction = 0.70f,
                        )
                    }
                    isFolderExtractOutside && activeHubPage != null -> {
                        activeFolderExtractDrag?.let { drag ->
                            findExternalMergeTargetAtPoints(
                                pageId = activeHubPage.pageId,
                                points = listOf(drag.currentRootPosition),
                                draggedAppKey = drag.app.appKey,
                                excludeItemId = drag.folderGridItemId,
                                innerZoneFraction = 0.70f,
                            )
                        }
                    }
                    else -> null
                }
                val isHoveringQuickFolderDrop = isExternalDragActive && isPointInQuickFolderDrop(dragRootPosition)
                val hoveredDrawerFolderId = if (isExternalDragActive && !isHoveringQuickFolderDrop) {
                    findHoveredDrawerFolderId(draggedApp, dragRootPosition)
                } else {
                    null
                }
                val expandedHoverTargetKey = when {
                    !isExternalDragActive -> null
                    isHoveringQuickFolderDrop -> "quick"
                    hoveredDrawerFolderId != null -> "drawer:$hoveredDrawerFolderId"
                    hoveredHomeMergeTargetItem != null -> "home:${hoveredHomeMergeTargetItem.id}"
                    else -> null
                }
                val expandedHoverLabel = when {
                    !isExternalDragActive -> null
                    isHoveringQuickFolderDrop -> "Move to Folder"
                    hoveredDrawerFolderId != null -> uiState.drawerFolders.firstOrNull { it.folderId == hoveredDrawerFolderId }?.name
                    hoveredHomeMergeTargetItem != null -> hoveredHomeMergeTargetItem.homeFolder?.name ?: "New Folder"
                    else -> null
                }
                val expandedExtractHoverKey = if (isFolderExtractOutside && hoveredHomeMergeTargetItem != null) {
                    "extract:${hoveredHomeMergeTargetItem.id}"
                } else {
                    null
                }
                val expandedExtractHoverLabel = if (isFolderExtractOutside && hoveredHomeMergeTargetItem != null) {
                    hoveredHomeMergeTargetItem.homeFolder?.name ?: "New Folder"
                } else {
                    null
                }
                LaunchedEffect(expandedHoverTargetKey, expandedHoverLabel) {
                    if (expandedHoverTargetKey != null && expandedHoverTargetKey != lastExternalHoverTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastExternalHoverTargetKey = expandedHoverTargetKey
                    externalHoverLabel = expandedHoverLabel
                }
                LaunchedEffect(expandedExtractHoverKey, expandedExtractHoverLabel) {
                    if (expandedExtractHoverKey != null && expandedExtractHoverKey != lastExtractHoverTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastExtractHoverTargetKey = expandedExtractHoverKey
                    extractHoverLabel = expandedExtractHoverLabel
                }
                val currentDropPreview = activeGridDrag?.let { drag ->
                    activeHubPage?.let { computeGridDropPreview(drag, it.pageId) }
                } ?: transientCollisionPreview
                val expandedMergeTargetKey = if (
                    activeGridDrag != null &&
                    currentDropPreview?.status == GridDropStatus.VALID_MERGE &&
                    currentDropPreview.mergeTargetItemId != null
                ) {
                    currentDropPreview.pageId to currentDropPreview.mergeTargetItemId
                } else {
                    null
                }
                LaunchedEffect(expandedMergeTargetKey) {
                    if (expandedMergeTargetKey != null && expandedMergeTargetKey != lastMergeHapticTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastMergeHapticTargetKey = expandedMergeTargetKey
                }

                LaunchedEffect(
                    currentDropPreview?.pageId,
                    currentDropPreview?.cellX,
                    currentDropPreview?.cellY,
                    currentDropPreview?.status,
                    activeGridDrag != null,
                ) {
                    if (activeGridDrag != null && currentDropPreview != null) {
                        val key = Triple(currentDropPreview.pageId, currentDropPreview.cellX, currentDropPreview.cellY)
                        if (lastHapticSnapKey != null &&
                            lastHapticSnapKey != key &&
                            currentDropPreview.status != GridDropStatus.VALID_MERGE
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        lastHapticSnapKey = key
                    }
                }

                // Discrete edge-dwell paging for dragging grid items, extracted folder apps, or App List apps across WIDGET_HUB pages (Expanded)
                val expandedExtractDragOutside = activeFolderExtractDrag?.takeIf { it.hasLeftFolderCard }
                val expandedEdgeZone = run {
                    val drag = activeGridDrag
                    when {
                        drag != null && widgetHubPages.size > 1 -> {
                            when {
                                pagerBoundsInRoot.width > 0f && drag.currentRootPosition.x <= pagerBoundsInRoot.left + edgeDwellPx -> -1
                                pagerBoundsInRoot.width > 0f && drag.currentRootPosition.x >= pagerBoundsInRoot.right - edgeDwellPx -> 1
                                else -> 0
                            }
                        }

                        expandedExtractDragOutside != null && widgetHubPages.size > 1 -> {
                            val pos = expandedExtractDragOutside.currentRootPosition
                            when {
                                pagerBoundsInRoot.width > 0f && pos.x <= pagerBoundsInRoot.left + edgeDwellPx -> -1
                                pagerBoundsInRoot.width > 0f && pos.x >= pagerBoundsInRoot.right - edgeDwellPx -> 1
                                else -> 0
                            }
                        }

                        isExternalDragActive && widgetHubPages.size > 1 -> {
                            val pos = dragRootPosition
                            when {
                                pagerBoundsInRoot.width > 0f && pos.x <= pagerBoundsInRoot.left + edgeDwellPx -> -1
                                pagerBoundsInRoot.width > 0f &&
                                    pos.x in (pagerBoundsInRoot.right - edgeDwellPx)..pagerBoundsInRoot.right -> 1
                                else -> 0
                            }
                        }

                        else -> 0
                    }
                }
                LaunchedEffect(
                    activeGridDrag != null,
                    expandedExtractDragOutside != null,
                    isExternalDragActive,
                    expandedEdgeZone,
                    pagerAutoScrollController.isAutoScrollingPage,
                ) {
                    val isDraggingAny = activeGridDrag != null || expandedExtractDragOutside != null || isExternalDragActive
                    if (!isDraggingAny || expandedEdgeZone == 0 || pagerAutoScrollController.isAutoScrollingPage) {
                        activeEdgeGlowZone = 0
                        activeExternalEdgeZone = 0
                        return@LaunchedEffect
                    }
                    val livePages = currentExpandedHubPages
                    val targetIdx = findAdjacentHubIndex(
                        pages = livePages,
                        currentPageIndex = pagerState.currentPage,
                        direction = expandedEdgeZone,
                    )
                    if (targetIdx == null) {
                        activeEdgeGlowZone = 0
                        activeExternalEdgeZone = 0
                        return@LaunchedEffect
                    }
                    if (activeGridDrag != null || expandedExtractDragOutside != null) {
                        activeEdgeGlowZone = expandedEdgeZone
                    } else {
                        activeExternalEdgeZone = expandedEdgeZone
                    }
                    val dwellMs = maxOf(500L, pagerAutoScrollController.remainingCooldownMs())
                    delay(dwellMs)
                    if (activeGridDrag != null || activeFolderExtractDrag?.hasLeftFolderCard == true || draggedApp != null) {
                        val refreshedTargetIdx = findAdjacentHubIndex(
                            pages = currentExpandedHubPages,
                            currentPageIndex = pagerState.currentPage,
                            direction = expandedEdgeZone,
                        ) ?: return@LaunchedEffect
                        pagerAutoScrollController.requestAutoScrollToPage(refreshedTargetIdx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }

                LaunchedEffect(widgetHubPages.size) {
                    if (widgetHubPages.isNotEmpty() && pagerState.currentPage >= widgetHubPages.size) {
                        pagerState.scrollToPage((widgetHubPages.size - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.isThemeLoaded, expandedHomePageIndex, widgetHubPages.size) {
                    if (uiState.isThemeLoaded && !hasAppliedInitialHomePage) {
                        hasAppliedInitialHomePage = true
                        if (widgetHubPages.isNotEmpty() && pagerState.currentPage != expandedHomePageIndex) {
                            pagerAutoScrollController.safeAnimateScrollToPage(expandedHomePageIndex)
                        }
                    }
                }

                LaunchedEffect(uiState.homeResetNonce) {
                    if (uiState.homeResetNonce > lastHandledExpandedResetNonce) {
                        lastHandledExpandedResetNonce = uiState.homeResetNonce
                        val targetIdx = currentExpandedHomePageIndex
                        if (currentExpandedHubPages.isNotEmpty() && pagerState.currentPage != targetIdx) {
                            pagerAutoScrollController.safeAnimateScrollToPage(targetIdx)
                        }
                    }
                }

                BackHandler(enabled = true) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    when {
                        activeFolderExtractDrag != null -> {
                            activeFolderExtractDrag = null
                            pagerAutoScrollController.settleAfterDragRelease()
                        }
                        openHomeFolderItem != null -> closeHomeFolder()
                        activeGridDrag != null -> handleDirectDragCancel()
                        armedGridItemId != null -> armedGridItemId = null
                        uiState.movingGridItemId != null -> onFinishMoveGridItem()
                        uiState.resizingGridItemId != null -> onFinishResizeGridItem()
                        uiState.isSearching -> onClearSearch()
                        widgetHubPages.isNotEmpty() &&
                            (pagerState.currentPage != expandedHomePageIndex || pagerState.targetPage != expandedHomePageIndex) -> {
                            coroutineScope.launch { pagerAutoScrollController.safeAnimateScrollToPage(expandedHomePageIndex) }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (widgetHubPages.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight(),
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                key = { pageIndex -> widgetHubPages.getOrNull(pageIndex)?.pageId ?: "hub_$pageIndex" },
                                userScrollEnabled = !isGlobalGestureBlocked,
                                beyondViewportPageCount = if (isGridDragOrMoveActive) {
                                    maxOf(1, widgetHubPages.size)
                                } else {
                                    1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        pagerBoundsInRoot = coords.boundsInRoot()
                                    },
                            ) { pageIndex ->
                                val page = widgetHubPages.getOrNull(pageIndex) ?: return@HorizontalPager
                                val pageItems = uiState.activeHomeGridItems.filter {
                                    it.pageId == page.pageId
                                }
                                val isActiveHub = activeHubPage?.pageId == page.pageId
                                if (page.pageId == primaryHubPageId) {
                                    HomeHubPage(
                                        pageId = page.pageId,
                                        promoOffenders = uiState.promoOffenders,
                                        gridItems = pageItems,
                                        appPolicies = uiState.appPolicies,
                                        widgetHost = widgetHost,
                                        activeTheme = activeTheme,
                                        activeHeaderFontFamily = uiState.activeHeaderFontFamily,
                                        isWideLayout = true,
                                        resizingGridItemId = uiState.resizingGridItemId,
                                        movingGridItem = uiState.movingGridItem,
                                        activeGridDrag = activeGridDrag,
                                        armedGridItemId = armedGridItemId,
                                        dropPreview = if (isActiveHub) currentDropPreview else null,
                                        confirmedMergeTargetId = if (isActiveHub && expandedMergeTargetKey?.first == page.pageId) {
                                            expandedMergeTargetKey.second
                                        } else {
                                            null
                                        },
                                        customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                                        customIconForegroundArgb = uiState.customIconForegroundArgb,
                                        isActiveHubPage = isActiveHub,
                                        hoveredDropCell = if (isActiveHub) hoveredDropCell else null,
                                        isDraggingExternalApp = isExternalDragActive || isFolderExtractOutside,
                                        externalHoveredFolderId = if (isActiveHub) hoveredHomeMergeTargetItem?.id else null,
                                        onGridMetricsChanged = { metrics ->
                                            gridMetricsByPage[metrics.pageId] = metrics
                                        },
                                        onGridMetricsRemoved = { removedPageId ->
                                            gridMetricsByPage.remove(removedPageId)
                                        },
                                        onGridItemBoundsChanged = ::updateHomeGridItemBounds,
                                        onGridItemIconBoundsChanged = ::updateHomeGridItemIconBounds,
                                        onGridItemBoundsRemoved = { itemId ->
                                            homeGridItemBoundsById.remove(itemId)
                                        },
                                        onItemLongPressArmedChanged = { armedGridItemId = it },
                                        onLaunchApp = onLaunchApp,
                                        onOpenHomeFolder = ::openHomeFolderFromBounds,
                                        onOpenAppGridContextMenu = { item, app ->
                                            onOpenAppContextMenu(app, item.id, item.pageId, false, null)
                                        },
                                        onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                        onOpenFolderContextMenu = { item -> onOpenFolderContextMenu(item.id) },
                                        onDirectDragStart = ::handleDirectDragStart,
                                        onDirectDragMove = ::handleDirectDragMove,
                                        onDirectDragEnd = {
                                            val livePages = currentExpandedHubPages
                                            val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                                .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                            val targetId = livePages.getOrNull(resolvedIdx)?.pageId ?: activeHubPage?.pageId
                                            commitGridDragEnd(targetId)
                                        },
                                        onDirectDragCancel = ::handleDirectDragCancel,
                                        onMoveModeTapCell = { cx, cy -> handleMoveModeTapCell(page.pageId, cx, cy) },
                                        onResizeItem = onResizeHomeGridItem,
                                        onFinishResize = onFinishResizeGridItem,
                                        onEmptySpaceLongPress = { openHomeSpaceMenu(page.pageId) },
                                        onDateClick = onDateClick,
                                        onClockClick = onClockClick,
                                        onBatteryClick = onBatteryClick,
                                        onSwipeDown = onExpandNotificationShade,
                                        onTurnOffPromoChannel = onTurnOffPromoChannel,
                                        onKeepPromoChannel = onKeepPromoChannel,
                                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                    )
                                } else {
                                    WidgetCanvasPage(
                                        page = page,
                                        gridItems = pageItems,
                                        activeTheme = activeTheme,
                                        appPolicies = uiState.appPolicies,
                                        widgetHost = widgetHost,
                                        isWideLayout = true,
                                        resizingGridItemId = uiState.resizingGridItemId,
                                        movingGridItem = uiState.movingGridItem,
                                        activeGridDrag = activeGridDrag,
                                        armedGridItemId = armedGridItemId,
                                        dropPreview = if (isActiveHub) currentDropPreview else null,
                                        confirmedMergeTargetId = if (isActiveHub && expandedMergeTargetKey?.first == page.pageId) {
                                            expandedMergeTargetKey.second
                                        } else {
                                            null
                                        },
                                        customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                                        customIconForegroundArgb = uiState.customIconForegroundArgb,
                                        isActiveHubPage = isActiveHub,
                                        hoveredDropCell = if (isActiveHub) hoveredDropCell else null,
                                        isDraggingExternalApp = isExternalDragActive || isFolderExtractOutside,
                                        externalHoveredFolderId = if (isActiveHub) hoveredHomeMergeTargetItem?.id else null,
                                        onGridMetricsChanged = { metrics ->
                                            gridMetricsByPage[metrics.pageId] = metrics
                                        },
                                        onGridMetricsRemoved = { removedPageId ->
                                            gridMetricsByPage.remove(removedPageId)
                                        },
                                        onGridItemBoundsChanged = ::updateHomeGridItemBounds,
                                        onGridItemIconBoundsChanged = ::updateHomeGridItemIconBounds,
                                        onGridItemBoundsRemoved = { itemId ->
                                            homeGridItemBoundsById.remove(itemId)
                                        },
                                        onItemLongPressArmedChanged = { armedGridItemId = it },
                                        onLaunchApp = onLaunchApp,
                                        onOpenHomeFolder = ::openHomeFolderFromBounds,
                                        onOpenAppGridContextMenu = { item, app ->
                                            onOpenAppContextMenu(app, item.id, item.pageId, false, null)
                                        },
                                        onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                        onOpenFolderContextMenu = { item -> onOpenFolderContextMenu(item.id) },
                                        onDirectDragStart = ::handleDirectDragStart,
                                        onDirectDragMove = ::handleDirectDragMove,
                                        onDirectDragEnd = {
                                            val livePages = currentExpandedHubPages
                                            val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                                .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                            val targetId = livePages.getOrNull(resolvedIdx)?.pageId ?: activeHubPage?.pageId
                                            commitGridDragEnd(targetId)
                                        },
                                        onDirectDragCancel = ::handleDirectDragCancel,
                                        onMoveModeTapCell = { cx, cy -> handleMoveModeTapCell(page.pageId, cx, cy) },
                                        onResizeItem = onResizeHomeGridItem,
                                        onFinishResize = onFinishResizeGridItem,
                                        onEmptySpaceLongPress = { openHomeSpaceMenu(page.pageId) },
                                        onSwipeDown = onExpandNotificationShade,
                                        resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                    )
                                }
                            }

                            val showExpandedDock = activeTheme.dockConfig.isEnabled && uiState.dockApps.isNotEmpty()
                            if (widgetHubPages.size > 1) {
                                PagerIndicatorBar(
                                    pageCount = widgetHubPages.size,
                                    currentPage = pagerState.currentPage,
                                    appListPageIndex = null,
                                    applyNavigationBarsPadding = !showExpandedDock,
                                    swipeDownEnabled = !isGlobalGestureBlocked,
                                    onSelectPage = { target ->
                                        coroutineScope.launch { pagerAutoScrollController.safeAnimateScrollToPage(target) }
                                    },
                                    onSwipeDown = onExpandNotificationShade,
                                )
                            }

                            AnimatedVisibility(
                                visible = showExpandedDock,
                                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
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
                                        iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
                                        isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                        applyNavigationBarsPadding = true,
                                    )
                                }
                            }
                            if (!showExpandedDock && widgetHubPages.size <= 1) {
                                Spacer(
                                    modifier = Modifier.windowInsetsPadding(
                                        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
                                    ),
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
                    }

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
                            try {
                                val app = draggedApp
                                val livePages = currentExpandedHubPages
                                val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                    .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                val targetPageId = livePages.getOrNull(resolvedIdx)?.pageId ?: activeHubPage?.pageId
                                val releaseQuickFolder = app != null && isPointInQuickFolderDrop(dragRootPosition)
                                val releaseDrawerFolderId = if (app != null && !releaseQuickFolder) {
                                    findHoveredDrawerFolderId(app, dragRootPosition)
                                } else {
                                    null
                                }
                                val releaseMergeTarget = if (app != null && targetPageId != null && !releaseQuickFolder && releaseDrawerFolderId == null) {
                                    findExternalMergeTargetAtPoints(
                                        pageId = targetPageId,
                                        points = listOf(dragRootPosition),
                                        draggedAppKey = app.appKey,
                                        innerZoneFraction = 0.70f,
                                    )
                                } else {
                                    null
                                }
                                val dropCell = if (app != null && targetPageId != null) {
                                    computeDropCell(targetPageId, dragRootPosition)
                                } else {
                                    null
                                }
                                when {
                                    app == null -> Unit
                                    releaseQuickFolder -> appForQuickFolderSheet = app
                                    releaseDrawerFolderId != null -> {
                                        onMoveAppToFolder(app, releaseDrawerFolderId)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    releaseMergeTarget?.homeFolder != null -> {
                                        onAddAppToHomeFolder(app, releaseMergeTarget.homeFolder.folderId)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    releaseMergeTarget != null -> {
                                        onMergeExternalAppWithHomeGridItem(app, releaseMergeTarget.id)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    targetPageId != null && dropCell != null -> {
                                        onAddAppToHomePage(app, targetPageId, dropCell.first, dropCell.second)
                                    }
                                }
                            } finally {
                                draggedApp = null
                                activeExternalEdgeZone = 0
                                pagerAutoScrollController.settleAfterDragRelease()
                            }
                        },
                        onAppDragCancel = {
                            try {
                                // Ensure external drag cancel always restores pager state.
                            } finally {
                                draggedApp = null
                                activeExternalEdgeZone = 0
                                pagerAutoScrollController.settleAfterDragRelease()
                            }
                        },
                        draggedApp = draggedApp,
                        hoveredDrawerFolderId = hoveredDrawerFolderId,
                        hasAnyFolders = hasAnyFolders,
                        isHoveringQuickFolderDrop = isHoveringQuickFolderDrop,
                        onDrawerFolderBoundsChanged = { folderId, bounds, coords ->
                            drawerFolderBoundsById[folderId] = TrackedRootBounds("app_list", bounds, coords)
                        },
                        onDrawerFolderBoundsRemoved = { folderId ->
                            drawerFolderBoundsById.remove(folderId)
                        },
                        onQuickFolderDropBoundsChanged = { bounds ->
                            quickFolderDropBounds = bounds
                        },
                        modifier = Modifier
                            .weight(if (widgetHubPages.isNotEmpty()) 0.44f else 1f)
                            .fillMaxHeight(),
                    )
                }
            }

            WindowWidthSizeClass.Compact,
            WindowWidthSizeClass.Medium,
            -> {
                val isMedium = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Medium
                val totalPages = pages.size
                val appListPageIndex = activeTheme.appListPageIndex
                val homePageIndex = activeTheme.homePageIndex
                val safeInitialCompactIndex = if (totalPages > 0) {
                    homePageIndex.coerceIn(0, totalPages - 1)
                } else {
                    0
                }
                val pagerState = rememberPagerState(
                    initialPage = safeInitialCompactIndex,
                    pageCount = { totalPages },
                )
                val currentCompactPages by rememberUpdatedState(pages)
                val currentCompactHomePageIndex by rememberUpdatedState(homePageIndex)
                val pagerAutoScrollController = remember(pagerState, coroutineScope) {
                    PagerDragAutoScrollController(
                        pagerState = pagerState,
                        coroutineScope = coroutineScope,
                        pageCountProvider = { currentCompactPages.size },
                    )
                }
                SideEffect {
                    activePagerSettleCallback = { pagerAutoScrollController.settleAfterDragRelease() }
                    activeHubPageIdProvider = {
                        val livePages = currentCompactPages
                        val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                            .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                        livePages.getOrNull(resolvedIdx)
                            ?.takeIf { it.pageType == LauncherPageType.WIDGET_HUB }
                            ?.pageId
                    }
                }
                var wasCompactGestureBlocked by remember { mutableStateOf(isGlobalGestureBlocked) }
                LaunchedEffect(isGlobalGestureBlocked) {
                    if (wasCompactGestureBlocked && !isGlobalGestureBlocked) {
                        pagerAutoScrollController.settleAfterDragRelease()
                    }
                    wasCompactGestureBlocked = isGlobalGestureBlocked
                }
                var hasAppliedInitialHomePage by rememberSaveable { mutableStateOf(false) }
                var lastHandledCompactResetNonce by rememberSaveable { mutableIntStateOf(uiState.homeResetNonce) }

                val currentPage = pages.getOrNull(pagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)))
                val hoveredDropCell = when {
                    isExternalDragActive &&
                        currentPage != null &&
                        currentPage.pageType == LauncherPageType.WIDGET_HUB -> {
                        computeDropCell(currentPage.pageId, dragRootPosition)
                    }
                    isFolderExtractOutside &&
                        currentPage != null &&
                        currentPage.pageType == LauncherPageType.WIDGET_HUB -> {
                        activeFolderExtractDrag?.let { drag ->
                            computeDropCell(currentPage.pageId, drag.currentRootPosition)?.takeUnless { cell ->
                                val source = uiState.activeHomeGridItems.firstOrNull { it.id == drag.folderGridItemId }
                                source != null &&
                                    source.pageId == currentPage.pageId &&
                                    source.cellX == cell.first &&
                                    source.cellY == cell.second
                            }
                        }
                    }
                    else -> null
                }
                val currentHubPage = currentPage?.takeIf { it.pageType == LauncherPageType.WIDGET_HUB }
                val isOnAppListPage = currentPage?.pageType == LauncherPageType.APP_LIST
                LaunchedEffect(currentHubPage?.pageId) {
                    activeVisibleHubPageId = currentHubPage?.pageId
                }
                val hoveredHomeMergeTargetItem = when {
                    isExternalDragActive && currentHubPage != null && draggedApp != null -> {
                        findExternalMergeTargetAtPoints(
                            pageId = currentHubPage.pageId,
                            points = listOf(dragRootPosition),
                            draggedAppKey = draggedApp!!.appKey,
                            innerZoneFraction = 0.70f,
                        )
                    }
                    isFolderExtractOutside && currentHubPage != null -> {
                        activeFolderExtractDrag?.let { drag ->
                            findExternalMergeTargetAtPoints(
                                pageId = currentHubPage.pageId,
                                points = listOf(drag.currentRootPosition),
                                draggedAppKey = drag.app.appKey,
                                excludeItemId = drag.folderGridItemId,
                                innerZoneFraction = 0.70f,
                            )
                        }
                    }
                    else -> null
                }
                val isHoveringQuickFolderDrop = isExternalDragActive && isOnAppListPage && isPointInQuickFolderDrop(dragRootPosition)
                val hoveredDrawerFolderId = if (isExternalDragActive && isOnAppListPage && !isHoveringQuickFolderDrop) {
                    findHoveredDrawerFolderId(draggedApp, dragRootPosition)
                } else {
                    null
                }
                val compactHoverTargetKey = when {
                    !isExternalDragActive -> null
                    isHoveringQuickFolderDrop -> "quick"
                    hoveredDrawerFolderId != null -> "drawer:$hoveredDrawerFolderId"
                    hoveredHomeMergeTargetItem != null -> "home:${hoveredHomeMergeTargetItem.id}"
                    else -> null
                }
                val compactHoverLabel = when {
                    !isExternalDragActive -> null
                    isHoveringQuickFolderDrop -> "Move to Folder"
                    hoveredDrawerFolderId != null -> uiState.drawerFolders.firstOrNull { it.folderId == hoveredDrawerFolderId }?.name
                    hoveredHomeMergeTargetItem != null -> hoveredHomeMergeTargetItem.homeFolder?.name ?: "New Folder"
                    else -> null
                }
                val compactExtractHoverKey = if (isFolderExtractOutside && hoveredHomeMergeTargetItem != null) {
                    "extract:${hoveredHomeMergeTargetItem.id}"
                } else {
                    null
                }
                val compactExtractHoverLabel = if (isFolderExtractOutside && hoveredHomeMergeTargetItem != null) {
                    hoveredHomeMergeTargetItem.homeFolder?.name ?: "New Folder"
                } else {
                    null
                }
                LaunchedEffect(compactHoverTargetKey, compactHoverLabel) {
                    if (compactHoverTargetKey != null && compactHoverTargetKey != lastExternalHoverTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastExternalHoverTargetKey = compactHoverTargetKey
                    externalHoverLabel = compactHoverLabel
                }
                LaunchedEffect(compactExtractHoverKey, compactExtractHoverLabel) {
                    if (compactExtractHoverKey != null && compactExtractHoverKey != lastExtractHoverTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastExtractHoverTargetKey = compactExtractHoverKey
                    extractHoverLabel = compactExtractHoverLabel
                }
                val currentDropPreview = activeGridDrag?.let { drag ->
                    currentHubPage?.let { computeGridDropPreview(drag, it.pageId) }
                } ?: transientCollisionPreview
                val compactMergeTargetKey = if (
                    activeGridDrag != null &&
                    currentDropPreview?.status == GridDropStatus.VALID_MERGE &&
                    currentDropPreview.mergeTargetItemId != null
                ) {
                    currentDropPreview.pageId to currentDropPreview.mergeTargetItemId
                } else {
                    null
                }
                LaunchedEffect(compactMergeTargetKey) {
                    if (compactMergeTargetKey != null && compactMergeTargetKey != lastMergeHapticTargetKey) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastMergeHapticTargetKey = compactMergeTargetKey
                }

                LaunchedEffect(
                    currentDropPreview?.pageId,
                    currentDropPreview?.cellX,
                    currentDropPreview?.cellY,
                    currentDropPreview?.status,
                    activeGridDrag != null,
                ) {
                    if (activeGridDrag != null && currentDropPreview != null) {
                        val key = Triple(currentDropPreview.pageId, currentDropPreview.cellX, currentDropPreview.cellY)
                        if (lastHapticSnapKey != null &&
                            lastHapticSnapKey != key &&
                            currentDropPreview.status != GridDropStatus.VALID_MERGE
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        lastHapticSnapKey = key
                    }
                }

                // Discrete edge-dwell paging for dragging grid items or extracted folder apps across WIDGET_HUB pages (Compact/Medium)
                val compactExtractDragOutside = activeFolderExtractDrag?.takeIf { it.hasLeftFolderCard }
                val compactEdgeZone = if (pages.size > 1) {
                    val activePos = activeGridDrag?.currentRootPosition ?: compactExtractDragOutside?.currentRootPosition
                    activePos?.let { pos ->
                        when {
                            pagerBoundsInRoot.width > 0f && pos.x <= pagerBoundsInRoot.left + edgeDwellPx -> -1
                            pagerBoundsInRoot.width > 0f && pos.x >= pagerBoundsInRoot.right - edgeDwellPx -> 1
                            else -> 0
                        }
                    } ?: 0
                } else {
                    0
                }
                LaunchedEffect(
                    activeGridDrag != null,
                    compactExtractDragOutside != null,
                    compactEdgeZone,
                    pagerAutoScrollController.isAutoScrollingPage,
                ) {
                    if ((activeGridDrag == null && compactExtractDragOutside == null) ||
                        compactEdgeZone == 0 ||
                        pagerAutoScrollController.isAutoScrollingPage
                    ) {
                        activeEdgeGlowZone = 0
                        return@LaunchedEffect
                    }
                    val targetHubIdx = findAdjacentHubIndex(
                        pages = currentCompactPages,
                        currentPageIndex = pagerState.currentPage,
                        direction = compactEdgeZone,
                    )
                    if (targetHubIdx == null) {
                        activeEdgeGlowZone = 0
                        return@LaunchedEffect
                    }
                    activeEdgeGlowZone = compactEdgeZone
                    val dwellMs = maxOf(500L, pagerAutoScrollController.remainingCooldownMs())
                    delay(dwellMs)
                    if (activeGridDrag != null || activeFolderExtractDrag?.hasLeftFolderCard == true) {
                        val refreshedTargetIdx = findAdjacentHubIndex(
                            pages = currentCompactPages,
                            currentPageIndex = pagerState.currentPage,
                            direction = compactEdgeZone,
                        ) ?: return@LaunchedEffect
                        pagerAutoScrollController.requestAutoScrollToPage(refreshedTargetIdx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }

                // Discrete edge-dwell paging for dragging an app from App List onto Home pages / Home folders
                val externalEdgeZone = if (isExternalDragActive && pages.size > 1) {
                    val x = dragRootPosition.x
                    val leftEdge = if (pagerBoundsInRoot.width > 0f) pagerBoundsInRoot.left else 0f
                    val rightEdge = if (pagerBoundsInRoot.width > 0f) pagerBoundsInRoot.right else screenWidthPx
                    when {
                        x <= leftEdge + edgeHoverPx -> -1
                        x >= rightEdge - edgeHoverPx -> 1
                        else -> 0
                    }
                } else {
                    0
                }
                LaunchedEffect(
                    isExternalDragActive,
                    externalEdgeZone,
                    pagerAutoScrollController.isAutoScrollingPage,
                ) {
                    if (!isExternalDragActive || externalEdgeZone == 0 || pagerAutoScrollController.isAutoScrollingPage) {
                        activeExternalEdgeZone = 0
                        return@LaunchedEffect
                    }
                    val initialPages = currentCompactPages
                    val targetIdx = findAdjacentHubIndex(
                        pages = initialPages,
                        currentPageIndex = pagerState.currentPage,
                        direction = externalEdgeZone,
                        allowNonHubFallback = true,
                    )
                    if (targetIdx == null) {
                        activeExternalEdgeZone = 0
                        return@LaunchedEffect
                    }
                    activeExternalEdgeZone = externalEdgeZone
                    val baseDelayMs = if (initialPages.getOrNull(pagerState.currentPage)?.pageType == LauncherPageType.APP_LIST) {
                        320L
                    } else {
                        480L
                    }
                    val dwellMs = maxOf(baseDelayMs, pagerAutoScrollController.remainingCooldownMs())
                    delay(dwellMs)
                    if (draggedApp != null) {
                        val refreshedTargetIdx = findAdjacentHubIndex(
                            pages = currentCompactPages,
                            currentPageIndex = pagerState.currentPage,
                            direction = externalEdgeZone,
                            allowNonHubFallback = true,
                        ) ?: return@LaunchedEffect
                        pagerAutoScrollController.requestAutoScrollToPage(refreshedTargetIdx) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }

                LaunchedEffect(totalPages) {
                    if (totalPages > 0 && pagerState.currentPage >= totalPages) {
                        pagerState.scrollToPage((totalPages - 1).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(uiState.isThemeLoaded, homePageIndex, totalPages) {
                    if (uiState.isThemeLoaded && !hasAppliedInitialHomePage) {
                        hasAppliedInitialHomePage = true
                        if (totalPages > 0 && pagerState.currentPage != homePageIndex) {
                            pagerAutoScrollController.safeAnimateScrollToPage(homePageIndex)
                        }
                    }
                }

                LaunchedEffect(uiState.homeResetNonce) {
                    if (uiState.homeResetNonce > lastHandledCompactResetNonce) {
                        lastHandledCompactResetNonce = uiState.homeResetNonce
                        val targetIdx = currentCompactHomePageIndex
                        if (currentCompactPages.isNotEmpty() && pagerState.currentPage != targetIdx) {
                            pagerAutoScrollController.safeAnimateScrollToPage(targetIdx)
                        }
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
                        activeFolderExtractDrag != null -> {
                            activeFolderExtractDrag = null
                            pagerAutoScrollController.settleAfterDragRelease()
                        }
                        openHomeFolderItem != null -> closeHomeFolder()
                        activeGridDrag != null -> handleDirectDragCancel()
                        armedGridItemId != null -> armedGridItemId = null
                        uiState.movingGridItemId != null -> onFinishMoveGridItem()
                        uiState.resizingGridItemId != null -> onFinishResizeGridItem()
                        uiState.isSearching -> onClearSearch()
                        totalPages > 0 &&
                            (pagerState.currentPage != homePageIndex || pagerState.targetPage != homePageIndex) -> {
                            coroutineScope.launch { pagerAutoScrollController.safeAnimateScrollToPage(homePageIndex) }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        key = { pageIndex -> pages.getOrNull(pageIndex)?.pageId ?: "page_$pageIndex" },
                        userScrollEnabled = !isGlobalGestureBlocked,
                        beyondViewportPageCount = if (isGridDragOrMoveActive || isExternalDragActive) {
                            maxOf(1, pages.size)
                        } else {
                            1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                pagerBoundsInRoot = coords.boundsInRoot()
                            },
                    ) { pageIndex ->
                        val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
                        Box(
                            modifier = (if (isMedium) {
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp)
                            } else {
                                Modifier.fillMaxSize()
                            }).then(
                                if (page.pageType == LauncherPageType.WIDGET_HUB) {
                                    Modifier.pointerInput(page.pageId) {
                                        detectTapGestures(
                                            onLongPress = {
                                                if (!currentIsGlobalGestureBlocked) {
                                                    openHomeSpaceMenu(page.pageId)
                                                }
                                            },
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            ),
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

                            when (page.pageType) {
                                LauncherPageType.WIDGET_HUB -> {
                                    val pageItems = uiState.activeHomeGridItems.filter {
                                        it.pageId == page.pageId
                                    }
                                    val isCurrentHub = currentPage?.pageId == page.pageId
                                    if (page.pageId == primaryHubPageId) {
                                        HomeHubPage(
                                            pageId = page.pageId,
                                            promoOffenders = uiState.promoOffenders,
                                            gridItems = pageItems,
                                            appPolicies = uiState.appPolicies,
                                            widgetHost = widgetHost,
                                            activeTheme = activeTheme,
                                            activeHeaderFontFamily = uiState.activeHeaderFontFamily,
                                            isWideLayout = isMedium,
                                            resizingGridItemId = uiState.resizingGridItemId,
                                            movingGridItem = uiState.movingGridItem,
                                            activeGridDrag = activeGridDrag,
                                            armedGridItemId = armedGridItemId,
                                            dropPreview = if (isCurrentHub) currentDropPreview else null,
                                            confirmedMergeTargetId = if (isCurrentHub && compactMergeTargetKey?.first == page.pageId) {
                                                compactMergeTargetKey.second
                                            } else {
                                                null
                                            },
                                            customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                                            customIconForegroundArgb = uiState.customIconForegroundArgb,
                                            isActiveHubPage = isCurrentHub,
                                            hoveredDropCell = if (isCurrentHub) hoveredDropCell else null,
                                            isDraggingExternalApp = isExternalDragActive || isFolderExtractOutside,
                                            externalHoveredFolderId = if (isCurrentHub) hoveredHomeMergeTargetItem?.id else null,
                                            onGridMetricsChanged = { metrics ->
                                                gridMetricsByPage[metrics.pageId] = metrics
                                            },
                                            onGridMetricsRemoved = { removedPageId ->
                                                gridMetricsByPage.remove(removedPageId)
                                            },
                                            onGridItemBoundsChanged = ::updateHomeGridItemBounds,
                                            onGridItemIconBoundsChanged = ::updateHomeGridItemIconBounds,
                                            onGridItemBoundsRemoved = { itemId ->
                                                homeGridItemBoundsById.remove(itemId)
                                            },
                                            onItemLongPressArmedChanged = { armedGridItemId = it },
                                            onLaunchApp = onLaunchApp,
                                            onOpenHomeFolder = ::openHomeFolderFromBounds,
                                            onOpenAppGridContextMenu = { item, app ->
                                                onOpenAppContextMenu(app, item.id, item.pageId, false, null)
                                            },
                                            onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                            onOpenFolderContextMenu = { item -> onOpenFolderContextMenu(item.id) },
                                            onDirectDragStart = ::handleDirectDragStart,
                                            onDirectDragMove = ::handleDirectDragMove,
                                            onDirectDragEnd = {
                                                val livePages = currentCompactPages
                                                val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                                    .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                                val targetId = livePages.getOrNull(resolvedIdx)
                                                    ?.takeIf { it.pageType == LauncherPageType.WIDGET_HUB }
                                                    ?.pageId
                                                    ?: currentHubPage?.pageId
                                                commitGridDragEnd(targetId)
                                            },
                                            onDirectDragCancel = ::handleDirectDragCancel,
                                            onMoveModeTapCell = { cx, cy -> handleMoveModeTapCell(page.pageId, cx, cy) },
                                            onResizeItem = onResizeHomeGridItem,
                                            onFinishResize = onFinishResizeGridItem,
                                            onEmptySpaceLongPress = { openHomeSpaceMenu(page.pageId) },
                                            onDateClick = onDateClick,
                                            onClockClick = onClockClick,
                                            onBatteryClick = onBatteryClick,
                                            onSwipeDown = onExpandNotificationShade,
                                            onTurnOffPromoChannel = onTurnOffPromoChannel,
                                            onKeepPromoChannel = onKeepPromoChannel,
                                            resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                            modifier = pageModifier,
                                        )
                                    } else {
                                        WidgetCanvasPage(
                                            page = page,
                                            gridItems = pageItems,
                                            activeTheme = activeTheme,
                                            appPolicies = uiState.appPolicies,
                                            widgetHost = widgetHost,
                                            isWideLayout = isMedium,
                                            resizingGridItemId = uiState.resizingGridItemId,
                                            movingGridItem = uiState.movingGridItem,
                                            activeGridDrag = activeGridDrag,
                                            armedGridItemId = armedGridItemId,
                                            dropPreview = if (isCurrentHub) currentDropPreview else null,
                                            confirmedMergeTargetId = if (isCurrentHub && compactMergeTargetKey?.first == page.pageId) {
                                                compactMergeTargetKey.second
                                            } else {
                                                null
                                            },
                                            customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                                            customIconForegroundArgb = uiState.customIconForegroundArgb,
                                            isActiveHubPage = isCurrentHub,
                                            hoveredDropCell = if (isCurrentHub) hoveredDropCell else null,
                                            isDraggingExternalApp = isExternalDragActive || isFolderExtractOutside,
                                            externalHoveredFolderId = if (isCurrentHub) hoveredHomeMergeTargetItem?.id else null,
                                            onGridMetricsChanged = { metrics ->
                                                gridMetricsByPage[metrics.pageId] = metrics
                                            },
                                            onGridMetricsRemoved = { removedPageId ->
                                                gridMetricsByPage.remove(removedPageId)
                                            },
                                            onGridItemBoundsChanged = ::updateHomeGridItemBounds,
                                            onGridItemIconBoundsChanged = ::updateHomeGridItemIconBounds,
                                            onGridItemBoundsRemoved = { itemId ->
                                                homeGridItemBoundsById.remove(itemId)
                                            },
                                            onItemLongPressArmedChanged = { armedGridItemId = it },
                                            onLaunchApp = onLaunchApp,
                                            onOpenHomeFolder = ::openHomeFolderFromBounds,
                                            onOpenAppGridContextMenu = { item, app ->
                                                onOpenAppContextMenu(app, item.id, item.pageId, false, null)
                                            },
                                            onOpenWidgetContextMenu = { item -> onOpenWidgetContextMenu(item.id) },
                                            onOpenFolderContextMenu = { item -> onOpenFolderContextMenu(item.id) },
                                            onDirectDragStart = ::handleDirectDragStart,
                                            onDirectDragMove = ::handleDirectDragMove,
                                            onDirectDragEnd = {
                                                val livePages = currentCompactPages
                                                val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                                    .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                                val targetId = livePages.getOrNull(resolvedIdx)
                                                    ?.takeIf { it.pageType == LauncherPageType.WIDGET_HUB }
                                                    ?.pageId
                                                    ?: currentHubPage?.pageId
                                                commitGridDragEnd(targetId)
                                            },
                                            onDirectDragCancel = ::handleDirectDragCancel,
                                            onMoveModeTapCell = { cx, cy -> handleMoveModeTapCell(page.pageId, cx, cy) },
                                            onResizeItem = onResizeHomeGridItem,
                                            onFinishResize = onFinishResizeGridItem,
                                            onEmptySpaceLongPress = { openHomeSpaceMenu(page.pageId) },
                                            onSwipeDown = onExpandNotificationShade,
                                            resolveUsageBadge = uiState::restrictedUsageBadgeFor,
                                            modifier = pageModifier,
                                        )
                                    }
                                }

                                LauncherPageType.APP_LIST -> {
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
                                            if (widgetHubPages.isNotEmpty() || uiState.drawerFolders.isNotEmpty()) {
                                                draggedApp = app
                                                dragRootPosition = rootPos
                                            }
                                        },
                                        onAppDragMove = { rootPos ->
                                            dragRootPosition = rootPos
                                        },
                                        onAppDragEnd = {
                                            try {
                                                val app = draggedApp
                                                val livePages = currentCompactPages
                                                val resolvedIdx = (pagerAutoScrollController.activeTargetPageIndex ?: pagerState.currentPage)
                                                    .coerceIn(0, (livePages.size - 1).coerceAtLeast(0))
                                                val releasePage = livePages.getOrNull(resolvedIdx)
                                                val dropHubPage = releasePage?.takeIf { it.pageType == LauncherPageType.WIDGET_HUB }
                                                    ?: currentHubPage
                                                val isOnAppListAtRelease = releasePage?.pageType == LauncherPageType.APP_LIST
                                                when {
                                                    app == null -> Unit
                                                    isOnAppListAtRelease -> {
                                                        val releaseQuickFolder = isPointInQuickFolderDrop(dragRootPosition)
                                                        val releaseDrawerFolderId = if (!releaseQuickFolder) {
                                                            findHoveredDrawerFolderId(app, dragRootPosition)
                                                        } else {
                                                            null
                                                        }
                                                        when {
                                                            releaseQuickFolder -> appForQuickFolderSheet = app
                                                            releaseDrawerFolderId != null -> {
                                                                onMoveAppToFolder(app, releaseDrawerFolderId)
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                        }
                                                    }
                                                    dropHubPage != null -> {
                                                        val dropCell = computeDropCell(dropHubPage.pageId, dragRootPosition)
                                                        val releaseMergeTarget = findExternalMergeTargetAtPoints(
                                                            pageId = dropHubPage.pageId,
                                                            points = listOf(dragRootPosition),
                                                            draggedAppKey = app.appKey,
                                                            innerZoneFraction = 0.70f,
                                                        )
                                                        when {
                                                            releaseMergeTarget?.homeFolder != null -> {
                                                                onAddAppToHomeFolder(app, releaseMergeTarget.homeFolder.folderId)
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                            releaseMergeTarget != null -> {
                                                                onMergeExternalAppWithHomeGridItem(app, releaseMergeTarget.id)
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            }
                                                            dropCell != null -> {
                                                                onAddAppToHomePage(app, dropHubPage.pageId, dropCell.first, dropCell.second)
                                                            }
                                                            else -> {
                                                                onAddAppToHomePage(app, dropHubPage.pageId, null, null)
                                                            }
                                                        }
                                                    }
                                                }
                                            } finally {
                                                draggedApp = null
                                                activeExternalEdgeZone = 0
                                                pagerAutoScrollController.settleAfterDragRelease()
                                            }
                                        },
                                        onAppDragCancel = {
                                            try {
                                                // Ensure external drag cancel always restores pager state.
                                            } finally {
                                                draggedApp = null
                                                activeExternalEdgeZone = 0
                                                pagerAutoScrollController.settleAfterDragRelease()
                                            }
                                        },
                                        draggedApp = draggedApp,
                                        hoveredDrawerFolderId = hoveredDrawerFolderId,
                                        hasAnyFolders = hasAnyFolders,
                                        isHoveringQuickFolderDrop = isHoveringQuickFolderDrop,
                                        showDragToHomeEdgeHint = isOnAppListPage && widgetHubPages.isNotEmpty(),
                                        onDrawerFolderBoundsChanged = { folderId, bounds, coords ->
                                            drawerFolderBoundsById[folderId] = TrackedRootBounds("app_list", bounds, coords)
                                        },
                                        onDrawerFolderBoundsRemoved = { folderId ->
                                            drawerFolderBoundsById.remove(folderId)
                                        },
                                        onQuickFolderDropBoundsChanged = { bounds ->
                                            quickFolderDropBounds = bounds
                                        },
                                        modifier = pageModifier,
                                    )
                                }
                            }
                        }
                    }

                    val isOnWidgetHubPage = currentPage?.pageType == LauncherPageType.WIDGET_HUB
                    val showDock = isOnWidgetHubPage && activeTheme.dockConfig.isEnabled && uiState.dockApps.isNotEmpty()

                    PagerIndicatorBar(
                        pageCount = totalPages,
                        currentPage = pagerState.currentPage,
                        appListPageIndex = appListPageIndex,
                        applyNavigationBarsPadding = !showDock,
                        swipeDownEnabled = !isGlobalGestureBlocked,
                        onSelectPage = { target ->
                            coroutineScope.launch { pagerAutoScrollController.safeAnimateScrollToPage(target) }
                        },
                        onSwipeDown = onExpandNotificationShade,
                    )

                    AnimatedVisibility(
                        visible = showDock,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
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
                                        pagerAutoScrollController.safeAnimateScrollToPage(appListPageIndex)
                                    }
                                },
                                iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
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

        // Subtle edge glow while dwelling on left/right edge for cross-page dragging
        val effectiveEdgeGlowZone = when {
            (activeGridDrag != null || isFolderExtractOutside) && activeEdgeGlowZone != 0 -> activeEdgeGlowZone
            isExternalDragActive && activeExternalEdgeZone != 0 -> activeExternalEdgeZone
            else -> 0
        }
        if (effectiveEdgeGlowZone != 0) {
            val isLeft = effectiveEdgeGlowZone < 0
            Box(
                modifier = Modifier
                    .align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .width(24.dp)
                    .fillMaxHeight()
                    .zIndex(45f)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isLeft) {
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                                    Color.Transparent,
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                                )
                            },
                        ),
                    ),
            )
        }

        // End inset-padded content Box so overlays & drag ghosts align 1:1 with root coordinates
        }

        // Cross-page floating drag preview when dragging a HomeGridItem onto a different page
        activeGridDrag?.let { drag ->
            val currentPageId = activeVisibleHubPageId?.takeIf { id ->
                widgetHubPages.any { it.pageId == id }
            } ?: gridMetricsByPage.keys.firstOrNull { key ->
                val bounds = gridMetricsByPage[key]?.boundsInRoot ?: return@firstOrNull false
                bounds.contains(drag.currentRootPosition)
            }
            if (currentPageId != null && currentPageId != drag.item.pageId) {
                FloatingGridDragOverlay(
                    drag = drag,
                    iconStyle = activeTheme.iconStyle,
                    iconShape = activeTheme.customIconPack.iconShape,
                    isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                    customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                    customIconForegroundArgb = uiState.customIconForegroundArgb,
                    modifier = Modifier.zIndex(55f),
                )
            }
        }

        // Translucent expanded Home Folder overlay (mounted at full-screen root so TransformOrigin aligns 1:1 with boundsInRoot)
        HomeFolderOverlay(
            visible = openHomeFolderItem != null,
            folderItem = openHomeFolderItem ?: lastOpenedFolder,
            transformOrigin = lastFolderOrigin,
            suppressOverlayVisibility = dismissedFolderByExtractDrag,
            activeTheme = activeTheme,
            appPolicies = uiState.appPolicies,
            resolveUsageBadge = uiState::restrictedUsageBadgeFor,
            isWideLayout = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded,
            activeExtractDrag = activeFolderExtractDrag,
            onLaunchApp = onLaunchApp,
            onRenameFolder = onRenameHomeFolder,
            onAppLongPressInFolder = { folderId, folderName, app ->
                onOpenHomeFolderAppContextMenu(folderId, folderName, app)
            },
            onExtractDragStart = ::handleFolderExtractDragStart,
            onDismiss = {
                closeHomeFolder()
            },
            modifier = Modifier.zIndex(40f),
        )

        // Floating ghost pill while dragging an app out of an expanded Home Folder
        activeFolderExtractDrag?.let { drag ->
            val app = drag.app
            val offsetX = (drag.currentRootPosition.x - with(density) { 64.dp.toPx() }).roundToInt()
            val offsetY = (drag.currentRootPosition.y - with(density) { 56.dp.toPx() }).roundToInt()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xEE1A1C24),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .zIndex(55f),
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
                    extractHoverLabel?.let { targetLabel ->
                        Text(
                            text = " → $targetLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Move Mode active banner pill or brief "Done" confirmation pill
        AnimatedVisibility(
            visible = uiState.movingGridItem != null ||
                (showMoveDonePill && uiState.movingGridItem == null && activeGridDrag == null),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .padding(top = 12.dp)
                .zIndex(60f),
        ) {
            val moving = uiState.movingGridItem
            if (moving != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xEE1A1C24),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = MoveGridIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Drag or tap a cell",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFinishMoveGridItem()
                                    moveDonePillNonce++
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Done moving",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xEE1A1C24),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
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
                    externalHoverLabel?.let { targetLabel ->
                        Text(
                            text = " → $targetLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
            iconOverrideMode = override?.iconOverrideMode ?: AppIconOverrideMode.AUTO,
            isPinnedFavorite = isPinnedFavorite,
            isHidden = isHidden,
            activePolicy = uiState.appPolicies[app.policyKey],
            widgetHubPageCount = widgetHubPages.size,
            currentPageLabel = menuState.homeGridPageId?.let { id ->
                activeTheme.displayTitleForPageId(id)
            },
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
            onSelectIconOverrideMode = { mode ->
                onSetAppIconOverrideMode(app.appKey, mode)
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
            onAddToHomePage = if (widgetHubPages.isNotEmpty()) {
                {
                    onDismissAppContextMenu()
                    if (widgetHubPages.size <= 1) {
                        widgetHubPages.firstOrNull()?.pageId?.let { targetId ->
                            onAddAppToHomePage(app, targetId, null, null)
                        }
                    } else {
                        appForAddToPage = app
                    }
                }
            } else {
                null
            },
            onRemoveFromHomePage = menuState.homeGridItemId?.let { gridId ->
                { onRemoveHomeGridItem(gridId) }
            },
            onRemoveFromHomeFolder = menuState.homeFolderId?.let { folderId ->
                { onRemoveItemFromHomeFolder(folderId, app) }
            },
            onMoveHomePage = menuState.homeGridItemId?.let { gridId ->
                {
                    val item = uiState.resolvedHomeGridItems.firstOrNull { it.id == gridId }
                    onDismissAppContextMenu()
                    gridItemForMovePage = item
                }
            },
            onStartMove = menuState.homeGridItemId?.let { gridId ->
                {
                    onStartMoveGridItem(gridId)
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

    appForQuickFolderSheet?.let { app ->
        QuickMoveToFolderSheet(
            app = app,
            homeFolders = allHomeFolders,
            drawerFolders = uiState.drawerFolders,
            currentDrawerFolderId = uiState.appFolderIdByKey[app.appKey],
            activeTheme = activeTheme,
            customIconBackgroundArgb = uiState.customIconBackgroundArgb,
            customIconForegroundArgb = uiState.customIconForegroundArgb,
            onSelectHomeFolder = { folderId ->
                onAddAppToHomeFolder(app, folderId)
            },
            onSelectDrawerFolder = { folderId ->
                onMoveAppToFolder(app, folderId)
            },
            onCreateNewDrawerFolder = {
                newFolderForApp = app
            },
            onDismiss = { appForQuickFolderSheet = null },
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
            pages = widgetHubPages,
            homePageId = activeTheme.homePageId,
            onSelectPage = { pageId ->
                onAddAppToHomePage(app, pageId, null, null)
                appForAddToPage = null
            },
            onDismiss = { appForAddToPage = null },
        )
    }

    gridItemForMovePage?.let { item ->
        SelectHomePageDialog(
            title = "Move to Page",
            pages = widgetHubPages,
            currentPageId = item.pageId,
            homePageId = activeTheme.homePageId,
            onSelectPage = { pageId ->
                onMoveHomeGridItemToPage(item.id, pageId)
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

    uiState.folderContextMenuItem?.let { item ->
        val folder = item.homeFolder
        if (folder != null) {
            HomeFolderContextMenuDialog(
                item = item,
                folder = folder,
                activeTheme = activeTheme,
                customIconBackgroundArgb = uiState.customIconBackgroundArgb,
                customIconForegroundArgb = uiState.customIconForegroundArgb,
                widgetHubPages = widgetHubPages,
                onDismiss = onDismissFolderContextMenu,
                onStartMove = { onStartMoveGridItem(item.id) },
                onRename = {
                    onDismissFolderContextMenu()
                    renamingHomeFolder = folder
                },
                onUpdateDisplayTarget = { target ->
                    onUpdateHomeGridItemDisplayTarget(item.id, target)
                },
                onMoveToPage = { pageId ->
                    onMoveHomeGridItemToPage(item.id, pageId)
                },
                onRemoveFolder = {
                    onRemoveHomeGridItem(item.id)
                },
            )
        }
    }

    renamingHomeFolder?.let { folder ->
        RenameHomeFolderDialog(
            folder = folder,
            onDismiss = { renamingHomeFolder = null },
            onSave = { newName ->
                onRenameHomeFolder(folder.folderId, newName)
            },
        )
    }

    uiState.widgetContextMenuItem?.let { item ->
        HomeWidgetContextMenuDialog(
            item = item,
            widgetHubPages = widgetHubPages,
            onDismiss = onDismissWidgetContextMenu,
            onStartMove = { onStartMoveGridItem(item.id) },
            onStartResize = { onStartResizeGridItem(item.id) },
            onReconfigureWidget = { appWidgetId ->
                onDismissWidgetContextMenu()
                onReconfigureWidget(appWidgetId)
            },
            onAddWidgetToStack = {
                if (item.itemType == HomeGridItemType.WIDGET_STACK) {
                    onAddWidget(item.packageOrStackId, item.pageId, null)
                } else {
                    onAddWidget(null, item.pageId, item.id)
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
            onMoveToPage = { pageId ->
                onMoveHomeGridItemToPage(item.id, pageId)
            },
            onRemoveItem = {
                onRemoveHomeGridItem(item.id)
            },
        )
    }

    homeActionMenuPageId?.let { requestedPageId ->
        val resolvedTargetPageId = widgetHubPages.firstOrNull { it.pageId == requestedPageId }?.pageId
            ?: activeTheme.primaryHubPageId
            ?: widgetHubPages.firstOrNull()?.pageId
        if (resolvedTargetPageId == null) {
            LaunchedEffect(requestedPageId) {
                homeActionMenuPageId = null
                onSetPendingAddPageId(null)
            }
        } else {
            val pageTitle = activeTheme.displayTitleForPageId(resolvedTargetPageId)
            HomeSpaceActionSheet(
                pageTitle = pageTitle,
                activeTheme = activeTheme,
                activeHeaderFontFamily = uiState.activeHeaderFontFamily,
                isExpandedLayout = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact,
                isUsageAccessGranted = uiState.isUsageAccessGranted,
                independentCoverAndInnerLayouts = uiState.themeConfig.independentCoverAndInnerLayouts,
                editingLayoutTarget = uiState.editingLayoutTarget,
                savedIconPackPresets = uiState.themeConfig.savedIconPackPresets,
                installedIconPacks = uiState.installedIconPacks,
                wallpaperIconPalette = uiState.wallpaperIconPalette,
                allApps = uiState.allApps,
                dockApps = uiState.dockApps,
                resolveCustomColorArgb = resolveCustomColorArgb,
                onAddApp = {
                    val livePageId = widgetHubPages.firstOrNull { it.pageId == resolvedTargetPageId }?.pageId
                        ?: activeTheme.primaryHubPageId
                        ?: widgetHubPages.firstOrNull()?.pageId
                    homeActionMenuPageId = null
                    if (livePageId != null) {
                        onSetPendingAddPageId(livePageId)
                        appPickerTargetPageId = livePageId
                    } else {
                        onSetPendingAddPageId(null)
                    }
                },
                onAddWidget = {
                    val livePageId = widgetHubPages.firstOrNull { it.pageId == resolvedTargetPageId }?.pageId
                        ?: activeTheme.primaryHubPageId
                        ?: widgetHubPages.firstOrNull()?.pageId
                    homeActionMenuPageId = null
                    if (livePageId != null) {
                        onSetPendingAddPageId(livePageId)
                        onAddWidget(null, livePageId, null)
                    } else {
                        onSetPendingAddPageId(null)
                    }
                },
                onOpenPageManager = {
                    homeActionMenuPageId = null
                    onSetPendingAddPageId(null)
                    onOpenPageManager()
                },
                onOpenSettings = {
                    homeActionMenuPageId = null
                    onSetPendingAddPageId(null)
                    onOpenSettings()
                },
                onOpenUsageAccessSettings = onOpenUsageAccessSettings,
                onUpdateHeaderWidget = onUpdateHeaderWidget,
                onImportHeaderCustomFont = onImportHeaderCustomFont,
                onUpdateCustomIconPack = onUpdateCustomIconPack,
                onPullIconColorsFromWallpaper = onPullIconColorsFromWallpaper,
                onSelectGridDensity = onSelectGridDensity,
                onAddAppToDock = onAddAppToDock,
                onRemoveAppFromDock = onRemoveAppFromDock,
                onMoveDockItem = onMoveDockItem,
                customizationCallbacks = customizationCallbacks.copy(
                    onUpdateDockConfig = { transform ->
                        customizationCallbacks.onUpdateDockConfig(transform)
                    },
                ),
                onDismiss = {
                    homeActionMenuPageId = null
                    onSetPendingAddPageId(null)
                },
            )
        }
    }

    appPickerTargetPageId?.let { requestedPageId ->
        val resolvedTargetPageId = widgetHubPages.firstOrNull { it.pageId == requestedPageId }?.pageId
            ?: activeTheme.primaryHubPageId
            ?: widgetHubPages.firstOrNull()?.pageId
        if (resolvedTargetPageId == null) {
            LaunchedEffect(requestedPageId) {
                appPickerTargetPageId = null
                onSetPendingAddPageId(null)
            }
        } else {
            val pageTitle = activeTheme.displayTitleForPageId(resolvedTargetPageId)
            HomeAddAppPickerSheet(
                pageTitle = pageTitle,
                apps = uiState.allApps,
                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                isExpandedLayout = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact,
                onSelectApp = { app ->
                    val livePageId = widgetHubPages.firstOrNull { it.pageId == resolvedTargetPageId }?.pageId
                        ?: activeTheme.primaryHubPageId
                        ?: widgetHubPages.firstOrNull()?.pageId
                    if (livePageId != null) {
                        onAddAppToHomePage(app, livePageId, null, null)
                    }
                    appPickerTargetPageId = null
                    onSetPendingAddPageId(null)
                },
                onDismiss = {
                    appPickerTargetPageId = null
                    onSetPendingAddPageId(null)
                },
            )
        }
    }

    uiState.editingWidgetStack?.let { stack ->
        val gridItem = uiState.editingWidgetStackGridItem
        EditWidgetStackDialog(
            stack = stack,
            widgetHubPages = widgetHubPages,
            onDismiss = onDismissEditWidgetStack,
            onAddWidget = { onAddWidget(stack.stackId, stack.pageId, null) },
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
            onUpdatePageId = { pageId ->
                onUpdateWidgetStackPageId(stack.stackId, pageId)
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
private fun FloatingGridDragOverlay(
    drag: ActiveGridDragState,
    iconStyle: com.broeski.launcher.data.model.IconStyle,
    iconShape: com.broeski.launcher.data.model.CustomIconShape,
    isCustomIconPackEnabled: Boolean,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val item = drag.item
    val label = when (item.itemType) {
        HomeGridItemType.APP,
        HomeGridItemType.SHORTCUT,
        -> item.app?.label ?: "Item"
        HomeGridItemType.HOME_FOLDER -> item.homeFolder?.name ?: "Folder"
        HomeGridItemType.WIDGET -> item.singleWidget?.label ?: "Widget"
        HomeGridItemType.WIDGET_STACK -> "Widget Stack (${item.widgetStack?.items?.size ?: 0})"
    }
    val elevationPx = with(density) { 12.dp.toPx() }
    val offsetX = drag.currentRootPosition.x - with(density) { 72.dp.toPx() }
    val offsetY = drag.currentRootPosition.y - with(density) { 48.dp.toPx() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xEE1A1C24),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
        modifier = modifier
            .graphicsLayer {
                translationX = offsetX
                translationY = offsetY
                scaleX = 1.04f
                scaleY = 1.04f
                alpha = 0.92f
                shadowElevation = elevationPx
                shape = RoundedCornerShape(20.dp)
                clip = false
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val appIcon = item.app?.icon
            val folder = item.homeFolder
            when {
                folder != null -> {
                    HomeFolderPreviewIcon(
                        folder = folder,
                        iconStyle = iconStyle,
                        iconShape = iconShape,
                        isCustomIconPackEnabled = isCustomIconPackEnabled,
                        customIconBackgroundArgb = customIconBackgroundArgb,
                        customIconForegroundArgb = customIconForegroundArgb,
                        size = 28.dp,
                    )
                }

                appIcon != null -> {
                    Image(
                        bitmap = appIcon,
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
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
                }

                else -> {
                    Icon(
                        imageVector = MoveGridIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PagerIndicatorBar(
    pageCount: Int,
    currentPage: Int,
    appListPageIndex: Int?,
    applyNavigationBarsPadding: Boolean = true,
    swipeDownEnabled: Boolean = true,
    onSelectPage: (Int) -> Unit,
    onSwipeDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .swipeDownNotificationGesture(enabled = swipeDownEnabled, onTrigger = onSwipeDown)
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
                    .testTag("pager_dot_$index")
                    .padding(horizontal = 4.dp)
                    .size(width = width, height = 7.dp)
                    .clip(if (isSelected) RoundedCornerShape(4.dp) else CircleShape)
                    .background(color)
                    .clickable { onSelectPage(index) },
            )
        }
    }
}

private const val EDGE_AUTO_SCROLL_COOLDOWN_MS = 600L

private data class TrackedRootBounds(
    val pageId: String,
    val boundsInRoot: Rect,
    val coords: LayoutCoordinates?,
    val iconBoundsInRoot: Rect? = null,
    val iconCoords: LayoutCoordinates? = null,
) {
    fun liveBoundsOrNull(): Rect? {
        val rect = coords?.takeIf { it.isAttached }?.boundsInRoot() ?: boundsInRoot
        return rect.takeIf { it.width > 0f && it.height > 0f }
    }

    fun liveIconBoundsOrNull(): Rect? {
        val rect = iconCoords?.takeIf { it.isAttached }?.boundsInRoot() ?: iconBoundsInRoot
        return rect?.takeIf { it.width > 0f && it.height > 0f }
    }
}

private fun Rect.innerHitZone(fraction: Float): Rect {
    if (width <= 0f || height <= 0f) return Rect.Zero
    val inset = ((1f - fraction) / 2f).coerceIn(0f, 0.45f)
    val dx = width * inset
    val dy = height * inset
    return Rect(
        left = left + dx,
        top = top + dy,
        right = right - dx,
        bottom = bottom - dy,
    )
}

private fun findAdjacentHubIndex(
    pages: List<LauncherPage>,
    currentPageIndex: Int,
    direction: Int,
    allowNonHubFallback: Boolean = false,
): Int? {
    if (pages.size <= 1 || direction == 0) return null
    val safeCurrent = currentPageIndex.coerceIn(0, pages.lastIndex)
    return if (direction < 0) {
        (safeCurrent - 1 downTo 0).firstOrNull { idx ->
            pages.getOrNull(idx)?.pageType == LauncherPageType.WIDGET_HUB
        } ?: if (allowNonHubFallback) {
            (safeCurrent - 1).takeIf { it >= 0 }
        } else {
            null
        }
    } else {
        (safeCurrent + 1..pages.lastIndex).firstOrNull { idx ->
            pages.getOrNull(idx)?.pageType == LauncherPageType.WIDGET_HUB
        } ?: if (allowNonHubFallback) {
            (safeCurrent + 1).takeIf { it <= pages.lastIndex }
        } else {
            null
        }
    }
}

private class PagerDragAutoScrollController(
    private val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val pageCountProvider: () -> Int,
) {
    var isAutoScrollingPage by mutableStateOf(false)
        private set

    var activeTargetPageIndex by mutableStateOf<Int?>(null)
        private set

    private var lastAutoScrollFinishedAtMs: Long = 0L
    private var autoScrollJob: Job? = null
    private var settleJob: Job? = null

    fun remainingCooldownMs(): Long {
        if (lastAutoScrollFinishedAtMs == 0L) return 0L
        val elapsed = SystemClock.uptimeMillis() - lastAutoScrollFinishedAtMs
        return (EDGE_AUTO_SCROLL_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
    }

    fun requestAutoScrollToPage(
        targetPage: Int,
        onBeforeScroll: () -> Unit = {},
    ): Boolean {
        val count = pageCountProvider()
        if (count <= 0) return false
        if (isAutoScrollingPage || autoScrollJob?.isActive == true) return false
        if (remainingCooldownMs() > 0L) return false

        val safeTarget = targetPage.coerceIn(0, count - 1)
        if (safeTarget == pagerState.currentPage && pagerState.currentPageOffsetFraction == 0f) {
            return false
        }

        settleJob?.cancel()
        isAutoScrollingPage = true
        activeTargetPageIndex = safeTarget
        onBeforeScroll()

        autoScrollJob = coroutineScope.launch {
            try {
                pagerState.animateScrollToPage(safeTarget)
            } finally {
                val latestCount = pageCountProvider()
                if (latestCount > 0 && pagerState.currentPageOffsetFraction != 0f) {
                    val snapPage = safeTarget.coerceIn(0, latestCount - 1)
                    runCatching {
                        withContext(NonCancellable) {
                            pagerState.scrollToPage(snapPage)
                        }
                    }
                }
                lastAutoScrollFinishedAtMs = SystemClock.uptimeMillis()
                activeTargetPageIndex = null
                isAutoScrollingPage = false
                autoScrollJob = null
            }
        }
        return true
    }

    fun settleAfterDragRelease() {
        settleJob?.cancel()
        settleJob = coroutineScope.launch {
            val runningAutoScroll = autoScrollJob
            if (runningAutoScroll != null && runningAutoScroll.isActive) {
                runningAutoScroll.join()
            }
            try {
                if (!isAutoScrollingPage && autoScrollJob?.isActive != true) {
                    val count = pageCountProvider()
                    if (count > 0 && pagerState.currentPageOffsetFraction != 0f) {
                        val safePage = pagerState.currentPage.coerceIn(0, count - 1)
                        pagerState.animateScrollToPage(safePage)
                    }
                }
            } finally {
                if (!isAutoScrollingPage && autoScrollJob?.isActive != true) {
                    val count = pageCountProvider()
                    if (count > 0 && pagerState.currentPageOffsetFraction != 0f) {
                        val safePage = pagerState.currentPage.coerceIn(0, count - 1)
                        runCatching {
                            withContext(NonCancellable) {
                                pagerState.scrollToPage(safePage)
                            }
                        }
                    }
                }
                settleJob = null
            }
        }
    }

    suspend fun safeAnimateScrollToPage(targetPage: Int) {
        val count = pageCountProvider()
        if (count <= 0) return
        val safeTarget = targetPage.coerceIn(0, count - 1)
        val runningAutoScroll = autoScrollJob
        if (runningAutoScroll != null && runningAutoScroll.isActive) {
            runningAutoScroll.join()
        }
        try {
            pagerState.animateScrollToPage(safeTarget)
        } finally {
            val latestCount = pageCountProvider()
            if (latestCount > 0 && pagerState.currentPageOffsetFraction != 0f) {
                val snapPage = pagerState.currentPage.coerceIn(0, latestCount - 1)
                runCatching {
                    withContext(NonCancellable) {
                        pagerState.scrollToPage(snapPage)
                    }
                }
            }
        }
    }
}
