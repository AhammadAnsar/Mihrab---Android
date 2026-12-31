package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.backup.BackupPreview
import com.example.core.designsystem.*
import com.example.core.domain.DomainResult
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalEasyMode
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MoreDestination {
    COMMITTEE, STAFF_PAYROLL, WORSHIP, DISPLAY_BOARD, ASSETS_WAQF, WELFARE, BACKUP, SETTINGS_USERS, AUDIT_LOG
}

@Composable
fun MoreScreen(
    vm: MihrabViewModel,
    onNavigate: (MoreDestination) -> Unit,
    onExportMonthlyPdf: (File) -> Unit,
    onExportLedgerCsv: (File) -> Unit
) {
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current
    val session by vm.session.collectAsStateWithLifecycle()
    val modules by vm.enabledModules.collectAsStateWithLifecycle()
    val actor = session ?: return

    fun isEnabled(key: ModuleKey): Boolean = modules[key.code] ?: key.defaultEnabled

    CenteredResponsiveContainer(maxWidth = 760.dp) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("more_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(tr("আরও মডিউল ও সেটিংস", "More Modules & Settings", "المزيد والإعدادات"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text("${actor.displayName} • ${actor.role.label(lang)}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                    }
                    OutlinedButton(onClick = { vm.lockApp() }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("লক", "Lock"))
                    }
                }
            }

            // Group 1: Mosque Administration
            item(key = "grp_admin") { SectionHeading(title = tr("মসজিদ ব্যবস্থাপনা", "Mosque Administration")) }
            item(key = "admin_card") {
                SanctuaryCard(contentPadding = PaddingValues(0.dp)) {
                    if (isEnabled(ModuleKey.COMMITTEE) && actor.has(Permission.VIEW_COMMITTEE)) {
                        MoreRow(Icons.Outlined.Groups, tr("কমিটি ও মিটিং", "Committee & Meetings"), tr("মেয়াদ, পদবি ও সভার কার্যবিবরণী", "Terms, positions, and minutes")) {
                            onNavigate(MoreDestination.COMMITTEE)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (isEnabled(ModuleKey.STAFF_PAYROLL) && actor.has(Permission.VIEW_STAFF)) {
                        MoreRow(Icons.Outlined.Badge, tr("ইমাম, জনবল ও বেতন", "Staff & Payroll"), tr("ইমাম, মুয়াজ্জিন, খাদিম ও মাসিক বেতন শিট", "Roster, salary structure, atomic payroll")) {
                            onNavigate(MoreDestination.STAFF_PAYROLL)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (isEnabled(ModuleKey.ASSETS_WAQF) && actor.has(Permission.VIEW_ASSETS_WAQF)) {
                        MoreRow(Icons.Outlined.AccountBalance, tr("ওয়াকফ, সম্পদ ও লাইব্রেরি", "Waqf, Assets & Library"), tr("ওয়াকফ জমি, ইনভেন্টরি ও বইয়ের তালিকা", "Waqf property, assets, and books")) {
                            onNavigate(MoreDestination.ASSETS_WAQF)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (isEnabled(ModuleKey.WELFARE) && actor.has(Permission.VIEW_WELFARE)) {
                        MoreRow(Icons.Outlined.Handshake, tr("কল্যাণ, যাকাত ও ফিতরা", "Welfare & Zakat Cases"), tr("গোপনীয় কল্যাণ আবেদন ও অনুমোদিত বিতরণ", "Confidential assistance cases & disbursement")) {
                            onNavigate(MoreDestination.WELFARE)
                        }
                    }
                }
            }

            // Group 2: Worship & Display
            if (isEnabled(ModuleKey.WORSHIP) && actor.has(Permission.VIEW_WORSHIP)) {
                item(key = "grp_worship") { SectionHeading(title = tr("ইবাদত ও মসজিদ ডিসপ্লে", "Worship & Display")) }
                item(key = "worship_card") {
                    SanctuaryCard(contentPadding = PaddingValues(0.dp)) {
                        MoreRow(Icons.Outlined.Schedule, tr("নামাজের সময়সূচি ও নোটিশ", "Prayer Schedule & Notices"), tr("অনুমোদিত আজান, জামাত, জুমা ও জানাজা", "Approved timetable & community notices")) {
                            onNavigate(MoreDestination.WORSHIP)
                        }
                        if (isEnabled(ModuleKey.DISPLAY_BOARD)) {
                            HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                            MoreRow(Icons.Outlined.Tv, tr("মসজিদ ডিসপ্লে বোর্ড (TV মোড)", "Digital Mosque Display Board"), tr("অফলাইন ফুলস্ক্রিন সময়সূচি ও অনুমোদিত নোটিশ", "Read-only sanitized wall/TV board")) {
                                onNavigate(MoreDestination.DISPLAY_BOARD)
                            }
                        }
                    }
                }
            }

            // Group 3: Reports, Backup & Security
            item(key = "grp_data") { SectionHeading(title = tr("রিপোর্ট, ব্যাকআপ ও নিরাপত্তা", "Reports, Backup & Security")) }
            item(key = "data_card") {
                SanctuaryCard(contentPadding = PaddingValues(0.dp)) {
                    if (actor.has(Permission.EXPORT_REPORTS)) {
                        MoreRow(Icons.Outlined.PictureAsPdf, tr("মাসিক হিসাব PDF প্রিন্ট", "Export Monthly Statement PDF"), tr("A4 সাদা-কালো প্রিন্ট উপযোগী বাংলা প্রতিবেদন", "A4 B&W-friendly full SQL statement")) {
                            vm.generateMonthlyPdf(onExportMonthlyPdf)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                        MoreRow(Icons.Outlined.TableChart, tr("খতিয়ান CSV এক্সপোর্ট", "Export Ledger CSV"), tr("UTF-8 এক্সেল নিরাপদ সিএসভি ফাইল", "Formula-safe spreadsheet export")) {
                            vm.generateLedgerCsv(onExportLedgerCsv)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (actor.has(Permission.BACKUP_RESTORE)) {
                        MoreRow(Icons.Outlined.Backup, tr("এনক্রিপ্টেড ব্যাকআপ ও পুনরুদ্ধার", "Encrypted Backup & Restore"), tr(".mihrab-backup তৈরি, যাচাই ও পুনরুদ্ধার", "AES-256-GCM portable backup & verified restore")) {
                            onNavigate(MoreDestination.BACKUP)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (actor.has(Permission.VIEW_AUDIT_LOG)) {
                        MoreRow(Icons.Outlined.History, tr("অডিট লগ (কার্যক্রমের ইতিহাস)", "Audit History Log"), tr("সকল গুরুত্বপূর্ণ পরিবর্তন ও অনুমোদনের রেকর্ড", "Immutable log of financial and admin actions")) {
                            onNavigate(MoreDestination.AUDIT_LOG)
                        }
                        HorizontalDivider(color = semantics.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    MoreRow(Icons.Outlined.Settings, tr("ব্যবহারকারী, রোল ও সেটিংস", "Users, Roles & Preferences"), tr("ভাষা, সহজ মোড, থিম, মডিউল ও রোল ব্যবস্থাপনা", "Language, Easy Mode, theme, modules & local users")) {
                        onNavigate(MoreDestination.SETTINGS_USERS)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = semantics.mutedText)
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
    val semantics = LocalMihrabSemantics.current
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val mosque by vm.activeMosque.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var exportPassphrase by remember { mutableStateOf("") }
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }

    var restoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }
    var restorePreview by remember { mutableStateOf<BackupPreview?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                vm.markBackupExported(uri.lastPathSegment ?: "mihrab.mihrab-backup")
                pendingExportBytes = null
                exportPassphrase = ""
            } catch (e: Exception) {
                errorMsg = e.message ?: "ব্যাকআপ লেখা যায়নি"
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                restoreBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                restorePreview = null
                errorMsg = null
            } catch (e: Exception) {
                errorMsg = e.message ?: "ব্যাকআপ পড়া যায়নি"
            }
        }
    }

    fun formatTs(ms: Long): String {
        if (ms <= 0L) return trStatic(lang, "এখনো হয়নি", "Not yet")
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ms))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("ব্যাকআপ ও পুনরুদ্ধার", "Backup & Restore"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 640.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { InlineErrorBanner(errorMsg) }

                item(key = "status") {
                    SanctuaryCard {
                        Text(tr("ব্যাকআপ অবস্থা (পৃথক যাচাইকৃত)", "Backup Status (Distinct States)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("${tr("সর্বশেষ লোকাল সংরক্ষণ", "Last Local Commit")}: ${formatTs(prefs.lastLocalCommitMillis)}", style = MaterialTheme.typography.bodyMedium)
                        Text("${tr("সর্বশেষ এক্সপোর্টকৃত ব্যাকআপ", "Last Exported Copy")}: ${formatTs(prefs.lastExportedBackupMillis)}", style = MaterialTheme.typography.bodyMedium)
                        Text("${tr("সর্বশেষ যাচাইকৃত পুনরুদ্ধার", "Last Verified Restore")}: ${formatTs(prefs.lastVerifiedBackupMillis)}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("সতর্কতা: অ্যাপ আনইনস্টল বা ফোন হারিয়ে গেলে কেবল লোকাল ডাটা মুছে যাবে। নিয়মিত এনক্রিপ্টেড .mihrab-backup ফাইল আলাদা নিরাপদ স্থানে রাখুন।", "Warning: Uninstalling or losing this phone erases local records. Regularly export an encrypted .mihrab-backup file to external safe storage."),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.warning
                        )
                    }
                }

                item(key = "export") {
                    SanctuaryCard {
                        Text(tr("নতুন এনক্রিপ্টেড ব্যাকআপ তৈরি করুন", "Export Encrypted .mihrab-backup"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            tr("AES-256-GCM এনক্রিপশন ব্যবহার করে ফাইল সুরক্ষিত হবে। পাসফ্রেজটি নিরাপদে মনে রাখুন।", "Protected with AES-256-GCM & PBKDF2. Remember your recovery passphrase."),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = exportPassphrase,
                            onValueChange = { exportPassphrase = it; errorMsg = null },
                            label = { Text(tr("ব্যাকআপ পাসফ্রেজ (কমপক্ষে ৬ অক্ষর)", "Backup Passphrase (min 6 chars)")) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryActionButton(
                            text = tr("ব্যাকআপ ফাইল সংরক্ষণ করুন", "Create & Save Backup"),
                            icon = Icons.Outlined.SaveAlt,
                            loading = busy,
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

                item(key = "restore") {
                    SanctuaryCard {
                        Text(tr("ব্যাকআপ যাচাই ও পুনরুদ্ধার", "Verify & Restore Backup"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(tr(".mihrab-backup ফাইল বাছুন", "Choose .mihrab-backup File"))
                        }

                        if (restoreBytes != null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = restorePassphrase,
                                onValueChange = { restorePassphrase = it; errorMsg = null },
                                label = { Text(tr("পুনরুদ্ধারের পাসফ্রেজ", "Recovery Passphrase")) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            if (restorePreview == null) {
                                Button(
                                    onClick = {
                                        vm.inspectBackupBytes(restoreBytes!!, restorePassphrase) { res ->
                                            when (res) {
                                                is DomainResult.Success -> restorePreview = res.data
                                                is DomainResult.Failure -> errorMsg = res.message(lang)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text(tr("ফাইল যাচাই ও প্রিভিউ দেখুন", "Verify & Preview")) }
                            } else {
                                val p = restorePreview!!
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(p.mosqueNameBn, fontWeight = FontWeight.SemiBold)
                                        Text("লেনদেন: ${p.journalCount} • সদস্য: ${p.personCount} • তহবিল: ${p.fundCount}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        vm.restoreBackupBytes(restoreBytes!!, restorePassphrase, "restored.mihrab-backup") { res ->
                                            if (res is DomainResult.Failure) errorMsg = res.message(lang)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expense),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) { Text(tr("বর্তমান ডাটা প্রতিস্থাপন ও পুনরুদ্ধার করুন", "Replace & Restore Verified Backup")) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsAndUsersScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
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

    var showAddUser by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUsername by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf(RoleCode.TREASURER) }

    var editMosqueName by remember(mosque?.id) { mutableStateOf(mosque?.nameBn ?: "") }
    var editDistrict by remember(mosque?.id) { mutableStateOf(mosque?.district ?: "") }
    var editMakerChecker by remember(mosque?.id) { mutableStateOf(mosque?.makerCheckerEnabled ?: false) }
    var editThreshold by remember(mosque?.id) { mutableStateOf(((mosque?.approvalThresholdMinor ?: 5000_00L) / 100L).toString()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("সেটিংস ও ব্যবহারকারী", "Settings & Users"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Appearance & Language
                item(key = "prefs") {
                    SanctuaryCard {
                        Text(tr("ভাষা, অক্ষর ও থিম", "Language, Readability & Theme"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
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
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(ThemeMode.SYSTEM to tr("সিস্টেম", "System"), ThemeMode.LIGHT to tr("আলো", "Light"), ThemeMode.DARK to tr("অন্ধকার", "Dark")).forEach { (m, lbl) ->
                                FilterChip(
                                    selected = prefs.themeMode == m,
                                    onClick = { vm.setThemeMode(m) },
                                    label = { Text(lbl) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("সহজ মোড (বড় ফন্ট ও ফাঁকা লেআউট)", "Easy Mode (Larger Type)"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = easyMode, onCheckedChange = { vm.setEasyMode(it) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("বাংলা সংখ্যা (০১২৩)", "Bangla Numerals (০১২৩)"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = useBn, onCheckedChange = { vm.setBanglaDigits(it) })
                        }
                    }
                }

                // Mosque Profile & Governance Policy
                if (isAdmin && mosque != null) {
                    item(key = "mosque_policy") {
                        SanctuaryCard {
                            Text(tr("মসজিদ প্রোফাইল ও অনুমোদন নীতি", "Mosque Profile & Approval Policy"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(value = editMosqueName, onValueChange = { editMosqueName = it }, label = { Text(tr("মসজিদের নাম", "Mosque Name")) }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = editDistrict, onValueChange = { editDistrict = it }, label = { Text(tr("জেলা", "District")) }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("দ্বৈত অনুমোদন (Maker-Checker)", "Dual Approval Policy"), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = editMakerChecker, onCheckedChange = { editMakerChecker = it })
                            }
                            if (editMakerChecker) {
                                AmountInputField(value = editThreshold, onValueChange = { editThreshold = it }, label = tr("অনুমোদন সীমা (টাকা)", "Approval Threshold"))
                            }
                            Spacer(Modifier.height(10.dp))
                            PrimaryActionButton(
                                text = tr("প্রোফাইল সংরক্ষণ করুন", "Save Mosque Profile"),
                                onClick = {
                                    val thr = MoneyMath.parseToMinorOrNull(editThreshold, allowZero = true) ?: 5000_00L
                                    vm.updateMosqueSettings(editMosqueName, mosque!!.nameEn, editDistrict, mosque!!.upazila, mosque!!.address, mosque!!.registrationRef, editMakerChecker, thr)
                                }
                            )
                        }
                    }

                    // Opt-in Modules (Simple Mosque Mode vs Full Suite)
                    item(key = "modules") {
                        SanctuaryCard {
                            Text(tr("সক্রিয় মডিউল (মসজিদের প্রয়োজন অনুযায়ী)", "Enabled Modules"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            ModuleKey.entries.forEach { mod ->
                                val on = modules[mod.code] ?: mod.defaultEnabled
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(mod.label(lang), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Switch(checked = on, onCheckedChange = { vm.toggleModule(mod, it) })
                                }
                            }
                        }
                    }

                    // Local Users & RBAC Roles
                    item(key = "users") {
                        SanctuaryCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("স্থানীয় ব্যবহারকারী ও রোল", "Local Users & Roles"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                FilledTonalButton(onClick = { showAddUser = true }) { Text(tr("+ ব্যবহারকারী", "+ User")) }
                            }
                            Spacer(Modifier.height(8.dp))
                            users.forEach { u ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                        Text(RoleCode.fromCode(u.roleCode).label(lang), style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                    if (u.id != session?.userId) {
                                        Switch(checked = u.active, onCheckedChange = { vm.setUserActive(u.id, it) })
                                    } else {
                                        StatusPill(tr("বর্তমান", "Active"), semantics.incomeContainer, semantics.income)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddUser) {
        AlertDialog(
            onDismissRequest = { showAddUser = false },
            title = { Text(tr("নতুন স্থানীয় ব্যবহারকারী", "Create Local User")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text(tr("পূর্ণ নাম *", "Full Name *")) }, singleLine = true)
                    OutlinedTextField(value = newUsername, onValueChange = { newUsername = it.filter { c -> !c.isWhitespace() } }, label = { Text(tr("ইউজারনেম *", "Username *")) }, singleLine = true)
                    OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, label = { Text(tr("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "Password *")) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    Text(tr("রোল / দায়িত্ব:", "Role:"), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoleCode.entries.forEach { r ->
                            FilterChip(selected = newRole == r, onClick = { newRole = r }, label = { Text(r.label(lang)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createUser(newName, newUsername, newPassword, newRole, newRole.label(lang)) {
                        showAddUser = false; newName = ""; newUsername = ""; newPassword = ""
                    }
                }) { Text(tr("তৈরি করুন", "Create")) }
            },
            dismissButton = { TextButton(onClick = { showAddUser = false }) { Text(tr("বাতিল", "Cancel")) } }
        )
    }
}

@Composable
fun AuditLogScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantics = LocalMihrabSemantics.current
    val events by vm.auditEvents.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MihrabSubTopBar(title = tr("অডিট ইতিহাস", "Audit Trail"), onBack = onBack) }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (events.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = tr("কোনো অডিট রেকর্ড নেই", "No audit events"),
                            subtitle = tr("সকল গুরুত্বপূর্ণ হিসাব ও প্রশাসনিক কার্যক্রম এখানে সংরক্ষিত হবে।", "All financial and administrative events appear here.")
                        )
                    }
                } else {
                    items(events, key = { it.id }) { ev ->
                        val ts = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(Date(ev.createdAt))
                        SanctuaryCard(contentPadding = PaddingValues(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.actionType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(ts, style = MaterialTheme.typography.labelSmall, color = semantics.mutedText)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(ev.summary, style = MaterialTheme.typography.bodyMedium)
                            Text("${tr("সম্পাদনাকারী", "By")}: ${ev.actorName}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                        }
                    }
                }
            }
        }
    }
}
