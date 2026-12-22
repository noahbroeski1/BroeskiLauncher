package com.broeski.launcher.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

fun Modifier.swipeDownNotificationGesture(
    enabled: Boolean = true,
    triggerDistanceDp: Dp = 64.dp,
    onTrigger: () -> Unit,
): Modifier = composed {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val density = LocalDensity.current
    val triggerDistancePx = remember(density, triggerDistanceDp) {
        with(density) { triggerDistanceDp.toPx() }
    }

    pointerInput(triggerDistancePx) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEnabled) return@awaitEachGesture
            val startPos = down.position
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!currentEnabled || !change.pressed || change.isConsumed) break

                val dx = change.position.x - startPos.x
                val dy = change.position.y - startPos.y

                if (abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                    // Let HorizontalPager own horizontal swipes.
                    break
                }
                if (dy < -touchSlop) {
                    break
                }
                if (dy >= triggerDistancePx && dy > abs(dx) * 1.4f) {
                    change.consume()
                    currentOnTrigger()
                    break
                }
            }
        }
    }
}

private class NestedPullDownState {
    var accumulatedPullDownPx: Float = 0f
    var sawListScroll: Boolean = false
    var triggered: Boolean = false

    fun reset(initiallyCanScrollUp: Boolean) {
        accumulatedPullDownPx = 0f
        sawListScroll = initiallyCanScrollUp
        triggered = false
    }
}

fun Modifier.nestedSwipeDownNotificationGesture(
    canScrollUp: () -> Boolean,
    enabled: Boolean = true,
    triggerDistanceDp: Dp = 64.dp,
    onTrigger: () -> Unit,
): Modifier = composed {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentCanScrollUp by rememberUpdatedState(canScrollUp)
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val density = LocalDensity.current
    val triggerDistancePx = remember(density, triggerDistanceDp) {
        with(density) { triggerDistanceDp.toPx() }
    }
    val flingVelocityThresholdPx = remember(density) {
        with(density) { 450.dp.toPx() }
    }
    val minFlingPullPx = remember(density) {
        with(density) { 20.dp.toPx() }
    }
    val pullState = remember { NestedPullDownState() }

    val connection = remember(triggerDistancePx, flingVelocityThresholdPx, minFlingPullPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!currentEnabled) return Offset.Zero

                if (abs(consumed.y) > 0.5f) {
                    pullState.sawListScroll = true
                    pullState.accumulatedPullDownPx = 0f
                    return Offset.Zero
                }

                if (
                    source == NestedScrollSource.UserInput &&
                    !pullState.triggered &&
                    !pullState.sawListScroll &&
                    !currentCanScrollUp() &&
                    available.y > 0f &&
                    abs(available.y) >= abs(available.x)
                ) {
                    pullState.accumulatedPullDownPx += available.y
                    if (pullState.accumulatedPullDownPx >= triggerDistancePx) {
                        pullState.triggered = true
                        currentOnTrigger()
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (
                    currentEnabled &&
                    !pullState.triggered &&
                    !pullState.sawListScroll &&
                    !currentCanScrollUp() &&
                    available.y > flingVelocityThresholdPx &&
                    pullState.accumulatedPullDownPx > minFlingPullPx
                ) {
                    pullState.triggered = true
                    currentOnTrigger()
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pullState.reset(initiallyCanScrollUp = false)
                return Velocity.Zero
            }
        }
    }

    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (currentEnabled && event.type == PointerEventType.Press) {
                    pullState.reset(initiallyCanScrollUp = currentCanScrollUp())
                }
            }
        }
    }.nestedScroll(connection)
}
