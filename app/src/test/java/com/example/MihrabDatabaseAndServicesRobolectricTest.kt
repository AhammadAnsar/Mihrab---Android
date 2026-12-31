package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.BackupService
import com.example.core.data.PreferencesRepository
import com.example.core.database.MihrabDatabase
import com.example.core.domain.*
import com.example.core.model.*
import com.example.core.security.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = MihrabDatabase.createInMemory(context)
        sessionManager = SessionManager()
        prefs = PreferencesRepository(context)
        clock = SystemMosqueClock { 1798700000000L } // Fixed 2026-12-31 epoch
        auth = AuthAndSetupService(db, sessionManager, prefs, clock)
        accounting = AccountingService(db, sessionManager, prefs, clock)
        contributions = ContributionService(db, accounting, sessionManager, prefs, clock)
        ops = OperationsService(db, accounting, sessionManager, prefs, clock)
        backup = BackupService(db, sessionManager, prefs, clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun openingBalance_isNotIncome_andTransferDoesNotInflateIncome() = runTest {
        val setup = auth.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "বাইতুল আমান মসজিদ",
                nameEn = "Baitul Aman Mosque",
                profileType = MosqueProfileType.LOCAL_COMMUNITY,
                district = "Dhaka",
                upazila = "Mirpur",
                address = "Section 10",
                ownerDisplayName = "Abdur Rahman",
                ownerUsername = "admin",
                ownerPassword = "password123",
                openingCashMinor = 10000_00L,
                openingBankMinor = 5000_00L,
                openingDateIso = "2026-12-01"
            )
        )
        assertTrue(setup is DomainResult.Success)
        val mosqueId = (setup as DomainResult.Success).data.mosqueId

        val flowAfterOpen = db.accountingDao().getPeriodFlowTotals(mosqueId, "2026-12-01", "2026-12-31")
        assertEquals(0L, flowAfterOpen.totalIncomeMinor)
        assertEquals(0L, flowAfterOpen.totalExpenseMinor)

        val accounts = db.accountingDao().getAllAccounts(mosqueId)
        val cash = accounts.first { it.code == "1001" }
        val bank = accounts.first { it.code == "1002" }
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // Contra transfer Cash -> Bank must NOT create income or expense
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
    fun idempotency_restrictedFundGuard_andOver300RowsFullSqlAggregate() = runTest {
        val setup = auth.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "নূর জামে মসজিদ", nameEn = "Noor Mosque",
                profileType = MosqueProfileType.LOCAL_COMMUNITY, district = "Sylhet", upazila = "Sadar", address = "",
                ownerDisplayName = "Treasurer", ownerUsername = "treasurer", ownerPassword = "password123",
                openingDateIso = "2026-12-01"
            )
        ) as DomainResult.Success
        val mosqueId = setup.data.mosqueId
        val accounts = db.accountingDao().getAllAccounts(mosqueId)
        val cash = accounts.first { it.code == "1001" }
        val donInc = accounts.first { it.code == "4001" }
        val expAcc = accounts.first { it.code == "5004" }
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }
        val zakatFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "ZAK" }

        // Restricted fund overspend blocked when Zakat fund is 0
        val overspend = accounting.recordTransaction(
            RecordTransactionCommand(
                kind = JournalKind.EXPENSE,
                amountMinor = 500_00L,
                localDate = "2026-12-05",
                primaryAssetAccountId = cash.id,
                counterAccountId = expAcc.id,
                fundId = zakatFund.id,
                paymentMethod = PaymentMethodCode.CASH,
                memo = "যাকাত বিতরণ"
            )
        )
        assertTrue(overspend is DomainResult.Failure)

        // Idempotent replay with same operationId returns same entry without duplicating money
        val opId = "op-unique-001"
        val r1 = accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.DONATION, 100_00L, "2026-12-05", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "দান", operationId = opId)
        )
        val r2 = accounting.recordTransaction(
            RecordTransactionCommand(JournalKind.DONATION, 100_00L, "2026-12-05", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "দান", operationId = opId)
        )
        assertTrue(r1 is DomainResult.Success && r2 is DomainResult.Success)
        assertEquals((r1 as DomainResult.Success).data.id, (r2 as DomainResult.Success).data.id)

        // M05 regression test: 310 transactions total accurately via full SQL aggregate
        for (i in 1..309) {
            val res = accounting.recordTransaction(
                RecordTransactionCommand(JournalKind.DONATION, 100_00L, "2026-12-06", cash.id, donInc.id, genFund.id, PaymentMethodCode.CASH, memo = "দান #$i")
            )
            assertTrue(res is DomainResult.Success)
        }
        val flow = db.accountingDao().getPeriodFlowTotals(mosqueId, "2026-12-01", "2026-12-31")
        assertEquals(310 * 100_00L, flow.totalIncomeMinor)
    }

    @Test
    fun contributions_allocationReversal_andAtomicPayroll_andEncryptedBackupRoundTrip() = runTest {
        val setup = auth.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "তাকওয়া মসজিদ", nameEn = "Taqwa Mosque",
                profileType = MosqueProfileType.WAQF_ESTATE, district = "Chattogram", upazila = "Pahartali", address = "",
                ownerDisplayName = "Admin", ownerUsername = "admin", ownerPassword = "password123",
                openingCashMinor = 50000_00L, openingDateIso = "2026-12-01"
            )
        ) as DomainResult.Success
        val mosqueId = setup.data.mosqueId
        val cash = db.accountingDao().getAccountByCode(mosqueId, "1001")!!
        val genFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // 1. Add person + monthly contribution plan + over-allocation guard + collect + reverse
        val person = (ops.savePerson(null, "মোঃ করিম", "Md Karim", "01700000000", "North", setOf(PersonRoleTag.MEMBER, PersonRoleTag.STAFF), "") as DomainResult.Success).data
        assertTrue(contributions.createPlan(person.id, genFund.id, 1000_00L, "2026-12-01") is DomainResult.Success)
        // Idempotent second generation creates 0 duplicates
        assertEquals(0, (contributions.generateMonthlyObligations("2026-12") as DomainResult.Success).data)

        val obs = db.contributionDao().observeObligationsForPerson(mosqueId, person.id).first()
        assertEquals(1, obs.size)
        val obId = obs.first().obligationId

        // Over-allocation blocked
        val over = contributions.collectContribution(person.id, cash.id, genFund.id, PaymentMethodCode.CASH, 1500_00L, mapOf(obId to 1200_00L), "2026-12-10", "চাঁদা")
        assertTrue(over is DomainResult.Failure)

        // Valid partial payment 600 BDT -> PARTIAL
        val paidEntry = (contributions.collectContribution(person.id, cash.id, genFund.id, PaymentMethodCode.CASH, 600_00L, mapOf(obId to 600_00L), "2026-12-10", "চাঁদা") as DomainResult.Success).data
        val obAfterPay = db.contributionDao().observeObligationsForPerson(mosqueId, person.id).first().first()
        assertEquals(ObligationStatus.PARTIAL, obAfterPay.status)
        assertEquals(400_00L, obAfterPay.remainingMinor)

        // Reverse contribution -> allocation released & obligation returns to OPEN (1000 remaining)
        assertTrue(accounting.reversePostedEntry(paidEntry.id, "ভুল অঙ্ক লেখা হয়েছিল") is DomainResult.Success)
        val obAfterRev = db.contributionDao().observeObligationsForPerson(mosqueId, person.id).first().first()
        assertEquals(ObligationStatus.OPEN, obAfterRev.status)
        assertEquals(1000_00L, obAfterRev.remainingMinor)

        // 2. Atomic Staff Payroll
        val staff = (ops.addStaffMember(person.id, "পেশ ইমাম", "Imam", 12000_00L, 2000_00L, "2026-01-01") as DomainResult.Success).data
        assertEquals(1, (ops.generateMonthlyPayroll("2026-12") as DomainResult.Success).data)
        val run = db.governanceAndOpsDao().findPayrollForPeriod(mosqueId, "2026-12", staff.id)!!
        assertEquals(PayrollStatus.PENDING, run.status)
        // Paying before approve is blocked
        assertTrue(ops.payPayrollAtomically(run.id, cash.id, genFund.id, PaymentMethodCode.CASH, "2026-12-28") is DomainResult.Failure)
        assertTrue(ops.approvePayroll(run.id) is DomainResult.Success)
        val paidRun = (ops.payPayrollAtomically(run.id, cash.id, genFund.id, PaymentMethodCode.CASH, "2026-12-28") as DomainResult.Success).data
        assertEquals(PayrollStatus.PAID, paidRun.status)
        assertNotNull(paidRun.journalEntryId)

        // 3. Encrypted Backup & Staged Verified Restore
        val backupBytes = (backup.createEncryptedBackup("StrongPass#2026") as DomainResult.Success).data
        // Wrong passphrase rejected
        assertTrue(backup.inspectBackup(backupBytes, "WrongPass") is DomainResult.Failure)
        // Tampered byte rejected by AES-GCM tag
        val tampered = backupBytes.copyOf()
        tampered[tampered.size - 10] = (tampered[tampered.size - 10].toInt() xor 0xFF).toByte()
        assertTrue(backup.inspectBackup(tampered, "StrongPass#2026") is DomainResult.Failure)

        // Valid preview + restore locks active session (no auto-admin!)
        val preview = (backup.inspectBackup(backupBytes, "StrongPass#2026") as DomainResult.Success).data
        assertEquals("তাকওয়া মসজিদ", preview.mosqueNameBn)
        val restored = backup.restoreBackup(backupBytes, "StrongPass#2026")
        assertTrue(restored is DomainResult.Success)
        assertNull("Session MUST be locked after restore", sessionManager.current())

        // Re-authenticate with restored credentials works
        val relogin = auth.authenticate(mosqueId, "admin", "password123")
        assertTrue(relogin is DomainResult.Success)
    }
}
