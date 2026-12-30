/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.model.StableId
import com.agupta07505.smartisland.model.enumById
import kotlin.math.min

/**
 * Curated optical presets for True Liquid Glass surfaces across the Dynamic Island overlay and companion app.
 */
enum class IslandGlassPreset(override val id: String) : StableId {
    /** Crystal-clear optical lens with crisp bevel refraction, Fresnel rim, and glossy liquid meniscus. */
    Clear("clear"),

    /** Soft satin-frosted optical lens with higher diffusion and contrast for dense text legibility. */
    Frosted("frosted"),

    /** Heightened chromatic dispersion (prismatic RGB edge caustics) and luminous iridescent specular rim. */
    Prism("prism");

    companion object {
        fun fromId(id: String?): IslandGlassPreset = enumById(id, Clear)
        val VALID_IDS: Set<String> = entries.map { it.id }.toSet()
    }
}

@Immutable
data class LiquidGlassOpticalParams(
    val bodyAlpha: Float,
    val rimStrength: Float,
    val dispersionStrength: Float,
    val specularStrength: Float,
    val refractionPx: Float,
    val blurRadiusDp: Float,
    val causticStrength: Float
)

/**
 * Pure optical parameter solver for True Liquid Glass surfaces.
 * Keeps text legibility balanced across both dark and light island themes while preserving authentic glass depth.
 */
object TrueLiquidGlassOptics {
    fun resolve(
        preset: IslandGlassPreset,
        intensity: Float,
        isLight: Boolean,
        expandedFraction: Float = 1f
    ): LiquidGlassOpticalParams {
        val k = intensity.coerceIn(0.2f, 1f)
        val exp = expandedFraction.coerceIn(0f, 1f)
        // Collapsed pills stay slightly denser so they blend seamlessly around hardware camera cutouts,
        // while expanded cards open up into luminous refractive liquid glass.
        val collapseDensityBoost = (1f - exp) * 0.14f
        return when (preset) {
            IslandGlassPreset.Clear -> LiquidGlassOpticalParams(
                bodyAlpha = ((if (isLight) 0.56f else 0.64f) - (k - 0.5f) * 0.16f + collapseDensityBoost)
                    .coerceIn(0.34f, 0.90f),
                rimStrength = (0.72f + 0.28f * k).coerceIn(0f, 1.2f),
                dispersionStrength = (0.52f * k + 0.18f * exp).coerceIn(0f, 1.2f),
                specularStrength = (0.68f * k + 0.16f).coerceIn(0f, 1.2f),
                refractionPx = (8f + 12f * k),
                blurRadiusDp = 18f + 10f * k,
                causticStrength = 0.58f * k
            )

            IslandGlassPreset.Frosted -> LiquidGlassOpticalParams(
                bodyAlpha = ((if (isLight) 0.72f else 0.76f) - (k - 0.5f) * 0.10f + collapseDensityBoost * 0.7f)
                    .coerceIn(0.50f, 0.94f),
                rimStrength = (0.58f + 0.24f * k).coerceIn(0f, 1.0f),
                dispersionStrength = (0.28f * k + 0.08f * exp).coerceIn(0f, 0.8f),
                specularStrength = (0.50f * k + 0.12f).coerceIn(0f, 1.0f),
                refractionPx = (4f + 6f * k),
                blurRadiusDp = 24f + 14f * k,
                causticStrength = 0.34f * k
            )

            IslandGlassPreset.Prism -> LiquidGlassOpticalParams(
                bodyAlpha = ((if (isLight) 0.50f else 0.58f) - (k - 0.5f) * 0.18f + collapseDensityBoost)
                    .coerceIn(0.30f, 0.86f),
                rimStrength = (0.85f + 0.30f * k).coerceIn(0f, 1.3f),
                dispersionStrength = (0.88f * k + 0.22f * exp).coerceIn(0f, 1.4f),
                specularStrength = (0.80f * k + 0.18f).coerceIn(0f, 1.3f),
                refractionPx = (11f + 15f * k),
                blurRadiusDp = 16f + 10f * k,
                causticStrength = 0.82f * k
            )
        }
    }

    /** Computes effective glass fill alpha respecting user opacity while keeping optical translucency visible. */
    fun effectiveShellAlpha(
        userOpacity: Float,
        preset: IslandGlassPreset,
        intensity: Float,
        isLight: Boolean,
        expandedFraction: Float
    ): Float {
        val optics = resolve(preset, intensity, isLight, expandedFraction)
        return (userOpacity.coerceIn(0f, 1f) * optics.bodyAlpha).coerceIn(0f, 0.95f)
    }
}

/**
 * AGSL (Android Graphics Shading Language, API 33+) shader rendering physical 3D liquid glass optics:
 * - Rounded-rectangle Signed Distance Field (SDF) and analytical curved-bevel surface normal
 * - Schlick Fresnel rim reflection
 * - Prismatic chromatic dispersion (cyan/ice-blue top-left ↔ violet-magenta bottom-right spectral caustics)
 * - Overhead liquid dome specular meniscus & bottom internal caustic bounce light
 */
internal const val LIQUID_GLASS_OVERLAY_AGSL = """
    uniform float2 iResolution;
    uniform float iCornerRadius;
    uniform float iIntensity;
    uniform float iIsLight;
    uniform float iDispersion;
    uniform float iSpecular;
    uniform float iCaustic;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 res = max(iResolution, float2(1.0));
        float2 halfSize = res * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(iCornerRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedBox(p, halfSize, r);

        // Outside the rounded pill silhouette -> transparent
        if (d > 1.5) return half4(0.0);

        float edgeDist = max(-d, 0.0);
        float minDim = min(res.x, res.y);
        float bevelWidth = clamp(minDim * 0.24, 6.0, 26.0);

        // Analytical normal pointing outward along the curved glass rim
        float2 eps = float2(1.0, 0.0);
        float nx = sdRoundedBox(p + eps.xy, halfSize, r) - sdRoundedBox(p - eps.xy, halfSize, r);
        float ny = sdRoundedBox(p + eps.yx, halfSize, r) - sdRoundedBox(p - eps.yx, halfSize, r);
        float2 n2 = normalize(float2(nx, ny) + float2(1e-5));

        // Curved 3D meniscus profile: flat in the center (nz = 1), steep curved dome near rim (nz -> 0)
        float bevelT = clamp(1.0 - edgeDist / bevelWidth, 0.0, 1.0);
        float domeCurve = bevelT * bevelT;
        float nz = sqrt(max(1.0 - domeCurve * 0.92, 0.06));
        float3 N = normalize(float3(n2 * domeCurve * 0.95, nz));

        // Overhead studio key light (top-left) + cool rim fill (bottom-right)
        float3 L1 = normalize(float3(-0.38, -0.78, 0.50));
        float3 L2 = normalize(float3(0.45, 0.72, 0.52));
        float3 V = float3(0.0, 0.0, 1.0);
        float3 H1 = normalize(L1 + V);
        float3 H2 = normalize(L2 + V);

        // Schlick Fresnel grazing reflectance
        float fresnel = pow(1.0 - clamp(N.z, 0.0, 1.0), 3.2);
        float hairline = smoothstep(2.4, 0.0, edgeDist);
        float innerBevel = smoothstep(bevelWidth, 0.0, edgeDist);

        // Key specular highlight & secondary bounce highlight
        float spec1 = pow(max(dot(N, H1), 0.0), 22.0) * iSpecular;
        float spec2 = pow(max(dot(N, H2), 0.0), 14.0) * iCaustic * 0.55;

        // Top meniscus curved dome sheen (gentle overhead glass gloss)
        float uvY = fragCoord.y / res.y;
        float uvX = fragCoord.x / res.x;
        float topGlare = smoothstep(0.46, 0.0, uvY) * (1.0 - abs(uvX - 0.5) * 0.85) * 0.16 * iSpecular;

        // Bottom internal caustic refraction bounce
        float bottomCaustic = smoothstep(0.68, 1.0, uvY) * innerBevel * 0.24 * iCaustic;

        // Chromatic dispersion: diagonal spectral split along normal direction
        float diag = clamp(dot(n2, normalize(float2(-0.65, -0.75))) * 0.5 + 0.5, 0.0, 1.0);
        float3 prismCool = float3(0.62, 0.93, 1.00);   // ice cyan
        float3 prismWarm = float3(1.00, 0.76, 0.96);   // rose violet
        float3 prismMid  = float3(0.88, 0.95, 1.00);   // pure optical white-blue
        float3 dispersionColor = mix(prismWarm, prismCool, diag);
        float edgeBand = clamp(hairline * 0.95 + fresnel * 0.65, 0.0, 1.0);

        // Light mode needs slightly brighter specular + subtle dark depth tint for legibility on white apps
        float darkBoost = mix(1.0, 1.35, iIsLight);
        float3 glassColor = mix(prismMid, dispersionColor, clamp(iDispersion * 0.78, 0.0, 1.0));
        float3 litRgb = glassColor * (edgeBand * 0.58 * iIntensity + spec1 * 0.72 + spec2 * 0.45)
            + float3(1.0) * (topGlare + bottomCaustic + hairline * 0.34 * iIntensity);

        // Subtle inner shadow just inside the glass thickness wall (dark mode depth / light mode separation)
        float thicknessRing = smoothstep(bevelWidth * 0.85, bevelWidth * 0.25, edgeDist) *
            smoothstep(0.0, 2.5, edgeDist);
        float alphaOut = clamp(
            (hairline * 0.62 + fresnel * 0.38 + spec1 * 0.45 + spec2 * 0.24 + topGlare + bottomCaustic) *
                iIntensity * darkBoost,
            0.0,
            0.92
        );

        // Anti-alias outside edge smoothly
        float aa = 1.0 - smoothstep(-0.5, 1.0, d);
        float3 finalRgb = litRgb * aa;
        float finalA = alphaOut * aa;

        // Subtle inner containment ring in light mode so glass edges never wash out on bright wallpapers
        if (iIsLight > 0.5) {
            float contain = smoothstep(1.8, 0.0, abs(edgeDist - 1.0)) * 0.14 * aa;
            finalRgb = mix(finalRgb, float3(0.06, 0.08, 0.14) * contain, contain);
            finalA = max(finalA, contain);
        } else {
            // Micro depth vignette inside bevel for volumetric glass thickness
            finalA = clamp(finalA + thicknessRing * 0.04 * iIntensity * aa, 0.0, 0.92);
        }

        return half4(half3(clamp(finalRgb, 0.0, 1.0)), half(clamp(finalA, 0.0, 1.0)));
    }
"""

/**
 * AGSL Content Refraction Shader (API 33+) used with RenderEffect.createRuntimeShaderEffect(shader, "content").
 * Physically bends & refracts the underlying backdrop/artwork along curved pill edges with RGB chromatic dispersion!
 */
internal const val LIQUID_GLASS_REFRACT_CONTENT_AGSL = """
    uniform shader content;
    uniform float2 iResolution;
    uniform float iCornerRadius;
    uniform float iRefractionPx;
    uniform float iDispersion;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 res = max(iResolution, float2(1.0));
        float2 halfSize = res * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(iCornerRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedBox(p, halfSize, r);
        float edgeDist = max(-d, 0.0);
        float bevelWidth = clamp(min(res.x, res.y) * 0.28, 8.0, 34.0);

        if (edgeDist >= bevelWidth) {
            return content.eval(fragCoord);
        }

        float2 eps = float2(1.0, 0.0);
        float nx = sdRoundedBox(p + eps.xy, halfSize, r) - sdRoundedBox(p - eps.xy, halfSize, r);
        float ny = sdRoundedBox(p + eps.yx, halfSize, r) - sdRoundedBox(p - eps.yx, halfSize, r);
        float2 normal = normalize(float2(nx, ny) + float2(1e-5));

        float t = clamp(1.0 - edgeDist / bevelWidth, 0.0, 1.0);
        // Non-linear lens bend: gentle near interior, strong liquid magnification near rim
        float bend = t * t * (3.0 - 2.0 * t) * iRefractionPx;
        float2 baseOffset = -normal * bend;
        float disp = bend * 0.16 * iDispersion;

        float2 uvR = clamp(fragCoord + baseOffset + normal * disp, float2(0.0), res - float2(1.0));
        float2 uvG = clamp(fragCoord + baseOffset, float2(0.0), res - float2(1.0));
        float2 uvB = clamp(fragCoord + baseOffset - normal * disp, float2(0.0), res - float2(1.0));

        half rCh = content.eval(uvR).r;
        half gCh = content.eval(uvG).g;
        half bCh = content.eval(uvB).b;
        half aCh = content.eval(uvG).a;
        return half4(rCh, gCh, bCh, aCh);
    }
"""

private val PrismCool = Color(0xFFA6F0FF)
private val PrismWarm = Color(0xFFF6C8FF)
private val PrismCrystal = Color(0xFFE6F4FF)

private val cachedOverlayShader = ThreadLocal<Any?>()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun acquireOverlayShader(): RuntimeShader? = runCatching {
    val existing = cachedOverlayShader.get() as? RuntimeShader
    existing ?: RuntimeShader(LIQUID_GLASS_OVERLAY_AGSL).also { cachedOverlayShader.set(it) }
}.getOrNull()

/**
 * Draws the True Liquid Glass optical finish (AGSL RuntimeShader on Android 13+, multi-layer specular & prismatic
 * Canvas optics on Android 8–12) on top of a surface matching [shapeProvider].
 */
fun Modifier.trueLiquidGlassOverlay(
    enabled: Boolean,
    preset: IslandGlassPreset,
    intensity: Float,
    isLight: Boolean,
    cornerRadiusPx: DrawScope.() -> Float,
    shapeProvider: DrawScope.() -> Shape,
    expandedFraction: () -> Float = { 1f },
    accentTint: Color? = null
): Modifier {
    if (!enabled) return this
    return drawWithContent {
        drawContent()
        if (size.width < 2f || size.height < 2f) return@drawWithContent
        val exp = expandedFraction().coerceIn(0f, 1f)
        val optics = TrueLiquidGlassOptics.resolve(preset, intensity, isLight, exp)
        val outline = shapeProvider().createOutline(size, layoutDirection, this)
        val radius = cornerRadiusPx().coerceIn(0f, min(size.width, size.height) / 2f)

        // Subtle chromatic accent tint shimmer if provided (e.g. active event color)
        if (accentTint != null) {
            drawOutline(
                outline = outline,
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentTint.copy(alpha = (if (isLight) 0.14f else 0.18f) * intensity.coerceIn(0.2f, 1f)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, 0f),
                    radius = maxOf(size.width, size.height) * 0.85f
                )
            )
        }

        val drewShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            drawAgslLiquidGlass(
                outline = outline,
                radiusPx = radius,
                intensity = intensity.coerceIn(0.2f, 1f),
                isLight = isLight,
                optics = optics
            )
        } else {
            false
        }

        if (!drewShader) {
            drawFallbackLiquidGlass(
                outline = outline,
                isLight = isLight,
                optics = optics
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawAgslLiquidGlass(
    outline: Outline,
    radiusPx: Float,
    intensity: Float,
    isLight: Boolean,
    optics: LiquidGlassOpticalParams
): Boolean {
    val shader = acquireOverlayShader() ?: return false
    return runCatching {
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iCornerRadius", radiusPx)
        shader.setFloatUniform("iIntensity", intensity * optics.rimStrength.coerceIn(0.4f, 1.3f))
        shader.setFloatUniform("iIsLight", if (isLight) 1f else 0f)
        shader.setFloatUniform("iDispersion", optics.dispersionStrength)
        shader.setFloatUniform("iSpecular", optics.specularStrength)
        shader.setFloatUniform("iCaustic", optics.causticStrength)
        drawOutline(outline = outline, brush = ShaderBrush(shader))
        true
    }.getOrDefault(false)
}

private fun DrawScope.drawFallbackLiquidGlass(
    outline: Outline,
    isLight: Boolean,
    optics: LiquidGlassOpticalParams
) {
    val rimAlpha = optics.rimStrength.coerceIn(0.3f, 1f)
    val disp = optics.dispersionStrength.coerceIn(0.15f, 1f)
    val spec = optics.specularStrength.coerceIn(0.2f, 1f)

    // 1. Curved top liquid meniscus specular dome
    val glareH = min(size.height * 0.48f, 52.dp.toPx())
    if (glareH > 0f) {
        val frac = (glareH / size.height).coerceIn(0.05f, 1f)
        drawOutline(
            outline = outline,
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = (if (isLight) 0.44f else 0.16f) * spec),
                frac * 0.55f to PrismCrystal.copy(alpha = (if (isLight) 0.16f else 0.05f) * spec),
                frac to Color.Transparent,
                1f to Color.Transparent
            )
        )
    }

    // 2. Internal bottom caustic bounce-back reflection
    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.72f to Color.Transparent,
            1f to PrismWarm.copy(alpha = (if (isLight) 0.16f else 0.11f) * optics.causticStrength)
        )
    )

    // 3. Outer prismatic Fresnel rim (cyan top-left -> crystal -> rose-violet bottom-right)
    val rimBrush = Brush.linearGradient(
        0.00f to PrismCool.copy(alpha = (if (isLight) 0.95f else 0.68f) * rimAlpha),
        0.26f to Color.White.copy(alpha = (if (isLight) 0.52f else 0.24f) * rimAlpha),
        0.55f to Color.White.copy(alpha = (if (isLight) 0.16f else 0.08f) * rimAlpha),
        0.82f to PrismWarm.copy(alpha = (if (isLight) 0.48f else 0.30f) * disp),
        1.00f to PrismWarm.copy(alpha = (if (isLight) 0.72f else 0.46f) * disp),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = 1.35.dp.toPx()))

    // 4. Inner specular hairline highlight
    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = (if (isLight) 0.65f else 0.30f) * spec),
            0.45f to Color.Transparent,
            1f to Color.White.copy(alpha = (if (isLight) 0.22f else 0.10f) * optics.causticStrength)
        ),
        style = Stroke(width = 0.7.dp.toPx())
    )

    if (isLight) {
        drawOutline(
            outline = outline,
            color = Color(0xFF0F172A).copy(alpha = 0.08f),
            style = Stroke(width = 0.65.dp.toPx())
        )
    }
}

/**
 * Applies true GPU optical lens refraction (AGSL RenderEffect on API 33+) chained with hardware Gaussian blur
 * (API 31+) to a backdrop layer (album artwork, notification photos, or app mesh background).
 */
fun Modifier.trueLiquidGlassLensRefraction(
    enabled: Boolean,
    preset: IslandGlassPreset,
    intensity: Float,
    isLight: Boolean,
    cornerRadiusDp: Float = 24f,
    applyBlur: Boolean = false
): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return graphicsLayer {
        if (size.width < 2f || size.height < 2f) return@graphicsLayer
        val optics = TrueLiquidGlassOptics.resolve(preset, intensity, isLight, expandedFraction = 1f)
        val radiusPx = (cornerRadiusDp * density).coerceIn(0f, min(size.width, size.height) / 2f)
        val effect = buildBackdropRenderEffect(
            width = size.width,
            height = size.height,
            cornerRadiusPx = radiusPx,
            refractionPx = optics.refractionPx * (density / 2.75f).coerceIn(0.6f, 1.8f),
            dispersion = optics.dispersionStrength,
            blurPx = if (applyBlur) optics.blurRadiusDp * density * 0.45f else 0f
        )
        renderEffect = effect?.asComposeRenderEffect()
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildBackdropRenderEffect(
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    refractionPx: Float,
    dispersion: Float,
    blurPx: Float
): RenderEffect? = runCatching {
    val blurEffect = if (blurPx > 0.5f) {
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    } else null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && refractionPx > 0.5f) {
        val shader = RuntimeShader(LIQUID_GLASS_REFRACT_CONTENT_AGSL).apply {
            setFloatUniform("iResolution", width, height)
            setFloatUniform("iCornerRadius", cornerRadiusPx)
            setFloatUniform("iRefractionPx", refractionPx)
            setFloatUniform("iDispersion", dispersion)
        }
        val refractEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
        if (blurEffect != null) {
            RenderEffect.createChainEffect(refractEffect, blurEffect)
        } else {
            refractEffect
        }
    } else {
        blurEffect
    }
}.getOrNull()

/**
 * Convenience helper to clip and paint a simple rounded pill/bubble with True Liquid Glass finish.
 */
fun Modifier.liquidGlassPillFinish(
    enabled: Boolean,
    preset: IslandGlassPreset,
    intensity: Float,
    isLight: Boolean,
    shape: () -> Shape,
    cornerRadiusPx: DrawScope.() -> Float
): Modifier {
    if (!enabled) return this
    return drawWithContent {
        drawContent()
        if (size.width < 2f || size.height < 2f) return@drawWithContent
        val optics = TrueLiquidGlassOptics.resolve(preset, intensity, isLight, expandedFraction = 0.25f)
        val outline = shape().createOutline(size, layoutDirection, this)
        val radius = cornerRadiusPx().coerceIn(0f, min(size.width, size.height) / 2f)
        val clip = Path().apply {
            when (outline) {
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
            }
        }
        clipPath(clip) {
            val drewShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawAgslLiquidGlass(outline, radius, intensity.coerceIn(0.2f, 1f), isLight, optics)
            } else {
                false
            }
            if (!drewShader) {
                drawFallbackLiquidGlass(outline, isLight, optics)
            }
        }
    }
}
