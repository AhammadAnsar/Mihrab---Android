package com.example.core.backup

import androidx.room.withTransaction
import com.example.core.data.PreferencesRepository
import com.example.core.database.*
import com.example.core.domain.DomainResult
import com.example.core.model.MosqueClock
import com.example.core.model.Permission
import com.example.core.security.BackupCrypto
import com.example.core.security.SessionManager
import org.json.JSONArray
import org.json.JSONObject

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
 * Uses AES-256-GCM with user recovery passphrase; never copies live WAL files or plaintext secrets.
 */
class BackupService(
    private val db: MihrabDatabase,
    private val sessionManager: SessionManager,
    private val prefs: PreferencesRepository,
    private val clock: MosqueClock
) {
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

    /**
     * Stages and decrypts a `.mihrab-backup` file in memory without touching the live database.
     * Validates format, passphrase, GCM authentication tag, SHA-256 hash, schema version, and balanced lines.
     */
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
     * Atomically restores a verified `.mihrab-backup` into SQLite and immediately locks SessionManager
     * so the owner must re-authenticate with credentials (preventing post-restore auto-admin bypass).
     */
    suspend fun restoreBackup(bytes: ByteArray, passphrase: String, fileName: String = "restored.mihrab-backup"): DomainResult<BackupPreview> {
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
                    db.personDao().insertPerson(
                        PersonEntity(
                            id = o.getString("id"), mosqueId = o.getString("mosqueId"),
                            nameBn = o.getString("nameBn"), nameEn = o.optString("nameEn"),
                            phone = o.optString("phone"), area = o.optString("area"),
                            rolesCsv = o.optString("rolesCsv"), notes = o.optString("notes"),
                            active = o.optBoolean("active", true), createdAt = o.optLong("createdAt")
                        )
                    )
                }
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

    private fun decryptAndValidate(bytes: ByteArray, passphrase: String): JSONObject {
        require(bytes.size <= 50 * 1024 * 1024) { "Backup file exceeds safe 50MB limit" }
        val container = JSONObject(String(bytes, Charsets.UTF_8))
        val envelope = BackupCrypto.EncryptedEnvelope(
            format = container.getString("format"),
            kdfIterations = container.getInt("kdfIterations"),
            saltBase64 = container.getString("saltBase64"),
            ivBase64 = container.getString("ivBase64"),
            ciphertextBase64 = container.getString("ciphertextBase64"),
            payloadSha256 = container.getString("payloadSha256")
        )
        val plaintext = BackupCrypto.decrypt(envelope, passphrase.toCharArray())
        val payload = JSONObject(plaintext)
        val schemaVersion = payload.getInt("schemaVersion")
        if (schemaVersion > MihrabDatabase.SCHEMA_VERSION) {
            throw IllegalArgumentException("Future schema version $schemaVersion not supported")
        }
        // Validate financial double-entry balance in staged payload BEFORE modifying live DB
        val lines = payload.getJSONArray("journalLines")
        var totalDr = 0L
        var totalCr = 0L
        for (i in 0 until lines.length()) {
            val l = lines.getJSONObject(i)
            totalDr += l.getLong("debitMinor")
            totalCr += l.getLong("creditMinor")
        }
        if (totalDr != totalCr) {
            throw IllegalStateException("Corrupt financial ledger in backup: Dr=$totalDr != Cr=$totalCr")
        }
        return payload
    }

    private fun mosqueToJson(m: MosqueEntity): JSONObject = JSONObject().apply {
        put("id", m.id); put("nameBn", m.nameBn); put("nameEn", m.nameEn); put("nameAr", m.nameAr)
        put("profileType", m.profileType); put("district", m.district); put("upazila", m.upazila)
        put("address", m.address); put("zoneId", m.zoneId); put("currencyCode", m.currencyCode)
        put("fiscalStartMonth", m.fiscalStartMonth); put("approvalThresholdMinor", m.approvalThresholdMinor)
        put("makerCheckerEnabled", m.makerCheckerEnabled); put("soloMode", m.soloMode)
        put("registrationRef", m.registrationRef); put("createdAt", m.createdAt)
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
}
