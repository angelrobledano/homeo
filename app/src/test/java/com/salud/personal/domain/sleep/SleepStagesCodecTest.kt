package com.salud.personal.domain.sleep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepStagesCodecTest {

    @Test
    fun encodeAndDecode_roundTripsChronologicalSegments() {
        val segments = listOf(
            SleepStageSegment(1700000000L, 1700001800L, SleepStage.LIGHT),
            SleepStageSegment(1700001800L, 1700004500L, SleepStage.DEEP),
            SleepStageSegment(1700004500L, 1700006300L, SleepStage.REM),
            SleepStageSegment(1700006300L, 1700006600L, SleepStage.AWAKE)
        )

        val encoded = SleepStagesCodec.encode(segments)
        val decoded = SleepStagesCodec.decode(encoded)

        assertEquals(segments, decoded)
    }

    @Test
    fun decode_nullOrEmptyOrMalformed_handlesGracefully() {
        assertTrue(SleepStagesCodec.decode(null).isEmpty())
        assertTrue(SleepStagesCodec.decode("").isEmpty())
        assertTrue(SleepStagesCodec.decode("   ").isEmpty())

        val partial = SleepStagesCodec.decode("100,200,D;bad;300,250,R;400,500,X;500,900,R")
        assertEquals(2, partial.size)
        assertEquals(SleepStage.DEEP, partial[0].stage)
        assertEquals(SleepStage.REM, partial[1].stage)
    }
}
