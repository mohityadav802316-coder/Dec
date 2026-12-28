package com.peewee.block.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.peewee.block.BuildConfig
import com.peewee.block.R
import com.peewee.block.ui.GuardUiState
import com.peewee.block.ui.components.AppCard
import com.peewee.block.ui.components.AppOutlinedButton
import com.peewee.block.ui.components.AppPrimaryButton
import com.peewee.block.ui.components.AppStatusTag
import com.peewee.block.ui.components.TagTone
import com.peewee.block.ui.components.appTextFieldColors
import com.peewee.block.ui.theme.AppRadii
import com.peewee.block.ui.theme.AppSpacing
import com.peewee.block.ui.theme.AppTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val tokens = AppTheme.tokens
    LaunchedEffect(Unit) {
        delay(1250L)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            modifier = Modifier.padding(AppSpacing.lg)
        ) {
            AppLogo(sizeDp = 96)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Personal Guard v2.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.primary
                )
            }
            Spacer(Modifier.height(AppSpacing.sm))
            Text(
                text = "v${BuildConfig.VERSION_NAME} • Privacy first",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
fun InitialSetupScreen(
    state: GuardUiState,
    onSyncDatabase: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onGrantAccessibilityConsent: () -> Unit,
    onRequestNotifications: () -> Unit,
    onCreatePin: (String) -> Unit,
    onFinishSetup: () -> Unit
) {
    val tokens = AppTheme.tokens
    var pinInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }

    val accEnabled = state.integrity?.accessibilityEnabled == true
    val notifGranted = state.integrity?.notificationPermissionGranted == true
    val hasPin = state.pinStatus.hasPin

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = AppSpacing.maxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                AppLogo(sizeDp = 48)
                Column {
                    Text(
                        text = "Peewee Block",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Setup • चार छोटे कदम",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            AppCard {
                Text(
                    text = "Privacy",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "PIN कभी सादे रूप में सेव नहीं होता। Accessibility Guard निजी संदेश या notification content नहीं पढ़ता।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }

            AppCard {
                SetupStepHeader(
                    title = "1. Domain Database",
                    status = "${state.totalDomains} entries",
                    tone = TagTone.PRIMARY
                )
                Text(
                    text = "इंटरनेट होने पर source domains डाउनलोड करें; ऑफ़लाइन होने पर bundled database काम करेगा।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                AppOutlinedButton(
                    text = "Database डाउनलोड / अपडेट करें",
                    onClick = onSyncDatabase,
                    enabled = !state.isBusy,
                    loading = state.isBusy,
                    modifier = Modifier.testTag("setup_sync_db_button")
                )
            }

            AppCard(highlighted = accEnabled) {
                SetupStepHeader(
                    title = "2. Accessibility Guard",
                    status = if (accEnabled) "चालू" else null,
                    tone = TagTone.SUCCESS
                )
                Text(
                    text = "केवल सहमति के बाद Settings, App Info, System UI और समर्थित Browser के events देखता है।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                AppOutlinedButton(
                    text = if (accEnabled) "Accessibility चालू है (बदलें)" else "सहमति दें और Accessibility खोलें",
                    onClick = {
                        onGrantAccessibilityConsent()
                        onOpenAccessibility()
                    },
                    modifier = Modifier.testTag("setup_accessibility_button")
                )
            }

            AppCard(highlighted = notifGranted) {
                SetupStepHeader(
                    title = "3. Notifications",
                    status = if (notifGranted) "Allowed" else null,
                    tone = TagTone.SUCCESS
                )
                Text(
                    text = "Permission, Integrity और Database update alerts के लिए।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                AppOutlinedButton(
                    text = if (notifGranted) "अनुमति मिल चुकी है" else "Notification अनुमति दें",
                    onClick = onRequestNotifications,
                    modifier = Modifier.testTag("setup_notifications_button")
                )
            }

            AppCard(highlighted = hasPin) {
                SetupStepHeader(
                    title = "4. Security PIN",
                    status = if (hasPin) "Set" else null,
                    tone = TagTone.SUCCESS
                )
                Text(
                    text = if (hasPin) "Android Keystore + PBKDF2 सुरक्षा के साथ PIN सेट है।" else "कम से कम 6 अंक।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                if (!hasPin) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        shape = RoundedCornerShape(AppRadii.field),
                        label = { Text("नया PIN") },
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
                            .testTag("setup_pin_field")
                    )
                    AppOutlinedButton(
                        text = "PIN सुरक्षित सेव करें",
                        enabled = !state.isBusy && pinInput.length >= 6,
                        onClick = {
                            onCreatePin(pinInput)
                            pinInput = ""
                        },
                        modifier = Modifier.testTag("setup_save_pin_button")
                    )
                }
            }

            state.errorMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.error
                )
            }

            AppPrimaryButton(
                text = "Dashboard खोलें",
                onClick = onFinishSetup,
                enabled = hasPin && !state.isBusy,
                modifier = Modifier.testTag("finish_setup_button")
            )
            Spacer(Modifier.height(AppSpacing.xs))
        }
    }
}

@Composable
private fun SetupStepHeader(
    title: String,
    status: String?,
    tone: TagTone
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (status != null) {
            AppStatusTag(text = status, tone = tone)
        }
    }
}

@Composable
private fun AppLogo(sizeDp: Int) {
    Image(
        painter = painterResource(id = R.drawable.ic_launcher_v2_1798428759215),
        contentDescription = stringResource(R.string.cd_app_logo),
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp / 4).dp))
    )
}
