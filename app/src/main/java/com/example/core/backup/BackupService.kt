package com.example.core.backup

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.domain.DomainResult
import com.example.core.model.MoneyMath
import com.example.core.model.MosqueClock
import com.example.core.model.Permission
import com.example.core.security.BackupCrypto
import com.example.core.security.PasswordHasher
import com.example.core.security.SessionManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val mosqueId: String,
    val mosqueNameBn: String,
    val mosqueNameEn: String,
    val currencyCode: String,
    val journalCount: Int,
    val personCount: Int,
    val fundCount: Int,
    val userCount: Int
)

/**
 * Portable authenticated `.mihrab-backup` exporter and staged verified restorer.
 * - P0-03: Guarded restore requiring BACKUP_RESTORE + password verification + confirmation on initialized DBs.
 * - P0-06: Strict per-journal line validation, tenant match, KDF bounds, and bounded I/O.
 * - P1-10: Bounded streaming helper for SAF I/O off the main thread.
 */
class BackupService(
    private val db: MihrabDatabase,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
    companion object {
        const val MAX_BACKUP_BYTES = 25 * 1024 * 1024 // 25 MB hard ceiling
        const val MIN_KDF_ITERATIONS = 10_000
        const val MAX_KDF_ITERATIONS = 500_000

        /**
         * Reads an InputStream safely in bounded chunks so large/malicious SAF files cannot OOM the app (P1-10).
         */
        fun readBoundedBytes(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): ByteArray {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw IllegalArgumentException("Backup file exceeds safe ${maxBytes / (1024 * 1024)}MB size limit")
                }
                out.write(buf, 0, read)
            }
            return out.toByteArray()
        }
    }

    suspend fun createEncryptedBackup(passphrase: String): DomainResult<ByteArray> {
        val actor = sessionManager.requireActive()
        actor.require(Permission.BACKUP_RESTORE)
        if (passphrase.length < 6) {
            return DomainResult.Failure("ব্যাকআপ পাসফ্রেজ কমপক্ষে ৬ অক্ষরের হতে হবে", "Backup passphrase must be at least 6 characters")
        }

        val mosqueId = actor.mosqueId
        val mosque = db.mosqueDao().getMosqueById(mosqueId)
            ?: return DomainResult.Failure("মসজিদ পাওয়া যায়নি", "Mosque not found")

        val now = clock.nowMillis()
        val payload = JSONObject().apply {
            put("schemaVersion", MihrabDatabase.SCHEMA_VERSION)
            put("exportedAtMillis", now)
            put("mosque", mosqueToJson(mosque))
            put("enabledModules", JSONArray().apply {
                db.mosqueDao().getEnabledModules(mosqueId).forEach { m ->
                    put(JSONObject().apply {
                        put("mosqueId", m.mosqueId); put("moduleKey", m.moduleKey)
                        put("enabled", m.enabled); put("updatedAt", m.updatedAt)
                    })
                }
            })
            put("users", JSONArray().apply {
                db.userDao().getUsersForMosque(mosqueId).forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id); put("mosqueId", u.mosqueId); put("displayName", u.displayName)
                        put("username", u.username); put("roleCode", u.roleCode); put("designationLabel", u.designationLabel)
                        put("passwordSalt", u.passwordSalt); put("passwordHash", u.passwordHash)
                        put("kdfIterations", u.kdfIterations); put("active", u.active); put("createdAt", u.createdAt)
                    })
                }
            })
            put("persons", JSONArray().apply {
                db.personDao().getAllPersons(mosqueId).forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("mosqueId", p.mosqueId); put("nameBn", p.nameBn); put("nameEn", p.nameEn)
                        put("phone", p.phone); put("area", p.area); put("rolesCsv", p.rolesCsv)
                        put("notes", p.notes); put("active", p.active); put("createdAt", p.createdAt)
                    })
                }
            })
            put("personRoles", JSONArray().apply {
                db.personDao().getAllPersonRoles(mosqueId).forEach { pr ->
                    put(JSONObject().apply {
                        put("mosqueId", pr.mosqueId); put("personId", pr.personId); put("roleTag", pr.roleTag)
                    })
                }
            })
            put("accounts", JSONArray().apply {
                db.accountingDao().getAllAccounts(mosqueId).forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("mosqueId", a.mosqueId); put("code", a.code)
                        put("nameBn", a.nameBn); put("nameEn", a.nameEn); put("type", a.type)
                        put("subtype", a.subtype); put("normalSide", a.normalSide); put("active", a.active)
                    })
                }
            })
            put("funds", JSONArray().apply {
                db.accountingDao().getAllFunds(mosqueId).forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id); put("mosqueId", f.mosqueId); put("code", f.code)
                        put("nameBn", f.nameBn); put("nameEn", f.nameEn); put("restricted", f.restricted)
                        put("allowedPurpose", f.allowedPurpose); put("active", f.active)
                    })
                }
            })
            put("fiscalPeriods", JSONArray().apply {
                db.accountingDao().getAllFiscalPeriods(mosqueId).forEach { fp ->
                    put(JSONObject().apply {
                        put("id", fp.id); put("mosqueId", fp.mosqueId); put("label", fp.label)
                        put("startDate", fp.startDate); put("endDate", fp.endDate); put("status", fp.status)
                        put("closedAt", fp.closedAt ?: JSONObject.NULL)
                        put("closedByUserId", fp.closedByUserId ?: JSONObject.NULL)
                        put("snapshotHash", fp.snapshotHash ?: JSONObject.NULL)
                    })
                }
            })
            put("journalEntries", JSONArray().apply {
                db.accountingDao().getAllJournalEntries(mosqueId).forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id); put("mosqueId", e.mosqueId); put("periodId", e.periodId)
                        put("localDate", e.localDate); put("currencyCode", e.currencyCode); put("kind", e.kind)
                        put("status", e.status); put("version", e.version); put("memo", e.memo)
                        put("referenceNo", e.referenceNo); put("personId", e.personId ?: JSONObject.NULL)
                        put("personDisplayName", e.personDisplayName); put("paymentMethod", e.paymentMethod)
                        put("totalAmountMinor", e.totalAmountMinor); put("operationId", e.operationId)
                        put("payloadHash", e.payloadHash); put("createdByUserId", e.createdByUserId)
                        put("approvedByUserId", e.approvedByUserId ?: JSONObject.NULL)
                        put("postedAt", e.postedAt ?: JSONObject.NULL)
                        put("reversesEntryId", e.reversesEntryId ?: JSONObject.NULL)
                        put("receiptNo", e.receiptNo ?: JSONObject.NULL)
                        put("rejectionReason", e.rejectionReason ?: JSONObject.NULL)
                        put("createdAt", e.createdAt)
                    })
                }
            })
            put("journalLines", JSONArray().apply {
                db.accountingDao().getAllJournalLines(mosqueId).forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id); put("entryId", l.entryId); put("mosqueId", l.mosqueId)
                        put("accountId", l.accountId); put("fundId", l.fundId)
                        put("debitMinor", l.debitMinor); put("creditMinor", l.creditMinor)
                        put("description", l.description)
                    })
                }
            })
            put("receiptSequences", JSONArray().apply {
                db.accountingDao().getAllSequences(mosqueId).forEach { s ->
                    put(JSONObject().apply {
                        put("mosqueId", s.mosqueId); put("docType", s.docType)
                        put("periodKey", s.periodKey); put("nextNumber", s.nextNumber)
                    })
                }
            })
            put("cashboxCollections", JSONArray().apply {
                db.accountingDao().getAllCashboxCollections(mosqueId).forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id); put("mosqueId", c.mosqueId); put("boxName", c.boxName)
                        put("collectionDate", c.collectionDate); put("eventLabel", c.eventLabel)
                        put("totalMinor", c.totalMinor); put("denominationsJson", c.denominationsJson)
                        put("countedByName", c.countedByName); put("checkedByName", c.checkedByName)
                        put("discrepancyNote", c.discrepancyNote); put("status", c.status)
                        put("journalEntryId", c.journalEntryId ?: JSONObject.NULL)
                        put("createdByUserId", c.createdByUserId); put("createdAt", c.createdAt)
                    })
                }
            })
            put("cashboxDenominations", JSONArray().apply {
                db.accountingDao().getAllCashboxDenominations(mosqueId).forEach { d ->
                    put(JSONObject().apply {
                        put("collectionId", d.collectionId); put("mosqueId", d.mosqueId)
                        put("denominationMinor", d.denominationMinor); put("noteCount", d.noteCount)
                        put("subtotalMinor", d.subtotalMinor)
                    })
                }
            })
            put("contributionPlans", JSONArray().apply {
                db.contributionDao().getAllPlans(mosqueId).forEach { cp ->
                    put(JSONObject().apply {
                        put("id", cp.id); put("mosqueId", cp.mosqueId); put("personId", cp.personId)
                        put("fundId", cp.fundId); put("monthlyAmountMinor", cp.monthlyAmountMinor)
                        put("startDate", cp.startDate); put("endDate", cp.endDate ?: JSONObject.NULL)
                        put("active", cp.active); put("notes", cp.notes)
                    })
                }
            })
            put("contributionObligations", JSONArray().apply {
                db.contributionDao().getAllObligations(mosqueId).forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id); put("mosqueId", o.mosqueId); put("planId", o.planId)
                        put("personId", o.personId); put("periodYm", o.periodYm)
                        put("dueMinor", o.dueMinor); put("waiverMinor", o.waiverMinor); put("status", o.status)
                    })
                }
            })
            put("paymentAllocations", JSONArray().apply {
                db.contributionDao().getAllAllocations(mosqueId).forEach { pa ->
                    put(JSONObject().apply {
                        put("id", pa.id); put("mosqueId", pa.mosqueId); put("entryId", pa.entryId)
                        put("obligationId", pa.obligationId); put("allocatedMinor", pa.allocatedMinor)
                        put("reversedByEntryId", pa.reversedByEntryId ?: JSONObject.NULL); put("createdAt", pa.createdAt)
                    })
                }
            })
            put("prayerSchedules", JSONArray().apply {
                db.governanceAndOpsDao().getAllPrayerSchedules(mosqueId).forEach { ps ->
                    put(JSONObject().apply {
                        put("id", ps.id); put("mosqueId", ps.mosqueId); put("prayerCode", ps.prayerCode)
                        put("adhanTime", ps.adhanTime); put("jamaatTime", ps.jamaatTime)
                        put("sourceType", ps.sourceType); put("approvedByLabel", ps.approvedByLabel)
                        put("effectiveDate", ps.effectiveDate); put("notes", ps.notes)
                    })
                }
            })
            put("notices", JSONArray().apply {
                db.governanceAndOpsDao().getAllNotices(mosqueId).forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id); put("mosqueId", n.mosqueId); put("title", n.title); put("body", n.body)
                        put("category", n.category); put("eventDate", n.eventDate); put("status", n.status)
                        put("showOnDisplay", n.showOnDisplay); put("createdByUserId", n.createdByUserId); put("createdAt", n.createdAt)
                    })
                }
            })
            put("staff", JSONArray().apply {
                db.governanceAndOpsDao().getAllStaff(mosqueId).forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("mosqueId", s.mosqueId); put("personId", s.personId)
                        put("designationBn", s.designationBn); put("designationEn", s.designationEn)
                        put("monthlyBaseMinor", s.monthlyBaseMinor); put("monthlyAllowanceMinor", s.monthlyAllowanceMinor)
                        put("joinedDate", s.joinedDate); put("status", s.status)
                    })
                }
            })
            put("payrollRuns", JSONArray().apply {
                db.governanceAndOpsDao().getAllPayrollRuns(mosqueId).forEach { pr ->
                    put(JSONObject().apply {
                        put("id", pr.id); put("mosqueId", pr.mosqueId); put("periodYm", pr.periodYm)
                        put("staffId", pr.staffId); put("baseMinor", pr.baseMinor); put("allowanceMinor", pr.allowanceMinor)
                        put("deductionMinor", pr.deductionMinor); put("netMinor", pr.netMinor)
                        put("status", pr.status); put("journalEntryId", pr.journalEntryId ?: JSONObject.NULL)
                        put("createdByUserId", pr.createdByUserId); put("createdAt", pr.createdAt)
                    })
                }
            })
            put("assets", JSONArray().apply {
                db.governanceAndOpsDao().getAllAssets(mosqueId).forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("mosqueId", a.mosqueId); put("code", a.code); put("name", a.name)
                        put("category", a.category); put("location", a.location); put("quantity", a.quantity)
                        put("conditionNote", a.conditionNote); put("custodianName", a.custodianName)
                        put("active", a.active); put("createdAt", a.createdAt)
                    })
                }
            })
            put("welfareCases", JSONArray().apply {
                db.governanceAndOpsDao().getAllWelfareCases(mosqueId).forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id); put("mosqueId", w.mosqueId); put("caseCode", w.caseCode)
                        put("aliasName", w.aliasName); put("category", w.category); put("requestedMinor", w.requestedMinor)
                        put("approvedMinor", w.approvedMinor); put("fundId", w.fundId ?: JSONObject.NULL)
                        put("status", w.status); put("journalEntryId", w.journalEntryId ?: JSONObject.NULL)
                        put("reviewedByUserId", w.reviewedByUserId ?: JSONObject.NULL)
                        put("approvedByUserId", w.approvedByUserId ?: JSONObject.NULL)
                        put("reversedByEntryId", w.reversedByEntryId ?: JSONObject.NULL)
                        put("notes", w.notes); put("createdByUserId", w.createdByUserId); put("createdAt", w.createdAt)
                    })
                }
            })
            db.governanceAndOpsDao().getDisplaySettings(mosqueId)?.let { ds ->
                put("displaySettings", JSONObject().apply {
                    put("mosqueId", ds.mosqueId); put("templateCode", ds.templateCode)
                    put("use24Hour", ds.use24Hour); put("useBanglaDigits", ds.useBanglaDigits)
                    put("noticeDurationSec", ds.noticeDurationSec); put("darkTheme", ds.darkTheme)
                    put("updatedAt", ds.updatedAt)
                })
            }
        }

        val envelope = BackupCrypto.encrypt(payload.toString(), passphrase.toCharArray())
        val container = JSONObject().apply {
            put("format", envelope.format)
            put("kdfIterations", envelope.kdfIterations)
            put("saltBase64", envelope.saltBase64)
            put("ivBase64", envelope.ivBase64)
            put("ciphertextBase64", envelope.ciphertextBase64)
            put("payloadSha256", envelope.payloadSha256)
        }
        return DomainResult.Success(container.toString().toByteArray(Charsets.UTF_8))
    }

    fun inspectBackup(bytes: ByteArray, passphrase: String): DomainResult<BackupPreview> {
        return try {
            val payload = decryptAndValidate(bytes, passphrase)
            val m = payload.getJSONObject("mosque")
            DomainResult.Success(
                BackupPreview(
                    schemaVersion = payload.getInt("schemaVersion"),
                    exportedAtMillis = payload.getLong("exportedAtMillis"),
                    mosqueId = m.getString("id"),
                    mosqueNameBn = m.getString("nameBn"),
                    mosqueNameEn = m.optString("nameEn", m.getString("nameBn")),
                    currencyCode = m.optString("currencyCode", "BDT"),
                    journalCount = payload.getJSONArray("journalEntries").length(),
                    personCount = payload.getJSONArray("persons").length(),
                    fundCount = payload.getJSONArray("funds").length(),
                    userCount = payload.getJSONArray("users").length()
                )
            )
        } catch (e: Exception) {
            DomainResult.Failure(
                "ব্যাকআপ ফাইল যাচাই ব্যর্থ: ভুল পাসফ্রেজ অথবা ফাইল ক্ষতিগ্রস্ত",
                "Backup verification failed: ${e.message ?: "wrong passphrase or corrupt file"}",
                "BACKUP_INVALID"
            )
        }
    }

    /**
     * Guarded, staged, atomic restore (P0-03 & P0-06).
     * - On an EMPTY fresh install: allowed directly after cryptographic + accounting validation.
     * - On an ALREADY INITIALIZED database: REQUIRES active session with BACKUP_RESTORE permission,
     *   explicit `confirmReplaceExisting = true`, AND verified `adminPassword` of the active user!
     * - Always locks SessionManager immediately after restore.
     */
    suspend fun restoreBackup(
        bytes: ByteArray,
        passphrase: String,
        fileName: String = "restored.mihrab-backup",
        confirmReplaceExisting: Boolean = false,
        adminPassword: String? = null
    ): DomainResult<BackupPreview> {
        val alreadyInitialized = db.mosqueDao().getAllMosques().isNotEmpty()
        if (alreadyInitialized) {
            val actor = sessionManager.current()
                ?: return DomainResult.Failure(
                    "বিদ্যমান তথ্য প্রতিস্থাপনের আগে অ্যাডমিন হিসেবে লগইন করুন",
                    "Sign in as an authorized administrator before replacing existing mosque data",
                    "AUTH_REQUIRED"
                )
            if (!actor.has(Permission.BACKUP_RESTORE)) {
                return DomainResult.Failure(
                    "ব্যাকআপ পুনরুদ্ধারের অনুমতি নেই",
                    "Permission denied: BACKUP_RESTORE required",
                    "PERMISSION_DENIED"
                )
            }
            if (!confirmReplaceExisting) {
                return DomainResult.Failure(
                    "বিদ্যমান তথ্য প্রতিস্থাপনের চূড়ান্ত নিশ্চিতকরণ প্রয়োজন",
                    "Explicit confirmation is required before replacing existing data",
                    "CONFIRMATION_REQUIRED"
                )
            }
            val pwd = adminPassword.orEmpty()
            val dbUser = db.userDao().getUserById(actor.userId)
            val pwdOk = dbUser != null && dbUser.active && PasswordHasher.verifyPassword(
                password = pwd.toCharArray(),
                saltHex = dbUser.passwordSalt,
                expectedHashHex = dbUser.passwordHash,
                iterations = dbUser.kdfIterations
            )
            if (!pwdOk) {
                return DomainResult.Failure(
                    "বিদ্যমান তথ্য প্রতিস্থাপনের জন্য আপনার বর্তমান পাসওয়ার্ড সঠিক নয়",
                    "Current administrator password verification failed",
                    "REAUTH_FAILED"
                )
            }
        }

        val payload = try {
            decryptAndValidate(bytes, passphrase)
        } catch (e: Exception) {
            return DomainResult.Failure(
                "ব্যাকআপ পুনরুদ্ধার ব্যর্থ: ভুল পাসফ্রেজ অথবা বিকৃত ফাইল",
                "Restore failed: ${e.message ?: "invalid backup"}",
                "RESTORE_FAILED"
            )
        }

        val m = payload.getJSONObject("mosque")
        val mosque = MosqueEntity(
            id = m.getString("id"),
            nameBn = m.getString("nameBn"),
            nameEn = m.optString("nameEn", m.getString("nameBn")),
            nameAr = m.optString("nameAr", ""),
            profileType = m.optString("profileType", "LOCAL_COMMUNITY"),
            district = m.optString("district", ""),
            upazila = m.optString("upazila", ""),
            address = m.optString("address", ""),
            zoneId = m.optString("zoneId", "Asia/Dhaka"),
            currencyCode = m.optString("currencyCode", "BDT"),
            fiscalStartMonth = m.optInt("fiscalStartMonth", 1),
            approvalThresholdMinor = m.optLong("approvalThresholdMinor", 5000_00L),
            makerCheckerEnabled = m.optBoolean("makerCheckerEnabled", false),
            soloMode = m.optBoolean("soloMode", true),
            registrationRef = m.optString("registrationRef", ""),
            logoPath = m.optString("logoPath", ""),
            contactPhone = m.optString("contactPhone", ""),
            establishedYear = m.optString("establishedYear", ""),
            inactivityLockMinutes = m.optInt("inactivityLockMinutes", 5).coerceIn(0, 60),
            createdAt = m.optLong("createdAt", clock.nowMillis())
        )

        db.withTransaction {
            db.clearAllTables()
            db.mosqueDao().insertMosque(mosque)

            payload.optJSONArray("enabledModules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.mosqueDao().upsertModule(
                        EnabledModuleEntity(o.getString("mosqueId"), o.getString("moduleKey"), o.getBoolean("enabled"), o.optLong("updatedAt"))
                    )
                }
            }
            payload.getJSONArray("users").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.userDao().insertUser(
                        AppUserEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"),
                            displayName = o.getString("displayName"), username = o.getString("username"),
                            roleCode = o.getString("roleCode"), designationLabel = o.optString("designationLabel"),
                            passwordSalt = o.getString("passwordSalt"), passwordHash = o.getString("passwordHash"),
                            kdfIterations = o.getInt("kdfIterations"), active = o.optBoolean("active", true),
                            createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.getJSONArray("persons").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val person = PersonEntity(
                        id = o.getString("id"), mosqueId = o.getString("mosqueId"),
                        nameBn = o.getString("nameBn"), nameEn = o.optString("nameEn"),
                        phone = o.optString("phone"), area = o.optString("area"),
                        rolesCsv = o.optString("rolesCsv"), notes = o.optString("notes"),
                        active = o.optBoolean("active", true), createdAt = o.optLong("createdAt")
                    )
                    db.personDao().insertPerson(person)
                    // Backfill normalized person_roles if restoring a v1 backup
                    if (payload.optJSONArray("personRoles") == null && person.rolesCsv.isNotBlank()) {
                        val tags = person.rolesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        if (tags.isNotEmpty()) {
                            db.personDao().insertPersonRoles(tags.map { PersonRoleEntity(person.mosqueId, person.id, it) })
                        }
                    }
                }
            }
            payload.optJSONArray("personRoles")?.let { arr ->
                val list = ArrayList<PersonRoleEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(PersonRoleEntity(o.getString("mosqueId"), o.getString("personId"), o.getString("roleTag")))
                }
                if (list.isNotEmpty()) db.personDao().insertPersonRoles(list)
            }
            payload.getJSONArray("accounts").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().insertAccount(
                        AccountEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), code = o.getString("code"),
                            nameBn = o.getString("nameBn"), nameEn = o.optString("nameEn"),
                            type = o.getString("type"), subtype = o.getString("subtype"),
                            normalSide = o.getString("normalSide"), active = o.optBoolean("active", true)
                        )
                    )
                }
            }
            payload.getJSONArray("funds").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().insertFund(
                        FundEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), code = o.getString("code"),
                            nameBn = o.getString("nameBn"), nameEn = o.optString("nameEn"),
                            restricted = o.optBoolean("restricted", false), allowedPurpose = o.optString("allowedPurpose"),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }
            payload.getJSONArray("fiscalPeriods").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().insertFiscalPeriod(
                        FiscalPeriodEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), label = o.getString("label"),
                            startDate = o.getString("startDate"), endDate = o.getString("endDate"),
                            status = o.getString("status"),
                            closedAt = if (o.isNull("closedAt")) null else o.getLong("closedAt"),
                            closedByUserId = o.optNullableString("closedByUserId"),
                            snapshotHash = o.optNullableString("snapshotHash")
                        )
                    )
                }
            }
            payload.getJSONArray("journalEntries").let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().insertJournalEntry(
                        JournalEntryEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), periodId = o.getString("periodId"),
                            localDate = o.getString("localDate"), currencyCode = o.getString("currencyCode"),
                            kind = o.getString("kind"), status = o.getString("status"), version = o.optInt("version", 1),
                            memo = o.getString("memo"), referenceNo = o.optString("referenceNo"),
                            personId = o.optNullableString("personId"), personDisplayName = o.optString("personDisplayName"),
                            paymentMethod = o.optString("paymentMethod", "CASH"), totalAmountMinor = o.getLong("totalAmountMinor"),
                            operationId = o.getString("operationId"), payloadHash = o.getString("payloadHash"),
                            createdByUserId = o.getString("createdByUserId"),
                            approvedByUserId = o.optNullableString("approvedByUserId"),
                            postedAt = if (o.isNull("postedAt")) null else o.getLong("postedAt"),
                            reversesEntryId = o.optNullableString("reversesEntryId"),
                            receiptNo = o.optNullableString("receiptNo"),
                            rejectionReason = o.optNullableString("rejectionReason"),
                            createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.getJSONArray("journalLines").let { arr ->
                val list = ArrayList<JournalLineEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        JournalLineEntity(
                            id = o.getString("id"), entryId = o.getString("entryId"), mosqueId = o.getString("mosqueId"),
                            accountId = o.getString("accountId"), fundId = o.getString("fundId"),
                            debitMinor = o.getLong("debitMinor"), creditMinor = o.getLong("creditMinor"),
                            description = o.optString("description")
                        )
                    )
                }
                if (list.isNotEmpty()) db.accountingDao().insertJournalLines(list)
            }
            payload.optJSONArray("receiptSequences")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().upsertSequence(
                        ReceiptSequenceEntity(o.getString("mosqueId"), o.getString("docType"), o.getString("periodKey"), o.getLong("nextNumber"))
                    )
                }
            }
            payload.optJSONArray("cashboxCollections")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.accountingDao().insertCashboxCollection(
                        CashboxCollectionEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), boxName = o.getString("boxName"),
                            collectionDate = o.getString("collectionDate"), eventLabel = o.optString("eventLabel"),
                            totalMinor = o.getLong("totalMinor"), denominationsJson = o.optString("denominationsJson", "{}"),
                            countedByName = o.optString("countedByName"), checkedByName = o.optString("checkedByName"),
                            discrepancyNote = o.optString("discrepancyNote"), status = o.getString("status"),
                            journalEntryId = o.optNullableString("journalEntryId"),
                            createdByUserId = o.getString("createdByUserId"), createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.optJSONArray("cashboxDenominations")?.let { arr ->
                val list = ArrayList<CashboxDenominationEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        CashboxDenominationEntity(
                            collectionId = o.getString("collectionId"), mosqueId = o.getString("mosqueId"),
                            denominationMinor = o.getLong("denominationMinor"), noteCount = o.getInt("noteCount"),
                            subtotalMinor = o.getLong("subtotalMinor")
                        )
                    )
                }
                if (list.isNotEmpty()) db.accountingDao().insertCashboxDenominations(list)
            }
            payload.optJSONArray("contributionPlans")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.contributionDao().insertPlan(
                        ContributionPlanEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), personId = o.getString("personId"),
                            fundId = o.getString("fundId"), monthlyAmountMinor = o.getLong("monthlyAmountMinor"),
                            startDate = o.getString("startDate"), endDate = o.optNullableString("endDate"),
                            active = o.optBoolean("active", true), notes = o.optString("notes")
                        )
                    )
                }
            }
            payload.optJSONArray("contributionObligations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.contributionDao().insertObligation(
                        ContributionObligationEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), planId = o.getString("planId"),
                            personId = o.getString("personId"), periodYm = o.getString("periodYm"),
                            dueMinor = o.getLong("dueMinor"), waiverMinor = o.optLong("waiverMinor"), status = o.getString("status")
                        )
                    )
                }
            }
            payload.optJSONArray("paymentAllocations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.contributionDao().insertAllocation(
                        PaymentAllocationEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), entryId = o.getString("entryId"),
                            obligationId = o.getString("obligationId"), allocatedMinor = o.getLong("allocatedMinor"),
                            reversedByEntryId = o.optNullableString("reversedByEntryId"), createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.optJSONArray("prayerSchedules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().upsertPrayerSchedule(
                        PrayerScheduleEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), prayerCode = o.getString("prayerCode"),
                            adhanTime = o.getString("adhanTime"), jamaatTime = o.getString("jamaatTime"),
                            sourceType = o.getString("sourceType"), approvedByLabel = o.optString("approvedByLabel"),
                            effectiveDate = o.getString("effectiveDate"), notes = o.optString("notes")
                        )
                    )
                }
            }
            payload.optJSONArray("notices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().insertNotice(
                        MosqueNoticeEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), title = o.getString("title"),
                            body = o.optString("body"), category = o.getString("category"), eventDate = o.optString("eventDate"),
                            status = o.getString("status"), showOnDisplay = o.optBoolean("showOnDisplay"),
                            createdByUserId = o.getString("createdByUserId"), createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.optJSONArray("staff")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().insertStaff(
                        StaffMemberEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), personId = o.getString("personId"),
                            designationBn = o.getString("designationBn"), designationEn = o.optString("designationEn"),
                            monthlyBaseMinor = o.getLong("monthlyBaseMinor"), monthlyAllowanceMinor = o.optLong("monthlyAllowanceMinor"),
                            joinedDate = o.getString("joinedDate"), status = o.optString("status", "ACTIVE")
                        )
                    )
                }
            }
            payload.optJSONArray("payrollRuns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().insertPayrollRun(
                        PayrollRunEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), periodYm = o.getString("periodYm"),
                            staffId = o.getString("staffId"), baseMinor = o.getLong("baseMinor"),
                            allowanceMinor = o.optLong("allowanceMinor"), deductionMinor = o.optLong("deductionMinor"),
                            netMinor = o.getLong("netMinor"), status = o.getString("status"),
                            journalEntryId = o.optNullableString("journalEntryId"),
                            createdByUserId = o.getString("createdByUserId"), createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.optJSONArray("assets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().insertAsset(
                        MosqueAssetEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), code = o.getString("code"),
                            name = o.getString("name"), category = o.getString("category"), location = o.optString("location"),
                            quantity = o.optInt("quantity", 1), conditionNote = o.optString("conditionNote"),
                            custodianName = o.optString("custodianName"), active = o.optBoolean("active", true),
                            createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            payload.optJSONArray("welfareCases")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.governanceAndOpsDao().insertWelfareCase(
                        WelfareCaseEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"), caseCode = o.getString("caseCode"),
                            aliasName = o.getString("aliasName"), category = o.getString("category"),
                            requestedMinor = o.getLong("requestedMinor"), approvedMinor = o.optLong("approvedMinor"),
                            fundId = o.optNullableString("fundId"), status = o.getString("status"),
                            journalEntryId = o.optNullableString("journalEntryId"),
                            reviewedByUserId = o.optNullableString("reviewedByUserId"),
                            approvedByUserId = o.optNullableString("approvedByUserId"),
                            reversedByEntryId = o.optNullableString("reversedByEntryId"),
                            notes = o.optString("notes"), createdByUserId = o.getString("createdByUserId"),
                            createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }
            val dsObj = payload.optJSONObject("displaySettings")
            db.governanceAndOpsDao().upsertDisplaySettings(
                if (dsObj != null) {
                    DisplaySettingsEntity(
                        mosqueId = mosque.id,
                        templateCode = dsObj.optString("templateCode", "SANCTUARY_BOARD"),
                        use24Hour = dsObj.optBoolean("use24Hour", false),
                        useBanglaDigits = dsObj.optBoolean("useBanglaDigits", true),
                        noticeDurationSec = dsObj.optInt("noticeDurationSec", 10).coerceIn(8, 20),
                        darkTheme = dsObj.optBoolean("darkTheme", true),
                        updatedAt = dsObj.optLong("updatedAt", clock.nowMillis())
                    )
                } else {
                    DisplaySettingsEntity(mosqueId = mosque.id, updatedAt = clock.nowMillis())
                }
            )
        }

        // Security invariant: always clear active session after restore — never auto-select admin!
        sessionManager.lock()
        prefs.recordBackupVerified(clock.nowMillis(), fileName)

        return DomainResult.Success(
            BackupPreview(
                schemaVersion = payload.getInt("schemaVersion"),
                exportedAtMillis = payload.getLong("exportedAtMillis"),
                mosqueId = mosque.id,
                mosqueNameBn = mosque.nameBn,
                mosqueNameEn = mosque.nameEn,
                currencyCode = mosque.currencyCode,
                journalCount = payload.getJSONArray("journalEntries").length(),
                personCount = payload.getJSONArray("persons").length(),
                fundCount = payload.getJSONArray("funds").length(),
                userCount = payload.getJSONArray("users").length()
            )
        )
    }

    /**
     * Strict staged backup validation (P0-06):
     * - Bounded payload size & KDF iteration bounds.
     * - Single-tenant mosqueId match across all tables.
     * - Per-journal line balance (each entry has >= 2 lines, strictly one positive side, Dr == Cr > 0).
     * - Referential integrity for accountId, fundId, and entryId.
     */
    private fun decryptAndValidate(bytes: ByteArray, passphrase: String): JSONObject {
        require(bytes.size <= MAX_BACKUP_BYTES) { "Backup file exceeds safe 25MB limit" }
        val container = JSONObject(String(bytes, Charsets.UTF_8))
        val kdfIterations = container.getInt("kdfIterations")
        require(kdfIterations in MIN_KDF_ITERATIONS..MAX_KDF_ITERATIONS) {
            "Unsafe KDF iteration count: $kdfIterations"
        }
        val envelope = BackupCrypto.EncryptedEnvelope(
            format = container.getString("format"),
            kdfIterations = kdfIterations,
            saltBase64 = container.getString("saltBase64"),
            ivBase64 = container.getString("ivBase64"),
            ciphertextBase64 = container.getString("ciphertextBase64"),
            payloadSha256 = container.getString("payloadSha256")
        )
        val plaintext = BackupCrypto.decrypt(envelope, passphrase.toCharArray())
        val payload = JSONObject(plaintext)
        val schemaVersion = payload.getInt("schemaVersion")
        if (schemaVersion < 1 || schemaVersion > MihrabDatabase.SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported schema version $schemaVersion")
        }

        val mosqueId = payload.getJSONObject("mosque").getString("id")
        require(mosqueId.isNotBlank()) { "Missing mosque ID" }

        // Collect valid IDs and enforce single-tenant mosqueId across all tables
        fun verifyTenantArray(key: String, required: Boolean = false): Set<String> {
            val arr = if (required) payload.getJSONArray(key) else payload.optJSONArray(key) ?: return emptySet()
            val ids = HashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val rowMosqueId = o.getString("mosqueId")
                require(rowMosqueId == mosqueId) { "Cross-tenant row detected in $key" }
                if (o.has("id")) ids.add(o.getString("id"))
            }
            return ids
        }

        verifyTenantArray("users", required = true)
        verifyTenantArray("persons", required = true)
        val accountIds = verifyTenantArray("accounts", required = true)
        val fundIds = verifyTenantArray("funds", required = true)
        verifyTenantArray("fiscalPeriods", required = true)
        val entryIds = verifyTenantArray("journalEntries", required = true)
        verifyTenantArray("journalLines", required = true)
        verifyTenantArray("enabledModules")
        verifyTenantArray("personRoles")
        verifyTenantArray("cashboxCollections")
        verifyTenantArray("cashboxDenominations")
        verifyTenantArray("contributionPlans")
        verifyTenantArray("contributionObligations")
        verifyTenantArray("paymentAllocations")
        verifyTenantArray("prayerSchedules")
        verifyTenantArray("notices")
        verifyTenantArray("staff")
        verifyTenantArray("payrollRuns")
        verifyTenantArray("assets")
        verifyTenantArray("welfareCases")

        // P0-06: Per-journal double-entry invariant check
        val lines = payload.getJSONArray("journalLines")
        val perEntryStats = HashMap<String, Triple<Int, Long, Long>>() // entryId -> (count, dr, cr)
        for (i in 0 until lines.length()) {
            val l = lines.getJSONObject(i)
            val entryId = l.getString("entryId")
            val accId = l.getString("accountId")
            val fundId = l.getString("fundId")
            require(entryIds.contains(entryId)) { "Journal line references missing entry $entryId" }
            require(accountIds.contains(accId)) { "Journal line references missing account $accId" }
            require(fundIds.contains(fundId)) { "Journal line references missing fund $fundId" }
            val dr = l.getLong("debitMinor")
            val cr = l.getLong("creditMinor")
            require(dr >= 0L && cr >= 0L) { "Negative debit/credit in backup line" }
            require((dr > 0L) xor (cr > 0L)) { "Backup journal line must have strictly one positive side" }
            val cur = perEntryStats[entryId] ?: Triple(0, 0L, 0L)
            perEntryStats[entryId] = Triple(
                cur.first + 1,
                MoneyMath.checkedAdd(cur.second, dr),
                MoneyMath.checkedAdd(cur.third, cr)
            )
        }
        for (entryId in entryIds) {
            val stats = perEntryStats[entryId]
                ?: throw IllegalStateException("Journal entry $entryId has zero lines in backup")
            require(stats.first >= 2) { "Journal entry $entryId has fewer than 2 lines" }
            require(stats.second > 0L && stats.second == stats.third) {
                "Journal entry $entryId is unbalanced in backup (Dr=${stats.second}, Cr=${stats.third})"
            }
        }
        return payload
    }

    private fun mosqueToJson(m: MosqueEntity): JSONObject = JSONObject().apply {
        put("id", m.id); put("nameBn", m.nameBn); put("nameEn", m.nameEn); put("nameAr", m.nameAr)
        put("profileType", m.profileType); put("district", m.district); put("upazila", m.upazila)
        put("address", m.address); put("zoneId", m.zoneId); put("currencyCode", m.currencyCode)
        put("fiscalStartMonth", m.fiscalStartMonth); put("approvalThresholdMinor", m.approvalThresholdMinor)
        put("makerCheckerEnabled", m.makerCheckerEnabled); put("soloMode", m.soloMode)
        put("registrationRef", m.registrationRef); put("logoPath", m.logoPath)
        put("contactPhone", m.contactPhone); put("establishedYear", m.establishedYear)
        put("inactivityLockMinutes", m.inactivityLockMinutes); put("createdAt", m.createdAt)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
}
