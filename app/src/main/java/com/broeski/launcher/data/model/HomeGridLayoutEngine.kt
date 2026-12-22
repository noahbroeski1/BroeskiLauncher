package com.broeski.launcher.data.model

import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Immutable
data class WidgetSpanBounds(
    val minSpanX: Int,
    val minSpanY: Int,
    val maxSpanX: Int,
    val maxSpanY: Int,
    val defaultSpanX: Int,
    val defaultSpanY: Int,
)

enum class GridDropStatus {
    VALID_OPEN,
    VALID_SWAP,
    VALID_MERGE,
    COLLISION,
}

@Immutable
data class GridDropPreview(
    val pageId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    val status: GridDropStatus,
    val swapTargetItemId: String? = null,
    val mergeTargetItemId: String? = null,
)

object HomeGridLayoutEngine {

    fun computeWidgetSpanBounds(
        providerInfos: List<AppWidgetProviderInfo>,
        cellWidthPx: Float,
        cellHeightPx: Float,
        gridColumns: Int,
        gridRows: Int,
    ): WidgetSpanBounds {
        val safeCols = gridColumns.coerceAtLeast(1)
        val safeRows = gridRows.coerceAtLeast(1)
        if (providerInfos.isEmpty()) {
            return WidgetSpanBounds(
                minSpanX = 1,
                minSpanY = 1,
                maxSpanX = safeCols,
                maxSpanY = safeRows,
                defaultSpanX = 2.coerceAtMost(safeCols),
                defaultSpanY = 2.coerceAtMost(safeRows),
            )
        }

        val perWidgetBounds = providerInfos.map { info ->
            val minWidthPx = when {
                info.minResizeWidth > 0 && info.minWidth > 0 -> minOf(info.minResizeWidth, info.minWidth)
                info.minResizeWidth > 0 -> info.minResizeWidth
                info.minWidth > 0 -> info.minWidth
                else -> 0
            }
            val minHeightPx = when {
                info.minResizeHeight > 0 && info.minHeight > 0 -> minOf(info.minResizeHeight, info.minHeight)
                info.minResizeHeight > 0 -> info.minResizeHeight
                info.minHeight > 0 -> info.minHeight
                else -> 0
            }
            val minSpanX = if (minWidthPx > 0 && cellWidthPx > 0f) {
                ceil(minWidthPx / cellWidthPx).toInt().coerceIn(1, safeCols)
            } else {
                1
            }
            val minSpanY = if (minHeightPx > 0 && cellHeightPx > 0f) {
                ceil(minHeightPx / cellHeightPx).toInt().coerceIn(1, safeRows)
            } else {
                1
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val maxSpanX = if (info.maxResizeWidth > 0 && cellWidthPx > 0f) {
                    ceil(info.maxResizeWidth / cellWidthPx).toInt().coerceIn(minSpanX, safeCols)
                } else {
                    safeCols
                }
                val maxSpanY = if (info.maxResizeHeight > 0 && cellHeightPx > 0f) {
                    ceil(info.maxResizeHeight / cellHeightPx).toInt().coerceIn(minSpanY, safeRows)
                } else {
                    safeRows
                }
                val defaultSpanX = when {
                    info.targetCellWidth > 0 -> info.targetCellWidth
                    info.minWidth > 0 && cellWidthPx > 0f -> ceil(info.minWidth / cellWidthPx).toInt()
                    else -> 2
                }.coerceIn(minSpanX, maxSpanX)
                val defaultSpanY = when {
                    info.targetCellHeight > 0 -> info.targetCellHeight
                    info.minHeight > 0 && cellHeightPx > 0f -> ceil(info.minHeight / cellHeightPx).toInt()
                    else -> 2
                }.coerceIn(minSpanY, maxSpanY)
                WidgetSpanBounds(minSpanX, minSpanY, maxSpanX, maxSpanY, defaultSpanX, defaultSpanY)
            } else {
                val maxSpanX = safeCols
                val maxSpanY = safeRows
                val defaultSpanX = (
                    if (info.minWidth > 0 && cellWidthPx > 0f) {
                        ceil(info.minWidth / cellWidthPx).toInt()
                    } else {
                        2
                    }
                    ).coerceIn(minSpanX, maxSpanX)
                val defaultSpanY = (
                    if (info.minHeight > 0 && cellHeightPx > 0f) {
                        ceil(info.minHeight / cellHeightPx).toInt()
                    } else {
                        2
                    }
                    ).coerceIn(minSpanY, maxSpanY)
                WidgetSpanBounds(minSpanX, minSpanY, maxSpanX, maxSpanY, defaultSpanX, defaultSpanY)
            }
        }

        val minSpanX = perWidgetBounds.maxOf { it.minSpanX }.coerceIn(1, safeCols)
        val minSpanY = perWidgetBounds.maxOf { it.minSpanY }.coerceIn(1, safeRows)
        val maxSpanX = perWidgetBounds.minOf { it.maxSpanX }.coerceIn(minSpanX, safeCols)
        val maxSpanY = perWidgetBounds.minOf { it.maxSpanY }.coerceIn(minSpanY, safeRows)
        val defaultSpanX = perWidgetBounds.maxOf { it.defaultSpanX }.coerceIn(minSpanX, maxSpanX)
        val defaultSpanY = perWidgetBounds.maxOf { it.defaultSpanY }.coerceIn(minSpanY, maxSpanY)

        return WidgetSpanBounds(
            minSpanX = minSpanX,
            minSpanY = minSpanY,
            maxSpanX = maxSpanX,
            maxSpanY = maxSpanY,
            defaultSpanX = defaultSpanX,
            defaultSpanY = defaultSpanY,
        )
    }

    fun rectsOverlap(
        x1: Int,
        y1: Int,
        w1: Int,
        h1: Int,
        x2: Int,
        y2: Int,
        w2: Int,
        h2: Int,
    ): Boolean = x1 < x2 + w2 && x1 + w1 > x2 && y1 < y2 + h2 && y1 + h1 > y2

    fun canPlace(
        items: List<HomeGridItem>,
        ignoreId: String?,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        maxRows: Int,
    ): Boolean {
        if (cellX < 0 || cellY < 0 || spanX < 1 || spanY < 1) return false
        if (cellX + spanX > columns) return false
        if (maxRows > 0 && cellY + spanY > maxRows) return false
        return items.none { item ->
            item.id != ignoreId &&
                rectsOverlap(cellX, cellY, spanX, spanY, item.cellX, item.cellY, item.spanX, item.spanY)
        }
    }

    fun canPlaceUi(
        items: List<HomeGridItemUi>,
        ignoreId: String?,
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        maxRows: Int,
    ): Boolean {
        if (cellX < 0 || cellY < 0 || spanX < 1 || spanY < 1) return false
        if (cellX + spanX > columns) return false
        if (maxRows > 0 && cellY + spanY > maxRows) return false
        return items.none { item ->
            item.id != ignoreId &&
                rectsOverlap(cellX, cellY, spanX, spanY, item.cellX, item.cellY, item.spanX, item.spanY)
        }
    }

    fun findNextFreeCell(
        items: List<HomeGridItem>,
        spanX: Int,
        spanY: Int,
        columns: Int,
        baseRows: Int,
    ): Pair<Int, Int> {
        val safeCols = columns.coerceAtLeast(1)
        val clampedSpanX = spanX.coerceIn(1, safeCols)
        val clampedSpanY = spanY.coerceAtLeast(1)
        val maxBottom = items.maxOfOrNull { it.cellY + it.spanY } ?: 0
        val searchRows = maxOf(baseRows, maxBottom)

        for (y in 0 until searchRows) {
            for (x in 0..(safeCols - clampedSpanX)) {
                if (canPlace(items, null, x, y, clampedSpanX, clampedSpanY, safeCols, maxRows = 0)) {
                    return x to y
                }
            }
        }
        return 0 to maxBottom
    }

    fun findNearestFreeCell(
        items: List<HomeGridItem>,
        ignoreId: String?,
        targetX: Int,
        targetY: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        baseRows: Int,
    ): Pair<Int, Int> {
        val safeCols = columns.coerceAtLeast(1)
        val clampedSpanX = spanX.coerceIn(1, safeCols)
        val clampedSpanY = spanY.coerceAtLeast(1)
        val clampedTargetX = targetX.coerceIn(0, (safeCols - clampedSpanX).coerceAtLeast(0))
        val clampedTargetY = targetY.coerceAtLeast(0)

        if (canPlace(items, ignoreId, clampedTargetX, clampedTargetY, clampedSpanX, clampedSpanY, safeCols, maxRows = 0)) {
            return clampedTargetX to clampedTargetY
        }

        val maxBottom = maxOf(
            baseRows,
            clampedTargetY + clampedSpanY,
            items.filter { it.id != ignoreId }.maxOfOrNull { it.cellY + it.spanY } ?: 0,
        )
        var bestCell: Pair<Int, Int>? = null
        var bestDistance = Int.MAX_VALUE

        for (y in 0..maxBottom) {
            for (x in 0..(safeCols - clampedSpanX)) {
                if (!canPlace(items, ignoreId, x, y, clampedSpanX, clampedSpanY, safeCols, maxRows = 0)) {
                    continue
                }
                val dist = abs(x - clampedTargetX) + abs(y - clampedTargetY)
                if (dist < bestDistance) {
                    bestDistance = dist
                    bestCell = x to y
                }
            }
        }
        return bestCell ?: (0 to maxBottom)
    }

    fun evaluateDropTarget(
        draggedItem: HomeGridItemUi,
        targetPageId: String,
        targetPageItems: List<HomeGridItemUi>,
        targetCellX: Int,
        targetCellY: Int,
        columns: Int,
        maxRows: Int,
        isInMergeCenterZone: Boolean = false,
    ): GridDropPreview {
        val safeCols = columns.coerceAtLeast(1)
        val effSpanX = draggedItem.spanX.coerceIn(1, safeCols)
        val effSpanY = draggedItem.spanY.coerceAtLeast(1)
        val clampedX = targetCellX.coerceIn(0, (safeCols - effSpanX).coerceAtLeast(0))
        val clampedY = if (maxRows > 0) {
            targetCellY.coerceIn(0, (maxRows - effSpanY).coerceAtLeast(0))
        } else {
            targetCellY.coerceAtLeast(0)
        }

        val colliding = targetPageItems.filter { other ->
            if (other.id == draggedItem.id) return@filter false
            val otherSpanX = other.spanX.coerceIn(1, safeCols)
            val otherSpanY = other.spanY.coerceAtLeast(1)
            val otherCellX = other.cellX.coerceIn(0, (safeCols - otherSpanX).coerceAtLeast(0))
            val otherCellY = other.cellY.coerceAtLeast(0)
            rectsOverlap(
                clampedX, clampedY, effSpanX, effSpanY,
                otherCellX, otherCellY, otherSpanX, otherSpanY,
            )
        }

        if (colliding.isEmpty()) {
            return GridDropPreview(
                pageId = targetPageId,
                cellX = clampedX,
                cellY = clampedY,
                spanX = effSpanX,
                spanY = effSpanY,
                status = GridDropStatus.VALID_OPEN,
            )
        }

        val isDraggedSingleCell = effSpanX == 1 && effSpanY == 1
        val isDraggedMergeable = isDraggedSingleCell &&
            (draggedItem.itemType == HomeGridItemType.APP || draggedItem.itemType == HomeGridItemType.SHORTCUT)
        val isDraggedFolder = isDraggedSingleCell && draggedItem.itemType == HomeGridItemType.HOME_FOLDER
        if ((isDraggedMergeable || isDraggedFolder) && colliding.size == 1) {
            val other = colliding.first()
            val isOtherSingleCell = other.spanX == 1 && other.spanY == 1
            val isOtherMergeTarget = isOtherSingleCell && (
                other.itemType == HomeGridItemType.APP ||
                    other.itemType == HomeGridItemType.SHORTCUT ||
                    other.itemType == HomeGridItemType.HOME_FOLDER
                )
            if (isOtherMergeTarget) {
                val canMerge = isInMergeCenterZone &&
                    isDraggedMergeable &&
                    (other.itemType == HomeGridItemType.HOME_FOLDER || other.packageOrStackId != draggedItem.packageOrStackId)
                if (canMerge) {
                    return GridDropPreview(
                        pageId = targetPageId,
                        cellX = clampedX,
                        cellY = clampedY,
                        spanX = effSpanX,
                        spanY = effSpanY,
                        status = GridDropStatus.VALID_MERGE,
                        mergeTargetItemId = other.id,
                    )
                }
                return GridDropPreview(
                    pageId = targetPageId,
                    cellX = clampedX,
                    cellY = clampedY,
                    spanX = effSpanX,
                    spanY = effSpanY,
                    status = GridDropStatus.VALID_SWAP,
                    swapTargetItemId = other.id,
                )
            }
        }

        return GridDropPreview(
            pageId = targetPageId,
            cellX = clampedX,
            cellY = clampedY,
            spanX = effSpanX,
            spanY = effSpanY,
            status = GridDropStatus.COLLISION,
        )
    }

    fun resolveTapTargetCell(
        draggedItem: HomeGridItemUi,
        targetPageId: String,
        targetPageItems: List<HomeGridItemUi>,
        tapCellX: Int,
        tapCellY: Int,
        columns: Int,
        maxRows: Int,
    ): GridDropPreview {
        val initial = evaluateDropTarget(
            draggedItem = draggedItem,
            targetPageId = targetPageId,
            targetPageItems = targetPageItems,
            targetCellX = tapCellX,
            targetCellY = tapCellY,
            columns = columns,
            maxRows = maxRows,
        )
        if (initial.status != GridDropStatus.COLLISION) return initial

        val safeCols = columns.coerceAtLeast(1)
        val effSpanX = draggedItem.spanX.coerceIn(1, safeCols)
        val effSpanY = draggedItem.spanY.coerceAtLeast(1)
        if (effSpanX > 1 || effSpanY > 1) {
            val centered = evaluateDropTarget(
                draggedItem = draggedItem,
                targetPageId = targetPageId,
                targetPageItems = targetPageItems,
                targetCellX = tapCellX - effSpanX / 2,
                targetCellY = tapCellY - effSpanY / 2,
                columns = columns,
                maxRows = maxRows,
            )
            if (centered.status != GridDropStatus.COLLISION) return centered
        }
        return initial
    }

    fun spanToWidgetSizeDp(
        spanX: Int,
        spanY: Int,
        cellWidthDp: Float,
        cellHeightDp: Float,
        cellGapDp: Float = 8f,
        innerPaddingDp: Float = 4f,
    ): Pair<Int, Int> {
        val widthDp = (spanX * cellWidthDp - cellGapDp - innerPaddingDp * 2f).roundToInt().coerceAtLeast(1)
        val heightDp = (spanY * cellHeightDp - cellGapDp - innerPaddingDp * 2f).roundToInt().coerceAtLeast(1)
        return widthDp to heightDp
    }
}
