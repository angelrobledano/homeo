package com.salud.personal.ui.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.salud.personal.data.local.dao.DailyActivityDao
import com.salud.personal.data.local.dao.DailyCheckInDao
import com.salud.personal.data.local.dao.HeartRateDao
import com.salud.personal.data.local.dao.NightlyVitalsDao
import com.salud.personal.data.local.dao.SleepSessionDao
import com.salud.personal.data.local.dao.WorkoutDao
import com.salud.personal.data.local.entity.DailyCheckInEntity
import com.salud.personal.data.local.entity.NightlyVitalsEntity
import com.salud.personal.data.local.entity.SleepSessionEntity
import com.salud.personal.data.repository.WeightRepository
import com.salud.personal.domain.coach.UserHealthSnapshot
import com.salud.personal.domain.habits.HabitCorrelationCalculator
import com.salud.personal.domain.model.DayRestMode
import com.salud.personal.domain.recovery.RecoveryCalculator
import com.salud.personal.domain.sleep.SleepDebtCalculator
import com.salud.personal.domain.strain.StrainTargetCalculator
import com.salud.personal.domain.trends.TrendsCalculator
import com.salud.personal.domain.vitals.NocturnalHeartRateAnalyzer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

class CoachViewModel(
    dailyActivityDao: DailyActivityDao,
    workoutDao: WorkoutDao,
    heartRateDao: HeartRateDao,
    weightRepository: WeightRepository,
    dailyCheckInDao: DailyCheckInDao? = null,
    sleepSessionDao: SleepSessionDao? = null,
    nightlyVitalsDao: NightlyVitalsDao? = null
) : ViewModel() {

    private val sevenDaysAgo: Instant
        get() = Instant.now().minus(7, ChronoUnit.DAYS)

    private val twentyEightDaysAgo: Instant
        get() = Instant.now().minus(28, ChronoUnit.DAYS)

    private data class RecoveryInputs(
        val checkIn: DailyCheckInEntity?,
        val sleepSession: SleepSessionEntity?,
        val recentSleeps: List<SleepSessionEntity>,
        val allCheckIns: List<DailyCheckInEntity> = emptyList(),
        val allSleeps: List<SleepSessionEntity> = emptyList()
    )

    private val recoveryInputsFlow: Flow<RecoveryInputs> = combine(
        dailyCheckInDao?.observeCheckInForDate(LocalDate.now()) ?: flowOf(null),
        sleepSessionDao?.observeSleepForDate(LocalDate.now()) ?: flowOf(null),
        sleepSessionDao?.getRecentSleep(7) ?: flowOf(emptyList()),
        dailyCheckInDao?.getAllCheckIns() ?: flowOf(emptyList()),
        sleepSessionDao?.getAllSleep() ?: flowOf(emptyList())
    ) { checkIn, sleep, recentSleeps, allCheckIns, allSleeps ->
        RecoveryInputs(checkIn, sleep, recentSleeps, allCheckIns, allSleeps)
    }

    private val vitalsFlow: Flow<List<NightlyVitalsEntity>> =
        nightlyVitalsDao?.observeRecent(30) ?: flowOf(emptyList())

    val snapshot: StateFlow<UserHealthSnapshot> = combine(
        dailyActivityDao.getRecentActivities(1),
        workoutDao.getWorkoutsSince(twentyEightDaysAgo),
        heartRateDao.getAllSamples(),
        weightRepository.allMeasurements,
        recoveryInputsFlow,
        vitalsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val activities = values[0] as List<com.salud.personal.data.local.entity.DailyActivityEntity>
        @Suppress("UNCHECKED_CAST")
        val workouts28d = values[1] as List<com.salud.personal.data.local.entity.WorkoutSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val allHrSamples = values[2] as List<com.salud.personal.data.local.entity.HeartRateSampleEntity>
        @Suppress("UNCHECKED_CAST")
        val weights = values[3] as List<com.salud.personal.domain.model.WeightMeasurement>
        val recoveryInputs = values[4] as RecoveryInputs
        @Suppress("UNCHECKED_CAST")
        val allVitals = values[5] as List<NightlyVitalsEntity>

        val checkIn = recoveryInputs.checkIn
        val sleepSession = recoveryInputs.sleepSession
        val today = LocalDate.now()
        val todayVitals = allVitals.firstOrNull { it.date == today } ?: allVitals.firstOrNull()
        val steps = activities.firstOrNull()?.steps ?: 0
        val workouts7d = workouts28d.filter { it.startTime >= sevenDaysAgo }
        val trimp7d = workouts7d.sumOf { (it.trimp ?: 0.0) }
        val trimp28d = workouts28d.sumOf { (it.trimp ?: 0.0) }
        val lastWorkout = workouts28d.maxByOrNull { it.startTime }

        val zoneId = ZoneId.systemDefault()
        val todayWorkouts = workouts28d.filter { it.startTime.atZone(zoneId).toLocalDate() == today }
        val todayTrimp = todayWorkouts.sumOf { it.trimp ?: 0.0 }
        val currentDayStrain = StrainTargetCalculator.calculateDayStrain(steps, todayTrimp)

        val earliestWorkout = workouts28d.minByOrNull { it.startTime }
        val daysSpan = earliestWorkout?.let {
            Duration.between(it.startTime, Instant.now()).toDays().toInt().coerceIn(1, 28)
        } ?: 0
        val acwrResult = TrendsCalculator.calculateAcwr(
            acuteLoadSum = trimp7d,
            chronicLoadSum = trimp28d,
            historyDaysAvailable = daysSpan
        )

        // FC en reposo nocturna real:
        // 1) RestingHeartRateRecord de Health Connect, 2) percentil 10 nocturno durante sueño, 3) check-in matutino.
        // Nunca contaminar con pulso diurno ni comparar contra un 50 fijo.
        val nocturnalHrAnalysis = if (sleepSession != null && allHrSamples.isNotEmpty()) {
            NocturnalHeartRateAnalyzer.analyze(sleepSession.startTime, sleepSession.endTime, allHrSamples)
        } else null

        val rhr = todayVitals?.restingHeartRateBpm
            ?: nocturnalHrAnalysis?.nocturnalRhrBpm
            ?: checkIn?.restingHeartRate

        val rhrHistory = (allVitals.mapNotNull { it.restingHeartRateBpm } +
            recoveryInputs.allCheckIns.mapNotNull { it.restingHeartRate })
            .filter { it in 35..120 }

        val baselineRhr = when {
            rhrHistory.size >= 3 -> rhrHistory.average().roundToInt()
            rhr != null -> rhr
            else -> null
        }

        val weightDelta = if (weights.size >= 2) {
            val latest = weights.first().weightKg
            val oldest = weights.last().weightKg
            kotlin.math.round((latest - oldest) * 10.0) / 10.0
        } else null

        val actualSleepHours = sleepSession?.totalSleepMinutes?.let {
            kotlin.math.round((it / 60.0) * 10.0) / 10.0
        } ?: checkIn?.sleepHours ?: 7.5

        val clampedRecovery = if (checkIn != null && checkIn.calculatedRecoveryScore != null) {
            checkIn.calculatedRecoveryScore
        } else if (checkIn != null) {
            RecoveryCalculator.calculateRecovery(
                currentRhr = rhr ?: 55,
                baselineRhr = baselineRhr ?: (rhr ?: 55),
                sleepHours = actualSleepHours,
                subjectiveRating = checkIn.readinessRating
            ).score
        } else {
            var recovery = 78
            if (rhr != null && baselineRhr != null) {
                val diff = rhr - baselineRhr
                if (diff <= 0) recovery += 6
                else if (diff > 4) recovery -= (diff * 2).coerceAtMost(16)
            }
            if (actualSleepHours < 6.0) {
                recovery -= 12
            } else if (actualSleepHours >= 8.0) {
                recovery += 5
            }
            if (acwrResult.riskCategory == TrendsCalculator.AcwrRiskCategory.VERY_HIGH_RISK) {
                recovery -= 10
            }
            recovery.coerceIn(20, 98)
        }

        val strainTarget = StrainTargetCalculator.calculateTarget(clampedRecovery)
        val debtResult = SleepDebtCalculator.calculate7DayDebt(
            recentSleeps = recoveryInputs.recentSleeps,
            baselineNeedHours = 7.75,
            recentTrimp = trimp7d / 7.0
        )
        val sleepNeed = debtResult.adjustedBedtimeNeedHours
        val sleepDebt = debtResult.totalDebtMinutes / 60.0

        val totalNeedMinutes = (sleepNeed * 60).toInt()
        val wakeHour = 7
        val wakeMinute = 30
        val totalBedMinutes = (wakeHour * 60 + wakeMinute) - totalNeedMinutes
        val normalizedBedMinutes = if (totalBedMinutes < 0) totalBedMinutes + 24 * 60 else totalBedMinutes
        val bedHour = normalizedBedMinutes / 60
        val bedMin = normalizedBedMinutes % 60
        val bedtimeFormatted = String.format(java.util.Locale.US, "%02d:%02d", bedHour, bedMin)

        val rpe = when {
            clampedRecovery >= 67 -> 8
            clampedRecovery >= 34 -> 6
            else -> 4
        }

        val habitInsights = HabitCorrelationCalculator.computeInsights(
            checkIns = recoveryInputs.allCheckIns,
            sleepSessions = recoveryInputs.allSleeps
        )

        UserHealthSnapshot(
            stepsToday = steps,
            stepGoal = 10_000,
            recoveryScore = clampedRecovery,
            restingHeartRate = rhr,
            baselineRestingHeartRate = baselineRhr,
            sleepHours = actualSleepHours,
            recent7DaysTrimp = trimp7d,
            lastWorkoutType = lastWorkout?.name ?: lastWorkout?.type?.name,
            weightTrendKgDelta = weightDelta,
            sleepNeedHours = sleepNeed,
            sleepDebtHours = sleepDebt,
            currentDayStrain = currentDayStrain,
            targetStrainMin = strainTarget.minStrain,
            targetStrainMax = strainTarget.maxStrain,
            acwrRatio = acwrResult.ratio,
            isAcwrCalibrated = acwrResult.riskCategory != TrendsCalculator.AcwrRiskCategory.INSUFFICIENT_DATA,
            rpeRecommendation = rpe,
            targetBedtime = bedtimeFormatted,
            caffeineCutoffTime = "16:00",
            dinnerCutoffTime = "21:00",
            habitInsights = habitInsights,
            dayRestMode = DayRestMode.fromStorageKey(checkIn?.restMode),
            hrvRmssdMs = todayVitals?.hrvRmssdMs,
            spo2AvgPct = todayVitals?.spo2AvgPct,
            respiratoryRateRpm = todayVitals?.respiratoryRateRpm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserHealthSnapshot(
            stepsToday = 0,
            stepGoal = 10_000,
            recoveryScore = 75,
            restingHeartRate = null,
            sleepHours = 7.5,
            recent7DaysTrimp = 0.0,
            lastWorkoutType = null,
            weightTrendKgDelta = null
        )
    )
}

class CoachViewModelFactory(
    private val dailyActivityDao: DailyActivityDao,
    private val workoutDao: WorkoutDao,
    private val heartRateDao: HeartRateDao,
    private val weightRepository: WeightRepository,
    private val dailyCheckInDao: DailyCheckInDao? = null,
    private val sleepSessionDao: SleepSessionDao? = null,
    private val nightlyVitalsDao: NightlyVitalsDao? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CoachViewModel(
            dailyActivityDao,
            workoutDao,
            heartRateDao,
            weightRepository,
            dailyCheckInDao,
            sleepSessionDao,
            nightlyVitalsDao
        ) as T
    }
}
