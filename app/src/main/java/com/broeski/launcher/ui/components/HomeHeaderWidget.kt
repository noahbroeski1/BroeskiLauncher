package com.broeski.launcher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.broeski.launcher.data.model.HeaderWidgetConfig
import com.broeski.launcher.data.model.HeaderWidgetStyle
import com.broeski.launcher.data.model.LauncherTextAlignment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Immutable
data class BatteryStatus(
    val percent: Int?,
    val isCharging: Boolean,
)

@Composable
fun rememberCurrentTimeMillis(): Long {
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            val millisUntilNextMinute = 60_000L - (now % 60_000L)
            delay(millisUntilNextMinute)
            currentTimeMillis = System.currentTimeMillis()
        }
    }
    return currentTimeMillis
}

@Composable
fun rememberBatteryStatus(): BatteryStatus {
    val context = LocalContext.current
    var status by remember {
        mutableStateOf(
            BatteryStatus(
                percent = readFallbackBatteryPercent(context),
                isCharging = false,
            ),
        )
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    status = parseBatteryIntent(intent, ctx ?: context)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.getOrNull()
        if (stickyIntent != null) {
            status = parseBatteryIntent(stickyIntent, context)
        } else {
            status = status.copy(percent = readFallbackBatteryPercent(context))
        }

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return status
}

private fun parseBatteryIntent(intent: Intent, context: Context): BatteryStatus {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val computedPercent = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
    } else {
        readFallbackBatteryPercent(context)
    }
    val batteryStatus = intent.getIntExtra(
        BatteryManager.EXTRA_STATUS,
        BatteryManager.BATTERY_STATUS_UNKNOWN,
    )
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val isCharging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING || plugged != 0
    return BatteryStatus(percent = computedPercent, isCharging = isCharging)
}

private fun readFallbackBatteryPercent(context: Context): Int? = runCatching {
    val manager = context.getSystemService(BatteryManager::class.java)
    manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
}.getOrNull()

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeHeaderWidget(
    config: HeaderWidgetConfig,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    batteryStatus: BatteryStatus = rememberBatteryStatus(),
    interactive: Boolean = true,
    compactPreview: Boolean = false,
    onDateClick: () -> Unit = {},
    onClockClick: () -> Unit = {},
    onBatteryClick: () -> Unit = {},
    onLongPress: () -> Unit = {},
) {
    val context = LocalContext.current
    val nowMillis = rememberCurrentTimeMillis()
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timePattern = if (is24Hour) "H:mm" else "h:mm"

    val timeText = remember(nowMillis / 60_000L, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val fullDateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val shortDateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val horizontalAlignment = when (config.alignment) {
        LauncherTextAlignment.LEFT -> Alignment.Start
        LauncherTextAlignment.CENTER -> Alignment.CenterHorizontally
        LauncherTextAlignment.RIGHT -> Alignment.End
    }
    val boxAlignment = when (config.alignment) {
        LauncherTextAlignment.LEFT -> Alignment.CenterStart
        LauncherTextAlignment.CENTER -> Alignment.Center
        LauncherTextAlignment.RIGHT -> Alignment.CenterEnd
    }
    val textAlign = when (config.alignment) {
        LauncherTextAlignment.LEFT -> TextAlign.Start
        LauncherTextAlignment.CENTER -> TextAlign.Center
        LauncherTextAlignment.RIGHT -> TextAlign.End
    }

    val timeShadow = Shadow(
        color = Color.Black.copy(alpha = 0.48f),
        offset = Offset(0f, 2f),
        blurRadius = 10f,
    )
    val subShadow = Shadow(
        color = Color.Black.copy(alpha = 0.42f),
        offset = Offset(0f, 1f),
        blurRadius = 6f,
    )

    val showBattery = config.showBattery && batteryStatus.percent != null

    when (config.style) {
        HeaderWidgetStyle.MINIMAL_STACK -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = horizontalAlignment,
            ) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (compactPreview) 30.sp else 48.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.2).sp,
                        shadow = timeShadow,
                    ),
                    color = Color.White,
                    textAlign = textAlign,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            enabled = interactive,
                            onClick = onClockClick,
                            onLongClick = onLongPress,
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
                Spacer(modifier = Modifier.height(if (compactPreview) 1.dp else 2.dp))
                Text(
                    text = fullDateText,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (compactPreview) 12.sp else 16.sp,
                        fontWeight = FontWeight.Normal,
                        shadow = subShadow,
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(
                            enabled = interactive,
                            onClick = onDateClick,
                            onLongClick = onLongPress,
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
                if (showBattery) {
                    Spacer(modifier = Modifier.height(if (compactPreview) 4.dp else 6.dp))
                    BatteryStatusInline(
                        batteryStatus = batteryStatus,
                        fontFamily = fontFamily,
                        compact = compactPreview,
                        showChargingWord = !compactPreview,
                        interactive = interactive,
                        onClick = onBatteryClick,
                        onLongPress = onLongPress,
                    )
                }
            }
        }

        HeaderWidgetStyle.SPLIT_BAR -> {
            val rightAlignment = when (config.alignment) {
                LauncherTextAlignment.LEFT -> Alignment.End
                LauncherTextAlignment.CENTER -> Alignment.CenterHorizontally
                LauncherTextAlignment.RIGHT -> Alignment.End
            }
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (compactPreview) 28.sp else 44.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1.0).sp,
                        shadow = timeShadow,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            enabled = interactive,
                            onClick = onClockClick,
                            onLongClick = onLongPress,
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    horizontalAlignment = rightAlignment,
                    verticalArrangement = Arrangement.spacedBy(if (compactPreview) 4.dp else 6.dp),
                ) {
                    Text(
                        text = shortDateText,
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compactPreview) 11.sp else 14.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = subShadow,
                        ),
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                enabled = interactive,
                                onClick = onDateClick,
                                onLongClick = onLongPress,
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                    if (showBattery) {
                        BatteryStatusPill(
                            batteryStatus = batteryStatus,
                            fontFamily = fontFamily,
                            compact = compactPreview,
                            interactive = interactive,
                            onClick = onBatteryClick,
                            onLongPress = onLongPress,
                        )
                    }
                }
            }
        }

        HeaderWidgetStyle.EDITORIAL_SERIF -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = horizontalAlignment,
            ) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (compactPreview) 36.sp else 58.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.8).sp,
                        shadow = timeShadow,
                    ),
                    color = Color.White,
                    textAlign = textAlign,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            enabled = interactive,
                            onClick = onClockClick,
                            onLongClick = onLongPress,
                        )
                        .padding(horizontal = 4.dp, vertical = 0.dp),
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = if (compactPreview) 3.dp else 5.dp)
                        .size(width = if (compactPreview) 22.dp else 28.dp, height = 1.5.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(999.dp),
                        ),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 5.dp else 7.dp),
                ) {
                    Text(
                        text = fullDateText.uppercase(Locale.getDefault()),
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = if (compactPreview) 9.sp else 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            shadow = subShadow,
                        ),
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .combinedClickable(
                                enabled = interactive,
                                onClick = onDateClick,
                                onLongClick = onLongPress,
                            )
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                    )
                    if (showBattery) {
                        Text(
                            text = "·",
                            style = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = if (compactPreview) 9.sp else 11.sp,
                                shadow = subShadow,
                            ),
                            color = Color.White.copy(alpha = 0.50f),
                        )
                        BatteryStatusInline(
                            batteryStatus = batteryStatus,
                            fontFamily = fontFamily,
                            compact = true,
                            showChargingWord = false,
                            interactive = interactive,
                            onClick = onBatteryClick,
                            onLongPress = onLongPress,
                        )
                    }
                }
            }
        }

        HeaderWidgetStyle.COMPACT_PILL -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = boxAlignment,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.34f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compactPreview) 10.dp else 14.dp,
                            vertical = if (compactPreview) 5.dp else 8.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 6.dp else 8.dp),
                    ) {
                        Text(
                            text = timeText,
                            style = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = if (compactPreview) 12.sp else 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .combinedClickable(
                                    enabled = interactive,
                                    onClick = onClockClick,
                                    onLongClick = onLongPress,
                                )
                                .padding(horizontal = 2.dp),
                        )
                        Text(
                            text = "·",
                            style = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = if (compactPreview) 11.sp else 13.sp,
                            ),
                            color = Color.White.copy(alpha = 0.45f),
                        )
                        Text(
                            text = shortDateText,
                            style = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = if (compactPreview) 11.sp else 13.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .combinedClickable(
                                    enabled = interactive,
                                    onClick = onDateClick,
                                    onLongClick = onLongPress,
                                )
                                .padding(horizontal = 2.dp),
                        )
                        if (showBattery) {
                            Text(
                                text = "·",
                                style = TextStyle(
                                    fontFamily = fontFamily,
                                    fontSize = if (compactPreview) 11.sp else 13.sp,
                                ),
                                color = Color.White.copy(alpha = 0.45f),
                            )
                            BatteryStatusInline(
                                batteryStatus = batteryStatus,
                                fontFamily = fontFamily,
                                compact = true,
                                showChargingWord = false,
                                interactive = interactive,
                                onClick = onBatteryClick,
                                onLongPress = onLongPress,
                                horizontalPadding = 2.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BatteryStatusInline(
    batteryStatus: BatteryStatus,
    fontFamily: FontFamily,
    compact: Boolean,
    showChargingWord: Boolean,
    interactive: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    horizontalPadding: Dp = 4.dp,
) {
    val percent = batteryStatus.percent ?: return
    val accentColor = batteryAccentColor(batteryStatus)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .combinedClickable(
                enabled = interactive,
                onClick = onClick,
                onLongClick = onLongPress,
            )
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
    ) {
        BatteryGlyph(
            percent = percent,
            isCharging = batteryStatus.isCharging,
            tint = accentColor,
            width = if (compact) 16.dp else 19.dp,
            height = if (compact) 9.dp else 11.dp,
        )
        if (batteryStatus.isCharging) {
            ChargingBoltGlyph(
                tint = accentColor,
                size = if (compact) 10.dp else 11.dp,
            )
        }
        val label = if (showChargingWord && batteryStatus.isCharging) {
            "$percent% · Charging"
        } else {
            "$percent%"
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = if (compact) 10.sp else 12.sp,
                fontWeight = FontWeight.Medium,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.4f),
                    offset = Offset(0f, 1f),
                    blurRadius = 4f,
                ),
            ),
            color = accentColor.copy(alpha = 0.9f),
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BatteryStatusPill(
    batteryStatus: BatteryStatus,
    fontFamily: FontFamily,
    compact: Boolean,
    interactive: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val percent = batteryStatus.percent ?: return
    val accentColor = batteryAccentColor(batteryStatus)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .combinedClickable(
                enabled = interactive,
                onClick = onClick,
                onLongClick = onLongPress,
            ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
        ) {
            BatteryGlyph(
                percent = percent,
                isCharging = batteryStatus.isCharging,
                tint = accentColor,
                width = if (compact) 15.dp else 18.dp,
                height = if (compact) 9.dp else 10.dp,
            )
            if (batteryStatus.isCharging) {
                ChargingBoltGlyph(
                    tint = accentColor,
                    size = if (compact) 9.dp else 11.dp,
                )
            }
            Text(
                text = "$percent%",
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = if (compact) 10.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = accentColor.copy(alpha = 0.94f),
                maxLines = 1,
            )
        }
    }
}

private fun batteryAccentColor(batteryStatus: BatteryStatus): Color = when {
    batteryStatus.isCharging -> Color(0xFF86EFAC)
    (batteryStatus.percent ?: 100) <= 15 -> Color(0xFFFCA5A5)
    else -> Color.White
}

@Composable
private fun BatteryGlyph(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    width: Dp,
    height: Dp,
) {
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val strokePx = 1.2.dp.toPx()
        val nubWidth = size.width * 0.12f
        val bodyWidth = size.width - nubWidth - strokePx * 0.8f
        val bodyHeight = size.height - strokePx
        val top = strokePx / 2f
        val left = strokePx / 2f
        val corner = CornerRadius(size.height * 0.24f, size.height * 0.24f)

        drawRoundRect(
            color = tint.copy(alpha = if (isCharging) 0.85f else 0.72f),
            topLeft = Offset(left, top),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = corner,
            style = Stroke(width = strokePx),
        )

        val nubHeight = bodyHeight * 0.44f
        drawRoundRect(
            color = tint.copy(alpha = 0.68f),
            topLeft = Offset(left + bodyWidth + strokePx * 0.6f, top + (bodyHeight - nubHeight) / 2f),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(nubWidth / 2f, nubWidth / 2f),
        )

        val fillInset = strokePx * 1.35f
        val maxFillWidth = (bodyWidth - fillInset * 2f).coerceAtLeast(0f)
        val fillFraction = (percent.coerceIn(0, 100) / 100f)
        val fillWidth = (maxFillWidth * fillFraction).coerceAtLeast(if (percent > 0) 1.5.dp.toPx() else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = tint.copy(alpha = 0.92f),
                topLeft = Offset(left + fillInset, top + fillInset),
                size = Size(fillWidth, (bodyHeight - fillInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(size.height * 0.12f, size.height * 0.12f),
            )
        }
    }
}

@Composable
private fun ChargingBoltGlyph(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.04f)
            lineTo(w * 0.16f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.40f, h * 0.96f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
