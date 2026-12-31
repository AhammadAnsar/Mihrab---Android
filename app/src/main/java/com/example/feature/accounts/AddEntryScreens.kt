package com.example.feature.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
import com.example.core.domain.CashboxCountCommand
import com.example.core.domain.DomainResult
import com.example.core.domain.RecordTransactionCommand
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.util.UUID

enum class AddActionKind {
    DONATION, EXPENSE, CONTRIBUTION, CASHBOX, TRANSFER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalAddBottomSheet(
    vm: MihrabViewModel,
    onDismiss: () -> Unit,
    onSelectAction: (AddActionKind) -> Unit
) {
    val session by vm.session.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return
    fun modEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tr("নতুন রেকর্ড যোগ করুন", "Add New Record", "إضافة سجل جديد"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (actor.has(Permission.DRAFT_FINANCE)) {
                AddSheetTile(
                    icon = Icons.Outlined.VolunteerActivism,
                    title = tr("অনুদান / সাধারণ আয়", "Donation / General Income", "تبرع / دخل"),
                    subtitle = tr("দাতার নামসহ অথবা গোপন (নামহীন) দান", "Named or anonymous donation receipt"),
                    tag = "add_sheet_donation",
                    onClick = { onSelectAction(AddActionKind.DONATION) }
                )
            }
            if (modEnabled(ModuleKey.CONTRIBUTIONS) && actor.has(Permission.MANAGE_CONTRIBUTIONS)) {
                AddSheetTile(
                    icon = Icons.Outlined.ReceiptLong,
                    title = tr("মাসিক চাঁদা আদায়", "Collect Monthly Contribution", "تحصيل اشتراك شهري"),
                    subtitle = tr("সদস্যের বকেয়া মাস অনুযায়ী চাঁদা বরাদ্দ করুন", "Allocate payment across monthly obligations"),
                    tag = "add_sheet_contribution",
                    onClick = { onSelectAction(AddActionKind.CONTRIBUTION) }
                )
            }
            if (modEnabled(ModuleKey.CASHBOX) && actor.has(Permission.COUNT_CASHBOX)) {
                AddSheetTile(
                    icon = Icons.Outlined.Inventory2,
                    title = tr("জুমা / দানবাক্স গণনা", "Donation Box Count", "عدّ صندوق التبرعات"),
                    subtitle = tr("নোট ও কয়েন অনুযায়ী দানবাক্স গণনা ও সংরক্ষণ", "Count denominations with optional second checker"),
                    tag = "add_sheet_cashbox",
                    onClick = { onSelectAction(AddActionKind.CASHBOX) }
                )
            }
            if (actor.has(Permission.DRAFT_FINANCE)) {
                AddSheetTile(
                    icon = Icons.Outlined.Payments,
                    title = tr("ব্যয় / খরচ", "Expense / Voucher", "مصروف"),
                    subtitle = tr("বিদ্যুৎ, মেরামত বা পরিচালনা ব্যয়", "Utilities, repairs, or operating expenses"),
                    tag = "add_sheet_expense",
                    onClick = { onSelectAction(AddActionKind.EXPENSE) }
                )
                AddSheetTile(
                    icon = Icons.Outlined.SwapHoriz,
                    title = tr("হিসাব ট্রান্সফার (নগদ ↔ ব্যাংক)", "Account Transfer (Cash ↔ Bank)", "تحويل حساب"),
                    subtitle = tr("আয়-ব্যয় না বাড়িয়ে নগদ থেকে ব্যাংকে জমা বা উত্তোলন", "Move funds between cash, bank, and wallet"),
                    tag = "add_sheet_transfer",
                    onClick = { onSelectAction(AddActionKind.TRANSFER) }
                )
            }
        }
    }
}

@Composable
private fun AddSheetTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = semantics.mutedText)
        }
    }
}

/**
 * Unified Amount-First Editor with explicit Review Step for Donation, Expense, and Contra Transfer.
 */
@Composable
fun TransactionEditorScreen(
    kind: String, // DONATION / EXPENSE / TRANSFER
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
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

    val operationId = rememberSaveable { UUID.randomUUID().toString() }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedAssetId by rememberSaveable(assetAccounts) { mutableStateOf(assetAccounts.firstOrNull()?.id ?: "") }
    var selectedCounterId by rememberSaveable(counterAccounts) {
        val defaultId = if (kind == JournalKind.TRANSFER) {
            counterAccounts.getOrNull(1)?.id ?: counterAccounts.firstOrNull()?.id ?: ""
        } else {
            counterAccounts.firstOrNull()?.id ?: ""
        }
        mutableStateOf(defaultId)
    }
    var selectedFundId by rememberSaveable(funds) { mutableStateOf(funds.firstOrNull()?.id ?: "") }
    var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethodCode.CASH) }
    var selectedPersonId by rememberSaveable { mutableStateOf<String?>(null) }
    var memo by rememberSaveable { mutableStateOf("") }
    var referenceNo by rememberSaveable { mutableStateOf("") }
    var localDate by rememberSaveable { mutableStateOf(vm.clock.todayIso(activeMosque.zoneId)) }
    var reviewMode by rememberSaveable { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAmount = remember(amountText) { MoneyMath.parseToMinorOrNull(amountText, allowZero = false) }
    val selectedFundBalance = remember(fundBalances, selectedFundId) {
        fundBalances.firstOrNull { it.fundId == selectedFundId }
    }

    val screenTitle = when (kind) {
        JournalKind.EXPENSE -> tr("ব্যয় / ভাউচার লিখুন", "Record Expense", "تسجيل مصروف")
        JournalKind.TRANSFER -> tr("হিসাব ট্রান্সফার", "Account Transfer", "تحويل حساب")
        else -> tr("অনুদান / আয় লিখুন", "Record Donation", "تسجيل تبرع")
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = if (reviewMode) tr("যাচাই করে সংরক্ষণ করুন", "Review & Confirm") else screenTitle,
                onBack = { if (reviewMode) reviewMode = false else onBack() }
            )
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

                if (!reviewMode) {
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

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (kind == JournalKind.TRANSFER) tr("উৎস হিসাব (কোথা থেকে)", "From Account")
                            else if (kind == JournalKind.EXPENSE) tr("কোন হিসাব থেকে পরিশোধ", "Paid From Account")
                            else tr("কোন হিসাবে জমা হবে", "Received Into Account"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            assetAccounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedAssetId == acc.id,
                                    onClick = { selectedAssetId = acc.id },
                                    label = { Text(if (lang == AppLanguage.ENGLISH) acc.nameEn else acc.nameBn) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when (kind) {
                                JournalKind.TRANSFER -> tr("গন্তব্য হিসাব (কোথায় যাবে)", "To Account")
                                JournalKind.EXPENSE -> tr("ব্যয়ের খাত", "Expense Category")
                                else -> tr("আয়ের খাত", "Income Category")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            counterAccounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedCounterId == acc.id,
                                    onClick = { selectedCounterId = acc.id },
                                    label = { Text(if (lang == AppLanguage.ENGLISH) acc.nameEn else acc.nameBn) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(tr("তহবিল (Fund)", "Fund"), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            funds.forEach { f ->
                                FilterChip(
                                    selected = selectedFundId == f.id,
                                    onClick = { selectedFundId = f.id },
                                    label = { Text(if (lang == AppLanguage.ENGLISH) f.nameEn else f.nameBn) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        if (selectedFundBalance != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr("নির্বাচিত তহবিলের বর্তমান স্থিতি: ", "Selected fund balance: ") +
                                    MoneyMath.formatMoney(selectedFundBalance.netResourceMinor, activeMosque.currencyCode, lang, useBn) +
                                    if (selectedFundBalance.restricted) tr(" (সংরক্ষিত)", " (Restricted)") else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedFundBalance.restricted) semantics.warning else semantics.mutedText
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(tr("মাধ্যম", "Payment Method"), style = MaterialTheme.typography.labelLarge)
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

                    SanctuaryCard {
                        OutlinedTextField(
                            value = memo,
                            onValueChange = { memo = it; errorMsg = null },
                            label = { Text(tr("বিবরণ / উদ্দেশ্য *", "Description / Memo *")) },
                            placeholder = {
                                Text(
                                    when (kind) {
                                        JournalKind.EXPENSE -> tr("যেমন: ডিসেম্বর মাসের বিদ্যুৎ বিল", "e.g. December Electricity Bill")
                                        JournalKind.TRANSFER -> tr("যেমন: নগদ থেকে ব্যাংকে জমা", "e.g. Cash deposit to bank")
                                        else -> tr("যেমন: মসজিদ উন্নয়নে দান", "e.g. Mosque general donation")
                                    }
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("tx_memo_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = localDate,
                                onValueChange = { localDate = it },
                                label = { Text(tr("তারিখ (YYYY-MM-DD)", "Date")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = referenceNo,
                                onValueChange = { referenceNo = it },
                                label = { Text(tr("রেফারেন্স / বিল নং", "Ref / Bill No.")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (kind != JournalKind.TRANSFER && persons.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (kind == JournalKind.DONATION) tr("দাতা (ঐচ্ছিক — গোপন দানের জন্য খালি রাখুন)", "Donor (Optional — leave blank for anonymous)")
                                else tr("সংশ্লিষ্ট ব্যক্তি (ঐচ্ছিক)", "Related Person (Optional)"),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedPersonId == null,
                                    onClick = { selectedPersonId = null },
                                    label = { Text(tr("নামহীন / গোপন", "Anonymous / None")) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                                persons.take(15).forEach { p ->
                                    FilterChip(
                                        selected = selectedPersonId == p.id,
                                        onClick = { selectedPersonId = p.id },
                                        label = { Text(p.nameBn) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    PrimaryActionButton(
                        text = tr("বিবরণ যাচাই করুন", "Review Entry"),
                        icon = Icons.Outlined.Visibility,
                        onClick = {
                            when {
                                parsedAmount == null -> errorMsg = trStatic(lang, "সঠিক ধনাত্মক টাকার পরিমাণ লিখুন", "Enter a valid positive amount")
                                memo.trim().isEmpty() -> errorMsg = trStatic(lang, "বিবরণ লিখুন", "Please enter a description")
                                kind == JournalKind.TRANSFER && selectedAssetId == selectedCounterId ->
                                    errorMsg = trStatic(lang, "উৎস ও গন্তব্য হিসাব ভিন্ন হতে হবে", "Source and destination accounts must differ")
                                else -> { errorMsg = null; reviewMode = true }
                            }
                        },
                        testTag = "tx_review_button"
                    )
                } else {
                    // Explicit Review Summary Step before Commit
                    val primaryAcc = accounts.firstOrNull { it.id == selectedAssetId }
                    val counterAcc = accounts.firstOrNull { it.id == selectedCounterId }
                    val fund = funds.firstOrNull { it.id == selectedFundId }
                    val person = persons.firstOrNull { it.id == selectedPersonId }
                    val willRequireApproval = activeMosque.makerCheckerEnabled &&
                        kind == JournalKind.EXPENSE &&
                        (parsedAmount ?: 0L) >= activeMosque.approvalThresholdMinor

                    SanctuaryCard {
                        Text(tr("চূড়ান্ত যাচাই", "Confirm Before Saving"), style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        ReviewLine(tr("ধরন", "Type"), journalKindLabel(kind, lang))
                        ReviewLine(tr("পরিমাণ", "Amount"), MoneyMath.formatMoney(parsedAmount ?: 0L, activeMosque.currencyCode, lang, useBn))
                        ReviewLine(tr("হিসাব", "Account"), "${primaryAcc?.nameBn.orEmpty()} ↔ ${counterAcc?.nameBn.orEmpty()}")
                        ReviewLine(tr("তহবিল", "Fund"), fund?.nameBn.orEmpty())
                        ReviewLine(tr("মাধ্যম", "Method"), paymentMethodLabel(selectedMethod, lang))
                        ReviewLine(tr("তারিখ", "Date"), localDate)
                        ReviewLine(tr("বিবরণ", "Memo"), memo)
                        if (person != null) ReviewLine(tr("ব্যক্তি", "Person"), person.nameBn)

                        if (willRequireApproval) {
                            Spacer(Modifier.height(10.dp))
                            StatusPill(
                                text = tr("অনুমোদন সীমার বেশি — অনুমোদনের অপেক্ষায় জমা হবে", "Above threshold — will submit for approval"),
                                containerColor = semantics.warningContainer,
                                contentColor = semantics.warning,
                                icon = Icons.Outlined.HourglassEmpty
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { reviewMode = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) { Text(tr("সংশোধন", "Edit")) }
                        PrimaryActionButton(
                            text = if (willRequireApproval) tr("অনুমোদনের জন্য দাখিল করুন", "Submit for Approval")
                            else tr("নিশ্চিত করে সংরক্ষণ করুন", "Confirm & Save"),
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
                                        is DomainResult.Success -> onSaved()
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
}

@Composable
private fun ReviewLine(label: String, value: String) {
    val semantics = LocalMihrabSemantics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = semantics.mutedText)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
    }
}

/**
 * Friday / Event Donation Box Denomination Counter (BDT ৳1000..৳1) with optional second checker.
 */
@Composable
fun CashboxCounterScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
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

    val counts = remember { mutableStateMapOf<Long, Int>().apply { BdtDenominations.notesMinor.forEach { put(it, 0) } } }
    val grandTotalMinor by remember {
        derivedStateOf {
            var sum = 0L
            counts.forEach { (denom, qty) -> if (qty > 0) sum += denom * qty }
            sum
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("দানবাক্স গণনা", "Donation Box Count"), onBack = onBack) }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineErrorBanner(errorMsg)

                SanctuaryCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                    Text(tr("মোট গণনাকৃত টাকা", "Counted Grand Total"), style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = MoneyMath.formatMoney(grandTotalMinor, activeMosque.currencyCode, lang, useBn),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                SanctuaryCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = boxName,
                            onValueChange = { boxName = it },
                            label = { Text(tr("বাক্সের নাম", "Box Name")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eventLabel,
                            onValueChange = { eventLabel = it },
                            label = { Text(tr("উপলক্ষ", "Event")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = countedBy,
                            onValueChange = { countedBy = it },
                            label = { Text(tr("গণনাকারী", "Counted By")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = checkedBy,
                            onValueChange = { checkedBy = it },
                            label = { Text(tr("২য় যাচাইকারী (ঐচ্ছিক)", "2nd Checker")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SanctuaryCard {
                    Text(tr("নোট ও কয়েন গণনা (BDT)", "Denomination Breakdown"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    BdtDenominations.notesMinor.forEach { denom ->
                        val qty = counts[denom] ?: 0
                        val subtotal = denom * qty
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = MoneyMath.formatMoney(denom, activeMosque.currencyCode, lang, useBn),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(86.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (qty > 0) counts[denom] = qty - 1 },
                                    modifier = Modifier.testTag("cashbox_dec_$denom")
                                ) {
                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = tr("কমান", "Decrease"))
                                }
                                Text(
                                    text = MoneyMath.formatDigits(qty.toString(), lang, useBn),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.widthIn(min = 32.dp)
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
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (subtotal > 0L) semantics.income else semantics.mutedText
                            )
                        }
                        HorizontalDivider(color = semantics.hairline)
                    }
                }

                SanctuaryCard {
                    OutlinedTextField(
                        value = discrepancyNote,
                        onValueChange = { discrepancyNote = it },
                        label = { Text(tr("মন্তব্য / অসঙ্গতি নোট (ঐচ্ছিক)", "Notes / Discrepancy (Optional)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                PrimaryActionButton(
                    text = tr("দানবাক্স গণনা সংরক্ষণ করুন", "Save Cashbox Collection"),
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
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Monthly Contribution Collector — explicitly allocates payment across member's open monthly obligations.
 */
@Composable
fun ContributionCollectorScreen(
    vm: MihrabViewModel,
    initialPersonId: String? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    BackHandler(onBack = onBack)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("মাসিক চাঁদা আদায়", "Collect Contribution"), onBack = onBack) }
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineErrorBanner(errorMsg)

                if (persons.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = tr("কোনো সদস্য যুক্ত নেই", "No members found"),
                        subtitle = tr("আগে সদস্য তালিকা থেকে সদস্য ও মাসিক চাঁদার পরিকল্পনা যুক্ত করুন।", "Add a member and monthly contribution plan first.")
                    )
                } else {
                    SanctuaryCard {
                        Text(tr("সদস্য নির্বাচন করুন", "Select Member"), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            persons.forEach { p ->
                                FilterChip(
                                    selected = selectedPersonId == p.id,
                                    onClick = { selectedPersonId = p.id; errorMsg = null },
                                    label = { Text(p.nameBn) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        AmountInputField(
                            value = paymentText,
                            onValueChange = { paymentText = it; errorMsg = null },
                            label = tr("প্রাপ্ত টাকার পরিমাণ *", "Payment Received *"),
                            currencyCode = activeMosque.currencyCode,
                            modifier = Modifier.testTag("contrib_amount_input")
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            assetAccounts.forEach { acc ->
                                FilterChip(
                                    selected = selectedAssetId == acc.id,
                                    onClick = { selectedAssetId = acc.id },
                                    label = { Text(acc.nameBn) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }

                    SanctuaryCard {
                        Text(tr("বকেয়া মাস অনুযায়ী বরাদ্দ", "Allocation Across Open Months"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        if (openObs.isEmpty()) {
                            Text(
                                tr("এই সদস্যের কোনো বকেয়া মাস নেই। প্রাপ্ত টাকা অগ্রিম চাঁদা হিসেবে জমা হবে।", "No open monthly dues. Payment will be recorded as advance contribution."),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        } else {
                            openObs.forEach { ob ->
                                val checked = allocationMap[ob.obligationId] ?: false
                                val allocAmt = computedAllocations.first[ob.obligationId] ?: 0L
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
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
                            }
                            if (computedAllocations.second > 0L) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tr("অগ্রিম / অবরাদ্দকৃত স্থিতি: ", "Unallocated advance credit: ") +
                                        MoneyMath.formatMoney(computedAllocations.second, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.warning
                                )
                            }
                        }
                    }

                    PrimaryActionButton(
                        text = tr("চাঁদা সংরক্ষণ ও রসিদ তৈরি করুন", "Post Contribution & Receipt"),
                        loading = busy,
                        icon = Icons.Outlined.Check,
                        onClick = {
                            if (paymentMinor <= 0L) {
                                errorMsg = trStatic(lang, "সঠিক টাকার পরিমাণ লিখুন", "Enter valid amount")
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
    }
}
