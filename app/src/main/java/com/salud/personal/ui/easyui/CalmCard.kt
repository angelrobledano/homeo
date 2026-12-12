package com.salud.personal.ui.easyui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.salud.personal.ui.theme.WhoopColors

/**
 * Tarjeta secundaria limpia y silenciosa para reducir ruido visual y fatiga de lectura.
 * Reserva EasySpotlightCard solo para la tarjeta Hero superior de cada pestaña.
 */
@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color = WhoopColors.Surface,
    borderColor: Color = Color.White.copy(alpha = 0.055f),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(backgroundColor, shape)
        .border(0.75.dp, borderColor, shape)

    val finalModifier = if (onClick != null) {
        baseModifier
            .tactilePress(scaleDown = 0.97f)
            .clickable { onClick() }
    } else {
        baseModifier
    }

    Box(
        modifier = finalModifier,
        content = content
    )
}
