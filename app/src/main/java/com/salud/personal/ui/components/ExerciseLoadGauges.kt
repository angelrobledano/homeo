package com.salud.personal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.salud.personal.domain.strain.StrainStatus
import com.salud.personal.domain.strain.StrainTargetRange
import com.salud.personal.domain.training.TrainingLoadCalculator
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.theme.WhoopColors
import java.util.Locale

fun dailyLoadBadge(status: StrainStatus, isRestProtected: Boolean): Pair<String, Color> {
    if (isRestProtected) return "Pausada" to WhoopColors.OnSurfaceSecondary
    return when (status) {
        StrainStatus.BELOW_TARGET -> "Por debajo" to WhoopColors.Strain
        StrainStatus.OPTIMAL -> "En rango ✓" to WhoopColors.RecoveryHigh
        StrainStatus.OVER_STRAIN -> "Te pasas" to WhoopColors.Error
    }
}

fun weeklyLoadBadge(status: TrainingLoadCalculator.RelativeLoadStatus?): Pair<String, Color> {
    return when (status) {
        TrainingLoadCalculator.RelativeLoadStatus.CALIBRATING, null -> "Calibrando" to WhoopColors.OnSurfaceSecondary
        TrainingLoadCalculator.RelativeLoadStatus.RECOVERY -> "Por debajo" to WhoopColors.Strain
        TrainingLoadCalculator.RelativeLoadStatus.OPTIMAL -> "Zona segura ✓" to WhoopColors.RecoveryHigh
        TrainingLoadCalculator.RelativeLoadStatus.HIGH -> "Cuidado" to WhoopColors.Warning
        TrainingLoadCalculator.RelativeLoadStatus.EXTREME -> "Sobrecarga" to WhoopColors.Error
    }
}

/**
 * Barra visual de carga diaria [0..21] dividida en 3 zonas:
 * Por debajo (azul) | En rango (verde) | Exceso (rojo).
 */
@Composable
fun DailyLoadZoneBar(
    currentStrain: Double,
    minTarget: Double,
    maxTarget: Double,
    modifier: Modifier = Modifier
) {
    val maxScale = 21f
    val underColor = WhoopColors.Strain.copy(alpha = 0.35f)
    val optimalColor = WhoopColors.RecoveryHigh.copy(alpha = 0.85f)
    val overColor = WhoopColors.Error.copy(alpha = 0.70f)
    val surfaceColor = WhoopColors.Surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 6.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val width = size.width
        if (width <= 0f) return@Canvas

        val minX = ((minTarget.toFloat() / maxScale).coerceIn(0f, 1f)) * width
        val maxX = ((maxTarget.toFloat() / maxScale).coerceIn(0f, 1f)) * width

        val clip = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = barTop,
                    right = width,
                    bottom = barTop + barHeight,
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )
            )
        }
        clipPath(clip) {
            drawRect(color = underColor, topLeft = Offset(0f, barTop), size = Size(minX, barHeight))
            drawRect(
                color = optimalColor,
                topLeft = Offset(minX, barTop),
                size = Size((maxX - minX).coerceAtLeast(0f), barHeight)
            )
            drawRect(
                color = overColor,
                topLeft = Offset(maxX, barTop),
                size = Size((width - maxX).coerceAtLeast(0f), barHeight)
            )
        }

        val dotRadius = 5.dp.toPx()
        val markerX = ((currentStrain.toFloat() / maxScale).coerceIn(0f, 1f)) * width
        val clampedX = markerX.coerceIn(dotRadius, (width - dotRadius).coerceAtLeast(dotRadius))
        val center = Offset(clampedX, size.height / 2f)

        drawCircle(color = surfaceColor, radius = dotRadius + 1.5.dp.toPx(), center = center)
        drawCircle(color = Color.White, radius = dotRadius, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = dotRadius + 1.5.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Barra visual de carga semanal ACWR [0.0..1.8] dividida en 4 zonas:
 * <0.8 Por debajo | 0.8..1.3 Zona segura | 1.3..1.5 Cuidado | >1.5 Sobrecarga.
 */
@Composable
fun WeeklyLoadZoneBar(
    ratio: Double,
    modifier: Modifier = Modifier
) {
    val maxScale = 1.8f
    val underColor = WhoopColors.Strain.copy(alpha = 0.40f)
    val safeColor = WhoopColors.RecoveryHigh.copy(alpha = 0.85f)
    val cautionColor = WhoopColors.Warning.copy(alpha = 0.80f)
    val overloadColor = WhoopColors.Error.copy(alpha = 0.80f)
    val surfaceColor = WhoopColors.Surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = 6.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val width = size.width
        if (width <= 0f) return@Canvas

        val x08 = (0.8f / maxScale) * width
        val x13 = (1.3f / maxScale) * width
        val x15 = (1.5f / maxScale) * width

        val clip = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = barTop,
                    right = width,
                    bottom = barTop + barHeight,
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )
            )
        }
        clipPath(clip) {
            drawRect(color = underColor, topLeft = Offset(0f, barTop), size = Size(x08, barHeight))
            drawRect(color = safeColor, topLeft = Offset(x08, barTop), size = Size(x13 - x08, barHeight))
            drawRect(color = cautionColor, topLeft = Offset(x13, barTop), size = Size(x15 - x13, barHeight))
            drawRect(color = overloadColor, topLeft = Offset(x15, barTop), size = Size(width - x15, barHeight))
        }

        val dotRadius = 5.dp.toPx()
        val markerX = ((ratio.toFloat() / maxScale).coerceIn(0f, 1f)) * width
        val clampedX = markerX.coerceIn(dotRadius, (width - dotRadius).coerceAtLeast(dotRadius))
        val center = Offset(clampedX, size.height / 2f)

        drawCircle(color = surfaceColor, radius = dotRadius + 1.5.dp.toPx(), center = center)
        drawCircle(color = Color.White, radius = dotRadius, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = dotRadius + 1.5.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
fun LoadStatusPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Tarjeta compacta de balance de carga para "Hoy":
 * muestra de un vistazo sin párrafos si hoy y esta semana estás por debajo, en rango o pasándote.
 */
@Composable
fun ExerciseLoadBalanceCard(
    currentDayStrain: Double,
    dayTarget: StrainTargetRange,
    dayStatus: StrainStatus,
    isRestProtected: Boolean,
    weeklyAssessment: TrainingLoadCalculator.RelativeLoadAssessment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dailyLabel, dailyColor) = dailyLoadBadge(dayStatus, isRestProtected)
    val (weeklyLabel, weeklyColor) = weeklyLoadBadge(weeklyAssessment.status)
    val isCalibrated = weeklyAssessment.status != TrainingLoadCalculator.RelativeLoadStatus.CALIBRATING

    CalmCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Carga de ejercicio",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurfaceSecondary
                )
                Text(
                    text = "→",
                    style = MaterialTheme.typography.labelMedium,
                    color = WhoopColors.OnSurfaceTertiary
                )
            }

            // Fila 1: Hoy
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Hoy",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = WhoopColors.OnSurface
                        )
                        LoadStatusPill(label = dailyLabel, accent = dailyColor)
                    }
                    Text(
                        text = if (isRestProtected) {
                            "Modo descanso"
                        } else {
                            String.format(
                                Locale.US,
                                "%.1f / %.0f–%.0f",
                                currentDayStrain,
                                dayTarget.minStrain,
                                dayTarget.maxStrain
                            )
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }
                if (!isRestProtected) {
                    DailyLoadZoneBar(
                        currentStrain = currentDayStrain,
                        minTarget = dayTarget.minStrain,
                        maxTarget = dayTarget.maxStrain
                    )
                }
            }

            HorizontalDivider(color = WhoopColors.Outline.copy(alpha = 0.45f))

            // Fila 2: Semana
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Semana",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = WhoopColors.OnSurface
                        )
                        LoadStatusPill(label = weeklyLabel, accent = weeklyColor)
                    }
                    Text(
                        text = if (isCalibrated) {
                            TrainingLoadCalculator.formatRelativeDeltaPercent(weeklyAssessment.ratio)
                        } else {
                            "${weeklyAssessment.historyDays}/14d"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = WhoopColors.OnSurfaceSecondary
                    )
                }
                if (isCalibrated) {
                    WeeklyLoadZoneBar(ratio = weeklyAssessment.ratio)
                }
            }
        }
    }
}
