/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland

import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.ui.StatusBarMaskRegion
import com.agupta07505.smartisland.ui.resolveStatusBarMaskRegion
import com.agupta07505.smartisland.util.HotspotSettingsAutomation
import com.agupta07505.smartisland.util.NativeBiometricDetector
import com.agupta07505.smartisland.util.NativeSystemController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeStandaloneTests {

    @Test
    fun quickSettingsMatcherPrefersCheckableTileAndIgnoresFalsePositives() {
        val candidates = listOf(
            NativeSystemController.TileCandidate(
                text = "Wi-Fi calling",
                contentDescription = "Wi-Fi calling, Off",
                className = "android.widget.Switch",
                isClickable = true,
                isCheckable = true,
                isEnabled = true,
                hasClickableParent = false
            ),
            NativeSystemController.TileCandidate(
                text = "Wi-Fi details",
                contentDescription = "Wi-Fi details button",
                className = "android.widget.Button",
                isClickable = true,
                isCheckable = false,
                isEnabled = true,
                hasClickableParent = false
            ),
            NativeSystemController.TileCandidate(
                text = "Wi-Fi",
                contentDescription = "Wi-Fi, On",
                className = "android.widget.Switch",
                isClickable = true,
                isCheckable = true,
                isEnabled = true,
                hasClickableParent = false
            )
        )
        assertEquals(2, NativeSystemController.findBestTileMatch(candidates, NativeSystemController.Toggle.WiFi))
    }

    @Test
    fun quickSettingsMatcherSupportsIndonesianSamsungOneUiLabels() {
        val tiles = listOf(
            NativeSystemController.TileCandidate(
                text = "Mode gelap",
                contentDescription = "Mode gelap, Nonaktif",
                className = "android.widget.Switch",
                isClickable = true,
                isCheckable = true,
                isEnabled = true,
                hasClickableParent = false
            ),
            NativeSystemController.TileCandidate(
                text = "Hemat daya",
                contentDescription = "Hemat daya, Nonaktif",
                className = "android.widget.Switch",
                isClickable = true,
                isCheckable = true,
                isEnabled = true,
                hasClickableParent = false
            ),
            NativeSystemController.TileCandidate(
                text = "Data seluler",
                contentDescription = "Data seluler, Aktif",
                className = "android.widget.Switch",
                isClickable = true,
                isCheckable = true,
                isEnabled = true,
                hasClickableParent = false
            ),
            NativeSystemController.TileCandidate(
                text = "Perekam layar",
                contentDescription = "Perekam layar",
                className = "android.widget.Button",
                isClickable = true,
                isCheckable = false,
                isEnabled = true,
                hasClickableParent = false
            )
        )
        assertEquals(0, NativeSystemController.findBestTileMatch(tiles, NativeSystemController.Toggle.DarkMode))
        assertEquals(1, NativeSystemController.findBestTileMatch(tiles, NativeSystemController.Toggle.BatterySaver))
        assertEquals(2, NativeSystemController.findBestTileMatch(tiles, NativeSystemController.Toggle.MobileData))
        assertEquals(3, NativeSystemController.findBestTileMatch(tiles, NativeSystemController.Toggle.ScreenRecorder))
    }

    @Test
    fun statusBarMaskRegionMatchesSelectedElements() {
        assertEquals(
            StatusBarMaskRegion.None,
            resolveStatusBarMaskRegion(SmartIslandSettings(statusBarHidden = false))
        )
        assertEquals(
            StatusBarMaskRegion.Full,
            resolveStatusBarMaskRegion(
                SmartIslandSettings(
                    statusBarHidden = true,
                    statusBarHideClock = true,
                    statusBarHideAllSystemIcons = true
                )
            )
        )
        assertEquals(
            StatusBarMaskRegion.LeftOnly,
            resolveStatusBarMaskRegion(
                SmartIslandSettings(
                    statusBarHidden = true,
                    statusBarHideClock = true,
                    statusBarHideNotificationIcons = false,
                    statusBarHideAllSystemIcons = false,
                    statusBarHiddenSystemIcons = emptySet()
                )
            )
        )
        assertEquals(
            StatusBarMaskRegion.RightOnly,
            resolveStatusBarMaskRegion(
                SmartIslandSettings(
                    statusBarHidden = true,
                    statusBarHideClock = false,
                    statusBarHideNotificationIcons = false,
                    statusBarHideAllSystemIcons = true
                )
            )
        )
    }

    @Test
    fun nativeBiometricDetectorHandlesSamsungAndAospPrompts() {
        val detector = NativeBiometricDetector()

        // Ignored on lockscreen
        assertNull(
            detector.onWindowStateChanged(
                packageName = "com.samsung.android.biometrics.app.setting",
                className = "com.samsung.android.biometrics.app.setting.PromptActivity",
                lockScreenActive = true,
                nowMs = 1_000L
            )
        )

        // Starts on unlocked Samsung biometric prompt
        assertEquals(
            NativeBiometricDetector.Event.PromptStarted,
            detector.onWindowStateChanged(
                packageName = "com.samsung.android.biometrics.app.setting",
                className = "com.samsung.android.biometrics.app.setting.PromptActivity",
                lockScreenActive = false,
                nowMs = 2_000L
            )
        )

        // Finishes when returning to the unlocked app
        assertEquals(
            NativeBiometricDetector.Event.PromptFinished,
            detector.onWindowStateChanged(
                packageName = "com.whatsapp",
                className = "com.whatsapp.HomeActivity",
                lockScreenActive = false,
                nowMs = 3_100L
            )
        )
    }

    @Test
    fun hotspotAutomationParsesIndonesianConnectedDeviceCounts() {
        assertEquals(2, HotspotSettingsAutomation.countOf(listOf("2 perangkat terhubung")))
        assertEquals(0, HotspotSettingsAutomation.countOf(listOf("Tidak ada perangkat terhubung")))
    }
}
