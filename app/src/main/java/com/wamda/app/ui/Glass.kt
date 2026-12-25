package com.wamda.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The colour wash the glass sits on: a dark field with three soft lights, or a pale one. */
@Composable
fun Wash(dark: Boolean) {
    Box(
        Modifier
            .fillMaxSize()
            .background(if (dark) Color(0xFF05070A) else Color(0xFFEDF0F3))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun light(color: Color, cx: Float, cy: Float, radius: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }

            if (dark) {
                light(Color(0x8C14965A), w * 0.12f, h * 0.02f, w * 1.15f)
                light(Color(0x6B3E3AAA), w * 1.05f, h * 0.30f, w * 0.95f)
                light(Color(0x57106E78), w * 0.10f, h * 1.02f, w * 1.25f)
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x80000000)),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = w * 1.15f
                    )
                )
            } else {
                light(Color(0xD978E1AA), w * 0.15f, h * 0.03f, w * 1.1f)
                light(Color(0xC0A59EFF), w * 1.0f, h * 0.32f, w * 0.9f)
                light(Color(0xB38CE1EB), w * 0.2f, h * 1.0f, w * 1.2f)
            }
        }
    }
}

/** One glass surface: a white gradient, a hairline and the wash showing through. */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    dark: Boolean = true,
    tint: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val top = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.80f)
    val bottom = if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.40f)
    val line = if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f)

    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .background(tint)
            .border(1.dp, line, shape),
        content = content
    )
}
