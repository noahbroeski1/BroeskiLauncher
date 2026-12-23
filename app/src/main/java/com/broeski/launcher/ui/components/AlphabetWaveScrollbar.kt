package com.broeski.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.ScrollbarSide
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun AlphabetWaveScrollbar(
    letters: List<Char>,
    activeLetter: Char?,
    isScrubbing: Boolean,
    onLetterSelected: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
    side: ScrollbarSide = ScrollbarSide.RIGHT,
    position: AlphabetSliderPosition = AlphabetSliderPosition.BOTTOM_RIGHT,
    compactHeightFraction: Float = 0.56f,
) {
    if (letters.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isCompact = position != AlphabetSliderPosition.FULL_HEIGHT
    val effectiveSide = when (position) {
        AlphabetSliderPosition.BOTTOM_LEFT,
        AlphabetSliderPosition.CENTER_LEFT,
        -> ScrollbarSide.LEFT

        AlphabetSliderPosition.BOTTOM_RIGHT,
        AlphabetSliderPosition.CENTER_RIGHT,
        -> ScrollbarSide.RIGHT

        AlphabetSliderPosition.FULL_HEIGHT -> side
    }
    val direction = if (effectiveSide == ScrollbarSide.RIGHT) -1f else 1f
    val containerAlignment = if (effectiveSide == ScrollbarSide.RIGHT) {
        Alignment.CenterEnd
    } else {
        Alignment.CenterStart
    }
    val bubbleAlignment = if (effectiveSide == ScrollbarSide.RIGHT) {
        Alignment.TopEnd
    } else {
        Alignment.TopStart
    }
    val innerVerticalPadDp = if (isCompact) 6.dp else 8.dp
    val innerVerticalPadPx = with(density) { innerVerticalPadDp.toPx() }
    var containerHeightPx by remember { mutableIntStateOf(1) }
    var touchY by remember { mutableFloatStateOf(0f) }

    val currentActiveLetter by rememberUpdatedState(activeLetter)
    val currentIsScrubbing by rememberUpdatedState(isScrubbing)
    val currentOnLetterSelected by rememberUpdatedState(onLetterSelected)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    val activeIndex = remember(letters, activeLetter) {
        if (activeLetter == null) -1 else letters.indexOf(activeLetter)
    }

    fun selectLetterAtY(y: Float) {
        val usableHeight = (containerHeightPx - innerVerticalPadPx * 2f).coerceAtLeast(1f)
        val maxTouchY = (containerHeightPx - innerVerticalPadPx).coerceAtLeast(innerVerticalPadPx)
        val clampedTouch = y.coerceIn(innerVerticalPadPx, maxTouchY)
        touchY = clampedTouch
        val fraction = ((clampedTouch - innerVerticalPadPx) / usableHeight).coerceIn(0f, 0.9999f)
        val index = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[index]
        if (letter != currentActiveLetter || !currentIsScrubbing) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnLetterSelected(letter)
        }
    }

    val safeHeightFraction = compactHeightFraction.coerceIn(0.42f, 0.72f)
    val letterFontSize = if (isCompact) 10.sp else 11.sp
    val letterLineHeight = if (isCompact) 10.sp else 12.sp
    val maxWaveShiftDp = if (isCompact) 24f else 28f

    Box(
        modifier = modifier
            .then(if (isCompact) Modifier else Modifier.fillMaxHeight())
            .width(38.dp)
            .onSizeChanged { containerHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters, innerVerticalPadPx) {
                detectTapGestures(
                    onPress = { offset ->
                        selectLetterAtY(offset.y)
                        tryAwaitRelease()
                        currentOnScrubEnd()
                    },
                )
            }
            .pointerInput(letters, innerVerticalPadPx) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> selectLetterAtY(offset.y) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        selectLetterAtY(change.position.y)
                    },
                    onDragEnd = { currentOnScrubEnd() },
                    onDragCancel = { currentOnScrubEnd() },
                )
            },
        contentAlignment = containerAlignment,
    ) {
        val columnContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = innerVerticalPadDp, horizontal = if (isCompact) 3.dp else 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.forEachIndexed { index, letter ->
                    val distance = if (isScrubbing && activeIndex >= 0) {
                        abs(index - activeIndex)
                    } else {
                        Int.MAX_VALUE
                    }

                    val waveFactor = if (distance <= 3) {
                        (cos(distance * PI / 6.0)).toFloat().coerceAtLeast(0f)
                    } else {
                        0f
                    }

                    val targetOffsetX = (direction * maxWaveShiftDp * waveFactor).dp
                    val targetScale = 1f + (0.45f * waveFactor)

                    val offsetX by animateDpAsState(
                        targetValue = targetOffsetX,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "alphabetOffsetX",
                    )
                    val scale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "alphabetScale",
                    )

                    val isSelected = isScrubbing && index == activeIndex

                    Text(
                        text = letter.toString(),
                        fontSize = letterFontSize,
                        lineHeight = letterLineHeight,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.55f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f,
                            ),
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = if (isCompact) 0.86f else 0.88f)
                        },
                        modifier = Modifier
                            .offset(x = offsetX)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                }
            }
        }

        if (isCompact && safeHeightFraction > 0f) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = if (isScrubbing) 0.34f else 0.20f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .align(containerAlignment)
                    .padding(end = if (effectiveSide == ScrollbarSide.RIGHT) 2.dp else 0.dp, start = if (effectiveSide == ScrollbarSide.LEFT) 2.dp else 0.dp),
            ) {
                columnContent()
            }
        } else {
            columnContent()
        }

        AnimatedVisibility(
            visible = isScrubbing && activeLetter != null,
            enter = scaleIn(initialScale = 0.7f) + fadeIn(),
            exit = scaleOut(targetScale = 0.7f) + fadeOut(),
            modifier = Modifier
                .align(bubbleAlignment)
                .offset {
                    val bubbleSizePx = with(density) { 60.dp.toPx() }
                    val maxY = (containerHeightPx - bubbleSizePx).coerceAtLeast(0f)
                    val minY = -bubbleSizePx * 0.25f
                    val clampedY = (touchY - bubbleSizePx * 0.72f).coerceIn(minY, maxY)
                    IntOffset(
                        x = with(density) { (direction * 92f).dp.roundToPx() },
                        y = clampedY.roundToInt(),
                    )
                },
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.Transparent, CircleShape),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeLetter?.toString().orEmpty(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
