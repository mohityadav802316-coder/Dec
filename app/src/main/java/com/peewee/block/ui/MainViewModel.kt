package com.peewee.block.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peewee.block.PeeweeApplication
import com.peewee.block.accessibility.AccessibilityTelemetry
import com.peewee.block.accessibility.GuardAccessibilityService
import com.peewee.block.administration.PolicyDiagnostics
import com.peewee.block.audit.AuditCategories
import com.peewee.block.authentication.PinStatusSnapshot
import com.peewee.block.browser.BrowserProtectionSummary
import com.peewee.block.core.AppContainer
import com.peewee.block.core.AppSettingsData
import com.peewee.block.core.FeatureState
import com.peewee.block.core.SecurityModuleInfo
import com.peewee.block.database.AuditEventEntity
import com.peewee.block.database.DbMetadataEntity
import com.peewee.block.database.DomainEntity
import com.peewee.block.integrity.IntegrityReport
import com.peewee.block.recovery.UpdateOutcome
import com.peewee.block.rules.DomainActionResult
import com.peewee.block.rules.DomainCheckResult
import com.peewee.block.ui.navigation.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DomainFilterQuery(
    val query: String = "",
    val listType: String? = null,
    val category: String? = null,
    val sortBy: String = "UPDATED_DESC"
)

data class GuardUiState(
    val settings: AppSettingsData = AppSettingsData(),
    val totalDomains: Int = 0,
    val blocklistCount: Int = 0,
    val allowlistCount: Int = 0,
    val customCount: Int = 0,
    val falsePositiveCount: Int = 0,
    val metadata: DbMetadataEntity? = null,
    val categories: List<String> = emptyList(),
    val telemetry: AccessibilityTelemetry = AccessibilityTelemetry(),
    val pinStatus: PinStatusSnapshot = PinStatusSnapshot(false, 0, 0L, -1L, false),
    val policyDiagnostics: PolicyDiagnostics = PolicyDiagnostics(false, false, false, false, ""),
    val browserSummary: BrowserProtectionSummary = BrowserProtectionSummary(emptyList(), 0, false, ""),
    val integrity: IntegrityReport? = null,
    val lastUrlCheck: DomainCheckResult? = null,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
    val hasLocalBackup: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container: AppContainer = (application as PeeweeApplication).container

    private val _domainFilter = MutableStateFlow(DomainFilterQuery())
    val domainFilter: StateFlow<DomainFilterQuery> = _domainFilter.asStateFlow()

    val filteredDomains: StateFlow<List<DomainEntity>> = _domainFilter
        .flatMapLatest { f ->
            container.domainRepository.search(f.query, f.listType, f.category, f.sortBy)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditEvents: StateFlow<List<AuditEventEntity>> = container.auditRepository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val authHistory: StateFlow<List<AuditEventEntity>> = container.auditRepository.authHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(GuardUiState())
    val uiState: StateFlow<GuardUiState> = _uiState.asStateFlow()

    private var lockoutJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                container.preferences.settingsFlow,
                container.domainRepository.totalCount,
                container.domainRepository.blocklistCount,
                container.domainRepository.allowlistCount,
                container.domainRepository.customCount
            ) { settings, total, block, allow, custom ->
                arrayOf(settings, total, block, allow, custom)
            }.collect { arr ->
                _uiState.update {
                    it.copy(
                        settings = arr[0] as AppSettingsData,
                        totalDomains = arr[1] as Int,
                        blocklistCount = arr[2] as Int,
                        allowlistCount = arr[3] as Int,
                        customCount = arr[4] as Int
                    )
                }
            }
        }

        viewModelScope.launch {
            container.domainRepository.metadata.collect { meta ->
                _uiState.update { it.copy(metadata = meta) }
            }
        }

        viewModelScope.launch {
            container.domainRepository.categories.collect { cats ->
                _uiState.update { it.copy(categories = cats) }
            }
        }

        viewModelScope.launch {
            container.domainRepository.falsePositiveCount.collect { fp ->
                _uiState.update { it.copy(falsePositiveCount = fp) }
            }
        }

        viewModelScope.launch {
            GuardAccessibilityService.telemetry.collect { tele ->
                _uiState.update { it.copy(telemetry = tele) }
            }
        }

        refreshSystemState()
    }

    fun refreshSystemState() {
        viewModelScope.launch(Dispatchers.IO) {
            val pinSnap = container.pinManager.snapshot()
            val policyDiag = container.policyManager.diagnostics()
            val browserSummary = container.browserManager.getSummary()
            val integrity = container.integrityMonitor.runDiagnostics()
            val hasBackup = container.backupManager.hasSnapshot()

            if (pinSnap.recoveryHoursLeft == 0L && _uiState.value.settings.securityArmed) {
                container.policyManager.applyProtectionPolicies(false)
                container.pinManager.clearAllPinData()
                container.preferences.setSecurityArmed(false)
                container.auditRepository.log(
                    category = AuditCategories.RECOVERY,
                    action = "24h Recovery Completed",
                    status = "SUCCESS",
                    detail = "24 घंटे पूरे होने पर सुरक्षा स्वतः बंद की गई"
                )
            }

            _uiState.update {
                it.copy(
                    pinStatus = container.pinManager.snapshot(),
                    policyDiagnostics = policyDiag,
                    browserSummary = browserSummary,
                    integrity = integrity,
                    hasLocalBackup = hasBackup
                )
            }
            if (pinSnap.lockoutSecondsLeft > 0L) startLockoutTicker()
        }
    }

    private fun startLockoutTicker() {
        if (lockoutJob?.isActive == true) return
        lockoutJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val snap = container.pinManager.snapshot()
                _uiState.update { it.copy(pinStatus = snap) }
                if (snap.lockoutSecondsLeft <= 0L) break
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun updateDomainFilter(
        query: String = _domainFilter.value.query,
        listType: String? = _domainFilter.value.listType,
        category: String? = _domainFilter.value.category,
        sortBy: String = _domainFilter.value.sortBy
    ) {
        _domainFilter.value = DomainFilterQuery(query, listType, category, sortBy)
    }

    fun buildModulesList(): List<SecurityModuleInfo> {
        val st = _uiState.value
        val integrity = st.integrity
        return listOf(
            SecurityModuleInfo(
                id = "domain_engine",
                title = "Domain Engine",
                subtitle = "${st.totalDomains} Local Entries",
                description = "Room database, exact/subdomain match, allowlist, blocklist, import/export.",
                featureState = FeatureState.IMPLEMENTED,
                isHealthy = st.totalDomains > 0 && (integrity?.databaseIntegrityValid != false),
                statusBadge = if (st.totalDomains >= 3000) "3K+ LOADED" else "${st.totalDomains} RULES",
                route = Routes.DOMAINS
            ),
            SecurityModuleInfo(
                id = "accessibility_guard",
                title = "Accessibility Guard",
                subtitle = "Privacy-First Monitoring",
                description = "Settings, App Info, System UI और Browser events (बिना scraping/forced kick के)।",
                featureState = FeatureState.PARTIALLY_IMPLEMENTED,
                isHealthy = integrity?.accessibilityEnabled == true,
                statusBadge = if (integrity?.accessibilityEnabled == true) "ACTIVE" else "DISABLED",
                route = Routes.ACCESSIBILITY
            ),
            SecurityModuleInfo(
                id = "browser_protection",
                title = "Browser Protection",
                subtitle = "${st.browserSummary.installedBrowsers.size} Browsers Detected",
                description = "In-app URL check, compatibility report, SafeSearch & managed policies.",
                featureState = FeatureState.PARTIALLY_IMPLEMENTED,
                isHealthy = true,
                statusBadge = if (st.browserSummary.managedPoliciesActive) "MANAGED" else "LOCAL CHECK",
                route = Routes.DOMAINS
            ),
            SecurityModuleInfo(
                id = "app_integrity",
                title = "App Integrity",
                subtitle = "Health ${integrity?.overallScorePercent ?: 0}%",
                description = "Permissions, service health, DB checksum, battery & Android 16 diagnostics.",
                featureState = FeatureState.IMPLEMENTED,
                isHealthy = (integrity?.overallScorePercent ?: 0) >= 66,
                statusBadge = "${integrity?.overallScorePercent ?: 0}%",
                route = Routes.INTEGRITY
            ),
            SecurityModuleInfo(
                id = "pin_security",
                title = "PIN Security",
                subtitle = "Keystore + PBKDF2",
                description = "6+ digit salted hash, constant-time verify, progressive lockout & 24h recovery.",
                featureState = FeatureState.IMPLEMENTED,
                isHealthy = st.pinStatus.hasPin && st.pinStatus.keystoreAvailable,
                statusBadge = if (st.pinStatus.hasPin) "CONFIGURED" else "NOT SET",
                route = Routes.PIN_SECURITY
            ),
            SecurityModuleInfo(
                id = "android_policy",
                title = "Android Policy & Uninstall",
                subtitle = if (st.policyDiagnostics.isDeviceOwner) "Device Owner Active" else "Standard Mode",
                description = "Official DevicePolicyManager restrictions & owner-controlled release.",
                featureState = FeatureState.IMPLEMENTED,
                isHealthy = st.policyDiagnostics.isDeviceOwner,
                statusBadge = if (st.policyDiagnostics.isDeviceOwner) "OWNER" else "STANDARD",
                route = Routes.SETTINGS
            ),
            SecurityModuleInfo(
                id = "audit_recovery",
                title = "Recovery & Audit",
                subtitle = "Local Backup & Event Log",
                description = "SHA-256 rollback updates, JSON backup/restore, privacy-safe event history.",
                featureState = FeatureState.IMPLEMENTED,
                isHealthy = true,
                statusBadge = if (st.hasLocalBackup) "BACKUP OK" else "READY",
                route = Routes.AUDIT
            )
        )
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            container.preferences.setOnboardingCompleted(true)
            container.auditRepository.log(
                category = AuditCategories.PROTECTION,
                action = "Setup Completed",
                status = "SUCCESS",
                detail = "प्रारंभिक सेटअप पूर्ण हुआ"
            )
            refreshSystemState()
        }
    }

    fun setAccessibilityConsent(accepted: Boolean) {
        viewModelScope.launch {
            container.preferences.setAccessibilityConsent(accepted)
            container.auditRepository.log(
                category = AuditCategories.PERMISSION,
                action = "Accessibility Consent",
                status = if (accepted) "GRANTED" else "DECLINED",
                detail = "उपयोगकर्ता ने Accessibility सहमति अपडेट की"
            )
        }
    }

    fun createPin(pin: String, onSuccess: () -> Unit = {}) {
        if (pin.length < 6 || !pin.all { it.isDigit() }) {
            _uiState.update { it.copy(errorMessage = "PIN कम से कम 6 अंकों का होना चाहिए") }
            return
        }
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.Default) { container.pinManager.createOrResetPin(pin) }
            container.auditRepository.log(
                category = AuditCategories.AUTH,
                action = "PIN Created",
                status = if (ok) "SUCCESS" else "FAILURE",
                detail = if (ok) "Android Keystore सुरक्षा के साथ नया PIN सेट हुआ" else "Keystore त्रुटि"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (ok) "PIN सुरक्षित रूप से सेव हो गया" else null,
                    errorMessage = if (!ok) "PIN सेव नहीं हो सका" else null
                )
            }
            refreshSystemState()
            if (ok) onSuccess()
        }
    }

    fun changePin(currentPin: String, newPin: String) {
        if (newPin.length < 6 || !newPin.all { it.isDigit() }) {
            _uiState.update { it.copy(errorMessage = "नया PIN कम से कम 6 अंकों का हो") }
            return
        }
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.Default) {
                container.pinManager.changePin(currentPin, newPin)
            }
            container.auditRepository.log(
                category = AuditCategories.AUTH,
                action = "PIN Changed",
                status = if (ok) "SUCCESS" else "FAILURE",
                detail = if (ok) "PIN सफलतापूर्वक बदला गया" else "वर्तमान PIN गलत था"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (ok) "PIN अपडेट हो गया" else null,
                    errorMessage = if (!ok) "वर्तमान PIN गलत है" else null
                )
            }
            refreshSystemState()
        }
    }

    fun armProtection() {
        if (!container.pinManager.hasPin()) {
            _uiState.update { it.copy(errorMessage = "पहले 6+ अंकों का PIN बनाएँ") }
            return
        }
        viewModelScope.launch {
            container.preferences.setSecurityArmed(true)
            val policyApplied = container.policyManager.applyProtectionPolicies(true)
            container.auditRepository.log(
                category = AuditCategories.PROTECTION,
                action = "Protection Enabled",
                status = "SUCCESS",
                detail = if (policyApplied) "Security ON + Device Owner policies सक्रिय" else "Security ON (Standard mode)"
            )
            _uiState.update { it.copy(feedbackMessage = "Peewee Block सुरक्षा चालू है") }
            refreshSystemState()
        }
    }

    fun verifyPinAndDisarm(pin: String) {
        val lockout = container.pinManager.lockoutSecondsLeft()
        if (lockout > 0L) {
            _uiState.update { it.copy(errorMessage = "$lockout सेकंड बाद फिर प्रयास करें") }
            startLockoutTicker()
            return
        }
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val verified = withContext(Dispatchers.Default) { container.pinManager.verifyPin(pin) }
            if (verified) {
                container.policyManager.applyProtectionPolicies(false)
                container.preferences.setSecurityArmed(false)
                container.pinManager.cancelRecoveryTimer()
                container.auditRepository.log(
                    category = AuditCategories.PROTECTION,
                    action = "Protection Disabled",
                    status = "SUCCESS",
                    detail = "PIN सत्यापन के बाद सुरक्षा बंद की गई"
                )
                _uiState.update {
                    it.copy(isBusy = false, feedbackMessage = "PIN सत्यापित — सुरक्षा बंद कर दी गई")
                }
            } else {
                container.auditRepository.log(
                    category = AuditCategories.AUTH,
                    action = "PIN Verification Failed",
                    status = "FAILURE",
                    detail = "गलत PIN प्रयास दर्ज किया गया"
                )
                val nextLockout = container.pinManager.lockoutSecondsLeft()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = if (nextLockout > 0L) {
                            "गलत PIN — $nextLockout सेकंड का लॉकआउट"
                        } else {
                            "गलत PIN दर्ज किया गया"
                        }
                    )
                }
                if (nextLockout > 0L) startLockoutTicker()
            }
            refreshSystemState()
        }
    }

    fun verifyPinOnly(pin: String) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.Default) { container.pinManager.verifyPin(pin) }
            container.auditRepository.log(
                category = AuditCategories.AUTH,
                action = "PIN Check",
                status = if (ok) "SUCCESS" else "FAILURE",
                detail = if (ok) "PIN जाँच सफल" else "PIN जाँच विफल"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (ok) "PIN बिल्कुल सही है" else null,
                    errorMessage = if (!ok) "गलत PIN" else null
                )
            }
            refreshSystemState()
        }
    }

    fun startRecovery() {
        viewModelScope.launch {
            container.pinManager.startRecoveryTimer()
            container.auditRepository.log(
                category = AuditCategories.RECOVERY,
                action = "24h Recovery Requested",
                status = "WARNING",
                detail = "रीबूट होने पर टाइमर फिर से शुरू होगा"
            )
            _uiState.update { it.copy(feedbackMessage = "24 घंटे का रिकवरी टाइमर शुरू हुआ") }
            refreshSystemState()
        }
    }

    fun addDomain(rawDomain: String, category: String, listType: String) {
        viewModelScope.launch {
            when (val res = container.domainRepository.addManualDomain(rawDomain, category, listType)) {
                is DomainActionResult.Success -> _uiState.update { it.copy(feedbackMessage = res.message) }
                is DomainActionResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
            refreshSystemState()
        }
    }

    fun editDomain(entity: DomainEntity, newDomain: String, newCategory: String, newListType: String) {
        viewModelScope.launch {
            when (val res = container.domainRepository.updateDomain(entity, newDomain, newCategory, newListType)) {
                is DomainActionResult.Success -> _uiState.update { it.copy(feedbackMessage = res.message) }
                is DomainActionResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
            refreshSystemState()
        }
    }

    fun deleteDomain(entity: DomainEntity) {
        viewModelScope.launch {
            container.domainRepository.deleteDomain(entity)
            _uiState.update { it.copy(feedbackMessage = "${entity.domainName} हटाया गया") }
            refreshSystemState()
        }
    }

    fun reportFalsePositive(entity: DomainEntity) {
        viewModelScope.launch {
            container.domainRepository.reportFalsePositive(entity, "Reported via Domain Manager")
            _uiState.update { it.copy(feedbackMessage = "False positive रिपोर्ट सेव हुई") }
            refreshSystemState()
        }
    }

    fun checkUrl(input: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rules = container.domainRepository.getAllOnce()
            val result = container.browserManager.checkUrlLocally(input, rules)
            _uiState.update { it.copy(lastUrlCheck = result) }
        }
    }

    fun syncDomainDatabase() {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            when (val outcome = container.updateManager.syncFromTrustedSource()) {
                is UpdateOutcome.Updated -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "डेटाबेस v${outcome.version} अपडेट हुआ (${outcome.totalEntries} डोमेन)"
                        )
                    }
                }
                is UpdateOutcome.OfflineFallback -> {
                    _uiState.update { it.copy(isBusy = false, errorMessage = outcome.message) }
                }
                is UpdateOutcome.FailedRolledBack -> {
                    _uiState.update { it.copy(isBusy = false, errorMessage = outcome.message) }
                }
            }
            refreshSystemState()
        }
    }

    suspend fun exportDomainsJson(): String = withContext(Dispatchers.IO) {
        container.domainRepository.exportJson()
    }

    fun importDomainsJson(json: String) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = container.domainRepository.importJson(json)) {
                is DomainActionResult.Success -> _uiState.update {
                    it.copy(isBusy = false, feedbackMessage = res.message)
                }
                is DomainActionResult.Error -> _uiState.update {
                    it.copy(isBusy = false, errorMessage = res.message)
                }
            }
            refreshSystemState()
        }
    }

    fun createLocalBackup() {
        viewModelScope.launch {
            when (val res = container.domainRepository.createLocalBackup()) {
                is DomainActionResult.Success -> {
                    container.preferences.setLastBackupAt(System.currentTimeMillis())
                    _uiState.update { it.copy(feedbackMessage = res.message) }
                }
                is DomainActionResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
            refreshSystemState()
        }
    }

    fun restoreLocalBackup() {
        viewModelScope.launch {
            when (val res = container.domainRepository.restoreLocalBackup()) {
                is DomainActionResult.Success -> _uiState.update { it.copy(feedbackMessage = res.message) }
                is DomainActionResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
            refreshSystemState()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.setNotificationsEnabled(enabled)
        }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.setAutoUpdateEnabled(enabled)
            container.updateManager.schedulePeriodicSync(enabled)
            container.auditRepository.log(
                category = AuditCategories.DATABASE,
                action = "Auto Update Changed",
                status = "INFO",
                detail = if (enabled) "दैनिक WorkManager अपडेट चालू" else "ऑटो अपडेट बंद"
            )
        }
    }

    fun releaseDeviceOwner() {
        viewModelScope.launch {
            val ok = container.policyManager.releaseDeviceOwner()
            container.auditRepository.log(
                category = AuditCategories.POLICY,
                action = "Device Owner Release",
                status = if (ok) "SUCCESS" else "FAILURE",
                detail = if (ok) "ओनर कंट्रोल से Device Owner हटाया गया" else "Device Owner सक्रिय नहीं था"
            )
            _uiState.update {
                it.copy(
                    feedbackMessage = if (ok) "Device Owner हटा दिया गया" else null,
                    errorMessage = if (!ok) "Device Owner हटाया नहीं जा सका" else null
                )
            }
            refreshSystemState()
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            container.auditRepository.clearAll()
            _uiState.update { it.copy(feedbackMessage = "Audit log साफ़ कर दिया गया") }
        }
    }
}
