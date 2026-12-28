package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.metrics.MetricComparison
import com.example.data.metrics.MetricStatusKind
import com.example.data.model.AnalyticsPeriod
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoLabelSmall
import com.example.ui.theme.MonoTitleLarge
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.DailyTrendPoint

private val PeriodPillShape = RoundedCornerShape(14.dp)
private val MetricCardShape20 = RoundedCornerShape(20.dp)
private val BadgePillShape10 = RoundedCornerShape(10.dp)

@Composable
fun PeriodSelectorStrip(
    selected: AnalyticsPeriod,
    onSelect: (AnalyticsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), PeriodPillShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnalyticsPeriod.entries.forEach { period ->
            val active = period == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(PeriodPillShape)
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(period) }
                    .padding(vertical = 8.dp)
                    .testTag("period_btn_${period.days}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = period.shortLabelRu,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StatusBadgePill(
    label: String,
    kind: MetricStatusKind,
    modifier: Modifier = Modifier
) {
    val bg = when (kind) {
        MetricStatusKind.GOOD -> MintContainer
        MetricStatusKind.WARN -> AmberContainer
        MetricStatusKind.ALERT -> CoralContainer
        MetricStatusKind.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (kind) {
        MetricStatusKind.GOOD -> OnMintContainer
        MetricStatusKind.WARN -> OnAmberContainer
        MetricStatusKind.ALERT -> OnCoralContainer
        MetricStatusKind.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (kind) {
        MetricStatusKind.GOOD -> Icons.Filled.CheckCircle
        MetricStatusKind.WARN -> Icons.Filled.WarningAmber
        MetricStatusKind.ALERT -> Icons.Filled.ErrorOutline
        MetricStatusKind.NEUTRAL -> Icons.Filled.Info
    }
    Row(
        modifier = modifier
            .background(bg, BadgePillShape10)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun TrendLineWithTargetChart(
    points: List<DailyTrendPoint>,
    lineColor: Color,
    targetValue: Float? = null,
    refMin: Float? = null,
    refMax: Float? = null,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val allVals = remember(points, targetValue, refMin, refMax) {
        buildList {
            addAll(points.map { it.value })
            targetValue?.let { add(it) }
            refMin?.let { add(it) }
            refMax?.let { add(it) }
        }
    }
    val rawMin = allVals.minOrNull() ?: 0f
    val rawMax = allVals.maxOrNull() ?: 1f
    val padSpan = ((rawMax - rawMin) * 0.14f).coerceAtLeast(0.5f)
    val minV = rawMin - padSpan
    val maxV = rawMax + padSpan
    val span = (maxV - minV).coerceAtLeast(1f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val padY = 6.dp.toPx()
                val usableH = (h - padY * 2).coerceAtLeast(1f)
                val stepX = w / (points.size - 1).coerceAtLeast(1)

                fun yFor(v: Float): Float = h - padY - ((v - minV) / span) * usableH

                val linePath = Path()
                val fillPath = Path()
                val offsets = ArrayList<Offset>(points.size)
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = yFor(pt.value)
                    offsets.add(Offset(x, y))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }
                val fillBrush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
                )
                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                val refBandColor = MintPrimary.copy(alpha = 0.10f)
                val targetLineColor = AmberMedication.copy(alpha = 0.85f)
                val outerR = 4.dp.toPx()
                val innerR = 2.6.dp.toPx()
                val targetStrokeWidth = 1.5.dp.toPx()

                onDrawBehind {
                    if (refMin != null && refMax != null && refMax > refMin) {
                        val topY = yFor(refMax)
                        val botY = yFor(refMin)
                        drawRect(
                            color = refBandColor,
                            topLeft = Offset(0f, topY),
                            size = androidx.compose.ui.geometry.Size(w, (botY - topY).coerceAtLeast(2f))
                        )
                    }
                    if (targetValue != null) {
                        val ty = yFor(targetValue)
                        drawLine(
                            color = targetLineColor,
                            start = Offset(0f, ty),
                            end = Offset(w, ty),
                            strokeWidth = targetStrokeWidth,
                            pathEffect = dashEffect
                        )
                    }
                    drawPath(fillPath, brush = fillBrush)
                    drawPath(linePath, color = lineColor, style = stroke)
                    offsets.forEach { pt ->
                        drawCircle(Color.White, radius = outerR, center = pt)
                        drawCircle(lineColor, radius = innerR, center = pt)
                    }
                }
            }
    )
}

@Composable
fun ComparisonMetricCard(
    comparison: MetricComparison,
    accentColor: Color,
    periodLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MetricCardShape20)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = comparison.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val avgText = comparison.currentAvg?.let {
                    "Ср. за $periodLabel: ${comparison.formatValue(it)} ${comparison.unit}"
                } ?: "Нет записей за $periodLabel"
                Text(
                    text = avgText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadgePill(label = comparison.statusText, kind = comparison.statusKind)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (comparison.latestValue != null) {
                    "${comparison.formatValue(comparison.latestValue)} ${comparison.unit}"
                } else "—",
                style = MonoTitleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            comparison.formatDelta()?.let { delta ->
                val isPositive = (comparison.deltaPercent ?: 0.0) >= 0.0
                Text(
                    text = "$delta к пред. периоду",
                    style = MonoLabelSmall,
                    color = if (isPositive) MintPrimary else CoralSecondary
                )
            }
        }

        if (comparison.series.size >= 2) {
            TrendLineWithTargetChart(
                points = comparison.series,
                lineColor = accentColor,
                targetValue = comparison.targetValue?.toFloat(),
                refMin = comparison.refMin?.toFloat(),
                refMax = comparison.refMax?.toFloat()
            )
        }
        val refLine = buildList {
            comparison.targetValue?.let { add("Цель: ${comparison.formatValue(it)} ${comparison.unit}") }
            if (comparison.refMin != null && comparison.refMax != null) {
                add("Норма: ${comparison.formatValue(comparison.refMin)}–${comparison.formatValue(comparison.refMax)} ${comparison.unit}")
            }
        }.joinToString(" • ")
        if (refLine.isNotEmpty()) {
            Text(
                text = refLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    initialPeriod: AnalyticsPeriod,
    onDismiss: () -> Unit,
    onExportText: (AnalyticsPeriod) -> Unit,
    onExportCsv: (AnalyticsPeriod) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var period by remember { mutableStateOf(initialPeriod) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = MintPrimary)
                Text("Экспорт показателей здоровья", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "Сформируйте сводку для врача или таблицу CSV за выбранный период. Данные передаются через системное меню «Поделиться».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PeriodSelectorStrip(selected = period, onSelect = { period = it })

            Button(
                onClick = {
                    onExportText(period)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("export_text_report_btn")
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Отчёт для врача (текст)")
            }
            OutlinedButton(
                onClick = {
                    onExportCsv(period)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("export_csv_btn")
            ) {
                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Таблица данных (CSV)")
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
