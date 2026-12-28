package com.peewee.block.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DomainEntity::class,
        AuditEventEntity::class,
        DbMetadataEntity::class,
        FalsePositiveReportEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PeeweeDatabase : RoomDatabase() {
    abstract fun domainDao(): DomainDao
    abstract fun auditDao(): AuditDao
    abstract fun metadataDao(): DbMetadataDao

    companion object {
        @Volatile
        private var instance: PeeweeDatabase? = null

        fun getInstance(context: Context): PeeweeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PeeweeDatabase::class.java,
                    "peewee_guard_v2.db"
                ).build().also { instance = it }
            }
    }
}
