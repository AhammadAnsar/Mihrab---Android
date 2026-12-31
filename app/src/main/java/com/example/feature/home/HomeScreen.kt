package com.example.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.JournalEntryEntity
import com.example.core.designsystem.*
import com.example.core.domain.NextPrayerCalculator
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: MihrabViewModel,
    onOpenAccounts: () -> Unit,
    onOpenApprovals: () -> Unit,
    onOpenFunds: () -> Unit,
    onOpenPrayerSchedule: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onOpenEntryDetail: (JournalEntryEntity) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val dashboard by vm.financeDashboard.collectAsStateWithLifecycle()
    val selectedYm by vm.selectedPeriodYm.collectAsStateWithLifecycle()
    val recentEntries by vm.recentEntries.collectAsStateWithLifecycle()
    val pendingApprovals by vm.pendingApprovals.collectAsStateWithLifecycle()
    val prayerSchedules by vm.prayerSchedules.collectAsStateWithLifecycle()
    val openObligations by vm.obligations.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()

    val actor = session ?: return
    val activeMosque = mosque ?: return
    fun modEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    val canSeeFinance = actor.has(Permission.VIEW_FINANCE_AGGREGATE)
    val canSeeFinanceDetail = actor.has(Permission.VIEW_FINANCE_DETAIL)
    val canApprove = actor.has(Permission.APPROVE_FINANCE)
    val canEditPrayer = actor.has(Permission.EDIT_PRAYER_SCHEDULE)
    val canExportReports = actor.has(Permission.EXPORT_AGGREGATE_REPORTS)
    val worshipEnabled = modEnabled(ModuleKey.WORSHIP)
    val contributionsEnabled = modEnabled(ModuleKey.CONTRIBUTIONS)

    // Isolated visible minute ticker ONLY for Next Prayer band
    var currentHm by remember(activeMosque.zoneId) { mutableStateOf(vm.clock.currentTimeHm(activeMosque.zoneId)) }
    var currentDow by remember(activeMosque.zoneId) { mutableIntStateOf(vm.clock.currentDayOfWeek(activeMosque.zoneId)) }
    LaunchedEffect(activeMosque.zoneId) {
        while (true) {
            currentHm = vm.clock.currentTimeHm(activeMosque.zoneId)
            currentDow = vm.clock.currentDayOfWeek(activeMosque.zoneId)
            delay(30_000L)
        }
    }

    val nextPrayer = remember(prayerSchedules, currentHm, currentDow) {
        NextPrayerCalculator.resolveNextPrayer(prayerSchedules, currentHm, currentDow)
    }

    val unpaidObligationCount = remember(openObligations) {
        openObligations.count { it.remainingMinor > 0L && it.status != ObligationStatus.WAIVED }
    }
    val backupNeedsAttention = prefs.lastLocalCommitMillis > 0L &&
        (prefs.lastExportedBackupMillis == 0L || prefs.lastLocalCommitMillis > prefs.lastExportedBackupMillis)

    val localityLine = remember(activeMosque.upazila, activeMosque.district, activeMosque.establishedYear, lang, useBn) {
        buildList {
            val place = listOf(activeMosque.upazila, activeMosque.district).filter { it.isNotBlank() }.joinToString(", ")
            if (place.isNotBlank()) add(place)
            if (activeMosque.establishedYear.isNotBlank()) {
                add(trStatic(lang, "স্থাপিত ", "Est. ") + MoneyMath.formatDigits(activeMosque.establishedYear, lang, useBn))
            }
        }.joinToString(" • ")
    }

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Quiet Sanctuary Mosque Profile Card (Identity, Photo/Emblem, Offline Status & Quick Lock)
            item(key = "mosque_profile_card") {
                SanctuaryCard(
                    onClick = onOpenProfileSettings,
                    modifier = Modifier.testTag("home_mosque_profile_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MosqueLogoAvatar(
                                logoPath = activeMosque.logoPath,
                                contentDescription = tr("মসজিদের প্রতীক বা ছবি", "Mosque emblem or photo"),
                                size = 54.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (lang == AppLanguage.ENGLISH) activeMosque.nameEn else activeMosque.nameBn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (localityLine.isNotBlank()) {
                                    Text(
                                        text = localityLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${actor.displayName} • ${actor.role.label(lang)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { vm.lockApp() },
                            modifier = Modifier.testTag("home_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = tr("অ্যাপ লক করুন", "Lock app", "قفل التطبيق")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OfflineStatusPill()
                        StatusPill(
                            text = MosqueProfileType.fromCode(activeMosque.profileType).label(lang),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = semantics.mutedText
                        )
                    }
                }
            }

            // 2. Next Prayer Band (Only when Worship module enabled; strictly approved/configured schedules)
            if (worshipEnabled && actor.has(Permission.VIEW_WORSHIP)) {
                item(key = "next_prayer") {
                    if (nextPrayer != null) {
                        SanctuaryCard(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                            onClick = onOpenPrayerSchedule
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (nextPrayer.isTomorrow) {
                                                tr("আগামীকালের প্রথম জামাত", "Tomorrow's First Jamaat", "أول جماعة غداً")
                                            } else {
                                                tr("পরবর্তী জামাত", "Next Jamaat", "الجماعة القادمة")
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StatusPill(
                                            text = if (nextPrayer.sourceType == PrayerSourceType.APPROVED) {
                                                tr("মসজিদের অনুমোদিত", "Approved", "معتمد")
                                            } else {
                                                tr("গণনাকৃত", "Calculated", "محسوب")
                                            },
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${nextPrayer.prayerCode.label(lang)}  •  ${
                                            NextPrayerCalculator.formatTime12h(nextPrayer.jamaatTime, lang, useBn)
                                        }",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${tr("আজান", "Adhan", "الأذان")}: ${
                                            NextPrayerCalculator.formatTime12h(nextPrayer.adhanTime, lang, useBn)
                                        }  •  ${tr("আজকের সময়সূচি দেখুন", "View schedule", "عرض المواقيت")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    } else if (canEditPrayer) {
                        SanctuaryCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            onClick = onOpenPrayerSchedule
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("জামাতের সময়সূচি সেট করুন", "Set Approved Jamaat Schedule", "تعيين أوقات الجماعة"),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = tr("মসজিদ কমিটি বা ইমামের অনুমোদিত নামাজের সময় যুক্ত করুন", "Add locally approved adhan & jamaat times"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            }

            // 3. Finance Summary Card (Authorized roles only; Cash / Bank / Mobile distinct)
            if (canSeeFinance) {
                item(key = "finance_summary") {
                    SanctuaryCard(modifier = Modifier.testTag("home_finance_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("হাতে নগদ", "Cash in Hand", "النقد المتاح"),
                                style = MaterialTheme.typography.labelLarge,
                                color = semantics.mutedText
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = vm.clock.formatYearMonthDisplay(selectedYm, lang, useBn),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyMath.formatMoney(dashboard.cashMinor, activeMosque.currencyCode, lang, useBn),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (dashboard.bankMinor != 0L || dashboard.mobileMinor != 0L) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column {
                                    Text(tr("ব্যাংক হিসাব", "Bank Account"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                    Text(
                                        MoneyMath.formatMoney(dashboard.bankMinor, activeMosque.currencyCode, lang, useBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (dashboard.mobileMinor != 0L) {
                                    Column {
                                        Text(tr("মোবাইল ওয়ালেট", "Mobile Wallet"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                        Text(
                                            MoneyMath.formatMoney(dashboard.mobileMinor, activeMosque.currencyCode, lang, useBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = semantics.hairline)
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("এই মাসের আয়", "Month Income", "دخل الشهر"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText)
                                Text(
                                    text = MoneyMath.formatMoney(dashboard.monthIncomeMinor, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("এই মাসের ব্যয়", "Month Expense", "مصروف الشهر"), style = MaterialTheme.typography.labelMedium, color = semantics.mutedText)
                                Text(
                                    text = MoneyMath.formatMoney(dashboard.monthExpenseMinor, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFunds,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("তহবিল দেখুন", "View Funds"))
                            }
                            if (canExportReports) {
                                FilledTonalButton(
                                    onClick = onOpenReports,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("রিপোর্ট স্টুডিও", "Reports"))
                                }
                            } else if (canSeeFinanceDetail) {
                                FilledTonalButton(
                                    onClick = onOpenAccounts,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("খতিয়ান", "Ledger"))
                                }
                            }
                        }
                    }
                }
            }

            // 4. "এখন যা করণীয়" Action Inbox (Real items only; module-aware)
            val actionItemsCount = (if (canApprove && pendingApprovals.isNotEmpty()) 1 else 0) +
                (if (contributionsEnabled && canSeeFinanceDetail && unpaidObligationCount > 0) 1 else 0) +
                (if (actor.has(Permission.BACKUP_RESTORE) && backupNeedsAttention) 1 else 0)

            if (actionItemsCount > 0) {
                item(key = "action_inbox_header") {
                    SectionHeading(title = tr("এখন যা করণীয়", "Action Needed", "مهام حالية"))
                }
                if (canApprove && pendingApprovals.isNotEmpty()) {
                    item(key = "action_approvals") {
                        SanctuaryCard(
                            containerColor = semantics.warningContainer.copy(alpha = 0.65f),
                            onClick = onOpenApprovals
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.FactCheck, contentDescription = null, tint = semantics.warning)
                                    Column {
                                        Text(
                                            tr("${MoneyMath.formatDigits(pendingApprovals.size.toString(), lang, useBn)} টি লেনদেন অনুমোদনের অপেক্ষায়", "${pendingApprovals.size} pending approval(s)"),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(tr("যাচাই করে অনুমোদন বা ফেরত দিন", "Review and approve or return"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
                if (contributionsEnabled && canSeeFinanceDetail && unpaidObligationCount > 0) {
                    item(key = "action_dues") {
                        SanctuaryCard(onClick = onOpenAccounts) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            tr("${MoneyMath.formatDigits(unpaidObligationCount.toString(), lang, useBn)} জন সদস্যের চলতি মাসের চাঁদা বাকি", "$unpaidObligationCount open monthly contribution(s)"),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(tr("মাসিক চাঁদা আদায় ও বরাদ্দ করুন", "Collect and allocate monthly contributions"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
                if (actor.has(Permission.BACKUP_RESTORE) && backupNeedsAttention) {
                    item(key = "action_backup") {
                        SanctuaryCard(onClick = onOpenBackup) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Column {
                                        Text(
                                            tr("নতুন তথ্য ব্যাকআপ করা হয়নি", "Recent changes not yet backed up"),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(tr("নিরাপত্তার জন্য এনক্রিপ্টেড ব্যাকআপ সংরক্ষণ করুন", "Export an encrypted .mihrab-backup copy"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            }

            // 5. Role-Appropriate Recent Feed: Finance Ledger OR Worship Notices
            if (canSeeFinanceDetail) {
                item(key = "recent_header") {
                    SectionHeading(
                        title = tr("সাম্প্রতিক লেনদেন", "Recent Transactions", "أحدث المعاملات"),
                        actionLabel = tr("সব দেখুন", "View All", "عرض الكل"),
                        onAction = onOpenAccounts
                    )
                }
                if (recentEntries.isEmpty()) {
                    item(key = "recent_empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = tr("এখনো কোনো লেনদেন যোগ হয়নি", "No transactions recorded yet", "لا توجد معاملات بعد"),
                            subtitle = tr(
                                "প্রথম অনুদান, মাসিক চাঁদা, দানবাক্স বা ব্যয় যোগ করে মসজিদের হিসাব শুরু করুন।",
                                "Record your first donation, contribution, cashbox count, or expense."
                            ),
                            actionLabel = if (actor.has(Permission.DRAFT_FINANCE)) tr("প্রথম লেনদেন যোগ করুন", "Add First Entry") else null,
                            onAction = if (actor.has(Permission.DRAFT_FINANCE)) onOpenAddSheet else null
                        )
                    }
                } else {
                    item(key = "recent_card") {
                        SanctuaryCard(contentPadding = PaddingValues(0.dp)) {
                            recentEntries.take(8).forEachIndexed { idx, entry ->
                                LedgerEntryRow(
                                    entry = entry,
                                    onClick = { onOpenEntryDetail(entry) }
                                )
                                if (idx < minOf(recentEntries.size, 8) - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = semantics.hairline
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (worshipEnabled) {
                item(key = "worship_notices_header") {
                    SectionHeading(
                        title = tr("মসজিদ নোটিশ ও কর্মসূচি", "Mosque Notices & Programs"),
                        actionLabel = tr("সময়সূচি", "Schedule"),
                        onAction = onOpenPrayerSchedule
                    )
                }
                val activeNotices = notices.filter { it.status == NoticeStatus.APPROVED }
                if (activeNotices.isEmpty()) {
                    item(key = "notices_empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Campaign,
                            title = tr("কোনো অনুমোদিত নোটিশ নেই", "No active notices"),
                            subtitle = tr("খুতবা, তা'লীম বা জানাজার ঘোষণা এখান থেকে যুক্ত করতে পারবেন।", "Add khutbah, program, or community announcements.")
                        )
                    }
                } else {
                    items(activeNotices.take(6), key = { it.id }) { notice ->
                        SanctuaryCard {
                            Text(notice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (notice.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(notice.body, style = MaterialTheme.typography.bodyMedium, color = semantics.mutedText)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
