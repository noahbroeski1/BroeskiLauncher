package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.GridDropPreview
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost

@Composable
fun WidgetCanvasPage(
    page: LauncherPage,
    pageNumber: Int,
    gridItems: List<HomeGridItemUi>,
    activeTheme: LauncherTheme,
    appPolicies: Map<String, AppPolicy>,
    widgetHost: LauncherWidgetHost,
    isWideLayout: Boolean,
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
    onOpenSettings: () -> Unit,
    onEmptySpaceLongPress: () -> Unit,
    onSwipeDown: () -> Unit,
    onAddWidget: () -> Unit,
    modifier: Modifier = Modifier,
    resolveUsageBadge: (AppInfo) -> String? = { null },
) {
    val gridSpec = remember(isWideLayout) {
        HomeGridSpec.forPage(isMainHub = false, isWideLayout = isWideLayout)
    }
    val isGridDragOrMoveActive = movingGridItem != null || activeGridDrag != null
    val gesturesEnabled = resizingGridItemId == null && !isDraggingExternalApp && !isGridDragOrMoveActive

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = page.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.5f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f,
                    ),
                ),
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onAddWidget),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Widget",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Add Widget",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Text(
                        text = "Page $pageNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (gridItems.isNotEmpty() || isDraggingExternalApp || isGridDragOrMoveActive) {
            HomeGridCanvas(
                pageId = page.pageId,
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
        } else {
            WidgetSlotCard(
                title = "Empty Home Grid",
                subtitle = "Tap to add a widget, or drag any app from the app list onto this page",
                onClick = onAddWidget,
                onLongClick = { if (gesturesEnabled) onEmptySpaceLongPress() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WidgetSlotCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.62f),
            )
        }
    }
}
