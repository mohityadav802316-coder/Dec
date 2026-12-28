package com.peewee.block.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DomainDao {
    @Query("SELECT * FROM domains ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<DomainEntity>>

    @Query("SELECT * FROM domains ORDER BY domain_name ASC")
    suspend fun getAllOnce(): List<DomainEntity>

    @Query("SELECT COUNT(*) FROM domains")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM domains")
    suspend fun getTotalCountOnce(): Int

    @Query("SELECT COUNT(*) FROM domains WHERE list_type = :listType")
    fun observeCountByListType(listType: String): Flow<Int>

    @Query("SELECT DISTINCT category FROM domains ORDER BY category ASC")
    fun observeCategories(): Flow<List<String>>

    @Query("SELECT * FROM domains WHERE domain_name = :domain LIMIT 1")
    suspend fun findByDomain(domain: String): DomainEntity?

    @Query(
        """
        SELECT * FROM domains
        WHERE (:listType IS NULL OR list_type = :listType)
          AND (:category IS NULL OR category = :category)
          AND (:query = '' OR domain_name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR source LIKE '%' || :query || '%')
        ORDER BY
          CASE WHEN :sortBy = 'NAME_ASC' THEN domain_name END ASC,
          CASE WHEN :sortBy = 'UPDATED_DESC' THEN updated_at END DESC,
          domain_name ASC
        LIMIT 300
        """
    )
    fun searchDomains(
        query: String,
        listType: String?,
        category: String?,
        sortBy: String
    ): Flow<List<DomainEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(domain: DomainEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(domains: List<DomainEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(domains: List<DomainEntity>)

    @Update
    suspend fun update(domain: DomainEntity)

    @Delete
    suspend fun delete(domain: DomainEntity)

    @Query("DELETE FROM domains WHERE domain_id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM domains WHERE user_modified = 0")
    suspend fun deleteNonUserModified()

    @Query("DELETE FROM domains")
    suspend fun deleteAll()
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC LIMIT 500")
    fun observeAll(): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM audit_events WHERE category = 'AUTH' ORDER BY timestamp DESC LIMIT 20")
    fun observeAuthHistory(): Flow<List<AuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: AuditEventEntity)

    @Query("DELETE FROM audit_events")
    suspend fun clearAll()
}

@Dao
interface DbMetadataDao {
    @Query("SELECT * FROM db_metadata WHERE id = 1")
    fun observeMetadata(): Flow<DbMetadataEntity?>

    @Query("SELECT * FROM db_metadata WHERE id = 1")
    suspend fun getMetadataOnce(): DbMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: DbMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFalsePositive(report: FalsePositiveReportEntity)

    @Query("SELECT COUNT(*) FROM false_positive_reports")
    fun observeFalsePositiveCount(): Flow<Int>
}
