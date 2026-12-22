package com.broeski.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.IconStyle
import com.broeski.launcher.data.model.LauncherTextAlignment

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRowItem(
    app: AppInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconStyle: IconStyle = IconStyle.FULL_COLOR,
    textAlignment: LauncherTextAlignment = LauncherTextAlignment.LEFT,
    isPolicyActive: Boolean = false,
    usageBadge: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val horizontalArrangement = when (textAlignment) {
        LauncherTextAlignment.LEFT -> Arrangement.Start
        LauncherTextAlignment.CENTER -> Arrangement.Center
        LauncherTextAlignment.RIGHT -> Arrangement.End
    }

    val labelAlign = when (textAlignment) {
        LauncherTextAlignment.LEFT -> TextAlign.Start
        LauncherTextAlignment.CENTER -> TextAlign.Center
        LauncherTextAlignment.RIGHT -> TextAlign.End
    }

    val spacing = if (iconStyle == IconStyle.TEXT_ONLY_DOT) 12.dp else 16.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement,
    ) {
        if (textAlignment != LauncherTextAlignment.RIGHT) {
            AppIconOrDot(
                app = app,
                iconStyle = iconStyle,
                monochromeFilter = monochromeFilter,
            )
            Spacer(modifier = Modifier.width(spacing))
        }

        if (textAlignment == LauncherTextAlignment.RIGHT) {
            if (usageBadge != null) {
                ScreenTimeBadge(label = usageBadge)
                Spacer(modifier = Modifier.width(6.dp))
            }
            if (isPolicyActive) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Protected by Challenge Gate",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 6f,
                ),
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = labelAlign,
            modifier = Modifier.weight(1f, fill = false),
        )

        if (textAlignment != LauncherTextAlignment.RIGHT) {
            if (isPolicyActive) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Protected by Challenge Gate",
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
            }
            if (usageBadge != null) {
                Spacer(modifier = Modifier.width(6.dp))
                ScreenTimeBadge(label = usageBadge)
            }
        }

        if (textAlignment == LauncherTextAlignment.RIGHT) {
            Spacer(modifier = Modifier.width(spacing))
            AppIconOrDot(
                app = app,
                iconStyle = iconStyle,
                monochromeFilter = monochromeFilter,
            )
        }
    }
}

@Composable
private fun AppIconOrDot(
    app: AppInfo,
    iconStyle: IconStyle,
    monochromeFilter: ColorFilter,
) {
    when (iconStyle) {
        IconStyle.TEXT_ONLY_DOT -> {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (app.isPinnedFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.78f)
                        },
                    ),
            )
        }

        IconStyle.FULL_COLOR,
        IconStyle.MONOCHROME,
        -> {
            val filter = if (iconStyle == IconStyle.MONOCHROME) monochromeFilter else null
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = filter,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
}
