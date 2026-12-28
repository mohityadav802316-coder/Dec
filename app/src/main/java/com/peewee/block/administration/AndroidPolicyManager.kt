package com.peewee.block.administration

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.UserManager

data class PolicyDiagnostics(
    val isDeviceOwner: Boolean,
    val isAdminActive: Boolean,
    val isUninstallBlocked: Boolean,
    val managedBrowserPoliciesApplied: Boolean,
    val provisioningCommand: String
)

class AndroidPolicyManager(private val context: Context) {
    private val dpm: DevicePolicyManager? =
        context.getSystemService(DevicePolicyManager::class.java)
    private val adminComponent = ComponentName(context, AdminReceiver::class.java)

    private val managedBrowsers = listOf(
        "com.android.chrome",
        "com.brave.browser",
        "com.microsoft.emmx"
    )

    fun isDeviceOwner(): Boolean = dpm?.isDeviceOwnerApp(context.packageName) == true

    fun isAdminActive(): Boolean = dpm?.isAdminActive(adminComponent) == true

    fun diagnostics(): PolicyDiagnostics {
        val owner = isDeviceOwner()
        val uninstallBlocked = if (owner) {
            runCatching { dpm?.isUninstallBlocked(adminComponent, context.packageName) == true }
                .getOrDefault(false)
        } else {
            false
        }
        val browserPolicies = if (owner) {
            runCatching {
                val bundle = dpm?.getApplicationRestrictions(adminComponent, "com.android.chrome")
                bundle?.getInt("IncognitoModeAvailability", 0) == 1
            }.getOrDefault(false)
        } else {
            false
        }
        return PolicyDiagnostics(
            isDeviceOwner = owner,
            isAdminActive = isAdminActive(),
            isUninstallBlocked = uninstallBlocked,
            managedBrowserPoliciesApplied = browserPolicies,
            provisioningCommand = "adb shell dpm set-device-owner com.peewee.block/.administration.AdminReceiver"
        )
    }

    /** Applies supported Device Owner policies (NO VPN / Always-On VPN calls). */
    fun applyProtectionPolicies(enabled: Boolean): Boolean {
        val manager = dpm ?: return false
        if (!isDeviceOwner()) return false
        fun attempt(block: () -> Unit) {
            runCatching { block() }
        }
        fun restrict(key: String) = attempt {
            if (enabled) manager.addUserRestriction(adminComponent, key)
            else manager.clearUserRestriction(adminComponent, key)
        }

        attempt { manager.setUninstallBlocked(adminComponent, context.packageName, enabled) }
        restrict(UserManager.DISALLOW_SAFE_BOOT)
        restrict(UserManager.DISALLOW_ADD_USER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            restrict(UserManager.DISALLOW_CONFIG_PRIVATE_DNS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            attempt {
                manager.setUserControlDisabledPackages(
                    adminComponent,
                    if (enabled) listOf(context.packageName) else emptyList()
                )
            }
        }
        for (browserPkg in managedBrowsers) {
            attempt {
                manager.setApplicationRestrictions(
                    adminComponent,
                    browserPkg,
                    Bundle().apply {
                        if (enabled) {
                            putInt("IncognitoModeAvailability", 1)
                            putInt("InPrivateModeAvailability", 1)
                            putString("ForceGoogleSafeSearch", "true")
                        }
                    }
                )
            }
        }
        return true
    }

    fun releaseDeviceOwner(): Boolean {
        val manager = dpm ?: return false
        if (!isDeviceOwner()) return false
        applyProtectionPolicies(false)
        return runCatching {
            @Suppress("DEPRECATION")
            manager.clearDeviceOwnerApp(context.packageName)
            true
        }.getOrDefault(false)
    }
}
