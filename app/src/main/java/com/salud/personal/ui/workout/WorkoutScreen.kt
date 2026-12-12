package com.salud.personal.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.salud.personal.data.local.entity.WorkoutSessionEntity
import com.salud.personal.data.local.entity.WorkoutType
import com.salud.personal.domain.model.DayRestMode
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.strain.StrainStatus
import com.salud.personal.domain.strain.StrainTargetCalculator
import com.salud.personal.domain.strain.StrainTargetRange
import com.salud.personal.domain.training.TrainingLoadCalculator
import com.salud.personal.domain.training.WorkoutNameFormatter
import com.salud.personal.ui.components.DailyLoadZoneBar
import com.salud.personal.ui.components.LoadStatusPill
import com.salud.personal.ui.components.WeeklyLoadZoneBar
import com.salud.personal.ui.components.dailyLoadBadge
import com.salud.personal.ui.components.weeklyLoadBadge
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

enum class WorkoutTimeFilter(val label: String, val days: Long?) {
    LAST_7_DAYS("7d", 7L),
    LAST_30_DAYS("30d", 30L)
}

enum class WorkoutCategoryFilter(val label: String, val type: WorkoutType?) {
    ALL("Todos", null),
    WALK("Caminatas", WorkoutType.WALK),
    STRENGTH("Fuerza", WorkoutType.STRENGTH),
    CARDIO("Cardio", WorkoutType.ENDURANCE_CARDIO),
    CROSSFIT("Funcional", WorkoutType.CROSSFIT_WOD)
}

/**
 * Pestaña "Actividad": 3 bloques limpios sin jerga de laboratorio ni alarmas fijas.
 * 1. Hoy (pasos, distancia y 3 botones rápidos).
 * 2. Esta semana / 30d (sesiones, tiempo total y equilibrio relativo).
 * 3. Historial compacto de 2 líneas por sesión.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    workouts: List<WorkoutSessionEntity> = emptyList(),
    activeWorkout: ActiveWorkoutState = ActiveWorkoutState(),
    todaySteps: Int = 0,
    todayDistanceMeters: Int = 0,
    todayRecoveryScore: Int = 75,
    dayRestMode: DayRestMode = DayRestMode.NORMAL,
    onStartWorkout: (WorkoutType, String) -> Unit = { _, _ -> },
    onFinishWorkout: (Int, String?) -> Unit = { _, _ -> },
    onCancelWorkout: () -> Unit = {},
    onAddManualWorkout: ((WorkoutType, String, Int, Int, String?) -> Unit)? = null,
    onOpenGpsWalk: (() -> Unit)? = null,
    onSyncHealthConnect: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var timeFilter by remember { mutableStateOf(WorkoutTimeFilter.LAST_7_DAYS) }
    var categoryFilter by remember { mutableStateOf(WorkoutCategoryFilter.ALL) }
    var visibleLimit by remember { mutableIntStateOf(6) }
    var showManualWorkoutDialog by remember { mutableStateOf(false) }
    var selectedSession by remember { mutableStateOf<WorkoutSessionEntity?>(null) }

    selectedSession?.let { session ->
        WorkoutSessionDetailSheet(
            session = session,
            onDismiss = { selectedSession = null }
        )
    }

    if (showManualWorkoutDialog && onAddManualWorkout != null) {
        ManualWorkoutDialog(
            onDismiss = { showManualWorkoutDialog = false },
            onSaveWorkout = { type, name, duration, rpe, notes ->
                onAddManualWorkout(type, name, duration, rpe, notes)
            }
        )
    }

    val filteredWorkouts = remember(workouts, timeFilter, categoryFilter) {
        val now = Instant.now()
        val cutoff = timeFilter.days?.let { now.minus(it, ChronoUnit.DAYS) }
        workouts.filter { session ->
            val matchesTime = cutoff == null || session.startTime >= cutoff
            val matchesCategory = categoryFilter.type == null || session.type == categoryFilter.type
            matchesTime && matchesCategory
        }
    }

    val visibleWorkouts = remember(filteredWorkouts, visibleLimit) {
        filteredWorkouts.take(visibleLimit)
    }

    val periodTrimp = remember(filteredWorkouts) { filteredWorkouts.sumOf { it.trimp ?: 0.0 } }
    val periodMinutes = remember(filteredWorkouts) { filteredWorkouts.sumOf { it.durationMinutes }.roundToInt() }

    val todayStart = remember {
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
    }
    val todayTrimp = remember(workouts, todayStart) {
        workouts.filter { it.startTime >= todayStart }.sumOf { it.trimp ?: 0.0 }
    }
    val currentDayStrain = remember(todaySteps, todayTrimp) {
        StrainTargetCalculator.calculateDayStrain(todaySteps, todayTrimp)
    }
    val dayTarget = remember(todayRecoveryScore) {
        StrainTargetCalculator.calculateTarget(todayRecoveryScore)
    }
    val dailyStatus = remember(currentDayStrain, dayTarget) {
        StrainTargetCalculator.assessStatus(currentDayStrain, dayTarget)
    }

    val relativeAssessment = remember(workouts, timeFilter) {
        if (timeFilter == WorkoutTimeFilter.LAST_7_DAYS) {
            TrainingLoadCalculator.evaluateWeeklyLoadFromSessions(
                workouts.map { it.startTime to (it.trimp ?: 0.0) }
            )
        } else null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhoopColors.Background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Card Hoy: Pasos + carga diaria + 3 acciones compactas (o sesión en vivo)
        item {
            TodayActivityHeroCard(
                todaySteps = todaySteps,
                todayDistanceMeters = todayDistanceMeters,
                currentDayStrain = currentDayStrain,
                dayTarget = dayTarget,
                dailyStatus = dailyStatus,
                isRestProtected = dayRestMode.isRestProtected,
                activeWorkout = activeWorkout,
                onStartWorkout = onStartWorkout,
                onFinishWorkout = onFinishWorkout,
                onCancelWorkout = onCancelWorkout,
                onOpenGpsWalk = onOpenGpsWalk,
                onOpenManualWorkout = if (onAddManualWorkout != null) { { showManualWorkoutDialog = true } } else null
            )
        }

        // 2. Card Resumen 7d / 30d
        item {
            CalmCard {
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
                            text = if (timeFilter == WorkoutTimeFilter.LAST_7_DAYS) "Esta semana" else "Últimos 30 días",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = WhoopColors.OnSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorkoutTimeFilter.entries.forEach { tf ->
                                val selected = tf == timeFilter
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) WhoopColors.Strain.copy(alpha = 0.16f) else WhoopColors.SurfaceElevated,
                                    modifier = Modifier.clickable { timeFilter = tf }
                                ) {
                                    Text(
                                        text = tf.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) WhoopColors.Strain else WhoopColors.OnSurfaceSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sesiones", style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
                            Text(
                                text = "${filteredWorkouts.size}",
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = WhoopColors.OnSurface
                            )
                        }
                        Column {
                            Text("Tiempo", style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
                            Text(
                                text = SleepDebtCalculator.formatDurationMinutes(periodMinutes),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = WhoopColors.OnSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Equilibrio", style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
                            val (statusText, statusColor) = weeklyLoadBadge(relativeAssessment?.status)
                            LoadStatusPill(label = statusText, accent = statusColor)
                        }
                    }

                    if (timeFilter == WorkoutTimeFilter.LAST_7_DAYS && relativeAssessment != null) {
                        val isCalibrated = relativeAssessment.status != TrainingLoadCalculator.RelativeLoadStatus.CALIBRATING
                        HorizontalDivider(color = WhoopColors.Outline.copy(alpha = 0.45f))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "vs media 4 sem",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WhoopColors.OnSurfaceTertiary
                                )
                                Text(
                                    text = if (isCalibrated) {
                                        TrainingLoadCalculator.formatRelativeDeltaPercent(relativeAssessment.ratio)
                                    } else {
                                        "${relativeAssessment.historyDays}/14d"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = WhoopColors.OnSurfaceSecondary
                                )
                            }
                            if (isCalibrated) {
                                WeeklyLoadZoneBar(ratio = relativeAssessment.ratio)
                            }
                        }
                    }
                }
            }
        }

        // 3. Filtros de categoría + sincronizar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkoutCategoryFilter.entries.forEach { cat ->
                    val selected = cat == categoryFilter
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) WhoopColors.Strain.copy(alpha = 0.16f) else WhoopColors.Surface,
                        border = BorderStroke(1.dp, if (selected) WhoopColors.Strain else WhoopColors.Outline),
                        modifier = Modifier.clickable {
                            categoryFilter = cat
                            visibleLimit = 6
                        }
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) WhoopColors.Strain else WhoopColors.OnSurfaceSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                if (onSyncHealthConnect != null) {
                    TextButton(onClick = onSyncHealthConnect) {
                        Text(
                            text = "Sincronizar",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhoopColors.RecoveryHigh
                        )
                    }
                }
            }
        }

        if (filteredWorkouts.isEmpty()) {
            item {
                CalmCard {
                    Text(
                        text = "Sin sesiones en este periodo",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhoopColors.OnSurfaceTertiary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(visibleWorkouts, key = { it.id }) { session ->
                CompactWorkoutRow(
                    session = session,
                    onClick = { selectedSession = session }
                )
            }

            if (filteredWorkouts.size > visibleWorkouts.size) {
                item {
                    OutlinedButton(
                        onClick = { visibleLimit += 10 },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, WhoopColors.Outline),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Ver más (${filteredWorkouts.size - visibleWorkouts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhoopColors.OnSurfaceSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(92.dp)) }
    }
}

@Composable
private fun TodayActivityHeroCard(
    todaySteps: Int,
    todayDistanceMeters: Int,
    currentDayStrain: Double,
    dayTarget: StrainTargetRange,
    dailyStatus: StrainStatus,
    isRestProtected: Boolean,
    activeWorkout: ActiveWorkoutState,
    onStartWorkout: (WorkoutType, String) -> Unit,
    onFinishWorkout: (Int, String?) -> Unit,
    onCancelWorkout: () -> Unit,
    onOpenGpsWalk: (() -> Unit)?,
    onOpenManualWorkout: (() -> Unit)?
) {
    val stepsFormatted = NumberFormat.getNumberInstance(Locale("es", "ES")).format(todaySteps)
    val distKm = todayDistanceMeters / 1000.0
    val progress = (todaySteps / 10_000f).coerceIn(0f, 1f)

    EasySpotlightCard(
        spotlightAccent = if (activeWorkout.isRecording) WhoopColors.HeartRate else WhoopColors.Strain,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!activeWorkout.isRecording) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text("Pasos hoy", style = MaterialTheme.typography.labelMedium, color = WhoopColors.OnSurfaceTertiary)
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stepsFormatted,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = WhoopColors.Strain
                            )
                            Text(
                                text = "/ 10.000",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = WhoopColors.OnSurfaceTertiary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f km", distKm),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = WhoopColors.Strain,
                    trackColor = WhoopColors.StrainTrack
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val (dailyLabel, dailyColor) = dailyLoadBadge(dailyStatus, isRestProtected)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Carga hoy",
                                style = MaterialTheme.typography.labelSmall,
                                color = WhoopColors.OnSurfaceSecondary
                            )
                            LoadStatusPill(label = dailyLabel, accent = dailyColor)
                        }
                        Text(
                            text = if (isRestProtected) {
                                "Modo descanso"
                            } else {
                                StrainTargetCalculator.formatDailyLoadDelta(currentDayStrain, dayTarget)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = WhoopColors.OnSurfaceSecondary
                        )
                    }
                    if (!isRestProtected) {
                        DailyLoadZoneBar(
                            currentStrain = currentDayStrain,
                            minTarget = dayTarget.minStrain,
                            maxTarget = dayTarget.maxStrain
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenGpsWalk != null) {
                        OutlinedButton(
                            onClick = onOpenGpsWalk,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("GPS", style = MaterialTheme.typography.labelMedium, color = WhoopColors.Strain)
                        }
                    }
                    Button(
                        onClick = { onStartWorkout(WorkoutType.ENDURANCE_CARDIO, "Actividad") },
                        colors = ButtonDefaults.buttonColors(containerColor = WhoopColors.Strain),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text("Iniciar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                    if (onOpenManualWorkout != null) {
                        OutlinedButton(
                            onClick = onOpenManualWorkout,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("+ Manual", style = MaterialTheme.typography.labelMedium, color = WhoopColors.OnSurface)
                        }
                    }
                }
            } else {
                var elapsedSeconds by remember { mutableStateOf(0L) }
                LaunchedEffect(activeWorkout.startTime) {
                    while (true) {
                        val start = activeWorkout.startTime ?: Instant.now()
                        elapsedSeconds = java.time.Duration.between(start, Instant.now()).seconds
                        delay(1000)
                    }
                }
                val timeString = String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "En curso · ${activeWorkout.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.RecoveryHigh
                    )
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.OnSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeWorkout.currentHeartRate?.let { "$it lpm" } ?: "-- lpm",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = WhoopColors.HeartRate
                    )
                    Text(
                        text = "Med ${activeWorkout.avgHeartRate ?: "--"} · Máx ${activeWorkout.maxHeartRate ?: "--"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onFinishWorkout(6, null) },
                        colors = ButtonDefaults.buttonColors(containerColor = WhoopColors.RecoveryHigh),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Finalizar", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                    OutlinedButton(
                        onClick = onCancelWorkout,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Descartar", color = WhoopColors.OnSurfaceSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWorkoutRow(
    session: WorkoutSessionEntity,
    onClick: () -> Unit
) {
    CalmCard(onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = WorkoutNameFormatter.cleanDisplayName(session.name, session.type),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatSmartDate(session.startTime),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = WhoopColors.OnSurfaceTertiary
                )
            }

            val parts = mutableListOf("${session.durationMinutes.roundToInt()} min")
            session.avgHeartRate?.let { parts.add("$it lpm") }
            session.caloriesBurned?.takeIf { it > 0 }?.let { parts.add("$it kcal") }

            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = WhoopColors.OnSurfaceSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutSessionDetailSheet(
    session: WorkoutSessionEntity,
    onDismiss: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()).withZone(zone) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE d MMM", Locale("es", "ES")).withZone(zone) }
    val cleanTitle = WorkoutNameFormatter.cleanDisplayName(session.name, session.type)
    val categoryLabel = WorkoutNameFormatter.defaultLabel(session.type)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WhoopColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = WhoopColors.OnSurface
                    )
                    Text(
                        text = "${dateFmt.format(session.startTime).replaceFirstChar { it.uppercase() }} · ${timeFmt.format(session.startTime)} → ${timeFmt.format(session.endTime)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }
                LoadStatusPill(label = categoryLabel, accent = WhoopColors.Strain)
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SessionStatCol("Duración", SleepDebtCalculator.formatDurationMinutes(session.durationMinutes.roundToInt()), WhoopColors.OnSurface)
                session.avgHeartRate?.let {
                    SessionStatCol("FC media", "$it lpm", WhoopColors.HeartRate)
                }
                session.maxHeartRate?.let {
                    SessionStatCol("FC máx", "$it lpm", WhoopColors.Warning)
                }
                session.caloriesBurned?.takeIf { it > 0 }?.let {
                    SessionStatCol("Calorías", "$it kcal", WhoopColors.Strain)
                }
            }

            if (session.rpe > 0 || !session.notes.isNullOrBlank()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (session.rpe > 0) {
                        Text(
                            text = "Esfuerzo percibido (RPE): ${session.rpe}/10",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = WhoopColors.OnSurfaceSecondary
                        )
                    }
                    if (!session.notes.isNullOrBlank()) {
                        Text(
                            text = session.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = WhoopColors.OnSurface
                        )
                    }
                }
            }

            if (cleanTitle != session.name) {
                Text(
                    text = "Registro original: ${session.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WhoopColors.OnSurfaceTertiary
                )
            }
        }
    }
}

@Composable
private fun SessionStatCol(
    label: String,
    value: String,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

private fun formatSmartDate(instant: Instant): String {
    val zone = ZoneId.systemDefault()
    val date = instant.atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val timeStr = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()).withZone(zone).format(instant)
    return when (date) {
        today -> "Hoy $timeStr"
        today.minusDays(1) -> "Ayer $timeStr"
        else -> DateTimeFormatter.ofPattern("d MMM", Locale("es", "ES")).format(date)
    }
}

@Preview(backgroundColor = 0xFF0A0B0D, showBackground = true)
@Composable
private fun WorkoutScreenPreview() {
    SaludPersonalTheme {
        WorkoutScreen(todaySteps = 6420, todayDistanceMeters = 4500)
    }
}
