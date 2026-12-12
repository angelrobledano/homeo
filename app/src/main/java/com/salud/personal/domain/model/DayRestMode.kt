package com.salud.personal.domain.model

/**
 * Modo fisiológico del día elegido por el usuario (estilo Gentler Streak / Oura).
 * Permite proteger el descanso pausando objetivos de esfuerzo en días de recuperación o malestar.
 */
enum class DayRestMode(val storageKey: String) {
    NORMAL("NORMAL"),
    REST_DAY("REST_DAY"),
    ILLNESS("ILLNESS");

    val isRestProtected: Boolean
        get() = this != NORMAL

    companion object {
        fun fromStorageKey(value: String?): DayRestMode =
            entries.firstOrNull { it.storageKey == value } ?: NORMAL
    }
}
