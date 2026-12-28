package com.peewee.block.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AccessibilityTelemetry(
    val serviceConnected: Boolean = false,
    val lastEventCategory: String = "NONE",
    val lastEventTimestamp: Long = 0L,
    val settingsEventsCount: Int = 0,
    val appInfoEventsCount: Int = 0,
    val systemUiEventsCount: Int = 0,
    val browserEventsCount: Int = 0
)

/**
 * Privacy-first Accessibility monitoring service.
 * Strictly obeys Android API limits:
 * - No webpage scraping
 * - No password field reading
 * - No private message reading
 * - No notification content storage
 * - No forced UI automation pushing the owner out of Settings
 */
class GuardAccessibilityService : AccessibilityService() {

    companion object {
        private val _telemetry = MutableStateFlow(AccessibilityTelemetry())
        val telemetry: StateFlow<AccessibilityTelemetry> = _telemetry.asStateFlow()

        fun isEnabledInSystem(context: Context): Boolean = runCatching {
            val expected = ComponentName(context, GuardAccessibilityService::class.java)
            val enabledList = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return@runCatching false
            enabledList.split(':')
                .mapNotNull { ComponentName.unflattenFromString(it) }
                .any { it == expected }
        }.getOrDefault(false)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _telemetry.update { it.copy(serviceConnected = true) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString()?.lowercase() ?: return
        val cls = event.className?.toString()?.lowercase() ?: ""
        val now = System.currentTimeMillis()

        // Privacy rule: ignore password / text content / notification body completely.
        when {
            pkg == "com.android.systemui" -> {
                val category = if (event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
                    "NOTIFICATION_SHADE"
                } else {
                    "SYSTEM_UI_QUICK_SETTINGS"
                }
                _telemetry.update {
                    it.copy(
                        lastEventCategory = category,
                        lastEventTimestamp = now,
                        systemUiEventsCount = it.systemUiEventsCount + 1
                    )
                }
            }

            pkg.contains("settings") -> {
                val isAppInfo = cls.contains("installedappdetails") || cls.contains("appinfo")
                _telemetry.update {
                    it.copy(
                        lastEventCategory = if (isAppInfo) "APP_INFO" else "SETTINGS",
                        lastEventTimestamp = now,
                        settingsEventsCount = it.settingsEventsCount + if (isAppInfo) 0 else 1,
                        appInfoEventsCount = it.appInfoEventsCount + if (isAppInfo) 1 else 0
                    )
                }
            }

            pkg.contains("chrome") || pkg.contains("brave") || pkg.contains("firefox") ||
                pkg.contains("emmx") || pkg.contains("opera") || pkg.contains("browser") -> {
                _telemetry.update {
                    it.copy(
                        lastEventCategory = "BROWSER_UI",
                        lastEventTimestamp = now,
                        browserEventsCount = it.browserEventsCount + 1
                    )
                }
            }
        }
    }

    override fun onInterrupt() {
        // Required override; no blocking operations
    }

    override fun onDestroy() {
        _telemetry.update { it.copy(serviceConnected = false) }
        super.onDestroy()
    }
}
