package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.Equipment

@Composable
fun EquipmentIllustration(
    equipment: Equipment,
    accentColor: Color,
    steelColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.055f).coerceIn(2.5f, 5.5f)

        when (equipment) {
            Equipment.BARBELL -> {
                // Horizontal Olympic bar + twin bumper plates on both ends
                drawLine(steelColor, Offset(w * 0.06f, h * 0.5f), Offset(w * 0.94f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawRoundRect(accentColor, Offset(w * 0.14f, h * 0.20f), Size(w * 0.09f, h * 0.60f), CornerRadius(4f, 4f))
                drawRoundRect(steelColor, Offset(w * 0.24f, h * 0.28f), Size(w * 0.06f, h * 0.44f), CornerRadius(3f, 3f))
                drawRoundRect(accentColor, Offset(w * 0.77f, h * 0.20f), Size(w * 0.09f, h * 0.60f), CornerRadius(4f, 4f))
                drawRoundRect(steelColor, Offset(w * 0.70f, h * 0.28f), Size(w * 0.06f, h * 0.44f), CornerRadius(3f, 3f))
            }
            Equipment.DUMBBELLS -> {
                // Two angled free weights
                drawLine(steelColor, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                drawRoundRect(accentColor, Offset(w * 0.12f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(6f, 6f))
                drawRoundRect(steelColor, Offset(w * 0.26f, h * 0.30f), Size(w * 0.08f, h * 0.40f), CornerRadius(4f, 4f))
                drawRoundRect(accentColor, Offset(w * 0.74f, h * 0.24f), Size(w * 0.14f, h * 0.52f), CornerRadius(6f, 6f))
                drawRoundRect(steelColor, Offset(w * 0.66f, h * 0.30f), Size(w * 0.08f, h * 0.40f), CornerRadius(4f, 4f))
            }
            Equipment.KETTLEBELLS -> {
                // Cast-iron sphere with arched top grip
                drawArc(
                    color = steelColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.14f),
                    size = Size(w * 0.36f, h * 0.32f),
                    style = Stroke(width = stroke * 1.35f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = accentColor,
                    radius = w * 0.25f,
                    center = Offset(w * 0.50f, h * 0.60f)
                )
                drawLine(steelColor.copy(alpha = 0.6f), Offset(w * 0.35f, h * 0.84f), Offset(w * 0.65f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Equipment.CABLES -> {
                // Dual cable tower frame & handles
                drawLine(steelColor, Offset(w * 0.18f, h * 0.16f), Offset(w * 0.82f, h * 0.16f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.20f, h * 0.16f), Offset(w * 0.20f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.80f, h * 0.16f), Offset(w * 0.80f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.32f, h * 0.16f), Offset(w * 0.42f, h * 0.56f), strokeWidth = stroke * 0.7f, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.68f, h * 0.16f), Offset(w * 0.58f, h * 0.56f), strokeWidth = stroke * 0.7f, cap = StrokeCap.Round)
                drawCircle(accentColor, radius = w * 0.06f, center = Offset(w * 0.42f, h * 0.60f))
                drawCircle(accentColor, radius = w * 0.06f, center = Offset(w * 0.58f, h * 0.60f))
            }
            Equipment.BENCH -> {
                // Upholstered incline/flat training bench
                drawRoundRect(accentColor, Offset(w * 0.16f, h * 0.42f), Size(w * 0.68f, h * 0.14f), CornerRadius(6f, 6f))
                drawLine(steelColor, Offset(w * 0.28f, h * 0.56f), Offset(w * 0.24f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.72f, h * 0.56f), Offset(w * 0.76f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.34f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.66f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Equipment.PULL_UP_BAR -> {
                // Overhead pull-up bar with angled grips
                drawLine(accentColor, Offset(w * 0.12f, h * 0.28f), Offset(w * 0.88f, h * 0.28f), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.24f, h * 0.28f), Offset(w * 0.24f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.76f, h * 0.28f), Offset(w * 0.76f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.32f, h * 0.28f), Offset(w * 0.38f, h * 0.42f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.68f, h * 0.28f), Offset(w * 0.62f, h * 0.42f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Equipment.MACHINES -> {
                // Selectorized stack + seat + lever arm
                drawRoundRect(steelColor, Offset(w * 0.56f, h * 0.16f), Size(w * 0.26f, h * 0.68f), CornerRadius(6f, 6f), style = Stroke(width = stroke))
                for (i in 0..3) {
                    val y = h * (0.28f + i * 0.12f)
                    drawLine(accentColor, Offset(w * 0.61f, y), Offset(w * 0.77f, y), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
                }
                drawLine(steelColor, Offset(w * 0.22f, h * 0.68f), Offset(w * 0.56f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.30f, h * 0.32f), Offset(w * 0.56f, h * 0.44f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            Equipment.SQUAT_RACK -> {
                // Upright power rack cage with barbell
                drawLine(steelColor, Offset(w * 0.22f, h * 0.14f), Offset(w * 0.22f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.78f, h * 0.14f), Offset(w * 0.78f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.22f, h * 0.18f), Offset(w * 0.78f, h * 0.18f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(w * 0.10f, h * 0.46f), Offset(w * 0.90f, h * 0.46f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                drawRoundRect(accentColor, Offset(w * 0.12f, h * 0.34f), Size(w * 0.06f, h * 0.24f), CornerRadius(3f, 3f))
                drawRoundRect(accentColor, Offset(w * 0.82f, h * 0.34f), Size(w * 0.06f, h * 0.24f), CornerRadius(3f, 3f))
            }
            Equipment.BANDS -> {
                // Looped resistance band
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(w * 0.20f, h * 0.28f),
                    size = Size(w * 0.60f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                    style = Stroke(width = stroke * 1.35f)
                )
                drawLine(steelColor, Offset(w * 0.16f, h * 0.40f), Offset(w * 0.16f, h * 0.60f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.84f, h * 0.40f), Offset(w * 0.84f, h * 0.60f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
            }
            Equipment.BODYWEIGHT -> {
                // Minimal athletic calisthenics silhouette
                drawCircle(accentColor, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.22f))
                val bodyPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                drawPath(bodyPath, accentColor, style = Stroke(width = stroke * 1.2f, cap = StrokeCap.Round))
                drawLine(accentColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.60f), strokeWidth = stroke * 1.3f, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.34f, h * 0.86f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                drawLine(steelColor, Offset(w * 0.50f, h * 0.60f), Offset(w * 0.66f, h * 0.86f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
            }
        }
    }
}
