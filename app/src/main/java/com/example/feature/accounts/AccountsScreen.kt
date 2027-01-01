package com.example.feature.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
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
import com.example.core.database.FiscalPeriodEntity
import com.example.core.database.FundBalanceRow
import com.example.core.database.JournalEntryEntity
import com.example.core.database.ObligationSummaryRow
import com.example.core.designsystem.*
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.io.File

/**
 * Sanctuary 3.0 Accounts hub:
 * - 3 unclipped primary tabs: Ledger (0), Funds (2), Approvals (1)
 * - Clean scoped secondary strip: Monthly Dues (3), Reconcile & Periods (4)
 * - Preserves accounts_tab_0..4 test tags and routes all entry details to full-screen EntryDetailScreen.
 */
@Composable
fun AccountsScreen(
    vm: MihrabViewModel,
    initialTab: Int = 0,
    onOpenAddContribution: (String?) -> Unit,
    onOpenReportStudio: () -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onShareFile: (File, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val pendingApprovals by vm.pendingApprovals.collectAsStateWithLifecycle()
    val actor = session ?: return
    val activeMosque = mosque ?: return

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }

    val primaryTabs = listOf(
        0 to tr("লেনদেন", "Ledger", "المعاملات"),
        2 to tr("তহবিল", "Funds", "الصناديق"),
        1 to if (pendingApprovals.isNotEmpty()) {
            tr(
                "অনুমোদন (${MoneyMath.formatDigits(pendingApprovals.size.toString(), lang, useBn)})",
                "Approvals (${pendingApprovals.size})",
                "الموافقات (${pendingApprovals.size})"
            )
        } else {
            tr("অনুমোদন", "Approvals", "الموافقات")
        }
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("মসজিদ হিসাব", "Accounts", "الحسابات"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (actor.has(Permission.EXPORT_AGGREGATE_REPORTS)) {
                        IconButton(
                            onClick = onOpenReportStudio,
                            modifier = Modifier.testTag("accounts_report_studio_btn")
                        ) {
                            Icon(
                                Icons.Outlined.PictureAsPdf,
                                contentDescription = tr("রিপোর্ট স্টুডিও", "Report Studio", "استوديو التقارير"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 3 Unclipped Primary Tabs (Ledger | Funds | Approvals)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    primaryTabs.forEach { (tabId, label) ->
                        val selected = selectedTab == tabId
                        Surface(
                            onClick = { selectedTab = tabId },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            border = if (selected) null else BorderStroke(1.dp, semantics.hairline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("accounts_tab_$tabId")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Scoped Secondary Strip (Dues | Reconcile)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        3 to tr("মাসিক চাঁদা", "Monthly Dues", "الاشتراكات"),
                        4 to tr("মেলানো ও হিসাবকাল", "Reconcile & Periods", "التسوية والفترات")
                    ).forEach { (tabId, label) ->
                        val selected = selectedTab == tabId
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTab = tabId },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("accounts_tab_$tabId")
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
            }
        }

        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> LedgerTab(vm = vm, onSelectEntry = { onOpenEntryDetail(it.id) })
                1 -> ApprovalsTab(vm = vm, onSelectEntry = { onOpenEntryDetail(it.id) })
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
}

@OptIn(ExperimentalMaterial3Api::class)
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

    var showFilterSheet by remember { mutableStateOf(false) }
    val activeFilterCount = (if (kindFilter.isNotEmpty()) 1 else 0) + (if (statusFilter.isNotEmpty()) 1 else 0)

    val groupedByDate = remember(entries) {
        entries.groupBy { it.localDate }.entries.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ledger_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ledger_search_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { vm.setLedgerSearch(it) },
                    placeholder = { Text(tr("বিবরণ, রসিদ বা নাম খুঁজুন…", "Search memo, receipt, or name…", "بحث…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { vm.setLedgerSearch("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = tr("মুছুন", "Clear", "مسح"))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("ledger_search_input")
                )
                FilledTonalIconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.size(52.dp).testTag("ledger_filter_button")
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = tr("ফিল্টার", "Filters", "تصفية"),
                        tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (activeFilterCount > 0 || totalCount > 0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(
                            "${MoneyMath.formatDigits(entries.size.toString(), lang, useBn)} / মোট ${MoneyMath.formatDigits(totalCount.toString(), lang, useBn)} টি লেনদেন",
                            "Showing ${entries.size} of $totalCount entries",
                            "${entries.size} من $totalCount معاملة"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = semantics.mutedText
                    )
                    if (activeFilterCount > 0) {
                        TextButton(
                            onClick = {
                                vm.setLedgerKindFilter("")
                                vm.setLedgerStatusFilter("")
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(tr("ফিল্টার মুছুন", "Clear Filters", "مسح التصفية"))
                        }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item(key = "empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = tr("কোনো লেনদেন পাওয়া যায়নি", "No ledger records found", "لا توجد معاملات"),
                    subtitle = tr("ফিল্টার পরিবর্তন করুন অথবা '+' বোতাম থেকে নতুন লেনদেন যোগ করুন।", "Adjust filters or tap '+' to add a transaction.", "عدّل التصفية أو أضف معاملة جديدة.")
                )
            }
        } else {
            items(groupedByDate, key = { it.key }) { (dateIso, dayEntries) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = vm.clock.formatDateDisplay(dateIso, lang, useBn),
                        style = MaterialTheme.typography.labelLarge,
                        color = semantics.mutedText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    SanctuaryGroupPanel {
                        dayEntries.forEachIndexed { idx, entry ->
                            LedgerEntryRow(
                                entry = entry,
                                showDate = false,
                                onClick = { onSelectEntry(entry) }
                            )
                            if (idx < dayEntries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 1.dp,
                                    color = semantics.hairline
                                )
                            }
                        }
                    }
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
                                "আরও দেখুন (${MoneyMath.formatDigits((totalCount - entries.size).toString(), lang, useBn)} টি বাকি)",
                                "Load More (${totalCount - entries.size} remaining)",
                                "تحميل المزيد"
                            )
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("লেনদেন ফিল্টার", "Filter Ledger", "تصفية المعاملات"), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        vm.setLedgerKindFilter("")
                        vm.setLedgerStatusFilter("")
                    }) { Text(tr("রিসেট", "Reset", "إعادة تعيين")) }
                }

                Text(tr("অবস্থা", "Status", "الحالة"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                FlowRowChips(
                    options = listOf(
                        "" to tr("সব অবস্থা", "All Statuses", "الكل"),
                        JournalStatus.POSTED to journalStatusLabel(JournalStatus.POSTED, lang),
                        JournalStatus.SUBMITTED to journalStatusLabel(JournalStatus.SUBMITTED, lang),
                        JournalStatus.RETURNED to journalStatusLabel(JournalStatus.RETURNED, lang),
                        JournalStatus.REJECTED to journalStatusLabel(JournalStatus.REJECTED, lang)
                    ),
                    selected = statusFilter,
                    onSelect = { vm.setLedgerStatusFilter(it) }
                )

                Text(tr("ধরন", "Kind", "النوع"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                FlowRowChips(
                    options = listOf(
                        "" to tr("সব ধরন", "All Types", "الكل"),
                        JournalKind.DONATION to journalKindLabel(JournalKind.DONATION, lang),
                        JournalKind.CONTRIBUTION to journalKindLabel(JournalKind.CONTRIBUTION, lang),
                        JournalKind.CASHBOX to journalKindLabel(JournalKind.CASHBOX, lang),
                        JournalKind.EXPENSE to journalKindLabel(JournalKind.EXPENSE, lang),
                        JournalKind.TRANSFER to journalKindLabel(JournalKind.TRANSFER, lang),
                        JournalKind.PAYROLL to journalKindLabel(JournalKind.PAYROLL, lang),
                        JournalKind.WELFARE_DISBURSEMENT to journalKindLabel(JournalKind.WELFARE_DISBURSEMENT, lang),
                        JournalKind.REVERSAL to journalKindLabel(JournalKind.REVERSAL, lang)
                    ),
                    selected = kindFilter,
                    onSelect = { vm.setLedgerKindFilter(it) }
                )

                Spacer(Modifier.height(4.dp))
                PrimaryActionButton(
                    text = tr("প্রয়োগ করুন", "Apply Filters", "تطبيق"),
                    onClick = { showFilterSheet = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (code, label) ->
            FilterChip(
                selected = selected == code,
                onClick = { onSelect(code) },
                label = { Text(label) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            )
        }
    }
}

@Composable
private fun ApprovalsTab(
    vm: MihrabViewModel,
    onSelectEntry: (JournalEntryEntity) -> Unit
) {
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
                    title = tr("কোনো অনুমোদন অপেক্ষমাণ নেই", "No pending approvals", "لا توجد موافقات معلقة"),
                    subtitle = tr("সব দাখিলকৃত লেনদেন নিষ্পত্তি হয়ে গেছে।", "All submitted transactions have been reviewed.", "تمت مراجعة جميع المعاملات.")
                )
            }
        } else {
            items(pending, key = { it.id }) { entry ->
                SanctuaryCard(onClick = { onSelectEntry(entry) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = journalStatusLabel(entry.status, lang),
                            tone = StatusTone.ATTENTION,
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
                        text = "${vm.clock.formatDateDisplay(entry.localDate, lang, useBn)} • ${journalKindLabel(entry.kind, lang)} • ${paymentMethodLabel(entry.paymentMethod, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    if (canApprove) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.reviewEntry(entry.id, entry.version, approve = true) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("অনুমোদন", "Approve", "اعتماد"))
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = entry; rejectReason = "" },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("ফেরত / বাতিল", "Return / Reject", "إرجاع / رفض"))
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
            title = { Text(tr("সংশোধনের জন্য ফেরত বা বাতিল", "Return or Reject", "إرجاع أو رفض")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("সংশোধনের জন্য ফেরত দিলে দাখিলকারী তথ্য ঠিক করে পুনরায় জমা দিতে পারবেন।", "Returning lets the submitter correct and resubmit.", "الإرجاع للتعديل يسمح بإعادة الإرسال."),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text(tr("স্পষ্ট কারণ লিখুন *", "Reason *", "السبب *")) },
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
                    ) { Text(tr("সংশোধনে ফেরত", "Return", "إرجاع")) }
                    Button(
                        enabled = rejectReason.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                        onClick = {
                            vm.reviewEntry(target.id, target.version, approve = false, returnForEdit = false, reason = rejectReason) {
                                rejectTarget = null
                            }
                        }
                    ) { Text(tr("বাতিল", "Reject", "رفض")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text(tr("ফিরে যান", "Cancel", "إلغاء")) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FundsTab(vm: MihrabViewModel, currencyCode: String) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val fundBalances by vm.fundBalances.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val canManage = session?.has(Permission.MANAGE_FUNDS_ACCOUNTS) == true

    var selectedFund by remember { mutableStateOf<FundBalanceRow?>(null) }
    var showAddFund by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var nameBn by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var restricted by remember { mutableStateOf(true) }

    val totalResources = remember(fundBalances) { fundBalances.sumOf { it.netResourceMinor } }
    val restrictedTotal = remember(fundBalances) { fundBalances.filter { it.restricted }.sumOf { it.netResourceMinor } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "funds_summary") {
            SanctuaryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("মোট তহবিল স্থিতি", "Total Fund Resources", "إجمالي الصناديق"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText)
                        Text(
                            MoneyMath.formatMoney(totalResources, currencyCode, lang, useBn),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(tr("সংরক্ষিত তহবিল", "Restricted", "مقيد"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText)
                        Text(
                            MoneyMath.formatMoney(restrictedTotal, currencyCode, lang, useBn),
                            style = MaterialTheme.typography.titleMedium,
                            color = semantics.warning
                        )
                    }
                }
                if (canManage) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showAddFund = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("নতুন তহবিল তৈরি করুন", "Create New Fund", "إنشاء صندوق جديد"))
                    }
                }
            }
        }

        item(key = "funds_group") {
            SanctuaryGroupPanel {
                fundBalances.forEachIndexed { idx, fund ->
                    SanctuaryListRow(
                        title = localizedFundName(fund.nameBn, fund.nameEn, lang),
                        subtitle = buildString {
                            if (fund.restricted) append(trStatic(lang, "সংরক্ষিত", "Restricted", "مقيد"))
                            else append(trStatic(lang, "সাধারণ", "General", "عام"))
                            if (fund.allowedPurpose.isNotBlank()) append(" • ${fund.allowedPurpose}")
                        },
                        trailing = {
                            Text(
                                text = MoneyMath.formatMoney(fund.netResourceMinor, currencyCode, lang, useBn),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        showChevron = true,
                        onClick = { selectedFund = fund }
                    )
                    if (idx < fundBalances.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                    }
                }
            }
        }
    }

    // Fund Detail Bottom Sheet
    selectedFund?.let { fund ->
        ModalBottomSheet(
            onDismissRequest = { selectedFund = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(localizedFundName(fund.nameBn, fund.nameEn, lang), style = MaterialTheme.typography.titleLarge)
                    StatusPill(
                        text = if (fund.restricted) tr("সংরক্ষিত", "Restricted", "مقيد") else tr("সাধারণ", "General", "عام"),
                        tone = if (fund.restricted) StatusTone.ATTENTION else StatusTone.NEUTRAL
                    )
                }
                Text(
                    MoneyMath.formatMoney(fund.netResourceMinor, currencyCode, lang, useBn),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                SanctuaryGroupPanel {
                    SanctuaryListRow(
                        title = tr("মোট আয়", "Total Income", "إجمالي الدخل"),
                        trailing = { Text(MoneyMath.formatMoney(fund.netIncomeMinor, currencyCode, lang, useBn), color = semantics.income, style = MaterialTheme.typography.titleSmall) }
                    )
                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                    SanctuaryListRow(
                        title = tr("মোট ব্যয়", "Total Expense", "إجمالي المصروف"),
                        trailing = { Text(MoneyMath.formatMoney(fund.netExpenseMinor, currencyCode, lang, useBn), color = semantics.expense, style = MaterialTheme.typography.titleSmall) }
                    )
                    if (fund.allowedPurpose.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        SanctuaryListRow(
                            title = tr("নির্ধারিত উদ্দেশ্য", "Allowed Purpose", "الغرض المسموح"),
                            subtitle = fund.allowedPurpose
                        )
                    }
                }
            }
        }
    }

    if (showAddFund) {
        AlertDialog(
            onDismissRequest = { showAddFund = false },
            title = { Text(tr("নতুন তহবিল", "New Fund", "صندوق جديد")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(tr("কোড (যেমন: RAM)", "Code (e.g. RAM)", "الرمز")) }, singleLine = true)
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(tr("তহবিলের নাম *", "Fund Name *", "اسم الصندوق *")) }, singleLine = true)
                    OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text(tr("ব্যবহারের উদ্দেশ্য", "Allowed Purpose", "الغرض")) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = restricted, onCheckedChange = { restricted = it })
                        Text(tr("সংরক্ষিত তহবিল (অন্য খাতে ব্যয় রোধ)", "Restricted fund (prevent cross-fund spend)", "صندوق مقيد"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createFund(code, nameBn, nameBn, restricted, purpose) {
                        showAddFund = false; code = ""; nameBn = ""; purpose = ""
                    }
                }) { Text(tr("সংরক্ষণ", "Save", "حفظ")) }
            },
            dismissButton = { TextButton(onClick = { showAddFund = false }) { Text(tr("বাতিল", "Cancel", "إلغاء")) } }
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

    var duesQuery by rememberSaveable { mutableStateOf("") }
    var duesFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, OPEN, PAID
    var showNewPlan by remember { mutableStateOf(false) }
    var showPlanPersonPicker by remember { mutableStateOf(false) }
    var planPersonId by remember { mutableStateOf("") }
    var planFundId by remember { mutableStateOf("") }
    var planAmountText by remember { mutableStateOf("500") }
    var waiveTarget by remember { mutableStateOf<ObligationSummaryRow?>(null) }
    var waiveReason by remember { mutableStateOf("") }

    val totalDue = remember(obligations) { obligations.sumOf { it.dueMinor } }
    val totalPaid = remember(obligations) { obligations.sumOf { it.paidMinor } }
    val openCount = remember(obligations) { obligations.count { it.remainingMinor > 0L && it.status != ObligationStatus.WAIVED } }

    val filteredObs = remember(obligations, duesQuery, duesFilter) {
        val q = duesQuery.trim().lowercase()
        obligations.filter { ob ->
            val matchQ = q.isEmpty() || ob.personNameBn.lowercase().contains(q)
            val isOpen = ob.remainingMinor > 0L && ob.status != ObligationStatus.WAIVED
            val matchF = when (duesFilter) {
                "OPEN" -> isOpen
                "PAID" -> !isOpen
                else -> true
            }
            matchQ && matchF
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!contribEnabled) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Block,
                    title = tr("মাসিক চাঁদা মডিউল বন্ধ রয়েছে", "Contributions Module Disabled", "وحدة الاشتراكات معطلة"),
                    subtitle = tr("সেটিংস থেকে মাসিক চাঁদা মডিউল চালু করে ব্যবহার করুন।", "Enable Monthly Contributions in Settings to manage dues.", "فعّل الاشتراكات من الإعدادات.")
                )
            }
            return@LazyColumn
        }

        // Period switcher + summary
        item(key = "dues_summary") {
            SanctuaryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("চাঁদার মাস", "Dues Month", "شهر الاشتراك"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, semantics.hairline)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.shiftSelectedPeriod(-1) }) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = tr("পূর্ববর্তী মাস", "Previous month"), modifier = Modifier.size(18.dp))
                            }
                            Text(vm.clock.formatYearMonthDisplay(selectedYm, lang, useBn), style = MaterialTheme.typography.labelMedium)
                            IconButton(onClick = { vm.shiftSelectedPeriod(1) }) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = tr("পরবর্তী মাস", "Next month"), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(tr("আদায়কৃত", "Collected", "المحصل"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                        Text(MoneyMath.formatMoney(totalPaid, currencyCode, lang, useBn), style = MaterialTheme.typography.titleLarge, color = semantics.income)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(tr("মোট নির্ধারিত", "Expected", "المتوقع"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                        Text(MoneyMath.formatMoney(totalDue, currencyCode, lang, useBn), style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (canManage) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                planPersonId = persons.firstOrNull()?.id ?: ""
                                planFundId = funds.firstOrNull()?.id ?: ""
                                showNewPlan = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                        ) { Text(tr("+ পরিকল্পনা", "+ Plan", "+ خطة")) }
                        OutlinedButton(
                            onClick = { vm.generateMonthlyObligations(selectedYm) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                        ) { Text(tr("মাস তৈরি করুন", "Generate Month", "إنشاء الشهر")) }
                    }
                }
            }
        }

        // Search & Filter
        item(key = "dues_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = duesQuery,
                    onValueChange = { duesQuery = it },
                    placeholder = { Text(tr("সদস্যের নাম খুঁজুন…", "Search member…", "ابحث عن عضو…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to tr("সব", "All", "الكل"),
                        "OPEN" to tr("বকেয়া (${MoneyMath.formatDigits(openCount.toString(), lang, useBn)})", "Open ($openCount)", "مستحق ($openCount)"),
                        "PAID" to tr("পরিশোধিত", "Paid", "مدفوع")
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = duesFilter == code,
                            onClick = { duesFilter = code },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }
        }

        if (filteredObs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = tr("এই মাসের কোনো চাঁদার তালিকা নেই", "No monthly obligations for this period", "لا توجد اشتراكات لهذا الشهر"),
                    subtitle = tr("সদস্যদের জন্য মাসিক চাঁদার পরিকল্পনা যুক্ত করে মাস তৈরি করুন।", "Create a monthly plan and generate the month's sheet.", "أنشئ خطة شهرية ثم أنشئ جدول الشهر.")
                )
            }
        } else {
            item(key = "dues_group") {
                SanctuaryGroupPanel {
                    filteredObs.forEachIndexed { idx, ob ->
                        val isOpen = ob.remainingMinor > 0L && ob.status != ObligationStatus.WAIVED
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(ob.personNameBn, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = tr("নির্ধারিত: ", "Due: ") + MoneyMath.formatMoney(ob.dueMinor, currencyCode, lang, useBn) +
                                        " • " + tr("পরিশোধিত: ", "Paid: ") + MoneyMath.formatMoney(ob.paidMinor, currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.mutedText
                                )
                            }
                            if (isOpen && canManage) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilledTonalButton(
                                        onClick = { onCollectFor(ob.personId) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text(tr("আদায়", "Collect", "تحصيل")) }
                                    IconButton(onClick = { waiveTarget = ob; waiveReason = "" }) {
                                        Icon(
                                            Icons.Outlined.EventNote,
                                            contentDescription = tr("মওকুফ করুন", "Waive", "إعفاء"),
                                            tint = semantics.mutedText
                                        )
                                    }
                                }
                            } else {
                                StatusPill(
                                    text = if (ob.status == ObligationStatus.WAIVED) tr("মওকুফ", "Waived", "معفى") else tr("পরিশোধিত", "Paid", "مدفوع"),
                                    tone = if (ob.status == ObligationStatus.WAIVED) StatusTone.NEUTRAL else StatusTone.POSITIVE
                                )
                            }
                        }
                        if (idx < filteredObs.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        }
                    }
                }
            }
        }
    }

    if (showNewPlan) {
        val selectedPerson = persons.firstOrNull { it.id == planPersonId }
        AlertDialog(
            onDismissRequest = { showNewPlan = false },
            title = { Text(tr("নতুন মাসিক চাঁদা পরিকল্পনা", "New Monthly Plan", "خطة اشتراك جديدة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (persons.isEmpty()) {
                        Text(tr("আগে সদস্য তালিকা থেকে সদস্য যোগ করুন।", "Add a person in People first.", "أضف عضواً أولاً."))
                    } else {
                        PickerTriggerField(
                            label = tr("সদস্য *", "Member *", "العضو *"),
                            value = selectedPerson?.let { localizedPersonName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                            placeholder = tr("সদস্য নির্বাচন করুন", "Select member", "اختر عضواً"),
                            onClick = { showPlanPersonPicker = true }
                        )
                        AmountInputField(
                            value = planAmountText,
                            onValueChange = { planAmountText = it },
                            label = tr("মাসিক নির্ধারিত পরিমাণ *", "Monthly Amount *", "المبلغ الشهري *"),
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
                        if (amt > 0L && mosque != null && funds.isNotEmpty()) {
                            vm.createContributionPlan(
                                personId = planPersonId,
                                fundId = planFundId.ifEmpty { funds.first().id },
                                amountMinor = amt,
                                startDate = vm.clock.todayIso(mosque!!.zoneId),
                                notes = ""
                            ) { showNewPlan = false }
                        }
                    }
                ) { Text(tr("সংরক্ষণ", "Save", "حفظ")) }
            },
            dismissButton = { TextButton(onClick = { showNewPlan = false }) { Text(tr("বাতিল", "Cancel", "إلغاء")) } }
        )
    }

    if (showPlanPersonPicker) {
        SearchablePickerSheet(
            title = tr("সদস্য নির্বাচন করুন", "Select Member", "اختر عضواً"),
            options = persons.map { p ->
                PickerOption(
                    id = p.id,
                    title = localizedPersonName(p.nameBn, p.nameEn, lang),
                    subtitle = listOf(p.phone, p.area).filter { it.isNotBlank() }.joinToString(" • ")
                )
            },
            selectedId = planPersonId,
            onSelect = { planPersonId = it; showPlanPersonPicker = false },
            onDismiss = { showPlanPersonPicker = false }
        )
    }

    waiveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { waiveTarget = null },
            title = { Text(tr("চাঁদা মওকুফ করুন", "Waive Monthly Due", "إعفاء الاشتراك")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.personNameBn, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = waiveReason,
                        onValueChange = { waiveReason = it },
                        label = { Text(tr("মওকুফের কারণ *", "Reason *", "السبب *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = waiveReason.trim().isNotEmpty(),
                    onClick = {
                        vm.waiveObligation(target.obligationId, waiveReason)
                        waiveTarget = null
                    }
                ) { Text(tr("মওকুফ নিশ্চিত", "Confirm Waiver", "تأكيد الإعفاء")) }
            },
            dismissButton = { TextButton(onClick = { waiveTarget = null }) { Text(tr("বাতিল", "Cancel", "إلغاء")) } }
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

    val cashLikeAccounts = remember(accountBalances) {
        accountBalances.filter {
            it.subtype == AccountSubtype.CASH || it.subtype == AccountSubtype.BANK || it.subtype == AccountSubtype.MOBILE_WALLET
        }
    }
    var selectedAccountId by rememberSaveable(cashLikeAccounts) {
        mutableStateOf(cashLikeAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.accountId ?: cashLikeAccounts.firstOrNull()?.accountId ?: "")
    }
    val selectedAccount = remember(cashLikeAccounts, selectedAccountId) {
        cashLikeAccounts.firstOrNull { it.accountId == selectedAccountId } ?: cashLikeAccounts.firstOrNull()
    }
    var showAccountPicker by remember { mutableStateOf(false) }
    var countedCashText by remember { mutableStateOf("") }
    var recNote by remember { mutableStateOf("") }
    var closePeriodTarget by remember { mutableStateOf<FiscalPeriodEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (session?.has(Permission.EXPORT_AGGREGATE_REPORTS) == true) {
            item(key = "export_card") {
                SanctuaryCard {
                    Text(tr("রিপোর্ট স্টুডিও (PDF / CSV)", "Report Studio (PDF & CSV)", "استوديو التقارير"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr(
                            "নির্দিষ্ট মাস, বছর বা কাস্টম তারিখের প্রারম্ভিক জের, আয়-ব্যয়, সমাপনী জের ও ট্রায়াল ব্যালেন্সসহ A4 পিডিএফ ও CSV তৈরি করুন।",
                            "Generate period-bounded A4 PDF statements and UTF-8 CSV exports.",
                            "إنشاء تقارير PDF وCSV للفترة المحددة."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryActionButton(
                        text = tr("রিপোর্ট স্টুডিও খুলুন", "Open Report Studio", "فتح استوديو التقارير"),
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = onOpenReportStudio,
                        testTag = "open_report_studio_btn"
                    )
                }
            }
        }

        if (selectedAccount != null && session?.has(Permission.RECONCILE_CASH) == true) {
            item(key = "reconcile_form") {
                SanctuaryCard {
                    Text(tr("হাতে নগদ / হিসাব মেলানো", "Physical Cash Reconciliation", "مطابقة النقد"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    PickerTriggerField(
                        label = tr("হিসাব নির্বাচন", "Account", "الحساب"),
                        value = localizedAccountName(selectedAccount.nameBn, selectedAccount.nameEn, lang),
                        placeholder = tr("হিসাব বেছে নিন", "Select account"),
                        onClick = { showAccountPicker = true }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("বইয়ের হিসাব অনুযায়ী জের: ", "Book balance: ") +
                            MoneyMath.formatMoney(selectedAccount.netBalanceMinor, currencyCode, lang, useBn),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    AmountInputField(
                        value = countedCashText,
                        onValueChange = { countedCashText = it },
                        label = tr("বাস্তবে গুনে পাওয়া পরিমাণ", "Physically Counted Amount", "المبلغ المعدود فعلياً"),
                        currencyCode = currencyCode
                    )
                    val parsedCounted = MoneyMath.parseToMinorOrNull(countedCashText, allowZero = true)
                    if (parsedCounted != null) {
                        val diff = parsedCounted - selectedAccount.netBalanceMinor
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
                        label = { Text(tr("মন্তব্য (ঐচ্ছিক)", "Note (Optional)", "ملاحظة")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    PrimaryActionButton(
                        text = tr("মেলানো নথিভুক্ত করুন", "Record Reconciliation", "حفظ المطابقة"),
                        enabled = parsedCounted != null,
                        onClick = {
                            val c = MoneyMath.parseToMinorOrNull(countedCashText, allowZero = true)
                            if (c != null && mosque != null) {
                                vm.reconcileCash(selectedAccount.accountId, c, vm.clock.todayIso(mosque!!.zoneId), recNote) {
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeading(title = tr("হিসাবকাল", "Fiscal Periods", "الفترات المالية"))
                    SanctuaryGroupPanel {
                        periods.forEachIndexed { idx, p ->
                            SanctuaryListRow(
                                title = p.label,
                                subtitle = "${p.startDate} → ${p.endDate} • ${fiscalPeriodStatusLabel(p.status, lang)}",
                                trailing = {
                                    if (p.status == "OPEN" && session?.has(Permission.CLOSE_PERIOD) == true) {
                                        OutlinedButton(
                                            onClick = { closePeriodTarget = p },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(tr("বন্ধ করুন", "Close", "إغلاق"))
                                        }
                                    } else {
                                        StatusPill(
                                            text = fiscalPeriodStatusLabel(p.status, lang),
                                            tone = if (p.status == "OPEN") StatusTone.POSITIVE else StatusTone.NEUTRAL
                                        )
                                    }
                                }
                            )
                            if (idx < periods.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            }
                        }
                    }
                }
            }
        }

        if (reconciliations.isNotEmpty()) {
            item(key = "rec_history") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeading(title = tr("পূর্ববর্তী মেলানো ইতিহাস", "Reconciliation History", "سجل المطابقات"))
                    SanctuaryGroupPanel {
                        reconciliations.forEachIndexed { idx, rec ->
                            SanctuaryListRow(
                                title = "${vm.clock.formatDateDisplay(rec.asOfDate, lang, useBn)} • ${rec.reviewerName}",
                                subtitle = tr("বই: ", "Book: ") + MoneyMath.formatMoney(rec.bookMinor, currencyCode, lang, useBn) +
                                    " • " + tr("হাতে: ", "Counted: ") + MoneyMath.formatMoney(rec.countedMinor, currencyCode, lang, useBn),
                                trailing = {
                                    Text(
                                        MoneyMath.formatMoney(rec.discrepancyMinor, currencyCode, lang, useBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (rec.discrepancyMinor == 0L) semantics.income else semantics.expense
                                    )
                                }
                            )
                            if (idx < reconciliations.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountPicker) {
        SearchablePickerSheet(
            title = tr("হিসাব নির্বাচন করুন", "Select Account", "اختر الحساب"),
            options = cashLikeAccounts.map { acc ->
                PickerOption(
                    id = acc.accountId,
                    title = localizedAccountName(acc.nameBn, acc.nameEn, lang),
                    trailing = MoneyMath.formatMoney(acc.netBalanceMinor, currencyCode, lang, useBn)
                )
            },
            selectedId = selectedAccountId,
            onSelect = { selectedAccountId = it; showAccountPicker = false },
            onDismiss = { showAccountPicker = false }
        )
    }

    closePeriodTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { closePeriodTarget = null },
            title = { Text(tr("হিসাবকাল বন্ধ করবেন?", "Close Fiscal Period?", "إغلاق الفترة المالية؟")) },
            text = {
                Text(
                    tr(
                        "'${p.label}' হিসাবকাল বন্ধ করলে এই তারিখের মধ্যে নতুন কোনো লেনদেন পোস্ট বা সংশোধন করা যাবে না।",
                        "Closing '${p.label}' locks its date range against new postings or edits.",
                        "إغلاق '${p.label}' سيمنع ترحيل أي قيود جديدة في هذه الفترة."
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                    onClick = {
                        vm.closeFiscalPeriod(p.id)
                        closePeriodTarget = null
                    }
                ) { Text(tr("বন্ধ নিশ্চিত করুন", "Confirm Close", "تأكيد الإغلاق")) }
            },
            dismissButton = {
                TextButton(onClick = { closePeriodTarget = null }) { Text(tr("বাতিল", "Cancel", "إلغاء")) }
            }
        )
    }
}
