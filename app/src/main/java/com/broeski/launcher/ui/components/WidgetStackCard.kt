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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.broeski.launcher.data.model.WidgetStackItemUi
import com.broeski.launcher.data.model.WidgetStackUi
import com.broeski.launcher.system.LauncherWidgetHost
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetStackCard(
    stack: WidgetStackUi,
    widgetHost: LauncherWidgetHost,
    onEditStack: (WidgetStackUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnEditStack by rememberUpdatedState(onEditStack)
    val items = stack.items
    if (items.isEmpty()) return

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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(stack.heightDp.dp)
            .pointerInput(stack.stackId) {
                detectTapGestures(onLongPress = { currentOnEditStack(stack) })
            },
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = items.size > 1,
                    beyondViewportPageCount = 1,
                    key = { index -> items[index].appWidgetId },
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedWidgetPagerConnection(),
                ) { pageIndex ->
                    val item = items[pageIndex]
                    WidgetStackPageContent(
                        item = item,
                        widgetHost = widgetHost,
                        onLongPress = { currentOnEditStack(stack) },
                    )
                }
            }

            if (items.size > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.36f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .pointerInput(stack.stackId) {
                            detectTapGestures(onLongPress = { currentOnEditStack(stack) })
                        },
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
                                    .clickable {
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
}

@Composable
private fun WidgetStackPageContent(
    item: WidgetStackItemUi,
    widgetHost: LauncherWidgetHost,
    onLongPress: () -> Unit,
) {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val density = LocalDensity.current
    var measuredWidthPx by remember(item.appWidgetId) { mutableIntStateOf(0) }
    var measuredHeightPx by remember(item.appWidgetId) { mutableIntStateOf(0) }

    val providerInfo = remember(item.appWidgetId, item.isAvailable) {
        widgetHost.getAppWidgetInfo(item.appWidgetId)
    }

    if (providerInfo == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable { currentOnLongPress() }
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Widget unavailable",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${item.label} • Tap to edit stack",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                measuredWidthPx = size.width
                measuredHeightPx = size.height
            },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                widgetHost.createHostView(ctx, item.appWidgetId)?.apply {
                    this.onLongPress = { currentOnLongPress() }
                } ?: android.view.View(ctx)
            },
            update = { view ->
                val hostView = view as? com.broeski.launcher.system.LauncherAppWidgetHostView
                    ?: return@AndroidView
                hostView.onLongPress = { currentOnLongPress() }
                if (measuredWidthPx > 0 && measuredHeightPx > 0) {
                    val widthDp = (measuredWidthPx / density.density).roundToInt()
                    val heightDp = (measuredHeightPx / density.density).roundToInt()
                    widgetHost.updateWidgetSize(hostView, widthDp, heightDp)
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
