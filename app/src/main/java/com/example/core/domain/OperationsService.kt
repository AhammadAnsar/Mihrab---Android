package com.example.core.domain

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.model.*
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import java.util.Calendar
import java.util.UUID

data class NextPrayerInfo(
    val prayerCode: PrayerCode,
    val adhanTime: String,
    val jamaatTime: String,
    val sourceType: String,
    val isTomorrow: Boolean,
    val minutesUntilJamaat: Int
)

object NextPrayerCalculator {
    fun resolveNextPrayer(
        schedules: List<PrayerScheduleEntity>,
        currentHm: String,
        dayOfWeek: Int
    ): NextPrayerInfo? {
        if (schedules.isEmpty()) return null
        val nowMinutes = parseHmToMinutes(currentHm) ?: return null
        val isFriday = (dayOfWeek == Calendar.FRIDAY)

        val todaySlots = schedules
            .filter { item ->
                val code = PrayerCode.fromCode(item.prayerCode)
                if (isFriday) code != PrayerCode.DHUHR else code != PrayerCode.JUMUAH
            }
            .mapNotNull { item ->
                val jm = parseHmToMinutes(item.jamaatTime) ?: return@mapNotNull null
                item to jm
            }
            .sortedBy { it.second }

        val upcomingToday = todaySlots.firstOrNull { (_, jm) -> jm > nowMinutes }
        if (upcomingToday != null) {
            val (item, jm) = upcomingToday
            return NextPrayerInfo(
                prayerCode = PrayerCode.fromCode(item.prayerCode),
                adhanTime = item.adhanTime,
                jamaatTime = item.jamaatTime,
                sourceType = item.sourceType,
                isTomorrow = false,
                minutesUntilJamaat = jm - nowMinutes
            )
        }

        val tomorrowFirst = schedules
            .filter { PrayerCode.fromCode(it.prayerCode) != PrayerCode.JUMUAH }
            .mapNotNull { item ->
                val jm = parseHmToMinutes(item.jamaatTime) ?: return@mapNotNull null
                item to jm
            }
            .minByOrNull { it.second } ?: return null

        val (item, jm) = tomorrowFirst
        val minsLeft = (24 * 60 - nowMinutes) + jm
        return NextPrayerInfo(
            prayerCode = PrayerCode.fromCode(item.prayerCode),
            adhanTime = item.adhanTime,
            jamaatTime = item.jamaatTime,
            sourceType = item.sourceType,
            isTomorrow = true,
            minutesUntilJamaat = minsLeft
        )
    }

    fun parseHmToMinutes(hm: String): Int? {
        val parts = hm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatTime12h(hm: String, lang: AppLanguage, useBanglaDigits: Boolean): String {
        val mins = parseHmToMinutes(hm) ?: return hm
        val h24 = mins / 60
        val m = mins % 60
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val period = when (lang) {
            AppLanguage.BANGLA -> when {
                h24 < 6 -> "ভোর"
                h24 < 12 -> "সকাল"
                h24 < 15 -> "দুপুর"
                h24 < 18 -> "বিকাল"
                h24 < 20 -> "সন্ধ্যা"
                else -> "রাত"
            }
            AppLanguage.ENGLISH -> if (h24 < 12) "AM" else "PM"
            AppLanguage.ARABIC -> if (h24 < 12) "ص" else "م"
        }
        val timeCore = "$h12:${m.toString().padStart(2, '0')}"
        val formatted = if (lang == AppLanguage.BANGLA) "$period $timeCore" else "$timeCore $period"
        return MoneyMath.formatDigits(formatted, lang, useBanglaDigits)
    }
}

class OperationsService(
    private val db: MihrabDatabase,
    private val accountingService: AccountingService,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
    // --- People Directory (writes normalized person_roles P1-14) ---
    suspend fun savePerson(
        existingId: String? = null,
        nameBn: String,
        nameEn: String,
        phone: String,
        area: String,
        roles: Set<String>,
        notes: String
    ): DomainResult<PersonEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_PEOPLE)
        val cleanBn = nameBn.trim()
        if (cleanBn.length < 2) {
            return DomainResult.Failure("ব্যক্তির নাম লিখুন", "Please enter person's name")
        }
        val cleanRoles = roles.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val now = clock.nowMillis()
        val entity = if (existingId != null) {
            val prev = db.personDao().getPersonById(actor.mosqueId, existingId)
                ?: return DomainResult.Failure("ব্যক্তি পাওয়া যায়নি", "Person not found")
            prev.copy(
                nameBn = cleanBn,
                nameEn = nameEn.trim(),
                phone = phone.trim(),
                area = area.trim(),
                rolesCsv = cleanRoles.joinToString(","),
                notes = notes.trim()
            )
        } else {
            PersonEntity(
                id = UUID.randomUUID().toString(),
                mosqueId = actor.mosqueId,
                nameBn = cleanBn,
                nameEn = nameEn.trim(),
                phone = phone.trim(),
                area = area.trim(),
                rolesCsv = cleanRoles.joinToString(","),
                notes = notes.trim(),
                active = true,
                createdAt = now
            )
        }
        db.withTransaction {
            if (existingId != null) db.personDao().updatePerson(entity) else db.personDao().insertPerson(entity)
            db.personDao().deleteRolesForPerson(actor.mosqueId, entity.id)
            if (cleanRoles.isNotEmpty()) {
                db.personDao().insertPersonRoles(
                    cleanRoles.map { tag -> PersonRoleEntity(actor.mosqueId, entity.id, tag) }
                )
            }
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(entity)
    }

    suspend fun archivePerson(personId: String): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_PEOPLE)
        val prev = db.personDao().getPersonById(actor.mosqueId, personId)
            ?: return DomainResult.Failure("ব্যক্তি পাওয়া যায়নি", "Person not found")
        db.personDao().updatePerson(prev.copy(active = false))
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(Unit)
    }

    // --- Committee & Meetings ---
    suspend fun createCommitteeTerm(
        title: String,
        startDate: String,
        endDate: String,
        appointmentMethod: String
    ): DomainResult<CommitteeTermEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_COMMITTEE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.COMMITTEE)) {
            return DomainResult.Failure("কমিটি মডিউল নিষ্ক্রিয় রয়েছে", "Committee module is disabled", "MODULE_DISABLED")
        }
        if (title.trim().length < 2) {
            return DomainResult.Failure("কমিটি মেয়াদের শিরোনাম লিখুন", "Enter committee term title")
        }
        if (!MosqueDateValidator.isValidIsoDate(startDate) || !MosqueDateValidator.isValidIsoDate(endDate)) {
            return DomainResult.Failure("সঠিক শুরুর ও শেষের তারিখ দিন", "Invalid term dates", "INVALID_DATE")
        }
        val term = CommitteeTermEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            title = title.trim(),
            startDate = startDate,
            endDate = endDate,
            appointmentMethod = appointmentMethod.trim().ifEmpty { "সাধারণ সভা / শূরা" },
            active = true
        )
        db.governanceAndOpsDao().insertCommitteeTerm(term)
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(term)
    }

    suspend fun addCommitteeMember(
        termId: String,
        personId: String,
        positionBn: String,
        positionEn: String,
        joinedDate: String
    ): DomainResult<CommitteeMemberEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_COMMITTEE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.COMMITTEE)) {
            return DomainResult.Failure("কমিটি মডিউল নিষ্ক্রিয় রয়েছে", "Committee module is disabled", "MODULE_DISABLED")
        }
        val member = CommitteeMemberEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            termId = termId,
            personId = personId,
            positionBn = positionBn.trim(),
            positionEn = positionEn.trim(),
            active = true,
            joinedDate = joinedDate
        )
        db.governanceAndOpsDao().insertCommitteeMember(member)
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(member)
    }

    suspend fun saveMeeting(
        termId: String?,
        meetingDate: String,
        title: String,
        attendeesCount: Int,
        agenda: String,
        minutes: String,
        resolutions: String,
        approveImmediately: Boolean
    ): DomainResult<CommitteeMeetingEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_COMMITTEE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.COMMITTEE)) {
            return DomainResult.Failure("কমিটি মডিউল নিষ্ক্রিয় রয়েছে", "Committee module is disabled", "MODULE_DISABLED")
        }
        if (title.trim().length < 2) {
            return DomainResult.Failure("মিটিংয়ের শিরোনাম লিখুন", "Enter meeting title")
        }
        if (!MosqueDateValidator.isValidIsoDate(meetingDate)) {
            return DomainResult.Failure("মিটিংয়ের তারিখ সঠিক নয়", "Invalid meeting date", "INVALID_DATE")
        }
        val now = clock.nowMillis()
        val meeting = CommitteeMeetingEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            termId = termId,
            meetingDate = meetingDate,
            title = title.trim(),
            attendeesCount = attendeesCount.coerceAtLeast(0),
            agenda = agenda.trim(),
            minutes = minutes.trim(),
            resolutions = resolutions.trim(),
            status = if (approveImmediately) "APPROVED" else "DRAFT",
            createdByUserId = actor.userId,
            createdAt = now
        )
        db.governanceAndOpsDao().insertMeeting(meeting)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(meeting)
    }

    // --- Staff & Payroll ---
    suspend fun addStaffMember(
        personId: String,
        designationBn: String,
        designationEn: String,
        monthlyBaseMinor: Long,
        monthlyAllowanceMinor: Long,
        joinedDate: String
    ): DomainResult<StaffMemberEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_STAFF_PAYROLL)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.STAFF_PAYROLL)) {
            return DomainResult.Failure("জনবল ও বেতন মডিউল নিষ্ক্রিয় রয়েছে", "Staff & payroll module is disabled", "MODULE_DISABLED")
        }
        if (designationBn.trim().isEmpty() || monthlyBaseMinor < 0L || monthlyAllowanceMinor < 0L) {
            return DomainResult.Failure("পদবি ও সঠিক বেতন-ভাতা লিখুন", "Enter valid designation and salary")
        }
        val staff = StaffMemberEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            personId = personId,
            designationBn = designationBn.trim(),
            designationEn = designationEn.trim(),
            monthlyBaseMinor = monthlyBaseMinor,
            monthlyAllowanceMinor = monthlyAllowanceMinor,
            joinedDate = joinedDate,
            status = "ACTIVE"
        )
        db.governanceAndOpsDao().insertStaff(staff)
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(staff)
    }

    suspend fun generateMonthlyPayroll(periodYm: String): DomainResult<Int> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_STAFF_PAYROLL)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.STAFF_PAYROLL)) {
            return DomainResult.Failure("জনবল ও বেতন মডিউল নিষ্ক্রিয় রয়েছে", "Staff & payroll module is disabled", "MODULE_DISABLED")
        }
        if (!MosqueDateValidator.isValidYearMonth(periodYm)) {
            return DomainResult.Failure("মাসের ফরম্যাট সঠিক নয় (YYYY-MM)", "Invalid payroll period", "INVALID_DATE")
        }
        val now = clock.nowMillis()
        val count = db.withTransaction {
            val staffList = db.governanceAndOpsDao().getAllStaff(actor.mosqueId).filter { it.status == "ACTIVE" }
            var created = 0
            for (st in staffList) {
                if (db.governanceAndOpsDao().findPayrollForPeriod(actor.mosqueId, periodYm, st.id) == null) {
                    val gross = MoneyMath.checkedAdd(st.monthlyBaseMinor, st.monthlyAllowanceMinor)
                    db.governanceAndOpsDao().insertPayrollRun(
                        PayrollRunEntity(
                            id = UUID.randomUUID().toString(),
                            mosqueId = actor.mosqueId,
                            periodYm = periodYm,
                            staffId = st.id,
                            baseMinor = st.monthlyBaseMinor,
                            allowanceMinor = st.monthlyAllowanceMinor,
                            deductionMinor = 0L,
                            netMinor = gross,
                            status = PayrollStatus.PENDING,
                            createdByUserId = actor.userId,
                            createdAt = now
                        )
                    )
                    created++
                }
            }
            created
        }
        if (count > 0) prefs.recordLocalCommit(now)
        return DomainResult.Success(count)
    }

    suspend fun approvePayroll(payrollId: String, deductionMinor: Long = 0L): DomainResult<PayrollRunEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_STAFF_PAYROLL)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.STAFF_PAYROLL)) {
            return DomainResult.Failure("জনবল ও বেতন মডিউল নিষ্ক্রিয় রয়েছে", "Staff & payroll module is disabled", "MODULE_DISABLED")
        }
        val run = db.governanceAndOpsDao().getPayrollById(actor.mosqueId, payrollId)
            ?: return DomainResult.Failure("বেতন রেকর্ড পাওয়া যায়নি", "Payroll run not found")
        if (run.status != PayrollStatus.PENDING) {
            return DomainResult.Failure("শুধুমাত্র অপেক্ষমাণ বেতন অনুমোদন করা যায়", "Only pending payroll can be approved")
        }
        if (deductionMinor < 0L) {
            return DomainResult.Failure("কর্তন ঋণাত্মক হতে পারে না", "Deduction cannot be negative")
        }
        val gross = MoneyMath.checkedAdd(run.baseMinor, run.allowanceMinor)
        val net = gross - deductionMinor
        if (net < 0L) {
            return DomainResult.Failure("নীট বেতন ঋণাত্মক হতে পারে না", "Net salary cannot be negative")
        }
        val updated = run.copy(deductionMinor = deductionMinor, netMinor = net, status = PayrollStatus.APPROVED)
        db.governanceAndOpsDao().updatePayrollRun(updated)
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(updated)
    }

    suspend fun payPayrollAtomically(
        payrollId: String,
        assetAccountId: String,
        fundId: String,
        paymentMethod: String,
        localDate: String
    ): DomainResult<PayrollRunEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_STAFF_PAYROLL)
        actor.require(Permission.POST_FINANCE)

        if (!MosqueDateValidator.isValidIsoDate(localDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন", "Invalid payment date", "INVALID_DATE")
        }

        val now = clock.nowMillis()
        val result = db.withTransaction {
            if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.STAFF_PAYROLL)) {
                return@withTransaction DomainResult.Failure("জনবল ও বেতন মডিউল নিষ্ক্রিয় রয়েছে", "Staff & payroll module is disabled", "MODULE_DISABLED")
            }
            val run = db.governanceAndOpsDao().getPayrollById(actor.mosqueId, payrollId)
                ?: return@withTransaction DomainResult.Failure("বেতন রেকর্ড পাওয়া যায়নি", "Payroll record not found")
            if (run.status != PayrollStatus.APPROVED) {
                return@withTransaction DomainResult.Failure("বেতন পরিশোধের আগে অনুমোদন প্রয়োজন", "Payroll must be APPROVED before payment")
            }
            if (run.netMinor <= 0L) {
                return@withTransaction DomainResult.Failure("পরিশোধযোগ্য বেতন শূন্যের বেশি হতে হবে", "Payable net amount must be positive")
            }

            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val period = accountingService.ensureOpenPeriod(actor.mosqueId, localDate)
                ?: return@withTransaction DomainResult.Failure("হিসাবকাল বন্ধ আছে", "Fiscal period is closed")

            val assetAcc = db.accountingDao().getAccount(actor.mosqueId, assetAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            // P0-05 / P1-11: Require active 5001 salary expense account — no silent arbitrary fallback
            val salaryExpAcc = db.accountingDao().getAccountByCode(actor.mosqueId, "5001")
                ?.takeIf { it.active && it.type == AccountType.EXPENSE }
            if (assetAcc == null || !assetAcc.active || assetAcc.type != AccountType.ASSET || fund == null || !fund.active || salaryExpAcc == null) {
                return@withTransaction DomainResult.Failure("সঠিক সক্রিয় নগদ/ব্যাংক হিসাব, বেতন হিসাব (5001) ও তহবিল প্রয়োজন", "Valid active asset account, salary expense account (5001), and fund required", "INVALID_ACCOUNT_TYPE")
            }
            if (fund.restricted) {
                val available = db.accountingDao().getFundBalance(actor.mosqueId, fund.id)?.netResourceMinor ?: 0L
                if (run.netMinor > available) {
                    return@withTransaction DomainResult.Failure("সংরক্ষিত তহবিলে পর্যাপ্ত অর্থ নেই", "Insufficient balance in restricted fund", "INSUFFICIENT_FUND")
                }
            }

            val staff = db.governanceAndOpsDao().getStaffById(actor.mosqueId, run.staffId)
            val person = staff?.let { db.personDao().getPersonById(actor.mosqueId, it.personId) }
            val memo = "বেতন পরিশোধ (${run.periodYm}) — ${person?.nameBn ?: "কর্মী"} (${staff?.designationBn.orEmpty()})"

            val entryId = UUID.randomUUID().toString()
            val voucherNo = accountingService.allocateReceiptNumber(actor.mosqueId, "VCHR", localDate)
            val lines = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, salaryExpAcc.id, fund.id, debitMinor = run.netMinor, creditMinor = 0L, description = memo),
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, assetAcc.id, fund.id, debitMinor = 0L, creditMinor = run.netMinor, description = memo)
            )
            accountingService.validateBalancedLines(lines)

            val entry = JournalEntryEntity(
                id = entryId,
                mosqueId = actor.mosqueId,
                periodId = period.id,
                localDate = localDate,
                currencyCode = mosque.currencyCode,
                kind = JournalKind.PAYROLL,
                status = JournalStatus.POSTED,
                version = 1,
                memo = memo,
                personId = person?.id,
                personDisplayName = person?.nameBn.orEmpty(),
                paymentMethod = paymentMethod,
                totalAmountMinor = run.netMinor,
                operationId = "PAYROLL-${run.id}",
                payloadHash = PasswordHasher.sha256Hex("PAYROLL|${run.id}|${run.netMinor}"),
                createdByUserId = actor.userId,
                approvedByUserId = actor.userId,
                postedAt = now,
                receiptNo = voucherNo,
                createdAt = now
            )

            db.accountingDao().insertJournalEntry(entry)
            db.accountingDao().insertJournalLines(lines)
            val paidRun = run.copy(status = PayrollStatus.PAID, journalEntryId = entryId)
            db.governanceAndOpsDao().updatePayrollRun(paidRun)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "PAYROLL_PAID",
                    entityType = "PAYROLL",
                    entityId = run.id,
                    summary = "$memo: ${MoneyMath.formatMoney(run.netMinor, mosque.currencyCode)} ($voucherNo)",
                    createdAt = now
                )
            )
            DomainResult.Success(paidRun)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    // --- Worship, Notices & Display Studio Settings ---
    suspend fun savePrayerSchedule(
        prayerCode: PrayerCode,
        adhanTime: String,
        jamaatTime: String,
        sourceType: String,
        notes: String
    ): DomainResult<PrayerScheduleEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.EDIT_PRAYER_SCHEDULE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.WORSHIP)) {
            return DomainResult.Failure("নামাজের সময়সূচি মডিউল নিষ্ক্রিয় রয়েছে", "Worship module is disabled", "MODULE_DISABLED")
        }

        if (NextPrayerCalculator.parseHmToMinutes(adhanTime) == null ||
            NextPrayerCalculator.parseHmToMinutes(jamaatTime) == null
        ) {
            return DomainResult.Failure("সঠিক সময় ফরম্যাট দিন (যেমন 05:15 বা 13:15)", "Enter valid 24h time format (HH:mm)")
        }
        val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
        val today = clock.todayIso(mosque.zoneId)
        val existing = db.governanceAndOpsDao().getAllPrayerSchedules(actor.mosqueId)
            .firstOrNull { it.prayerCode == prayerCode.code }

        val entity = PrayerScheduleEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            prayerCode = prayerCode.code,
            adhanTime = adhanTime.trim(),
            jamaatTime = jamaatTime.trim(),
            sourceType = sourceType,
            approvedByLabel = actor.displayName,
            effectiveDate = today,
            notes = notes.trim()
        )
        db.governanceAndOpsDao().upsertPrayerSchedule(entity)
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(entity)
    }

    suspend fun saveNotice(
        title: String,
        body: String,
        category: String,
        eventDate: String,
        showOnDisplay: Boolean
    ): DomainResult<MosqueNoticeEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.VIEW_WORSHIP)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.WORSHIP)) {
            return DomainResult.Failure("নামাজ ও নোটিশ মডিউল নিষ্ক্রিয় রয়েছে", "Worship module is disabled", "MODULE_DISABLED")
        }
        if (title.trim().length < 2) {
            return DomainResult.Failure("নোটিশের শিরোনাম লিখুন", "Enter notice title")
        }
        val canApprove = actor.has(Permission.APPROVE_NOTICES)
        val now = clock.nowMillis()
        val notice = MosqueNoticeEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            title = title.trim(),
            body = body.trim(),
            category = category,
            eventDate = eventDate.trim(),
            status = if (canApprove) NoticeStatus.APPROVED else NoticeStatus.DRAFT,
            showOnDisplay = canApprove && showOnDisplay,
            createdByUserId = actor.userId,
            createdAt = now
        )
        db.governanceAndOpsDao().insertNotice(notice)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(notice)
    }

    suspend fun updateNoticeStatus(noticeId: String, status: String, showOnDisplay: Boolean): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.APPROVE_NOTICES)
        val notice = db.governanceAndOpsDao().getAllNotices(actor.mosqueId).firstOrNull { it.id == noticeId }
            ?: return DomainResult.Failure("নোটিশ পাওয়া যায়নি", "Notice not found")
        db.governanceAndOpsDao().updateNotice(
            notice.copy(status = status, showOnDisplay = status == NoticeStatus.APPROVED && showOnDisplay)
        )
        prefs.recordLocalCommit(clock.nowMillis())
        return DomainResult.Success(Unit)
    }

    suspend fun saveDisplaySettings(
        template: DisplayTemplate,
        use24Hour: Boolean,
        useBanglaDigits: Boolean,
        noticeDurationSec: Int,
        darkTheme: Boolean
    ): DomainResult<DisplaySettingsEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.VIEW_WORSHIP)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.DISPLAY_BOARD)) {
            return DomainResult.Failure("ডিসপ্লে বোর্ড মডিউল নিষ্ক্রিয় রয়েছে", "Display board module is disabled", "MODULE_DISABLED")
        }
        val now = clock.nowMillis()
        val entity = DisplaySettingsEntity(
            mosqueId = actor.mosqueId,
            templateCode = template.code,
            use24Hour = use24Hour,
            useBanglaDigits = useBanglaDigits,
            noticeDurationSec = noticeDurationSec.coerceIn(8, 20),
            darkTheme = darkTheme,
            updatedAt = now
        )
        db.governanceAndOpsDao().upsertDisplaySettings(entity)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(entity)
    }

    // --- Assets & Waqf ---
    suspend fun saveAsset(
        code: String,
        name: String,
        category: String,
        location: String,
        quantity: Int,
        conditionNote: String,
        custodianName: String
    ): DomainResult<MosqueAssetEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_ASSETS_WAQF)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.ASSETS_WAQF)) {
            return DomainResult.Failure("ওয়াকফ ও সম্পদ মডিউল নিষ্ক্রিয় রয়েছে", "Assets & Waqf module is disabled", "MODULE_DISABLED")
        }
        if (code.trim().isEmpty() || name.trim().isEmpty() || quantity < 0) {
            return DomainResult.Failure("সম্পদের কোড, নাম ও সঠিক সংখ্যা দিন", "Provide valid asset code, name, and quantity")
        }
        val now = clock.nowMillis()
        val entity = MosqueAssetEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            code = code.trim().uppercase(),
            name = name.trim(),
            category = category,
            location = location.trim(),
            quantity = quantity,
            conditionNote = conditionNote.trim(),
            custodianName = custodianName.trim(),
            active = true,
            createdAt = now
        )
        db.governanceAndOpsDao().insertAsset(entity)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(entity)
    }

    // --- Welfare / Zakat Cases (OPEN -> APPROVED -> DISBURSED -> REVERSED, P1-11) ---
    suspend fun createWelfareCase(
        aliasName: String,
        category: String,
        requestedMinor: Long,
        fundId: String?,
        notes: String
    ): DomainResult<WelfareCaseEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_WELFARE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.WELFARE)) {
            return DomainResult.Failure("কল্যাণ ও যাকাত মডিউল নিষ্ক্রিয় রয়েছে", "Welfare module is disabled", "MODULE_DISABLED")
        }
        if (aliasName.trim().length < 2 || requestedMinor <= 0L) {
            return DomainResult.Failure("আবেদনকারীর সংক্ষিপ্ত পরিচয় ও পরিমাণ দিন", "Provide minimized alias and requested amount")
        }
        val now = clock.nowMillis()
        val code = "WLF-${(now % 100000).toString().padStart(5, '0')}"
        val entity = WelfareCaseEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            caseCode = code,
            aliasName = aliasName.trim(),
            category = category,
            requestedMinor = requestedMinor,
            approvedMinor = 0L,
            fundId = fundId,
            status = WelfareStatus.OPEN,
            notes = notes.trim(),
            createdByUserId = actor.userId,
            createdAt = now
        )
        db.governanceAndOpsDao().insertWelfareCase(entity)
        prefs.recordLocalCommit(now)
        return DomainResult.Success(entity)
    }

    /**
     * Explicit approval step in Welfare lifecycle: OPEN -> APPROVED (P1-11).
     */
    suspend fun approveWelfareCase(
        caseId: String,
        approvedMinor: Long,
        fundId: String
    ): DomainResult<WelfareCaseEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_WELFARE)
        if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.WELFARE)) {
            return DomainResult.Failure("কল্যাণ ও যাকাত মডিউল নিষ্ক্রিয় রয়েছে", "Welfare module is disabled", "MODULE_DISABLED")
        }
        if (approvedMinor <= 0L) {
            return DomainResult.Failure("অনুমোদিত পরিমাণ শূন্যের বেশি হতে হবে", "Approved amount must be positive")
        }
        val now = clock.nowMillis()
        val result = db.withTransaction {
            val wCase = db.governanceAndOpsDao().getWelfareCase(actor.mosqueId, caseId)
                ?: return@withTransaction DomainResult.Failure("কেস পাওয়া যায়নি", "Welfare case not found")
            if (wCase.status != WelfareStatus.OPEN) {
                return@withTransaction DomainResult.Failure("শুধুমাত্র খোলা (OPEN) আবেদন অনুমোদন করা যায়", "Only OPEN welfare cases can be approved")
            }
            val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            if (fund == null || !fund.active) {
                return@withTransaction DomainResult.Failure("সক্রিয় তহবিল নির্বাচন করুন", "Select an active fund")
            }
            val updated = wCase.copy(
                approvedMinor = approvedMinor,
                fundId = fund.id,
                status = WelfareStatus.APPROVED,
                reviewedByUserId = actor.userId,
                approvedByUserId = actor.userId
            )
            db.governanceAndOpsDao().updateWelfareCase(updated)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "WELFARE_APPROVED",
                    entityType = "WELFARE_CASE",
                    entityId = wCase.id,
                    summary = "কল্যাণ আবেদন অনুমোদিত (${wCase.caseCode}): ${MoneyMath.formatMoney(approvedMinor)}",
                    createdAt = now
                )
            )
            DomainResult.Success(updated)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }

    /**
     * Disburses an APPROVED welfare case atomically (P1-11).
     * Requires explicit active ASSET account, active fund, active 5004 expense account, and valid date.
     */
    suspend fun disburseWelfareCase(
        caseId: String,
        approvedMinor: Long,
        assetAccountId: String,
        fundId: String,
        localDate: String
    ): DomainResult<WelfareCaseEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_WELFARE)
        actor.require(Permission.POST_FINANCE)
        if (!MosqueDateValidator.isValidIsoDate(localDate)) {
            return DomainResult.Failure("সঠিক তারিখ দিন", "Invalid disbursement date", "INVALID_DATE")
        }
        if (approvedMinor <= 0L) {
            return DomainResult.Failure("বিতরণের পরিমাণ সঠিক দিন", "Enter positive disbursement amount")
        }
        val now = clock.nowMillis()
        val result = db.withTransaction {
            if (!accountingService.isModuleEnabled(actor.mosqueId, ModuleKey.WELFARE)) {
                return@withTransaction DomainResult.Failure("কল্যাণ ও যাকাত মডিউল নিষ্ক্রিয় রয়েছে", "Welfare module is disabled", "MODULE_DISABLED")
            }
            val wCase = db.governanceAndOpsDao().getWelfareCase(actor.mosqueId, caseId)
                ?: return@withTransaction DomainResult.Failure("কেস পাওয়া যায়নি", "Welfare case not found")
            if (wCase.status != WelfareStatus.APPROVED) {
                return@withTransaction DomainResult.Failure(
                    "বিতরণের আগে আবেদনটি অনুমোদন (APPROVED) করতে হবে",
                    "Welfare case must be APPROVED before disbursement",
                    "INVALID_LIFECYCLE"
                )
            }
            val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
                ?: return@withTransaction DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
            val period = accountingService.ensureOpenPeriod(actor.mosqueId, localDate)
                ?: return@withTransaction DomainResult.Failure("হিসাবকাল বন্ধ আছে", "Fiscal period is closed")

            val assetAcc = db.accountingDao().getAccount(actor.mosqueId, assetAccountId)
            val fund = db.accountingDao().getFund(actor.mosqueId, fundId)
            val welfareExpAcc = db.accountingDao().getAccountByCode(actor.mosqueId, "5004")
                ?.takeIf { it.active && it.type == AccountType.EXPENSE }
            if (assetAcc == null || !assetAcc.active || assetAcc.type != AccountType.ASSET || fund == null || !fund.active || welfareExpAcc == null) {
                return@withTransaction DomainResult.Failure("সঠিক সক্রিয় সম্পদ হিসাব, কল্যাণ ব্যয় হিসাব (5004) ও তহবিল নির্বাচন করুন", "Select valid active asset account, welfare expense account (5004), and fund", "INVALID_ACCOUNT_TYPE")
            }

            if (fund.restricted) {
                val available = db.accountingDao().getFundBalance(actor.mosqueId, fund.id)?.netResourceMinor ?: 0L
                if (approvedMinor > available) {
                    return@withTransaction DomainResult.Failure("সংরক্ষিত তহবিলে পর্যাপ্ত অর্থ নেই", "Insufficient balance in restricted fund", "INSUFFICIENT_FUND")
                }
            }

            val entryId = UUID.randomUUID().toString()
            val voucherNo = accountingService.allocateReceiptNumber(actor.mosqueId, "VCHR", localDate)
            val memo = "কল্যাণ বিতরণ (${wCase.caseCode} / ${wCase.category})"
            val lines = listOf(
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, welfareExpAcc.id, fund.id, debitMinor = approvedMinor, creditMinor = 0L, description = memo),
                JournalLineEntity(UUID.randomUUID().toString(), entryId, actor.mosqueId, assetAcc.id, fund.id, debitMinor = 0L, creditMinor = approvedMinor, description = memo)
            )
            accountingService.validateBalancedLines(lines)

            db.accountingDao().insertJournalEntry(
                JournalEntryEntity(
                    id = entryId,
                    mosqueId = actor.mosqueId,
                    periodId = period.id,
                    localDate = localDate,
                    currencyCode = mosque.currencyCode,
                    kind = JournalKind.WELFARE_DISBURSEMENT,
                    status = JournalStatus.POSTED,
                    version = 1,
                    memo = memo,
                    referenceNo = wCase.caseCode,
                    paymentMethod = PaymentMethodCode.CASH,
                    totalAmountMinor = approvedMinor,
                    operationId = "WELFARE-${wCase.id}",
                    payloadHash = PasswordHasher.sha256Hex("WLF|${wCase.id}|$approvedMinor"),
                    createdByUserId = actor.userId,
                    approvedByUserId = actor.userId,
                    postedAt = now,
                    receiptNo = voucherNo,
                    createdAt = now
                )
            )
            db.accountingDao().insertJournalLines(lines)

            val updated = wCase.copy(
                approvedMinor = approvedMinor,
                fundId = fund.id,
                status = WelfareStatus.DISBURSED,
                journalEntryId = entryId
            )
            db.governanceAndOpsDao().updateWelfareCase(updated)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "WELFARE_DISBURSED",
                    entityType = "WELFARE_CASE",
                    entityId = wCase.id,
                    summary = "$memo: ${MoneyMath.formatMoney(approvedMinor, mosque.currencyCode)} ($voucherNo)",
                    createdAt = now
                )
            )
            DomainResult.Success(updated)
        }
        if (result is DomainResult.Success) prefs.recordLocalCommit(now)
        return result
    }
}
