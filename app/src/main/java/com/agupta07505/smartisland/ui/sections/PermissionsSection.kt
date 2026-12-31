/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.sections

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.ui.PermissionCard
import com.agupta07505.smartisland.ui.SettingsCard
import com.agupta07505.smartisland.ui.SettingsDescription
import com.agupta07505.smartisland.ui.components.InfoDescriptionButton
import com.agupta07505.smartisland.ui.components.StatusBadgePill
import com.agupta07505.smartisland.ui.components.TonalIconBadge
import com.agupta07505.smartisland.ui.semanticColors
import com.agupta07505.smartisland.util.OemAutostartUtil
import com.agupta07505.smartisland.util.safeStartActivity
import kotlinx.coroutines.CoroutineScope

@Composable
fun PermissionsSection(
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    batteryIgnored: Boolean = false,
    bluetoothGranted: Boolean = false,
    onOverlayClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onBatteryClick: () -> Unit,
    onBluetoothClick: () -> Unit = {},
    onRefreshPermissions: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOemAutostartEnabledState = remember { mutableStateOf(batteryIgnored) }
    val isOverlayWarningDisabledState = remember { mutableStateOf(false) }

    var writeSettingsGranted by remember { mutableStateOf(Settings.System.canWrite(context)) }
    var dndAccessGranted by remember { mutableStateOf(isDndPolicyGranted(context)) }
    var usageAccessGranted by remember { mutableStateOf(isUsageStatsGranted(context)) }

    // Re-read every permission whenever the user returns from system settings
    val permLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(permLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                writeSettingsGranted = Settings.System.canWrite(context)
                dndAccessGranted = isDndPolicyGranted(context)
                usageAccessGranted = isUsageStatsGranted(context)
                onRefreshPermissions()
            }
        }
        permLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { permLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NativeDirectSetupCard(
            context = context,
            coreReady = overlayGranted && notificationGranted
        )

        PermissionCard(
            title = stringResource(R.string.perm_accessibility_title),
            description = stringResource(R.string.perm_accessibility_desc),
            granted = overlayGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = onOverlayClick
        )

        PermissionCard(
            title = stringResource(R.string.perm_notification_title),
            description = stringResource(R.string.perm_notification_desc),
            granted = notificationGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = onNotificationClick
        )

        PermissionCard(
            title = "Modify system settings",
            description = "Directly controls screen brightness, auto-rotate, and Wi-Fi hotspot without any external app.",
            granted = writeSettingsGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.safeStartActivity(intent, "Could not open Modify System Settings")
            }
        )

        PermissionCard(
            title = stringResource(R.string.perm_bluetooth_title),
            description = stringResource(R.string.perm_bluetooth_desc),
            granted = bluetoothGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = onBluetoothClick
        )

        PermissionCard(
            title = stringResource(R.string.perm_battery_title),
            description = stringResource(R.string.perm_battery_desc),
            granted = batteryIgnored,
            buttonText = stringResource(R.string.btn_grant),
            onClick = onBatteryClick
        )

        PermissionCard(
            title = "Do Not Disturb access",
            description = "Lets the island toggle silent mode and DND directly from quick utilities.",
            granted = dndAccessGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.safeStartActivity(intent, "Could not open Do Not Disturb settings")
            }
        )

        PermissionCard(
            title = "Usage access",
            description = "Optional: improves foreground app detection for per-app hide rules and live island behavior.",
            granted = usageAccessGranted,
            buttonText = stringResource(R.string.btn_grant),
            onClick = {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.safeStartActivity(intent, "Could not open Usage Access settings")
            }
        )

        OverlayWarningCard(
            context = context,
            isOverlayWarningDisabledState = isOverlayWarningDisabledState
        )

        OemAutostartCard(
            context = context,
            scope = scope,
            isOemAutostartEnabledState = isOemAutostartEnabledState
        )
    }
}

private fun isDndPolicyGranted(context: Context): Boolean = runCatching {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
    nm?.isNotificationPolicyAccessGranted == true
}.getOrDefault(false)

@Suppress("DEPRECATION")
private fun isUsageStatsGranted(context: Context): Boolean = runCatching {
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as? android.app.AppOpsManager
        ?: return@runCatching false
    val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        ops.unsafeCheckOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    } else {
        ops.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
    }
    mode == android.app.AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

@Composable
private fun NativeDirectSetupCard(
    context: Context,
    coreReady: Boolean
) {
    val semantic = MaterialTheme.semanticColors
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TonalIconBadge(
                    icon = Icons.Rounded.CheckCircle,
                    tint = if (coreReady) semantic.success else MaterialTheme.colorScheme.primary,
                    containerColor = if (coreReady) semantic.successContainer
                    else MaterialTheme.colorScheme.primaryContainer
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Built-In Native Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadgePill(
                        text = if (coreReady) "Standalone Active" else "No Extra App Needed",
                        containerColor = if (coreReady) semantic.successContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (coreReady) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        dotColor = if (coreReady) semantic.success else MaterialTheme.colorScheme.secondary
                    )
                }
            }
            SettingsDescription(
                "All features — True Liquid Glass, Hide Status Bar, Quick Toggles, and App Face ID — run directly inside Smart Island without Shizuku or any external helper app."
            )
            if (!coreReady) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.safeStartActivity(intent, "Could not open App Info")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Open App Info (Allow Restricted Settings)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayWarningCard(
    context: Context,
    isOverlayWarningDisabledState: MutableState<Boolean>
) {
    var isOverlayWarningDisabled by isOverlayWarningDisabledState
    val semantic = MaterialTheme.semanticColors
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TonalIconBadge(
                        icon = if (isOverlayWarningDisabled) Icons.Rounded.CheckCircle else Icons.Rounded.VisibilityOff,
                        tint = if (isOverlayWarningDisabled) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = if (isOverlayWarningDisabled) semantic.successContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.perm_overlay_warning_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isOverlayWarningDisabled) {
                            StatusBadgePill(
                                text = stringResource(R.string.perm_status_configured),
                                containerColor = semantic.successContainer,
                                contentColor = semantic.onSuccessContainer,
                                dotColor = semantic.success
                            )
                        }
                    }
                    InfoDescriptionButton(
                        title = stringResource(R.string.perm_oem_autostart_title),
                        description = stringResource(R.string.perm_oem_autostart_desc)
                    )
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = {
                        isOverlayWarningDisabled = true
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, "android")
                        }
                        context.safeStartActivity(
                            intent,
                            context.getString(R.string.toast_cannot_open_notification_settings)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(if (isOverlayWarningDisabled) R.string.btn_open else R.string.perm_btn_hide_alert),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            SettingsDescription(stringResource(R.string.perm_overlay_warning_desc))
        }
    }
}

@Composable
private fun OemAutostartCard(
    context: Context,
    scope: CoroutineScope,
    isOemAutostartEnabledState: MutableState<Boolean>
) {
    var isOemAutostartEnabled by isOemAutostartEnabledState
    val semantic = MaterialTheme.semanticColors
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TonalIconBadge(
                        icon = if (isOemAutostartEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Build,
                        tint = if (isOemAutostartEnabled) semantic.success else MaterialTheme.colorScheme.tertiary,
                        containerColor = if (isOemAutostartEnabled) semantic.successContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.perm_oem_autostart_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isOemAutostartEnabled) {
                            StatusBadgePill(
                                text = stringResource(R.string.perm_status_configured),
                                containerColor = semantic.successContainer,
                                contentColor = semantic.onSuccessContainer,
                                dotColor = semantic.success
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = {
                        isOemAutostartEnabled = true
                        OemAutostartUtil.openAutostartSettings(context)
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.perm_btn_fix_kills), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun SetupOption(
    title: String,
    description: String,
    buttonText: String,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            InfoDescriptionButton(title = title, description = description)
        }
        if (filled) {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = buttonText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        } else {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = buttonText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
