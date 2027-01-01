package com.example.feature

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.backup.BackupPreview
import com.example.core.backup.BackupService
import com.example.core.data.UiPreferences
import com.example.core.database.*
import com.example.core.domain.*
import com.example.core.model.*
import com.example.core.reporting.ReportSnapshot
import com.example.core.reporting.ReportType
import com.example.core.security.ActiveSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

data class AppBootstrapState(
    val loading: Boolean = true,
    val initialized: Boolean = false,
    val mosques: List<MosqueEntity> = emptyList(),
    val activeUsersForLock: List<LockUserItem> = emptyList(),
    val selectedMosqueForLock: MosqueEntity? = null,
    val errorMessage: String? = null
)

data class FinanceDashboardSnapshot(
    val cashMinor: Long = 0L,
    val bankMinor: Long = 0L,
    val mobileMinor: Long = 0L,
    val monthIncomeMinor: Long = 0L,
    val monthExpenseMinor: Long = 0L,
    val monthPostedCount: Int = 0
)

/**
 * Strictly sanitized immutable projection for the public Mosque Display Board (P2-17).
 * Never carries financial, donor, member, staff, welfare, or credential fields.
 */
data class PublicDisplaySnapshot(
    val mosqueNameBn: String,
    val mosqueNameEn: String,
    val locality: String,
    val zoneId: String,
    val logoPath: String,
    val prayerSchedules: List<PrayerScheduleEntity>,
    val approvedNotices: List<MosqueNoticeEntity>,
    val settings: DisplaySettingsEntity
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

    private val _ledgerLimit = MutableStateFlow(50)
    val ledgerLimit: StateFlow<Int> = _ledgerLimit.asStateFlow()

    private val _auditLimit = MutableStateFlow(80)

    private val _reportPreview = MutableStateFlow<ReportSnapshot?>(null)
    val reportPreview: StateFlow<ReportSnapshot?> = _reportPreview.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val activeActions = AtomicInteger(0)

    private val _bootstrapRetryTrigger = MutableStateFlow(0)

    @Volatile
    private var lastBackgroundedMillis: Long = 0L

    fun retryBootstrap() {
        _bootstrapRetryTrigger.value = _bootstrapRetryTrigger.value + 1
    }

    // Bootstrap state using minimal LockUserItem DTO (P1-09: zero passwordSalt/passwordHash in UI state)
    // Explicitly exposes loading, success, and recoverable error states so startup never stalls indefinitely.
    val bootstrap: StateFlow<AppBootstrapState> = _bootstrapRetryTrigger
        .flatMapLatest {
            flow {
                emit(AppBootstrapState(loading = true))
                emitAll(
                    container.database.mosqueDao().observeMosques()
                        .flatMapLatest { mosques ->
                            val first = mosques.firstOrNull()
                            if (first == null) {
                                flowOf(AppBootstrapState(loading = false, initialized = false))
                            } else {
                                container.database.userDao().observeLockUsers(first.id).map { users ->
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
                )
            }.catch { cause ->
                if (cause is CancellationException) throw cause
                val detail = cause.localizedMessage?.takeIf { it.isNotBlank() } ?: cause.javaClass.simpleName
                emit(
                    AppBootstrapState(
                        loading = false,
                        initialized = false,
                        errorMessage = "ডাটাবেস চালু করতে সমস্যা হয়েছে ($detail)। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    )
                )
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
                container.database.accountingDao().observePeriodFlowTotals(
                    s.mosqueId,
                    MosqueDateValidator.monthStartDate(ym),
                    MosqueDateValidator.monthEndDate(ym)
                )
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
        session, _ledgerStatusFilter, _ledgerKindFilter, _ledgerSearch, _ledgerLimit
    ) { s, st, kd, q, lim -> Quint(s, st, kd, q, lim) }
        .flatMapLatest { (s, st, kd, q, lim) ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(emptyList())
            else container.database.accountingDao().observeFilteredEntries(s.mosqueId, st, kd, q.trim(), lim)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLedgerTotalCount: StateFlow<Int> = combine(
        session, _ledgerStatusFilter, _ledgerKindFilter, _ledgerSearch
    ) { s, st, kd, q -> Quad(s, st, kd, q) }
        .flatMapLatest { (s, st, kd, q) ->
            if (s == null || !s.has(Permission.VIEW_FINANCE_DETAIL)) flowOf(0)
            else container.database.accountingDao().observeFilteredEntryCount(s.mosqueId, st, kd, q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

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

    val displaySettings: StateFlow<DisplaySettingsEntity?> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_WORSHIP)) flowOf(null)
            else container.database.governanceAndOpsDao().observeDisplaySettings(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val publicDisplaySnapshot: StateFlow<PublicDisplaySnapshot?> = combine(
        activeMosque, prayerSchedules, notices, displaySettings
    ) { m, scheds, nList, cfg ->
        if (m == null) null
        else {
            val locality = listOf(m.upazila, m.district).filter { it.isNotBlank() }.joinToString(", ")
            PublicDisplaySnapshot(
                mosqueNameBn = m.nameBn,
                mosqueNameEn = m.nameEn,
                locality = locality,
                zoneId = m.zoneId,
                logoPath = m.logoPath,
                prayerSchedules = scheds,
                approvedNotices = nList.filter { it.status == NoticeStatus.APPROVED && it.showOnDisplay },
                settings = cfg ?: DisplaySettingsEntity(mosqueId = m.id)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    val auditEvents: StateFlow<List<AuditEventEntity>> = combine(session, _auditLimit) { s, lim -> s to lim }
        .flatMapLatest { (s, lim) ->
            if (s == null || !s.has(Permission.VIEW_AUDIT_LOG)) flowOf(emptyList())
            else container.database.governanceAndOpsDao().observeAuditEvents(s.mosqueId, lim)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditTotalCount: StateFlow<Int> = session
        .flatMapLatest { s ->
            if (s == null || !s.has(Permission.VIEW_AUDIT_LOG)) flowOf(0)
            else container.database.governanceAndOpsDao().observeAuditEventCount(s.mosqueId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun isModuleEnabled(key: ModuleKey): Boolean = enabledModules.value[key.code] ?: key.defaultEnabled

    // --- UI Preferences & Pagination ---
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { container.preferences.setLanguage(lang) }
    fun setBanglaDigits(enabled: Boolean) = viewModelScope.launch { container.preferences.setBanglaDigits(enabled) }
    fun setEasyMode(enabled: Boolean) = viewModelScope.launch { container.preferences.setEasyMode(enabled) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.preferences.setThemeMode(mode) }
    fun setSelectedPeriodYm(ym: String) { _selectedPeriodYm.value = ym }
    fun setLedgerSearch(q: String) { _ledgerSearch.value = q; _ledgerLimit.value = 50 }
    fun setLedgerStatusFilter(s: String) { _ledgerStatusFilter.value = s; _ledgerLimit.value = 50 }
    fun setLedgerKindFilter(k: String) { _ledgerKindFilter.value = k; _ledgerLimit.value = 50 }
    fun loadMoreLedger() { _ledgerLimit.value = _ledgerLimit.value + 50 }
    fun loadMoreAudit() { _auditLimit.value = _auditLimit.value + 80 }

    fun lockApp() {
        _reportPreview.value = null
        container.sessionManager.lock()
    }

    fun onAppBackgrounded() {
        lastBackgroundedMillis = clock.nowMillis()
    }

    fun onAppForegrounded() {
        val bg = lastBackgroundedMillis
        if (bg <= 0L || session.value == null) return
        val timeoutMin = activeMosque.value?.inactivityLockMinutes ?: 5
        if (timeoutMin > 0 && (clock.nowMillis() - bg) >= timeoutMin * 60_000L) {
            lockApp()
        }
        lastBackgroundedMillis = 0L
    }

    fun postMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // --- Auth & Setup ---
    fun setupNewMosque(cmd: NewMosqueSetupCommand, onResult: (DomainResult<ActiveSession>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.setupNewMosque(cmd) } }
            onResult(res)
        }
    }

    fun login(mosqueId: String, username: String, password: String, onResult: (DomainResult<ActiveSession>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.authenticate(mosqueId, username, password) } }
            onResult(res)
        }
    }

    fun verifyCurrentUserPassword(password: String, onResult: (Boolean) -> Unit) {
        runAction {
            val ok = withContext(Dispatchers.IO) {
                try {
                    container.authAndSetup.verifyCurrentUserPassword(password)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            }
            onResult(ok)
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onResult: (DomainResult<Unit>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.changePassword(currentPassword, newPassword) } }
            emitResultFeedback(res, "পাসওয়ার্ড সফলভাবে পরিবর্তিত হয়েছে")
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

    fun resubmitReturnedEntry(
        entryId: String,
        expectedVersion: Int,
        amountMinor: Long,
        localDate: String,
        primaryAssetAccountId: String,
        counterAccountId: String,
        fundId: String,
        paymentMethod: String,
        memo: String,
        referenceNo: String,
        onResult: (DomainResult<JournalEntryEntity>) -> Unit
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.accounting.resubmitReturnedEntry(
                        entryId = entryId,
                        expectedVersion = expectedVersion,
                        amountMinor = amountMinor,
                        localDate = localDate,
                        primaryAssetAccountId = primaryAssetAccountId,
                        counterAccountId = counterAccountId,
                        fundId = fundId,
                        paymentMethod = paymentMethod,
                        memo = memo,
                        referenceNo = referenceNo
                    )
                }
            }
            emitResultFeedback(res, "সংশোধিত লেনদেন পুনরায় দাখিল হয়েছে")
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
            val msg = when {
                approve -> "অনুমোদিত ও খতিয়ানে যুক্ত হয়েছে"
                returnForEdit -> "সংশোধনের জন্য ফেরত পাঠানো হয়েছে"
                else -> "লেনদেন বাতিল করা হয়েছে"
            }
            emitResultFeedback(res, msg)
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
        operationId: String = UUID.randomUUID().toString(),
        onResult: (DomainResult<JournalEntryEntity>) -> Unit
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.contributions.collectContribution(
                        personId = personId,
                        assetAccountId = assetAccountId,
                        fundId = fundId,
                        paymentMethod = paymentMethod,
                        totalPaymentMinor = totalPaymentMinor,
                        allocations = allocations,
                        localDate = localDate,
                        memo = memo,
                        operationId = operationId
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

    // --- People, Committee, Staff, Worship, Display, Assets, Welfare ---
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

    fun payPayroll(payrollId: String, assetAccountId: String, fundId: String, method: String, localDate: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.payPayrollAtomically(payrollId, assetAccountId, fundId, method, localDate) } }
            emitResultFeedback(res, "বেতন পরিশোধ ও খতিয়ানে পোস্ট হয়েছে")
            if (res is DomainResult.Success) onDone()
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

    fun saveDisplaySettings(
        template: DisplayTemplate,
        use24Hour: Boolean,
        useBanglaDigits: Boolean,
        noticeDurationSec: Int,
        darkTheme: Boolean,
        onDone: () -> Unit = {}
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall { container.operations.saveDisplaySettings(template, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme) }
            }
            emitResultFeedback(res, "ডিসপ্লে বোর্ড সেটিংস সংরক্ষিত হয়েছে")
            if (res is DomainResult.Success) onDone()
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

    fun approveWelfare(caseId: String, approvedMinor: Long, fundId: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.approveWelfareCase(caseId, approvedMinor, fundId) } }
            emitResultFeedback(res, "কল্যাণ আবেদন অনুমোদিত হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun disburseWelfare(caseId: String, approvedMinor: Long, assetAccountId: String, fundId: String, localDate: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.operations.disburseWelfareCase(caseId, approvedMinor, assetAccountId, fundId, localDate) } }
            emitResultFeedback(res, "সহায়তা বিতরণ ও খতিয়ানে পোস্ট হয়েছে")
            if (res is DomainResult.Success) onDone()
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
        nameBn: String,
        nameEn: String,
        district: String,
        upazila: String,
        address: String,
        regRef: String,
        makerChecker: Boolean,
        thresholdMinor: Long,
        contactPhone: String = "",
        establishedYear: String = "",
        inactivityLockMinutes: Int = 5
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.authAndSetup.updateMosqueSettings(
                        nameBn = nameBn,
                        nameEn = nameEn,
                        district = district,
                        upazila = upazila,
                        address = address,
                        registrationRef = regRef,
                        makerCheckerEnabled = makerChecker,
                        approvalThresholdMinor = thresholdMinor,
                        contactPhone = contactPhone,
                        establishedYear = establishedYear,
                        inactivityLockMinutes = inactivityLockMinutes
                    )
                }
            }
            emitResultFeedback(res, "মসজিদ প্রোফাইল ও নীতি সংরক্ষিত হয়েছে")
        }
    }

    fun updateMosqueLogoPath(logoPath: String, onDone: () -> Unit = {}) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.updateMosqueLogoPath(logoPath) } }
            emitResultFeedback(res, if (logoPath.isBlank()) "মসজিদের ছবি সরানো হয়েছে" else "মসজিদের ছবি হালনাগাদ হয়েছে")
            if (res is DomainResult.Success) onDone()
        }
    }

    fun toggleModule(key: ModuleKey, enabled: Boolean) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.authAndSetup.setModuleEnabled(key, enabled) } }
            emitResultFeedback(res, "মডিউল সেটিংস সংরক্ষিত হয়েছে")
        }
    }

    // --- Backup & Restore (SAF off-main-thread streaming & guarded overwrite: P0-03, P1-10) ---
    fun buildEncryptedBackup(passphrase: String, onReady: (DomainResult<ByteArray>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { safeCall { container.backup.createEncryptedBackup(passphrase) } }
            onReady(res)
        }
    }

    fun writeBackupToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        bytes: ByteArray,
        fileName: String,
        onResult: (DomainResult<Unit>) -> Unit
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                try {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: return@withContext DomainResult.Failure("ফাইল খোলা যায়নি", "Unable to open output stream")
                    container.preferences.recordBackupExported(clock.nowMillis(), fileName)
                    DomainResult.Success(Unit)
                } catch (e: Exception) {
                    DomainResult.Failure("ব্যাকআপ লেখা যায়নি: ${e.message ?: ""}", e.message ?: "Write failed")
                }
            }
            emitResultFeedback(res, "এনক্রিপ্টেড ব্যাকআপ সংরক্ষিত হয়েছে: $fileName")
            onResult(res)
        }
    }

    fun readBackupUriSafely(
        contentResolver: ContentResolver,
        uri: Uri,
        onResult: (DomainResult<ByteArray>) -> Unit
    ) {
        runAction {
            val res: DomainResult<ByteArray> = withContext(Dispatchers.IO) {
                try {
                    val stream = contentResolver.openInputStream(uri)
                        ?: return@withContext DomainResult.Failure("ফাইল পড়া যায়নি", "Unable to open input stream")
                    DomainResult.Success(stream.use { BackupService.readBoundedBytes(it) })
                } catch (e: Exception) {
                    DomainResult.Failure("ব্যাকআপ ফাইল পড়া যায়নি: ${e.message ?: ""}", e.message ?: "Read failed")
                }
            }
            onResult(res)
        }
    }

    fun inspectBackupBytes(bytes: ByteArray, passphrase: String, onResult: (DomainResult<BackupPreview>) -> Unit) {
        runAction {
            val res = withContext(Dispatchers.IO) { container.backup.inspectBackup(bytes, passphrase) }
            onResult(res)
        }
    }

    fun restoreBackupBytes(
        bytes: ByteArray,
        passphrase: String,
        fileName: String,
        confirmReplaceExisting: Boolean = false,
        adminPassword: String? = null,
        onResult: (DomainResult<BackupPreview>) -> Unit
    ) {
        runAction {
            val res = withContext(Dispatchers.IO) {
                container.backup.restoreBackup(
                    bytes = bytes,
                    passphrase = passphrase,
                    fileName = fileName,
                    confirmReplaceExisting = confirmReplaceExisting,
                    adminPassword = adminPassword
                )
            }
            if (res is DomainResult.Success) {
                _reportPreview.value = null
                _snackbarMessage.tryEmit("ব্যাকআপ পুনরুদ্ধার সম্পন্ন — নিরাপত্তার জন্য পুনরায় লগইন করুন")
            }
            onResult(res)
        }
    }

    // --- Report Studio & Period-Bounded RBAC-Checked Exports (P0-01 & P0-04) ---
    fun loadReportPreview(reportType: ReportType, startDate: String, endDate: String, periodLabel: String) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                safeCall { container.reportService.buildReportSnapshot(reportType, startDate, endDate, periodLabel) }
            }
            when (res) {
                is DomainResult.Success -> _reportPreview.value = res.data
                is DomainResult.Failure -> {
                    _reportPreview.value = null
                    _snackbarMessage.tryEmit(res.message(preferences.value.language))
                }
            }
        }
    }

    fun exportStudioPdf(
        reportType: ReportType,
        startDate: String,
        endDate: String,
        periodLabel: String,
        onReady: (File) -> Unit
    ) {
        val prefs = preferences.value
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall {
                    container.reportService.exportReportPdf(
                        reportType = reportType,
                        startDate = startDate,
                        endDate = endDate,
                        periodLabel = periodLabel,
                        lang = prefs.language,
                        useBanglaDigits = prefs.useBanglaDigits
                    )
                }
            }
            when (res) {
                is DomainResult.Success -> onReady(res.data)
                is DomainResult.Failure -> _snackbarMessage.tryEmit(res.message(prefs.language))
            }
        }
    }

    fun exportStudioCsv(
        startDate: String,
        endDate: String,
        periodLabel: String,
        onReady: (File) -> Unit
    ) {
        val prefs = preferences.value
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall { container.reportService.exportPeriodCsv(startDate, endDate, periodLabel) }
            }
            when (res) {
                is DomainResult.Success -> onReady(res.data)
                is DomainResult.Failure -> _snackbarMessage.tryEmit(res.message(prefs.language))
            }
        }
    }

    fun generateReceiptPdf(entry: JournalEntryEntity, onReady: (File) -> Unit) {
        val prefs = preferences.value
        runAction {
            val res = withContext(Dispatchers.IO) {
                safeCall { container.reportService.exportReceiptPdf(entry.id, prefs.language, prefs.useBanglaDigits) }
            }
            when (res) {
                is DomainResult.Success -> onReady(res.data)
                is DomainResult.Failure -> _snackbarMessage.tryEmit(res.message(prefs.language))
            }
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

    suspend fun getEntryById(entryId: String): JournalEntryEntity? {
        val s = session.value ?: return null
        if (!s.has(Permission.VIEW_FINANCE_DETAIL)) return null
        return withContext(Dispatchers.IO) {
            container.database.accountingDao().getEntryById(s.mosqueId, entryId)
        }
    }

    suspend fun getEntryApprovals(entryId: String): List<ApprovalRecordEntity> {
        val s = session.value ?: return emptyList()
        if (!s.has(Permission.VIEW_FINANCE_DETAIL)) return emptyList()
        return withContext(Dispatchers.IO) {
            container.database.accountingDao().getApprovalsForEntry(s.mosqueId, entryId)
        }
    }

    suspend fun getPersonById(personId: String): PersonEntity? {
        val s = session.value ?: return null
        if (!s.has(Permission.VIEW_PEOPLE)) return null
        return withContext(Dispatchers.IO) {
            container.database.personDao().getPersonById(s.mosqueId, personId)
        }
    }

    fun shiftSelectedPeriod(deltaMonths: Int) {
        val current = _selectedPeriodYm.value
        val year = current.substring(0, 4).toIntOrNull() ?: return
        val month = current.substring(5, 7).toIntOrNull() ?: return
        val total = year * 12 + (month - 1) + deltaMonths
        val nextYear = total / 12
        val nextMonth = (total % 12) + 1
        if (nextYear in 1900..2100 && nextMonth in 1..12) {
            _selectedPeriodYm.value = String.format(java.util.Locale.US, "%04d-%02d", nextYear, nextMonth)
        }
    }

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = activeActions.incrementAndGet() > 0
            try {
                block()
            } finally {
                _busy.value = activeActions.decrementAndGet().coerceAtLeast(0) > 0
            }
        }
    }

    private inline fun <T> safeCall(block: () -> DomainResult<T>): DomainResult<T> {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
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
    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MihrabViewModel(container) as T
    }
}
