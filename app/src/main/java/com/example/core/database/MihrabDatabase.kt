package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONObject

@Database(
    entities = [
        MosqueEntity::class,
        EnabledModuleEntity::class,
        AppUserEntity::class,
        PersonEntity::class,
        PersonRoleEntity::class,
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
        CashboxDenominationEntity::class,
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
        AuditEventEntity::class,
        DisplaySettingsEntity::class
    ],
    version = 2,
    exportSchema = true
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
        const val SCHEMA_VERSION = 2

        /**
         * Explicit, non-destructive migration from Schema v1 to Schema v2 (P1-14).
         * Preserves all existing mosques, users, entries, lines, funds, persons, and cashboxes,
         * and backfills normalized person_roles, cashbox_denominations, and display_settings.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add new columns to mosques
                db.execSQL("ALTER TABLE mosques ADD COLUMN logoPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mosques ADD COLUMN contactPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mosques ADD COLUMN establishedYear TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mosques ADD COLUMN inactivityLockMinutes INTEGER NOT NULL DEFAULT 5")

                // 2. Add review/approval/reversal linkage columns to welfare_cases
                db.execSQL("ALTER TABLE welfare_cases ADD COLUMN reviewedByUserId TEXT")
                db.execSQL("ALTER TABLE welfare_cases ADD COLUMN approvedByUserId TEXT")
                db.execSQL("ALTER TABLE welfare_cases ADD COLUMN reversedByEntryId TEXT")

                // 3. Create normalized person_roles table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS person_roles (
                        mosqueId TEXT NOT NULL,
                        personId TEXT NOT NULL,
                        roleTag TEXT NOT NULL,
                        PRIMARY KEY(mosqueId, personId, roleTag),
                        FOREIGN KEY(mosqueId) REFERENCES mosques(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(personId) REFERENCES persons(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_person_roles_mosqueId ON person_roles(mosqueId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_person_roles_personId ON person_roles(personId)")

                // Backfill existing persons.rolesCsv into person_roles
                db.query("SELECT id, mosqueId, rolesCsv FROM persons").use { cursor ->
                    while (cursor.moveToNext()) {
                        val personId = cursor.getString(0)
                        val mosqueId = cursor.getString(1)
                        val csv = cursor.getString(2) ?: ""
                        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { tag ->
                            db.execSQL(
                                "INSERT OR IGNORE INTO person_roles (mosqueId, personId, roleTag) VALUES (?, ?, ?)",
                                arrayOf(mosqueId, personId, tag)
                            )
                        }
                    }
                }

                // 4. Create normalized cashbox_denominations table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cashbox_denominations (
                        collectionId TEXT NOT NULL,
                        mosqueId TEXT NOT NULL,
                        denominationMinor INTEGER NOT NULL,
                        noteCount INTEGER NOT NULL,
                        subtotalMinor INTEGER NOT NULL,
                        PRIMARY KEY(collectionId, denominationMinor),
                        FOREIGN KEY(mosqueId) REFERENCES mosques(id) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(collectionId) REFERENCES cashbox_collections(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cashbox_denominations_mosqueId ON cashbox_denominations(mosqueId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cashbox_denominations_collectionId ON cashbox_denominations(collectionId)")

                // Backfill existing cashbox_collections.denominationsJson into cashbox_denominations
                db.query("SELECT id, mosqueId, denominationsJson FROM cashbox_collections").use { cursor ->
                    while (cursor.moveToNext()) {
                        val collectionId = cursor.getString(0)
                        val mosqueId = cursor.getString(1)
                        val jsonStr = cursor.getString(2) ?: "{}"
                        try {
                            val obj = JSONObject(jsonStr)
                            val keys = obj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val denom = k.toLongOrNull() ?: continue
                                val cnt = obj.optInt(k, 0)
                                if (denom > 0 && cnt > 0) {
                                    db.execSQL(
                                        "INSERT OR IGNORE INTO cashbox_denominations (collectionId, mosqueId, denominationMinor, noteCount, subtotalMinor) VALUES (?, ?, ?, ?, ?)",
                                        arrayOf<Any>(collectionId, mosqueId, denom, cnt, denom * cnt)
                                    )
                                }
                            }
                        } catch (_: Throwable) {
                            // Preserve existing collection row even if legacy JSON was malformed
                        }
                    }
                }

                // 5. Create display_settings table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS display_settings (
                        mosqueId TEXT NOT NULL PRIMARY KEY,
                        templateCode TEXT NOT NULL DEFAULT 'SANCTUARY_BOARD',
                        use24Hour INTEGER NOT NULL DEFAULT 0,
                        useBanglaDigits INTEGER NOT NULL DEFAULT 1,
                        noticeDurationSec INTEGER NOT NULL DEFAULT 10,
                        darkTheme INTEGER NOT NULL DEFAULT 1,
                        updatedAt INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(mosqueId) REFERENCES mosques(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                // Seed default display settings for existing mosques
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO display_settings (mosqueId, templateCode, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme, updatedAt)
                    SELECT id, 'SANCTUARY_BOARD', 0, 1, 10, 1, createdAt FROM mosques
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): MihrabDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MihrabDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(ForeignKeyCallback)
                .build()
        }

        fun createInMemory(context: Context): MihrabDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                MihrabDatabase::class.java
            )
                .addMigrations(MIGRATION_1_2)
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
