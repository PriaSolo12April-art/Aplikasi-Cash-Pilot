package com.cuanai.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Claymorphism surface: soft rounded, dual-tone shadow (dark bottom-right, light top-left)
 * approximated with a colored elevation shadow plus a subtle top highlight border.
 */
fun Modifier.clayCard(
    cornerRadius: Dp = 24.dp,
    shadowColor: Color = Color(0x33000000),
    backgroundColor: Color,
    highlight: Color = Color(0x22FFFFFF),
    elevation: Dp = 10.dp
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .background(backgroundColor, shape)
        .border(1.dp, highlight, shape)
}

/**
 * Puffy inset-like pill used for chips, icon holders, small buttons.
 */
fun Modifier.clayPill(
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color,
    highlight: Color = Color(0x22FFFFFF),
    shadowColor: Color = Color(0x22000000),
    elevation: Dp = 5.dp
): Modifier {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(elevation = elevation, shape = shape, ambientColor = shadowColor, spotColor = shadowColor)
        .background(backgroundColor, shape)
        .border(1.dp, highlight, shape)
}

object ClayColors {
    @Composable
    @ReadOnlyComposable
    fun surface(): Color = MaterialTheme.colorScheme.surface

    @Composable
    @ReadOnlyComposable
    fun highlight(): Color {
        val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
        return if (dark) Color(0x1AFFFFFF) else Color(0xCCFFFFFF)
    }

    @Composable
    @ReadOnlyComposable
    fun shadow(): Color {
        val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
        return if (dark) Color(0x66000000) else Color(0x1A1E293B)
    }
}

private fun Color.luminanceIsDark(): Boolean {
    val lum = 0.299 * red + 0.587 * green + 0.114 * blue
    return lum < 0.5
}
