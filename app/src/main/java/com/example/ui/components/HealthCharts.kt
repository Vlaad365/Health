package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MintVibrant
import com.example.ui.theme.MonoHeadlineMedium
import com.example.ui.theme.MonoHeadlineSmall
import com.example.ui.viewmodel.DailyTrendPoint

@Composable
fun WellnessScoreRing(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    label: String = "Баланс"
) {
    val targetSweep = (score.coerceIn(0, 100) / 100f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "wellnessSweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val sweepBrush = remember {
        Brush.sweepGradient(
            colors = listOf(MintPrimary, MintVibrant, CoralSecondary, MintPrimary)
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .drawWithCache {
                    val strokeWidth = 12.dp.toPx()
                    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    val diameter = this.size.minDimension - strokeWidth
                    val topLeft = Offset(
                        (this.size.width - diameter) / 2f,
                        (this.size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)
                    onDrawBehind {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke
                        )
                        if (animatedSweep > 0f) {
                            drawArc(
                                brush = sweepBrush,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke
                            )
                        }
                    }
                }
        ) {}
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MonoHeadlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyBarChart(
    points: List<DailyTrendPoint>,
    goalValue: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 132.dp
) {
    if (points.isEmpty()) return
    val maxVal = remember(points, goalValue) { maxOf(goalValue, points.maxOf { it.value }, 1f) * 1.12f }
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val slotWidth = w / points.size
                    val barWidth = (slotWidth * 0.48f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    val barBrush = Brush.verticalGradient(
                        colors = listOf(barColor, barColor.copy(alpha = 0.65f))
                    )
                    val goalLineColor = barColor.copy(alpha = 0.45f)
                    val dashWidth = 1.5.dp.toPx()
                    val baseWidth = 1.dp.toPx()
                    val padTop = 8.dp.toPx()
                    val minBarH = 4.dp.toPx()
                    onDrawBehind {
                        if (goalValue > 0f) {
                            val goalY = h - ((goalValue / maxVal) * h).coerceIn(4f, h - 4f)
                            drawLine(
                                color = goalLineColor,
                                start = Offset(0f, goalY),
                                end = Offset(w, goalY),
                                strokeWidth = dashWidth,
                                pathEffect = dashEffect
                            )
                        }
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, h - baseWidth),
                            end = Offset(w, h - baseWidth),
                            strokeWidth = baseWidth
                        )
                        points.forEachIndexed { index, point ->
                            val ratio = (point.value / maxVal).coerceIn(0f, 1f)
                            val barH = (ratio * (h - padTop)).coerceAtLeast(minBarH)
                            val left = slotWidth * index + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(left, h - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = corner
                            )
                        }
                    }
                }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MiniSparkline(
    values: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val minV = remember(values) { values.minOrNull() ?: 0f }
    val maxV = remember(values) { values.maxOrNull() ?: 1f }
    val span = (maxV - minV).coerceAtLeast(1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val pad = 8.dp.toPx()
                val usableH = (h - pad * 2).coerceAtLeast(1f)
                val stepX = w / (values.size - 1).coerceAtLeast(1)

                val linePath = Path()
                val fillPath = Path()
                val points = ArrayList<Offset>(values.size)

                values.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = h - pad - ((v - minV) / span) * usableH
                    points.add(Offset(x, y))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == values.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }
                val fillBrush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                )
                val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                val outerR = 5.dp.toPx()
                val innerR = 3.5.dp.toPx()

                onDrawBehind {
                    drawPath(path = fillPath, brush = fillBrush)
                    drawPath(path = linePath, color = lineColor, style = stroke)
                    points.forEach { pt ->
                        drawCircle(color = Color.White, radius = outerR, center = pt)
                        drawCircle(color = lineColor, radius = innerR, center = pt)
                    }
                }
            }
    )
}

@Composable
fun BreathingCircleCanvas(
    scaleFraction: Float,
    phaseLabel: String,
    secondsLeft: Int,
    modifier: Modifier = Modifier
) {
    val smoothScale by animateFloatAsState(
        targetValue = scaleFraction.coerceIn(0.35f, 1f),
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "breathingScale"
    )

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val outerColor = LavenderTertiary.copy(alpha = 0.10f)
                    val midColor = MintPrimary.copy(alpha = 0.16f)
                    val gradBrush = Brush.radialGradient(
                        colors = listOf(MintVibrant, LavenderTertiary),
                        center = center,
                        radius = maxR
                    )
                    onDrawBehind {
                        drawCircle(color = outerColor, radius = maxR, center = center)
                        drawCircle(
                            color = midColor,
                            radius = maxR * (0.55f + 0.35f * smoothScale),
                            center = center
                        )
                        drawCircle(
                            brush = gradBrush,
                            radius = maxR * 0.72f * smoothScale,
                            center = center
                        )
                    }
                }
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            if (secondsLeft > 0) {
                Text(
                    text = "${secondsLeft}с",
                    style = MonoHeadlineSmall,
                    color = Color.White
                )
            }
        }
    }
}
