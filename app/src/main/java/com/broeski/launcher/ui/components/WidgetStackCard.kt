package com.broeski.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.system.LauncherAppWidgetHostView
import com.broeski.launcher.system.LauncherWidgetHost
import kotlin.math.abs
import kotlinx.coroutines.launch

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
    isEditing: Boolean = false,
) {
    val currentOnLongPress by rememberUpdatedState(onLongPressStack)
    val items = stack.items
    if (items.isEmpty()) return

    val longPressModifier = if (!isInteractionBlocked) {
        Modifier.pointerInput(stack.stackId) {
            detectTapGestures(onLongPress = { currentOnLongPress() })
        }
    } else {
        Modifier
    }

    if (items.size == 1) {
        val item = items.first()
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(longPressModifier),
        ) {
            HostedAppWidgetView(
                appWidgetId = item.appWidgetId,
                label = item.label,
                targetWidthDp = targetWidthDp,
                targetHeightDp = targetHeightDp,
                widgetHost = widgetHost,
                onLongPress = { currentOnLongPress() },
                isInteractionBlocked = isInteractionBlocked,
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
        if (pagerState.currentPage >= items.size) {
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
        modifier = modifier
            .fillMaxSize()
            .then(longPressModifier),
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.24f),
        border = if (borderColor.alpha > 0f) BorderStroke(1.dp, borderColor) else null,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isInteractionBlocked,
                    beyondViewportPageCount = 1,
                    key = { index -> items[index].appWidgetId },
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedWidgetPagerConnection(),
                ) { pageIndex ->
                    val item = items[pageIndex]
                    HostedAppWidgetView(
                        appWidgetId = item.appWidgetId,
                        label = item.label,
                        targetWidthDp = targetWidthDp,
                        targetHeightDp = targetHeightDp,
                        widgetHost = widgetHost,
                        onLongPress = { currentOnLongPress() },
                        isInteractionBlocked = isInteractionBlocked,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.36f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .then(longPressModifier),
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
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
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
) {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    var lastSentSize by remember(appWidgetId) { mutableStateOf(0 to 0) }
    val providerInfo = remember(appWidgetId) {
        widgetHost.getAppWidgetInfo(appWidgetId)
    }

    if (providerInfo == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .clickable(enabled = !isInteractionBlocked) { currentOnLongPress() }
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
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                widgetHost.createHostView(ctx, appWidgetId)?.apply {
                    this.onLongPress = if (isInteractionBlocked) null else ({ currentOnLongPress() })
                } ?: android.view.View(ctx)
            },
            update = { view ->
                val hostView = view as? LauncherAppWidgetHostView ?: return@AndroidView
                hostView.onLongPress = if (isInteractionBlocked) null else ({ currentOnLongPress() })
                val nextSize = targetWidthDp to targetHeightDp
                if (targetWidthDp > 0 && targetHeightDp > 0 && nextSize != lastSentSize) {
                    lastSentSize = nextSize
                    widgetHost.updateWidgetSize(hostView, targetWidthDp, targetHeightDp)
                }
            },
        )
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
