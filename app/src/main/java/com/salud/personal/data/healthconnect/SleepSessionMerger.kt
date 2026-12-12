package com.salud.personal.data.healthconnect

import com.salud.personal.data.local.entity.SleepSessionEntity

/**
 * Fusiona sesiones de sueño del mismo día separando sueño principal (>=180 min) de siestas (<180 min).
 * Protege contra el bug donde una siesta vespertina sobrescribe la noche completa en Room.
 */
object SleepSessionMerger {

    const val MAIN_SLEEP_MIN_MINUTES = 180
    const val MIN_VALID_SEGMENT_MINUTES = 15

    fun mergeForDate(
        existing: SleepSessionEntity?,
        candidates: List<SleepSessionEntity>
    ): SleepSessionEntity? {
        val valid = candidates
            .filter { it.totalSleepMinutes >= MIN_VALID_SEGMENT_MINUTES }
            .sortedByDescending { it.totalSleepMinutes }

        val longest = valid.firstOrNull() ?: return existing
        val extraNapsFromBatch = valid.drop(1)
            .filter { it.totalSleepMinutes < MAIN_SLEEP_MIN_MINUTES }
            .sumOf { it.totalSleepMinutes }

        if (existing != null && existing.totalSleepMinutes >= MAIN_SLEEP_MIN_MINUTES && longest.totalSleepMinutes < MAIN_SLEEP_MIN_MINUTES) {
            val combinedNaps = maxOf(existing.napMinutes, longest.totalSleepMinutes + extraNapsFromBatch)
            return existing.copy(napMinutes = combinedNaps)
        }

        if (existing != null && existing.totalSleepMinutes > longest.totalSleepMinutes && existing.stagesJson != null) {
            val combinedNaps = maxOf(existing.napMinutes, extraNapsFromBatch)
            return existing.copy(napMinutes = combinedNaps)
        }

        val combinedNaps = maxOf(existing?.napMinutes ?: 0, extraNapsFromBatch)
        return longest.copy(napMinutes = combinedNaps)
    }
}
