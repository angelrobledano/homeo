package com.salud.personal.domain.sleep

import com.salud.personal.data.local.entity.SleepSessionEntity
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class RegularityTier {
    INSUFFICIENT_DATA,
    VERY_REGULAR,
    MODERATE,
    IRREGULAR
}

data class NightScheduleSample(
    val date: LocalDate,
    val bedtimeMinutesFromNoon: Int,
    val wakeMinutesFromNoon: Int,
    val bedtimeFormatted: String,
    val wakeFormatted: String
)

data class CircadianRegularityResult(
    val nightsAnalyzed: Int,
    val bedtimeStdDevMin: Int,
    val wakeTimeStdDevMin: Int,
    val combinedDriftMin: Int,
    val regularityScore: Int, // 0..100
    val avgBedtimeFormatted: String,
    val avgWakeTimeFormatted: String,
    val tier: RegularityTier,
    val nightSamples: List<NightScheduleSample>
)

/**
 * Calcula la regularidad circadiana (Social Jetlag) en noches recientes.
 * Referencia horarios respecto al mediodía (12:00) para tratar de forma continua el cruce de medianoche.
 */
object CircadianRegularityCalculator {

    private const val MIN_MAIN_SLEEP_MINUTES = 180

    fun calculate(
        sessions: List<SleepSessionEntity>,
        maxNights: Int = 14,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CircadianRegularityResult {
        val validNights = sessions
            .filter { session ->
                if (session.totalSleepMinutes < MIN_MAIN_SLEEP_MINUTES || !session.endTime.isAfter(session.startTime)) {
                    return@filter false
                }
                val startZdt = session.startTime.atZone(zoneId)
                // Excluye siestas diurnas largas iniciadas entre las 12:00 y las 17:59
                val startMinutesFromNoon = minutesFromNoon(startZdt.hour, startZdt.minute)
                startMinutesFromNoon >= 360
            }
            .sortedByDescending { it.date }
            .take(maxNights)
            .sortedBy { it.date }

        if (validNights.size < 3) {
            return CircadianRegularityResult(
                nightsAnalyzed = validNights.size,
                bedtimeStdDevMin = 0,
                wakeTimeStdDevMin = 0,
                combinedDriftMin = 0,
                regularityScore = 0,
                avgBedtimeFormatted = "--:--",
                avgWakeTimeFormatted = "--:--",
                tier = RegularityTier.INSUFFICIENT_DATA,
                nightSamples = emptyList()
            )
        }

        val samples = validNights.map { session ->
            val startZdt = session.startTime.atZone(zoneId)
            val endZdt = session.endTime.atZone(zoneId)
            val bedMin = minutesFromNoon(startZdt.hour, startZdt.minute)
            val wakeMin = minutesFromNoon(endZdt.hour, endZdt.minute)
            NightScheduleSample(
                date = session.date,
                bedtimeMinutesFromNoon = bedMin,
                wakeMinutesFromNoon = wakeMin,
                bedtimeFormatted = String.format(Locale.US, "%02d:%02d", startZdt.hour, startZdt.minute),
                wakeFormatted = String.format(Locale.US, "%02d:%02d", endZdt.hour, endZdt.minute)
            )
        }

        val bedValues = samples.map { it.bedtimeMinutesFromNoon.toDouble() }
        val wakeValues = samples.map { it.wakeMinutesFromNoon.toDouble() }

        val bedMean = bedValues.average()
        val wakeMean = wakeValues.average()

        val bedStd = stdDev(bedValues, bedMean).roundToInt()
        val wakeStd = stdDev(wakeValues, wakeMean).roundToInt()
        val combinedDrift = ((bedStd + wakeStd) / 2.0).roundToInt()

        // 0 min drift -> 100 pts; 90+ min drift -> 10 pts
        val score = (100 - combinedDrift).coerceIn(10, 100)
        val tier = when {
            combinedDrift <= 20 -> RegularityTier.VERY_REGULAR
            combinedDrift <= 45 -> RegularityTier.MODERATE
            else -> RegularityTier.IRREGULAR
        }

        return CircadianRegularityResult(
            nightsAnalyzed = samples.size,
            bedtimeStdDevMin = bedStd,
            wakeTimeStdDevMin = wakeStd,
            combinedDriftMin = combinedDrift,
            regularityScore = score,
            avgBedtimeFormatted = formatMinutesFromNoon(bedMean.roundToInt()),
            avgWakeTimeFormatted = formatMinutesFromNoon(wakeMean.roundToInt()),
            tier = tier,
            nightSamples = samples
        )
    }

    private fun minutesFromNoon(hour: Int, minute: Int): Int {
        val total = hour * 60 + minute
        return if (hour >= 12) total - 12 * 60 else total + 12 * 60
    }

    private fun formatMinutesFromNoon(minutesFromNoon: Int): String {
        val normalized = ((minutesFromNoon + 12 * 60) % (24 * 60) + 24 * 60) % (24 * 60)
        val h = normalized / 60
        val m = normalized % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun stdDev(values: List<Double>, mean: Double): Double {
        if (values.size <= 1) return 0.0
        val variance = values.sumOf { (it - mean).pow(2) } / values.size
        return sqrt(variance)
    }
}
