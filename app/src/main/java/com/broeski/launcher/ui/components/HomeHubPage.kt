package com.broeski.launcher.ui.components

import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.GridDropPreview
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.PromoOffenderItem
import androidx.compose.ui.geometry.Rect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun rememberCurrentTimeMillis(): Long {
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            val millisUntilNextMinute = 60_000L - (now % 60_000L)
            delay(millisUntilNextMinute)
            currentTimeMillis = System.currentTimeMillis()
        }
    }
    return currentTimeMillis
}

@Composable
private fun rememberBatteryPercent(): Int? {
    val context = LocalContext.current
    var batteryPercent by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(context) {
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        while (true) {
            val level = runCatching {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            }.getOrNull()
            batteryPercent = level?.takeIf { it in 0..100 }
            delay(60_000L)
        }
    }
    return batteryPercent
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeHubPage(
    pageId: String,
    favoriteApps: List<AppInfo>,
    promoOffenders: List<PromoOffenderItem>,
    gridItems: List<HomeGridItemUi>,
    appPolicies: Map<String, AppPolicy>,
    widgetHost: LauncherWidgetHost,
    activeTheme: LauncherTheme,
    isWideLayout: Boolean,
    showAppListShortcut: Boolean,
    totalAppCount: Int,
    resizingGridItemId: String?,
    movingGridItem: HomeGridItemUi?,
    activeGridDrag: ActiveGridDragState?,
    dropPreview: GridDropPreview?,
    confirmedMergeTargetId: String?,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    isActiveHubPage: Boolean,
    hoveredDropCell: Pair<Int, Int>?,
    isDraggingExternalApp: Boolean,
    onGridMetricsChanged: (HomeGridDropMetrics) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenHomeFolder: (HomeGridItemUi) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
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
    onOpenAppList: () -> Unit,
    onOpenSettings: () -> Unit,
    onEmptySpaceLongPress: () -> Unit,
    onDateClick: () -> Unit,
    onClockClick: () -> Unit,
    onSwipeDown: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier,
    resolveUsageBadge: (AppInfo) -> String? = { null },
    onRequestSearch: (() -> Unit)? = null,
) {
    val gridSpec = remember(isWideLayout) {
        HomeGridSpec.forPage(isMainHub = true, isWideLayout = isWideLayout)
    }
    val isGridDragOrMoveActive = movingGridItem != null || activeGridDrag != null
    val gesturesEnabled = resizingGridItemId == null && !isDraggingExternalApp && !isGridDragOrMoveActive
    val nowMillis = rememberCurrentTimeMillis()
    val batteryPercent = rememberBatteryPercent()
    val timeText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val horizontalAlignment = when (activeTheme.textAlignment) {
        LauncherTextAlignment.LEFT -> Alignment.Start
        LauncherTextAlignment.CENTER -> Alignment.CenterHorizontally
        LauncherTextAlignment.RIGHT -> Alignment.End
    }
    val textAlign = when (activeTheme.textAlignment) {
        LauncherTextAlignment.LEFT -> TextAlign.Start
        LauncherTextAlignment.CENTER -> TextAlign.Center
        LauncherTextAlignment.RIGHT -> TextAlign.End
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .swipeDownNotificationGesture(enabled = gesturesEnabled, onTrigger = onSwipeDown)
            .pointerInput(onEmptySpaceLongPress, gesturesEnabled) {
                if (gesturesEnabled) {
                    detectTapGestures(onLongPress = { onEmptySpaceLongPress() })
                }
            }
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Minimalist Clock & Status Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = horizontalAlignment,
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayMedium.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.5f),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f,
                    ),
                ),
                textAlign = textAlign,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        enabled = gesturesEnabled,
                        onClick = onClockClick,
                        onLongClick = onEmptySpaceLongPress,
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 1f),
                        blurRadius = 6f,
                    ),
                ),
                textAlign = textAlign,
                color = Color.White.copy(alpha = 0.86f),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        enabled = gesturesEnabled,
                        onClick = onDateClick,
                        onLongClick = onEmptySpaceLongPress,
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            ) {
                val statusLabel = if (batteryPercent != null) {
                    "$batteryPercent% battery • Swipe down for notifications"
                } else {
                    "Swipe down for notifications"
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }

        // Promo Offender Prompt Card (only visible when offender channels exist)
        AnimatedVisibility(visible = promoOffenders.isNotEmpty()) {
            PromoOffenderCard(
                offenders = promoOffenders,
                onTurnOff = onTurnOffPromoChannel,
                onKeep = onKeepPromoChannel,
            )
        }

        // Unified 2D Grid Canvas (apps, shortcuts, widgets, stacks)
        if (gridItems.isNotEmpty() || isDraggingExternalApp || isGridDragOrMoveActive) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeGridCanvas(
                    pageId = pageId,
                    gridSpec = gridSpec,
                    items = gridItems,
                    activeTheme = activeTheme,
                    widgetHost = widgetHost,
                    appPolicies = appPolicies,
                    resolveUsageBadge = resolveUsageBadge,
                    resizingGridItemId = resizingGridItemId,
                    movingGridItem = movingGridItem,
                    activeGridDrag = activeGridDrag,
                    dropPreview = dropPreview,
                    confirmedMergeTargetId = confirmedMergeTargetId,
                    customIconBackgroundArgb = customIconBackgroundArgb,
                    customIconForegroundArgb = customIconForegroundArgb,
                    isActiveHubPage = isActiveHubPage,
                    hoveredDropCell = hoveredDropCell,
                    isDraggingExternalApp = isDraggingExternalApp,
                    onGridMetricsChanged = onGridMetricsChanged,
                    onLaunchApp = onLaunchApp,
                    onOpenHomeFolder = onOpenHomeFolder,
                    onOpenAppGridContextMenu = onOpenAppGridContextMenu,
                    onOpenWidgetContextMenu = onOpenWidgetContextMenu,
                    onOpenFolderContextMenu = onOpenFolderContextMenu,
                    onDirectDragStart = onDirectDragStart,
                    onDirectDragMove = onDirectDragMove,
                    onDirectDragEnd = onDirectDragEnd,
                    onDirectDragCancel = onDirectDragCancel,
                    onMoveModeTapCell = onMoveModeTapCell,
                    onResizeItem = onResizeItem,
                    onFinishResize = onFinishResize,
                    onSwipeDown = onSwipeDown,
                    onBackgroundLongPress = onEmptySpaceLongPress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubActionPill(
                        icon = Icons.Rounded.Add,
                        label = "Widget",
                        onClick = onAddWidget,
                    )
                    if (showAppListShortcut) {
                        HubActionPill(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            label = "Apps",
                            onClick = onOpenAppList,
                        )
                    }
                }
            }
        } else if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HubCard(
                    icon = Icons.Rounded.Star,
                    title = "Home Grid",
                    subtitle = "Add widgets, apps, or shortcuts • Long-press any widget to resize",
                    actionLabel = "Add Widget",
                    onActionClick = onAddWidget,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                HubCard(
                    icon = Icons.Rounded.DateRange,
                    title = "Quick Digest",
                    subtitle = "$totalAppCount apps ready • Drag or long-press any app to place it here",
                    actionLabel = if (showAppListShortcut) "Open App List" else null,
                    onActionClick = if (showAppListShortcut) onOpenAppList else null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HubCard(
                    icon = Icons.Rounded.Star,
                    title = "Home Grid",
                    subtitle = "Add widgets, apps, or shortcuts • Long-press any widget to resize",
                    actionLabel = "Add Widget",
                    onActionClick = onAddWidget,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.1f),
                )
                HubCard(
                    icon = Icons.Rounded.DateRange,
                    title = "Quick Digest",
                    subtitle = "$totalAppCount apps ready • Drag or long-press any app to place it here",
                    actionLabel = if (showAppListShortcut) "Open App List" else null,
                    onActionClick = if (showAppListShortcut) onOpenAppList else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.9f),
                )
            }
        }
    }
}

@Composable
private fun HubActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun HubCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onActionClick),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
