package com.example.feature.operations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.MosqueAssetEntity
import com.example.core.database.WelfareCaseEntity
import com.example.core.designsystem.*
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

private enum class WelfareSubView { MAIN, NEW_CASE, APPROVE, DISBURSE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsWaqfScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val canManage = session?.has(Permission.MANAGE_ASSETS_WAQF) == true

    var search by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf("") }
    var selectedAsset by remember { mutableStateOf<MosqueAssetEntity?>(null) }

    var showAddScreen by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(AssetCategory.WAQF_PROPERTY) }
    var location by rememberSaveable { mutableStateOf("") }
    var qtyText by rememberSaveable { mutableStateOf("1") }
    var condition by rememberSaveable { mutableStateOf("ভালো") }
    var custodian by rememberSaveable { mutableStateOf("") }

    if (showAddScreen) {
        BackHandler { showAddScreen = false }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = { MihrabSubTopBar(title = tr("নতুন সম্পদ / ওয়াকফ", "Add Asset / Waqf", "إضافة أصل / وقف"), onBack = { showAddScreen = false }) },
            bottomBar = {
                StickyBottomActionBar {
                    PrimaryActionButton(
                        text = tr("সম্পদ সংরক্ষণ করুন", "Save Asset", "حفظ الأصل"),
                        loading = busy,
                        icon = Icons.Outlined.Check,
                        enabled = code.trim().isNotEmpty() && name.trim().isNotEmpty(),
                        onClick = {
                            vm.saveAsset(code, name, category, location, qtyText.toIntOrNull() ?: 1, condition, custodian) {
                                code = ""; name = ""; location = ""; custodian = ""; qtyText = "1"
                                showAddScreen = false
                            }
                        }
                    )
                }
            }
        ) { pad ->
            CenteredResponsiveContainer(maxWidth = 620.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SanctuaryCard {
                        Text(tr("বিভাগ", "Category", "الفئة"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AssetCategory.WAQF_PROPERTY,
                                AssetCategory.INVENTORY,
                                AssetCategory.LIBRARY_BOOK,
                                AssetCategory.FACILITY
                            ).forEach { c ->
                                FilterChip(
                                    selected = category == c,
                                    onClick = { category = c },
                                    label = { Text(assetCategoryLabel(c, lang)) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(tr("কোড (যেমন AST-01) *", "Code *", "الرمز *")) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("সম্পদের নাম *", "Asset Name *", "اسم الأصل *")) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                                label = { Text(tr("সংখ্যা", "Quantity", "الكمية")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.6f)
                            )
                            OutlinedTextField(
                                value = condition,
                                onValueChange = { condition = it },
                                label = { Text(tr("অবস্থা", "Condition", "الحالة")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(tr("অবস্থান / খতিয়ান নং", "Location / Deed Ref", "الموقع")) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = custodian, onValueChange = { custodian = it }, label = { Text(tr("জিম্মাদার / দায়িত্বপ্রাপ্ত", "Custodian", "المسؤول")) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        return
    }

    BackHandler(onBack = onBack)

    val filtered = remember(assets, search, categoryFilter) {
        val q = search.trim()
        assets.filter { a ->
            val matchQ = q.isBlank() ||
                a.name.contains(q, ignoreCase = true) ||
                a.code.contains(q, ignoreCase = true) ||
                a.location.contains(q, ignoreCase = true) ||
                a.custodianName.contains(q, ignoreCase = true)
            val matchC = categoryFilter.isBlank() || a.category == categoryFilter
            matchQ && matchC
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = tr("ওয়াকফ ও সম্পদ", "Waqf & Assets", "الأوقاف والأصول"),
                onBack = onBack,
                actions = {
                    if (canManage) {
                        IconButton(onClick = { showAddScreen = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = tr("যুক্ত করুন", "Add", "إضافة"))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "asset_search") {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(tr("সম্পদের নাম, কোড বা অবস্থান খুঁজুন…", "Search asset name, code, or location…", "بحث…")) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "" to tr("সব", "All", "الكل"),
                            AssetCategory.WAQF_PROPERTY to assetCategoryLabel(AssetCategory.WAQF_PROPERTY, lang),
                            AssetCategory.INVENTORY to assetCategoryLabel(AssetCategory.INVENTORY, lang),
                            AssetCategory.LIBRARY_BOOK to assetCategoryLabel(AssetCategory.LIBRARY_BOOK, lang),
                            AssetCategory.FACILITY to assetCategoryLabel(AssetCategory.FACILITY, lang)
                        ).forEach { (c, lbl) ->
                            FilterChip(
                                selected = categoryFilter == c,
                                onClick = { categoryFilter = c },
                                label = { Text(lbl) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AccountBalance,
                            title = tr("কোনো সম্পদ নথিভুক্ত নেই", "No assets or waqf records", "لا توجد أصول"),
                            subtitle = tr("মসজিদের ওয়াকফ জমি, মাইক, ফ্যান, এসি বা লাইব্রেরির বইয়ের হিসাব সংরক্ষণ করুন।", "Register waqf land, sound systems, fans, or library books.", "سجّل الأوقاف والمعدات وكتب المكتبة."),
                            actionLabel = if (canManage && search.isBlank() && categoryFilter.isBlank()) tr("প্রথম সম্পদ যুক্ত করুন", "Add First Asset", "إضافة أول أصل") else null,
                            onAction = if (canManage && search.isBlank() && categoryFilter.isBlank()) { { showAddScreen = true } } else null
                        )
                    }
                } else {
                    item(key = "assets_group") {
                        SanctuaryGroupPanel {
                            filtered.forEachIndexed { idx, item ->
                                SanctuaryListRow(
                                    title = item.name,
                                    subtitle = listOf(
                                        item.code,
                                        assetCategoryLabel(item.category, lang),
                                        "${tr("সংখ্যা", "Qty")}: ${MoneyMath.formatDigits(item.quantity.toString(), lang, useBn)}",
                                        item.location
                                    ).filter { it.isNotBlank() }.joinToString(" • "),
                                    showChevron = true,
                                    onClick = { selectedAsset = item }
                                )
                                if (idx < filtered.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedAsset?.let { asset ->
        ModalBottomSheet(
            onDismissRequest = { selectedAsset = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(asset.name, style = MaterialTheme.typography.titleLarge)
                SanctuaryGroupPanel {
                    SanctuaryListRow(title = tr("কোড", "Code", "الرمز"), subtitle = asset.code)
                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                    SanctuaryListRow(title = tr("বিভাগ", "Category", "الفئة"), subtitle = assetCategoryLabel(asset.category, lang))
                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                    SanctuaryListRow(title = tr("সংখ্যা", "Quantity", "الكمية"), subtitle = MoneyMath.formatDigits(asset.quantity.toString(), lang, useBn))
                    if (asset.location.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        SanctuaryListRow(title = tr("অবস্থান / খতিয়ান", "Location", "الموقع"), subtitle = asset.location)
                    }
                    if (asset.conditionNote.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        SanctuaryListRow(title = tr("অবস্থা", "Condition", "الحالة"), subtitle = asset.conditionNote)
                    }
                    if (asset.custodianName.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        SanctuaryListRow(title = tr("জিম্মাদার", "Custodian", "المسؤول"), subtitle = asset.custodianName)
                    }
                }
            }
        }
    }
}

@Composable
fun WelfareScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val cases by vm.welfareCases.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val fundBalances by vm.fundBalances.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_WELFARE) == true
    val canPost = session?.has(Permission.POST_FINANCE) == true
    val currency = mosque?.currencyCode ?: "BDT"
    val assetAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET && it.active } }
    val defaultZakatFundId = remember(funds) { funds.firstOrNull { it.code == "ZAK" }?.id ?: funds.firstOrNull()?.id ?: "" }

    var statusFilter by rememberSaveable { mutableStateOf("") } // "", OPEN, APPROVED, DISBURSED
    var subView by rememberSaveable { mutableStateOf(WelfareSubView.MAIN) }
    var targetCaseId by rememberSaveable { mutableStateOf<String?>(null) }
    val targetCase: WelfareCaseEntity? = remember(cases, targetCaseId) { cases.firstOrNull { it.id == targetCaseId } }

    // New case state
    var aliasName by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(WelfareCategory.ZAKAT) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var caseFundId by rememberSaveable(defaultZakatFundId) { mutableStateOf(defaultZakatFundId) }
    var notes by rememberSaveable { mutableStateOf("") }

    // Approve / Disburse state
    var approveAmtText by rememberSaveable { mutableStateOf("") }
    var approveFundId by rememberSaveable { mutableStateOf("") }
    var disburseAssetId by rememberSaveable(assetAccounts) { mutableStateOf(assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.firstOrNull()?.id ?: "") }
    var disburseFundId by rememberSaveable { mutableStateOf("") }
    var activePicker by remember { mutableStateOf<String?>(null) }

    fun handleBack() {
        if (subView != WelfareSubView.MAIN) subView = WelfareSubView.MAIN else onBack()
    }
    BackHandler(onBack = ::handleBack)

    when (subView) {
        WelfareSubView.NEW_CASE -> {
            val selectedFund = funds.firstOrNull { it.id == caseFundId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("নতুন কল্যাণ আবেদন", "New Welfare Case", "طلب رعاية جديد"), onBack = { subView = WelfareSubView.MAIN }) },
                bottomBar = {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("আবেদন সংরক্ষণ করুন", "Save Case", "حفظ الطلب"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            enabled = aliasName.trim().isNotEmpty() && (MoneyMath.parseToMinorOrNull(amountText) ?: 0L) > 0L,
                            onClick = {
                                val amt = MoneyMath.parseToMinorOrNull(amountText) ?: 0L
                                if (amt > 0L) {
                                    vm.createWelfareCase(aliasName, category, amt, caseFundId.ifBlank { null }, notes) {
                                        aliasName = ""; amountText = ""; notes = ""
                                        subView = WelfareSubView.MAIN
                                    }
                                }
                            }
                        )
                    }
                }
            ) { pad ->
                CenteredResponsiveContainer(maxWidth = 620.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SanctuaryCard {
                            Text(tr("বিভাগ", "Category", "الفئة"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    WelfareCategory.ZAKAT,
                                    WelfareCategory.FITRA,
                                    WelfareCategory.SADAQAH,
                                    WelfareCategory.MEDICAL,
                                    WelfareCategory.EDUCATION
                                ).forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(welfareCategoryLabel(cat, lang)) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = aliasName,
                                onValueChange = { aliasName = it },
                                label = { Text(tr("সংক্ষিপ্ত পরিচয় / কোড নাম *", "Minimized Alias *", "الاسم المختصر *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            AmountInputField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = tr("প্রয়োজনীয় সহায়তা *", "Requested Amount *", "المبلغ المطلوب *"),
                                currencyCode = currency
                            )
                            if (funds.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                PickerTriggerField(
                                    label = tr("প্রস্তাবিত তহবিল", "Suggested Fund", "الصندوق المقترح"),
                                    value = selectedFund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("তহবিল বেছে নিন", "Select fund"),
                                    onClick = { activePicker = "CASE_FUND" }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(tr("সংক্ষিপ্ত নোট", "Notes", "ملاحظات")) },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            if (activePicker == "CASE_FUND") {
                SearchablePickerSheet(
                    title = tr("তহবিল নির্বাচন", "Select Fund"),
                    options = funds.map { f ->
                        val bal = fundBalances.firstOrNull { it.fundId == f.id }?.netResourceMinor ?: 0L
                        PickerOption(f.id, localizedFundName(f.nameBn, f.nameEn, lang), trailing = MoneyMath.formatMoney(bal, currency, lang, useBn))
                    },
                    selectedId = caseFundId,
                    onSelect = { caseFundId = it; activePicker = null },
                    onDismiss = { activePicker = null }
                )
            }
            return
        }
        WelfareSubView.APPROVE -> {
            val c = targetCase
            val selFund = funds.firstOrNull { it.id == approveFundId }
            val selBal = fundBalances.firstOrNull { it.fundId == approveFundId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("আবেদন অনুমোদন", "Approve Welfare Case", "اعتماد الطلب"), onBack = { subView = WelfareSubView.MAIN }) },
                bottomBar = {
                    if (c != null) {
                        StickyBottomActionBar {
                            PrimaryActionButton(
                                text = tr("অনুমোদন নিশ্চিত করুন", "Confirm Approval", "تأكيد الاعتماد"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                enabled = (MoneyMath.parseToMinorOrNull(approveAmtText) ?: 0L) > 0L && approveFundId.isNotBlank(),
                                onClick = {
                                    val amt = MoneyMath.parseToMinorOrNull(approveAmtText) ?: 0L
                                    if (amt > 0L && approveFundId.isNotBlank()) {
                                        vm.approveWelfare(c.id, amt, approveFundId) { subView = WelfareSubView.MAIN }
                                    }
                                }
                            )
                        }
                    }
                }
            ) { pad ->
                CenteredResponsiveContainer(maxWidth = 620.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
                    if (c != null) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SanctuaryCard {
                                Text("${c.caseCode} • ${c.aliasName}", style = MaterialTheme.typography.titleLarge)
                                Text(welfareCategoryLabel(c.category, lang), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                Spacer(Modifier.height(12.dp))
                                AmountInputField(
                                    value = approveAmtText,
                                    onValueChange = { approveAmtText = it },
                                    label = tr("অনুমোদিত পরিমাণ *", "Approved Amount *", "المبلغ المعتمد *"),
                                    currencyCode = currency
                                )
                                Spacer(Modifier.height(10.dp))
                                PickerTriggerField(
                                    label = tr("অনুমোদিত তহবিল *", "Approved Fund *", "الصندوق المعتمد *"),
                                    value = selFund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("তহবিল বেছে নিন", "Select fund"),
                                    onClick = { activePicker = "APPROVE_FUND" }
                                )
                                if (selBal != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        tr("বর্তমান তহবিল স্থিতি: ", "Current fund balance: ") + MoneyMath.formatMoney(selBal.netResourceMinor, currency, lang, useBn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (activePicker == "APPROVE_FUND") {
                SearchablePickerSheet(
                    title = tr("তহবিল নির্বাচন", "Select Fund"),
                    options = funds.map { f ->
                        val bal = fundBalances.firstOrNull { it.fundId == f.id }?.netResourceMinor ?: 0L
                        PickerOption(f.id, localizedFundName(f.nameBn, f.nameEn, lang), trailing = MoneyMath.formatMoney(bal, currency, lang, useBn))
                    },
                    selectedId = approveFundId,
                    onSelect = { approveFundId = it; activePicker = null },
                    onDismiss = { activePicker = null }
                )
            }
            return
        }
        WelfareSubView.DISBURSE -> {
            val c = targetCase
            val selAcc = assetAccounts.firstOrNull { it.id == disburseAssetId }
            val selFund = funds.firstOrNull { it.id == disburseFundId }
            val selBal = fundBalances.firstOrNull { it.fundId == disburseFundId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("সহায়তা বিতরণ", "Disburse Support", "صرف المساعدة"), onBack = { subView = WelfareSubView.MAIN }) },
                bottomBar = {
                    if (c != null) {
                        StickyBottomActionBar {
                            PrimaryActionButton(
                                text = tr("বিতরণ ও খতিয়ানে পোস্ট করুন", "Confirm Disbursement", "تأكيد الصرف"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                enabled = disburseAssetId.isNotBlank() && disburseFundId.isNotBlank() && mosque != null,
                                onClick = {
                                    vm.disburseWelfare(
                                        caseId = c.id,
                                        approvedMinor = c.approvedMinor.takeIf { it > 0L } ?: c.requestedMinor,
                                        assetAccountId = disburseAssetId,
                                        fundId = disburseFundId,
                                        localDate = vm.clock.todayIso(mosque!!.zoneId)
                                    ) { subView = WelfareSubView.MAIN }
                                }
                            )
                        }
                    }
                }
            ) { pad ->
                CenteredResponsiveContainer(maxWidth = 620.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
                    if (c != null) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SanctuaryCard {
                                Text("${c.caseCode} • ${c.aliasName}", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    MoneyMath.formatMoney(c.approvedMinor.takeIf { it > 0L } ?: c.requestedMinor, currency, lang, useBn),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SanctuaryCard {
                                PickerTriggerField(
                                    label = tr("কোন হিসাব থেকে প্রদান", "Pay From Account", "الدفع من حساب"),
                                    value = selAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("হিসাব বেছে নিন", "Select account"),
                                    onClick = { activePicker = "DISB_ACC" }
                                )
                                Spacer(Modifier.height(10.dp))
                                PickerTriggerField(
                                    label = tr("কোন তহবিল থেকে", "From Fund", "من الصندوق"),
                                    value = selFund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("তহবিল বেছে নিন", "Select fund"),
                                    onClick = { activePicker = "DISB_FUND" }
                                )
                                if (selBal != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        tr("বর্তমান তহবিল স্থিতি: ", "Current fund balance: ") + MoneyMath.formatMoney(selBal.netResourceMinor, currency, lang, useBn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            when (activePicker) {
                "DISB_ACC" -> SearchablePickerSheet(
                    title = tr("হিসাব নির্বাচন", "Select Account"),
                    options = assetAccounts.map { PickerOption(it.id, localizedAccountName(it.nameBn, it.nameEn, lang), it.code) },
                    selectedId = disburseAssetId,
                    onSelect = { disburseAssetId = it; activePicker = null },
                    onDismiss = { activePicker = null }
                )
                "DISB_FUND" -> SearchablePickerSheet(
                    title = tr("তহবিল নির্বাচন", "Select Fund"),
                    options = funds.map { f ->
                        val bal = fundBalances.firstOrNull { it.fundId == f.id }?.netResourceMinor ?: 0L
                        PickerOption(f.id, localizedFundName(f.nameBn, f.nameEn, lang), trailing = MoneyMath.formatMoney(bal, currency, lang, useBn))
                    },
                    selectedId = disburseFundId,
                    onSelect = { disburseFundId = it; activePicker = null },
                    onDismiss = { activePicker = null }
                )
            }
            return
        }
        WelfareSubView.MAIN -> Unit
    }

    val openCount = remember(cases) { cases.count { it.status == WelfareStatus.OPEN } }
    val approvedCount = remember(cases) { cases.count { it.status == WelfareStatus.APPROVED } }
    val disbursedCount = remember(cases) { cases.count { it.status == WelfareStatus.DISBURSED } }
    val filteredCases = remember(cases, statusFilter) {
        if (statusFilter.isBlank()) cases else cases.filter { it.status == statusFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = tr("কল্যাণ ও যাকাত", "Welfare & Zakat", "الزكاة والرعاية"),
                onBack = onBack,
                actions = {
                    if (canManage) {
                        IconButton(onClick = { subView = WelfareSubView.NEW_CASE }) {
                            Icon(Icons.Outlined.Add, contentDescription = tr("নতুন আবেদন", "New Case", "طلب جديد"))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "privacy_banner") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(
                                    "মর্যাদা ও গোপনীয়তা সুরক্ষা: উপকারভোগীর পূর্ণ পরিচয় প্রকাশ্য খতিয়ান বা ডিসপ্লে বোর্ডে কখনো দেখানো হয় না। কেবল কেস কোড ও সংক্ষিপ্ত পরিচয় ব্যবহার করুন।",
                                    "Privacy & dignity first: beneficiary identities never appear in public ledgers or display boards. Use minimized aliases only.",
                                    "حماية الخصوصية والكرامة: لا تظهر هوية المستفيد في السجلات العامة."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }
                }

                item(key = "status_filters") {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "" to tr("সব (${MoneyMath.formatDigits(cases.size.toString(), lang, useBn)})", "All (${cases.size})"),
                            WelfareStatus.OPEN to tr("আবেদন (${MoneyMath.formatDigits(openCount.toString(), lang, useBn)})", "Open ($openCount)"),
                            WelfareStatus.APPROVED to tr("অনুমোদিত (${MoneyMath.formatDigits(approvedCount.toString(), lang, useBn)})", "Approved ($approvedCount)"),
                            WelfareStatus.DISBURSED to tr("বিতরণকৃত (${MoneyMath.formatDigits(disbursedCount.toString(), lang, useBn)})", "Disbursed ($disbursedCount)")
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = statusFilter == code,
                                onClick = { statusFilter = code },
                                label = { Text(label) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                if (filteredCases.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Handshake,
                            title = tr("কোনো কল্যাণ আবেদন নেই", "No welfare cases found", "لا توجد طلبات رعاية"),
                            subtitle = tr("যাকাত, ফিতরা বা চিকিৎসা সহায়তার আবেদন ও বিতরণ এখান থেকে পরিচালনা করুন।", "Manage Zakat, Fitra, or Sadaqah support cases securely.", "أدر طلبات الزكاة والفطرة والصدقات بأمان."),
                            actionLabel = if (canManage && statusFilter.isBlank()) tr("নতুন আবেদন যুক্ত করুন", "Add Welfare Case", "طلب جديد") else null,
                            onAction = if (canManage && statusFilter.isBlank()) { { subView = WelfareSubView.NEW_CASE } } else null
                        )
                    }
                } else {
                    filteredCases.forEach { c ->
                        item(key = c.id) {
                            SanctuaryCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("${c.caseCode} • ${c.aliasName}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${welfareCategoryLabel(c.category, lang)} • ${tr("আবেদিত", "Requested")}: ${MoneyMath.formatMoney(c.requestedMinor, currency, lang, useBn)}" +
                                                if (c.approvedMinor > 0L) " • ${tr("অনুমোদিত", "Approved")}: ${MoneyMath.formatMoney(c.approvedMinor, currency, lang, useBn)}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.mutedText
                                        )
                                    }
                                    StatusPill(
                                        text = welfareStatusLabel(c.status, lang),
                                        tone = when (c.status) {
                                            WelfareStatus.DISBURSED -> StatusTone.POSITIVE
                                            WelfareStatus.APPROVED -> StatusTone.NEUTRAL
                                            WelfareStatus.REVERSED, WelfareStatus.CLOSED -> StatusTone.CRITICAL
                                            else -> StatusTone.ATTENTION
                                        }
                                    )
                                }
                                if (canManage && c.status == WelfareStatus.OPEN && funds.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = {
                                            targetCaseId = c.id
                                            approveAmtText = (c.requestedMinor / 100L).toString()
                                            approveFundId = c.fundId ?: defaultZakatFundId
                                            subView = WelfareSubView.APPROVE
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                    ) { Text(tr("আবেদন অনুমোদন করুন", "Approve Case", "اعتماد الطلب")) }
                                } else if (canManage && canPost && c.status == WelfareStatus.APPROVED && assetAccounts.isNotEmpty() && funds.isNotEmpty() && mosque != null) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            targetCaseId = c.id
                                            disburseAssetId = assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.first().id
                                            disburseFundId = c.fundId ?: defaultZakatFundId
                                            subView = WelfareSubView.DISBURSE
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                    ) { Text(tr("তহবিল থেকে বিতরণ করুন", "Disburse from Fund", "صرف من الصندوق")) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
