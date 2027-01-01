package com.example.feature.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.JournalEntryEntity
import com.example.core.designsystem.*
import com.example.core.domain.CashboxCountCommand
import com.example.core.domain.DomainResult
import com.example.core.domain.RecordTransactionCommand
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.io.File
import java.util.UUID

enum class AddActionKind {
    DONATION, EXPENSE, CONTRIBUTION, CASHBOX, TRANSFER, PERSON
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalAddBottomSheet(
    vm: MihrabViewModel,
    onDismiss: () -> Unit,
    onSelectAction: (AddActionKind) -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return
    fun modEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    val actions = buildList {
        if (actor.has(Permission.DRAFT_FINANCE)) {
            add(
                Triple(
                    AddActionKind.DONATION,
                    Triple(Icons.Outlined.VolunteerActivism, tr("অনুদান / আয়", "Donation / Income", "تبرع / دخل"), tr("নামসহ বা গোপন দান নথিভুক্ত করুন", "Named or anonymous donation receipt", "إيصال تبرع")),
                    "add_sheet_donation"
                )
            )
            add(
                Triple(
                    AddActionKind.EXPENSE,
                    Triple(Icons.Outlined.Payments, tr("ব্যয় / ভাউচার", "Expense / Voucher", "مصروف"), tr("বিদ্যুৎ, মেরামত বা পরিচালনা খরচ", "Utilities, maintenance, or operating spend", "مصاريف التشغيل والصيانة")),
                    "add_sheet_expense"
                )
            )
        }
        if (modEnabled(ModuleKey.CONTRIBUTIONS) && actor.has(Permission.MANAGE_CONTRIBUTIONS)) {
            add(
                Triple(
                    AddActionKind.CONTRIBUTION,
                    Triple(Icons.Outlined.ReceiptLong, tr("মাসিক চাঁদা আদায়", "Collect Monthly Dues", "تحصيل اشتراك شهري"), tr("সদস্যের বকেয়া মাস অনুযায়ী চাঁদা বরাদ্দ করুন", "Allocate payment across open months", "توزيع الدفعة على الأشهر المستحقة")),
                    "add_sheet_contribution"
                )
            )
        }
        if (modEnabled(ModuleKey.CASHBOX) && actor.has(Permission.COUNT_CASHBOX)) {
            add(
                Triple(
                    AddActionKind.CASHBOX,
                    Triple(Icons.Outlined.Inventory2, tr("দানবাক্স গণনা", "Donation Box Count", "عدّ صندوق التبرعات"), tr("নোট ও কয়েন অনুযায়ী দানবাক্স গণনা", "Denomination count with optional checker", "عدّ الفئات النقدية")),
                    "add_sheet_cashbox"
                )
            )
        }
        if (actor.has(Permission.DRAFT_FINANCE)) {
            add(
                Triple(
                    AddActionKind.TRANSFER,
                    Triple(Icons.Outlined.SwapHoriz, tr("হিসাব ট্রান্সফার", "Account Transfer", "تحويل بين الحسابات"), tr("নগদ, ব্যাংক ও মোবাইল ওয়ালেটের মধ্যে স্থানান্তর", "Move funds between cash, bank, and wallet", "نقل بين النقد والبنك")),
                    "add_sheet_transfer"
                )
            )
        }
        if (actor.has(Permission.MANAGE_PEOPLE)) {
            add(
                Triple(
                    AddActionKind.PERSON,
                    Triple(Icons.Outlined.PersonAdd, tr("নতুন সদস্য / দাতা", "Add Member / Donor", "إضافة عضو / متبرع"), tr("মসজিদ ডিরেক্টরিতে নতুন ব্যক্তি যোগ করুন", "Add a person to the mosque directory", "إضافة شخص لدليل المسجد")),
                    "add_sheet_person"
                )
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr("কী যোগ করবেন?", "What would you like to add?", "ماذا تريد أن تضيف؟"),
                style = MaterialTheme.typography.titleLarge
            )
            SanctuaryGroupPanel {
                actions.forEachIndexed { idx, (kind, meta, tag) ->
                    val (icon, title, subtitle) = meta
                    SanctuaryListRow(
                        title = title,
                        subtitle = subtitle,
                        leading = {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        showChevron = true,
                        onClick = { onSelectAction(kind) },
                        modifier = Modifier.testTag(tag)
                    )
                    if (idx < actions.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                    }
                }
            }
        }
    }
}

/**
 * Sanctuary 3.0 Purpose-First Transaction Editor with SearchablePickers,
 * collapsed optional metadata, sticky CTA above IME, explicit Review Step,
 * and Committed Confirmation Receipt Screen.
 */
@Composable
fun TransactionEditorScreen(
    kind: String, // DONATION / EXPENSE / TRANSFER
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onShareReceiptPdf: (File) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val fundBalances by vm.fundBalances.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val activeMosque = mosque ?: return
    val assetAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET } }
    val counterAccounts = remember(accounts, kind) {
        when (kind) {
            JournalKind.EXPENSE -> accounts.filter { it.type == AccountType.EXPENSE }
            JournalKind.TRANSFER -> accounts.filter { it.type == AccountType.ASSET }
            else -> accounts.filter { it.type == AccountType.INCOME }
        }
    }

    var operationId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedAssetId by rememberSaveable { mutableStateOf("") }
    var selectedCounterId by rememberSaveable { mutableStateOf("") }
    var selectedFundId by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(assetAccounts) {
        if (selectedAssetId.isBlank() || assetAccounts.none { it.id == selectedAssetId }) {
            assetAccounts.firstOrNull()?.id?.let { selectedAssetId = it }
        }
    }
    LaunchedEffect(counterAccounts, kind) {
        if (selectedCounterId.isBlank() || counterAccounts.none { it.id == selectedCounterId }) {
            val defaultId = if (kind == JournalKind.TRANSFER) {
                counterAccounts.getOrNull(1)?.id ?: counterAccounts.firstOrNull()?.id ?: ""
            } else {
                counterAccounts.firstOrNull()?.id ?: ""
            }
            if (defaultId.isNotBlank()) selectedCounterId = defaultId
        }
    }
    LaunchedEffect(funds) {
        if (selectedFundId.isBlank() || funds.none { it.id == selectedFundId }) {
            funds.firstOrNull()?.id?.let { selectedFundId = it }
        }
    }
    var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethodCode.CASH) }
    var selectedPersonId by rememberSaveable { mutableStateOf<String?>(null) }
    var memo by rememberSaveable { mutableStateOf("") }
    var referenceNo by rememberSaveable { mutableStateOf("") }
    var localDate by rememberSaveable { mutableStateOf(vm.clock.todayIso(activeMosque.zoneId)) }
    var showOptionalSection by rememberSaveable { mutableStateOf(false) }

    var reviewMode by rememberSaveable { mutableStateOf(false) }
    var committedEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Picker sheet controls
    var activePicker by remember { mutableStateOf<String?>(null) } // ASSET, COUNTER, FUND, PERSON

    val isDirty = amountText.isNotBlank() || memo.isNotBlank() || referenceNo.isNotBlank() || selectedPersonId != null

    fun handleBack() {
        when {
            committedEntry != null -> onSaved()
            reviewMode -> reviewMode = false
            isDirty -> showDiscardDialog = true
            else -> onBack()
        }
    }

    BackHandler(onBack = ::handleBack)

    val parsedAmount = remember(amountText) { MoneyMath.parseToMinorOrNull(amountText, allowZero = false) }
    val selectedFundBalance = remember(fundBalances, selectedFundId) {
        fundBalances.firstOrNull { it.fundId == selectedFundId }
    }
    val primaryAcc = accounts.firstOrNull { it.id == selectedAssetId }
    val counterAcc = accounts.firstOrNull { it.id == selectedCounterId }
    val fund = funds.firstOrNull { it.id == selectedFundId }
    val person = persons.firstOrNull { it.id == selectedPersonId }

    val screenTitle = when {
        committedEntry != null -> tr("লেনদেন সংরক্ষিত", "Transaction Saved", "تم الحفظ")
        reviewMode -> tr("চূড়ান্ত যাচাই", "Review & Confirm", "مراجعة وتأكيد")
        kind == JournalKind.EXPENSE -> tr("ব্যয় / ভাউচার", "Record Expense", "تسجيل مصروف")
        kind == JournalKind.TRANSFER -> tr("হিসাব ট্রান্সফার", "Account Transfer", "تحويل حساب")
        else -> tr("অনুদান / আয়", "Record Donation", "تسجيل تبرع")
    }

    val willRequireApproval = activeMosque.makerCheckerEnabled &&
        kind == JournalKind.EXPENSE &&
        (parsedAmount ?: 0L) >= activeMosque.approvalThresholdMinor

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MihrabSubTopBar(title = screenTitle, onBack = ::handleBack) },
        bottomBar = {
            if (committedEntry == null) {
                StickyBottomActionBar {
                    if (!reviewMode) {
                        PrimaryActionButton(
                            text = tr("বিবরণ যাচাই করুন", "Review Entry", "مراجعة القيد"),
                            icon = Icons.Outlined.Visibility,
                            enabled = selectedAssetId.isNotBlank() && selectedCounterId.isNotBlank() && selectedFundId.isNotBlank(),
                            onClick = {
                                when {
                                    parsedAmount == null -> errorMsg = trStatic(lang, "সঠিক ধনাত্মক টাকার পরিমাণ লিখুন", "Enter a valid positive amount", "أدخل مبلغاً صحيحاً")
                                    memo.trim().isEmpty() -> errorMsg = trStatic(lang, "বিবরণ লিখুন", "Please enter a description", "أدخل الوصف")
                                    kind == JournalKind.TRANSFER && selectedAssetId == selectedCounterId ->
                                        errorMsg = trStatic(lang, "উৎস ও গন্তব্য হিসাব ভিন্ন হতে হবে", "Source and destination accounts must differ", "يجب اختلاف الحسابين")
                                    else -> { errorMsg = null; reviewMode = true }
                                }
                            },
                            testTag = "tx_review_button"
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { reviewMode = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) { Text(tr("সংশোধন", "Edit", "تعديل")) }
                            PrimaryActionButton(
                                text = if (willRequireApproval) tr("অনুমোদনের জন্য দাখিল", "Submit for Approval", "إرسال للموافقة")
                                else tr("নিশ্চিত করে সংরক্ষণ", "Confirm & Save", "تأكيد وحفظ"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                onClick = {
                                    vm.recordTransaction(
                                        RecordTransactionCommand(
                                            kind = kind,
                                            amountMinor = parsedAmount ?: 0L,
                                            localDate = localDate,
                                            primaryAssetAccountId = selectedAssetId,
                                            counterAccountId = selectedCounterId,
                                            fundId = selectedFundId,
                                            paymentMethod = selectedMethod,
                                            personId = selectedPersonId,
                                            personDisplayName = person?.nameBn.orEmpty(),
                                            memo = memo,
                                            referenceNo = referenceNo,
                                            operationId = operationId
                                        )
                                    ) { res ->
                                        when (res) {
                                            is DomainResult.Success -> committedEntry = res.data
                                            is DomainResult.Failure -> errorMsg = res.message(lang)
                                        }
                                    }
                                },
                                testTag = "tx_confirm_save_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 620.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val saved = committedEntry
            if (saved != null) {
                // Committed Confirmation Receipt Screen
                val canReceipt = session?.has(Permission.EXPORT_DETAILED_REPORTS) == true && saved.status == JournalStatus.POSTED
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                        .testTag("tx_committed_screen"),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(8.dp))
                    Icon(
                        imageVector = if (saved.status == JournalStatus.POSTED) Icons.Outlined.CheckCircle else Icons.Outlined.HourglassEmpty,
                        contentDescription = null,
                        tint = if (saved.status == JournalStatus.POSTED) semantics.income else semantics.warning,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = if (saved.status == JournalStatus.POSTED) {
                            tr("লেনদেন সফলভাবে সংরক্ষিত হয়েছে", "Transaction Posted", "تم ترحيل المعاملة")
                        } else {
                            tr("অনুমোদনের জন্য দাখিল করা হয়েছে", "Submitted for Approval", "تم الإرسال للموافقة")
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = MoneyMath.formatMoney(saved.totalAmountMinor, saved.currencyCode, lang, useBn),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    SanctuaryGroupPanel {
                        if (!saved.receiptNo.isNullOrBlank()) {
                            ReviewLine(tr("রসিদ নং", "Receipt No.", "رقم الإيصال"), saved.receiptNo)
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        }
                        ReviewLine(tr("অবস্থা", "Status", "الحالة"), journalStatusLabel(saved.status, lang))
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        ReviewLine(tr("বিবরণ", "Memo", "الوصف"), saved.memo)
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        ReviewLine(tr("তারিখ", "Date", "التاريخ"), vm.clock.formatDateDisplay(saved.localDate, lang, useBn))
                    }

                    if (canReceipt) {
                        OutlinedButton(
                            onClick = { vm.generateReceiptPdf(saved) { file -> onShareReceiptPdf(file) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("tx_receipt_pdf_button")
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(tr("রসিদ PDF দেখুন / শেয়ার করুন", "View / Share Receipt PDF", "عرض إيصال PDF"))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                operationId = UUID.randomUUID().toString()
                                amountText = ""
                                memo = ""
                                referenceNo = ""
                                selectedPersonId = null
                                reviewMode = false
                                committedEntry = null
                                errorMsg = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("tx_add_another_button")
                        ) {
                            Text(tr("আরেকটি যোগ করুন", "Add Another", "إضافة أخرى"))
                        }
                        PrimaryActionButton(
                            text = tr("শেষ করুন", "Done", "تم"),
                            onClick = onSaved,
                            modifier = Modifier.weight(1f),
                            testTag = "tx_done_button"
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InlineErrorBanner(errorMsg)

                    if (!reviewMode) {
                        // Primary Amount & Purpose Card
                        SanctuaryCard {
                            AmountInputField(
                                value = amountText,
                                onValueChange = { amountText = it; errorMsg = null },
                                label = tr("টাকার পরিমাণ *", "Amount *", "المبلغ *"),
                                currencyCode = activeMosque.currencyCode,
                                modifier = Modifier.testTag("tx_amount_input")
                            )
                            if (parsedAmount != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = MoneyMath.formatMoney(parsedAmount, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = memo,
                                onValueChange = { memo = it; errorMsg = null },
                                label = { Text(tr("বিবরণ / উদ্দেশ্য *", "Description / Purpose *", "الوصف / الغرض *")) },
                                placeholder = {
                                    Text(
                                        when (kind) {
                                            JournalKind.EXPENSE -> tr("যেমন: মসজিদের বিদ্যুৎ বিল", "e.g. Monthly Electricity Bill", "مثال: فاتورة الكهرباء")
                                            JournalKind.TRANSFER -> tr("যেমন: নগদ থেকে ব্যাংকে জমা", "e.g. Cash deposit to bank", "مثال: إيداع نقدي في البنك")
                                            else -> tr("যেমন: মসজিদ উন্নয়নে দান", "e.g. Mosque general donation", "مثال: تبرع عام للمسجد")
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("tx_memo_input")
                            )
                        }

                        // Accounts, Fund & Method
                        SanctuaryCard {
                            PickerTriggerField(
                                label = when (kind) {
                                    JournalKind.TRANSFER -> tr("উৎস হিসাব (কোথা থেকে)", "From Account", "من حساب")
                                    JournalKind.EXPENSE -> tr("কোন হিসাব থেকে পরিশোধ", "Paid From", "الدفع من")
                                    else -> tr("কোন হিসাবে জমা হবে", "Received Into", "الإيداع في")
                                },
                                value = primaryAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                placeholder = tr("হিসাব নির্বাচন করুন", "Select account"),
                                onClick = { activePicker = "ASSET" }
                            )
                            Spacer(Modifier.height(10.dp))
                            PickerTriggerField(
                                label = when (kind) {
                                    JournalKind.TRANSFER -> tr("গন্তব্য হিসাব (কোথায় যাবে)", "To Account", "إلى حساب")
                                    JournalKind.EXPENSE -> tr("ব্যয়ের খাত", "Expense Category", "فئة المصروف")
                                    else -> tr("আয়ের খাত", "Income Category", "فئة الدخل")
                                },
                                value = counterAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                placeholder = tr("খাত নির্বাচন করুন", "Select category"),
                                onClick = { activePicker = "COUNTER" }
                            )
                            Spacer(Modifier.height(10.dp))
                            PickerTriggerField(
                                label = tr("তহবিল", "Fund", "الصندوق"),
                                value = fund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                placeholder = tr("তহবিল নির্বাচন করুন", "Select fund"),
                                onClick = { activePicker = "FUND" }
                            )
                            if (selectedFundBalance != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tr("বর্তমান তহবিল স্থিতি: ", "Current fund balance: ") +
                                        MoneyMath.formatMoney(selectedFundBalance.netResourceMinor, activeMosque.currencyCode, lang, useBn) +
                                        if (selectedFundBalance.restricted) tr(" (সংরক্ষিত)", " (Restricted)") else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedFundBalance.restricted) semantics.warning else semantics.mutedText
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(tr("মাধ্যম", "Payment Method", "طريقة الدفع"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    PaymentMethodCode.CASH,
                                    PaymentMethodCode.BANK,
                                    PaymentMethodCode.BKASH,
                                    PaymentMethodCode.NAGAD,
                                    PaymentMethodCode.ROCKET
                                ).forEach { m ->
                                    FilterChip(
                                        selected = selectedMethod == m,
                                        onClick = { selectedMethod = m },
                                        label = { Text(paymentMethodLabel(m, lang)) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }

                        // Collapsible Optional Details (Date, Reference, Donor/Person)
                        SanctuaryGroupPanel {
                            SanctuaryListRow(
                                title = tr("অতিরিক্ত তথ্য (ঐচ্ছিক)", "Optional Details", "تفاصيل إضافية (اختياري)"),
                                subtitle = buildList {
                                    add(vm.clock.formatDateDisplay(localDate, lang, useBn))
                                    if (person != null) add(localizedPersonName(person.nameBn, person.nameEn, lang))
                                    if (referenceNo.isNotBlank()) add("#$referenceNo")
                                }.joinToString(" • "),
                                trailing = {
                                    Icon(
                                        if (showOptionalSection) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = semantics.mutedText
                                    )
                                },
                                onClick = { showOptionalSection = !showOptionalSection }
                            )
                            if (showOptionalSection) {
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (kind != JournalKind.TRANSFER) {
                                        PickerTriggerField(
                                            label = if (kind == JournalKind.DONATION) tr("দাতা (খালি থাকলে গোপন দান)", "Donor (Blank for Anonymous)", "المتبرع")
                                            else tr("সংশ্লিষ্ট ব্যক্তি", "Related Person", "الشخص المعني"),
                                            value = person?.let { localizedPersonName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                            placeholder = tr("নামহীন / গোপন", "Anonymous / None", "مجهول / لا أحد"),
                                            onClick = { activePicker = "PERSON" }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = localDate,
                                            onValueChange = { localDate = it },
                                            label = { Text(tr("তারিখ (YYYY-MM-DD)", "Date", "التاريخ")) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = referenceNo,
                                            onValueChange = { referenceNo = it },
                                            label = { Text(tr("রেফারেন্স / বিল নং", "Ref / Bill No.", "المرجع")) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Explicit Review Summary Step
                        SanctuaryCard {
                            Text(
                                MoneyMath.formatMoney(parsedAmount ?: 0L, activeMosque.currencyCode, lang, useBn),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(memo, style = MaterialTheme.typography.titleMedium)
                            if (willRequireApproval) {
                                Spacer(Modifier.height(10.dp))
                                StatusPill(
                                    text = tr("অনুমোদন সীমার বেশি — অনুমোদনের অপেক্ষায় জমা হবে", "Above threshold — submits for approval", "سيتم إرساله للموافقة"),
                                    tone = StatusTone.ATTENTION,
                                    icon = Icons.Outlined.HourglassEmpty
                                )
                            }
                        }

                        SanctuaryGroupPanel {
                            ReviewLine(tr("ধরন", "Type", "النوع"), journalKindLabel(kind, lang))
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            ReviewLine(
                                tr("হিসাব", "Accounts", "الحسابات"),
                                "${primaryAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty()} ↔ ${counterAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty()}"
                            )
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            ReviewLine(tr("তহবিল", "Fund", "الصندوق"), fund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty())
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            ReviewLine(tr("মাধ্যম", "Method", "الطريقة"), paymentMethodLabel(selectedMethod, lang))
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            ReviewLine(tr("তারিখ", "Date", "التاريخ"), vm.clock.formatDateDisplay(localDate, lang, useBn))
                            if (person != null) {
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                ReviewLine(tr("ব্যক্তি", "Person", "الشخص"), localizedPersonName(person.nameBn, person.nameEn, lang))
                            }
                            if (referenceNo.isNotBlank()) {
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                ReviewLine(tr("রেফারেন্স", "Reference", "المرجع"), referenceNo)
                            }
                        }
                    }
                }
            }
        }
    }

    // Searchable Picker Sheets
    when (activePicker) {
        "ASSET" -> SearchablePickerSheet(
            title = tr("হিসাব নির্বাচন করুন", "Select Account", "اختر الحساب"),
            options = assetAccounts.map { PickerOption(it.id, localizedAccountName(it.nameBn, it.nameEn, lang), it.code) },
            selectedId = selectedAssetId,
            onSelect = { selectedAssetId = it; activePicker = null },
            onDismiss = { activePicker = null }
        )
        "COUNTER" -> SearchablePickerSheet(
            title = tr("খাত নির্বাচন করুন", "Select Category", "اختر الفئة"),
            options = counterAccounts.map { PickerOption(it.id, localizedAccountName(it.nameBn, it.nameEn, lang), it.code) },
            selectedId = selectedCounterId,
            onSelect = { selectedCounterId = it; activePicker = null },
            onDismiss = { activePicker = null }
        )
        "FUND" -> SearchablePickerSheet(
            title = tr("তহবিল নির্বাচন করুন", "Select Fund", "اختر الصندوق"),
            options = funds.map { f ->
                val bal = fundBalances.firstOrNull { it.fundId == f.id }?.netResourceMinor ?: 0L
                PickerOption(
                    id = f.id,
                    title = localizedFundName(f.nameBn, f.nameEn, lang),
                    subtitle = if (f.restricted) tr("সংরক্ষিত", "Restricted", "مقيد") else tr("সাধারণ", "General", "عام"),
                    trailing = MoneyMath.formatMoney(bal, activeMosque.currencyCode, lang, useBn)
                )
            },
            selectedId = selectedFundId,
            onSelect = { selectedFundId = it; activePicker = null },
            onDismiss = { activePicker = null }
        )
        "PERSON" -> SearchablePickerSheet(
            title = tr("দাতা / ব্যক্তি নির্বাচন", "Select Person / Donor", "اختر الشخص"),
            options = listOf(PickerOption("", tr("নামহীন / গোপন", "Anonymous / None", "مجهول"))) +
                persons.map { p ->
                    PickerOption(
                        id = p.id,
                        title = localizedPersonName(p.nameBn, p.nameEn, lang),
                        subtitle = listOf(p.phone, p.area).filter { it.isNotBlank() }.joinToString(" • ")
                    )
                },
            selectedId = selectedPersonId.orEmpty(),
            onSelect = { selectedPersonId = it.ifBlank { null }; activePicker = null },
            onDismiss = { activePicker = null }
        )
    }

    if (showDiscardDialog) {
        UnsavedChangesDialog(
            onStay = { showDiscardDialog = false },
            onDiscard = { showDiscardDialog = false; onBack() }
        )
    }
}

@Composable
private fun ReviewLine(label: String, value: String) {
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

/**
 * Sanctuary 3.0 Donation Box Denomination Counter supporting BOTH steppers and direct numeric input,
 * plus live past cashbox collection history.
 */
@Composable
fun CashboxCounterScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val history by vm.cashboxCollections.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val activeMosque = mosque ?: return

    val cashAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET } }
    val operationId = rememberSaveable { UUID.randomUUID().toString() }
    var boxName by rememberSaveable { mutableStateOf("মূল দানবাক্স") }
    var eventLabel by rememberSaveable { mutableStateOf("জুমা সংগ্রহ") }
    var collectionDate by rememberSaveable { mutableStateOf(vm.clock.todayIso(activeMosque.zoneId)) }
    var countedBy by rememberSaveable { mutableStateOf(session?.displayName ?: "") }
    var checkedBy by rememberSaveable { mutableStateOf("") }
    var discrepancyNote by rememberSaveable { mutableStateOf("") }
    var destAccountId by rememberSaveable(cashAccounts) { mutableStateOf(cashAccounts.firstOrNull()?.id ?: "") }
    var fundId by rememberSaveable(funds) { mutableStateOf(funds.firstOrNull()?.id ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val counts = remember { mutableStateMapOf<Long, Int>().apply { BdtDenominations.notesMinor.forEach { put(it, 0) } } }
    val grandTotalMinor by remember {
        derivedStateOf {
            var sum = 0L
            counts.forEach { (denom, qty) -> if (qty > 0) sum += denom * qty }
            sum
        }
    }

    fun handleBack() {
        if (grandTotalMinor > 0L) showDiscardDialog = true else onBack()
    }
    BackHandler(onBack = ::handleBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MihrabSubTopBar(title = tr("দানবাক্স গণনা", "Donation Box Count", "عدّ صندوق التبرعات"), onBack = ::handleBack) },
        bottomBar = {
            StickyBottomActionBar {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("মোট গণনাকৃত", "Grand Total", "الإجمالي"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                        Text(
                            text = MoneyMath.formatMoney(grandTotalMinor, activeMosque.currencyCode, lang, useBn),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    PrimaryActionButton(
                        text = tr("দানবাক্স গণনা সংরক্ষণ করুন", "Save Cashbox Collection", "حفظ العدّ"),
                        icon = Icons.Outlined.Check,
                        loading = busy,
                        enabled = grandTotalMinor > 0L,
                        onClick = {
                            vm.recordCashbox(
                                CashboxCountCommand(
                                    boxName = boxName,
                                    collectionDate = collectionDate,
                                    eventLabel = eventLabel,
                                    denominationsCount = counts.toMap(),
                                    destinationAssetAccountId = destAccountId,
                                    fundId = fundId,
                                    countedByName = countedBy,
                                    checkedByName = checkedBy,
                                    discrepancyNote = discrepancyNote,
                                    operationId = operationId
                                )
                            ) { res ->
                                when (res) {
                                    is DomainResult.Success -> onSaved()
                                    is DomainResult.Failure -> errorMsg = res.message(lang)
                                }
                            }
                        },
                        testTag = "cashbox_save_button"
                    )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InlineErrorBanner(errorMsg)

                SanctuaryCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = boxName,
                            onValueChange = { boxName = it },
                            label = { Text(tr("বাক্সের নাম", "Box Name", "اسم الصندوق")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eventLabel,
                            onValueChange = { eventLabel = it },
                            label = { Text(tr("উপলক্ষ", "Event", "المناسبة")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = countedBy,
                            onValueChange = { countedBy = it },
                            label = { Text(tr("গণনাকারী", "Counted By", "العادّ")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = checkedBy,
                            onValueChange = { checkedBy = it },
                            label = { Text(tr("২য় যাচাইকারী", "2nd Checker", "المراجع")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Flat Denomination Table with steppers + direct numeric entry
                SanctuaryGroupPanel {
                    BdtDenominations.notesMinor.forEachIndexed { idx, denom ->
                        val qty = counts[denom] ?: 0
                        val subtotal = denom * qty
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = MoneyMath.formatMoney(denom, activeMosque.currencyCode, lang, useBn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(74.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (qty > 0) counts[denom] = qty - 1 },
                                    modifier = Modifier.testTag("cashbox_dec_$denom")
                                ) {
                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = tr("কমান", "Decrease"))
                                }
                                OutlinedTextField(
                                    value = if (qty == 0) "" else qty.toString(),
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(5)
                                        counts[denom] = digits.toIntOrNull() ?: 0
                                    },
                                    placeholder = { Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.titleSmall.copy(textAlign = TextAlign.Center),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.width(68.dp)
                                )
                                IconButton(
                                    onClick = { counts[denom] = qty + 1 },
                                    modifier = Modifier.testTag("cashbox_inc_$denom")
                                ) {
                                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = tr("বাড়ান", "Increase"))
                                }
                            }
                            Text(
                                text = MoneyMath.formatMoney(subtotal, activeMosque.currencyCode, lang, useBn),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (subtotal > 0L) semantics.income else semantics.mutedText,
                                modifier = Modifier.widthIn(min = 68.dp),
                                textAlign = TextAlign.End
                            )
                        }
                        if (idx < BdtDenominations.notesMinor.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        }
                    }
                }

                SanctuaryCard {
                    OutlinedTextField(
                        value = discrepancyNote,
                        onValueChange = { discrepancyNote = it },
                        label = { Text(tr("মন্তব্য / নোট (ঐচ্ছিক)", "Notes (Optional)", "ملاحظات")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (history.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("সাম্প্রতিক দানবাক্স সংগ্রহ", "Recent Cashbox Collections", "سجل الصندوق"))
                        SanctuaryGroupPanel {
                            val recent = history.take(6)
                            recent.forEachIndexed { idx, item ->
                                SanctuaryListRow(
                                    title = "${item.boxName} • ${item.eventLabel}",
                                    subtitle = "${vm.clock.formatDateDisplay(item.collectionDate, lang, useBn)} • ${item.countedByName}",
                                    trailing = {
                                        Text(
                                            MoneyMath.formatMoney(item.totalMinor, activeMosque.currencyCode, lang, useBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = semantics.income
                                        )
                                    }
                                )
                                if (idx < recent.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        UnsavedChangesDialog(
            onStay = { showDiscardDialog = false },
            onDiscard = { showDiscardDialog = false; onBack() }
        )
    }
}

/**
 * Sanctuary 3.0 Monthly Contribution Collector with SearchablePickerSheet for Member/Account
 * and explicit open-month allocation.
 */
@Composable
fun ContributionCollectorScreen(
    vm: MihrabViewModel,
    initialPersonId: String? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val activeMosque = mosque ?: return

    val assetAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET } }
    val operationId = rememberSaveable { UUID.randomUUID().toString() }
    var selectedPersonId by rememberSaveable(persons) {
        mutableStateOf(initialPersonId ?: persons.firstOrNull()?.id ?: "")
    }
    var selectedAssetId by rememberSaveable(assetAccounts) { mutableStateOf(assetAccounts.firstOrNull()?.id ?: "") }
    var selectedFundId by rememberSaveable(funds) { mutableStateOf(funds.firstOrNull()?.id ?: "") }
    var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethodCode.CASH) }
    var paymentText by rememberSaveable { mutableStateOf("") }
    var memo by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var activePicker by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    fun handleBack() {
        if (paymentText.isNotBlank()) showDiscardDialog = true else onBack()
    }
    BackHandler(onBack = ::handleBack)

    val personObligations by remember(selectedPersonId) {
        if (selectedPersonId.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList())
        else vm.getPersonObligations(selectedPersonId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val openObs = remember(personObligations) {
        personObligations.filter { it.remainingMinor > 0L && it.status != ObligationStatus.WAIVED }
    }

    val allocationMap = remember(selectedPersonId, openObs) {
        mutableStateMapOf<String, Boolean>().apply {
            openObs.forEach { put(it.obligationId, true) }
        }
    }

    val paymentMinor = remember(paymentText) { MoneyMath.parseToMinorOrNull(paymentText, allowZero = false) ?: 0L }
    val computedAllocations = remember(paymentMinor, openObs, allocationMap.toMap()) {
        var remainingToDistribute = paymentMinor
        val result = linkedMapOf<String, Long>()
        for (ob in openObs) {
            if (allocationMap[ob.obligationId] == true && remainingToDistribute > 0L) {
                val alloc = minOf(ob.remainingMinor, remainingToDistribute)
                if (alloc > 0L) {
                    result[ob.obligationId] = alloc
                    remainingToDistribute -= alloc
                }
            }
        }
        result to remainingToDistribute
    }

    val selectedPerson = persons.firstOrNull { it.id == selectedPersonId }
    val selectedAsset = assetAccounts.firstOrNull { it.id == selectedAssetId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MihrabSubTopBar(title = tr("মাসিক চাঁদা আদায়", "Collect Contribution", "تحصيل الاشتراك"), onBack = ::handleBack) },
        bottomBar = {
            if (persons.isNotEmpty()) {
                StickyBottomActionBar {
                    PrimaryActionButton(
                        text = tr("চাঁদা সংরক্ষণ ও রসিদ তৈরি করুন", "Post Contribution & Receipt", "حفظ الاشتراك والإيصال"),
                        loading = busy,
                        icon = Icons.Outlined.Check,
                        onClick = {
                            if (paymentMinor <= 0L) {
                                errorMsg = trStatic(lang, "সঠিক টাকার পরিমাণ লিখুন", "Enter a valid amount", "أدخل مبلغاً صحيحاً")
                            } else {
                                vm.collectContribution(
                                    personId = selectedPersonId,
                                    assetAccountId = selectedAssetId,
                                    fundId = selectedFundId,
                                    paymentMethod = selectedMethod,
                                    totalPaymentMinor = paymentMinor,
                                    allocations = computedAllocations.first,
                                    localDate = vm.clock.todayIso(activeMosque.zoneId),
                                    memo = memo,
                                    operationId = operationId
                                ) { res ->
                                    when (res) {
                                        is DomainResult.Success -> onSaved()
                                        is DomainResult.Failure -> errorMsg = res.message(lang)
                                    }
                                }
                            }
                        },
                        testTag = "contrib_confirm_button"
                    )
                }
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 620.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                InlineErrorBanner(errorMsg)

                if (persons.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = tr("কোনো সদস্য যুক্ত নেই", "No members found", "لا يوجد أعضاء"),
                        subtitle = tr("আগে সদস্য তালিকা থেকে সদস্য ও মাসিক চাঁদার পরিকল্পনা যুক্ত করুন।", "Add a member and monthly contribution plan first.", "أضف عضواً وخطة اشتراك أولاً.")
                    )
                } else {
                    SanctuaryCard {
                        PickerTriggerField(
                            label = tr("সদস্য *", "Member *", "العضو *"),
                            value = selectedPerson?.let { localizedPersonName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                            placeholder = tr("সদস্য নির্বাচন করুন", "Select member"),
                            onClick = { activePicker = "PERSON" }
                        )
                        Spacer(Modifier.height(12.dp))
                        AmountInputField(
                            value = paymentText,
                            onValueChange = { paymentText = it; errorMsg = null },
                            label = tr("প্রাপ্ত টাকার পরিমাণ *", "Payment Received *", "المبلغ المستلم *"),
                            currencyCode = activeMosque.currencyCode,
                            modifier = Modifier.testTag("contrib_amount_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        PickerTriggerField(
                            label = tr("জমা হিসাব", "Deposit Account", "حساب الإيداع"),
                            value = selectedAsset?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                            placeholder = tr("হিসাব নির্বাচন করুন", "Select account"),
                            onClick = { activePicker = "ASSET" }
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = memo,
                            onValueChange = { memo = it },
                            label = { Text(tr("মন্তব্য (ঐচ্ছিক)", "Note (Optional)", "ملاحظة")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("বকেয়া মাস অনুযায়ী বরাদ্দ", "Allocation Across Open Months", "توزيع على الأشهر المستحقة"))
                        SanctuaryGroupPanel {
                            if (openObs.isEmpty()) {
                                SanctuaryListRow(
                                    title = tr("কোনো বকেয়া মাস নেই", "No open monthly dues", "لا توجد مستحقات"),
                                    subtitle = tr("প্রাপ্ত টাকা অগ্রিম চাঁদা হিসেবে জমা হবে।", "Payment will be recorded as advance contribution.", "سيُسجل المبلغ كاشتراك مقدم.")
                                )
                            } else {
                                openObs.forEachIndexed { idx, ob ->
                                    val checked = allocationMap[ob.obligationId] ?: false
                                    val allocAmt = computedAllocations.first[ob.obligationId] ?: 0L
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { allocationMap[ob.obligationId] = !checked }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { allocationMap[ob.obligationId] = it }
                                            )
                                            Column {
                                                Text(vm.clock.formatYearMonthDisplay(ob.periodYm, lang, useBn), style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    tr("বাকি: ", "Remaining: ") + MoneyMath.formatMoney(ob.remainingMinor, activeMosque.currencyCode, lang, useBn),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = semantics.mutedText
                                                )
                                            }
                                        }
                                        Text(
                                            text = MoneyMath.formatMoney(allocAmt, activeMosque.currencyCode, lang, useBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (allocAmt > 0L) semantics.income else semantics.mutedText
                                        )
                                    }
                                    if (idx < openObs.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    }
                                }
                                if (computedAllocations.second > 0L) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    SanctuaryListRow(
                                        title = tr("অগ্রিম / অবরাদ্দকৃত স্থিতি", "Advance / Unallocated", "رصيد مقدم"),
                                        trailing = {
                                            Text(
                                                MoneyMath.formatMoney(computedAllocations.second, activeMosque.currencyCode, lang, useBn),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = semantics.warning
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (activePicker) {
        "PERSON" -> SearchablePickerSheet(
            title = tr("সদস্য নির্বাচন করুন", "Select Member", "اختر العضو"),
            options = persons.map { p ->
                PickerOption(
                    id = p.id,
                    title = localizedPersonName(p.nameBn, p.nameEn, lang),
                    subtitle = listOf(p.phone, p.area).filter { it.isNotBlank() }.joinToString(" • ")
                )
            },
            selectedId = selectedPersonId,
            onSelect = { selectedPersonId = it; errorMsg = null; activePicker = null },
            onDismiss = { activePicker = null }
        )
        "ASSET" -> SearchablePickerSheet(
            title = tr("জমা হিসাব নির্বাচন", "Select Deposit Account", "اختر الحساب"),
            options = assetAccounts.map { PickerOption(it.id, localizedAccountName(it.nameBn, it.nameEn, lang), it.code) },
            selectedId = selectedAssetId,
            onSelect = { selectedAssetId = it; activePicker = null },
            onDismiss = { activePicker = null }
        )
    }

    if (showDiscardDialog) {
        UnsavedChangesDialog(
            onStay = { showDiscardDialog = false },
            onDiscard = { showDiscardDialog = false; onBack() }
        )
    }
}
