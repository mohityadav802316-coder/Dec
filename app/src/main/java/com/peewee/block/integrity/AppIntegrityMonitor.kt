package com.peewee.block.integrity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.peewee.block.BuildConfig
import com.peewee.block.accessibility.GuardAccessibilityService
import com.peewee.block.administration.AndroidPolicyManager
import com.peewee.block.authentication.PinSecurityManager
import com.peewee.block.rules.DomainRepository

data class IntegrityReport(
    val overallScorePercent: Int,
    val accessibilityEnabled: Boolean,
    val accessibilityConnected: Boolean,
    val notificationPermissionGranted: Boolean,
    val deviceOwnerActive: Boolean,
    val pinConfigured: Boolean,
    val keystoreReady: Boolean,
    val databaseIntegrityValid: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val deviceModel: String,
    val androidVersionLabel: String,
    val appVersionLabel: String,
    val alerts: List<String>
)

class AppIntegrityMonitor(
    private val context: Context,
    private val policyManager: AndroidPolicyManager,
    private val pinManager: PinSecurityManager,
    private val domainRepository: DomainRepository
) {
    suspend fun runDiagnostics(): IntegrityReport {
        val accessibilityEnabled = GuardAccessibilityService.isEnabledInSystem(context)
        val accessibilityConnected = GuardAccessibilityService.telemetry.value.serviceConnected
        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val deviceOwner = policyManager.isDeviceOwner()
        val pinConfigured = pinManager.hasPin()
        val keystoreReady = pinManager.isKeystoreReady()
        val dbIntegrity = domainRepository.verifyIntegrity()
        val pm = context.getSystemService(PowerManager::class.java)
        val ignoringBattery = pm?.isIgnoringBatteryOptimizations(context.packageName) == true

        val checks = listOf(
            accessibilityEnabled,
            notificationGranted,
            pinConfigured,
            keystoreReady,
            dbIntegrity,
            ignoringBattery
        )
        val score = (checks.count { it } * 100) / checks.size

        val alerts = buildList {
            if (!pinConfigured) add("PIN सेट नहीं है — सुरक्षा लॉक के लिए 6+ अंकों का PIN बनाएँ")
            if (!accessibilityEnabled) add("Accessibility Guard बंद है")
            if (!notificationGranted) add("Notification permission बंद है")
            if (!dbIntegrity) add("Database checksum जाँच आवश्यक है")
            if (!deviceOwner) add("Device Owner सक्रिय नहीं है (uninstall restriction सीमित)")
            if (!ignoringBattery) add("बैटरी ऑप्टिमाइज़ेशन से बैकग्राउंड सेवा सीमित हो सकती है")
        }

        val androidLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}"

        return IntegrityReport(
            overallScorePercent = score,
            accessibilityEnabled = accessibilityEnabled,
            accessibilityConnected = accessibilityConnected,
            notificationPermissionGranted = notificationGranted,
            deviceOwnerActive = deviceOwner,
            pinConfigured = pinConfigured,
            keystoreReady = keystoreReady,
            databaseIntegrityValid = dbIntegrity,
            ignoringBatteryOptimizations = ignoringBattery,
            deviceModel = deviceLabel,
            androidVersionLabel = androidLabel,
            appVersionLabel = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            alerts = alerts
        )
    }
}
