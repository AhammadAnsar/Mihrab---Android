package com.example.core.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Canonical money arithmetic (Long minor units, e.g., 100 poisha = 1 BDT),
 * localized digit parsing/rendering, strict calendar validation, and minSdk-24-safe helpers.
 */
object MoneyMath {
    const val MINOR_FACTOR = 100L
    const val MAX_SAFE_MINOR = 900_000_000_000_00L // 900 billion BDT ceiling to guard overflow

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                ch in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                ch == '٬' || ch == ',' || ch == ' ' -> Unit
                ch == '٫' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    fun parseToMinorOrNull(rawInput: String, allowZero: Boolean = false): Long? {
        val normalized = normalizeDigits(rawInput)
        if (normalized.isEmpty()) return null
        val bd = try {
            BigDecimal(normalized)
        } catch (_: NumberFormatException) {
            return null
        }
        if (bd.signum() < 0) return null
        if (!allowZero && bd.signum() == 0) return null
        val scaled = bd.multiply(BigDecimal(MINOR_FACTOR)).setScale(0, RoundingMode.HALF_UP)
        if (scaled > BigDecimal(MAX_SAFE_MINOR)) return null
        return try {
            scaled.longValueExact()
        } catch (_: ArithmeticException) {
            null
        }
    }

    fun checkedAdd(a: Long, b: Long): Long {
        val sum = a + b
        if (((a xor sum) and (b xor sum)) < 0L || kotlin.math.abs(sum) > MAX_SAFE_MINOR) {
            throw ArithmeticException("Amount overflow detected")
        }
        return sum
    }

    fun checkedMultiply(unitMinor: Long, count: Int): Long {
        if (count < 0) throw IllegalArgumentException("Negative count")
        val bd = BigDecimal(unitMinor).multiply(BigDecimal(count))
        if (bd > BigDecimal(MAX_SAFE_MINOR)) throw ArithmeticException("Amount overflow detected")
        return bd.longValueExact()
    }

    fun toBanglaDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') sb.append(banglaDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun toArabicDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') sb.append(arabicDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatDigits(text: String, lang: AppLanguage, useBanglaDigits: Boolean): String = when {
        lang == AppLanguage.BANGLA && useBanglaDigits -> toBanglaDigits(text)
        lang == AppLanguage.ARABIC -> toArabicDigits(text)
        else -> text
    }

    fun currencySymbol(currencyCode: String): String = when (currencyCode.uppercase(Locale.US)) {
        "BDT" -> "৳"
        "USD" -> "$"
        "SAR" -> "SAR "
        "GBP" -> "£"
        "EUR" -> "€"
        else -> "$currencyCode "
    }

    fun formatMoney(
        minor: Long,
        currencyCode: String = "BDT",
        lang: AppLanguage = AppLanguage.BANGLA,
        useBanglaDigits: Boolean = true,
        alwaysShowDecimals: Boolean = false
    ): String {
        val negative = minor < 0
        val absMinor = kotlin.math.abs(minor)
        val whole = absMinor / MINOR_FACTOR
        val frac = absMinor % MINOR_FACTOR
        val groupedWhole = if (currencyCode.equals("BDT", ignoreCase = true)) {
            formatSouthAsianInteger(whole)
        } else {
            String.format(Locale.US, "%,d", whole)
        }
        val numStr = if (alwaysShowDecimals || frac != 0L) {
            "$groupedWhole.${String.format(Locale.US, "%02d", frac)}"
        } else {
            groupedWhole
        }
        val prefix = if (negative) "-" else ""
        val symbol = currencySymbol(currencyCode)
        val combined = "$prefix$symbol$numStr"
        return formatDigits(combined, lang, useBanglaDigits)
    }

    fun formatTimeDisplay(
        hhMm: String,
        use24Hour: Boolean,
        lang: AppLanguage,
        useBanglaDigits: Boolean
    ): String {
        val parts = hhMm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return hhMm
        val min = parts.getOrNull(1)?.toIntOrNull() ?: return hhMm
        if (hour !in 0..23 || min !in 0..59) return hhMm
        val formatted = if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, min)
        } else {
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val period = when (lang) {
                AppLanguage.BANGLA -> when {
                    hour < 4 -> "রাত"
                    hour < 12 -> "সকাল"
                    hour < 15 -> "দুপুর"
                    hour < 18 -> "বিকাল"
                    hour < 20 -> "সন্ধ্যা"
                    else -> "রাত"
                }
                AppLanguage.ARABIC -> if (hour < 12) "ص" else "م"
                AppLanguage.ENGLISH -> if (hour < 12) "AM" else "PM"
            }
            String.format(Locale.US, "%d:%02d %s", h12, min, period)
        }
        return formatDigits(formatted, lang, useBanglaDigits)
    }

    private fun formatSouthAsianInteger(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        var rest = s.substring(0, s.length - 3)
        val parts = ArrayDeque<String>()
        parts.addFirst(lastThree)
        while (rest.length > 2) {
            parts.addFirst(rest.substring(rest.length - 2))
            rest = rest.substring(0, rest.length - 2)
        }
        if (rest.isNotEmpty()) parts.addFirst(rest)
        return parts.joinToString(",")
    }
}

/**
 * MinSdk-24-safe strict calendar date validator and period boundary calculator (P0-04 / P0-05).
 */
object MosqueDateValidator {
    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val YEAR_MONTH_REGEX = Regex("""^\d{4}-\d{2}$""")

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    fun isValidIsoDate(isoDate: String): Boolean {
        if (!ISO_DATE_REGEX.matches(isoDate)) return false
        val year = isoDate.substring(0, 4).toIntOrNull() ?: return false
        val month = isoDate.substring(5, 7).toIntOrNull() ?: return false
        val day = isoDate.substring(8, 10).toIntOrNull() ?: return false
        if (year !in 1900..2100 || month !in 1..12) return false
        return day in 1..daysInMonth(year, month)
    }

    fun isValidYearMonth(ym: String): Boolean {
        if (!YEAR_MONTH_REGEX.matches(ym)) return false
        val year = ym.substring(0, 4).toIntOrNull() ?: return false
        val month = ym.substring(5, 7).toIntOrNull() ?: return false
        return year in 1900..2100 && month in 1..12
    }

    fun monthStartDate(ym: String): String {
        require(isValidYearMonth(ym)) { "Invalid year-month: $ym" }
        return "$ym-01"
    }

    fun monthEndDate(ym: String): String {
        require(isValidYearMonth(ym)) { "Invalid year-month: $ym" }
        val year = ym.substring(0, 4).toInt()
        val month = ym.substring(5, 7).toInt()
        val lastDay = daysInMonth(year, month)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, lastDay)
    }

    fun previousYearMonth(ym: String): String {
        require(isValidYearMonth(ym)) { "Invalid year-month: $ym" }
        val year = ym.substring(0, 4).toInt()
        val month = ym.substring(5, 7).toInt()
        return if (month == 1) {
            String.format(Locale.US, "%04d-12", year - 1)
        } else {
            String.format(Locale.US, "%04d-%02d", year, month - 1)
        }
    }

    fun yearStartDate(year: Int): String = String.format(Locale.US, "%04d-01-01", year)
    fun yearEndDate(year: Int): String = String.format(Locale.US, "%04d-12-31", year)
}

interface MosqueClock {
    fun nowMillis(): Long
    fun todayIso(zoneId: String): String
    fun currentYearMonth(zoneId: String): String
    fun currentTimeHm(zoneId: String): String
    fun currentDayOfWeek(zoneId: String): Int // Calendar.FRIDAY == 6
    fun formatDateDisplay(isoDate: String, lang: AppLanguage, useBanglaDigits: Boolean): String
    fun formatYearMonthDisplay(ym: String, lang: AppLanguage, useBanglaDigits: Boolean): String
}

class SystemMosqueClock(
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) : MosqueClock {
    override fun nowMillis(): Long = timeProvider()

    override fun todayIso(zoneId: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone(zoneId)
        return fmt.format(Date(nowMillis()))
    }

    override fun currentYearMonth(zoneId: String): String = todayIso(zoneId).substring(0, 7)

    override fun currentTimeHm(zoneId: String): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone(zoneId)
        return fmt.format(Date(nowMillis()))
    }

    override fun currentDayOfWeek(zoneId: String): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(zoneId))
        cal.timeInMillis = nowMillis()
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    override fun formatDateDisplay(isoDate: String, lang: AppLanguage, useBanglaDigits: Boolean): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
        val monthName = monthNames(lang)[monthIdx]
        val raw = "$day $monthName $year"
        return MoneyMath.formatDigits(raw, lang, useBanglaDigits)
    }

    override fun formatYearMonthDisplay(ym: String, lang: AppLanguage, useBanglaDigits: Boolean): String {
        val parts = ym.split("-")
        if (parts.size != 2) return ym
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val raw = "${monthNames(lang)[monthIdx]} $year"
        return MoneyMath.formatDigits(raw, lang, useBanglaDigits)
    }

    private fun monthNames(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.BANGLA -> listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        AppLanguage.ENGLISH -> listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        AppLanguage.ARABIC -> listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
    }
}

object BdtDenominations {
    val notesMinor: List<Long> = listOf(
        1000_00L, 500_00L, 200_00L, 100_00L, 50_00L, 20_00L, 10_00L, 5_00L, 2_00L, 1_00L
    )
}
