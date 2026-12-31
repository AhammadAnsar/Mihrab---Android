package com.example.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.backup.BackupPreview
import com.example.core.database.LockUserItem
import com.example.core.database.MosqueEntity
import com.example.core.designsystem.*
import com.example.core.domain.DomainResult
import com.example.core.domain.NewMosqueSetupCommand
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalEasyMode
import com.example.ui.theme.LocalMihrabSemantics

/**
 * First-run compact 5-step setup flow:
 * 1. Language & Easy Mode
 * 2. Create New Mosque vs Restore Encrypted Backup
 * 3. Mosque Profile & Bangladesh Governance Profile Type
 * 4. Local Admin Credential & Approval Policy (Solo vs Maker-Checker)
 * 5. Reference Accounts/Funds Review & Optional Balanced Opening Balances
 */
@Composable
fun FirstRunSetupScreen(
    vm: MihrabViewModel,
    busy: Boolean
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val easyMode = LocalEasyMode.current
    val semantics = LocalMihrabSemantics.current

    var step by rememberSaveable { mutableIntStateOf(1) }
    var nameBn by rememberSaveable { mutableStateOf("") }
    var nameEn by rememberSaveable { mutableStateOf("") }
    var profileTypeCode by rememberSaveable { mutableStateOf(MosqueProfileType.LOCAL_COMMUNITY.code) }
    var district by rememberSaveable { mutableStateOf("") }
    var upazila by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var ownerName by rememberSaveable { mutableStateOf("") }
    var ownerUsername by rememberSaveable { mutableStateOf("admin") }
    var ownerPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var makerChecker by rememberSaveable { mutableStateOf(false) }
    var thresholdText by rememberSaveable { mutableStateOf("5000") }
    var openingCashText by rememberSaveable { mutableStateOf("") }
    var openingBankText by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Restore from backup state
    var restoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }
    var restorePreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.readBackupUriSafely(context.contentResolver, uri) { res ->
                when (res) {
                    is DomainResult.Success -> {
                        restoreBytes = res.data
                        restorePreview = null
                        restorePassphrase = ""
                        errorMsg = null
                        showRestoreDialog = true
                    }
                    is DomainResult.Failure -> errorMsg = res.message(lang)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 600.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MihrabArchMark(modifier = Modifier.size(38.dp))
                    Column {
                        Text(
                            text = tr("মিহরাব", "Mihrab", "محراب"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr(
                                "অফলাইন মসজিদ ব্যবস্থাপনা ও হিসাব",
                                "Offline Mosque Management & Ledger",
                                "إدارة المسجد والحسابات دون اتصال"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.mutedText
                        )
                    }
                }

                // Step Indicator
                LinearProgressIndicator(
                    progress = { step / 5f },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = tr("ধাপ ${MoneyMath.toBanglaDigits(step.toString())} / ৫", "Step $step of 5", "الخطوة $step من 5"),
                    style = MaterialTheme.typography.labelMedium,
                    color = semantics.mutedText
                )

                InlineErrorBanner(errorMsg)

                when (step) {
                    1 -> {
                        SanctuaryCard {
                            Text(
                                text = tr("ভাষা ও পড়ার সুবিধা নির্বাচন করুন", "Choose Language & Readability", "اختر اللغة وسهولة القراءة"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(12.dp))
                            AppLanguage.entries.forEach { option ->
                                val selected = lang == option
                                Surface(
                                    onClick = { vm.setLanguage(option) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("lang_option_${option.code}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(option.nativeLabel, style = MaterialTheme.typography.titleMedium)
                                        if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = semantics.hairline)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("সহজ মোড (বড় অক্ষর)", "Easy Mode (Larger Text)", "الوضع السهل"), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        tr("বয়স্ক ব্যবস্থাপকদের পড়ার সুবিধার জন্য বড় ফন্ট ও ফাঁকা জায়গা", "Larger type and spacing, same full security & data", "خط أكبر ومسافات أوضح"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                Switch(
                                    checked = easyMode,
                                    onCheckedChange = { vm.setEasyMode(it) },
                                    modifier = Modifier.testTag("setup_easy_mode_switch")
                                )
                            }
                        }
                        PrimaryActionButton(
                            text = tr("পরবর্তী", "Continue", "متابعة"),
                            onClick = { errorMsg = null; step = 2 },
                            testTag = "setup_next_step1"
                        )
                    }

                    2 -> {
                        SanctuaryCard {
                            Text(
                                text = tr("কীভাবে শুরু করবেন?", "How would you like to start?", "كيف تريد البدء؟"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr(
                                    "সকল হিসাব, চাঁদা ও তথ্য সম্পূর্ণ অফলাইনে আপনার ফোনেই সংরক্ষিত থাকবে। কোনো অ্যাকাউন্ট বা ইন্টারনেটের প্রয়োজন নেই।",
                                    "All accounts, contributions, and records stay offline on your device. No cloud signup or internet required.",
                                    "تُحفظ جميع الحسابات والسجلات محلياً على جهازك دون الحاجة للإنترنت."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantics.mutedText
                            )
                            Spacer(Modifier.height(16.dp))
                            PrimaryActionButton(
                                text = tr("নতুন মসজিদ তৈরি করুন", "Create New Mosque", "إنشاء مسجد جديد"),
                                icon = Icons.Outlined.AddBusiness,
                                onClick = { errorMsg = null; step = 3 },
                                testTag = "setup_create_new_mosque"
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("setup_restore_backup")
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(tr("ব্যাকআপ থেকে ফিরিয়ে আনুন (.mihrab-backup)", "Restore from Encrypted Backup", "استعادة من نسخة احتياطية"))
                            }
                        }
                        TextButton(onClick = { step = 1 }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text(tr("পেছনে যান", "Back", "رجوع"))
                        }
                    }

                    3 -> {
                        SanctuaryCard {
                            Text(
                                text = tr("মসজিদের পরিচিতি", "Mosque Profile", "بيانات المسجد"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = nameBn,
                                onValueChange = { nameBn = it; errorMsg = null },
                                label = { Text(tr("মসজিদের নাম (বাংলায়) *", "Mosque Name *", "اسم المسجد *")) },
                                placeholder = { Text(tr("যেমন: বাইতুল আমান জামে মসজিদ", "e.g. Baitul Aman Jame Mosque")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_mosque_name_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = nameEn,
                                onValueChange = { nameEn = it },
                                label = { Text(tr("মসজিদের নাম (ইংরেজিতে - ঐচ্ছিক)", "English Name (Optional)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = tr("মসজিদ ব্যবস্থাপনার ধরন (নীতিমালা প্রোফাইল)", "Mosque Management Profile", "نوع إدارة المسجد"),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            MosqueProfileType.entries.forEach { pType ->
                                val selected = profileTypeCode == pType.code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { profileTypeCode = pType.code }
                                    )
                                    Text(
                                        text = pType.label(lang),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = { district = it },
                                    label = { Text(tr("জেলা", "District")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = upazila,
                                    onValueChange = { upazila = it },
                                    label = { Text(tr("উপজেলা / থানা", "Upazila")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(tr("ঠিকানা (ঐচ্ছিক)", "Address (Optional)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr("সময় অঞ্চল: Asia/Dhaka • মুদ্রা: BDT (৳)", "Timezone: Asia/Dhaka • Currency: BDT (৳)"),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = { step = 2 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) { Text(tr("পেছনে", "Back")) }
                            PrimaryActionButton(
                                text = tr("পরবর্তী", "Continue"),
                                onClick = {
                                    if (nameBn.trim().length < 2) {
                                        errorMsg = trStatic(lang, "মসজিদের নাম লিখুন", "Please enter mosque name")
                                    } else {
                                        errorMsg = null; step = 4
                                    }
                                },
                                testTag = "setup_next_step3",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    4 -> {
                        SanctuaryCard {
                            Text(
                                text = tr("নিরাপত্তা ও স্থানীয় অ্যাডমিন", "Security & Local Admin", "الأمان والمسؤول المحلي"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(
                                    "প্রতিবার অ্যাপ খোলার সময় পাসওয়ার্ড দিয়ে প্রবেশ করতে হবে। পরে কোষাধ্যক্ষ, ইমাম ও কমিটির জন্য আলাদা অ্যাকাউন্ট যোগ করা যাবে।",
                                    "Password unlock protects mosque records on shared phones. You can add Treasurer, Imam, and Committee users later."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it; errorMsg = null },
                                label = { Text(tr("ব্যবস্থাপকের নাম *", "Admin Full Name *")) },
                                placeholder = { Text(tr("যেমন: আলহাজ্ব আবদুর রহমান", "e.g. Abdur Rahman")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_owner_name_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = ownerUsername,
                                onValueChange = { ownerUsername = it.filter { c -> !c.isWhitespace() }; errorMsg = null },
                                label = { Text(tr("ইউজারনেম *", "Username *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_username_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = ownerPassword,
                                onValueChange = { ownerPassword = it; errorMsg = null },
                                label = { Text(tr("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "Password (min 6 chars) *")) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle password visibility")
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_password_input")
                            )
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = semantics.hairline)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr("দ্বৈত অনুমোদন (Maker-Checker)", "Dual Approval Policy"), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        tr("বড় ব্যয়ের ক্ষেত্রে অন্য দায়িত্বশীলের অনুমোদন লাগবে", "Require a second approver for expenses above threshold"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                Switch(checked = makerChecker, onCheckedChange = { makerChecker = it })
                            }
                            if (makerChecker) {
                                Spacer(Modifier.height(8.dp))
                                AmountInputField(
                                    value = thresholdText,
                                    onValueChange = { thresholdText = it },
                                    label = tr("অনুমোদন সীমা (টাকা)", "Approval Threshold (BDT)")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = { step = 3 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) { Text(tr("পেছনে", "Back")) }
                            PrimaryActionButton(
                                text = tr("পরবর্তী", "Continue"),
                                onClick = {
                                    when {
                                        ownerName.trim().length < 2 -> errorMsg = trStatic(lang, "ব্যবস্থাপকের নাম দিন", "Enter admin name")
                                        ownerUsername.trim().length < 3 -> errorMsg = trStatic(lang, "ইউজারনেম কমপক্ষে ৩ অক্ষরের হতে হবে", "Username min 3 chars")
                                        ownerPassword.length < 6 -> errorMsg = trStatic(lang, "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে", "Password min 6 chars")
                                        else -> { errorMsg = null; step = 5 }
                                    }
                                },
                                testTag = "setup_next_step4",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    5 -> {
                        SanctuaryCard {
                            Text(
                                text = tr("হিসাব ও প্রারম্ভিক জের", "Opening Accounts & Balances", "الحسابات والأرصدة الافتتاحية"),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr(
                                    "সাধারণ তহবিল, যাকাত, নির্মাণ ও মক্তব তহবিল এবং আদর্শ হিসাব তালিকা প্রস্তুত হবে। বর্তমান হাতে নগদ বা ব্যাংক জের থাকলে নিচে লিখুন (খালি রাখলে শূন্য থেকে শুরু হবে — কোনো অনুমান করা হবে না)।",
                                    "Reference funds (General, Zakat, Construction, Maktab) and Chart of Accounts will be initialized. Enter actual current cash/bank balances if any, or leave blank to start at zero."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                            Spacer(Modifier.height(14.dp))
                            AmountInputField(
                                value = openingCashText,
                                onValueChange = { openingCashText = it; errorMsg = null },
                                label = tr("বর্তমান হাতে নগদ (ঐচ্ছিক)", "Opening Cash in Hand (Optional)"),
                                modifier = Modifier.testTag("setup_opening_cash_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            AmountInputField(
                                value = openingBankText,
                                onValueChange = { openingBankText = it; errorMsg = null },
                                label = tr("বর্তমান ব্যাংক জের (ঐচ্ছিক)", "Opening Bank Balance (Optional)"),
                                modifier = Modifier.testTag("setup_opening_bank_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr(
                                    "বিঃদ্রঃ প্রারম্ভিক জের 'আয়' হিসেবে গণ্য হয় না; এটি সুষম প্রারম্ভিক মূলধন এন্ট্রি হিসেবে সংরক্ষিত হয়।",
                                    "Note: Opening balances are posted as balanced Opening Equity, never inflated as revenue."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = { step = 4 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) { Text(tr("পেছনে", "Back")) }
                            PrimaryActionButton(
                                text = tr("মসজিদ শুরু করুন", "Launch Mosque", "ابدأ الآن"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                onClick = {
                                    val cashMinor = if (openingCashText.isBlank()) 0L else MoneyMath.parseToMinorOrNull(openingCashText, allowZero = true)
                                    val bankMinor = if (openingBankText.isBlank()) 0L else MoneyMath.parseToMinorOrNull(openingBankText, allowZero = true)
                                    val threshMinor = MoneyMath.parseToMinorOrNull(thresholdText, allowZero = true) ?: 5000_00L
                                    if (cashMinor == null || bankMinor == null) {
                                        errorMsg = trStatic(lang, "সঠিক প্রারম্ভিক টাকার অঙ্ক লিখুন", "Enter valid opening amounts")
                                    } else {
                                        vm.setupNewMosque(
                                            NewMosqueSetupCommand(
                                                nameBn = nameBn,
                                                nameEn = nameEn,
                                                profileType = MosqueProfileType.fromCode(profileTypeCode),
                                                district = district,
                                                upazila = upazila,
                                                address = address,
                                                makerCheckerEnabled = makerChecker,
                                                approvalThresholdMinor = threshMinor,
                                                ownerDisplayName = ownerName,
                                                ownerUsername = ownerUsername,
                                                ownerPassword = ownerPassword,
                                                openingCashMinor = cashMinor,
                                                openingBankMinor = bankMinor
                                            )
                                        ) { res ->
                                            if (res is DomainResult.Failure) {
                                                errorMsg = res.message(lang)
                                            }
                                        }
                                    }
                                },
                                testTag = "setup_finish_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRestoreDialog && restoreBytes != null) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text(tr("ব্যাকআপ যাচাই ও পুনরুদ্ধার", "Verify & Restore Backup")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = restorePassphrase,
                        onValueChange = { restorePassphrase = it },
                        label = { Text(tr("ব্যাকআপ পাসফ্রেজ", "Backup Passphrase")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (restorePreview != null) {
                        val p = restorePreview!!
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.mosqueNameBn, fontWeight = FontWeight.SemiBold)
                                Text(tr("লেনদেন: ${p.journalCount} • সদস্য: ${p.personCount} • তহবিল: ${p.fundCount}", "Journals: ${p.journalCount} • People: ${p.personCount} • Funds: ${p.fundCount}"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (restorePreview == null) {
                    Button(onClick = {
                        vm.inspectBackupBytes(restoreBytes!!, restorePassphrase) { res ->
                            when (res) {
                                is DomainResult.Success -> restorePreview = res.data
                                is DomainResult.Failure -> errorMsg = res.message(lang)
                            }
                        }
                    }) { Text(tr("যাচাই করুন", "Verify")) }
                } else {
                    Button(onClick = {
                        vm.restoreBackupBytes(restoreBytes!!, restorePassphrase, "imported.mihrab-backup") { res ->
                            if (res is DomainResult.Success) {
                                showRestoreDialog = false
                            } else if (res is DomainResult.Failure) {
                                errorMsg = res.message(lang)
                            }
                        }
                    }) { Text(tr("পুনরুদ্ধার করুন", "Restore")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text(tr("বাতিল", "Cancel")) }
            }
        )
    }
}

/**
 * Mandatory local credential lock screen. Never silently unlocks or reveals private financial data before unlock.
 */
@Composable
fun LockScreen(
    mosque: MosqueEntity,
    activeUsers: List<LockUserItem>,
    vm: MihrabViewModel,
    busy: Boolean
) {
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current

    var selectedUsername by rememberSaveable(activeUsers) {
        mutableStateOf(activeUsers.firstOrNull()?.username ?: "")
    }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 480.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MihrabArchMark(modifier = Modifier.size(54.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (lang == AppLanguage.ENGLISH) mosque.nameEn else mosque.nameBn,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                OfflineStatusPill()
                Spacer(Modifier.height(24.dp))

                SanctuaryCard {
                    Text(
                        text = tr("প্রবেশ করুন", "Unlock Mihrab", "تسجيل الدخول"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "আপনার দায়িত্ব অনুযায়ী পরিচয় নির্বাচন করে পাসওয়ার্ড দিন",
                            "Select your local account and enter your password"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    Spacer(Modifier.height(14.dp))

                    if (activeUsers.size > 1) {
                        Text(tr("ব্যবহারকারী নির্বাচন করুন", "Switch User"), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        activeUsers.forEach { u ->
                            val selected = selectedUsername == u.username
                            Surface(
                                onClick = { selectedUsername = u.username; errorMsg = null },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("${RoleCode.fromCode(u.roleCode).label(lang)} • @${u.username}", style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                    if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    } else {
                        OutlinedTextField(
                            value = selectedUsername,
                            onValueChange = { selectedUsername = it; errorMsg = null },
                            label = { Text(tr("ইউজারনেম", "Username")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("lock_username_input")
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text(tr("পাসওয়ার্ড", "Password")) },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle visibility")
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("lock_password_input")
                    )

                    Spacer(Modifier.height(12.dp))
                    InlineErrorBanner(errorMsg)
                    if (errorMsg != null) Spacer(Modifier.height(10.dp))

                    PrimaryActionButton(
                        text = tr("আনলক করুন", "Unlock", "فتح"),
                        icon = Icons.Outlined.LockOpen,
                        loading = busy,
                        onClick = {
                            vm.login(mosque.id, selectedUsername, password) { res ->
                                if (res is DomainResult.Failure) {
                                    errorMsg = res.message(lang)
                                } else {
                                    password = ""
                                }
                            }
                        },
                        testTag = "lock_unlock_button"
                    )
                }
            }
        }
    }
}
