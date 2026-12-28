package com.peewee.block.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object DomainListTypes {
    const val BLOCKLIST = "BLOCKLIST"
    const val ALLOWLIST = "ALLOWLIST"
    const val CUSTOM = "CUSTOM"
}

object VerificationStatuses {
    const val VERIFIED = "VERIFIED"
    const val PENDING_REVIEW = "PENDING_REVIEW"
    const val UNVERIFIED = "UNVERIFIED"
    const val FALSE_POSITIVE_REPORTED = "FALSE_POSITIVE_REPORTED"
}

@Entity(
    tableName = "domains",
    indices = [
        Index(value = ["domain_name"], unique = true),
        Index(value = ["category"]),
        Index(value = ["list_type"])
    ]
)
data class DomainEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "domain_id")
    val domainId: Long = 0L,

    @ColumnInfo(name = "domain_name")
    val domainName: String,

    @ColumnInfo(name = "category")
    val category: String,

    @ColumnInfo(name = "source")
    val source: String,

    @ColumnInfo(name = "verification_status")
    val verificationStatus: String,

    @ColumnInfo(name = "list_type")
    val listType: String = DomainListTypes.BLOCKLIST,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "user_modified")
    val userModified: Boolean = false
)

@Entity(
    tableName = "audit_events",
    indices = [Index(value = ["timestamp"]), Index(value = ["category"])]
)
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String,
    val action: String,
    val status: String,
    val detail: String
)

@Entity(tableName = "db_metadata")
data class DbMetadataEntity(
    @PrimaryKey
    val id: Int = 1,
    val version: Int = 1,
    @ColumnInfo(name = "sha256_checksum")
    val sha256Checksum: String = "",
    @ColumnInfo(name = "entry_count")
    val entryCount: Int = 0,
    @ColumnInfo(name = "last_updated_at")
    val lastUpdatedAt: Long = 0L,
    @ColumnInfo(name = "source_name")
    val sourceName: String = "BUNDLED_OFFLINE",
    @ColumnInfo(name = "last_status")
    val lastStatus: String = "INITIALIZING"
)

@Entity(tableName = "false_positive_reports")
data class FalsePositiveReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "domain_name")
    val domainName: String,
    val note: String,
    @ColumnInfo(name = "reported_at")
    val reportedAt: Long = System.currentTimeMillis()
)
