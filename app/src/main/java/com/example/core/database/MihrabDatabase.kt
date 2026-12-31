package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MosqueEntity::class,
        EnabledModuleEntity::class,
        AppUserEntity::class,
        PersonEntity::class,
        AccountEntity::class,
        FundEntity::class,
        FiscalPeriodEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        ReceiptSequenceEntity::class,
        ApprovalRecordEntity::class,
        ContributionPlanEntity::class,
        ContributionObligationEntity::class,
        PaymentAllocationEntity::class,
        CashboxCollectionEntity::class,
        CashReconciliationEntity::class,
        CommitteeTermEntity::class,
        CommitteeMemberEntity::class,
        CommitteeMeetingEntity::class,
        StaffMemberEntity::class,
        PayrollRunEntity::class,
        PrayerScheduleEntity::class,
        MosqueNoticeEntity::class,
        MosqueAssetEntity::class,
        WelfareCaseEntity::class,
        AuditEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MihrabDatabase : RoomDatabase() {
    abstract fun mosqueDao(): MosqueDao
    abstract fun userDao(): UserDao
    abstract fun personDao(): PersonDao
    abstract fun accountingDao(): AccountingDao
    abstract fun contributionDao(): ContributionDao
    abstract fun governanceAndOpsDao(): GovernanceAndOpsDao

    companion object {
        const val DB_NAME = "mihrab_native.db"
        const val SCHEMA_VERSION = 1

        fun create(context: Context): MihrabDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MihrabDatabase::class.java,
                DB_NAME
            )
                .addCallback(ForeignKeyCallback)
                .build()
        }

        fun createInMemory(context: Context): MihrabDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                MihrabDatabase::class.java
            )
                .allowMainThreadQueries()
                .addCallback(ForeignKeyCallback)
                .build()
        }

        private val ForeignKeyCallback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys = ON;")
            }
        }
    }
}
