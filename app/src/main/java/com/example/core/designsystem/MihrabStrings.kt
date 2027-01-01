package com.example.core.designsystem

import androidx.compose.runtime.Composable
import com.example.core.database.AccountEntity
import com.example.core.database.FundEntity
import com.example.core.database.MosqueEntity
import com.example.core.database.PersonEntity
import com.example.core.model.*
import com.example.ui.theme.LocalAppLanguage

/**
 * Natural Bangladeshi Bangla, English, and Arabic localization helper.
 * Preserves familiar paper-register terminology (হাতে নগদ, খতিয়ান, অনুদান, মাসিক চাঁদা, দানবাক্স, অনুমোদনের অপেক্ষায়).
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

fun localizedMosqueName(nameBn: String, nameEn: String, lang: AppLanguage): String = when (lang) {
    AppLanguage.ENGLISH -> nameEn.ifBlank { nameBn }
    else -> nameBn.ifBlank { nameEn }
}

fun localizedMosqueName(mosque: MosqueEntity, lang: AppLanguage): String =
    localizedMosqueName(mosque.nameBn, mosque.nameEn, lang)

fun localizedPersonName(nameBn: String, nameEn: String, lang: AppLanguage): String = when (lang) {
    AppLanguage.ENGLISH -> nameEn.ifBlank { nameBn }
    else -> nameBn.ifBlank { nameEn }
}

fun localizedPersonName(person: PersonEntity, lang: AppLanguage): String =
    localizedPersonName(person.nameBn, person.nameEn, lang)

fun localizedAccountName(nameBn: String, nameEn: String, lang: AppLanguage): String = when (lang) {
    AppLanguage.ENGLISH -> nameEn.ifBlank { nameBn }
    else -> nameBn.ifBlank { nameEn }
}

fun localizedAccountName(account: AccountEntity, lang: AppLanguage): String =
    localizedAccountName(account.nameBn, account.nameEn, lang)

fun localizedFundName(nameBn: String, nameEn: String, lang: AppLanguage): String = when (lang) {
    AppLanguage.ENGLISH -> nameEn.ifBlank { nameBn }
    else -> nameBn.ifBlank { nameEn }
}

fun localizedFundName(fund: FundEntity, lang: AppLanguage): String =
    localizedFundName(fund.nameBn, fund.nameEn, lang)

fun personRoleLabel(roleTag: String, lang: AppLanguage): String = when (roleTag.trim().uppercase()) {
    PersonRoleTag.MEMBER -> trStatic(lang, "চাঁদা সদস্য", "Member", "عضو مشترك")
    PersonRoleTag.DONOR -> trStatic(lang, "দাতা", "Donor", "متبرع")
    PersonRoleTag.COMMITTEE -> trStatic(lang, "কমিটি", "Committee", "اللجنة")
    PersonRoleTag.STAFF -> trStatic(lang, "জনবল", "Staff", "موظف")
    PersonRoleTag.VOLUNTEER -> trStatic(lang, "স্বেচ্ছাসেবক", "Volunteer", "متطوع")
    else -> roleTag.trim()
}

fun localizedPersonRoles(rolesCsv: String, lang: AppLanguage): String {
    return rolesCsv.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(" • ") { personRoleLabel(it, lang) }
}

fun journalKindLabel(kind: String, lang: AppLanguage): String = when (kind) {
    JournalKind.DONATION -> trStatic(lang, "অনুদান", "Donation", "تبرع")
    JournalKind.CONTRIBUTION -> trStatic(lang, "মাসিক চাঁদা", "Monthly Contribution", "اشتراك شهري")
    JournalKind.CASHBOX -> trStatic(lang, "দানবাক্স সংগ্রহ", "Cashbox Collection", "صندوق التبرعات")
    JournalKind.EXPENSE -> trStatic(lang, "ব্যয়", "Expense", "مصروف")
    JournalKind.TRANSFER -> trStatic(lang, "হিসাব স্থানান্তর", "Account Transfer", "تحويل حساب")
    JournalKind.OPENING -> trStatic(lang, "প্রারম্ভিক জের", "Opening Balance", "رصيد افتتاحي")
    JournalKind.PAYROLL -> trStatic(lang, "বেতন-ভাতা", "Staff Payroll", "الرواتب")
    JournalKind.WELFARE_DISBURSEMENT -> trStatic(lang, "কল্যাণ বিতরণ", "Welfare Disbursement", "صرف الرعاية")
    JournalKind.REVERSAL -> trStatic(lang, "রিভার্সাল", "Reversal", "عكس قيد")
    else -> kind
}

fun journalStatusLabel(status: String, lang: AppLanguage): String = when (status) {
    JournalStatus.POSTED -> trStatic(lang, "সংরক্ষিত", "Posted", "مرحّل")
    JournalStatus.SUBMITTED -> trStatic(lang, "অনুমোদনের অপেক্ষায়", "Pending Approval", "بانتظار الموافقة")
    JournalStatus.APPROVED -> trStatic(lang, "অনুমোদিত", "Approved", "معتمد")
    JournalStatus.RETURNED -> trStatic(lang, "সংশোধনের জন্য ফেরত", "Returned", "مُرجَع للتعديل")
    JournalStatus.REJECTED -> trStatic(lang, "বাতিলকৃত", "Rejected", "مرفوض")
    JournalStatus.DRAFT -> trStatic(lang, "খসড়া", "Draft", "مسودة")
    else -> status
}

fun paymentMethodLabel(method: String, lang: AppLanguage): String = when (method) {
    PaymentMethodCode.CASH -> trStatic(lang, "নগদ টাকা", "Cash", "نقداً")
    PaymentMethodCode.BANK -> trStatic(lang, "ব্যাংক", "Bank", "بنك")
    PaymentMethodCode.BKASH -> trStatic(lang, "বিকাশ", "bKash", "بكاش")
    PaymentMethodCode.NAGAD -> trStatic(lang, "নগদ ওয়ালেট", "Nagad", "نجد")
    PaymentMethodCode.ROCKET -> trStatic(lang, "রকেট", "Rocket", "روكت")
    else -> method
}

fun assetCategoryLabel(category: String, lang: AppLanguage): String = when (category) {
    AssetCategory.WAQF_PROPERTY -> trStatic(lang, "ওয়াক্‌ফ সম্পত্তি", "Waqf Property", "وقف")
    AssetCategory.INVENTORY -> trStatic(lang, "ইনভেন্টরি", "Inventory", "مخزون")
    AssetCategory.LIBRARY_BOOK -> trStatic(lang, "লাইব্রেরি বই", "Library Book", "كتاب مكتبة")
    AssetCategory.FACILITY -> trStatic(lang, "স্থাপনা", "Facility", "مرفق")
    else -> category
}

fun welfareCategoryLabel(category: String, lang: AppLanguage): String = when (category) {
    WelfareCategory.ZAKAT -> trStatic(lang, "যাকাত", "Zakat", "زكاة")
    WelfareCategory.FITRA -> trStatic(lang, "ফিতরা", "Fitra", "زكاة الفطر")
    WelfareCategory.SADAQAH -> trStatic(lang, "সদকা", "Sadaqah", "صدقة")
    WelfareCategory.MEDICAL -> trStatic(lang, "চিকিৎসা সহায়তা", "Medical Aid", "مساعدة طبية")
    WelfareCategory.EDUCATION -> trStatic(lang, "শিক্ষা সহায়তা", "Education Aid", "مساعدة تعليمية")
    else -> category
}

fun welfareStatusLabel(status: String, lang: AppLanguage): String = when (status) {
    WelfareStatus.OPEN -> trStatic(lang, "আবেদনকৃত", "Requested", "مطلوب")
    WelfareStatus.APPROVED -> trStatic(lang, "অনুমোদিত", "Approved", "معتمد")
    WelfareStatus.DISBURSED -> trStatic(lang, "বিতরণকৃত", "Disbursed", "مصروف")
    WelfareStatus.REVERSED -> trStatic(lang, "রিভার্সড", "Reversed", "معكوس")
    WelfareStatus.CLOSED -> trStatic(lang, "বন্ধ", "Closed", "مغلق")
    else -> status
}

fun payrollStatusLabel(status: String, lang: AppLanguage): String = when (status) {
    PayrollStatus.PENDING -> trStatic(lang, "অপেক্ষমাণ", "Pending", "قيد الانتظار")
    PayrollStatus.APPROVED -> trStatic(lang, "অনুমোদিত", "Approved", "معتمد")
    PayrollStatus.PAID -> trStatic(lang, "পরিশোধিত", "Paid", "مدفوع")
    PayrollStatus.REVERSED -> trStatic(lang, "রিভার্সড", "Reversed", "معكوس")
    else -> status
}

fun noticeCategoryLabel(category: String, lang: AppLanguage): String = when (category) {
    NoticeCategory.NOTICE -> trStatic(lang, "নোটিশ", "Notice", "إعلان")
    NoticeCategory.KHUTBAH -> trStatic(lang, "খুতবা", "Khutbah", "خطبة")
    NoticeCategory.EVENT -> trStatic(lang, "কর্মসূচি", "Event", "فعالية")
    NoticeCategory.JANAZAH -> trStatic(lang, "জানাজা", "Janazah", "جنازة")
    else -> category
}

fun noticeStatusLabel(status: String, lang: AppLanguage): String = when (status) {
    NoticeStatus.APPROVED -> trStatic(lang, "অনুমোদিত", "Approved", "معتمد")
    NoticeStatus.DRAFT -> trStatic(lang, "খসড়া", "Draft", "مسودة")
    NoticeStatus.EXPIRED -> trStatic(lang, "মেয়াদোত্তীর্ণ", "Expired", "منتهي")
    else -> status
}

fun fiscalPeriodStatusLabel(status: String, lang: AppLanguage): String = when (status.uppercase()) {
    "OPEN" -> trStatic(lang, "খোলা", "Open", "مفتوح")
    "CLOSED" -> trStatic(lang, "বন্ধ", "Closed", "مغلق")
    else -> status
}

fun auditActionLabel(actionType: String, lang: AppLanguage): String = when (actionType.uppercase()) {
    "MOSQUE_SETUP" -> trStatic(lang, "মসজিদ সেটআপ", "Mosque Setup", "إعداد المسجد")
    "USER_CREATED" -> trStatic(lang, "ব্যবহারকারী যুক্ত", "User Created", "إنشاء مستخدم")
    "USER_STATUS_CHANGED" -> trStatic(lang, "ব্যবহারকারী অবস্থা পরিবর্তন", "User Status Updated", "تحديث حالة مستخدم")
    "PASSWORD_CHANGED" -> trStatic(lang, "পাসওয়ার্ড পরিবর্তন", "Password Changed", "تغيير كلمة المرور")
    "SETTINGS_UPDATED" -> trStatic(lang, "সেটিংস হালনাগাদ", "Settings Updated", "تحديث الإعدادات")
    "MODULE_TOGGLED" -> trStatic(lang, "মডিউল পরিবর্তন", "Module Toggled", "تبديل وحدة")
    "JOURNAL_POSTED" -> trStatic(lang, "লেনদেন সংরক্ষিত", "Entry Posted", "ترحيل قيد")
    "JOURNAL_SUBMITTED" -> trStatic(lang, "অনুমোদনের জন্য দাখিল", "Submitted for Approval", "إرسال للموافقة")
    "JOURNAL_APPROVED" -> trStatic(lang, "লেনদেন অনুমোদিত", "Entry Approved", "اعتماد قيد")
    "JOURNAL_RETURNED" -> trStatic(lang, "সংশোধনে ফেরত", "Entry Returned", "إرجاع قيد")
    "JOURNAL_REJECTED" -> trStatic(lang, "লেনদেন বাতিল", "Entry Rejected", "رفض قيد")
    "JOURNAL_REVERSED" -> trStatic(lang, "লেনদেন রিভার্স", "Entry Reversed", "عكس قيد")
    "CASHBOX_COUNTED" -> trStatic(lang, "দানবাক্স গণনা", "Cashbox Counted", "عدّ الصندوق")
    "CASH_RECONCILED" -> trStatic(lang, "নগদ মেলানো", "Cash Reconciled", "تسوية النقد")
    "PERIOD_CLOSED" -> trStatic(lang, "হিসাবকাল বন্ধ", "Fiscal Period Closed", "إغلاق فترة مالية")
    "CONTRIBUTION_COLLECTED" -> trStatic(lang, "মাসিক চাঁদা আদায়", "Contribution Collected", "تحصيل اشتراك")
    "OBLIGATION_WAIVED" -> trStatic(lang, "চাঁদা মওকুফ", "Contribution Waived", "إعفاء اشتراك")
    "PAYROLL_APPROVED" -> trStatic(lang, "বেতন অনুমোদন", "Payroll Approved", "اعتماد راتب")
    "PAYROLL_PAID" -> trStatic(lang, "বেতন পরিশোধ", "Payroll Paid", "صرف راتب")
    "WELFARE_APPROVED" -> trStatic(lang, "কল্যাণ অনুমোদন", "Welfare Approved", "اعتماد رعاية")
    "WELFARE_DISBURSED" -> trStatic(lang, "কল্যাণ বিতরণ", "Welfare Disbursed", "صرف رعاية")
    "BACKUP_RESTORED" -> trStatic(lang, "ব্যাকআপ পুনরুদ্ধার", "Backup Restored", "استعادة نسخة احتياطية")
    else -> actionType.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
}

fun roleCapabilitySummary(role: RoleCode, lang: AppLanguage): String = when (role) {
    RoleCode.OWNER_ADMIN -> trStatic(
        lang,
        "পূর্ণ প্রশাসনিক ও আর্থিক নিয়ন্ত্রণ, ব্যবহারকারী, মডিউল ও ব্যাকআপ",
        "Full administration, finance, approvals, users, modules, and backup",
        "إدارة كاملة للحسابات والموافقات والمستخدمين والنسخ الاحتياطي"
    )
    RoleCode.TREASURER -> trStatic(
        lang,
        "আয়-ব্যয়, তহবিল, চাঁদা, দানবাক্স, নগদ মেলানো ও বিস্তারিত রিপোর্ট",
        "Ledger, funds, contributions, cashbox, reconciliation, and detailed reports",
        "الحسابات والصناديق والاشتراكات والتسوية والتقارير التفصيلية"
    )
    RoleCode.PRESIDENT_SECRETARY -> trStatic(
        lang,
        "ব্যয় অনুমোদন, কমিটি, জনবল, নোটিশ ও আর্থিক সারসংক্ষেপ",
        "Approvals, committee governance, staff, notices, and financial summaries",
        "الموافقات وإدارة اللجنة والموظفين والإعلانات وملخصات الحسابات"
    )
    RoleCode.COMMITTEE_MEMBER -> trStatic(
        lang,
        "পঠনযোগ্য সারসংক্ষেপ রিপোর্ট, কমিটি ও অডিট পর্যালোচনা",
        "Read-only aggregate summaries, committee records, and audit view",
        "عرض الملخصات الإجمالية وسجلات اللجنة وسجل التدقيق"
    )
    RoleCode.IMAM_KHATIB -> trStatic(
        lang,
        "নামাজের সময়সূচি, খুতবা, নোটিশ ও মসজিদ ডিসপ্লে বোর্ড",
        "Prayer timetable, khutbah, community notices, and mosque display board",
        "مواقيت الصلاة والخطب والإعلانات ولوحة عرض المسجد"
    )
    RoleCode.MUAZZIN_COLLECTOR -> trStatic(
        lang,
        "অনুদান ও দানবাক্স সংগ্রহ, চাঁদা আদায় ও নামাজের সময়সূচি",
        "Donations, donation box count, monthly collection, and worship schedule",
        "تحصيل التبرعات والصندوق والاشتراكات ومواقيت الصلاة"
    )
    RoleCode.WELFARE_STAFF -> trStatic(
        lang,
        "গোপনীয় কল্যাণ/যাকাত আবেদন, ওয়াক্‌ফ ও সম্পদ তালিকা",
        "Confidential welfare/zakat cases, waqf and mosque assets register",
        "حالات الرعاية والزكاة السرية وسجل الأوقاف والأصول"
    )
}
