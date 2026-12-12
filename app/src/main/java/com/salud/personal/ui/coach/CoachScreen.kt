package com.salud.personal.ui.coach

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.salud.personal.domain.coach.CoachHeuristicEngine
import com.salud.personal.domain.coach.UserHealthSnapshot
import com.salud.personal.ui.easyui.CalmCard
import com.salud.personal.ui.easyui.EasySpotlightCard
import com.salud.personal.ui.easyui.tactilePress
import com.salud.personal.ui.theme.SaludPersonalTheme
import com.salud.personal.ui.theme.WhoopColors

/**
 * Coach conciso: 3 bloques limpios centrados en descanso nocturno, recomendación del día y preguntas rápidas.
 */
@Composable
fun CoachScreen(
    snapshot: UserHealthSnapshot,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val intelligence = remember(snapshot) {
        CoachHeuristicEngine.generateIntelligence(snapshot)
    }
    val recoveryColor = WhoopColors.recoveryColor(snapshot.recoveryScore)
    var selectedQuestion by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WhoopColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopColors.OnSurface),
                modifier = Modifier.tactilePress(scaleDown = 0.94f)
            ) {
                Text("← Volver", color = WhoopColors.OnSurface)
            }
        }

        // 1. Esta noche
        EasySpotlightCard(
            spotlightAccent = WhoopColors.Sleep,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Esta noche", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                    Text(
                        text = intelligence.sleepPlan.sleepDebtFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.SleepRem
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CoachTimeStat("Cafeína", intelligence.sleepPlan.caffeineCutoff, WhoopColors.OnSurfaceSecondary)
                    CoachTimeStat("Cena", intelligence.sleepPlan.dinnerCutoff, WhoopColors.OnSurfaceSecondary)
                    CoachTimeStat("Dormir", intelligence.sleepPlan.targetBedtime, WhoopColors.Sleep)
                }

                Text(
                    text = "Objetivo: ${intelligence.sleepPlan.sleepNeedFormatted}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WhoopColors.OnSurfaceSecondary
                )
            }
        }

        // 2. Hoy
        CalmCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hoy · ${snapshot.recoveryScore}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = recoveryColor)
                    Text(
                        text = intelligence.prescription.recommendedRpe.substringBefore(" ("),
                        style = MaterialTheme.typography.labelSmall,
                        color = WhoopColors.OnSurfaceTertiary
                    )
                }
                Text(
                    text = intelligence.prescription.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = WhoopColors.OnSurface
                )
                Text(
                    text = intelligence.prescription.suggestedActivity,
                    style = MaterialTheme.typography.bodySmall,
                    color = WhoopColors.OnSurfaceSecondary
                )
            }
        }

        // 3. Consultas rápidas plegadas por defecto
        val quickQuestions = remember {
            listOf(
                "¿Entreno o descanso hoy?",
                "¿A qué hora me acuesto?",
                "¿Fuerza o cardio?",
                "¿Cómo compenso el sueño?"
            )
        }
        CalmCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Consultas rápidas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = WhoopColors.OnSurface)
                quickQuestions.forEach { question ->
                    val expanded = selectedQuestion == question
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (expanded) WhoopColors.Sleep.copy(alpha = 0.14f) else WhoopColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (expanded) WhoopColors.Sleep else WhoopColors.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedQuestion = if (expanded) null else question }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = question,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (expanded) WhoopColors.Sleep else WhoopColors.OnSurface
                            )
                            AnimatedVisibility(visible = expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HorizontalDivider(color = WhoopColors.Outline)
                                    Text(
                                        text = CoachHeuristicEngine.answerQuestion(question, snapshot),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WhoopColors.OnSurfaceSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun CoachTimeStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WhoopColors.OnSurfaceTertiary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CoachScreenPreview() {
    SaludPersonalTheme {
        CoachScreen(
            snapshot = UserHealthSnapshot(
                stepsToday = 6400,
                recoveryScore = 82,
                restingHeartRate = 54,
                sleepHours = 8.1,
                recent7DaysTrimp = 240.0,
                lastWorkoutType = "WALK",
                weightTrendKgDelta = -0.3
            )
        )
    }
}
