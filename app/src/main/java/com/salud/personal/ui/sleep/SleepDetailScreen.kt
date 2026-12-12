package com.salud.personal.ui.sleep

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.salud.personal.domain.sleep.SleepQualityTier
import com.salud.personal.domain.sleep.SleepStage
import com.salud.personal.domain.sleep.SleepStageSegment
import com.salud.personal.domain.sleep.SleepStagesCodec
import com.salud.personal.domain.sleep.StageBalance
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalysis
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalyzer
import com.salud.personal.domain.vitals.NocturnalHrPattern
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hub de Descanso y Estudio de Sueño.
 * Presenta:
 * 1. Resumen nocturno, siestas separadas y vitales nocturnos (RHR, HRV, SpO2, Resp).
 * 2. Hipnograma cronológico real (o barra proporcional si faltan marcas horarias).
 * 3. Curva de FC nocturna y patrón de descenso (hammock vs pendiente tardía).
 * 4. Regularidad circadiana (7–14 noches).
 * 5. Deuda acumulada (formato Xh Ym) y planificador para esta noche.
 * 6. Desglose de fases, sueño restaurativo e historial de 7 noches.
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
    val targetSleep = todaySleep ?: recentSleep.firstOrNull { it.totalSleepMinutes >= SleepDebtCalculator.MIN_MAIN_SLEEP_MINUTES } ?: recentSleep.firstOrNull()

    if (targetSleep == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(WhoopColors.Background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (onBack != null) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.OnSurface),
                    modifier = Modifier.tactilePress(scaleDown = 0.94f)
                ) {
                    Text("← Volver a Hoy", color = WhoopColors.OnSurface)
                }
            }
            EasySpotlightCard(
                spotlightAccent = WhoopColors.Sleep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SIN REGISTROS DE SUEÑO",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                    Text(
                        text = "Sincroniza tu reloj Amazfit o Health Connect para analizar ciclos de sueño, FC nocturna y regularidad circadiana.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WhoopColors.OnSurfaceTertiary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            if (onOpenCoach != null) {
                CoachSleepRedirectCard(onClick = onOpenCoach)
            }
            if (onBack == null) {
                Spacer(modifier = Modifier.height(96.dp))
            }
        }
        return
    }

    val sleep = targetSleep
    val totalMin = sleep.totalSleepMinutes
    val totalHours = totalMin / 60
    val totalRemainingMin = totalMin % 60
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
    val stageSegments = remember(sleep.stagesJson) {
        SleepStagesCodec.decode(sleep.stagesJson)
    }
    val nocturnalHr = remember(sleep.startTime, sleep.endTime, hrSamples) {
        NocturnalHeartRateAnalyzer.analyze(sleep.startTime, sleep.endTime, hrSamples)
    }
    val regularity = remember(recentSleep) {
        CircadianRegularityCalculator.calculate(recentSleep, maxNights = 14)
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (onBack != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.OnSurface),
                    modifier = Modifier.tactilePress(scaleDown = 0.94f)
                ) {
                    Text("← Volver a Hoy", color = WhoopColors.OnSurface)
                }
            }
        }

        // 1. Resumen Principal de Sueño y Vitales Nocturnos
        EasySpotlightCard(
            spotlightAccent = WhoopColors.Sleep,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ESTUDIO DE SUEÑO",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                    Text(
                        text = sleep.sourceDevice,
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${totalHours}h ${totalRemainingMin}m",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = (-1).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.Sleep
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            efficiency >= 85 -> WhoopColors.RecoveryHigh.copy(alpha = 0.15f)
                            efficiency >= 75 -> WhoopColors.Warning.copy(alpha = 0.15f)
                            else -> WhoopColors.Error.copy(alpha = 0.15f)
                        },
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "$efficiency% eficiencia",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                efficiency >= 85 -> WhoopColors.RecoveryHigh
                                efficiency >= 75 -> WhoopColors.Warning
                                else -> WhoopColors.Error
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (sleep.napMinutes > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WhoopColors.SleepRem.copy(alpha = 0.16f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_nap_badge, sleep.napMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = WhoopColors.SleepRem,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "$startFormatted → $endFormatted · ${totalInBed / 60}h ${totalInBed % 60}m en cama",
                    style = MaterialTheme.typography.bodySmall,
                    color = WhoopColors.OnSurfaceSecondary
                )

                val displayRhr = todayNightlyVitals?.restingHeartRateBpm ?: nocturnalHr?.nocturnalRhrBpm
                if (displayRhr != null || todayNightlyVitals?.hrvRmssdMs != null || todayNightlyVitals?.spo2AvgPct != null || todayNightlyVitals?.respiratoryRateRpm != null) {
                    HorizontalDivider(color = WhoopColors.Outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        displayRhr?.let {
                            NightlyVitalPill(label = "FC Reposo", value = "$it lpm", accent = WhoopColors.RecoveryHigh)
                        }
                        todayNightlyVitals?.hrvRmssdMs?.let {
                            NightlyVitalPill(label = "VFC (HRV)", value = "${it.toInt()} ms", accent = WhoopColors.Sleep)
                        }
                        todayNightlyVitals?.spo2AvgPct?.let {
                            NightlyVitalPill(label = "SpO₂", value = "${String.format(Locale.US, "%.1f", it)}%", accent = WhoopColors.Strain)
                        }
                        todayNightlyVitals?.respiratoryRateRpm?.let {
                            NightlyVitalPill(label = "Resp.", value = "${String.format(Locale.US, "%.1f", it)} rpm", accent = WhoopColors.OnSurface)
                        }
                    }
                }
            }
        }

        // 2. Hipnograma Cronológico Real y Desglose de Fases
        EasySpotlightCard(
            spotlightAccent = WhoopColors.SleepRem,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sleep_hypnogram_title),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                    if (stageSegments.isEmpty()) {
                        Text(
                            text = stringResource(R.string.sleep_hypnogram_fallback),
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.OnSurfaceTertiary
                        )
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
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(WhoopColors.SurfaceElevated)
                    ) {
                        if (deepRatio > 0f) Box(modifier = Modifier.weight(deepRatio).fillMaxHeight().background(WhoopColors.SleepDeep))
                        if (remRatio > 0f) Box(modifier = Modifier.weight(remRatio).fillMaxHeight().background(WhoopColors.SleepRem))
                        if (lightRatio > 0f) Box(modifier = Modifier.weight(lightRatio).fillMaxHeight().background(WhoopColors.SleepLight))
                        if (awakeRatio > 0f) Box(modifier = Modifier.weight(awakeRatio).fillMaxHeight().background(WhoopColors.SleepAwake))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StageDetailRow(
                        name = "Sueño Profundo",
                        minutes = sleep.deepSleepMinutes,
                        totalMinutes = totalMin,
                        color = WhoopColors.SleepDeep,
                        balance = SleepAnalysisCalculator.assessStage(SleepStage.DEEP, sleep.deepSleepMinutes, totalMin),
                        targetRange = "15 - 25%",
                        benefit = "Reparación muscular, hormona de crecimiento e inmunidad"
                    )
                    HorizontalDivider(color = WhoopColors.Outline)
                    StageDetailRow(
                        name = "Sueño REM",
                        minutes = sleep.remSleepMinutes,
                        totalMinutes = totalMin,
                        color = WhoopColors.SleepRem,
                        balance = SleepAnalysisCalculator.assessStage(SleepStage.REM, sleep.remSleepMinutes, totalMin),
                        targetRange = "20 - 25%",
                        benefit = "Consolidación de memoria, aprendizaje y equilibrio neural"
                    )
                    HorizontalDivider(color = WhoopColors.Outline)
                    StageDetailRow(
                        name = "Sueño Ligero",
                        minutes = sleep.lightSleepMinutes,
                        totalMinutes = totalMin,
                        color = WhoopColors.SleepLight,
                        balance = SleepAnalysisCalculator.assessStage(SleepStage.LIGHT, sleep.lightSleepMinutes, totalMin),
                        targetRange = "45 - 55%",
                        benefit = "Descanso cardiovascular y transición entre ciclos"
                    )
                    HorizontalDivider(color = WhoopColors.Outline)
                    StageDetailRow(
                        name = "Despierto",
                        minutes = sleep.awakeMinutes,
                        totalMinutes = totalInBed,
                        color = WhoopColors.SleepAwake,
                        balance = SleepAnalysisCalculator.assessStage(SleepStage.AWAKE, sleep.awakeMinutes, totalInBed),
                        targetRange = "< 10%",
                        benefit = "Micro-despertares entre ciclos circadianos"
                    )
                }
            }
        }

        // 3. Curva de FC Nocturna y Heart Rate Dipping
        NocturnalHrCurveCard(
            analysis = nocturnalHr,
            timeFormatter = timeFormatter
        )

        // 4. Regularidad Circadiana (7-14 noches)
        CircadianRegularityCard(result = regularity)

        // 5. Sueño Restaurativo
        EasySpotlightCard(
            spotlightAccent = WhoopColors.RecoveryHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUEÑO RESTAURATIVO",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurfaceSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (restorative.tier) {
                            SleepQualityTier.EXCELLENT -> WhoopColors.RecoveryHigh.copy(alpha = 0.15f)
                            SleepQualityTier.GOOD -> WhoopColors.Warning.copy(alpha = 0.15f)
                            SleepQualityTier.INSUFFICIENT -> WhoopColors.Error.copy(alpha = 0.15f)
                        }
                    ) {
                        Text(
                            text = when (restorative.tier) {
                                SleepQualityTier.EXCELLENT -> "Excelente"
                                SleepQualityTier.GOOD -> "Aceptable"
                                SleepQualityTier.INSUFFICIENT -> "Bajo"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (restorative.tier) {
                                SleepQualityTier.EXCELLENT -> WhoopColors.RecoveryHigh
                                SleepQualityTier.GOOD -> WhoopColors.Warning
                                SleepQualityTier.INSUFFICIENT -> WhoopColors.Error
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SleepDebtCalculator.formatDurationMinutes(restorative.restorativeMinutes),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.RecoveryHigh
                    )
                    Text(
                        text = "(${restorative.percentage}% del total)",
                        style = MaterialTheme.typography.titleMedium,
                        color = WhoopColors.OnSurfaceSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }

        // 6. Deuda de Sueño (7 días) y Planificador Nocturno
        val debtFormatted = SleepDebtCalculator.formatDurationMinutes(debt7d.totalDebtMinutes)
        val needFormatted = SleepDebtCalculator.formatDurationMinutes((debt7d.adjustedBedtimeNeedHours * 60).toInt())
        EasySpotlightCard(
            spotlightAccent = if (debt7d.totalDebtMinutes <= 30) WhoopColors.RecoveryHigh else WhoopColors.Warning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "BALANCE, DEUDA Y PLAN DE ESTA NOCHE",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurfaceSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Objetivo esta noche",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.OnSurfaceTertiary
                        )
                        Text(
                            text = needFormatted,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = WhoopColors.OnSurface
                        )
                        if (debt7d.dailyCompensationMinutes > 0) {
                            Text(
                                text = "+${debt7d.dailyCompensationMinutes}m compensación",
                                style = MaterialTheme.typography.labelSmall,
                                color = WhoopColors.Sleep
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Deuda acumulada (7d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.OnSurfaceTertiary
                        )
                        Text(
                            text = if (debt7d.totalDebtMinutes > 0) debtFormatted else "0m (Equilibrado)",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = if (debt7d.totalDebtMinutes > 45) WhoopColors.Warning else WhoopColors.RecoveryHigh
                        )
                    }
                }

                if (coachSnapshot != null) {
                    HorizontalDivider(color = WhoopColors.Outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        NightlyVitalPill("Fin cafeína", coachSnapshot.caffeineCutoffTime, WhoopColors.Sleep)
                        NightlyVitalPill("Cena ligera", coachSnapshot.dinnerCutoffTime, WhoopColors.Strain)
                        NightlyVitalPill("A la cama", coachSnapshot.targetBedtime, WhoopColors.RecoveryHigh)
                    }
                }

                if (onOpenCoach != null) {
                    OutlinedButton(
                        onClick = onOpenCoach,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.Sleep),
                        border = BorderStroke(1.dp, WhoopColors.Sleep.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePress(scaleDown = 0.96f)
                    ) {
                        Text("Abrir Coach de Descanso completo →", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 7. Historial de 7 Noches
        val mainNights = recentSleep.filter { it.totalSleepMinutes >= SleepDebtCalculator.MIN_MAIN_SLEEP_MINUTES }.take(7)
        if (mainNights.isNotEmpty()) {
            EasySpotlightCard(
                spotlightAccent = WhoopColors.Sleep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "HISTORIAL DE DESCANSO (7 NOCHES)",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = WhoopColors.OnSurfaceSecondary
                    )

                    Sleep7DaysChart(
                        sessions = mainNights.reversed(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    )
                }
            }
        }

        if (onBack == null) {
            Spacer(modifier = Modifier.height(96.dp))
        }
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
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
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

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(58.dp).height(96.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Desp.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = WhoopColors.SleepAwake)
                Text("REM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = WhoopColors.SleepRem)
                Text("Ligero", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = WhoopColors.SleepLight)
                Text("Prof.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = WhoopColors.SleepDeep)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(96.dp)
                    .background(WhoopColors.SurfaceElevated, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val laneH = size.height / 4f
                // Subtle horizontal lane dividers
                for (lane in 1..3) {
                    val y = lane * laneH
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 58.dp),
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
    EasySpotlightCard(
        spotlightAccent = WhoopColors.HeartRate,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.sleep_nocturnal_hr_title),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                fontWeight = FontWeight.SemiBold,
                color = WhoopColors.OnSurfaceSecondary
            )

            if (analysis == null) {
                Text(
                    text = "Se necesitan al menos 5 muestras de pulso durante tu ventana de sueño para trazar la curva nocturna y calcular tu FC reposo real.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WhoopColors.OnSurfaceTertiary
                )
            } else {
                val patternLabel = when (analysis.pattern) {
                    NocturnalHrPattern.HAMMOCK_EARLY -> "Descenso temprano · buena recuperación"
                    NocturnalHrPattern.STEADY -> "Descenso estable"
                    NocturnalHrPattern.SLOPE_LATE -> "Descenso tardío (posible cena tardía/estrés)"
                }
                val patternColor = when (analysis.pattern) {
                    NocturnalHrPattern.HAMMOCK_EARLY -> WhoopColors.RecoveryHigh
                    NocturnalHrPattern.STEADY -> WhoopColors.Strain
                    NocturnalHrPattern.SLOPE_LATE -> WhoopColors.Warning
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${analysis.nocturnalRhrBpm} lpm",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = WhoopColors.OnSurface
                        )
                        Text(
                            text = "Nadir: ${analysis.lowestBpm} lpm a las ${timeFormatter.format(analysis.lowestTimestamp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.OnSurfaceSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = patternColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = patternLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = patternColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val pts = analysis.curvePoints
                if (pts.size >= 2) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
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
                            brush = Brush.horizontalGradient(
                                colors = listOf(WhoopColors.Sleep, WhoopColors.RecoveryHigh)
                            ),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        drawCircle(
                            color = WhoopColors.RecoveryHigh,
                            radius = 5.dp.toPx(),
                            center = lowestOffset
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Media nocturna: ${analysis.avgSleepingBpm} lpm (${analysis.sampleCount} lecturas)",
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                    analysis.dippingPct?.let { dip ->
                        Text(
                            text = "Descenso: ${String.format(Locale.US, "%.1f", dip)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.RecoveryHigh
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircadianRegularityCard(
    result: CircadianRegularityResult
) {
    EasySpotlightCard(
        spotlightAccent = WhoopColors.Sleep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sleep_circadian_title),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurfaceSecondary
                )
                if (result.tier != RegularityTier.INSUFFICIENT_DATA) {
                    val (tierLabel, tierColor) = when (result.tier) {
                        RegularityTier.VERY_REGULAR -> "Muy regular" to WhoopColors.RecoveryHigh
                        RegularityTier.MODERATE -> "Moderada" to WhoopColors.Warning
                        RegularityTier.IRREGULAR -> "Irregular" to WhoopColors.Error
                        RegularityTier.INSUFFICIENT_DATA -> "" to WhoopColors.OnSurfaceTertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tierColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "$tierLabel · ±${result.combinedDriftMin}m",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tierColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (result.tier == RegularityTier.INSUFFICIENT_DATA) {
                Text(
                    text = "Necesitas al menos 3 noches principales registradas para evaluar tu regularidad horaria.",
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
                        text = "${result.regularityScore}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.Sleep
                    )
                    Text(
                        text = "Media: ${result.avgBedtimeFormatted} → ${result.avgWakeTimeFormatted} (${result.nightsAnalyzed} noches)",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }

                // Barras de horario nocturno por cada noche analizada
                val recentSamples = result.nightSamples.takeLast(7)
                if (recentSamples.isNotEmpty()) {
                    val minAnchor = (recentSamples.minOf { it.bedtimeMinutesFromNoon } - 30).coerceAtLeast(0)
                    val maxAnchor = (recentSamples.maxOf { it.wakeMinutesFromNoon } + 30).coerceAtMost(1440)
                    val totalWindow = (maxAnchor - minAnchor).coerceAtLeast(180).toFloat()

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        recentSamples.forEach { sample ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = sample.bedtimeFormatted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                    color = WhoopColors.OnSurfaceTertiary,
                                    modifier = Modifier.width(36.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .background(WhoopColors.SurfaceElevated, RoundedCornerShape(4.dp))
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val startFrac = ((sample.bedtimeMinutesFromNoon - minAnchor) / totalWindow).coerceIn(0f, 1f)
                                        val endFrac = ((sample.wakeMinutesFromNoon - minAnchor) / totalWindow).coerceIn(0f, 1f)
                                        val barLeft = startFrac * size.width
                                        val barW = ((endFrac - startFrac) * size.width).coerceAtLeast(6.dp.toPx())
                                        drawRoundRect(
                                            color = WhoopColors.Sleep,
                                            topLeft = Offset(barLeft, 0f),
                                            size = Size(barW, size.height),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        )
                                    }
                                }
                                Text(
                                    text = sample.wakeFormatted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                    color = WhoopColors.OnSurfaceTertiary,
                                    modifier = Modifier.width(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachSleepRedirectCard(onClick: () -> Unit) {
    EasySpotlightCard(
        spotlightAccent = WhoopColors.Sleep,
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(scaleDown = 0.97f)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Abrir Coach de Descanso y Hábitos",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = WhoopColors.Sleep
            )
            Text("→", style = MaterialTheme.typography.titleMedium, color = WhoopColors.Sleep)
        }
    }
}

@Composable
private fun StageDetailRow(
    name: String,
    minutes: Int,
    totalMinutes: Int,
    color: Color,
    balance: StageBalance,
    targetRange: String,
    benefit: String
) {
    val pct = if (totalMinutes > 0) ((minutes.toDouble() / totalMinutes) * 100).toInt() else 0
    val durationText = SleepDebtCalculator.formatDurationMinutes(minutes)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color, RoundedCornerShape(2.dp))
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$durationText ($pct%)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = WhoopColors.OnSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (balance) {
                        StageBalance.OPTIMAL -> WhoopColors.RecoveryHigh.copy(alpha = 0.15f)
                        StageBalance.LOW -> WhoopColors.Warning.copy(alpha = 0.15f)
                        StageBalance.HIGH -> WhoopColors.OnSurfaceTertiary.copy(alpha = 0.15f)
                    }
                ) {
                    Text(
                        text = when (balance) {
                            StageBalance.OPTIMAL -> "Óptimo"
                            StageBalance.LOW -> "Bajo"
                            StageBalance.HIGH -> "Elevado"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        color = when (balance) {
                            StageBalance.OPTIMAL -> WhoopColors.RecoveryHigh
                            StageBalance.LOW -> WhoopColors.Warning
                            StageBalance.HIGH -> WhoopColors.OnSurfaceSecondary
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = benefit,
                style = MaterialTheme.typography.labelSmall,
                color = WhoopColors.OnSurfaceTertiary,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = "Rango: $targetRange",
                style = MaterialTheme.typography.labelSmall,
                color = WhoopColors.OnSurfaceTertiary
            )
        }
    }
}

@Composable
private fun Sleep7DaysChart(
    sessions: List<SleepSessionEntity>,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) return

    val maxHours = 10f
    val targetHours = 8.0f
    val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bottomMargin = 22.dp.toPx()
        val chartH = h - bottomMargin
        val count = sessions.size
        val barWidth = (w / count.coerceAtLeast(1)) * 0.45f

        val targetY = chartH - (targetHours / maxHours) * chartH
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        sessions.forEachIndexed { i, session ->
            val hours = (session.totalSleepMinutes / 60.0).toFloat().coerceIn(0f, maxHours)
            val barH = (hours / maxHours) * chartH
            val centerX = (w / count) * i + (w / count) / 2
            val left = centerX - barWidth / 2
            val top = chartH - barH

            val barColor = when {
                hours >= 7.5f -> WhoopColors.RecoveryHigh
                hours >= 6.0f -> WhoopColors.Sleep
                else -> WhoopColors.Warning
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        sessions.forEach { s ->
            Text(
                text = s.date.format(dayFormatter).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = WhoopColors.OnSurfaceTertiary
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
