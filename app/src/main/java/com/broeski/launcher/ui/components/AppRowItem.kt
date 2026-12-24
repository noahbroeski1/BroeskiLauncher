package com.broeski.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import kotlin.math.hypot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRowItem(
    app: AppInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconStyle: IconStyle = IconStyle.FULL_COLOR,
    textAlignment: LauncherTextAlignment = LauncherTextAlignment.LEFT,
    isPolicyActive: Boolean = false,
    usageBadge: String? = null,
    isCustomIconPackEnabled: Boolean = false,
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
    onLongClick: (() -> Unit)? = null,
    onDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onDragMove: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
) {
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    val horizontalArrangement = when (textAlignment) {
        LauncherTextAlignment.LEFT -> Arrangement.Start
        LauncherTextAlignment.CENTER -> Arrangement.Center
        LauncherTextAlignment.RIGHT -> Arrangement.End
    }

    val labelAlign = when (textAlignment) {
        LauncherTextAlignment.LEFT -> TextAlign.Start
        LauncherTextAlignment.CENTER -> TextAlign.Center
        LauncherTextAlignment.RIGHT -> TextAlign.End
    }

    val resolvedIconSize = iconSizeDp.coerceIn(
        CustomIconPackConfig.MIN_ICON_SIZE_DP.dp,
        CustomIconPackConfig.MAX_ICON_SIZE_DP.dp,
    )
    val rowVerticalPadding = if (resolvedIconSize >= 56.dp) 8.dp else 10.dp
    val spacing = if (iconStyle == IconStyle.TEXT_ONLY_DOT) 12.dp else 16.dp
    val supportsDrag = onDragStart != null && onDragMove != null && onDragEnd != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                itemCoords = coords
            }
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (supportsDrag) {
                    Modifier
                        .clickable { currentOnClick() }
                        .pointerInput(app.appKey) {
                            var startRootPos = Offset.Zero
                            var accumulated = Offset.Zero
                            var hasDragged = false
                            var endedOrCancelled = false
                            try {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { localOffset ->
                                        val coords = itemCoords
                                        startRootPos = if (coords != null && coords.isAttached) {
                                            coords.localToRoot(localOffset)
                                        } else {
                                            localOffset
                                        }
                                        accumulated = Offset.Zero
                                        hasDragged = false
                                        endedOrCancelled = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        accumulated += dragAmount
                                        val coords = itemCoords
                                        val currentRootPos = if (coords != null && coords.isAttached) {
                                            coords.localToRoot(change.position)
                                        } else {
                                            startRootPos + accumulated
                                        }
                                        if (!hasDragged && hypot(currentRootPos.x - startRootPos.x, currentRootPos.y - startRootPos.y) > touchSlop * 1.25f) {
                                            hasDragged = true
                                            currentOnDragStart?.invoke(app, currentRootPos)
                                        }
                                        if (hasDragged) {
                                            currentOnDragMove?.invoke(currentRootPos)
                                        }
                                    },
                                    onDragEnd = {
                                        endedOrCancelled = true
                                        if (!hasDragged) {
                                            currentOnLongClick?.invoke()
                                        } else {
                                            currentOnDragEnd?.invoke()
                                        }
                                    },
                                    onDragCancel = {
                                        endedOrCancelled = true
                                        if (hasDragged) {
                                            currentOnDragCancel?.invoke()
                                        }
                                    },
                                )
                            } finally {
                                if (hasDragged && !endedOrCancelled) {
                                    hasDragged = false
                                    currentOnDragCancel?.invoke()
                                }
                            }
                        }
                } else {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                },
            )
            .padding(horizontal = 16.dp, vertical = rowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement,
    ) {
        if (textAlignment != LauncherTextAlignment.RIGHT) {
            AppIconOrDot(
                app = app,
                iconStyle = iconStyle,
                monochromeFilter = monochromeFilter,
                isCustomIconPackEnabled = isCustomIconPackEnabled,
                iconSizeDp = resolvedIconSize,
            )
            Spacer(modifier = Modifier.width(spacing))
        }

        if (textAlignment == LauncherTextAlignment.RIGHT) {
            if (usageBadge != null) {
                ScreenTimeBadge(label = usageBadge)
                Spacer(modifier = Modifier.width(6.dp))
            }
            if (isPolicyActive) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Protected by Challenge Gate",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 6f,
                ),
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = labelAlign,
            modifier = Modifier.weight(1f, fill = false),
        )

        if (textAlignment != LauncherTextAlignment.RIGHT) {
            if (isPolicyActive) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Protected by Challenge Gate",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
            }
            if (usageBadge != null) {
                Spacer(modifier = Modifier.width(6.dp))
                ScreenTimeBadge(label = usageBadge)
            }
        }

        if (textAlignment == LauncherTextAlignment.RIGHT) {
            Spacer(modifier = Modifier.width(spacing))
            AppIconOrDot(
                app = app,
                iconStyle = iconStyle,
                monochromeFilter = monochromeFilter,
                isCustomIconPackEnabled = isCustomIconPackEnabled,
                iconSizeDp = resolvedIconSize,
            )
        }
    }
}

@Composable
private fun AppIconOrDot(
    app: AppInfo,
    iconStyle: IconStyle,
    monochromeFilter: ColorFilter,
    isCustomIconPackEnabled: Boolean,
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
) {
    val iconCornerRadius = (iconSizeDp * 0.24f).coerceIn(10.dp, 16.dp)
    when (iconStyle) {
        IconStyle.TEXT_ONLY_DOT -> {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (app.isPinnedFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.78f)
                        },
                    ),
            )
        }

        IconStyle.FULL_COLOR,
        IconStyle.MONOCHROME,
        -> {
            val filter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = filter,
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
}
