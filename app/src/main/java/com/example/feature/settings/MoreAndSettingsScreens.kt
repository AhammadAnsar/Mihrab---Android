package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.backup.BackupPreview
import com.example.core.database.AuditEventEntity
import com.example.core.designsystem.*
import com.example.core.domain.DomainResult
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalEasyMode
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MoreDestination {
    COMMITTEE,
    STAFF_PAYROLL,
    WORSHIP,
    DISPLAY_STUDIO,
    DISPLAY_BOARD,
    REPORT_STUDIO,
    ASSETS_WAQF,
    WELFARE,
    BACKUP,
    SETTINGS_USERS,
    AUDIT_LOG
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    vm: MihrabViewModel,
    onNavigate: (MoreDestination) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return

    var showOfflineGuide by remember { mutableStateOf(false) }

    fun isEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("more_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("আরও ও সেটিংস", "More & Settings", "المزيد والإعدادات"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val mosqueTitle = mosque?.let { localizedMosqueName(it, lang) } ?: ""
                        Text(
                            text = buildString {
                                append(actor.displayName)
                                append(" • ")
                                append(actor.role.label(lang))
                                if (mosqueTitle.isNotBlank()) {
                                    append(" • ")
                                    append(mosqueTitle)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { vm.lockApp() },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("লক", "Lock", "قفل"))
                    }
                }
            }

            // Group 1: Mosque Administration
            val adminRows = buildList {
                if (isEnabled(ModuleKey.COMMITTEE) && actor.has(Permission.VIEW_COMMITTEE)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.Groups,
                            trStatic(lang, "কমিটি ও মিটিং", "Committee & Meetings", "اللجنة والاجتماعات"),
                            trStatic(lang, "মেয়াদ, পদবি ও সভার কার্যবিবরণী", "Terms, roles & meeting minutes", "الدورات والأدوار والمحاضر"),
                            MoreDestination.COMMITTEE
                        )
                    )
                }
                if (isEnabled(ModuleKey.STAFF_PAYROLL) && actor.has(Permission.VIEW_STAFF)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.Badge,
                            trStatic(lang, "ইমাম, জনবল ও বেতন", "Staff & Payroll", "الموظفون والرواتب"),
                            trStatic(lang, "জনবল তালিকা ও মাসিক বেতন শিট", "Roster, salary structure & payroll", "الطاقم والرواتب الشهرية"),
                            MoreDestination.STAFF_PAYROLL
                        )
                    )
                }
                if (isEnabled(ModuleKey.ASSETS_WAQF) && actor.has(Permission.VIEW_ASSETS_WAQF)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.AccountBalance,
                            trStatic(lang, "ওয়াকফ, সম্পদ ও লাইব্রেরি", "Waqf, Assets & Library", "الأوقاف والأصول"),
                            trStatic(lang, "ওয়াকফ জমি, ইনভেন্টরি ও বইয়ের তালিকা", "Waqf property, assets & books", "الأوقاف والممتلكات والمكتبة"),
                            MoreDestination.ASSETS_WAQF
                        )
                    )
                }
                if (isEnabled(ModuleKey.WELFARE) && actor.has(Permission.VIEW_WELFARE)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.Handshake,
                            trStatic(lang, "কল্যাণ, যাকাত ও ফিতরা", "Welfare & Zakat Cases", "الزكاة والرعاية"),
                            trStatic(lang, "গোপনীয় কল্যাণ আবেদন ও অনুমোদিত বিতরণ", "Confidential assistance & disbursement", "طلبات المساعدة وصرف الزكاة"),
                            MoreDestination.WELFARE
                        )
                    )
                }
            }

            if (adminRows.isNotEmpty()) {
                item(key = "grp_admin") {
                    SectionHeading(title = tr("মসজিদ ব্যবস্থাপনা", "Mosque Administration", "إدارة المسجد"))
                }
                item(key = "admin_panel") {
                    MoreRowGroup(rows = adminRows, onNavigate = onNavigate)
                }
            }

            // Group 2: Worship & Smart TV Display
            val worshipRows = buildList {
                if (isEnabled(ModuleKey.WORSHIP) && actor.has(Permission.VIEW_WORSHIP)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.Schedule,
                            trStatic(lang, "নামাজের সময়সূচি ও নোটিশ", "Prayer Schedule & Notices", "مواقيت الصلاة والإعلانات"),
                            trStatic(lang, "অনুমোদিত আজান, জামাত, জুমা ও জানাজা", "Approved timetable & community notices", "المواقيت المعتمدة والإعلانات"),
                            MoreDestination.WORSHIP
                        )
                    )
                    if (isEnabled(ModuleKey.DISPLAY_BOARD)) {
                        add(
                            MoreRowSpec(
                                Icons.Outlined.Tv,
                                trStatic(lang, "টিভি ডিসপ্লে স্টুডিও", "TV Display Studio", "استوديو الشاشة"),
                                trStatic(lang, "৩টি টেমপ্লেট, লাইভ পূর্বরূপ ও নিরাপদ ফুলস্ক্রিন বোর্ড", "3 templates, live preview & locked wall/TV mode", "٣ قوالب ومعاينة وشاشة عرض مقفلة"),
                                MoreDestination.DISPLAY_STUDIO
                            )
                        )
                    }
                }
            }
            if (worshipRows.isNotEmpty()) {
                item(key = "grp_worship") {
                    SectionHeading(title = tr("ইবাদত ও টিভি ডিসপ্লে", "Worship & TV Display", "العبادة والشاشة"))
                }
                item(key = "worship_panel") {
                    MoreRowGroup(rows = worshipRows, onNavigate = onNavigate)
                }
            }

            // Group 3: Reports, Backup & Audit
            val dataRows = buildList {
                if (actor.has(Permission.EXPORT_AGGREGATE_REPORTS)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.PictureAsPdf,
                            trStatic(lang, "প্রতিবেদন ও বিবরণী (PDF ও CSV)", "Report Studio (PDF & CSV)", "استوديو التقارير"),
                            trStatic(lang, "সময়কালভিত্তিক বিবরণী, তহবিল ও ট্রায়াল ব্যালেন্স", "Period statements, funds & CSV export", "تقارير الفترة والصناديق وميزان المراجعة"),
                            MoreDestination.REPORT_STUDIO
                        )
                    )
                }
                if (actor.has(Permission.BACKUP_RESTORE)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.Backup,
                            trStatic(lang, "এনক্রিপ্টেড ব্যাকআপ ও পুনরুদ্ধার", "Encrypted Backup & Restore", "النسخ الاحتياطي والاستعادة"),
                            trStatic(lang, ".mihrab-backup তৈরি, যাচাই ও পুনরুদ্ধার", "AES-256-GCM portable backup & restore", "نسخة احتياطية مشفرة واستعادة موثقة"),
                            MoreDestination.BACKUP
                        )
                    )
                }
                if (actor.has(Permission.VIEW_AUDIT_LOG)) {
                    add(
                        MoreRowSpec(
                            Icons.Outlined.History,
                            trStatic(lang, "অডিট ইতিহাস", "Audit Trail", "سجل التدقيق"),
                            trStatic(lang, "সকল আর্থিক ও প্রশাসনিক কার্যক্রমের রেকর্ড", "Immutable log of financial & admin actions", "سجل دائم للعمليات المالية والإدارية"),
                            MoreDestination.AUDIT_LOG
                        )
                    )
                }
            }
            if (dataRows.isNotEmpty()) {
                item(key = "grp_data") {
                    SectionHeading(title = tr("প্রতিবেদন, ব্যাকআপ ও অডিট", "Reports, Backup & Audit", "التقارير والنسخ الاحتياطي"))
                }
                item(key = "data_panel") {
                    MoreRowGroup(rows = dataRows, onNavigate = onNavigate)
                }
            }

            // Group 4: Settings & Offline Privacy Guide
            item(key = "grp_settings") {
                SectionHeading(title = tr("সেটিংস ও তথ্য", "Settings & Info", "الإعدادات والمعلومات"))
            }
            item(key = "settings_panel") {
                SanctuaryGroupPanel {
                    SanctuaryListRow(
                        title = tr("মসজিদ প্রোফাইল, ব্যবহারকারী ও সেটিংস", "Mosque Profile, Users & Settings", "ملف المسجد والمستخدمون والإعدادات"),
                        subtitle = tr("ছবি, ভাষা, সহজ মোড, পাসওয়ার্ড ও মডিউল", "Photo, language, password, modules & local users", "الصورة واللغة وكلمة المرور والوحدات"),
                        leading = {
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { onNavigate(MoreDestination.SETTINGS_USERS) }
                    )
                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    SanctuaryListRow(
                        title = tr("অফলাইন নিরাপত্তা ও ব্যবহার নির্দেশিকা", "Offline Security & Quick Guide", "دليل الأمان والاستخدام دون إنترنت"),
                        subtitle = tr("ডাটা কোথায় থাকে, ব্যাকআপ অভ্যাস ও অনুমোদন নিয়ম", "Where data lives, backup routine & approval rules", "تخزين البيانات والنسخ الاحتياطي والاعتماد"),
                        leading = {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { showOfflineGuide = true }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showOfflineGuide) {
        ModalBottomSheet(onDismissRequest = { showOfflineGuide = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("অফলাইন নিরাপত্তা ও নির্দেশিকা", "Offline Security & Quick Guide", "الأمان والاستخدام دون إنترنت"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                SanctuaryGroupPanel {
                    SanctuaryListRow(
                        title = tr("১০০% অফলাইন ডাটাবেজ", "100% Offline Local Ledger", "قاعدة بيانات محلية ١٠٠٪"),
                        subtitle = tr("কোনো ইন্টারনেট বা মাসিক চার্জ ছাড়াই আপনার ফোনেই হিসাব সংরক্ষিত থাকে।", "All records remain on this device with zero cloud cost or internet dependency.", "تُحفظ جميع السجلات على جهازك دون الحاجة للإنترنت."),
                        leading = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        showChevron = false
                    )
                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    SanctuaryListRow(
                        title = tr("নিয়মিত এনক্রিপ্টেড ব্যাকআপ", "Regular Encrypted Backups", "نسخ احتياطي مشفر بانتظام"),
                        subtitle = tr("প্রতি শুক্রবার বা মাস শেষে .mihrab-backup ফাইল আলাদা মেমোরি বা অন্য ফোনে রাখুন।", "Export an AES-256-GCM .mihrab-backup copy weekly or monthly to safe external storage.", "قم بتصدير نسخة مشفرة أسبوعياً أو شهرياً إلى وحدة تخزين آمنة."),
                        leading = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        showChevron = false
                    )
                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    SanctuaryListRow(
                        title = tr("অপরিবর্তনীয় ডাবল-এন্ট্রি খতিয়ান", "Immutable Double-Entry Ledger", "دفتر قيد مزدوج غير قابل للتلاعب"),
                        subtitle = tr("পোস্টকৃত লেনদেন মুছে ফেলা হয় না—ভুল সংশোধনে বিপরীত এন্ট্রি (Reversal) তৈরি হয়।", "Posted entries cannot be deleted; corrections create a transparent reversal entry.", "لا تُحذف القيود المرحّلة؛ بل تُصحح عبر قيد عكسي شفاف."),
                        leading = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        showChevron = false
                    )
                }
                PrimaryActionButton(
                    text = tr("বুঝেছি", "Got It", "حسناً"),
                    onClick = { showOfflineGuide = false }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private data class MoreRowSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val destination: MoreDestination
)

@Composable
private fun MoreRowGroup(
    rows: List<MoreRowSpec>,
    onNavigate: (MoreDestination) -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    SanctuaryGroupPanel {
        rows.forEachIndexed { index, spec ->
            if (index > 0) {
                HorizontalDivider(
                    color = semantics.hairline,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            SanctuaryListRow(
                title = spec.title,
                subtitle = spec.subtitle,
                modifier = Modifier.testTag("more_dest_${spec.destination.name.lowercase()}"),
                leading = {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                onClick = { onNavigate(spec.destination) }
            )
        }
    }
}

@Composable
fun BackupAndRestoreScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var exportPassphrase by remember { mutableStateOf("") }
    var confirmExportPassphrase by remember { mutableStateOf("") }
    var showExportPass by remember { mutableStateOf(false) }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    var restoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }
    var showRestorePass by remember { mutableStateOf(false) }
    var restorePreview by remember { mutableStateOf<BackupPreview?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    var adminPassword by remember { mutableStateOf("") }
    var showAdminPass by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            val fileName = uri.lastPathSegment ?: "mihrab.mihrab-backup"
            vm.writeBackupToUri(context.contentResolver, uri, bytes, fileName) { res ->
                when (res) {
                    is DomainResult.Success -> {
                        pendingExportBytes = null
                        exportPassphrase = ""
                        confirmExportPassphrase = ""
                        errorMsg = null
                    }
                    is DomainResult.Failure -> errorMsg = res.message(lang)
                }
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.readBackupUriSafely(context.contentResolver, uri) { res ->
                when (res) {
                    is DomainResult.Success -> {
                        restoreBytes = res.data
                        restorePreview = null
                        confirmReplace = false
                        adminPassword = ""
                        errorMsg = null
                    }
                    is DomainResult.Failure -> errorMsg = res.message(lang)
                }
            }
        }
    }

    fun formatTs(ms: Long): String {
        if (ms <= 0L) return trStatic(lang, "এখনো হয়নি", "Not yet", "لم يتم بعد")
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ms))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = tr("ব্যাকআপ ও পুনরুদ্ধার", "Backup & Restore", "النسخ الاحتياطي والاستعادة"),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 680.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("backup_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "err") { InlineErrorBanner(errorMsg) }

                // Three distinct truthful backup states
                item(key = "status_heading") {
                    SectionHeading(title = tr("ব্যাকআপ অবস্থা", "Backup Status", "حالة النسخ الاحتياطي"))
                }
                item(key = "status_panel") {
                    SanctuaryGroupPanel {
                        SanctuaryListRow(
                            title = tr("সর্বশেষ লোকাল সংরক্ষণ", "Last Local Commit", "آخر حفظ محلي"),
                            subtitle = formatTs(prefs.lastLocalCommitMillis),
                            leading = { Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            showChevron = false
                        )
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        SanctuaryListRow(
                            title = tr("সর্বশেষ এক্সপোর্টকৃত কপি", "Last Exported Copy", "آخر نسخة مصدّرة"),
                            subtitle = formatTs(prefs.lastExportedBackupMillis),
                            leading = {
                                Icon(
                                    Icons.Outlined.Backup,
                                    contentDescription = null,
                                    tint = if (prefs.lastExportedBackupMillis > 0L) semantics.income else semantics.warning
                                )
                            },
                            showChevron = false
                        )
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        SanctuaryListRow(
                            title = tr("সর্বশেষ যাচাইকৃত পুনরুদ্ধার", "Last Verified Restore", "آخر استعادة موثقة"),
                            subtitle = formatTs(prefs.lastVerifiedBackupMillis),
                            leading = { Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            showChevron = false
                        )
                    }
                }

                item(key = "offline_notice") {
                    Surface(
                        color = semantics.warningContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = semantics.warning, modifier = Modifier.size(20.dp))
                            Text(
                                text = tr(
                                    "সতর্কতা: অ্যাপ আনইনস্টল বা ফোন হারিয়ে গেলে কেবল এই ফোনের লোকাল ডাটা মুছে যাবে। নিয়মিত এনক্রিপ্টেড .mihrab-backup ফাইল আলাদা নিরাপদ স্থানে রাখুন।",
                                    "Warning: Uninstalling or losing this phone erases local records. Regularly save an encrypted .mihrab-backup file to external safe storage.",
                                    "تنبيه: يؤدي حذف التطبيق أو فقدان الهاتف إلى مسح السجلات المحلية. احتفظ بملف النسخة المشفرة في مكان خارجي آمن."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.warning
                            )
                        }
                    }
                }

                // Export Encrypted Backup
                item(key = "export") {
                    SanctuaryCard {
                        Text(
                            text = tr("নতুন এনক্রিপ্টেড ব্যাকআপ তৈরি করুন", "Export Encrypted .mihrab-backup", "تصدير نسخة مشفرة"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                "AES-256-GCM এনক্রিপশন ব্যবহার করে ফাইল সুরক্ষিত হবে। পাসফ্রেজটি নিরাপদে লিখে রাখুন।",
                                "Protected with AES-256-GCM & PBKDF2. Keep your recovery passphrase in a safe place.",
                                "محمي بتشفير AES-256-GCM. احتفظ بعبارة المرور في مكان آمن."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = exportPassphrase,
                            onValueChange = { exportPassphrase = it; errorMsg = null },
                            label = { Text(tr("ব্যাকআপ পাসফ্রেজ (কমপক্ষে ৬ অক্ষর)", "Backup Passphrase (min 6 chars)", "عبارة مرور النسخة (٦ أحرف+)")) },
                            visualTransformation = if (showExportPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showExportPass = !showExportPass }) {
                                    Icon(
                                        imageVector = if (showExportPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = tr("পাসফ্রেজ দেখান/লুকান", "Toggle passphrase visibility")
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmExportPassphrase,
                            onValueChange = { confirmExportPassphrase = it; errorMsg = null },
                            label = { Text(tr("পাসফ্রেজ নিশ্চিত করুন", "Confirm Passphrase", "تأكيد عبارة المرور")) },
                            visualTransformation = if (showExportPass) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = confirmExportPassphrase.isNotEmpty() && confirmExportPassphrase != exportPassphrase,
                            supportingText = if (confirmExportPassphrase.isNotEmpty() && confirmExportPassphrase != exportPassphrase) {
                                { Text(tr("পাসফ্রেজ দুটি মেলেনি", "Passphrases do not match", "عبارتا المرور غير متطابقتين")) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryActionButton(
                            text = tr("ব্যাকআপ ফাইল সংরক্ষণ করুন", "Create & Save Backup", "إنشاء وحفظ النسخة"),
                            icon = Icons.Outlined.SaveAlt,
                            loading = busy,
                            enabled = exportPassphrase.length >= 6 && exportPassphrase == confirmExportPassphrase,
                            onClick = {
                                vm.buildEncryptedBackup(exportPassphrase) { res ->
                                    when (res) {
                                        is DomainResult.Success -> {
                                            pendingExportBytes = res.data
                                            val date = mosque?.let { vm.clock.todayIso(it.zoneId) } ?: "backup"
                                            createDocLauncher.launch("mihrab_$date.mihrab-backup")
                                        }
                                        is DomainResult.Failure -> errorMsg = res.message(lang)
                                    }
                                }
                            }
                        )
                    }
                }

                // Verify & Restore
                item(key = "restore") {
                    SanctuaryCard {
                        Text(
                            text = tr("ব্যাকআপ যাচাই ও পুনরুদ্ধার", "Verify & Restore Backup", "التحقق والاستعادة"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr(".mihrab-backup ফাইল বাছুন", "Choose .mihrab-backup File", "اختر ملف النسخة"))
                        }

                        if (restoreBytes != null) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = restorePassphrase,
                                onValueChange = { restorePassphrase = it; errorMsg = null },
                                label = { Text(tr("পুনরুদ্ধারের পাসফ্রেজ", "Recovery Passphrase", "عبارة مرور الاستعادة")) },
                                visualTransformation = if (showRestorePass) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showRestorePass = !showRestorePass }) {
                                        Icon(
                                            imageVector = if (showRestorePass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = tr("পাসফ্রেজ দেখান/লুকান", "Toggle passphrase visibility")
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            if (restorePreview == null) {
                                Button(
                                    onClick = {
                                        vm.inspectBackupBytes(restoreBytes!!, restorePassphrase) { res ->
                                            when (res) {
                                                is DomainResult.Success -> {
                                                    restorePreview = res.data
                                                    errorMsg = null
                                                }
                                                is DomainResult.Failure -> errorMsg = res.message(lang)
                                            }
                                        }
                                    },
                                    enabled = restorePassphrase.isNotBlank() && !busy,
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("ফাইল যাচাই ও পূর্বরূপ দেখুন", "Verify & Preview", "تحقق ومعاينة"))
                                }
                            } else {
                                val p = restorePreview!!
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = semantics.income, modifier = Modifier.size(18.dp))
                                            Text(p.mosqueNameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            text = "${tr("লেনদেন", "Entries", "القيود")}: ${MoneyMath.formatDigits(p.journalCount.toString(), lang, useBn)} • ${tr("সদস্য", "People", "الأعضاء")}: ${MoneyMath.formatDigits(p.personCount.toString(), lang, useBn)} • ${tr("তহবিল", "Funds", "الصناديق")}: ${MoneyMath.formatDigits(p.fundCount.toString(), lang, useBn)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.mutedText
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = confirmReplace, onCheckedChange = { confirmReplace = it; errorMsg = null })
                                    Text(
                                        tr(
                                            "আমি বুঝেছি যে বর্তমান মসজিদের সকল তথ্য এই ব্যাকআপ দিয়ে প্রতিস্থাপিত হবে",
                                            "I understand this will replace all current mosque data",
                                            "أفهم أن هذه العملية ستستبدل جميع بيانات المسجد الحالية"
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = adminPassword,
                                    onValueChange = { adminPassword = it; errorMsg = null },
                                    label = { Text(tr("আপনার বর্তমান অ্যাডমিন পাসওয়ার্ড *", "Current Admin Password *", "كلمة مرور المشرف الحالية *")) },
                                    visualTransformation = if (showAdminPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showAdminPass = !showAdminPass }) {
                                            Icon(
                                                imageVector = if (showAdminPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = tr("পাসওয়ার্ড দেখান/লুকান", "Toggle password visibility")
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    enabled = confirmReplace && adminPassword.isNotBlank() && !busy,
                                    onClick = {
                                        vm.restoreBackupBytes(
                                            bytes = restoreBytes!!,
                                            passphrase = restorePassphrase,
                                            fileName = "restored.mihrab-backup",
                                            confirmReplaceExisting = confirmReplace,
                                            adminPassword = adminPassword
                                        ) { res ->
                                            if (res is DomainResult.Failure) errorMsg = res.message(lang)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(tr("বর্তমান ডাটা প্রতিস্থাপন ও পুনরুদ্ধার করুন", "Replace & Restore Verified Backup", "استبدال واستعادة النسخة"))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun SettingsAndUsersScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val easyMode = LocalEasyMode.current
    val semantics = LocalMihrabSemantics.current

    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()

    val isAdmin = session?.has(Permission.MANAGE_USERS_SETTINGS) == true

    var showCreateUserScreen by remember { mutableStateOf(false) }
    var editingMosqueProfile by remember { mutableStateOf(false) }

    var editMosqueName by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.nameBn ?: "") }
    var editDistrict by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.district ?: "") }
    var editUpazila by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.upazila ?: "") }
    var editPhone by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.contactPhone ?: "") }
    var editEstYear by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.establishedYear ?: "") }
    var editLockMinutes by remember(mosque?.id, editingMosqueProfile) { mutableIntStateOf(mosque?.inactivityLockMinutes ?: 5) }
    var editMakerChecker by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(mosque?.makerCheckerEnabled ?: false) }
    var editThreshold by remember(mosque?.id, editingMosqueProfile) { mutableStateOf(((mosque?.approvalThresholdMinor ?: 5000_00L) / 100L).toString()) }

    var currentPwd by remember { mutableStateOf("") }
    var nextPwd by remember { mutableStateOf("") }
    var confirmNextPwd by remember { mutableStateOf("") }
    var showCurrentPwd by remember { mutableStateOf(false) }
    var showNextPwd by remember { mutableStateOf(false) }
    var pwdError by remember { mutableStateOf<String?>(null) }

    // Full-screen Create Local User Editor (replaces cramped AlertDialog)
    if (showCreateUserScreen) {
        CreateLocalUserScreen(
            vm = vm,
            onBack = { showCreateUserScreen = false },
            onCreated = { showCreateUserScreen = false }
        )
        return
    }

    BackHandler(onBack = onBack)

    // Zero-permission Android Photo Picker for Mosque Profile Image
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = saveMosqueLogoFromUri(context, uri)
                if (savedPath != null) {
                    vm.updateMosqueLogoPath(savedPath)
                } else {
                    vm.postMessage(trStatic(lang, "ছবি সংরক্ষণ করা যায়নি", "Could not save selected photo"))
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = tr("সেটিংস ও ব্যবহারকারী", "Settings & Users", "الإعدادات والمستخدمون"),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("settings_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Appearance & Language
                item(key = "prefs_heading") {
                    SectionHeading(title = tr("ভাষা, অক্ষর ও থিম", "Language, Readability & Theme", "اللغة والمظهر"))
                }
                item(key = "prefs") {
                    SanctuaryCard {
                        Text(tr("অ্যাপের ভাষা", "App Language", "لغة التطبيق"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { l ->
                                FilterChip(
                                    selected = lang == l,
                                    onClick = { vm.setLanguage(l) },
                                    label = { Text(l.nativeLabel) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(tr("থিম", "Theme", "السمة"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to tr("সিস্টেম", "System", "النظام"),
                                ThemeMode.LIGHT to tr("আলো", "Light", "فاتح"),
                                ThemeMode.DARK to tr("অন্ধকার", "Dark", "داكن")
                            ).forEach { (m, lbl) ->
                                FilterChip(
                                    selected = prefs.themeMode == m,
                                    onClick = { vm.setThemeMode(m) },
                                    label = { Text(lbl) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("সহজ মোড", "Easy Mode", "الوضع السهل"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(tr("বড় অক্ষর ও আরামদায়ক লেআউট", "Larger text & relaxed spacing", "خط أكبر وتباعد مريح"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            }
                            Switch(checked = easyMode, onCheckedChange = { vm.setEasyMode(it) })
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("বাংলা সংখ্যা (০১২৩)", "Bangla Numerals (০১২৩)", "أرقام بنغالية"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(tr("টাকা ও তারিখে বাংলা অঙ্ক প্রদর্শন", "Display Bengali digits in amounts & dates", "عرض الأرقام البنغالية في المبالغ والتواريخ"), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            }
                            Switch(checked = useBn, onCheckedChange = { vm.setBanglaDigits(it) })
                        }
                    }
                }

                // Mosque Profile & Governance Policy (Read-then-Edit for Admin)
                if (isAdmin && mosque != null) {
                    val activeMosque = mosque!!
                    item(key = "mosque_heading") {
                        SectionHeading(
                            title = tr("মসজিদ প্রোফাইল ও অনুমোদন নীতি", "Mosque Profile & Policy", "ملف المسجد وسياسة الاعتماد"),
                            actionLabel = if (!editingMosqueProfile) tr("সম্পাদনা", "Edit", "تعديل") else tr("বাতিল", "Cancel", "إلغاء"),
                            onAction = { editingMosqueProfile = !editingMosqueProfile }
                        )
                    }
                    item(key = "mosque_policy") {
                        SanctuaryCard {
                            if (!editingMosqueProfile) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    MosqueLogoAvatar(
                                        logoPath = activeMosque.logoPath,
                                        contentDescription = tr("মসজিদের ছবি", "Mosque photo"),
                                        size = 56.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = localizedMosqueName(activeMosque, lang),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val loc = listOf(activeMosque.upazila, activeMosque.district).filter { it.isNotBlank() }.joinToString(", ")
                                        if (loc.isNotBlank()) {
                                            Text(loc, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                        }
                                        val policyText = if (activeMosque.makerCheckerEnabled) {
                                            "${tr("দ্বৈত অনুমোদন চালু", "Dual Approval ON", "الاعتماد المزدوج مفعل")} • ${MoneyMath.formatMoney(activeMosque.approvalThresholdMinor, activeMosque.currencyCode, lang, useBn)}"
                                        } else {
                                            tr("দ্বৈত অনুমোদন বন্ধ", "Dual Approval OFF", "الاعتماد المزدوج متوقف")
                                        }
                                        Text(policyText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(vertical = 10.dp))
                                val lockLabel = if (activeMosque.inactivityLockMinutes > 0) {
                                    tr("${MoneyMath.formatDigits(activeMosque.inactivityLockMinutes.toString(), lang, useBn)} মিনিট নিষ্ক্রিয় থাকলে স্বয়ংক্রিয় লক", "Auto-lock after ${activeMosque.inactivityLockMinutes} min inactivity")
                                } else {
                                    tr("স্বয়ংক্রিয় লক বন্ধ", "Auto-lock disabled")
                                }
                                Text(lockLabel, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MosqueLogoAvatar(
                                        logoPath = activeMosque.logoPath,
                                        contentDescription = tr("মসজিদের ছবি", "Mosque photo"),
                                        size = 64.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(tr("মসজিদের ছবি বাছুন", "Choose Mosque Photo", "اختر صورة المسجد"))
                                        }
                                        if (activeMosque.logoPath.isNotBlank()) {
                                            TextButton(
                                                onClick = { vm.updateMosqueLogoPath("") },
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) { Text(tr("ছবি সরান", "Remove Photo", "إزالة الصورة")) }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = editMosqueName,
                                    onValueChange = { editMosqueName = it },
                                    label = { Text(tr("মসজিদের নাম", "Mosque Name", "اسم المسجد")) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = editUpazila, onValueChange = { editUpazila = it }, label = { Text(tr("উপজেলা / থানা", "Upazila")) }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = editDistrict, onValueChange = { editDistrict = it }, label = { Text(tr("জেলা", "District")) }, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text(tr("যোগাযোগের ফোন", "Contact Phone")) }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = editEstYear, onValueChange = { editEstYear = it }, label = { Text(tr("স্থাপিত সাল", "Est. Year")) }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(tr("স্বয়ংক্রিয় লক সময়", "Auto-Lock Timeout", "مهلة القفل التلقائي"), style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2 to tr("২ মি.", "2m"), 5 to tr("৫ মি.", "5m"), 15 to tr("১৫ মি.", "15m"), 0 to tr("বন্ধ", "Off")).forEach { (mins, lbl) ->
                                        FilterChip(
                                            selected = editLockMinutes == mins,
                                            onClick = { editLockMinutes = mins },
                                            label = { Text(lbl) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("দ্বৈত অনুমোদন (Maker-Checker)", "Dual Approval Policy"), style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = editMakerChecker, onCheckedChange = { editMakerChecker = it })
                                }
                                if (editMakerChecker) {
                                    Spacer(Modifier.height(6.dp))
                                    AmountInputField(value = editThreshold, onValueChange = { editThreshold = it }, label = tr("অনুমোদন সীমা (টাকা)", "Approval Threshold"))
                                }
                                Spacer(Modifier.height(12.dp))
                                PrimaryActionButton(
                                    text = tr("প্রোফাইল সংরক্ষণ করুন", "Save Mosque Profile", "حفظ ملف المسجد"),
                                    onClick = {
                                        val thr = MoneyMath.parseToMinorOrNull(editThreshold, allowZero = true) ?: 5000_00L
                                        vm.updateMosqueSettings(
                                            nameBn = editMosqueName,
                                            nameEn = activeMosque.nameEn,
                                            district = editDistrict,
                                            upazila = editUpazila,
                                            address = activeMosque.address,
                                            regRef = activeMosque.registrationRef,
                                            makerChecker = editMakerChecker,
                                            thresholdMinor = thr,
                                            contactPhone = editPhone,
                                            establishedYear = editEstYear,
                                            inactivityLockMinutes = editLockMinutes
                                        )
                                        editingMosqueProfile = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Change Own Password (Available to every active user)
                item(key = "pwd_heading") {
                    SectionHeading(title = tr("নিরাপত্তা ও পাসওয়ার্ড", "Security & Password", "الأمان وكلمة المرور"))
                }
                item(key = "change_password") {
                    SanctuaryCard {
                        InlineErrorBanner(pwdError)
                        OutlinedTextField(
                            value = currentPwd,
                            onValueChange = { currentPwd = it; pwdError = null },
                            label = { Text(tr("বর্তমান পাসওয়ার্ড", "Current Password", "كلمة المرور الحالية")) },
                            visualTransformation = if (showCurrentPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showCurrentPwd = !showCurrentPwd }) {
                                    Icon(
                                        imageVector = if (showCurrentPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = tr("পাসওয়ার্ড দেখান/লুকান", "Toggle password visibility")
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = nextPwd,
                            onValueChange = { nextPwd = it; pwdError = null },
                            label = { Text(tr("নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", "New Password (min 6 chars)", "كلمة المرور الجديدة")) },
                            visualTransformation = if (showNextPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showNextPwd = !showNextPwd }) {
                                    Icon(
                                        imageVector = if (showNextPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = tr("পাসওয়ার্ড দেখান/লুকান", "Toggle password visibility")
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = confirmNextPwd,
                            onValueChange = { confirmNextPwd = it; pwdError = null },
                            label = { Text(tr("নতুন পাসওয়ার্ড নিশ্চিত করুন", "Confirm New Password", "تأكيد كلمة المرور الجديدة")) },
                            visualTransformation = if (showNextPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = confirmNextPwd.isNotEmpty() && confirmNextPwd != nextPwd,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            enabled = currentPwd.isNotBlank() && nextPwd.length >= 6 && nextPwd == confirmNextPwd,
                            onClick = {
                                vm.changePassword(currentPwd, nextPwd) { res ->
                                    when (res) {
                                        is DomainResult.Success -> {
                                            currentPwd = ""
                                            nextPwd = ""
                                            confirmNextPwd = ""
                                            pwdError = null
                                        }
                                        is DomainResult.Failure -> pwdError = res.message(lang)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(tr("পাসওয়ার্ড হালনাগাদ করুন", "Update Password", "تحديث كلمة المرور"))
                        }
                    }
                }

                // Opt-in Modules & Local Users (Admin only)
                if (isAdmin) {
                    item(key = "modules_heading") {
                        SectionHeading(
                            title = tr("সক্রিয় মডিউল", "Enabled Modules", "الوحدات المفعّلة"),
                            subtitle = tr("বন্ধ করলে মেনু লুকানো থাকবে, কোনো রেকর্ড মুছবে না", "Hides navigation only; never deletes data")
                        )
                    }
                    item(key = "modules_panel") {
                        SanctuaryGroupPanel {
                            ModuleKey.entries.forEachIndexed { idx, mod ->
                                if (idx > 0) {
                                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                                val on = modules[mod.code] ?: mod.defaultEnabled
                                val isCore = mod == ModuleKey.FINANCE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mod.label(lang), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        if (isCore) {
                                            Text(tr("মূল হিসাব মডিউল (সর্বদা চালু)", "Core finance module (always active)"), style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                                        }
                                    }
                                    Switch(
                                        checked = if (isCore) true else on,
                                        enabled = !isCore,
                                        onCheckedChange = { vm.toggleModule(mod, it) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "users_heading") {
                        SectionHeading(
                            title = tr("স্থানীয় ব্যবহারকারী ও রোল", "Local Users & Roles", "المستخدمون والأدوار"),
                            actionLabel = tr("+ নতুন ব্যবহারকারী", "+ Add User", "+ مستخدم"),
                            onAction = { showCreateUserScreen = true }
                        )
                    }
                    item(key = "users_panel") {
                        SanctuaryGroupPanel {
                            users.forEachIndexed { idx, u ->
                                if (idx > 0) {
                                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                                val role = RoleCode.fromCode(u.roleCode)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(role.label(lang), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = roleCapabilitySummary(role, lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.mutedText
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    if (u.id != session?.userId) {
                                        Switch(checked = u.active, onCheckedChange = { vm.setUserActive(u.id, it) })
                                    } else {
                                        StatusPill(tr("বর্তমান", "Active", "نشط"), StatusTone.SUCCESS)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CreateLocalUserScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(RoleCode.TREASURER) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasChanges = fullName.isNotBlank() || username.isNotBlank() || password.isNotBlank()
    fun handleBack() {
        if (hasChanges) showDiscardDialog = true else onBack()
    }

    BackHandler(onBack = ::handleBack)

    if (showDiscardDialog) {
        UnsavedChangesDialog(
            onStay = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                onBack()
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = tr("নতুন স্থানীয় ব্যবহারকারী", "Create Local User", "مستخدم محلي جديد"),
                onBack = ::handleBack
            )
        },
        bottomBar = {
            StickyBottomActionBar(
                primaryLabel = tr("ব্যবহারকারী তৈরি করুন", "Create User", "إنشاء المستخدم"),
                primaryIcon = Icons.Outlined.PersonAdd,
                primaryEnabled = fullName.isNotBlank() && username.length >= 3 && password.length >= 6,
                onPrimaryClick = {
                    vm.createUser(fullName, username, password, selectedRole, selectedRole.label(lang)) {
                        onCreated()
                    }
                }
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 640.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "credentials") {
                    SanctuaryCard {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(tr("পূর্ণ নাম *", "Full Name *", "الاسم الكامل *")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.filter { c -> !c.isWhitespace() } },
                            label = { Text(tr("ইউজারনেম (স্পেস ছাড়া) *", "Username *", "اسم المستخدم *")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(tr("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "Password (min 6 chars) *", "كلمة المرور (٦ أحرف+) *")) },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = tr("পাসওয়ার্ড দেখান/লুকান", "Toggle password visibility")
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item(key = "role_heading") {
                    SectionHeading(title = tr("দায়িত্ব / রোল নির্বাচন", "Select Role & Permissions", "اختر الدور والصلاحيات"))
                }
                item(key = "roles_panel") {
                    SanctuaryGroupPanel {
                        RoleCode.entries.forEachIndexed { idx, r ->
                            if (idx > 0) {
                                HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            SanctuaryListRow(
                                title = r.label(lang),
                                subtitle = roleCapabilitySummary(r, lang),
                                trailing = {
                                    RadioButton(
                                        selected = selectedRole == r,
                                        onClick = { selectedRole = r }
                                    )
                                },
                                showChevron = false,
                                onClick = { selectedRole = r }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current
    val events by vm.auditEvents.collectAsStateWithLifecycle()
    val totalCount by vm.auditTotalCount.collectAsStateWithLifecycle()

    var selectedEvent by remember { mutableStateOf<AuditEventEntity?>(null) }

    val dayFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.US) }

    val groupedEvents = remember(events) {
        events.groupBy { dayFormat.format(Date(it.createdAt)) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            MihrabSubTopBar(
                title = tr("অডিট ইতিহাস", "Audit Trail", "سجل التدقيق"),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("audit_log_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (events.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = tr("কোনো অডিট রেকর্ড নেই", "No audit events", "لا توجد سجلات تدقيق"),
                            subtitle = tr(
                                "সকল গুরুত্বপূর্ণ হিসাব ও প্রশাসনিক কার্যক্রম এখানে সংরক্ষিত হবে।",
                                "All financial and administrative events appear here.",
                                "تظهر هنا جميع العمليات المالية والإدارية."
                            )
                        )
                    }
                } else {
                    item(key = "audit_count") {
                        Text(
                            text = tr(
                                "দেখানো হচ্ছে ${MoneyMath.formatDigits(events.size.toString(), lang, useBn)} / মোট ${MoneyMath.formatDigits(totalCount.toString(), lang, useBn)} টি রেকর্ড",
                                "Showing ${events.size} of $totalCount records",
                                "عرض ${events.size} من $totalCount سجل"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = semantics.mutedText
                        )
                    }
                    groupedEvents.forEach { (dateHeader, dayEvents) ->
                        item(key = "date_$dateHeader") {
                            SectionHeading(title = dateHeader)
                        }
                        item(key = "group_$dateHeader") {
                            SanctuaryGroupPanel {
                                dayEvents.forEachIndexed { idx, ev ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = semantics.hairline,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    val timeStr = timeFormat.format(Date(ev.createdAt))
                                    SanctuaryListRow(
                                        title = auditActionLabel(ev.actionType, lang),
                                        subtitle = "${ev.summary}\n${ev.actorName} • $timeStr",
                                        leading = {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        onClick = { selectedEvent = ev }
                                    )
                                }
                            }
                        }
                    }
                    if (events.size < totalCount) {
                        item(key = "audit_more") {
                            OutlinedButton(
                                onClick = { vm.loadMoreAudit() },
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(tr("আরও অডিট রেকর্ড দেখুন", "Load More Audit Events", "تحميل المزيد"))
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedEvent?.let { ev ->
        val fullTs = remember(ev.createdAt) {
            SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.US).format(Date(ev.createdAt))
        }
        ModalBottomSheet(onDismissRequest = { selectedEvent = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = auditActionLabel(ev.actionType, lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = ev.summary,
                    style = MaterialTheme.typography.bodyLarge
                )
                SanctuaryGroupPanel {
                    AuditDetailRow(tr("সম্পাদনাকারী", "Actor", "المنفذ"), ev.actorName)
                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    AuditDetailRow(tr("সময়", "Timestamp", "الوقت"), fullTs)
                    HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    AuditDetailRow(tr("ধরন / কোড", "Event Code", "الرمز"), ev.actionType)
                    if (ev.entityType.isNotBlank()) {
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        AuditDetailRow(tr("সংশ্লিষ্ট রেকর্ড", "Entity", "السجل"), "${ev.entityType} (${ev.entityId.take(12)})")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AuditDetailRow(label: String, value: String) {
    val semantics = LocalMihrabSemantics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
