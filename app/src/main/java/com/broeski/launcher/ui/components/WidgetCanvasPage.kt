package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    armedGridItemId: String?,
    dropPreview: GridDropPreview?,
    confirmedMergeTargetId: String?,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    isActiveHubPage: Boolean,
    hoveredDropCell: Pair<Int, Int>?,
    isDraggingExternalApp: Boolean,
    onGridMetricsChanged: (HomeGridDropMetrics) -> Unit,
    onItemLongPressArmedChanged: (String?) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenHomeFolder: (HomeGridItemUi, Rect) -> Unit,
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
    onEmptySpaceLongPress: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
    resolveUsageBadge: (AppInfo) -> String? = { null },
    externalHoveredFolderId: String? = null,
    onGridMetricsRemoved: (String) -> Unit = {},
) {
    val gridSpec = remember(isWideLayout, activeTheme.homeGridDensity) {
        HomeGridSpec.forPage(
            isMainHub = false,
            isWideLayout = isWideLayout,
            density = activeTheme.homeGridDensity,
        )
    }
    val isGridDragOrMoveActive = movingGridItem != null || activeGridDrag != null || armedGridItemId != null
    val gesturesEnabled = resizingGridItemId == null && !isDraggingExternalApp && !isGridDragOrMoveActive
    val currentGesturesEnabled by rememberUpdatedState(gesturesEnabled)
    val currentOnEmptySpaceLongPress by rememberUpdatedState(onEmptySpaceLongPress)

    Column(
        modifier = modifier
            .fillMaxSize()
            .swipeDownNotificationGesture(enabled = gesturesEnabled, onTrigger = onSwipeDown)
            .pointerInput(page.pageId) {
                detectTapGestures(
                    onLongPress = {
                        if (currentGesturesEnabled) {
                            currentOnEmptySpaceLongPress()
                        }
                    },
                )
            }
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val displayTitle = activeTheme.displayTitleFor(page)
        val defaultPageLabel = "Page $pageNumber"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = displayTitle,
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
            if (displayTitle != defaultPageLabel) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Text(
                        text = defaultPageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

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
            armedGridItemId = armedGridItemId,
            dropPreview = dropPreview,
            confirmedMergeTargetId = confirmedMergeTargetId,
            customIconBackgroundArgb = customIconBackgroundArgb,
            customIconForegroundArgb = customIconForegroundArgb,
            isActiveHubPage = isActiveHubPage,
            hoveredDropCell = hoveredDropCell,
            isDraggingExternalApp = isDraggingExternalApp,
            onGridMetricsChanged = onGridMetricsChanged,
            onGridMetricsRemoved = onGridMetricsRemoved,
            onItemLongPressArmedChanged = onItemLongPressArmedChanged,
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
            externalHoveredFolderId = externalHoveredFolderId,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}
