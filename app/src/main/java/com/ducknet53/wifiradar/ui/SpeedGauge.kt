package com.ducknet53.wifiradar.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ducknet53.wifiradar.ui.theme.NeonCyan
import com.ducknet53.wifiradar.ui.theme.NeonGreen
import com.ducknet53.wifiradar.ui.theme.NeonPink
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dijital hiz ibresi (gauge). Deger degistikce igne ve yay akici
 * animasyonla hareket eder. Olcek: 0-100 Mbps.
 */
@Composable
fun SpeedGauge(
    valueMbps: Double,
    maxMbps: Double = 100.0,
    label: String,
    modifier: Modifier = Modifier
) {
    val fraction = (valueMbps / maxMbps).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 350),
        label = "gauge"
    )
    val gaugeColor = when {
        valueMbps < 10 -> NeonPink
        valueMbps < 50 -> NeonCyan
        else -> NeonGreen
    }

    Box(modifier = modifier.size(260.dp, 190.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(260.dp, 190.dp)) {
            val center = Offset(size.width / 2f, size.height * 0.62f)
            val radius = size.minDimension * 0.42f
            val startAngle = 135f
            val sweep = 270f

            // Arka plan yayi
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = 26f, cap = StrokeCap.Round)
            )
            // Deger yayi
            if (animatedFraction > 0.005f) {
                drawArc(
                    color = gaugeColor,
                    startAngle = startAngle,
                    sweepAngle = sweep * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 26f, cap = StrokeCap.Round)
                )
            }
            // Olcek cizgileri
            for (i in 0..10) {
                val tickAngle = Math.toRadians((startAngle + sweep * i / 10f).toDouble())
                val inner = radius - 34f
                val outer = radius - 22f
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(
                        center.x + (cos(tickAngle) * inner).toFloat(),
                        center.y + (sin(tickAngle) * inner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(tickAngle) * outer).toFloat(),
                        center.y + (sin(tickAngle) * outer).toFloat()
                    ),
                    strokeWidth = 3f
                )
            }
            // Igne
            val needleAngle = Math.toRadians((startAngle + sweep * animatedFraction).toDouble())
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(
                    center.x + (cos(needleAngle) * (radius - 42f)).toFloat(),
                    center.y + (sin(needleAngle) * (radius - 42f)).toFloat()
                ),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 10f, center = center)
            drawCircle(color = gaugeColor, radius = 6f, center = center)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (valueMbps > 0) "%.1f".format(valueMbps) else "0.0",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Mbps",
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                color = gaugeColor,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
