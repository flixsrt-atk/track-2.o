package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.DailyPacePoint
import com.example.ui.PaceAnalysis
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TakaWarn
import com.example.ui.theme.TakaWarnSoft
import com.example.util.formatBDT
import com.example.util.formatMonthYear
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private enum class ChartMode(val label: String) {
    DAILY("Daily Bars"),
    CUMULATIVE("Cumulative"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaceChartCard(
    analysis: PaceAnalysis,
    monthlyBudget: Double,
    monthlySavingsTarget: Double,
    hasThemeBg: Boolean,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(ChartMode.DAILY) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val warnColor = TakaWarn
    val dangerColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val (statusColor, statusBg, statusIcon, statusLabel) = when {
        analysis.isOnTrack -> Quad(primaryColor, MaterialTheme.colorScheme.primaryContainer, Icons.Rounded.CheckCircle, "On track")
        analysis.isWarning -> Quad(warnColor, TakaWarnSoft, Icons.Rounded.WarningAmber, "Slightly ahead")
        else -> Quad(dangerColor, MaterialTheme.colorScheme.errorContainer, Icons.Rounded.WarningAmber, "Over pace")
    }

    TakaCard(
        modifier = modifier.fillMaxWidth(),
        hasThemeBg = hasThemeBg,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Savings & Spending Pace",
                    style = MaterialTheme.typography.titleMedium,
                    color = onSurfaceColor,
                )
                Text(
                    text = formatMonthYear(),
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                )
            }
            Surface(
                shape = CircleShape,
                color = statusBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = statusLabel,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Material 3 SingleChoiceSegmentedButtonRow
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ChartMode.entries.forEachIndexed { index, m ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = {
                        mode = m
                        selectedDay = null
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ChartMode.entries.size,
                    ),
                    modifier = Modifier.testTag("pace_mode_${m.name.lowercase()}"),
                ) {
                    Text(m.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Key metrics in M3 tonal surface containers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaceStatMini(
                label = "Spent MTD",
                value = formatBDT(analysis.monthExpenses, compact = true),
                sub = "of ${formatBDT(analysis.spendablePool, compact = true)}",
                modifier = Modifier.weight(1f),
            )
            PaceStatMini(
                label = "Safe / day",
                value = formatBDT(analysis.safeDailyPace, compact = true),
                sub = if (analysis.varianceToDate <= 0) "${formatBDT(abs(analysis.varianceToDate), compact = true)} buffer" else "${formatBDT(analysis.varianceToDate, compact = true)} over",
                subColor = if (analysis.varianceToDate <= 0) primaryColor else dangerColor,
                modifier = Modifier.weight(1f),
            )
            PaceStatMini(
                label = "Proj. Save",
                value = formatBDT(analysis.projectedSavings, compact = true),
                sub = "goal ${formatBDT(monthlySavingsTarget, compact = true)}",
                valueColor = if (analysis.projectedSavings >= monthlySavingsTarget) primaryColor else warnColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val activePoint: DailyPacePoint? = selectedDay?.let { d -> analysis.points.firstOrNull { it.day == d } }
        if (activePoint != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Day ${activePoint.day}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val valText = if (mode == ChartMode.DAILY) {
                        "Actual: ${activePoint.actualDaily?.let { formatBDT(it) } ?: "—"}  •  Pace: ${formatBDT(activePoint.safeDailyPace)}"
                    } else {
                        "Total: ${activePoint.actualCumulative?.let { formatBDT(it) } ?: "—"}  •  Target: ${formatBDT(activePoint.safeCumulativePace)}"
                    }
                    Text(
                        text = valText,
                        style = TabularNumberStyle.copy(
                            fontSize = MaterialTheme.typography.labelSmall.fontSize,
                            color = onSurfaceColor,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (analysis.points.isEmpty() || monthlyBudget <= 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = mutedColor,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Set a monthly budget in Profile to see your pace",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor,
                    )
                }
            }
        } else {
            val points = analysis.points
            val maxValue = if (mode == ChartMode.DAILY) {
                val maxBar = points.maxOfOrNull { it.actualDaily ?: 0.0 } ?: 0.0
                max(maxBar, analysis.safeDailyPace) * 1.25
            } else {
                val maxCum = points.maxOfOrNull { max(it.actualCumulative ?: 0.0, it.safeCumulativePace) } ?: 0.0
                max(maxCum, analysis.spendablePool) * 1.15
            }.coerceAtLeast(100.0)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .padding(top = 4.dp, bottom = 2.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .pointerInput(points, mode) {
                            detectTapGestures { offset ->
                                val chartWidth = size.width - 16f
                                if (chartWidth <= 0f) return@detectTapGestures
                                val ratio = ((offset.x - 8f) / chartWidth).coerceIn(0f, 1f)
                                val idx = (ratio * (points.size - 1)).roundToInt()
                                val tappedDay = points.getOrNull(idx)?.day
                                selectedDay = if (selectedDay == tappedDay) null else tappedDay
                            }
                        },
                ) {
                    val leftPad = 8f
                    val rightPad = 8f
                    val topPad = 10f
                    val bottomPad = 10f
                    val w = size.width - leftPad - rightPad
                    val h = size.height - topPad - bottomPad
                    val baseY = topPad + h

                    for (step in 0..3) {
                        val y = topPad + (h * step / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + w, y),
                            strokeWidth = 1.5f,
                        )
                    }

                    val count = points.size
                    val stepX = if (count > 1) w / (count - 1) else w
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

                    if (mode == ChartMode.DAILY) {
                        val barWidth = (w / count * 0.62f).coerceIn(5f, 22f)
                        points.forEachIndexed { idx, pt ->
                            val cx = leftPad + (w / count) * (idx + 0.5f)
                            val actual = pt.actualDaily
                            if (actual != null && actual > 0.0) {
                                val barH = ((actual / maxValue) * h).toFloat().coerceAtLeast(6f)
                                val isOver = actual > pt.safeDailyPace * 1.05
                                val barColor = when {
                                    selectedDay == pt.day -> onSurfaceColor
                                    isOver -> dangerColor
                                    else -> primaryColor
                                }
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(cx - barWidth / 2f, baseY - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            } else if (pt.day <= analysis.todayDay) {
                                drawCircle(
                                    color = gridColor,
                                    radius = 2.5f,
                                    center = Offset(cx, baseY - 2f),
                                )
                            }
                        }

                        val paceY = baseY - ((analysis.safeDailyPace / maxValue) * h).toFloat()
                        drawLine(
                            color = warnColor,
                            start = Offset(leftPad, paceY),
                            end = Offset(leftPad + w, paceY),
                            strokeWidth = 3f,
                            pathEffect = dashEffect,
                        )
                    } else {
                        val pacePath = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = leftPad + idx * stepX
                            val y = baseY - ((pt.safeCumulativePace / maxValue) * h).toFloat()
                            if (idx == 0) pacePath.moveTo(x, y) else pacePath.lineTo(x, y)
                        }
                        drawPath(
                            path = pacePath,
                            color = warnColor,
                            style = Stroke(width = 3f, cap = StrokeCap.Round, pathEffect = dashEffect),
                        )

                        val actualPoints = points.filter { it.actualCumulative != null }
                        if (actualPoints.isNotEmpty()) {
                            val linePath = Path()
                            val fillPath = Path()
                            actualPoints.forEachIndexed { idx, pt ->
                                val x = leftPad + (pt.day - 1) * stepX
                                val y = baseY - (((pt.actualCumulative ?: 0.0) / maxValue) * h).toFloat()
                                if (idx == 0) {
                                    linePath.moveTo(x, y)
                                    fillPath.moveTo(x, baseY)
                                    fillPath.lineTo(x, y)
                                } else {
                                    linePath.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                            }
                            val lastX = leftPad + (actualPoints.last().day - 1) * stepX
                            fillPath.lineTo(lastX, baseY)
                            fillPath.close()

                            val curveColor = if (analysis.isOnTrack) primaryColor else dangerColor
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(curveColor.copy(alpha = 0.25f), curveColor.copy(alpha = 0.02f)),
                                    startY = topPad,
                                    endY = baseY,
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = curveColor,
                                style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )

                            val last = actualPoints.last()
                            val dotX = leftPad + (last.day - 1) * stepX
                            val dotY = baseY - (((last.actualCumulative ?: 0.0) / maxValue) * h).toFloat()
                            drawCircle(color = Color.White, radius = 8f, center = Offset(dotX, dotY))
                            drawCircle(color = curveColor, radius = 5.5f, center = Offset(dotX, dotY))

                            selectedDay?.let { sel ->
                                val sp = actualPoints.firstOrNull { it.day == sel }
                                if (sp != null) {
                                    val sx = leftPad + (sp.day - 1) * stepX
                                    val sy = baseY - (((sp.actualCumulative ?: 0.0) / maxValue) * h).toFloat()
                                    drawLine(
                                        color = mutedColor.copy(alpha = 0.45f),
                                        start = Offset(sx, topPad),
                                        end = Offset(sx, baseY),
                                        strokeWidth = 2f,
                                    )
                                    drawCircle(color = curveColor, radius = 7f, center = Offset(sx, sy))
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val mid = analysis.daysInMonth / 2
                    listOf("1", "$mid", "${analysis.daysInMonth}").forEach { lbl ->
                        Text(
                            text = "Day $lbl",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = primaryColor, label = if (mode == ChartMode.DAILY) "Within pace" else "Actual spend")
                LegendDot(color = warnColor, label = "Safe pace")
                if (mode == ChartMode.DAILY) {
                    LegendDot(color = dangerColor, label = "Over pace")
                }
            }
        }
    }
}

@Composable
private fun PaceStatMini(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    subColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = TabularNumberStyle.copy(
                    fontSize = MaterialTheme.typography.titleSmall.fontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
