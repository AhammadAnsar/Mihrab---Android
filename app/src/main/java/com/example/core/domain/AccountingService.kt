package com.example.core.domain

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.model.*
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import org.json.JSONObject
import java.util.UUID

data class RecordTransactionCommand(
    val kind: String, // DONATION / EXPENSE / TRANSFER
    val amountMinor: Long,
    val localDate: String,
    val primaryAssetAccountId: String,      // Cash / Bank / Mobile account
    val counterAccountId: String,           // Income / Expense / Target Asset account
    val fundId: String,
    val paymentMethod: String,
    val personId: String? = null,
    val personDisplayName: String = "",
    val memo: String,
    val referenceNo: String = "",
    val operationId: String = UUID.randomUUID().toString()
)

data class CashboxCountCommand(
    val boxName: String,
    val collectionDate: String,
    val eventLabel: String,
    val denominationsCount: Map<Long, Int>, // denominationMinor -> quantity
    val destinationAssetAccountId: String,
    val fundId: String,
    val countedByName: String,
    val checkedByName: String,
    val discrepancyNote: String,
    val operationId: String = UUID.randomUUID().toString()
)

class AccountingService(
    private val db: MihrabDatabase,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
    /**
     * Enforces module toggle policy at the domain layer (P1-08).
     */
    internal suspend fun isModuleEnabled(mosqueId: String, moduleKey: ModuleKey): Boolean {
        val row = db.mosqueDao().getEnabledModules(mosqueId).firstOrNull { it.moduleKey == moduleKey.code }
        return row?.enabled ?: moduleKey.defaultEnabled
    }

    /**
     * Validates that the account types strictly match the accounting intent of `kind` (P0-05).
     */
    internal fun validateAccountTypesForKind(
        kind: String,
        primaryAcc: AccountEntity,
        counterAcc: AccountEntity
    ): DomainResult.Failure? {
        if (primaryAcc.type != AccountType.ASSET) {
            return DomainResult.Failure(
                "নগদ, ব্যাংক বা ওয়ালেট (সম্পদ) হিসাব নির্বাচন করুন",
                "Primary payment account must be an ASSET account",
                "INVALID_ACCOUNT_TYPE"
            )
        }
        return when (kind) {
            JournalKind.DONATION, JournalKind.CONTRIBUTION, JournalKind.CASHBOX -> {
                if (counterAcc.type != AccountType.INCOME) {
                    DomainResult.Failure(
                        "আয় খাতের জন্য সঠিক আয় (INCOME) হিসাব নির্বাচন করুন",
                        "Counter account for income must be of type INCOME",
                        "INVALID_ACCOUNT_TYPE"
                    )
                } else null
            }
            JournalKind.EXPENSE, JournalKind.PAYROLL, JournalKind.WELFARE_DISBURSEMENT -> {
                if (counterAcc.type != AccountType.EXPENSE) {
                    DomainResult.Failure(
                        "ব্যয়ের জন্য সঠিক ব্যয় (EXPENSE) হিসাব নির্বাচন করুন",
                        "Counter account for expense must be of type EXPENSE",
                        "INVALID_ACCOUNT_TYPE"
                    )
                } else null
            }
            JournalKind.TRANSFER -> {
                if (counterAcc.type != AccountType.ASSET || primaryAcc.id == counterAcc.id) {
                    DomainResult.Failure(
                        "ট্রান্সফারের জন্য দুটি ভিন্ন সম্পদ (নগদ/ব্যাংক/ওয়ালেট) হিসাব নির্বাচন করুন",
                        "Transfer requires two distinct ASSET accounts",
                        "INVALID_ACCOUNT_TYPE"
                    )
                } else null
            }
            else -> DomainResult.Failure("অসমর্থিত লেনদেনের ধরন", "Unsupported journal kind: $kind", "INVALID_KIND")
        }
    }

    /**
     * Records Donation, Expense, or Contra Transfer using strict double-entry validation,
     * AccountType pairing, calendar date validation, operationId+payloadHash idempotency,
     * maker-checker policy, and atomic receipt numbering.
     */
    suspend fun recordTransaction(cmd: RecordTransactionCommand): DomainResult<JournalEntryEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.DRAFT_FINANCE)

        if (!MosqueDateValidator.isValidIsoDate(cmd.localDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন (YYYY-MM-DD)", "Invalid calendar date: ${cmd.localDate}", "INVALID_DATE")
        }
        if (cmd.amountMinor <= 0L || cmd.amountMinor > MoneyMath.MAX_SAFE_MINOR) {
            return DomainResult.Failure("সঠিক ধনাত্মক টাকার অঙ্ক দিন", "Please enter a valid positive amount")
        }
        val cleanMemo = cmd.memo.trim()
        if (cleanMemo.isEmpty()) {
            return DomainResult.Failure("লেনদেনের সংক্ষিপ্ত বিবরণ লিখুন", "Please enter a brief description")
        }

        val payloadSignature = "${cmd.kind}|${cmd.amountMinor}|${cmd.localDate}|${cmd.primaryAssetAccountId}|${cmd.counterAccountId}|${cmd.fundId}|${cmd.paymentMethod}|${cmd.personId.orEmpty()}|$cleanMemo"
        val payloadHash = PasswordHasher.sha256Hex(payloadSignature)
        val now = clock.nowMillis()

        val result = db.withTransaction {
            if (!isModuleEnabled(actor.mosqueId, ModuleKey.FINANCE)) {
                return@withTransaction DomainResult.Failure("হিসাব মডিউল নিষ্ক্রিয় রয়েছে", "Finance module is disabled", "MODULE_DISABLED")
            }

            val existing = db.accountingDao().findByOperationId(actor.mosqueId, cmd.operationId)
            if (existing != null) {
                return@withTransaction if (existing.payloadHash == payloadHash) {
                    DomainResult.Success(existing)
                } else {
                    DomainResult.Failure("একই আইডিতে ভিন্ন লেনদেন জমা দেওয়ার চেষ্টা হয়েছে", "Idempotency conflict: operation ID reused with different payload", "CONFLICT")
                }
            }

            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")

            val period = ensureOpenPeriod(actor.mosqueId, cmd.localDate)
                ?: return@withTransaction DomainResult.Failure("এই তারিখের হিসাবকাল বন্ধ করা হয়েছে", "Fiscal period for this date is closed", "PERIOD_CLOSED")

            val primaryAcc = db.accountingDao().getAccount(actor.mosqueId, cmd.primaryAssetAccountId)
            val counterAcc = db.accountingDao().getAccount(actor.mosqueId, cmd.counterAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, cmd.fundId)

            if (primaryAcc == null || !primaryAcc.active || counterAcc == null || !counterAcc.active) {
                return@withTransaction DomainResult.Failure("সক্রিয় হিসাব নির্বাচন করুন", "Selected account is inactive or invalid")
            }
            if (fund == null || !fund.active) {
                return@withTransaction DomainResult.Failure("সক্রিয় তহবিল নির্বাচন করুন", "Selected fund is inactive or invalid")
            }
            validateAccountTypesForKind(cmd.kind, primaryAcc, counterAcc)?.let { return@withTransaction it }

            // Enforce restricted fund balance check on Expense
            if (cmd.kind == JournalKind.EXPENSE && fund.restricted) {
                val fundRow = db.accountingDao().getFundBalance(actor.mosqueId, fund.id)
                val available = fundRow?.netResourceMinor ?: 0L
                if (cmd.amountMinor > available) {
                    return@withTransaction DomainResult.Failure(
                        "সংরক্ষিত তহবিলে (${fund.nameBn}) পর্যাপ্ত স্থিতি নেই",
                        "Insufficient balance in restricted fund (${fund.nameEn})",
                        "INSUFFICIENT_FUND"
                    )
                }
            }

            val needsApproval = !actor.has(Permission.POST_FINANCE) ||
                (mosque.makerCheckerEnabled && cmd.kind == JournalKind.EXPENSE && cmd.amountMinor >= mosque.approvalThresholdMinor)

            val entryId = UUID.randomUUID().toString()
            val lines = buildDoubleEntryLines(
                entryId = entryId,
                mosqueId = actor.mosqueId,
                kind = cmd.kind,
                amountMinor = cmd.amountMinor,
                primaryAssetAccountId = primaryAcc.id,
                counterAccountId = counterAcc.id,
                fundId = fund.id,
                memo = cleanMemo
            )
            validateBalancedLines(lines)

            val status = if (needsApproval) JournalStatus.SUBMITTED else JournalStatus.POSTED
            val receiptNo = if (status == JournalStatus.POSTED) {
                val docPrefix = when (cmd.kind) {
                    JournalKind.EXPENSE -> "VCHR"
                    JournalKind.TRANSFER -> "TRNS"
                    else -> "RCPT"
                }
                allocateReceiptNumber(actor.mosqueId, docPrefix, cmd.localDate)
            } else null

            val entry = JournalEntryEntity(
                id = entryId,
                mosqueId = actor.mosqueId,
                periodId = period.id,
                localDate = cmd.localDate,
                currencyCode = mosque.currencyCode,
                kind = cmd.kind,
                status = status,
                version = 1,
                memo = cleanMemo,
                referenceNo = cmd.referenceNo.trim(),
                personId = cmd.personId,
                personDisplayName = cmd.personDisplayName.trim(),
                paymentMethod = cmd.paymentMethod,
                totalAmountMinor = cmd.amountMinor,
                operationId = cmd.operationId,
                payloadHash = payloadHash,
                createdByUserId = actor.userId,
                approvedByUserId = if (status == JournalStatus.POSTED) actor.userId else null,
                postedAt = if (status == JournalStatus.POSTED) now else null,
                receiptNo = receiptNo,
                createdAt = now
            )

            db.accountingDao().insertJournalEntry(entry)
            db.accountingDao().insertJournalLines(lines)
            db.accountingDao().insertApprovalRecord(
                ApprovalRecordEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    entryId = entryId,
                    entryVersion = 1,
                    action = if (status == JournalStatus.POSTED) "POST" else "SUBMIT",
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    reason = if (mosque.soloMode && status == JournalStatus.POSTED) "একক-ব্যবস্থাপনা সরাসরি পোস্টিং" else "",
                    createdAt = now
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "JOURNAL_${status}",
                    entityType = "JOURNAL_ENTRY",
                    entityId = entryId,
                    summary = "${cmd.kind}: $cleanMemo (${MoneyMath.formatMoney(cmd.amountMinor, mosque.currencyCode)})",
                    createdAt = now
                )
            )
            DomainResult.Success(entry)
        }

        if (result is DomainResult.Success) {
            prefs.recordLocalCommit(now)
        }
        return result
    }

    /**
     * Edits and resubmits a RETURNED journal entry with version concurrency check (P1-15).
     * Never mutates a POSTED entry.
     */
    suspend fun resubmitReturnedEntry(
        entryId: String,
        expectedVersion: Int,
        amountMinor: Long,
        localDate: String,
        primaryAssetAccountId: String,
        counterAccountId: String,
        fundId: String,
        paymentMethod: String,
        memo: String,
        referenceNo: String
    ): DomainResult<JournalEntryEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.DRAFT_FINANCE)

        if (!MosqueDateValidator.isValidIsoDate(localDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন", "Invalid date: $localDate", "INVALID_DATE")
        }
        if (amountMinor <= 0L || amountMinor > MoneyMath.MAX_SAFE_MINOR) {
            return DomainResult.Failure("সঠিক ধনাত্মক টাকার অঙ্ক দিন", "Enter a valid positive amount")
        }
        val cleanMemo = memo.trim()
        if (cleanMemo.isEmpty()) {
            return DomainResult.Failure("লেনদেনের বিবরণ লিখুন", "Description is required")
        }

        val now = clock.nowMillis()
        val result = db.withTransaction {
            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val entry = db.accountingDao().getEntryById(actor.mosqueId, entryId)
                ?: return@withTransaction DomainResult.Failure("লেনদেন পাওয়া যায়নি", "Entry not found")

            if (entry.status != JournalStatus.RETURNED) {
                return@withTransaction DomainResult.Failure("শুধুমাত্র সংশোধনের জন্য ফেরত লেনদেন সম্পাদনা করা যায়", "Only RETURNED entries can be edited and resubmitted")
            }
            if (entry.version != expectedVersion) {
                return@withTransaction DomainResult.Failure("লেনদেনটি ইতিমধ্যে পরিবর্তিত হয়েছে", "Stale version conflict", "STALE_VERSION")
            }
            if (entry.createdByUserId != actor.userId && actor.role != RoleCode.OWNER_ADMIN) {
                return@withTransaction DomainResult.Failure("শুধুমাত্র মূল দাখিলকারী বা অ্যাডমিন সংশোধন করতে পারবেন", "Only the creator or Owner/Admin can resubmit")
            }

            val period = ensureOpenPeriod(actor.mosqueId, localDate)
                ?: return@withTransaction DomainResult.Failure("এই তারিখের হিসাবকাল বন্ধ করা হয়েছে", "Fiscal period is closed", "PERIOD_CLOSED")
            val primaryAcc = db.accountingDao().getAccount(actor.mosqueId, primaryAssetAccountId)
            val counterAcc = db.accountingDao().getAccount(actor.mosqueId, counterAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            if (primaryAcc == null || !primaryAcc.active || counterAcc == null || !counterAcc.active || fund == null || !fund.active) {
                return@withTransaction DomainResult.Failure("সক্রিয় হিসাব ও তহবিল নির্বাচন করুন", "Select active accounts and fund")
            }
            validateAccountTypesForKind(entry.kind, primaryAcc, counterAcc)?.let { return@withTransaction it }

            if (entry.kind == JournalKind.EXPENSE && fund.restricted) {
                val available = db.accountingDao().getFundBalance(actor.mosqueId, fund.id)?.netResourceMinor ?: 0L
                if (amountMinor > available) {
                    return@withTransaction DomainResult.Failure(
                        "সংরক্ষিত তহবিলে (${fund.nameBn}) পর্যাপ্ত স্থিতি নেই",
                        "Insufficient balance in restricted fund (${fund.nameEn})",
                        "INSUFFICIENT_FUND"
                    )
                }
            }

            val newLines = buildDoubleEntryLines(
                entryId = entry.id,
                mosqueId = actor.mosqueId,
                kind = entry.kind,
                amountMinor = amountMinor,
                primaryAssetAccountId = primaryAcc.id,
                counterAccountId = counterAcc.id,
                fundId = fund.id,
                memo = cleanMemo
            )
            validateBalancedLines(newLines)

            val needsApproval = !actor.has(Permission.POST_FINANCE) ||
                (mosque.makerCheckerEnabled && entry.kind == JournalKind.EXPENSE && amountMinor >= mosque.approvalThresholdMinor)
            val newStatus = if (needsApproval) JournalStatus.SUBMITTED else JournalStatus.POSTED
            val receiptNo = if (newStatus == JournalStatus.POSTED) {
                val prefix = when (entry.kind) {
                    JournalKind.EXPENSE -> "VCHR"
                    JournalKind.TRANSFER -> "TRNS"
                    else -> "RCPT"
                }
                allocateReceiptNumber(actor.mosqueId, prefix, localDate)
            } else null

            val updated = entry.copy(
                periodId = period.id,
                localDate = localDate,
                status = newStatus,
                version = entry.version + 1,
                memo = cleanMemo,
                referenceNo = referenceNo.trim(),
                paymentMethod = paymentMethod,
                totalAmountMinor = amountMinor,
                payloadHash = PasswordHasher.sha256Hex("RESUBMIT|${entry.id}|${entry.version + 1}|$amountMinor|$localDate|$cleanMemo"),
                approvedByUserId = if (newStatus == JournalStatus.POSTED) actor.userId else null,
                postedAt = if (newStatus == JournalStatus.POSTED) now else null,
                receiptNo = receiptNo,
                rejectionReason = null
            )

            db.accountingDao().deleteLinesForUnpostedEntry(actor.mosqueId, entry.id)
            db.accountingDao().updateJournalEntry(updated)
            db.accountingDao().insertJournalLines(newLines)
            db.accountingDao().insertApprovalRecord(
                ApprovalRecordEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    entryId = entry.id,
                    entryVersion = updated.version,
                    action = "RESUBMIT",
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    reason = "সংশোধন করে পুনরায় দাখিল",
                    createdAt = now
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "JOURNAL_RESUBMITTED",
                    entityType = "JOURNAL_ENTRY",
                    entityId = entry.id,
                    summary = "ফেরত লেনদেন সংশোধন ও পুনঃদাখিল: $cleanMemo (${MoneyMath.formatMoney(amountMinor, mosque.currencyCode)})",
                    createdAt = now
                )
            )
            DomainResult.Success(updated)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    /**
     * Records a Friday / Event donation box denomination count, writes normalized denomination rows (P1-14),
     * enforces module policy (P1-08), and atomically links one balanced journal entry.
     */
    suspend fun recordCashboxCollection(cmd: CashboxCountCommand): DomainResult<CashboxCollectionEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.COUNT_CASHBOX)

        if (!MosqueDateValidator.isValidIsoDate(cmd.collectionDate)) {
            return DomainResult.Failure("সঠিক সংগ্রহের তারিখ দিন", "Invalid collection date", "INVALID_DATE")
        }

        val cleanBox = cmd.boxName.trim().ifEmpty { "মূল দানবাক্স" }
        val cleanCounter = cmd.countedByName.trim().ifEmpty { actor.displayName }

        var totalMinor = 0L
        val denomJson = JSONObject()
        val positiveDenoms = mutableListOf<Triple<Long, Int, Long>>()
        cmd.denominationsCount.forEach { (denomMinor, qty) ->
            if (denomMinor <= 0L || qty < 0) {
                return DomainResult.Failure("নোটের মান ও সংখ্যা সঠিক হতে হবে", "Denomination value and count must be valid")
            }
            if (qty > 0) {
                val lineTotal = MoneyMath.checkedMultiply(denomMinor, qty)
                totalMinor = MoneyMath.checkedAdd(totalMinor, lineTotal)
                denomJson.put(denomMinor.toString(), qty)
                positiveDenoms.add(Triple(denomMinor, qty, lineTotal))
            }
        }
        if (totalMinor <= 0L) {
            return DomainResult.Failure("কমপক্ষে একটি নোট/কয়েন গণনা লিখুন", "Enter at least one denomination count")
        }

        val now = clock.nowMillis()
        val payloadHash = PasswordHasher.sha256Hex("CASHBOX|$cleanBox|${cmd.collectionDate}|$totalMinor|$denomJson")

        val result = db.withTransaction {
            if (!isModuleEnabled(actor.mosqueId, ModuleKey.CASHBOX)) {
                return@withTransaction DomainResult.Failure("দানবাক্স মডিউল নিষ্ক্রিয় রয়েছে", "Cashbox module is disabled", "MODULE_DISABLED")
            }

            val existing = db.accountingDao().findByOperationId(actor.mosqueId, cmd.operationId)
            if (existing != null) {
                val existingBox = db.accountingDao().getAllCashboxCollections(actor.mosqueId)
                    .firstOrNull { it.journalEntryId == existing.id }
                if (existingBox != null) return@withTransaction DomainResult.Success(existingBox)
            }

            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val period = ensureOpenPeriod(actor.mosqueId, cmd.collectionDate)
                ?: return@withTransaction DomainResult.Failure("এই হিসাবকাল বন্ধ আছে", "Fiscal period is closed")

            // P0-05: No silent fallback to unrelated account — require active 4003 INCOME account
            val cashboxIncomeAccount = db.accountingDao().getAccountByCode(actor.mosqueId, "4003")
                ?.takeIf { it.active && it.type == AccountType.INCOME }
                ?: return@withTransaction DomainResult.Failure(
                    "সক্রিয় দানবাক্স আয় হিসাব (কোড 4003) পাওয়া যায়নি",
                    "Active Donation Box Income account (4003) is required",
                    "MISSING_ACCOUNT"
                )

            val destAsset = db.accountingDao().getAccount(actor.mosqueId, cmd.destinationAssetAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, cmd.fundId)
            if (destAsset == null || !destAsset.active || destAsset.type != AccountType.ASSET || fund == null || !fund.active) {
                return@withTransaction DomainResult.Failure("সঠিক সক্রিয় সম্পদ হিসাব ও তহবিল নির্বাচন করুন", "Select valid active asset account and fund", "INVALID_ACCOUNT_TYPE")
            }

            val canDirectPost = actor.has(Permission.POST_FINANCE) && !mosque.makerCheckerEnabled
            val status = if (canDirectPost) JournalStatus.POSTED else JournalStatus.SUBMITTED
            val entryId = UUID.randomUUID().toString()
            val receiptNo = if (status == JournalStatus.POSTED) {
                allocateReceiptNumber(actor.mosqueId, "BOX", cmd.collectionDate)
            } else null

            val memo = "$cleanBox — ${cmd.eventLabel.trim().ifEmpty { "জুমা সংগ্রহ" }}"
            val lines = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, destAsset.id, fund.id, debitMinor = totalMinor, creditMinor = 0L, description = memo),
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, cashboxIncomeAccount.id, fund.id, debitMinor = 0L, creditMinor = totalMinor, description = memo)
            )
            validateBalancedLines(lines)

            val entry = JournalEntryEntity(
                id = entryId,
                mosqueId = actor.mosqueId,
                periodId = period.id,
                localDate = cmd.collectionDate,
                currencyCode = mosque.currencyCode,
                kind = JournalKind.CASHBOX,
                status = status,
                version = 1,
                memo = memo,
                referenceNo = cleanBox,
                paymentMethod = PaymentMethodCode.CASH,
                totalAmountMinor = totalMinor,
                operationId = cmd.operationId,
                payloadHash = payloadHash,
                createdByUserId = actor.userId,
                approvedByUserId = if (status == JournalStatus.POSTED) actor.userId else null,
                postedAt = if (status == JournalStatus.POSTED) now else null,
                receiptNo = receiptNo,
                createdAt = now
            )
            db.accountingDao().insertJournalEntry(entry)
            db.accountingDao().insertJournalLines(lines)

            val boxId = UUID.randomUUID().toString()
            val boxEntity = CashboxCollectionEntity(
                id = boxId,
                mosqueId = actor.mosqueId,
                boxName = cleanBox,
                collectionDate = cmd.collectionDate,
                eventLabel = cmd.eventLabel.trim().ifEmpty { "জুমা" },
                totalMinor = totalMinor,
                denominationsJson = denomJson.toString(),
                countedByName = cleanCounter,
                checkedByName = cmd.checkedByName.trim(),
                discrepancyNote = cmd.discrepancyNote.trim(),
                status = status,
                journalEntryId = entryId,
                createdByUserId = actor.userId,
                createdAt = now
            )
            db.accountingDao().insertCashboxCollection(boxEntity)
            db.accountingDao().insertCashboxDenominations(
                positiveDenoms.map { (denom, qty, subtotal) ->
                    CashboxDenominationEntity(
                        collectionId = boxId,
                        mosqueId = actor.mosqueId,
                        denominationMinor = denom,
                        noteCount = qty,
                        subtotalMinor = subtotal
                    )
                }
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "CASHBOX_$status",
                    entityType = "CASHBOX",
                    entityId = boxEntity.id,
                    summary = "$memo: ${MoneyMath.formatMoney(totalMinor, mosque.currencyCode)}",
                    createdAt = now
                )
            )
            DomainResult.Success(boxEntity)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    /**
     * Approves, returns, or rejects a SUBMITTED journal entry with maker-checker,
     * version concurrency guard, AND approval-time restricted-fund revalidation (P0-02).
     */
    suspend fun reviewJournalEntry(
        entryId: String,
        expectedVersion: Int,
        approve: Boolean,
        returnForEdit: Boolean = false,
        reason: String = ""
    ): DomainResult<JournalEntryEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.APPROVE_FINANCE)

        val now = clock.nowMillis()
        val result = db.withTransaction {
            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val entry = db.accountingDao().getEntryById(actor.mosqueId, entryId)
                ?: return@withTransaction DomainResult.Failure("লেনদেন পাওয়া যায়নি", "Entry not found")

            if (entry.status != JournalStatus.SUBMITTED) {
                return@withTransaction DomainResult.Failure("এই লেনদেনটি অনুমোদনের অপেক্ষায় নেই", "Entry is not pending approval")
            }
            if (entry.version != expectedVersion) {
                return@withTransaction DomainResult.Failure("লেনদেনটি ইতিমধ্যে পরিবর্তিত হয়েছে", "Stale version conflict", "STALE_VERSION")
            }
            if (approve && mosque.makerCheckerEnabled && !mosque.soloMode && entry.createdByUserId == actor.userId) {
                return@withTransaction DomainResult.Failure(
                    "নিজের দাখিলকৃত লেনদেন নিজে অনুমোদন করা যাবে না (দ্বৈত যাচাই চালু আছে)",
                    "Self-approval blocked while maker-checker policy is active",
                    "SELF_APPROVAL_BLOCKED"
                )
            }
            if (!approve && reason.trim().isEmpty()) {
                return@withTransaction DomainResult.Failure("ফেরত বা বাতিলের কারণ উল্লেখ করুন", "Please specify a reason")
            }

            val updated = if (approve) {
                val period = ensureOpenPeriod(actor.mosqueId, entry.localDate)
                    ?: return@withTransaction DomainResult.Failure("হিসাবকাল বন্ধ আছে", "Fiscal period is closed")
                val lines = db.accountingDao().getLinesForEntry(actor.mosqueId, entry.id)
                validateBalancedLines(lines)

                // P0-02: Re-verify active accounts, active funds, and live restricted-fund balances AT APPROVAL TIME inside the write transaction!
                val restrictedOutflowByFund = mutableMapOf<String, Long>()
                for (line in lines) {
                    val acc = db.accountingDao().getAccount(actor.mosqueId, line.accountId)
                    if (acc == null || !acc.active) {
                        return@withTransaction DomainResult.Failure("অনুমোদনের সময় সংশ্লিষ্ট হিসাব নিষ্ক্রিয় পাওয়া গেছে", "Referenced account is inactive", "INVALID_ACCOUNT")
                    }
                    val fund = db.accountingDao().getFund(actor.mosqueId, line.fundId)
                    if (fund == null || !fund.active) {
                        return@withTransaction DomainResult.Failure("অনুমোদনের সময় সংশ্লিষ্ট তহবিল নিষ্ক্রিয় পাওয়া গেছে", "Referenced fund is inactive", "INVALID_FUND")
                    }
                    if (fund.restricted && acc.type == AccountType.ASSET && line.creditMinor > 0L) {
                        val prev = restrictedOutflowByFund[fund.id] ?: 0L
                        restrictedOutflowByFund[fund.id] = MoneyMath.checkedAdd(prev, line.creditMinor)
                    }
                }
                for ((fundId, requiredOutflow) in restrictedOutflowByFund) {
                    val fundRow = db.accountingDao().getFundBalance(actor.mosqueId, fundId)
                    val available = fundRow?.netResourceMinor ?: 0L
                    if (requiredOutflow > available) {
                        return@withTransaction DomainResult.Failure(
                            "অনুমোদনের সময় সংরক্ষিত তহবিলে (${fundRow?.nameBn ?: fundId}) পর্যাপ্ত স্থিতি নেই",
                            "Insufficient restricted fund balance at approval time",
                            "INSUFFICIENT_FUND"
                        )
                    }
                }

                val prefix = when (entry.kind) {
                    JournalKind.EXPENSE, JournalKind.PAYROLL, JournalKind.WELFARE_DISBURSEMENT -> "VCHR"
                    JournalKind.CASHBOX -> "BOX"
                    JournalKind.TRANSFER -> "TRNS"
                    else -> "RCPT"
                }
                val receiptNo = allocateReceiptNumber(actor.mosqueId, prefix, entry.localDate)
                entry.copy(
                    periodId = period.id,
                    status = JournalStatus.POSTED,
                    version = entry.version + 1,
                    approvedByUserId = actor.userId,
                    postedAt = now,
                    receiptNo = receiptNo
                )
            } else {
                entry.copy(
                    status = if (returnForEdit) JournalStatus.RETURNED else JournalStatus.REJECTED,
                    version = entry.version + 1,
                    rejectionReason = reason.trim()
                )
            }

            db.accountingDao().updateJournalEntry(updated)
            db.accountingDao().insertApprovalRecord(
                ApprovalRecordEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    entryId = entry.id,
                    entryVersion = updated.version,
                    action = if (approve) "APPROVE" else if (returnForEdit) "RETURN" else "REJECT",
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    reason = reason.trim(),
                    createdAt = now
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = if (approve) "JOURNAL_APPROVED" else if (returnForEdit) "JOURNAL_RETURNED" else "JOURNAL_REJECTED",
                    entityType = "JOURNAL_ENTRY",
                    entityId = entry.id,
                    summary = "${entry.memo}: ${updated.status} ${reason.trim()}",
                    createdAt = now
                )
            )
            DomainResult.Success(updated)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    /**
     * Reverses a POSTED journal entry immutably with opposite-side lines,
     * atomically releasing linked contribution allocations, payroll runs, AND welfare disbursements (P1-11).
     */
    suspend fun reversePostedEntry(originalEntryId: String, reason: String): DomainResult<JournalEntryEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.REVERSE_FINANCE)

        val cleanReason = reason.trim()
        if (cleanReason.length < 3) {
            return DomainResult.Failure("সংশোধন/বাতিলের স্পষ্ট কারণ লিখুন", "Provide a clear reversal reason")
        }
        val now = clock.nowMillis()
        val result = db.withTransaction {
            val original = db.accountingDao().getEntryById(actor.mosqueId, originalEntryId)
                ?: return@withTransaction DomainResult.Failure("মূল লেনদেন পাওয়া যায়নি", "Original entry not found")
            if (original.status != JournalStatus.POSTED) {
                return@withTransaction DomainResult.Failure("শুধুমাত্র পোস্ট হওয়া লেনদেন রিভার্স করা যায়", "Only posted entries can be reversed")
            }
            if (original.kind == JournalKind.REVERSAL) {
                return@withTransaction DomainResult.Failure("রিভার্সাল এন্ট্রি পুনরায় রিভার্স করা যায় না", "Cannot reverse a reversal entry")
            }
            if (db.accountingDao().findReversalFor(actor.mosqueId, original.id) != null) {
                return@withTransaction DomainResult.Failure("এই লেনদেনটি ইতিমধ্যে রিভার্স করা হয়েছে", "Entry has already been reversed", "ALREADY_REVERSED")
            }

            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val today = clock.todayIso(mosque.zoneId)
            val period = ensureOpenPeriod(actor.mosqueId, today)
                ?: return@withTransaction DomainResult.Failure("বর্তমান হিসাবকাল বন্ধ আছে", "Current fiscal period is closed")

            val originalLines = db.accountingDao().getLinesForEntry(actor.mosqueId, original.id)
            if (originalLines.isEmpty()) {
                return@withTransaction DomainResult.Failure("মূল এন্ট্রির লাইন পাওয়া যায়নি", "Original lines missing")
            }

            val reversalId = UUID.randomUUID().toString()
            val reversedLines = originalLines.map { line ->
                JournalLineEntity(
                    id = UUID.randomUUID().toString(),
                    entryId = reversalId,
                    mosqueId = actor.mosqueId,
                    accountId = line.accountId,
                    fundId = line.fundId,
                    debitMinor = line.creditMinor,
                    creditMinor = line.debitMinor,
                    description = "রিভার্সাল: ${line.description}"
                )
            }
            validateBalancedLines(reversedLines)

            val revNo = allocateReceiptNumber(actor.mosqueId, "REV", today)
            val reversalEntry = JournalEntryEntity(
                id = reversalId,
                mosqueId = actor.mosqueId,
                periodId = period.id,
                localDate = today,
                currencyCode = original.currencyCode,
                kind = JournalKind.REVERSAL,
                status = JournalStatus.POSTED,
                version = 1,
                memo = "রিভার্সাল (${original.receiptNo ?: original.id.take(6)}): $cleanReason",
                referenceNo = original.receiptNo.orEmpty(),
                personId = original.personId,
                personDisplayName = original.personDisplayName,
                paymentMethod = original.paymentMethod,
                totalAmountMinor = original.totalAmountMinor,
                operationId = "REV-${original.id}",
                payloadHash = PasswordHasher.sha256Hex("REV|${original.id}|$cleanReason"),
                createdByUserId = actor.userId,
                approvedByUserId = actor.userId,
                postedAt = now,
                reversesEntryId = original.id,
                receiptNo = revNo,
                createdAt = now
            )

            db.accountingDao().insertJournalEntry(reversalEntry)
            db.accountingDao().insertJournalLines(reversedLines)

            // Release any linked contribution allocations and recalculate obligation statuses atomically
            val activeAllocs = db.contributionDao().getActiveAllocationsForEntry(actor.mosqueId, original.id)
            if (activeAllocs.isNotEmpty()) {
                db.contributionDao().markAllocationsReversed(actor.mosqueId, original.id, reversalId)
                activeAllocs.map { it.obligationId }.distinct().forEach { obId ->
                    val ob = db.contributionDao().getObligationById(actor.mosqueId, obId)
                    if (ob != null && ob.status != ObligationStatus.WAIVED) {
                        val remainingPaid = db.contributionDao().getActiveAllocatedSum(actor.mosqueId, obId)
                        val netDue = (ob.dueMinor - ob.waiverMinor).coerceAtLeast(0L)
                        val newStatus = when {
                            remainingPaid <= 0L -> ObligationStatus.OPEN
                            remainingPaid >= netDue -> ObligationStatus.PAID
                            else -> ObligationStatus.PARTIAL
                        }
                        db.contributionDao().updateObligation(ob.copy(status = newStatus))
                    }
                }
            }

            // Release any linked payroll run paid status atomically
            val linkedPayroll = db.governanceAndOpsDao().findPayrollByJournalId(actor.mosqueId, original.id)
            if (linkedPayroll != null) {
                db.governanceAndOpsDao().updatePayrollRun(linkedPayroll.copy(status = PayrollStatus.REVERSED))
            }

            // P1-11: Release any linked welfare disbursement atomically
            val linkedWelfare = db.governanceAndOpsDao().findWelfareByJournalId(actor.mosqueId, original.id)
            if (linkedWelfare != null) {
                db.governanceAndOpsDao().updateWelfareCase(
                    linkedWelfare.copy(
                        status = WelfareStatus.REVERSED,
                        reversedByEntryId = reversalId
                    )
                )
            }

            db.accountingDao().insertApprovalRecord(
                ApprovalRecordEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    entryId = original.id,
                    entryVersion = original.version,
                    action = "REVERSE",
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    reason = cleanReason,
                    createdAt = now
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "JOURNAL_REVERSED",
                    entityType = "JOURNAL_ENTRY",
                    entityId = original.id,
                    summary = "লেনদেন রিভার্স: ${original.memo} — কারণ: $cleanReason",
                    createdAt = now
                )
            )
            DomainResult.Success(reversalEntry)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    suspend fun recordCashReconciliation(
        accountId: String,
        countedMinor: Long,
        asOfDate: String,
        note: String
    ): DomainResult<CashReconciliationEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.RECONCILE_CASH)
        if (!MosqueDateValidator.isValidIsoDate(asOfDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন", "Invalid reconciliation date", "INVALID_DATE")
        }
        if (countedMinor < 0L) {
            return DomainResult.Failure("গণনাকৃত টাকা ঋণাত্মক হতে পারে না", "Counted cash cannot be negative")
        }
        val now = clock.nowMillis()
        val rec = db.withTransaction {
            val acc = db.accountingDao().getAccount(actor.mosqueId, accountId)
            if (acc == null || !acc.active || acc.type != AccountType.ASSET) {
                return@withTransaction null
            }
            val balances = db.accountingDao().getTrialBalanceAsOf(actor.mosqueId, asOfDate)
            val bookMinor = balances.firstOrNull { it.accountId == accountId }?.netBalanceMinor ?: 0L
            val discrepancy = countedMinor - bookMinor
            val entity = CashReconciliationEntity(
                id = UUID.randomUUID().toString(),
                mosqueId = actor.mosqueId,
                accountId = accountId,
                asOfDate = asOfDate,
                bookMinor = bookMinor,
                countedMinor = countedMinor,
                discrepancyMinor = discrepancy,
                note = note.trim(),
                reviewerUserId = actor.userId,
                reviewerName = actor.displayName,
                createdAt = now
            )
            db.accountingDao().insertReconciliation(entity)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "CASH_RECONCILED",
                    entityType = "RECONCILIATION",
                    entityId = entity.id,
                    summary = "ক্যাশ মেলানো ($asOfDate): বই ${MoneyMath.formatMoney(bookMinor)}, হাতে ${MoneyMath.formatMoney(countedMinor)}, পার্থক্য ${MoneyMath.formatMoney(discrepancy)}",
                    createdAt = now
                )
            )
            entity
        } ?: return DomainResult.Failure("সক্রিয় নগদ/ব্যাংক হিসাব নির্বাচন করুন", "Select an active asset account")
        prefs.recordLocalCommit(now)
        return DomainResult.Success(rec)
    }

    suspend fun createFund(
        code: String,
        nameBn: String,
        nameEn: String,
        restricted: Boolean,
        allowedPurpose: String
    ): DomainResult<FundEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_FUNDS_ACCOUNTS)
        val cleanCode = code.trim().uppercase().replace(" ", "")
        if (cleanCode.length < 2 || nameBn.trim().length < 2) {
            return DomainResult.Failure("তহবিলের কোড ও নাম লিখুন", "Provide fund code and name")
        }
        val exists = db.accountingDao().getAllFunds(actor.mosqueId).any { it.code.equals(cleanCode, ignoreCase = true) }
        if (exists) {
            return DomainResult.Failure("এই কোডের তহবিল ইতিমধ্যে রয়েছে", "Fund code already exists")
        }
        val now = clock.nowMillis()
        val fund = FundEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            code = cleanCode,
            nameBn = nameBn.trim(),
            nameEn = nameEn.trim().ifEmpty { nameBn.trim() },
            restricted = restricted,
            allowedPurpose = allowedPurpose.trim(),
            active = true
        )
        db.accountingDao().insertFund(fund)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(fund)
    }

    suspend fun closeFiscalPeriod(periodId: String): DomainResult<FiscalPeriodEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.CLOSE_PERIOD)
        val now = clock.nowMillis()
        val result = db.withTransaction {
            val period = db.accountingDao().getAllFiscalPeriods(actor.mosqueId).firstOrNull { it.id == periodId }
                ?: return@withTransaction DomainResult.Failure("হিসাবকাল পাওয়া যায়নি", "Fiscal period not found")
            if (period.status == "CLOSED") {
                return@withTransaction DomainResult.Failure("এই হিসাবকাল ইতিমধ্যে বন্ধ আছে", "Period is already closed")
            }
            val pending = db.accountingDao().countPendingApprovalsInRange(actor.mosqueId, period.startDate, period.endDate)
            if (pending > 0) {
                return@withTransaction DomainResult.Failure(
                    "এই সময়ে $pending টি অনুমোদনের অপেক্ষমাণ লেনদেন রয়েছে — আগে নিষ্পত্তি করুন",
                    "$pending pending approval(s) remain in this period"
                )
            }
            val tb = db.accountingDao().getTrialBalanceAsOf(actor.mosqueId, period.endDate)
            val totalDr = tb.sumOf { it.totalDebitMinor }
            val totalCr = tb.sumOf { it.totalCreditMinor }
            if (totalDr != totalCr) {
                return@withTransaction DomainResult.Failure("ট্রায়াল ব্যালেন্স সমতায় নেই!", "Trial balance is out of balance")
            }
            val hash = PasswordHasher.sha256Hex("${period.id}|$totalDr|$totalCr|${tb.size}")
            val closed = period.copy(
                status = "CLOSED",
                closedAt = now,
                closedByUserId = actor.userId,
                snapshotHash = hash
            )
            db.accountingDao().updateFiscalPeriod(closed)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "PERIOD_CLOSED",
                    entityType = "FISCAL_PERIOD",
                    entityId = period.id,
                    summary = "হিসাবকাল বন্ধ করা হয়েছে: ${period.label} (হ্যাশ: ${hash.take(10)})",
                    createdAt = now
                )
            )
            DomainResult.Success(closed)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    internal suspend fun ensureOpenPeriod(mosqueId: String, localDate: String): FiscalPeriodEntity? {
        if (!MosqueDateValidator.isValidIsoDate(localDate)) return null
        val existing = db.accountingDao().findPeriodForDate(mosqueId, localDate)
        if (existing != null) {
            return if (existing.status == "OPEN") existing else null
        }
        val year = localDate.take(4)
        val created = FiscalPeriodEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = mosqueId,
            label = year,
            startDate = "$year-01-01",
            endDate = "$year-12-31",
            status = "OPEN"
        )
        db.accountingDao().insertFiscalPeriod(created)
        return created
    }

    internal suspend fun allocateReceiptNumber(mosqueId: String, docType: String, localDate: String): String {
        val periodKey = localDate.replace("-", "").take(6) // YYYYMM
        val current = db.accountingDao().getSequence(mosqueId, docType, periodKey)
        val next = current?.nextNumber ?: 1L
        db.accountingDao().upsertSequence(
            ReceiptSequenceEntity(mosqueId, docType, periodKey, next + 1L)
        )
        return "$docType-$periodKey-${next.toString().padStart(4, '0')}"
    }

    internal fun validateBalancedLines(lines: List<JournalLineEntity>) {
        require(lines.size >= 2) { "Journal must contain at least 2 lines" }
        var totalDr = 0L
        var totalCr = 0L
        for (line in lines) {
            require(line.debitMinor >= 0L && line.creditMinor >= 0L) { "Negative line amount prohibited" }
            val hasDr = line.debitMinor > 0L
            val hasCr = line.creditMinor > 0L
            require(hasDr xor hasCr) { "Each journal line must have strictly one positive side" }
            totalDr = MoneyMath.checkedAdd(totalDr, line.debitMinor)
            totalCr = MoneyMath.checkedAdd(totalCr, line.creditMinor)
        }
        require(totalDr > 0L && totalDr == totalCr) { "Journal entry is unbalanced: Dr=$totalDr Cr=$totalCr" }
    }

    private fun buildDoubleEntryLines(
        entryId: String,
        mosqueId: String,
        kind: String,
        amountMinor: Long,
        primaryAssetAccountId: String,
        counterAccountId: String,
        fundId: String,
        memo: String
    ): List<JournalLineEntity> = when (kind) {
        JournalKind.EXPENSE, JournalKind.PAYROLL, JournalKind.WELFARE_DISBURSEMENT -> listOf(
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, counterAccountId, fundId, debitMinor = amountMinor, creditMinor = 0L, description = memo),
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, primaryAssetAccountId, fundId, debitMinor = 0L, creditMinor = amountMinor, description = memo)
        )
        JournalKind.TRANSFER -> listOf(
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, counterAccountId, fundId, debitMinor = amountMinor, creditMinor = 0L, description = memo),
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, primaryAssetAccountId, fundId, debitMinor = 0L, creditMinor = amountMinor, description = memo)
        )
        else -> listOf(
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, primaryAssetAccountId, fundId, debitMinor = amountMinor, creditMinor = 0L, description = memo),
            JournalLineEntity(UUID.randomUUID().toString(), entryId, mosqueId, counterAccountId, fundId, debitMinor = 0L, creditMinor = amountMinor, description = memo)
        )
    }
}
