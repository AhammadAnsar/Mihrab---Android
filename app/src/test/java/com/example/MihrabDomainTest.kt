package com.example

import com.example.core.database.PrayerScheduleEntity
import com.example.core.domain.NextPrayerCalculator
import com.example.core.model.*
import com.example.core.reporting.ReportExporter
import com.example.core.security.PasswordHasher
import com.example.core.security.RolePermissions
import org.junit.Assert.*
import org.junit.Test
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
    fun moneyMath_formatsSouthAsianBdtGrouping() {
        assertEquals("৳1,25,000", MoneyMath.formatMoney(125000_00L, "BDT", AppLanguage.ENGLISH, false))
        assertEquals("৳১,২৫,০০০", MoneyMath.formatMoney(125000_00L, "BDT", AppLanguage.BANGLA, true))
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
    fun rbac_defaultDenyMatrix_enforcesRoleBoundaries() {
        // Imam cannot view private finance or post ledger entries
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.VIEW_FINANCE_DETAIL))
        assertFalse(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.POST_FINANCE))
        assertTrue(RolePermissions.hasPermission(RoleCode.IMAM_KHATIB, Permission.EDIT_PRAYER_SCHEDULE))

        // Muazzin/Collector can count cashbox drafts but cannot approve or view full audit/payroll
        assertTrue(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.COUNT_CASHBOX))
        assertFalse(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.APPROVE_FINANCE))
        assertFalse(RolePermissions.hasPermission(RoleCode.MUAZZIN_COLLECTOR, Permission.POST_FINANCE))

        // Committee Member gets read-only aggregates only
        assertTrue(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.VIEW_FINANCE_AGGREGATE))
        assertFalse(RolePermissions.hasPermission(RoleCode.COMMITTEE_MEMBER, Permission.DRAFT_FINANCE))
    }

    @Test
    fun nextPrayerCalculator_handlesFridayJumuah_andTomorrowFajrRollover() {
        val schedules = listOf(
            PrayerScheduleEntity("1", "m1", PrayerCode.FAJR.code, "05:00", "05:20", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("2", "m1", PrayerCode.DHUHR.code, "12:15", "13:15", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("3", "m1", PrayerCode.JUMUAH.code, "12:30", "13:30", PrayerSourceType.APPROVED, "Imam", "2026-12-31"),
            PrayerScheduleEntity("4", "m1", PrayerCode.ISHA.code, "19:00", "19:30", PrayerSourceType.APPROVED, "Imam", "2026-12-31")
        )

        // Friday midday resolves to JUMUAH, not DHUHR
        val fridayNoon = NextPrayerCalculator.resolveNextPrayer(schedules, "12:00", Calendar.FRIDAY)
        assertNotNull(fridayNoon)
        assertEquals(PrayerCode.JUMUAH, fridayNoon!!.prayerCode)
        assertFalse(fridayNoon.isTomorrow)

        // After Isha rolls over to tomorrow Fajr
        val lateNight = NextPrayerCalculator.resolveNextPrayer(schedules, "22:00", Calendar.MONDAY)
        assertNotNull(lateNight)
        assertEquals(PrayerCode.FAJR, lateNight!!.prayerCode)
        assertTrue(lateNight.isTomorrow)

        // Empty schedule never fabricates a prayer time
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
}
