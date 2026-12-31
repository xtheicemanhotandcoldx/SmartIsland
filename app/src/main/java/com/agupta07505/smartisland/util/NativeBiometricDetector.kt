/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

/**
 * Detects system and OEM biometric/app-lock prompt windows directly from Accessibility
 * window-state events so App Face ID / biometric animations work natively without Shizuku.
 */
class NativeBiometricDetector {

    enum class Event { PromptStarted, PromptFinished }

    private var promptActive = false
    private var promptStartedAtMs = 0L

    fun onWindowStateChanged(
        packageName: String?,
        className: String?,
        lockScreenActive: Boolean,
        nowMs: Long
    ): Event? {
        if (lockScreenActive) {
            reset()
            return null
        }
        val isPrompt = isBiometricPromptWindow(packageName, className)
        if (isPrompt) {
            if (!promptActive) {
                promptActive = true
                promptStartedAtMs = nowMs
                return Event.PromptStarted
            }
            return null
        }
        if (promptActive) {
            val elapsed = nowMs - promptStartedAtMs
            reset()
            if (elapsed in MIN_PROMPT_DURATION_MS..MAX_PROMPT_DURATION_MS &&
                !packageName.isNullOrBlank() &&
                packageName != "com.android.systemui"
            ) {
                return Event.PromptFinished
            }
        }
        return null
    }

    fun reset() {
        promptActive = false
        promptStartedAtMs = 0L
    }

    companion object {
        private const val MIN_PROMPT_DURATION_MS = 180L
        private const val MAX_PROMPT_DURATION_MS = 15_000L

        private val BIOMETRIC_PACKAGES = setOf(
            "com.samsung.android.biometrics.app.setting",
            "com.samsung.android.authfw",
            "com.samsung.android.samsungpass",
            "com.android.biometric.prompt"
        )

        private val OEM_APPLOCK_PACKAGES = setOf(
            "com.miui.securitycenter",
            "com.oplus.safecenter",
            "com.coloros.safecenter",
            "com.iqoo.secure",
            "com.huawei.systemmanager"
        )

        private val PROMPT_CLASS_KEYWORDS = listOf(
            "biometric",
            "authcontainer",
            "promptactivity",
            "faceauth",
            "fingerprintdialog",
            "confirmaccesscontrol",
            "applock"
        )

        internal fun isBiometricPromptWindow(packageName: String?, className: String?): Boolean {
            val pkg = packageName?.trim()?.lowercase().orEmpty()
            val cls = className?.trim()?.lowercase().orEmpty()
            if (pkg.isEmpty()) return false

            if (pkg in BIOMETRIC_PACKAGES) return true
            if (pkg == "com.android.systemui" && PROMPT_CLASS_KEYWORDS.any { cls.contains(it) }) return true
            if (pkg in OEM_APPLOCK_PACKAGES && PROMPT_CLASS_KEYWORDS.any { cls.contains(it) }) return true
            return false
        }
    }
}
