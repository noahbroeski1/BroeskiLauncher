package com.broeski.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.DrawerFolderUi
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerFolderCard(
    folder: DrawerFolderUi,
    activeTheme: LauncherTheme,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    onToggleExpanded: () -> Unit,
    onOpenSheet: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    onAppDragStart: ((AppInfo, Offset) -> Unit)? = null,
    onAppDragMove: ((Offset) -> Unit)? = null,
    onAppDragEnd: (() -> Unit)? = null,
    onAppDragCancel: (() -> Unit)? = null,
    isDropTargetActive: Boolean = false,
    isDropHovered: Boolean = false,
    onBoundsInRootChanged: ((Rect, LayoutCoordinates) -> Unit)? = null,
) {
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled
    val filter = if (activeTheme.iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null

    val cardScale by animateFloatAsState(
        targetValue = if (isDropHovered) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "drawerFolderDropScale",
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isDropHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            isDropTargetActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else -> Color.Black.copy(alpha = 0.28f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "drawerFolderDropColor",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isDropHovered -> MaterialTheme.colorScheme.primary
            isDropTargetActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "drawerFolderDropBorder",
    )
    val borderWidth = when {
        isDropHovered -> 2.5.dp
        isDropTargetActive -> 1.5.dp
        else -> 1.dp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .onGloballyPositioned { coords ->
                onBoundsInRootChanged?.invoke(coords.boundsInRoot(), coords)
            }
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            },
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = onToggleExpanded,
                        onLongClick = onOpenSheet,
                    )
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderIconBadge(
                    folder = folder,
                    iconFilter = filter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    modifier = Modifier.size(activeTheme.customIconPack.iconSizeDp.coerceIn(40f, 56f).dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }

                if (isDropHovered) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.padding(end = 6.dp),
                    ) {
                        Text(
                            text = "Drop",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSheet,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Open folder sheet",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Icon(
                    imageVector = if (folder.isExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = if (folder.isExpanded) "Collapse folder" else "Expand folder",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(20.dp),
                )
            }

            AnimatedVisibility(visible = folder.isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
                ) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                    if (folder.apps.isEmpty()) {
                        Text(
                            text = "Empty folder • Long-press any app to move it here",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.58f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    } else {
                        folder.apps.forEach { app ->
                            AppRowItem(
                                app = app,
                                iconStyle = activeTheme.iconStyle,
                                textAlignment = activeTheme.textAlignment,
                                isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                                usageBadge = resolveUsageBadge(app),
                                isCustomIconPackEnabled = isCustomIconPackEnabled,
                                iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onAppLongClick(app) },
                                onDragStart = onAppDragStart,
                                onDragMove = onAppDragMove,
                                onDragEnd = onAppDragEnd,
                                onDragCancel = onAppDragCancel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderIconBadge(
    folder: DrawerFolderUi,
    iconFilter: ColorFilter?,
    isCustomIconPackEnabled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(40.dp),
        shape = RoundedCornerShape(11.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        val override = folder.iconOverride?.trim()?.takeIf { it.isNotEmpty() }
        when {
            override != null -> {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = override,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }

            folder.apps.isEmpty() -> {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.List,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            else -> {
                val preview = folder.apps.take(4)
                Column(
                    modifier = Modifier.padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        MiniPreviewIcon(preview.getOrNull(0), iconFilter, isCustomIconPackEnabled, Modifier.size(14.dp))
                        MiniPreviewIcon(preview.getOrNull(1), iconFilter, isCustomIconPackEnabled, Modifier.size(14.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        MiniPreviewIcon(preview.getOrNull(2), iconFilter, isCustomIconPackEnabled, Modifier.size(14.dp))
                        MiniPreviewIcon(preview.getOrNull(3), iconFilter, isCustomIconPackEnabled, Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewIcon(
    app: AppInfo?,
    iconFilter: ColorFilter?,
    isCustomIconPackEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (app == null) {
        Box(modifier = modifier)
        return
    }
    if (app.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = iconFilter,
            modifier = modifier.then(
                if (isCustomIconPackEnabled) Modifier else Modifier.clip(RoundedCornerShape(3.dp)),
            ),
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.25f)),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerFolderSheet(
    folder: DrawerFolderUi,
    activeTheme: LauncherTheme,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onEditFolder: () -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF51A1C24),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderIconBadge(
                    folder = folder,
                    iconFilter = null,
                    isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
                IconButton(onClick = onEditFolder) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit folder",
                        tint = Color.White.copy(alpha = 0.85f),
                    )
                }
                IconButton(onClick = onDeleteFolder) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete folder",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )

            if (folder.apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No apps in this folder yet. Long-press any app and choose \"Move to Folder\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(activeTheme.rowSpacingDp.dp),
                ) {
                    items(
                        items = folder.apps,
                        key = { "sheet_${it.appKey}:${it.userHandle.hashCode()}" },
                    ) { app ->
                        AppRowItem(
                            app = app,
                            iconStyle = activeTheme.iconStyle,
                            textAlignment = activeTheme.textAlignment,
                            isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                            usageBadge = resolveUsageBadge(app),
                            isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                            iconSizeDp = activeTheme.customIconPack.iconSizeDp.dp,
                            onClick = {
                                onDismiss()
                                onLaunchApp(app)
                            },
                            onLongClick = {
                                onDismiss()
                                onAppLongClick(app)
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickMoveToFolderSheet(
    app: AppInfo,
    homeFolders: List<Pair<HomeGridItemUi, HomeFolderUi>>,
    drawerFolders: List<DrawerFolderUi>,
    currentDrawerFolderId: String?,
    activeTheme: LauncherTheme,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    onSelectHomeFolder: (folderId: String) -> Unit,
    onSelectDrawerFolder: (folderId: String) -> Unit,
    onCreateNewDrawerFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF51A1C24),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(36.dp)
                            .then(
                                if (activeTheme.customIconPack.isEnabled) {
                                    Modifier
                                } else {
                                    Modifier.clip(RoundedCornerShape(10.dp))
                                },
                            ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Move \"${app.label}\" to Folder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Choose a Home folder or an App List folder",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (homeFolders.isNotEmpty()) {
                    item(key = "hdr_home_folders") {
                        Text(
                            text = "Home Folders",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                        )
                    }
                    items(
                        items = homeFolders,
                        key = { (gridItem, folder) -> "qhome_${gridItem.id}_${folder.folderId}" },
                    ) { (gridItem, folder) ->
                        val isAlreadyInFolder = folder.items.any { it.packageOrKey == app.appKey }
                        val pageLabel = activeTheme.displayTitleForPageId(gridItem.pageId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable {
                                    onSelectHomeFolder(folder.folderId)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HomeFolderPreviewIcon(
                                folder = folder,
                                iconStyle = activeTheme.iconStyle,
                                iconShape = activeTheme.customIconPack.iconShape,
                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                customIconBackgroundArgb = customIconBackgroundArgb,
                                customIconForegroundArgb = customIconForegroundArgb,
                                size = 34.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isAlreadyInFolder) MaterialTheme.colorScheme.primary else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${folder.items.size} ${if (folder.items.size == 1) "app" else "apps"} • $pageLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isAlreadyInFolder) {
                                Text(
                                    text = "In folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Already in folder",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                if (drawerFolders.isNotEmpty()) {
                    item(key = "hdr_drawer_folders") {
                        Text(
                            text = "App List Folders",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(
                                start = 4.dp,
                                end = 4.dp,
                                top = if (homeFolders.isNotEmpty()) 12.dp else 6.dp,
                                bottom = 6.dp,
                            ),
                        )
                    }
                    items(
                        items = drawerFolders,
                        key = { "qdrawer_${it.folderId}" },
                    ) { folder ->
                        val isCurrent = folder.folderId == currentDrawerFolderId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .clickable {
                                    onSelectDrawerFolder(folder.folderId)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FolderIconBadge(
                                folder = folder,
                                iconFilter = null,
                                isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${folder.apps.size} ${if (folder.apps.size == 1) "app" else "apps"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Current folder",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                item(key = "qnew_drawer_folder") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onCreateNewDrawerFolder()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "New App List Folder",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MoveToFolderDialog(
    app: AppInfo,
    folders: List<DrawerFolderUi>,
    currentFolderId: String?,
    onSelectFolder: (folderId: String?) -> Unit,
    onCreateNewFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = "Move \"${app.label}\" to…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .padding(vertical = 4.dp),
                ) {
                    if (currentFolderId != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFolder(null)
                                    onDismiss()
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Remove from Folder",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    if (folders.isEmpty()) {
                        Text(
                            text = "No folders yet. Create one below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            items(
                                items = folders,
                                key = { it.folderId },
                            ) { folder ->
                                val isCurrent = folder.folderId == currentFolderId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectFolder(folder.folderId)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 18.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FolderIconBadge(
                                        folder = folder,
                                        iconFilter = null,
                                        modifier = Modifier.size(30.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${folder.apps.size} apps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.55f),
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Current folder",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onCreateNewFolder()
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "New Folder",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

private val FOLDER_ICON_PRESETS = listOf(
    null to "Grid",
    "📁" to "📁",
    "💬" to "💬",
    "🎮" to "🎮",
    "🛠" to "🛠",
    "🎵" to "🎵",
    "📷" to "📷",
    "💼" to "💼",
    "📚" to "📚",
    "⚡" to "⚡",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditFolderDialog(
    title: String,
    initialName: String = "",
    initialIconOverride: String? = null,
    confirmLabel: String = "Save",
    onConfirm: (name: String, iconOverride: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var iconOverride by remember(initialIconOverride) { mutableStateOf(initialIconOverride.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g. Social, Work, Media") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Icon override (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FOLDER_ICON_PRESETS.forEach { (value, label) ->
                        val selected = (value == null && iconOverride.isBlank()) ||
                            (value != null && iconOverride == value)
                        FilterChip(
                            selected = selected,
                            onClick = { iconOverride = value.orEmpty() },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = iconOverride,
                    onValueChange = { iconOverride = it.take(4) },
                    label = { Text("Custom emoji / short label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedName = name.trim().ifEmpty { "Folder" }
                    val trimmedIcon = iconOverride.trim().takeIf { it.isNotEmpty() }
                    onConfirm(trimmedName, trimmedIcon)
                    onDismiss()
                },
            ) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
fun CustomAppOrderDialog(
    apps: List<AppInfo>,
    onSave: (orderedAppKeys: List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val orderedApps = remember(apps) {
        mutableStateListOf<AppInfo>().apply { addAll(apps) }
    }
    val haptic = LocalHapticFeedback.current
    val rowStepPx = with(LocalDensity.current) { 56.dp.toPx() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom App Order",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Text(
                            text = "Drag handles or use arrows to reorder",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(
                        items = orderedApps,
                        key = { _, app -> "order_${app.appKey}" },
                    ) { index, app ->
                        val isDragging = draggingKey == app.appKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.06f)
                            },
                            border = if (isDragging) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .pointerInput(app.appKey) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggingKey = app.appKey
                                                    dragAccumulatedPx = 0f
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDragEnd = {
                                                    draggingKey = null
                                                    dragAccumulatedPx = 0f
                                                },
                                                onDragCancel = {
                                                    draggingKey = null
                                                    dragAccumulatedPx = 0f
                                                },
                                                onVerticalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragAccumulatedPx += dragAmount
                                                    val currentIdx = orderedApps.indexOfFirst {
                                                        it.appKey == app.appKey
                                                    }
                                                    if (currentIdx < 0) return@detectVerticalDragGestures
                                                    if (dragAccumulatedPx > rowStepPx && currentIdx < orderedApps.lastIndex) {
                                                        val moved = orderedApps.removeAt(currentIdx)
                                                        orderedApps.add(currentIdx + 1, moved)
                                                        dragAccumulatedPx -= rowStepPx
                                                    } else if (dragAccumulatedPx < -rowStepPx && currentIdx > 0) {
                                                        val moved = orderedApps.removeAt(currentIdx)
                                                        orderedApps.add(currentIdx - 1, moved)
                                                        dragAccumulatedPx += rowStepPx
                                                    }
                                                },
                                            )
                                        },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Drag to reorder",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(7.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = app.firstLetter.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )

                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val moved = orderedApps.removeAt(index)
                                            orderedApps.add(index - 1, moved)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move up",
                                        tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (index < orderedApps.lastIndex) {
                                            val moved = orderedApps.removeAt(index)
                                            orderedApps.add(index + 1, moved)
                                        }
                                    },
                                    enabled = index < orderedApps.lastIndex,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move down",
                                        tint = if (index < orderedApps.lastIndex) {
                                            Color.White
                                        } else {
                                            Color.White.copy(alpha = 0.25f)
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onReset()
                            onDismiss()
                        },
                    ) {
                        Text("Reset A–Z")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        TextButton(
                            onClick = {
                                onSave(orderedApps.map { it.appKey })
                                onDismiss()
                            },
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}
