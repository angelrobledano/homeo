package com.salud.personal.domain.sleep

import com.salud.personal.data.local.entity.SleepSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class CircadianRegularityCalculatorTest {

    private val zone = ZoneId.of("Europe/Madrid")

    private fun sleepNight(
        bedDate: LocalDate,
        bedTime: LocalTime,
        wakeDate: LocalDate,
        wakeTime: LocalTime,
        totalMinutes: Int = 460
    ): SleepSessionEntity {
        val start = LocalDateTime.of(bedDate, bedTime).atZone(zone).toInstant()
        val end = LocalDateTime.of(wakeDate, wakeTime).atZone(zone).toInstant()
        return SleepSessionEntity(
            date = wakeDate,
            startTime = start,
            endTime = end,
            deepSleepMinutes = 90,
            lightSleepMinutes = 270,
            remSleepMinutes = 100,
            awakeMinutes = 15,
            totalSleepMinutes = totalMinutes,
            sleepEfficiencyScore = 92
        )
    }

    @Test
    fun calculate_lessThanThreeNights_returnsInsufficientData() {
        val d = LocalDate.of(2026, 12, 10)
        val result = CircadianRegularityCalculator.calculate(
            sessions = listOf(
                sleepNight(d.minusDays(1), LocalTime.of(23, 0), d, LocalTime.of(7, 0))
            ),
            zoneId = zone
        )
        assertEquals(RegularityTier.INSUFFICIENT_DATA, result.tier)
    }

    @Test
    fun calculate_crossingMidnightRegularSchedule_hasHighScoreAndLowDrift() {
        val base = LocalDate.of(2026, 12, 1)
        // Alternating 23:50 and 00:10 bedtime (only 20 min spread across midnight!), waking at 07:30
        val nights = listOf(
            sleepNight(base, LocalTime.of(23, 50), base.plusDays(1), LocalTime.of(7, 30)),
            sleepNight(base.plusDays(2), LocalTime.of(0, 10), base.plusDays(2), LocalTime.of(7, 35)),
            sleepNight(base.plusDays(2), LocalTime.of(23, 55), base.plusDays(3), LocalTime.of(7, 25)),
            sleepNight(base.plusDays(4), LocalTime.of(0, 5), base.plusDays(4), LocalTime.of(7, 30)),
            sleepNight(base.plusDays(4), LocalTime.of(23, 58), base.plusDays(5), LocalTime.of(7, 28))
        )

        val result = CircadianRegularityCalculator.calculate(nights, zoneId = zone)
        assertEquals(RegularityTier.VERY_REGULAR, result.tier)
        assertTrue("Expected drift <= 20 min, got ${result.combinedDriftMin}", result.combinedDriftMin <= 20)
        assertTrue("Expected score >= 80, got ${result.regularityScore}", result.regularityScore >= 80)
        assertEquals(5, result.nightsAnalyzed)
    }

    @Test
    fun calculate_socialJetlagSchedule_reportsIrregularAndIgnoresShortNaps() {
        val base = LocalDate.of(2026, 12, 1)
        val nights = listOf(
            sleepNight(base, LocalTime.of(22, 30), base.plusDays(1), LocalTime.of(6, 30)),
            sleepNight(base.plusDays(1), LocalTime.of(23, 0), base.plusDays(2), LocalTime.of(6, 45)),
            sleepNight(base.plusDays(3), LocalTime.of(2, 30), base.plusDays(3), LocalTime.of(10, 30)),
            sleepNight(base.plusDays(4), LocalTime.of(2, 0), base.plusDays(4), LocalTime.of(10, 0)),
            // Nap (<180m) should be ignored
            sleepNight(base.plusDays(4), LocalTime.of(15, 0), base.plusDays(4), LocalTime.of(15, 45), totalMinutes = 45)
        )

        val result = CircadianRegularityCalculator.calculate(nights, zoneId = zone)
        assertEquals(RegularityTier.IRREGULAR, result.tier)
        assertEquals(4, result.nightsAnalyzed)
        assertTrue(result.combinedDriftMin > 45)
        assertTrue(result.regularityScore < 60)
    }

    @Test
    fun calculate_ignoresLongAfternoonNapStartingBetweenNoonAnd6Pm() {
        val base = LocalDate.of(2026, 12, 1)
        val sessions = listOf(
            sleepNight(base, LocalTime.of(23, 30), base.plusDays(1), LocalTime.of(7, 30)),
            sleepNight(base.plusDays(1), LocalTime.of(23, 40), base.plusDays(2), LocalTime.of(7, 35)),
            sleepNight(base.plusDays(2), LocalTime.of(23, 35), base.plusDays(3), LocalTime.of(7, 25)),
            // Siesta larga de 3.5h iniciada a las 14:30 — no debe hundir la regularidad nocturna
            sleepNight(base.plusDays(3), LocalTime.of(14, 30), base.plusDays(3), LocalTime.of(18, 0), totalMinutes = 210)
        )

        val result = CircadianRegularityCalculator.calculate(sessions, zoneId = zone)
        assertEquals(3, result.nightsAnalyzed)
        assertEquals(RegularityTier.VERY_REGULAR, result.tier)
        assertTrue(result.regularityScore >= 90)
    }
}
