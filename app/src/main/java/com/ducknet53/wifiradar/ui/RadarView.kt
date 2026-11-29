package com.ducknet53.wifiradar.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ducknet53.wifiradar.scanner.DeviceInfo
import com.ducknet53.wifiradar.ui.theme.NeonCyan
import com.ducknet53.wifiradar.ui.theme.NeonPink
import kotlin.math.cos
import kotlin.math.sin

/**
 * Neon radar animasyonu. Taranirken donen isik huzmesi ve iz birakan
 * supurme; bulunan cihazlar radarda nokta olarak belirir.
 */
@Composable
fun RadarView(
    devices: List<DeviceInfo>,
    scanning: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.size(260.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f

        // Dis halka parlamasi
        drawCircle(
            color = NeonCyan.copy(alpha = 0.12f * pulse),
            radius = maxRadius,
            center = center
        )
        // Ic halkalar
        for (fraction in listOf(0.33f, 0.66f, 1.0f)) {
            drawCircle(
                color = NeonCyan.copy(alpha = 0.55f),
                radius = maxRadius * fraction,
                center = center,
                style = Stroke(width = 2f)
            )
        }
        // Artı çizgiler
        drawLine(
            color = NeonCyan.copy(alpha = 0.3f),
            start = Offset(center.x - maxRadius, center.y),
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = 2f
        )
        drawLine(
            color = NeonCyan.copy(alpha = 0.3f),
            start = Offset(center.x, center.y - maxRadius),
            end = Offset(center.x, center.y + maxRadius),
            strokeWidth = 2f
        )

        // Donen supurme izi (taranirken aktif, durunca soluk)
        val sweepAlpha = if (scanning) 1f else 0.25f
        for (i in 0 until 14) {
            drawArc(
                color = NeonCyan.copy(alpha = (1f - i / 14f) * 0.35f * sweepAlpha),
                startAngle = sweepAngle - i * 5f - 70f,
                sweepAngle = 5f,
                useCenter = true,
                topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                size = androidx.compose.ui.geometry.Size(maxRadius * 2f, maxRadius * 2f)
            )
        }
        // Supurme cizgisi
        val rad = Math.toRadians(sweepAngle.toDouble())
        drawLine(
            color = NeonCyan.copy(alpha = 0.9f * sweepAlpha),
            start = center,
            end = Offset(
                center.x + (cos(rad) * maxRadius).toFloat(),
                center.y + (sin(rad) * maxRadius).toFloat()
            ),
            strokeWidth = 4f
        )

        // Bulunan cihazlar: IP son oktetinden turetilmis sabit konumlar
        devices.forEachIndexed { index, device ->
            val lastOctet = device.ip.substringAfterLast(".").toIntOrNull() ?: (index * 37 + 11)
            val angleDeg = (lastOctet * 47 % 360).toDouble()
            val angleRad = Math.toRadians(angleDeg)
            val radiusFraction = ((lastOctet % 85) + 12) / 100f
            val pos = Offset(
                center.x + (cos(angleRad) * maxRadius * radiusFraction).toFloat(),
                center.y + (sin(angleRad) * maxRadius * radiusFraction).toFloat()
            )
            val blipAlpha = if (scanning) (0.55f + 0.45f * pulse) else 1f
            drawCircle(
                color = NeonPink.copy(alpha = 0.25f * blipAlpha),
                radius = 16f,
                center = pos
            )
            drawCircle(
                color = NeonPink.copy(alpha = blipAlpha),
                radius = 7f,
                center = pos
            )
        }

        // Merkez nokta
        drawCircle(color = NeonCyan, radius = 8f, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = 3.5f,
            center = center
        )
    }
}
