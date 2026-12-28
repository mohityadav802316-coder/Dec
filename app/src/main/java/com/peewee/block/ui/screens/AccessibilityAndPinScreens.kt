package com.peewee.block.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.peewee.block.R
import com.peewee.block.database.AuditEventEntity
import com.peewee.block.ui.GuardUiState
import com.peewee.block.ui.components.AppCard
import com.peewee.block.ui.components.AppOutlinedButton
import com.peewee.block.ui.components.AppPrimaryButton
import com.peewee.block.ui.components.AppRowItem
import com.peewee.block.ui.components.AppScreenColumn
import com.peewee.block.ui.components.AppStatusTag
import com.peewee.block.ui.components.AppTopBar
import com.peewee.block.ui.components.TagTone
import com.peewee.block.ui.components.appTextFieldColors
import com.peewee.block.ui.components.formatDateTime
import com.peewee.block.ui.theme.AppRadii
import com.peewee.block.ui.theme.AppSpacing
import com.peewee.block.ui.theme.AppTheme

@Composable
fun AccessibilityCenterScreen(
    state: GuardUiState,
    onGrantConsentAndOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = AppTheme.tokens
    val enabled = state.integrity?.accessibilityEnabled == true
    val tele = state.telemetry

    AppScreenColumn {
        AppTopBar(
            title = "Accessibility Center",
            subtitle = "GuardAccessibilityService • Consent Required",
            onBack = onBack
        )

        AppCard(highlighted = enabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    tint = if (enabled) tokens.success else tokens.warning
                )
                Text(
                    text = "Service Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.weight(1f))
                AppStatusTag(
                    text = if (enabled) "Enabled" else "Disabled",
                    tone = if (enabled) TagTone.SUCCESS else TagTone.WARNING
                )
            }
            Text(
                text = if (tele.serviceConnected) {
                    "Connected • Last Event: ${tele.lastEventCategory} (${formatDateTime(tele.lastEventTimestamp)})"
                } else {
                    "Android Settings में जाकर 'Peewee Block Accessibility Guard' चालू करें।"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            AppPrimaryButton(
                text = if (enabled) "Accessibility Settings खोलें" else "सहमति दें और Enable करें",
                onClick = onGrantConsentAndOpenSettings,
                modifier = Modifier.testTag("accessibility_open_settings_button")
            )
        }

        AppCard {
            Text(
                text = "Monitored Event Diagnostics",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            AppRowItem("Settings Screen Events", "${tele.settingsEventsCount}", showDivider = true, monospaceValue = true)
            AppRowItem("App Info Screen Events", "${tele.appInfoEventsCount}", showDivider = true, monospaceValue = true)
            AppRowItem("Notification / Quick Settings UI", "${tele.systemUiEventsCount}", showDivider = true, monospaceValue = true)
            AppRowItem("Supported Browser UI Events", "${tele.browserEventsCount}", showDivider = false, monospaceValue = true)
        }

        AppCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = tokens.primary
                )
                Text(
                    text = "Privacy & Android API Limits",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
            }
            Text("• पूरा webpage scrape नहीं किया जाता।", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            Text("• Password fields और निजी संदेश नहीं पढ़े जाते।", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            Text("• Notification content save नहीं किया जाता।", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            Text("• Settings से बाहर धकेलने वाला UI automation शामिल नहीं है।", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        }

        Spacer(Modifier.height(AppSpacing.xs))
    }
}

@Composable
fun PinSecurityScreen(
    state: GuardUiState,
    authHistory: List<AuditEventEntity>,
    onCreatePin: (String) -> Unit,
    onVerifyOnly: (String) -> Unit,
    onChangePin: (String, String) -> Unit,
    onArm: () -> Unit,
    onVerifyAndDisarm: (String) -> Unit,
    onStartRecovery: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = AppTheme.tokens
    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    AppScreenColumn {
        AppTopBar(
            title = "PIN & Security",
            subtitle = "Android Keystore • PBKDF2 120K Iterations",
            onBack = onBack
        )

        AppCard(highlighted = state.pinStatus.hasPin) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = tokens.primary
                )
                Text(
                    text = "PIN Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.weight(1f))
                AppStatusTag(
                    text = if (state.pinStatus.hasPin) "Keystore locked" else "Not set",
                    tone = if (state.pinStatus.hasPin) TagTone.SUCCESS else TagTone.WARNING
                )
            }
            AppRowItem(
                label = "Android Keystore Ready",
                value = if (state.pinStatus.keystoreAvailable) "Yes" else "No",
                showDivider = true,
                valueColor = if (state.pinStatus.keystoreAvailable) tokens.success else tokens.error
            )
            AppRowItem(
                label = "Failed Attempts",
                value = "${state.pinStatus.failedAttempts}",
                monospaceValue = true
            )
            if (state.pinStatus.lockoutSecondsLeft > 0L) {
                AppStatusTag(
                    text = "Lockout: ${state.pinStatus.lockoutSecondsLeft}s remaining",
                    tone = TagTone.ERROR
                )
            }
        }

        AppCard {
            OutlinedTextField(
                value = pinInput,
                onValueChange = { pinInput = it.filter(Char::isDigit) },
                singleLine = true,
                shape = RoundedCornerShape(AppRadii.field),
                label = { Text(if (state.pinStatus.hasPin) "वर्तमान PIN (6+ अंक)" else "नया PIN बनाएँ (6+ अंक)") },
                visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPin = !showPin }) {
                        Icon(
                            imageVector = if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(if (showPin) R.string.cd_pin_hide else R.string.cd_pin_show),
                            tint = tokens.textSecondary
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                colors = appTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_security_primary_input")
            )

            if (!state.pinStatus.hasPin) {
                AppPrimaryButton(
                    text = "PIN बनाएँ",
                    enabled = !state.isBusy,
                    loading = state.isBusy,
                    onClick = {
                        onCreatePin(pinInput)
                        pinInput = ""
                    },
                    modifier = Modifier.testTag("pin_create_button")
                )
            } else {
                if (state.settings.securityArmed) {
                    AppPrimaryButton(
                        text = "PIN सत्यापित करके सुरक्षा बंद करें",
                        enabled = !state.isBusy && state.pinStatus.lockoutSecondsLeft == 0L,
                        onClick = {
                            onVerifyAndDisarm(pinInput)
                            pinInput = ""
                        },
                        modifier = Modifier.testTag("pin_disarm_button")
                    )
                } else {
                    AppPrimaryButton(
                        text = "सुरक्षा लॉक चालू करें",
                        onClick = onArm,
                        modifier = Modifier.testTag("pin_arm_button")
                    )
                }
                AppOutlinedButton(
                    text = "केवल PIN सत्यापित करें",
                    enabled = !state.isBusy && state.pinStatus.lockoutSecondsLeft == 0L,
                    onClick = {
                        onVerifyOnly(pinInput)
                        pinInput = ""
                    }
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { newPinInput = it.filter(Char::isDigit) },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.field),
                    label = { Text("नया PIN (Change PIN के लिए)") },
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                AppOutlinedButton(
                    text = "PIN बदलें",
                    enabled = !state.isBusy && pinInput.length >= 6 && newPinInput.length >= 6,
                    onClick = {
                        onChangePin(pinInput, newPinInput)
                        pinInput = ""
                        newPinInput = ""
                    }
                )
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.error
                )
            }
        }

        // 24h Owner Recovery
        if (state.pinStatus.hasPin) {
            AppCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = tokens.warning
                    )
                    Text(
                        text = "Owner Recovery (24h)",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
                if (state.pinStatus.recoveryHoursLeft < 0L) {
                    Text(
                        text = "PIN भूल गए हों तो 24 घंटे का रिकवरी टाइमर शुरू करें। रीबूट होने पर टाइमर फिर से शुरू होगा।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                    AppOutlinedButton(
                        text = "24 घंटे का रिकवरी अनुरोध",
                        onClick = { showRecoveryDialog = true },
                        modifier = Modifier.testTag("pin_recovery_button")
                    )
                } else {
                    AppStatusTag(
                        text = "Recovery active: ~${state.pinStatus.recoveryHoursLeft}h left",
                        tone = TagTone.WARNING
                    )
                }
            }
        }

        // Authentication History
        AppCard {
            Text(
                text = "Authentication History",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            if (authHistory.isEmpty()) {
                Text(
                    text = "अभी कोई ऑथेंटिकेशन इवेंट नहीं है।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            } else {
                authHistory.take(8).forEachIndexed { idx, ev ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.action,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = formatDateTime(ev.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            AppStatusTag(
                                text = ev.status,
                                tone = if (ev.status == "SUCCESS") TagTone.SUCCESS else TagTone.ERROR
                            )
                        }
                        if (idx < minOf(authHistory.size, 8) - 1) {
                            HorizontalDivider(color = tokens.border, thickness = 1.dp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.xs))
    }

    if (showRecoveryDialog) {
        AlertDialog(
            containerColor = tokens.surface,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            onDismissRequest = { showRecoveryDialog = false },
            title = { Text("24 घंटे का रिकवरी अनुरोध?") },
            text = { Text("24 घंटे बिना रीबूट के बीतने पर सुरक्षा स्वतः बंद हो जाएगी।") },
            confirmButton = {
                Button(
                    onClick = {
                        showRecoveryDialog = false
                        onStartRecovery()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.warning,
                        contentColor = tokens.background
                    )
                ) { Text("शुरू करें") }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) {
                    Text("रद्द करें", color = tokens.textSecondary)
                }
            }
        )
    }
}

@Composable
internal fun DiagnosticRow(label: String, value: String) {
    AppRowItem(label = label, value = value, monospaceValue = false)
}
