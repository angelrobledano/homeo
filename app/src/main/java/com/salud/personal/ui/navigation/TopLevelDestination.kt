package com.salud.personal.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Today
import androidx.compose.ui.graphics.vector.ImageVector
import com.salud.personal.R

/**
 * Destinos de la navegación principal de 4 pestañas centrada en Salud y Descanso:
 * Hoy | Descanso | Actividad | Tendencias
 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOY(
        route = "hoy",
        label = "Hoy",
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Filled.Today,
        unselectedIcon = Icons.Outlined.Today
    ),
    DESCANSO(
        route = "descanso",
        label = "Descanso",
        labelRes = R.string.nav_rest,
        selectedIcon = Icons.Filled.Bedtime,
        unselectedIcon = Icons.Outlined.Bedtime
    ),
    ENTRENAMIENTO(
        route = "entrenamiento",
        label = "Actividad",
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.AutoMirrored.Filled.DirectionsWalk,
        unselectedIcon = Icons.AutoMirrored.Outlined.DirectionsWalk
    ),
    PROGRESO(
        route = "progreso",
        label = "Tendencias",
        labelRes = R.string.nav_trends,
        selectedIcon = Icons.AutoMirrored.Filled.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart
    );

    companion object {
        fun fromRoute(route: String?): TopLevelDestination? =
            entries.find { it.route == route }
    }
}
