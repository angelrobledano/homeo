package com.salud.personal.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta de colores premium deportiva inspirada en WHOOP.
 * Fondo profundo negro, acentos funcionales de alto contraste.
 */
object WhoopColors {
    // Backgrounds
    val Background = Color(0xFF0A0B0D)
    val Surface = Color(0xFF12151C)
    val SurfaceElevated = Color(0xFF1B1F29)
    val SurfaceBright = Color(0xFF242936)

    // On-surface (WCAG AA Compliant contrast against Background #0A0B0D)
    val OnSurface = Color(0xFFF0F2F5)
    val OnSurfaceSecondary = Color(0xFFA2A8B4)
    val OnSurfaceTertiary = Color(0xFF8B929E)

    // Activity / Strain (calm sky blue instead of electric neon cyan)
    val Strain = Color(0xFF38BDF8)
    val StrainDim = Color(0xFF0284C7)
    val StrainTrack = Color(0xFF182633)

    // Recovery / Homeostasis (organic emerald/sage, warm amber, soft coral)
    val RecoveryHigh = Color(0xFF34D399)     // Verde salvia/esmeralda >=67%
    val RecoveryMedium = Color(0xFFFBBF24)   // Ámbar cálido 34-66%
    val RecoveryLow = Color(0xFFF87171)      // Coral suave <34%

    // Sleep / Rest (serene indigo & soft lavender)
    val Sleep = Color(0xFF818CF8)
    val SleepDim = Color(0xFF4338CA)
    val SleepTrack = Color(0xFF19192D)

    // Sleep Stages
    val SleepDeep = Color(0xFF4F46E5)
    val SleepRem = Color(0xFFA78BFA)
    val SleepLight = Color(0xFF38BDF8)
    val SleepAwake = Color(0xFFFBBF24)

    // Cardiovascular Zones
    val Zone1Recovery = Color(0xFF38BDF8)
    val Zone2Aerobic = Color(0xFF34D399)
    val Zone3Tempo = Color(0xFFFBBF24)
    val Zone4Threshold = Color(0xFFFB923C)
    val Zone5Peak = Color(0xFFF87171)

    // Functional
    val Error = Color(0xFFF87171)
    val ErrorContainer = Color(0xFF3B191B)
    val Warning = Color(0xFFFBBF24)
    val Success = Color(0xFF34D399)
    val Outline = Color(0xFF282D38)
    val OutlineVariant = Color(0xFF1D212B)

    // Weight / Peso
    val Weight = Color(0xFF42A5F5)
    val WeightDim = Color(0xFF245B8A)

    // Heart Rate
    val HeartRate = Color(0xFFEF5350)
    val HeartRateDim = Color(0xFF8B2E2D)

    // Glass & Ambient Effects
    val GlassHighlight = Color(0x44FFFFFF)
    val GlassBorderMid = Color(0x1A27272A)
    val GlassBorderDark = Color(0x0D000000)
    val GlassSurfaceTop = Color(0xF0181A20)
    val GlassSurfaceBottom = Color(0xF80E0F12)
    val SpotlightBorderTop = Color(0xFF3F3F46)
    val SpotlightBorderMid = Color(0xFF27272A)
    val SpotlightBorderBottom = Color(0xFF1E1F23)
    val SpotlightBorderDark = Color(0xFF18181B)
    val SpotlightSurfaceTop = Color(0xFF18191D)

    /**
     * Devuelve el color de recuperación según el porcentaje (0-100).
     */
    fun recoveryColor(percentage: Int): Color = when {
        percentage >= 67 -> RecoveryHigh
        percentage >= 34 -> RecoveryMedium
        else -> RecoveryLow
    }
}
