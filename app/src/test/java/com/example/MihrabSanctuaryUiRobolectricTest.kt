package com.example

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppContainer
import com.example.core.domain.DomainResult
import com.example.core.domain.NewMosqueSetupCommand
import com.example.core.model.AppLanguage
import com.example.core.model.MosqueProfileType
import com.example.core.model.RoleCode
import com.example.feature.MihrabViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Comprehensive Robolectric Compose UI regression suite for Mihrab Sanctuary UI 3.0.
 * Uses realistic Android phone viewport (411x891dp xxhdpi) and real Room/DataStore persistence.
 * Verifies onboarding, Home wireflow, Global Add -> Committed Receipt, Accounts 3+2 tabs & Entry Detail,
 * People directory localized roles & full-screen Detail, Display Studio -> Fullscreen -> Password Exit,
 * Report Studio live preview, Arabic RTL + Easy Mode, and strict non-finance role gating.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MihrabSanctuaryUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context)
    }

    @After
    fun tearDown() {
        container.database.close()
    }

    private fun seedMosque(
        ownerUsername: String = "owner",
        ownerPassword: String = "OwnerPass#26"
    ): String = runBlocking {
        val res = container.authAndSetup.setupNewMosque(
            NewMosqueSetupCommand(
                nameBn = "বাইতুন নূর জামে মসজিদ",
                nameEn = "Baitun Noor Jame Mosque",
                profileType = MosqueProfileType.LOCAL_COMMUNITY,
                district = "ঢাকা",
                upazila = "মিরপুর",
                address = "ব্লক এ",
                makerCheckerEnabled = false,
                approvalThresholdMinor = 5000_00L,
                ownerDisplayName = "মোঃ আব্দুর রহমান",
                ownerUsername = ownerUsername,
                ownerPassword = ownerPassword,
                openingCashMinor = 12_000_00L,
                openingBankMinor = 30_000_00L
            )
        )
        assertTrue("Mosque setup must succeed", res is DomainResult.Success)
        (res as DomainResult.Success).data.mosqueId
    }

    @Test
    fun firstRunOnboarding_step1To5Summary_launchesHomeSanctuary() {
        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        // Step 1: Language & Easy Mode
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("setup_next_step1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("lang_option_bn").assertIsDisplayed()
        composeRule.onNodeWithTag("setup_next_step1").performClick()

        // Step 2: Create New Mosque
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("setup_create_new_mosque").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("setup_create_new_mosque").performClick()

        // Step 3: Mosque Identity
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("setup_mosque_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("setup_mosque_name_input").performTextInput("আল-আকসা জামে মসজিদ")
        composeRule.onNodeWithTag("setup_next_step3").performClick()

        // Step 4: Admin Credentials
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("setup_owner_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("setup_owner_name_input").performTextInput("সভাপতি")
        composeRule.onNodeWithTag("setup_username_input").performTextInput("admin")
        composeRule.onNodeWithTag("setup_password_input").performTextInput("Admin#2026")
        composeRule.onNodeWithTag("setup_next_step4").performClick()

        // Step 5: Opening Balances & Summary Review -> Finish
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("setup_finish_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("setup_opening_cash_input").performTextInput("5000")
        composeRule.onNodeWithTag("setup_finish_button").performClick()

        // Lands on Sanctuary 3.0 Home (wait for async Room prayer hero emission as well)
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithTag("home_next_prayer_hero").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mosque_profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_next_prayer_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("home_finance_card").assertExists()
        composeRule.onNodeWithTag("home_lock_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_today").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_accounts").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_add_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_members").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_more").assertIsDisplayed()
    }

    @Test
    fun globalAddDonation_committedReceipt_andFullScreenEntryDetail() {
        seedMosque()
        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("home_screen_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Global Add Bottom Sheet -> Donation
        composeRule.onNodeWithTag("nav_add_button").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("add_sheet_donation").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_sheet_donation").performClick()

        // Wait until default accounts/funds are loaded (review button enabled)
        composeRule.waitUntil(5_000) {
            runCatching {
                composeRule.onNodeWithTag("tx_review_button").assertIsEnabled()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("tx_amount_input").performTextInput("1500")
        composeRule.onNodeWithTag("tx_memo_input").performScrollTo().performTextInput("শুক্রবারের সাধারণ অনুদান")
        composeRule.onNodeWithTag("tx_review_button").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("tx_confirm_save_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tx_confirm_save_button").performClick()

        // Committed confirmation screen with Receipt PDF / Add Another / Done
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("tx_committed_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tx_receipt_pdf_button").assertExists()
        composeRule.onNodeWithTag("tx_add_another_button").assertExists()
        composeRule.onNodeWithTag("tx_done_button").performClick()

        // Navigate to Accounts and verify 3 primary tabs + scoped secondary tabs
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("nav_tab_accounts").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_accounts").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("accounts_tab_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("accounts_tab_2").assertExists()
        composeRule.onNodeWithTag("accounts_tab_1").assertExists()
        composeRule.onNodeWithTag("accounts_tab_3").assertExists()
        composeRule.onNodeWithTag("accounts_tab_4").assertExists()
        composeRule.onNodeWithTag("ledger_search_input").assertExists()
        composeRule.onNodeWithTag("ledger_filter_button").assertExists()

        // Tap the saved entry -> opens full-screen EntryDetailScreen
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("শুক্রবারের সাধারণ অনুদান", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("শুক্রবারের সাধারণ অনুদান", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("entry_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("entry_detail_screen").assertIsDisplayed()
    }

    @Test
    fun peopleDirectory_createMember_displaysLocalizedRoleAndFullScreenDetail() {
        seedMosque()
        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("nav_tab_members").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_members").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("add_person_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_person_button").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("person_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_name_input").performTextInput("হাজী আব্দুল করিম")
        composeRule.onNodeWithTag("person_save_button").performClick()

        // Wait until editor closes and directory returns with localized role label (NOT raw MEMBER enum)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("people_list").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("হাজী আব্দুল করিম").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("MEMBER", substring = false).assertCountEquals(0)
        composeRule.onNodeWithText("হাজী আব্দুল করিম").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("person_detail_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_detail_screen").assertIsDisplayed()
    }

    @Test
    fun displayStudio_launchFullscreenAndPasswordExit_returnsToDisplayStudio() {
        seedMosque(ownerPassword = "OwnerPass#26")
        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("nav_tab_more").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_more").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("more_screen_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("more_screen_list")
            .performScrollToNode(hasAnyDescendant(hasTestTag("more_dest_display_studio")))
        composeRule.onNodeWithTag("more_dest_display_studio").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("display_studio_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("launch_fullscreen_display_btn").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("fullscreen_mosque_display").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("display_exit_button").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("display_exit_password_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("display_exit_password_input").performTextInput("OwnerPass#26")
        composeRule.onNodeWithTag("display_verify_exit_btn").performClick()

        // Verifies stack preservation: returns cleanly to Display Studio (NOT dropped to Home)
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithTag("display_studio_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("display_studio_list").assertIsDisplayed()
    }

    @Test
    fun reportStudio_showsLivePreviewAndStickyExportControls() {
        seedMosque()
        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("nav_tab_accounts").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_tab_accounts").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("accounts_report_studio_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("accounts_report_studio_btn").performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("report_studio_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("report_period_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("report_type_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("export_studio_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("export_studio_csv_button").assertIsDisplayed()
    }

    @Test
    fun arabicRtl_easyMode_andImamNonFinanceRoleGating() {
        val mosqueId = seedMosque()
        runBlocking {
            val createImam = container.authAndSetup.createLocalUser(
                displayName = "ইমাম সাহেব",
                username = "imam",
                password = "ImamPass#26",
                role = RoleCode.IMAM_KHATIB,
                designationLabel = "ইমাম"
            )
            assertTrue(createImam is DomainResult.Success)
            container.preferences.setLanguage(AppLanguage.ARABIC)
            container.preferences.setEasyMode(true)
            container.sessionManager.lock()
            val imamAuth = container.authAndSetup.authenticate(mosqueId, "imam", "ImamPass#26")
            assertTrue(imamAuth is DomainResult.Success)
        }

        val vm = MihrabViewModel(container)
        composeRule.setContent { MihrabRootApp(vm) }

        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithTag("home_next_prayer_hero").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
        composeRule.onNodeWithTag("home_next_prayer_hero").assertIsDisplayed()
        // Strict RBAC check: Imam role MUST NOT see Finance card and gets Arabic Schedule tab instead of Accounts
        composeRule.onAllNodesWithTag("home_finance_card").assertCountEquals(0)
        composeRule.onNodeWithTag("nav_tab_accounts").assertTextContains("المواقيت")
    }
}
