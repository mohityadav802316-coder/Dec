package com.peewee.block.audit

import com.peewee.block.database.AuditDao
import com.peewee.block.database.AuditEventEntity
import kotlinx.coroutines.flow.Flow

object AuditCategories {
    const val PROTECTION = "PROTECTION"
    const val AUTH = "AUTH"
    const val PERMISSION = "PERMISSION"
    const val DATABASE = "DATABASE"
    const val INTEGRITY = "INTEGRITY"
    const val POLICY = "POLICY"
    const val RECOVERY = "RECOVERY"
    const val ACCESSIBILITY = "ACCESSIBILITY"
}

class AuditRepository(private val auditDao: AuditDao) {
    val allEvents: Flow<List<AuditEventEntity>> = auditDao.observeAll()
    val authHistory: Flow<List<AuditEventEntity>> = auditDao.observeAuthHistory()

    suspend fun log(
        category: String,
        action: String,
        status: String,
        detail: String
    ) {
        auditDao.insert(
            AuditEventEntity(
                timestamp = System.currentTimeMillis(),
                category = category,
                action = action,
                status = status,
                detail = detail
            )
        )
    }

    suspend fun clearAll() {
        auditDao.clearAll()
    }
}
