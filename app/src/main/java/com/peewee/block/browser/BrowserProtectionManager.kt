package com.peewee.block.browser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.peewee.block.administration.AndroidPolicyManager
import com.peewee.block.database.DomainEntity
import com.peewee.block.rules.DomainCheckResult
import com.peewee.block.rules.DomainEngine

data class BrowserInfo(
    val packageName: String,
    val label: String,
    val supportsManagedPolicy: Boolean
)

data class BrowserProtectionSummary(
    val installedBrowsers: List<BrowserInfo>,
    val managedPoliciesSupportedCount: Int,
    val managedPoliciesActive: Boolean,
    val safeSearchNote: String
)

class BrowserProtectionManager(
    private val context: Context,
    private val policyManager: AndroidPolicyManager
) {
    private val managedPolicyPackages = setOf(
        "com.android.chrome",
        "com.brave.browser",
        "com.microsoft.emmx"
    )

    fun detectInstalledBrowsers(): List<BrowserInfo> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val pm = context.packageManager
        val resolved = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = runCatching {
                    info.loadLabel(pm).toString()
                }.getOrDefault(pkg)
                BrowserInfo(
                    packageName = pkg,
                    label = label,
                    supportsManagedPolicy = pkg in managedPolicyPackages
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getSummary(): BrowserProtectionSummary {
        val browsers = detectInstalledBrowsers()
        val diag = policyManager.diagnostics()
        return BrowserProtectionSummary(
            installedBrowsers = browsers,
            managedPoliciesSupportedCount = browsers.count { it.supportsManagedPolicy },
            managedPoliciesActive = diag.managedBrowserPoliciesApplied,
            safeSearchNote = if (diag.managedBrowserPoliciesApplied) {
                "Managed SafeSearch सक्रिय (Device Owner)"
            } else {
                "गैर-मैनेज्ड डिवाइस पर प्रत्येक ब्राउज़र में SafeSearch मैन्युअल रूप से सेट करें"
            }
        )
    }

    fun checkUrlLocally(urlOrDomain: String, rules: List<DomainEntity>): DomainCheckResult =
        DomainEngine.evaluate(urlOrDomain, rules)
}
