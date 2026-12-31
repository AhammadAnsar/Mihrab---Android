package com.example.feature.operations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

@Composable
fun AssetsWaqfScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val canManage = session?.has(Permission.MANAGE_ASSETS_WAQF) == true

    var showAdd by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AssetCategory.WAQF_PROPERTY) }
    var location by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var condition by remember { mutableStateOf("ভালো") }
    var custodian by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("ওয়াকফ, সম্পদ ও লাইব্রেরি", "Waqf, Assets & Library"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canManage) {
                    item {
                        PrimaryActionButton(
                            text = tr("+ সম্পদ / ওয়াকফ / বই যুক্ত করুন", "+ Add Asset / Waqf / Book"),
                            onClick = { showAdd = true }
                        )
                    }
                }
                if (assets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AccountBalance,
                            title = tr("কোনো সম্পদ নথিভুক্ত নেই", "No assets or waqf records"),
                            subtitle = tr("মসজিদের ওয়াকফ জমি, মাইক, ফ্যান, এসি বা লাইব্রেরির বইয়ের হিসাব সংরক্ষণ করুন।", "Register waqf land, sound systems, fans, or library books.")
                        )
                    }
                } else {
                    items(assets, key = { it.id }) { item ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.code} • ${item.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${item.category} • ${tr("সংখ্যা", "Qty")}: ${item.quantity} • ${item.location}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    if (item.custodianName.isNotBlank() || item.conditionNote.isNotBlank()) {
                                        Text("${item.conditionNote} ${if (item.custodianName.isNotBlank()) "• জিম্মাদার: ${item.custodianName}" else ""}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr("নতুন সম্পদ / ওয়াকফ", "Add Asset / Waqf")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            AssetCategory.WAQF_PROPERTY to tr("ওয়াকফ সম্পত্তি", "Waqf"),
                            AssetCategory.INVENTORY to tr("ইনভেন্টরি", "Inventory"),
                            AssetCategory.LIBRARY_BOOK to tr("লাইব্রেরি বই", "Library"),
                            AssetCategory.FACILITY to tr("স্থাপনা", "Facility")
                        ).forEach { (c, lbl) ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(tr("কোড (যেমন AST-01) *", "Code *")) }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("সম্পদের নাম *", "Name *")) }, singleLine = true)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(tr("অবস্থান / খতিয়ান নং", "Location / Ref")) }, singleLine = true)
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text(tr("সংখ্যা", "Quantity")) }, singleLine = true)
                    OutlinedTextField(value = custodian, onValueChange = { custodian = it }, label = { Text(tr("দায়িত্বপ্রাপ্ত ব্যক্তি", "Custodian")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveAsset(code, name, category, location, qtyText.toIntOrNull() ?: 1, condition, custodian) {
                        showAdd = false; code = ""; name = ""; location = ""; custodian = ""
                    }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}

@Composable
fun WelfareScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val cases by vm.welfareCases.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_WELFARE) == true
    val canPost = session?.has(Permission.POST_FINANCE) == true
    val currency = mosque?.currencyCode ?: "BDT"
    val zakatFund = funds.firstOrNull { it.code == "ZAK" } ?: funds.firstOrNull()
    val cashAccount = accounts.firstOrNull { it.type == AccountType.ASSET && it.subtype == AccountSubtype.CASH } ?: accounts.firstOrNull { it.type == AccountType.ASSET }

    var showNewCase by remember { mutableStateOf(false) }
    var aliasName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(WelfareCategory.ZAKAT) }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("কল্যাণ, যাকাত ও ফিতরা", "Welfare & Zakat Cases"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SanctuaryCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                        Text(
                            tr("গোপনীয়তা ও মর্যাদা সুরক্ষা: উপকারভোগীর পূর্ণ ব্যক্তিগত তথ্য প্রকাশ্য খতিয়ান বা ডিসপ্লে বোর্ডে কখনো দেখানো হয় না। কেবল কেস কোড ও সংক্ষিপ্ত পরিচয় ব্যবহার করুন।", "Privacy & dignity protection: Beneficiary identities are never exposed in public ledgers or display boards. Use minimized aliases only."),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                    }
                }
                if (canManage) {
                    item {
                        PrimaryActionButton(text = tr("+ নতুন কল্যাণ আবেদন", "+ New Welfare Case"), onClick = { showNewCase = true })
                    }
                }
                if (cases.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Handshake,
                            title = tr("কোনো কল্যাণ আবেদন নেই", "No welfare cases recorded"),
                            subtitle = tr("যাকাত, ফিতরা বা চিকিৎসা সহায়তার আবেদন ও বিতরণ এখান থেকে পরিচালনা করুন।", "Manage Zakat, Fitra, or Sadaqah support cases securely.")
                        )
                    }
                } else {
                    items(cases, key = { it.id }) { c ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${c.caseCode} • ${c.aliasName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${c.category} • ${tr("আবেদিত", "Requested")}: ${MoneyMath.formatMoney(c.requestedMinor, currency, lang, useBn)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                StatusPill(
                                    text = if (c.status == WelfareStatus.DISBURSED) tr("বিতরণকৃত", "Disbursed") else tr("খোলা", "Open"),
                                    containerColor = if (c.status == WelfareStatus.DISBURSED) semantics.incomeContainer else semantics.warningContainer,
                                    contentColor = if (c.status == WelfareStatus.DISBURSED) semantics.income else semantics.warning
                                )
                            }
                            if (canManage && canPost && c.status != WelfareStatus.DISBURSED && cashAccount != null && zakatFund != null && mosque != null) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        vm.disburseWelfare(
                                            caseId = c.id,
                                            approvedMinor = c.requestedMinor,
                                            assetAccountId = cashAccount.id,
                                            fundId = c.fundId ?: zakatFund.id,
                                            localDate = vm.clock.todayIso(mosque!!.zoneId)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text(tr("তহবিল থেকে বিতরণ ও পোস্ট করুন", "Disburse & Post to Ledger")) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCase) {
        AlertDialog(
            onDismissRequest = { showNewCase = false },
            title = { Text(tr("নতুন কল্যাণ / যাকাত আবেদন", "New Welfare Case")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(WelfareCategory.ZAKAT, WelfareCategory.FITRA, WelfareCategory.SADAQAH, WelfareCategory.MEDICAL, WelfareCategory.EDUCATION).forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(value = aliasName, onValueChange = { aliasName = it }, label = { Text(tr("সংক্ষিপ্ত পরিচয় / কোড নাম *", "Minimized Alias *")) }, singleLine = true)
                    AmountInputField(value = amountText, onValueChange = { amountText = it }, label = tr("প্রয়োজনীয় সহায়তা *", "Requested Amount *"), currencyCode = currency)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(tr("সংক্ষিপ্ত নোট", "Notes")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = MoneyMath.parseToMinorOrNull(amountText) ?: 0L
                    if (amt > 0L) {
                        vm.createWelfareCase(aliasName, category, amt, zakatFund?.id, notes) {
                            showNewCase = false; aliasName = ""; amountText = ""; notes = ""
                        }
                    }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showNewCase = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}
