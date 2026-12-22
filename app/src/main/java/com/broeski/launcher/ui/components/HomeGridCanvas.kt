package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost
import kotlin.math.hypot
import kotlin.math.roundToInt

data class HomeGridDropMetrics(
    val pageId: String,
    val boundsInRoot: Rect,
    val columns: Int,
    val rows: Int,
    val cellWidthPx: Float,
    val cellHeightPx: Float,
)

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
    hoveredDropCell: Pair<Int, Int>?,
    isDraggingExternalApp: Boolean,
    onGridMetricsChanged: (HomeGridDropMetrics) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppGridContextMenu: (HomeGridItemUi, AppInfo) -> Unit,
    onOpenWidgetContextMenu: (HomeGridItemUi) -> Unit,
    onResizeItem: (gridItemId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onMoveItem: (gridItemId: String, cellX: Int, cellY: Int) -> Unit,
    onFinishResize: () -> Unit,
    onSwipeDown: () -> Unit,
    onBackgroundLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cellGapDp = 8.dp
    val innerPadDp = 4.dp
    val minCellHeightDp = 84.dp

    val resizingItem = resizingGridItemId?.let { id -> items.firstOrNull { it.id == id } }
    val isResizingThisPage = resizingItem != null
    var movingItemId by remember { mutableStateOf<String?>(null) }
    var movingPreviewCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val effectiveRows = remember(gridSpec.rows, items, isResizingThisPage) {
        val maxOccupied = items.maxOfOrNull { it.cellY + it.spanY } ?: 0
        val extraRow = if (isResizingThisPage) 1 else 0
        maxOf(gridSpec.rows, maxOccupied + extraRow)
    }

    val showGuides = isResizingThisPage || isDraggingExternalApp || movingItemId != null
    val currentOnGridMetricsChanged by rememberUpdatedState(onGridMetricsChanged)
    val currentOnBackgroundLongPress by rememberUpdatedState(onBackgroundLongPress)
    val currentOnOpenWidgetContextMenu by rememberUpdatedState(onOpenWidgetContextMenu)
    val gesturesEnabled = !isResizingThisPage && !isDraggingExternalApp && movingItemId == null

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
                    .fillMaxWidth()
                    .height(canvasHeightDp)
                    .onGloballyPositioned { coords ->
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
                            Modifier.pointerInput(gesturesEnabled) {
                                if (gesturesEnabled) {
                                    detectTapGestures(onLongPress = { currentOnBackgroundLongPress() })
                                }
                            }
                        },
                    ),
            ) {
                // Faint grid guides while resizing or dragging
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
                if (hoveredDropCell != null && isDraggingExternalApp) {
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

                // Internal drag-to-move preview indicator
                if (movingItemId != null && movingPreviewCell != null) {
                    val (mx, my) = movingPreviewCell!!
                    if (mx in 0 until gridSpec.columns && my in 0 until effectiveRows) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = cellWidthDp * mx + cellGapDp / 2f,
                                    y = cellHeightDp * my + cellGapDp / 2f,
                                )
                                .width((cellWidthDp - cellGapDp).coerceAtLeast(1.dp))
                                .height((cellHeightDp - cellGapDp).coerceAtLeast(1.dp))
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(18.dp),
                                ),
                        )
                    }
                }

                // Render grid items
                items.forEach { item ->
                    val effSpanX = item.spanX.coerceIn(1, gridSpec.columns)
                    val effSpanY = item.spanY.coerceAtLeast(1)
                    val effCellX = item.cellX.coerceIn(0, (gridSpec.columns - effSpanX).coerceAtLeast(0))
                    val effCellY = item.cellY.coerceAtLeast(0)
                    val itemWidthDp = (cellWidthDp * effSpanX - cellGapDp).coerceAtLeast(1.dp)
                    val itemHeightDp = (cellHeightDp * effSpanY - cellGapDp).coerceAtLeast(1.dp)
                    val itemOffsetX = cellWidthDp * effCellX + cellGapDp / 2f
                    val itemOffsetY = cellHeightDp * effCellY + cellGapDp / 2f
                    val isBeingResized = item.id == resizingGridItemId

                    Box(
                        modifier = Modifier
                            .offset(x = itemOffsetX, y = itemOffsetY)
                            .width(itemWidthDp)
                            .height(itemHeightDp)
                            .zIndex(if (isBeingResized) 10f else 1f),
                    ) {
                        when (item.itemType) {
                            HomeGridItemType.APP,
                            HomeGridItemType.SHORTCUT,
                            -> {
                                val app = item.app
                                if (app != null) {
                                    HomeGridAppTile(
                                        item = item,
                                        app = app,
                                        iconStyle = activeTheme.iconStyle,
                                        isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                        isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                                        usageBadge = resolveUsageBadge(app),
                                        cellWidthPx = cellWidthPx,
                                        cellHeightPx = cellHeightPx,
                                        allPageItems = items,
                                        columns = gridSpec.columns,
                                        rows = effectiveRows,
                                        isInteractionBlocked = isResizingThisPage || isDraggingExternalApp,
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onOpenAppGridContextMenu(item, app) },
                                        onMoveStart = {
                                            movingItemId = item.id
                                            movingPreviewCell = effCellX to effCellY
                                        },
                                        onMovePreview = { cellX, cellY ->
                                            movingPreviewCell = cellX to cellY
                                        },
                                        onMoveCommit = { cellX, cellY ->
                                            movingItemId = null
                                            movingPreviewCell = null
                                            if (cellX != effCellX || cellY != effCellY) {
                                                onMoveItem(item.id, cellX, cellY)
                                            }
                                        },
                                        onMoveCancel = {
                                            movingItemId = null
                                            movingPreviewCell = null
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
                                val isBlocked = isResizingThisPage || isDraggingExternalApp
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (!isBlocked) {
                                                Modifier.pointerInput(item.id, item) {
                                                    detectTapGestures(
                                                        onLongPress = { currentOnOpenWidgetContextMenu(item) },
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            },
                                        ),
                                ) {
                                    if (singleWidget != null) {
                                        HostedAppWidgetView(
                                            appWidgetId = singleWidget.appWidgetId,
                                            label = singleWidget.label,
                                            targetWidthDp = widgetWidthDp,
                                            targetHeightDp = widgetHeightDp,
                                            widgetHost = widgetHost,
                                            onLongPress = { currentOnOpenWidgetContextMenu(item) },
                                            isInteractionBlocked = isBlocked,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable(enabled = !isResizingThisPage) {
                                                    currentOnOpenWidgetContextMenu(item)
                                                },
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
                                        onLongPressStack = { currentOnOpenWidgetContextMenu(item) },
                                        isInteractionBlocked = isResizingThisPage || isDraggingExternalApp,
                                        isEditing = isBeingResized,
                                    )
                                }
                            }
                        }
                    }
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
                    .verticalScroll(state = scrollState, enabled = !isResizingThisPage),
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
private fun HomeGridAppTile(
    item: HomeGridItemUi,
    app: AppInfo,
    iconStyle: IconStyle,
    isCustomIconPackEnabled: Boolean,
    isPolicyActive: Boolean,
    usageBadge: String?,
    cellWidthPx: Float,
    cellHeightPx: Float,
    allPageItems: List<HomeGridItemUi>,
    columns: Int,
    rows: Int,
    isInteractionBlocked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveStart: () -> Unit,
    onMovePreview: (Int, Int) -> Unit,
    onMoveCommit: (Int, Int) -> Unit,
    onMoveCancel: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val iconFilter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnMoveStart by rememberUpdatedState(onMoveStart)
    val currentOnMovePreview by rememberUpdatedState(onMovePreview)
    val currentOnMoveCommit by rememberUpdatedState(onMoveCommit)
    val currentOnMoveCancel by rememberUpdatedState(onMoveCancel)
    val currentItems by rememberUpdatedState(allPageItems)

    var dragOffset by remember(item.id) { mutableStateOf(Offset.Zero) }
    var isDragging by remember(item.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .zIndex(if (isDragging) 20f else 1f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDragging) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .then(
                if (!isInteractionBlocked) {
                    Modifier
                        .clickable { currentOnClick() }
                        .pointerInput(item.id, item.cellX, item.cellY, cellWidthPx, cellHeightPx) {
                            var accumulated = Offset.Zero
                            var startedMove = false
                            var lastTargetCell = item.cellX to item.cellY

                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    accumulated = Offset.Zero
                                    startedMove = false
                                    lastTargetCell = item.cellX to item.cellY
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulated += dragAmount
                                    if (!startedMove && hypot(accumulated.x, accumulated.y) > touchSlop * 1.2f) {
                                        startedMove = true
                                        isDragging = true
                                        currentOnMoveStart()
                                    }
                                    if (startedMove) {
                                        dragOffset = accumulated
                                        val deltaX = (accumulated.x / cellWidthPx).roundToInt()
                                        val deltaY = (accumulated.y / cellHeightPx).roundToInt()
                                        val candidateX = (item.cellX + deltaX).coerceIn(0, (columns - 1).coerceAtLeast(0))
                                        val candidateY = (item.cellY + deltaY).coerceIn(0, (rows - 1).coerceAtLeast(0))
                                        val canPlaceHere = HomeGridLayoutEngine.canPlaceUi(
                                            items = currentItems,
                                            ignoreId = item.id,
                                            cellX = candidateX,
                                            cellY = candidateY,
                                            spanX = 1,
                                            spanY = 1,
                                            columns = columns,
                                            maxRows = rows,
                                        )
                                        if (canPlaceHere) {
                                            lastTargetCell = candidateX to candidateY
                                            currentOnMovePreview(candidateX, candidateY)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    dragOffset = Offset.Zero
                                    isDragging = false
                                    if (!startedMove) {
                                        currentOnLongClick()
                                    } else {
                                        currentOnMoveCommit(lastTargetCell.first, lastTargetCell.second)
                                    }
                                },
                                onDragCancel = {
                                    dragOffset = Offset.Zero
                                    isDragging = false
                                    if (startedMove) {
                                        currentOnMoveCancel()
                                    }
                                },
                            )
                        }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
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
                                .size(44.dp)
                                .then(
                                    if (isCustomIconPackEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(12.dp))
                                    },
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                .padding(top = 6.dp),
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
