package com.example.feature.governance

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
fun CommitteeScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val terms by vm.committeeTerms.collectAsStateWithLifecycle()
    val members by vm.committeeMembers.collectAsStateWithLifecycle()
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_COMMITTEE) == true

    var showNewTerm by remember { mutableStateOf(false) }
    var showAddMember by remember { mutableStateOf(false) }
    var showAddMeeting by remember { mutableStateOf(false) }

    var termTitle by remember { mutableStateOf("২০২৬–২০২৮ কার্যকরী কমিটি") }
    var termStart by remember { mutableStateOf("2026-01-01") }
    var termEnd by remember { mutableStateOf("2028-12-31") }

    var memberPersonId by remember { mutableStateOf("") }
    var memberPosition by remember { mutableStateOf("সভাপতি") }

    var meetingTitle by remember { mutableStateOf("") }
    var meetingAgenda by remember { mutableStateOf("") }
    var meetingResolutions by remember { mutableStateOf("") }
    var meetingAttendees by remember { mutableStateOf("7") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("কমিটি ও মিটিং", "Committee & Governance"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canManage) {
                    item(key = "actions") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showNewTerm = true }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
                                Text(tr("+ মেয়াদ", "+ Term"))
                            }
                            OutlinedButton(
                                enabled = terms.isNotEmpty() && persons.isNotEmpty(),
                                onClick = { memberPersonId = persons.first().id; showAddMember = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) { Text(tr("+ সদস্য", "+ Member")) }
                            FilledTonalButton(onClick = { showAddMeeting = true }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)) {
                                Text(tr("+ মিটিং", "+ Meeting"))
                            }
                        }
                    }
                }

                item(key = "terms_hdr") { SectionHeading(title = tr("কমিটি মেয়াদ ও দায়িত্বশীল", "Committee Terms & Office Bearers")) }
                if (terms.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Groups,
                            title = tr("কোনো কমিটি মেয়াদ যুক্ত নেই", "No committee term configured"),
                            subtitle = tr("মসজিদ ব্যবস্থাপনা কমিটির মেয়াদ ও পদবি (সভাপতি, সম্পাদক, কোষাধ্যক্ষ, ইমাম) যুক্ত করুন।", "Create a committee term and assign office bearers.")
                        )
                    }
                } else {
                    items(terms, key = { it.id }) { t ->
                        SanctuaryCard {
                            Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${t.startDate} → ${t.endDate} • ${t.appointmentMethod}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            val termMembers = members.filter { it.termId == t.id }
                            if (termMembers.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = semantics.hairline)
                                termMembers.forEach { m ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(m.personNameBn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(m.positionBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "meetings_hdr") { SectionHeading(title = tr("সভা ও কার্যবিবরণী (Minutes)", "Meetings & Resolutions")) }
                if (meetings.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.EventNote,
                            title = tr("কোনো মিটিং রেকর্ড নেই", "No meetings recorded"),
                            subtitle = tr("কমিটি সভার আলোচ্যসূচি ও গৃহীত সিদ্ধান্ত এখানে সংরক্ষণ করুন।", "Record committee agendas, minutes, and resolutions.")
                        )
                    }
                } else {
                    items(meetings, key = { it.id }) { mt ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(mt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = if (mt.status == "APPROVED") tr("অনুমোদিত", "Approved") else tr("খসড়া", "Draft"),
                                    containerColor = if (mt.status == "APPROVED") semantics.incomeContainer else semantics.warningContainer,
                                    contentColor = if (mt.status == "APPROVED") semantics.income else semantics.warning
                                )
                            }
                            Text("${mt.meetingDate} • ${tr("উপস্থিতি", "Attendees")}: ${mt.attendeesCount}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            if (mt.resolutions.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("${tr("সিদ্ধান্ত", "Resolutions")}: ${mt.resolutions}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewTerm) {
        AlertDialog(
            onDismissRequest = { showNewTerm = false },
            title = { Text(tr("নতুন কমিটি মেয়াদ", "New Committee Term")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = termTitle, onValueChange = { termTitle = it }, label = { Text(tr("শিরোনাম *", "Title *")) })
                    OutlinedTextField(value = termStart, onValueChange = { termStart = it }, label = { Text(tr("শুরুর তারিখ", "Start Date")) })
                    OutlinedTextField(value = termEnd, onValueChange = { termEnd = it }, label = { Text(tr("শেষের তারিখ", "End Date")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createCommitteeTerm(termTitle, termStart, termEnd, "সাধারণ সভা / শূরা") { showNewTerm = false }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showNewTerm = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }

    if (showAddMember && terms.isNotEmpty() && persons.isNotEmpty()) {
        val standardPositions = listOf("সভাপতি", "সহ-সভাপতি", "সাধারণ সম্পাদক", "অর্থ সম্পাদক / কোষাধ্যক্ষ", "সহ-সম্পাদক", "ইমাম (পদাধিকারবলে)", "সদস্য")
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text(tr("কমিটিতে পদবি যুক্ত করুন", "Assign Committee Position")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("ব্যক্তি:", "Person:"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        persons.forEach { p ->
                            FilterChip(selected = memberPersonId == p.id, onClick = { memberPersonId = p.id }, label = { Text(p.nameBn) })
                        }
                    }
                    Text(tr("পদবি (সম্পাদনাযোগ্য):", "Position (Editable):"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        standardPositions.forEach { pos ->
                            FilterChip(selected = memberPosition == pos, onClick = { memberPosition = pos }, label = { Text(pos) })
                        }
                    }
                    OutlinedTextField(value = memberPosition, onValueChange = { memberPosition = it }, label = { Text(tr("পদবির নাম", "Position Title")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                    vm.addCommitteeMember(terms.first().id, memberPersonId, memberPosition, memberPosition, today) { showAddMember = false }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }

    if (showAddMeeting) {
        AlertDialog(
            onDismissRequest = { showAddMeeting = false },
            title = { Text(tr("নতুন কমিটি মিটিং", "Record Committee Meeting")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = meetingTitle, onValueChange = { meetingTitle = it }, label = { Text(tr("মিটিং শিরোনাম *", "Meeting Title *")) })
                    OutlinedTextField(value = meetingAttendees, onValueChange = { meetingAttendees = it }, label = { Text(tr("উপস্থিত সদস্য সংখ্যা", "Attendees Count")) })
                    OutlinedTextField(value = meetingAgenda, onValueChange = { meetingAgenda = it }, label = { Text(tr("আলোচ্যসূচি", "Agenda")) })
                    OutlinedTextField(value = meetingResolutions, onValueChange = { meetingResolutions = it }, label = { Text(tr("গৃহীত সিদ্ধান্ত", "Resolutions")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                    vm.saveMeeting(
                        termId = terms.firstOrNull()?.id,
                        date = today,
                        title = meetingTitle,
                        attendees = meetingAttendees.toIntOrNull() ?: 0,
                        agenda = meetingAgenda,
                        minutes = meetingAgenda,
                        resolutions = meetingResolutions,
                        approve = true
                    ) { showAddMeeting = false; meetingTitle = ""; meetingAgenda = ""; meetingResolutions = "" }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddMeeting = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}

@Composable
fun StaffPayrollScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val staff by vm.staffList.collectAsStateWithLifecycle()
    val payroll by vm.payrollRuns.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val funds by vm.funds.collectAsStateWithLifecycle()
    val selectedYm by vm.selectedPeriodYm.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_STAFF_PAYROLL) == true
    val canPost = session?.has(Permission.POST_FINANCE) == true
    val currency = mosque?.currencyCode ?: "BDT"
    val assetAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET && it.active } }

    var showAddStaff by remember { mutableStateOf(false) }
    var staffPersonId by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("পেশ ইমাম") }
    var baseSalaryText by remember { mutableStateOf("12000") }
    var allowanceText by remember { mutableStateOf("2000") }

    var payingRun by remember { mutableStateOf<com.example.core.database.PayrollDetailRow?>(null) }
    var payAssetId by remember(assetAccounts) { mutableStateOf(assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.firstOrNull()?.id ?: "") }
    var payFundId by remember(funds) { mutableStateOf(funds.firstOrNull { it.code == "GEN" }?.id ?: funds.firstOrNull()?.id ?: "") }
    var payMethod by remember { mutableStateOf(PaymentMethodCode.CASH) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("ইমাম, জনবল ও বেতন", "Staff & Payroll"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canManage) {
                    item(key = "staff_actions") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = persons.isNotEmpty(),
                                onClick = { staffPersonId = persons.first().id; showAddStaff = true },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) { Text(tr("+ জনবল যুক্ত", "+ Add Staff")) }
                            FilledTonalButton(
                                enabled = staff.isNotEmpty(),
                                onClick = { vm.generateMonthlyPayroll(selectedYm) },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) { Text(tr("মাসিক বেতন তৈরি", "Build Payroll")) }
                        }
                    }
                }

                item(key = "roster_hdr") { SectionHeading(title = tr("মসজিদের জনবল", "Mosque Staff Roster")) }
                if (staff.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Badge,
                            title = tr("কোনো জনবল যুক্ত নেই", "No staff added yet"),
                            subtitle = tr("আগে সদস্য তালিকায় ব্যক্তি যোগ করে এখানে খতিব, ইমাম, মুয়াজ্জিন বা খাদিম হিসেবে নিয়োগ দিন।", "Add people in Directory first, then appoint as Imam, Muazzin, or Khadim.")
                        )
                    }
                } else {
                    items(staff, key = { it.staffId }) { st ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(st.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(st.designationBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        MoneyMath.formatMoney(st.monthlyBaseMinor + st.monthlyAllowanceMinor, currency, lang, useBn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(tr("মাসিক মোট", "Monthly Gross"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                }
                            }
                        }
                    }
                }

                item(key = "payroll_hdr") {
                    SectionHeading(title = tr("বেতন শিট (${vm.clock.formatYearMonthDisplay(selectedYm, lang, useBn)})", "Payroll Sheet ($selectedYm)"))
                }
                if (payroll.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Payments,
                            title = tr("এই মাসের বেতন শিট তৈরি হয়নি", "No payroll generated for this month"),
                            subtitle = tr("উপরের 'মাসিক বেতন তৈরি' বোতামে চাপুন। অনুমোদনের পর পরিশোধ করলে খতিয়ানে স্বয়ংক্রিয়ভাবে পোস্ট হবে।", "Tap 'Build Payroll', approve, then pay atomically into the ledger.")
                        )
                    }
                } else {
                    items(payroll, key = { it.payrollId }) { pr ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pr.personNameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(pr.designationBn, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    Text(
                                        tr("নীট প্রদেয়: ", "Net Payable: ") + MoneyMath.formatMoney(pr.netMinor, currency, lang, useBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPill(
                                    text = when (pr.status) {
                                        PayrollStatus.PAID -> tr("পরিশোধিত", "Paid")
                                        PayrollStatus.APPROVED -> tr("অনুমোদিত", "Approved")
                                        PayrollStatus.REVERSED -> tr("রিভার্সড", "Reversed")
                                        else -> tr("অপেক্ষমাণ", "Pending")
                                    },
                                    containerColor = when (pr.status) {
                                        PayrollStatus.PAID -> semantics.incomeContainer
                                        PayrollStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
                                        else -> semantics.warningContainer
                                    },
                                    contentColor = when (pr.status) {
                                        PayrollStatus.PAID -> semantics.income
                                        PayrollStatus.APPROVED -> MaterialTheme.colorScheme.primary
                                        else -> semantics.warning
                                    }
                                )
                            }
                            if (canManage && pr.status == PayrollStatus.PENDING) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { vm.approvePayroll(pr.payrollId) },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text(tr("বেতন অনুমোদন করুন", "Approve Payroll")) }
                            } else if (canManage && canPost && pr.status == PayrollStatus.APPROVED && assetAccounts.isNotEmpty() && funds.isNotEmpty() && mosque != null) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        payAssetId = assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.first().id
                                        payFundId = funds.firstOrNull { it.code == "GEN" }?.id ?: funds.first().id
                                        payMethod = PaymentMethodCode.CASH
                                        payingRun = pr
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text(tr("বেতন পরিশোধ ও খতিয়ানে পোস্ট করুন", "Pay & Post to Ledger")) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStaff && persons.isNotEmpty()) {
        val roles = listOf("খতিব", "পেশ ইমাম", "সিনিয়র ইমাম", "প্রধান মুয়াজ্জিন", "মুয়াজ্জিন", "খাদিম", "মক্তব শিক্ষক", "নিরাপত্তা প্রহরী")
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text(tr("নতুন জনবল নিয়োগ", "Appoint Staff Member")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        persons.forEach { p ->
                            FilterChip(selected = staffPersonId == p.id, onClick = { staffPersonId = p.id }, label = { Text(p.nameBn) })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roles.forEach { r ->
                            FilterChip(selected = designation == r, onClick = { designation = r }, label = { Text(r) })
                        }
                    }
                    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text(tr("পদবি *", "Designation *")) })
                    AmountInputField(value = baseSalaryText, onValueChange = { baseSalaryText = it }, label = tr("মূল মাসিক বেতন", "Monthly Base Salary"), currencyCode = currency)
                    AmountInputField(value = allowanceText, onValueChange = { allowanceText = it }, label = tr("ভাতা (ঐচ্ছিক)", "Allowance (Optional)"), currencyCode = currency)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val base = MoneyMath.parseToMinorOrNull(baseSalaryText, allowZero = true) ?: 0L
                    val allow = MoneyMath.parseToMinorOrNull(allowanceText, allowZero = true) ?: 0L
                    val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                    vm.addStaff(staffPersonId, designation, designation, base, allow, today) { showAddStaff = false }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }

    payingRun?.let { run ->
        AlertDialog(
            onDismissRequest = { payingRun = null },
            title = { Text(tr("বেতন পরিশোধ নিশ্চিত করুন", "Confirm Payroll Payment")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${run.personNameBn} (${run.designationBn}) • ${MoneyMath.formatMoney(run.netMinor, currency, lang, useBn)}", fontWeight = FontWeight.SemiBold)
                    Text(tr("কোন হিসাব থেকে পরিশোধ:", "Pay From Account:"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        assetAccounts.forEach { acc ->
                            FilterChip(selected = payAssetId == acc.id, onClick = { payAssetId = acc.id }, label = { Text(acc.nameBn) })
                        }
                    }
                    Text(tr("কোন তহবিল থেকে:", "From Fund:"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        funds.forEach { f ->
                            FilterChip(selected = payFundId == f.id, onClick = { payFundId = f.id }, label = { Text(f.nameBn) })
                        }
                    }
                    Text(tr("মাধ্যম:", "Method:"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethodCode.CASH, PaymentMethodCode.BANK, PaymentMethodCode.BKASH, PaymentMethodCode.NAGAD).forEach { m ->
                            FilterChip(selected = payMethod == m, onClick = { payMethod = m }, label = { Text(paymentMethodLabel(m, lang)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = payAssetId.isNotBlank() && payFundId.isNotBlank() && mosque != null,
                    onClick = {
                        vm.payPayroll(
                            payrollId = run.payrollId,
                            assetAccountId = payAssetId,
                            fundId = payFundId,
                            method = payMethod,
                            localDate = vm.clock.todayIso(mosque!!.zoneId)
                        ) { payingRun = null }
                    }
                ) { Text(tr("পরিশোধ করুন", "Confirm Pay")) }
            },
            dismissButton = { TextButton(onClick = { payingRun = null }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}
