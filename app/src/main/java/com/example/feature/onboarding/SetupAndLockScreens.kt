package com.example.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.LocalEasyMode
import com.example.ui.theme.LocalMihrabSemantics

/**
 * Sanctuary 3.0 calm 5-step first-run onboarding with sticky bottom navigation above IME
 * and explicit summary verification before creating the mosque ledger.
 */
@Composable
fun FirstRunSetupScreen(
    vm: MihrabViewModel,
    busy: Boolean
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val bnDigits = LocalUseBanglaDigits.current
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
    var showRestorePass by remember { mutableStateOf(false) }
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

    fun launchMosqueSetup() {
        val cashMinor = if (openingCashText.isBlank()) 0L else MoneyMath.parseToMinorOrNull(openingCashText, allowZero = true)
        val bankMinor = if (openingBankText.isBlank()) 0L else MoneyMath.parseToMinorOrNull(openingBankText, allowZero = true)
        val threshMinor = MoneyMath.parseToMinorOrNull(thresholdText, allowZero = true) ?: 5000_00L
        if (cashMinor == null || bankMinor == null) {
            errorMsg = trStatic(lang, "সঠিক প্রারম্ভিক টাকার অঙ্ক লিখুন", "Enter valid opening amounts", "أدخل مبالغ افتتاحية صحيحة")
            return
        }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (step != 2) {
                StickyBottomActionBar {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 1) {
                            OutlinedButton(
                                onClick = { errorMsg = null; step -= 1 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp)
                            ) {
                                Text(tr("পেছনে", "Back", "رجوع"))
                            }
                        }
                        when (step) {
                            1 -> PrimaryActionButton(
                                text = tr("পরবর্তী", "Continue", "متابعة"),
                                onClick = { errorMsg = null; step = 2 },
                                testTag = "setup_next_step1",
                                modifier = Modifier.weight(1f)
                            )
                            3 -> PrimaryActionButton(
                                text = tr("পরবর্তী", "Continue", "متابعة"),
                                onClick = {
                                    if (nameBn.trim().length < 2) {
                                        errorMsg = trStatic(lang, "মসজিদের নাম লিখুন", "Please enter mosque name", "أدخل اسم المسجد")
                                    } else {
                                        errorMsg = null; step = 4
                                    }
                                },
                                testTag = "setup_next_step3",
                                modifier = Modifier.weight(1f)
                            )
                            4 -> PrimaryActionButton(
                                text = tr("পরবর্তী", "Continue", "متابعة"),
                                onClick = {
                                    when {
                                        ownerName.trim().length < 2 -> errorMsg = trStatic(lang, "ব্যবস্থাপকের নাম দিন", "Enter admin name", "أدخل اسم المسؤول")
                                        ownerUsername.trim().length < 3 -> errorMsg = trStatic(lang, "ইউজারনেম কমপক্ষে ৩ অক্ষরের হতে হবে", "Username min 3 chars", "اسم المستخدم 3 أحرف على الأقل")
                                        ownerPassword.length < 6 -> errorMsg = trStatic(lang, "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে", "Password min 6 chars", "كلمة المرور 6 أحرف على الأقل")
                                        else -> { errorMsg = null; step = 5 }
                                    }
                                },
                                testTag = "setup_next_step4",
                                modifier = Modifier.weight(1f)
                            )
                            5 -> PrimaryActionButton(
                                text = tr("মসজিদ শুরু করুন", "Launch Mosque", "ابدأ المسجد"),
                                loading = busy,
                                icon = Icons.Outlined.Check,
                                onClick = ::launchMosqueSetup,
                                testTag = "setup_finish_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(
            maxWidth = 560.dp,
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MihrabArchMark(modifier = Modifier.size(36.dp))
                        Column {
                            Text(
                                text = tr("মিহরাব", "Mihrab", "محراب"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tr(
                                    "মসজিদ ব্যবস্থাপনা ও হিসাব",
                                    "Mosque Management & Ledger",
                                    "إدارة المسجد والحسابات"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }
                    StatusPill(
                        text = tr(
                            "ধাপ ${MoneyMath.formatDigits(step.toString(), lang, bnDigits)}/${MoneyMath.formatDigits("5", lang, bnDigits)}",
                            "Step $step/5",
                            "$step/5"
                        ),
                        tone = StatusTone.NEUTRAL
                    )
                }

                LinearProgressIndicator(
                    progress = { step / 5f },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    color = MaterialTheme.colorScheme.primary
                )

                InlineErrorBanner(errorMsg)

                when (step) {
                    1 -> {
                        Text(
                            text = tr("ভাষা ও পড়ার সুবিধা নির্বাচন করুন", "Language & Readability", "اللغة وسهولة القراءة"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        SanctuaryGroupPanel {
                            AppLanguage.entries.forEachIndexed { idx, option ->
                                val selected = lang == option
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 56.dp)
                                        .clickable { vm.setLanguage(option) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("lang_option_${option.code}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option.nativeLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    RadioButton(
                                        selected = selected,
                                        onClick = { vm.setLanguage(option) }
                                    )
                                }
                                if (idx < AppLanguage.entries.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }

                        SanctuaryGroupPanel {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 64.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = tr("সহজ মোড (বড় অক্ষর)", "Easy Mode (Larger Text)", "الوضع السهل"),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tr(
                                            "বয়স্ক ব্যবস্থাপকদের জন্য বড় অক্ষর ও স্পষ্ট ব্যবধান",
                                            "Larger readable text with identical features & security",
                                            "خط أكبر ومسافات أوضح بنفس الأمان"
                                        ),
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
                    }

                    2 -> {
                        Text(
                            text = tr("কীভাবে শুরু করবেন?", "How would you like to start?", "كيف تريد البدء؟"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = tr(
                                "সকল হিসাব, চাঁদা ও তথ্য সম্পূর্ণ অফলাইনে আপনার ডিভাইসেই সংরক্ষিত থাকে।",
                                "All ledger records, contributions, and schedules stay locally on this device.",
                                "تُحفظ جميع الحسابات والسجلات محلياً على جهازك."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantics.mutedText
                        )

                        SanctuaryCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PrimaryActionButton(
                                    text = tr("নতুন মসজিদ তৈরি করুন", "Create New Mosque", "إنشاء مسجد جديد"),
                                    icon = Icons.Outlined.AddBusiness,
                                    onClick = { errorMsg = null; step = 3 },
                                    testTag = "setup_create_new_mosque"
                                )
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
                                    Text(tr("ব্যাকআপ থেকে ফিরিয়ে আনুন", "Restore Encrypted Backup", "استعادة نسخة احتياطية"))
                                }
                            }
                        }

                        TextButton(
                            onClick = { step = 1 },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(tr("পেছনে যান", "Back", "رجوع"))
                        }
                    }

                    3 -> {
                        Text(
                            text = tr("মসজিদের পরিচিতি", "Mosque Profile", "بيانات المسجد"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        SanctuaryCard {
                            OutlinedTextField(
                                value = nameBn,
                                onValueChange = { nameBn = it; errorMsg = null },
                                label = { Text(tr("মসজিদের নাম (বাংলায়) *", "Mosque Name *", "اسم المسجد *")) },
                                placeholder = { Text(tr("যেমন: বাইতুল আমান জামে মসজিদ", "e.g. Baitul Aman Jame Mosque", "مثال: مسجد بيت الأمان")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_mosque_name_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = nameEn,
                                onValueChange = { nameEn = it },
                                label = { Text(tr("ইংরেজি নাম (ঐচ্ছিক)", "English Name (Optional)", "الاسم بالإنجليزية (اختياري)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = tr("ব্যবস্থাপনা প্রোফাইল", "Governance Profile", "نوع الإدارة"),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(6.dp))
                            MosqueProfileType.entries.forEach { pType ->
                                val selected = profileTypeCode == pType.code
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { profileTypeCode = pType.code },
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
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = { district = it },
                                    label = { Text(tr("জেলা", "District", "المنطقة")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = upazila,
                                    onValueChange = { upazila = it },
                                    label = { Text(tr("উপজেলা / থানা", "Upazila", "الناحية")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(tr("ঠিকানা (ঐচ্ছিক)", "Address (Optional)", "العنوان (اختياري)")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr("সময় অঞ্চল: Asia/Dhaka • মুদ্রা: BDT (৳)", "Timezone: Asia/Dhaka • Currency: BDT (৳)", "المنطقة الزمنية: Asia/Dhaka • العملة: BDT"),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }

                    4 -> {
                        Text(
                            text = tr("নিরাপত্তা ও স্থানীয় অ্যাডমিন", "Security & Local Admin", "الأمان والمسؤول المحلي"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        SanctuaryCard {
                            Text(
                                text = tr(
                                    "শেয়ার করা ফোনে হিসাব সুরক্ষিত রাখতে পাসওয়ার্ড ব্যবহার করা হয়। পরে কোষাধ্যক্ষ, ইমাম ও কমিটির অ্যাকাউন্ট যোগ করা যাবে।",
                                    "Password unlock protects mosque records on shared phones. Treasurer, Imam, and Committee accounts can be added later.",
                                    "تحمي كلمة المرور السجلات على الأجهزة المشتركة. يمكن إضافة حسابات أخرى لاحقاً."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it; errorMsg = null },
                                label = { Text(tr("ব্যবস্থাপকের নাম *", "Admin Full Name *", "اسم المسؤول *")) },
                                placeholder = { Text(tr("যেমন: আলহাজ্ব আবদুর রহমান", "e.g. Abdur Rahman", "مثال: عبد الرحمن")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_owner_name_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = ownerUsername,
                                onValueChange = { ownerUsername = it.filter { c -> !c.isWhitespace() }; errorMsg = null },
                                label = { Text(tr("ইউজারনেম *", "Username *", "اسم المستخدم *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("setup_username_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = ownerPassword,
                                onValueChange = { ownerPassword = it; errorMsg = null },
                                label = { Text(tr("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর) *", "Password (min 6 chars) *", "كلمة المرور (6 أحرف على الأقل) *")) },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle password visibility", "إظهار/إخفاء كلمة المرور")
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
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(tr("দ্বৈত অনুমোদন (Maker-Checker)", "Dual Approval Policy", "الموافقة المزدوجة"), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        tr("বড় ব্যয়ের ক্ষেত্রে অন্য দায়িত্বশীলের অনুমোদন লাগবে", "Require a second approver for expenses above threshold", "يتطلب موافقة ثانية للمصروفات الكبيرة"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText
                                    )
                                }
                                Switch(checked = makerChecker, onCheckedChange = { makerChecker = it })
                            }
                            if (makerChecker) {
                                Spacer(Modifier.height(10.dp))
                                AmountInputField(
                                    value = thresholdText,
                                    onValueChange = { thresholdText = it },
                                    label = tr("অনুমোদন সীমা (টাকা)", "Approval Threshold (BDT)", "حد الموافقة")
                                )
                            }
                        }
                    }

                    5 -> {
                        Text(
                            text = tr("প্রারম্ভিক জের ও সারসংক্ষেপ", "Opening Balances & Review", "الأرصدة الافتتاحية والمراجعة"),
                            style = MaterialTheme.typography.titleLarge
                        )
                        SanctuaryCard {
                            Text(
                                text = tr(
                                    "সাধারণ, যাকাত, নির্মাণ ও মক্তব তহবিল এবং আদর্শ হিসাব তালিকা তৈরি হবে। হাতে নগদ বা ব্যাংক জের থাকলে নিচে দিন, নাহলে খালি রাখুন।",
                                    "Default funds (General, Zakat, Construction, Maktab) and Chart of Accounts will be created. Enter actual starting balances or leave blank for zero.",
                                    "سيتم إنشاء الصناديق الافتراضية ودليل الحسابات. أدخل الأرصدة الحالية أو اتركها فارغة."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                            Spacer(Modifier.height(12.dp))
                            AmountInputField(
                                value = openingCashText,
                                onValueChange = { openingCashText = it; errorMsg = null },
                                label = tr("বর্তমান হাতে নগদ (ঐচ্ছিক)", "Opening Cash in Hand (Optional)", "النقد الافتتاحي (اختياري)"),
                                modifier = Modifier.testTag("setup_opening_cash_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            AmountInputField(
                                value = openingBankText,
                                onValueChange = { openingBankText = it; errorMsg = null },
                                label = tr("বর্তমান ব্যাংক জের (ঐচ্ছিক)", "Opening Bank Balance (Optional)", "رصيد البنك الافتتاحي (اختياري)"),
                                modifier = Modifier.testTag("setup_opening_bank_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = tr(
                                    "প্রারম্ভিক জের কখনো আয় হিসেবে যোগ হয় না; এটি সুষম প্রারম্ভিক মূলধন হিসেবে সংরক্ষিত হয়।",
                                    "Opening balances are recorded as balanced Opening Equity, never as income.",
                                    "تُسجل الأرصدة الافتتاحية كرأس مال افتتاحي متوازن وليس كدخل."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }

                        // Clean actual summary before committing
                        SanctuaryGroupPanel {
                            val cashPreview = MoneyMath.parseToMinorOrNull(openingCashText, allowZero = true) ?: 0L
                            val bankPreview = MoneyMath.parseToMinorOrNull(openingBankText, allowZero = true) ?: 0L
                            SanctuaryListRow(
                                title = tr("মসজিদ", "Mosque", "المسجد"),
                                subtitle = nameBn.ifBlank { "—" },
                                trailing = {
                                    Text(
                                        MosqueProfileType.fromCode(profileTypeCode).label(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantics.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            SanctuaryListRow(
                                title = tr("স্থানীয় অ্যাডমিন", "Local Admin", "المسؤول"),
                                subtitle = "${ownerName.ifBlank { "—" }} (@$ownerUsername)"
                            )
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            SanctuaryListRow(
                                title = tr("মোট প্রারম্ভিক জের", "Total Opening Balance", "إجمالي الرصيد الافتتاحي"),
                                trailing = {
                                    Text(
                                        MoneyMath.formatMoney(cashPreview + bankPreview, "BDT", lang, bnDigits),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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
            title = { Text(tr("ব্যাকআপ যাচাই ও পুনরুদ্ধার", "Verify & Restore Backup", "التحقق والاستعادة")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = restorePassphrase,
                        onValueChange = { restorePassphrase = it },
                        label = { Text(tr("ব্যাকআপ পাসফ্রেজ", "Backup Passphrase", "كلمة مرور النسخة")) },
                        visualTransformation = if (showRestorePass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showRestorePass = !showRestorePass }) {
                                Icon(
                                    if (showRestorePass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = tr("দেখুন/লুকান", "Toggle visibility", "إظهار/إخفاء")
                                )
                            }
                        },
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
                                Text(
                                    tr(
                                        "লেনদেন: ${MoneyMath.formatDigits(p.journalCount.toString(), lang, bnDigits)} • সদস্য: ${MoneyMath.formatDigits(p.personCount.toString(), lang, bnDigits)} • তহবিল: ${MoneyMath.formatDigits(p.fundCount.toString(), lang, bnDigits)}",
                                        "Journals: ${p.journalCount} • People: ${p.personCount} • Funds: ${p.fundCount}",
                                        "القيود: ${p.journalCount} • الأعضاء: ${p.personCount} • الصناديق: ${p.fundCount}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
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
                    }) { Text(tr("যাচাই করুন", "Verify", "تحقق")) }
                } else {
                    Button(onClick = {
                        vm.restoreBackupBytes(restoreBytes!!, restorePassphrase, "imported.mihrab-backup") { res ->
                            if (res is DomainResult.Success) {
                                showRestoreDialog = false
                            } else if (res is DomainResult.Failure) {
                                errorMsg = res.message(lang)
                            }
                        }
                    }) { Text(tr("পুনরুদ্ধার করুন", "Restore", "استعادة")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text(tr("বাতিল", "Cancel", "إلغاء")) }
            }
        )
    }
}

/**
 * Sanctuary 3.0 calm local credential lock screen.
 * Never reveals private financial, donor, member, or welfare data before unlock.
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
            maxWidth = 460.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MihrabArchMark(modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    text = localizedMosqueName(mosque.nameBn, mosque.nameEn, lang),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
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
                            "Select your local account and enter your password",
                            "اختر حسابك المحلي وأدخل كلمة المرور"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText
                    )
                    Spacer(Modifier.height(14.dp))

                    if (activeUsers.size > 1) {
                        Text(
                            text = tr("ব্যবহারকারী", "Account", "الحساب"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        SanctuaryGroupPanel {
                            activeUsers.forEachIndexed { idx, u ->
                                val selected = selectedUsername == u.username
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 56.dp)
                                        .clickable { selectedUsername = u.username; errorMsg = null }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = u.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${RoleCode.fromCode(u.roleCode).label(lang)} • @${u.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantics.mutedText
                                        )
                                    }
                                    RadioButton(
                                        selected = selected,
                                        onClick = { selectedUsername = u.username; errorMsg = null }
                                    )
                                }
                                if (idx < activeUsers.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    } else {
                        OutlinedTextField(
                            value = selectedUsername,
                            onValueChange = { selectedUsername = it; errorMsg = null },
                            label = { Text(tr("ইউজারনেম", "Username", "اسم المستخدم")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("lock_username_input")
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text(tr("পাসওয়ার্ড", "Password", "كلمة المرور")) },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = tr("পাসওয়ার্ড দেখুন/লুকান", "Toggle visibility", "إظهار/إخفاء")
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
