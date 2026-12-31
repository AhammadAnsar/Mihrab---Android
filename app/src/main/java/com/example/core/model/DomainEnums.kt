package com.example.core.model

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    BANGLA("bn", "বাংলা", false),
    ENGLISH("en", "English", false),
    ARABIC("ar", "العربية", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BANGLA
    }
}

enum class ThemeMode(val code: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class MosqueProfileType(val code: String, val labelBn: String, val labelEn: String, val labelAr: String) {
    LOCAL_COMMUNITY("LOCAL_COMMUNITY", "স্থানীয় / মহল্লা মসজিদ", "Local / Community Mosque", "مسجد محلي / مجتمعي"),
    ORGANIZATION("ORGANIZATION", "প্রতিষ্ঠান পরিচালিত মসজিদ", "Organization-Managed Mosque", "مسجد تابع لمؤسسة"),
    WAQF_ESTATE("WAQF_ESTATE", "ওয়াকফ এস্টেট মসজিদ", "Waqf Estate Mosque", "مسجد وقف"),
    MODEL_MOSQUE("MODEL_MOSQUE", "মডেল মসজিদ (পৃথক নীতিমালা)", "Model Mosque (Separate Profile)", "مسجد نموذجي"),
    INDEPENDENT("INDEPENDENT", "স্বতন্ত্র ইসলামিক সেন্টার", "Independent Islamic Center", "مركز إسلامي مستقل");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.BANGLA -> labelBn
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    companion object {
        fun fromCode(code: String?): MosqueProfileType =
            entries.firstOrNull { it.code == code } ?: LOCAL_COMMUNITY
    }
}

enum class RoleCode(val code: String, val labelBn: String, val labelEn: String, val labelAr: String) {
    OWNER_ADMIN("OWNER_ADMIN", "অ্যাডমিন / ব্যবস্থাপক", "Local Owner / Admin", "المسؤول المحلي"),
    TREASURER("TREASURER", "অর্থ সম্পাদক / কোষাধ্যক্ষ", "Finance Secretary / Treasurer", "أمين الصندوق"),
    PRESIDENT_SECRETARY("PRESIDENT_SECRETARY", "সভাপতি / সাধারণ সম্পাদক", "President / Secretary", "الرئيس / الأمين العام"),
    COMMITTEE_MEMBER("COMMITTEE_MEMBER", "কমিটি সদস্য / নিরীক্ষক", "Committee Member / Auditor", "عضو اللجنة"),
    IMAM_KHATIB("IMAM_KHATIB", "ইমাম / খতিব", "Imam / Khatib", "الإمام / الخطيب"),
    MUAZZIN_COLLECTOR("MUAZZIN_COLLECTOR", "মুয়াজ্জিন / খাদিম / সংগ্রাহক", "Muazzin / Khadim / Collector", "المؤذن / الخادم"),
    WELFARE_STAFF("WELFARE_STAFF", "কল্যাণ / সম্পদ / মক্তব কর্মী", "Welfare / Asset / Maktab Staff", "موظف الرعاية والأصول");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.BANGLA -> labelBn
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    companion object {
        fun fromCode(code: String?): RoleCode =
            entries.firstOrNull { it.code == code } ?: COMMITTEE_MEMBER
    }
}

enum class Permission {
    VIEW_FINANCE_AGGREGATE,
    VIEW_FINANCE_DETAIL,
    DRAFT_FINANCE,
    POST_FINANCE,
    APPROVE_FINANCE,
    REVERSE_FINANCE,
    RECONCILE_CASH,
    CLOSE_PERIOD,
    MANAGE_FUNDS_ACCOUNTS,
    COUNT_CASHBOX,
    MANAGE_CONTRIBUTIONS,
    VIEW_PEOPLE,
    MANAGE_PEOPLE,
    VIEW_COMMITTEE,
    MANAGE_COMMITTEE,
    VIEW_STAFF,
    MANAGE_STAFF_PAYROLL,
    VIEW_WORSHIP,
    EDIT_PRAYER_SCHEDULE,
    APPROVE_NOTICES,
    VIEW_ASSETS_WAQF,
    MANAGE_ASSETS_WAQF,
    VIEW_WELFARE,
    MANAGE_WELFARE,
    EXPORT_AGGREGATE_REPORTS,
    EXPORT_DETAILED_REPORTS,
    BACKUP_RESTORE,
    MANAGE_USERS_SETTINGS,
    VIEW_AUDIT_LOG
}

enum class ModuleKey(val code: String, val labelBn: String, val labelEn: String, val labelAr: String, val defaultEnabled: Boolean) {
    FINANCE("FINANCE", "আয়-ব্যয় ও তহবিল", "Accounts & Funds", "الحسابات والصناديق", true),
    CONTRIBUTIONS("CONTRIBUTIONS", "মাসিক চাঁদা", "Monthly Contributions", "الاشتراكات الشهرية", true),
    CASHBOX("CASHBOX", "দানবাক্স গণনা", "Donation Box Counting", "عدّ صندوق التبرعات", true),
    WORSHIP("WORSHIP", "নামাজের সময়সূচি ও নোটিশ", "Prayer Schedule & Notices", "مواقيت الصلاة والإعلانات", true),
    COMMITTEE("COMMITTEE", "কমিটি ও মিটিং", "Committee & Meetings", "اللجنة والاجتماعات", true),
    STAFF_PAYROLL("STAFF_PAYROLL", "ইমাম, জনবল ও বেতন", "Staff & Payroll", "الموظفون والرواتب", true),
    ASSETS_WAQF("ASSETS_WAQF", "ওয়াকফ, সম্পদ ও লাইব্রেরি", "Waqf, Assets & Library", "الأوقاف والأصول والمكتبة", false),
    WELFARE("WELFARE", "কল্যাণ, যাকাত ও ফিতরা", "Welfare, Zakat & Fitra", "الرعاية والزكاة", false),
    DISPLAY_BOARD("DISPLAY_BOARD", "মসজিদ ডিসপ্লে বোর্ড", "Digital Mosque Display", "لوحة عرض المسجد", true);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.BANGLA -> labelBn
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }
}

enum class DisplayTemplate(val code: String, val labelBn: String, val labelEn: String, val labelAr: String) {
    SANCTUARY_BOARD("SANCTUARY_BOARD", "প্রশান্ত মিহরাব বোর্ড", "Sanctuary Board", "لوحة المحراب"),
    CHRONICLE_LED("CHRONICLE_LED", "হাই-কনট্রাস্ট ডিজিটাল বোর্ড", "Chronicle LED", "اللوحة الرقمية"),
    EVENT_FOCUS("EVENT_FOCUS", "জুমা ও অনুষ্ঠান বোর্ড", "Event & Jumu'ah Focus", "لوحة الجمعة والفعاليات");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.BANGLA -> labelBn
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    companion object {
        fun fromCode(code: String?): DisplayTemplate =
            entries.firstOrNull { it.code == code } ?: SANCTUARY_BOARD
    }
}

object AccountType {
    const val ASSET = "ASSET"
    const val LIABILITY = "LIABILITY"
    const val EQUITY = "EQUITY"
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object AccountSubtype {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val MOBILE_WALLET = "MOBILE_WALLET"
    const val PAYABLE = "PAYABLE"
    const val OPENING_EQUITY = "OPENING_EQUITY"
    const val OPERATING_INCOME = "OPERATING_INCOME"
    const val OPERATING_EXPENSE = "OPERATING_EXPENSE"
}

object NormalSide {
    const val DEBIT = "DEBIT"
    const val CREDIT = "CREDIT"
}

object JournalKind {
    const val DONATION = "DONATION"
    const val CONTRIBUTION = "CONTRIBUTION"
    const val CASHBOX = "CASHBOX"
    const val EXPENSE = "EXPENSE"
    const val TRANSFER = "TRANSFER"
    const val OPENING = "OPENING"
    const val PAYROLL = "PAYROLL"
    const val WELFARE_DISBURSEMENT = "WELFARE_DISBURSEMENT"
    const val REVERSAL = "REVERSAL"
}

object JournalStatus {
    const val DRAFT = "DRAFT"
    const val SUBMITTED = "SUBMITTED"
    const val APPROVED = "APPROVED"
    const val RETURNED = "RETURNED"
    const val REJECTED = "REJECTED"
    const val POSTED = "POSTED"
}

object PaymentMethodCode {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val BKASH = "BKASH"
    const val NAGAD = "NAGAD"
    const val ROCKET = "ROCKET"
}

object ObligationStatus {
    const val OPEN = "OPEN"
    const val PARTIAL = "PARTIAL"
    const val PAID = "PAID"
    const val WAIVED = "WAIVED"
}

object PayrollStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val PAID = "PAID"
    const val REVERSED = "REVERSED"
}

enum class PrayerCode(val code: String, val labelBn: String, val labelEn: String, val labelAr: String, val order: Int) {
    FAJR("FAJR", "ফজর", "Fajr", "الفجر", 1),
    DHUHR("DHUHR", "যোহর", "Dhuhr", "الظهر", 2),
    ASR("ASR", "আসর", "Asr", "العصر", 3),
    MAGHRIB("MAGHRIB", "মাগরিব", "Maghrib", "المغرب", 4),
    ISHA("ISHA", "ইশা", "Isha", "العشاء", 5),
    JUMUAH("JUMUAH", "জুমা", "Jumu'ah", "الجمعة", 6);

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.BANGLA -> labelBn
        AppLanguage.ENGLISH -> labelEn
        AppLanguage.ARABIC -> labelAr
    }

    companion object {
        fun fromCode(code: String): PrayerCode =
            entries.firstOrNull { it.code == code } ?: FAJR
    }
}

object PrayerSourceType {
    const val APPROVED = "APPROVED"
    const val CALCULATED = "CALCULATED"
}

object NoticeCategory {
    const val NOTICE = "NOTICE"
    const val EVENT = "EVENT"
    const val KHUTBAH = "KHUTBAH"
    const val JANAZAH = "JANAZAH"
}

object NoticeStatus {
    const val DRAFT = "DRAFT"
    const val APPROVED = "APPROVED"
    const val EXPIRED = "EXPIRED"
}

object AssetCategory {
    const val WAQF_PROPERTY = "WAQF_PROPERTY"
    const val INVENTORY = "INVENTORY"
    const val LIBRARY_BOOK = "LIBRARY_BOOK"
    const val FACILITY = "FACILITY"
}

object WelfareCategory {
    const val ZAKAT = "ZAKAT"
    const val FITRA = "FITRA"
    const val SADAQAH = "SADAQAH"
    const val MEDICAL = "MEDICAL"
    const val EDUCATION = "EDUCATION"
}

object WelfareStatus {
    const val OPEN = "OPEN"
    const val APPROVED = "APPROVED"
    const val DISBURSED = "DISBURSED"
    const val REVERSED = "REVERSED"
    const val CLOSED = "CLOSED"
}

object PersonRoleTag {
    const val DONOR = "DONOR"
    const val MEMBER = "MEMBER"
    const val COMMITTEE = "COMMITTEE"
    const val STAFF = "STAFF"
    const val VOLUNTEER = "VOLUNTEER"
}
