package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// --- SQL Aggregate Projections (always computed over full DB, never UI pages) ---

data class AccountBalanceRow(
    val accountId: String,
    val code: String,
    val nameBn: String,
    val nameEn: String,
    val type: String,
    val subtype: String,
    val normalSide: String,
    val totalDebitMinor: Long,
    val totalCreditMinor: Long
) {
    val netBalanceMinor: Long
        get() = if (normalSide == "DEBIT") totalDebitMinor - totalCreditMinor else totalCreditMinor - totalDebitMinor
}

data class FundBalanceRow(
    val fundId: String,
    val code: String,
    val nameBn: String,
    val nameEn: String,
    val restricted: Boolean,
    val allowedPurpose: String,
    val active: Boolean,
    val assetDebitMinor: Long,
    val assetCreditMinor: Long,
    val incomeCreditMinor: Long,
    val incomeDebitMinor: Long,
    val expenseDebitMinor: Long,
    val expenseCreditMinor: Long
) {
    /** Net cash/asset resources held under this fund across all posted journals (incl. opening & reversals). */
    val netResourceMinor: Long get() = assetDebitMinor - assetCreditMinor
    val netIncomeMinor: Long get() = incomeCreditMinor - incomeDebitMinor
    val netExpenseMinor: Long get() = expenseDebitMinor - expenseCreditMinor
}

data class PeriodFlowTotals(
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val postedCount: Int
)

data class ObligationSummaryRow(
    val obligationId: String,
    val planId: String,
    val personId: String,
    val personNameBn: String,
    val personNameEn: String,
    val fundId: String,
    val periodYm: String,
    val dueMinor: Long,
    val waiverMinor: Long,
    val paidMinor: Long,
    val status: String
) {
    val remainingMinor: Long get() = (dueMinor - waiverMinor - paidMinor).coerceAtLeast(0L)
}

data class StaffWithPersonRow(
    val staffId: String,
    val personId: String,
    val nameBn: String,
    val nameEn: String,
    val phone: String,
    val designationBn: String,
    val designationEn: String,
    val monthlyBaseMinor: Long,
    val monthlyAllowanceMinor: Long,
    val joinedDate: String,
    val status: String
)

data class PayrollDetailRow(
    val payrollId: String,
    val periodYm: String,
    val staffId: String,
    val personNameBn: String,
    val designationBn: String,
    val baseMinor: Long,
    val allowanceMinor: Long,
    val deductionMinor: Long,
    val netMinor: Long,
    val status: String,
    val journalEntryId: String?
)

data class CommitteeMemberDetailRow(
    val memberId: String,
    val termId: String,
    val personId: String,
    val personNameBn: String,
    val personPhone: String,
    val positionBn: String,
    val positionEn: String,
    val active: Boolean,
    val joinedDate: String
)

/**
 * Minimal lock-screen user DTO (P1-09). Never loads passwordSalt or passwordHash into UI state.
 */
data class LockUserItem(
    val id: String,
    val mosqueId: String,
    val displayName: String,
    val username: String,
    val roleCode: String,
    val designationLabel: String,
    val active: Boolean,
    val lockedUntilMillis: Long
)

@Dao
interface MosqueDao {
    @Query("SELECT * FROM mosques ORDER BY createdAt ASC")
    fun observeMosques(): Flow<List<MosqueEntity>>

    @Query("SELECT * FROM mosques ORDER BY createdAt ASC")
    suspend fun getAllMosques(): List<MosqueEntity>

    @Query("SELECT * FROM mosques WHERE id = :mosqueId")
    fun observeMosque(mosqueId: String): Flow<MosqueEntity?>

    @Query("SELECT * FROM mosques WHERE id = :mosqueId")
    suspend fun getMosqueById(mosqueId: String): MosqueEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMosque(mosque: MosqueEntity)

    @Update
    suspend fun updateMosque(mosque: MosqueEntity)

    @Query("SELECT * FROM enabled_modules WHERE mosqueId = :mosqueId")
    fun observeEnabledModules(mosqueId: String): Flow<List<EnabledModuleEntity>>

    @Query("SELECT * FROM enabled_modules WHERE mosqueId = :mosqueId")
    suspend fun getEnabledModules(mosqueId: String): List<EnabledModuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModule(module: EnabledModuleEntity)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM app_users WHERE mosqueId = :mosqueId ORDER BY createdAt ASC")
    fun observeUsers(mosqueId: String): Flow<List<AppUserEntity>>

    @Query("SELECT * FROM app_users WHERE mosqueId = :mosqueId AND active = 1 ORDER BY createdAt ASC")
    fun observeActiveUsers(mosqueId: String): Flow<List<AppUserEntity>>

    /** Minimal projection for lock-screen account switcher — excludes passwordSalt/passwordHash (P1-09). */
    @Query(
        """
        SELECT id, mosqueId, displayName, username, roleCode, designationLabel, active, lockedUntilMillis
        FROM app_users
        WHERE mosqueId = :mosqueId AND active = 1
        ORDER BY createdAt ASC
        """
    )
    fun observeLockUsers(mosqueId: String): Flow<List<LockUserItem>>

    @Query("SELECT * FROM app_users WHERE mosqueId = :mosqueId ORDER BY createdAt ASC")
    suspend fun getUsersForMosque(mosqueId: String): List<AppUserEntity>

    @Query("SELECT * FROM app_users WHERE id = :userId")
    suspend fun getUserById(userId: String): AppUserEntity?

    @Query("SELECT * FROM app_users WHERE mosqueId = :mosqueId AND LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(mosqueId: String, username: String): AppUserEntity?

    @Query("SELECT COUNT(*) FROM app_users")
    suspend fun countAllUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: AppUserEntity)

    @Update
    suspend fun updateUser(user: AppUserEntity)
}

@Dao
interface PersonDao {
    @Query("SELECT * FROM persons WHERE mosqueId = :mosqueId AND active = 1 ORDER BY nameBn ASC")
    fun observeActivePersons(mosqueId: String): Flow<List<PersonEntity>>

    @Query("SELECT * FROM persons WHERE mosqueId = :mosqueId ORDER BY active DESC, nameBn ASC")
    suspend fun getAllPersons(mosqueId: String): List<PersonEntity>

    @Query("SELECT * FROM persons WHERE id = :personId AND mosqueId = :mosqueId")
    suspend fun getPersonById(mosqueId: String, personId: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPerson(person: PersonEntity)

    @Update
    suspend fun updatePerson(person: PersonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonRoles(roles: List<PersonRoleEntity>)

    @Query("DELETE FROM person_roles WHERE mosqueId = :mosqueId AND personId = :personId")
    suspend fun deleteRolesForPerson(mosqueId: String, personId: String)

    @Query("SELECT * FROM person_roles WHERE mosqueId = :mosqueId AND personId = :personId")
    suspend fun getRolesForPerson(mosqueId: String, personId: String): List<PersonRoleEntity>

    @Query("SELECT * FROM person_roles WHERE mosqueId = :mosqueId")
    suspend fun getAllPersonRoles(mosqueId: String): List<PersonRoleEntity>
}

@Dao
interface AccountingDao {
    // Accounts & Funds
    @Query("SELECT * FROM accounts WHERE mosqueId = :mosqueId AND active = 1 ORDER BY code ASC")
    fun observeActiveAccounts(mosqueId: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE mosqueId = :mosqueId ORDER BY code ASC")
    suspend fun getAllAccounts(mosqueId: String): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :accountId AND mosqueId = :mosqueId")
    suspend fun getAccount(mosqueId: String, accountId: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE mosqueId = :mosqueId AND code = :code LIMIT 1")
    suspend fun getAccountByCode(mosqueId: String, code: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: AccountEntity)

    @Query("SELECT * FROM funds WHERE mosqueId = :mosqueId AND active = 1 ORDER BY code ASC")
    fun observeActiveFunds(mosqueId: String): Flow<List<FundEntity>>

    @Query("SELECT * FROM funds WHERE mosqueId = :mosqueId ORDER BY code ASC")
    suspend fun getAllFunds(mosqueId: String): List<FundEntity>

    @Query("SELECT * FROM funds WHERE id = :fundId AND mosqueId = :mosqueId")
    suspend fun getFund(mosqueId: String, fundId: String): FundEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFund(fund: FundEntity)

    @Update
    suspend fun updateFund(fund: FundEntity)

    // Fiscal periods
    @Query("SELECT * FROM fiscal_periods WHERE mosqueId = :mosqueId ORDER BY startDate DESC")
    fun observeFiscalPeriods(mosqueId: String): Flow<List<FiscalPeriodEntity>>

    @Query("SELECT * FROM fiscal_periods WHERE mosqueId = :mosqueId ORDER BY startDate DESC")
    suspend fun getAllFiscalPeriods(mosqueId: String): List<FiscalPeriodEntity>

    @Query("SELECT * FROM fiscal_periods WHERE mosqueId = :mosqueId AND :localDate >= startDate AND :localDate <= endDate LIMIT 1")
    suspend fun findPeriodForDate(mosqueId: String, localDate: String): FiscalPeriodEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFiscalPeriod(period: FiscalPeriodEntity)

    @Update
    suspend fun updateFiscalPeriod(period: FiscalPeriodEntity)

    // Journal Entries & Lines
    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId ORDER BY localDate DESC, createdAt DESC LIMIT :limit")
    fun observeRecentEntries(mosqueId: String, limit: Int = 50): Flow<List<JournalEntryEntity>>

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE mosqueId = :mosqueId
          AND (:statusFilter = '' OR status = :statusFilter)
          AND (:kindFilter = '' OR kind = :kindFilter)
          AND (:searchQuery = '' OR memo LIKE '%' || :searchQuery || '%' OR personDisplayName LIKE '%' || :searchQuery || '%' OR COALESCE(receiptNo, '') LIKE '%' || :searchQuery || '%' OR referenceNo LIKE '%' || :searchQuery || '%')
        ORDER BY localDate DESC, createdAt DESC
        LIMIT :limit
        """
    )
    fun observeFilteredEntries(
        mosqueId: String,
        statusFilter: String,
        kindFilter: String,
        searchQuery: String,
        limit: Int = 200
    ): Flow<List<JournalEntryEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM journal_entries
        WHERE mosqueId = :mosqueId
          AND (:statusFilter = '' OR status = :statusFilter)
          AND (:kindFilter = '' OR kind = :kindFilter)
          AND (:searchQuery = '' OR memo LIKE '%' || :searchQuery || '%' OR personDisplayName LIKE '%' || :searchQuery || '%' OR COALESCE(receiptNo, '') LIKE '%' || :searchQuery || '%' OR referenceNo LIKE '%' || :searchQuery || '%')
        """
    )
    fun observeFilteredEntryCount(
        mosqueId: String,
        statusFilter: String,
        kindFilter: String,
        searchQuery: String
    ): Flow<Int>

    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId AND status = 'SUBMITTED' ORDER BY createdAt ASC")
    fun observePendingApprovals(mosqueId: String): Flow<List<JournalEntryEntity>>

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE mosqueId = :mosqueId
          AND status = 'POSTED'
          AND localDate >= :startDate
          AND localDate <= :endDate
        ORDER BY localDate ASC, createdAt ASC
        """
    )
    suspend fun getPostedEntriesInRange(
        mosqueId: String,
        startDate: String,
        endDate: String
    ): List<JournalEntryEntity>

    @Query(
        """
        SELECT * FROM journal_entries
        WHERE mosqueId = :mosqueId
          AND status = 'SUBMITTED'
          AND localDate >= :startDate
          AND localDate <= :endDate
        ORDER BY localDate ASC, createdAt ASC
        """
    )
    suspend fun getPendingEntriesInRange(
        mosqueId: String,
        startDate: String,
        endDate: String
    ): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId ORDER BY localDate ASC, createdAt ASC")
    suspend fun getAllJournalEntries(mosqueId: String): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_lines WHERE mosqueId = :mosqueId")
    suspend fun getAllJournalLines(mosqueId: String): List<JournalLineEntity>

    @Query("SELECT * FROM journal_entries WHERE id = :entryId AND mosqueId = :mosqueId")
    suspend fun getEntryById(mosqueId: String, entryId: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId AND operationId = :operationId LIMIT 1")
    suspend fun findByOperationId(mosqueId: String, operationId: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId AND reversesEntryId = :originalEntryId LIMIT 1")
    suspend fun findReversalFor(mosqueId: String, originalEntryId: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_lines WHERE entryId = :entryId AND mosqueId = :mosqueId")
    suspend fun getLinesForEntry(mosqueId: String, entryId: String): List<JournalLineEntity>

    @Query("SELECT * FROM journal_entries WHERE mosqueId = :mosqueId AND personId = :personId ORDER BY localDate DESC, createdAt DESC")
    fun observeEntriesForPerson(mosqueId: String, personId: String): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalEntry(entry: JournalEntryEntity)

    @Update
    suspend fun updateJournalEntry(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournalLines(lines: List<JournalLineEntity>)

    /** Only invoked inside AccountingService when replacing lines of an unposted RETURNED entry. */
    @Query("DELETE FROM journal_lines WHERE mosqueId = :mosqueId AND entryId = :entryId")
    suspend fun deleteLinesForUnpostedEntry(mosqueId: String, entryId: String)

    // Receipt Sequences
    @Query("SELECT * FROM receipt_sequences WHERE mosqueId = :mosqueId AND docType = :docType AND periodKey = :periodKey")
    suspend fun getSequence(mosqueId: String, docType: String, periodKey: String): ReceiptSequenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSequence(seq: ReceiptSequenceEntity)

    @Query("SELECT * FROM receipt_sequences WHERE mosqueId = :mosqueId")
    suspend fun getAllSequences(mosqueId: String): List<ReceiptSequenceEntity>

    // Approval Records
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertApprovalRecord(record: ApprovalRecordEntity)

    @Query("SELECT * FROM approval_records WHERE mosqueId = :mosqueId AND entryId = :entryId ORDER BY createdAt ASC")
    suspend fun getApprovalsForEntry(mosqueId: String, entryId: String): List<ApprovalRecordEntity>

    @Query("SELECT * FROM approval_records WHERE mosqueId = :mosqueId ORDER BY createdAt DESC")
    suspend fun getAllApprovals(mosqueId: String): List<ApprovalRecordEntity>

    // --- FULL-DB SQL AGGREGATES (Never bounded by UI pagination) ---

    @Query(
        """
        SELECT a.id AS accountId, a.code, a.nameBn, a.nameEn, a.type, a.subtype, a.normalSide,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' THEN l.debitMinor ELSE 0 END), 0) AS totalDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' THEN l.creditMinor ELSE 0 END), 0) AS totalCreditMinor
        FROM accounts a
        LEFT JOIN journal_lines l ON l.accountId = a.id AND l.mosqueId = a.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = a.mosqueId
        WHERE a.mosqueId = :mosqueId
        GROUP BY a.id
        ORDER BY a.code ASC
        """
    )
    fun observeAccountBalances(mosqueId: String): Flow<List<AccountBalanceRow>>

    @Query(
        """
        SELECT a.id AS accountId, a.code, a.nameBn, a.nameEn, a.type, a.subtype, a.normalSide,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate THEN l.debitMinor ELSE 0 END), 0) AS totalDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate THEN l.creditMinor ELSE 0 END), 0) AS totalCreditMinor
        FROM accounts a
        LEFT JOIN journal_lines l ON l.accountId = a.id AND l.mosqueId = a.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = a.mosqueId
        WHERE a.mosqueId = :mosqueId
        GROUP BY a.id
        ORDER BY a.code ASC
        """
    )
    suspend fun getTrialBalanceAsOf(mosqueId: String, asOfDate: String): List<AccountBalanceRow>

    @Query(
        """
        SELECT a.id AS accountId, a.code, a.nameBn, a.nameEn, a.type, a.subtype, a.normalSide,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate THEN l.debitMinor ELSE 0 END), 0) AS totalDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate THEN l.creditMinor ELSE 0 END), 0) AS totalCreditMinor
        FROM accounts a
        LEFT JOIN journal_lines l ON l.accountId = a.id AND l.mosqueId = a.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = a.mosqueId
        WHERE a.mosqueId = :mosqueId
        GROUP BY a.id
        ORDER BY a.code ASC
        """
    )
    suspend fun getAccountBalancesBeforeDate(mosqueId: String, beforeDate: String): List<AccountBalanceRow>

    @Query(
        """
        SELECT a.id AS accountId, a.code, a.nameBn, a.nameEn, a.type, a.subtype, a.normalSide,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate THEN l.debitMinor ELSE 0 END), 0) AS totalDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate THEN l.creditMinor ELSE 0 END), 0) AS totalCreditMinor
        FROM accounts a
        LEFT JOIN journal_lines l ON l.accountId = a.id AND l.mosqueId = a.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = a.mosqueId
        WHERE a.mosqueId = :mosqueId
        GROUP BY a.id
        ORDER BY a.code ASC
        """
    )
    suspend fun getPeriodAccountMovements(mosqueId: String, startDate: String, endDate: String): List<AccountBalanceRow>

    @Query(
        """
        SELECT f.id AS fundId, f.code, f.nameBn, f.nameEn, f.restricted, f.allowedPurpose, f.active,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'ASSET' THEN l.debitMinor ELSE 0 END), 0) AS assetDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'ASSET' THEN l.creditMinor ELSE 0 END), 0) AS assetCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'INCOME' THEN l.creditMinor ELSE 0 END), 0) AS incomeCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'INCOME' THEN l.debitMinor ELSE 0 END), 0) AS incomeDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'EXPENSE' THEN l.debitMinor ELSE 0 END), 0) AS expenseDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate < :beforeDate AND a.type = 'EXPENSE' THEN l.creditMinor ELSE 0 END), 0) AS expenseCreditMinor
        FROM funds f
        LEFT JOIN journal_lines l ON l.fundId = f.id AND l.mosqueId = f.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = f.mosqueId
        LEFT JOIN accounts a ON a.id = l.accountId AND a.mosqueId = f.mosqueId
        WHERE f.mosqueId = :mosqueId
        GROUP BY f.id
        ORDER BY f.code ASC
        """
    )
    suspend fun getFundBalancesBeforeDate(mosqueId: String, beforeDate: String): List<FundBalanceRow>

    @Query(
        """
        SELECT f.id AS fundId, f.code, f.nameBn, f.nameEn, f.restricted, f.allowedPurpose, f.active,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'ASSET' THEN l.debitMinor ELSE 0 END), 0) AS assetDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'ASSET' THEN l.creditMinor ELSE 0 END), 0) AS assetCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'INCOME' THEN l.creditMinor ELSE 0 END), 0) AS incomeCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'INCOME' THEN l.debitMinor ELSE 0 END), 0) AS incomeDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'EXPENSE' THEN l.debitMinor ELSE 0 END), 0) AS expenseDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate >= :startDate AND e.localDate <= :endDate AND a.type = 'EXPENSE' THEN l.creditMinor ELSE 0 END), 0) AS expenseCreditMinor
        FROM funds f
        LEFT JOIN journal_lines l ON l.fundId = f.id AND l.mosqueId = f.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = f.mosqueId
        LEFT JOIN accounts a ON a.id = l.accountId AND a.mosqueId = f.mosqueId
        WHERE f.mosqueId = :mosqueId
        GROUP BY f.id
        ORDER BY f.code ASC
        """
    )
    suspend fun getFundBalancesInRange(mosqueId: String, startDate: String, endDate: String): List<FundBalanceRow>

    @Query(
        """
        SELECT f.id AS fundId, f.code, f.nameBn, f.nameEn, f.restricted, f.allowedPurpose, f.active,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'ASSET' THEN l.debitMinor ELSE 0 END), 0) AS assetDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'ASSET' THEN l.creditMinor ELSE 0 END), 0) AS assetCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'INCOME' THEN l.creditMinor ELSE 0 END), 0) AS incomeCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'INCOME' THEN l.debitMinor ELSE 0 END), 0) AS incomeDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'EXPENSE' THEN l.debitMinor ELSE 0 END), 0) AS expenseDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND e.localDate <= :asOfDate AND a.type = 'EXPENSE' THEN l.creditMinor ELSE 0 END), 0) AS expenseCreditMinor
        FROM funds f
        LEFT JOIN journal_lines l ON l.fundId = f.id AND l.mosqueId = f.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = f.mosqueId
        LEFT JOIN accounts a ON a.id = l.accountId AND a.mosqueId = f.mosqueId
        WHERE f.mosqueId = :mosqueId
        GROUP BY f.id
        ORDER BY f.code ASC
        """
    )
    suspend fun getFundBalancesAsOf(mosqueId: String, asOfDate: String): List<FundBalanceRow>

    @Query(
        """
        SELECT f.id AS fundId, f.code, f.nameBn, f.nameEn, f.restricted, f.allowedPurpose, f.active,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'ASSET' THEN l.debitMinor ELSE 0 END), 0) AS assetDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'ASSET' THEN l.creditMinor ELSE 0 END), 0) AS assetCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'INCOME' THEN l.creditMinor ELSE 0 END), 0) AS incomeCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'INCOME' THEN l.debitMinor ELSE 0 END), 0) AS incomeDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'EXPENSE' THEN l.debitMinor ELSE 0 END), 0) AS expenseDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'EXPENSE' THEN l.creditMinor ELSE 0 END), 0) AS expenseCreditMinor
        FROM funds f
        LEFT JOIN journal_lines l ON l.fundId = f.id AND l.mosqueId = f.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = f.mosqueId
        LEFT JOIN accounts a ON a.id = l.accountId AND a.mosqueId = f.mosqueId
        WHERE f.mosqueId = :mosqueId
        GROUP BY f.id
        ORDER BY f.code ASC
        """
    )
    fun observeFundBalances(mosqueId: String): Flow<List<FundBalanceRow>>

    @Query(
        """
        SELECT f.id AS fundId, f.code, f.nameBn, f.nameEn, f.restricted, f.allowedPurpose, f.active,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'ASSET' THEN l.debitMinor ELSE 0 END), 0) AS assetDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'ASSET' THEN l.creditMinor ELSE 0 END), 0) AS assetCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'INCOME' THEN l.creditMinor ELSE 0 END), 0) AS incomeCreditMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'INCOME' THEN l.debitMinor ELSE 0 END), 0) AS incomeDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'EXPENSE' THEN l.debitMinor ELSE 0 END), 0) AS expenseDebitMinor,
               COALESCE(SUM(CASE WHEN e.status = 'POSTED' AND a.type = 'EXPENSE' THEN l.creditMinor ELSE 0 END), 0) AS expenseCreditMinor
        FROM funds f
        LEFT JOIN journal_lines l ON l.fundId = f.id AND l.mosqueId = f.mosqueId
        LEFT JOIN journal_entries e ON e.id = l.entryId AND e.mosqueId = f.mosqueId
        LEFT JOIN accounts a ON a.id = l.accountId AND a.mosqueId = f.mosqueId
        WHERE f.mosqueId = :mosqueId AND f.id = :fundId
        GROUP BY f.id
        """
    )
    suspend fun getFundBalance(mosqueId: String, fundId: String): FundBalanceRow?

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN a.type = 'INCOME' THEN (l.creditMinor - l.debitMinor) ELSE 0 END), 0) AS totalIncomeMinor,
            COALESCE(SUM(CASE WHEN a.type = 'EXPENSE' THEN (l.debitMinor - l.creditMinor) ELSE 0 END), 0) AS totalExpenseMinor,
            COUNT(DISTINCT e.id) AS postedCount
        FROM journal_entries e
        INNER JOIN journal_lines l ON l.entryId = e.id AND l.mosqueId = e.mosqueId
        INNER JOIN accounts a ON a.id = l.accountId AND a.mosqueId = e.mosqueId
        WHERE e.mosqueId = :mosqueId
          AND e.status = 'POSTED'
          AND e.localDate >= :startDate
          AND e.localDate <= :endDate
        """
    )
    fun observePeriodFlowTotals(mosqueId: String, startDate: String, endDate: String): Flow<PeriodFlowTotals>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN a.type = 'INCOME' THEN (l.creditMinor - l.debitMinor) ELSE 0 END), 0) AS totalIncomeMinor,
            COALESCE(SUM(CASE WHEN a.type = 'EXPENSE' THEN (l.debitMinor - l.creditMinor) ELSE 0 END), 0) AS totalExpenseMinor,
            COUNT(DISTINCT e.id) AS postedCount
        FROM journal_entries e
        INNER JOIN journal_lines l ON l.entryId = e.id AND l.mosqueId = e.mosqueId
        INNER JOIN accounts a ON a.id = l.accountId AND a.mosqueId = e.mosqueId
        WHERE e.mosqueId = :mosqueId
          AND e.status = 'POSTED'
          AND e.localDate >= :startDate
          AND e.localDate <= :endDate
        """
    )
    suspend fun getPeriodFlowTotals(mosqueId: String, startDate: String, endDate: String): PeriodFlowTotals

    @Query(
        """
        SELECT COUNT(*) FROM journal_entries
        WHERE mosqueId = :mosqueId AND status = 'SUBMITTED' AND localDate >= :startDate AND localDate <= :endDate
        """
    )
    suspend fun countPendingApprovalsInRange(mosqueId: String, startDate: String, endDate: String): Int

    // Cash Reconciliations
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReconciliation(rec: CashReconciliationEntity)

    @Query("SELECT * FROM cash_reconciliations WHERE mosqueId = :mosqueId ORDER BY createdAt DESC LIMIT 30")
    fun observeReconciliations(mosqueId: String): Flow<List<CashReconciliationEntity>>

    @Query("SELECT * FROM cash_reconciliations WHERE mosqueId = :mosqueId ORDER BY createdAt DESC")
    suspend fun getAllReconciliations(mosqueId: String): List<CashReconciliationEntity>

    // Cashbox Collections
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCashboxCollection(collection: CashboxCollectionEntity)

    @Query("SELECT * FROM cashbox_collections WHERE mosqueId = :mosqueId ORDER BY collectionDate DESC, createdAt DESC")
    fun observeCashboxCollections(mosqueId: String): Flow<List<CashboxCollectionEntity>>

    @Query("SELECT * FROM cashbox_collections WHERE mosqueId = :mosqueId ORDER BY collectionDate DESC, createdAt DESC")
    suspend fun getAllCashboxCollections(mosqueId: String): List<CashboxCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashboxDenominations(rows: List<CashboxDenominationEntity>)

    @Query("SELECT * FROM cashbox_denominations WHERE mosqueId = :mosqueId AND collectionId = :collectionId ORDER BY denominationMinor DESC")
    suspend fun getDenominationsForCollection(mosqueId: String, collectionId: String): List<CashboxDenominationEntity>

    @Query("SELECT * FROM cashbox_denominations WHERE mosqueId = :mosqueId")
    suspend fun getAllCashboxDenominations(mosqueId: String): List<CashboxDenominationEntity>
}

@Dao
interface ContributionDao {
    @Query("SELECT * FROM contribution_plans WHERE mosqueId = :mosqueId AND active = 1")
    fun observeActivePlans(mosqueId: String): Flow<List<ContributionPlanEntity>>

    @Query("SELECT * FROM contribution_plans WHERE mosqueId = :mosqueId")
    suspend fun getAllPlans(mosqueId: String): List<ContributionPlanEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlan(plan: ContributionPlanEntity)

    @Update
    suspend fun updatePlan(plan: ContributionPlanEntity)

    @Query("SELECT * FROM contribution_obligations WHERE planId = :planId AND periodYm = :periodYm LIMIT 1")
    suspend fun findObligation(planId: String, periodYm: String): ContributionObligationEntity?

    @Query("SELECT * FROM contribution_obligations WHERE id = :obligationId AND mosqueId = :mosqueId")
    suspend fun getObligationById(mosqueId: String, obligationId: String): ContributionObligationEntity?

    @Query("SELECT * FROM contribution_obligations WHERE mosqueId = :mosqueId")
    suspend fun getAllObligations(mosqueId: String): List<ContributionObligationEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertObligation(obligation: ContributionObligationEntity)

    @Update
    suspend fun updateObligation(obligation: ContributionObligationEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllocation(allocation: PaymentAllocationEntity)

    @Query("SELECT * FROM payment_allocations WHERE mosqueId = :mosqueId")
    suspend fun getAllAllocations(mosqueId: String): List<PaymentAllocationEntity>

    @Query("SELECT * FROM payment_allocations WHERE mosqueId = :mosqueId AND entryId = :entryId AND reversedByEntryId IS NULL")
    suspend fun getActiveAllocationsForEntry(mosqueId: String, entryId: String): List<PaymentAllocationEntity>

    @Query("SELECT COALESCE(SUM(allocatedMinor), 0) FROM payment_allocations WHERE mosqueId = :mosqueId AND obligationId = :obligationId AND reversedByEntryId IS NULL")
    suspend fun getActiveAllocatedSum(mosqueId: String, obligationId: String): Long

    @Query("UPDATE payment_allocations SET reversedByEntryId = :reversalEntryId WHERE mosqueId = :mosqueId AND entryId = :originalEntryId AND reversedByEntryId IS NULL")
    suspend fun markAllocationsReversed(mosqueId: String, originalEntryId: String, reversalEntryId: String)

    @Query(
        """
        SELECT o.id AS obligationId, o.planId, o.personId, p.nameBn AS personNameBn, p.nameEn AS personNameEn,
               cp.fundId, o.periodYm, o.dueMinor, o.waiverMinor,
               COALESCE(SUM(CASE WHEN pa.reversedByEntryId IS NULL THEN pa.allocatedMinor ELSE 0 END), 0) AS paidMinor,
               o.status
        FROM contribution_obligations o
        INNER JOIN contribution_plans cp ON cp.id = o.planId
        INNER JOIN persons p ON p.id = o.personId
        LEFT JOIN payment_allocations pa ON pa.obligationId = o.id AND pa.mosqueId = o.mosqueId
        WHERE o.mosqueId = :mosqueId AND (:periodYm = '' OR o.periodYm = :periodYm)
        GROUP BY o.id
        ORDER BY o.periodYm DESC, p.nameBn ASC
        """
    )
    fun observeObligationSummaries(mosqueId: String, periodYm: String): Flow<List<ObligationSummaryRow>>

    @Query(
        """
        SELECT o.id AS obligationId, o.planId, o.personId, p.nameBn AS personNameBn, p.nameEn AS personNameEn,
               cp.fundId, o.periodYm, o.dueMinor, o.waiverMinor,
               COALESCE(SUM(CASE WHEN pa.reversedByEntryId IS NULL THEN pa.allocatedMinor ELSE 0 END), 0) AS paidMinor,
               o.status
        FROM contribution_obligations o
        INNER JOIN contribution_plans cp ON cp.id = o.planId
        INNER JOIN persons p ON p.id = o.personId
        LEFT JOIN payment_allocations pa ON pa.obligationId = o.id AND pa.mosqueId = o.mosqueId
        WHERE o.mosqueId = :mosqueId AND o.personId = :personId
        GROUP BY o.id
        ORDER BY o.periodYm ASC
        """
    )
    fun observeObligationsForPerson(mosqueId: String, personId: String): Flow<List<ObligationSummaryRow>>
}

@Dao
interface GovernanceAndOpsDao {
    // Committee
    @Query("SELECT * FROM committee_terms WHERE mosqueId = :mosqueId ORDER BY active DESC, startDate DESC")
    fun observeCommitteeTerms(mosqueId: String): Flow<List<CommitteeTermEntity>>

    @Query("SELECT * FROM committee_terms WHERE mosqueId = :mosqueId")
    suspend fun getAllCommitteeTerms(mosqueId: String): List<CommitteeTermEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommitteeTerm(term: CommitteeTermEntity)

    @Update
    suspend fun updateCommitteeTerm(term: CommitteeTermEntity)

    @Query(
        """
        SELECT cm.id AS memberId, cm.termId, cm.personId, p.nameBn AS personNameBn, p.phone AS personPhone,
               cm.positionBn, cm.positionEn, cm.active, cm.joinedDate
        FROM committee_members cm
        INNER JOIN persons p ON p.id = cm.personId
        WHERE cm.mosqueId = :mosqueId AND cm.active = 1
        ORDER BY cm.joinedDate ASC
        """
    )
    fun observeCommitteeMembers(mosqueId: String): Flow<List<CommitteeMemberDetailRow>>

    @Query("SELECT * FROM committee_members WHERE mosqueId = :mosqueId")
    suspend fun getAllCommitteeMembers(mosqueId: String): List<CommitteeMemberEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommitteeMember(member: CommitteeMemberEntity)

    @Query("SELECT * FROM committee_meetings WHERE mosqueId = :mosqueId ORDER BY meetingDate DESC, createdAt DESC")
    fun observeMeetings(mosqueId: String): Flow<List<CommitteeMeetingEntity>>

    @Query("SELECT * FROM committee_meetings WHERE mosqueId = :mosqueId")
    suspend fun getAllMeetings(mosqueId: String): List<CommitteeMeetingEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMeeting(meeting: CommitteeMeetingEntity)

    @Update
    suspend fun updateMeeting(meeting: CommitteeMeetingEntity)

    // Staff & Payroll
    @Query(
        """
        SELECT s.id AS staffId, s.personId, p.nameBn, p.nameEn, p.phone,
               s.designationBn, s.designationEn, s.monthlyBaseMinor, s.monthlyAllowanceMinor,
               s.joinedDate, s.status
        FROM staff_members s
        INNER JOIN persons p ON p.id = s.personId
        WHERE s.mosqueId = :mosqueId
        ORDER BY s.status ASC, p.nameBn ASC
        """
    )
    fun observeStaff(mosqueId: String): Flow<List<StaffWithPersonRow>>

    @Query("SELECT * FROM staff_members WHERE mosqueId = :mosqueId")
    suspend fun getAllStaff(mosqueId: String): List<StaffMemberEntity>

    @Query("SELECT * FROM staff_members WHERE id = :staffId AND mosqueId = :mosqueId")
    suspend fun getStaffById(mosqueId: String, staffId: String): StaffMemberEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaff(staff: StaffMemberEntity)

    @Update
    suspend fun updateStaff(staff: StaffMemberEntity)

    @Query(
        """
        SELECT pr.id AS payrollId, pr.periodYm, pr.staffId, p.nameBn AS personNameBn,
               s.designationBn, pr.baseMinor, pr.allowanceMinor, pr.deductionMinor, pr.netMinor,
               pr.status, pr.journalEntryId
        FROM payroll_runs pr
        INNER JOIN staff_members s ON s.id = pr.staffId
        INNER JOIN persons p ON p.id = s.personId
        WHERE pr.mosqueId = :mosqueId AND (:periodYm = '' OR pr.periodYm = :periodYm)
        ORDER BY pr.periodYm DESC, p.nameBn ASC
        """
    )
    fun observePayrollRuns(mosqueId: String, periodYm: String): Flow<List<PayrollDetailRow>>

    @Query("SELECT * FROM payroll_runs WHERE mosqueId = :mosqueId")
    suspend fun getAllPayrollRuns(mosqueId: String): List<PayrollRunEntity>

    @Query("SELECT * FROM payroll_runs WHERE id = :payrollId AND mosqueId = :mosqueId")
    suspend fun getPayrollById(mosqueId: String, payrollId: String): PayrollRunEntity?

    @Query("SELECT * FROM payroll_runs WHERE mosqueId = :mosqueId AND journalEntryId = :journalEntryId LIMIT 1")
    suspend fun findPayrollByJournalId(mosqueId: String, journalEntryId: String): PayrollRunEntity?

    @Query("SELECT * FROM payroll_runs WHERE mosqueId = :mosqueId AND periodYm = :periodYm AND staffId = :staffId LIMIT 1")
    suspend fun findPayrollForPeriod(mosqueId: String, periodYm: String, staffId: String): PayrollRunEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayrollRun(run: PayrollRunEntity)

    @Update
    suspend fun updatePayrollRun(run: PayrollRunEntity)

    // Worship & Notices
    @Query("SELECT * FROM prayer_schedules WHERE mosqueId = :mosqueId")
    fun observePrayerSchedules(mosqueId: String): Flow<List<PrayerScheduleEntity>>

    @Query("SELECT * FROM prayer_schedules WHERE mosqueId = :mosqueId")
    suspend fun getAllPrayerSchedules(mosqueId: String): List<PrayerScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerSchedule(schedule: PrayerScheduleEntity)

    @Query("SELECT * FROM mosque_notices WHERE mosqueId = :mosqueId ORDER BY createdAt DESC")
    fun observeNotices(mosqueId: String): Flow<List<MosqueNoticeEntity>>

    @Query("SELECT * FROM mosque_notices WHERE mosqueId = :mosqueId")
    suspend fun getAllNotices(mosqueId: String): List<MosqueNoticeEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotice(notice: MosqueNoticeEntity)

    @Update
    suspend fun updateNotice(notice: MosqueNoticeEntity)

    // Assets & Waqf
    @Query("SELECT * FROM mosque_assets WHERE mosqueId = :mosqueId AND active = 1 ORDER BY code ASC")
    fun observeAssets(mosqueId: String): Flow<List<MosqueAssetEntity>>

    @Query("SELECT * FROM mosque_assets WHERE mosqueId = :mosqueId")
    suspend fun getAllAssets(mosqueId: String): List<MosqueAssetEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAsset(asset: MosqueAssetEntity)

    @Update
    suspend fun updateAsset(asset: MosqueAssetEntity)

    // Welfare & Zakat Cases
    @Query("SELECT * FROM welfare_cases WHERE mosqueId = :mosqueId ORDER BY createdAt DESC")
    fun observeWelfareCases(mosqueId: String): Flow<List<WelfareCaseEntity>>

    @Query("SELECT * FROM welfare_cases WHERE mosqueId = :mosqueId")
    suspend fun getAllWelfareCases(mosqueId: String): List<WelfareCaseEntity>

    @Query("SELECT * FROM welfare_cases WHERE id = :caseId AND mosqueId = :mosqueId")
    suspend fun getWelfareCase(mosqueId: String, caseId: String): WelfareCaseEntity?

    @Query("SELECT * FROM welfare_cases WHERE mosqueId = :mosqueId AND journalEntryId = :journalEntryId LIMIT 1")
    suspend fun findWelfareByJournalId(mosqueId: String, journalEntryId: String): WelfareCaseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWelfareCase(welfareCase: WelfareCaseEntity)

    @Update
    suspend fun updateWelfareCase(welfareCase: WelfareCaseEntity)

    // Display Studio Settings
    @Query("SELECT * FROM display_settings WHERE mosqueId = :mosqueId")
    fun observeDisplaySettings(mosqueId: String): Flow<DisplaySettingsEntity?>

    @Query("SELECT * FROM display_settings WHERE mosqueId = :mosqueId")
    suspend fun getDisplaySettings(mosqueId: String): DisplaySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDisplaySettings(settings: DisplaySettingsEntity)

    // Audit Log
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditEvent(event: AuditEventEntity)

    @Query("SELECT * FROM audit_events WHERE mosqueId = :mosqueId ORDER BY createdAt DESC LIMIT :limit")
    fun observeAuditEvents(mosqueId: String, limit: Int = 100): Flow<List<AuditEventEntity>>

    @Query("SELECT COUNT(*) FROM audit_events WHERE mosqueId = :mosqueId")
    fun observeAuditEventCount(mosqueId: String): Flow<Int>

    @Query("SELECT * FROM audit_events WHERE mosqueId = :mosqueId ORDER BY createdAt ASC")
    suspend fun getAllAuditEvents(mosqueId: String): List<AuditEventEntity>
}
