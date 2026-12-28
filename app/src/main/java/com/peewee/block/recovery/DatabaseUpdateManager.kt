package com.peewee.block.recovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.peewee.block.PeeweeApplication
import com.peewee.block.audit.AuditCategories
import com.peewee.block.audit.AuditRepository
import com.peewee.block.database.DbMetadataDao
import com.peewee.block.database.DbMetadataEntity
import com.peewee.block.database.DomainDao
import com.peewee.block.database.DomainEntity
import com.peewee.block.database.DomainListTypes
import com.peewee.block.database.VerificationStatuses
import com.peewee.block.networkfree.LocalBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

sealed interface UpdateOutcome {
    data class Updated(val totalEntries: Int, val version: Int) : UpdateOutcome
    data class OfflineFallback(val message: String) : UpdateOutcome
    data class FailedRolledBack(val message: String) : UpdateOutcome
}

class DatabaseUpdateManager(
    private val context: Context,
    private val domainDao: DomainDao,
    private val metadataDao: DbMetadataDao,
    private val backupManager: LocalBackupManager,
    private val auditRepository: AuditRepository
) {
    companion object {
        private const val SOURCE_URL =
            "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts"
        private const val SOURCE_NAME = "STEVENBLACK_PORN_ONLY_HOSTS"
        private const val WORK_NAME = "peewee_domain_db_sync"
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun schedulePeriodicSync(enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<DatabaseSyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun syncFromTrustedSource(): UpdateOutcome = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            auditRepository.log(
                category = AuditCategories.DATABASE,
                action = "Update Skipped (Offline)",
                status = "WARNING",
                detail = "इंटरनेट उपलब्ध नहीं; ऑफ़लाइन डेटाबेस उपयोग में"
            )
            return@withContext UpdateOutcome.OfflineFallback(
                "इंटरनेट उपलब्ध नहीं है — लोकल ऑफ़लाइन डेटाबेस सुरक्षित रूप से सक्रिय है"
            )
        }

        val previousSnapshot = domainDao.getAllOnce()
        val previousMeta = metadataDao.getMetadataOnce()
        runCatching { backupManager.saveSnapshot(previousSnapshot, previousMeta?.version ?: 1) }

        return@withContext try {
            val conn = (URL(SOURCE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "GET"
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val now = System.currentTimeMillis()
            val parsedDomains = body.lineSequence()
                .mapNotNull { line ->
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("0.0.0.0 ")) return@mapNotNull null
                    val rawHost = trimmed.removePrefix("0.0.0.0 ").trim().substringBefore('#').trim()
                        .lowercase().removePrefix("www.")
                    if (rawHost.isEmpty() || rawHost == "0.0.0.0") return@mapNotNull null
                    rawHost
                }
                .distinct()
                .take(15_000)
                .map { host ->
                    DomainEntity(
                        domainName = host,
                        category = "ADULT_HOSTS",
                        source = SOURCE_NAME,
                        verificationStatus = VerificationStatuses.PENDING_REVIEW,
                        listType = DomainListTypes.BLOCKLIST,
                        createdAt = now,
                        updatedAt = now,
                        userModified = false
                    )
                }
                .toList()

            if (parsedDomains.size < 3_000) {
                throw IllegalStateException("अपडेट में अपेक्षित 3,000+ डोमेन नहीं मिले (${parsedDomains.size})")
            }

            domainDao.deleteNonUserModified()
            domainDao.insertAllIgnore(backupManager.loadBundledSeed())
            domainDao.insertAllIgnore(parsedDomains)

            val updatedAll = domainDao.getAllOnce()
            val checksum = backupManager.computeDomainsChecksum(updatedAll)
            val newVersion = (previousMeta?.version ?: 1) + 1
            metadataDao.upsert(
                DbMetadataEntity(
                    id = 1,
                    version = newVersion,
                    sha256Checksum = checksum,
                    entryCount = updatedAll.size,
                    lastUpdatedAt = now,
                    sourceName = SOURCE_NAME,
                    lastStatus = "UPDATED_VERIFIED"
                )
            )
            auditRepository.log(
                category = AuditCategories.DATABASE,
                action = "Database Updated",
                status = "SUCCESS",
                detail = "v$newVersion अपडेट पूर्ण (${updatedAll.size} डोमेन)"
            )
            UpdateOutcome.Updated(updatedAll.size, newVersion)
        } catch (ex: Exception) {
            // Automatic rollback to previous valid state
            runCatching {
                domainDao.deleteAll()
                domainDao.insertAllReplace(previousSnapshot)
                if (previousMeta != null) {
                    metadataDao.upsert(previousMeta.copy(lastStatus = "ROLLBACK_OK"))
                }
            }
            auditRepository.log(
                category = AuditCategories.DATABASE,
                action = "Update Failed & Rolled Back",
                status = "FAILURE",
                detail = ex.message ?: "अज्ञात नेटवर्क/पार्स त्रुटि"
            )
            UpdateOutcome.FailedRolledBack(
                "अपडेट विफल हुआ — पुराना मान्य डेटाबेस सुरक्षित रूप से रीस्टोर किया गया"
            )
        }
    }
}

class DatabaseSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? PeeweeApplication ?: return Result.failure()
        return when (app.container.updateManager.syncFromTrustedSource()) {
            is UpdateOutcome.Updated -> Result.success()
            is UpdateOutcome.OfflineFallback -> Result.retry()
            is UpdateOutcome.FailedRolledBack -> Result.retry()
        }
    }
}
