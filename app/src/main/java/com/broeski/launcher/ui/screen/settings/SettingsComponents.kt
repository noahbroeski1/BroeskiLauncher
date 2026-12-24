package com.broeski.launcher.ui.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.broeski.launcher.data.model.AlphabetSliderPosition
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.IconPackInfo
import com.broeski.launcher.data.model.LauncherTheme
import com.broeski.launcher.data.model.ScrollbarSide
import com.broeski.launcher.data.model.ThemeLayoutTarget
import com.broeski.launcher.ui.components.AppRowItem

enum class SettingsCategory(val title: String) {
    APPEARANCE("Appearance & Customization"),
    LAYOUT_PAGES("Functionality & Layout"),
    FOCUS("Focus & Anti-Doomscrolling"),
    DATA_SYSTEM("Data & System"),
}

enum class SettingsDestination(val title: String) {
    HUB("Settings"),
    THEME_TYPOGRAPHY("Theme & Typography"),
    CUSTOM_ICON_STUDIO("Custom Icon Studio"),
    BOTTOM_BAR("Bottom Bar (Dock)"),
    FOLDABLE_LAYOUTS("Cover & Inner Layouts"),
    PAGE_MANAGER("Page Manager"),
    DRAWER_SORT_FOLDERS("App List & Folders"),
    HEADER_WIDGET("Clock & Header Widget"),
    APP_RULES_CHALLENGES("App Rules & Challenges"),
    PROMO_DETECTOR("Promo Notification Detector"),
    DAILY_USAGE_BADGES("Daily Usage Badges"),
    BACKUP_RESTORE("Export / Import Theme"),
    PERMISSIONS_STATUS("Permissions Status"),
}

data class SettingsHubItem(
    val id: String,
    val category: SettingsCategory,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String = "",
    val onClick: () -> Unit,
)

@Composable
fun SettingsCategoryGroupCard(
    categoryTitle: String,
    items: List<SettingsHubItem>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = categoryTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, item ->
                    SettingsHubRow(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        onClick = item.onClick,
                    )
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditingLayoutTargetBar(
    editingLayoutTarget: ThemeLayoutTarget,
    isExpandedLayout: Boolean,
    onSelectEditingLayoutTarget: (ThemeLayoutTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val currentDeviceLabel = if (isExpandedLayout) "Inner" else "Cover"
            Text(
                text = "Editing layout • Active screen: $currentDeviceLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThemeLayoutTarget.entries.forEach { target ->
                    val selected = editingLayoutTarget == target
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectEditingLayoutTarget(target) },
                        label = { Text(target.displayName) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun ExpandableSettingsSectionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val chevronRotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "expandableSectionChevron",
    ).value

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun LiveThemePreviewCard(
    theme: LauncherTheme,
    previewApps: List<AppInfo>,
) {
    val previewBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1F2235),
                Color(0xFF2B2444),
                Color(0xFF171A24),
            ),
        )
    }
    val scrollbarOnLeft = theme.effectiveScrollbarSide == ScrollbarSide.LEFT
    val previewScrollbarAlignment = when (theme.alphabetSliderPosition) {
        AlphabetSliderPosition.BOTTOM_LEFT -> Alignment.BottomStart
        AlphabetSliderPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        AlphabetSliderPosition.CENTER_LEFT -> Alignment.CenterStart
        AlphabetSliderPosition.CENTER_RIGHT -> Alignment.CenterEnd
        AlphabetSliderPosition.FULL_HEIGHT -> if (scrollbarOnLeft) Alignment.CenterStart else Alignment.CenterEnd
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(previewBrush)
            .padding(vertical = 12.dp, horizontal = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (scrollbarOnLeft) 24.dp else 0.dp,
                    end = if (scrollbarOnLeft) 0.dp else 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(theme.rowSpacingDp.dp),
        ) {
            previewApps.forEach { app ->
                AppRowItem(
                    app = app,
                    iconStyle = theme.iconStyle,
                    textAlignment = theme.textAlignment,
                    isCustomIconPackEnabled = theme.customIconPack.isEnabled,
                    iconSizeDp = theme.customIconPack.iconSizeDp.dp,
                    onClick = {},
                )
            }
        }

        Column(
            modifier = Modifier
                .align(previewScrollbarAlignment)
                .then(
                    if (theme.alphabetSliderPosition == AlphabetSliderPosition.FULL_HEIGHT) {
                        Modifier.fillMaxHeight()
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                if (theme.alphabetSliderPosition == AlphabetSliderPosition.FULL_HEIGHT) 6.dp else 4.dp,
            ),
        ) {
            listOf('A', 'F', 'M', 'S', 'Z').forEachIndexed { index, letter ->
                val isSelected = index == 2
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (isSelected) {
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    } else {
                        Modifier
                    },
                ) {
                    Text(
                        text = letter.toString(),
                        fontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.65f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionStatusPill(
    label: String,
    enabled: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (enabled) {
            Color(0xFF1F3B2C)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        border = BorderStroke(
            1.dp,
            if (enabled) {
                Color(0xFF66D19E).copy(alpha = 0.55f)
            } else {
                Color.White.copy(alpha = 0.14f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (enabled) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF66D19E),
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = if (enabled) "$label: On" else "$label: Off",
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
fun IconPackRow(
    label: String,
    packageName: String?,
    iconPack: IconPackInfo?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconPack?.icon != null) {
                Image(
                    bitmap = iconPack.icon,
                    contentDescription = label,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!packageName.isNullOrBlank()) {
                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
