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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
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
import com.broeski.launcher.data.model.CustomIconPackConfig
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
    val pointerId: PointerId,
    val folderId: String,
    val folderGridItemId: String,
    val app: AppInfo,
    val isShortcut: Boolean,
    val currentRootPosition: Offset,
    val folderCardBoundsInRoot: Rect = Rect.Zero,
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
    size: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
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
    size: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
    modifier: Modifier = Modifier,
) {
    val shape = remember(iconShape) { iconShape.toComposeShape() }
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val iconFilter = if (iconStyle == IconStyle.MONOCHROME && !isCustomIconPackEnabled) monochromeFilter else null

    val containerBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        ),
    )
    val fallbackBgColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)

    val preview = folder.items.take(4)
    val innerPadding = (size * 0.16f).coerceIn(3.dp, 11.dp)
    val gridSpacing = (size * 0.055f).coerceIn(1.5.dp, 4.dp)
    val miniSize = ((size - innerPadding * 2 - gridSpacing) / 2f).coerceAtLeast(6.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush = containerBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(gridSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
                FolderMiniIconSlot(
                    item = preview.getOrNull(0),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    fallbackBgColor = fallbackBgColor,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
                FolderMiniIconSlot(
                    item = preview.getOrNull(1),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    fallbackBgColor = fallbackBgColor,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gridSpacing)) {
                FolderMiniIconSlot(
                    item = preview.getOrNull(2),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    fallbackBgColor = fallbackBgColor,
                    dotColor = dotColor,
                    slotSize = miniSize,
                )
                FolderMiniIconSlot(
                    item = preview.getOrNull(3),
                    iconStyle = iconStyle,
                    iconFilter = iconFilter,
                    isCustomIconPackEnabled = isCustomIconPackEnabled,
                    fallbackBgColor = fallbackBgColor,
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
    fallbackBgColor: Color,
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
                .background(fallbackBgColor),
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
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
    onIconPositioned: ((LayoutCoordinates) -> Unit)? = null,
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
    val labelTopPadding = if (iconSizeDp >= 56.dp) 4.dp else 6.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(
                color = if (isHighlighted) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                shape = RoundedCornerShape(18.dp),
            )
            .indication(interactionSource, LocalIndication.current)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = if (onIconPositioned != null) {
                Modifier.onGloballyPositioned(onIconPositioned)
            } else {
                Modifier
            },
        ) {
            if (activeRingAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(iconSizeDp)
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
                size = iconSizeDp,
            )
            HomeFolderPreviewIcon(
                folder = folder,
                iconStyle = iconStyle,
                iconShape = iconShape,
                isCustomIconPackEnabled = isCustomIconPackEnabled,
                customIconBackgroundArgb = customIconBackgroundArgb,
                customIconForegroundArgb = customIconForegroundArgb,
                size = iconSizeDp,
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
                .padding(top = labelTopPadding),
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

        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val viewConfig = LocalViewConfiguration.current
        val touchSlop = viewConfig.touchSlop
        val longPressTimeoutMs = viewConfig.longPressTimeoutMillis
        val folderExitBufferPx = with(density) { 12.dp.toPx() }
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
        var folderCardCoords by remember(folder.folderId) { mutableStateOf<LayoutCoordinates?>(null) }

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

        val overlayAlpha by animateFloatAsState(
            targetValue = if (suppressOverlayVisibility) 0f else 1f,
            animationSpec = tween(durationMillis = 140),
            label = "folderOverlayAlpha",
        )

        val columns = if (isWideLayout) 4 else 3
        val rows = remember(folder.items, columns) { folder.items.chunked(columns) }
        val currentOnExtractDragStart by rememberUpdatedState(onExtractDragStart)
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
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.48f))
                    .clickable(
                        enabled = visible && activeExtractDrag == null,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            commitTitleEdit()
                            onDismiss()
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
                            .testTag("home_folder_overlay_card")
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
                            .heightIn(max = if (isWideLayout) 520.dp else 440.dp)
                            .onGloballyPositioned { coords ->
                                folderCardCoords = coords
                                folderCardBoundsInRoot = coords.boundsInRoot()
                            }
                            .clickable(
                                enabled = visible && activeExtractDrag == null,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (isEditingTitle) {
                                        commitTitleEdit()
                                    }
                                },
                            ),
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 4.dp,
                        shadowElevation = 12.dp,
                    ) {
                    val appCountLabel = if (folder.items.size == 1) "1 app" else "${folder.items.size} apps"
                    val titleStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        // Left-aligned header with inline rename support
                        if (isEditingTitle) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                                        textStyle = titleStyle.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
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
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = appCountLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = visible && activeExtractDrag == null) {
                                            titleField = TextFieldValue(folder.name, TextRange(folder.name.length))
                                            isEditingTitle = true
                                        }
                                        .padding(vertical = 2.dp),
                                ) {
                                    Text(
                                        text = folder.name,
                                        style = titleStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = appCountLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    enabled = visible && activeExtractDrag == null,
                                    onClick = {
                                        titleField = TextFieldValue(folder.name, TextRange(folder.name.length))
                                        isEditingTitle = true
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Rename folder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Non-lazy scrollable grid so pointerInput drag-out streams survive smoothly
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(
                                    state = rememberScrollState(),
                                    enabled = visible && activeExtractDrag == null,
                                ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                                .testTag("folder_app_${app.appKey}")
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
                                                                if (currentVisible) {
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
                                                            if (hypot(currentRoot.x - startRoot.x, currentRoot.y - startRoot.y) > touchSlop) {
                                                                val liveCardBounds = folderCardCoords
                                                                    ?.takeIf { it.isAttached }
                                                                    ?.boundsInRoot()
                                                                    ?.takeIf { it.width > 0f && it.height > 0f }
                                                                    ?: folderCardBoundsInRoot
                                                                val bufferedCardBounds = if (liveCardBounds.width > 0f && liveCardBounds.height > 0f) {
                                                                    liveCardBounds.inflate(folderExitBufferPx)
                                                                } else {
                                                                    Rect.Zero
                                                                }
                                                                val hasLeft = bufferedCardBounds.width > 0f &&
                                                                    !bufferedCardBounds.contains(currentRoot)
                                                                currentOnExtractDragStart(
                                                                    ActiveFolderExtractDragState(
                                                                        pointerId = down.id,
                                                                        folderId = currentFolder.folderId,
                                                                        folderGridItemId = folderGridItemId,
                                                                        app = app,
                                                                        isShortcut = item.isShortcut,
                                                                        currentRootPosition = currentRoot,
                                                                        folderCardBoundsInRoot = liveCardBounds,
                                                                        hasLeftFolderCard = hasLeft,
                                                                    ),
                                                                )
                                                                // Hand ownership of this pointer to LauncherScreen's root box
                                                                // so MOVE/UP survive folder close animation & tile disposal.
                                                                break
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
                                                iconSizeDp = activeTheme.customIconPack.iconSizeDp
                                                    .coerceIn(CustomIconPackConfig.MIN_ICON_SIZE_DP, 64f)
                                                    .dp,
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
    iconSizeDp: Dp = CustomIconPackConfig.DEFAULT_ICON_SIZE_DP.dp,
) {
    val iconCornerRadius = (iconSizeDp * 0.24f).coerceIn(10.dp, 16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .indication(interactionSource, ripple(bounded = true))
            .padding(horizontal = 4.dp, vertical = 6.dp),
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
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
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
                                .size(iconSizeDp)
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
                                .size(iconSizeDp)
                                .clip(RoundedCornerShape(iconCornerRadius))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = app.firstLetter.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (isPolicyActive) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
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
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
