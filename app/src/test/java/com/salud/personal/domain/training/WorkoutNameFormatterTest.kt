package com.salud.personal.domain.training

import com.salud.personal.data.local.entity.WorkoutType
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutNameFormatterTest {

    @Test
    fun cleanDisplayName_stripsRedundantCompanionSuffixesAndFallsBackByType() {
        assertEquals("Caminata", WorkoutNameFormatter.cleanDisplayName("Caminata Zepp", WorkoutType.WALK))
        assertEquals("Crosstraining", WorkoutNameFormatter.cleanDisplayName("Crosstraining Zepp", WorkoutType.CROSSFIT_WOD))
        assertEquals("Carrera suave", WorkoutNameFormatter.cleanDisplayName("Carrera suave (Amazfit)", WorkoutType.ENDURANCE_CARDIO))
        assertEquals("Entrenamiento funcional", WorkoutNameFormatter.cleanDisplayName("   ", WorkoutType.CROSSFIT_WOD))
    }
}
