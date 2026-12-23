package com.broeski.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.BUILT_IN_ICON_PALETTES
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.CustomIconShape
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetFont
import com.broeski.launcher.data.model.HeaderWidgetStyle
import com.broeski.launcher.data.model.HomeGridDensity
import com.broeski.launcher.data.model.LauncherTextAlignment
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.ui.theme.rememberWallpaperPreviewSnapshot

private enum class HomeWizardStep {
    MAIN,
    WALLPAPER_STYLE,
}

private val WidgetsGridIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "WidgetsGridIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(4f, 4f)
            horizontalLineTo(11f)
            verticalLineTo(11f)
            horizontalLineTo(4f)
            close()

            moveTo(13f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(9f)
            horizontalLineTo(13f)
            close()

            moveTo(13f, 11f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(13f)
            close()

            moveTo(4f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(20f)
            horizontalLineTo(4f)
            close()
        }
    }.build()
}

private fun launchSystemWallpaperPicker(context: Context) {
    val baseIntent = Intent(Intent.ACTION_SET_WALLPAPER)
    val chooser = Intent.createChooser(baseIntent, "Choose Wallpaper").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching {
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
    if (!launched) {
        runCatching {
            context.startActivity(baseIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSpaceActionSheet(
    pageTitle: String,
    activeTheme: LauncherTheme,
    activeHeaderFontFamily: FontFamily,
    isExpandedLayout: Boolean,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onAddApp: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateHeaderWidget: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onImportHeaderCustomFont: (Uri) -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onSelectGridDensity: (HomeGridDensity) -> Unit,
    onToggleDockEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableStateOf(HomeWizardStep.MAIN) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportHeaderCustomFont(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (isExpandedLayout) 520.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xEB151822),
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.42f),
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
        BackHandler(enabled = step == HomeWizardStep.WALLPAPER_STYLE) {
            step = HomeWizardStep.MAIN
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState == HomeWizardStep.WALLPAPER_STYLE
                if (forward) {
                    (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 8 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 8 } + fadeOut())
                }
            },
            label = "homeWizardStep",
        ) { currentStep ->
            when (currentStep) {
                HomeWizardStep.MAIN -> {
                    HomeWizardMainContent(
                        pageTitle = pageTitle,
                        activeTheme = activeTheme,
                        isExpandedLayout = isExpandedLayout,
                        resolveCustomColorArgb = resolveCustomColorArgb,
                        onAddApp = onAddApp,
                        onAddWidget = onAddWidget,
                        onOpenWallpaperStyle = { step = HomeWizardStep.WALLPAPER_STYLE },
                        onOpenPageManager = onOpenPageManager,
                        onOpenSettings = onOpenSettings,
                        onDismiss = onDismiss,
                    )
                }

                HomeWizardStep.WALLPAPER_STYLE -> {
                    HomeWizardStyleContent(
                        activeTheme = activeTheme,
                        activeHeaderFontFamily = activeHeaderFontFamily,
                        isExpandedLayout = isExpandedLayout,
                        resolveCustomColorArgb = resolveCustomColorArgb,
                        onBack = { step = HomeWizardStep.MAIN },
                        onOpenSystemWallpaper = { launchSystemWallpaperPicker(context) },
                        onUpdateHeaderWidget = onUpdateHeaderWidget,
                        onLaunchHeaderFontPicker = { fontPickerLauncher.launch(arrayOf("*/*")) },
                        onUpdateCustomIconPack = onUpdateCustomIconPack,
                        onPullIconColorsFromWallpaper = onPullIconColorsFromWallpaper,
                        onSelectGridDensity = onSelectGridDensity,
                        onToggleDockEnabled = onToggleDockEnabled,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeWizardMainContent(
    pageTitle: String,
    activeTheme: LauncherTheme,
    isExpandedLayout: Boolean,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onAddApp: () -> Unit,
    onAddWidget: () -> Unit,
    onOpenWallpaperStyle: () -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val headerSummary = if (activeTheme.headerWidget.isEnabled) {
        activeTheme.headerWidget.style.displayName
    } else {
        "Header Off"
    }
    val shapeSummary = activeTheme.customIconPack.iconShape.displayName
    val gridSummary = activeTheme.homeGridDensity.labelForLayout(isExpandedLayout)
    val styleSubtitle = "$headerSummary · $shapeSummary · $gridSummary"

    val iconBg = Color(
        resolveCustomColorArgb(
            activeTheme.customIconPack.backgroundColorHex,
            AndroidColor.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX),
        ),
    )
    val iconFg = Color(
        resolveCustomColorArgb(
            activeTheme.customIconPack.foregroundColorHex,
            AndroidColor.WHITE,
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pageTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Home Customization",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White.copy(alpha = 0.82f),
                )
            }
        }

        // Top Quick-Action Pills: Add App & Add Widget
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WizardQuickActionPill(
                icon = Icons.Rounded.Add,
                title = "Add App",
                subtitle = "Apps & shortcuts",
                tint = MaterialTheme.colorScheme.primary,
                onClick = onAddApp,
                modifier = Modifier.weight(1f),
            )
            WizardQuickActionPill(
                icon = WidgetsGridIcon,
                title = "Add Widget",
                subtitle = "Widgets & stacks",
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onAddWidget,
                modifier = Modifier.weight(1f),
            )
        }

        // Wallpaper & Style Visual Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenWallpaperStyle),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MiniStylePreviewSwatch(
                    iconShape = activeTheme.customIconPack.iconShape,
                    iconBg = iconBg,
                    iconFg = iconFg,
                    showHeader = activeTheme.headerWidget.isEnabled,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Wallpaper & Style",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = styleSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Manage Pages Visual Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenPageManager),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ManagePagesIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Pages",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Home: ${activeTheme.displayTitleForPageId(activeTheme.homePageId)} · ${activeTheme.pages.size} ${if (activeTheme.pages.size == 1) "page" else "pages"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Home Settings Visual Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenSettings),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Home Settings",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Folders, focus rules, dock & backup",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun WizardQuickActionPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.34f)),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeWizardStyleContent(
    activeTheme: LauncherTheme,
    activeHeaderFontFamily: FontFamily,
    isExpandedLayout: Boolean,
    resolveCustomColorArgb: (colorSpec: String, fallbackArgb: Int) -> Int,
    onBack: () -> Unit,
    onOpenSystemWallpaper: () -> Unit,
    onUpdateHeaderWidget: ((HeaderWidgetConfig) -> HeaderWidgetConfig) -> Unit,
    onLaunchHeaderFontPicker: () -> Unit,
    onUpdateCustomIconPack: ((CustomIconPackConfig) -> CustomIconPackConfig) -> Unit,
    onPullIconColorsFromWallpaper: () -> Unit,
    onSelectGridDensity: (HomeGridDensity) -> Unit,
    onToggleDockEnabled: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val headerConfig = activeTheme.headerWidget
    val iconConfig = activeTheme.customIconPack
    val resolvedBg = Color(
        resolveCustomColorArgb(
            iconConfig.backgroundColorHex,
            AndroidColor.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX),
        ),
    )
    val resolvedFg = Color(
        resolveCustomColorArgb(
            iconConfig.foregroundColorHex,
            AndroidColor.WHITE,
        ),
    )
    val wallpaperPreview = rememberWallpaperPreviewSnapshot()
    val previewBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF1A2034), Color(0xFF2B2246), Color(0xFF141824)),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.86f),
    ) {
        // Sub-sheet header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Text(
                text = "Wallpaper & Style",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Dedicated Wallpaper Section Card (above Clock & Header widget preview)
            WizardSectionCard(title = "Wallpaper") {
                val wallpaperSummary = if (wallpaperPreview.isLiveWallpaper) {
                    wallpaperPreview.liveWallpaperLabel?.let { "Live · $it" }
                        ?: "Live wallpaper active"
                } else {
                    "Current · ${if (wallpaperPreview.isLight) "Light" else "Dark"} wallpaper"
                }
                val wallpaperThumbBrush = remember(wallpaperPreview.colors) {
                    Brush.linearGradient(colors = wallpaperPreview.colors)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSystemWallpaper),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 78.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(wallpaperThumbBrush)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(12.dp),
                                ),
                        ) {
                            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.18f),
                                    radius = size.minDimension * 0.42f,
                                    center = Offset(size.width * 0.22f, size.height * 0.26f),
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.12f),
                                    radius = size.minDimension * 0.34f,
                                    center = Offset(size.width * 0.80f, size.height * 0.72f),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .padding(horizontal = 7.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 22.dp, height = 4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.72f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 30.dp, height = 5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.48f)),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Change Wallpaper",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = wallpaperSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Tap to open system wallpaper picker",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.58f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                wallpaperPreview.colors.take(3).forEach { swatchColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ),
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Live Preview Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(previewBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (headerConfig.isEnabled) {
                        HomeHeaderWidget(
                            config = headerConfig,
                            fontFamily = activeHeaderFontFamily,
                            interactive = false,
                            compactPreview = true,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Header widget hidden · Blank canvas",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.56f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { idx ->
                            IconShapePreviewGlyph(
                                shape = iconConfig.iconShape,
                                fillColor = if (iconConfig.isEnabled) {
                                    resolvedBg
                                } else {
                                    listOf(
                                        Color(0xFF4F46E5),
                                        Color(0xFF0EA5E9),
                                        Color(0xFF10B981),
                                        Color(0xFFF59E0B),
                                    )[idx]
                                },
                                dotColor = if (iconConfig.isEnabled) resolvedFg else Color.White,
                                size = 34.dp,
                            )
                        }
                    }

                    if (activeTheme.dockConfig.isEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(148.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                        )
                    }
                }
            }

            // Clock & Header Widget Section
            WizardSectionCard(title = "Clock & Header Widget") {
                WizardToggleRow(
                    title = "Show Header Widget",
                    subtitle = "Hide for a blank canvas or third-party clock",
                    checked = headerConfig.isEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateHeaderWidget { it.copy(isEnabled = enabled) }
                    },
                )

                if (headerConfig.isEnabled) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Text(
                        text = "Design Preset",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderWidgetStyle.entries.chunked(2).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowPresets.forEach { preset ->
                                    HeaderPresetTile(
                                        style = preset,
                                        selected = headerConfig.style == preset,
                                        onClick = {
                                            onUpdateHeaderWidget { current ->
                                                if (preset == HeaderWidgetStyle.EDITORIAL_SERIF) {
                                                    current.copy(
                                                        style = preset,
                                                        font = HeaderWidgetFont.SERIF,
                                                    )
                                                } else {
                                                    current.copy(style = preset)
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    WizardToggleRow(
                        title = "Live Battery Status",
                        subtitle = "Percentage & charging indicator",
                        checked = headerConfig.showBattery,
                        onCheckedChange = { show ->
                            onUpdateHeaderWidget { it.copy(showBattery = show) }
                        },
                    )

                    Text(
                        text = "Font Family",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HeaderWidgetFont.entries.forEach { fontOption ->
                            val label = if (fontOption == HeaderWidgetFont.CUSTOM &&
                                !headerConfig.customFontDisplayName.isNullOrBlank()
                            ) {
                                headerConfig.customFontDisplayName
                            } else {
                                fontOption.displayName
                            }
                            FilterChip(
                                selected = headerConfig.font == fontOption,
                                onClick = {
                                    if (fontOption == HeaderWidgetFont.CUSTOM &&
                                        headerConfig.customFontUri.isNullOrBlank()
                                    ) {
                                        onLaunchHeaderFontPicker()
                                    } else {
                                        onUpdateHeaderWidget { it.copy(font = fontOption) }
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onLaunchHeaderFontPicker,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import .ttf / .otf Font")
                    }

                    Text(
                        text = "Alignment",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LauncherTextAlignment.entries.forEach { alignment ->
                            FilterChip(
                                selected = headerConfig.alignment == alignment,
                                onClick = {
                                    onUpdateHeaderWidget { it.copy(alignment = alignment) }
                                },
                                label = { Text(alignment.displayName) },
                            )
                        }
                    }
                }
            }

            // Custom Icon Studio Quick Colors & Shape
            WizardSectionCard(title = "Icons & Colors") {
                WizardToggleRow(
                    title = "Custom Icon Studio",
                    subtitle = "Apply unified shape & palette to icons",
                    checked = iconConfig.isEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateCustomIconPack { it.copy(isEnabled = enabled) }
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Palette",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onPullIconColorsFromWallpaper),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Wallpaper Colors",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BUILT_IN_ICON_PALETTES.forEach { palette ->
                        val bg = Color(
                            resolveCustomColorArgb(
                                palette.backgroundHex,
                                AndroidColor.parseColor(CustomIconPackConfig.DEFAULT_BACKGROUND_HEX),
                            ),
                        )
                        val fg = Color(resolveCustomColorArgb(palette.foregroundHex, AndroidColor.WHITE))
                        val isSelected = iconConfig.isEnabled &&
                            iconConfig.backgroundColorHex.equals(palette.backgroundHex, ignoreCase = true) &&
                            iconConfig.foregroundColorHex.equals(palette.foregroundHex, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateCustomIconPack {
                                        it.copy(
                                            isEnabled = true,
                                            foregroundColorHex = palette.foregroundHex,
                                            backgroundColorHex = palette.backgroundHex,
                                        )
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White.copy(alpha = 0.2f)
                                        },
                                        shape = CircleShape,
                                    )
                                    .padding(3.dp),
                            ) {
                                Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                    drawArc(
                                        color = bg,
                                        startAngle = 90f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                    )
                                    drawArc(
                                        color = fg,
                                        startAngle = -90f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                    )
                                }
                            }
                            Text(
                                text = palette.name.substringBefore(' '),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.68f)
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }

                Text(
                    text = "Icon Shape",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CustomIconShape.entries.forEach { shape ->
                        val selected = iconConfig.iconShape == shape
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            } else {
                                Color.White.copy(alpha = 0.05f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateCustomIconPack {
                                        it.copy(isEnabled = true, iconShape = shape)
                                    }
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconShapePreviewGlyph(
                                    shape = shape,
                                    fillColor = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f),
                                    dotColor = Color.Transparent,
                                    size = 24.dp,
                                )
                                Text(
                                    text = shape.displayName.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Grid Density & Dock Section
            WizardSectionCard(title = "Grid Density & Dock") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeGridDensity.entries.forEach { density ->
                        val selected = activeTheme.homeGridDensity == density
                        val cols = if (isExpandedLayout) density.expandedColumns else density.compactColumns
                        val rows = density.mainHubRows
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            } else {
                                Color.White.copy(alpha = 0.05f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    Color.White.copy(alpha = 0.12f)
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectGridDensity(density) },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MiniDotGridGlyph(
                                    columns = cols.coerceAtMost(6),
                                    rows = rows.coerceAtMost(6),
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.62f)
                                    },
                                )
                                Text(
                                    text = "${cols}×$rows",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                WizardToggleRow(
                    title = "Bottom Bar (Dock)",
                    subtitle = "Show pinned quick-launch apps below Home",
                    checked = activeTheme.dockConfig.isEnabled,
                    onCheckedChange = onToggleDockEnabled,
                )
            }

            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("All Home Settings")
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun WizardSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun WizardToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun HeaderPresetTile(
    style: HeaderWidgetStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.05f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                Color.White.copy(alpha = 0.12f)
            },
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val barColor = if (selected) Color.White else Color.White.copy(alpha = 0.72f)
            val subColor = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.42f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                when (style) {
                    HeaderWidgetStyle.MINIMAL_STACK -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(width = 28.dp, height = 7.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Box(Modifier.size(width = 46.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                            Box(Modifier.size(width = 20.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor.copy(alpha = 0.7f)))
                        }
                    }

                    HeaderWidgetStyle.SPLIT_BAR -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(width = 28.dp, height = 9.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.size(width = 30.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                                Box(Modifier.size(width = 22.dp, height = 6.dp).clip(RoundedCornerShape(999.dp)).background(subColor.copy(alpha = 0.55f)))
                            }
                        }
                    }

                    HeaderWidgetStyle.EDITORIAL_SERIF -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(width = 34.dp, height = 10.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
                            Box(Modifier.size(width = 14.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(subColor))
                            Box(Modifier.size(width = 48.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor.copy(alpha = 0.72f)))
                        }
                    }

                    HeaderWidgetStyle.COMPACT_PILL -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = subColor.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, subColor.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(width = 16.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(barColor))
                                Box(Modifier.size(width = 22.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(subColor))
                                Box(Modifier.size(width = 10.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(barColor.copy(alpha = 0.75f)))
                            }
                        }
                    }
                }
            }
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniStylePreviewSwatch(
    iconShape: CustomIconShape,
    iconBg: Color,
    iconFg: Color,
    showHeader: Boolean,
) {
    Box(
        modifier = Modifier
            .size(width = 64.dp, height = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF283048), Color(0xFF3E2F5B)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .padding(7.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showHeader) {
                Box(
                    modifier = Modifier
                        .size(width = 22.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.9f)),
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                repeat(3) {
                    IconShapePreviewGlyph(
                        shape = iconShape,
                        fillColor = iconBg,
                        dotColor = iconFg,
                        size = 13.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun IconShapePreviewGlyph(
    shape: CustomIconShape,
    fillColor: Color,
    dotColor: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (shape) {
            CustomIconShape.CIRCLE -> {
                drawCircle(color = fillColor)
            }

            CustomIconShape.SQUIRCLE -> {
                val r = w * 0.34f
                drawRoundRect(
                    color = fillColor,
                    cornerRadius = CornerRadius(r, r),
                )
            }

            CustomIconShape.ROUNDED_SQUARE -> {
                val r = w * 0.2f
                drawRoundRect(
                    color = fillColor,
                    cornerRadius = CornerRadius(r, r),
                )
            }

            CustomIconShape.TEARDROP -> {
                val path = Path().apply {
                    moveTo(w / 2f, 0f)
                    cubicTo(w * 0.85f, 0f, w, w * 0.15f, w, h / 2f)
                    cubicTo(w, h * 0.82f, w * 0.82f, h, w / 2f, h)
                    cubicTo(w * 0.18f, h, 0f, h * 0.82f, 0f, h / 2f)
                    lineTo(0f, h * 0.12f)
                    quadraticTo(0f, 0f, w * 0.12f, 0f)
                    close()
                }
                drawPath(path = path, color = fillColor)
            }
        }
        if (dotColor != Color.Transparent) {
            drawCircle(
                color = dotColor.copy(alpha = 0.88f),
                radius = w * 0.18f,
                center = Offset(w / 2f, h / 2f),
            )
        }
    }
}

@Composable
private fun MiniDotGridGlyph(
    columns: Int,
    rows: Int,
    tint: Color,
) {
    Canvas(modifier = Modifier.size(width = 34.dp, height = 26.dp)) {
        val cols = columns.coerceAtLeast(1)
        val rws = rows.coerceAtLeast(1)
        val stepX = size.width / cols
        val stepY = size.height / rws
        val dotSize = (minOf(stepX, stepY) * 0.52f).coerceAtLeast(2.dp.toPx())
        for (r in 0 until rws) {
            for (c in 0 until cols) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(
                        x = c * stepX + (stepX - dotSize) / 2f,
                        y = r * stepY + (stepY - dotSize) / 2f,
                    ),
                    size = Size(dotSize, dotSize),
                    cornerRadius = CornerRadius(dotSize * 0.3f, dotSize * 0.3f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAddAppPickerSheet(
    pageTitle: String,
    apps: List<AppInfo>,
    isCustomIconPackEnabled: Boolean,
    isExpandedLayout: Boolean = false,
    onSelectApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    val sortedApps = remember(apps) {
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }
    val filteredApps = remember(sortedApps, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            sortedApps
        } else {
            sortedApps.filter { app ->
                app.label.contains(query, ignoreCase = true) ||
                    app.originalLabel.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (isExpandedLayout) 520.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xF0151822),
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
                .fillMaxHeight(0.82f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add App to $pageTitle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${filteredApps.size} apps & shortcuts",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.58f),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.82f),
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search apps or shortcuts…",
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

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No apps match \"$searchQuery\""
                        } else {
                            "No apps available."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(
                        items = filteredApps,
                        key = { "homeadd_${it.appKey}:${it.userHandle.hashCode()}" },
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .then(
                                            if (isCustomIconPackEnabled) {
                                                Modifier
                                            } else {
                                                Modifier.clip(RoundedCornerShape(10.dp))
                                            },
                                        ),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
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
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (app.isPinnedShortcut) {
                                    Text(
                                        text = "Pinned shortcut",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.55f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
