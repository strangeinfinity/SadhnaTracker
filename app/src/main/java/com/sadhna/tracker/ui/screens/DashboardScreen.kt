package com.sadhna.tracker.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sadhna.tracker.R
import com.sadhna.tracker.ui.components.DailyMalasChart
import com.sadhna.tracker.ui.components.PaperIconBadge
import com.sadhna.tracker.ui.components.SadhnaCard
import com.sadhna.tracker.ui.components.formatDecimal
import com.sadhna.tracker.ui.components.formatInt
import com.sadhna.tracker.ui.components.formatLong
import com.sadhna.tracker.ui.components.formatMalaCount
import com.sadhna.tracker.ui.state.SadhnaUiState
import com.sadhna.tracker.ui.theme.SadhnaTheme

@Composable
fun DashboardScreen(
    uiState: SadhnaUiState,
    onImportJsonClick: () -> Unit,
    onQuickLogClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    val kpis = uiState.kpis
    val settings = uiState.settings

    if (!uiState.isLoaded) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.paperCanvas),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = colors.primaryAccent,
                strokeWidth = 3.dp
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paperCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "goal_card") {
            GoalProgressCard(
                totalTargetMalas = settings.totalTargetMalas,
                completedMalas = kpis.totalMalas,
                remainingMalas = kpis.remainingMalas,
                goalPercent = kpis.goalPercent,
                goalFraction = kpis.goalProgressFraction,
                defaultMantra = settings.defaultMantra,
                defaultGuru = settings.defaultGuru
            )
        }

        if (kpis.totalDaysLogged == 0) {
            item(key = "empty_banner") {
                EmptyDashboardBanner(
                    onImportJsonClick = onImportJsonClick,
                    onQuickLogClick = onQuickLogClick
                )
            }
        }

        item(key = "kpi_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperKpiCard(
                        title = "Days Logged",
                        value = formatInt(kpis.totalDaysLogged),
                        iconRes = R.drawable.ic_sadhna_calendar,
                        modifier = Modifier.weight(1f)
                    )
                    PaperKpiCard(
                        title = "Total Malas",
                        value = formatInt(kpis.totalMalas),
                        iconRes = R.drawable.ic_mala_beads,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperKpiCard(
                        title = "Total Mantras",
                        value = formatLong(kpis.totalMantras),
                        iconRes = R.drawable.ic_mantra_diya,
                        modifier = Modifier.weight(1f)
                    )
                    PaperKpiCard(
                        title = "Daily Average",
                        value = formatDecimal(kpis.dailyAverageMalas),
                        iconRes = R.drawable.ic_daily_avg,
                        modifier = Modifier.weight(1f)
                    )
                }

                TargetHitRateCard(
                    hitRatePercent = kpis.targetHitRatePercent,
                    targetMetDays = kpis.targetMetDays,
                    totalDays = kpis.totalDaysLogged
                )
            }
        }

        item(key = "daily_chart") {
            DailyMalasChart(
                chartPoints = uiState.chartPoints,
                dailyTargetMalas = settings.dailyTargetMalas
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun GoalProgressCard(
    totalTargetMalas: Int,
    completedMalas: Int,
    remainingMalas: Int,
    goalPercent: Float,
    goalFraction: Float,
    defaultMantra: String,
    defaultGuru: String
) {
    val colors = SadhnaTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = goalFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "goal_progress"
    )

    SadhnaCard(
        containerColor = colors.paperParchment,
        borderColor = colors.goldAccent.copy(alpha = 0.65f),
        accentStripColor = colors.primaryAccent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatInt(totalTargetMalas)} Mala Sankalpa",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (defaultGuru.isNotBlank()) {
                        "$defaultMantra • $defaultGuru"
                    } else {
                        defaultMantra
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.paperRule, thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    GoalMetricColumn(
                        label = "Completed",
                        value = formatMalaCount(completedMalas)
                    )
                    GoalMetricColumn(
                        label = "Remaining",
                        value = formatMalaCount(remainingMalas)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(42.dp))
                    .background(colors.paperCanvas.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(78.dp)) {
                    val strokeWidth = 7.dp.toPx()
                    drawArc(
                        color = colors.paperBorder,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = colors.primaryAccent,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${formatDecimal(goalPercent)}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryAccent
                )
            }
        }
    }
}

@Composable
private fun GoalMetricColumn(
    label: String,
    value: String
) {
    val colors = SadhnaTheme.colors
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.inkPrimary
        )
    }
}

@Composable
private fun PaperKpiCard(
    title: String,
    value: String,
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier
) {
    val colors = SadhnaTheme.colors
    SadhnaCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            PaperIconBadge(iconRes = iconRes)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.primaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TargetHitRateCard(
    hitRatePercent: Float,
    targetMetDays: Int,
    totalDays: Int
) {
    val colors = SadhnaTheme.colors
    val animatedHitRate by animateFloatAsState(
        targetValue = (hitRatePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "hit_rate_progress"
    )

    SadhnaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperIconBadge(
                    iconRes = R.drawable.ic_target_seal,
                    tint = colors.kumkumMet,
                    containerColor = colors.kumkumContainer
                )
                Column {
                    Text(
                        text = "Target Hit Rate",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "$targetMetDays of $totalDays days met target",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Text(
                text = "${formatDecimal(hitRatePercent)}%",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.kumkumMet,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { animatedHitRate },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(0.5.dp, colors.paperBorder, RoundedCornerShape(4.dp)),
            color = colors.kumkumMet,
            trackColor = colors.paperCanvas,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
private fun EmptyDashboardBanner(
    onImportJsonClick: () -> Unit,
    onQuickLogClick: () -> Unit
) {
    val colors = SadhnaTheme.colors
    SadhnaCard(
        containerColor = colors.goldContainer,
        borderColor = colors.goldAccent,
        accentStripColor = colors.goldAccent
    ) {
        Text(
            text = "Begin or Restore Your Sadhna",
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryAccent
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Import an existing JSON backup or open Quick Log to record today's practice.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onImportJsonClick,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_import_tray),
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import JSON", color = colors.primaryAccent)
            }
            Button(
                onClick = onQuickLogClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.actionButtonBg,
                    contentColor = colors.actionButtonText
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Quick Log")
            }
        }
    }
}
