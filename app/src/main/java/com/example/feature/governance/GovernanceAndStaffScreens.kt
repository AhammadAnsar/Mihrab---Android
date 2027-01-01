package com.example.feature.governance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.CommitteeMeetingEntity
import com.example.core.database.PayrollDetailRow
import com.example.core.designsystem.*
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

private enum class CommitteeSubView { MAIN, MEETING_DETAIL, NEW_TERM, ADD_MEMBER, NEW_MEETING }
private enum class StaffSubView { MAIN, ADD_STAFF, PAY_PAYROLL }

@Composable
fun CommitteeScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val terms by vm.committeeTerms.collectAsStateWithLifecycle()
    val members by vm.committeeMembers.collectAsStateWithLifecycle()
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val persons by vm.persons.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_COMMITTEE) == true

    var subView by rememberSaveable { mutableStateOf(CommitteeSubView.MAIN) }
    var selectedTermId by rememberSaveable(terms) { mutableStateOf(terms.firstOrNull()?.id ?: "") }
    var showTermPicker by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var selectedMeetingId by rememberSaveable { mutableStateOf<String?>(null) }

    // Form states
    var termTitle by rememberSaveable { mutableStateOf("২০২৬–২০২৮ কার্যকরী কমিটি") }
    var termStart by rememberSaveable { mutableStateOf("2026-01-01") }
    var termEnd by rememberSaveable { mutableStateOf("2028-12-31") }

    var memberPersonId by rememberSaveable { mutableStateOf("") }
    var memberPosition by rememberSaveable { mutableStateOf("সভাপতি") }
    var showMemberPersonPicker by remember { mutableStateOf(false) }

    var meetingTitle by rememberSaveable { mutableStateOf("") }
    var meetingAgenda by rememberSaveable { mutableStateOf("") }
    var meetingMinutes by rememberSaveable { mutableStateOf("") }
    var meetingResolutions by rememberSaveable { mutableStateOf("") }
    var meetingAttendees by rememberSaveable { mutableStateOf("7") }

    fun handleBack() {
        if (subView != CommitteeSubView.MAIN) subView = CommitteeSubView.MAIN else onBack()
    }
    BackHandler(onBack = ::handleBack)

    val activeTerm = remember(terms, selectedTermId) {
        terms.firstOrNull { it.id == selectedTermId } ?: terms.firstOrNull()
    }
    val activeTermMembers = remember(members, activeTerm) {
        if (activeTerm == null) emptyList() else members.filter { it.termId == activeTerm.id }
    }

    when (subView) {
        CommitteeSubView.MEETING_DETAIL -> {
            val mt = meetings.firstOrNull { it.id == selectedMeetingId }
            MeetingDetailSubScreen(meeting = mt, vm = vm, onBack = { subView = CommitteeSubView.MAIN })
            return
        }
        CommitteeSubView.NEW_TERM -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("নতুন কমিটি মেয়াদ", "New Committee Term", "فترة لجنة جديدة"), onBack = { subView = CommitteeSubView.MAIN }) },
                bottomBar = {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("মেয়াদ সংরক্ষণ করুন", "Save Term", "حفظ الفترة"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            enabled = termTitle.trim().length >= 2,
                            onClick = {
                                vm.createCommitteeTerm(termTitle, termStart, termEnd, "সাধারণ সভা / শূরা") {
                                    subView = CommitteeSubView.MAIN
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
                            OutlinedTextField(
                                value = termTitle,
                                onValueChange = { termTitle = it },
                                label = { Text(tr("মেয়াদের শিরোনাম *", "Term Title *", "عنوان الفترة *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = termStart,
                                    onValueChange = { termStart = it },
                                    label = { Text(tr("শুরুর তারিখ", "Start Date", "تاريخ البدء")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = termEnd,
                                    onValueChange = { termEnd = it },
                                    label = { Text(tr("শেষের তারিখ", "End Date", "تاريخ الانتهاء")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            return
        }
        CommitteeSubView.ADD_MEMBER -> {
            val standardPositions = listOf("সভাপতি", "সহ-সভাপতি", "সাধারণ সম্পাদক", "অর্থ সম্পাদক / কোষাধ্যক্ষ", "সহ-সম্পাদক", "ইমাম (পদাধিকারবলে)", "সদস্য")
            val selectedPerson = persons.firstOrNull { it.id == memberPersonId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("কমিটিতে পদবি যুক্ত", "Assign Committee Role", "تعيين عضو لجنة"), onBack = { subView = CommitteeSubView.MAIN }) },
                bottomBar = {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("দায়িত্ব সংরক্ষণ করুন", "Save Assignment", "حفظ التعيين"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            enabled = activeTerm != null && memberPersonId.isNotBlank() && memberPosition.isNotBlank(),
                            onClick = {
                                val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                                vm.addCommitteeMember(activeTerm!!.id, memberPersonId, memberPosition, memberPosition, today) {
                                    subView = CommitteeSubView.MAIN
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
                            PickerTriggerField(
                                label = tr("ব্যক্তি নির্বাচন *", "Person *", "الشخص *"),
                                value = selectedPerson?.let { localizedPersonName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                placeholder = tr("ব্যক্তি বেছে নিন", "Select person"),
                                onClick = { showMemberPersonPicker = true }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(tr("প্রচলিত পদবি", "Standard Positions", "المناصب"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                standardPositions.forEach { pos ->
                                    FilterChip(
                                        selected = memberPosition == pos,
                                        onClick = { memberPosition = pos },
                                        label = { Text(pos) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = memberPosition,
                                onValueChange = { memberPosition = it },
                                label = { Text(tr("পদবির নাম *", "Position Title *", "المسمى *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            if (showMemberPersonPicker) {
                SearchablePickerSheet(
                    title = tr("ব্যক্তি নির্বাচন করুন", "Select Person", "اختر شخصاً"),
                    options = persons.map { PickerOption(it.id, localizedPersonName(it.nameBn, it.nameEn, lang), it.phone) },
                    selectedId = memberPersonId,
                    onSelect = { memberPersonId = it; showMemberPersonPicker = false },
                    onDismiss = { showMemberPersonPicker = false }
                )
            }
            return
        }
        CommitteeSubView.NEW_MEETING -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("নতুন কমিটি মিটিং", "Record Meeting", "تسجيل اجتماع"), onBack = { subView = CommitteeSubView.MAIN }) },
                bottomBar = {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("কার্যবিবরণী সংরক্ষণ করুন", "Save Meeting Minutes", "حفظ المحضر"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            enabled = meetingTitle.trim().length >= 2,
                            onClick = {
                                val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                                vm.saveMeeting(
                                    termId = activeTerm?.id,
                                    date = today,
                                    title = meetingTitle,
                                    attendees = meetingAttendees.toIntOrNull() ?: 0,
                                    agenda = meetingAgenda,
                                    minutes = meetingMinutes.ifBlank { meetingAgenda },
                                    resolutions = meetingResolutions,
                                    approve = true
                                ) {
                                    meetingTitle = ""; meetingAgenda = ""; meetingMinutes = ""; meetingResolutions = ""
                                    subView = CommitteeSubView.MAIN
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
                            OutlinedTextField(
                                value = meetingTitle,
                                onValueChange = { meetingTitle = it },
                                label = { Text(tr("সভার শিরোনাম *", "Meeting Title *", "عنوان الاجتماع *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = meetingAttendees,
                                onValueChange = { meetingAttendees = it.filter { c -> c.isDigit() } },
                                label = { Text(tr("উপস্থিত সদস্য সংখ্যা", "Attendees Count", "عدد الحضور")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = meetingAgenda,
                                onValueChange = { meetingAgenda = it },
                                label = { Text(tr("আলোচ্যসূচি", "Agenda", "جدول الأعمال")) },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = meetingMinutes,
                                onValueChange = { meetingMinutes = it },
                                label = { Text(tr("আলোচনার সারসংক্ষেপ (ঐচ্ছিক)", "Minutes (Optional)", "ملخص النقاش")) },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = meetingResolutions,
                                onValueChange = { meetingResolutions = it },
                                label = { Text(tr("গৃহীত সিদ্ধান্ত", "Resolutions", "القرارات")) },
                                minLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            return
        }
        CommitteeSubView.MAIN -> Unit
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = tr("কমিটি ও মিটিং", "Committee & Meetings", "اللجنة والاجتماعات"),
                onBack = onBack,
                actions = {
                    if (canManage) {
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = tr("আরও অপশন", "More options", "المزيد"))
                            }
                            DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(tr("নতুন মেয়াদ তৈরি", "Create Term", "فترة جديدة")) },
                                    leadingIcon = { Icon(Icons.Outlined.DateRange, contentDescription = null) },
                                    onClick = { showOverflowMenu = false; subView = CommitteeSubView.NEW_TERM }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("কমিটিতে পদবি যুক্ত", "Assign Office Bearer", "إضافة عضو للجنة")) },
                                    leadingIcon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                                    enabled = terms.isNotEmpty() && persons.isNotEmpty(),
                                    onClick = {
                                        showOverflowMenu = false
                                        memberPersonId = persons.firstOrNull()?.id ?: ""
                                        subView = CommitteeSubView.ADD_MEMBER
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (canManage) {
                    item(key = "primary_cta") {
                        PrimaryActionButton(
                            text = if (terms.isEmpty()) tr("কমিটি মেয়াদ তৈরি করুন", "Create Committee Term", "إنشاء فترة لجنة")
                            else tr("নতুন মিটিং ও সিদ্ধান্ত লিখুন", "Record Committee Meeting", "تسجيل اجتماع لجنة"),
                            icon = if (terms.isEmpty()) Icons.Outlined.Groups else Icons.Outlined.EventNote,
                            onClick = {
                                subView = if (terms.isEmpty()) CommitteeSubView.NEW_TERM else CommitteeSubView.NEW_MEETING
                            }
                        )
                    }
                }

                item(key = "term_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(
                            title = tr("কমিটি মেয়াদ ও দায়িত্বশীল", "Committee Term & Office Bearers", "فترة اللجنة والأعضاء"),
                            actionLabel = if (canManage && terms.isNotEmpty() && persons.isNotEmpty()) tr("+ দায়িত্বশীল", "+ Member", "+ عضو") else null,
                            onAction = if (canManage && terms.isNotEmpty() && persons.isNotEmpty()) {
                                {
                                    memberPersonId = persons.firstOrNull()?.id ?: ""
                                    subView = CommitteeSubView.ADD_MEMBER
                                }
                            } else null
                        )

                        if (activeTerm == null) {
                            EmptyStateCard(
                                icon = Icons.Outlined.Groups,
                                title = tr("কোনো কমিটি মেয়াদ যুক্ত নেই", "No committee term configured", "لا توجد فترة لجنة"),
                                subtitle = tr("মসজিদ ব্যবস্থাপনা কমিটির মেয়াদ ও পদবি যুক্ত করুন।", "Create a committee term and assign office bearers.", "أنشئ فترة للجنة وعيّن الأعضاء.")
                            )
                        } else {
                            if (terms.size > 1) {
                                PickerTriggerField(
                                    label = tr("মেয়াদ নির্বাচন", "Selected Term", "الفترة"),
                                    value = activeTerm.title,
                                    placeholder = activeTerm.title,
                                    onClick = { showTermPicker = true }
                                )
                            }
                            SanctuaryCard {
                                Text(activeTerm.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${activeTerm.startDate} → ${activeTerm.endDate} • ${activeTerm.appointmentMethod}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.mutedText
                                )
                                if (activeTermMembers.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    activeTermMembers.forEachIndexed { idx, m ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(m.personNameBn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(m.positionBn, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (idx < activeTermMembers.lastIndex) {
                                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "meetings_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("সভা ও কার্যবিবরণী", "Meetings & Resolutions", "الاجتماعات والقرارات"))
                        if (meetings.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.EventNote,
                                title = tr("কোনো মিটিং রেকর্ড নেই", "No meetings recorded", "لا توجد اجتماعات"),
                                subtitle = tr("কমিটি সভার আলোচ্যসূচি ও গৃহীত সিদ্ধান্ত এখানে সংরক্ষণ করুন।", "Record committee agendas, minutes, and resolutions.", "سجل جدول الأعمال والقرارات هنا.")
                            )
                        } else {
                            SanctuaryGroupPanel {
                                meetings.forEachIndexed { idx, mt ->
                                    SanctuaryListRow(
                                        title = mt.title,
                                        subtitle = "${vm.clock.formatDateDisplay(mt.meetingDate, lang, useBn)} • ${tr("উপস্থিতি", "Attendees")}: ${MoneyMath.formatDigits(mt.attendeesCount.toString(), lang, useBn)}",
                                        trailing = {
                                            StatusPill(
                                                text = if (mt.status == "APPROVED") tr("অনুমোদিত", "Approved", "معتمد") else tr("খসড়া", "Draft", "مسودة"),
                                                tone = if (mt.status == "APPROVED") StatusTone.POSITIVE else StatusTone.ATTENTION
                                            )
                                        },
                                        showChevron = true,
                                        onClick = {
                                            selectedMeetingId = mt.id
                                            subView = CommitteeSubView.MEETING_DETAIL
                                        }
                                    )
                                    if (idx < meetings.lastIndex) {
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

    if (showTermPicker) {
        SearchablePickerSheet(
            title = tr("কমিটি মেয়াদ নির্বাচন", "Select Term", "اختر الفترة"),
            options = terms.map { PickerOption(it.id, it.title, "${it.startDate} → ${it.endDate}") },
            selectedId = activeTerm?.id,
            onSelect = { selectedTermId = it; showTermPicker = false },
            onDismiss = { showTermPicker = false }
        )
    }
}

@Composable
private fun MeetingDetailSubScreen(
    meeting: CommitteeMeetingEntity?,
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MihrabSubTopBar(title = tr("সভার কার্যবিবরণী", "Meeting Minutes", "محضر الاجتماع"), onBack = onBack) }
    ) { pad ->
        CenteredResponsiveContainer(maxWidth = 640.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
            if (meeting == null) {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventNote,
                        title = tr("মিটিং পাওয়া যায়নি", "Meeting not found"),
                        subtitle = ""
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SanctuaryCard {
                        StatusPill(
                            text = if (meeting.status == "APPROVED") tr("অনুমোদিত", "Approved", "معتمد") else tr("খসড়া", "Draft", "مسودة"),
                            tone = if (meeting.status == "APPROVED") StatusTone.POSITIVE else StatusTone.ATTENTION
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(meeting.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${vm.clock.formatDateDisplay(meeting.meetingDate, lang, useBn)} • ${tr("উপস্থিতি", "Attendees")}: ${MoneyMath.formatDigits(meeting.attendeesCount.toString(), lang, useBn)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                    }

                    SanctuaryGroupPanel {
                        if (meeting.agenda.isNotBlank()) {
                            SanctuaryListRow(title = tr("আলোচ্যসূচি", "Agenda", "جدول الأعمال"), subtitle = meeting.agenda)
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        }
                        if (meeting.minutes.isNotBlank() && meeting.minutes != meeting.agenda) {
                            SanctuaryListRow(title = tr("আলোচনা", "Minutes", "النقاش"), subtitle = meeting.minutes)
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        }
                        SanctuaryListRow(
                            title = tr("গৃহীত সিদ্ধান্ত", "Resolutions", "القرارات"),
                            subtitle = meeting.resolutions.ifBlank { tr("কোনো সিদ্ধান্ত উল্লেখ নেই", "No resolutions recorded", "لا توجد قرارات") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StaffPayrollScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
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
    val busy by vm.busy.collectAsStateWithLifecycle()

    val canManage = session?.has(Permission.MANAGE_STAFF_PAYROLL) == true
    val canPost = session?.has(Permission.POST_FINANCE) == true
    val currency = mosque?.currencyCode ?: "BDT"
    val assetAccounts = remember(accounts) { accounts.filter { it.type == AccountType.ASSET && it.active } }

    var selectedSegment by rememberSaveable { mutableIntStateOf(0) } // 0=Roster, 1=Payroll
    var subView by rememberSaveable { mutableStateOf(StaffSubView.MAIN) }

    // Add Staff editor state
    var staffPersonId by rememberSaveable { mutableStateOf("") }
    var designation by rememberSaveable { mutableStateOf("পেশ ইমাম") }
    var baseSalaryText by rememberSaveable { mutableStateOf("12000") }
    var allowanceText by rememberSaveable { mutableStateOf("2000") }
    var showStaffPersonPicker by remember { mutableStateOf(false) }

    // Pay Payroll editor state
    var payingRunId by rememberSaveable { mutableStateOf<String?>(null) }
    val payingRun: PayrollDetailRow? = remember(payroll, payingRunId) { payroll.firstOrNull { it.payrollId == payingRunId } }
    var payAssetId by rememberSaveable(assetAccounts) { mutableStateOf(assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.firstOrNull()?.id ?: "") }
    var payFundId by rememberSaveable(funds) { mutableStateOf(funds.firstOrNull { it.code == "GEN" }?.id ?: funds.firstOrNull()?.id ?: "") }
    var payMethod by rememberSaveable { mutableStateOf(PaymentMethodCode.CASH) }
    var activePayPicker by remember { mutableStateOf<String?>(null) }

    fun handleBack() {
        if (subView != StaffSubView.MAIN) subView = StaffSubView.MAIN else onBack()
    }
    BackHandler(onBack = ::handleBack)

    when (subView) {
        StaffSubView.ADD_STAFF -> {
            val roles = listOf("খতিব", "পেশ ইমাম", "সিনিয়র ইমাম", "প্রধান মুয়াজ্জিন", "মুয়াজ্জিন", "খাদিম", "মক্তব শিক্ষক", "নিরাপত্তা প্রহরী")
            val selectedPerson = persons.firstOrNull { it.id == staffPersonId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("নতুন জনবল নিয়োগ", "Appoint Staff", "تعيين موظف"), onBack = { subView = StaffSubView.MAIN }) },
                bottomBar = {
                    StickyBottomActionBar {
                        PrimaryActionButton(
                            text = tr("নিয়োগ সংরক্ষণ করুন", "Save Staff", "حفظ الموظف"),
                            loading = busy,
                            icon = Icons.Outlined.Check,
                            enabled = staffPersonId.isNotBlank() && designation.isNotBlank(),
                            onClick = {
                                val base = MoneyMath.parseToMinorOrNull(baseSalaryText, allowZero = true) ?: 0L
                                val allow = MoneyMath.parseToMinorOrNull(allowanceText, allowZero = true) ?: 0L
                                val today = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "2026-01-01"
                                vm.addStaff(staffPersonId, designation, designation, base, allow, today) {
                                    subView = StaffSubView.MAIN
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
                            PickerTriggerField(
                                label = tr("ব্যক্তি *", "Person *", "الشخص *"),
                                value = selectedPerson?.let { localizedPersonName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                placeholder = tr("ব্যক্তি নির্বাচন করুন", "Select person"),
                                onClick = { showStaffPersonPicker = true }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(tr("প্রচলিত পদবি", "Common Designations", "المسميات"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                roles.forEach { r ->
                                    FilterChip(
                                        selected = designation == r,
                                        onClick = { designation = r },
                                        label = { Text(r) },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = designation,
                                onValueChange = { designation = it },
                                label = { Text(tr("পদবি *", "Designation *", "المسمى *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            AmountInputField(value = baseSalaryText, onValueChange = { baseSalaryText = it }, label = tr("মূল মাসিক বেতন", "Monthly Base Salary", "الراتب الأساسي"), currencyCode = currency)
                            Spacer(Modifier.height(10.dp))
                            AmountInputField(value = allowanceText, onValueChange = { allowanceText = it }, label = tr("ভাতা (ঐচ্ছিক)", "Allowance (Optional)", "البدل"), currencyCode = currency)
                        }
                    }
                }
            }
            if (showStaffPersonPicker) {
                SearchablePickerSheet(
                    title = tr("ব্যক্তি নির্বাচন করুন", "Select Person", "اختر شخصاً"),
                    options = persons.map { PickerOption(it.id, localizedPersonName(it.nameBn, it.nameEn, lang), it.phone) },
                    selectedId = staffPersonId,
                    onSelect = { staffPersonId = it; showStaffPersonPicker = false },
                    onDismiss = { showStaffPersonPicker = false }
                )
            }
            return
        }
        StaffSubView.PAY_PAYROLL -> {
            val run = payingRun
            val payAcc = assetAccounts.firstOrNull { it.id == payAssetId }
            val payFund = funds.firstOrNull { it.id == payFundId }
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = { MihrabSubTopBar(title = tr("বেতন পরিশোধ", "Pay Payroll", "دفع الراتب"), onBack = { subView = StaffSubView.MAIN }) },
                bottomBar = {
                    if (run != null) {
                        StickyBottomActionBar {
                            PrimaryActionButton(
                                text = tr("পরিশোধ ও খতিয়ানে পোস্ট করুন", "Confirm Pay & Post", "تأكيد الدفع والترحيل"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                enabled = payAssetId.isNotBlank() && payFundId.isNotBlank() && mosque != null,
                                onClick = {
                                    vm.payPayroll(
                                        payrollId = run.payrollId,
                                        assetAccountId = payAssetId,
                                        fundId = payFundId,
                                        method = payMethod,
                                        localDate = vm.clock.todayIso(mosque!!.zoneId)
                                    ) {
                                        payingRunId = null
                                        subView = StaffSubView.MAIN
                                    }
                                }
                            )
                        }
                    }
                }
            ) { pad ->
                CenteredResponsiveContainer(maxWidth = 620.dp, modifier = Modifier.fillMaxSize().padding(pad)) {
                    if (run != null) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SanctuaryCard {
                                Text(run.personNameBn, style = MaterialTheme.typography.titleLarge)
                                Text(run.designationBn, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    MoneyMath.formatMoney(run.netMinor, currency, lang, useBn),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SanctuaryCard {
                                PickerTriggerField(
                                    label = tr("কোন হিসাব থেকে পরিশোধ", "Pay From Account", "الدفع من حساب"),
                                    value = payAcc?.let { localizedAccountName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("হিসাব বেছে নিন", "Select account"),
                                    onClick = { activePayPicker = "ACCOUNT" }
                                )
                                Spacer(Modifier.height(10.dp))
                                PickerTriggerField(
                                    label = tr("তহবিল", "Fund", "الصندوق"),
                                    value = payFund?.let { localizedFundName(it.nameBn, it.nameEn, lang) }.orEmpty(),
                                    placeholder = tr("তহবিল বেছে নিন", "Select fund"),
                                    onClick = { activePayPicker = "FUND" }
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(tr("মাধ্যম", "Method", "الطريقة"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(PaymentMethodCode.CASH, PaymentMethodCode.BANK, PaymentMethodCode.BKASH, PaymentMethodCode.NAGAD).forEach { m ->
                                        FilterChip(
                                            selected = payMethod == m,
                                            onClick = { payMethod = m },
                                            label = { Text(paymentMethodLabel(m, lang)) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            when (activePayPicker) {
                "ACCOUNT" -> SearchablePickerSheet(
                    title = tr("হিসাব নির্বাচন করুন", "Select Account"),
                    options = assetAccounts.map { PickerOption(it.id, localizedAccountName(it.nameBn, it.nameEn, lang), it.code) },
                    selectedId = payAssetId,
                    onSelect = { payAssetId = it; activePayPicker = null },
                    onDismiss = { activePayPicker = null }
                )
                "FUND" -> SearchablePickerSheet(
                    title = tr("তহবিল নির্বাচন করুন", "Select Fund"),
                    options = funds.map { PickerOption(it.id, localizedFundName(it.nameBn, it.nameEn, lang)) },
                    selectedId = payFundId,
                    onSelect = { payFundId = it; activePayPicker = null },
                    onDismiss = { activePayPicker = null }
                )
            }
            return
        }
        StaffSubView.MAIN -> Unit
    }

    val totalMonthlyRoster = remember(staff) { staff.sumOf { it.monthlyBaseMinor + it.monthlyAllowanceMinor } }
    val totalPayrollNet = remember(payroll) { payroll.sumOf { it.netMinor } }
    val paidPayrollNet = remember(payroll) { payroll.filter { it.status == PayrollStatus.PAID }.sumOf { it.netMinor } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MihrabSubTopBar(title = tr("জনবল ও বেতন", "Staff & Payroll", "العاملون والرواتب"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 2-Segment Switcher: Roster | Monthly Payroll
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to tr("জনবল (${MoneyMath.formatDigits(staff.size.toString(), lang, useBn)})", "Roster (${staff.size})", "العاملون (${staff.size})"),
                        1 to tr("মাসিক বেতন", "Monthly Payroll", "الرواتب الشهرية")
                    ).forEach { (idx, label) ->
                        val selected = selectedSegment == idx
                        Surface(
                            onClick = { selectedSegment = idx },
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

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedSegment == 0) {
                        item(key = "roster_summary") {
                            SanctuaryCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(tr("মোট মাসিক বেতন ব্যয়", "Monthly Gross Payroll", "إجمالي الرواتب"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText)
                                        Text(
                                            MoneyMath.formatMoney(totalMonthlyRoster, currency, lang, useBn),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (canManage && persons.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = {
                                                staffPersonId = persons.first().id
                                                subView = StaffSubView.ADD_STAFF
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) { Text(tr("+ নিয়োগ", "+ Appoint", "+ تعيين")) }
                                    }
                                }
                            }
                        }

                        if (staff.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Badge,
                                    title = tr("কোনো জনবল যুক্ত নেই", "No staff appointed yet", "لا يوجد عاملون"),
                                    subtitle = tr("আগে সদস্য তালিকায় ব্যক্তি যোগ করে এখানে ইমাম, মুয়াজ্জিন বা খাদিম হিসেবে নিয়োগ দিন।", "Add people in Directory first, then appoint as Imam, Muazzin, or Khadim.", "أضف الأشخاص في الدليل أولاً ثم عيّنهم.")
                                )
                            }
                        } else {
                            item(key = "roster_group") {
                                SanctuaryGroupPanel {
                                    staff.forEachIndexed { idx, st ->
                                        SanctuaryListRow(
                                            title = st.nameBn,
                                            subtitle = st.designationBn,
                                            trailing = {
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        MoneyMath.formatMoney(st.monthlyBaseMinor + st.monthlyAllowanceMinor, currency, lang, useBn),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(tr("মাসিক", "Monthly", "شهري"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                                }
                                            }
                                        )
                                        if (idx < staff.lastIndex) {
                                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Monthly Payroll Segment
                        item(key = "payroll_summary") {
                            SanctuaryCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tr("বেতনের মাস", "Payroll Month", "شهر الراتب"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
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
                                        Text(tr("মোট প্রদেয়", "Total Payable", "المستحق"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                        Text(MoneyMath.formatMoney(totalPayrollNet, currency, lang, useBn), style = MaterialTheme.typography.titleLarge)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(tr("পরিশোধিত", "Paid", "المدفوع"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                        Text(MoneyMath.formatMoney(paidPayrollNet, currency, lang, useBn), style = MaterialTheme.typography.titleLarge, color = semantics.income)
                                    }
                                }
                                if (canManage && staff.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    FilledTonalButton(
                                        onClick = { vm.generateMonthlyPayroll(selectedYm) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                    ) { Text(tr("এই মাসের বেতন শিট তৈরি করুন", "Generate Monthly Payroll", "إنشاء كشف الرواتب")) }
                                }
                            }
                        }

                        if (payroll.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Payments,
                                    title = tr("এই মাসের বেতন শিট তৈরি হয়নি", "No payroll generated for this month", "لم يُنشأ كشف رواتب لهذا الشهر"),
                                    subtitle = tr("বেতন শিট তৈরি করে অনুমোদন ও পরিশোধ করলে খতিয়ানে স্বয়ংক্রিয়ভাবে পোস্ট হবে।", "Generate, approve, then pay atomically into the ledger.", "أنشئ الكشف واعتمد الرواتب ثم ادفعها.")
                                )
                            }
                        } else {
                            payroll.forEach { pr ->
                                item(key = pr.payrollId) {
                                    SanctuaryCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pr.personNameBn, style = MaterialTheme.typography.titleMedium)
                                                Text(pr.designationBn, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                                Text(
                                                    MoneyMath.formatMoney(pr.netMinor, currency, lang, useBn),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            StatusPill(
                                                text = payrollStatusLabel(pr.status, lang),
                                                tone = when (pr.status) {
                                                    PayrollStatus.PAID -> StatusTone.POSITIVE
                                                    PayrollStatus.APPROVED -> StatusTone.NEUTRAL
                                                    PayrollStatus.REVERSED -> StatusTone.CRITICAL
                                                    else -> StatusTone.ATTENTION
                                                }
                                            )
                                        }
                                        if (canManage && pr.status == PayrollStatus.PENDING) {
                                            Spacer(Modifier.height(10.dp))
                                            OutlinedButton(
                                                onClick = { vm.approvePayroll(pr.payrollId) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                            ) { Text(tr("বেতন অনুমোদন করুন", "Approve Payroll", "اعتماد الراتب")) }
                                        } else if (canManage && canPost && pr.status == PayrollStatus.APPROVED && assetAccounts.isNotEmpty() && funds.isNotEmpty() && mosque != null) {
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = {
                                                    payAssetId = assetAccounts.firstOrNull { it.subtype == AccountSubtype.CASH }?.id ?: assetAccounts.first().id
                                                    payFundId = funds.firstOrNull { it.code == "GEN" }?.id ?: funds.first().id
                                                    payMethod = PaymentMethodCode.CASH
                                                    payingRunId = pr.payrollId
                                                    subView = StaffSubView.PAY_PAYROLL
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                            ) { Text(tr("বেতন পরিশোধ করুন", "Pay Salary", "دفع الراتب")) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}
