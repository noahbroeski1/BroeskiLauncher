package com.broeski.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.GridDropPreview
import com.broeski.launcher.data.model.GridDropStatus
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

data class HomeGridDropMetrics(
    val pageId: String,
    val boundsInRoot: Rect,
    val columns: Int,
    val rows: Int,
    val cellWidthPx: Float,
    val cellHeightPx: Float,
)

data class ActiveGridDragState(
    val item: HomeGridItemUi,
    val startRootPosition: Offset,
    val currentRootPosition: Offset,
    val itemBoundsInRoot: Rect,
    val startedFromMoveMode: Boolean,
) {
    val translation: Offset
        get() = currentRootPosition - startRootPosition

    val fingerOffsetFromItemCenter: Offset
        get() = startRootPosition - itemBoundsInRoot.center
}

val MoveGridIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MoveGridIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(10f, 9f)
            horizontalLineTo(14f)
            verticalLineTo(6f)
            horizontalLineTo(17f)
            lineTo(12f, 1f)
            lineTo(7f, 6f)
            horizontalLineTo(10f)
            verticalLineTo(9f)
            close()

            moveTo(9f, 10f)
            horizontalLineTo(6f)
            verticalLineTo(7f)
            lineTo(1f, 12f)
            lineTo(6f, 17f)
            verticalLineTo(14f)
            horizontalLineTo(9f)
            verticalLineTo(10f)
            close()

            moveTo(23f, 12f)
            lineTo(18f, 7f)
            verticalLineTo(10f)
            horizontalLineTo(15f)
            verticalLineTo(14f)
            horizontalLineTo(18f)
            verticalLineTo(17f)
            lineTo(23f, 12f)
            close()

            moveTo(14f, 15f)
            horizontalLineTo(10f)
            verticalLineTo(18f)
            horizontalLineTo(7f)
            lineTo(12f, 23f)
            lineTo(17f, 18f)
            horizontalLineTo(14f)
            verticalLineTo(15f)
            close()
        }
    }.build()
}

@Composable
fun HomeGridCanvas(
    pageId: String,
    gridSpec: HomeGridSpec,
    items: List<HomeGridItemUi>,
    activeTheme: LauncherTheme,
    widgetHost: LauncherWidgetHost,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    resizingGridItemId: String?,
    movingGridItem: HomeGridItemUi?,
    activeGridDrag: ActiveGridDragState?,
    armedGridItemId: String?,
    dropPreview: GridDropPreview?,
    confirmedMergeTargetId: String?,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    isActiveHubPage: Boolean,
    hoveredDropCell: Pair<Int, Int>?,
    isDraggingExternalApp: Boolean,
    onGridMetricsChanged: (HomeGridDropMetrics) -> Unit,
    onItemLongPressArmedChanged: (String?) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenHomeFolder: (HomeGridItemUi, Rect) -> Unit,
    onOpenAppGridContextMenu: (HomeGridItemUi, AppInfo) -> Unit,
    onOpenWidgetContextMenu: (HomeGridItemUi) -> Unit,
    onOpenFolderContextMenu: (HomeGridItemUi) -> Unit,
    onDirectDragStart: (
        item: HomeGridItemUi,
        startRootPos: Offset,
        currentRootPos: Offset,
        itemBoundsInRoot: Rect,
        startedFromMoveMode: Boolean,
    ) -> Unit,
    onDirectDragMove: (currentRootPos: Offset) -> Unit,
    onDirectDragEnd: () -> Unit,
    onDirectDragCancel: () -> Unit,
    onMoveModeTapCell: (cellX: Int, cellY: Int) -> Unit,
    onResizeItem: (gridItemId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onFinishResize: () -> Unit,
    onSwipeDown: () -> Unit,
    onBackgroundLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    externalHoveredFolderId: String? = null,
    onGridMetricsRemoved: (String) -> Unit = {},
    onGridItemBoundsChanged: (pageId: String, itemId: String, boundsInRoot: Rect, coords: LayoutCoordinates) -> Unit = { _, _, _, _ -> },
    onGridItemIconBoundsChanged: (pageId: String, itemId: String, iconBoundsInRoot: Rect, iconCoords: LayoutCoordinates) -> Unit = { _, _, _, _ -> },
    onGridItemBoundsRemoved: (itemId: String) -> Unit = {},
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val touchSlop = viewConfig.touchSlop
    val longPressTimeoutMs = viewConfig.longPressTimeoutMillis
    val cellGapDp = 8.dp
    val innerPadDp = 4.dp
    val requestedIconSizeDp = activeTheme.customIconPack.iconSizeDp
        .coerceIn(CustomIconPackConfig.MIN_ICON_SIZE_DP, CustomIconPackConfig.MAX_ICON_SIZE_DP)
        .dp
    val minCellHeightDp = (requestedIconSizeDp + 38.dp).coerceAtLeast(88.dp)

    val resizingItem = resizingGridItemId?.let { id -> items.firstOrNull { it.id == id } }
    val isResizingThisPage = resizingItem != null
    val isGridMoveActive = movingGridItem != null || activeGridDrag != null
    val isItemPointerOwned = armedGridItemId != null

    val effectiveRows = remember(gridSpec.rows, items, isResizingThisPage, isGridMoveActive) {
        val maxOccupied = items.maxOfOrNull { it.cellY + it.spanY } ?: 0
        val extraRow = if (isResizingThisPage) 1 else 0
        maxOf(gridSpec.rows, maxOccupied + extraRow)
    }

    val showGuides = isResizingThisPage || isDraggingExternalApp || isGridMoveActive
    val currentOnGridMetricsChanged by rememberUpdatedState(onGridMetricsChanged)
    val currentOnGridMetricsRemoved by rememberUpdatedState(onGridMetricsRemoved)
    val currentOnGridItemBoundsChanged by rememberUpdatedState(onGridItemBoundsChanged)
    val currentOnGridItemIconBoundsChanged by rememberUpdatedState(onGridItemIconBoundsChanged)
    val currentOnGridItemBoundsRemoved by rememberUpdatedState(onGridItemBoundsRemoved)
    val isDraggingMergeableGridApp = activeGridDrag != null &&
        (activeGridDrag.item.itemType == HomeGridItemType.APP ||
            activeGridDrag.item.itemType == HomeGridItemType.SHORTCUT)
    DisposableEffect(pageId) {
        onDispose {
            currentOnGridMetricsRemoved(pageId)
        }
    }
    val currentOnItemLongPressArmedChanged by rememberUpdatedState(onItemLongPressArmedChanged)
    val currentOnBackgroundLongPress by rememberUpdatedState(onBackgroundLongPress)
    val currentOnOpenWidgetContextMenu by rememberUpdatedState(onOpenWidgetContextMenu)
    val currentOnOpenFolderContextMenu by rememberUpdatedState(onOpenFolderContextMenu)
    val currentOnOpenAppGridContextMenu by rememberUpdatedState(onOpenAppGridContextMenu)
    val currentOnLaunchApp by rememberUpdatedState(onLaunchApp)
    val currentOnOpenHomeFolder by rememberUpdatedState(onOpenHomeFolder)
    val currentOnDirectDragStart by rememberUpdatedState(onDirectDragStart)
    val currentOnDirectDragMove by rememberUpdatedState(onDirectDragMove)
    val currentOnDirectDragEnd by rememberUpdatedState(onDirectDragEnd)
    val currentOnDirectDragCancel by rememberUpdatedState(onDirectDragCancel)
    val currentOnMoveModeTapCell by rememberUpdatedState(onMoveModeTapCell)

    val gesturesEnabled = !isResizingThisPage && !isDraggingExternalApp && !isGridMoveActive && !isItemPointerOwned
    val currentGesturesEnabled by rememberUpdatedState(gesturesEnabled)
    var canvasCoords by remember(pageId) { mutableStateOf<LayoutCoordinates?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val cellWidthDp = (maxWidth / gridSpec.columns).coerceAtLeast(48.dp)
        val cellHeightDp = (maxHeight / gridSpec.rows).coerceAtLeast(minCellHeightDp)
        val cellWidthPx = with(density) { cellWidthDp.toPx() }
        val cellHeightPx = with(density) { cellHeightDp.toPx() }
        val canvasHeightDp = cellHeightDp * effectiveRows
        val scrollState = rememberScrollState()
        val shouldScroll = effectiveRows > gridSpec.rows

        val gridContent: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .testTag("home_grid_page_$pageId")
                    .fillMaxWidth()
                    .height(canvasHeightDp)
                    .onGloballyPositioned { coords ->
                        canvasCoords = coords
                        currentOnGridMetricsChanged(
                            HomeGridDropMetrics(
                                pageId = pageId,
                                boundsInRoot = coords.boundsInRoot(),
                                columns = gridSpec.columns,
                                rows = effectiveRows,
                                cellWidthPx = cellWidthPx,
                                cellHeightPx = cellHeightPx,
                            ),
                        )
                    }
                    .then(
                        if (isResizingThisPage) {
                            Modifier.pointerInput(resizingItem?.id) {
                                detectTapGestures(onTap = { onFinishResize() })
                            }
                        } else {
                            Modifier.pointerInput(pageId) {
                                detectTapGestures(
                                    onLongPress = {
                                        if (currentGesturesEnabled) {
                                            currentOnBackgroundLongPress()
                                        }
                                    },
                                )
                            }
                        },
                    ),
            ) {
                // Faint grid guides while resizing, moving, or dragging
                if (showGuides) {
                    for (row in 0 until effectiveRows) {
                        for (col in 0 until gridSpec.columns) {
                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = cellWidthDp * col + cellGapDp / 2f,
                                        y = cellHeightDp * row + cellGapDp / 2f,
                                    )
                                    .width((cellWidthDp - cellGapDp).coerceAtLeast(1.dp))
                                    .height((cellHeightDp - cellGapDp).coerceAtLeast(1.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(16.dp),
                                    ),
                            )
                        }
                    }
                }

                // External drag drop indicator
                if (hoveredDropCell != null && isDraggingExternalApp && externalHoveredFolderId == null) {
                    val (hx, hy) = hoveredDropCell
                    if (hx in 0 until gridSpec.columns && hy in 0 until effectiveRows) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = cellWidthDp * hx + cellGapDp / 2f,
                                    y = cellHeightDp * hy + cellGapDp / 2f,
                                )
                                .width((cellWidthDp - cellGapDp).coerceAtLeast(1.dp))
                                .height((cellHeightDp - cellGapDp).coerceAtLeast(1.dp))
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(18.dp),
                                ),
                        )
                    }
                }

                // Snapped internal drag/move preview highlight
                val showRectPreview = dropPreview != null &&
                    dropPreview.pageId == pageId &&
                    !(dropPreview.status == GridDropStatus.VALID_MERGE &&
                        confirmedMergeTargetId == dropPreview.mergeTargetItemId)
                if (showRectPreview && dropPreview != null) {
                    val previewWidthDp = (cellWidthDp * dropPreview.spanX - cellGapDp).coerceAtLeast(1.dp)
                    val previewHeightDp = (cellHeightDp * dropPreview.spanY - cellGapDp).coerceAtLeast(1.dp)
                    val isCollision = dropPreview.status == GridDropStatus.COLLISION
                    val isPendingMerge = dropPreview.status == GridDropStatus.VALID_MERGE
                    val fillColor = when {
                        isCollision -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                        isPendingMerge -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                    }
                    val strokeColor = when {
                        isCollision -> MaterialTheme.colorScheme.error.copy(alpha = 0.95f)
                        isPendingMerge -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)
                    }
                    Box(
                        modifier = Modifier
                            .offset(
                                x = cellWidthDp * dropPreview.cellX + cellGapDp / 2f,
                                y = cellHeightDp * dropPreview.cellY + cellGapDp / 2f,
                            )
                            .width(previewWidthDp)
                            .height(previewHeightDp)
                            .zIndex(5f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(fillColor)
                            .border(
                                width = 2.dp,
                                color = strokeColor,
                                shape = RoundedCornerShape(20.dp),
                            ),
                    )
                }

                // Render grid items
                items.forEach { item ->
                    key(item.id) {
                        val safeCols = gridSpec.columns.coerceAtLeast(1)
                        val effSpanX = item.spanX.coerceIn(1, safeCols)
                        val effSpanY = item.spanY.coerceAtLeast(1)
                        val effCellX = item.cellX.coerceIn(0, (safeCols - effSpanX).coerceAtLeast(0))
                        val effCellY = item.cellY.coerceAtLeast(0)
                        val itemWidthDp = (cellWidthDp * effSpanX - cellGapDp).coerceAtLeast(1.dp)
                        val itemHeightDp = (cellHeightDp * effSpanY - cellGapDp).coerceAtLeast(1.dp)
                        val itemOffsetX = cellWidthDp * effCellX + cellGapDp / 2f
                        val itemOffsetY = cellHeightDp * effCellY + cellGapDp / 2f
                        val isBeingResized = item.id == resizingGridItemId
                        val isBeingDragged = activeGridDrag?.item?.id == item.id
                        val isBeingArmed = armedGridItemId == item.id && !isBeingDragged
                        val isDraggedOnThisPage = isBeingDragged && isActiveHubPage
                        val isDraggedToOtherPage = isBeingDragged && !isActiveHubPage
                        val isSelectedForMove = movingGridItem?.id == item.id && activeGridDrag == null

                        val usesAndroidWidgetTouch =
                            (item.itemType == HomeGridItemType.WIDGET && item.singleWidget != null) ||
                                (item.itemType == HomeGridItemType.WIDGET_STACK && item.widgetStack != null)

                        var itemCoords by remember(item.id) { mutableStateOf<LayoutCoordinates?>(null) }
                        var itemBoundsInRoot by remember(item.id) { mutableStateOf(Rect.Zero) }
                        val trackRealBounds = item.itemType == HomeGridItemType.HOME_FOLDER ||
                            item.itemType == HomeGridItemType.APP ||
                            item.itemType == HomeGridItemType.SHORTCUT
                        if (trackRealBounds) {
                            DisposableEffect(item.id) {
                                onDispose {
                                    currentOnGridItemBoundsRemoved(item.id)
                                }
                            }
                        }
                        val currentItem by rememberUpdatedState(item)
                        val interactionSource = remember(item.id) { MutableInteractionSource() }

                        val animatedScale by animateFloatAsState(
                            targetValue = when {
                                isDraggedOnThisPage -> 1.05f
                                isBeingArmed -> 1.03f
                                isSelectedForMove -> 1.02f
                                else -> 1f
                            },
                            label = "gridItemDragScale",
                        )
                        val dragElevationPx = with(density) {
                            if (isDraggedOnThisPage) 12.dp.toPx() else 0f
                        }
                        val itemAlpha = when {
                            isDraggedOnThisPage -> 0.92f
                            isDraggedToOtherPage -> 0.25f
                            else -> 1f
                        }
                        val isMergeTarget = (confirmedMergeTargetId == item.id || externalHoveredFolderId == item.id) &&
                            !isBeingDragged
                        val itemShape = if (
                            item.itemType == HomeGridItemType.APP ||
                            item.itemType == HomeGridItemType.SHORTCUT ||
                            item.itemType == HomeGridItemType.HOME_FOLDER
                        ) {
                            RoundedCornerShape(18.dp)
                        } else {
                            RoundedCornerShape(22.dp)
                        }

                        // Outer box stays un-translated so pointerInput & boundsInRoot stay rock-solid
                        Box(
                            modifier = Modifier
                                .offset(x = itemOffsetX, y = itemOffsetY)
                                .testTag("grid_item_${item.id}")
                                .width(itemWidthDp)
                                .height(itemHeightDp)
                                .zIndex(
                                    when {
                                        isDraggedOnThisPage -> 25f
                                        isBeingArmed || isBeingResized || isSelectedForMove -> 15f
                                        else -> 1f
                                    },
                                )
                                .onGloballyPositioned { coords ->
                                    itemCoords = coords
                                    val bounds = coords.boundsInRoot()
                                    itemBoundsInRoot = bounds
                                    if (trackRealBounds) {
                                        currentOnGridItemBoundsChanged(pageId, item.id, bounds, coords)
                                    }
                                }
                                .pointerInput(item.id, usesAndroidWidgetTouch) {
                                    if (usesAndroidWidgetTouch) {
                                        // Claim down only so ancestor background long-press ignores touches on widgets,
                                        // while leaving MOVE/UP unconsumed for WidgetDragHostContainer and pager/shade swipes.
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = true)
                                            down.consume()
                                        }
                                        return@pointerInput
                                    }

                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = true)
                                        if (!currentGesturesEnabled) return@awaitEachGesture
                                        down.consume()

                                        val press = PressInteraction.Press(down.position)
                                        interactionSource.tryEmit(press)

                                        val downLocalPos = down.position
                                        var lastLocalPos = downLocalPos
                                        var liftedBeforeTimeout = false
                                        var cancelledBeforeTimeout = false

                                        val waitResult = withTimeoutOrNull(longPressTimeoutMs) {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null ||
                                                    change.isConsumed ||
                                                    event.changes.count { it.pressed } > 1
                                                ) {
                                                    cancelledBeforeTimeout = true
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    change.consume()
                                                    liftedBeforeTimeout = true
                                                    break
                                                }
                                                lastLocalPos = change.position
                                                if (hypot(change.position.x - downLocalPos.x, change.position.y - downLocalPos.y) > touchSlop) {
                                                    cancelledBeforeTimeout = true
                                                    break
                                                }
                                            }
                                        }

                                        if (liftedBeforeTimeout) {
                                            interactionSource.tryEmit(PressInteraction.Release(press))
                                            val latest = currentItem
                                            when (latest.itemType) {
                                                HomeGridItemType.APP,
                                                HomeGridItemType.SHORTCUT,
                                                -> latest.app?.let { currentOnLaunchApp(it) }
                                                HomeGridItemType.HOME_FOLDER -> {
                                                    val liveBounds = itemCoords?.takeIf { it.isAttached }?.boundsInRoot() ?: itemBoundsInRoot
                                                    currentOnOpenHomeFolder(latest, liveBounds)
                                                }
                                                HomeGridItemType.WIDGET,
                                                HomeGridItemType.WIDGET_STACK,
                                                -> currentOnOpenWidgetContextMenu(latest)
                                            }
                                            return@awaitEachGesture
                                        }

                                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                                        if (cancelledBeforeTimeout || waitResult != null) return@awaitEachGesture
                                        if (!currentGesturesEnabled) return@awaitEachGesture

                                        val startCoords = itemCoords
                                        val startRoot = if (startCoords != null && startCoords.isAttached) {
                                            startCoords.localToRoot(lastLocalPos)
                                        } else {
                                            lastLocalPos
                                        }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        currentOnItemLongPressArmedChanged(currentItem.id)

                                        var startedDrag = false
                                        var completed = false
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                val activeCoords = itemCoords
                                                val currentRoot = if (activeCoords != null && activeCoords.isAttached) {
                                                    activeCoords.localToRoot(change.position)
                                                } else {
                                                    change.position
                                                }
                                                if (!change.pressed) {
                                                    change.consume()
                                                    completed = true
                                                    if (startedDrag) {
                                                        currentOnDirectDragEnd()
                                                    } else {
                                                        val latest = currentItem
                                                        when (latest.itemType) {
                                                            HomeGridItemType.APP,
                                                            HomeGridItemType.SHORTCUT,
                                                            -> latest.app?.let { currentOnOpenAppGridContextMenu(latest, it) }
                                                            HomeGridItemType.HOME_FOLDER,
                                                            -> currentOnOpenFolderContextMenu(latest)
                                                            HomeGridItemType.WIDGET,
                                                            HomeGridItemType.WIDGET_STACK,
                                                            -> currentOnOpenWidgetContextMenu(latest)
                                                        }
                                                    }
                                                    break
                                                }
                                                change.consume()
                                                if (!startedDrag) {
                                                    if (hypot(currentRoot.x - startRoot.x, currentRoot.y - startRoot.y) > touchSlop) {
                                                        startedDrag = true
                                                        val liveItemBounds = activeCoords?.takeIf { it.isAttached }?.boundsInRoot() ?: itemBoundsInRoot
                                                        currentOnDirectDragStart(
                                                            currentItem,
                                                            startRoot,
                                                            currentRoot,
                                                            liveItemBounds,
                                                            false,
                                                        )
                                                    }
                                                } else {
                                                    currentOnDirectDragMove(currentRoot)
                                                }
                                            }
                                        } finally {
                                            currentOnItemLongPressArmedChanged(null)
                                            if (!completed && startedDrag) {
                                                currentOnDirectDragCancel()
                                            }
                                        }
                                    }
                                },
                        ) {
                            // Inner box carries visual lift transform via graphicsLayer
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (isDraggedOnThisPage && activeGridDrag != null) {
                                            translationX = activeGridDrag.translation.x
                                            translationY = activeGridDrag.translation.y
                                        }
                                        scaleX = animatedScale
                                        scaleY = animatedScale
                                        alpha = itemAlpha
                                        shadowElevation = dragElevationPx
                                        shape = itemShape
                                        clip = false
                                    }
                                    .then(
                                        if (isSelectedForMove) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                                shape = itemShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                when (item.itemType) {
                                    HomeGridItemType.APP,
                                    HomeGridItemType.SHORTCUT,
                                    -> {
                                        val app = item.app
                                        if (app != null) {
                                            val labelSpaceDp = 24.dp
                                            val maxTileIconWidth = (itemWidthDp - 4.dp).coerceAtLeast(32.dp)
                                            val maxTileIconHeight = (itemHeightDp - labelSpaceDp).coerceAtLeast(32.dp)
                                            val resolvedTileIconSize = requestedIconSizeDp.coerceAtMost(
                                                minOf(maxTileIconWidth, maxTileIconHeight),
                                            )
                                            HomeGridAppTile(
                                                app = app,
                                                iconStyle = activeTheme.iconStyle,
                                                iconShape = activeTheme.customIconPack.iconShape,
                                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                                isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                                                usageBadge = resolveUsageBadge(app),
                                                isHighlighted = isDraggedOnThisPage || isBeingArmed || isSelectedForMove,
                                                isMergeTarget = isMergeTarget,
                                                interactionSource = interactionSource,
                                                iconSizeDp = resolvedTileIconSize,
                                                onIconPositioned = { coords ->
                                                    currentOnGridItemIconBoundsChanged(
                                                        pageId,
                                                        item.id,
                                                        coords.boundsInRoot(),
                                                        coords,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    HomeGridItemType.HOME_FOLDER -> {
                                        val folder = item.homeFolder
                                        if (folder != null) {
                                            val labelSpaceDp = 24.dp
                                            val maxTileIconWidth = (itemWidthDp - 4.dp).coerceAtLeast(32.dp)
                                            val maxTileIconHeight = (itemHeightDp - labelSpaceDp).coerceAtLeast(32.dp)
                                            val resolvedTileIconSize = requestedIconSizeDp.coerceAtMost(
                                                minOf(maxTileIconWidth, maxTileIconHeight),
                                            )
                                            HomeGridFolderTile(
                                                folder = folder,
                                                iconStyle = activeTheme.iconStyle,
                                                iconShape = activeTheme.customIconPack.iconShape,
                                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                                customIconBackgroundArgb = customIconBackgroundArgb,
                                                customIconForegroundArgb = customIconForegroundArgb,
                                                isHighlighted = isDraggedOnThisPage || isBeingArmed || isSelectedForMove,
                                                isMergeTarget = isMergeTarget,
                                                interactionSource = interactionSource,
                                                isDropTargetActive = (isDraggingExternalApp || isDraggingMergeableGridApp) && !isBeingDragged,
                                                iconSizeDp = resolvedTileIconSize,
                                                onIconPositioned = { coords ->
                                                    currentOnGridItemIconBoundsChanged(
                                                        pageId,
                                                        item.id,
                                                        coords.boundsInRoot(),
                                                        coords,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    HomeGridItemType.WIDGET -> {
                                        val singleWidget = item.singleWidget
                                        val (widgetWidthDp, widgetHeightDp) = HomeGridLayoutEngine.spanToWidgetSizeDp(
                                            spanX = effSpanX,
                                            spanY = effSpanY,
                                            cellWidthDp = cellWidthDp.value,
                                            cellHeightDp = cellHeightDp.value,
                                            cellGapDp = cellGapDp.value,
                                            innerPaddingDp = 0f,
                                        )
                                        val isBlocked = !gesturesEnabled && !isBeingDragged && !isBeingArmed
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (singleWidget != null) {
                                                HostedAppWidgetView(
                                                    appWidgetId = singleWidget.appWidgetId,
                                                    label = singleWidget.label,
                                                    targetWidthDp = widgetWidthDp,
                                                    targetHeightDp = widgetHeightDp,
                                                    widgetHost = widgetHost,
                                                    onLongPress = { currentOnOpenWidgetContextMenu(currentItem) },
                                                    isInteractionBlocked = isBlocked,
                                                    isBeingDragged = isBeingDragged,
                                                    isArmedForDrag = isBeingArmed,
                                                    onLongPressArmedChanged = { armed ->
                                                        currentOnItemLongPressArmedChanged(if (armed) currentItem.id else null)
                                                    },
                                                    onLongPressDragStart = { startRoot, currRoot ->
                                                        currentOnDirectDragStart(
                                                            currentItem,
                                                            startRoot,
                                                            currRoot,
                                                            itemBoundsInRoot,
                                                            false,
                                                        )
                                                    },
                                                    onLongPressDragMove = { currRoot ->
                                                        currentOnDirectDragMove(currRoot)
                                                    },
                                                    onLongPressDragEnd = { currentOnDirectDragEnd() },
                                                    onLongPressDragCancel = { currentOnDirectDragCancel() },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(itemShape)
                                                        .indication(interactionSource, LocalIndication.current),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "Widget unavailable",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.65f),
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HomeGridItemType.WIDGET_STACK -> {
                                        val stack = item.widgetStack
                                        val isStacked = stack != null && stack.items.size > 1
                                        val (widgetWidthDp, widgetHeightDp) = HomeGridLayoutEngine.spanToWidgetSizeDp(
                                            spanX = effSpanX,
                                            spanY = effSpanY,
                                            cellWidthDp = cellWidthDp.value,
                                            cellHeightDp = cellHeightDp.value,
                                            cellGapDp = cellGapDp.value,
                                            innerPaddingDp = if (isStacked) innerPadDp.value else 0f,
                                        )
                                        if (stack != null) {
                                            WidgetStackCard(
                                                stack = stack,
                                                widgetHost = widgetHost,
                                                targetWidthDp = widgetWidthDp,
                                                targetHeightDp = widgetHeightDp,
                                                onLongPressStack = { currentOnOpenWidgetContextMenu(currentItem) },
                                                isInteractionBlocked = !gesturesEnabled && !isBeingDragged && !isBeingArmed,
                                                isBeingDragged = isBeingDragged,
                                                isArmedForDrag = isBeingArmed,
                                                isEditing = isBeingResized,
                                                onLongPressArmedChanged = { armed ->
                                                    currentOnItemLongPressArmedChanged(if (armed) currentItem.id else null)
                                                },
                                                onLongPressDragStart = { startRoot, currRoot ->
                                                    currentOnDirectDragStart(
                                                        currentItem,
                                                        startRoot,
                                                        currRoot,
                                                        itemBoundsInRoot,
                                                        false,
                                                    )
                                                },
                                                onLongPressDragMove = { currRoot ->
                                                    currentOnDirectDragMove(currRoot)
                                                },
                                                onLongPressDragEnd = { currentOnDirectDragEnd() },
                                                onLongPressDragCancel = { currentOnDirectDragCancel() },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Move Mode tap-or-drag overlay (stays mounted during drag so pointer stream persists)
                if (movingGridItem != null) {
                    GridMoveModeOverlay(
                        pageId = pageId,
                        movingItem = movingGridItem,
                        columns = gridSpec.columns,
                        rows = effectiveRows,
                        cellWidthPx = cellWidthPx,
                        cellHeightPx = cellHeightPx,
                        canvasCoordsProvider = { canvasCoords },
                        onDragStart = { startRoot, currRoot, bounds ->
                            currentOnDirectDragStart(movingGridItem, startRoot, currRoot, bounds, true)
                        },
                        onDragMove = { currRoot -> currentOnDirectDragMove(currRoot) },
                        onDragEnd = { currentOnDirectDragEnd() },
                        onDragCancel = { currentOnDirectDragCancel() },
                        onTapCell = { cx, cy -> currentOnMoveModeTapCell(cx, cy) },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(30f),
                    )
                }

                // 4-handle resize overlay on active widget/stack
                if (resizingItem != null) {
                    val providerInfos = remember(resizingItem.id, resizingItem.widgetStack, resizingItem.singleWidget) {
                        when (resizingItem.itemType) {
                            HomeGridItemType.WIDGET -> {
                                listOfNotNull(
                                    resizingItem.singleWidget?.appWidgetId?.let { widgetHost.getAppWidgetInfo(it) },
                                )
                            }

                            HomeGridItemType.WIDGET_STACK -> {
                                resizingItem.widgetStack?.items.orEmpty().mapNotNull {
                                    widgetHost.getAppWidgetInfo(it.appWidgetId)
                                }
                            }

                            else -> emptyList()
                        }
                    }
                    WidgetResizeOverlay(
                        item = resizingItem,
                        allPageItems = items,
                        providerInfos = providerInfos,
                        gridColumns = gridSpec.columns,
                        effectiveRows = effectiveRows,
                        cellWidthDp = cellWidthDp,
                        cellHeightDp = cellHeightDp,
                        cellGapDp = cellGapDp,
                        onResizeCommit = { cellX, cellY, spanX, spanY ->
                            onResizeItem(resizingItem.id, cellX, cellY, spanX, spanY)
                        },
                        onDone = onFinishResize,
                        modifier = Modifier.zIndex(30f),
                    )
                }
            }
        }

        if (shouldScroll) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedSwipeDownNotificationGesture(
                        canScrollUp = { scrollState.value > 0 },
                        enabled = gesturesEnabled,
                        onTrigger = onSwipeDown,
                    )
                    .verticalScroll(
                        state = scrollState,
                        enabled = !isResizingThisPage && activeGridDrag == null && armedGridItemId == null,
                    ),
            ) {
                gridContent()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .swipeDownNotificationGesture(
                        enabled = gesturesEnabled,
                        onTrigger = onSwipeDown,
                    ),
            ) {
                gridContent()
            }
        }
    }
}

@Composable
private fun GridMoveModeOverlay(
    pageId: String,
    movingItem: HomeGridItemUi,
    columns: Int,
    rows: Int,
    cellWidthPx: Float,
    cellHeightPx: Float,
    canvasCoordsProvider: () -> LayoutCoordinates?,
    onDragStart: (startRoot: Offset, currRoot: Offset, itemBounds: Rect) -> Unit,
    onDragMove: (currRoot: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onTapCell: (cellX: Int, cellY: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val currentOnTapCell by rememberUpdatedState(onTapCell)
    val currentMovingItem by rememberUpdatedState(movingItem)

    Box(
        modifier = modifier.pointerInput(movingItem.id, pageId) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val coords = canvasCoordsProvider()
                val downRoot = if (coords != null && coords.isAttached) {
                    coords.localToRoot(down.position)
                } else {
                    down.position
                }
                var startedDrag = false
                var completed = false

                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val activeCoords = canvasCoordsProvider()
                        val currentRoot = if (activeCoords != null && activeCoords.isAttached) {
                            activeCoords.localToRoot(change.position)
                        } else {
                            change.position
                        }

                        if (!change.pressed) {
                            change.consume()
                            completed = true
                            if (startedDrag) {
                                currentOnDragEnd()
                            } else if (cellWidthPx > 0f && cellHeightPx > 0f) {
                                val cellX = floor(down.position.x / cellWidthPx).toInt().coerceIn(0, (columns - 1).coerceAtLeast(0))
                                val cellY = floor(down.position.y / cellHeightPx).toInt().coerceIn(0, (rows - 1).coerceAtLeast(0))
                                currentOnTapCell(cellX, cellY)
                            }
                            break
                        }

                        change.consume()
                        if (!startedDrag) {
                            if (hypot(currentRoot.x - downRoot.x, currentRoot.y - downRoot.y) > touchSlop) {
                                startedDrag = true
                                val item = currentMovingItem
                                val effSpanX = item.spanX.coerceIn(1, columns.coerceAtLeast(1))
                                val effSpanY = item.spanY.coerceAtLeast(1)
                                val effCellX = item.cellX.coerceIn(0, (columns - effSpanX).coerceAtLeast(0))
                                val effCellY = item.cellY.coerceAtLeast(0)
                                val canvasBounds = activeCoords?.boundsInRoot() ?: Rect.Zero
                                val itemBounds = Rect(
                                    left = canvasBounds.left + effCellX * cellWidthPx,
                                    top = canvasBounds.top + effCellY * cellHeightPx,
                                    right = canvasBounds.left + (effCellX + effSpanX) * cellWidthPx,
                                    bottom = canvasBounds.top + (effCellY + effSpanY) * cellHeightPx,
                                )
                                currentOnDragStart(downRoot, currentRoot, itemBounds)
                            }
                        } else {
                            currentOnDragMove(currentRoot)
                        }
                    }
                } finally {
                    if (!completed && startedDrag) {
                        currentOnDragCancel()
                    }
                }
            }
        },
    )
}

@Composable
private fun HomeGridAppTile(
    app: AppInfo,
    iconStyle: IconStyle,
    iconShape: CustomIconShape,
    isCustomIconPackEnabled: Boolean,
    isPolicyActive: Boolean,
    usageBadge: String?,
    isHighlighted: Boolean,
    isMergeTarget: Boolean,
    interactionSource: MutableInteractionSource,
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
    onIconPositioned: ((LayoutCoordinates) -> Unit)? = null,
) {
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val iconFilter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null
    val iconCornerRadius = (iconSizeDp * 0.24f).coerceIn(10.dp, 16.dp)
    val labelTopPadding = if (iconSizeDp >= 56.dp) 4.dp else 6.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(
                color = if (isHighlighted) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .indication(interactionSource, LocalIndication.current)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = if (onIconPositioned != null) {
                Modifier.onGloballyPositioned(onIconPositioned)
            } else {
                Modifier
            },
        ) {
            MergePreviewRingOverlay(
                iconShape = iconShape,
                visible = isMergeTarget,
                size = iconSizeDp,
            )
            when (iconStyle) {
                IconStyle.TEXT_ONLY_DOT -> {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (app.isPinnedFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.85f)
                                },
                            ),
                    )
                }

                IconStyle.FULL_COLOR,
                IconStyle.MONOCHROME,
                -> {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            colorFilter = iconFilter,
                            modifier = Modifier
                                .size(iconSizeDp)
                                .then(
                                    if (isCustomIconPackEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(iconCornerRadius))
                                    },
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(iconSizeDp)
                                .clip(RoundedCornerShape(iconCornerRadius))
                                .background(Color.White.copy(alpha = 0.22f)),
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
                }
            }

            if (isPolicyActive) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC161820),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(16.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }

            if (usageBadge != null && iconStyle != IconStyle.TEXT_ONLY_DOT) {
                ScreenTimeBadge(
                    label = usageBadge,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 4.dp),
                )
            }
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.65f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f,
                ),
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = labelTopPadding),
        )
    }
}

@Composable
private fun WidgetResizeOverlay(
    item: HomeGridItemUi,
    allPageItems: List<HomeGridItemUi>,
    providerInfos: List<android.appwidget.AppWidgetProviderInfo>,
    gridColumns: Int,
    effectiveRows: Int,
    cellWidthDp: Dp,
    cellHeightDp: Dp,
    cellGapDp: Dp,
    onResizeCommit: (cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val cellWidthPx = with(density) { cellWidthDp.toPx() }
    val cellHeightPx = with(density) { cellHeightDp.toPx() }

    val bounds = remember(providerInfos, cellWidthPx, cellHeightPx, gridColumns, effectiveRows) {
        HomeGridLayoutEngine.computeWidgetSpanBounds(
            providerInfos = providerInfos,
            cellWidthPx = cellWidthPx,
            cellHeightPx = cellHeightPx,
            gridColumns = gridColumns,
            gridRows = effectiveRows,
        )
    }

    var draftCellX by remember(item.id) { mutableIntStateOf(item.cellX) }
    var draftCellY by remember(item.id) { mutableIntStateOf(item.cellY) }
    var draftSpanX by remember(item.id) { mutableIntStateOf(item.spanX) }
    var draftSpanY by remember(item.id) { mutableIntStateOf(item.spanY) }

    LaunchedEffect(item.cellX, item.cellY, item.spanX, item.spanY) {
        draftCellX = item.cellX
        draftCellY = item.cellY
        draftSpanX = item.spanX
        draftSpanY = item.spanY
    }

    val currentOnResizeCommit by rememberUpdatedState(onResizeCommit)
    val currentAllItems by rememberUpdatedState(allPageItems)

    val boxWidthDp = (cellWidthDp * draftSpanX - cellGapDp).coerceAtLeast(1.dp)
    val boxHeightDp = (cellHeightDp * draftSpanY - cellGapDp).coerceAtLeast(1.dp)
    val boxOffsetX = cellWidthDp * draftCellX + cellGapDp / 2f
    val boxOffsetY = cellHeightDp * draftCellY + cellGapDp / 2f
    val handleTouchSize = 40.dp
    val handleOffsetHalf = handleTouchSize / 2f

    var leftDragPx by remember(item.id) { mutableFloatStateOf(0f) }
    var rightDragPx by remember(item.id) { mutableFloatStateOf(0f) }
    var topDragPx by remember(item.id) { mutableFloatStateOf(0f) }
    var bottomDragPx by remember(item.id) { mutableFloatStateOf(0f) }

    fun applyResizeCandidate(newX: Int, newY: Int, newSpanX: Int, newSpanY: Int): Boolean {
        if (newSpanX !in bounds.minSpanX..bounds.maxSpanX) return false
        if (newSpanY !in bounds.minSpanY..bounds.maxSpanY) return false
        val valid = HomeGridLayoutEngine.canPlaceUi(
            items = currentAllItems,
            ignoreId = item.id,
            cellX = newX,
            cellY = newY,
            spanX = newSpanX,
            spanY = newSpanY,
            columns = gridColumns,
            maxRows = effectiveRows,
        )
        if (!valid) return false
        if (newX == draftCellX && newY == draftCellY && newSpanX == draftSpanX && newSpanY == draftSpanY) {
            return false
        }
        draftCellX = newX
        draftCellY = newY
        draftSpanX = newSpanX
        draftSpanY = newSpanY
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnResizeCommit(newX, newY, newSpanX, newSpanY)
        return true
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Active widget outline
        Box(
            modifier = Modifier
                .offset(x = boxOffsetX, y = boxOffsetY)
                .width(boxWidthDp)
                .height(boxHeightDp)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(22.dp),
                ),
        )

        // Floating span indicator + Done pill
        val pillY = if (boxOffsetY > 36.dp) boxOffsetY - 36.dp else boxOffsetY + 8.dp
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xEE1A1C24),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            modifier = Modifier
                .offset(x = (boxOffsetX + boxWidthDp / 2f - 58.dp).coerceAtLeast(8.dp), y = pillY)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onDone),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "$draftSpanX × $draftSpanY • Done",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Finish resize",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        // Top handle (adjusts cellY & spanY, bottom anchored)
        ResizeEdgeHandle(
            isHorizontal = true,
            modifier = Modifier
                .offset(
                    x = boxOffsetX + boxWidthDp / 2f - handleOffsetHalf,
                    y = boxOffsetY - handleOffsetHalf,
                )
                .size(handleTouchSize)
                .pointerInput(item.id, bounds, cellHeightPx) {
                    detectDragGestures(
                        onDragStart = { topDragPx = 0f },
                        onDragEnd = { topDragPx = 0f },
                        onDragCancel = { topDragPx = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            topDragPx += dragAmount.y
                            val steps = (topDragPx / cellHeightPx).roundToInt()
                            if (steps != 0) {
                                val bottomEdge = draftCellY + draftSpanY
                                val targetY = (draftCellY + steps).coerceAtLeast(0)
                                val targetSpanY = (bottomEdge - targetY).coerceIn(bounds.minSpanY, bounds.maxSpanY)
                                val adjustedY = bottomEdge - targetSpanY
                                if (applyResizeCandidate(draftCellX, adjustedY, draftSpanX, targetSpanY)) {
                                    topDragPx = 0f
                                }
                            }
                        },
                    )
                },
        )

        // Bottom handle (adjusts spanY, top anchored)
        ResizeEdgeHandle(
            isHorizontal = true,
            modifier = Modifier
                .offset(
                    x = boxOffsetX + boxWidthDp / 2f - handleOffsetHalf,
                    y = boxOffsetY + boxHeightDp - handleOffsetHalf,
                )
                .size(handleTouchSize)
                .pointerInput(item.id, bounds, cellHeightPx) {
                    detectDragGestures(
                        onDragStart = { bottomDragPx = 0f },
                        onDragEnd = { bottomDragPx = 0f },
                        onDragCancel = { bottomDragPx = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            bottomDragPx += dragAmount.y
                            val steps = (bottomDragPx / cellHeightPx).roundToInt()
                            if (steps != 0) {
                                val targetSpanY = (draftSpanY + steps).coerceIn(bounds.minSpanY, bounds.maxSpanY)
                                if (applyResizeCandidate(draftCellX, draftCellY, draftSpanX, targetSpanY)) {
                                    bottomDragPx = 0f
                                }
                            }
                        },
                    )
                },
        )

        // Left handle (adjusts cellX & spanX, right anchored)
        ResizeEdgeHandle(
            isHorizontal = false,
            modifier = Modifier
                .offset(
                    x = boxOffsetX - handleOffsetHalf,
                    y = boxOffsetY + boxHeightDp / 2f - handleOffsetHalf,
                )
                .size(handleTouchSize)
                .pointerInput(item.id, bounds, cellWidthPx) {
                    detectDragGestures(
                        onDragStart = { leftDragPx = 0f },
                        onDragEnd = { leftDragPx = 0f },
                        onDragCancel = { leftDragPx = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            leftDragPx += dragAmount.x
                            val steps = (leftDragPx / cellWidthPx).roundToInt()
                            if (steps != 0) {
                                val rightEdge = draftCellX + draftSpanX
                                val targetX = (draftCellX + steps).coerceAtLeast(0)
                                val targetSpanX = (rightEdge - targetX).coerceIn(bounds.minSpanX, bounds.maxSpanX)
                                val adjustedX = rightEdge - targetSpanX
                                if (applyResizeCandidate(adjustedX, draftCellY, targetSpanX, draftSpanY)) {
                                    leftDragPx = 0f
                                }
                            }
                        },
                    )
                },
        )

        // Right handle (adjusts spanX, left anchored)
        ResizeEdgeHandle(
            isHorizontal = false,
            modifier = Modifier
                .offset(
                    x = boxOffsetX + boxWidthDp - handleOffsetHalf,
                    y = boxOffsetY + boxHeightDp / 2f - handleOffsetHalf,
                )
                .size(handleTouchSize)
                .pointerInput(item.id, bounds, cellWidthPx) {
                    detectDragGestures(
                        onDragStart = { rightDragPx = 0f },
                        onDragEnd = { rightDragPx = 0f },
                        onDragCancel = { rightDragPx = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            rightDragPx += dragAmount.x
                            val steps = (rightDragPx / cellWidthPx).roundToInt()
                            if (steps != 0) {
                                val targetSpanX = (draftSpanX + steps).coerceIn(bounds.minSpanX, bounds.maxSpanX)
                                if (applyResizeCandidate(draftCellX, draftCellY, targetSpanX, draftSpanY)) {
                                    rightDragPx = 0f
                                }
                            }
                        },
                    )
                },
        )
    }
}

@Composable
private fun ResizeEdgeHandle(
    isHorizontal: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, Color.White),
            modifier = if (isHorizontal) {
                Modifier.size(width = 28.dp, height = 8.dp)
            } else {
                Modifier.size(width = 8.dp, height = 28.dp)
            },
        ) {}
    }
}
