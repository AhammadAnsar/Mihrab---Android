package com.example.core.domain

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.model.*
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import java.util.UUID

/**
 * Manages Monthly Contribution (চাঁদা) plans, idempotent monthly obligations,
 * and atomic payment allocation without ever conflating one-time donations with dues.
 */
class ContributionService(
    private val db: MihrabDatabase,
    private val accountingService: AccountingService,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
    suspend fun createPlan(
        personId: String,
        fundId: String,
        monthlyAmountMinor: Long,
        startDate: String,
        notes: String = ""
    ): DomainResult<ContributionPlanEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_CONTRIBUTIONS)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.CONTRIBUTIONS)) {
            return DomainResult.Failure("মাসিক চাঁদা মডিউল নিষ্ক্রিয় রয়েছে", "Contributions module is disabled", "MODULE_DISABLED")
        }
        if (!MosqueDateValidator.isValidIsoDate(startDate)) {
            return DomainResult.Failure("শুরুর তারিখ সঠিক নয়", "Invalid start date", "INVALID_DATE")
        }
        if (monthlyAmountMinor <= 0L) {
            return DomainResult.Failure("মাসিক চাঁদার পরিমাণ সঠিক দিন", "Enter a valid monthly contribution amount")
        }
        val person = db.personDao().getPersonById(actor.mosqueId, personId)
            ?: return DomainResult.Failure("সদস্য পাওয়া যায়নি", "Person not found")
        val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            ?: return DomainResult.Failure("তহবিল পাওয়া যায়নি", "Fund not found")

        val now = clock.nowMillis()
        val plan = ContributionPlanEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            personId = person.id,
            fundId = fund.id,
            monthlyAmountMinor = monthlyAmountMinor,
            startDate = startDate,
            active = true,
            notes = notes.trim()
        )
        db.withTransaction {
            db.contributionDao().insertPlan(plan)
            val startYm = startDate.take(7)
            if (db.contributionDao().findObligation(plan.id, startYm) == null) {
                db.contributionDao().insertObligation(
                    ContributionObligationEntity(
                        id = UUID.randomUUID().toString(),
                        mosqueId = actor.mosqueId,
                        planId = plan.id,
                        personId = person.id,
                        periodYm = startYm,
                        dueMinor = monthlyAmountMinor,
                        waiverMinor = 0L,
                        status = ObligationStatus.OPEN
                    )
                )
            }
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "CONTRIBUTION_PLAN_CREATED",
                    entityType = "CONTRIBUTION_PLAN",
                    entityId = plan.id,
                    summary = "${person.nameBn} — মাসিক চাঁদা ${MoneyMath.formatMoney(monthlyAmountMinor)}",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(plan)
    }

    suspend fun generateMonthlyObligations(periodYm: String): DomainResult<Int> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_CONTRIBUTIONS)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.CONTRIBUTIONS)) {
            return DomainResult.Failure("মাসিক চাঁদা মডিউল নিষ্ক্রিয় রয়েছে", "Contributions module is disabled", "MODULE_DISABLED")
        }
        if (!MosqueDateValidator.isValidYearMonth(periodYm)) {
            return DomainResult.Failure("মাসের ফরম্যাট সঠিক নয় (YYYY-MM)", "Invalid month format", "INVALID_DATE")
        }
        val now = clock.nowMillis()
        val createdCount = db.withTransaction {
            val activePlans = db.contributionDao().getAllPlans(actor.mosqueId).filter { it.active && it.startDate.take(7) <= periodYm }
            var added = 0
            for (plan in activePlans) {
                if (db.contributionDao().findObligation(plan.id, periodYm) == null) {
                    db.contributionDao().insertObligation(
                        ContributionObligationEntity(
                            id = UUID.randomUUID().toString(),
                            mosqueId = actor.mosqueId,
                            planId = plan.id,
                            personId = plan.personId,
                            periodYm = periodYm,
                            dueMinor = plan.monthlyAmountMinor,
                            waiverMinor = 0L,
                            status = ObligationStatus.OPEN
                        )
                    )
                    added++
                }
            }
            added
        }
        if (createdCount > 0) prefs.recordLocalCommit(now)
        return DomainResult.Success(createdCount)
    }

    suspend fun waiveObligation(obligationId: String, reason: String): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_CONTRIBUTIONS)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.CONTRIBUTIONS)) {
            return DomainResult.Failure("মাসিক চাঁদা মডিউল নিষ্ক্রিয় রয়েছে", "Contributions module is disabled", "MODULE_DISABLED")
        }
        val now = clock.nowMillis()
        val result = db.withTransaction {
            val ob = db.contributionDao().getObligationById(actor.mosqueId, obligationId)
                ?: return@withTransaction DomainResult.Failure("বকেয়া রেকর্ড পাওয়া যায়নি", "Obligation not found")
            val paid = db.contributionDao().getActiveAllocatedSum(actor.mosqueId, ob.id)
            val waiveAmount = (ob.dueMinor - paid).coerceAtLeast(0L)
            db.contributionDao().updateObligation(
                ob.copy(waiverMinor = waiveAmount, status = ObligationStatus.WAIVED)
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "OBLIGATION_WAIVED",
                    entityType = "CONTRIBUTION_OBLIGATION",
                    entityId = ob.id,
                    summary = "মাসিক চাঁদা মওকুফ (${ob.periodYm}): ${reason.trim()}",
                    createdAt = now
                )
            )
            DomainResult.Success(Unit)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    suspend fun collectContribution(
        personId: String,
        assetAccountId: String,
        fundId: String,
        paymentMethod: String,
        totalPaymentMinor: Long,
        allocations: Map<String, Long>,
        localDate: String,
        memo: String,
        operationId: String = UUID.randomUUID().toString()
    ): DomainResult<JournalEntryEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_CONTRIBUTIONS)

        if (!MosqueDateValidator.isValidIsoDate(localDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন", "Invalid date: $localDate", "INVALID_DATE")
        }
        if (totalPaymentMinor <= 0L) {
            return DomainResult.Failure("সঠিক টাকার পরিমাণ দিন", "Enter a valid positive amount")
        }
        var allocatedTotal = 0L
        for ((_, amt) in allocations) {
            if (amt < 0L) return DomainResult.Failure("বরাদ্দ ঋণাত্মক হতে পারে না", "Negative allocation not allowed")
            allocatedTotal = MoneyMath.checkedAdd(allocatedTotal, amt)
        }
        if (allocatedTotal > totalPaymentMinor) {
            return DomainResult.Failure("মোট বরাদ্দকৃত টাকা প্রাপ্ত টাকার চেয়ে বেশি হতে পারে না", "Total allocation exceeds payment amount", "OVER_ALLOCATION")
        }

        val now = clock.nowMillis()
        val sortedAllocs = allocations.toSortedMap().entries.joinToString(";") { "${it.key}=${it.value}" }
        val payloadHash = PasswordHasher.sha256Hex("CONTRIB|$personId|$totalPaymentMinor|$localDate|$sortedAllocs")

        val result = db.withTransaction {
            if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.CONTRIBUTIONS)) {
                return@withTransaction DomainResult.Failure("মাসিক চাঁদা মডিউল নিষ্ক্রিয় রয়েছে", "Contributions module is disabled", "MODULE_DISABLED")
            }

            val existing = db.accountingDao().findByOperationId(actor.mosqueId, operationId)
            if (existing != null) {
                return@withTransaction if (existing.payloadHash == payloadHash) {
                    DomainResult.Success(existing)
                } else {
                    DomainResult.Failure("ডুপ্লিকেট অপারেশন দ্বন্দ্ব", "Operation ID conflict", "CONFLICT")
                }
            }

            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val person = db.personDao().getPersonById(actor.mosqueId, personId)
                ?: return@withTransaction DomainResult.Failure("সদস্য পাওয়া যায়নি", "Member not found")
            val period = accountingService.ensureOpenPeriod(actor.mosqueId, localDate)
                ?: return@withTransaction DomainResult.Failure("হিসাবকাল বন্ধ আছে", "Fiscal period is closed")

            val assetAcc = db.accountingDao().getAccount(actor.mosqueId, assetAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            val contribIncomeAcc = db.accountingDao().getAccountByCode(actor.mosqueId, "4002")
                ?.takeIf { it.active && it.type == AccountType.INCOME }

            if (assetAcc == null || !assetAcc.active || assetAcc.type != AccountType.ASSET || fund == null || !fund.active || contribIncomeAcc == null) {
                return@withTransaction DomainResult.Failure("সঠিক সক্রিয় সম্পদ হিসাব, চাঁদা আয় হিসাব (4002) ও তহবিল প্রয়োজন", "Valid active asset account, contribution income account (4002), and fund required", "INVALID_ACCOUNT_TYPE")
            }

            val validatedObs = mutableListOf<Pair<ContributionObligationEntity, Long>>()
            for ((obId, allocAmt) in allocations) {
                if (allocAmt == 0L) continue
                val ob = db.contributionDao().getObligationById(actor.mosqueId, obId)
                    ?: return@withTransaction DomainResult.Failure("বকেয়া মাস পাওয়া যায়নি", "Obligation not found")
                if (ob.personId != person.id) {
                    return@withTransaction DomainResult.Failure("অন্য সদস্যের বকেয়ায় বরাদ্দ করা যাবে না", "Obligation belongs to another person")
                }
                val alreadyPaid = db.contributionDao().getActiveAllocatedSum(actor.mosqueId, ob.id)
                val remaining = (ob.dueMinor - ob.waiverMinor - alreadyPaid).coerceAtLeast(0L)
                if (allocAmt > remaining) {
                    return@withTransaction DomainResult.Failure(
                        "${ob.periodYm} মাসের বকেয়ার চেয়ে বেশি টাকা বরাদ্দ করা যাবে না",
                        "Allocation exceeds remaining due for ${ob.periodYm}",
                        "OVER_ALLOCATION"
                    )
                }
                validatedObs.add(ob to allocAmt)
            }

            val entryId = UUID.randomUUID().toString()
            val receiptNo = accountingService.allocateReceiptNumber(actor.mosqueId, "RCPT", localDate)
            val cleanMemo = memo.trim().ifEmpty { "মাসিক চাঁদা — ${person.nameBn}" }

            val lines = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, assetAcc.id, fund.id, debitMinor = totalPaymentMinor, creditMinor = 0L, description = cleanMemo),
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, contribIncomeAcc.id, fund.id, debitMinor = 0L, creditMinor = totalPaymentMinor, description = cleanMemo)
            )
            accountingService.validateBalancedLines(lines)

            val entry = JournalEntryEntity(
                id = entryId,
                mosqueId = actor.mosqueId,
                periodId = period.id,
                localDate = localDate,
                currencyCode = mosque.currencyCode,
                kind = JournalKind.CONTRIBUTION,
                status = JournalStatus.POSTED,
                version = 1,
                memo = cleanMemo,
                personId = person.id,
                personDisplayName = person.nameBn,
                paymentMethod = paymentMethod,
                totalAmountMinor = totalPaymentMinor,
                operationId = operationId,
                payloadHash = payloadHash,
                createdByUserId = actor.userId,
                approvedByUserId = actor.userId,
                postedAt = now,
                receiptNo = receiptNo,
                createdAt = now
            )

            db.accountingDao().insertJournalEntry(entry)
            db.accountingDao().insertJournalLines(lines)

            for ((ob, allocAmt) in validatedObs) {
                db.contributionDao().insertAllocation(
                    PaymentAllocationEntity(
                        id = UUID.randomUUID().toString(),
                        mosqueId = actor.mosqueId,
                        entryId = entryId,
                        obligationId = ob.id,
                        allocatedMinor = allocAmt,
                        createdAt = now
                    )
                )
                val newPaid = db.contributionDao().getActiveAllocatedSum(actor.mosqueId, ob.id)
                val netDue = (ob.dueMinor - ob.waiverMinor).coerceAtLeast(0L)
                val newStatus = when {
                    newPaid >= netDue -> ObligationStatus.PAID
                    newPaid > 0L -> ObligationStatus.PARTIAL
                    else -> ObligationStatus.OPEN
                }
                db.contributionDao().updateObligation(ob.copy(status = newStatus))
            }

            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "CONTRIBUTION_POSTED",
                    entityType = "JOURNAL_ENTRY",
                    entityId = entryId,
                    summary = "${person.nameBn}: চাঁদা ${MoneyMath.formatMoney(totalPaymentMinor, mosque.currencyCode)} ($receiptNo)",
                    createdAt = now
                )
            )
            DomainResult.Success(entry)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }
}
