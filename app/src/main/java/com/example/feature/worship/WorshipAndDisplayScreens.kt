package com.example.feature.worship

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    if (onBack != null) BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val schedules by vm.prayerSchedules.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()
    val canEditPrayer = session?.has(Permission.EDIT_PRAYER_SCHEDULE) == true
    val canApproveNotice = session?.has(Permission.APPROVE_NOTICES) == true

    var editingCode by remember { mutableStateOf<PrayerCode?>(null) }
    var adhanInput by remember { mutableStateOf("") }
    var jamaatInput by remember { mutableStateOf("") }
    var sourceInput by remember { mutableStateOf(PrayerSourceType.APPROVED) }
    var noteInput by remember { mutableStateOf("") }

    var showAddNotice by remember { mutableStateOf(false) }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var noticeCategory by remember { mutableStateOf(NoticeCategory.NOTICE) }
    var noticeShowDisplay by remember { mutableStateOf(true) }

    val scheduleMap = remember(schedules) { schedules.associateBy { it.prayerCode } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (onBack != null) {
                MihrabSubTopBar(
                    title = tr("নামাজের সময়সূচি ও নোটিশ", "Prayer Schedule & Notices"),
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = onOpenDisplayBoard) {
                            Icon(Icons.Outlined.Tv, contentDescription = tr("মসজিদ ডিসপ্লে মোড", "Mosque Display Board"))
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onBack == null) {
                    item(key = "inline_header") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("নামাজের সময়সূচি ও নোটিশ", "Prayer Schedule & Notices"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                            FilledTonalButton(onClick = onOpenDisplayBoard, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Icon(Icons.Outlined.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("টিভি মোড", "Display"))
                            }
                        }
                    }
                }

                item(key = "prayer_list_card") {
                    SanctuaryCard {
                        Text(tr("অনুমোদিত আজান ও জামাতের সময়সূচি", "Approved Adhan & Jamaat Timetable"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("মসজিদের ইমাম বা কমিটি কর্তৃক নির্ধারিত সময় এখানে সংরক্ষণ করুন। কোনো অনুমানভিত্তিক সময় স্বয়ংক্রিয়ভাবে বসানো হয় না।", "Enter locally approved prayer times. No unverified times are invented."),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                        Spacer(Modifier.height(10.dp))
                        PrayerCode.entries.forEachIndexed { idx, pCode ->
                            val row = scheduleMap[pCode.code]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pCode.label(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (row != null) {
                                        Text(
                                            "${tr("আজান", "Adhan")}: ${NextPrayerCalculator.formatTime12h(row.adhanTime, lang, useBn)}  •  " +
                                                "${tr("জামাত", "Jamaat")}: ${NextPrayerCalculator.formatTime12h(row.jamaatTime, lang, useBn)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(tr("সময় নির্ধারিত নয়", "Not configured"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                }
                                if (canEditPrayer) {
                                    OutlinedButton(
                                        onClick = {
                                            editingCode = pCode
                                            adhanInput = row?.adhanTime ?: ""
                                            jamaatInput = row?.jamaatTime ?: ""
                                            sourceInput = row?.sourceType ?: PrayerSourceType.APPROVED
                                            noteInput = row?.notes ?: ""
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text(if (row == null) tr("সেট করুন", "Set") else tr("পরিবর্তন", "Edit")) }
                                }
                            }
                            if (idx < PrayerCode.entries.size - 1) HorizontalDivider(color = semantics.hairline)
                        }
                    }
                }

                item(key = "notices_hdr") {
                    SectionHeading(
                        title = tr("মসজিদ নোটিশ, খুতবা ও জানাজা", "Notices, Khutbah & Janazah"),
                        actionLabel = tr("+ নতুন নোটিশ", "+ New Notice"),
                        onAction = { showAddNotice = true }
                    )
                }

                if (notices.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Campaign,
                            title = tr("কোনো নোটিশ যুক্ত নেই", "No notices yet"),
                            subtitle = tr("জুমার খুতবা, তা'লীম, ইফতার বা জানাজার ঘোষণা যুক্ত করুন।", "Add Friday khutbah topics, events, or Janazah notices.")
                        )
                    }
                } else {
                    items(notices, key = { it.id }) { n ->
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = if (n.status == NoticeStatus.APPROVED) tr("অনুমোদিত", "Approved") else tr("খসড়া", "Draft"),
                                    containerColor = if (n.status == NoticeStatus.APPROVED) semantics.incomeContainer else semantics.warningContainer,
                                    contentColor = if (n.status == NoticeStatus.APPROVED) semantics.income else semantics.warning
                                )
                            }
                            if (n.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(n.body, style = MaterialTheme.typography.bodyMedium, color = semantics.mutedText)
                            }
                            if (canApproveNotice && n.status == NoticeStatus.DRAFT) {
                                Spacer(Modifier.height(8.dp))
                                FilledTonalButton(onClick = { vm.updateNoticeStatus(n.id, NoticeStatus.APPROVED, true) }) {
                                    Text(tr("অনুমোদন ও ডিসপ্লেতে প্রকাশ করুন", "Approve & Show on Display"))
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
            title = { Text("${code.label(lang)} — ${tr("সময় নির্ধারণ", "Set Schedule")}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = adhanInput,
                        onValueChange = { adhanInput = it },
                        label = { Text(tr("আজানের সময় (২৪ ঘণ্টা, যেমন 05:00)", "Adhan Time (HH:mm 24h)")) },
                        placeholder = { Text("05:00") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = jamaatInput,
                        onValueChange = { jamaatInput = it },
                        label = { Text(tr("জামাতের সময় (২৪ ঘণ্টা, যেমন 05:20)", "Jamaat Time (HH:mm 24h)")) },
                        placeholder = { Text("05:20") },
                        singleLine = true
                    )
                    OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text(tr("মন্তব্য (যেমন ১ম জামাত)", "Note (Optional)")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.savePrayerSchedule(code, adhanInput, jamaatInput, sourceInput, noteInput) {
                        editingCode = null
                    }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { editingCode = null }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }

    if (showAddNotice) {
        AlertDialog(
            onDismissRequest = { showAddNotice = false },
            title = { Text(tr("নতুন মসজিদ নোটিশ", "New Mosque Notice")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            NoticeCategory.NOTICE to tr("নোটিশ", "Notice"),
                            NoticeCategory.KHUTBAH to tr("খুতবা", "Khutbah"),
                            NoticeCategory.EVENT to tr("কর্মসূচি", "Event"),
                            NoticeCategory.JANAZAH to tr("জানাজা", "Janazah")
                        ).forEach { (c, lbl) ->
                            FilterChip(selected = noticeCategory == c, onClick = { noticeCategory = c }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text(tr("শিরোনাম *", "Title *")) })
                    OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text(tr("বিস্তারিত", "Details")) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = noticeShowDisplay, onCheckedChange = { noticeShowDisplay = it })
                        Text(tr("মসজিদ ডিসপ্লে বোর্ডে দেখান", "Show on Mosque Display Board"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveNotice(noticeTitle, noticeBody, noticeCategory, "", noticeShowDisplay) {
                        showAddNotice = false; noticeTitle = ""; noticeBody = ""
                    }
                }) { Text(tr("সংরক্ষণ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddNotice = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}
