package com.broeski.launcher.ui.components

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.system.WidgetDragHostContainer
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetStackCard(
    stack: WidgetStackUi,
    widgetHost: LauncherWidgetHost,
    targetWidthDp: Int,
    targetHeightDp: Int,
    onLongPressStack: () -> Unit,
    modifier: Modifier = Modifier,
    isInteractionBlocked: Boolean = false,
    isBeingDragged: Boolean = false,
    isArmedForDrag: Boolean = false,
    isEditing: Boolean = false,
    onLongPressArmedChanged: ((Boolean) -> Unit)? = null,
    onLongPressDragStart: ((startRootPos: Offset, currentRootPos: Offset) -> Unit)? = null,
    onLongPressDragMove: ((currentRootPos: Offset) -> Unit)? = null,
    onLongPressDragEnd: (() -> Unit)? = null,
    onLongPressDragCancel: (() -> Unit)? = null,
) {
    val currentOnLongPress by rememberUpdatedState(onLongPressStack)

    val items = stack.items
    if (items.isEmpty()) return

    val childTouchBlocked = isInteractionBlocked && !isBeingDragged && !isArmedForDrag

    if (items.size == 1) {
        val item = items.first()
        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            HostedAppWidgetView(
                appWidgetId = item.appWidgetId,
                label = item.label,
                targetWidthDp = targetWidthDp,
                targetHeightDp = targetHeightDp,
                widgetHost = widgetHost,
                onLongPress = { currentOnLongPress() },
                isInteractionBlocked = childTouchBlocked,
                isBeingDragged = isBeingDragged,
                isArmedForDrag = isArmedForDrag,
                onLongPressArmedChanged = onLongPressArmedChanged,
                onLongPressDragStart = onLongPressDragStart,
                onLongPressDragMove = onLongPressDragMove,
                onLongPressDragEnd = onLongPressDragEnd,
                onLongPressDragCancel = onLongPressDragCancel,
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { items.size },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(items.size) {
        if (items.isNotEmpty() && pagerState.currentPage >= items.size) {
            pagerState.scrollToPage((items.size - 1).coerceAtLeast(0))
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (pagerState.isScrollInProgress || isEditing) {
            Color.White.copy(alpha = 0.22f)
        } else {
            Color.Transparent
        },
        label = "stackBorderColor",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.24f),
        border = if (borderColor.alpha > 0f) BorderStroke(1.dp, borderColor) else null,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isInteractionBlocked && !isBeingDragged && !isArmedForDrag,
                    beyondViewportPageCount = 1,
                    key = { index -> items.getOrNull(index)?.appWidgetId ?: "stack_item_$index" },
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedWidgetPagerConnection(),
                ) { pageIndex ->
                    val item = items.getOrNull(pageIndex) ?: return@HorizontalPager
                    HostedAppWidgetView(
                        appWidgetId = item.appWidgetId,
                        label = item.label,
                        targetWidthDp = targetWidthDp,
                        targetHeightDp = targetHeightDp,
                        widgetHost = widgetHost,
                        onLongPress = { currentOnLongPress() },
                        isInteractionBlocked = childTouchBlocked,
                        isBeingDragged = isBeingDragged,
                        isArmedForDrag = isArmedForDrag,
                        onLongPressArmedChanged = onLongPressArmedChanged,
                        onLongPressDragStart = onLongPressDragStart,
                        onLongPressDragMove = onLongPressDragMove,
                        onLongPressDragEnd = onLongPressDragEnd,
                        onLongPressDragCancel = onLongPressDragCancel,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.36f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(items.size) { index ->
                        val isSelected = index == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (isSelected) 14.dp else 5.dp,
                            label = "stackDotWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White.copy(alpha = 0.42f)
                            },
                            label = "stackDotColor",
                        )
                        Box(
                            modifier = Modifier
                                .size(width = width, height = 5.dp)
                                .clip(if (isSelected) RoundedCornerShape(3.dp) else CircleShape)
                                .background(color)
                                .clickable(enabled = !isInteractionBlocked) {
                                    if (items.isNotEmpty()) {
                                        val safeIndex = index.coerceIn(0, items.lastIndex)
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(safeIndex)
                                        }
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HostedAppWidgetView(
    appWidgetId: Int,
    label: String,
    targetWidthDp: Int,
    targetHeightDp: Int,
    widgetHost: LauncherWidgetHost,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    isInteractionBlocked: Boolean = false,
    isBeingDragged: Boolean = false,
    isArmedForDrag: Boolean = false,
    onLongPressArmedChanged: ((Boolean) -> Unit)? = null,
    onLongPressDragStart: ((startRootPos: Offset, currentRootPos: Offset) -> Unit)? = null,
    onLongPressDragMove: ((currentRootPos: Offset) -> Unit)? = null,
    onLongPressDragEnd: (() -> Unit)? = null,
    onLongPressDragCancel: (() -> Unit)? = null,
) {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnLongPressArmedChanged by rememberUpdatedState(onLongPressArmedChanged)
    val currentOnDragStart by rememberUpdatedState(onLongPressDragStart)
    val currentOnDragMove by rememberUpdatedState(onLongPressDragMove)
    val currentOnDragEnd by rememberUpdatedState(onLongPressDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onLongPressDragCancel)
    val isTouchBlocked = isInteractionBlocked && !isBeingDragged && !isArmedForDrag
    val currentIsTouchBlocked by rememberUpdatedState(isTouchBlocked)
    val composeView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val locBuffer = remember { IntArray(2) }
    var lastSentSize by remember(appWidgetId) { mutableStateOf(0 to 0) }
    var placeholderCoords by remember(appWidgetId) { mutableStateOf<LayoutCoordinates?>(null) }
    val providerInfo = remember(appWidgetId) {
        widgetHost.getAppWidgetInfo(appWidgetId)
    }

    fun rawToRoot(rawX: Float, rawY: Float): Offset {
        composeView.getLocationOnScreen(locBuffer)
        return Offset(rawX - locBuffer[0].toFloat(), rawY - locBuffer[1].toFloat())
    }

    if (providerInfo == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { placeholderCoords = it }
                .pointerInput(appWidgetId) {
                    val longPressTimeoutMs = viewConfig.longPressTimeoutMillis
                    val touchSlop = viewConfig.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (currentIsTouchBlocked) return@awaitEachGesture
                        down.consume()
                        val downLocal = down.position
                        var lastLocal = downLocal
                        var liftedBeforeTimeout = false
                        var cancelled = false

                        val result = withTimeoutOrNull(longPressTimeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || change.isConsumed || event.changes.count { it.pressed } > 1) {
                                    cancelled = true
                                    break
                                }
                                if (!change.pressed) {
                                    change.consume()
                                    liftedBeforeTimeout = true
                                    break
                                }
                                lastLocal = change.position
                                if (hypot(change.position.x - downLocal.x, change.position.y - downLocal.y) > touchSlop) {
                                    cancelled = true
                                    break
                                }
                            }
                        }

                        if (liftedBeforeTimeout) {
                            currentOnLongPress()
                            return@awaitEachGesture
                        }
                        if (cancelled || result != null) return@awaitEachGesture
                        if (currentIsTouchBlocked) return@awaitEachGesture

                        val coords = placeholderCoords
                        val startRoot = if (coords != null && coords.isAttached) {
                            coords.localToRoot(lastLocal)
                        } else {
                            lastLocal
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnLongPressArmedChanged?.invoke(true)

                        var startedDrag = false
                        var completed = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val activeCoords = placeholderCoords
                                val currentRoot = if (activeCoords != null && activeCoords.isAttached) {
                                    activeCoords.localToRoot(change.position)
                                } else {
                                    change.position
                                }
                                if (!change.pressed) {
                                    change.consume()
                                    completed = true
                                    if (startedDrag) {
                                        currentOnDragEnd?.invoke()
                                    } else {
                                        currentOnLongPress()
                                    }
                                    break
                                }
                                change.consume()
                                if (!startedDrag &&
                                    hypot(currentRoot.x - startRoot.x, currentRoot.y - startRoot.y) > touchSlop
                                ) {
                                    startedDrag = true
                                    currentOnDragStart?.invoke(startRoot, currentRoot)
                                } else if (startedDrag) {
                                    currentOnDragMove?.invoke(currentRoot)
                                }
                            }
                        } finally {
                            currentOnLongPressArmedChanged?.invoke(false)
                            if (!completed && startedDrag) {
                                currentOnDragCancel?.invoke()
                            }
                        }
                    }
                }
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Widget unavailable",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$label • Long-press to manage",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        key(appWidgetId) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WidgetDragHostContainer(ctx).apply {
                        this.isTouchBlocked = isTouchBlocked
                        this.onLongPress = { currentOnLongPress() }
                        this.onLongPressArmedChanged = { armed ->
                            currentOnLongPressArmedChanged?.invoke(armed)
                        }
                        this.onLongPressDragStart = { sRawX, sRawY, cRawX, cRawY ->
                            currentOnDragStart?.invoke(rawToRoot(sRawX, sRawY), rawToRoot(cRawX, cRawY))
                        }
                        this.onLongPressDragMove = { rawX, rawY ->
                            currentOnDragMove?.invoke(rawToRoot(rawX, rawY))
                        }
                        this.onLongPressDragEnd = { currentOnDragEnd?.invoke() }
                        this.onLongPressDragCancel = { currentOnDragCancel?.invoke() }

                        widgetHost.createHostView(ctx, appWidgetId)?.let { hostView ->
                            addView(
                                hostView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    }
                },
                update = { container ->
                    container.isTouchBlocked = isTouchBlocked
                    val hostView = container.getChildAt(0) as? AppWidgetHostView ?: return@AndroidView
                    val nextSize = targetWidthDp to targetHeightDp
                    if (targetWidthDp > 0 && targetHeightDp > 0 && nextSize != lastSentSize) {
                        lastSentSize = nextSize
                        widgetHost.updateWidgetSize(hostView, targetWidthDp, targetHeightDp)
                    }
                },
            )
        }
    }
}

private class NestedWidgetPagerState {
    var innerConsumedHorizontal: Boolean = false

    fun reset() {
        innerConsumedHorizontal = false
    }
}

/**
 * Isolates inner widget stack horizontal drags from the outer Home HorizontalPager:
 * - If the inner pager actually scrolled during a gesture, consume any remaining horizontal
 *   overscroll/fling so it does not bleed into the outer Home pager.
 * - If the gesture started at the first/last widget and pushed outward (inner consumed == 0),
 *   leave available horizontal delta unconsumed so the outer Home pager receives it seamlessly.
 */
private fun Modifier.nestedWidgetPagerConnection(): Modifier = composed {
    val state = remember { NestedWidgetPagerState() }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (abs(consumed.x) > 0.5f) {
                    state.innerConsumedHorizontal = true
                }
                return if (state.innerConsumedHorizontal && available.x != 0f) {
                    Offset(available.x, 0f)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                val shouldConsume = (state.innerConsumedHorizontal || abs(consumed.x) > 0.5f) &&
                    available.x != 0f
                state.reset()
                return if (shouldConsume) {
                    Velocity(available.x, 0f)
                } else {
                    Velocity.Zero
                }
            }
        }
    }

    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press) {
                    state.reset()
                }
            }
        }
    }.nestedScroll(connection)
}
