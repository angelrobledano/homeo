package com.salud.personal.domain.vitals

import com.salud.personal.data.local.entity.HeartRateSampleEntity
import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt

enum class NocturnalHrPattern {
    HAMMOCK_EARLY, // Nadir en el primer 55% de la noche -> recuperación temprana / buena digestión
    STEADY,        // Nadir intermedio (55%..70%)
    SLOPE_LATE     // Nadir tardío (>70%) -> digestión lenta, estrés o alcohol previo
}

data class NocturnalHrPoint(
    val timestamp: Instant,
    val fractionOfNight: Double,
    val bpm: Int
)

data class NocturnalHeartRateAnalysis(
    val nocturnalRhrBpm: Int,
    val lowestBpm: Int,
    val avgSleepingBpm: Int,
    val lowestTimestamp: Instant,
    val lowestTimeOffsetFraction: Double,
    val dippingPct: Double?,
    val pattern: NocturnalHrPattern,
    val sampleCount: Int,
    val curvePoints: List<NocturnalHrPoint>
)

/**
 * Analizador fisiológico de frecuencia cardíaca nocturna durante la ventana real de sueño.
 * Evita contaminar la FC en reposo con muestras diurnas de actividad.
 */
object NocturnalHeartRateAnalyzer {

    private const val MIN_SAMPLES = 5
    private const val MAX_CURVE_BUCKETS = 24

    fun analyze(
        sleepStart: Instant,
        sleepEnd: Instant,
        samples: List<HeartRateSampleEntity>,
        daytimeAvgBpm: Double? = null
    ): NocturnalHeartRateAnalysis? {
        if (!sleepEnd.isAfter(sleepStart)) return null
        val startMs = sleepStart.toEpochMilli()
        val endMs = sleepEnd.toEpochMilli()
        val totalSeconds = Duration.between(sleepStart, sleepEnd).seconds.coerceAtLeast(1L)

        val nightSamples = samples
            .filter { it.timestamp in startMs..endMs && it.bpm in 30..160 }
            .sortedBy { it.timestamp }

        if (nightSamples.size < MIN_SAMPLES) return null

        val sortedBpms = nightSamples.map { it.bpm }.sorted()
        val p10Index = ((sortedBpms.size - 1) * 0.10).roundToInt().coerceIn(0, sortedBpms.lastIndex)
        val nocturnalRhr = sortedBpms[p10Index]
        val avgSleeping = nightSamples.map { it.bpm }.average().roundToInt()

        val minSample = nightSamples.minBy { it.bpm }
        val minInstant = Instant.ofEpochMilli(minSample.timestamp)
        val offsetSec = Duration.between(sleepStart, minInstant).seconds.coerceIn(0L, totalSeconds)
        val fraction = offsetSec.toDouble() / totalSeconds.toDouble()

        val pattern = when {
            fraction <= 0.55 -> NocturnalHrPattern.HAMMOCK_EARLY
            fraction >= 0.70 -> NocturnalHrPattern.SLOPE_LATE
            else -> NocturnalHrPattern.STEADY
        }

        val dipping = daytimeAvgBpm?.takeIf { it > 0.0 }?.let { dayAvg ->
            val pct = ((dayAvg - avgSleeping) / dayAvg) * 100.0
            kotlin.math.round(pct * 10.0) / 10.0
        }

        val curvePoints = if (nightSamples.size <= MAX_CURVE_BUCKETS) {
            nightSamples.map { s ->
                val inst = Instant.ofEpochMilli(s.timestamp)
                val frac = Duration.between(sleepStart, inst).seconds.toDouble() / totalSeconds.toDouble()
                NocturnalHrPoint(inst, frac.coerceIn(0.0, 1.0), s.bpm)
            }
        } else {
            val bucketSize = nightSamples.size.toDouble() / MAX_CURVE_BUCKETS
            (0 until MAX_CURVE_BUCKETS).mapNotNull { bucket ->
                val startIdx = (bucket * bucketSize).toInt().coerceIn(0, nightSamples.lastIndex)
                val endIdx = (((bucket + 1) * bucketSize).toInt()).coerceIn(startIdx + 1, nightSamples.size)
                val slice = nightSamples.subList(startIdx, endIdx)
                if (slice.isEmpty()) null else {
                    val mid = slice[slice.size / 2]
                    val inst = Instant.ofEpochMilli(mid.timestamp)
                    val frac = Duration.between(sleepStart, inst).seconds.toDouble() / totalSeconds.toDouble()
                    NocturnalHrPoint(inst, frac.coerceIn(0.0, 1.0), slice.map { it.bpm }.average().roundToInt())
                }
            }
        }

        return NocturnalHeartRateAnalysis(
            nocturnalRhrBpm = nocturnalRhr,
            lowestBpm = minSample.bpm,
            avgSleepingBpm = avgSleeping,
            lowestTimestamp = minInstant,
            lowestTimeOffsetFraction = fraction,
            dippingPct = dipping,
            pattern = pattern,
            sampleCount = nightSamples.size,
            curvePoints = curvePoints
        )
    }
}
