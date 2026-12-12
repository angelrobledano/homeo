package com.salud.personal.domain.training

import com.salud.personal.data.local.entity.WorkoutType

/**
 * Limpia nombres redundantes importados de apps compañeras (p. ej. "Caminata Zepp" -> "Caminata")
 * manteniendo la trazabilidad del dato original en BD.
 */
object WorkoutNameFormatter {

    private val redundantSuffixRegex = Regex(
        """(?i)\s*(?:[-–(]\s*)?(?:zepp|amazfit|health\s*connect)\s*\)?\s*$"""
    )

    fun defaultLabel(type: WorkoutType): String = when (type) {
        WorkoutType.WALK -> "Caminata"
        WorkoutType.STRENGTH -> "Fuerza"
        WorkoutType.ENDURANCE_CARDIO -> "Cardio"
        WorkoutType.CROSSFIT_WOD -> "Entrenamiento funcional"
        WorkoutType.RECOVERY -> "Recuperación"
    }

    fun cleanDisplayName(rawName: String, type: WorkoutType): String {
        val cleaned = rawName.trim()
            .replace(redundantSuffixRegex, "")
            .trim()
        return cleaned.ifBlank { defaultLabel(type) }
    }
}
