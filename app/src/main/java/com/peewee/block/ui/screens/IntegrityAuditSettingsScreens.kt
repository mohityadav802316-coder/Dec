package com.peewee.block.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import com.peewee.block.BuildConfig
import com.peewee.block.database.AuditEventEntity
import com.peewee.block.ui.GuardUiState
import com.peewee.block.ui.components.AppCard
import com.peewee.block.ui.components.AppOutlinedButton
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
fun IntegrityScreen(
    state: GuardUiState,
    onRefresh: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = AppTheme.tokens
    val report = state.integrity

    AppScreenColumn {
        AppTopBar(
            title = "Application Integrity",
            subtitle = "Health, Compatibility & Diagnostics",
            onBack = onBack
        )

        AppCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Overall Integrity Score",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${report?.overallScorePercent ?: 0}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.primary
                )
            }
            AppOutlinedButton(
                text = "Diagnostics फिर से चलाएँ",
                onClick = onRefresh,
                modifier = Modifier.testTag("integrity_refresh_button")
            )
        }

        AppCard {
            Text(
                text = "Permission & Service Health",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            CheckRow("Accessibility Enabled", report?.accessibilityEnabled == true, showDivider = true)
            CheckRow("Accessibility Service Connected", report?.accessibilityConnected == true, showDivider = true)
            CheckRow("Notification Permission", report?.notificationPermissionGranted == true, showDivider = true)
            CheckRow("Device Owner Policy", report?.deviceOwnerActive == true, showDivider = true)
            CheckRow("PIN Configured", report?.pinConfigured == true, showDivider = true)
            CheckRow("Android Keystore Ready", report?.keystoreReady == true, showDivider = true)
            CheckRow("Room DB SHA-256 Valid", report?.databaseIntegrityValid == true, showDivider = true)
            CheckRow("Battery Unrestricted", report?.ignoringBatteryOptimizations == true, showDivider = false)
            if (report?.ignoringBatteryOptimizations == false) {
                AppOutlinedButton(
                    text = "Battery Optimization सेटिंग्स खोलें",
                    onClick = onRequestBatteryExemption
                )
            }
        }

        AppCard {
            Text(
                text = "Compatibility Report",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            AppRowItem("Device", report?.deviceModel ?: "-", showDivider = true)
            AppRowItem("Android Version", report?.androidVersionLabel ?: "-", showDivider = true)
            AppRowItem("App Version", report?.appVersionLabel ?: BuildConfig.VERSION_NAME, showDivider = true)
            AppRowItem("VPN Dependencies", "Removed (0)", showDivider = true, valueColor = tokens.success)
            AppRowItem("Installed Browsers", "${state.browserSummary.installedBrowsers.size}", showDivider = false, monospaceValue = true)
            Text(
                text = state.browserSummary.safeSearchNote,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        AppCard {
            Text(
                text = "Database Checksum",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            Text(
                text = state.metadata?.sha256Checksum?.ifBlank { "Pending..." } ?: "Pending...",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primary
            )
            HorizontalDivider(color = tokens.border, thickness = 1.dp)
            AppRowItem("Source", state.metadata?.sourceName ?: "-", showDivider = true)
            AppRowItem("Last Status", state.metadata?.lastStatus ?: "-", showDivider = false)
        }
        Spacer(Modifier.height(AppSpacing.xs))
    }
}

@Composable
private fun CheckRow(
    label: String,
    ok: Boolean,
    showDivider: Boolean
) {
    val tokens = AppTheme.tokens
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                modifier = Modifier.weight(1f)
            )
            AppStatusTag(
                text = if (ok) "Pass" else "Attn",
                tone = if (ok) TagTone.SUCCESS else TagTone.WARNING
            )
        }
        if (showDivider) {
            HorizontalDivider(color = tokens.border, thickness = 1.dp)
        }
    }
}

@Composable
fun AuditCenterScreen(
    events: List<AuditEventEntity>,
    onClearLogs: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = AppTheme.tokens
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val filtered = remember(events, search, selectedCategory) {
        events.filter { ev ->
            val catOk = selectedCategory == null || ev.category == selectedCategory
            val qOk = search.isBlank() ||
                ev.action.contains(search, ignoreCase = true) ||
                ev.detail.contains(search, ignoreCase = true) ||
                ev.category.contains(search, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = AppSpacing.maxContentWidth)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            item {
                Spacer(Modifier.height(AppSpacing.sm))
                AppTopBar(
                    title = "Audit Center",
                    subtitle = "कोई browsing history या PIN लॉग नहीं होता",
                    onBack = onBack
                )
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    shape = RoundedCornerShape(AppRadii.field),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Security event खोजें...") },
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.primaryContainer,
                        selectedLabelColor = tokens.primary,
                        labelColor = tokens.textSecondary
                    )
                    val cats = listOf(
                        null to "All",
                        "PROTECTION" to "Protection",
                        "AUTH" to "Auth",
                        "DATABASE" to "DB",
                        "POLICY" to "Policy",
                        "RECOVERY" to "Recovery"
                    )
                    cats.forEach { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(label) },
                            colors = chipColors,
                            modifier = Modifier.heightIn(min = AppSpacing.touchMin)
                        )
                    }
                }
            }

            item {
                AppOutlinedButton(
                    text = "Audit Log साफ़ करें",
                    icon = Icons.Rounded.DeleteOutline,
                    enabled = events.isNotEmpty(),
                    isDestructive = events.isNotEmpty(),
                    onClick = { confirmClear = true }
                )
            }

            if (filtered.isEmpty()) {
                item {
                    AppCard {
                        Text(
                            text = "कोई audit event उपलब्ध नहीं है।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { ev ->
                    val tone = when (ev.status) {
                        "SUCCESS", "GRANTED" -> TagTone.SUCCESS
                        "WARNING", "INFO" -> TagTone.WARNING
                        else -> TagTone.ERROR
                    }
                    AppCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Text(
                                text = ev.action,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            AppStatusTag(text = ev.status, tone = tone)
                        }
                        Text(
                            text = ev.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                        Text(
                            text = "${ev.category} • ${formatDateTime(ev.timestamp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(AppSpacing.md)) }
        }
    }

    if (confirmClear) {
        AlertDialog(
            containerColor = tokens.surface,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            onDismissRequest = { confirmClear = false },
            title = { Text("Audit Log साफ़ करें?") },
            text = { Text("सभी स्थानीय सुरक्षा इवेंट हट जाएंगे।") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearLogs()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.error,
                        contentColor = tokens.background
                    )
                ) { Text("साफ़ करें") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("रद्द करें", color = tokens.textSecondary)
                }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    state: GuardUiState,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onReleaseDeviceOwner: () -> Unit,
    onOpenIntegrity: () -> Unit,
    onOpenAudit: () -> Unit
) {
    val tokens = AppTheme.tokens
    var confirmRelease by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    val policy = state.policyDiagnostics

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = tokens.onPrimary,
        checkedTrackColor = tokens.primary,
        uncheckedThumbColor = tokens.textSecondary,
        uncheckedTrackColor = tokens.surfaceSubtle,
        uncheckedBorderColor = tokens.border
    )

    AppScreenColumn {
        AppTopBar(
            title = "Settings & Policy",
            subtitle = "Backup, Device Owner & Privacy Controls"
        )

        AppCard {
            Text(
                text = "Preferences",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Security Notifications",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Permission व DB अपडेट अलर्ट",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = state.settings.notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    colors = switchColors
                )
            }
            HorizontalDivider(color = tokens.border, thickness = 1.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto Database Updates",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "WorkManager दैनिक अपडेट (24h)",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Switch(
                    checked = state.settings.autoUpdateEnabled,
                    onCheckedChange = onToggleAutoUpdate,
                    colors = switchColors
                )
            }
        }

        AppCard {
            Text(
                text = "Local Backup & Recovery",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            AppRowItem("Last Backup", formatDateTime(state.settings.lastBackupAt))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                AppOutlinedButton(
                    text = "Backup बनाएँ",
                    onClick = onCreateBackup,
                    modifier = Modifier.weight(1f)
                )
                AppOutlinedButton(
                    text = "Restore करें",
                    enabled = state.hasLocalBackup,
                    onClick = { confirmRestore = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AppCard(highlighted = policy.isDeviceOwner) {
            Text(
                text = "Android Device Policy Manager",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            AppRowItem(
                label = "Device Owner",
                value = if (policy.isDeviceOwner) "Active" else "Not provisioned",
                showDivider = true,
                valueColor = if (policy.isDeviceOwner) tokens.success else tokens.textSecondary
            )
            AppRowItem(
                label = "Uninstall Restriction",
                value = if (policy.isUninstallBlocked) "Enabled" else "Off",
                showDivider = true
            )
            AppRowItem(
                label = "Managed Browser Policy",
                value = if (policy.managedBrowserPoliciesApplied) "Applied" else "Off",
                showDivider = false
            )
            if (!policy.isDeviceOwner) {
                Text(
                    text = "Provision (PC + कोई account लॉग-इन न हो):\n${policy.provisioningCommand}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            } else {
                AppOutlinedButton(
                    text = if (state.settings.securityArmed) {
                        "पहले PIN से सुरक्षा बंद करें"
                    } else {
                        "Device Owner हटाएँ (Safe Release)"
                    },
                    enabled = !state.settings.securityArmed,
                    isDestructive = !state.settings.securityArmed,
                    onClick = { confirmRelease = true }
                )
            }
        }

        AppCard {
            Text(
                text = "Diagnostics & Privacy",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            AppOutlinedButton(
                text = "Application Integrity Report",
                onClick = onOpenIntegrity
            )
            AppOutlinedButton(
                text = "Security Audit Center",
                onClick = onOpenAudit
            )
            Text(
                text = "Peewee Block Personal Guard v${BuildConfig.VERSION_NAME} • Zero VPN • Local Room DB & Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
        Spacer(Modifier.height(AppSpacing.xs))
    }

    if (confirmRestore) {
        AlertDialog(
            containerColor = tokens.surface,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            onDismissRequest = { confirmRestore = false },
            title = { Text("Backup Restore करें?") },
            text = { Text("मौजूदा डोमेन डेटाबेस को पिछले लोकल बैकअप से बदल दिया जाएगा।") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestore = false
                        onRestoreBackup()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    )
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text("Cancel", color = tokens.textSecondary)
                }
            }
        )
    }

    if (confirmRelease) {
        AlertDialog(
            containerColor = tokens.surface,
            titleContentColor = tokens.textPrimary,
            textContentColor = tokens.textSecondary,
            onDismissRequest = { confirmRelease = false },
            title = { Text("Device Owner हटाएँ?") },
            text = { Text("सभी managed restrictions हट जाएंगे और ऐप सामान्य रूप से अनइंस्टॉल किया जा सकेगा।") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRelease = false
                        onReleaseDeviceOwner()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.error,
                        contentColor = tokens.background
                    )
                ) { Text("Release") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRelease = false }) {
                    Text("Cancel", color = tokens.textSecondary)
                }
            }
        )
    }
}
