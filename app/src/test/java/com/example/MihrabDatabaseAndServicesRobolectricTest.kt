package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.BackupService
import com.example.core.data.PreferencesRepository
import com.example.core.database.MihrabDatabase
import com.example.core.domain.*
import com.example.core.model.*
import com.example.core.reporting.ReportExporter
import com.example.core.reporting.ReportService
import com.example.core.reporting.ReportType
import com.example.core.security.BackupCrypto
import com.example.core.security.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MihrabDatabaseAndServicesRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: MihrabDatabase
    private lateinit var sessionManager: SessionManager
    private lateinit var prefs: PreferencesRepository
    private lateinit var clock: MosqueClock
    private lateinit var auth: AuthAndSetupService
    private lateinit var accounting: AccountingService
    private lateinit var contributions: ContributionService
    private lateinit var ops: OperationsService
    private lateinit var backup: BackupService
    private lateinit var reportExporter: ReportExporter
    private lateinit var reportService: ReportService

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = MihrabDatabase.createInMemory(context)
        sessionManager = SessionManager()
        prefs = PreferencesRepository(context)
        clock = SystemMosqueClock { 1798700000000L } // 2026-12-31
        auth = AuthAndSetupService(db, sessionManager, prefs, clock)
        accounting = AccountingService(db, sessionManager, prefs, clock)
        contributions = ContributionService(db, accounting, sessionManager, prefs, clock)
        ops = OperationsService(db, accounting, sessionManager, prefs, clock)
        backup = BackupService(db, sessionManager, prefs, clock)
        reportExporter = ReportExporter(context, clock)
        reportService = ReportService(db, sessionManager, reportExporter, clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun bootstrapStandardMosque(
        makerChecker: Boolean = false,
        thresholdMinor: Long = 5000_00L,
        openingCashMinor: Long = 10000_00L,
        openingBankMinor: Long = 5000_00L
    ): String {
        val setup = auth.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "বাইতুল আমান জামে মসজিদ",
                nameEn = "Baitul Aman Jame Mosque",
                profileType = MosqueProfileType.LOCAL_COMMUNITY,
                district = "Dhaka",
                upazila = "Mirpur",
                address = "Section 10",
                makerCheckerEnabled = makerChecker,
                approvalThresholdMinor = thresholdMinor,
                ownerDisplayName = "Abdur Rahman",
                ownerUsername = "admin",
                ownerPassword = "password123",
                openingCashMinor = openingCashMinor,
                openingBankMinor = openingBankMinor,
                openingDateIso = "2026-12-01"
            )
        )
        assertTrue(setup is DomainResult.Success)
        return (setup as DomainResult.Success).data.mosqueId
    }

    @Test
    fun openingBalance_isNotIncome_andTransferDoesNotInflateIncome() = runTest {
        val mosqueId = bootstrapStandardMosque()

        val flowAfterOpen = db.accountingDao().getPeriodFlowTotals(mosqueId, "2026-12-01", "2026-12-31")
        assertEquals(0L, flowAfterOpen.totalIncomeMinor)
        assertEquals(0L, flowAfterOpen.totalExpenseMinor)

        val accounts = db.accountingDao().getAllAccounts(mosqueId)
        val cash = accounts.first { it.code == "1001" }
        val bank = accounts.first { it.code == "1002" }
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        val tr = accounting.recordTransaction(
            RecordTransactionCommand(
                kind = JournalKind.TRANSFER,
                amountMinor = 3000_00L,
                localDate = "2026-12-05",
                primaryAssetAccountId = cash.id,
                counterAccountId = bank.id,
                fundId = genFund.id,
                paymentMethod = PaymentMethodCode.BANK,
                memo = "ব্যাংকে নগদ জমা"
            )
        )
        assertTrue(tr is DomainResult.Success)

        val balances = db.accountingDao().observeAccountBalances(mosqueId).first()
        assertEquals(7000_00L, balances.first { it.code == "1001" }.netBalanceMinor)
        assertEquals(8000_00L, balances.first { it.code == "1002" }.netBalanceMinor)

        val flowAfterTransfer = db.accountingDao().getPeriodFlowTotals(mosqueId, "2026-12-01", "2026-12-31")
        assertEquals(0L, flowAfterTransfer.totalIncomeMinor)
        assertEquals(0L, flowAfterTransfer.totalExpenseMinor)
    }

    @Test
    fun p0_01_committeeMemberCanExportAggregateOnly_blockedFromDetailedAndReceipts() = runTest {
        val mosqueId = bootstrapStandardMosque()
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val donInc = db.accountingDao().getAccountByCode(mosqueId, "4001")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        val donation = (accounting.recordTransaction(
            RecordTransactionCommand(
                kind = JournalKind.DONATION,
                amountMinor = 2500_00L,
                localDate = "2026-12-10",
                primaryAssetAccountId = cash.id,
                counterAccountId = donInc.id,
                fundId = genFund.id,
                paymentMethod = PaymentMethodCode.CASH,
                personDisplayName = "গোপন দাতা করিম",
                memo = "মসজিদ উন্নয়নে দান"
            )
        ) as DomainResult.Success).data

        // Create Committee Member & login as them
        assertTrue(auth.createLocalUser("কমিটি সদস্য", "committee1", "comm1234", RoleCode.COMMITTEE_MEMBER, "সদস্য") is DomainResult.Success)
        assertTrue(auth.authenticate(mosqueId, "committee1", "comm1234") is DomainResult.Success)

        // Aggregate Committee Summary succeeds and carries ZERO posted individual entries
        val aggSnap = reportService.buildReportSnapshot(ReportType.COMMITTEE_SUMMARY, "2026-12-01", "2026-12-31", "ডিসেম্বর ২০২৬")
        assertTrue(aggSnap is DomainResult.Success)
        val snapData = (aggSnap as DomainResult.Success).data
        assertFalse(snapData.isDetailedIncluded)
        assertTrue(snapData.postedEntries.isEmpty())
        assertEquals(2500_00L, snapData.periodIncomeMinor)

        // Detailed Statement, CSV, and Receipt MUST throw SecurityException
        try {
            reportService.buildReportSnapshot(ReportType.DETAILED_STATEMENT, "2026-12-01", "2026-12-31", "ডিসেম্বর ২০২৬")
            fail("Committee Member must not access DETAILED_STATEMENT")
        } catch (_: SecurityException) { /* expected */ }

        try {
            reportService.exportPeriodCsv("2026-12-01", "2026-12-31", "ডিসেম্বর ২০২৬")
            fail("Committee Member must not export LEDGER_CSV")
        } catch (_: SecurityException) { /* expected */ }

        try {
            reportService.exportReceiptPdf(donation.id, AppLanguage.BANGLA, true)
            fail("Committee Member must not export individual receipt PDF")
        } catch (_: SecurityException) { /* expected */ }
    }

    @Test
    fun p0_02_competingRestrictedFundApprovals_secondApprovalFailsInsufficientFund() = runTest {
        val mosqueId = bootstrapStandardMosque(makerChecker = true, thresholdMinor = 1000_00L)
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val donInc = db.accountingDao().getAccountByCode(mosqueId, "4001")!!
        val expAcc = db.accountingDao().getAccountByCode(mosqueId, "5004")!!
        val zakatFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "ZAK" }

        // Seed exactly 10,000 BDT into restricted Zakat fund
        assertTrue(
            accounting.recordTransaction(
                RecordTransactionCommand(JournalKind.DONATION, 10000_00L, "2026-12-02", cash.id, donInc.id, zakatFund.id, PaymentMethodCode.CASH, memo = "যাকাত সংগ্রহ")
            ) is DomainResult.Success
        )

        // Create Treasurer to submit two competing 7,000 BDT restricted-fund expenses
        assertTrue(auth.createLocalUser("কোষাধ্যক্ষ", "treasurer1", "treas123", RoleCode.TREASURER, "কোষাধ্যক্ষ") is DomainResult.Success)
        assertTrue(auth.authenticate(mosqueId, "treasurer1", "treas123") is DomainResult.Success)

        val e1 = (accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.EXPENSE, 7000_00L, "2026-12-05", cash.id, expAcc.id, zakatFund.id, PaymentMethodCode.CASH, memo = "যাকাত ব্যয় ১")
        ) as DomainResult.Success).data
        val e2 = (accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.EXPENSE, 7000_00L, "2026-12-05", cash.id, expAcc.id, zakatFund.id, PaymentMethodCode.CASH, memo = "যাকাত ব্যয় ২")
        ) as DomainResult.Success).data
        assertEquals(JournalStatus.SUBMITTED, e1.status)
        assertEquals(JournalStatus.SUBMITTED, e2.status)

        // Admin approves first (leaves 3,000 BDT); second approval MUST fail with INSUFFICIENT_FUND
        assertTrue(auth.authenticate(mosqueId, "admin", "password123") is DomainResult.Success)
        val firstApprove = accounting.reviewJournalEntry(e1.id, e1.version, approve = true)
        assertTrue(firstApprove is DomainResult.Success)

        val secondApprove = accounting.reviewJournalEntry(e2.id, e2.version, approve = true)
        assertTrue(secondApprove is DomainResult.Failure)
        assertEquals("INSUFFICIENT_FUND", (secondApprove as DomainResult.Failure).code)

        // Verify restricted Zakat fund balance never went negative
        val zakBal = db.accountingDao().getFundBalance(mosqueId, zakatFund.id)!!
        assertEquals(3000_00L, zakBal.netResourceMinor)
    }

    @Test
    fun p0_03_and_p0_06_guardedRestore_andPerEntryIntegrityRejection() = runTest {
        val mosqueId = bootstrapStandardMosque()
        val backupBytes = (backup.createEncryptedBackup("BackupPass#2026") as DomainResult.Success).data

        // P0-03: Restore over initialized DB MUST fail without confirmation or with wrong admin password
        val noConfirm = backup.restoreBackup(backupBytes, "BackupPass#2026", confirmReplaceExisting = false, adminPassword = "password123")
        assertTrue(noConfirm is DomainResult.Failure)
        assertEquals("CONFIRMATION_REQUIRED", (noConfirm as DomainResult.Failure).code)

        val wrongAdminPwd = backup.restoreBackup(backupBytes, "BackupPass#2026", confirmReplaceExisting = true, adminPassword = "wrong_password")
        assertTrue(wrongAdminPwd is DomainResult.Failure)
        assertEquals("REAUTH_FAILED", (wrongAdminPwd as DomainResult.Failure).code)

        // Logged out attempt over initialized DB MUST fail with AUTH_REQUIRED
        sessionManager.lock()
        val loggedOut = backup.restoreBackup(backupBytes, "BackupPass#2026", confirmReplaceExisting = true, adminPassword = "password123")
        assertTrue(loggedOut is DomainResult.Failure)
        assertEquals("AUTH_REQUIRED", (loggedOut as DomainResult.Failure).code)

        // Re-authenticate and craft a tampered backup where GLOBAL Dr==Cr matches,
        // but TWO INDIVIDUAL journal entries are unbalanced (P0-06)
        assertTrue(auth.authenticate(mosqueId, "admin", "password123") is DomainResult.Success)
        val envJson = JSONObject(String(backupBytes, Charsets.UTF_8))
        val envelope = BackupCrypto.EncryptedEnvelope(
            format = envJson.getString("format"),
            kdfIterations = envJson.getInt("kdfIterations"),
            saltBase64 = envJson.getString("saltBase64"),
            ivBase64 = envJson.getString("ivBase64"),
            ciphertextBase64 = envJson.getString("ciphertextBase64"),
            payloadSha256 = envJson.getString("payloadSha256")
        )
        val decryptedJson = JSONObject(BackupCrypto.decrypt(envelope, "BackupPass#2026".toCharArray()))
        val cashId = db.accountingDao().getAccountByCode(mosqueId, "1001")!!.id
        val genFundId = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }.id
        val entriesArr = decryptedJson.getJSONArray("journalEntries")
        val linesArr = decryptedJson.getJSONArray("journalLines")
        val now = clock.nowMillis()
        // Add Entry A (Dr 500 only) and Entry B (Cr 500 only) -> global Dr==Cr, per-entry broken!
        entriesArr.put(JSONObject().apply {
            put("id", "bad-e1"); put("mosqueId", mosqueId); put("fiscalPeriodId", "p1")
            put("receiptNo", "R-BAD1"); put("kind", JournalKind.DONATION); put("status", JournalStatus.POSTED)
            put("localDate", "2026-12-12"); put("currencyCode", "BDT"); put("totalAmountMinor", 500_00L)
            put("paymentMethod", PaymentMethodCode.CASH); put("memo", "Tampered 1"); put("referenceNo", "")
            put("createdByUserId", "u1"); put("version", 1); put("createdAt", now)
        })
        entriesArr.put(JSONObject().apply {
            put("id", "bad-e2"); put("mosqueId", mosqueId); put("fiscalPeriodId", "p1")
            put("receiptNo", "R-BAD2"); put("kind", JournalKind.DONATION); put("status", JournalStatus.POSTED)
            put("localDate", "2026-12-12"); put("currencyCode", "BDT"); put("totalAmountMinor", 500_00L)
            put("paymentMethod", PaymentMethodCode.CASH); put("memo", "Tampered 2"); put("referenceNo", "")
            put("createdByUserId", "u1"); put("version", 1); put("createdAt", now)
        })
        linesArr.put(JSONObject().apply {
            put("id", "bad-l1"); put("mosqueId", mosqueId); put("journalEntryId", "bad-e1")
            put("accountId", cashId); put("fundId", genFundId); put("debitMinor", 500_00L); put("creditMinor", 0L); put("lineMemo", "")
        })
        linesArr.put(JSONObject().apply {
            put("id", "bad-l2"); put("mosqueId", mosqueId); put("journalEntryId", "bad-e2")
            put("accountId", cashId); put("fundId", genFundId); put("debitMinor", 0L); put("creditMinor", 500_00L); put("lineMemo", "")
        })
        val badEnvelope = BackupCrypto.encrypt(decryptedJson.toString(), "BackupPass#2026".toCharArray())
        val badEncrypted = JSONObject().apply {
            put("format", badEnvelope.format)
            put("kdfIterations", badEnvelope.kdfIterations)
            put("saltBase64", badEnvelope.saltBase64)
            put("ivBase64", badEnvelope.ivBase64)
            put("ciphertextBase64", badEnvelope.ciphertextBase64)
            put("payloadSha256", badEnvelope.payloadSha256)
        }.toString().toByteArray(Charsets.UTF_8)
        val inspectBad = backup.inspectBackup(badEncrypted, "BackupPass#2026")
        assertTrue("Per-entry unbalanced backup must be rejected", inspectBad is DomainResult.Failure)

        // Valid authorized restore with explicit confirmation + admin password succeeds and locks session
        val okRestore = backup.restoreBackup(backupBytes, "BackupPass#2026", confirmReplaceExisting = true, adminPassword = "password123")
        assertTrue(okRestore is DomainResult.Success)
        assertNull("Session must lock immediately after restore", sessionManager.current())
    }

    @Test
    fun p0_04_and_p2_16_periodBoundedReportService_andMultipageBanglaPdf() = runTest {
        val mosqueId = bootstrapStandardMosque(makerChecker = true, thresholdMinor = 2000_00L, openingCashMinor = 10000_00L, openingBankMinor = 0L)
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val donInc = db.accountingDao().getAccountByCode(mosqueId, "4001")!!
        val expAcc = db.accountingDao().getAccountByCode(mosqueId, "5002")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // Post 65 donations inside 2026-12-05..2026-12-20 (exceeds old 60-row cap!)
        for (i in 1..65) {
            val res = accounting.recordTransaction(
                RecordTransactionCommand(
                    kind = JournalKind.DONATION,
                    amountMinor = 100_00L,
                    localDate = "2026-12-10",
                    primaryAssetAccountId = cash.id,
                    counterAccountId = donInc.id,
                    fundId = genFund.id,
                    paymentMethod = PaymentMethodCode.CASH,
                    memo = "বাইতুল আমান জামে মসজিদ উন্নয়ন, অজুখানা সংস্কার ও মুসল্লি সেবা তহবিলে নিয়মিত মাসিক অনুদান ও জুমার সংগ্রহ ভাউচার বিবরণ নম্বর $i"
                )
            )
            assertTrue(res is DomainResult.Success)
        }
        // Post one donation BEFORE range (2026-11-20) -> must count in OPENING, not PERIOD
        assertTrue(
            accounting.recordTransaction(
                RecordTransactionCommand(JournalKind.DONATION, 500_00L, "2026-11-20", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "নভেম্বর দান")
            ) is DomainResult.Success
        )
        // Submit one pending expense inside range -> must appear ONLY in pendingCountInRange, NOT periodExpenseMinor
        val pendingExp = (accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.EXPENSE, 3000_00L, "2026-12-15", cash.id, expAcc.id, genFund.id, PaymentMethodCode.CASH, memo = "বিদ্যুৎ বিল অপেক্ষমাণ")
        ) as DomainResult.Success).data
        assertEquals(JournalStatus.SUBMITTED, pendingExp.status)

        val snap = (reportService.buildReportSnapshot(ReportType.DETAILED_STATEMENT, "2026-12-05", "2026-12-20", "ডিসেম্বর মধ্যম পর্ব") as DomainResult.Success).data
        assertEquals(10500_00L, snap.openingCashTotalMinor) // 10,000 opening + 500 Nov donation
        assertEquals(6500_00L, snap.periodIncomeMinor)      // 65 * 100 inside range
        assertEquals(0L, snap.periodExpenseMinor)           // pending excluded
        assertEquals(17000_00L, snap.closingCashTotalMinor) // 10,500 + 6,500
        assertEquals(65, snap.postedEntries.size)           // ALL 65 rows included (no 60-row cap!)
        assertEquals(1, snap.pendingCountInRange)
        assertEquals(3000_00L, snap.pendingTotalMinorInRange)
        assertTrue(snap.isTrialBalanceBalanced)

        // Verify formula-safe CSV export contains ALL 65 rows with UTF-8 BOM
        val csvRes = reportService.exportPeriodCsv("2026-12-05", "2026-12-20", "ডিসেম্বর ২০২৬")
        assertTrue(csvRes is DomainResult.Success)
        val csvFile = (csvRes as DomainResult.Success).data
        val csvLines = csvFile.readLines()
        assertEquals(66, csvLines.size) // 1 header + 65 posted rows
        assertTrue(csvFile.readText(Charsets.UTF_8).startsWith("\uFEFF"))

        // Verify real StaticLayout + Noto Serif Bengali multi-page layout handles all 65 long Bangla rows without truncation
        val metrics = reportExporter.measureStatementLayoutMetrics(snap, AppLanguage.BANGLA, true)
        assertTrue("Noto Serif Bengali typeface should load cleanly", metrics.typefaceLoaded)
        assertEquals(65, metrics.renderedEntryCount)
        assertTrue("65 long Bangla entries must paginate across multiple A4 pages", metrics.pageCount >= 2)
        assertTrue("Long Bangla memos must never be truncated at 38 chars", metrics.maxMemoLengthRendered > 80)
    }

    @Test
    fun p2_17_displayStudioSettingsPersistence_andModuleGuard() = runTest {
        val mosqueId = bootstrapStandardMosque()
        // Default display settings exist & persist updates cleanly in Room
        val saved = ops.saveDisplaySettings(
            template = DisplayTemplate.CHRONICLE_LED,
            use24Hour = true,
            useBanglaDigits = true,
            noticeDurationSec = 14,
            darkTheme = false
        )
        assertTrue(saved is DomainResult.Success)
        val stored = db.governanceAndOpsDao().getDisplaySettings(mosqueId)!!
        assertEquals(DisplayTemplate.CHRONICLE_LED.code, stored.templateCode)
        assertTrue(stored.use24Hour)
        assertEquals(14, stored.noticeDurationSec)
        assertFalse(stored.darkTheme)

        // Clamping notice duration outside 8..20s
        val clamped = (ops.saveDisplaySettings(DisplayTemplate.EVENT_FOCUS, false, true, 99, true) as DomainResult.Success).data
        assertEquals(20, clamped.noticeDurationSec)

        // Disabling DISPLAY_BOARD blocks display settings writes
        assertTrue(auth.setModuleEnabled(ModuleKey.DISPLAY_BOARD, false) is DomainResult.Success)
        val blocked = ops.saveDisplaySettings(DisplayTemplate.SANCTUARY_BOARD, false, true, 10, true)
        assertTrue(blocked is DomainResult.Failure)
        assertEquals("MODULE_DISABLED", (blocked as DomainResult.Failure).code)
    }

    @Test
    fun p0_05_rejectsInvalidDatesAndInvalidAccountTypePairings() = runTest {
        val mosqueId = bootstrapStandardMosque()
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val donInc = db.accountingDao().getAccountByCode(mosqueId, "4001")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // Invalid calendar date 2026-02-30 rejected
        val badDate = accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.DONATION, 100_00L, "2026-02-30", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "ভুল তারিখ")
        )
        assertTrue(badDate is DomainResult.Failure)
        assertEquals("INVALID_DATE", (badDate as DomainResult.Failure).code)

        // Wrong AccountType pairing: EXPENSE paired with INCOME account rejected
        val badPair = accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.EXPENSE, 100_00L, "2026-12-10", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "ভুল খাত")
        )
        assertTrue(badPair is DomainResult.Failure)
        assertEquals("INVALID_ACCOUNT_TYPE", (badPair as DomainResult.Failure).code)
    }

    @Test
    fun p1_07_contributionIdempotency_p1_08_moduleEnforcement_and_p1_12_ledgerTotalCount() = runTest {
        val mosqueId = bootstrapStandardMosque()
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // P1-07: Contribution collect with same operationId is strictly idempotent
        val person = (ops.savePerson(null, "মোঃ রফিক", "Md Rafiq", "01711111111", "East", setOf(PersonRoleTag.MEMBER), "") as DomainResult.Success).data
        assertTrue(contributions.createPlan(person.id, genFund.id, 500_00L, "2026-12-01") is DomainResult.Success)
        val obId = db.contributionDao().observeObligationsForPerson(mosqueId, person.id).first().first().obligationId

        val opId = "contrib-op-123"
        val c1 = contributions.collectContribution(person.id, cash.id, genFund.id, PaymentMethodCode.CASH, 500_00L, mapOf(obId to 500_00L), "2026-12-10", "চাঁদা", opId)
        val c2 = contributions.collectContribution(person.id, cash.id, genFund.id, PaymentMethodCode.CASH, 500_00L, mapOf(obId to 500_00L), "2026-12-10", "চাঁদা", opId)
        assertTrue(c1 is DomainResult.Success && c2 is DomainResult.Success)
        assertEquals((c1 as DomainResult.Success).data.id, (c2 as DomainResult.Success).data.id)

        // P1-08: Disabling CASHBOX module blocks cashbox domain write with MODULE_DISABLED
        assertTrue(auth.setModuleEnabled(ModuleKey.CASHBOX, false) is DomainResult.Success)
        val blockedCashbox = accounting.recordCashboxCollection(
            CashboxCountCommand("মূল বাক্স", "2026-12-12", "জুমা", mapOf(1000_00L to 2), cash.id, genFund.id, "Admin", "Checker", "")
        )
        assertTrue(blockedCashbox is DomainResult.Failure)
        assertEquals("MODULE_DISABLED", (blockedCashbox as DomainResult.Failure).code)

        // P1-12: observeFilteredEntryCount matches full count even when query limit is smaller
        val totalCount = db.accountingDao().observeFilteredEntryCount(mosqueId, "", "", "").first()
        val limitedPage = db.accountingDao().observeFilteredEntries(mosqueId, "", "", "", 1).first()
        assertTrue(totalCount >= 2)
        assertEquals(1, limitedPage.size)
    }

    @Test
    fun p1_09_lockUsersDto_andPasswordChange_and_p1_11_welfareLifecycle_and_p1_15_returnedResubmit() = runTest {
        val mosqueId = bootstrapStandardMosque(makerChecker = true, thresholdMinor = 1000_00L)
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val donInc = db.accountingDao().getAccountByCode(mosqueId, "4001")!!
        val expAcc = db.accountingDao().getAccountByCode(mosqueId, "5002")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }
        val zakatFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "ZAK" }

        // P1-09: LockUsers DTO returns active lock identity cleanly; password change invalidates old password
        val lockUsers = db.userDao().observeLockUsers(mosqueId).first()
        assertEquals(1, lockUsers.size)
        assertEquals("admin", lockUsers.first().username)

        assertTrue(auth.changePassword("password123", "NewSecure#99") is DomainResult.Success)
        assertTrue(auth.authenticate(mosqueId, "admin", "password123") is DomainResult.Failure)
        assertTrue(auth.authenticate(mosqueId, "admin", "NewSecure#99") is DomainResult.Success)

        // P1-08 & P1-11: Welfare blocked while disabled, then OPEN -> APPROVED -> DISBURSED -> REVERSED
        assertTrue(accounting.recordTransaction(RecordTransactionCommand(JournalKind.DONATION, 5000_00L, "2026-12-02", cash.id, donInc.id, zakatFund.id, PaymentMethodCode.CASH, memo = "যাকাত")) is DomainResult.Success)
        val blockedWelfare = ops.createWelfareCase("কেস-ক", WelfareCategory.ZAKAT, 2000_00L, zakatFund.id, "চিকিৎসা")
        assertTrue(blockedWelfare is DomainResult.Failure)
        assertEquals("MODULE_DISABLED", (blockedWelfare as DomainResult.Failure).code)
        assertTrue(auth.setModuleEnabled(ModuleKey.WELFARE, true) is DomainResult.Success)

        val wCase = (ops.createWelfareCase("কেস-ক", WelfareCategory.ZAKAT, 2000_00L, zakatFund.id, "চিকিৎসা") as DomainResult.Success).data
        assertEquals(WelfareStatus.OPEN, wCase.status)
        // Cannot disburse directly from OPEN
        assertTrue(ops.disburseWelfareCase(wCase.id, 2000_00L, cash.id, zakatFund.id, "2026-12-12") is DomainResult.Failure)
        // Approve then disburse
        val approved = (ops.approveWelfareCase(wCase.id, 1500_00L, zakatFund.id) as DomainResult.Success).data
        assertEquals(WelfareStatus.APPROVED, approved.status)
        val disbursed = (ops.disburseWelfareCase(wCase.id, 1500_00L, cash.id, zakatFund.id, "2026-12-12") as DomainResult.Success).data
        assertEquals(WelfareStatus.DISBURSED, disbursed.status)
        assertNotNull(disbursed.journalEntryId)
        // Reversing linked journal atomically updates welfare case to REVERSED
        assertTrue(accounting.reversePostedEntry(disbursed.journalEntryId!!, "ভুল কেস") is DomainResult.Success)
        val reversedCase = db.governanceAndOpsDao().getWelfareCase(mosqueId, wCase.id)!!
        assertEquals(WelfareStatus.REVERSED, reversedCase.status)
        assertNotNull(reversedCase.reversedByEntryId)

        // P1-15: Return-for-edit and resubmit workflow
        assertTrue(auth.createLocalUser("কোষাধ্যক্ষ", "tr1", "treas123", RoleCode.TREASURER, "কোষাধ্যক্ষ") is DomainResult.Success)
        assertTrue(auth.authenticate(mosqueId, "tr1", "treas123") is DomainResult.Success)
        val submitted = (accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.EXPENSE, 3000_00L, "2026-12-14", cash.id, expAcc.id, genFund.id, PaymentMethodCode.CASH, memo = "বিদ্যুৎ বিল খসড়া")
        ) as DomainResult.Success).data
        assertEquals(JournalStatus.SUBMITTED, submitted.status)

        // Admin returns for edit
        assertTrue(auth.authenticate(mosqueId, "admin", "NewSecure#99") is DomainResult.Success)
        val returned = (accounting.reviewJournalEntry(submitted.id, submitted.version, approve = false, returnForEdit = true, reason = "বিল নম্বর যোগ করুন") as DomainResult.Success).data
        assertEquals(JournalStatus.RETURNED, returned.status)
        assertEquals("বিল নম্বর যোগ করুন", returned.rejectionReason)

        // Treasurer edits & resubmits -> version bumps, status returns to SUBMITTED, rejectionReason cleared
        assertTrue(auth.authenticate(mosqueId, "tr1", "treas123") is DomainResult.Success)
        val resubmitted = (accounting.resubmitReturnedEntry(
            entryId = returned.id,
            expectedVersion = returned.version,
            amountMinor = 2800_00L,
            localDate = "2026-12-14",
            primaryAssetAccountId = cash.id,
            counterAccountId = expAcc.id,
            fundId = genFund.id,
            paymentMethod = PaymentMethodCode.CASH,
            memo = "বিদ্যুৎ বিল সংশোধিত",
            referenceNo = "BILL-889"
        ) as DomainResult.Success).data
        assertEquals(JournalStatus.SUBMITTED, resubmitted.status)
        assertEquals(2800_00L, resubmitted.totalAmountMinor)
        assertNull(resubmitted.rejectionReason)
        assertTrue(resubmitted.version > returned.version)
    }

    @Test
    fun p1_14_roomMigration1To2_preservesDataAndBackfillsNormalizedTables() {
        val dbName = "mihrab_migration_1_2_test.db"
        context.deleteDatabase(dbName)
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("""
                            CREATE TABLE mosques (
                                id TEXT NOT NULL PRIMARY KEY,
                                nameBn TEXT NOT NULL, nameEn TEXT NOT NULL, profileType TEXT NOT NULL,
                                district TEXT NOT NULL, upazila TEXT NOT NULL, address TEXT NOT NULL,
                                registrationRef TEXT NOT NULL, zoneId TEXT NOT NULL, currencyCode TEXT NOT NULL,
                                soloMode INTEGER NOT NULL, makerCheckerEnabled INTEGER NOT NULL,
                                approvalThresholdMinor INTEGER NOT NULL, receiptPrefix TEXT NOT NULL,
                                nextReceiptSeq INTEGER NOT NULL, createdAt INTEGER NOT NULL
                            )
                        """.trimIndent())
                        db.execSQL("""
                            CREATE TABLE persons (
                                id TEXT NOT NULL PRIMARY KEY, mosqueId TEXT NOT NULL,
                                nameBn TEXT NOT NULL, nameEn TEXT NOT NULL, phone TEXT NOT NULL,
                                area TEXT NOT NULL, rolesCsv TEXT NOT NULL, notes TEXT NOT NULL,
                                active INTEGER NOT NULL, createdAt INTEGER NOT NULL
                            )
                        """.trimIndent())
                        db.execSQL("""
                            CREATE TABLE cashbox_collections (
                                id TEXT NOT NULL PRIMARY KEY, mosqueId TEXT NOT NULL,
                                boxName TEXT NOT NULL, collectionDate TEXT NOT NULL, eventLabel TEXT NOT NULL,
                                denominationsJson TEXT NOT NULL, grandTotalMinor INTEGER NOT NULL,
                                countedByName TEXT NOT NULL, checkedByName TEXT NOT NULL,
                                discrepancyNote TEXT NOT NULL, journalEntryId TEXT, status TEXT NOT NULL,
                                createdAt INTEGER NOT NULL
                            )
                        """.trimIndent())
                        db.execSQL("""
                            CREATE TABLE welfare_cases (
                                id TEXT NOT NULL PRIMARY KEY, mosqueId TEXT NOT NULL,
                                caseCode TEXT NOT NULL, aliasName TEXT NOT NULL, category TEXT NOT NULL,
                                requestedMinor INTEGER NOT NULL, approvedMinor INTEGER NOT NULL,
                                fundId TEXT, status TEXT NOT NULL, journalEntryId TEXT, notes TEXT NOT NULL,
                                createdByUserId TEXT NOT NULL, createdAt INTEGER NOT NULL
                            )
                        """.trimIndent())

                        // Seed v1 records
                        db.execSQL("INSERT INTO mosques VALUES ('m1','বাইতুল নূর','Baitul Noor','LOCAL_COMMUNITY','Dhaka','Uttara','','','Asia/Dhaka','BDT',1,0,500000,'MHR',1,1000)")
                        db.execSQL("INSERT INTO persons VALUES ('p1','m1','আব্দুল্লাহ','Abdullah','017000','Block A','MEMBER,DONOR','',1,1000)")
                        db.execSQL("INSERT INTO cashbox_collections VALUES ('cb1','m1','মূল বাক্স','2026-12-01','জুমা','{\"100000\":3,\"50000\":2}',400000,'Admin','','','j1','POSTED',1000)")
                        db.execSQL("INSERT INTO welfare_cases VALUES ('w1','m1','WLF-001','আবেদনকারী ১','ZAKAT',100000,0,'f1','OPEN',NULL,'','u1',1000)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        try {
            val sqliteDb = helper.writableDatabase
            // Run actual Room MIGRATION_1_2
            MihrabDatabase.MIGRATION_1_2.migrate(sqliteDb)

            // Verify mosque preserved & new columns defaulted
            sqliteDb.query("SELECT nameBn, logoPath, inactivityLockMinutes FROM mosques WHERE id = 'm1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("বাইতুল নূর", c.getString(0))
                assertEquals("", c.getString(1))
                assertEquals(5, c.getInt(2))
            }

            // Verify person_roles backfilled from rolesCsv ('MEMBER,DONOR')
            sqliteDb.query("SELECT roleTag FROM person_roles WHERE mosqueId = 'm1' AND personId = 'p1' ORDER BY roleTag").use { c ->
                val tags = mutableListOf<String>()
                while (c.moveToNext()) tags.add(c.getString(0))
                assertEquals(listOf("DONOR", "MEMBER"), tags)
            }

            // Verify cashbox_denominations backfilled from denominationsJson
            sqliteDb.query("SELECT denominationMinor, noteCount FROM cashbox_denominations WHERE collectionId = 'cb1' ORDER BY denominationMinor DESC").use { c ->
                assertEquals(2, c.count)
                assertTrue(c.moveToFirst())
                assertEquals(100000L, c.getLong(0))
                assertEquals(3, c.getInt(1))
                assertTrue(c.moveToNext())
                assertEquals(50000L, c.getLong(0))
                assertEquals(2, c.getInt(1))
            }

            // Verify display_settings seeded for existing mosque
            sqliteDb.query("SELECT templateCode, noticeDurationSec FROM display_settings WHERE mosqueId = 'm1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("SANCTUARY_BOARD", c.getString(0))
                assertEquals(10, c.getInt(1))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun p1_14_roomOpenValidation_fromFullV1SchemaToV2() = runTest {
        val dbName = "mihrab_full_v1_to_v2_room_validation.db"
        context.deleteDatabase(dbName)
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `mosques` (`id` TEXT NOT NULL, `nameBn` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `nameAr` TEXT NOT NULL, `profileType` TEXT NOT NULL, `district` TEXT NOT NULL, `upazila` TEXT NOT NULL, `address` TEXT NOT NULL, `zoneId` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `fiscalStartMonth` INTEGER NOT NULL, `approvalThresholdMinor` INTEGER NOT NULL, `makerCheckerEnabled` INTEGER NOT NULL, `soloMode` INTEGER NOT NULL, `registrationRef` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `enabled_modules` (`mosqueId` TEXT NOT NULL, `moduleKey` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mosqueId`, `moduleKey`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_enabled_modules_mosqueId` ON `enabled_modules` (`mosqueId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `app_users` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `displayName` TEXT NOT NULL, `username` TEXT NOT NULL, `roleCode` TEXT NOT NULL, `designationLabel` TEXT NOT NULL, `passwordSalt` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `kdfIterations` INTEGER NOT NULL, `active` INTEGER NOT NULL, `failedAttempts` INTEGER NOT NULL, `lockedUntilMillis` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_app_users_mosqueId` ON `app_users` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_app_users_mosqueId_username` ON `app_users` (`mosqueId`, `username`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `persons` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `nameBn` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `phone` TEXT NOT NULL, `area` TEXT NOT NULL, `rolesCsv` TEXT NOT NULL, `notes` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_persons_mosqueId` ON `persons` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_persons_mosqueId_active` ON `persons` (`mosqueId`, `active`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `accounts` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `code` TEXT NOT NULL, `nameBn` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `type` TEXT NOT NULL, `subtype` TEXT NOT NULL, `normalSide` TEXT NOT NULL, `active` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_mosqueId` ON `accounts` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_mosqueId_code` ON `accounts` (`mosqueId`, `code`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `funds` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `code` TEXT NOT NULL, `nameBn` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `restricted` INTEGER NOT NULL, `allowedPurpose` TEXT NOT NULL, `active` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_funds_mosqueId` ON `funds` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_funds_mosqueId_code` ON `funds` (`mosqueId`, `code`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `fiscal_periods` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `label` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `status` TEXT NOT NULL, `closedAt` INTEGER, `closedByUserId` TEXT, `snapshotHash` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fiscal_periods_mosqueId` ON `fiscal_periods` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_fiscal_periods_mosqueId_startDate_endDate` ON `fiscal_periods` (`mosqueId`, `startDate`, `endDate`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `periodId` TEXT NOT NULL, `localDate` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `kind` TEXT NOT NULL, `status` TEXT NOT NULL, `version` INTEGER NOT NULL, `memo` TEXT NOT NULL, `referenceNo` TEXT NOT NULL, `personId` TEXT, `personDisplayName` TEXT NOT NULL, `paymentMethod` TEXT NOT NULL, `totalAmountMinor` INTEGER NOT NULL, `operationId` TEXT NOT NULL, `payloadHash` TEXT NOT NULL, `createdByUserId` TEXT NOT NULL, `approvedByUserId` TEXT, `postedAt` INTEGER, `reversesEntryId` TEXT, `receiptNo` TEXT, `rejectionReason` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`periodId`) REFERENCES `fiscal_periods`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_mosqueId` ON `journal_entries` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_periodId` ON `journal_entries` (`periodId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_mosqueId_status_localDate_id` ON `journal_entries` (`mosqueId`, `status`, `localDate`, `id`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_journal_entries_mosqueId_operationId` ON `journal_entries` (`mosqueId`, `operationId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_reversesEntryId` ON `journal_entries` (`reversesEntryId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `journal_lines` (`id` TEXT NOT NULL, `entryId` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `fundId` TEXT NOT NULL, `debitMinor` INTEGER NOT NULL, `creditMinor` INTEGER NOT NULL, `description` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`fundId`) REFERENCES `funds`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_entryId` ON `journal_lines` (`entryId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_mosqueId` ON `journal_lines` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_accountId` ON `journal_lines` (`accountId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_fundId` ON `journal_lines` (`fundId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_mosqueId_accountId` ON `journal_lines` (`mosqueId`, `accountId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_mosqueId_fundId` ON `journal_lines` (`mosqueId`, `fundId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `receipt_sequences` (`mosqueId` TEXT NOT NULL, `docType` TEXT NOT NULL, `periodKey` TEXT NOT NULL, `nextNumber` INTEGER NOT NULL, PRIMARY KEY(`mosqueId`, `docType`, `periodKey`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `approval_records` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `entryId` TEXT NOT NULL, `entryVersion` INTEGER NOT NULL, `action` TEXT NOT NULL, `actorUserId` TEXT NOT NULL, `actorName` TEXT NOT NULL, `reason` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_approval_records_entryId` ON `approval_records` (`entryId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_approval_records_mosqueId` ON `approval_records` (`mosqueId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `contribution_plans` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `personId` TEXT NOT NULL, `fundId` TEXT NOT NULL, `monthlyAmountMinor` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT, `active` INTEGER NOT NULL, `notes` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`fundId`) REFERENCES `funds`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contribution_plans_mosqueId` ON `contribution_plans` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contribution_plans_personId` ON `contribution_plans` (`personId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contribution_plans_fundId` ON `contribution_plans` (`fundId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `contribution_obligations` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `planId` TEXT NOT NULL, `personId` TEXT NOT NULL, `periodYm` TEXT NOT NULL, `dueMinor` INTEGER NOT NULL, `waiverMinor` INTEGER NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`planId`) REFERENCES `contribution_plans`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contribution_obligations_mosqueId` ON `contribution_obligations` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_contribution_obligations_personId` ON `contribution_obligations` (`personId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_contribution_obligations_planId_periodYm` ON `contribution_obligations` (`planId`, `periodYm`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `payment_allocations` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `entryId` TEXT NOT NULL, `obligationId` TEXT NOT NULL, `allocatedMinor` INTEGER NOT NULL, `reversedByEntryId` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`obligationId`) REFERENCES `contribution_obligations`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_allocations_mosqueId` ON `payment_allocations` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_allocations_entryId` ON `payment_allocations` (`entryId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_allocations_obligationId` ON `payment_allocations` (`obligationId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `cashbox_collections` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `boxName` TEXT NOT NULL, `collectionDate` TEXT NOT NULL, `eventLabel` TEXT NOT NULL, `totalMinor` INTEGER NOT NULL, `denominationsJson` TEXT NOT NULL, `countedByName` TEXT NOT NULL, `checkedByName` TEXT NOT NULL, `discrepancyNote` TEXT NOT NULL, `status` TEXT NOT NULL, `journalEntryId` TEXT, `createdByUserId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbox_collections_mosqueId` ON `cashbox_collections` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cashbox_collections_journalEntryId` ON `cashbox_collections` (`journalEntryId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `cash_reconciliations` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `accountId` TEXT NOT NULL, `asOfDate` TEXT NOT NULL, `bookMinor` INTEGER NOT NULL, `countedMinor` INTEGER NOT NULL, `discrepancyMinor` INTEGER NOT NULL, `note` TEXT NOT NULL, `reviewerUserId` TEXT NOT NULL, `reviewerName` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_reconciliations_mosqueId` ON `cash_reconciliations` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_reconciliations_accountId` ON `cash_reconciliations` (`accountId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `committee_terms` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `appointmentMethod` TEXT NOT NULL, `active` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_committee_terms_mosqueId` ON `committee_terms` (`mosqueId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `committee_members` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `termId` TEXT NOT NULL, `personId` TEXT NOT NULL, `positionBn` TEXT NOT NULL, `positionEn` TEXT NOT NULL, `active` INTEGER NOT NULL, `joinedDate` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`termId`) REFERENCES `committee_terms`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_committee_members_mosqueId` ON `committee_members` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_committee_members_termId` ON `committee_members` (`termId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_committee_members_personId` ON `committee_members` (`personId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `committee_meetings` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `termId` TEXT, `meetingDate` TEXT NOT NULL, `title` TEXT NOT NULL, `attendeesCount` INTEGER NOT NULL, `agenda` TEXT NOT NULL, `minutes` TEXT NOT NULL, `resolutions` TEXT NOT NULL, `status` TEXT NOT NULL, `createdByUserId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_committee_meetings_mosqueId` ON `committee_meetings` (`mosqueId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `staff_members` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `personId` TEXT NOT NULL, `designationBn` TEXT NOT NULL, `designationEn` TEXT NOT NULL, `monthlyBaseMinor` INTEGER NOT NULL, `monthlyAllowanceMinor` INTEGER NOT NULL, `joinedDate` TEXT NOT NULL, `status` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`personId`) REFERENCES `persons`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_staff_members_mosqueId` ON `staff_members` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_staff_members_personId` ON `staff_members` (`personId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `payroll_runs` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `periodYm` TEXT NOT NULL, `staffId` TEXT NOT NULL, `baseMinor` INTEGER NOT NULL, `allowanceMinor` INTEGER NOT NULL, `deductionMinor` INTEGER NOT NULL, `netMinor` INTEGER NOT NULL, `status` TEXT NOT NULL, `journalEntryId` TEXT, `createdByUserId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`staffId`) REFERENCES `staff_members`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payroll_runs_mosqueId` ON `payroll_runs` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payroll_runs_staffId` ON `payroll_runs` (`staffId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_payroll_runs_mosqueId_periodYm_staffId` ON `payroll_runs` (`mosqueId`, `periodYm`, `staffId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `prayer_schedules` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `prayerCode` TEXT NOT NULL, `adhanTime` TEXT NOT NULL, `jamaatTime` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `approvedByLabel` TEXT NOT NULL, `effectiveDate` TEXT NOT NULL, `notes` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_prayer_schedules_mosqueId` ON `prayer_schedules` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_prayer_schedules_mosqueId_prayerCode` ON `prayer_schedules` (`mosqueId`, `prayerCode`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `mosque_notices` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `category` TEXT NOT NULL, `eventDate` TEXT NOT NULL, `status` TEXT NOT NULL, `showOnDisplay` INTEGER NOT NULL, `createdByUserId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_notices_mosqueId` ON `mosque_notices` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_notices_mosqueId_status` ON `mosque_notices` (`mosqueId`, `status`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `mosque_assets` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `code` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `location` TEXT NOT NULL, `quantity` INTEGER NOT NULL, `conditionNote` TEXT NOT NULL, `custodianName` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_assets_mosqueId` ON `mosque_assets` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_mosque_assets_mosqueId_code` ON `mosque_assets` (`mosqueId`, `code`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `welfare_cases` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `caseCode` TEXT NOT NULL, `aliasName` TEXT NOT NULL, `category` TEXT NOT NULL, `requestedMinor` INTEGER NOT NULL, `approvedMinor` INTEGER NOT NULL, `fundId` TEXT, `status` TEXT NOT NULL, `journalEntryId` TEXT, `notes` TEXT NOT NULL, `createdByUserId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_welfare_cases_mosqueId` ON `welfare_cases` (`mosqueId`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_welfare_cases_mosqueId_caseCode` ON `welfare_cases` (`mosqueId`, `caseCode`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `audit_events` (`id` TEXT NOT NULL, `mosqueId` TEXT NOT NULL, `actorUserId` TEXT NOT NULL, `actorName` TEXT NOT NULL, `actionType` TEXT NOT NULL, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, `summary` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`mosqueId`) REFERENCES `mosques`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_events_mosqueId` ON `audit_events` (`mosqueId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_audit_events_mosqueId_createdAt` ON `audit_events` (`mosqueId`, `createdAt`)")
                        db.execSQL("INSERT INTO mosques VALUES ('m1','বাইতুল নূর','Baitul Noor','','LOCAL_COMMUNITY','Dhaka','Uttara','','Asia/Dhaka','BDT',1,500000,0,1,'',1000)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        val upgradedDb = androidx.room.Room.databaseBuilder(context, MihrabDatabase::class.java, dbName)
            .addMigrations(MihrabDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val mosques = upgradedDb.mosqueDao().observeMosques().first()
            assertEquals(1, mosques.size)
            assertEquals("বাইতুল নূর", mosques.first().nameBn)
            assertEquals(5, mosques.first().inactivityLockMinutes)
            val ds = upgradedDb.governanceAndOpsDao().getDisplaySettings("m1")
            assertNotNull(ds)
            assertEquals("SANCTUARY_BOARD", ds!!.templateCode)
        } finally {
            upgradedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
