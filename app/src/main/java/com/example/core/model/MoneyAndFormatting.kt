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
 * localized digit parsing/rendering, and minSdk-24-safe Mosque timezone date/time helpers.
 */
object MoneyMath {
    const val MINOR_FACTOR = 100L
    const val MAX_SAFE_MINOR = 900_000_000_000_00L // 900 billion BDT ceiling to guard overflow

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    /**
     * Converts Bengali (০-৯) and Arabic-Indic (٠-٩) digits to canonical ASCII digits.
     */
    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                ch in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                ch == '٬' || ch == ',' || ch == ' ' -> Unit // strip grouping separators
                ch == '٫' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    /**
     * Parses a user-entered positive or zero currency amount into checked Long minor units.
     * Returns null if invalid, negative, or overflowing.
     */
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

    /**
     * Formats minor units using South Asian (lakh/crore) grouping for BDT or standard grouping,
     * keeping decimal places only when non-zero or explicitly requested.
     */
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
 * MinSdk-24-compatible Mosque timezone date/time provider.
 * Uses canonical ISO YYYY-MM-DD, YYYY-MM, and HH:mm strings stored in UTC-independent mosque time.
 */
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

/**
 * Standard BDT banknote/coin denominations for Friday cashbox counting.
 */
object BdtDenominations {
    val notesMinor: List<Long> = listOf(
        1000_00L, 500_00L, 200_00L, 100_00L, 50_00L, 20_00L, 10_00L, 5_00L, 2_00L, 1_00L
    )
}
