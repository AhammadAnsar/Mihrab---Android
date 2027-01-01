package com.example.feature.worship

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
import com.example.core.domain.NextPrayerCalculator
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import kotlinx.coroutines.delay

@Composable
fun WorshipScheduleScreen(
    vm: MihrabViewModel,
    onBack: (() -> Unit)? = null,
    onOpenDisplayBoard: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val schedules by vm.prayerSchedules.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val canEditPrayer = session?.has(Permission.EDIT_PRAYER_SCHEDULE) == true
    val canApproveNotice = session?.has(Permission.APPROVE_NOTICES) == true

    var editingCode by remember { mutableStateOf<PrayerCode?>(null) }
    var adhanInput by remember { mutableStateOf("") }
    var jamaatInput by remember { mutableStateOf("") }
    var sourceInput by remember { mutableStateOf(PrayerSourceType.APPROVED) }
    var noteInput by remember { mutableStateOf("") }

    var showAddNoticeScreen by rememberSaveable { mutableStateOf(false) }
    var noticeTitle by rememberSaveable { mutableStateOf("") }
    var noticeBody by rememberSaveable { mutableStateOf("") }
    var noticeCategory by rememberSaveable { mutableStateOf(NoticeCategory.NOTICE) }
    var noticeShowDisplay by rememberSaveable { mutableStateOf(true) }

    if (showAddNoticeScreen) {
        BackHandler { showAddNoticeScreen = false }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                MihrabSubTopBar(
                    title = tr("নতুন মসজিদ নোটিশ", "New Mosque Notice", "إعلان مسجد جديد"),
                    onBack = { showAddNoticeScreen = false }
                )
            },
            bottomBar = {
                StickyBottomActionBar {
                    PrimaryActionButton(
                        text = tr("নোটিশ সংরক্ষণ করুন", "Save Notice", "حفظ الإعلان"),
                        loading = busy,
                        icon = Icons.Outlined.Check,
                        enabled = noticeTitle.trim().length >= 2,
                        onClick = {
                            vm.saveNotice(noticeTitle, noticeBody, noticeCategory, "", noticeShowDisplay) {
                                noticeTitle = ""; noticeBody = ""; showAddNoticeScreen = false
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
                                NoticeCategory.NOTICE,
                                NoticeCategory.KHUTBAH,
                                NoticeCategory.EVENT,
                                NoticeCategory.JANAZAH
                            ).forEach { c ->
                                FilterChip(
                                    selected = noticeCategory == c,
                                    onClick = { noticeCategory = c },
                                    label = { Text(noticeCategoryLabel(c, lang)) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = noticeTitle,
                            onValueChange = { noticeTitle = it },
                            label = { Text(tr("শিরোনাম *", "Title *", "العنوان *")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = noticeBody,
                            onValueChange = { noticeBody = it },
                            label = { Text(tr("বিস্তারিত বিবরণ", "Details", "التفاصيل")) },
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tr("টিভি ডিসপ্লে বোর্ডে দেখান", "Show on TV Display Board", "عرض على شاشة المسجد"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = noticeShowDisplay, onCheckedChange = { noticeShowDisplay = it })
                        }
                    }
                }
            }
        }
        return
    }

    if (onBack != null) BackHandler(onBack = onBack)

    val zoneId = mosque?.zoneId ?: "Asia/Dhaka"
    var currentHm by remember(zoneId) { mutableStateOf(vm.clock.currentTimeHm(zoneId)) }
    var currentDow by remember(zoneId) { mutableIntStateOf(vm.clock.currentDayOfWeek(zoneId)) }
    LaunchedEffect(zoneId) {
        while (true) {
            currentHm = vm.clock.currentTimeHm(zoneId)
            currentDow = vm.clock.currentDayOfWeek(zoneId)
            delay(30_000L)
        }
    }

    val scheduleMap = remember(schedules) { schedules.associateBy { it.prayerCode } }
    val nextPrayer = remember(schedules, currentHm, currentDow) {
        NextPrayerCalculator.resolveNextPrayer(schedules, currentHm, currentDow)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (onBack != null) {
                MihrabSubTopBar(
                    title = tr("নামাজ ও নোটিশ", "Prayer & Notices", "المواقيت والإعلانات"),
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = onOpenDisplayBoard) {
                            Icon(Icons.Outlined.Tv, contentDescription = tr("টিভি ডিসপ্লে", "TV Display", "شاشة المسجد"))
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (onBack == null) {
                    item(key = "root_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("নামাজ ও নোটিশ", "Prayer & Notices", "المواقيت والإعلانات"),
                                style = MaterialTheme.typography.headlineSmall
                            )
                            FilledTonalButton(
                                onClick = onOpenDisplayBoard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Outlined.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("টিভি ডিসপ্লে", "TV Display", "الشاشة"))
                            }
                        }
                    }
                }

                // Next Jamaat Hero Strip
                if (nextPrayer != null) {
                    item(key = "worship_next_hero") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = semantics.heroBg,
                            contentColor = semantics.heroOnPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SanctuaryHeroArchBackdrop(
                                    archColor = semantics.heroAccent,
                                    modifier = Modifier.matchParentSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (nextPrayer.isTomorrow) tr("আগামীকালের প্রথম জামাত", "Tomorrow's First Jamaat", "أول جماعة غداً")
                                            else tr("পরবর্তী জামাত", "Next Jamaat", "الجماعة القادمة"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = semantics.heroAccent
                                        )
                                        Text(
                                            text = nextPrayer.prayerCode.label(lang),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = semantics.heroOnPrimary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = NextPrayerCalculator.formatTime12h(nextPrayer.jamaatTime, lang, useBn),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = semantics.heroOnPrimary
                                        )
                                        Text(
                                            text = "${tr("আজান", "Adhan", "الأذان")} ${NextPrayerCalculator.formatTime12h(nextPrayer.adhanTime, lang, useBn)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.heroMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3-Column Flat Timetable
                item(key = "timetable") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("দৈনিক সময়সূচি", "Daily Timetable", "جدول الصلوات"))
                        SanctuaryGroupPanel {
                            // Column header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("নামাজ", "Prayer", "الصلاة"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText, modifier = Modifier.weight(1.1f))
                                Text(tr("আজান", "Adhan", "الأذان"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                                Text(tr("জামাত", "Jamaat", "الجماعة"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                                if (canEditPrayer) Spacer(Modifier.width(44.dp))
                            }
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)

                            PrayerCode.entries.forEachIndexed { idx, pCode ->
                                val row = scheduleMap[pCode.code]
                                val isNext = nextPrayer?.prayerCode == pCode && !nextPrayer.isTomorrow
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface)
                                        .defaultMinSize(minHeight = 54.dp)
                                        .padding(start = 16.dp, end = if (canEditPrayer) 4.dp else 16.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.1f)) {
                                        Text(
                                            text = pCode.label(lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (row != null && row.notes.isNotBlank()) {
                                            Text(row.notes, style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                        }
                                    }
                                    Text(
                                        text = row?.let { NextPrayerCalculator.formatTime12h(it.adhanTime, lang, useBn) } ?: tr("নির্ধারিত নয়", "Not set", "غير محدد"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (row != null) MaterialTheme.colorScheme.onSurface else semantics.mutedText,
                                        modifier = Modifier.weight(0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = row?.let { NextPrayerCalculator.formatTime12h(it.jamaatTime, lang, useBn) } ?: "—",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (row != null) MaterialTheme.colorScheme.primary else semantics.mutedText,
                                        modifier = Modifier.weight(0.9f),
                                        textAlign = TextAlign.End
                                    )
                                    if (canEditPrayer) {
                                        IconButton(
                                            onClick = {
                                                editingCode = pCode
                                                adhanInput = row?.adhanTime ?: ""
                                                jamaatInput = row?.jamaatTime ?: ""
                                                sourceInput = row?.sourceType ?: PrayerSourceType.APPROVED
                                                noteInput = row?.notes ?: ""
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = tr("সময় পরিবর্তন", "Edit time", "تعديل الوقت"),
                                                modifier = Modifier.size(18.dp),
                                                tint = semantics.mutedText
                                            )
                                        }
                                    }
                                }
                                if (idx < PrayerCode.entries.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                    }
                }

                // Mosque Notices Section
                item(key = "notices_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(
                            title = tr("মসজিদ নোটিশ ও খুতবা", "Notices & Khutbah", "الإعلانات والخطب"),
                            actionLabel = tr("+ নতুন নোটিশ", "+ New Notice", "+ إعلان جديد"),
                            onAction = { showAddNoticeScreen = true }
                        )
                        if (notices.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.Campaign,
                                title = tr("কোনো নোটিশ যুক্ত নেই", "No notices yet", "لا توجد إعلانات"),
                                subtitle = tr("জুমার খুতবা, তা'লীম, ইফতার বা জানাজার ঘোষণা যুক্ত করুন।", "Add Friday khutbah topics, events, or Janazah notices.", "أضف موضوع الخطبة أو الإعلانات.")
                            )
                        } else {
                            SanctuaryGroupPanel {
                                notices.forEachIndexed { idx, n ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(n.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                            StatusPill(
                                                text = noticeStatusLabel(n.status, lang),
                                                tone = if (n.status == NoticeStatus.APPROVED) StatusTone.POSITIVE else StatusTone.ATTENTION
                                            )
                                        }
                                        Text(
                                            text = buildList {
                                                add(noticeCategoryLabel(n.category, lang))
                                                if (n.showOnDisplay) add(trStatic(lang, "টিভি ডিসপ্লেতে", "On TV Display", "على الشاشة"))
                                            }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.mutedText
                                        )
                                        if (n.body.isNotBlank()) {
                                            Text(n.body, style = MaterialTheme.typography.bodyMedium, color = semantics.mutedText)
                                        }
                                        if (canApproveNotice && n.status == NoticeStatus.DRAFT) {
                                            FilledTonalButton(
                                                onClick = { vm.updateNoticeStatus(n.id, NoticeStatus.APPROVED, true) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Text(tr("অনুমোদন ও ডিসপ্লেতে প্রকাশ", "Approve & Publish", "اعتماد ونشر"))
                                            }
                                        }
                                    }
                                    if (idx < notices.lastIndex) {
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

    editingCode?.let { code ->
        AlertDialog(
            onDismissRequest = { editingCode = null },
            title = { Text("${code.label(lang)} — ${tr("সময় নির্ধারণ", "Set Schedule", "تعيين الوقت")}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = adhanInput,
                        onValueChange = { adhanInput = it },
                        label = { Text(tr("আজানের সময় (২৪ ঘণ্টা, যেমন 05:00)", "Adhan Time (HH:mm 24h)", "الأذان (HH:mm)")) },
                        placeholder = { Text("05:00") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = jamaatInput,
                        onValueChange = { jamaatInput = it },
                        label = { Text(tr("জামাতের সময় (২৪ ঘণ্টা, যেমন 05:20)", "Jamaat Time (HH:mm 24h)", "الجماعة (HH:mm)")) },
                        placeholder = { Text("05:20") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(tr("সময়ের উৎস", "Source", "المصدر"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sourceInput == PrayerSourceType.APPROVED,
                            onClick = { sourceInput = PrayerSourceType.APPROVED },
                            label = { Text(tr("অনুমোদিত", "Approved", "معتمد")) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                        FilterChip(
                            selected = sourceInput == PrayerSourceType.CALCULATED,
                            onClick = { sourceInput = PrayerSourceType.CALCULATED },
                            label = { Text(tr("গণনাকৃত", "Calculated", "محسوب")) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text(tr("মন্তব্য (যেমন ১ম জামাত)", "Note (Optional)", "ملاحظة")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.savePrayerSchedule(code, adhanInput, jamaatInput, sourceInput, noteInput) {
                        editingCode = null
                    }
                }) { Text(tr("সংরক্ষণ", "Save", "حفظ")) }
            },
            dismissButton = { TextButton(onClick = { editingCode = null }) { Text(tr("বাতিল", "Cancel", "إلغاء")) } }
        )
    }
}
