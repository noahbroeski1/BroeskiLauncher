package com.broeski.launcher.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.broeski.launcher.data.iconpack.WallpaperIconPalette
import com.broeski.launcher.data.model.CustomIconPackConfig
import com.broeski.launcher.data.model.DynamicMaterialColorToken
import java.util.Locale

private val QUICK_STATIC_SWATCHES = listOf(
    "#FFFFFF",
    "#F1F3F7",
    "#D0BCFF",
    "#A8C7FA",
    "#A8DAB5",
    "#FFDCC2",
    "#FFB4AB",
    "#000000",
    "#181A22",
    "#2B2046",
    "#102A43",
    "#1B3A2B",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HsvHexColorPickerDialog(
    title: String,
    initialColorSpec: String,
    resolvedInitialArgb: Int,
    wallpaperPalette: WallpaperIconPalette,
    onDismiss: () -> Unit,
    onConfirm: (colorSpec: String) -> Unit,
) {
    val initialHsv = remember(resolvedInitialArgb) {
        FloatArray(3).also { hsv -> AndroidColor.colorToHSV(resolvedInitialArgb, hsv) }
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0].coerceIn(0f, 360f)) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }
    var selectedDynamicToken by remember {
        mutableStateOf(DynamicMaterialColorToken.fromToken(initialColorSpec))
    }
    var hexInput by remember {
        mutableStateOf(CustomIconPackConfig.formatHexColor(resolvedInitialArgb or 0xFF000000.toInt()))
    }
    var isHexInvalid by remember { mutableStateOf(false) }

    val currentStaticArgb = remember(hue, saturation, value) {
        AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    }
    val previewColor = remember(selectedDynamicToken, wallpaperPalette, currentStaticArgb) {
        val token = selectedDynamicToken
        if (token != null) {
            val match = wallpaperPalette.dynamicTokens.firstOrNull {
                it.colorSpec.equals(token.token, ignoreCase = true)
            }
            Color(match?.argb ?: currentStaticArgb)
        } else {
            Color(currentStaticArgb)
        }
    }

    fun applyConcreteArgb(argb: Int) {
        val opaque = argb or 0xFF000000.toInt()
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(opaque, hsv)
        hue = hsv[0].coerceIn(0f, 360f)
        saturation = hsv[1].coerceIn(0f, 1f)
        value = hsv[2].coerceIn(0f, 1f)
        selectedDynamicToken = null
        hexInput = CustomIconPackConfig.formatHexColor(opaque)
        isHexInvalid = false
    }

    fun syncHexFromHsv() {
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        hexInput = CustomIconPackConfig.formatHexColor(argb)
        isHexInvalid = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xF51A1C24),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header with live swatch preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Text(
                            text = selectedDynamicToken?.displayName ?: hexInput,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(previewColor)
                            .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    )
                }

                // 2D Saturation / Value square
                SaturationValueBox(
                    hue = hue,
                    saturation = saturation,
                    value = value,
                    onSvChanged = { newS, newV ->
                        selectedDynamicToken = null
                        saturation = newS
                        value = newV
                        syncHexFromHsv()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp),
                )

                // Horizontal Hue bar
                HueSpectrumBar(
                    hue = hue,
                    onHueChanged = { newHue ->
                        selectedDynamicToken = null
                        hue = newHue
                        syncHexFromHsv()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                )

                // Hex input
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val filtered = raw
                            .filter { it == '#' || it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
                            .take(9)
                            .uppercase(Locale.US)
                        hexInput = filtered
                        selectedDynamicToken = null
                        val withHash = if (filtered.startsWith("#")) filtered else "#$filtered"
                        val parsed = if (withHash.length == 7 || withHash.length == 9) {
                            runCatching { AndroidColor.parseColor(withHash) }.getOrNull()
                        } else {
                            null
                        }
                        if (parsed != null) {
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(parsed, hsv)
                            hue = hsv[0].coerceIn(0f, 360f)
                            saturation = hsv[1].coerceIn(0f, 1f)
                            value = hsv[2].coerceIn(0f, 1f)
                            isHexInvalid = false
                        } else {
                            isHexInvalid = filtered.isNotEmpty()
                        }
                    },
                    singleLine = true,
                    isError = isHexInvalid,
                    label = { Text("Hex Color") },
                    placeholder = { Text("#FFFFFF") },
                    supportingText = if (isHexInvalid) {
                        { Text("Enter a valid #RRGGBB hex value") }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                // Pull from Wallpaper (Dynamic tokens + extracted seeds)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pull from Wallpaper (Material You)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    if (wallpaperPalette.dynamicTokens.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            wallpaperPalette.dynamicTokens.take(8).forEach { swatch ->
                                val isSelected = selectedDynamicToken?.token
                                    .equals(swatch.colorSpec, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    } else {
                                        Color.White.copy(alpha = 0.06f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            val token = DynamicMaterialColorToken.fromToken(swatch.colorSpec)
                                            applyConcreteArgb(swatch.argb)
                                            selectedDynamicToken = token
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(swatch.argb))
                                                .border(0.75.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                        )
                                        Text(
                                            text = swatch.label.removePrefix("Dynamic "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (wallpaperPalette.extractedSeeds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            wallpaperPalette.extractedSeeds.forEach { seed ->
                                val isMatch = selectedDynamicToken == null &&
                                    hexInput.equals(seed.colorSpec, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(seed.argb))
                                        .border(
                                            width = if (isMatch) 2.5.dp else 1.dp,
                                            color = if (isMatch) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White.copy(alpha = 0.30f)
                                            },
                                            shape = CircleShape,
                                        )
                                        .clickable { applyConcreteArgb(seed.argb) },
                                )
                            }
                        }
                    }
                }

                // Quick static presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Swatches",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QUICK_STATIC_SWATCHES.forEach { hex ->
                            val argb = remember(hex) { AndroidColor.parseColor(hex) }
                            val isSelected = selectedDynamicToken == null &&
                                hexInput.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White.copy(alpha = 0.30f)
                                        },
                                        shape = CircleShape,
                                    )
                                    .clickable { applyConcreteArgb(argb) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    val luminance =
                                        (0.299 * AndroidColor.red(argb) +
                                            0.587 * AndroidColor.green(argb) +
                                            0.114 * AndroidColor.blue(argb)) / 255.0
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (luminance > 0.55) Color.Black else Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val result = selectedDynamicToken?.token
                                ?: CustomIconPackConfig.formatHexColor(currentStaticArgb)
                            onConfirm(result)
                        },
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun SaturationValueBox(
    hue: Float,
    saturation: Float,
    value: Float,
    onSvChanged: (saturation: Float, value: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pureHueColor = remember(hue) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
    }
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSvChanged(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val s = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSvChanged(s, v)
                }
            },
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, pureHueColor),
            ),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
            ),
        )
        val cx = saturation * size.width
        val cy = (1f - value) * size.height
        val center = Offset(cx, cy)
        drawCircle(
            color = Color.Black.copy(alpha = 0.65f),
            radius = 10.dp.toPx(),
            center = center,
            style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Composable
private fun HueSpectrumBar(
    hue: Float,
    onHueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChanged(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChanged(fraction * 360f)
                }
            },
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(colors = hueColors),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
        val x = (hue / 360f).coerceIn(0f, 1f) * size.width
        val center = Offset(x, size.height / 2f)
        val radius = (size.height / 2f) - 1.dp.toPx()
        drawCircle(
            color = Color.White,
            radius = radius,
            center = center,
            style = Stroke(width = 2.5.dp.toPx()),
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = radius + 1.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}
