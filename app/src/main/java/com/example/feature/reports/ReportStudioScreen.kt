package com.example.feature.reports

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
import com.example.core.model.AppLanguage
import com.example.core.model.MoneyMath
import com.example.core.model.MosqueDateValidator
import com.example.core.model.Permission
import com.example.core.reporting.ReportSnapshot
import com.example.core.reporting.ReportType
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.io.File

private enum class DateRangePreset { THIS_MONTH, LAST_MONTH, THIS_YEAR, CUSTOM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportStudioScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val context = LocalContext.current

    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val preview by vm.reportPreview.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val canDetailed = session?.has(Permission.EXPORT_DETAILED_REPORTS) == true
    val canAggregate = session?.has(Permission.EXPORT_AGGREGATE_REPORTS) == true

    val zoneId = mosque?.zoneId ?: "Asia/Dhaka"
    val currentYm = remember(zoneId) { vm.clock.currentYearMonth(zoneId) }
    val lastYm = remember(currentYm) { MosqueDateValidator.previousYearMonth(currentYm) }
    val currentYear = remember(currentYm) { currentYm.substring(0, 4).toIntOrNull() ?: 2026 }

    var preset by rememberSaveable { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var startDate by rememberSaveable(currentYm) { mutableStateOf(MosqueDateValidator.monthStartDate(currentYm)) }
    var endDate by rememberSaveable(currentYm) { mutableStateOf(MosqueDateValidator.monthEndDate(currentYm)) }
    var selectedType by rememberSaveable {
        mutableStateOf(if (canDetailed) ReportType.DETAILED_STATEMENT else ReportType.COMMITTEE_SUMMARY)
    }

    var showPeriodSheet by remember { mutableStateOf(false) }
    var showTypeSheet by remember { mutableStateOf(false) }

    val periodLabel = when (preset) {
        DateRangePreset.THIS_MONTH -> vm.clock.formatYearMonthDisplay(currentYm, lang, useBn)
        DateRangePreset.LAST_MONTH -> vm.clock.formatYearMonthDisplay(lastYm, lang, useBn)
        DateRangePreset.THIS_YEAR -> MoneyMath.formatDigits(currentYear.toString(), lang, useBn)
        DateRangePreset.CUSTOM -> "${MoneyMath.formatDigits(startDate, lang, useBn)} — ${MoneyMath.formatDigits(endDate, lang, useBn)}"
    }

    LaunchedEffect(selectedType, startDate, endDate, canAggregate) {
        if (canAggregate && MosqueDateValidator.isValidIsoDate(startDate) && MosqueDateValidator.isValidIsoDate(endDate) && startDate <= endDate) {
            vm.loadReportPreview(selectedType, startDate, endDate, periodLabel)
        }
    }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, trStatic(lang, "প্রতিবেদন শেয়ার করুন", "Share report", "مشاركة التقرير")))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = tr("প্রতিবেদন ও বিবরণী", "Report Studio", "استوديو التقارير"),
                subtitle = mosque?.let { localizedMosqueName(it, lang) },
                onBack = onBack
            )
        },
        bottomBar = {
            if (canAggregate) {
                StickyBottomActionBar(
                    primaryLabel = tr("PDF তৈরি ও শেয়ার করুন", "Export & Share PDF", "تصدير PDF"),
                    primaryIcon = Icons.Outlined.PictureAsPdf,
                    primaryLoading = busy,
                    primaryEnabled = MosqueDateValidator.isValidIsoDate(startDate) &&
                        MosqueDateValidator.isValidIsoDate(endDate) &&
                        startDate <= endDate,
                    primaryTestTag = "export_studio_pdf_button",
                    onPrimaryClick = {
                        vm.exportStudioPdf(selectedType, startDate, endDate, periodLabel) { file ->
                            shareFile(file, "application/pdf")
                        }
                    },
                    secondaryLabel = if (canDetailed) tr("CSV", "CSV", "CSV") else null,
                    secondaryTestTag = "export_studio_csv_button",
                    onSecondaryClick = if (canDetailed) {
                        {
                            vm.exportStudioCsv(startDate, endDate, periodLabel) { file ->
                                shareFile(file, "text/csv")
                            }
                        }
                    } else null
                )
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("report_studio_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!canAggregate) {
                    item(key = "restricted") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Lock,
                            title = tr("প্রতিবেদন দেখার অনুমতি নেই", "Reports restricted", "التقارير مقيدة"),
                            subtitle = tr(
                                "আপনার ভূমিকার জন্য আর্থিক প্রতিবেদন রপ্তানির অনুমতি নেই।",
                                "Your role does not have financial report export permission.",
                                "لا يملك دورك صلاحية تصدير التقارير المالية."
                            )
                        )
                    }
                    return@LazyColumn
                }

                // Compact top selector pills so the Live Preview appears immediately in the first viewport
                item(key = "selector_pills") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReportSelectorPill(
                            label = tr("সময়কাল", "Period", "الفترة"),
                            value = periodLabel,
                            icon = Icons.Outlined.DateRange,
                            onClick = { showPeriodSheet = true },
                            modifier = Modifier.weight(1f).testTag("report_period_pill")
                        )
                        ReportSelectorPill(
                            label = tr("প্রতিবেদনের ধরন", "Report Type", "النوع"),
                            value = reportTypeShortLabel(selectedType, lang),
                            icon = Icons.Outlined.ReceiptLong,
                            onClick = { showTypeSheet = true },
                            modifier = Modifier.weight(1f).testTag("report_type_pill")
                        )
                    }
                }

                if (!canDetailed) {
                    item(key = "committee_scope_note") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr(
                                        "কমিটি সদস্য ভূমিকা সমষ্টিগত সারসংক্ষেপ প্রতিবেদন রপ্তানি করে (ব্যক্তিগত দাতার তথ্য সুরক্ষিত)।",
                                        "Committee Member role exports aggregate summaries only (individual donor records protected).",
                                        "يصدّر عضو اللجنة ملخصات إجمالية فقط حمايةً لخصوصية المتبرعين."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.mutedText
                                )
                            }
                        }
                    }
                }

                // Live Preview Snapshot Card
                preview?.let { snap ->
                    item(key = "live_preview") {
                        ReportSnapshotPreviewCard(snapshot = snap)
                    }

                    val activeFunds = snap.closingFunds.filter { it.active || it.netResourceMinor != 0L }
                    if (activeFunds.isNotEmpty()) {
                        item(key = "fund_breakdown_heading") {
                            SectionHeading(
                                title = tr("তহবিলভিত্তিক স্থিতি", "Fund Breakdown", "تفصيل الصناديق"),
                                subtitle = tr(
                                    "${MoneyMath.formatDigits(activeFunds.size.toString(), lang, useBn)} টি তহবিল",
                                    "${activeFunds.size} funds",
                                    "${activeFunds.size} صندوق"
                                )
                            )
                        }
                        item(key = "fund_breakdown_panel") {
                            SanctuaryGroupPanel {
                                activeFunds.forEachIndexed { index, fund ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = semantics.hairline,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = localizedFundName(fund.nameBn, fund.nameEn, lang),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (fund.restricted) {
                                                    StatusPill(
                                                        text = tr("সংরক্ষিত", "Restricted", "مقيد"),
                                                        tone = StatusTone.WARNING
                                                    )
                                                }
                                            }
                                            val periodFund = snap.periodFunds.firstOrNull { it.fundId == fund.fundId }
                                            if (periodFund != null && (periodFund.netIncomeMinor != 0L || periodFund.netExpenseMinor != 0L)) {
                                                Text(
                                                    text = "${tr("আয়", "In", "إيراد")} ${MoneyMath.formatMoney(periodFund.netIncomeMinor, snap.mosque.currencyCode, lang, useBn)} • ${tr("ব্যয়", "Out", "مصروف")} ${MoneyMath.formatMoney(periodFund.netExpenseMinor, snap.mosque.currencyCode, lang, useBn)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = semantics.mutedText
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = MoneyMath.formatMoney(fund.netResourceMinor, snap.mosque.currencyCode, lang, useBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (fund.netResourceMinor >= 0L) MaterialTheme.colorScheme.onSurface else semantics.expense
                                        )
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

    // Period Picker Bottom Sheet
    if (showPeriodSheet) {
        ModalBottomSheet(onDismissRequest = { showPeriodSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("সময়কাল নির্বাচন করুন", "Select Reporting Period", "اختر الفترة"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                SanctuaryGroupPanel {
                    val options = listOf(
                        Triple(DateRangePreset.THIS_MONTH, tr("এই মাস", "This Month", "هذا الشهر"), vm.clock.formatYearMonthDisplay(currentYm, lang, useBn)),
                        Triple(DateRangePreset.LAST_MONTH, tr("গত মাস", "Last Month", "الشهر الماضي"), vm.clock.formatYearMonthDisplay(lastYm, lang, useBn)),
                        Triple(DateRangePreset.THIS_YEAR, tr("এই বছর", "This Year", "هذا العام"), MoneyMath.formatDigits(currentYear.toString(), lang, useBn)),
                        Triple(DateRangePreset.CUSTOM, tr("কাস্টম তারিখ", "Custom Range", "فترة مخصصة"), tr("নিজে শুরুর ও শেষের তারিখ দিন", "Choose custom start & end dates", "حدد تاريخ البداية والنهاية"))
                    )
                    options.forEachIndexed { idx, (opt, title, sub) ->
                        if (idx > 0) {
                            HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        SanctuaryListRow(
                            title = title,
                            subtitle = sub,
                            trailing = {
                                if (preset == opt) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            onClick = {
                                preset = opt
                                when (opt) {
                                    DateRangePreset.THIS_MONTH -> {
                                        startDate = MosqueDateValidator.monthStartDate(currentYm)
                                        endDate = MosqueDateValidator.monthEndDate(currentYm)
                                        showPeriodSheet = false
                                    }
                                    DateRangePreset.LAST_MONTH -> {
                                        startDate = MosqueDateValidator.monthStartDate(lastYm)
                                        endDate = MosqueDateValidator.monthEndDate(lastYm)
                                        showPeriodSheet = false
                                    }
                                    DateRangePreset.THIS_YEAR -> {
                                        startDate = MosqueDateValidator.yearStartDate(currentYear)
                                        endDate = MosqueDateValidator.yearEndDate(currentYear)
                                        showPeriodSheet = false
                                    }
                                    DateRangePreset.CUSTOM -> Unit
                                }
                            }
                        )
                    }
                }
                if (preset == DateRangePreset.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it.trim() },
                            label = { Text(tr("শুরু (YYYY-MM-DD)", "Start (YYYY-MM-DD)", "البداية")) },
                            singleLine = true,
                            isError = !MosqueDateValidator.isValidIsoDate(startDate),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it.trim() },
                            label = { Text(tr("শেষ (YYYY-MM-DD)", "End (YYYY-MM-DD)", "النهاية")) },
                            singleLine = true,
                            isError = !MosqueDateValidator.isValidIsoDate(endDate),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PrimaryActionButton(
                        text = tr("তারিখ প্রয়োগ করুন", "Apply Range", "تطبيق الفترة"),
                        enabled = MosqueDateValidator.isValidIsoDate(startDate) &&
                            MosqueDateValidator.isValidIsoDate(endDate) &&
                            startDate <= endDate,
                        onClick = { showPeriodSheet = false }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Report Type Picker Bottom Sheet
    if (showTypeSheet) {
        ModalBottomSheet(onDismissRequest = { showTypeSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("প্রতিবেদনের ধরন", "Report Type", "نوع التقرير"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val types = buildList {
                    add(
                        Triple(
                            ReportType.COMMITTEE_SUMMARY,
                            tr("কমিটি সারসংক্ষেপ (PDF)", "Committee Summary (PDF)", "ملخص اللجنة (PDF)"),
                            tr("আয়, ব্যয় ও সমাপনী স্থিতির সমষ্টিগত বিবরণী", "Aggregate income, expense & closing balance", "ملخص إجمالي للإيرادات والمصروفات والرصيد")
                        )
                    )
                    add(
                        Triple(
                            ReportType.FUND_SUMMARY,
                            tr("তহবিল বিবরণী (PDF)", "Fund Statement (PDF)", "بيان الصناديق (PDF)"),
                            tr("সাধারণ ও সংরক্ষিত তহবিলের পৃথক হিসাব", "Separate balances for general & restricted funds", "أرصدة الصناديق العامة والمقيدة")
                        )
                    )
                    add(
                        Triple(
                            ReportType.TRIAL_BALANCE,
                            tr("ট্রায়াল ব্যালেন্স (PDF)", "Trial Balance (PDF)", "ميزان المراجعة (PDF)"),
                            tr("সকল হিসাব খাতের ডেবিট ও ক্রেডিট সমতা যাচাই", "Debit & credit verification across all accounts", "التحقق من توازن المدين والدائن")
                        )
                    )
                    if (canDetailed) {
                        add(
                            Triple(
                                ReportType.DETAILED_STATEMENT,
                                tr("বিস্তারিত বিবরণী ও খতিয়ান (PDF)", "Detailed Statement & Ledger (PDF)", "البيان التفصيلي والدفتر (PDF)"),
                                tr("সময়কালের প্রতিটি পোস্টকৃত লেনদেনসহ পূর্ণ বিবরণী", "Full statement including each posted transaction", "بيان شامل يتضمن كل قيد مرحّل")
                            )
                        )
                    }
                }
                SanctuaryGroupPanel {
                    types.forEachIndexed { idx, (type, title, sub) ->
                        if (idx > 0) {
                            HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        SanctuaryListRow(
                            title = title,
                            subtitle = sub,
                            trailing = {
                                if (selectedType == type) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            onClick = {
                                selectedType = type
                                showTypeSheet = false
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ReportSelectorPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantics.mutedText,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = semantics.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun reportTypeShortLabel(type: ReportType, lang: AppLanguage): String = when (type) {
    ReportType.COMMITTEE_SUMMARY -> trStatic(lang, "কমিটি সারসংক্ষেপ", "Committee Summary", "ملخص اللجنة")
    ReportType.FUND_SUMMARY -> trStatic(lang, "তহবিল বিবরণী", "Fund Statement", "بيان الصناديق")
    ReportType.TRIAL_BALANCE -> trStatic(lang, "ট্রায়াল ব্যালেন্স", "Trial Balance", "ميزان المراجعة")
    ReportType.DETAILED_STATEMENT -> trStatic(lang, "বিস্তারিত বিবরণী", "Detailed Ledger", "البيان التفصيلي")
    ReportType.LEDGER_CSV -> trStatic(lang, "CSV খতিয়ান", "Ledger CSV", "ملف CSV")
}

@Composable
private fun ReportSnapshotPreviewCard(snapshot: ReportSnapshot) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val currency = snapshot.mosque.currencyCode

    SanctuaryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("লাইভ পূর্বরূপ", "Live Preview", "معاينة مباشرة"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${MoneyMath.formatDigits(snapshot.startDate, lang, useBn)} — ${MoneyMath.formatDigits(snapshot.endDate, lang, useBn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.mutedText
                )
            }
            StatusPill(
                text = if (snapshot.isTrialBalanceBalanced) {
                    tr("হিসাব সমতায়", "Balanced", "متوازن")
                } else {
                    tr("অসামঞ্জস্য", "Unbalanced", "غير متوازن")
                },
                tone = if (snapshot.isTrialBalanceBalanced) StatusTone.SUCCESS else StatusTone.DANGER
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = semantics.hairline)

        PreviewMetricRow(
            tr("প্রারম্ভিক নগদ ও ব্যাংক", "Opening Cash & Bank", "الرصيد الافتتاحي"),
            MoneyMath.formatMoney(snapshot.openingCashTotalMinor, currency, lang, useBn)
        )
        PreviewMetricRow(
            tr("সময়কালের মোট আয়", "Period Income", "إيرادات الفترة"),
            MoneyMath.formatMoney(snapshot.periodIncomeMinor, currency, lang, useBn),
            valueColor = semantics.income
        )
        PreviewMetricRow(
            tr("সময়কালের মোট ব্যয়", "Period Expense", "مصروفات الفترة"),
            MoneyMath.formatMoney(snapshot.periodExpenseMinor, currency, lang, useBn),
            valueColor = semantics.expense
        )
        PreviewMetricRow(
            tr("নিট উদ্বৃত্ত / ঘাটতি", "Period Net Surplus", "صافي الفترة"),
            MoneyMath.formatMoney(snapshot.periodNetSurplusMinor, currency, lang, useBn),
            valueColor = if (snapshot.periodNetSurplusMinor >= 0L) semantics.income else semantics.expense
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = semantics.hairline)
        PreviewMetricRow(
            tr("সমাপনী নগদ ও ব্যাংক", "Closing Cash & Bank", "الرصيد الختامي"),
            MoneyMath.formatMoney(snapshot.closingCashTotalMinor, currency, lang, useBn),
            bold = true
        )
        Spacer(Modifier.height(4.dp))
        PreviewMetricRow(
            tr("পোস্টকৃত লেনদেন", "Posted Entries", "القيود المرحّلة"),
            MoneyMath.formatDigits(snapshot.postedCountInRange.toString(), lang, useBn)
        )
        PreviewMetricRow(
            tr("অনুমোদনের অপেক্ষায় (আলাদা)", "Pending Approval (Excluded)", "قيد الاعتماد (مستبعد)"),
            "${MoneyMath.formatDigits(snapshot.pendingCountInRange.toString(), lang, useBn)} • ${MoneyMath.formatMoney(snapshot.pendingTotalMinorInRange, currency, lang, useBn)}",
            valueColor = semantics.warning
        )
    }
}

@Composable
private fun PreviewMetricRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
