package com.example.core.domain

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.model.*
import com.example.core.security.ActiveSession
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import java.util.UUID

sealed class DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>()
    data class Failure(val messageBn: String, val messageEn: String, val code: String = "VALIDATION") : DomainResult<Nothing>() {
        fun message(lang: AppLanguage): String = when (lang) {
            AppLanguage.BANGLA -> messageBn
            AppLanguage.ENGLISH -> messageEn
            AppLanguage.ARABIC -> messageEn
        }
    }
}

data class NewMosqueSetupCommand(
    val nameBn: String,
    val nameEn: String,
    val nameAr: String = "",
    val profileType: MosqueProfileType,
    val district: String,
    val upazila: String,
    val address: String,
    val zoneId: String = "Asia/Dhaka",
    val currencyCode: String = "BDT",
    val fiscalStartMonth: Int = 1,
    val makerCheckerEnabled: Boolean = false,
    val approvalThresholdMinor: Long = 5000_00L,
    val ownerDisplayName: String,
    val ownerUsername: String,
    val ownerPassword: String,
    val openingCashMinor: Long = 0L,
    val openingBankMinor: Long = 0L,
    val openingDateIso: String? = null
)

class AuthAndSetupService(
    private val db: MihrabDatabase,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
    suspend fun isInitialized(): Boolean = db.mosqueDao().getAllMosques().isNotEmpty()

    suspend fun setupNewMosque(cmd: NewMosqueSetupCommand): DomainResult<ActiveSession> {
        val cleanNameBn = cmd.nameBn.trim()
        val cleanNameEn = cmd.nameEn.trim().ifEmpty { cleanNameBn }
        val cleanUser = cmd.ownerUsername.trim().lowercase()
        val cleanDisplay = cmd.ownerDisplayName.trim()

        if (cleanNameBn.length < 2) {
            return DomainResult.Failure("মসজিদের নাম লিখুন", "Please enter the mosque name")
        }
        if (cleanDisplay.length < 2 || cleanUser.length < 3) {
            return DomainResult.Failure("অ্যাডমিনের নাম ও ইউজারনেম (কমপক্ষে ৩ অক্ষর) দিন", "Enter admin name and username (min 3 chars)")
        }
        if (cmd.ownerPassword.length < 6) {
            return DomainResult.Failure("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে", "Password must be at least 6 characters")
        }
        if (cmd.openingCashMinor < 0L || cmd.openingBankMinor < 0L) {
            return DomainResult.Failure("প্রারম্ভিক জের ঋণাত্মক হতে পারে না", "Opening balance cannot be negative")
        }

        val today = cmd.openingDateIso?.takeIf { it.isNotBlank() } ?: clock.todayIso(cmd.zoneId)
        if (!MosqueDateValidator.isValidIsoDate(today)) {
            return DomainResult.Failure("প্রারম্ভিক তারিখ সঠিক নয়", "Invalid opening balance date")
        }

        val now = clock.nowMillis()
        val mosqueId = UUID.randomUUID().toString()
        val ownerId = UUID.randomUUID().toString()
        val year = today.substring(0, 4)

        val hashed = PasswordHasher.hashPassword(cmd.ownerPassword.toCharArray())

        val session = db.withTransaction {
            val mosque = MosqueEntity(
                id = mosqueId,
                nameBn = cleanNameBn,
                nameEn = cleanNameEn,
                nameAr = cmd.nameAr.trim(),
                profileType = cmd.profileType.code,
                district = cmd.district.trim(),
                upazila = cmd.upazila.trim(),
                address = cmd.address.trim(),
                zoneId = cmd.zoneId,
                currencyCode = cmd.currencyCode,
                fiscalStartMonth = cmd.fiscalStartMonth.coerceIn(1, 12),
                approvalThresholdMinor = cmd.approvalThresholdMinor.coerceAtLeast(0L),
                makerCheckerEnabled = cmd.makerCheckerEnabled,
                soloMode = !cmd.makerCheckerEnabled,
                createdAt = now
            )
            db.mosqueDao().insertMosque(mosque)

            ModuleKey.entries.forEach { mod ->
                db.mosqueDao().upsertModule(
                    EnabledModuleEntity(
                        mosqueId = mosqueId,
                        moduleKey = mod.code,
                        enabled = mod.defaultEnabled,
                        updatedAt = now
                    )
                )
            }

            db.governanceAndOpsDao().upsertDisplaySettings(
                DisplaySettingsEntity(
                    mosqueId = mosqueId,
                    templateCode = DisplayTemplate.SANCTUARY_BOARD.code,
                    use24Hour = false,
                    useBanglaDigits = true,
                    noticeDurationSec = 10,
                    darkTheme = true,
                    updatedAt = now
                )
            )

            val owner = AppUserEntity(
                id = ownerId,
                mosqueId = mosqueId,
                displayName = cleanDisplay,
                username = cleanUser,
                roleCode = RoleCode.OWNER_ADMIN.code,
                designationLabel = RoleCode.OWNER_ADMIN.labelBn,
                passwordSalt = hashed.saltHex,
                passwordHash = hashed.hashHex,
                kdfIterations = hashed.iterations,
                active = true,
                createdAt = now
            )
            db.userDao().insertUser(owner)

            val cashAccountId = UUID.randomUUID().toString()
            val bankAccountId = UUID.randomUUID().toString()
            val mobileAccountId = UUID.randomUUID().toString()
            val equityAccountId = UUID.randomUUID().toString()

            val defaultAccounts = listOf(
                AccountEntity(cashAccountId, mosqueId, "1001", "হাতে নগদ", "Cash in Hand", AccountType.ASSET, AccountSubtype.CASH, NormalSide.DEBIT),
                AccountEntity(bankAccountId, mosqueId, "1002", "মসজিদ ব্যাংক হিসাব", "Mosque Bank Account", AccountType.ASSET, AccountSubtype.BANK, NormalSide.DEBIT),
                AccountEntity(mobileAccountId, mosqueId, "1003", "মোবাইল ওয়ালেট (বিকাশ/নগদ)", "Mobile Wallet", AccountType.ASSET, AccountSubtype.MOBILE_WALLET, NormalSide.DEBIT),
                AccountEntity(equityAccountId, mosqueId, "3001", "প্রারম্ভিক মূলধন", "Opening Equity", AccountType.EQUITY, AccountSubtype.OPENING_EQUITY, NormalSide.CREDIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "4001", "সাধারণ দান ও অনুদান", "General Donations", AccountType.INCOME, AccountSubtype.OPERATING_INCOME, NormalSide.CREDIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "4002", "মাসিক চাঁদা আয়", "Monthly Contributions", AccountType.INCOME, AccountSubtype.OPERATING_INCOME, NormalSide.CREDIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "4003", "জুমা ও দানবাক্স সংগ্রহ", "Donation Box Collection", AccountType.INCOME, AccountSubtype.OPERATING_INCOME, NormalSide.CREDIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "4004", "যাকাত ও বিশেষ অনুদান", "Zakat & Special Receipts", AccountType.INCOME, AccountSubtype.OPERATING_INCOME, NormalSide.CREDIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "5001", "ইমাম ও জনবল বেতন-ভাতা", "Staff Salaries & Allowances", AccountType.EXPENSE, AccountSubtype.OPERATING_EXPENSE, NormalSide.DEBIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "5002", "বিদ্যুৎ, পানি ও গ্যাস বিল", "Electricity & Utilities", AccountType.EXPENSE, AccountSubtype.OPERATING_EXPENSE, NormalSide.DEBIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "5003", "মেরামত, নির্মাণ ও রক্ষণাবেক্ষণ", "Repairs & Maintenance", AccountType.EXPENSE, AccountSubtype.OPERATING_EXPENSE, NormalSide.DEBIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "5004", "কল্যাণ ও যাকাত বিতরণ", "Welfare & Zakat Disbursement", AccountType.EXPENSE, AccountSubtype.OPERATING_EXPENSE, NormalSide.DEBIT),
                AccountEntity(UUID.randomUUID().toString(), mosqueId, "5005", "সাধারণ পরিচালনা ব্যয়", "General Operating Expense", AccountType.EXPENSE, AccountSubtype.OPERATING_EXPENSE, NormalSide.DEBIT)
            )
            defaultAccounts.forEach { db.accountingDao().insertAccount(it) }

            val generalFundId = UUID.randomUUID().toString()
            val defaultFunds = listOf(
                FundEntity(generalFundId, mosqueId, "GEN", "সাধারণ তহবিল", "General Fund", restricted = false, allowedPurpose = "সকল বৈধ মসজিদ পরিচালনা ব্যয়"),
                FundEntity(UUID.randomUUID().toString(), mosqueId, "ZAK", "যাকাত ও কল্যাণ তহবিল", "Zakat & Welfare Fund", restricted = true, allowedPurpose = "শুধুমাত্র অনুমোদিত যাকাত ও কল্যাণ বিতরণ"),
                FundEntity(UUID.randomUUID().toString(), mosqueId, "CON", "নির্মাণ ও উন্নয়ন তহবিল", "Construction & Development Fund", restricted = true, allowedPurpose = "মসজিদ নির্মাণ ও অবকাঠামো উন্নয়ন"),
                FundEntity(UUID.randomUUID().toString(), mosqueId, "MKT", "মক্তব ও শিক্ষা তহবিল", "Maktab & Education Fund", restricted = true, allowedPurpose = "মক্তব, কুরআন শিক্ষা ও লাইব্রেরি")
            )
            defaultFunds.forEach { db.accountingDao().insertFund(it) }

            val periodId = UUID.randomUUID().toString()
            db.accountingDao().insertFiscalPeriod(
                FiscalPeriodEntity(
                    id = periodId,
                    mosqueId = mosqueId,
                    label = year,
                    startDate = "$year-01-01",
                    endDate = "$year-12-31",
                    status = "OPEN"
                )
            )

            val openingTotal = MoneyMath.checkedAdd(cmd.openingCashMinor, cmd.openingBankMinor)
            if (openingTotal > 0L) {
                val entryId = UUID.randomUUID().toString()
                val opId = "OPENING-$mosqueId"
                val lines = mutableListOf<JournalLineEntity>()
                if (cmd.openingCashMinor > 0L) {
                    lines.add(
                        JournalLineEntity(
                            id = UUID.randomUUID().toString(),
                            entryId = entryId,
                            mosqueId = mosqueId,
                            accountId = cashAccountId,
                            fundId = generalFundId,
                            debitMinor = cmd.openingCashMinor,
                            creditMinor = 0L,
                            description = "প্রারম্ভিক নগদ জের"
                        )
                    )
                }
                if (cmd.openingBankMinor > 0L) {
                    lines.add(
                        JournalLineEntity(
                            id = UUID.randomUUID().toString(),
                            entryId = entryId,
                            mosqueId = mosqueId,
                            accountId = bankAccountId,
                            fundId = generalFundId,
                            debitMinor = cmd.openingBankMinor,
                            creditMinor = 0L,
                            description = "প্রারম্ভিক ব্যাংক জের"
                        )
                    )
                }
                lines.add(
                    JournalLineEntity(
                        id = UUID.randomUUID().toString(),
                        entryId = entryId,
                        mosqueId = mosqueId,
                        accountId = equityAccountId,
                        fundId = generalFundId,
                        debitMinor = 0L,
                        creditMinor = openingTotal,
                        description = "প্রারম্ভিক মূলধন সমন্বয়"
                    )
                )
                db.accountingDao().insertJournalEntry(
                    JournalEntryEntity(
                        id = entryId,
                        mosqueId = mosqueId,
                        periodId = periodId,
                        localDate = today,
                        currencyCode = cmd.currencyCode,
                        kind = JournalKind.OPENING,
                        status = JournalStatus.POSTED,
                        version = 1,
                        memo = "প্রারম্ভিক হিসাব জের",
                        paymentMethod = PaymentMethodCode.CASH,
                        totalAmountMinor = openingTotal,
                        operationId = opId,
                        payloadHash = PasswordHasher.sha256Hex("$opId|$openingTotal"),
                        createdByUserId = ownerId,
                        approvedByUserId = ownerId,
                        postedAt = now,
                        receiptNo = "OPEN-$year-0001",
                        createdAt = now
                    )
                )
                db.accountingDao().insertJournalLines(lines)
            }

            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = mosqueId,
                    actorUserId = ownerId,
                    actorName = cleanDisplay,
                    actionType = "MOSQUE_CREATED",
                    entityType = "MOSQUE",
                    entityId = mosqueId,
                    summary = "মসজিদ প্রোফাইল তৈরি হয়েছে: $cleanNameBn",
                    createdAt = now
                )
            )

            ActiveSession(
                userId = ownerId,
                mosqueId = mosqueId,
                displayName = cleanDisplay,
                username = cleanUser,
                role = RoleCode.OWNER_ADMIN,
                designationLabel = owner.designationLabel,
                authenticatedAtMillis = now
            )
        }

        prefs.recordLocalCommit(now)
        sessionManager.setAuthenticated(session)
        return DomainResult.Success(session)
    }

    suspend fun authenticate(mosqueId: String, username: String, password: String): DomainResult<ActiveSession> {
        val now = clock.nowMillis()
        val user = db.userDao().findByUsername(mosqueId, username.trim())
            ?: return DomainResult.Failure("ইউজারনেম বা পাসওয়ার্ড সঠিক নয়", "Invalid username or password", "AUTH_FAILED")

        if (!user.active) {
            return DomainResult.Failure("এই অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে", "This user account has been deactivated", "USER_INACTIVE")
        }
        if (user.lockedUntilMillis > now) {
            val secs = ((user.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return DomainResult.Failure(
                "একাধিক ভুল চেষ্টার কারণে $secs সেকেন্ড অপেক্ষা করুন",
                "Too many failed attempts. Please wait ${secs}s",
                "LOCKED_OUT"
            )
        }

        val ok = PasswordHasher.verifyPassword(
            password = password.toCharArray(),
            saltHex = user.passwordSalt,
            expectedHashHex = user.passwordHash,
            iterations = user.kdfIterations
        )
        if (!ok) {
            val attempts = user.failedAttempts + 1
            val lockUntil = if (attempts >= SessionManager.MAX_FAILED_ATTEMPTS) {
                now + SessionManager.LOCKOUT_DURATION_MS
            } else 0L
            db.userDao().updateUser(user.copy(failedAttempts = attempts, lockedUntilMillis = lockUntil))
            return DomainResult.Failure("ইউজারনেম বা পাসওয়ার্ড সঠিক নয়", "Invalid username or password", "AUTH_FAILED")
        }

        if (user.failedAttempts > 0 || user.lockedUntilMillis > 0L) {
            db.userDao().updateUser(user.copy(failedAttempts = 0, lockedUntilMillis = 0L))
        }

        val session = ActiveSession(
            userId = user.id,
            mosqueId = user.mosqueId,
            displayName = user.displayName,
            username = user.username,
            role = RoleCode.fromCode(user.roleCode),
            designationLabel = user.designationLabel,
            authenticatedAtMillis = now
        )
        sessionManager.setAuthenticated(session)
        db.governanceAndOpsDao().insertAuditEvent(
            AuditEventEntity(
                id = UUID.randomUUID().toString(),
                mosqueId = user.mosqueId,
                actorUserId = user.id,
                actorName = user.displayName,
                actionType = "USER_LOGIN",
                entityType = "USER",
                entityId = user.id,
                summary = "${user.displayName} (${session.role.labelBn}) লগইন করেছেন",
                createdAt = now
            )
        )
        return DomainResult.Success(session)
    }

    /**
     * Verifies the currently signed-in user's password for sensitive actions (restore, TV exit, password change).
     */
    suspend fun verifyCurrentUserPassword(password: String): Boolean {
        val actor = sessionManager.current() ?: return false
        val user = db.userDao().getUserById(actor.userId) ?: return false
        if (!user.active || user.mosqueId != actor.mosqueId) return false
        return PasswordHasher.verifyPassword(
            password = password.toCharArray(),
            saltHex = user.passwordSalt,
            expectedHashHex = user.passwordHash,
            iterations = user.kdfIterations
        )
    }

    /**
     * Authenticated self-service password rotation with PBKDF2-HMAC-SHA256 re-salting (P1-09).
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        if (newPassword.length < 6) {
            return DomainResult.Failure("নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে", "New password must be at least 6 characters")
        }
        val user = db.userDao().getUserById(actor.userId)
            ?: return DomainResult.Failure("ব্যবহারকারী পাওয়া যায়নি", "User not found")
        val ok = PasswordHasher.verifyPassword(
            password = currentPassword.toCharArray(),
            saltHex = user.passwordSalt,
            expectedHashHex = user.passwordHash,
            iterations = user.kdfIterations
        )
        if (!ok) {
            return DomainResult.Failure("বর্তমান পাসওয়ার্ড সঠিক নয়", "Current password is incorrect", "AUTH_FAILED")
        }
        val hashed = PasswordHasher.hashPassword(newPassword.toCharArray())
        val now = clock.nowMillis()
        db.withTransaction {
            db.userDao().updateUser(
                user.copy(
                    passwordSalt = hashed.saltHex,
                    passwordHash = hashed.hashHex,
                    kdfIterations = hashed.iterations,
                    failedAttempts = 0,
                    lockedUntilMillis = 0L
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "PASSWORD_CHANGED",
                    entityType = "USER",
                    entityId = actor.userId,
                    summary = "${actor.displayName} নিজের পাসওয়ার্ড পরিবর্তন করেছেন",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(Unit)
    }

    suspend fun createLocalUser(
        displayName: String,
        username: String,
        password: String,
        role: RoleCode,
        designationLabel: String
    ): DomainResult<AppUserEntity> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_USERS_SETTINGS)

        val cleanUser = username.trim().lowercase()
        if (displayName.trim().length < 2 || cleanUser.length < 3 || password.length < 6) {
            return DomainResult.Failure("সঠিক নাম, ইউজারনেম ও কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন", "Provide valid name, username, and password (min 6 chars)")
        }
        val existing = db.userDao().findByUsername(actor.mosqueId, cleanUser)
        if (existing != null) {
            return DomainResult.Failure("এই ইউজারনেম ইতিমধ্যে ব্যবহৃত হয়েছে", "Username already exists")
        }
        val now = clock.nowMillis()
        val hashed = PasswordHasher.hashPassword(password.toCharArray())
        val entity = AppUserEntity(
            id = UUID.randomUUID().toString(),
            mosqueId = actor.mosqueId,
            displayName = displayName.trim(),
            username = cleanUser,
            roleCode = role.code,
            designationLabel = designationLabel.trim().ifEmpty { role.labelBn },
            passwordSalt = hashed.saltHex,
            passwordHash = hashed.hashHex,
            kdfIterations = hashed.iterations,
            active = true,
            createdAt = now
        )
        db.withTransaction {
            db.userDao().insertUser(entity)
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "USER_CREATED",
                    entityType = "USER",
                    entityId = entity.id,
                    summary = "নতুন ব্যবহারকারী যুক্ত: ${entity.displayName} (${role.labelBn})",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(entity)
    }

    suspend fun setUserActive(targetUserId: String, active: Boolean): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_USERS_SETTINGS)
        if (targetUserId == actor.userId && !active) {
            return DomainResult.Failure("নিজের সক্রিয় অ্যাকাউন্ট নিষ্ক্রিয় করা যাবে না", "Cannot deactivate your own active session")
        }
        val target = db.userDao().getUserById(targetUserId)
            ?: return DomainResult.Failure("ব্যবহারকারী পাওয়া যায়নি", "User not found")
        if (target.mosqueId != actor.mosqueId) {
            return DomainResult.Failure("ভিন্ন মসজিদের রেকর্ড", "Cross-mosque access denied")
        }
        val now = clock.nowMillis()
        db.withTransaction {
            db.userDao().updateUser(target.copy(active = active))
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = if (active) "USER_ACTIVATED" else "USER_DEACTIVATED",
                    entityType = "USER",
                    entityId = target.id,
                    summary = "${target.displayName} ${if (active) "সক্রিয়" else "নিষ্ক্রিয়"} করা হয়েছে",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(Unit)
    }

    suspend fun updateMosqueSettings(
        nameBn: String,
        nameEn: String,
        district: String,
        upazila: String,
        address: String,
        registrationRef: String,
        makerCheckerEnabled: Boolean,
        approvalThresholdMinor: Long,
        contactPhone: String = "",
        establishedYear: String = "",
        inactivityLockMinutes: Int = 5
    ): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_USERS_SETTINGS)
        val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
        val now = clock.nowMillis()
        db.withTransaction {
            db.mosqueDao().updateMosque(
                mosque.copy(
                    nameBn = nameBn.trim().ifEmpty { mosque.nameBn },
                    nameEn = nameEn.trim().ifEmpty { mosque.nameEn },
                    district = district.trim(),
                    upazila = upazila.trim(),
                    address = address.trim(),
                    registrationRef = registrationRef.trim(),
                    contactPhone = contactPhone.trim(),
                    establishedYear = establishedYear.trim(),
                    inactivityLockMinutes = inactivityLockMinutes.coerceIn(0, 60),
                    makerCheckerEnabled = makerCheckerEnabled,
                    soloMode = !makerCheckerEnabled,
                    approvalThresholdMinor = approvalThresholdMinor.coerceAtLeast(0L)
                )
            )
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "MOSQUE_UPDATED",
                    entityType = "MOSQUE",
                    entityId = actor.mosqueId,
                    summary = "মসজিদ প্রোফাইল ও অনুমোদন নীতি হালনাগাদ হয়েছে",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(Unit)
    }

    suspend fun updateMosqueLogoPath(logoPath: String): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_USERS_SETTINGS)
        val mosque = db.mosqueDao().getMosqueById(actor.mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")
        val now = clock.nowMillis()
        db.withTransaction {
            db.mosqueDao().updateMosque(mosque.copy(logoPath = logoPath.trim()))
            db.governanceAndOpsDao().insertAuditEvent(
                AuditEventEntity(
                    id = UUID.randomUUID().toString(),
                    mosqueId = actor.mosqueId,
                    actorUserId = actor.userId,
                    actorName = actor.displayName,
                    actionType = "MOSQUE_LOGO_UPDATED",
                    entityType = "MOSQUE",
                    entityId = actor.mosqueId,
                    summary = if (logoPath.isBlank()) "মসজিদের ছবি সরানো হয়েছে" else "মসজিদের প্রোফাইল ছবি হালনাগাদ হয়েছে",
                    createdAt = now
                )
            )
        }
        prefs.recordLocalCommit(now)
        return DomainResult.Success(Unit)
    }

    suspend fun setModuleEnabled(moduleKey: ModuleKey, enabled: Boolean): DomainResult<Unit> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.MANAGE_USERS_SETTINGS)
        if (moduleKey == ModuleKey.FINANCE && !enabled) {
            return DomainResult.Failure("মূল হিসাব মডিউল নিষ্ক্রিয় করা যাবে না", "Core finance module cannot be disabled")
        }
        val now = clock.nowMillis()
        db.mosqueDao().upsertModule(
            EnabledModuleEntity(
                mosqueId = actor.mosqueId,
                moduleKey = moduleKey.code,
                enabled = enabled,
                updatedAt = now
            )
        )
        prefs.recordLocalCommit(now)
        return DomainResult.Success(Unit)
    }
}
