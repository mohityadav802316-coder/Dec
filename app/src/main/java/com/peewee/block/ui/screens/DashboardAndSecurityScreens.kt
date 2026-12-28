package com.peewee.block.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peewee.block.core.SecurityModuleInfo
import com.peewee.block.ui.GuardUiState
import com.peewee.block.ui.components.AppCard
import com.peewee.block.ui.components.AppFeatureStateBadge
import com.peewee.block.ui.components.AppOutlinedButton
import com.peewee.block.ui.components.AppPrimaryButton
import com.peewee.block.ui.components.AppScreenColumn
import com.peewee.block.ui.components.AppShieldMark
import com.peewee.block.ui.components.AppStatusTag
import com.peewee.block.ui.components.AppTopBar
import com.peewee.block.ui.components.TagTone
import com.peewee.block.ui.components.formatDateTime
import com.peewee.block.ui.navigation.Routes
import com.peewee.block.ui.theme.AppSpacing
import com.peewee.block.ui.theme.AppTheme

@Composable
fun DashboardScreen(
    state: GuardUiState,
    modules: List<SecurityModuleInfo>,
    onArmProtection: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val tokens = AppTheme.tokens
    val armed = state.settings.securityArmed
    val health = state.integrity?.overallScorePercent ?: 0
    val healthy = modules.count { it.isHealthy }
    val accessibilityOn = state.integrity?.accessibilityEnabled == true
    val hasPin = state.pinStatus.hasPin
    val isOwner = state.policyDiagnostics.isDeviceOwner

    AppScreenColumn {
        AppTopBar(
            title = "Peewee Block",
            subtitle = "Personal Guard v2.0",
            trailing = {
                AppStatusTag(
                    text = if (armed) "Armed" else "Standby",
                    tone = if (armed) TagTone.SUCCESS else TagTone.WARNING
                )
            }
        )

        AppCard(
            modifier = Modifier.testTag("dashboard_shield_card"),
            highlighted = armed
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                AppShieldMark(armed = armed, size = 88.dp)
                Text(
                    text = if (armed) "सुरक्षा चालू है" else "सुरक्षा बंद है",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (armed) {
                        "PIN-लॉक्ड सुरक्षा और लोकल मॉनिटरिंग सक्रिय है"
                    } else {
                        "PIN लॉक के साथ सुरक्षा सक्रिय करने के लिए नीचे टैप करें"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(AppSpacing.xxs))
                if (!armed) {
                    AppPrimaryButton(
                        text = if (hasPin) "सुरक्षा चालू करें" else "PIN बनाएँ और लॉक करें",
                        icon = Icons.Rounded.Lock,
                        onClick = {
                            if (hasPin) onArmProtection() else onNavigate(Routes.PIN_SECURITY)
                        },
                        modifier = Modifier.testTag("dashboard_arm_button")
                    )
                } else {
                    AppOutlinedButton(
                        text = "PIN से सुरक्षा अनलॉक / प्रबंधित करें",
                        onClick = { onNavigate(Routes.PIN_SECURITY) },
                        modifier = Modifier.testTag("dashboard_manage_pin_button")
                    )
                }
            }
        }

        AppCard(
            modifier = Modifier
                .clickable { onNavigate(Routes.INTEGRITY) }
                .testTag("dashboard_health_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "System Health",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "$health%",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.primary
                )
            }
            LinearProgressIndicator(
                progress = { health / 100f },
                color = tokens.primary,
                trackColor = tokens.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Text(
                text = "$healthy / ${modules.size} मॉड्यूल स्वस्थ • Last DB Update: ${formatDateTime(state.metadata?.lastUpdatedAt ?: 0L)}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Storage,
                label = "Domain DB",
                value = "${state.totalDomains}",
                valueColor = tokens.primary,
                onClick = { onNavigate(Routes.DOMAINS) }
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.AccessibilityNew,
                label = "Accessibility",
                value = if (accessibilityOn) "Active" else "Off",
                valueColor = if (accessibilityOn) tokens.success else tokens.warning,
                onClick = { onNavigate(Routes.ACCESSIBILITY) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Lock,
                label = "PIN Security",
                value = if (hasPin) "Set" else "Not set",
                valueColor = if (hasPin) tokens.success else tokens.warning,
                onClick = { onNavigate(Routes.PIN_SECURITY) }
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Security,
                label = "Device Owner",
                value = if (isOwner) "Owner" else "Standard",
                valueColor = if (isOwner) tokens.success else tokens.textSecondary,
                onClick = { onNavigate(Routes.SETTINGS) }
            )
        }

        val alerts = state.integrity?.alerts.orEmpty()
        if (alerts.isNotEmpty()) {
            AppCard {
                Text(
                    text = "Security Alerts (${alerts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.warning
                )
                alerts.take(3).forEach { alert ->
                    Text(
                        text = "• $alert",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        AppOutlinedButton(
            text = "Security Audit Center देखें",
            onClick = { onNavigate(Routes.AUDIT) },
            modifier = Modifier.testTag("dashboard_open_audit_button")
        )
        Spacer(Modifier.height(AppSpacing.xs))
    }
}

@Composable
fun SecurityCenterScreen(
    modules: List<SecurityModuleInfo>,
    onNavigate: (String) -> Unit
) {
    val tokens = AppTheme.tokens
    AppScreenColumn {
        AppTopBar(
            title = "Security Center",
            subtitle = "सभी मॉड्यूल की वास्तविक स्थिति व diagnostics"
        )
        modules.forEach { module ->
            AppCard(
                modifier = Modifier
                    .clickable { onNavigate(module.route) }
                    .testTag("module_card_${module.id}"),
                highlighted = module.isHealthy
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = module.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = module.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    AppStatusTag(
                        text = module.statusBadge,
                        tone = if (module.isHealthy) TagTone.SUCCESS else TagTone.WARNING
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                AppFeatureStateBadge(state = module.featureState)
            }
        }
        Spacer(Modifier.height(AppSpacing.xs))
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    onClick: () -> Unit
) {
    val tokens = AppTheme.tokens
    AppCard(modifier = modifier.clickable(onClick = onClick)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
