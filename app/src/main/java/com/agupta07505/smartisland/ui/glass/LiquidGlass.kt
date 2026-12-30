/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// True Liquid Glass for the app's own screens (matching the Dynamic Island's AGSL optical engine)

/** Read by the glass-aware Card / Switch and by surfaces that draw a rim. */
val LocalLiquidGlass = staticCompositionLocalOf { true }

class GlassBackdropColors(val base: Color, val glowA: Color, val glowB: Color, val glowC: Color)

val LocalGlassBackdropColors = staticCompositionLocalOf<GlassBackdropColors?> { null }

/** Glass theme is drawn in its dark variant (rim and glare strengths differ). */
val LocalGlassDark = staticCompositionLocalOf { false }

/**
 * True Liquid Glass edge & curved meniscus glare powered by the AGSL RuntimeShader optical engine (Android 13+)
 * with multi-layer prismatic Fresnel fallback on Android 8-12.
 */
fun Modifier.glassEdge(shape: Shape, glass: Boolean, dark: Boolean): Modifier {
    if (!glass) return this
    return trueLiquidGlassOverlay(
        enabled = true,
        preset = IslandGlassPreset.Clear,
        intensity = if (dark) 0.86f else 0.92f,
        isLight = !dark,
        cornerRadiusPx = { 22.dp.toPx() },
        shapeProvider = { shape }
    )
}

/**
 * Rich multi-orb fluid aurora mesh backdrop so translucent True Liquid Glass panels catch luminous depth,
 * refraction color shifts, and soft overhead glass lighting.
 */
@Composable
fun LiquidGlassBackdrop(
    base: Color,
    glowA: Color,
    glowB: Color,
    glowC: Color,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val strength = if (dark) 0.42f else 0.34f
        drawRect(base)
        fun glow(color: Color, center: Offset, radius: Float, alphaScale: Float = 1f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = (strength * alphaScale).coerceIn(0f, 0.7f)),
                        color.copy(alpha = (strength * alphaScale * 0.35f).coerceIn(0f, 0.4f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
        // Primary liquid aurora orbs + optical cyan/violet accent caustics
        glow(glowA, Offset(w * 0.12f, h * 0.08f), w * 0.95f, 1.05f)
        glow(glowB, Offset(w * 0.92f, h * 0.34f), w * 0.88f, 0.95f)
        glow(glowC, Offset(w * 0.16f, h * 0.88f), w * 1.02f, 0.92f)
        glow(Color(0xFF38BDF8), Offset(w * 0.82f, h * 0.78f), w * 0.72f, if (dark) 0.48f else 0.36f)
        // Overhead studio liquid sheen
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (dark) 0.055f else 0.28f),
                    Color.Transparent
                ),
                endY = h * 0.38f
            )
        )
    }
}

/** Glass backdrop on the glass theme, plain background colour otherwise. */
@Composable
fun ThemedBackdrop(modifier: Modifier = Modifier) {
    val colors = LocalGlassBackdropColors.current
    if (LocalLiquidGlass.current && colors != null) {
        LiquidGlassBackdrop(
            base = colors.base,
            glowA = colors.glowA,
            glowB = colors.glowB,
            glowC = colors.glowC,
            dark = LocalGlassDark.current,
            modifier = modifier
        )
    } else {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    }
}
