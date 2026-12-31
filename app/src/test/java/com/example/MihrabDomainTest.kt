package com.example

import com.example.core.backup.BackupService
import com.example.core.database.PrayerScheduleEntity
import com.example.core.domain.NextPrayerCalculator
import com.example.core.model.*
import com.example.core.reporting.ReportExporter
import com.example.core.security.PasswordHasher
import com.example.core.security.RolePermissions
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Calendar

class MihrabDomainTest {

    @Test
    fun moneyMath_parsesBanglaAndArabicDigits_andRejectsInvalid() {
        assertEquals(5000_50L, MoneyMath.parseToMinorOrNull("৫০০০.৫০"))
        assertEquals(1250_00L, MoneyMath.parseToMinorOrNull("١٢٥٠"))
        assertEquals(100000_00L, MoneyMath.parseToMinorOrNull("1,00,000"))
        assertNull(MoneyMath.parseToMinorOrNull("-50"))
        assertNull(MoneyMath.parseToMinorOrNull("0", allowZero = false))
        assertEquals(0L, MoneyMath.parseToMinorOrNull("0", allowZero = true))
        assertNull(MoneyMath.parseToMinorOrNull("999999999999999"))
    }

    @Test
    fun moneyMath_formatsSouthAsianBdtGrouping_andTimeDisplay() {
        assertEquals("৳1,25,000", MoneyMath.formatMoney(125000_00L, "BDT", AppLanguage.ENGLISH, false))
        assertEquals("৳১,২৫,০০০", MoneyMath.formatMoney(125000_00L, "BDT", AppLanguage.BANGLA, true))
        assertEquals("13:15", MoneyMath.formatTimeDisplay("13:15", use24Hour = true, AppLanguage.ENGLISH, false))
        assertEquals("১৩:১৫", MoneyMath.formatTimeDisplay("13:15", use24Hour = true, AppLanguage.BANGLA, true))
        assertEquals("1:15 PM", MoneyMath.formatTimeDisplay("13:15", use24Hour = false, AppLanguage.ENGLISH, false))
    }

    @Test
    fun dateValidator_enforcesRealCalendarDates_andExactMonthEnd_p0_04_p0_05() {
        assertTrue(MosqueDateValidator.isValidIsoDate("2024-02-29")) // leap year
        assertFalse(MosqueDateValidator.isValidIsoDate("2025-02-29")) // non-leap year
        assertFalse(MosqueDateValidator.isValidIsoDate("2026-02-30")) // invalid day
        assertFalse(MosqueDateValidator.isValidIsoDate("2026-04-31")) // April has 30 days
        assertFalse(MosqueDateValidator.isValidIsoDate("2026-13-01")) // invalid month

        assertEquals("2026-02-28", MosqueDateValidator.monthEndDate("2026-02"))
        assertEquals("2024-02-29", MosqueDateValidator.monthEndDate("2024-02"))
        assertEquals("2026-04-30", MosqueDateValidator.monthEndDate("2026-04"))
        assertEquals("2026-12-31", MosqueDateValidator.monthEndDate("2026-12"))
        assertEquals("2025-12", MosqueDateValidator.previousYearMonth("2026-01"))
    }

    @Test
    fun passwordHasher_verifiesCorrectAndRejectsWrongPassword() {
        val h1 = PasswordHasher.hashPassword("MosquePass#26".toCharArray(), iterations = 15_000)
        val h2 = PasswordHasher.hashPassword("MosquePass#26".toCharArray(), iterations = 15_000)
        assertNotEquals(h1.saltHex, h2.saltHex)
        assertTrue(PasswordHasher.verifyPassword("MosquePass#26".toCharArray(), h1.saltHex, h1.hashHex, h1.iterations))
        assertFalse(PasswordHasher.verifyPassword("WrongPass".toCharArray(), h1.saltHex, h1.hashHex, h1.iterations))
    }

    @Test
    fun passwordHasher_api24HmacSha256Fallback_matchesRfcVectorsAndJdkSecretKeyFactory() {
        // Known PBKDF2-HMAC-SHA256 test vectors (draft-josefsson-pbkdf2-test-vectors)
        val v1 = PasswordHasher.deriveKeyWithHmacSha256(
            password = "password".toCharArray(),
            salt = "salt".toByteArray(Charsets.UTF_8),
            iterations = 1,
            keyLengthBits = 256
        )
        assertEquals(
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
            with(PasswordHasher) { v1.toHex() }
        )

        val v2 = PasswordHasher.deriveKeyWithHmacSha256(
            password = "password".toCharArray(),
            salt = "salt".toByteArray(Charsets.UTF_8),
            iterations = 2,
            keyLengthBits = 256
        )
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            with(PasswordHasher) { v2.toHex() }
        )

        val v4096 = PasswordHasher.deriveKeyWithHmacSha256(
            password = "password".toCharArray(),
            salt = "salt".toByteArray(Charsets.UTF_8),
            iterations = 4096,
            keyLengthBits = 256
        )
        assertEquals(
            "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
            with(PasswordHasher) { v4096.toHex() }
        )

        // Bit-for-bit parity with JDK SecretKeyFactory("PBKDF2WithHmacSHA256") for ASCII & Bangla passwords
        val salt = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
        for (pw in listOf("MosquePass#26", "মসজিদ-পাসওয়ার্ড-২০২৬", "A!@#\$%^&*()_+-=")) {
            val viaJdk = PasswordHasher.deriveAesKeyBytes(pw.toCharArray(), salt, iterations = 10_000)
            val viaApi24Fallback = PasswordHasher.deriveKeyWithHmacSha256(pw.toCharArray(), salt, iterations = 10_000)
            assertArrayEquals("Parity mismatch for password: $pw", viaJdk, viaApi24Fallback)
        }
    }

    @Test
    fun rbac_defaultDenyMatrix_enforcesSplitReportPermissions_p0_01() {
        // Imam cannot view private finance or export any finance reports
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.VIEW_FINANCE_DETAIL))
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.POST_FINANCE))
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.EXPORT_AGGREGATE_REPORTS))
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.EXPORT_DETAILED_REPORTS))
        assertTrue(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.EDIT_PRAYER_SCHEDULE))

        // Muazzin/Collector can count cashbox drafts but cannot approve or post
        assertTrue(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.COUNT_CASHBOX))
        assertFalse(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.APPROVE_FINANCE))
        assertFalse(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.POST_FINANCE))

        // P0-01: Committee Member gets AGGREGATE report export ONLY — NEVER detailed/donor export
        assertTrue(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.VIEW_FINANCE_AGGREGATE))
        assertTrue(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.EXPORT_AGGREGATE_REPORTS))
        assertFalse(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.EXPORT_DETAILED_REPORTS))
        assertFalse(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.VIEW_FINANCE_DETAIL))
        assertFalse(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.DRAFT_FINANCE))

        // Owner/Admin and Treasurer get both aggregate and detailed export
        assertTrue(RolePermissions.hasPermission(RoleCode.OWNER_ADMIN, Permission.EXPORT_DETAILED_REPORTS))
        assertTrue(RolePermissions.hasPermission(RoleCode.TREASURER, Permission.EXPORT_DETAILED_REPORTS))
    }

    @Test
    fun nextPrayerCalculator_handlesFridayJumuah_andTomorrowFajrRollover() {
        val schedules = listOf(
            PrayerScheduleEntity("1", "m1", PrayerCode.FAJR.code, "05:00", "05:20", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("2", "m1", PrayerCode.DHUHR.code, "12:15", "13:15", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("3", "m1", PrayerCode.JUMUAH.code, "12:30", "13:30", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("4", "m1", PrayerCode.ISHA.code, "19:00", "19:30", PrayerSourceType.APPROVED, "Imam", "2026-12-31")
        )

        val fridayNoon = NextPrayerCalculator.resolveNextPrayer(schedules, "12:00", Calendar.FRIDAY)
        assertNotNull(fridayNoon)
        assertEquals(PrayerCode.JUMUAH, fridayNoon!!.prayerCode)
        assertFalse(fridayNoon.isTomorrow)

        val lateNight = NextPrayerCalculator.resolveNextPrayer(schedules, "22:00", Calendar.MONDAY)
        assertNotNull(lateNight)
        assertEquals(PrayerCode.FAJR, lateNight!!.prayerCode)
        assertTrue(lateNight.isTomorrow)

        assertNull(NextPrayerCalculator.resolveNextPrayer(emptyList(), "12:00", Calendar.MONDAY))
    }

    @Test
    fun csvSanitizer_neutralizesSpreadsheetFormulaInjection() {
        assertEquals("\"'=SUM(A1:A5)\"", ReportExporter.sanitizeCsvCell("=SUM(A1:A5)"))
        assertEquals("\"'+cmd|'/C calc'!A0\"", ReportExporter.sanitizeCsvCell("+cmd|'/C calc'!A0"))
        assertEquals("\"'-1+1\"", ReportExporter.sanitizeCsvCell("-1+1"))
        assertEquals("\"'@IMPORT\"", ReportExporter.sanitizeCsvCell("@IMPORT"))
        assertEquals("\"Normal Memo\"", ReportExporter.sanitizeCsvCell("Normal Memo"))
    }

    @Test
    fun boundedBackupReader_rejectsOversizedStreams_p1_10() {
        val small = ByteArray(256) { 0x42 }
        assertArrayEquals(small, BackupService.readBoundedBytes(ByteArrayInputStream(small), maxBytes = 1024))

        val tooBig = ByteArray(2048) { 0x41 }
        try {
            BackupService.readBoundedBytes(ByteArrayInputStream(tooBig), maxBytes = 1024)
            fail("Expected IllegalArgumentException for oversized backup stream")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}
