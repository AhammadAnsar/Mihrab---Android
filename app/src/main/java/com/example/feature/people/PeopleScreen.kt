package com.example.feature.people

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

@Composable
fun PeopleScreen(
    vm: MihrabViewModel,
    onOpenPersonDetail: (String) -> Unit,
    onOpenPersonEditor: (String?) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val actor = session ?: return
    val canManage = actor.has(Permission.MANAGE_PEOPLE)

    var search by rememberSaveable { mutableStateOf("") }
    var roleFilter by rememberSaveable { mutableStateOf("") }

    val filtered = remember(persons, search, roleFilter) {
        val q = search.trim()
        persons.filter { p ->
            val matchQ = q.isBlank() ||
                p.nameBn.contains(q, ignoreCase = true) ||
                p.nameEn.contains(q, ignoreCase = true) ||
                p.phone.contains(q, ignoreCase = true) ||
                p.area.contains(q, ignoreCase = true)
            val matchR = roleFilter.isBlank() || p.rolesCsv.split(",").map { it.trim() }.contains(roleFilter)
            matchQ && matchR
        }
    }

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("people_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("সদস্য ও ব্যক্তি", "People Directory", "دليل الأعضاء"),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        if (persons.isNotEmpty()) {
                            Text(
                                text = tr(
                                    "মোট ${MoneyMath.formatDigits(persons.size.toString(), lang, useBn)} জন সক্রিয় ব্যক্তি",
                                    "${persons.size} active people",
                                    "${persons.size} شخص نشط"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }
                    if (canManage) {
                        FilledTonalButton(
                            onClick = { onOpenPersonEditor(null) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("add_person_button")
                        ) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("যুক্ত করুন", "Add", "إضافة"))
                        }
                    }
                }
            }

            item(key = "search_filters") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(tr("নাম, মোবাইল বা মহল্লা খুঁজুন…", "Search name, phone, or area…", "بحث بالاسم أو الهاتف…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = tr("মুছুন", "Clear", "مسح"))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("people_search_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "" to tr("সবাই", "All", "الكل"),
                        PersonRoleTag.MEMBER to personRoleLabel(PersonRoleTag.MEMBER, lang),
                        PersonRoleTag.DONOR to personRoleLabel(PersonRoleTag.DONOR, lang),
                        PersonRoleTag.COMMITTEE to personRoleLabel(PersonRoleTag.COMMITTEE, lang),
                        PersonRoleTag.STAFF to personRoleLabel(PersonRoleTag.STAFF, lang),
                        PersonRoleTag.VOLUNTEER to personRoleLabel(PersonRoleTag.VOLUNTEER, lang)
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = roleFilter == code,
                            onClick = { roleFilter = code },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.PeopleOutline,
                        title = tr("কোনো সদস্য পাওয়া যায়নি", "No people found", "لا يوجد أعضاء"),
                        subtitle = tr(
                            "দাতা, মাসিক চাঁদা সদস্য, কমিটি ও জনবল একই ডিরেক্টরিতে সংরক্ষণ করুন।",
                            "Manage donors, monthly contributors, committee, and staff in one directory.",
                            "أدر المتبرعين والأعضاء واللجنة والعاملين في دليل واحد."
                        ),
                        actionLabel = if (canManage && search.isBlank() && roleFilter.isBlank()) tr("প্রথম ব্যক্তি যুক্ত করুন", "Add First Person", "إضافة أول شخص") else null,
                        onAction = if (canManage && search.isBlank() && roleFilter.isBlank()) { { onOpenPersonEditor(null) } } else null
                    )
                }
            } else {
                item(key = "people_group") {
                    SanctuaryGroupPanel {
                        filtered.forEachIndexed { idx, person ->
                            val displayName = localizedPersonName(person.nameBn, person.nameEn, lang)
                            val rolesText = localizedPersonRoles(person.rolesCsv, lang)
                            val metaLine = listOf(person.phone, person.area, rolesText)
                                .filter { it.isNotBlank() }
                                .joinToString(" • ")

                            SanctuaryListRow(
                                title = displayName,
                                subtitle = metaLine.ifBlank { null },
                                leading = {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = displayName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                },
                                showChevron = true,
                                onClick = { onOpenPersonDetail(person.id) }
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

/**
 * Full-screen Sanctuary 3.0 Person Profile with 3 sections (Info | Dues | Ledger),
 * OS dialer handoff, edit action, and archive confirmation.
 */
@Composable
fun PersonDetailScreen(
    personId: String,
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onCollectContribution: (String) -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return

    val person = remember(persons, personId) { persons.firstOrNull { it.id == personId } }
    val personObs by remember(personId) { vm.getPersonObligations(personId) }.collectAsStateWithLifecycle(emptyList())
    val personEntries by remember(personId) { vm.getPersonEntries(personId) }.collectAsStateWithLifecycle(emptyList())

    val canManage = actor.has(Permission.MANAGE_PEOPLE)
    val canFinance = actor.has(Permission.VIEW_FINANCE_DETAIL)
    val contribEnabled = modules[ModuleKey.CONTRIBUTIONS.code] ?: ModuleKey.CONTRIBUTIONS.defaultEnabled
    val canCollect = contribEnabled && actor.has(Permission.MANAGE_CONTRIBUTIONS)
    val currency = mosque?.currencyCode ?: "BDT"

    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0=Info, 1=Dues, 2=Ledger
    var showArchiveConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = tr("ব্যক্তির প্রোফাইল", "Person Profile", "ملف الشخص"),
                onBack = onBack,
                actions = {
                    if (canManage && person != null) {
                        IconButton(
                            onClick = { onEdit(person.id) },
                            modifier = Modifier.testTag("person_detail_edit_btn")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = tr("সম্পাদনা", "Edit", "تعديل"))
                        }
                        IconButton(
                            onClick = { showArchiveConfirm = true },
                            modifier = Modifier.testTag("person_detail_archive_btn")
                        ) {
                            Icon(Icons.Outlined.Inventory2, contentDescription = tr("আর্কাইভ করুন", "Archive", "أرشفة"))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 680.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (person == null) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Person,
                        title = tr("ব্যক্তিটি পাওয়া যায়নি", "Person not found", "الشخص غير موجود"),
                        subtitle = tr("হয়তো এই রেকর্ডটি আর্কাইভ করা হয়েছে।", "This record may have been archived.", "قد يكون هذا السجل مؤرشفاً.")
                    )
                }
            } else {
                val displayName = localizedPersonName(person.nameBn, person.nameEn, lang)
                val rolesText = localizedPersonRoles(person.rolesCsv, lang)
                val totalOpenDues = personObs
                    .filter { it.remainingMinor > 0L && it.status != ObligationStatus.WAIVED }
                    .sumOf { it.remainingMinor }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .testTag("person_detail_screen"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Profile Summary Card
                    SanctuaryCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = displayName.take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(displayName, style = MaterialTheme.typography.titleLarge)
                                if (rolesText.isNotBlank()) {
                                    Text(rolesText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                val sub = listOf(person.phone, person.area).filter { it.isNotBlank() }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                }
                            }
                        }

                        if (person.phone.isNotBlank() || canCollect) {
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (person.phone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            try {
                                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${person.phone.trim()}"))
                                                context.startActivity(dialIntent)
                                            } catch (_: Exception) {
                                                vm.postMessage(trStatic(lang, "ডায়ালার খোলা যায়নি", "Unable to open dialer"))
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr("কল করুন", "Call", "اتصال"))
                                    }
                                }
                                if (canCollect) {
                                    FilledTonalButton(
                                        onClick = { onCollectContribution(person.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr("চাঁদা আদায়", "Collect Dues", "تحصيل"))
                                    }
                                }
                            }
                        }
                    }

                    // 3 Sections: Info | Dues | Ledger
                    val sections = if (canFinance) {
                        listOf(
                            0 to tr("পরিচিতি", "Info", "البيانات"),
                            1 to tr("চাঁদা", "Dues", "الاشتراكات"),
                            2 to tr("লেনদেন", "Ledger", "المعاملات")
                        )
                    } else {
                        listOf(0 to tr("পরিচিতি", "Info", "البيانات"))
                    }

                    if (sections.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sections.forEach { (idx, label) ->
                                val selected = selectedSection == idx
                                Surface(
                                    onClick = { selectedSection = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    border = if (selected) null else BorderStroke(1.dp, semantics.hairline),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    when (selectedSection) {
                        0 -> {
                            SanctuaryGroupPanel {
                                SanctuaryListRow(
                                    title = tr("নাম (বাংলা)", "Name (Bangla)", "الاسم"),
                                    subtitle = person.nameBn
                                )
                                if (person.nameEn.isNotBlank()) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    SanctuaryListRow(
                                        title = tr("ইংরেজি নাম", "English Name", "الاسم بالإنجليزية"),
                                        subtitle = person.nameEn
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                SanctuaryListRow(
                                    title = tr("মোবাইল নম্বর", "Phone", "الهاتف"),
                                    subtitle = person.phone.ifBlank { tr("উল্লেখ নেই", "Not provided", "غير محدد") }
                                )
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                SanctuaryListRow(
                                    title = tr("মহল্লা / ঠিকানা", "Locality / Area", "المنطقة"),
                                    subtitle = person.area.ifBlank { tr("উল্লেখ নেই", "Not provided", "غير محدد") }
                                )
                                HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                SanctuaryListRow(
                                    title = tr("ভূমিকা", "Roles", "الأدوار"),
                                    subtitle = rolesText.ifBlank { tr("সাধারণ", "General", "عام") }
                                )
                                if (person.notes.isNotBlank()) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    SanctuaryListRow(
                                        title = tr("নোট", "Notes", "ملاحظات"),
                                        subtitle = person.notes
                                    )
                                }
                            }
                        }
                        1 -> {
                            SanctuaryCard {
                                Text(tr("মোট বকেয়া চাঁদা", "Total Open Dues", "إجمالي المستحقات"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                                Text(
                                    MoneyMath.formatMoney(totalOpenDues, currency, lang, useBn),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (totalOpenDues > 0L) semantics.warning else semantics.income
                                )
                            }
                            if (personObs.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.ReceiptLong,
                                    title = tr("কোনো মাসিক চাঁদার রেকর্ড নেই", "No monthly dues recorded", "لا توجد اشتراكات"),
                                    subtitle = tr("হিসাব > মাসিক চাঁদা থেকে এই সদস্যের জন্য মাসিক পরিকল্পনা যুক্ত করা যাবে।", "Create a monthly plan under Accounts > Monthly Dues.", "أنشئ خطة شهرية من قسم الاشتراكات.")
                                )
                            } else {
                                SanctuaryGroupPanel {
                                    personObs.forEachIndexed { idx, ob ->
                                        val isOpen = ob.remainingMinor > 0L && ob.status != ObligationStatus.WAIVED
                                        SanctuaryListRow(
                                            title = vm.clock.formatYearMonthDisplay(ob.periodYm, lang, useBn),
                                            subtitle = tr("নির্ধারিত: ", "Due: ") + MoneyMath.formatMoney(ob.dueMinor, currency, lang, useBn) +
                                                " • " + tr("পরিশোধিত: ", "Paid: ") + MoneyMath.formatMoney(ob.paidMinor, currency, lang, useBn),
                                            trailing = {
                                                StatusPill(
                                                    text = when {
                                                        ob.status == ObligationStatus.WAIVED -> tr("মওকুফ", "Waived", "معفى")
                                                        isOpen -> tr("বকেয়া", "Open", "مستحق")
                                                        else -> tr("পরিশোধিত", "Paid", "مدفوع")
                                                    },
                                                    tone = when {
                                                        ob.status == ObligationStatus.WAIVED -> StatusTone.NEUTRAL
                                                        isOpen -> StatusTone.ATTENTION
                                                        else -> StatusTone.POSITIVE
                                                    }
                                                )
                                            }
                                        )
                                        if (idx < personObs.lastIndex) {
                                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            if (personEntries.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.MenuBook,
                                    title = tr("কোনো লেনদেন যুক্ত নেই", "No transactions linked", "لا توجد معاملات مرتبطة"),
                                    subtitle = tr("এই ব্যক্তির নামে কোনো দান বা চাঁদার রসিদ এখনো সংরক্ষিত হয়নি।", "No donations or contributions recorded for this person yet.", "لم تُسجل تبرعات أو اشتراكات لهذا الشخص بعد.")
                                )
                            } else {
                                SanctuaryGroupPanel {
                                    personEntries.forEachIndexed { idx, entry ->
                                        LedgerEntryRow(
                                            entry = entry,
                                            onClick = { onOpenEntryDetail(entry.id) }
                                        )
                                        if (idx < personEntries.lastIndex) {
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
    }

    if (showArchiveConfirm && person != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(tr("সদস্য আর্কাইভ করবেন?", "Archive Person?", "أرشفة الشخص؟")) },
            text = {
                Text(
                    tr(
                        "'${localizedPersonName(person.nameBn, person.nameEn, lang)}'-কে আর্কাইভ করলে তিনি সক্রিয় তালিকা থেকে সরে যাবেন, তবে তাঁর পূর্বের সকল হিসাব ও রসিদ অপরিবর্তিত থাকবে।",
                        "Archiving hides them from active lists while preserving all past receipts and ledger history.",
                        "الأرشفة تخفي الشخص من القائمة النشطة مع الحفاظ على جميع السجلات السابقة."
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                    onClick = {
                        vm.archivePerson(person.id) {
                            showArchiveConfirm = false
                            onBack()
                        }
                    }
                ) { Text(tr("আর্কাইভ করুন", "Archive", "أرشفة")) }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text(tr("বাতিল", "Cancel", "إلغاء")) }
            }
        )
    }
}

/**
 * Full-screen Sanctuary 3.0 Person Add/Edit screen with duplicate warning,
 * localized role tags, sticky save bar above IME, and unsaved-changes confirmation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonEditorScreen(
    personId: String?,
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current
    val persons by vm.persons.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val existing = remember(persons, personId) {
        if (personId.isNullOrBlank()) null else persons.firstOrNull { it.id == personId }
    }

    var nameBn by rememberSaveable(personId) { mutableStateOf(existing?.nameBn ?: "") }
    var nameEn by rememberSaveable(personId) { mutableStateOf(existing?.nameEn ?: "") }
    var phone by rememberSaveable(personId) { mutableStateOf(existing?.phone ?: "") }
    var area by rememberSaveable(personId) { mutableStateOf(existing?.area ?: "") }
    var notes by rememberSaveable(personId) { mutableStateOf(existing?.notes ?: "") }
    val selectedRoles = remember(personId) {
        mutableStateListOf<String>().apply {
            val init = existing?.rolesCsv?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
            if (init.isEmpty()) add(PersonRoleTag.MEMBER) else addAll(init)
        }
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = nameBn != (existing?.nameBn ?: "") ||
        nameEn != (existing?.nameEn ?: "") ||
        phone != (existing?.phone ?: "") ||
        area != (existing?.area ?: "") ||
        notes != (existing?.notes ?: "")

    val possibleDuplicate = remember(persons, nameBn, phone, personId) {
        val cleanName = nameBn.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length < 3 && cleanPhone.length < 6) null
        else persons.firstOrNull { p ->
            p.id != personId && (
                (cleanPhone.length >= 6 && p.phone.trim() == cleanPhone) ||
                    (cleanName.length >= 3 && p.nameBn.trim().equals(cleanName, ignoreCase = true))
                )
        }
    }

    fun handleBack() {
        if (isDirty) showDiscardDialog = true else onBack()
    }
    BackHandler(onBack = ::handleBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = if (existing == null) tr("নতুন ব্যক্তি যুক্ত করুন", "Add Person", "إضافة شخص")
                else tr("ব্যক্তির তথ্য সম্পাদনা", "Edit Person", "تعديل الشخص"),
                onBack = ::handleBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                PrimaryActionButton(
                    text = tr("সংরক্ষণ করুন", "Save Person", "حفظ"),
                    loading = busy,
                    icon = Icons.Outlined.Check,
                    onClick = {
                        if (nameBn.trim().length < 2) {
                            errorMsg = trStatic(lang, "অনুগ্রহ করে নাম লিখুন", "Please enter a name", "يرجى إدخال الاسم")
                        } else {
                            errorMsg = null
                            vm.savePerson(
                                existingId = existing?.id,
                                nameBn = nameBn,
                                nameEn = nameEn,
                                phone = phone,
                                area = area,
                                roles = selectedRoles.toSet().ifEmpty { setOf(PersonRoleTag.MEMBER) },
                                notes = notes
                            ) { onSaved() }
                        }
                    },
                    testTag = "person_save_button"
                )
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

                if (possibleDuplicate != null) {
                    Surface(
                        color = semantics.warningContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = semantics.warning)
                            Text(
                                text = tr(
                                    "একই নাম বা নম্বরের ব্যক্তি আগে থেকেই আছেন: ${localizedPersonName(possibleDuplicate.nameBn, possibleDuplicate.nameEn, lang)}",
                                    "A similar person already exists: ${localizedPersonName(possibleDuplicate.nameBn, possibleDuplicate.nameEn, lang)}",
                                    "يوجد شخص مشابه بالفعل: ${localizedPersonName(possibleDuplicate.nameBn, possibleDuplicate.nameEn, lang)}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.warning
                            )
                        }
                    }
                }

                SanctuaryCard {
                    OutlinedTextField(
                        value = nameBn,
                        onValueChange = { nameBn = it; errorMsg = null },
                        label = { Text(tr("নাম (বাংলায়) *", "Full Name *", "الاسم *")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("person_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text(tr("ইংরেজি নাম (ঐচ্ছিক)", "English Name (Optional)", "الاسم بالإنجليزية")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(tr("মোবাইল নম্বর (ঐচ্ছিক)", "Phone Number (Optional)", "رقم الهاتف")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it },
                        label = { Text(tr("মহল্লা / পাড়া / ঠিকানা", "Locality / Area", "المنطقة / العنوان")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SanctuaryCard {
                    Text(tr("ভূমিকা নির্বাচন করুন", "Roles", "الأدوار"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            PersonRoleTag.MEMBER,
                            PersonRoleTag.DONOR,
                            PersonRoleTag.COMMITTEE,
                            PersonRoleTag.STAFF,
                            PersonRoleTag.VOLUNTEER
                        ).forEach { code ->
                            val has = selectedRoles.contains(code)
                            FilterChip(
                                selected = has,
                                onClick = { if (has) selectedRoles.remove(code) else selectedRoles.add(code) },
                                label = { Text(personRoleLabel(code, lang)) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(tr("অতিরিক্ত নোট (ঐচ্ছিক)", "Notes (Optional)", "ملاحظات")) },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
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
