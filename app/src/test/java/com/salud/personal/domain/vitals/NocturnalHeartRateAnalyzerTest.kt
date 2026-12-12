package com.salud.personal.domain.vitals

import com.salud.personal.data.local.entity.HeartRateSampleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NocturnalHeartRateAnalyzerTest {

    private val sleepStart = Instant.parse("2026-12-10T23:00:00Z")
    private val sleepEnd = Instant.parse("2026-12-11T07:00:00Z") // 8h = 28800s

    @Test
    fun analyze_insufficientSamples_returnsNull() {
        val samples = listOf(
            HeartRateSampleEntity(timestamp = sleepStart.plusSeconds(600).toEpochMilli(), bpm = 54, sourceDevice = "Zepp"),
            HeartRateSampleEntity(timestamp = sleepStart.plusSeconds(1200).toEpochMilli(), bpm = 52, sourceDevice = "Zepp")
        )
        assertNull(NocturnalHeartRateAnalyzer.analyze(sleepStart, sleepEnd, samples))
    }

    @Test
    fun analyze_ignoresDaytimeSamplesAndDetectsHammockPattern() {
        val samples = mutableListOf<HeartRateSampleEntity>()
        // Daytime spike outside sleep window (should be ignored!)
        samples.add(HeartRateSampleEntity(timestamp = sleepStart.minusSeconds(3600).toEpochMilli(), bpm = 125, sourceDevice = "Zepp"))
        samples.add(HeartRateSampleEntity(timestamp = sleepEnd.plusSeconds(3600).toEpochMilli(), bpm = 98, sourceDevice = "Zepp"))

        // Early recovery "hammock" shape: drops quickly by 02:00 (37.5% of night), rises gently toward 07:00
        val bpms = listOf(64, 58, 53, 50, 49, 48, 49, 51, 53, 55, 57, 60)
        bpms.forEachIndexed { idx, bpm ->
            val t = sleepStart.plusSeconds(((idx + 0.5) * (28800.0 / bpms.size)).toLong())
            samples.add(HeartRateSampleEntity(timestamp = t.toEpochMilli(), bpm = bpm, sourceDevice = "Zepp"))
        }

        val result = NocturnalHeartRateAnalyzer.analyze(
            sleepStart = sleepStart,
            sleepEnd = sleepEnd,
            samples = samples,
            daytimeAvgBpm = 72.0
        )

        assertNotNull(result)
        result!!
        assertEquals(48, result.lowestBpm)
        assertTrue(result.nocturnalRhrBpm in 48..51)
        assertEquals(NocturnalHrPattern.HAMMOCK_EARLY, result.pattern)
        assertNotNull(result.dippingPct)
        assertTrue(result.dippingPct!! > 20.0)
        assertEquals(12, result.curvePoints.size)
    }

    @Test
    fun analyze_lateNadir_detectsSlopeLatePattern() {
        // Simulates late dinner / alcohol: HR stays high early and hits lowest point at the very end (85%+)
        val bpms = listOf(72, 70, 68, 66, 65, 63, 61, 59, 57, 54, 51, 53)
        val samples = bpms.mapIndexed { idx, bpm ->
            val t = sleepStart.plusSeconds(((idx + 0.5) * (28800.0 / bpms.size)).toLong())
            HeartRateSampleEntity(timestamp = t.toEpochMilli(), bpm = bpm, sourceDevice = "Zepp")
        }

        val result = NocturnalHeartRateAnalyzer.analyze(sleepStart, sleepEnd, samples)
        assertNotNull(result)
        assertEquals(NocturnalHrPattern.SLOPE_LATE, result!!.pattern)
        assertEquals(51, result.lowestBpm)
    }
}
