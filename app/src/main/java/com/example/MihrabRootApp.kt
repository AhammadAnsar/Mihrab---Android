package com.example

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.MihrabArchMark
import com.example.core.designsystem.PrimaryActionButton
import com.example.core.designsystem.SanctuaryCard
import com.example.core.designsystem.tr
import com.example.core.model.JournalKind
import com.example.core.model.ModuleKey
import com.example.core.model.Permission
import com.example.feature.MihrabViewModel
import com.example.feature.accounts.*
import com.example.feature.governance.CommitteeScreen
import com.example.feature.governance.StaffPayrollScreen
import com.example.feature.home.HomeScreen
import com.example.feature.onboarding.FirstRunSetupScreen
import com.example.feature.onboarding.LockScreen
import com.example.feature.operations.AssetsWaqfScreen
import com.example.feature.operations.WelfareScreen
import com.example.feature.people.PeopleScreen
import com.example.feature.people.PersonDetailScreen
import com.example.feature.people.PersonEditorScreen
import com.example.feature.reports.ReportStudioScreen
import com.example.feature.settings.*
import com.example.feature.worship.DisplayStudioScreen
import com.example.feature.worship.MosqueDisplayBoardScreen
import com.example.feature.worship.WorshipScheduleScreen
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.MihrabTheme
import java.io.File

private enum class MainTab { TODAY, SECOND_TAB, MEMBERS, MORE }

private sealed class OverlayRoute {
    data class TxEditor(val kind: String) : OverlayRoute()
    data object CashboxEditor : OverlayRoute()
    data class ContributionEditor(val personId: String? = null) : OverlayRoute()
    data class EntryDetail(val entryId: String) : OverlayRoute()
    data class PersonDetail(val personId: String) : OverlayRoute()
    data class PersonEditor(val personId: String? = null) : OverlayRoute()
    data class MoreSub(val dest: MoreDestination) : OverlayRoute()

    fun encode(): String = when (this) {
        is TxEditor -> "tx:$kind"
        is CashboxEditor -> "cashbox"
        is ContributionEditor -> "contrib:${personId.orEmpty()}"
        is EntryDetail -> "entry:$entryId"
        is PersonDetail -> "person:$personId"
        is PersonEditor -> "person_edit:${personId.orEmpty()}"
        is MoreSub -> "more:${dest.name}"
    }

    companion object {
        fun decode(raw: String): OverlayRoute? {
            if (raw == "cashbox") return CashboxEditor
            val idx = raw.indexOf(':')
            if (idx <= 0) return null
            val prefix = raw.substring(0, idx)
            val arg = raw.substring(idx + 1)
            return when (prefix) {
                "tx" -> TxEditor(arg)
                "contrib" -> ContributionEditor(arg.ifBlank { null })
                "entry" -> if (arg.isNotBlank()) EntryDetail(arg) else null
                "person" -> if (arg.isNotBlank()) PersonDetail(arg) else null
                "person_edit" -> PersonEditor(arg.ifBlank { null })
                "more" -> MoreDestination.entries.firstOrNull { it.name == arg }?.let { MoreSub(it) }
                else -> null
            }
        }
    }
}

@Composable
fun MihrabRootApp(vm: MihrabViewModel) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val bootstrap by vm.bootstrap.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    MihrabTheme(
        language = prefs.language,
        useBanglaDigits = prefs.useBanglaDigits,
        easyMode = prefs.easyMode,
        themeMode = prefs.themeMode
    ) {
        when {
            bootstrap.errorMessage != null -> {
                BootstrapErrorScreen(
                    message = bootstrap.errorMessage!!,
                    onRetry = { vm.retryBootstrap() }
                )
            }
            bootstrap.loading -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MihrabArchMark(modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        CircularProgressIndicator(modifier = Modifier.testTag("bootstrap_loading_indicator"))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tr("মিহরাব প্রস্তুত হচ্ছে…", "Preparing Mihrab…", "جاري تجهيز محراب…"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            !bootstrap.initialized -> {
                FirstRunSetupScreen(vm = vm, busy = busy)
            }
            session == null -> {
                val mosque = bootstrap.selectedMosqueForLock
                if (mosque != null) {
                    LockScreen(
                        mosque = mosque,
                        activeUsers = bootstrap.activeUsersForLock,
                        vm = vm,
                        busy = busy
                    )
                } else {
                    BootstrapErrorScreen(
                        message = tr(
                            "মসজিদের তথ্য লোড করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
                            "Unable to load mosque profile. Please retry.",
                            "تعذر تحميل بيانات المسجد. يرجى المحاولة مرة أخرى."
                        ),
                        onRetry = { vm.retryBootstrap() }
                    )
                }
            }
            else -> {
                AuthenticatedMihrabShell(vm = vm)
            }
        }
    }
}

@Composable
private fun BootstrapErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SanctuaryCard(
                modifier = Modifier.widthIn(max = 460.dp),
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = tr("অ্যাপ চালু করতে সমস্যা হয়েছে", "Startup Issue", "مشكلة في بدء التشغيل"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    PrimaryActionButton(
                        text = tr("আবার চেষ্টা করুন", "Retry", "إعادة المحاولة"),
                        onClick = onRetry,
                        testTag = "bootstrap_error_retry_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMihrabShell(vm: MihrabViewModel) {
    val context = LocalContext.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return

    fun modEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var accountsInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    // Saveable encoded route stack so rotation/process death preserves active sub-routes and DisplayBoard exits back to DisplayStudio
    var encodedStack by rememberSaveable { mutableStateOf(listOf<String>()) }

    val routeStack = remember(encodedStack) { encodedStack.mapNotNull(OverlayRoute::decode) }
    val currentOverlay = routeStack.lastOrNull()

    fun pushOverlay(route: OverlayRoute) {
        encodedStack = encodedStack + route.encode()
    }

    fun popOverlay() {
        if (encodedStack.isNotEmpty()) {
            encodedStack = encodedStack.dropLast(1)
        }
    }

    fun clearOverlays() {
        encodedStack = emptyList()
    }

    // Clear incompatible sub-routes when active user/role changes
    LaunchedEffect(actor.userId) {
        clearOverlays()
        currentTab = MainTab.TODAY
        accountsInitialTab = 0
    }

    val hasFinanceAccess = actor.has(Permission.VIEW_FINANCE_AGGREGATE)
    val canAddAny = actor.has(Permission.DRAFT_FINANCE) ||
        (modEnabled(ModuleKey.CASHBOX) && actor.has(Permission.COUNT_CASHBOX)) ||
        (modEnabled(ModuleKey.CONTRIBUTIONS) && actor.has(Permission.MANAGE_CONTRIBUTIONS)) ||
        actor.has(Permission.MANAGE_PEOPLE)

    fun shareFile(file: File, mimeType: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, file.name))
        } catch (e: Exception) {
            vm.postMessage("ফাইল শেয়ার ব্যর্থ: ${e.message ?: ""}")
        }
    }

    // Full-screen overlay routes (editors, detail pages, sub-modules, Report Studio, Display Studio & Board)
    when (val route = currentOverlay) {
        is OverlayRoute.TxEditor -> {
            TransactionEditorScreen(
                kind = route.kind,
                vm = vm,
                onBack = ::popOverlay,
                onSaved = ::popOverlay,
                onShareReceiptPdf = { file -> shareFile(file, "application/pdf") }
            )
            return
        }
        is OverlayRoute.CashboxEditor -> {
            if (!modEnabled(ModuleKey.CASHBOX)) {
                LaunchedEffect(route) { popOverlay() }
            } else {
                CashboxCounterScreen(
                    vm = vm,
                    onBack = ::popOverlay,
                    onSaved = ::popOverlay
                )
                return
            }
        }
        is OverlayRoute.ContributionEditor -> {
            if (!modEnabled(ModuleKey.CONTRIBUTIONS)) {
                LaunchedEffect(route) { popOverlay() }
            } else {
                ContributionCollectorScreen(
                    vm = vm,
                    initialPersonId = route.personId,
                    onBack = ::popOverlay,
                    onSaved = ::popOverlay
                )
                return
            }
        }
        is OverlayRoute.EntryDetail -> {
            EntryDetailScreen(
                entryId = route.entryId,
                vm = vm,
                onBack = ::popOverlay,
                onShareReceiptPdf = { file -> shareFile(file, "application/pdf") }
            )
            return
        }
        is OverlayRoute.PersonDetail -> {
            PersonDetailScreen(
                personId = route.personId,
                vm = vm,
                onBack = ::popOverlay,
                onEdit = { pid -> pushOverlay(OverlayRoute.PersonEditor(pid)) },
                onCollectContribution = { pid -> pushOverlay(OverlayRoute.ContributionEditor(pid)) },
                onOpenEntryDetail = { eid -> pushOverlay(OverlayRoute.EntryDetail(eid)) }
            )
            return
        }
        is OverlayRoute.PersonEditor -> {
            PersonEditorScreen(
                personId = route.personId,
                vm = vm,
                onBack = ::popOverlay,
                onSaved = ::popOverlay
            )
            return
        }
        is OverlayRoute.MoreSub -> {
            when (route.dest) {
                MoreDestination.COMMITTEE -> CommitteeScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.STAFF_PAYROLL -> StaffPayrollScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.WORSHIP -> WorshipScheduleScreen(
                    vm = vm,
                    onBack = ::popOverlay,
                    onOpenDisplayBoard = { pushOverlay(OverlayRoute.MoreSub(MoreDestination.DISPLAY_STUDIO)) }
                )
                MoreDestination.DISPLAY_STUDIO -> DisplayStudioScreen(
                    vm = vm,
                    onBack = ::popOverlay,
                    onLaunchFullscreen = { pushOverlay(OverlayRoute.MoreSub(MoreDestination.DISPLAY_BOARD)) }
                )
                MoreDestination.DISPLAY_BOARD -> MosqueDisplayBoardScreen(
                    vm = vm,
                    onExitToAdmin = ::popOverlay
                )
                MoreDestination.REPORT_STUDIO -> ReportStudioScreen(
                    vm = vm,
                    onBack = ::popOverlay
                )
                MoreDestination.ASSETS_WAQF -> AssetsWaqfScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.WELFARE -> WelfareScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.BACKUP -> BackupAndRestoreScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.SETTINGS_USERS -> SettingsAndUsersScreen(vm = vm, onBack = ::popOverlay)
                MoreDestination.AUDIT_LOG -> AuditLogScreen(vm = vm, onBack = ::popOverlay)
            }
            return
        }
        null -> Unit
    }

    val homeLabel = tr("হোম", "Home", "الرئيسية")
    val secondTabLabel = if (hasFinanceAccess) tr("হিসাব", "Accounts", "الحسابات") else tr("সময়সূচি", "Schedule", "المواقيت")
    val secondTabIcon = if (hasFinanceAccess) Icons.Outlined.AccountBalanceWallet else Icons.Outlined.Schedule
    val secondTabIconSelected = if (hasFinanceAccess) Icons.Filled.AccountBalanceWallet else Icons.Filled.Schedule
    val membersLabel = tr("সদস্য", "People", "الأعضاء")
    val moreLabel = tr("আরও", "More", "المزيد")

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            if (canAddAny) {
                                FloatingActionButton(
                                    onClick = { showAddSheet = true },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("nav_add_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = tr("যোগ করুন", "Add", "إضافة"))
                                }
                            }
                        }
                    ) {
                        NavigationRailItem(
                            selected = currentTab == MainTab.TODAY,
                            onClick = { currentTab = MainTab.TODAY },
                            icon = { Icon(if (currentTab == MainTab.TODAY) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(homeLabel) },
                            modifier = Modifier.testTag("nav_tab_today")
                        )
                        NavigationRailItem(
                            selected = currentTab == MainTab.SECOND_TAB,
                            onClick = { currentTab = MainTab.SECOND_TAB },
                            icon = { Icon(if (currentTab == MainTab.SECOND_TAB) secondTabIconSelected else secondTabIcon, contentDescription = null) },
                            label = { Text(secondTabLabel) },
                            modifier = Modifier.testTag("nav_tab_accounts")
                        )
                        NavigationRailItem(
                            selected = currentTab == MainTab.MEMBERS,
                            onClick = { currentTab = MainTab.MEMBERS },
                            icon = { Icon(if (currentTab == MainTab.MEMBERS) Icons.Filled.People else Icons.Outlined.People, contentDescription = null) },
                            label = { Text(membersLabel) },
                            modifier = Modifier.testTag("nav_tab_members")
                        )
                        NavigationRailItem(
                            selected = currentTab == MainTab.MORE,
                            onClick = { currentTab = MainTab.MORE },
                            icon = { Icon(if (currentTab == MainTab.MORE) Icons.Filled.GridView else Icons.Outlined.GridView, contentDescription = null) },
                            label = { Text(moreLabel) },
                            modifier = Modifier.testTag("nav_tab_more")
                        )
                    }
                    VerticalDivider(thickness = 1.dp, color = semantics.hairline)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MainTabContent(
                            tab = currentTab,
                            hasFinanceAccess = hasFinanceAccess,
                            accountsInitialTab = accountsInitialTab,
                            vm = vm,
                            onOpenAccountsTab = { idx -> accountsInitialTab = idx; currentTab = MainTab.SECOND_TAB },
                            onOpenOverlay = ::pushOverlay,
                            onOpenAddSheet = { showAddSheet = true },
                            onShareFile = ::shareFile
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = currentTab == MainTab.TODAY,
                                onClick = { currentTab = MainTab.TODAY },
                                icon = { Icon(if (currentTab == MainTab.TODAY) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = null) },
                                label = { Text(homeLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_today")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.SECOND_TAB,
                                onClick = { currentTab = MainTab.SECOND_TAB },
                                icon = { Icon(if (currentTab == MainTab.SECOND_TAB) secondTabIconSelected else secondTabIcon, contentDescription = null) },
                                label = { Text(secondTabLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_accounts")
                            )
                            if (canAddAny) {
                                NavigationBarItem(
                                    selected = false,
                                    onClick = { showAddSheet = true },
                                    icon = {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = tr("নতুন রেকর্ড যোগ করুন", "Add New Record", "إضافة سجل جديد")
                                                )
                                            }
                                        }
                                    },
                                    label = { Text(tr("যোগ", "Add", "إضافة"), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_add_button")
                                )
                            }
                            NavigationBarItem(
                                selected = currentTab == MainTab.MEMBERS,
                                onClick = { currentTab = MainTab.MEMBERS },
                                icon = { Icon(if (currentTab == MainTab.MEMBERS) Icons.Filled.People else Icons.Outlined.People, contentDescription = null) },
                                label = { Text(membersLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_members")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.MORE,
                                onClick = { currentTab = MainTab.MORE },
                                icon = { Icon(if (currentTab == MainTab.MORE) Icons.Filled.GridView else Icons.Outlined.GridView, contentDescription = null) },
                                label = { Text(moreLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_more")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    MainTabContent(
                        tab = currentTab,
                        hasFinanceAccess = hasFinanceAccess,
                        accountsInitialTab = accountsInitialTab,
                        vm = vm,
                        onOpenAccountsTab = { idx -> accountsInitialTab = idx; currentTab = MainTab.SECOND_TAB },
                        onOpenOverlay = ::pushOverlay,
                        onOpenAddSheet = { showAddSheet = true },
                        onShareFile = ::shareFile
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        GlobalAddBottomSheet(
            vm = vm,
            onDismiss = { showAddSheet = false },
            onSelectAction = { action ->
                showAddSheet = false
                when (action) {
                    AddActionKind.DONATION -> pushOverlay(OverlayRoute.TxEditor(JournalKind.DONATION))
                    AddActionKind.EXPENSE -> pushOverlay(OverlayRoute.TxEditor(JournalKind.EXPENSE))
                    AddActionKind.TRANSFER -> pushOverlay(OverlayRoute.TxEditor(JournalKind.TRANSFER))
                    AddActionKind.CASHBOX -> pushOverlay(OverlayRoute.CashboxEditor)
                    AddActionKind.CONTRIBUTION -> pushOverlay(OverlayRoute.ContributionEditor(null))
                    AddActionKind.PERSON -> pushOverlay(OverlayRoute.PersonEditor(null))
                }
            }
        )
    }
}

@Composable
private fun MainTabContent(
    tab: MainTab,
    hasFinanceAccess: Boolean,
    accountsInitialTab: Int,
    vm: MihrabViewModel,
    onOpenAccountsTab: (Int) -> Unit,
    onOpenOverlay: (OverlayRoute) -> Unit,
    onOpenAddSheet: () -> Unit,
    onShareFile: (File, String) -> Unit
) {
    when (tab) {
        MainTab.TODAY -> HomeScreen(
            vm = vm,
            onOpenAccounts = { onOpenAccountsTab(0) },
            onOpenApprovals = { onOpenAccountsTab(1) },
            onOpenFunds = { onOpenAccountsTab(2) },
            onOpenDues = { onOpenAccountsTab(3) },
            onOpenPrayerSchedule = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.WORSHIP)) },
            onOpenBackup = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.BACKUP)) },
            onOpenProfileSettings = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.SETTINGS_USERS)) },
            onOpenReports = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.REPORT_STUDIO)) },
            onOpenAddSheet = onOpenAddSheet,
            onOpenEntryDetail = { entryId -> onOpenOverlay(OverlayRoute.EntryDetail(entryId)) }
        )
        MainTab.SECOND_TAB -> {
            if (hasFinanceAccess) {
                AccountsScreen(
                    vm = vm,
                    initialTab = accountsInitialTab,
                    onOpenAddContribution = { personId -> onOpenOverlay(OverlayRoute.ContributionEditor(personId)) },
                    onOpenReportStudio = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.REPORT_STUDIO)) },
                    onOpenEntryDetail = { entryId -> onOpenOverlay(OverlayRoute.EntryDetail(entryId)) },
                    onShareFile = onShareFile
                )
            } else {
                WorshipScheduleScreen(
                    vm = vm,
                    onBack = null,
                    onOpenDisplayBoard = { onOpenOverlay(OverlayRoute.MoreSub(MoreDestination.DISPLAY_STUDIO)) }
                )
            }
        }
        MainTab.MEMBERS -> PeopleScreen(
            vm = vm,
            onOpenPersonDetail = { pid -> onOpenOverlay(OverlayRoute.PersonDetail(pid)) },
            onOpenPersonEditor = { pid -> onOpenOverlay(OverlayRoute.PersonEditor(pid)) }
        )
        MainTab.MORE -> MoreScreen(
            vm = vm,
            onNavigate = { dest -> onOpenOverlay(OverlayRoute.MoreSub(dest)) }
        )
    }
}
