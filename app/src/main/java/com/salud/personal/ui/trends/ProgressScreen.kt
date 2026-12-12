package com.salud.personal.ui.trends

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salud.personal.domain.habits.HabitImpact
import com.salud.personal.domain.habits.HabitInsight
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.trends.TrendsCalculator
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import java.util.Locale

/**
 * Pestaña "Tendencias": gráficas limpias, números claros y cero párrafos explicativos.
 */
@Composable
fun ProgressScreen(
    selectedPeriod: ProgressPeriod = ProgressPeriod.LAST_7_DAYS,
    onSelectPeriod: (ProgressPeriod) -> Unit = {},
    acuteLoadTrimp7d: Double = 0.0,
    chronicLoadTrimp28d: Double = 0.0,
    weeklyLoadsTrimp: List<Double> = emptyList(),
    recentWeights: List<Double> = emptyList(),
    movingAverages: List<Double> = emptyList(),
    weightTrend: TrendsCalculator.WeightTrendResult = TrendsCalculator.WeightTrendResult(0.0, 0.0, 0.0, null, emptyList()),
    rhrTrend: TrendsCalculator.RhrTrendResult = TrendsCalculator.RhrTrendResult(null, 0.0, 0.0, TrendsCalculator.RhrStatus.NORMAL, emptyList()),
    weeklyComparison: TrendsCalculator.WeeklyComparison = TrendsCalculator.WeeklyComparison(0.0, 0.0, 0, 0, 0, 0, 0, 0, 0, null, null, null),
    habitInsights: List<HabitInsight> = emptyList(),
    onOpenPeriodSummary: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val acwr = TrendsCalculator.calculateAcwr(acuteLoadTrimp7d, chronicLoadTrimp28d)
    var horizontalDragOffset by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WhoopColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Cabecera: Selector 7D / 30D / 90D + Balances
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tendencias",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = WhoopColors.OnSurface
            )
            if (onOpenPeriodSummary != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhoopColors.Surface,
                    border = BorderStroke(1.dp, WhoopColors.Outline),
                    modifier = Modifier
                        .tactilePress(scaleDown = 0.94f)
                        .clickable { onOpenPeriodSummary() }
                ) {
                    Text(
                        text = "Balances →",
                        style = MaterialTheme.typography.labelMedium,
                        color = WhoopColors.RecoveryHigh,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Selector segmentado de periodo
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhoopColors.Surface,
            border = BorderStroke(1.dp, WhoopColors.Outline),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(selectedPeriod) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val entries = ProgressPeriod.entries
                            val idx = entries.indexOf(selectedPeriod)
                            if (horizontalDragOffset < -60f && idx < entries.lastIndex) onSelectPeriod(entries[idx + 1])
                            else if (horizontalDragOffset > 60f && idx > 0) onSelectPeriod(entries[idx - 1])
                            horizontalDragOffset = 0f
                        },
                        onHorizontalDrag = { _, dragAmount -> horizontalDragOffset += dragAmount }
                    )
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProgressPeriod.entries.forEach { period ->
                    val isSelected = selectedPeriod == period
                    val sub = if (period.subtitleRes != 0) stringResource(period.subtitleRes) else period.subtitle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) WhoopColors.RecoveryHigh.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelectPeriod(period) }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "${period.label} · $sub",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) WhoopColors.RecoveryHigh else WhoopColors.OnSurfaceTertiary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 2. Resumen comparativo 2x2 (Sueño, FC reposo, Pasos, Carga)
        PeriodSummaryGridCard(comparison = weeklyComparison, period = selectedPeriod)

        // 3. FC en reposo
        CleanRhrTrendCard(rhrTrend = rhrTrend)

        // 4. Peso (EMA)
        CleanWeightTrendCard(weightTrend = weightTrend)

        // 5. Hábitos (solo si hay datos)
        if (habitInsights.isNotEmpty()) {
            CleanHabitsCard(insights = habitInsights)
        }

        // 6. Equilibrio de carga (ACWR compacto sin párrafos)
        CleanAcwrCard(acwr = acwr)

        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun PeriodSummaryGridCard(
    comparison: TrendsCalculator.WeeklyComparison,
    period: ProgressPeriod
) {
    EasySpotlightCard(
        spotlightAccent = WhoopColors.RecoveryHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Resumen ${period.label} vs anterior",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = WhoopColors.OnSurface
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val sleepStr = if (comparison.currentAvgSleepMinutes > 0) {
                    SleepDebtCalculator.formatDurationMinutes(comparison.currentAvgSleepMinutes)
                } else "--"
                val sleepDelta = if (comparison.previousAvgSleepMinutes > 0 && comparison.currentAvgSleepMinutes > 0) {
                    val sign = if (comparison.sleepDeltaMinutes >= 0) "+" else ""
                    "$sign${comparison.sleepDeltaMinutes}m"
                } else null
                SummaryMetricTile(
                    title = "Sueño medio",
                    value = sleepStr,
                    delta = sleepDelta,
                    accent = WhoopColors.Sleep,
                    modifier = Modifier.weight(1f)
                )

                val rhrStr = comparison.currentAvgRhr?.let { "$it lpm" } ?: "--"
                val rhrDelta = comparison.rhrDeltaBpm?.let { "${if (it > 0) "+" else ""}$it" }
                SummaryMetricTile(
                    title = "FC reposo",
                    value = rhrStr,
                    delta = rhrDelta,
                    accent = WhoopColors.RecoveryHigh,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val stepsDelta = if (comparison.previousAvgSteps > 0) {
                    "${if (comparison.stepsDeltaPct >= 0) "+" else ""}${comparison.stepsDeltaPct}%"
                } else null
                SummaryMetricTile(
                    title = "Pasos / día",
                    value = if (comparison.currentAvgSteps > 0) "${comparison.currentAvgSteps}" else "--",
                    delta = stepsDelta,
                    accent = WhoopColors.Strain,
                    modifier = Modifier.weight(1f)
                )

                val trimpDelta = if (comparison.previousWeekTrimp > 0.0) {
                    "${if (comparison.trimpDeltaPct >= 0) "+" else ""}${comparison.trimpDeltaPct}%"
                } else null
                SummaryMetricTile(
                    title = "Carga total",
                    value = "${comparison.currentWeekTrimp.toInt()} pts",
                    delta = trimpDelta,
                    accent = WhoopColors.OnSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    title: String,
    value: String,
    delta: String?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhoopColors.SurfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
                if (delta != null) {
                    Text(
                        text = delta,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = WhoopColors.OnSurface
            )
        }
    }
}

@Composable
private fun CleanRhrTrendCard(rhrTrend: TrendsCalculator.RhrTrendResult) {
    val statusColor = when (rhrTrend.status) {
        TrendsCalculator.RhrStatus.EXCELLENT -> WhoopColors.RecoveryHigh
        TrendsCalculator.RhrStatus.NORMAL -> WhoopColors.Strain
        TrendsCalculator.RhrStatus.ELEVATED -> WhoopColors.Warning
        TrendsCalculator.RhrStatus.HIGH_ALERT -> WhoopColors.Error
    }

    CalmCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FC en reposo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                if (rhrTrend.latestRhr != null) {
                    Text(
                        text = "Media ${rhrTrend.baselineRhr} lpm",
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                }
            }

            if (rhrTrend.latestRhr == null) {
                Text("Sin lecturas de pulso en reposo", style = MaterialTheme.typography.bodySmall, color = WhoopColors.OnSurfaceTertiary)
            } else {
                Text(
                    text = "${rhrTrend.latestRhr} lpm",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                RhrTrendChart(
                    points = rhrTrend.points30d,
                    baselineRhr = rhrTrend.baselineRhr,
                    statusColor = statusColor,
                    modifier = Modifier.fillMaxWidth().height(110.dp)
                )
            }
        }
    }
}

@Composable
private fun RhrTrendChart(
    points: List<TrendsCalculator.DailyRhrPoint>,
    baselineRhr: Double,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "rhrTrendAnim"
    )
    val minRhr = ((points.minOfOrNull { it.rhr }?.toDouble() ?: 50.0).coerceAtMost(baselineRhr) - 3).coerceAtLeast(35.0)
    val maxRhr = ((points.maxOfOrNull { it.rhr }?.toDouble() ?: 70.0).coerceAtLeast(baselineRhr) + 3).coerceAtMost(120.0)
    val range = (maxRhr - minRhr).coerceAtLeast(6.0)
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }
    val path = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 12f
        val usableH = h - pad * 2

        fun getX(i: Int) = if (points.size <= 1) w / 2f else (i.toFloat() / (points.size - 1)) * w
        fun getY(v: Double): Float {
            val norm = ((v - minRhr) / range).toFloat().coerceIn(0f, 1f)
            val rawY = (h - pad) - (norm * usableH)
            return (h - pad) + (rawY - (h - pad)) * animProgress
        }

        val baseY = getY(baselineRhr)
        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, baseY), Offset(w, baseY), 1.5.dp.toPx(), pathEffect = dash)

        path.reset()
        points.forEachIndexed { i, pt ->
            val x = getX(i)
            val y = getY(pt.rhr.toDouble())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, statusColor, style = Stroke(width = 2.dp.toPx()))

        points.forEachIndexed { i, pt ->
            drawCircle(statusColor, radius = if (i == points.lastIndex) 4.dp.toPx() else 2.dp.toPx(), center = Offset(getX(i), getY(pt.rhr.toDouble())))
        }
    }
}

@Composable
private fun CleanWeightTrendCard(weightTrend: TrendsCalculator.WeightTrendResult) {
    CalmCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Peso (tendencia)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                if (weightTrend.points.isNotEmpty()) {
                    Text(
                        text = "Báscula ${weightTrend.currentRawKg} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                }
            }

            if (weightTrend.points.isEmpty()) {
                Text("Sin pesajes en este periodo", style = MaterialTheme.typography.bodySmall, color = WhoopColors.OnSurfaceTertiary)
            } else {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f kg", weightTrend.currentTrendKg),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.Weight
                    )
                    weightTrend.weeklyRateKg?.let { rate ->
                        val sign = if (rate > 0) "+" else ""
                        Text(
                            text = "$sign$rate kg/sem",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhoopColors.OnSurfaceSecondary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                TrendWeightChart(points = weightTrend.points, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TrendWeightChart(
    points: List<TrendsCalculator.TrendWeightPoint>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }
    val animProgress by animateFloatAsState(1f, tween(600, easing = FastOutSlowInEasing), label = "trendWeightAnim")

    val minW = points.minOf { minOf(it.rawWeightKg, it.trendWeightKg) } - 0.5
    val maxW = points.maxOf { maxOf(it.rawWeightKg, it.trendWeightKg) } + 0.5
    val range = (maxW - minW).coerceAtLeast(0.5)
    val trendPath = remember { Path() }
    val fillPath = remember { Path() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        scrubbedIndex?.let { idx ->
            val pt = points[idx]
            Text(
                text = "${pt.date} · ${pt.rawWeightKg} kg (${pt.trendWeightKg} kg tend.)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = WhoopColors.Weight
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(115.dp)
                .pointerInput(points) {
                    detectTapGestures(onPress = { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        scrubbedIndex = (ratio * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                    })
                }
        ) {
            val w = size.width
            val h = size.height
            val pad = 12f
            val usableH = h - pad * 2

            fun getX(i: Int) = (i.toFloat() / (points.size - 1)) * w
            fun getY(wt: Double): Float {
                val norm = ((wt - minW) / range).toFloat().coerceIn(0f, 1f)
                val rawY = (h - pad) - (norm * usableH)
                return (h - pad) + (rawY - (h - pad)) * animProgress
            }

            points.forEachIndexed { i, pt ->
                drawCircle(WhoopColors.OnSurfaceTertiary.copy(alpha = 0.45f), 2.8.dp.toPx(), Offset(getX(i), getY(pt.rawWeightKg)))
            }

            trendPath.reset()
            fillPath.reset()
            points.forEachIndexed { i, pt ->
                val x = getX(i)
                val y = getY(pt.trendWeightKg)
                if (i == 0) {
                    trendPath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    trendPath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(getX(points.lastIndex), h)
            fillPath.close()

            drawPath(
                fillPath,
                Brush.verticalGradient(listOf(WhoopColors.Weight.copy(alpha = 0.2f), Color.Transparent))
            )
            drawPath(trendPath, WhoopColors.Weight, style = Stroke(width = 2.5.dp.toPx()))
        }
    }
}

@Composable
private fun CleanHabitsCard(insights: List<HabitInsight>) {
    CalmCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Hábitos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
            insights.forEach { insight ->
                val impactColor = when (insight.impact) {
                    HabitImpact.POSITIVE -> WhoopColors.RecoveryHigh
                    HabitImpact.NEGATIVE -> WhoopColors.Error
                    HabitImpact.NEUTRAL -> WhoopColors.OnSurfaceSecondary
                }
                val badge = when {
                    insight.recoveryDelta != 0 -> "${if (insight.recoveryDelta > 0) "+" else ""}${insight.recoveryDelta}% recup"
                    insight.rhrDelta != 0.0 -> "${if (insight.rhrDelta > 0) "+" else ""}${insight.rhrDelta} lpm"
                    else -> "Neutro"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${insight.habit.icon} ${insight.habit.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.OnSurface
                    )
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.SemiBold,
                        color = impactColor
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanAcwrCard(acwr: TrendsCalculator.AcwrResult) {
    val (color, label) = when (acwr.riskCategory) {
        TrendsCalculator.AcwrRiskCategory.INSUFFICIENT_DATA -> WhoopColors.OnSurfaceSecondary to "Calibrando"
        TrendsCalculator.AcwrRiskCategory.OPTIMAL_SWEETSPOT -> WhoopColors.RecoveryHigh to "Óptimo"
        TrendsCalculator.AcwrRiskCategory.UNDER_TRAINING -> WhoopColors.Strain to "Descarga"
        TrendsCalculator.AcwrRiskCategory.HIGH_RISK -> WhoopColors.Warning to "Alto"
        TrendsCalculator.AcwrRiskCategory.VERY_HIGH_RISK -> WhoopColors.Error to "Exceso"
    }

    CalmCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Equilibrio de carga", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.14f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = if (acwr.riskCategory == TrendsCalculator.AcwrRiskCategory.INSUFFICIENT_DATA) "--" else String.format(Locale.US, "%.2f", acwr.ratio),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = color
            )

            TrainingLoadZoneGauge(
                currentRatio = acwr.ratio.toFloat(),
                accentColor = color,
                modifier = Modifier.fillMaxWidth().height(26.dp)
            )
        }
    }
}

@Composable
private fun TrainingLoadZoneGauge(
    currentRatio: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animRatio by animateFloatAsState(
        targetValue = currentRatio,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "acwrGaugeAnim"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val barH = 8.dp.toPx()
        val topY = (size.height - barH) / 2f
        val minR = 0.4f
        val maxR = 1.9f
        val range = maxR - minR
        fun ratioToX(r: Float) = ((r.coerceIn(minR, maxR) - minR) / range) * w

        val x08 = ratioToX(0.8f)
        val x13 = ratioToX(1.3f)
        val x15 = ratioToX(1.5f)

        drawRoundRect(WhoopColors.OnSurfaceTertiary.copy(alpha = 0.5f), Offset(0f, topY), Size(x08, barH), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRect(WhoopColors.RecoveryHigh, Offset(x08 + 2f, topY), Size((x13 - x08 - 4f).coerceAtLeast(1f), barH))
        drawRect(WhoopColors.Warning, Offset(x13 + 2f, topY), Size((x15 - x13 - 4f).coerceAtLeast(1f), barH))
        drawRoundRect(WhoopColors.Error, Offset(x15 + 2f, topY), Size((w - x15 - 2f).coerceAtLeast(1f), barH), CornerRadius(4.dp.toPx(), 4.dp.toPx()))

        val pointerX = ratioToX(animRatio).coerceIn(6.dp.toPx(), w - 6.dp.toPx())
        drawCircle(Color.White, 5.5.dp.toPx(), Offset(pointerX, topY + barH / 2))
        drawCircle(accentColor, 3.5.dp.toPx(), Offset(pointerX, topY + barH / 2))
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressScreenPreview() {
    SaludPersonalTheme {
        ProgressScreen()
    }
}
