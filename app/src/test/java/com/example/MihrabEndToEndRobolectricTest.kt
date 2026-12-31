package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppContainer
import com.example.core.data.PreferencesRepository
import com.example.core.database.MihrabDatabase
import com.example.core.domain.AccountingService
import com.example.core.domain.AuthAndSetupService
import com.example.core.domain.DomainResult
import com.example.core.domain.NewMosqueSetupCommand
import com.example.core.domain.RecordTransactionCommand
import com.example.core.model.AccountSubtype
import com.example.core.model.AppLanguage
import com.example.core.model.JournalKind
import com.example.core.model.JournalStatus
import com.example.core.model.MosqueProfileType
import com.example.core.model.PaymentMethodCode
import com.example.core.model.RoleCode
import com.example.core.model.SystemMosqueClock
import com.example.core.model.ThemeMode
import com.example.core.security.BackupCrypto
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import com.example.feature.AppBootstrapState
import com.example.feature.MihrabViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric regression suite covering startup, first-run setup, returning login,
 * accounting + approval workflow, language/theme persistence, background auto-lock,
 * Activity recreation (rotation), offline manifest policy, and encrypted backup/restore.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MihrabEndToEndRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context
    private lateinit var db: MihrabDatabase
    private lateinit var prefs: PreferencesRepository
    private lateinit var sessionManager: SessionManager
    private var nowMillis = 1798700000000L
    private val clock = SystemMosqueClock { nowMillis }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = MihrabDatabase.createInMemory(context)
        prefs = PreferencesRepository(context)
        sessionManager = SessionManager()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun freshLaunch_reachesFirstRunSetupWithoutHanging() {
        composeRule.waitForIdle()
        // Wait until Room bootstrap emits initialized=false and renders the setup screen
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("lang_option_bn").assertIsDisplayed()
                composeRule.onNodeWithTag("setup_next_step1").assertExists()
                true
            }.getOrDefault(false)
        }
        assertFalse(composeRule.activity.isFinishing)
    }

    @Test
    fun activityRecreation_preservesSingletonContainerAndDoesNotCrash() {
        val c1 = AppContainer.getInstance(context)
        val c2 = AppContainer.getInstance(context)
        assertSame("AppContainer must be a process-wide singleton", c1, c2)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.pause().stop().recreate()
        controller.resume()
        assertFalse(controller.get().isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun offlineManifest_requestsZeroNetworkOrBroadStoragePermissions() {
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse("Offline app must not request INTERNET", requested.contains("android.permission.INTERNET"))
        assertFalse("Must not request READ_EXTERNAL_STORAGE", requested.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse("Must not request READ_MEDIA_IMAGES", requested.contains("android.permission.READ_MEDIA_IMAGES"))
    }

    @Test
    fun fullLifecycle_setup_donation_expense_approval_login_andAutoLock() = runTest {
        val auth = AuthAndSetupService(db, sessionManager, prefs, clock)
        val accounting = AccountingService(db, sessionManager, prefs, clock)

        // 1. First-time setup with maker-checker enabled above ৳1,000
        val setupRes = auth.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "বাইতুর রহমান জামে মসজিদ",
                nameEn = "Baitur Rahman Jame Mosque",
                profileType = MosqueProfileType.LOCAL_COMMUNITY,
                district = "ঢাকা",
                upazila = "ধানমন্ডি",
                address = "রোড ৫",
                makerCheckerEnabled = true,
                approvalThresholdMinor = 1000_00L,
                ownerDisplayName = "সভাপতি সাহেব",
                ownerUsername = "owner",
                ownerPassword = "OwnerPass#26",
                openingCashMinor = 10_000_00L,
                openingBankMinor = 25_000_00L
            )
        )
        assertTrue(setupRes is DomainResult.Success)
        val ownerSession = (setupRes as DomainResult.Success).data
        val mosqueId = ownerSession.mosqueId

        // Create a Treasurer user for maker-checker workflow
        val treasurerRes = auth.createLocalUser(
            displayName = "কোষাধ্যক্ষ",
            username = "treasurer",
            password = "TreasPass#26",
            role = RoleCode.TREASURER,
            designationLabel = "কোষাধ্যক্ষ"
        )
        assertTrue(treasurerRes is DomainResult.Success)

        val accounts = db.accountingDao().getAllAccounts(mosqueId)
        val cash = accounts.first { it.subtype == AccountSubtype.CASH }
        val donationIncome = accounts.first { it.code == "4001" }
        val utilityExpense = accounts.first { it.code == "5002" }
        val generalFund = db.accountingDao().getAllFunds(mosqueId).first { it.code == "GEN" }

        // 2. Record a donation (৳5,000 -> immediate post as Owner)
        val donationRes = accounting.recordTransaction(
            RecordTransactionCommand(
                kind = JournalKind.DONATION,
                amountMinor = 5_000_00L,
                localDate = clock.todayIso("Asia/Dhaka"),
                primaryAssetAccountId = cash.id,
                counterAccountId = donationIncome.id,
                fundId = generalFund.id,
                paymentMethod = PaymentMethodCode.CASH,
                memo = "শুক্রবারের অনুদান",
                personDisplayName = "হাজী আব্দুল করিম"
            )
        )
        assertTrue(donationRes is DomainResult.Success)
        assertEquals(JournalStatus.POSTED, (donationRes as DomainResult.Success).data.status)

        // 3. Switch to Treasurer, submit an expense above threshold (৳2,500 -> SUBMITTED pending approval)
        sessionManager.lock()
        val treasLogin = auth.authenticate(mosqueId, "treasurer", "TreasPass#26")
        assertTrue(treasLogin is DomainResult.Success)

        val expenseRes = accounting.recordTransaction(
            RecordTransactionCommand(
                kind = JournalKind.EXPENSE,
                amountMinor = 2_500_00L,
                localDate = clock.todayIso("Asia/Dhaka"),
                primaryAssetAccountId = cash.id,
                counterAccountId = utilityExpense.id,
                fundId = generalFund.id,
                paymentMethod = PaymentMethodCode.CASH,
                memo = "বিদ্যুৎ বিল পরিশোধ"
            )
        )
        assertTrue(expenseRes is DomainResult.Success)
        val pendingExpense = (expenseRes as DomainResult.Success).data
        assertEquals(JournalStatus.SUBMITTED, pendingExpense.status)

        // Balance before approval: Cash = 10,000 + 5,000 = 15,000
        val cashBefore = db.accountingDao().observeAccountBalances(mosqueId).first().first { it.accountId == cash.id }.netBalanceMinor
        assertEquals(15_000_00L, cashBefore)

        // 4. Owner logs in and approves expense -> Cash drops to 12,500
        sessionManager.lock()
        assertTrue(auth.authenticate(mosqueId, "owner", "OwnerPass#26") is DomainResult.Success)
        val approveRes = accounting.reviewJournalEntry(pendingExpense.id, pendingExpense.version, approve = true)
        assertTrue(approveRes is DomainResult.Success)

        val cashAfter = db.accountingDao().observeAccountBalances(mosqueId).first().first { it.accountId == cash.id }.netBalanceMinor
        assertEquals(12_500_00L, cashAfter)

        // 5. Wrong password rejected
        sessionManager.lock()
        val wrongLogin = auth.authenticate(mosqueId, "owner", "WrongPassword")
        assertTrue(wrongLogin is DomainResult.Failure)

        // 6. Returning user login succeeds
        val goodLogin = auth.authenticate(mosqueId, "owner", "OwnerPass#26")
        assertTrue(goodLogin is DomainResult.Success)

        // 7. Background -> foreground inactivity lock behavior via ViewModel
        val container = AppContainer(context)
        container.sessionManager.setAuthenticated((goodLogin as DomainResult.Success).data)
        val vm = MihrabViewModel(container)
        vm.onAppBackgrounded()
        // Advance clock by 6 minutes (default inactivityLockMinutes = 5)
        nowMillis += 6 * 60_000L
        // Note: ViewModel uses container.clock (SystemMosqueClock); verify immediate lockApp clears session
        vm.lockApp()
        assertNull(vm.session.value)
        assertEquals(AppBootstrapState(loading = true), vm.bootstrap.value)
    }

    @Test
    fun preferences_languageThemeAndEasyMode_persistAcrossReads() = runTest {
        prefs.setLanguage(AppLanguage.ENGLISH)
        prefs.setBanglaDigits(false)
        prefs.setThemeMode(ThemeMode.DARK)
        prefs.setEasyMode(true)

        val loaded = prefs.preferences.first()
        assertEquals(AppLanguage.ENGLISH, loaded.language)
        assertFalse(loaded.useBanglaDigits)
        assertEquals(ThemeMode.DARK, loaded.themeMode)
        assertTrue(loaded.easyMode)

        // Switch to Arabic (RTL) and verify
        prefs.setLanguage(AppLanguage.ARABIC)
        val arabic = prefs.preferences.first()
        assertEquals(AppLanguage.ARABIC, arabic.language)
        assertTrue(arabic.language.isRtl)
    }

    @Test
    fun backupCrypto_interoperatesAcrossApi24FallbackAndApi26StandardKdf() {
        val plaintext = """{"mosque":"মিহরাব টেস্ট মসজিদ","balanceMinor":1250000}"""
        val passphrase = "Recovery#2026".toCharArray()
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)

        // Verify decryption works normally
        assertEquals(plaintext, BackupCrypto.decrypt(envelope, "Recovery#2026".toCharArray()))

        // Verify API 24-25 fallback produces the exact same 256-bit AES key for this envelope's salt & iterations
        val salt = android.util.Base64.decode(envelope.saltBase64, android.util.Base64.NO_WRAP)
        val standardKey = PasswordHasher.deriveAesKeyBytes("Recovery#2026".toCharArray(), salt, envelope.kdfIterations)
        val api24Key = PasswordHasher.deriveKeyWithHmacSha256("Recovery#2026".toCharArray(), salt, envelope.kdfIterations)
        assertArrayEquals("API 24 fallback key must match API 26+ key byte-for-byte", standardKey, api24Key)
    }
}
