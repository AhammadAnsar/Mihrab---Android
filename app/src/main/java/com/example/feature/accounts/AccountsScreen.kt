package com.example.feature.accounts

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.JournalEntryEntity
import com.example.core.database.JournalLineEntity
import com.example.core.designsystem.*
import com.example.core.domain.DomainResult
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.io.File

@Composable
fun AccountsScreen(
    vm: MihrabViewModel,
    initialTab: Int = 0,
    onOpenAddContribution: (String?) -> Unit,
    onOpenReportStudio: () -> Unit,
    onShareFile: (File, String) -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val actor = session ?: return
    val activeMosque = mosque ?: return

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var selectedEntryForDetail by remember { mutableStateOf<JournalEntryEntity?>(null) }

    val tabs = listOf(
        tr("খতিয়ান", "Ledger", "دفتر الأستاذ"),
        tr("অনুমোদন", "Approvals", "الموافقات"),
        tr("তহবিল", "Funds", "الصناديق"),
        tr("চাঁদা", "Dues", "الاشتراكات"),
        tr("মেলানো ও রিপোর্ট", "Reconcile", "التسوية")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("মসজিদ হিসাব", "Mosque Accounts", "حسابات المسجد"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OfflineStatusPill()
                }
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.background,
                    divider = { HorizontalDivider(color = semantics.hairline) }
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("accounts_tab_$idx")
                        )
                    }
                }
            }
        }

        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> LedgerTab(vm = vm, onSelectEntry = { selectedEntryForDetail = it })
                1 -> ApprovalsTab(vm = vm)
                2 -> FundsTab(vm = vm, currencyCode = activeMosque.currencyCode)
                3 -> ContributionsTab(vm = vm, currencyCode = activeMosque.currencyCode, onCollectFor = onOpenAddContribution)
                4 -> ReconcileAndReportsTab(
                    vm = vm,
                    currencyCode = activeMosque.currencyCode,
                    onOpenReportStudio = onOpenReportStudio
                )
            }
        }
    }

    selectedEntryForDetail?.let { entry ->
        EntryDetailDialog(
            entry = entry,
            vm = vm,
            canReverse = actor.has(Permission.REVERSE_FINANCE),
            canExportReceipt = actor.has(Permission.EXPORT_DETAILED_REPORTS),
            canDraftEdit = actor.has(Permission.DRAFT_FINANCE),
            onDismiss = { selectedEntryForDetail = null },
            onShareReceiptPdf = { file -> onShareFile(file, "application/pdf") }
        )
    }
}

@Composable
private fun LedgerTab(
    vm: MihrabViewModel,
    onSelectEntry: (JournalEntryEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val search by vm.ledgerSearch.collectAsStateWithLifecycle()
    val statusFilter by vm.ledgerStatusFilter.collectAsStateWithLifecycle()
    val kindFilter by vm.ledgerKindFilter.collectAsStateWithLifecycle()
    val entries by vm.filteredLedgerEntries.collectAsStateWithLifecycle()
    val totalCount by vm.filteredLedgerTotalCount.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ledger_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "ledger_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { vm.setLedgerSearch(it) },
                placeholder = { Text(tr("বিবরণ, রসিদ নং বা নাম খুঁজুন...", "Search memo, receipt, or name...")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { vm.setLedgerSearch("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("মুছুন", "Clear"))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("ledger_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = kindFilter == "" && statusFilter == "",
                    onClick = { vm.setLedgerKindFilter(""); vm.setLedgerStatusFilter("") },
                    label = { Text(tr("সব", "All")) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
                FilterChip(
                    selected = statusFilter == JournalStatus.RETURNED,
                    onClick = {
                        vm.setLedgerKindFilter("")
                        vm.setLedgerStatusFilter(if (statusFilter == JournalStatus.RETURNED) "" else JournalStatus.RETURNED)
                    },
                    label = { Text(tr("ফেরত (সংশোধন)", "Returned")) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
                listOf(
                    JournalKind.DONATION to tr("অনুদান", "Donations"),
                    JournalKind.CONTRIBUTION to tr("চাঁদা", "Contributions"),
                    JournalKind.CASHBOX to tr("দানবাক্স", "Cashbox"),
                    JournalKind.EXPENSE to tr("ব্যয়", "Expenses"),
                    JournalKind.PAYROLL to tr("বেতন", "Payroll"),
                    JournalKind.REVERSAL to tr("রিভার্সাল", "Reversals")
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = kindFilter == code,
                        onClick = { vm.setLedgerKindFilter(if (kindFilter == code) "" else code) },
                        label = { Text(label) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
            if (totalCount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        "দেখানো হচ্ছে ${MoneyMath.formatDigits(entries.size.toString(), lang, useBn)} / মোট ${MoneyMath.formatDigits(totalCount.toString(), lang, useBn)} টি লেনদেন",
                        "Showing ${entries.size} of $totalCount entries"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = semantics.mutedText
                )
            }
        }

        if (entries.isEmpty()) {
            item(key = "empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = tr("কোনো রেকর্ড পাওয়া যায়নি", "No ledger records found"),
                    subtitle = tr("ফিল্টার পরিবর্তন করুন অথবা নিচের '+' বোতাম থেকে নতুন লেনদেন যোগ করুন।", "Try adjusting filters or add a new transaction.")
                )
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                SanctuaryCard(contentPadding = PaddingValues(0.dp)) {
                    LedgerEntryRow(entry = entry, onClick = { onSelectEntry(entry) })
                }
            }
            if (entries.size < totalCount) {
                item(key = "load_more") {
                    OutlinedButton(
                        onClick = { vm.loadMoreLedger() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ledger_load_more_btn")
                    ) {
                        Text(
                            tr(
                                "আরও লেনদেন দেখুন (${MoneyMath.formatDigits((totalCount - entries.size).toString(), lang, useBn)} টি বাকি)",
                                "Load More (${totalCount - entries.size} remaining)"
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalsTab(vm: MihrabViewModel) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val pending by vm.pendingApprovals.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val canApprove = session?.has(Permission.APPROVE_FINANCE) == true

    var rejectTarget by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pending.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Verified,
                    title = tr("কোনো অনুমোদন অপেক্ষমাণ নেই", "No pending approvals"),
                    subtitle = tr("সব দাখিলকৃত লেনদেন নিষ্পত্তি হয়ে গেছে।", "All submitted transactions have been reviewed.")
                )
            }
        } else {
            items(pending, key = { it.id }) { entry ->
                SanctuaryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = journalStatusLabel(entry.status, lang),
                            containerColor = semantics.warningContainer,
                            contentColor = semantics.warning,
                            icon = Icons.Outlined.HourglassEmpty
                        )
                        Text(
                            text = MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBn),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(entry.memo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${entry.localDate} • ${journalKindLabel(entry.kind, lang)} • ${paymentMethodLabel(entry.paymentMethod, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    if (canApprove) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.reviewEntry(entry.id, entry.version, approve = true) },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("অনুমোদন", "Approve"))
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = entry; rejectReason = "" },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("ফেরত / বাতিল", "Return / Reject"))
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text(tr("সংশোধনের জন্য ফেরত বা বাতিল", "Return for Edit or Reject")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("সংশোধনের জন্য ফেরত দিলে দাখিলকারী তথ্য ঠিক করে পুনরায় জমা দিতে পারবেন।", "Returning for edit lets the submitter correct and resubmit."),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text(tr("স্পষ্ট কারণ লিখুন *", "Reason *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = rejectReason.trim().isNotEmpty(),
                        onClick = {
                            vm.reviewEntry(target.id, target.version, approve = false, returnForEdit = true, reason = rejectReason) {
                                rejectTarget = null
                            }
                        }
                    ) { Text(tr("সংশোধনে ফেরত", "Return")) }
                    Button(
                        enabled = rejectReason.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                        onClick = {
                            vm.reviewEntry(target.id, target.version, approve = false, returnForEdit = false, reason = rejectReason) {
                                rejectTarget = null
                            }
                        }
                    ) { Text(tr("বাতিল", "Reject")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text(tr("ফিরে যান", "Cancel")) }
            }
        )
    }
}

@Composable
private fun FundsTab(vm: MihrabViewModel, currencyCode: String) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val fundBalances by vm.fundBalances.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val canManage = session?.has(Permission.MANAGE_FUNDS_ACCOUNTS) == true

    var showAddFund by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var nameBn by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var restricted by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canManage) {
            item(key = "add_fund_btn") {
                OutlinedButton(
                    onClick = { showAddFund = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("নতুন তহবিল তৈরি করুন", "Create New Fund"))
                }
            }
        }
        items(fundBalances, key = { it.fundId }) { fund ->
            SanctuaryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lang == AppLanguage.ENGLISH) fund.nameEn else fund.nameBn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (fund.allowedPurpose.isNotBlank()) {
                            Text(fund.allowedPurpose, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                        }
                    }
                    if (fund.restricted) {
                        StatusPill(
                            text = tr("সংরক্ষিত", "Restricted"),
                            containerColor = semantics.warningContainer,
                            contentColor = semantics.warning,
                            icon = Icons.Outlined.Shield
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = MoneyMath.formatMoney(fund.netResourceMinor, currencyCode, lang, useBn),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        tr("মোট আয়: ", "Income: ") + MoneyMath.formatMoney(fund.netIncomeMinor, currencyCode, lang, useBn),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.income
                    )
                    Text(
                        tr("মোট ব্যয়: ", "Expense: ") + MoneyMath.formatMoney(fund.netExpenseMinor, currencyCode, lang, useBn),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.expense
                    )
                }
            }
        }
    }

    if (showAddFund) {
        AlertDialog(
            onDismissRequest = { showAddFund = false },
            title = { Text(tr("নতুন তহবিল", "New Fund")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(tr("কোড (যেমন: RAM)", "Code (e.g. RAM)")) }, singleLine = true)
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(tr("তহবিলের নাম *", "Fund Name *")) }, singleLine = true)
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text(tr("ব্যবহারের উদ্দেশ্য", "Allowed Purpose")) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restricted, onCheckedChange = { restricted = it })
                        Text(tr("সংরক্ষিত তহবিল (অন্য খাতে ব্যয় রোধ)", "Restricted fund (prevent cross-fund spend)"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createFund(code, nameBn, nameBn, restricted, purpose) {
                        showAddFund = false; code = ""; nameBn = ""; purpose = ""
                    }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddFund = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}

@Composable
private fun ContributionsTab(
    vm: MihrabViewModel,
    currencyCode: String,
    onCollectFor: (String?) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val selectedYm by vm.selectedPeriodYm.collectAsStateWithLifecycle()
    val obligations by vm.obligations.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val contribEnabled = modules[ModuleKey.CONTRIBUTIONS.code] ?: ModuleKey.CONTRIBUTIONS.defaultEnabled
    val canManage = contribEnabled && session?.has(Permission.MANAGE_CONTRIBUTIONS) == true

    var showNewPlan by remember { mutableStateOf(false) }
    var planPersonId by remember { mutableStateOf("") }
    var planFundId by remember { mutableStateOf("") }
    var planAmountText by remember { mutableStateOf("500") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!contribEnabled) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Block,
                    title = tr("মাসিক চাঁদা মডিউল বন্ধ রয়েছে", "Contributions Module Disabled"),
                    subtitle = tr("সেটিংস থেকে মাসিক চাঁদা মডিউল চালু করে ব্যবহার করুন।", "Enable Monthly Contributions in Settings to manage dues.")
                )
            }
            return@LazyColumn
        }

        if (canManage) {
            item(key = "contrib_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            planPersonId = persons.firstOrNull()?.id ?: ""
                            planFundId = funds.firstOrNull()?.id ?: ""
                            showNewPlan = true
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(tr("+ চাঁদার পরিকল্পনা", "+ Monthly Plan")) }
                    OutlinedButton(
                        onClick = { vm.generateMonthlyObligations(selectedYm) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    ) { Text(tr("চলতি মাস তৈরি", "Generate Month")) }
                }
            }
        }

        if (obligations.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = tr("এই মাসের কোনো চাঁদার তালিকা নেই", "No monthly obligations for this period"),
                    subtitle = tr("সদস্যদের জন্য মাসিক চাঁদার পরিকল্পনা যুক্ত করে তালিকা তৈরি করুন।", "Create a monthly contribution plan for members and generate the month's sheet.")
                )
            }
        } else {
            items(obligations, key = { it.obligationId }) { ob ->
                SanctuaryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ob.personNameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${vm.clock.formatYearMonthDisplay(ob.periodYm, lang, useBn)} • " +
                                    tr("নির্ধারিত: ", "Expected: ") + MoneyMath.formatMoney(ob.dueMinor, currencyCode, lang, useBn) +
                                    " • " + tr("পরিশোধিত: ", "Paid: ") + MoneyMath.formatMoney(ob.paidMinor, currencyCode, lang, useBn),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                        if (ob.remainingMinor > 0L && ob.status != ObligationStatus.WAIVED && canManage) {
                            FilledTonalButton(
                                onClick = { onCollectFor(ob.personId) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text(tr("আদায়", "Collect")) }
                        } else {
                            StatusPill(
                                text = if (ob.status == ObligationStatus.WAIVED) tr("মওকুফ", "Waived") else tr("পরিশোধিত", "Paid"),
                                containerColor = semantics.incomeContainer,
                                contentColor = semantics.income
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewPlan) {
        AlertDialog(
            onDismissRequest = { showNewPlan = false },
            title = { Text(tr("নতুন মাসিক চাঁদা পরিকল্পনা", "New Monthly Contribution Plan")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (persons.isEmpty()) {
                        Text(tr("আগে সদস্য তালিকা থেকে সদস্য যোগ করুন।", "Add a person in Members first."))
                    } else {
                        Text(tr("সদস্য নির্বাচন:", "Member:"), style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            persons.forEach { p ->
                                FilterChip(
                                    selected = planPersonId == p.id,
                                    onClick = { planPersonId = p.id },
                                    label = { Text(p.nameBn) }
                                )
                            }
                        }
                        AmountInputField(
                            value = planAmountText,
                            onValueChange = { planAmountText = it },
                            label = tr("মাসিক নির্ধারিত পরিমাণ *", "Monthly Amount *"),
                            currencyCode = currencyCode
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = persons.isNotEmpty() && planPersonId.isNotEmpty(),
                    onClick = {
                        val amt = MoneyMath.parseToMinorOrNull(planAmountText) ?: 0L
                        if (amt > 0L && mosque != null) {
                            vm.createContributionPlan(
                                personId = planPersonId,
                                fundId = planFundId.ifEmpty { funds.first().id },
                                amountMinor = amt,
                                startDate = vm.clock.todayIso(mosque!!.zoneId),
                                notes = ""
                            ) { showNewPlan = false }
                        }
                    }
                ) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showNewPlan = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}

@Composable
private fun ReconcileAndReportsTab(
    vm: MihrabViewModel,
    currencyCode: String,
    onOpenReportStudio: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val accountBalances by vm.accountBalances.collectAsStateWithLifecycle()
    val reconciliations by vm.reconciliations.collectAsStateWithLifecycle()
    val periods by vm.fiscalPeriods.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()

    val cashAccount = remember(accountBalances) { accountBalances.firstOrNull { it.subtype == AccountSubtype.CASH } }
    var countedCashText by remember { mutableStateOf("") }
    var recNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (session?.has(Permission.EXPORT_AGGREGATE_REPORTS) == true) {
            item(key = "export_card") {
                SanctuaryCard {
                    Text(tr("রিপোর্ট স্টুডিও (PDF / CSV)", "Report Studio (PDF & CSV)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr(
                            "নির্দিষ্ট মাস, বছর বা কাস্টম তারিখের প্রারম্ভিক জের, আয়-ব্যয়, সমাপনী জের ও ট্রায়াল ব্যালেন্সসহ A4 বাংলা পিডিএফ ও CSV তৈরি করুন।",
                            "Generate period-bounded A4 Bengali PDF statements (Opening, Period, Closing, Trial Balance) and safe UTF-8 CSV exports."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryActionButton(
                        text = tr("রিপোর্ট স্টুডিও খুলুন", "Open Report Studio"),
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = onOpenReportStudio,
                        testTag = "open_report_studio_btn"
                    )
                }
            }
        }

        if (cashAccount != null && session?.has(Permission.RECONCILE_CASH) == true) {
            item(key = "reconcile_form") {
                SanctuaryCard {
                    Text(tr("হাতে নগদ মেলানো (Cash Reconciliation)", "Physical Cash Reconciliation"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("বইয়ের হিসাব অনুযায়ী হাতে নগদ: ", "Book cash balance: ") +
                            MoneyMath.formatMoney(cashAccount.netBalanceMinor, currencyCode, lang, useBn),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    AmountInputField(
                        value = countedCashText,
                        onValueChange = { countedCashText = it },
                        label = tr("বাস্তবে গুনে পাওয়া নগদ টাকা", "Physically Counted Cash"),
                        currencyCode = currencyCode
                    )
                    val parsedCounted = MoneyMath.parseToMinorOrNull(countedCashText, allowZero = true)
                    if (parsedCounted != null) {
                        val diff = parsedCounted - cashAccount.netBalanceMinor
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr("পার্থক্য (হাতে − বই): ", "Discrepancy (Counted − Book): ") +
                                MoneyMath.formatMoney(diff, currencyCode, lang, useBn),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (diff == 0L) semantics.income else semantics.expense
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = recNote,
                        onValueChange = { recNote = it },
                        label = { Text(tr("মন্তব্য (ঐচ্ছিক)", "Note (Optional)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    PrimaryActionButton(
                        text = tr("মেলানো নথিভুক্ত করুন", "Record Reconciliation"),
                        onClick = {
                            val c = MoneyMath.parseToMinorOrNull(countedCashText, allowZero = true)
                            if (c != null && mosque != null) {
                                vm.reconcileCash(cashAccount.accountId, c, vm.clock.todayIso(mosque!!.zoneId), recNote) {
                                    countedCashText = ""; recNote = ""
                                }
                            }
                        }
                    )
                }
            }
        }

        if (periods.isNotEmpty()) {
            item(key = "periods_card") {
                SanctuaryCard {
                    Text(tr("হিসাবকাল (Fiscal Periods)", "Fiscal Periods"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    periods.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${p.label} (${p.startDate} → ${p.endDate})", style = MaterialTheme.typography.titleSmall)
                                Text(p.status, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            }
                            if (p.status == "OPEN" && session?.has(Permission.CLOSE_PERIOD) == true) {
                                OutlinedButton(onClick = { vm.closeFiscalPeriod(p.id) }) {
                                    Text(tr("বন্ধ করুন", "Close"))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (reconciliations.isNotEmpty()) {
            item(key = "rec_history_hdr") {
                SectionHeading(title = tr("পূর্ববর্তী মেলানো ইতিহাস", "Reconciliation History"))
            }
            items(reconciliations, key = { it.id }) { rec ->
                SanctuaryCard {
                    Text("${rec.asOfDate} • ${rec.reviewerName}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        tr("বই: ", "Book: ") + MoneyMath.formatMoney(rec.bookMinor, currencyCode, lang, useBn) +
                            " | " + tr("হাতে: ", "Counted: ") + MoneyMath.formatMoney(rec.countedMinor, currencyCode, lang, useBn) +
                            " | " + tr("পার্থক্য: ", "Diff: ") + MoneyMath.formatMoney(rec.discrepancyMinor, currencyCode, lang, useBn),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rec.discrepancyMinor == 0L) semantics.income else semantics.expense
                    )
                }
            }
        }
    }
}

@Composable
internal fun EntryDetailDialog(
    entry: JournalEntryEntity,
    vm: MihrabViewModel,
    canReverse: Boolean,
    canExportReceipt: Boolean,
    canDraftEdit: Boolean,
    onDismiss: () -> Unit,
    onShareReceiptPdf: (File) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()

    var lines by remember(entry.id) { mutableStateOf<List<JournalLineEntity>>(emptyList()) }
    var showAccountingLines by remember { mutableStateOf(false) }
    var showReverseInput by remember { mutableStateOf(false) }
    var reverseReason by remember { mutableStateOf("") }

    // Returned-entry edit & resubmit state (P1-15)
    var showResubmitForm by remember { mutableStateOf(false) }
    var editAmountText by remember(entry.id) { mutableStateOf((entry.totalAmountMinor / 100.0).let { if (entry.totalAmountMinor % 100L == 0L) (entry.totalAmountMinor / 100L).toString() else it.toString() }) }
    var editMemo by remember(entry.id) { mutableStateOf(entry.memo) }
    var editRef by remember(entry.id) { mutableStateOf(entry.referenceNo) }
    var editDate by remember(entry.id) { mutableStateOf(entry.localDate) }
    var editError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(entry.id) {
        lines = vm.getEntryLines(entry.id)
    }

    val canEditReturned = canDraftEdit &&
        entry.status == JournalStatus.RETURNED &&
        (entry.createdByUserId == session?.userId || session?.role == RoleCode.OWNER_ADMIN)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(entry.receiptNo ?: journalStatusLabel(entry.status, lang), style = MaterialTheme.typography.titleLarge)
                Text(
                    MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBn),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!showResubmitForm) {
                    Text(entry.memo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${entry.localDate} • ${journalKindLabel(entry.kind, lang)} • ${paymentMethodLabel(entry.paymentMethod, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    if (entry.personDisplayName.isNotBlank()) {
                        Text(tr("ব্যক্তি: ", "Person: ") + entry.personDisplayName, style = MaterialTheme.typography.bodySmall)
                    }
                    if (!entry.rejectionReason.isNullOrBlank()) {
                        Surface(
                            color = semantics.warningContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr("ফেরত/বাতিলের কারণ: ", "Reviewer Note: ") + entry.rejectionReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.warning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    TextButton(onClick = { showAccountingLines = !showAccountingLines }) {
                        Text(if (showAccountingLines) tr("ডেবিট/ক্রেডিট লুকান", "Hide Debit/Credit") else tr("ডেবিট/ক্রেডিট বিবরণ দেখুন", "View Debit/Credit Lines"))
                    }
                    if (showAccountingLines) {
                        lines.forEach { l ->
                            val accName = accounts.firstOrNull { it.id == l.accountId }?.nameBn ?: l.accountId.take(6)
                            val side = if (l.debitMinor > 0L) "Dr ${MoneyMath.formatMoney(l.debitMinor, entry.currencyCode, lang, useBn)}"
                            else "Cr ${MoneyMath.formatMoney(l.creditMinor, entry.currencyCode, lang, useBn)}"
                            Text("• $accName — $side", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (showReverseInput) {
                        OutlinedTextField(
                            value = reverseReason,
                            onValueChange = { reverseReason = it },
                            label = { Text(tr("রিভার্সালের কারণ লিখুন *", "Reversal Reason *")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    InlineErrorBanner(editError)
                    AmountInputField(
                        value = editAmountText,
                        onValueChange = { editAmountText = it; editError = null },
                        label = tr("সংশোধিত টাকার পরিমাণ *", "Revised Amount *"),
                        currencyCode = entry.currencyCode
                    )
                    OutlinedTextField(
                        value = editMemo,
                        onValueChange = { editMemo = it; editError = null },
                        label = { Text(tr("সংশোধিত বিবরণ *", "Revised Description *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDate,
                        onValueChange = { editDate = it; editError = null },
                        label = { Text(tr("তারিখ (YYYY-MM-DD)", "Date")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editRef,
                        onValueChange = { editRef = it },
                        label = { Text(tr("রেফারেন্স / বিল নং", "Ref / Bill No.")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (showResubmitForm) {
                Button(onClick = {
                    val amt = MoneyMath.parseToMinorOrNull(editAmountText, allowZero = false)
                    val assetLine = lines.firstOrNull { l -> accounts.any { it.id == l.accountId && it.type == AccountType.ASSET } }
                    val counterLine = lines.firstOrNull { l -> l.id != assetLine?.id }
                    val primaryId = assetLine?.accountId ?: accounts.firstOrNull { it.type == AccountType.ASSET }?.id.orEmpty()
                    val counterId = counterLine?.accountId ?: accounts.firstOrNull { it.type == AccountType.EXPENSE }?.id.orEmpty()
                    val fundId = assetLine?.fundId ?: funds.firstOrNull()?.id.orEmpty()
                    if (amt == null) {
                        editError = trStatic(lang, "সঠিক ধনাত্মক টাকার পরিমাণ লিখুন", "Enter valid positive amount")
                    } else {
                        vm.resubmitReturnedEntry(
                            entryId = entry.id,
                            expectedVersion = entry.version,
                            amountMinor = amt,
                            localDate = editDate,
                            primaryAssetAccountId = primaryId,
                            counterAccountId = counterId,
                            fundId = fundId,
                            paymentMethod = entry.paymentMethod,
                            memo = editMemo,
                            referenceNo = editRef
                        ) { res ->
                            when (res) {
                                is DomainResult.Success -> onDismiss()
                                is DomainResult.Failure -> editError = res.message(lang)
                            }
                        }
                    }
                }) { Text(tr("পুনরায় দাখিল করুন", "Resubmit")) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canEditReturned) {
                        Button(onClick = { showResubmitForm = true }) {
                            Text(tr("সংশোধন করুন", "Edit & Resubmit"))
                        }
                    }
                    if (canExportReceipt && entry.status == JournalStatus.POSTED) {
                        OutlinedButton(onClick = {
                            vm.generateReceiptPdf(entry) { file -> onShareReceiptPdf(file) }
                        }) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("রসিদ PDF", "Receipt"))
                        }
                    }
                    if (canReverse && entry.status == JournalStatus.POSTED && entry.kind != JournalKind.REVERSAL) {
                        if (!showReverseInput) {
                            TextButton(onClick = { showReverseInput = true }) {
                                Text(tr("রিভার্স", "Reverse"), color = semantics.expense)
                            }
                        } else {
                            Button(onClick = {
                                vm.reverseEntry(entry.id, reverseReason) { onDismiss() }
                            }) { Text(tr("নিশ্চিত", "Confirm")) }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (showResubmitForm) showResubmitForm = false else onDismiss()
            }) { Text(if (showResubmitForm) tr("পেছনে", "Back") else tr("বন্ধ", "Close")) }
        }
    )
}
