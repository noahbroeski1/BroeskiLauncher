package com.broeski.launcher.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.List
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.DockBackgroundStyle
import com.broeski.launcher.data.model.DockConfig
import com.broeski.launcher.data.model.IconStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeDockBar(
    dockApps: List<AppInfo>,
    dockConfig: DockConfig,
    iconStyle: IconStyle,
    showAppListShortcut: Boolean,
    resolveUsageBadge: (AppInfo) -> String?,
    onLaunchApp: (AppInfo) -> Unit,
    onDockAppLongClick: (AppInfo, Int) -> Unit,
    onOpenAppList: () -> Unit,
    modifier: Modifier = Modifier,
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
    isCustomIconPackEnabled: Boolean = false,
    applyNavigationBarsPadding: Boolean = true,
    onRequestSearch: (() -> Unit)? = null,
) {
    val visibleApps = remember(dockApps, dockConfig.maxItems) {
        dockApps.take(dockConfig.maxItems.coerceIn(DockConfig.MIN_ITEMS, DockConfig.MAX_ITEMS))
    }
    if (visibleApps.isEmpty()) return

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val cornerRadius = dockConfig.cornerRadiusDp
        .coerceIn(DockConfig.MIN_CORNER_RADIUS_DP, DockConfig.MAX_CORNER_RADIUS_DP)
        .dp
    val shape = RoundedCornerShape(cornerRadius)

    val containerColor = when (dockConfig.backgroundStyle) {
        DockBackgroundStyle.TRANSPARENT -> Color.Transparent
        DockBackgroundStyle.FROSTED_GLASS -> Color.Transparent
        DockBackgroundStyle.SOLID_SURFACE -> Color(0xF01C1F28)
    }
    val border = when (dockConfig.backgroundStyle) {
        DockBackgroundStyle.TRANSPARENT -> null
        DockBackgroundStyle.FROSTED_GLASS -> BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
        DockBackgroundStyle.SOLID_SURFACE -> BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    }
    val shadowElevation = when (dockConfig.backgroundStyle) {
        DockBackgroundStyle.SOLID_SURFACE -> 6.dp
        DockBackgroundStyle.FROSTED_GLASS,
        DockBackgroundStyle.TRANSPARENT,
        -> 0.dp
    }
    val frostedBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color(0x5A161922),
            ),
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
            )
            .then(
                if (applyNavigationBarsPadding) {
                    Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val maxDockWidth = maxWidth
        val totalSlots = visibleApps.size + if (showAppListShortcut) 1 else 0
        val pillHorizontalPadding = 12.dp
        val itemSpacing = 6.dp
        val availableForSlots = (maxDockWidth - pillHorizontalPadding * 2 - itemSpacing * (totalSlots - 1).coerceAtLeast(0))
            .coerceAtLeast(0.dp)
        val targetDockIconSize = iconSizeDp.coerceIn(40.dp, 58.dp)
        val idealSlotWidth = if (dockConfig.showLabels) {
            (targetDockIconSize + 14.dp).coerceAtLeast(60.dp)
        } else {
            (targetDockIconSize + 8.dp).coerceAtLeast(50.dp)
        }
        val slotWidth = if (totalSlots > 0) {
            minOf(idealSlotWidth, availableForSlots / totalSlots).coerceAtLeast(34.dp)
        } else {
            idealSlotWidth
        }
        val iconSize = minOf(targetDockIconSize, (slotWidth - 4.dp).coerceAtLeast(26.dp))
        val iconCornerRadius = (iconSize * 0.24f).coerceIn(10.dp, 14.dp)
        val appsGlyphSize = (iconSize * 0.44f).coerceIn(18.dp, 24.dp)
        val maxTextChipWidth = if (totalSlots > 0) {
            (availableForSlots / totalSlots).coerceAtLeast(48.dp)
        } else {
            120.dp
        }

        Surface(
            modifier = Modifier
                .wrapContentWidth()
                .widthIn(max = maxDockWidth)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = shadowElevation,
        ) {
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .then(
                        if (dockConfig.backgroundStyle == DockBackgroundStyle.FROSTED_GLASS) {
                            Modifier.background(frostedBrush, shape = shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = pillHorizontalPadding, vertical = if (dockConfig.showLabels) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
            ) {
                visibleApps.forEachIndexed { index, app ->
                    val usageBadge = resolveUsageBadge(app)
                    when (iconStyle) {
                        IconStyle.TEXT_ONLY_DOT -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .widthIn(max = maxTextChipWidth)
                                    .clip(RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onDockAppLongClick(app, index) },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (app.isPinnedFavorite) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    Color.White.copy(alpha = 0.8f)
                                                },
                                            ),
                                    )
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (usageBadge != null) {
                                        ScreenTimeBadge(label = usageBadge, compact = true)
                                    }
                                }
                            }
                        }

                        IconStyle.FULL_COLOR,
                        IconStyle.MONOCHROME,
                        -> {
                            val filter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(slotWidth)
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onDockAppLongClick(app, index) },
                                    )
                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(iconSize + 2.dp),
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            colorFilter = filter,
                                            modifier = Modifier
                                                .size(iconSize)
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
                                                .size(iconSize)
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
                                    if (usageBadge != null) {
                                        ScreenTimeBadge(
                                            label = usageBadge,
                                            compact = true,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 1.dp),
                                        )
                                    }
                                }
                                if (dockConfig.showLabels) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.65f),
                                                offset = Offset(0f, 1f),
                                                blurRadius = 4f,
                                            ),
                                        ),
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAppListShortcut) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(slotWidth)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = {
                                if (onRequestSearch != null) {
                                    onRequestSearch()
                                } else {
                                    onOpenAppList()
                                }
                            })
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.size(iconSize),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.List,
                                    contentDescription = "Open App List",
                                    tint = Color.White,
                                    modifier = Modifier.size(appsGlyphSize),
                                )
                            }
                        }
                        if (dockConfig.showLabels) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Apps",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        offset = Offset(0f, 1f),
                                        blurRadius = 4f,
                                    ),
                                ),
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
