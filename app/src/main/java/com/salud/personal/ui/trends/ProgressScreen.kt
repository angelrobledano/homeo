package com.salud.personal.ui.trends

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salud.personal.domain.habits.HabitImpact
import com.salud.personal.domain.habits.HabitInsight
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.training.TrainingLoadCalculator
import com.salud.personal.domain.trends.TrendsCalculator
import com.salud.personal.ui.components.LoadStatusPill
import com.salud.personal.ui.components.WeeklyLoadZoneBar
import com.salud.personal.ui.components.weeklyLoadBadge
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
    val stepsFormatted = remember(comparison.currentAvgSteps) {
        if (comparison.currentAvgSteps > 0) {
            NumberFormat.getNumberInstance(Locale("es", "ES")).format(comparison.currentAvgSteps)
        } else "--"
    }

    EasySpotlightCard(
        spotlightAccent = WhoopColors.RecoveryHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Resumen ${period.label} vs anterior",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = WhoopColors.OnSurface
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                ) {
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

                    VerticalDivider(
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxHeight()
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

                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                ) {
                    val stepsDelta = if (comparison.previousAvgSteps > 0) {
                        "${if (comparison.stepsDeltaPct >= 0) "+" else ""}${comparison.stepsDeltaPct}%"
                    } else null
                    SummaryMetricTile(
                        title = "Pasos / día",
                        value = stepsFormatted,
                        delta = stepsDelta,
                        accent = WhoopColors.Strain,
                        modifier = Modifier.weight(1f)
                    )

                    VerticalDivider(
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxHeight()
                    )

                    val loadValue = when {
                        comparison.currentWeekTrimp <= 0.0 -> "--"
                        comparison.previousWeekTrimp > 0.0 -> {
                            if (comparison.trimpDeltaPct == 0) "Estable"
                            else "${if (comparison.trimpDeltaPct > 0) "+" else ""}${comparison.trimpDeltaPct}%"
                        }
                        else -> "Activa"
                    }
                    val loadSubtitle = if (comparison.previousWeekTrimp > 0.0) "vs anterior" else null
                    SummaryMetricTile(
                        title = "Carga",
                        value = loadValue,
                        delta = loadSubtitle,
                        accent = WhoopColors.OnSurfaceSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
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
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = WhoopColors.OnSurface
        )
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
    var scrubbedIndex by remember(rhrTrend.points30d) { mutableStateOf<Int?>(null) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")) }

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
                    val scrubbed = scrubbedIndex?.let { rhrTrend.points30d.getOrNull(it) }
                    Text(
                        text = if (scrubbed != null) {
                            "${scrubbed.date.format(dateFmt)} · ${scrubbed.rhr} lpm"
                        } else {
                            "Media ${String.format(Locale.US, "%.0f", rhrTrend.baselineRhr)} lpm"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (scrubbed != null) statusColor else WhoopColors.OnSurfaceTertiary
                    )
                }
            }

            if (rhrTrend.latestRhr == null) {
                Text("Sin lecturas de pulso en reposo", style = MaterialTheme.typography.bodySmall, color = WhoopColors.OnSurfaceTertiary)
            } else {
                val activePoint = scrubbedIndex?.let { rhrTrend.points30d.getOrNull(it) }
                Text(
                    text = "${activePoint?.rhr ?: rhrTrend.latestRhr} lpm",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                RhrTrendChart(
                    points = rhrTrend.points30d,
                    baselineRhr = rhrTrend.baselineRhr,
                    statusColor = statusColor,
                    scrubbedIndex = scrubbedIndex,
                    onScrub = { scrubbedIndex = it },
                    dateFormatter = dateFmt,
                    modifier = Modifier.fillMaxWidth()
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
    scrubbedIndex: Int?,
    onScrub: (Int?) -> Unit,
    dateFormatter: DateTimeFormatter,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "rhrTrendAnim"
    )
    val minRhr = ((points.minOfOrNull { it.rhr }?.toDouble() ?: 50.0).coerceAtMost(baselineRhr) - 2).coerceAtLeast(35.0)
    val maxRhr = ((points.maxOfOrNull { it.rhr }?.toDouble() ?: 70.0).coerceAtLeast(baselineRhr) + 2).coerceAtMost(120.0)
    val range = (maxRhr - minRhr).coerceAtLeast(4.0)
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }
    val path = remember { Path() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(34.dp).height(110.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${maxRhr.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"), color = WhoopColors.OnSurfaceTertiary)
                Text("${minRhr.toInt()}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"), color = WhoopColors.OnSurfaceTertiary)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val idx = kotlin.math.round(ratio * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                            onScrub(if (scrubbedIndex == idx) null else idx)
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, _ ->
                                val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val idx = kotlin.math.round(ratio * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                                onScrub(idx)
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val pad = 10f
                val usableH = h - pad * 2

                fun getX(i: Int) = if (points.size <= 1) w / 2f else (i.toFloat() / (points.size - 1)) * w
                fun getY(v: Double): Float {
                    val norm = ((v - minRhr) / range).toFloat().coerceIn(0f, 1f)
                    val rawY = (h - pad) - (norm * usableH)
                    return (h - pad) + (rawY - (h - pad)) * animProgress
                }

                val baseY = getY(baselineRhr)
                drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, baseY), Offset(w, baseY), 1.dp.toPx(), pathEffect = dash)

                path.reset()
                points.forEachIndexed { i, pt ->
                    val x = getX(i)
                    val y = getY(pt.rhr.toDouble())
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, statusColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))

                scrubbedIndex?.let { idx ->
                    val x = getX(idx)
                    val y = getY(points[idx].rhr.toDouble())
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                    drawCircle(WhoopColors.Surface, 5.5.dp.toPx(), Offset(x, y))
                    drawCircle(statusColor, 4.dp.toPx(), Offset(x, y))
                }

                points.forEachIndexed { i, pt ->
                    if (i != scrubbedIndex) {
                        drawCircle(
                            statusColor,
                            radius = if (i == points.lastIndex && scrubbedIndex == null) 4.dp.toPx() else 2.dp.toPx(),
                            center = Offset(getX(i), getY(pt.rhr.toDouble()))
                        )
                    }
                }
            }
        }

        ChartDateAxisRow(
            dates = points.map { it.date },
            dateFormatter = dateFormatter,
            modifier = Modifier.fillMaxWidth().padding(start = 34.dp)
        )
    }
}

@Composable
private fun CleanWeightTrendCard(weightTrend: TrendsCalculator.WeightTrendResult) {
    var scrubbedIndex by remember(weightTrend.points) { mutableStateOf<Int?>(null) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")) }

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
                    val scrubbed = scrubbedIndex?.let { weightTrend.points.getOrNull(it) }
                    Text(
                        text = if (scrubbed != null) {
                            "${scrubbed.date.format(dateFmt)} · ${String.format(Locale.US, "%.1f", scrubbed.rawWeightKg)} kg"
                        } else {
                            "Báscula ${String.format(Locale.US, "%.1f", weightTrend.currentRawKg)} kg"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (scrubbed != null) WhoopColors.Weight else WhoopColors.OnSurfaceTertiary
                    )
                }
            }

            if (weightTrend.points.isEmpty()) {
                Text("Sin pesajes en este periodo", style = MaterialTheme.typography.bodySmall, color = WhoopColors.OnSurfaceTertiary)
            } else {
                val activePoint = scrubbedIndex?.let { weightTrend.points.getOrNull(it) }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f kg", activePoint?.trendWeightKg ?: weightTrend.currentTrendKg),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.Weight
                    )
                    weightTrend.weeklyRateKg?.let { rate ->
                        val sign = if (rate > 0) "+" else ""
                        Text(
                            text = String.format(Locale.US, "%s%.1f kg/sem", sign, rate),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = WhoopColors.OnSurfaceSecondary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                TrendWeightChart(
                    points = weightTrend.points,
                    scrubbedIndex = scrubbedIndex,
                    onScrub = { scrubbedIndex = it },
                    dateFormatter = dateFmt,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TrendWeightChart(
    points: List<TrendsCalculator.TrendWeightPoint>,
    scrubbedIndex: Int?,
    onScrub: (Int?) -> Unit,
    dateFormatter: DateTimeFormatter,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val animProgress by animateFloatAsState(1f, tween(600, easing = FastOutSlowInEasing), label = "trendWeightAnim")

    val minW = points.minOf { minOf(it.rawWeightKg, it.trendWeightKg) } - 0.4
    val maxW = points.maxOf { maxOf(it.rawWeightKg, it.trendWeightKg) } + 0.4
    val range = (maxW - minW).coerceAtLeast(0.5)
    val trendPath = remember { Path() }
    val fillPath = remember { Path() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(38.dp).height(115.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(String.format(Locale.US, "%.1f", maxW), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"), color = WhoopColors.OnSurfaceTertiary)
                Text(String.format(Locale.US, "%.1f", minW), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"), color = WhoopColors.OnSurfaceTertiary)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(115.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val idx = kotlin.math.round(ratio * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                            onScrub(if (scrubbedIndex == idx) null else idx)
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, _ ->
                                val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val idx = kotlin.math.round(ratio * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                                onScrub(idx)
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val pad = 10f
                val usableH = h - pad * 2

                fun getX(i: Int) = (i.toFloat() / (points.size - 1)) * w
                fun getY(wt: Double): Float {
                    val norm = ((wt - minW) / range).toFloat().coerceIn(0f, 1f)
                    val rawY = (h - pad) - (norm * usableH)
                    return (h - pad) + (rawY - (h - pad)) * animProgress
                }

                points.forEachIndexed { i, pt ->
                    drawCircle(WhoopColors.OnSurfaceTertiary.copy(alpha = 0.40f), 2.5.dp.toPx(), Offset(getX(i), getY(pt.rawWeightKg)))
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
                    Brush.verticalGradient(listOf(WhoopColors.Weight.copy(alpha = 0.18f), Color.Transparent))
                )
                drawPath(trendPath, WhoopColors.Weight, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

                scrubbedIndex?.let { idx ->
                    val x = getX(idx)
                    val y = getY(points[idx].trendWeightKg)
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                    drawCircle(WhoopColors.Surface, 5.5.dp.toPx(), Offset(x, y))
                    drawCircle(WhoopColors.Weight, 4.dp.toPx(), Offset(x, y))
                }
            }
        }

        ChartDateAxisRow(
            dates = points.map { it.date },
            dateFormatter = dateFormatter,
            modifier = Modifier.fillMaxWidth().padding(start = 38.dp)
        )
    }
}

@Composable
private fun ChartDateAxisRow(
    dates: List<LocalDate>,
    dateFormatter: DateTimeFormatter,
    modifier: Modifier = Modifier
) {
    if (dates.isEmpty()) return
    val first = dates.first()
    val last = dates.last()
    if (first == last) {
        Text(
            text = "${first.format(dateFormatter)} · ${dates.size} lecturas",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
            color = WhoopColors.OnSurfaceTertiary,
            modifier = modifier
        )
        return
    }
    val mid = dates[dates.size / 2]
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = first.format(dateFormatter),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
            color = WhoopColors.OnSurfaceTertiary
        )
        if (dates.size >= 3 && mid != first && mid != last) {
            Text(
                text = mid.format(dateFormatter),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                color = WhoopColors.OnSurfaceTertiary
            )
        }
        Text(
            text = last.format(dateFormatter),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
            color = WhoopColors.OnSurfaceTertiary
        )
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
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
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
    val mappedStatus = when (acwr.riskCategory) {
        TrendsCalculator.AcwrRiskCategory.INSUFFICIENT_DATA -> TrainingLoadCalculator.RelativeLoadStatus.CALIBRATING
        TrendsCalculator.AcwrRiskCategory.UNDER_TRAINING -> TrainingLoadCalculator.RelativeLoadStatus.RECOVERY
        TrendsCalculator.AcwrRiskCategory.OPTIMAL_SWEETSPOT -> TrainingLoadCalculator.RelativeLoadStatus.OPTIMAL
        TrendsCalculator.AcwrRiskCategory.HIGH_RISK -> TrainingLoadCalculator.RelativeLoadStatus.HIGH
        TrendsCalculator.AcwrRiskCategory.VERY_HIGH_RISK -> TrainingLoadCalculator.RelativeLoadStatus.EXTREME
    }
    val (label, color) = weeklyLoadBadge(mappedStatus)
    val isCalibrated = mappedStatus != TrainingLoadCalculator.RelativeLoadStatus.CALIBRATING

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Carga semanal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                    LoadStatusPill(label = label, accent = color)
                }
                Text(
                    text = if (isCalibrated) TrainingLoadCalculator.formatRelativeDeltaPercent(acwr.ratio) else "< 14 días",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = WhoopColors.OnSurfaceSecondary
                )
            }

            if (isCalibrated) {
                WeeklyLoadZoneBar(ratio = acwr.ratio)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressScreenPreview() {
    SaludPersonalTheme {
        ProgressScreen()
    }
}
