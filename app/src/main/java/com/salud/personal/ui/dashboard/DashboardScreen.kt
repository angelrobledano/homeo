package com.salud.personal.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.salud.personal.data.local.entity.DailyCheckInEntity
import com.salud.personal.data.local.entity.HeartRateSampleEntity
import com.salud.personal.data.local.entity.NightlyVitalsEntity
import com.salud.personal.data.local.entity.SleepSessionEntity
import com.salud.personal.data.local.entity.WeightMeasurementEntity
import com.salud.personal.data.local.entity.WorkoutSessionEntity
import com.salud.personal.domain.model.DailyActivitySummary
import com.salud.personal.domain.model.DayRestMode
import com.salud.personal.domain.model.DeviceConnectionState
import com.salud.personal.domain.model.ProvenanceSource
import com.salud.personal.domain.model.WatchBatteryStatus
import com.salud.personal.domain.model.WeightMeasurement
import com.salud.personal.domain.recovery.RecoveryCalculator
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.strain.StrainTargetCalculator
import com.salud.personal.domain.training.TrainingLoadCalculator
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalyzer
import com.salud.personal.domain.vitals.VitalsBaselineCalculator
import com.salud.personal.ui.components.ExerciseLoadBalanceCard
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pestaña "Hoy": vista minimalista y de lectura inmediata (<3 segundos).
 * Máximo 4 bloques limpios sin párrafos de relleno ni métricas repetidas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoyScreen(
    viewModel: DashboardViewModel,
    onOpenSettings: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenCheckIn: () -> Unit = {},
    onOpenActivityDetail: () -> Unit = {},
    onOpenSleepDetail: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenTrends: () -> Unit = {},
    onOpenCoach: () -> Unit = {},
    onSync: () -> Unit = {},
    todayCheckIn: DailyCheckInEntity? = null,
    todayWorkouts: List<WorkoutSessionEntity> = emptyList(),
    todayHrSamples: List<HeartRateSampleEntity> = emptyList(),
    allCheckIns: List<DailyCheckInEntity> = emptyList(),
    allWeights: List<WeightMeasurementEntity> = emptyList(),
    allSleeps: List<SleepSessionEntity> = emptyList(),
    todayNightlyVitals: NightlyVitalsEntity? = null,
    allNightlyVitals: List<NightlyVitalsEntity> = emptyList(),
    dayRestMode: DayRestMode = DayRestMode.NORMAL,
    targetBedtime: String = "23:00",
    onSelectRestMode: (DayRestMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    HoyContent(
        state = state,
        todayCheckIn = todayCheckIn,
        todayWorkouts = todayWorkouts,
        todayHrSamples = todayHrSamples,
        allCheckIns = allCheckIns,
        allWeights = allWeights,
        allSleeps = allSleeps,
        todayNightlyVitals = todayNightlyVitals,
        allNightlyVitals = allNightlyVitals,
        dayRestMode = dayRestMode,
        targetBedtime = targetBedtime,
        onSelectRestMode = onSelectRestMode,
        onConnectWatch = { viewModel.connectWatch() },
        onOpenSettings = onOpenSettings,
        onOpenCalendar = onOpenCalendar,
        onOpenCheckIn = onOpenCheckIn,
        onOpenActivityDetail = onOpenActivityDetail,
        onOpenSleepDetail = onOpenSleepDetail,
        onOpenWorkouts = onOpenWorkouts,
        onOpenTrends = onOpenTrends,
        onOpenCoach = onOpenCoach,
        onSync = onSync,
        modifier = modifier
    )
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenSettings: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenCheckIn: () -> Unit = {},
    onOpenActivityDetail: () -> Unit = {},
    onOpenSleepDetail: () -> Unit = {},
    onSync: () -> Unit = {},
    todayCheckIn: DailyCheckInEntity? = null,
    modifier: Modifier = Modifier
) {
    HoyScreen(
        viewModel = viewModel,
        onOpenSettings = onOpenSettings,
        onOpenCalendar = onOpenCalendar,
        onOpenCheckIn = onOpenCheckIn,
        onOpenActivityDetail = onOpenActivityDetail,
        onOpenSleepDetail = onOpenSleepDetail,
        onSync = onSync,
        todayCheckIn = todayCheckIn,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoyContent(
    state: DashboardUiState,
    todayCheckIn: DailyCheckInEntity? = null,
    todayWorkouts: List<WorkoutSessionEntity> = emptyList(),
    todayHrSamples: List<HeartRateSampleEntity> = emptyList(),
    allCheckIns: List<DailyCheckInEntity> = emptyList(),
    allWeights: List<WeightMeasurementEntity> = emptyList(),
    allSleeps: List<SleepSessionEntity> = emptyList(),
    todayNightlyVitals: NightlyVitalsEntity? = null,
    allNightlyVitals: List<NightlyVitalsEntity> = emptyList(),
    dayRestMode: DayRestMode = DayRestMode.NORMAL,
    targetBedtime: String = "23:00",
    onSelectRestMode: (DayRestMode) -> Unit = {},
    onConnectWatch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenCheckIn: () -> Unit = {},
    onOpenActivityDetail: () -> Unit = {},
    onOpenSleepDetail: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenTrends: () -> Unit = {},
    onOpenCoach: () -> Unit = {},
    onSync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var showVitalAlertLine by remember { mutableStateOf(false) }

    val todayStart = remember {
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
    }
    val actualTodayWorkouts = remember(todayWorkouts, todayStart) {
        todayWorkouts.filter { it.startTime >= todayStart }
    }

    val nocturnalAnalysis = remember(state.todaySleep, todayHrSamples) {
        val sleep = state.todaySleep
        if (sleep != null && todayHrSamples.isNotEmpty()) {
            NocturnalHeartRateAnalyzer.analyze(sleep.startTime, sleep.endTime, todayHrSamples)
        } else null
    }
    val realNocturnalRhr = todayNightlyVitals?.restingHeartRateBpm
        ?: nocturnalAnalysis?.nocturnalRhrBpm
        ?: todayCheckIn?.restingHeartRate

    val rhrHistory = remember(allNightlyVitals, allCheckIns) {
        (allNightlyVitals.mapNotNull { it.restingHeartRateBpm } + allCheckIns.mapNotNull { it.restingHeartRate })
            .filter { it in 35..120 }
    }
    val baselineRhr = if (rhrHistory.size >= 3) rhrHistory.average().roundToInt() else (realNocturnalRhr ?: 55)
    val todaySleepHours = state.todaySleep?.let { it.totalSleepMinutes / 60.0 } ?: todayCheckIn?.sleepHours

    val todayRecoveryScore = remember(todayCheckIn, realNocturnalRhr, baselineRhr, todaySleepHours) {
        todayCheckIn?.calculatedRecoveryScore ?: if (todaySleepHours != null || realNocturnalRhr != null) {
            RecoveryCalculator.calculateRecovery(
                currentRhr = realNocturnalRhr ?: baselineRhr,
                baselineRhr = baselineRhr,
                sleepHours = todaySleepHours ?: 7.5,
                subjectiveRating = todayCheckIn?.readinessRating ?: 3
            ).score
        } else 75
    }

    val todayTrimp = remember(actualTodayWorkouts) {
        actualTodayWorkouts.sumOf { it.trimp ?: 0.0 }
    }
    val currentDayStrain = remember(state.todayActivity?.steps, todayTrimp) {
        StrainTargetCalculator.calculateDayStrain(state.todayActivity?.steps ?: 0, todayTrimp)
    }
    val strainTarget = remember(todayRecoveryScore) {
        StrainTargetCalculator.calculateTarget(todayRecoveryScore)
    }
    val dailyStrainStatus = remember(currentDayStrain, strainTarget) {
        StrainTargetCalculator.assessStatus(currentDayStrain, strainTarget)
    }
    val weeklyLoadAssessment = remember(todayWorkouts) {
        TrainingLoadCalculator.evaluateWeeklyLoadFromSessions(
            todayWorkouts.map { it.startTime to (it.trimp ?: 0.0) }
        )
    }

    val vitalsResult = remember(allNightlyVitals, allCheckIns, allSleeps, allWeights, realNocturnalRhr, state.todaySleep, state.latestMeasurement) {
        val sleepHistory = allSleeps.filter { it.totalSleepMinutes >= 180 }.map { it.totalSleepMinutes / 60.0 } +
            allCheckIns.map { it.sleepHours }
        val restorativeHistory = allSleeps.filter { it.totalSleepMinutes >= 180 }.mapNotNull { s ->
            if (s.totalSleepMinutes > 0) ((s.deepSleepMinutes + s.remSleepMinutes).toDouble() / s.totalSleepMinutes * 100).toInt() else null
        }
        val weightHistory = allWeights.map { it.weightKg }
        val todayRestorativePct = state.todaySleep?.let { s ->
            if (s.totalSleepMinutes > 0) ((s.deepSleepMinutes + s.remSleepMinutes).toDouble() / s.totalSleepMinutes * 100).toInt() else null
        }

        VitalsBaselineCalculator.evaluate(
            todayRhr = realNocturnalRhr,
            rhrHistory = rhrHistory,
            todaySleepHours = todaySleepHours,
            sleepHistory = sleepHistory,
            todayRestorativePct = todayRestorativePct,
            restorativeHistory = restorativeHistory,
            todayWeightKg = state.latestMeasurement?.weightKg,
            weightHistory = weightHistory
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            coroutineScope.launch {
                onSync()
                delay(1200)
                isRefreshing = false
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WhoopColors.Background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = WhoopColors.RecoveryHigh,
                    trackColor = WhoopColors.SurfaceElevated
                )
            }

            if (state.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WhoopColors.ErrorContainer
                ) {
                    Text(
                        text = state.errorMessage,
                        color = WhoopColors.Error,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // 1. Barra superior mínima
            WatchDeviceBar(
                connectionState = state.watchConnectionState,
                battery = state.watchBattery,
                onConnect = onConnectWatch,
                onOpenCalendar = onOpenCalendar,
                onOpenSettings = onOpenSettings,
                onSync = {
                    isRefreshing = true
                    coroutineScope.launch {
                        onSync()
                        delay(1200)
                        isRefreshing = false
                    }
                }
            )

            // 2. Selector compacto de modo del día (1 línea)
            DayRestModeSelector(
                currentMode = dayRestMode,
                onSelectMode = onSelectRestMode
            )

            // 3. Tarjeta Hero Única (Anillo + 3 datos clave clicables)
            TodayHeroCard(
                recoveryScore = todayRecoveryScore,
                sleep = state.todaySleep,
                nocturnalRhr = realNocturnalRhr,
                steps = state.todayActivity?.steps,
                dayRestMode = dayRestMode,
                onOpenCheckIn = onOpenCheckIn,
                onOpenSleepDetail = onOpenSleepDetail,
                onOpenTrends = onOpenTrends,
                onOpenActivity = onOpenActivityDetail
            )

            // 3b. Balance compacto de carga (Hoy + Semana, visible a primera vista)
            ExerciseLoadBalanceCard(
                currentDayStrain = currentDayStrain,
                dayTarget = strainTarget,
                dayStatus = dailyStrainStatus,
                isRestProtected = dayRestMode.isRestProtected,
                weeklyAssessment = weeklyLoadAssessment,
                onClick = onOpenWorkouts
            )

            // 4. Cuadrícula 2x2 limpia: Peso | Vitales | Check-in | Acostarse
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val weightText = state.latestMeasurement?.let {
                    String.format(Locale.US, "%.1f kg", it.weightKg)
                } ?: "-- kg"
                val deltaText = state.delta7DaysKg?.let {
                    "${DashboardFormatting.formatDelta(it)} · 7d"
                } ?: "Báscula"

                QuickTileCard(
                    title = "Peso",
                    value = weightText,
                    subtitle = deltaText,
                    accent = WhoopColors.Weight,
                    onClick = onOpenTrends,
                    modifier = Modifier.weight(1f)
                )

                val alertCount = vitalsResult.alerts.size
                val vitalsValue = when {
                    vitalsResult.totalMetricsEvaluated == 0 -> "--"
                    alertCount == 0 -> "En rango ✓"
                    alertCount == 1 -> "1 aviso"
                    else -> "$alertCount avisos"
                }
                val vitalsColor = when {
                    vitalsResult.totalMetricsEvaluated == 0 -> WhoopColors.OnSurfaceTertiary
                    alertCount == 0 -> WhoopColors.RecoveryHigh
                    else -> WhoopColors.Warning
                }
                QuickTileCard(
                    title = "Vitales",
                    value = vitalsValue,
                    subtitle = if (alertCount > 0) "Toca para ver" else "${vitalsResult.metricsInBaseline} estables",
                    accent = vitalsColor,
                    onClick = if (alertCount > 0) { { showVitalAlertLine = !showVitalAlertLine } } else onOpenTrends,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = showVitalAlertLine && vitalsResult.alerts.isNotEmpty()) {
                CalmCard(backgroundColor = WhoopColors.Warning.copy(alpha = 0.08f), borderColor = WhoopColors.Warning.copy(alpha = 0.35f)) {
                    Text(
                        text = vitalsResult.alerts.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.Warning,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val checkedIn = todayCheckIn?.calculatedRecoveryScore != null
                QuickTileCard(
                    title = "Check-in",
                    value = if (checkedIn) "Hecho ✓" else "Registrar →",
                    subtitle = if (checkedIn) "Hábitos de hoy" else "Sensaciones",
                    accent = if (checkedIn) WhoopColors.RecoveryHigh else WhoopColors.Strain,
                    onClick = onOpenCheckIn,
                    modifier = Modifier.weight(1f)
                )

                QuickTileCard(
                    title = "Acostarse",
                    value = targetBedtime,
                    subtitle = "Guía Coach →",
                    accent = WhoopColors.Sleep,
                    onClick = onOpenCoach,
                    modifier = Modifier.weight(1f)
                )
            }

            // 5. Vitales nocturnos extra (solo si existen en Health Connect)
            if (todayNightlyVitals != null && (todayNightlyVitals.hrvRmssdMs != null || todayNightlyVitals.spo2AvgPct != null || todayNightlyVitals.respiratoryRateRpm != null)) {
                CalmCard(onClick = onOpenSleepDetail) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        todayNightlyVitals.hrvRmssdMs?.let {
                            MiniStat("HRV", "${it.toInt()} ms", WhoopColors.Sleep)
                        }
                        todayNightlyVitals.spo2AvgPct?.let {
                            MiniStat("SpO₂", "${String.format(Locale.US, "%.1f", it)}%", WhoopColors.Strain)
                        }
                        todayNightlyVitals.respiratoryRateRpm?.let {
                            MiniStat("Resp.", "${String.format(Locale.US, "%.1f", it)} rpm", WhoopColors.OnSurface)
                        }
                    }
                }
            }

            // 6. Sesiones de hoy (compacto, solo si hay actividad hoy)
            if (actualTodayWorkouts.isNotEmpty()) {
                CalmCard(onClick = onOpenWorkouts) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Actividad hoy",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = WhoopColors.OnSurfaceSecondary
                            )
                            Text(
                                text = "${actualTodayWorkouts.size} →",
                                style = MaterialTheme.typography.labelSmall,
                                color = WhoopColors.Strain
                            )
                        }
                        actualTodayWorkouts.take(3).forEach { session ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = session.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WhoopColors.OnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${session.durationMinutes.roundToInt()} min",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = WhoopColors.OnSurfaceSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun WatchDeviceBar(
    connectionState: DeviceConnectionState,
    battery: WatchBatteryStatus?,
    onConnect: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onSync: () -> Unit
) {
    val (dotColor, statusRes) = when (connectionState) {
        DeviceConnectionState.CONNECTED -> Pair(WhoopColors.RecoveryHigh, R.string.connected)
        DeviceConnectionState.CONNECTING -> Pair(WhoopColors.Warning, R.string.connecting)
        DeviceConnectionState.SCANNING -> Pair(WhoopColors.Warning, R.string.scanning)
        DeviceConnectionState.AUTHENTICATING -> Pair(WhoopColors.Warning, R.string.authenticating)
        DeviceConnectionState.AUTH_FAILED -> Pair(WhoopColors.Error, R.string.auth_failed)
        DeviceConnectionState.DISCONNECTED -> Pair(WhoopColors.OnSurfaceTertiary, R.string.disconnected)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WhoopColors.Surface,
            border = BorderStroke(1.dp, WhoopColors.Outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                val label = if (connectionState == DeviceConnectionState.CONNECTED && battery != null) {
                    "GTR 3 · ${battery.percentage}%"
                } else {
                    "GTR 3 · ${stringResource(statusRes)}"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = WhoopColors.OnSurface
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            when (connectionState) {
                DeviceConnectionState.DISCONNECTED,
                DeviceConnectionState.AUTH_FAILED -> {
                    OutlinedButton(
                        onClick = onConnect,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.Strain),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Text(
                            text = if (connectionState == DeviceConnectionState.AUTH_FAILED) stringResource(R.string.retry) else stringResource(R.string.connect),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                DeviceConnectionState.CONNECTING,
                DeviceConnectionState.SCANNING,
                DeviceConnectionState.AUTHENTICATING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = WhoopColors.Strain
                    )
                }
                DeviceConnectionState.CONNECTED -> Unit
            }

            IconButton(
                onClick = onSync,
                modifier = Modifier.size(44.dp).tactilePress(scaleDown = 0.88f)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.sync),
                    tint = WhoopColors.RecoveryHigh,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpenCalendar,
                modifier = Modifier.size(44.dp).tactilePress(scaleDown = 0.88f)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = stringResource(R.string.calendar),
                    tint = WhoopColors.OnSurfaceTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(44.dp).tactilePress(scaleDown = 0.88f)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings),
                    tint = WhoopColors.OnSurfaceTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DayRestModeSelector(
    currentMode: DayRestMode,
    onSelectMode: (DayRestMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhoopColors.Surface,
        border = BorderStroke(1.dp, WhoopColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DayRestMode.entries.forEach { mode ->
                val selected = mode == currentMode
                val (label, accent) = when (mode) {
                    DayRestMode.NORMAL -> stringResource(R.string.rest_mode_normal) to WhoopColors.RecoveryHigh
                    DayRestMode.REST_DAY -> stringResource(R.string.rest_mode_rest) to WhoopColors.Sleep
                    DayRestMode.ILLNESS -> stringResource(R.string.rest_mode_illness) to WhoopColors.Warning
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) accent else WhoopColors.OnSurfaceTertiary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayHeroCard(
    recoveryScore: Int,
    sleep: SleepSessionEntity?,
    nocturnalRhr: Int?,
    steps: Int?,
    dayRestMode: DayRestMode,
    onOpenCheckIn: () -> Unit,
    onOpenSleepDetail: () -> Unit,
    onOpenTrends: () -> Unit,
    onOpenActivity: () -> Unit
) {
    val ringColor = when {
        dayRestMode == DayRestMode.ILLNESS -> WhoopColors.Warning
        dayRestMode == DayRestMode.REST_DAY -> WhoopColors.Sleep
        else -> WhoopColors.recoveryColor(recoveryScore)
    }
    val statusWord = when {
        dayRestMode == DayRestMode.ILLNESS -> "Cuidado"
        dayRestMode == DayRestMode.REST_DAY -> "Descanso"
        recoveryScore >= 67 -> "Óptimo"
        recoveryScore >= 34 -> "Moderado"
        else -> "Fatiga"
    }

    EasySpotlightCard(
        spotlightAccent = ringColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Anillo limpio de Equilibrio / Recuperación
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onOpenCheckIn() }
                        .tactilePress()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(92.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = ringColor.copy(alpha = 0.14f),
                                style = Stroke(width = 9.dp.toPx())
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = (recoveryScore / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$recoveryScore%",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = ringColor
                            )
                            Text(
                                text = statusWord,
                                style = MaterialTheme.typography.labelSmall,
                                color = WhoopColors.OnSurfaceSecondary
                            )
                        }
                    }
                }

                // 3 métricas limpias a la derecha (sin repeticiones)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val sleepStr = sleep?.let {
                        val base = SleepDebtCalculator.formatDurationMinutes(it.totalSleepMinutes)
                        if (it.napMinutes > 0) "$base (+${it.napMinutes}m)" else base
                    } ?: "--"
                    HeroMetricRow(
                        label = "Sueño",
                        value = sleepStr,
                        valueColor = if (sleep != null) WhoopColors.Sleep else WhoopColors.OnSurfaceTertiary,
                        onClick = onOpenSleepDetail
                    )

                    HorizontalDivider(color = WhoopColors.Outline.copy(alpha = 0.45f))

                    HeroMetricRow(
                        label = "FC reposo",
                        value = nocturnalRhr?.let { "$it lpm" } ?: "-- lpm",
                        valueColor = if (nocturnalRhr != null) WhoopColors.OnSurface else WhoopColors.OnSurfaceTertiary,
                        onClick = onOpenTrends
                    )

                    HorizontalDivider(color = WhoopColors.Outline.copy(alpha = 0.45f))

                    HeroMetricRow(
                        label = "Pasos",
                        value = DashboardFormatting.formatSteps(steps),
                        valueColor = if (steps != null) WhoopColors.Strain else WhoopColors.OnSurfaceTertiary,
                        onClick = onOpenActivity
                    )
                }
            }

            if (dayRestMode.isRestProtected) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ringColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (dayRestMode == DayRestMode.ILLNESS) {
                            "Modo cuidado · prioridad reposo e hidratación"
                        } else {
                            "Modo descanso · objetivos de carga pausados"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = ringColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = WhoopColors.OnSurfaceSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun QuickTileCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CalmCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = WhoopColors.OnSurfaceTertiary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = WhoopColors.OnSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    color: Color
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
            color = color
        )
    }
}

@Preview(backgroundColor = 0xFF0A0B0D, showBackground = true)
@Composable
fun HoyContentPreview() {
    SaludPersonalTheme {
        HoyContent(
            state = DashboardUiState(
                watchConnectionState = DeviceConnectionState.CONNECTED,
                watchBattery = WatchBatteryStatus(74, false, Instant.now()),
                todayActivity = DailyActivitySummary(
                    date = LocalDate.now(),
                    steps = 7420,
                    distanceMeters = 4800,
                    caloriesBurned = 340,
                    sourceDevice = "Amazfit GTR 3"
                ),
                latestMeasurement = WeightMeasurement(
                    id = 1L,
                    source = ProvenanceSource.RENPHO_ELIS_1,
                    weightKg = 74.85,
                    bodyFatPercentage = 18.2f,
                    muscleMassKg = 58.10,
                    impedanceOhms = 502.0,
                    measuredAt = Instant.now(),
                    importedAt = Instant.now()
                ),
                delta7DaysKg = -0.40
            )
        )
    }
}

@Composable
fun DashboardContentPreview() {
    HoyContentPreview()
}
