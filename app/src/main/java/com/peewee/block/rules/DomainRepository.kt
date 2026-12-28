package com.peewee.block.rules

import com.peewee.block.audit.AuditCategories
import com.peewee.block.audit.AuditRepository
import com.peewee.block.database.DbMetadataDao
import com.peewee.block.database.DbMetadataEntity
import com.peewee.block.database.DomainDao
import com.peewee.block.database.DomainEntity
import com.peewee.block.database.DomainListTypes
import com.peewee.block.database.FalsePositiveReportEntity
import com.peewee.block.database.VerificationStatuses
import com.peewee.block.networkfree.LocalBackupManager
import kotlinx.coroutines.flow.Flow

sealed interface DomainActionResult {
    data class Success(val message: String) : DomainActionResult
    data class Error(val message: String) : DomainActionResult
}

class DomainRepository(
    private val domainDao: DomainDao,
    private val metadataDao: DbMetadataDao,
    private val backupManager: LocalBackupManager,
    private val auditRepository: AuditRepository
) {
    val totalCount: Flow<Int> = domainDao.observeTotalCount()
    val blocklistCount: Flow<Int> = domainDao.observeCountByListType(DomainListTypes.BLOCKLIST)
    val allowlistCount: Flow<Int> = domainDao.observeCountByListType(DomainListTypes.ALLOWLIST)
    val customCount: Flow<Int> = domainDao.observeCountByListType(DomainListTypes.CUSTOM)
    val categories: Flow<List<String>> = domainDao.observeCategories()
    val metadata: Flow<DbMetadataEntity?> = metadataDao.observeMetadata()
    val allDomains: Flow<List<DomainEntity>> = domainDao.observeAll()
    val falsePositiveCount: Flow<Int> = metadataDao.observeFalsePositiveCount()

    fun search(
        query: String,
        listType: String?,
        category: String?,
        sortBy: String
    ): Flow<List<DomainEntity>> = domainDao.searchDomains(query.trim(), listType, category, sortBy)

    suspend fun getAllOnce(): List<DomainEntity> = domainDao.getAllOnce()

    suspend fun ensureSeeded() {
        val count = domainDao.getTotalCountOnce()
        if (count > 0) return
        val seed = backupManager.loadBundledSeed()
        if (seed.isNotEmpty()) {
            domainDao.insertAllIgnore(seed)
        }
        val current = domainDao.getAllOnce()
        metadataDao.upsert(
            DbMetadataEntity(
                id = 1,
                version = 1,
                sha256Checksum = backupManager.computeDomainsChecksum(current),
                entryCount = current.size,
                lastUpdatedAt = System.currentTimeMillis(),
                sourceName = "BUNDLED_OFFLINE",
                lastStatus = "SEEDED_OFFLINE"
            )
        )
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "Seed Loaded",
            status = "SUCCESS",
            detail = "ऑफ़लाइन सीड से ${current.size} नियम लोड हुए"
        )
    }

    suspend fun addManualDomain(
        rawDomain: String,
        category: String,
        listType: String
    ): DomainActionResult {
        val normalized = DomainEngine.normalizeDomain(rawDomain)
        if (!DomainEngine.isValidDomain(normalized)) {
            return DomainActionResult.Error("सही डोमेन नाम दर्ज करें (उदा. example.com)")
        }
        if (domainDao.findByDomain(normalized) != null) {
            return DomainActionResult.Error("यह डोमेन पहले से सूची में मौजूद है")
        }
        val now = System.currentTimeMillis()
        domainDao.insertIgnore(
            DomainEntity(
                domainName = normalized,
                category = category.ifBlank { "CUSTOM" }.uppercase(),
                source = "USER_MANUAL",
                verificationStatus = VerificationStatuses.VERIFIED,
                listType = listType,
                createdAt = now,
                updatedAt = now,
                userModified = true
            )
        )
        refreshChecksum("MANUAL_ADD")
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "Domain Added",
            status = "SUCCESS",
            detail = "$listType में नया नियम जोड़ा गया"
        )
        return DomainActionResult.Success("$normalized जोड़ा गया")
    }

    suspend fun updateDomain(
        existing: DomainEntity,
        newRawDomain: String,
        newCategory: String,
        newListType: String
    ): DomainActionResult {
        val normalized = DomainEngine.normalizeDomain(newRawDomain)
        if (!DomainEngine.isValidDomain(normalized)) {
            return DomainActionResult.Error("अमान्य डोमेन नाम")
        }
        val duplicate = domainDao.findByDomain(normalized)
        if (duplicate != null && duplicate.domainId != existing.domainId) {
            return DomainActionResult.Error("यह डोमेन पहले से किसी दूसरी एंट्री में है")
        }
        domainDao.update(
            existing.copy(
                domainName = normalized,
                category = newCategory.ifBlank { "CUSTOM" }.uppercase(),
                listType = newListType,
                updatedAt = System.currentTimeMillis(),
                userModified = true
            )
        )
        refreshChecksum("MANUAL_EDIT")
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "Domain Updated",
            status = "SUCCESS",
            detail = "कस्टम नियम अपडेट किया गया"
        )
        return DomainActionResult.Success("डोमेन अपडेट किया गया")
    }

    suspend fun deleteDomain(entity: DomainEntity) {
        domainDao.delete(entity)
        refreshChecksum("MANUAL_DELETE")
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "Domain Deleted",
            status = "SUCCESS",
            detail = "${entity.listType} से नियम हटाया गया"
        )
    }

    suspend fun reportFalsePositive(domain: DomainEntity, note: String) {
        metadataDao.insertFalsePositive(
            FalsePositiveReportEntity(
                domainName = domain.domainName,
                note = note.ifBlank { "User flagged possible false positive" }
            )
        )
        domainDao.update(
            domain.copy(
                verificationStatus = VerificationStatuses.FALSE_POSITIVE_REPORTED,
                updatedAt = System.currentTimeMillis(),
                userModified = true
            )
        )
        refreshChecksum("FALSE_POSITIVE_FLAG")
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "False Positive Reported",
            status = "INFO",
            detail = "एक डोमेन को समीक्षा के लिए चिह्नित किया गया"
        )
    }

    suspend fun exportJson(): String {
        val meta = metadataDao.getMetadataOnce()
        val domains = domainDao.getAllOnce()
        return backupManager.exportToJson(domains, meta?.version ?: 1)
    }

    suspend fun importJson(jsonText: String): DomainActionResult {
        val parsed = backupManager.parseFromJson(jsonText)
        val entries = parsed.getOrElse {
            auditRepository.log(
                category = AuditCategories.DATABASE,
                action = "Import Failed",
                status = "FAILURE",
                detail = "JSON फ़ॉर्मेट मान्य नहीं है"
            )
            return DomainActionResult.Error("JSON फ़ाइल अमान्य है")
        }
        if (entries.isEmpty()) {
            return DomainActionResult.Error("फ़ाइल में कोई मान्य डोमेन नहीं मिला")
        }
        // Keep untrusted imports explicitly UNVERIFIED
        val sanitized = entries.map {
            it.copy(
                verificationStatus = if (it.source == "BUNDLED_RULES" || it.source == "USER_MANUAL") {
                    it.verificationStatus
                } else {
                    VerificationStatuses.UNVERIFIED
                }
            )
        }
        val inserted = domainDao.insertAllIgnore(sanitized).count { it != -1L }
        refreshChecksum("IMPORT_JSON")
        auditRepository.log(
            category = AuditCategories.DATABASE,
            action = "Domains Imported",
            status = "SUCCESS",
            detail = "$inserted नए डोमेन इंपोर्ट हुए (UNVERIFIED)"
        )
        return DomainActionResult.Success("$inserted नए डोमेन जोड़े गए")
    }

    suspend fun createLocalBackup(): DomainActionResult {
        val domains = domainDao.getAllOnce()
        val meta = metadataDao.getMetadataOnce()
        backupManager.saveSnapshot(domains, meta?.version ?: 1)
        auditRepository.log(
            category = AuditCategories.RECOVERY,
            action = "Backup Created",
            status = "SUCCESS",
            detail = "${domains.size} डोमेन का लोकल बैकअप सहेजा गया"
        )
        return DomainActionResult.Success("${domains.size} डोमेन का बैकअप बन गया")
    }

    suspend fun restoreLocalBackup(): DomainActionResult {
        val restored = backupManager.loadSnapshot().getOrElse {
            return DomainActionResult.Error(it.message ?: "बैकअप रीस्टोर विफल रहा")
        }
        domainDao.deleteAll()
        domainDao.insertAllReplace(restored)
        refreshChecksum("BACKUP_RESTORE")
        auditRepository.log(
            category = AuditCategories.RECOVERY,
            action = "Backup Restored",
            status = "SUCCESS",
            detail = "${restored.size} डोमेन बैकअप से रीस्टोर हुए"
        )
        return DomainActionResult.Success("${restored.size} डोमेन रीस्टोर हो गए")
    }

    suspend fun refreshChecksum(status: String) {
        val domains = domainDao.getAllOnce()
        val current = metadataDao.getMetadataOnce()
        val checksum = backupManager.computeDomainsChecksum(domains)
        metadataDao.upsert(
            DbMetadataEntity(
                id = 1,
                version = current?.version ?: 1,
                sha256Checksum = checksum,
                entryCount = domains.size,
                lastUpdatedAt = System.currentTimeMillis(),
                sourceName = current?.sourceName ?: "BUNDLED_OFFLINE",
                lastStatus = status
            )
        )
    }

    suspend fun verifyIntegrity(): Boolean {
        val meta = metadataDao.getMetadataOnce() ?: return false
        val domains = domainDao.getAllOnce()
        if (domains.size != meta.entryCount) return false
        if (meta.sha256Checksum.isBlank()) return false
        return backupManager.computeDomainsChecksum(domains) == meta.sha256Checksum
    }
}
