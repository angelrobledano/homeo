package com.salud.personal.ui.recovery

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salud.personal.R
import com.salud.personal.domain.model.DayRestMode
import com.salud.personal.domain.recovery.RecoveryCalculator
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.WhoopColors

/**
 * Pantalla rápida de Check-in (<5 segundos):
 * 1. Cabecera compacta con botón volver + estado estimado en vivo.
 * 2. Tipo de día (Normal / Descanso / Malestar).
 * 3. Sensaciones en botones táctiles 1–5 (sin sliders pesados).
 * 4. Hábitos de ayer en chips compactos.
 */
@Composable
fun RecoveryScreen(
    currentRhr: Int = 50,
    baselineRhr: Int = 49,
    sleepHours: Double = 7.5,
    initialEnergy: Int = 4,
    initialSleepQuality: Int = 4,
    initialSoreness: Int = 2,
    initialReadiness: Int = 4,
    initialLateMeal: Boolean = false,
    initialLateCaffeine: Boolean = false,
    initialAlcohol: Boolean = false,
    initialHighStress: Boolean = false,
    initialSupplements: Boolean = false,
    initialScreenBeforeBed: Boolean = false,
    initialRestMode: DayRestMode = DayRestMode.NORMAL,
    onSelectRestMode: (DayRestMode) -> Unit = {},
    onSaveCheckIn: (
        energy: Int,
        sleepQuality: Int,
        soreness: Int,
        readiness: Int,
        lateMeal: Boolean,
        lateCaffeine: Boolean,
        alcohol: Boolean,
        highStress: Boolean,
        supplements: Boolean,
        screenBeforeBed: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var energy by remember(initialEnergy) { mutableIntStateOf(initialEnergy.coerceIn(1, 5)) }
    var sleepQuality by remember(initialSleepQuality) { mutableIntStateOf(initialSleepQuality.coerceIn(1, 5)) }
    var soreness by remember(initialSoreness) { mutableIntStateOf(initialSoreness.coerceIn(1, 5)) }
    var readiness by remember(initialReadiness) { mutableIntStateOf(initialReadiness.coerceIn(1, 5)) }

    var lateMeal by remember(initialLateMeal) { mutableStateOf(initialLateMeal) }
    var lateCaffeine by remember(initialLateCaffeine) { mutableStateOf(initialLateCaffeine) }
    var alcohol by remember(initialAlcohol) { mutableStateOf(initialAlcohol) }
    var highStress by remember(initialHighStress) { mutableStateOf(initialHighStress) }
    var supplements by remember(initialSupplements) { mutableStateOf(initialSupplements) }
    var screenBeforeBed by remember(initialScreenBeforeBed) { mutableStateOf(initialScreenBeforeBed) }
    var selectedRestMode by remember(initialRestMode) { mutableStateOf(initialRestMode) }

    val recoveryResult = RecoveryCalculator.calculateRecovery(
        currentRhr = currentRhr,
        baselineRhr = baselineRhr,
        sleepHours = sleepHours,
        subjectiveRating = readiness
    )
    val recoveryColor = WhoopColors.recoveryColor(recoveryResult.score)
    val statusWord = when {
        selectedRestMode == DayRestMode.ILLNESS -> "Cuidado"
        selectedRestMode == DayRestMode.REST_DAY -> "Descanso"
        recoveryResult.score >= 67 -> "Óptimo"
        recoveryResult.score >= 34 -> "Moderado"
        else -> "Fatiga"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WhoopColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera limpia con retorno y píldora de recuperación en vivo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.tactilePress(scaleDown = 0.94f)
                ) {
                    Text("← Hoy", color = WhoopColors.OnSurface)
                }
            } else {
                Text(
                    text = "Check-in",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WhoopColors.OnSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = recoveryColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${recoveryResult.score}% · $statusWord",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = recoveryColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // 1. Tipo de día
        CalmCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tipo de día",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayRestMode.entries.forEach { mode ->
                        val selected = mode == selectedRestMode
                        val (label, accent) = when (mode) {
                            DayRestMode.NORMAL -> stringResource(R.string.rest_mode_normal) to WhoopColors.RecoveryHigh
                            DayRestMode.REST_DAY -> stringResource(R.string.rest_mode_rest) to WhoopColors.Sleep
                            DayRestMode.ILLNESS -> stringResource(R.string.rest_mode_illness) to WhoopColors.Warning
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else WhoopColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else Color.White.copy(alpha = 0.05f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedRestMode = mode
                                    onSelectRestMode(mode)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accent else WhoopColors.OnSurfaceSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Sensaciones (toque rápido 1-5)
        CalmCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Sensaciones de hoy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface
                )

                RatingPillRow(
                    label = "Energía",
                    selectedValue = energy,
                    accent = WhoopColors.RecoveryHigh,
                    onSelect = { energy = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                RatingPillRow(
                    label = "Calidad de sueño",
                    selectedValue = sleepQuality,
                    accent = WhoopColors.Sleep,
                    onSelect = { sleepQuality = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                RatingPillRow(
                    label = "Fatiga muscular",
                    selectedValue = soreness,
                    accent = WhoopColors.Warning,
                    hint = "1 nada · 5 alta",
                    onSelect = { soreness = it }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                RatingPillRow(
                    label = "Ganas de entrenar",
                    selectedValue = readiness,
                    accent = WhoopColors.Strain,
                    onSelect = { readiness = it }
                )
            }
        }

        // 3. Hábitos de ayer
        CalmCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Hábitos de ayer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WhoopColors.OnSurface
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitToggleChip("🌙", "Cena tardía", lateMeal, { lateMeal = it }, Modifier.weight(1f))
                    HabitToggleChip("☕", "Cafeína tarde", lateCaffeine, { lateCaffeine = it }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitToggleChip("🍷", "Alcohol", alcohol, { alcohol = it }, Modifier.weight(1f))
                    HabitToggleChip("⚡", "Estrés alto", highStress, { highStress = it }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitToggleChip("💊", "Suplementos", supplements, { supplements = it }, Modifier.weight(1f))
                    HabitToggleChip("📱", "Pantallas", screenBeforeBed, { screenBeforeBed = it }, Modifier.weight(1f))
                }
            }
        }

        Button(
            onClick = {
                onSelectRestMode(selectedRestMode)
                onSaveCheckIn(
                    energy,
                    sleepQuality,
                    soreness,
                    readiness,
                    lateMeal,
                    lateCaffeine,
                    alcohol,
                    highStress,
                    supplements,
                    screenBeforeBed
                )
                Toast.makeText(context, "Check-in guardado ✓", Toast.LENGTH_SHORT).show()
                onBack?.invoke()
            },
            colors = ButtonDefaults.buttonColors(containerColor = WhoopColors.RecoveryHigh),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .tactilePress(scaleDown = 0.96f)
        ) {
            Text(
                text = "Guardar check-in",
                fontWeight = FontWeight.Bold,
                color = WhoopColors.Background
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RatingPillRow(
    label: String,
    selectedValue: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    hint: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = WhoopColors.OnSurfaceSecondary
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = WhoopColors.OnSurfaceTertiary
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { score ->
                val selected = score == selectedValue
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) accent.copy(alpha = 0.18f) else WhoopColors.SurfaceElevated,
                    border = BorderStroke(
                        0.75.dp,
                        if (selected) accent else Color.White.copy(alpha = 0.05f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(score) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$score",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) accent else WhoopColors.OnSurfaceSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitToggleChip(
    icon: String,
    title: String,
    selected: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) WhoopColors.Strain.copy(alpha = 0.16f) else WhoopColors.SurfaceElevated,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (selected) WhoopColors.Strain else Color.White.copy(alpha = 0.05f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .tactilePress(scaleDown = 0.96f)
            .clickable { onToggle(!selected) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = icon, fontSize = 15.sp)
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) WhoopColors.Strain else WhoopColors.OnSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = WhoopColors.Strain
                )
            }
        }
    }
}
