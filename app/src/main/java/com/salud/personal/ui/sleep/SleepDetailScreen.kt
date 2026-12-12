package com.salud.personal.ui.sleep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salud.personal.R
import com.salud.personal.data.local.entity.HeartRateSampleEntity
import com.salud.personal.data.local.entity.NightlyVitalsEntity
import com.salud.personal.data.local.entity.SleepSessionEntity
import com.salud.personal.data.local.entity.WorkoutSessionEntity
import com.salud.personal.domain.coach.UserHealthSnapshot
import com.salud.personal.domain.sleep.CircadianRegularityCalculator
import com.salud.personal.domain.sleep.CircadianRegularityResult
import com.salud.personal.domain.sleep.RegularityTier
import com.salud.personal.domain.sleep.SleepAnalysisCalculator
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.sleep.SleepStage
import com.salud.personal.domain.sleep.SleepStageSegment
import com.salud.personal.domain.sleep.SleepStagesCodec
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalysis
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalyzer
import com.salud.personal.domain.vitals.NocturnalHrPattern
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pestaña "Descanso": 4 bloques visuales limpios sin texto médico ni ruido.
 * 1. Anoche (duración, hipnograma, fases compactas y vitales nocturnos).
 * 2. Pulso nocturno (curva + nadir + patrón).
 * 3. Ritmo y esta noche (regularidad circadiana + horarios de esta noche).
 * 4. Últimas 7 noches.
 */
@Composable
fun SleepDetailScreen(
    todaySleep: SleepSessionEntity?,
    recentSleep: List<SleepSessionEntity> = emptyList(),
    recentWorkouts: List<WorkoutSessionEntity> = emptyList(),
    hrSamples: List<HeartRateSampleEntity> = emptyList(),
    todayNightlyVitals: NightlyVitalsEntity? = null,
    coachSnapshot: UserHealthSnapshot? = null,
    onOpenCoach: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val targetSleep = todaySleep
        ?: recentSleep.firstOrNull { it.totalSleepMinutes >= SleepDebtCalculator.MIN_MAIN_SLEEP_MINUTES }
        ?: recentSleep.firstOrNull()

    if (targetSleep == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(WhoopColors.Background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack != null) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.OnSurface)
                ) {
                    Text("← Volver", color = WhoopColors.OnSurface)
                }
            }
            EasySpotlightCard(spotlightAccent = WhoopColors.Sleep, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Sin noches registradas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurface
                    )
                    Text(
                        text = "Sincroniza tu reloj o Health Connect",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                }
            }
            if (onBack == null) Spacer(modifier = Modifier.height(92.dp))
        }
        return
    }

    val sleep = targetSleep
    val totalMin = sleep.totalSleepMinutes
    val efficiency = sleep.sleepEfficiencyScore ?: 85
    val totalInBed = (totalMin + sleep.awakeMinutes).coerceAtLeast(1)

    val restorative = SleepAnalysisCalculator.calculateRestorativeSleep(
        deepMinutes = sleep.deepSleepMinutes,
        remMinutes = sleep.remSleepMinutes,
        totalMinutes = totalMin
    )

    val recentTrimp = recentWorkouts.take(2).sumOf { it.trimp ?: 0.0 }
    val debt7d = remember(recentSleep, recentTrimp) {
        SleepDebtCalculator.calculate7DayDebt(
            recentSleeps = recentSleep,
            baselineNeedHours = SleepDebtCalculator.DEFAULT_BASELINE_NEED_HOURS,
            recentTrimp = recentTrimp / 7.0
        )
    }
    val stageSegments = remember(sleep.stagesJson) { SleepStagesCodec.decode(sleep.stagesJson) }
    val nocturnalHr = remember(sleep.startTime, sleep.endTime, hrSamples) {
        NocturnalHeartRateAnalyzer.analyze(sleep.startTime, sleep.endTime, hrSamples)
    }
    val regularity = remember(recentSleep) {
        CircadianRegularityCalculator.calculate(recentSleep, maxNights = 7)
    }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()).withZone(ZoneId.systemDefault())
    }
    val startFormatted = timeFormatter.format(sleep.startTime)
    val midFormatted = timeFormatter.format(
        Instant.ofEpochSecond((sleep.startTime.epochSecond + sleep.endTime.epochSecond) / 2L)
    )
    val endFormatted = timeFormatter.format(sleep.endTime)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WhoopColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.OnSurface),
                modifier = Modifier.tactilePress(scaleDown = 0.94f)
            ) {
                Text("← Volver", color = WhoopColors.OnSurface)
            }
        }

        // 1. Hero: Anoche + Hipnograma + 4 fases compactas + vitales reales
        EasySpotlightCard(
            spotlightAccent = WhoopColors.Sleep,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Anoche · $startFormatted → $endFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WhoopColors.RecoveryHigh.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$efficiency% efic.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WhoopColors.RecoveryHigh,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = SleepDebtCalculator.formatDurationMinutes(totalMin),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.Sleep
                    )
                    Text(
                        text = "${restorative.percentage}% restaurativo",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.RecoveryHigh,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                    if (sleep.napMinutes > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WhoopColors.SleepRem.copy(alpha = 0.16f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_nap_badge, sleep.napMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = WhoopColors.SleepRem,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (stageSegments.isNotEmpty()) {
                    RealHypnogramChart(
                        segments = stageSegments,
                        startLabel = startFormatted,
                        midLabel = midFormatted,
                        endLabel = endFormatted,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val deepRatio = sleep.deepSleepMinutes.toFloat() / totalInBed
                    val remRatio = sleep.remSleepMinutes.toFloat() / totalInBed
                    val lightRatio = sleep.lightSleepMinutes.toFloat() / totalInBed
                    val awakeRatio = sleep.awakeMinutes.toFloat() / totalInBed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(WhoopColors.SurfaceElevated)
                    ) {
                        if (deepRatio > 0f) Box(Modifier.weight(deepRatio).fillMaxHeight().background(WhoopColors.SleepDeep))
                        if (remRatio > 0f) Box(Modifier.weight(remRatio).fillMaxHeight().background(WhoopColors.SleepRem))
                        if (lightRatio > 0f) Box(Modifier.weight(lightRatio).fillMaxHeight().background(WhoopColors.SleepLight))
                        if (awakeRatio > 0f) Box(Modifier.weight(awakeRatio).fillMaxHeight().background(WhoopColors.SleepAwake))
                    }
                }

                // 4 fases en una fila compacta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactStagePill("Prof.", sleep.deepSleepMinutes, WhoopColors.SleepDeep)
                    CompactStagePill("REM", sleep.remSleepMinutes, WhoopColors.SleepRem)
                    CompactStagePill("Ligero", sleep.lightSleepMinutes, WhoopColors.SleepLight)
                    CompactStagePill("Desp.", sleep.awakeMinutes, WhoopColors.SleepAwake)
                }

                val displayRhr = todayNightlyVitals?.restingHeartRateBpm ?: nocturnalHr?.nocturnalRhrBpm
                if (displayRhr != null || todayNightlyVitals?.hrvRmssdMs != null || todayNightlyVitals?.spo2AvgPct != null || todayNightlyVitals?.respiratoryRateRpm != null) {
                    HorizontalDivider(color = WhoopColors.Outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        displayRhr?.let { NightlyVitalPill("FC reposo", "$it lpm", WhoopColors.RecoveryHigh) }
                        todayNightlyVitals?.hrvRmssdMs?.let { NightlyVitalPill("HRV", "${it.toInt()} ms", WhoopColors.Sleep) }
                        todayNightlyVitals?.spo2AvgPct?.let { NightlyVitalPill("SpO₂", "${String.format(Locale.US, "%.1f", it)}%", WhoopColors.Strain) }
                        todayNightlyVitals?.respiratoryRateRpm?.let { NightlyVitalPill("Resp.", "${String.format(Locale.US, "%.1f", it)} rpm", WhoopColors.OnSurface) }
                    }
                }
            }
        }

        // 2. Pulso nocturno (solo se muestra si existen lecturas nocturnas reales)
        if (nocturnalHr != null) {
            NocturnalHrCurveCard(analysis = nocturnalHr, timeFormatter = timeFormatter)
        }

        // 3. Ritmo circadiano y Plan de esta noche unificados
        CircadianAndTonightCard(
            regularity = regularity,
            debtMinutes = debt7d.totalDebtMinutes,
            coachSnapshot = coachSnapshot,
            onOpenCoach = onOpenCoach
        )

        // 4. Últimas 7 noches (interactiva)
        val mainNights = recentSleep.filter { it.totalSleepMinutes >= SleepDebtCalculator.MIN_MAIN_SLEEP_MINUTES }.take(7)
        if (mainNights.isNotEmpty()) {
            val orderedNights = remember(mainNights) { mainNights.reversed() }
            var selectedNightIndex by remember(orderedNights) { mutableStateOf<Int?>(null) }
            val dateLabelFormatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")) }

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
                        Text(
                            text = "Últimas 7 noches",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WhoopColors.OnSurface
                        )
                        val selectedSession = selectedNightIndex?.let { orderedNights.getOrNull(it) }
                        Text(
                            text = if (selectedSession != null) {
                                "${selectedSession.date.format(dateLabelFormatter)} · ${SleepDebtCalculator.formatDurationMinutes(selectedSession.totalSleepMinutes)}"
                            } else {
                                "Objetivo 8h"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (selectedSession != null) WhoopColors.RecoveryHigh else WhoopColors.OnSurfaceTertiary
                        )
                    }
                    Sleep7DaysChart(
                        sessions = orderedNights,
                        selectedIndex = selectedNightIndex,
                        onSelectIndex = { idx ->
                            selectedNightIndex = if (selectedNightIndex == idx) null else idx
                        },
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                }
            }
        }

        if (onBack == null) {
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun CompactStagePill(
    label: String,
    minutes: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WhoopColors.OnSurfaceTertiary
            )
        }
        Text(
            text = SleepDebtCalculator.formatDurationMinutes(minutes),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = WhoopColors.OnSurface
        )
    }
}

@Composable
private fun NightlyVitalPill(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WhoopColors.OnSurfaceTertiary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun RealHypnogramChart(
    segments: List<SleepStageSegment>,
    startLabel: String,
    midLabel: String,
    endLabel: String,
    modifier: Modifier = Modifier
) {
    val minStart = segments.minOf { it.startEpochSec }
    val maxEnd = segments.maxOf { it.endEpochSec }
    val span = (maxEnd - minStart).coerceAtLeast(1L).toFloat()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.width(44.dp).height(84.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Desp.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WhoopColors.SleepAwake)
                Text("REM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WhoopColors.SleepRem)
                Text("Lig.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WhoopColors.SleepLight)
                Text("Prof.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = WhoopColors.SleepDeep)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp)
                    .background(WhoopColors.SurfaceElevated, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val laneH = size.height / 4f
                for (lane in 1..3) {
                    val y = lane * laneH
                    drawLine(
                        color = Color.White.copy(alpha = 0.05f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                segments.forEach { seg ->
                    val left = ((seg.startEpochSec - minStart) / span) * size.width
                    val right = ((seg.endEpochSec - minStart) / span) * size.width
                    val segW = (right - left).coerceAtLeast(2.dp.toPx())
                    val (laneIdx, color) = when (seg.stage) {
                        SleepStage.AWAKE -> 0 to WhoopColors.SleepAwake
                        SleepStage.REM -> 1 to WhoopColors.SleepRem
                        SleepStage.LIGHT -> 2 to WhoopColors.SleepLight
                        SleepStage.DEEP -> 3 to WhoopColors.SleepDeep
                    }
                    val top = laneIdx * laneH + laneH * 0.14f
                    val blockH = laneH * 0.72f
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(segW, blockH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(startLabel, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
            Text(midLabel, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
            Text(endLabel, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
        }
    }
}

@Composable
private fun NocturnalHrCurveCard(
    analysis: NocturnalHeartRateAnalysis?,
    timeFormatter: DateTimeFormatter
) {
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
                Text(
                    text = "Pulso nocturno",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface
                )
                if (analysis != null) {
                    val (patternLabel, patternColor) = when (analysis.pattern) {
                        NocturnalHrPattern.HAMMOCK_EARLY -> "Descenso temprano" to WhoopColors.RecoveryHigh
                        NocturnalHrPattern.STEADY -> "Estable" to WhoopColors.Strain
                        NocturnalHrPattern.SLOPE_LATE -> "Descenso tardío" to WhoopColors.Warning
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = patternColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = patternLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = patternColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (analysis == null) {
                Text(
                    text = "Sin suficientes lecturas de pulso nocturno",
                    style = MaterialTheme.typography.bodySmall,
                    color = WhoopColors.OnSurfaceTertiary
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${analysis.nocturnalRhrBpm} lpm",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.OnSurface
                    )
                    Text(
                        text = "Mín ${analysis.lowestBpm} (${timeFormatter.format(analysis.lowestTimestamp)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }

                val pts = analysis.curvePoints
                if (pts.size >= 2) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .background(WhoopColors.SurfaceElevated, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        val minBpm = (pts.minOf { it.bpm } - 4).toFloat()
                        val maxBpm = (pts.maxOf { it.bpm } + 4).coerceAtLeast(minBpm.toInt() + 10).toFloat()
                        val range = (maxBpm - minBpm).coerceAtLeast(1f)

                        val linePath = Path()
                        var lowestOffset = Offset.Zero
                        var minVal = Int.MAX_VALUE

                        pts.forEachIndexed { idx, p ->
                            val x = (p.fractionOfNight.toFloat() * size.width).coerceIn(0f, size.width)
                            val y = size.height - ((p.bpm - minBpm) / range) * size.height
                            if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                            if (p.bpm < minVal) {
                                minVal = p.bpm
                                lowestOffset = Offset(x, y)
                            }
                        }

                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(colors = listOf(WhoopColors.Sleep, WhoopColors.RecoveryHigh)),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = WhoopColors.RecoveryHigh, radius = 4.5.dp.toPx(), center = lowestOffset)
                    }
                }
            }
        }
    }
}

@Composable
private fun CircadianAndTonightCard(
    regularity: CircadianRegularityResult,
    debtMinutes: Int,
    coachSnapshot: UserHealthSnapshot?,
    onOpenCoach: (() -> Unit)?
) {
    CalmCard(onClick = onOpenCoach) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ritmo y esta noche",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface
                )
                if (debtMinutes > 15) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WhoopColors.Warning.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Deuda ${SleepDebtCalculator.formatDurationMinutes(debtMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WhoopColors.Warning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (regularity.tier != RegularityTier.INSUFFICIENT_DATA) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Regularidad ${regularity.regularityScore}% · ±${regularity.combinedDriftMin}m",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = WhoopColors.Sleep
                    )
                    Text(
                        text = "${regularity.avgBedtimeFormatted} → ${regularity.avgWakeTimeFormatted}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }

                val recentSamples = regularity.nightSamples.takeLast(7)
                if (recentSamples.isNotEmpty()) {
                    val minAnchor = (recentSamples.minOf { it.bedtimeMinutesFromNoon } - 30).coerceAtLeast(0)
                    val maxAnchor = (recentSamples.maxOf { it.wakeMinutesFromNoon } + 30).coerceAtMost(1440)
                    val totalWindow = (maxAnchor - minAnchor).coerceAtLeast(180).toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        recentSamples.forEach { sample ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(WhoopColors.SurfaceElevated, RoundedCornerShape(3.dp))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val startFrac = ((sample.bedtimeMinutesFromNoon - minAnchor) / totalWindow).coerceIn(0f, 1f)
                                    val endFrac = ((sample.wakeMinutesFromNoon - minAnchor) / totalWindow).coerceIn(0f, 1f)
                                    val barLeft = startFrac * size.width
                                    val barW = ((endFrac - startFrac) * size.width).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = WhoopColors.Sleep.copy(alpha = 0.85f),
                                        topLeft = Offset(barLeft, 0f),
                                        size = Size(barW, size.height),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (coachSnapshot != null) {
                HorizontalDivider(color = WhoopColors.Outline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NightlyVitalPill("Cafeína", coachSnapshot.caffeineCutoffTime, WhoopColors.OnSurfaceSecondary)
                    NightlyVitalPill("Cena", coachSnapshot.dinnerCutoffTime, WhoopColors.OnSurfaceSecondary)
                    NightlyVitalPill("Dormir", coachSnapshot.targetBedtime, WhoopColors.Sleep)
                }
            }
        }
    }
}

@Composable
private fun Sleep7DaysChart(
    sessions: List<SleepSessionEntity>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) return

    val maxHours = 10f
    val targetHours = 8.0f
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEEE", Locale("es", "ES")) }

    Canvas(
        modifier = modifier.pointerInput(sessions) {
            detectTapGestures { offset ->
                val count = sessions.size.coerceAtLeast(1)
                val colW = size.width.toFloat() / count
                val tapped = (offset.x / colW).toInt().coerceIn(0, sessions.lastIndex)
                onSelectIndex(tapped)
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val bottomMargin = 8.dp.toPx()
        val chartH = h - bottomMargin
        val count = sessions.size
        val barWidth = (w / count.coerceAtLeast(1)) * 0.44f

        val targetY = chartH - (targetHours / maxHours) * chartH
        drawLine(
            color = Color.White.copy(alpha = 0.20f),
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        sessions.forEachIndexed { i, session ->
            val hours = (session.totalSleepMinutes / 60.0).toFloat().coerceIn(0f, maxHours)
            val barH = (hours / maxHours) * chartH
            val centerX = (w / count) * i + (w / count) / 2
            val left = centerX - barWidth / 2
            val top = chartH - barH

            val baseColor = when {
                hours >= 7.5f -> WhoopColors.RecoveryHigh
                hours >= 6.0f -> WhoopColors.Sleep
                else -> WhoopColors.Warning
            }
            val barColor = if (selectedIndex != null && selectedIndex != i) {
                baseColor.copy(alpha = 0.35f)
            } else {
                baseColor
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        sessions.forEachIndexed { i, s ->
            val isSelected = selectedIndex == i
            Text(
                text = s.date.format(dayFormatter).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) WhoopColors.RecoveryHigh else WhoopColors.OnSurfaceTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onSelectIndex(i) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SleepDetailScreenPreview() {
    SaludPersonalTheme {
        SleepDetailScreen(todaySleep = null)
    }
}
