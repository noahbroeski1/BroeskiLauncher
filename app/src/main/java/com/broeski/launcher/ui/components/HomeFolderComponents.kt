package com.broeski.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.HomeFolderItemUi
import com.broeski.launcher.data.model.HomeFolderUi
import com.broeski.launcher.data.model.HomeGridItemUi
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherPage
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.WidgetDisplayTarget
import kotlin.math.hypot
import kotlinx.coroutines.withTimeoutOrNull

data class ActiveFolderExtractDragState(
    val folderId: String,
    val folderGridItemId: String,
    val app: AppInfo,
    val isShortcut: Boolean,
    val currentRootPosition: Offset,
    val hasLeftFolderCard: Boolean = false,
)

fun CustomIconShape.toComposeShape(): Shape = when (this) {
    CustomIconShape.CIRCLE -> CircleShape
    CustomIconShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 24)
    CustomIconShape.SQUIRCLE -> GenericShape { size, _ ->
        val s = minOf(size.width, size.height)
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        val ctrl = s * 0.08f
        val half = s / 2f
        moveTo(ox + half, oy)
        cubicTo(ox + s - ctrl, oy, ox + s, oy + ctrl, ox + s, oy + half)
        cubicTo(ox + s, oy + s - ctrl, ox + s - ctrl, oy + s, ox + half, oy + s)
        cubicTo(ox + ctrl, oy + s, ox, oy + s - ctrl, ox, oy + half)
        cubicTo(ox, oy + ctrl, ox + ctrl, oy, ox + half, oy)
        close()
    }

    CustomIconShape.TEARDROP -> GenericShape { size, _ ->
        val s = minOf(size.width, size.height)
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        addRoundRect(
            RoundRect(
                left = ox,
                top = oy,
                right = ox + s,
                bottom = oy + s,
                topLeftCornerRadius = CornerRadius(s / 2f, s / 2f),
                topRightCornerRadius = CornerRadius(s / 2f, s / 2f),
                bottomRightCornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
                bottomLeftCornerRadius = CornerRadius(s / 2f, s / 2f),
            ),
        )
    }
}

@Composable
fun MergePreviewRingOverlay(
    iconShape: CustomIconShape,
    visible: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (visible) 1.24f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mergePreviewRingScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "mergePreviewRingAlpha",
    )
    if (alpha <= 0.01f) return
    val shape = remember(iconShape) { iconShape.toComposeShape() }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                shape = shape,
            )
            .border(
                width = 2.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                shape = shape,
            ),
    )
}

@Composable
fun HomeFolderPreviewIcon(
    folder: HomeFolderUi,
    iconStyle: IconStyle,
    iconShape: CustomIconShape,
    isCustomIconPackEnabled: Boolean,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val shape = remember(iconShape) { iconShape.toComposeShape() }
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val iconFilter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null

    val bgColor = if (isCustomIconPackEnabled && customIconBackgroundArgb != null) {
        Color(customIconBackgroundArgb).copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
    }
    val borderColor = if (isCustomIconPackEnabled && customIconForegroundArgb != null) {
        Color(customIconForegroundArgb).copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    val dotColor = if (isCustomIconPackEnabled && customIconForegroundArgb != null) {
        Color(customIconForegroundArgb).copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.86f)
    }

    val preview = folder.items.take(4)
    val miniSize = (size - 12.dp) / 2f

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FolderMiniIconSlot(
                    item = preview.getOrNull(0),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
                FolderMiniIconSlot(
                    item = preview.getOrNull(1),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FolderMiniIconSlot(
                    item = preview.getOrNull(2),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
                FolderMiniIconSlot(
                    item = preview.getOrNull(3),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
            }
        }
    }
}

@Composable
private fun FolderMiniIconSlot(
    item: HomeFolderItemUi?,
    iconStyle: IconStyle,
    iconFilter: ColorFilter?,
    isCustomIconPackEnabled: Boolean,
    dotColor: Color,
    slotSize: Dp,
) {
    if (item == null) {
        Box(modifier = Modifier.size(slotSize))
        return
    }
    if (iconStyle == IconStyle.TEXT_ONLY_DOT) {
        Box(
            modifier = Modifier.size(slotSize),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        return
    }
    val icon = item.app.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = iconFilter,
            modifier = Modifier
                .size(slotSize)
                .then(
                    if (isCustomIconPackEnabled) Modifier else Modifier.clip(RoundedCornerShape(4.dp)),
                ),
        )
    } else {
        Box(
            modifier = Modifier
                .size(slotSize)
                .clip(RoundedCornerShape(4.dp))
                .background(dotColor.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = item.app.firstLetter.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun HomeGridFolderTile(
    folder: HomeFolderUi,
    iconStyle: IconStyle,
    iconShape: CustomIconShape,
    isCustomIconPackEnabled: Boolean,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    isHighlighted: Boolean,
    isMergeTarget: Boolean,
    interactionSource: MutableInteractionSource,
    isDropTargetActive: Boolean = false,
) {
    val activeRingScale by animateFloatAsState(
        targetValue = if (isDropTargetActive && !isMergeTarget) 1.12f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "folderDropTargetRingScale",
    )
    val activeRingAlpha by animateFloatAsState(
        targetValue = if (isDropTargetActive && !isMergeTarget) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "folderDropTargetRingAlpha",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isMergeTarget) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "folderMergeIconScale",
    )
    val shape = remember(iconShape) { iconShape.toComposeShape() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(
                color = if (isHighlighted) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .indication(interactionSource, LocalIndication.current)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (activeRingAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer {
                            scaleX = activeRingScale
                            scaleY = activeRingScale
                            alpha = activeRingAlpha
                        }
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = shape,
                        )
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            shape = shape,
                        ),
                )
            }
            MergePreviewRingOverlay(
                iconShape = iconShape,
                visible = isMergeTarget,
                size = 44.dp,
            )
            HomeFolderPreviewIcon(
                folder = folder,
                iconStyle = iconStyle,
                iconShape = iconShape,
                isCustomIconPackEnabled = isCustomIconPackEnabled,
                customIconBackgroundArgb = customIconBackgroundArgb,
                customIconForegroundArgb = customIconForegroundArgb,
                size = 44.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            )
        }

        Text(
            text = folder.name,
            style = MaterialTheme.typography.labelSmall.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.65f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f,
                ),
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
    }
}

@Composable
fun HomeFolderOverlay(
    visible: Boolean,
    folderItem: HomeGridItemUi?,
    transformOrigin: TransformOrigin,
    activeTheme: LauncherTheme,
    appPolicies: Map<String, AppPolicy>,
    resolveUsageBadge: (AppInfo) -> String?,
    isWideLayout: Boolean,
    activeExtractDrag: ActiveFolderExtractDragState?,
    onLaunchApp: (AppInfo) -> Unit,
    onRenameFolder: (folderId: String, newName: String) -> Unit,
    onAppLongPressInFolder: (folderId: String, folderName: String, app: AppInfo) -> Unit,
    onExtractDragStart: (ActiveFolderExtractDragState) -> Unit,
    onExtractDragMove: (currentRootPos: Offset, hasLeftFolderCard: Boolean) -> Unit,
    onExtractDragEnd: () -> Unit,
    onExtractDragCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    suppressOverlayVisibility: Boolean = false,
) {
    val resolvedFolder = folderItem?.homeFolder
    val resolvedGridItemId = folderItem?.id

    val currentVisible by rememberUpdatedState(visible)

    AnimatedVisibility(
        visible = visible && resolvedFolder != null && resolvedGridItemId != null,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = modifier.fillMaxSize(),
    ) {
        val folder = resolvedFolder ?: return@AnimatedVisibility
        val folderGridItemId = resolvedGridItemId ?: return@AnimatedVisibility

        val haptic = LocalHapticFeedback.current
        val viewConfig = LocalViewConfiguration.current
        val touchSlop = viewConfig.touchSlop
        val longPressTimeoutMs = viewConfig.longPressTimeoutMillis
        val isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled
        val monochromeFilter = remember {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
        val iconFilter = if (activeTheme.iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) {
            monochromeFilter
        } else {
            null
        }

        var isEditingTitle by remember(folder.folderId) { mutableStateOf(false) }
        var titleField by remember(folder.folderId) {
            mutableStateOf(TextFieldValue(folder.name, TextRange(folder.name.length)))
        }
        val titleFocusRequester = remember { FocusRequester() }
        var folderCardBoundsInRoot by remember(folder.folderId) { mutableStateOf(Rect.Zero) }

        LaunchedEffect(visible) {
            if (!visible) {
                isEditingTitle = false
            }
        }

        LaunchedEffect(folder.name, isEditingTitle) {
            if (!isEditingTitle) {
                titleField = TextFieldValue(folder.name, TextRange(folder.name.length))
            }
        }

        LaunchedEffect(isEditingTitle) {
            if (isEditingTitle) {
                titleFocusRequester.requestFocus()
            }
        }

        fun commitTitleEdit() {
            if (!isEditingTitle) return
            val cleaned = titleField.text.trim().ifEmpty { "Folder" }
            isEditingTitle = false
            if (cleaned != folder.name) {
                onRenameFolder(folder.folderId, cleaned)
            }
        }

        val isDraggedOut = activeExtractDrag?.hasLeftFolderCard == true
        val overlayAlpha by animateFloatAsState(
            targetValue = if (isDraggedOut || suppressOverlayVisibility) 0f else 1f,
            animationSpec = tween(durationMillis = 140),
            label = "folderOverlayAlpha",
        )

        val columns = if (isWideLayout) 4 else 3
        val rows = remember(folder.items, columns) { folder.items.chunked(columns) }
        val currentOnExtractDragStart by rememberUpdatedState(onExtractDragStart)
        val currentOnExtractDragMove by rememberUpdatedState(onExtractDragMove)
        val currentOnExtractDragEnd by rememberUpdatedState(onExtractDragEnd)
        val currentOnExtractDragCancel by rememberUpdatedState(onExtractDragCancel)
        val currentOnAppLongPressInFolder by rememberUpdatedState(onAppLongPressInFolder)
        val currentOnLaunchApp by rememberUpdatedState(onLaunchApp)
        val currentFolder by rememberUpdatedState(folder)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = overlayAlpha },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing,
                            ),
                        ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = 240,
                                easing = FastOutSlowInEasing,
                            ),
                        ),
                    )
                    .background(Color.Black.copy(alpha = 0.50f))
                    .then(
                        if (visible && activeExtractDrag == null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    commitTitleEdit()
                                    onDismiss()
                                },
                            )
                        } else {
                            Modifier
                        },
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.2f,
                            transformOrigin = transformOrigin,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ) + fadeIn(
                            animationSpec = tween(
                                durationMillis = 160,
                                easing = FastOutSlowInEasing,
                            ),
                        ),
                        exit = scaleOut(
                            targetScale = 0.2f,
                            transformOrigin = transformOrigin,
                            animationSpec = tween(
                                durationMillis = 240,
                                easing = FastOutSlowInEasing,
                            ),
                        ) + fadeOut(
                            animationSpec = tween(
                                durationMillis = 200,
                                delayMillis = 40,
                                easing = FastOutSlowInEasing,
                            ),
                        ),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            WindowInsets.statusBars.union(WindowInsets.navigationBars),
                        )
                        .imePadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier
                            .then(
                                if (isWideLayout) {
                                    Modifier
                                        .fillMaxWidth(0.72f)
                                        .widthIn(max = 480.dp)
                                } else {
                                    Modifier
                                        .fillMaxWidth(0.90f)
                                        .widthIn(max = 360.dp)
                                },
                            )
                            .heightIn(max = if (isWideLayout) 520.dp else 420.dp)
                            .onGloballyPositioned { coords ->
                                folderCardBoundsInRoot = coords.boundsInRoot()
                            }
                            .then(
                                if (visible && activeExtractDrag == null) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (isEditingTitle) {
                                                commitTitleEdit()
                                            }
                                        },
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xDE161822),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        shadowElevation = 16.dp,
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Inline editable folder title header
                        if (isEditingTitle) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = titleField,
                                    onValueChange = { value ->
                                        if (value.text.length <= 32) {
                                            titleField = value
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { commitTitleEdit() }),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(titleFocusRequester),
                                )
                                IconButton(onClick = { commitTitleEdit() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Save folder name",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = visible && activeExtractDrag == null) {
                                        titleField = TextFieldValue(folder.name, TextRange(folder.name.length))
                                        isEditingTitle = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename folder",
                                    tint = Color.White.copy(alpha = 0.62f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap title to rename • Drag app out to remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.48f),
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        Spacer(modifier = Modifier.height(14.dp))

                        // Non-lazy scrollable grid so pointerInput drag-out streams survive smoothly
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(
                                    state = rememberScrollState(),
                                    enabled = visible && activeExtractDrag == null,
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        val app = item.app
                                        var tileCoords by remember(item.packageOrKey) {
                                            mutableStateOf<LayoutCoordinates?>(null)
                                        }
                                        val isBeingExtracted = activeExtractDrag?.app?.appKey == app.appKey &&
                                            activeExtractDrag.folderId == folder.folderId
                                        val interactionSource = remember(folder.folderId, item.packageOrKey) {
                                            MutableInteractionSource()
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .graphicsLayer {
                                                    alpha = if (isBeingExtracted) 0.25f else 1f
                                                }
                                                .onGloballyPositioned { coords ->
                                                    tileCoords = coords
                                                }
                                                .pointerInput(folder.folderId, item.packageOrKey) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = true)
                                                        if (!currentVisible) return@awaitEachGesture
                                                        down.consume()

                                                        val press = PressInteraction.Press(down.position)
                                                        interactionSource.tryEmit(press)

                                                        val downLocalPos = down.position
                                                        var lastLocalPos = downLocalPos
                                                        var liftedBeforeTimeout = false
                                                        var cancelledBeforeTimeout = false

                                                        val waitResult = withTimeoutOrNull(longPressTimeoutMs) {
                                                            while (true) {
                                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                                if (change == null ||
                                                                    change.isConsumed ||
                                                                    !currentVisible ||
                                                                    event.changes.count { it.pressed } > 1
                                                                ) {
                                                                    cancelledBeforeTimeout = true
                                                                    break
                                                                }
                                                                if (!change.pressed) {
                                                                    change.consume()
                                                                    liftedBeforeTimeout = true
                                                                    break
                                                                }
                                                                lastLocalPos = change.position
                                                                if (hypot(change.position.x - downLocalPos.x, change.position.y - downLocalPos.y) > touchSlop) {
                                                                    cancelledBeforeTimeout = true
                                                                    break
                                                                }
                                                            }
                                                        }

                                                        if (liftedBeforeTimeout) {
                                                            interactionSource.tryEmit(PressInteraction.Release(press))
                                                            if (currentVisible) {
                                                                commitTitleEdit()
                                                                onDismiss()
                                                                currentOnLaunchApp(app)
                                                            }
                                                            return@awaitEachGesture
                                                        }

                                                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                                                        if (cancelledBeforeTimeout || waitResult != null || !currentVisible) {
                                                            return@awaitEachGesture
                                                        }

                                                        val startCoords = tileCoords
                                                        val startRoot = if (startCoords != null && startCoords.isAttached) {
                                                            startCoords.localToRoot(lastLocalPos)
                                                        } else {
                                                            lastLocalPos
                                                        }
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                        var startedDrag = false
                                                        var hasLeft = false
                                                        var completed = false
                                                        try {
                                                            while (true) {
                                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                                val activeCoords = tileCoords
                                                                val currentRoot = if (activeCoords != null && activeCoords.isAttached) {
                                                                    activeCoords.localToRoot(change.position)
                                                                } else {
                                                                    change.position
                                                                }
                                                                if (!change.pressed) {
                                                                    change.consume()
                                                                    completed = true
                                                                    if (startedDrag) {
                                                                        currentOnExtractDragEnd()
                                                                    } else if (currentVisible) {
                                                                        commitTitleEdit()
                                                                        currentOnAppLongPressInFolder(
                                                                            currentFolder.folderId,
                                                                            currentFolder.name,
                                                                            app,
                                                                        )
                                                                    }
                                                                    break
                                                                }
                                                                change.consume()
                                                                if (!startedDrag) {
                                                                    if (hypot(currentRoot.x - startRoot.x, currentRoot.y - startRoot.y) > touchSlop) {
                                                                        startedDrag = true
                                                                        hasLeft = folderCardBoundsInRoot.width > 0f &&
                                                                            !folderCardBoundsInRoot.contains(currentRoot)
                                                                        currentOnExtractDragStart(
                                                                            ActiveFolderExtractDragState(
                                                                                folderId = currentFolder.folderId,
                                                                                folderGridItemId = folderGridItemId,
                                                                                app = app,
                                                                                isShortcut = item.isShortcut,
                                                                                currentRootPosition = currentRoot,
                                                                                hasLeftFolderCard = hasLeft,
                                                                            ),
                                                                        )
                                                                    }
                                                                } else {
                                                                    if (!hasLeft &&
                                                                        folderCardBoundsInRoot.width > 0f &&
                                                                        !folderCardBoundsInRoot.contains(currentRoot)
                                                                    ) {
                                                                        hasLeft = true
                                                                    }
                                                                    currentOnExtractDragMove(currentRoot, hasLeft)
                                                                }
                                                            }
                                                        } finally {
                                                            if (!completed && startedDrag) {
                                                                currentOnExtractDragCancel()
                                                            }
                                                        }
                                                    }
                                                },
                                        ) {
                                            FolderOverlayAppTile(
                                                app = app,
                                                iconStyle = activeTheme.iconStyle,
                                                iconFilter = iconFilter,
                                                isCustomIconPackEnabled = isCustomIconPackEnabled,
                                                isPolicyActive = appPolicies[app.policyKey]?.isActivePolicy == true,
                                                usageBadge = resolveUsageBadge(app),
                                                interactionSource = interactionSource,
                                            )
                                        }
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun FolderOverlayAppTile(
    app: AppInfo,
    iconStyle: IconStyle,
    iconFilter: ColorFilter?,
    isCustomIconPackEnabled: Boolean,
    isPolicyActive: Boolean,
    usageBadge: String?,
    interactionSource: MutableInteractionSource,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .indication(interactionSource, LocalIndication.current)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (iconStyle) {
                IconStyle.TEXT_ONLY_DOT -> {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (app.isPinnedFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.85f)
                                },
                            ),
                    )
                }

                IconStyle.FULL_COLOR,
                IconStyle.MONOCHROME,
                -> {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            colorFilter = iconFilter,
                            modifier = Modifier
                                .size(48.dp)
                                .then(
                                    if (isCustomIconPackEnabled) {
                                        Modifier
                                    } else {
                                        Modifier.clip(RoundedCornerShape(12.dp))
                                    },
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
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

            if (isPolicyActive) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC161820),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(16.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }

            if (usageBadge != null && iconStyle != IconStyle.TEXT_ONLY_DOT) {
                ScreenTimeBadge(
                    label = usageBadge,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 4.dp),
                )
            }
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeFolderContextMenuDialog(
    item: HomeGridItemUi,
    folder: HomeFolderUi,
    activeTheme: LauncherTheme,
    customIconBackgroundArgb: Int?,
    customIconForegroundArgb: Int?,
    widgetHubPages: List<LauncherPage>,
    onDismiss: () -> Unit,
    onStartMove: () -> Unit,
    onRename: () -> Unit,
    onUpdateDisplayTarget: (WidgetDisplayTarget) -> Unit,
    onMoveToPage: (String) -> Unit,
    onRemoveFolder: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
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
                    HomeFolderPreviewIcon(
                        folder = folder,
                        iconStyle = activeTheme.iconStyle,
                        iconShape = activeTheme.customIconPack.iconShape,
                        isCustomIconPackEnabled = activeTheme.customIconPack.isEnabled,
                        customIconBackgroundArgb = customIconBackgroundArgb,
                        customIconForegroundArgb = customIconForegroundArgb,
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val countLabel = if (folder.items.size == 1) "1 item" else "${folder.items.size} items"
                        val currentPageIndex = widgetHubPages.indexOfFirst { it.pageId == item.pageId }
                        val currentPageTitle = if (currentPageIndex >= 0) {
                            widgetHubPages[currentPageIndex].formattedSequentialLabel(currentPageIndex)
                        } else {
                            "Page 1"
                        }
                        Text(
                            text = "$countLabel • $currentPageTitle",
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
                    FolderMenuActionRow(
                        icon = MoveGridIcon,
                        label = "Move",
                        subtitle = "Drag freely or tap any open cell",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onStartMove,
                    )
                    FolderMenuActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Rename",
                        onClick = onRename,
                    )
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
                            FolderMenuChip(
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
                                FolderMenuChip(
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

                FolderMenuActionRow(
                    icon = Icons.Rounded.Delete,
                    label = "Remove Folder",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onRemoveFolder,
                )
            }
        }
    }
}

@Composable
fun RenameHomeFolderDialog(
    folder: HomeFolderUi,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(folder.folderId, folder.name) { mutableStateOf(folder.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Rename Folder") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 32) text = it },
                label = { Text("Folder name") },
                placeholder = { Text("Folder") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleaned = text.trim().ifEmpty { "Folder" }
                    onSave(cleaned)
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
private fun FolderMenuActionRow(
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
private fun FolderMenuChip(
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
