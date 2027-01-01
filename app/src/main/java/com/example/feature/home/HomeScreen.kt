package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
fun HomeScreen(
    vm: MihrabViewModel,
    onOpenAccounts: () -> Unit,
    onOpenApprovals: () -> Unit,
    onOpenFunds: () -> Unit,
    onOpenDues: () -> Unit,
    onOpenPrayerSchedule: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onOpenEntryDetail: (String) -> Unit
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

    // Isolated visible minute ticker ONLY for Next Prayer hero
    var currentHm by remember(activeMosque.zoneId) { mutableStateOf(vm.clock.currentTimeHm(activeMosque.zoneId)) }
    var currentDow by remember(activeMosque.zoneId) { mutableIntStateOf(vm.clock.currentDayOfWeek(activeMosque.zoneId)) }
    val todayDisplay = remember(activeMosque.zoneId, lang, useBn) {
        vm.clock.formatDateDisplay(vm.clock.todayIso(activeMosque.zoneId), lang, useBn)
    }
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

    // Count distinct members with open dues (not raw obligation rows)
    val unpaidMemberCount = remember(openObligations) {
        openObligations
            .filter { it.remainingMinor > 0L && it.status != ObligationStatus.WAIVED }
            .map { it.personId }
            .distinct()
            .size
    }
    val backupNeedsAttention = prefs.lastLocalCommitMillis > 0L &&
        (prefs.lastExportedBackupMillis == 0L || prefs.lastLocalCommitMillis > prefs.lastExportedBackupMillis)

    val localityLine = remember(activeMosque.upazila, activeMosque.district, activeMosque.establishedYear, lang, useBn) {
        buildList {
            val place = listOf(activeMosque.upazila, activeMosque.district).filter { it.isNotBlank() }.joinToString(", ")
            if (place.isNotBlank()) add(place)
            if (activeMosque.establishedYear.isNotBlank()) {
                add(trStatic(lang, "স্থাপিত ", "Est. ", "تأسس ") + MoneyMath.formatDigits(activeMosque.establishedYear, lang, useBn))
            }
        }.joinToString(" • ")
    }

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Minimal Sanctuary Top Bar: Brand + Profile + Lock
            item(key = "home_top_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MihrabArchMark(modifier = Modifier.size(30.dp))
                        Text(
                            text = tr("মিহরাব", "Mihrab", "محراب"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenProfileSettings,
                            modifier = Modifier.testTag("home_mosque_profile_card")
                        ) {
                            MosqueLogoAvatar(
                                logoPath = activeMosque.logoPath,
                                contentDescription = tr("মসজিদ প্রোফাইল ও সেটিংস", "Mosque profile & settings", "ملف المسجد"),
                                size = 32.dp
                            )
                        }
                        IconButton(
                            onClick = { vm.lockApp() },
                            modifier = Modifier.testTag("home_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = tr("অ্যাপ লক করুন", "Lock app", "قفل التطبيق"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Calm Flat Mosque Identity & Actual Date Strip
            item(key = "mosque_identity") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfileSettings)
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = localizedMosqueName(activeMosque.nameBn, activeMosque.nameEn, lang),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildList {
                            add(todayDisplay)
                            if (localityLine.isNotBlank()) add(localityLine)
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "${actor.displayName} • ${actor.role.label(lang)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Signature Deep Emerald Quiet Arch Next Jamaat Hero
            if (worshipEnabled && actor.has(Permission.VIEW_WORSHIP)) {
                item(key = "next_prayer_hero") {
                    if (nextPrayer != null) {
                        Surface(
                            onClick = onOpenPrayerSchedule,
                            shape = RoundedCornerShape(18.dp),
                            color = semantics.heroBg,
                            contentColor = semantics.heroOnPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_next_prayer_hero")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                SanctuaryHeroArchBackdrop(
                                    archColor = semantics.heroAccent,
                                    modifier = Modifier.matchParentSize()
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (nextPrayer.isTomorrow) {
                                                tr("আগামীকালের প্রথম জামাত", "Tomorrow's First Jamaat", "أول جماعة غداً")
                                            } else {
                                                tr("পরবর্তী জামাত", "Next Jamaat", "الجماعة القادمة")
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = semantics.heroAccent
                                        )
                                        Surface(
                                            color = semantics.heroOnPrimary.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            Text(
                                                text = if (nextPrayer.sourceType == PrayerSourceType.APPROVED) {
                                                    tr("অনুমোদিত", "Approved", "معتمد")
                                                } else {
                                                    tr("গণনাকৃত", "Calculated", "محسوب")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = semantics.heroOnPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = nextPrayer.prayerCode.label(lang),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = semantics.heroOnPrimary
                                            )
                                            Text(
                                                text = NextPrayerCalculator.formatTime12h(nextPrayer.jamaatTime, lang, useBn),
                                                style = MaterialTheme.typography.displayMedium,
                                                color = semantics.heroOnPrimary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatRemainingMinutes(nextPrayer.minutesUntilJamaat, lang, useBn),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = semantics.heroAccent
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${tr("আজান", "Adhan", "الأذان")} ${
                                                    NextPrayerCalculator.formatTime12h(nextPrayer.adhanTime, lang, useBn)
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = semantics.heroMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (canEditPrayer) {
                        SanctuaryGroupPanel(modifier = Modifier.testTag("home_next_prayer_hero")) {
                            SanctuaryListRow(
                                title = tr("জামাতের সময়সূচি সেট করুন", "Set Approved Jamaat Schedule", "تعيين أوقات الجماعة"),
                                subtitle = tr("মসজিদের অনুমোদিত আজান ও জামাতের সময় যুক্ত করুন", "Add locally approved adhan & jamaat times", "أضف أوقات الأذان والجماعة المعتمدة"),
                                leading = {
                                    Icon(
                                        Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                showChevron = true,
                                onClick = onOpenPrayerSchedule
                            )
                        }
                    }
                }
            }

            // 4. Financial Summary Panel (Authorized roles only)
            if (canSeeFinance) {
                item(key = "finance_summary") {
                    SanctuaryCard(modifier = Modifier.testTag("home_finance_card")) {
                        // Header + Period selector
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
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, semantics.hairline)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { vm.shiftSelectedPeriod(-1) },
                                        modifier = Modifier.testTag("home_period_prev")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                            contentDescription = tr("পূর্ববর্তী মাস", "Previous month", "الشهر السابق"),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = vm.clock.formatYearMonthDisplay(selectedYm, lang, useBn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { vm.shiftSelectedPeriod(1) },
                                        modifier = Modifier.testTag("home_period_next")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = tr("পরবর্তী মাস", "Next month", "الشهر التالي"),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyMath.formatMoney(dashboard.cashMinor, activeMosque.currencyCode, lang, useBn),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (dashboard.bankMinor != 0L || dashboard.mobileMinor != 0L) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Column {
                                    Text(
                                        tr("ব্যাংক", "Bank", "البنك"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantics.mutedText
                                    )
                                    Text(
                                        MoneyMath.formatMoney(dashboard.bankMinor, activeMosque.currencyCode, lang, useBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (dashboard.mobileMinor != 0L) {
                                    Column {
                                        Text(
                                            tr("মোবাইল ওয়ালেট", "Mobile Wallet", "محفظة"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.mutedText
                                        )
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
                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr("মাসিক আয়", "Month Income", "دخل الشهر"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantics.mutedText
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = MoneyMath.formatMoney(dashboard.monthIncomeMinor, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tr("মাসিক ব্যয়", "Month Expense", "مصروف الشهر"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantics.mutedText
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = MoneyMath.formatMoney(dashboard.monthExpenseMinor, activeMosque.currencyCode, lang, useBn),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFunds,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("তহবিল", "Funds", "الصناديق"))
                            }
                            if (canExportReports) {
                                FilledTonalButton(
                                    onClick = onOpenReports,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("রিপোর্ট", "Reports", "التقارير"))
                                }
                            } else if (canSeeFinanceDetail) {
                                FilledTonalButton(
                                    onClick = onOpenAccounts,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("লেনদেন", "Ledger", "المعاملات"))
                                }
                            }
                        }
                    }
                }
            }

            // 5. "এখন যা করণীয়" Grouped Flat Action Inbox (Real tasks only, zero stacked cards)
            item(key = "action_inbox") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeading(title = tr("এখন যা করণীয়", "Action Needed", "مهام حالية"))
                    val showApprovals = canApprove && pendingApprovals.isNotEmpty()
                    val showDues = contributionsEnabled && canSeeFinanceDetail && unpaidMemberCount > 0
                    val showBackup = actor.has(Permission.BACKUP_RESTORE) && backupNeedsAttention
                    val hasAnyTask = showApprovals || showDues || showBackup

                    SanctuaryGroupPanel {
                        if (!hasAnyTask) {
                            SanctuaryListRow(
                                title = tr("আজ নতুন করণীয় নেই", "Nothing pending today", "لا توجد مهام معلقة اليوم"),
                                subtitle = tr("সকল অনুমোদন ও নিয়মিত কাজ হালনাগাদ আছে", "Approvals and daily checks are up to date", "جميع الأعمال محدثة"),
                                leading = {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = semantics.income
                                    )
                                }
                            )
                        } else {
                            var rendered = 0
                            if (showApprovals) {
                                SanctuaryListRow(
                                    title = tr(
                                        "${MoneyMath.formatDigits(pendingApprovals.size.toString(), lang, useBn)} টি লেনদেন অনুমোদনের অপেক্ষায়",
                                        "${pendingApprovals.size} pending approval(s)",
                                        "${pendingApprovals.size} بانتظار الموافقة"
                                    ),
                                    subtitle = tr("যাচাই করে অনুমোদন বা ফেরত দিন", "Review and approve or return", "مراجعة واعتماد أو إرجاع"),
                                    leading = {
                                        Icon(
                                            Icons.Outlined.FactCheck,
                                            contentDescription = null,
                                            tint = semantics.warning
                                        )
                                    },
                                    showChevron = true,
                                    onClick = onOpenApprovals,
                                    modifier = Modifier.testTag("home_action_approvals")
                                )
                                rendered++
                            }
                            if (showDues) {
                                if (rendered > 0) HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                SanctuaryListRow(
                                    title = tr(
                                        "${MoneyMath.formatDigits(unpaidMemberCount.toString(), lang, useBn)} জন সদস্যের চাঁদা বকেয়া",
                                        "$unpaidMemberCount member(s) have open dues",
                                        "$unpaidMemberCount عضو لديه اشتراكات مستحقة"
                                    ),
                                    subtitle = tr("মাসিক চাঁদা আদায় ও বরাদ্দ করুন", "Collect and allocate monthly dues", "تحصيل وتوزيع الاشتراكات"),
                                    leading = {
                                        Icon(
                                            Icons.Outlined.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    showChevron = true,
                                    onClick = onOpenDues,
                                    modifier = Modifier.testTag("home_action_dues")
                                )
                                rendered++
                            }
                            if (showBackup) {
                                if (rendered > 0) HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                SanctuaryListRow(
                                    title = tr("নতুন তথ্য ব্যাকআপ করা হয়নি", "Recent changes not backed up", "تغييرات جديدة دون نسخ احتياطي"),
                                    subtitle = tr("সুরক্ষিত ব্যাকআপ সংরক্ষণ করুন", "Export an encrypted backup copy", "تصدير نسخة احتياطية مشفرة"),
                                    leading = {
                                        Icon(
                                            Icons.Outlined.Backup,
                                            contentDescription = null,
                                            tint = semantics.brassText
                                        )
                                    },
                                    showChevron = true,
                                    onClick = onOpenBackup,
                                    modifier = Modifier.testTag("home_action_backup")
                                )
                            }
                        }
                    }
                }
            }

            // 6. Role-Appropriate Recent Feed: Finance Ledger OR Approved Notices
            if (canSeeFinanceDetail) {
                item(key = "recent_ledger") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(
                            title = tr("সাম্প্রতিক লেনদেন", "Recent Transactions", "أحدث المعاملات"),
                            actionLabel = if (recentEntries.isNotEmpty()) tr("সব দেখুন", "View All", "عرض الكل") else null,
                            onAction = if (recentEntries.isNotEmpty()) onOpenAccounts else null
                        )
                        if (recentEntries.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.MenuBook,
                                title = tr("এখনো কোনো লেনদেন যোগ হয়নি", "No transactions recorded yet", "لا توجد معاملات بعد"),
                                subtitle = tr(
                                    "প্রথম অনুদান, মাসিক চাঁদা, দানবাক্স বা ব্যয় যোগ করে মসজিদের হিসাব শুরু করুন।",
                                    "Record your first donation, contribution, cashbox count, or expense.",
                                    "سجّل أول تبرع أو اشتراك أو مصروف لبدء دفتر المسجد."
                                ),
                                actionLabel = if (actor.has(Permission.DRAFT_FINANCE)) tr("প্রথম লেনদেন যোগ করুন", "Add First Entry", "إضافة أول قيد") else null,
                                onAction = if (actor.has(Permission.DRAFT_FINANCE)) onOpenAddSheet else null
                            )
                        } else {
                            SanctuaryGroupPanel {
                                val visible = recentEntries.take(6)
                                visible.forEachIndexed { idx, entry ->
                                    LedgerEntryRow(
                                        entry = entry,
                                        onClick = { onOpenEntryDetail(entry.id) }
                                    )
                                    if (idx < visible.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 1.dp,
                                            color = semantics.hairline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (worshipEnabled) {
                item(key = "worship_notices") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(
                            title = tr("মসজিদ নোটিশ ও কর্মসূচি", "Mosque Notices", "إعلانات المسجد"),
                            actionLabel = tr("সময়সূচি", "Schedule", "المواقيت"),
                            onAction = onOpenPrayerSchedule
                        )
                        val activeNotices = notices.filter { it.status == NoticeStatus.APPROVED }
                        if (activeNotices.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Outlined.Campaign,
                                title = tr("কোনো অনুমোদিত নোটিশ নেই", "No active notices", "لا توجد إعلانات نشطة"),
                                subtitle = tr("খুতবা, তা'লীম বা জানাজার ঘোষণা এখান থেকে যুক্ত করতে পারবেন।", "Add khutbah, program, or community announcements.", "أضف إعلانات الخطبة أو البرامج.")
                            )
                        } else {
                            SanctuaryGroupPanel {
                                val visible = activeNotices.take(6)
                                visible.forEachIndexed { idx, notice ->
                                    SanctuaryListRow(
                                        title = notice.title,
                                        subtitle = notice.body.ifBlank { noticeCategoryLabel(notice.category, lang) },
                                        leading = {
                                            Icon(
                                                Icons.Outlined.Campaign,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    )
                                    if (idx < visible.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                    }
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

private fun formatRemainingMinutes(totalMinutes: Int, lang: AppLanguage, useBanglaDigits: Boolean): String {
    val safe = totalMinutes.coerceAtLeast(1)
    val hrs = safe / 60
    val mins = safe % 60
    val raw = when (lang) {
        AppLanguage.BANGLA -> when {
            hrs > 0 && mins > 0 -> "আর $hrs ঘণ্টা $mins মিনিট"
            hrs > 0 -> "আর $hrs ঘণ্টা"
            else -> "আর $mins মিনিট"
        }
        AppLanguage.ARABIC -> when {
            hrs > 0 && mins > 0 -> "بعد $hrs س $mins د"
            hrs > 0 -> "بعد $hrs ساعة"
            else -> "بعد $mins دقيقة"
        }
        AppLanguage.ENGLISH -> when {
            hrs > 0 && mins > 0 -> "In ${hrs}h ${mins}m"
            hrs > 0 -> "In ${hrs}h"
            else -> "In ${mins}m"
        }
    }
    return MoneyMath.formatDigits(raw, lang, useBanglaDigits)
}
