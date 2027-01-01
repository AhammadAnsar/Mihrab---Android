package com.example.feature.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.ApprovalRecordEntity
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

/**
 * Full-screen Sanctuary 3.0 Transaction Detail & Lifecycle screen.
 * Replaces the cramped AlertDialog and supports viewing, approval review,
 * returned-entry edit & resubmit, PDF receipt sharing, and immutable reversal.
 */
@Composable
fun EntryDetailScreen(
    entryId: String,
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onShareReceiptPdf: (File) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val actor = session ?: return

    var entry by remember(entryId) { mutableStateOf<JournalEntryEntity?>(null) }
    var lines by remember(entryId) { mutableStateOf<List<JournalLineEntity>>(emptyList()) }
    var approvals by remember(entryId) { mutableStateOf<List<ApprovalRecordEntity>>(emptyList()) }
    var loaded by remember(entryId) { mutableStateOf(false) }
    var refreshKey by remember(entryId) { mutableIntStateOf(0) }

    var showAccountingLines by remember { mutableStateOf(false) }
    var showReverseDialog by remember { mutableStateOf(false) }
    var reverseReason by remember { mutableStateOf("") }
    var showReturnRejectDialog by remember { mutableStateOf(false) }
    var reviewReason by remember { mutableStateOf("") }

    // Returned-entry edit & resubmit mode
    var editMode by remember { mutableStateOf(false) }
    var editAmountText by remember { mutableStateOf("") }
    var editMemo by remember { mutableStateOf("") }
    var editRef by remember { mutableStateOf("") }
    var editDate by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (editMode) editMode = false else onBack()
    }

    LaunchedEffect(entryId, refreshKey) {
        val loadedEntry = vm.getEntryById(entryId)
        entry = loadedEntry
        if (loadedEntry != null) {
            lines = vm.getEntryLines(loadedEntry.id)
            approvals = vm.getEntryApprovals(loadedEntry.id)
            editAmountText = if (loadedEntry.totalAmountMinor % 100L == 0L) {
                (loadedEntry.totalAmountMinor / 100L).toString()
            } else {
                (loadedEntry.totalAmountMinor / 100.0).toString()
            }
            editMemo = loadedEntry.memo
            editRef = loadedEntry.referenceNo
            editDate = loadedEntry.localDate
        }
        loaded = true
    }

    val current = entry
    val canApprove = actor.has(Permission.APPROVE_FINANCE) && current?.status == JournalStatus.SUBMITTED
    val canReverse = actor.has(Permission.REVERSE_FINANCE) && current?.status == JournalStatus.POSTED && current.kind != JournalKind.REVERSAL
    val canExportReceipt = actor.has(Permission.EXPORT_DETAILED_REPORTS) && current?.status == JournalStatus.POSTED
    val canEditReturned = actor.has(Permission.DRAFT_FINANCE) &&
        current?.status == JournalStatus.RETURNED &&
        (current.createdByUserId == actor.userId || actor.role == RoleCode.OWNER_ADMIN)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = if (editMode) {
                    tr("সংশোধন ও পুনরায় দাখিল", "Edit & Resubmit", "تعديل وإعادة إرسال")
                } else {
                    tr("লেনদেনের বিবরণ", "Transaction Details", "تفاصيل المعاملة")
                },
                onBack = { if (editMode) editMode = false else onBack() }
            )
        },
        bottomBar = {
            if (current != null) {
                if (editMode) {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("সংশোধিত তথ্য দাখিল করুন", "Resubmit Entry", "إعادة الإرسال"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            onClick = {
                                val amt = MoneyMath.parseToMinorOrNull(editAmountText, allowZero = false)
                                val assetLine = lines.firstOrNull { l -> accounts.any { it.id == l.accountId && it.type == AccountType.ASSET } }
                                val counterLine = lines.firstOrNull { l -> l.id != assetLine?.id }
                                val primaryId = assetLine?.accountId ?: accounts.firstOrNull { it.type == AccountType.ASSET }?.id.orEmpty()
                                val counterId = counterLine?.accountId ?: accounts.firstOrNull { it.type == AccountType.EXPENSE }?.id.orEmpty()
                                val fundId = assetLine?.fundId ?: funds.firstOrNull()?.id.orEmpty()
                                if (amt == null) {
                                    editError = trStatic(lang, "সঠিক ধনাত্মক টাকার পরিমাণ লিখুন", "Enter a valid positive amount", "أدخل مبلغاً صحيحاً")
                                } else {
                                    vm.resubmitReturnedEntry(
                                        entryId = current.id,
                                        expectedVersion = current.version,
                                        amountMinor = amt,
                                        localDate = editDate,
                                        primaryAssetAccountId = primaryId,
                                        counterAccountId = counterId,
                                        fundId = fundId,
                                        paymentMethod = current.paymentMethod,
                                        memo = editMemo,
                                        referenceNo = editRef
                                    ) { res ->
                                        when (res) {
                                            is DomainResult.Success -> {
                                                editMode = false
                                                refreshKey++
                                            }
                                            is DomainResult.Failure -> editError = res.message(lang)
                                        }
                                    }
                                }
                            },
                            testTag = "entry_resubmit_save_btn"
                        )
                    }
                } else if (canApprove || canEditReturned || canExportReceipt || canReverse) {
                    StickyBottomActionBar {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canApprove) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { reviewReason = ""; showReturnRejectDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                                    ) {
                                        Text(tr("ফেরত / বাতিল", "Return / Reject", "إرجاع / رفض"))
                                    }
                                    PrimaryActionButton(
                                        text = tr("অনুমোদন", "Approve", "اعتماد"),
                                        loading = busy,
                                        icon = Icons.Outlined.Check,
                                        onClick = {
                                            vm.reviewEntry(current.id, current.version, approve = true) {
                                                refreshKey++
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "entry_detail_approve_btn"
                                    )
                                }
                            }
                            if (canEditReturned) {
                                PrimaryActionButton(
                                    text = tr("সংশোধন করে পুনরায় দাখিল করুন", "Edit & Resubmit", "تعديل وإعادة إرسال"),
                                    icon = Icons.Outlined.Edit,
                                    onClick = { editError = null; editMode = true },
                                    testTag = "entry_detail_edit_btn"
                                )
                            }
                            if (canExportReceipt || canReverse) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (canExportReceipt) {
                                        PrimaryActionButton(
                                            text = tr("রসিদ PDF", "Receipt PDF", "إيصال PDF"),
                                            icon = Icons.Outlined.PictureAsPdf,
                                            onClick = { vm.generateReceiptPdf(current) { file -> onShareReceiptPdf(file) } },
                                            modifier = Modifier.weight(1f),
                                            testTag = "entry_detail_receipt_btn"
                                        )
                                    }
                                    if (canReverse) {
                                        OutlinedButton(
                                            onClick = { reverseReason = ""; showReverseDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(if (canExportReceipt) 0.7f else 1f)
                                                .heightIn(min = 52.dp)
                                                .testTag("entry_detail_reverse_btn")
                                        ) {
                                            Text(tr("রিভার্স", "Reverse", "عكس القيد"), color = semantics.expense)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 640.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!loaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (current == null) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = tr("লেনদেনটি পাওয়া যায়নি", "Transaction not found", "المعاملة غير موجودة"),
                        subtitle = tr("এই রেকর্ড দেখার অনুমতি নাও থাকতে পারে অথবা এটি বিদ্যমান নেই।", "You may not have access to this record or it no longer exists.", "قد لا تملك صلاحية عرض هذا السجل.")
                    )
                }
            } else if (editMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InlineErrorBanner(editError)
                    SanctuaryCard {
                        AmountInputField(
                            value = editAmountText,
                            onValueChange = { editAmountText = it; editError = null },
                            label = tr("সংশোধিত টাকার পরিমাণ *", "Revised Amount *", "المبلغ المعدل *"),
                            currencyCode = current.currencyCode
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = editMemo,
                            onValueChange = { editMemo = it; editError = null },
                            label = { Text(tr("সংশোধিত বিবরণ *", "Revised Description *", "الوصف المعدل *")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editDate,
                                onValueChange = { editDate = it; editError = null },
                                label = { Text(tr("তারিখ (YYYY-MM-DD)", "Date", "التاريخ")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = editRef,
                                onValueChange = { editRef = it },
                                label = { Text(tr("রেফারেন্স / বিল নং", "Ref / Bill No.", "المرجع")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                val isExpense = current.kind == JournalKind.EXPENSE || current.kind == JournalKind.PAYROLL || current.kind == JournalKind.WELFARE_DISBURSEMENT
                val isTransfer = current.kind == JournalKind.TRANSFER || current.kind == JournalKind.OPENING
                val amountColor = when {
                    current.status == JournalStatus.REJECTED || current.status == JournalStatus.RETURNED -> semantics.mutedText
                    isTransfer -> MaterialTheme.colorScheme.onSurface
                    isExpense -> semantics.expense
                    else -> semantics.income
                }
                val statusTone = when (current.status) {
                    JournalStatus.POSTED -> StatusTone.POSITIVE
                    JournalStatus.SUBMITTED -> StatusTone.ATTENTION
                    JournalStatus.RETURNED, JournalStatus.REJECTED -> StatusTone.CRITICAL
                    else -> StatusTone.NEUTRAL
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .testTag("entry_detail_screen"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Summary Panel
                    SanctuaryCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = journalStatusLabel(current.status, lang),
                                tone = statusTone
                            )
                            if (!current.receiptNo.isNullOrBlank()) {
                                Text(
                                    text = current.receiptNo,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantics.mutedText
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = MoneyMath.formatMoney(current.totalAmountMinor, current.currencyCode, lang, useBn),
                            style = MaterialTheme.typography.displayMedium,
                            color = amountColor
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = current.memo,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Reviewer / Rejection Banner
                    if (!current.rejectionReason.isNullOrBlank()) {
                        Surface(
                            color = semantics.warningContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = semantics.warning)
                                Column {
                                    Text(
                                        text = tr("পর্যালোচনার নোট", "Reviewer Note", "ملاحظة المراجع"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = semantics.warning
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = current.rejectionReason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Structured Metadata Panel
                    SanctuaryGroupPanel {
                        DetailRow(tr("ধরন", "Type", "النوع"), journalKindLabel(current.kind, lang))
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        DetailRow(tr("তারিখ", "Date", "التاريخ"), vm.clock.formatDateDisplay(current.localDate, lang, useBn))
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        DetailRow(tr("মাধ্যম", "Payment Method", "طريقة الدفع"), paymentMethodLabel(current.paymentMethod, lang))
                        if (current.personDisplayName.isNotBlank()) {
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            DetailRow(tr("ব্যক্তি / দাতা", "Person / Donor", "الشخص"), current.personDisplayName)
                        }
                        if (current.referenceNo.isNotBlank()) {
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            DetailRow(tr("রেফারেন্স / বিল নং", "Reference", "المرجع"), current.referenceNo)
                        }
                    }

                    // Expandable Double-Entry Ledger Lines
                    SanctuaryGroupPanel {
                        SanctuaryListRow(
                            title = tr("ডেবিট / ক্রেডিট হিসাব বিবরণ", "Debit / Credit Accounting Lines", "تفاصيل المدين والدائن"),
                            subtitle = tr(
                                "${MoneyMath.formatDigits(lines.size.toString(), lang, useBn)} টি লাইন",
                                "${lines.size} balanced line(s)",
                                "${lines.size} سطور متوازنة"
                            ),
                            trailing = {
                                Icon(
                                    if (showAccountingLines) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = semantics.mutedText
                                )
                            },
                            onClick = { showAccountingLines = !showAccountingLines }
                        )
                        if (showAccountingLines && lines.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            lines.forEachIndexed { idx, l ->
                                val acc = accounts.firstOrNull { it.id == l.accountId }
                                val accName = if (acc != null) localizedAccountName(acc.nameBn, acc.nameEn, lang) else l.accountId.take(8)
                                val fund = funds.firstOrNull { it.id == l.fundId }
                                val fundLabel = fund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }
                                val sideText = if (l.debitMinor > 0L) {
                                    "Dr ${MoneyMath.formatMoney(l.debitMinor, current.currencyCode, lang, useBn)}"
                                } else {
                                    "Cr ${MoneyMath.formatMoney(l.creditMinor, current.currencyCode, lang, useBn)}"
                                }
                                SanctuaryListRow(
                                    title = accName,
                                    subtitle = fundLabel,
                                    trailing = {
                                        Text(
                                            text = sideText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (l.debitMinor > 0L) MaterialTheme.colorScheme.primary else semantics.mutedText
                                        )
                                    }
                                )
                                if (idx < lines.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                    }

                    // Approval / Audit Trail if present
                    if (approvals.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeading(title = tr("অনুমোদন ইতিহাস", "Approval History", "سجل الموافقات"))
                            SanctuaryGroupPanel {
                                approvals.forEachIndexed { idx, ap ->
                                    SanctuaryListRow(
                                        title = "${ap.actorName} • ${ap.action}",
                                        subtitle = ap.reason.ifBlank { null }
                                    )
                                    if (idx < approvals.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReverseDialog && current != null) {
        AlertDialog(
            onDismissRequest = { showReverseDialog = false },
            title = { Text(tr("লেনদেন রিভার্স করুন", "Reverse Posted Entry", "عكس القيد")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr(
                            "পোস্টকৃত লেনদেন মুছে ফেলা হয় না; এর বিপরীতে একটি সমান রিভার্সাল এন্ট্রি যোগ করা হয়।",
                            "Posted entries are never deleted; an equal opposing reversal entry will be posted.",
                            "لا تُحذف القيود المرحلة؛ سيتم ترحيل قيد عكسي مساوٍ."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    OutlinedTextField(
                        value = reverseReason,
                        onValueChange = { reverseReason = it },
                        label = { Text(tr("রিভার্সালের কারণ *", "Reversal Reason *", "سبب العكس *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reverseReason.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                    onClick = {
                        vm.reverseEntry(current.id, reverseReason) {
                            showReverseDialog = false
                            refreshKey++
                        }
                    }
                ) { Text(tr("রিভার্স নিশ্চিত করুন", "Confirm Reversal", "تأكيد العكس")) }
            },
            dismissButton = {
                TextButton(onClick = { showReverseDialog = false }) { Text(tr("বাতিল", "Cancel", "إلغاء")) }
            }
        )
    }

    if (showReturnRejectDialog && current != null) {
        AlertDialog(
            onDismissRequest = { showReturnRejectDialog = false },
            title = { Text(tr("ফেরত বা বাতিল করুন", "Return or Reject", "إرجاع أو رفض")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr(
                            "সংশোধনের জন্য ফেরত দিলে দাখিলকারী তথ্য ঠিক করে পুনরায় জমা দিতে পারবেন।",
                            "Returning for edit lets the submitter correct and resubmit.",
                            "الإرجاع للتعديل يسمح للمُرسل بالتصحيح وإعادة الإرسال."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    OutlinedTextField(
                        value = reviewReason,
                        onValueChange = { reviewReason = it },
                        label = { Text(tr("স্পষ্ট কারণ *", "Reason *", "السبب *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = reviewReason.trim().isNotEmpty(),
                        onClick = {
                            vm.reviewEntry(current.id, current.version, approve = false, returnForEdit = true, reason = reviewReason) {
                                showReturnRejectDialog = false
                                refreshKey++
                            }
                        }
                    ) { Text(tr("সংশোধনে ফেরত", "Return", "إرجاع")) }
                    Button(
                        enabled = reviewReason.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                        onClick = {
                            vm.reviewEntry(current.id, current.version, approve = false, returnForEdit = false, reason = reviewReason) {
                                showReturnRejectDialog = false
                                refreshKey++
                            }
                        }
                    ) { Text(tr("বাতিল", "Reject", "رفض")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showReturnRejectDialog = false }) { Text(tr("ফিরে যান", "Cancel", "إلغاء")) }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val semantics = LocalMihrabSemantics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = semantics.mutedText)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    }
}
