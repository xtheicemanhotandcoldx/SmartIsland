/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.util

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Native Quick Settings automation driven directly by Smart Island's own AccessibilityService.
 * Runs system quick toggles (Wi-Fi, Bluetooth, Mobile Data, Airplane Mode, Dark Mode,
 * Battery Saver, Screen Recorder, Hotspot) directly without Shizuku or any external helper app.
 */
object NativeSystemController {

    enum class Toggle(
        val keywords: List<String>,
        val excludedSubstrings: List<String> = emptyList(),
        val dismissShadeAfterClick: Boolean = true
    ) {
        WiFi(
            keywords = listOf("wi-fi", "wifi", "wlan"),
            excludedSubstrings = listOf("calling", "hotspot", "direct", "panggilan", "berbagi")
        ),
        MobileData(
            keywords = listOf("mobile data", "data seluler", "cellular data", "cellular"),
            excludedSubstrings = listOf("saver", "penghemat", "hotspot", "roaming")
        ),
        Bluetooth(
            keywords = listOf("bluetooth"),
            excludedSubstrings = listOf("tethering", "penambatan")
        ),
        AirplaneMode(
            keywords = listOf("airplane mode", "flight mode", "mode pesawat", "pesawat"),
            excludedSubstrings = emptyList()
        ),
        DarkMode(
            keywords = listOf("dark mode", "dark theme", "mode gelap", "tema gelap"),
            excludedSubstrings = emptyList()
        ),
        BatterySaver(
            keywords = listOf("power saving", "battery saver", "hemat daya", "penghemat baterai", "power mode"),
            excludedSubstrings = listOf("sharing", "wireless", "berbagi", "nirkabel")
        ),
        ScreenRecorder(
            keywords = listOf("screen recorder", "screen record", "perekam layar", "rekam layar"),
            excludedSubstrings = emptyList(),
            dismissShadeAfterClick = false
        ),
        Hotspot(
            keywords = listOf("mobile hotspot", "hotspot seluler", "wi-fi hotspot", "personal hotspot", "hotspot"),
            excludedSubstrings = emptyList()
        )
    }

    internal data class TileCandidate(
        val text: String,
        val contentDescription: String,
        val className: String,
        val isClickable: Boolean,
        val isCheckable: Boolean,
        val isEnabled: Boolean,
        val hasClickableParent: Boolean
    )

    private const val TAG = "NativeSystemController"
    private const val TIMEOUT_MS = 1_650L
    private const val SCAN_THROTTLE_MS = 120L
    private const val DISMISS_DELAY_MS = 320L
    private const val MAX_NODES = 450

    private val main = Handler(Looper.getMainLooper())

    private class PendingRequest(
        val toggle: Toggle,
        val expiresAtMs: Long,
        val onFallback: () -> Unit,
        var completed: Boolean = false
    )

    @Volatile private var pending: PendingRequest? = null
    @Volatile private var lastScanMs: Long = 0L
    private var timeoutRunnable: Runnable? = null

    fun isPending(nowMs: Long = SystemClock.elapsedRealtime()): Boolean {
        val current = pending ?: return false
        if (current.completed || nowMs >= current.expiresAtMs) return false
        return true
    }

    /**
     * Requests a native Quick Settings tile toggle via Smart Island's AccessibilityService.
     * Falls back cleanly to [onFallback] if the accessibility bridge is unavailable or the tile
     * cannot be found on the Quick Settings panel within [TIMEOUT_MS].
     */
    fun requestToggle(toggle: Toggle, onFallback: () -> Unit) {
        val globalAction = UtilityBridge.globalAction
        if (globalAction == null) {
            onFallback()
            return
        }
        cancelPending()
        val nowMs = SystemClock.elapsedRealtime()
        val req = PendingRequest(
            toggle = toggle,
            expiresAtMs = nowMs + TIMEOUT_MS,
            onFallback = onFallback
        )
        pending = req
        lastScanMs = 0L

        UtilityBridge.collapse?.invoke()
        val opened = runCatchingLogged(TAG, "Could not open Quick Settings for ${toggle.name}") {
            globalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
        } == true

        if (!opened) {
            cancelPending()
            onFallback()
            return
        }

        val timeout = Runnable {
            val active = pending
            if (active === req && !active.completed) {
                active.completed = true
                pending = null
                dismissShade()
                main.postDelayed({ active.onFallback() }, 160L)
            }
        }
        timeoutRunnable = timeout
        main.postDelayed(timeout, TIMEOUT_MS)
    }

    fun cancelPending() {
        timeoutRunnable?.let { main.removeCallbacks(it) }
        timeoutRunnable = null
        pending?.completed = true
        pending = null
    }

    fun onSystemUiRoots(roots: List<AccessibilityNodeInfo>, nowMs: Long = SystemClock.elapsedRealtime()): Boolean {
        val req = pending ?: return false
        if (req.completed || nowMs >= req.expiresAtMs) return false
        if (nowMs - lastScanMs < SCAN_THROTTLE_MS) return false
        lastScanMs = nowMs

        val pairs = ArrayList<Pair<AccessibilityNodeInfo, TileCandidate>>()
        for (root in roots) {
            val pkg = root.packageName?.toString().orEmpty()
            if (pkg.isNotEmpty() && !pkg.contains("systemui", ignoreCase = true)) continue
            walk(root, pairs)
            if (pairs.size >= MAX_NODES) break
        }
        if (pairs.isEmpty()) return false

        val bestIndex = findBestTileMatch(pairs.map { it.second }, req.toggle) ?: return false
        val targetNode = pairs[bestIndex].first
        if (!performTileClick(targetNode)) return false

        req.completed = true
        timeoutRunnable?.let { main.removeCallbacks(it) }
        timeoutRunnable = null
        pending = null

        if (req.toggle.dismissShadeAfterClick) {
            main.postDelayed({ dismissShade() }, DISMISS_DELAY_MS)
        }
        return true
    }

    internal fun findBestTileMatch(candidates: List<TileCandidate>, toggle: Toggle): Int? {
        var bestIndex: Int? = null
        var bestScore = Int.MIN_VALUE

        for (i in candidates.indices) {
            val c = candidates[i]
            if (!c.isEnabled) continue
            if (!c.isClickable && !c.hasClickableParent) continue

            val score = scoreCandidate(c, toggle)
            if (score > bestScore) {
                bestScore = score
                bestIndex = i
            }
        }
        return if (bestScore > 0) bestIndex else null
    }

    internal fun scoreCandidate(candidate: TileCandidate, toggle: Toggle): Int {
        val rawDesc = candidate.contentDescription.trim().lowercase()
        val rawText = candidate.text.trim().lowercase()
        if (rawDesc.isEmpty() && rawText.isEmpty()) return 0

        val combined = "$rawDesc $rawText".trim()
        if (toggle.excludedSubstrings.any { combined.contains(it) }) return 0

        // Avoid clicking "details" / "settings" / "expand" sub-buttons inside dual tiles
        if (rawDesc.contains("detail") || rawDesc.contains("settings") || rawDesc.contains("pengaturan")) {
            return 0
        }

        var matchScore = 0
        for (kw in toggle.keywords) {
            val exactDesc = rawDesc == kw || rawDesc.startsWith("$kw,") || rawDesc.startsWith("$kw ")
            val exactText = rawText == kw
            val containsDesc = containsTokenOrPhrase(rawDesc, kw)
            val containsText = containsTokenOrPhrase(rawText, kw)

            when {
                exactDesc -> matchScore = maxOf(matchScore, 100)
                exactText -> matchScore = maxOf(matchScore, 92)
                containsDesc -> matchScore = maxOf(matchScore, 75)
                containsText -> matchScore = maxOf(matchScore, 65)
            }
        }
        if (matchScore == 0) return 0

        val cls = candidate.className.lowercase()
        if (candidate.isCheckable) matchScore += 28
        if (cls.contains("switch") || cls.contains("toggle") || cls.contains("compoundbutton")) matchScore += 24
        if (cls.contains("button")) matchScore += 12
        if (candidate.isClickable) matchScore += 10
        return matchScore
    }

    private fun containsTokenOrPhrase(haystack: String, needle: String): Boolean {
        if (haystack.isEmpty()) return false
        val idx = haystack.indexOf(needle)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !haystack[idx - 1].isLetterOrDigit()
        val afterIdx = idx + needle.length
        val afterOk = afterIdx == haystack.length || !haystack[afterIdx].isLetterOrDigit()
        return beforeOk && afterOk
    }

    private fun walk(node: AccessibilityNodeInfo, out: MutableList<Pair<AccessibilityNodeInfo, TileCandidate>>) {
        if (out.size >= MAX_NODES) return
        val parent = node.parent
        out += node to TileCandidate(
            text = node.text?.toString().orEmpty(),
            contentDescription = node.contentDescription?.toString().orEmpty(),
            className = node.className?.toString().orEmpty(),
            isClickable = node.isClickable,
            isCheckable = node.isCheckable,
            isEnabled = node.isEnabled,
            hasClickableParent = parent?.isClickable == true
        )
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            walk(child, out)
        }
    }

    private fun performTileClick(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        var current = node.parent
        var hops = 0
        while (current != null && hops < 3) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            current = current.parent
            hops++
        }
        return false
    }

    private fun dismissShade() {
        val globalAction = UtilityBridge.globalAction ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dismissed = runCatchingLogged(TAG, "Could not dismiss notification shade") {
                globalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            } == true
            if (dismissed) return
        }
        runCatchingLogged(TAG, "Could not close shade via Back") {
            globalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        }
    }
}
