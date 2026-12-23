package com.broeski.launcher.ui.components

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.HomeGridLayoutEngine
import com.broeski.launcher.system.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class WidgetPickerProviderItem(
    val key: String,
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val description: String?,
    val spanHint: String,
)

@Immutable
data class WidgetPickerAppGroup(
    val packageName: String,
    val appName: String,
    val appIcon: ImageBitmap?,
    val widgets: List<WidgetPickerProviderItem>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupedWidgetPickerSheet(
    widgetHost: LauncherWidgetHost,
    gridColumns: Int,
    gridRows: Int,
    onSelectWidget: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
    pageTitle: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var groups by remember { mutableStateOf<List<WidgetPickerAppGroup>>(emptyList()) }
    var expandedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    val previewCache = remember { mutableStateMapOf<String, ImageBitmap?>() }
    val previewLoadedKeys = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(widgetHost, gridColumns, gridRows) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            val (cellWidthPx, cellHeightPx) = widgetHost.getDefaultCellSizePx()
            val providers = widgetHost.getInstalledProviders()
            providers
                .groupBy { it.provider.packageName }
                .map { (packageName, pkgProviders) ->
                    val appName = widgetHost.resolveAppLabel(packageName)
                    val appIcon = widgetHost.loadAppIcon(packageName)
                    val widgetItems = pkgProviders.map { info ->
                        val label = widgetHost.resolveProviderLabel(info)
                            ?: info.provider.shortClassName
                        val description = widgetHost.resolveProviderDescription(info)
                        val bounds = HomeGridLayoutEngine.computeWidgetSpanBounds(
                            providerInfos = listOf(info),
                            cellWidthPx = cellWidthPx,
                            cellHeightPx = cellHeightPx,
                            gridColumns = gridColumns,
                            gridRows = gridRows,
                        )
                        WidgetPickerProviderItem(
                            key = "${info.provider.flattenToShortString()}_${info.profile}",
                            providerInfo = info,
                            label = label,
                            description = description,
                            spanHint = "${bounds.defaultSpanX} × ${bounds.defaultSpanY}",
                        )
                    }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

                    WidgetPickerAppGroup(
                        packageName = packageName,
                        appName = appName,
                        appIcon = appIcon,
                        widgets = widgetItems,
                    )
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.appName })
        }
        groups = loaded
        isLoading = false
    }

    val filteredGroups = remember(groups, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            groups
        } else {
            groups.mapNotNull { group ->
                val appMatches = group.appName.contains(query, ignoreCase = true) ||
                    group.packageName.contains(query, ignoreCase = true)
                if (appMatches) {
                    group
                } else {
                    val matchingWidgets = group.widgets.filter { item ->
                        item.label.contains(query, ignoreCase = true) ||
                            (item.description?.contains(query, ignoreCase = true) == true)
                    }
                    if (matchingWidgets.isEmpty()) {
                        null
                    } else {
                        group.copy(widgets = matchingWidgets)
                    }
                }
            }
        }
    }

    val totalWidgetCount = remember(filteredGroups) {
        filteredGroups.sumOf { it.widgets.size }
    }
    val autoExpandAll = searchQuery.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF8161820),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (!pageTitle.isNullOrBlank()) "Add Widget to $pageTitle" else "Add Widget",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isLoading) {
                        val subtitle = if (filteredGroups.size == 1) {
                            "$totalWidgetCount widgets • 1 app"
                        } else {
                            "$totalWidgetCount widgets • ${filteredGroups.size} apps"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.58f),
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.82f),
                    )
                }
            }

            // Quick Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search apps or widgets…",
                        color = Color.White.copy(alpha = 0.5f),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedContainerColor = Color.White.copy(alpha = 0.06f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                        )
                    }
                }

                filteredGroups.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "No widgets match \"$searchQuery\""
                            } else {
                                "No app widgets available on this device."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = filteredGroups,
                            key = { it.packageName },
                        ) { group ->
                            val isExpanded = autoExpandAll || group.packageName in expandedPackages
                            WidgetPickerAppGroupCard(
                                group = group,
                                isExpanded = isExpanded,
                                widgetHost = widgetHost,
                                previewCache = previewCache,
                                previewLoadedKeys = previewLoadedKeys,
                                onToggleExpand = {
                                    expandedPackages = if (group.packageName in expandedPackages) {
                                        expandedPackages - group.packageName
                                    } else {
                                        expandedPackages + group.packageName
                                    }
                                },
                                onSelectWidget = onSelectWidget,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPickerAppGroupCard(
    group: WidgetPickerAppGroup,
    isExpanded: Boolean,
    widgetHost: LauncherWidgetHost,
    previewCache: MutableMap<String, ImageBitmap?>,
    previewLoadedKeys: MutableMap<String, Boolean>,
    onToggleExpand: () -> Unit,
    onSelectWidget: (AppWidgetProviderInfo) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "widgetGroupChevron",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            1.dp,
            if (isExpanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                Color.White.copy(alpha = 0.10f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (group.appIcon != null) {
                    Image(
                        bitmap = group.appIcon,
                        contentDescription = group.appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = group.appName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.appName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = group.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = group.widgets.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    group.widgets.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { item ->
                                WidgetPreviewTile(
                                    item = item,
                                    fallbackIcon = group.appIcon,
                                    widgetHost = widgetHost,
                                    previewCache = previewCache,
                                    previewLoadedKeys = previewLoadedKeys,
                                    onClick = { onSelectWidget(item.providerInfo) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewTile(
    item: WidgetPickerProviderItem,
    fallbackIcon: ImageBitmap?,
    widgetHost: LauncherWidgetHost,
    previewCache: MutableMap<String, ImageBitmap?>,
    previewLoadedKeys: MutableMap<String, Boolean>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewBitmap by produceState<ImageBitmap?>(
        initialValue = previewCache[item.key],
        key1 = item.key,
    ) {
        if (previewLoadedKeys[item.key] == true) {
            value = previewCache[item.key]
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            widgetHost.loadWidgetPreviewImage(item.providerInfo)
                ?: widgetHost.loadWidgetIcon(item.providerInfo)
                ?: fallbackIcon
        }
        previewCache[item.key] = loaded
        previewLoadedKeys[item.key] = true
        value = loaded
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.30f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.10f),
                ) {
                    Text(
                        text = item.spanHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = item.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = item.label.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.4f),
                    )
                }
            }

            if (!item.description.isNullOrBlank()) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
