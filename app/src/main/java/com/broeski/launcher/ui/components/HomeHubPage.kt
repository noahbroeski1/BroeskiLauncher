package com.broeski.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.GridDropPreview
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.HomeGridSpec
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.system.LauncherWidgetHost
import com.broeski.launcher.ui.PromoOffenderItem

@Composable
fun HomeHubPage(
    pageId: String,
    promoOffenders: List<PromoOffenderItem>,
    gridItems: List<HomeGridItemUi>,
    appPolicies: Map<String, AppPolicy>,
    widgetHost: LauncherWidgetHost,
    activeTheme: LauncherTheme,
    activeHeaderFontFamily: FontFamily,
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
    onDateClick: () -> Unit,
    onClockClick: () -> Unit,
    onBatteryClick: () -> Unit,
    onSwipeDown: () -> Unit,
    onTurnOffPromoChannel: (PromoOffenderItem) -> Unit,
    onKeepPromoChannel: (PromoOffenderItem) -> Unit,
    modifier: Modifier = Modifier,
    resolveUsageBadge: (AppInfo) -> String? = { null },
    externalHoveredFolderId: String? = null,
    onGridMetricsRemoved: (String) -> Unit = {},
    onGridItemBoundsChanged: (pageId: String, itemId: String, boundsInRoot: Rect, coords: LayoutCoordinates) -> Unit = { _, _, _, _ -> },
    onGridItemIconBoundsChanged: (pageId: String, itemId: String, iconBoundsInRoot: Rect, iconCoords: LayoutCoordinates) -> Unit = { _, _, _, _ -> },
    onGridItemBoundsRemoved: (itemId: String) -> Unit = {},
) {
    val gridSpec = remember(isWideLayout, activeTheme.homeGridDensity) {
        HomeGridSpec.forPage(
            isMainHub = true,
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
            .pointerInput(pageId) {
                detectTapGestures(
                    onLongPress = {
                        if (currentGesturesEnabled) {
                            currentOnEmptySpaceLongPress()
                        }
                    },
                )
            }
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AnimatedVisibility(visible = activeTheme.headerWidget.isEnabled) {
            HomeHeaderWidget(
                config = activeTheme.headerWidget,
                fontFamily = activeHeaderFontFamily,
                interactive = gesturesEnabled,
                onDateClick = onDateClick,
                onClockClick = onClockClick,
                onBatteryClick = onBatteryClick,
                onLongPress = onEmptySpaceLongPress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 4.dp, end = 4.dp),
            )
        }

        // Promo Offender Prompt Card (only visible when offender channels exist)
        AnimatedVisibility(visible = promoOffenders.isNotEmpty()) {
            PromoOffenderCard(
                offenders = promoOffenders,
                onTurnOff = onTurnOffPromoChannel,
                onKeep = onKeepPromoChannel,
            )
        }

        // Clean unified 2D Grid Canvas (apps, shortcuts, folders, widgets, stacks)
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
            onGridItemBoundsChanged = onGridItemBoundsChanged,
            onGridItemIconBoundsChanged = onGridItemIconBoundsChanged,
            onGridItemBoundsRemoved = onGridItemBoundsRemoved,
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
