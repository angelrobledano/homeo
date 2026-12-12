package com.salud.personal.domain.sleep

data class SleepStageSegment(
    val startEpochSec: Long,
    val endEpochSec: Long,
    val stage: SleepStage
)

/**
 * Serializador compacto y determinista para tramos cronológicos de sueño.
 * Formato: "startEpochSec,endEpochSec,CODE;..." donde CODE in {D, R, L, A}.
 */
object SleepStagesCodec {

    fun encode(segments: List<SleepStageSegment>): String {
        if (segments.isEmpty()) return ""
        return segments
            .filter { it.endEpochSec > it.startEpochSec }
            .sortedBy { it.startEpochSec }
            .joinToString(separator = ";") { seg ->
                val code = when (seg.stage) {
                    SleepStage.DEEP -> "D"
                    SleepStage.REM -> "R"
                    SleepStage.LIGHT -> "L"
                    SleepStage.AWAKE -> "A"
                }
                "${seg.startEpochSec},${seg.endEpochSec},$code"
            }
    }

    fun decode(raw: String?): List<SleepStageSegment> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = mutableListOf<SleepStageSegment>()
        for (token in raw.split(';')) {
            val parts = token.trim().split(',')
            if (parts.size != 3) continue
            val start = parts[0].toLongOrNull() ?: continue
            val end = parts[1].toLongOrNull() ?: continue
            if (end <= start) continue
            val stage = when (parts[2]) {
                "D" -> SleepStage.DEEP
                "R" -> SleepStage.REM
                "L" -> SleepStage.LIGHT
                "A" -> SleepStage.AWAKE
                else -> continue
            }
            result.add(SleepStageSegment(start, end, stage))
        }
        return result.sortedBy { it.startEpochSec }
    }
}
