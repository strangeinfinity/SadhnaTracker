package com.sadhna.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sadhna.tracker.ui.state.ChartBarPoint
import com.sadhna.tracker.ui.theme.SadhnaTheme
import com.sadhna.tracker.ui.theme.TABULAR_NUMERALS
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun DailyMalasChart(
    chartPoints: List<ChartBarPoint>,
    dailyTargetMalas: Int,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    var selectedPoint by remember(chartPoints) {
        mutableStateOf(chartPoints.lastOrNull())
    }

    SadhnaCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Malas",
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryAccent
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendDot(color = colors.kumkumMet, label = "Met", textColor = colors.inkSecondary)
                LegendDot(color = colors.warmAmber, label = "Partial", textColor = colors.inkSecondary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primaryContainer)
                        .border(0.5.dp, colors.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Target $dailyTargetMalas",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryAccent
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.paperRule, thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        if (chartPoints.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.paperCanvas)
                    .border(1.dp, colors.paperBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log a day or import JSON to view daily progress",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
            return@SadhnaCard
        }

        selectedPoint?.let { inspected ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.paperCanvas)
                    .border(1.dp, colors.paperBorder, RoundedCornerShape(8.dp))
                    .clickable { selectedPoint = null }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Day ${inspected.dayNumber} • ${inspected.date} (${inspected.shortDayOfWeek})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryAccent
                    )
                    Text(
                        text = "${formatMalaCount(inspected.malasCompleted)} • ${formatMantrasCount(inspected.totalMantras)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                StatusBadge(status = inspected.targetStatus)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        val chartMaxY = remember(chartPoints, dailyTargetMalas) {
            val maxLogValue = chartPoints.maxOf { it.malasCompleted }
            val rawMax = max(max(maxLogValue, dailyTargetMalas), 1)
            ceil(rawMax * 1.15f).toInt().coerceAtLeast(dailyTargetMalas + 2)
        }

        val yAxisWidth = 32.dp
        val chartHeight = 192.dp
        val bottomLabelSpace = 26.dp
        val topPadding = 10.dp

        val textMeasurer = rememberTextMeasurer()
        val labelStyle = remember(colors.inkSecondary) {
            TextStyle(
                fontSize = 10.sp,
                color = colors.inkSecondary,
                fontFeatureSettings = TABULAR_NUMERALS,
                fontWeight = FontWeight.Medium
            )
        }
        val dashEffect = remember {
            PathEffect.dashPathEffect(intervals = floatArrayOf(10f, 7f), phase = 0f)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val availablePlotWidth = (maxWidth - yAxisWidth).coerceAtLeast(180.dp)
            val density = LocalDensity.current
            val barSlotWidth = if (chartPoints.size <= 10) {
                availablePlotWidth / chartPoints.size.coerceAtLeast(1)
            } else {
                36.dp
            }
            val totalPlotWidth = maxOf(availablePlotWidth, barSlotWidth * chartPoints.size)
            val scrollState = rememberScrollState()

            LaunchedEffect(chartPoints.size) {
                scrollState.scrollTo(scrollState.maxValue)
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                // Sticky Y-Axis
                Canvas(
                    modifier = Modifier
                        .width(yAxisWidth)
                        .fillMaxHeight()
                ) {
                    val plotTop = topPadding.toPx()
                    val plotBottom = size.height - bottomLabelSpace.toPx()
                    val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                    val ticks = listOf(0, chartMaxY / 2, chartMaxY).distinct()
                    ticks.forEach { tick ->
                        val y = plotBottom - (tick.toFloat() / chartMaxY.toFloat()) * plotHeight
                        val measured = textMeasurer.measure(tick.toString(), style = labelStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (size.width - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                y = (y - measured.size.height / 2f)
                                    .coerceIn(0f, size.height - measured.size.height)
                            )
                        )
                    }
                }

                // Horizontally scrollable parchment plot
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(scrollState)
                ) {
                    val slotPx = with(density) { barSlotWidth.toPx() }
                    Canvas(
                        modifier = Modifier
                            .width(totalPlotWidth)
                            .fillMaxHeight()
                            .pointerInput(chartPoints, slotPx) {
                                detectTapGestures { offset ->
                                    val tappedIndex = (offset.x / slotPx).toInt()
                                    if (tappedIndex in chartPoints.indices) {
                                        val tapped = chartPoints[tappedIndex]
                                        selectedPoint = if (selectedPoint?.date == tapped.date) null else tapped
                                    }
                                }
                            }
                    ) {
                        val plotTop = topPadding.toPx()
                        val plotBottom = size.height - bottomLabelSpace.toPx()
                        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                        // Ruled ink horizontal lines
                        listOf(0f, 0.5f, 1f).forEach { fraction ->
                            val y = plotBottom - fraction * plotHeight
                            drawLine(
                                color = colors.paperRule,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val barWidth = (slotPx * 0.54f).coerceIn(10.dp.toPx(), 24.dp.toPx())
                        val cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        val labelStep = if (chartPoints.size <= 8) 1 else 2

                        chartPoints.forEachIndexed { index, point ->
                            val centerX = index * slotPx + slotPx / 2f
                            val barLeft = centerX - barWidth / 2f
                            val barFraction = (point.malasCompleted.toFloat() / chartMaxY.toFloat()).coerceIn(0f, 1f)
                            val barHeight = barFraction * plotHeight
                            val barTop = plotBottom - barHeight
                            val isTargetMet = point.malasCompleted >= dailyTargetMalas
                            val isSelected = selectedPoint?.date == point.date

                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = if (isTargetMet) colors.kumkumMet else colors.warmAmber,
                                    topLeft = Offset(barLeft, barTop),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = cornerRadius
                                )
                            }

                            if (isSelected) {
                                val highlightTop = if (barHeight > 0f) barTop - 1.5.dp.toPx() else plotBottom - 4.dp.toPx()
                                val highlightHeight = if (barHeight > 0f) barHeight + 1.5.dp.toPx() else 4.dp.toPx()
                                drawRoundRect(
                                    color = colors.primaryAccent,
                                    topLeft = Offset(barLeft - 1.5.dp.toPx(), highlightTop),
                                    size = Size(barWidth + 3.dp.toPx(), highlightHeight),
                                    cornerRadius = cornerRadius,
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                                drawCircle(
                                    color = colors.goldAccent,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(centerX, highlightTop)
                                )
                            }

                            if (index % labelStep == 0 || isSelected) {
                                val measured = textMeasurer.measure(point.shortDate, style = labelStyle)
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        x = (centerX - measured.size.width / 2f)
                                            .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f)),
                                        y = plotBottom + 6.dp.toPx()
                                    )
                                )
                            }
                        }

                        // Dashed horizontal target line
                        val targetFraction = (dailyTargetMalas.toFloat() / chartMaxY.toFloat()).coerceIn(0f, 1f)
                        val targetY = plotBottom - targetFraction * plotHeight
                        drawLine(
                            color = colors.primaryAccent,
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, textColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}
