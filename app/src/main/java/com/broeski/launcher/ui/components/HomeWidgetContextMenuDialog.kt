package com.broeski.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.broeski.launcher.data.model.HomeGridItemType
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.WidgetDisplayTarget

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeWidgetContextMenuDialog(
    item: HomeGridItemUi,
    widgetHubPages: List<LauncherPage>,
    onDismiss: () -> Unit,
    onStartMove: () -> Unit,
    onStartResize: () -> Unit,
    onReconfigureWidget: (Int) -> Unit,
    onAddWidgetToStack: () -> Unit,
    onEditStack: () -> Unit,
    onUpdateDisplayTarget: (WidgetDisplayTarget) -> Unit,
    onMoveToPage: (String) -> Unit,
    onRemoveItem: () -> Unit,
) {
    val isStack = item.itemType == HomeGridItemType.WIDGET_STACK
    val title = when {
        isStack -> {
            val count = item.widgetStack?.items?.size ?: 0
            if (count == 1) "Widget Stack (1)" else "Widget Stack ($count)"
        }
        else -> item.singleWidget?.label ?: "Widget"
    }
    val singleWidget = item.singleWidget

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val currentPageIndex = widgetHubPages.indexOfFirst { it.pageId == item.pageId }
                        val currentPageTitle = if (currentPageIndex >= 0) {
                            widgetHubPages[currentPageIndex].formattedSequentialLabel(currentPageIndex)
                        } else {
                            "Page 1"
                        }
                        Text(
                            text = "${item.spanX} × ${item.spanY} • $currentPageTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    WidgetMenuActionRow(
                        icon = MoveGridIcon,
                        label = "Move",
                        subtitle = "Drag freely or tap any open cell",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onStartMove,
                    )

                    WidgetMenuActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Resize",
                        subtitle = "Drag edges to resize width & height",
                        onClick = onStartResize,
                    )

                    if (!isStack && singleWidget != null && singleWidget.isConfigurable) {
                        WidgetMenuActionRow(
                            icon = Icons.Rounded.Settings,
                            label = "Configure Widget",
                            onClick = { onReconfigureWidget(singleWidget.appWidgetId) },
                        )
                    }

                    WidgetMenuActionRow(
                        icon = Icons.Rounded.Add,
                        label = "Add Widget to Stack",
                        subtitle = if (isStack) "Swipe horizontally between widgets" else "Convert to swipeable stack",
                        onClick = onAddWidgetToStack,
                    )

                    if (isStack) {
                        WidgetMenuActionRow(
                            icon = Icons.Rounded.Settings,
                            label = "Edit Stack",
                            subtitle = "Reorder or remove stacked widgets",
                            onClick = onEditStack,
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Display Target",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WidgetDisplayTarget.entries.forEach { target ->
                            MenuChip(
                                label = target.displayName,
                                selected = item.displayTarget == target,
                                onClick = { onUpdateDisplayTarget(target) },
                            )
                        }
                    }
                }

                if (widgetHubPages.size > 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Home Page",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            widgetHubPages.forEachIndexed { pageIndex, page ->
                                MenuChip(
                                    label = page.formattedSequentialLabel(pageIndex),
                                    selected = item.pageId == page.pageId,
                                    onClick = { onMoveToPage(page.pageId) },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                WidgetMenuActionRow(
                    icon = Icons.Rounded.Delete,
                    label = if (isStack) "Delete Stack" else "Remove Widget",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onRemoveItem,
                )
            }
        }
    }
}

@Composable
private fun WidgetMenuActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MenuChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                Color.White.copy(alpha = 0.14f)
            },
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
