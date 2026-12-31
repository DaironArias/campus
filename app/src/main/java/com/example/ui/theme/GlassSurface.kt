package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val GlassDarkSurface = Color(0xCC161A24)
val GlassCapsuleSurface = Color(0xD9141822)

fun glassSpecularBorderBrush(
    topAlpha: Float = 0.14f,
    bottomAlpha: Float = 0.04f,
    tint: Color = Color.White
): Brush = Brush.verticalGradient(
    colors = listOf(
        tint.copy(alpha = topAlpha),
        tint.copy(alpha = bottomAlpha)
    )
)

fun glassBorderStroke(
    width: Dp = 1.dp,
    topAlpha: Float = 0.14f,
    bottomAlpha: Float = 0.04f,
    tint: Color = Color.White
): BorderStroke = BorderStroke(
    width = width,
    brush = glassSpecularBorderBrush(
        topAlpha = topAlpha,
        bottomAlpha = bottomAlpha,
        tint = tint
    )
)

fun Modifier.glassSurface(
    cornerRadius: Dp = 16.dp,
    containerColor: Color = GlassDarkSurface,
    borderWidth: Dp = 1.dp,
    borderTopAlpha: Float = 0.14f,
    borderBottomAlpha: Float = 0.04f,
    borderTint: Color = Color.White
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(containerColor)
        .border(
            width = borderWidth,
            brush = glassSpecularBorderBrush(
                topAlpha = borderTopAlpha,
                bottomAlpha = borderBottomAlpha,
                tint = borderTint
            ),
            shape = shape
        )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = GlassDarkSurface,
    borderWidth: Dp = 1.dp,
    borderTopAlpha: Float = 0.14f,
    borderBottomAlpha: Float = 0.04f,
    borderTint: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.glassSurface(
            cornerRadius = cornerRadius,
            containerColor = containerColor,
            borderWidth = borderWidth,
            borderTopAlpha = borderTopAlpha,
            borderBottomAlpha = borderBottomAlpha,
            borderTint = borderTint
        ),
        content = content
    )
}
