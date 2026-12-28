package com.peewee.block.core

import android.content.Context
import com.peewee.block.administration.AndroidPolicyManager
import com.peewee.block.audit.AuditRepository
import com.peewee.block.authentication.PinSecurityManager
import com.peewee.block.browser.BrowserProtectionManager
import com.peewee.block.database.PeeweeDatabase
import com.peewee.block.integrity.AppIntegrityMonitor
import com.peewee.block.networkfree.LocalBackupManager
import com.peewee.block.recovery.DatabaseUpdateManager
import com.peewee.block.rules.DomainRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: PeeweeDatabase = PeeweeDatabase.getInstance(appContext)
    val preferences: AppPreferences = AppPreferences(appContext)
    val backupManager: LocalBackupManager = LocalBackupManager(appContext)
    val auditRepository: AuditRepository = AuditRepository(database.auditDao())
    val domainRepository: DomainRepository = DomainRepository(
        domainDao = database.domainDao(),
        metadataDao = database.metadataDao(),
        backupManager = backupManager,
        auditRepository = auditRepository
    )
    val updateManager: DatabaseUpdateManager = DatabaseUpdateManager(
        context = appContext,
        domainDao = database.domainDao(),
        metadataDao = database.metadataDao(),
        backupManager = backupManager,
        auditRepository = auditRepository
    )
    val pinManager: PinSecurityManager = PinSecurityManager(appContext)
    val policyManager: AndroidPolicyManager = AndroidPolicyManager(appContext)
    val browserManager: BrowserProtectionManager = BrowserProtectionManager(appContext, policyManager)
    val integrityMonitor: AppIntegrityMonitor = AppIntegrityMonitor(
        context = appContext,
        policyManager = policyManager,
        pinManager = pinManager,
        domainRepository = domainRepository
    )
}
