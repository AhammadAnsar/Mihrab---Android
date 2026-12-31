package com.example.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.backup.BackupPreview
import com.example.core.data.UiPreferences
import com.example.core.database.*
import com.example.core.domain.*
import com.example.core.model.*
import com.example.core.security.ActiveSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AppBootstrapState(
    val loading: Boolean = true,
    val initialized: Boolean = false,
    val mosques: List<MosqueEntity> = emptyList(),
    val activeUsersForLock: List<AppUserEntity> = emptyList(),
    val selectedMosqueForLock: MosqueEntity? = null
)

data class FinanceDashboardSnapshot(
    val cashMinor: Long = 0L,
    val bankMinor: Long = 0L,
    val mobileMinor: Long = 0L,
    val monthIncomeMinor: Long = 0L,
    val monthExpenseMinor: Long = 0L,
    val monthPostedCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MihrabViewModel(
    private val container: AppContainer
) : ViewModel() {

    val clock: MosqueClock get() = container.clock
    val preferences: StateFlow<UiPreferences> = container.preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiPreferences())

    val session: StateFlow<ActiveSession?> = container.sessionManager.session

    private val _selectedPeriodYm = MutableStateFlow(container.clock.currentYearMonth("Asia/Dhaka"))
    val selectedPeriodYm: StateFlow<String> = _selectedPeriodYm.asStateFlow()

    private val _ledgerSearch = MutableStateFlow("")
    val ledgerSearch: StateFlow<String> = _ledgerSearch.asStateFlow()

    private val _ledgerStatusFilter = MutableStateFlow("")
    val ledgerStatusFilter: StateFlow<String> = _ledgerStatusFilter.asStateFlow()

    private val _ledgerKindFilter = MutableStateFlow("")
    val ledgerKindFilter: StateFlow<String> = _ledgerKindFilter.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    // Bootstrap state (safe non-sensitive lock metadata: mosque names & active usernames ONLY)
    val bootstrap: StateFlow<AppBootstrapState> = container.database.mosqueDao().observeMosques()
        .flatMapLatest { mosques ->
            val first = mosques.firstOrNull()
            if (first == null) {
                flowOf(AppBootstrapState(loading = false, initialized = false))
            } else {
                container.database.userDao().observeActiveUsers(first.id).map { users ->
                    AppBootstrapState(
                        loading = false,
                        initialized = true,
                        mosques = mosques,
                        activeUsersForLock = users,
                        selectedMosqueForLock = first
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppBootstrapState(loading = true))

    // Active Mosque — clears immediately when session locks
    val activeMosque: StateFlow<MosqueEntity?> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(null) else container.database.mosqueDao().observeMosque(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val enabledModules: StateFlow<Map<String, Boolean>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyMap())
            else container.database.mosqueDao().observeEnabledModules(s.mosqueId)
                .map { list -> list.associate { it.moduleKey to it.enabled } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val accounts: StateFlow<List<AccountEntity>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList()) else container.database.accountingDao().observeActiveAccounts(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val funds: StateFlow<List<FundEntity>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList()) else container.database.accountingDao().observeActiveFunds(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fiscalPeriods: StateFlow<List<FiscalPeriodEntity>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList()) else container.database.accountingDao().observeFiscalPeriods(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountBalances: StateFlow<List<AccountBalanceRow>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_AGGREGATE)) flowOf(emptyList())
            else container.database.accountingDao().observeAccountBalances(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fundBalances: StateFlow<List<FundBalanceRow>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_AGGREGATE)) flowOf(emptyList())
            else container.database.accountingDao().observeFundBalances(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val periodFlowTotals: StateFlow<PeriodFlowTotals> = combine(session, selectedPeriodYm) { s, ym -> s to ym }
        .flatMapLatest { (s, ym) ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_AGGREGATE)) {
                flowOf(PeriodFlowTotals(0L, 0L, 0))
            } else {
                container.database.accountingDao().observePeriodFlowTotals(s.mosqueId, "$ym-01", "$ym-31")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PeriodFlowTotals(0L, 0L, 0))

    val financeDashboard: StateFlow<FinanceDashboardSnapshot> = combine(accountBalances, periodFlowTotals) { accs, flow ->
        val cash = accs.filter { it.subtype == AccountSubtype.CASH }.sumOf { it.netBalanceMinor }
        val bank = accs.filter { it.subtype == AccountSubtype.BANK }.sumOf { it.netBalanceMinor }
        val mobile = accs.filter { it.subtype == AccountSubtype.MOBILE_WALLET }.sumOf { it.netBalanceMinor }
        FinanceDashboardSnapshot(
            cashMinor = cash,
            bankMinor = bank,
            mobileMinor = mobile,
            monthIncomeMinor = flow.totalIncomeMinor,
            monthExpenseMinor = flow.totalExpenseMinor,
            monthPostedCount = flow.postedCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceDashboardSnapshot())

    val recentEntries: StateFlow<List<JournalEntryEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.accountingDao().observeRecentEntries(s.mosqueId, 30)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLedgerEntries: StateFlow<List<JournalEntryEntity>> = combine(
        session, _ledgerStatusFilter, _ledgerKindFilter, _ledgerSearch
    ) { s, st, kd, q -> Quad(s, st, kd, q) }
        .flatMapLatest { (s, st, kd, q) ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.accountingDao().observeFilteredEntries(s.mosqueId, st, kd, q.trim(), 250)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingApprovals: StateFlow<List<JournalEntryEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !(s.has(Permission.APPROVE_FINANCE) || s.has(Permission.VIEW_FINANCE_DETAIL))) flowOf(emptyList())
            else container.database.accountingDao().observePendingApprovals(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reconciliations: StateFlow<List<CashReconciliationEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.accountingDao().observeReconciliations(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashboxCollections: StateFlow<List<CashboxCollectionEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !(s.has(Permission.COUNT_CASHBOX) || s.has(Permission.VIEW_FINANCE_DETAIL))) flowOf(emptyList())
            else container.database.accountingDao().observeCashboxCollections(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val persons: StateFlow<List<PersonEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_PEOPLE)) flowOf(emptyList())
            else container.database.personDao().observeActivePersons(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val obligations: StateFlow<List<ObligationSummaryRow>> = combine(session, selectedPeriodYm) { s, ym -> s to ym }
        .flatMapLatest { (s, ym) ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.contributionDao().observeObligationSummaries(s.mosqueId, ym)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOpenObligations: StateFlow<List<ObligationSummaryRow>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.contributionDao().observeObligationSummaries(s.mosqueId, "")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val committeeTerms: StateFlow<List<CommitteeTermEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_COMMITTEE)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeCommitteeTerms(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val committeeMembers: StateFlow<List<CommitteeMemberDetailRow>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_COMMITTEE)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeCommitteeMembers(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val meetings: StateFlow<List<CommitteeMeetingEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_COMMITTEE)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeMeetings(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffList: StateFlow<List<StaffWithPersonRow>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_STAFF)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeStaff(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payrollRuns: StateFlow<List<PayrollDetailRow>> = combine(session, selectedPeriodYm) { s, ym -> s to ym }
        .flatMapLatest { (s, ym) ->
            if (s == null || !s.has(Permission.VIEW_STAFF)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observePayrollRuns(s.mosqueId, ym)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prayerSchedules: StateFlow<List<PrayerScheduleEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_WORSHIP)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observePrayerSchedules(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notices: StateFlow<List<MosqueNoticeEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_WORSHIP)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeNotices(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assets: StateFlow<List<MosqueAssetEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_ASSETS_WAQF)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeAssets(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val welfareCases: StateFlow<List<WelfareCaseEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_WELFARE)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeWelfareCases(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<AppUserEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.MANAGE_USERS_SETTINGS)) flowOf(emptyList())
            else container.database.userDao().observeUsers(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditEvents: StateFlow<List<AuditEventEntity>> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_AUDIT_LOG)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeAuditEvents(s.mosqueId, 80)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- UI Preferences ---
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { container.preferences.setLanguage(lang) }
    fun setBanglaDigits(enabled: Boolean) = viewModelScope.launch { container.preferences.setBanglaDigits(enabled) }
    fun setEasyMode(enabled: Boolean) = viewModelScope.launch { container.preferences.setEasyMode(enabled) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.preferences.setThemeMode(mode) }
    fun setSelectedPeriodYm(ym: String) { _selectedPeriodYm.value = ym }
    fun setLedgerSearch(q: String) { _ledgerSearch.value = q }
    fun setLedgerStatusFilter(s: String) { _ledgerStatusFilter.value = s }
    fun setLedgerKindFilter(k: String) { _ledgerKindFilter.value = k }

    fun lockApp() {
        container.sessionManager.lock()
    }

    fun postMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // --- Auth & Setup ---
    fun setupNewMosque(cmd: NewMosqueSetupCommand, onResult: (DomainResult<ActiveSession>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { container.authAndSetup.setupNewMosque(cmd) }
            onResult(res)
        }
    }

    fun login(mosqueId: String, username: String, password: String, onResult: (DomainResult<ActiveSession>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { container.authAndSetup.authenticate(mosqueId, username, password) }
            onResult(res)
        }
    }

    // --- Accounting Actions ---
    fun recordTransaction(cmd: RecordTransactionCommand, onResult: (DomainResult<JournalEntryEntity>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.recordTransaction(cmd) } }
            if (res is DomainResult.Success) {
                val msg = if (res.data.status == JournalStatus.POSTED) {
                    "সংরক্ষিত (${res.data.receiptNo ?: ""})"
                } else {
                    "অনুমোদনের অপেক্ষায় দাখিল হয়েছে"
                }
                _snackbarMessage.tryEmit(msg)
            }
            onResult(res)
        }
    }

    fun recordCashbox(cmd: CashboxCountCommand, onResult: (DomainResult<CashboxCollectionEntity>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.recordCashboxCollection(cmd) } }
            if (res is DomainResult.Success) {
                _snackbarMessage.tryEmit("দানবাক্স গণনা সংরক্ষিত হয়েছে")
            }
            onResult(res)
        }
    }

    fun reviewEntry(entryId: String, version: Int, approve: Boolean, returnForEdit: Boolean = false, reason: String = "", onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall { container.accounting.reviewJournalEntry(entryId, version, approve, returnForEdit, reason) }
            }
            emitResultFeedback(res, if (approve) "অনুমোদিত ও খতিয়ানে যুক্ত হয়েছে" else "সিদ্ধান্ত সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun reverseEntry(entryId: String, reason: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.reversePostedEntry(entryId, reason) } }
            emitResultFeedback(res, "রিভার্সাল এন্ট্রি সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun reconcileCash(accountId: String, countedMinor: Long, asOfDate: String, note: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.recordCashReconciliation(accountId, countedMinor, asOfDate, note) } }
            emitResultFeedback(res, "ক্যাশ মেলানো রেকর্ড সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun createFund(code: String, nameBn: String, nameEn: String, restricted: Boolean, purpose: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.createFund(code, nameBn, nameEn, restricted, purpose) } }
            emitResultFeedback(res, "নতুন তহবিল যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun closeFiscalPeriod(periodId: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.accounting.closeFiscalPeriod(periodId) } }
            emitResultFeedback(res, "হিসাবকাল সফলভাবে বন্ধ করা হয়েছে")
        }
    }

    // --- Contributions ---
    fun createContributionPlan(personId: String, fundId: String, amountMinor: Long, startDate: String, notes: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.contributions.createPlan(personId, fundId, amountMinor, startDate, notes) } }
            emitResultFeedback(res, "মাসিক চাঁদা পরিকল্পনা যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun generateMonthlyObligations(periodYm: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.contributions.generateMonthlyObligations(periodYm) } }
            if (res is DomainResult.Success) {
                _snackbarMessage.tryEmit("${res.data} টি নতুন মাসিক চাঁদার তালিকা তৈরি হয়েছে")
            } else emitResultFeedback(res, "")
        }
    }

    fun collectContribution(
        personId: String,
        assetAccountId: String,
        fundId: String,
        paymentMethod: String,
        totalPaymentMinor: Long,
        allocations: Map<String, Long>,
        localDate: String,
        memo: String,
        onResult: (DomainResult<JournalEntryEntity>) -> Unit
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.contributions.collectContribution(
                        personId, assetAccountId, fundId, paymentMethod, totalPaymentMinor, allocations, localDate, memo
                    )
                }
            }
            if (res is DomainResult.Success) {
                _snackbarMessage.tryEmit("চাঁদা সংরক্ষিত হয়েছে (${res.data.receiptNo ?: ""})")
            }
            onResult(res)
        }
    }

    fun waiveObligation(obligationId: String, reason: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.contributions.waiveObligation(obligationId, reason) } }
            emitResultFeedback(res, "মাসিক চাঁদা মওকুফ করা হয়েছে")
        }
    }

    // --- People, Committee, Staff, Worship, Assets, Welfare ---
    fun savePerson(existingId: String?, nameBn: String, nameEn: String, phone: String, area: String, roles: Set<String>, notes: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.savePerson(existingId, nameBn, nameEn, phone, area, roles, notes) } }
            emitResultFeedback(res, "সদস্যের তথ্য সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun archivePerson(personId: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.archivePerson(personId) } }
            emitResultFeedback(res, "সদস্য আর্কাইভ করা হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun createCommitteeTerm(title: String, startDate: String, endDate: String, method: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.createCommitteeTerm(title, startDate, endDate, method) } }
            emitResultFeedback(res, "নতুন কমিটি মেয়াদ যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun addCommitteeMember(termId: String, personId: String, positionBn: String, positionEn: String, joinedDate: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.addCommitteeMember(termId, personId, positionBn, positionEn, joinedDate) } }
            emitResultFeedback(res, "কমিটি সদস্য যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun saveMeeting(termId: String?, date: String, title: String, attendees: Int, agenda: String, minutes: String, resolutions: String, approve: Boolean, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.saveMeeting(termId, date, title, attendees, agenda, minutes, resolutions, approve) } }
            emitResultFeedback(res, "মিটিংয়ের কার্যবিবরণী সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun addStaff(personId: String, designationBn: String, designationEn: String, baseMinor: Long, allowanceMinor: Long, joinedDate: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.addStaffMember(personId, designationBn, designationEn, baseMinor, allowanceMinor, joinedDate) } }
            emitResultFeedback(res, "জনবল যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun generateMonthlyPayroll(periodYm: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.generateMonthlyPayroll(periodYm) } }
            if (res is DomainResult.Success) {
                _snackbarMessage.tryEmit("${res.data} জনের মাসিক বেতন শিট তৈরি হয়েছে")
            } else emitResultFeedback(res, "")
        }
    }

    fun approvePayroll(payrollId: String, deductionMinor: Long = 0L) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.approvePayroll(payrollId, deductionMinor) } }
            emitResultFeedback(res, "বেতন অনুমোদিত হয়েছে (পরিশোধের জন্য প্রস্তুত)")
        }
    }

    fun payPayroll(payrollId: String, assetAccountId: String, fundId: String, method: String, localDate: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.payPayrollAtomically(payrollId, assetAccountId, fundId, method, localDate) } }
            emitResultFeedback(res, "বেতন পরিশোধ ও খতিয়ানে পোস্ট হয়েছে")
        }
    }

    fun savePrayerSchedule(code: PrayerCode, adhan: String, jamaat: String, sourceType: String, notes: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.savePrayerSchedule(code, adhan, jamaat, sourceType, notes) } }
            emitResultFeedback(res, "${code.labelBn} এর সময়সূচি সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun saveNotice(title: String, body: String, category: String, eventDate: String, showOnDisplay: Boolean, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.saveNotice(title, body, category, eventDate, showOnDisplay) } }
            emitResultFeedback(res, "নোটিশ সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun updateNoticeStatus(noticeId: String, status: String, showOnDisplay: Boolean) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.updateNoticeStatus(noticeId, status, showOnDisplay) } }
            emitResultFeedback(res, "নোটিশের অবস্থা হালনাগাদ হয়েছে")
        }
    }

    fun saveAsset(code: String, name: String, category: String, location: String, qty: Int, condition: String, custodian: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.saveAsset(code, name, category, location, qty, condition, custodian) } }
            emitResultFeedback(res, "সম্পদ/ওয়াকফ রেকর্ড যুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun createWelfareCase(alias: String, category: String, requestedMinor: Long, fundId: String?, notes: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.createWelfareCase(alias, category, requestedMinor, fundId, notes) } }
            emitResultFeedback(res, "কল্যাণ আবেদন নথিভুক্ত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun disburseWelfare(caseId: String, approvedMinor: Long, assetAccountId: String, fundId: String, localDate: String) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.disburseWelfareCase(caseId, approvedMinor, assetAccountId, fundId, localDate) } }
            emitResultFeedback(res, "সহায়তা বিতরণ ও খতিয়ানে পোস্ট হয়েছে")
        }
    }

    // --- Users & Settings ---
    fun createUser(name: String, username: String, password: String, role: RoleCode, designation: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.createLocalUser(name, username, password, role, designation) } }
            emitResultFeedback(res, "নতুন ব্যবহারকারী তৈরি হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun setUserActive(userId: String, active: Boolean) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.setUserActive(userId, active) } }
            emitResultFeedback(res, if (active) "ব্যবহারকারী সক্রিয় করা হয়েছে" else "ব্যবহারকারী নিষ্ক্রিয় করা হয়েছে")
        }
    }

    fun updateMosqueSettings(
        nameBn: String, nameEn: String, district: String, upazila: String, address: String,
        regRef: String, makerChecker: Boolean, thresholdMinor: Long
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.authAndSetup.updateMosqueSettings(nameBn, nameEn, district, upazila, address, regRef, makerChecker, thresholdMinor)
                }
            }
            emitResultFeedback(res, "মসজিদ প্রোফাইল ও নীতি সংরক্ষিত হয়েছে")
        }
    }

    fun toggleModule(key: ModuleKey, enabled: Boolean) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.setModuleEnabled(key, enabled) } }
            emitResultFeedback(res, "মডিউল সেটিংস সংরক্ষিত হয়েছে")
        }
    }

    // --- Backup & Restore ---
    fun buildEncryptedBackup(passphrase: String, onReady: (DomainResult<ByteArray>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.backup.createEncryptedBackup(passphrase) } }
            onReady(res)
        }
    }

    fun markBackupExported(fileName: String) {
        viewModelScope.launch {
            container.preferences.recordBackupExported(clock.nowMillis(), fileName)
            _snackbarMessage.tryEmit("এনক্রিপ্টেড ব্যাকআপ সংরক্ষিত হয়েছে: $fileName")
        }
    }

    fun inspectBackupBytes(bytes: ByteArray, passphrase: String, onResult: (DomainResult<BackupPreview>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { container.backup.inspectBackup(bytes, passphrase) }
            onResult(res)
        }
    }

    fun restoreBackupBytes(bytes: ByteArray, passphrase: String, fileName: String, onResult: (DomainResult<BackupPreview>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { container.backup.restoreBackup(bytes, passphrase, fileName) }
            if (res is DomainResult.Success) {
                _snackbarMessage.tryEmit("ব্যাকআপ পুনরুদ্ধার সম্পন্ন — নিরাপত্তার জন্য পুনরায় লগইন করুন")
            }
            onResult(res)
        }
    }

    // --- Reports Export ---
    fun generateMonthlyPdf(onReady: (File) -> Unit) {
        val m = activeMosque.value ?: return
        val prefs = preferences.value
        runAction {
            val file = withContext(Dispatchers.IO) {
                container.reportExporter.exportMonthlyStatementPdf(
                    mosque = m,
                    periodLabel = clock.formatYearMonthDisplay(selectedPeriodYm.value, prefs.language, prefs.useBanglaDigits),
                    accountBalances = accountBalances.value,
                    fundBalances = fundBalances.value,
                    recentEntries = container.database.accountingDao().getAllJournalEntries(m.id).reversed(),
                    lang = prefs.language,
                    useBanglaDigits = prefs.useBanglaDigits
                )
            }
            onReady(file)
        }
    }

    fun generateReceiptPdf(entry: JournalEntryEntity, onReady: (File) -> Unit) {
        val m = activeMosque.value ?: return
        val prefs = preferences.value
        runAction {
            val file = withContext(Dispatchers.IO) {
                container.reportExporter.exportReceiptPdf(m, entry, prefs.language, prefs.useBanglaDigits)
            }
            onReady(file)
        }
    }

    fun generateLedgerCsv(onReady: (File) -> Unit) {
        val m = activeMosque.value ?: return
        runAction {
            val file = withContext(Dispatchers.IO) {
                val all = container.database.accountingDao().getAllJournalEntries(m.id).reversed()
                container.reportExporter.exportLedgerCsv(m, all)
            }
            onReady(file)
        }
    }

    fun getPersonObligations(personId: String): Flow<List<ObligationSummaryRow>> {
        val s = session.value ?: return flowOf(emptyList())
        return container.database.contributionDao().observeObligationsForPerson(s.mosqueId, personId)
    }

    fun getPersonEntries(personId: String): Flow<List<JournalEntryEntity>> {
        val s = session.value ?: return flowOf(emptyList())
        return container.database.accountingDao().observeEntriesForPerson(s.mosqueId, personId)
    }

    suspend fun getEntryLines(entryId: String): List<JournalLineEntity> {
        val s = session.value ?: return emptyList()
        return withContext(Dispatchers.IO) {
            container.database.accountingDao().getLinesForEntry(s.mosqueId, entryId)
        }
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
    }

    private inline fun <T> safeCall(block: () -> DomainResult<T>): DomainResult<T> {
        return try {
            block()
        } catch (e: SecurityException) {
            DomainResult.Failure("এই কাজটি করার অনুমতি আপনার রোলে নেই", e.message ?: "Permission denied", "UNAUTHORIZED")
        } catch (e: Exception) {
            DomainResult.Failure("সংরক্ষণ ব্যর্থ হয়েছে: ${e.message ?: "অজানা ত্রুটি"}", e.message ?: "Operation failed", "ERROR")
        }
    }

    private fun <T> emitResultFeedback(res: DomainResult<T>, successMsg: String) {
        when (res) {
            is DomainResult.Success -> if (successMsg.isNotEmpty()) _snackbarMessage.tryEmit(successMsg)
            is DomainResult.Failure -> _snackbarMessage.tryEmit(res.message(preferences.value.language))
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MihrabViewModel(container) as T
    }
}
