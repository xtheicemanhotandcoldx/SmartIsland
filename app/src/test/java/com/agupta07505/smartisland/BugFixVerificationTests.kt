/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland

import android.app.Notification
import android.app.PendingIntent
import android.os.Bundle
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.model.IslandNotificationAction
import com.agupta07505.smartisland.ui.expanded.MediaControls
import com.agupta07505.smartisland.util.FaceUnlockCoordinator
import com.agupta07505.smartisland.util.FaceUnlockLogEvent
import com.agupta07505.smartisland.util.FaceUnlockMode
import com.agupta07505.smartisland.util.TimerStopwatchParser
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BugFixVerificationTests {

    @Test
    fun faceUnlockAcceptsInsteadOfRejectingWhenKeyguardAlreadyUnlocked() {
        var scanning = false
        var accepted = 0
        var rejected = 0
        var unlocked = false
        val pending = ArrayList<() -> Unit>()

        val coordinator = FaceUnlockCoordinator(object : FaceUnlockCoordinator.Output {
            override fun startScan() { scanning = true }
            override fun startAppScan() { scanning = true }
            override fun accept() { accepted++ }
            override fun fingerprint() {}
            override fun reject() { rejected++ }
            override fun cancel() { scanning = false }
            override fun isScanning(): Boolean = scanning
            override fun isKeyguardUnlocked(): Boolean = unlocked
            override fun later(delayMs: Long, block: () -> Unit) { pending.add(block) }
        })

        coordinator.configure(enabled = true, mode = FaceUnlockMode.FaceOnly, logAvailable = true)
        coordinator.onScreenOn(locked = true, now = 1000L)
        assertTrue(scanning)

        // Device unlocked (e.g. Honor MagicOS / One UI) before FaceUnlockLogEvent.End fires (#199/#147)
        unlocked = true
        coordinator.onLog(FaceUnlockLogEvent.End, now = 1500L)
        pending.forEach { it() }

        assertEquals(1, accepted)
        assertEquals(0, rejected)
    }

    @Test
    fun samsungOneUiSecondaryInfoTimerParsesRunningAndPausedStates() {
        val now = System.currentTimeMillis()
        val runningExtras = mockk<Bundle>(relaxed = true)
        every { runningExtras.getString("android.ongoingActivityNoti.secondaryInfo") } returns "05:00 / 05:00"
        every { runningExtras.getLong("pde_enqueued_time_ms", 0L) } returns now - 10_000L
        every { runningExtras.getBoolean(any(), any()) } returns false
        every { runningExtras.getLong("android.chronometerBase", 0L) } returns 0L
        every { runningExtras.getCharSequence(any()) } returns null

        val runningNotification = Notification().apply {
            `when` = now - 10_000L
            extras = runningExtras
        }

        assertFalse(TimerStopwatchParser.isTimerPaused(runningNotification))
        val remaining = TimerStopwatchParser.parseTimerRemainingSeconds(runningNotification)
        assertNotNull(remaining)
        assertTrue("Expected ~290s remaining, got $remaining", remaining!! in 285L..295L)

        val deadline = TimerStopwatchParser.parseTimerDeadlineMillis(runningNotification)
        assertNotNull(deadline)
        assertTrue("Expected future deadline", deadline!! > now)

        val pausedExtras = mockk<Bundle>(relaxed = true)
        every { pausedExtras.getString("android.ongoingActivityNoti.secondaryInfo") } returns "03:20 · Paused"
        every { pausedExtras.getLong("pde_enqueued_time_ms", 0L) } returns now - 60_000L
        every { pausedExtras.getBoolean(any(), any()) } returns false
        every { pausedExtras.getCharSequence(any()) } returns null

        val pausedNotification = Notification().apply {
            `when` = now - 60_000L
            extras = pausedExtras
        }

        assertTrue(TimerStopwatchParser.isTimerPaused(pausedNotification))
        assertEquals(200L, TimerStopwatchParser.parseTimerRemainingSeconds(pausedNotification))
    }

    @Test
    fun mediaControlsRecognizesLocalizedActionLabels() {
        val pendingIntent = mockk<PendingIntent>(relaxed = true)
        val notification = IslandNotification(
            key = "music_1",
            packageName = "com.music.app",
            appName = "Music",
            title = "Track",
            text = "Artist",
            timeMillis = 0L,
            mode = IslandMode.Music,
            actionIntents = listOf(
                IslandNotificationAction("Sebelumnya", pendingIntent),
                IslandNotificationAction("Jeda", pendingIntent),
                IslandNotificationAction("Berikutnya", pendingIntent)
            )
        )

        val resolved = MediaControls.resolve(state = null, notification = notification)
        assertTrue(resolved.hasPrevious)
        assertTrue(resolved.hasPlayPause)
        assertTrue(resolved.hasNext)
        assertTrue(resolved.leftCustom.isEmpty())
        assertTrue(resolved.rightCustom.isEmpty())
    }
}
