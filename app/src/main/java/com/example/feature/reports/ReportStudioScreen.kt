package com.example.feature.reports

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.*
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
        context.startActivity(Intent.createChooser(intent, trStatic(lang, "প্রতিবেদন শেয়ার করুন", "Share report")))
    }

    Scaffold(
        topBar = {
            MihrabSubTopBar(
                title = tr("প্রতিবেদন ও বিবরণী", "Report Studio", "استوديو التقارير"),
                subtitle = mosque?.nameBn,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!canAggregate) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Lock,
                            title = tr("প্রতিবেদন দেখার অনুমতি নেই", "Reports restricted"),
                            subtitle = tr("আপনার ভূমিকার জন্য আর্থিক প্রতিবেদন রপ্তানির অনুমতি নেই।", "Your role does not have financial report export permission.")
                        )
                    }
                    return@LazyColumn
                }

                // Period Presets
                item {
                    SanctuaryCard {
                        Text(
                            text = tr("১. সময়কাল নির্বাচন করুন", "1. Select Reporting Period", "١. اختر الفترة"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = preset == DateRangePreset.THIS_MONTH,
                                onClick = {
                                    preset = DateRangePreset.THIS_MONTH
                                    startDate = MosqueDateValidator.monthStartDate(currentYm)
                                    endDate = MosqueDateValidator.monthEndDate(currentYm)
                                },
                                label = { Text(tr("এই মাস", "This Month")) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                            FilterChip(
                                selected = preset == DateRangePreset.LAST_MONTH,
                                onClick = {
                                    preset = DateRangePreset.LAST_MONTH
                                    startDate = MosqueDateValidator.monthStartDate(lastYm)
                                    endDate = MosqueDateValidator.monthEndDate(lastYm)
                                },
                                label = { Text(tr("গত মাস", "Last Month")) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = preset == DateRangePreset.THIS_YEAR,
                                onClick = {
                                    preset = DateRangePreset.THIS_YEAR
                                    startDate = MosqueDateValidator.yearStartDate(currentYear)
                                    endDate = MosqueDateValidator.yearEndDate(currentYear)
                                },
                                label = { Text(tr("এই বছর", "This Year")) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                            FilterChip(
                                selected = preset == DateRangePreset.CUSTOM,
                                onClick = { preset = DateRangePreset.CUSTOM },
                                label = { Text(tr("কাস্টম তারিখ", "Custom Range")) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }

                        if (preset == DateRangePreset.CUSTOM) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = startDate,
                                    onValueChange = { startDate = it.trim() },
                                    label = { Text(tr("শুরুর তারিখ", "Start (YYYY-MM-DD)")) },
                                    singleLine = true,
                                    isError = !MosqueDateValidator.isValidIsoDate(startDate),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = endDate,
                                    onValueChange = { endDate = it.trim() },
                                    label = { Text(tr("শেষের তারিখ", "End (YYYY-MM-DD)")) },
                                    singleLine = true,
                                    isError = !MosqueDateValidator.isValidIsoDate(endDate),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Report Type Chooser
                item {
                    SanctuaryCard {
                        Text(
                            text = tr("২. প্রতিবেদনের ধরন", "2. Report Type", "٢. نوع التقرير"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        val types = buildList {
                            add(ReportType.COMMITTEE_SUMMARY to tr("কমিটি সারসংক্ষেপ (সমষ্টিগত PDF)", "Committee Summary (Aggregate PDF)"))
                            add(ReportType.FUND_SUMMARY to tr("তহবিল বিবরণী (PDF)", "Fund Statement (PDF)"))
                            add(ReportType.TRIAL_BALANCE to tr("ট্রায়াল ব্যালেন্স (PDF)", "Trial Balance (PDF)"))
                            if (canDetailed) {
                                add(ReportType.DETAILED_STATEMENT to tr("বিস্তারিত বিবরণী ও খতিয়ান (PDF)", "Detailed Statement & Ledger (PDF)"))
                            }
                        }
                        types.forEach { (type, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (!canDetailed) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(
                                    "কমিটি সদস্য ভূমিকা কেবল সমষ্টিগত সারসংক্ষেপ রপ্তানি করতে পারবেন (ব্যক্তিগত দাতার তথ্য সুরক্ষিত)।",
                                    "Committee Member role exports aggregate summaries only (individual donor records protected)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }
                }

                // Live Preview Snapshot Card
                preview?.let { snap ->
                    item {
                        ReportSnapshotPreviewCard(snapshot = snap)
                    }
                }

                // Export Actions
                item {
                    PrimaryActionButton(
                        text = tr("PDF তৈরি ও শেয়ার করুন", "Generate & Share PDF", "تصدير PDF"),
                        icon = Icons.Outlined.PictureAsPdf,
                        loading = busy,
                        testTag = "export_studio_pdf_button",
                        onClick = {
                            vm.exportStudioPdf(selectedType, startDate, endDate, periodLabel) { file ->
                                shareFile(file, "application/pdf")
                            }
                        }
                    )
                }

                if (canDetailed) {
                    item {
                        OutlinedButton(
                            onClick = {
                                vm.exportStudioCsv(startDate, endDate, periodLabel) { file ->
                                    shareFile(file, "text/csv")
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("export_studio_csv_button")
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("এই সময়কালের CSV রপ্তানি করুন", "Export Period Ledger CSV"))
                        }
                    }
                }
            }
        }
    }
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
            Text(
                text = tr("লাইভ পূর্বরূপ", "Live Preview", "معاينة مباشرة"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            StatusPill(
                text = if (snapshot.isTrialBalanceBalanced) tr("হিসাব সমতায় আছে", "Balanced") else tr("অসামঞ্জস্য", "Unbalanced"),
                containerColor = if (snapshot.isTrialBalanceBalanced) semantics.incomeContainer else semantics.expenseContainer,
                contentColor = if (snapshot.isTrialBalanceBalanced) semantics.income else semantics.expense
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${MoneyMath.formatDigits(snapshot.startDate, lang, useBn)} — ${MoneyMath.formatDigits(snapshot.endDate, lang, useBn)}",
            style = MaterialTheme.typography.bodySmall,
            color = semantics.mutedText
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = semantics.hairline)

        PreviewMetricRow(
            tr("প্রারম্ভিক নগদ ও ব্যাংক", "Opening Cash & Bank"),
            MoneyMath.formatMoney(snapshot.openingCashTotalMinor, currency, lang, useBn)
        )
        PreviewMetricRow(
            tr("সময়কালের মোট আয়", "Period Income"),
            MoneyMath.formatMoney(snapshot.periodIncomeMinor, currency, lang, useBn),
            valueColor = semantics.income
        )
        PreviewMetricRow(
            tr("সময়কালের মোট ব্যয়", "Period Expense"),
            MoneyMath.formatMoney(snapshot.periodExpenseMinor, currency, lang, useBn),
            valueColor = semantics.expense
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = semantics.hairline)
        PreviewMetricRow(
            tr("সমাপনী নগদ ও ব্যাংক", "Closing Cash & Bank"),
            MoneyMath.formatMoney(snapshot.closingCashTotalMinor, currency, lang, useBn),
            bold = true
        )
        PreviewMetricRow(
            tr("পোস্টকৃত লেনদেন", "Posted Entries"),
            MoneyMath.formatDigits(snapshot.postedCountInRange.toString(), lang, useBn)
        )
        PreviewMetricRow(
            tr("অনুমোদনের অপেক্ষায় (আলাদা)", "Pending Approval (Excluded)"),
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
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
