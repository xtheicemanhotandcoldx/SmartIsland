/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.glass

import com.agupta07505.smartisland.data.SmartIslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrueLiquidGlassTests {

    @Test
    fun glassPresetsResolveDistinctOpticalProfiles() {
        val clear = TrueLiquidGlassOptics.resolve(IslandGlassPreset.Clear, intensity = 0.85f, isLight = false)
        val frosted = TrueLiquidGlassOptics.resolve(IslandGlassPreset.Frosted, intensity = 0.85f, isLight = false)
        val prism = TrueLiquidGlassOptics.resolve(IslandGlassPreset.Prism, intensity = 0.85f, isLight = false)

        // Frosted is denser & softer than Clear; Prism has the strongest chromatic dispersion & refraction
        assertTrue(frosted.bodyAlpha > clear.bodyAlpha)
        assertTrue(frosted.blurRadiusDp > clear.blurRadiusDp)
        assertTrue(prism.dispersionStrength > clear.dispersionStrength)
        assertTrue(prism.refractionPx > clear.refractionPx)
        assertTrue(prism.causticStrength > frosted.causticStrength)
    }

    @Test
    fun collapsedPillIsSlightlyDenserThanExpandedCard() {
        val collapsed = TrueLiquidGlassOptics.effectiveShellAlpha(
            userOpacity = 1f,
            preset = IslandGlassPreset.Clear,
            intensity = 0.85f,
            isLight = false,
            expandedFraction = 0f
        )
        val expanded = TrueLiquidGlassOptics.effectiveShellAlpha(
            userOpacity = 1f,
            preset = IslandGlassPreset.Clear,
            intensity = 0.85f,
            isLight = false,
            expandedFraction = 1f
        )
        assertTrue("Expected collapsed ($collapsed) > expanded ($expanded)", collapsed > expanded)
        assertTrue(expanded in 0.35f..0.85f)
    }

    @Test
    fun unknownPresetFallsBackToClear() {
        assertEquals(IslandGlassPreset.Clear, IslandGlassPreset.fromId("unknown_preset"))
        assertEquals(IslandGlassPreset.Frosted, IslandGlassPreset.fromId("frosted"))
        assertEquals(IslandGlassPreset.Prism, IslandGlassPreset.fromId("prism"))
    }

    @Test
    fun settingsJsonRoundTripsTrueLiquidGlassFields() {
        val original = SmartIslandSettings(
            liquidGlassTheme = true,
            islandLiquidGlass = true,
            islandGlassStyle = SmartIslandSettings.GLASS_STYLE_PRISM,
            islandGlassIntensity = 0.92f
        )
        val restored = SmartIslandSettings.fromJson(original.toJson("7.9.2"))
        assertEquals(true, restored.liquidGlassTheme)
        assertEquals(true, restored.islandLiquidGlass)
        assertEquals(SmartIslandSettings.GLASS_STYLE_PRISM, restored.islandGlassStyle)
        assertEquals(0.92f, restored.islandGlassIntensity, 0.001f)
    }
}
