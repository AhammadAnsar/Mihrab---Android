package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "mosques")
data class MosqueEntity(
    @PrimaryKey val id: String,
    val nameBn: String,
    val nameEn: String,
    val nameAr: String = "",
    val profileType: String,
    val district: String = "",
    val upazila: String = "",
    val address: String = "",
    val zoneId: String = "Asia/Dhaka",
    val currencyCode: String = "BDT",
    val fiscalStartMonth: Int = 1,
    val approvalThresholdMinor: Long = 5000_00L, // Default 5,000 BDT threshold when maker-checker enabled
    val makerCheckerEnabled: Boolean = false,
    val soloMode: Boolean = true,
    val registrationRef: String = "",
    val logoPath: String = "",
    val contactPhone: String = "",
    val establishedYear: String = "",
    val inactivityLockMinutes: Int = 5,
    val createdAt: Long
)

@Entity(
    tableName = "enabled_modules",
    primaryKeys = ["mosqueId", "moduleKey"],
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId")]
)
data class EnabledModuleEntity(
    val mosqueId: String,
    val moduleKey: String,
    val enabled: Boolean,
    val updatedAt: Long
)

@Entity(
    tableName = "app_users",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "username"], unique = true)
    ]
)
data class AppUserEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val displayName: String,
    val username: String,
    val roleCode: String,
    val designationLabel: String,
    val passwordSalt: String,
    val passwordHash: String,
    val kdfIterations: Int,
    val active: Boolean = true,
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val createdAt: Long
)

@Entity(
    tableName = "persons",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index(value = ["mosqueId", "active"])]
)
data class PersonEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val nameBn: String,
    val nameEn: String = "",
    val phone: String = "",
    val area: String = "",
    val rolesCsv: String = "", // Comma-separated PersonRoleTag values
    val notes: String = "",
    val active: Boolean = true,
    val createdAt: Long
)

@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "code"], unique = true)
    ]
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val code: String,
    val nameBn: String,
    val nameEn: String,
    val type: String,       // AccountType
    val subtype: String,    // AccountSubtype
    val normalSide: String, // NormalSide
    val active: Boolean = true
)

@Entity(
    tableName = "funds",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "code"], unique = true)
    ]
)
data class FundEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val code: String,
    val nameBn: String,
    val nameEn: String,
    val restricted: Boolean = false,
    val allowedPurpose: String = "",
    val active: Boolean = true
)

@Entity(
    tableName = "fiscal_periods",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "startDate", "endDate"], unique = true)
    ]
)
data class FiscalPeriodEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val label: String,
    val startDate: String, // ISO YYYY-MM-DD
    val endDate: String,   // ISO YYYY-MM-DD
    val status: String,    // OPEN / CLOSED
    val closedAt: Long? = null,
    val closedByUserId: String? = null,
    val snapshotHash: String? = null
)

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FiscalPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index("periodId"),
        Index(value = ["mosqueId", "status", "localDate", "id"]),
        Index(value = ["mosqueId", "operationId"], unique = true),
        Index("reversesEntryId")
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val periodId: String,
    val localDate: String,      // ISO YYYY-MM-DD in mosque timezone
    val currencyCode: String,
    val kind: String,           // JournalKind
    val status: String,         // JournalStatus
    val version: Int = 1,
    val memo: String,
    val referenceNo: String = "",
    val personId: String? = null,
    val personDisplayName: String = "",
    val paymentMethod: String = "CASH",
    val totalAmountMinor: Long, // Positive canonical transaction amount (for quick display; lines hold full double entry)
    val operationId: String,
    val payloadHash: String,
    val createdByUserId: String,
    val approvedByUserId: String? = null,
    val postedAt: Long? = null,
    val reversesEntryId: String? = null,
    val receiptNo: String? = null,
    val rejectionReason: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "journal_lines",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FundEntity::class,
            parentColumns = ["id"],
            childColumns = ["fundId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("entryId"),
        Index("mosqueId"),
        Index("accountId"),
        Index("fundId"),
        Index(value = ["mosqueId", "accountId"]),
        Index(value = ["mosqueId", "fundId"])
    ]
)
data class JournalLineEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val mosqueId: String,
    val accountId: String,
    val fundId: String,
    val debitMinor: Long,
    val creditMinor: Long,
    val description: String = ""
)

@Entity(
    tableName = "receipt_sequences",
    primaryKeys = ["mosqueId", "docType", "periodKey"],
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class ReceiptSequenceEntity(
    val mosqueId: String,
    val docType: String,   // RCPT / VCHR / BOX
    val periodKey: String, // YYYYMM
    val nextNumber: Long
)

@Entity(
    tableName = "approval_records",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("entryId"), Index("mosqueId")]
)
data class ApprovalRecordEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val entryId: String,
    val entryVersion: Int,
    val action: String, // SUBMIT / APPROVE / RETURN / REJECT / REVERSE
    val actorUserId: String,
    val actorName: String,
    val reason: String = "",
    val createdAt: Long
)

@Entity(
    tableName = "contribution_plans",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = FundEntity::class,
            parentColumns = ["id"],
            childColumns = ["fundId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("personId"), Index("fundId")]
)
data class ContributionPlanEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val personId: String,
    val fundId: String,
    val monthlyAmountMinor: Long,
    val startDate: String, // ISO YYYY-MM-DD
    val endDate: String? = null,
    val active: Boolean = true,
    val notes: String = ""
)

@Entity(
    tableName = "contribution_obligations",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ContributionPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index("personId"),
        Index(value = ["planId", "periodYm"], unique = true)
    ]
)
data class ContributionObligationEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val planId: String,
    val personId: String,
    val periodYm: String, // YYYY-MM
    val dueMinor: Long,
    val waiverMinor: Long = 0L,
    val status: String // OPEN / PARTIAL / PAID / WAIVED
)

@Entity(
    tableName = "payment_allocations",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ContributionObligationEntity::class,
            parentColumns = ["id"],
            childColumns = ["obligationId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("entryId"), Index("obligationId")]
)
data class PaymentAllocationEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val entryId: String,
    val obligationId: String,
    val allocatedMinor: Long,
    val reversedByEntryId: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "cashbox_collections",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("journalEntryId")]
)
data class CashboxCollectionEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val boxName: String,
    val collectionDate: String,
    val eventLabel: String,
    val totalMinor: Long,
    val denominationsJson: String,
    val countedByName: String,
    val checkedByName: String = "",
    val discrepancyNote: String = "",
    val status: String, // SUBMITTED / POSTED
    val journalEntryId: String? = null,
    val createdByUserId: String,
    val createdAt: Long
)

@Entity(
    tableName = "cash_reconciliations",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("accountId")]
)
data class CashReconciliationEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val accountId: String,
    val asOfDate: String,
    val bookMinor: Long,
    val countedMinor: Long,
    val discrepancyMinor: Long,
    val note: String = "",
    val reviewerUserId: String,
    val reviewerName: String,
    val createdAt: Long
)

@Entity(
    tableName = "committee_terms",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId")]
)
data class CommitteeTermEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val title: String,
    val startDate: String,
    val endDate: String,
    val appointmentMethod: String,
    val active: Boolean = true
)

@Entity(
    tableName = "committee_members",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CommitteeTermEntity::class,
            parentColumns = ["id"],
            childColumns = ["termId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("termId"), Index("personId")]
)
data class CommitteeMemberEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val termId: String,
    val personId: String,
    val positionBn: String,
    val positionEn: String = "",
    val active: Boolean = true,
    val joinedDate: String
)

@Entity(
    tableName = "committee_meetings",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId")]
)
data class CommitteeMeetingEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val termId: String?,
    val meetingDate: String,
    val title: String,
    val attendeesCount: Int,
    val agenda: String,
    val minutes: String,
    val resolutions: String,
    val status: String, // DRAFT / APPROVED
    val createdByUserId: String,
    val createdAt: Long
)

@Entity(
    tableName = "staff_members",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index("personId")]
)
data class StaffMemberEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val personId: String,
    val designationBn: String,
    val designationEn: String = "",
    val monthlyBaseMinor: Long,
    val monthlyAllowanceMinor: Long = 0L,
    val joinedDate: String,
    val status: String = "ACTIVE" // ACTIVE / ON_LEAVE / INACTIVE
)

@Entity(
    tableName = "payroll_runs",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = StaffMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["staffId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index("staffId"),
        Index(value = ["mosqueId", "periodYm", "staffId"], unique = true)
    ]
)
data class PayrollRunEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val periodYm: String, // YYYY-MM
    val staffId: String,
    val baseMinor: Long,
    val allowanceMinor: Long,
    val deductionMinor: Long,
    val netMinor: Long,
    val status: String, // PENDING / APPROVED / PAID / REVERSED
    val journalEntryId: String? = null,
    val createdByUserId: String,
    val createdAt: Long
)

@Entity(
    tableName = "prayer_schedules",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "prayerCode"], unique = true)
    ]
)
data class PrayerScheduleEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val prayerCode: String, // PrayerCode
    val adhanTime: String,  // HH:mm (24h canonical)
    val jamaatTime: String, // HH:mm (24h canonical)
    val sourceType: String, // APPROVED / CALCULATED
    val approvedByLabel: String = "",
    val effectiveDate: String,
    val notes: String = ""
)

@Entity(
    tableName = "mosque_notices",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index(value = ["mosqueId", "status"])]
)
data class MosqueNoticeEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val title: String,
    val body: String,
    val category: String, // NoticeCategory
    val eventDate: String = "",
    val status: String,   // DRAFT / APPROVED / EXPIRED
    val showOnDisplay: Boolean = false,
    val createdByUserId: String,
    val createdAt: Long
)

@Entity(
    tableName = "mosque_assets",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "code"], unique = true)
    ]
)
data class MosqueAssetEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val code: String,
    val name: String,
    val category: String, // AssetCategory
    val location: String = "",
    val quantity: Int = 1,
    val conditionNote: String = "",
    val custodianName: String = "",
    val active: Boolean = true,
    val createdAt: Long
)

@Entity(
    tableName = "welfare_cases",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "caseCode"], unique = true)
    ]
)
data class WelfareCaseEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val caseCode: String,
    val aliasName: String, // Minimized alias for beneficiary dignity/privacy
    val category: String,  // WelfareCategory
    val requestedMinor: Long,
    val approvedMinor: Long = 0L,
    val fundId: String? = null,
    val status: String,    // OPEN / APPROVED / DISBURSED / REVERSED / CLOSED
    val journalEntryId: String? = null,
    val reviewedByUserId: String? = null,
    val approvedByUserId: String? = null,
    val reversedByEntryId: String? = null,
    val notes: String = "",
    val createdByUserId: String,
    val createdAt: Long
)

@Entity(
    tableName = "audit_events",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("mosqueId"), Index(value = ["mosqueId", "createdAt"])]
)
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val mosqueId: String,
    val actorUserId: String,
    val actorName: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val createdAt: Long
)

@Entity(
    tableName = "person_roles",
    primaryKeys = ["mosqueId", "personId", "roleTag"],
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mosqueId"), Index("personId")]
)
data class PersonRoleEntity(
    val mosqueId: String,
    val personId: String,
    val roleTag: String
)

@Entity(
    tableName = "cashbox_denominations",
    primaryKeys = ["collectionId", "denominationMinor"],
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = CashboxCollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mosqueId"), Index("collectionId")]
)
data class CashboxDenominationEntity(
    val collectionId: String,
    val mosqueId: String,
    val denominationMinor: Long,
    val noteCount: Int,
    val subtotalMinor: Long
)

@Entity(
    tableName = "display_settings",
    foreignKeys = [
        ForeignKey(
            entity = MosqueEntity::class,
            parentColumns = ["id"],
            childColumns = ["mosqueId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DisplaySettingsEntity(
    @PrimaryKey val mosqueId: String,
    val templateCode: String = "SANCTUARY_BOARD",
    val use24Hour: Boolean = false,
    val useBanglaDigits: Boolean = true,
    val noticeDurationSec: Int = 10,
    val darkTheme: Boolean = true,
    val updatedAt: Long = 0L
)

