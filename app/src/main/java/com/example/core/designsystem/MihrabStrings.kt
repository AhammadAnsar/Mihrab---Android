package com.example.core.designsystem

import androidx.compose.runtime.Composable
import com.example.core.model.AppLanguage
import com.example.core.model.JournalKind
import com.example.core.model.JournalStatus
import com.example.core.model.PaymentMethodCode
import com.example.ui.theme.LocalAppLanguage

/**
 * Natural Bangladeshi Bangla, English, and Arabic localization helper.
 * Respects paper-register terminology (হাতে নগদ, খতিয়ান, অনুদান, মাসিক চাঁদা, দানবাক্স, অনুমোদনের অপেক্ষায়).
 */
@Composable
fun tr(bn: String, en: String, ar: String = en): String {
    return when (LocalAppLanguage.current) {
        AppLanguage.BANGLA -> bn
        AppLanguage.ENGLISH -> en
        AppLanguage.ARABIC -> ar
    }
}

fun trStatic(lang: AppLanguage, bn: String, en: String, ar: String = en): String = when (lang) {
    AppLanguage.BANGLA -> bn
    AppLanguage.ENGLISH -> en
    AppLanguage.ARABIC -> ar
}

fun journalKindLabel(kind: String, lang: AppLanguage): String = when (kind) {
    JournalKind.DONATION -> trStatic(lang, "অনুদান", "Donation", "تبرع")
    JournalKind.CONTRIBUTION -> trStatic(lang, "মাসিক চাঁদা", "Monthly Contribution", "اشتراك شهري")
    JournalKind.CASHBOX -> trStatic(lang, "দানবাক্স সংগ্রহ", "Cashbox Collection", "صندوق التبرعات")
    JournalKind.EXPENSE -> trStatic(lang, "ব্যয়", "Expense", "مصروف")
    JournalKind.TRANSFER -> trStatic(lang, "হিসাব ট্রান্সফার", "Account Transfer", "تحويل حساب")
    JournalKind.OPENING -> trStatic(lang, "প্রারম্ভিক জের", "Opening Balance", "رصيد افتتاحي")
    JournalKind.PAYROLL -> trStatic(lang, "বেতন-ভাতা", "Staff Payroll", "الرواتب")
    JournalKind.WELFARE_DISBURSEMENT -> trStatic(lang, "কল্যাণ বিতরণ", "Welfare Disbursement", "صرف الرعاية")
    JournalKind.REVERSAL -> trStatic(lang, "রিভার্সাল", "Reversal", "عكس قيد")
    else -> kind
}

fun journalStatusLabel(status: String, lang: AppLanguage): String = when (status) {
    JournalStatus.POSTED -> trStatic(lang, "সংরক্ষিত", "Posted", "مرحّل")
    JournalStatus.SUBMITTED -> trStatic(lang, "অনুমোদনের অপেক্ষায়", "Pending Approval", "بانتظار الموافقة")
    JournalStatus.RETURNED -> trStatic(lang, "সংশোধনের জন্য ফেরত", "Returned", "مُرجَع")
    JournalStatus.REJECTED -> trStatic(lang, "বাতিলকৃত", "Rejected", "مرفوض")
    JournalStatus.DRAFT -> trStatic(lang, "খসড়া", "Draft", "مسودة")
    else -> status
}

fun paymentMethodLabel(method: String, lang: AppLanguage): String = when (method) {
    PaymentMethodCode.CASH -> trStatic(lang, "নগদ", "Cash", "نقداً")
    PaymentMethodCode.BANK -> trStatic(lang, "ব্যাংক", "Bank", "بنك")
    PaymentMethodCode.BKASH -> trStatic(lang, "বিকাশ (রেফারেন্স)", "bKash (Ref)", "بكاش")
    PaymentMethodCode.NAGAD -> trStatic(lang, "নগদ ওয়ালেট", "Nagad (Ref)", "نجد")
    PaymentMethodCode.ROCKET -> trStatic(lang, "রকেট (রেফারেন্স)", "Rocket (Ref)", "روكت")
    else -> method
}
