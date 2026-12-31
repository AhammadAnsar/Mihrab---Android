package com.example.core.reporting

import com.example.core.database.*
import com.example.core.domain.DomainResult
import com.example.core.model.*
import com.example.core.security.SessionManager
import java.io.File

enum class ReportType(val code: String, val requiresDetailPermission: Boolean) {
    COMMITTEE_SUMMARY("COMMITTEE_SUMMARY", false),
    FUND_SUMMARY("FUND_SUMMARY", false),
    TRIAL_BALANCE("TRIAL_BALANCE", false),
    DETAILED_STATEMENT("DETAILED_STATEMENT", true),
    LEDGER_CSV("LEDGER_CSV", true)
}

data class ReportSnapshot(
    val reportType: ReportType,
    val mosque: MosqueEntity,
    val startDate: String,
    val endDate: String,
    val periodLabel: String,
    val generatedDateIso: String,
    val isDetailedIncluded: Boolean,
    val openingAccounts: List<AccountBalanceRow>,
    val periodMovements: List<AccountBalanceRow>,
    val closingAccounts: List<AccountBalanceRow>,
    val openingFunds: List<FundBalanceRow>,
    val periodFunds: List<FundBalanceRow>,
    val closingFunds: List<FundBalanceRow>,
    val periodIncomeMinor: Long,
    val periodExpenseMinor: Long,
    val postedCountInRange: Int,
    val pendingCountInRange: Int,
    val pendingTotalMinorInRange: Long,
    val trialBalanceDebitMinor: Long,
    val trialBalanceCreditMinor: Long,
    val postedEntries: List<JournalEntryEntity>
) {
    val openingCashTotalMinor: Long
        get() = openingAccounts.filter { it.type == AccountType.ASSET }.sumOf { it.netBalanceMinor }

    val closingCashTotalMinor: Long
        get() = closingAccounts.filter { it.type == AccountType.ASSET }.sumOf { it.netBalanceMinor }

    val periodNetSurplusMinor: Long
        get() = periodIncomeMinor - periodExpenseMinor

    val isTrialBalanceBalanced: Boolean
        get() = trialBalanceDebitMinor == trialBalanceCreditMinor
}

/**
 * Authorization-enforcing, period-bounded financial reporting domain service (P0-01 & P0-04).
 * - COMMITTEE_MEMBER can build/export aggregate reports ONLY (EXPORT_AGGREGATE_REPORTS).
 * - Detailed register PDFs, CSV exports, and individual receipts strictly require EXPORT_DETAILED_REPORTS.
 * - All figures are computed directly from Room SQL for the exact [startDate..endDate] window.
 */
class ReportService(
    private val db: MihrabDatabase,
    private val sessionManager: SessionManager,
    private val exporter: ReportExporter,
    private val clock: MosqueClock
) {
    suspend fun buildReportSnapshot(
        reportType: ReportType,
        startDate: String,
        endDate: String,
        periodLabel: String
    ): DomainResult<ReportSnapshot> {
        val actor = sessionManager.requireActive()
        if (reportType.requiresDetailPermission) {
            actor.require(Permission.EXPORT_DETAILED_REPORTS)
        } else {
            actor.require(Permission.EXPORT_AGGREGATE_REPORTS)
        }

        if (!MosqueDateValidator.isValidIsoDate(startDate) || !MosqueDateValidator.isValidIsoDate(endDate)) {
            return DomainResult.Failure("সঠিক শুরুর ও শেষের তারিখ দিন (YYYY-MM-DD)", "Provide valid start and end dates (YYYY-MM-DD)", "INVALID_DATE")
        }
        if (startDate > endDate) {
            return DomainResult.Failure("শুরুর তারিখ শেষের তারিখের আগে হতে হবে", "Start date must be on or before end date", "INVALID_RANGE")
        }

        val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")

        val dao = db.accountingDao()
        val openingAccounts = dao.getAccountBalancesBeforeDate(actor.mosqueId, startDate)
        val periodMovements = dao.getPeriodAccountMovements(actor.mosqueId, startDate, endDate)
        val closingAccounts = dao.getTrialBalanceAsOf(actor.mosqueId, endDate)

        val openingFunds = dao.getFundBalancesBeforeDate(actor.mosqueId, startDate)
        val periodFunds = dao.getFundBalancesInRange(actor.mosqueId, startDate, endDate)
        val closingFunds = dao.getFundBalancesAsOf(actor.mosqueId, endDate)

        val periodFlow = dao.getPeriodFlowTotals(actor.mosqueId, startDate, endDate)
        val pendingEntries = dao.getPendingEntriesInRange(actor.mosqueId, startDate, endDate)

        val includeDetailed = reportType.requiresDetailPermission && actor.has(Permission.EXPORT_DETAILED_REPORTS)
        val postedEntries = if (includeDetailed) {
            dao.getPostedEntriesInRange(actor.mosqueId, startDate, endDate)
        } else {
            emptyList()
        }

        val tbDebit = closingAccounts.sumOf { it.totalDebitMinor }
        val tbCredit = closingAccounts.sumOf { it.totalCreditMinor }

        return DomainResult.Success(
            ReportSnapshot(
                reportType = reportType,
                mosque = mosque,
                startDate = startDate,
                endDate = endDate,
                periodLabel = periodLabel.ifBlank { "$startDate — $endDate" },
                generatedDateIso = clock.todayIso(mosque.zoneId),
                isDetailedIncluded = includeDetailed,
                openingAccounts = openingAccounts,
                periodMovements = periodMovements,
                closingAccounts = closingAccounts,
                openingFunds = openingFunds,
                periodFunds = periodFunds,
                closingFunds = closingFunds,
                periodIncomeMinor = periodFlow.totalIncomeMinor,
                periodExpenseMinor = periodFlow.totalExpenseMinor,
                postedCountInRange = periodFlow.postedCount,
                pendingCountInRange = pendingEntries.size,
                pendingTotalMinorInRange = pendingEntries.sumOf { it.totalAmountMinor },
                trialBalanceDebitMinor = tbDebit,
                trialBalanceCreditMinor = tbCredit,
                postedEntries = postedEntries
            )
        )
    }

    suspend fun exportReportPdf(
        reportType: ReportType,
        startDate: String,
        endDate: String,
        periodLabel: String,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): DomainResult<File> {
        val snapResult = buildReportSnapshot(reportType, startDate, endDate, periodLabel)
        return when (snapResult) {
            is DomainResult.Failure -> snapResult
            is DomainResult.Success -> {
                val file = exporter.exportStatementPdf(snapResult.data, lang, useBanglaDigits)
                DomainResult.Success(file)
            }
        }
    }

    suspend fun exportPeriodCsv(
        startDate: String,
        endDate: String,
        periodLabel: String
    ): DomainResult<File> {
        val snapResult = buildReportSnapshot(ReportType.LEDGER_CSV, startDate, endDate, periodLabel)
        return when (snapResult) {
            is DomainResult.Failure -> snapResult
            is DomainResult.Success -> {
                val file = exporter.exportPeriodCsv(snapResult.data)
                DomainResult.Success(file)
            }
        }
    }

    suspend fun exportReceiptPdf(
        entryId: String,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): DomainResult<File> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.EXPORT_DETAILED_REPORTS)

        val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
        val entry = db.accountingDao().getEntryById(actor.mosqueId, entryId)
            ?: return DomainResult.Failure("লেনদেন পাওয়া যায়নি", "Entry not found")

        val file = exporter.exportReceiptPdf(mosque, entry, lang, useBanglaDigits)
        return DomainResult.Success(file)
    }
}
