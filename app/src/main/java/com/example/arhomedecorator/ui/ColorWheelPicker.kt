package com.example.arhomedecorator.ui

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val ArchitecturalPaintSwatches = listOf(
    0xFFE6DDD0L, // Warm Alabaster
    0xFFC85A32L, // Terracotta Clay
    0xFF4A6B5DL, // Sage Forest
    0xFF3E4E59L, // Nordic Slate
    0xFFD9B99BL, // Desert Sand
    0xFF2B3A42L  // Midnight Ink
)

@Composable
fun ColorWheelPicker(
    selectedColorArgb: Long,
    wallOpacity: Float,
    onColorSelected: (Long) -> Unit,
    onOpacityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var hue by remember { mutableFloatStateOf(24f) }
    var saturation by remember { mutableFloatStateOf(0.25f) }
    var brightness by remember { mutableFloatStateOf(0.90f) }

    LaunchedEffect(selectedColorArgb) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(selectedColorArgb.toInt(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2].coerceAtLeast(0.15f)
    }

    val currentBrightness = androidx.compose.runtime.rememberUpdatedState(brightness)
    val currentOnColorSelected = androidx.compose.runtime.rememberUpdatedState(onColorSelected)

    fun emitHsv(h: Float, s: Float, v: Float) {
        val colorInt = AndroidColor.HSVToColor(255, floatArrayOf(h, s, v))
        currentOnColorSelected.value(colorInt.toLong() and 0xFFFFFFFFL)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive HSV Colour Wheel
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .testTag("wall_color_wheel")
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = minOf(cx, cy)
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val angleDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                            val sat = (hypot(dx, dy) / maxR).coerceIn(0f, 1f)
                            hue = angleDeg.toFloat()
                            saturation = sat
                            emitHsv(hue, saturation, currentBrightness.value)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = minOf(cx, cy)
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val angleDeg = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                            val sat = (hypot(dx, dy) / maxR).coerceIn(0f, 1f)
                            hue = angleDeg.toFloat()
                            saturation = sat
                            emitHsv(hue, saturation, currentBrightness.value)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val hueColors = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                    drawCircle(brush = Brush.sweepGradient(hueColors, center), radius = radius, center = center)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    if (brightness < 1f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = (1f - brightness) * 0.72f),
                            radius = radius,
                            center = center
                        )
                    }
                    val rad = Math.toRadians(hue.toDouble())
                    val selX = center.x + (saturation * radius * cos(rad)).toFloat()
                    val selY = center.y + (saturation * radius * sin(rad)).toFloat()
                    drawCircle(Color.White, radius = 8.dp.toPx(), center = Offset(selX, selY), style = Stroke(width = 2.5.dp.toPx()))
                    drawCircle(Color(selectedColorArgb.toInt()), radius = 6.dp.toPx(), center = Offset(selX, selY))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(selectedColorArgb.toInt()))
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format("#%06X", selectedColorArgb and 0xFFFFFFL),
                        color = Color(0xFFFAF7F2),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Brightness ${(brightness * 100).roundToInt()}%",
                    color = Color(0xFFD5CFC5),
                    style = MaterialTheme.typography.labelSmall
                )
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        emitHsv(hue, saturation, it)
                    },
                    valueRange = 0.2f..1f,
                    modifier = Modifier
                        .height(22.dp)
                        .testTag("wall_brightness_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                Text(
                    text = "Paint Opacity ${(wallOpacity * 100).roundToInt()}%",
                    color = Color(0xFFD5CFC5),
                    style = MaterialTheme.typography.labelSmall
                )
                Slider(
                    value = wallOpacity,
                    onValueChange = onOpacityChanged,
                    valueRange = 0.2f..1f,
                    modifier = Modifier
                        .height(22.dp)
                        .testTag("wall_opacity_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF7CA392),
                        activeTrackColor = Color(0xFF7CA392)
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArchitecturalPaintSwatches.forEachIndexed { index, hex ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onColorSelected(hex) }
                        .testTag("paint_swatch_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(hex.toInt()))
                            .border(
                                width = if ((hex and 0xFFFFFFL) == (selectedColorArgb and 0xFFFFFFL)) 2.dp else 1.dp,
                                color = if ((hex and 0xFFFFFFL) == (selectedColorArgb and 0xFFFFFFL)) Color.White else Color.White.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(8.dp)
                            )
                    )
                }
            }
        }
    }
}
