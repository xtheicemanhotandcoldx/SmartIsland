/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.util.FaceIdController
import com.agupta07505.smartisland.util.StatusBarPlan

/**
 * Computes which horizontal region(s) of the status bar the native overlay shield should mask.
 * Works 100% standalone inside Smart Island's Accessibility overlay without Shizuku or ADB.
 */
internal enum class StatusBarMaskRegion { None, Full, LeftOnly, RightOnly }

internal fun resolveStatusBarMaskRegion(settings: SmartIslandSettings): StatusBarMaskRegion {
    if (!settings.statusBarHidden) return StatusBarMaskRegion.None
    val plan: StatusBarPlan = settings.statusBarPlan()
    if (plan.isEmpty) return StatusBarMaskRegion.None

    val hideLeft = settings.statusBarHideClock || settings.statusBarHideNotificationIcons
    val hideRight = settings.statusBarHideAllSystemIcons || settings.statusBarHiddenSystemIcons.isNotEmpty()
    return when {
        hideLeft && hideRight -> StatusBarMaskRegion.Full
        hideLeft -> StatusBarMaskRegion.LeftOnly
        hideRight -> StatusBarMaskRegion.RightOnly
        else -> StatusBarMaskRegion.Full
    }
}

/**
 * Renders a non-touchable top status bar mask directly behind the Dynamic Island pill so
 * "Hide status bar" and "Dynamic hide" work immediately on any Android / Samsung One UI device
 * without Shizuku or any external helper app.
 */
@Composable
internal fun StatusBarOverlayMask(
    viewModel: IslandViewModel,
    statusBarHeightPx: Float,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val isExpanded by viewModel.expanded.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val shadeOpen by viewModel.shadeOpen.collectAsState()
    val appsLauncherOpen by viewModel.appsLauncherOpen.collectAsState()
    val widgetIslandOpen by viewModel.widgetIsland.open.collectAsState()
    val faceIdState by FaceIdController.state.collectAsState()

    val region = resolveStatusBarMaskRegion(settings)
    val islandBusy = isExpanded || notifications.isNotEmpty() || appsLauncherOpen || widgetIslandOpen || faceIdState.active
    val shouldShow = settings.enabled &&
        region != StatusBarMaskRegion.None &&
        !shadeOpen &&
        statusBarHeightPx > 1f &&
        (!settings.statusBarHideDynamic || islandBusy)

    val alpha by animateFloatAsState(
        targetValue = if (shouldShow) 1f else 0f,
        animationSpec = tween(durationMillis = if (shouldShow) 180 else 220),
        label = "nativeStatusBarMaskAlpha"
    )
    if (alpha <= 0.005f) return

    val density = LocalDensity.current
    val featherPx = with(density) { 4.dp.toPx() }
    val totalHeightDp = with(density) { (statusBarHeightPx + featherPx).toDp() }
    val baseColor = Color(0xFF000000)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
    ) {
        val barH = statusBarHeightPx.coerceAtMost(size.height)
        val totalH = size.height
        val w = size.width
        val stopRatio = (barH / totalH).coerceIn(0.6f, 0.98f)
        val verticalBrush = Brush.verticalGradient(
            0f to baseColor.copy(alpha = 0.98f * alpha),
            stopRatio to baseColor.copy(alpha = 0.95f * alpha),
            1f to Color.Transparent,
            startY = 0f,
            endY = totalH
        )

        when (region) {
            StatusBarMaskRegion.Full -> {
                drawRect(brush = verticalBrush, topLeft = Offset.Zero, size = Size(w, totalH))
            }
            StatusBarMaskRegion.LeftOnly -> {
                val endX = w * 0.44f
                val leftBrush = Brush.horizontalGradient(
                    0f to baseColor.copy(alpha = 0.98f * alpha),
                    0.82f to baseColor.copy(alpha = 0.94f * alpha),
                    1f to Color.Transparent,
                    startX = 0f,
                    endX = endX
                )
                drawRect(brush = leftBrush, topLeft = Offset.Zero, size = Size(endX, barH))
            }
            StatusBarMaskRegion.RightOnly -> {
                val startX = w * 0.56f
                val rightBrush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.18f to baseColor.copy(alpha = 0.94f * alpha),
                    1f to baseColor.copy(alpha = 0.98f * alpha),
                    startX = startX,
                    endX = w
                )
                drawRect(brush = rightBrush, topLeft = Offset(startX, 0f), size = Size(w - startX, barH))
            }
            StatusBarMaskRegion.None -> Unit
        }
    }
}
