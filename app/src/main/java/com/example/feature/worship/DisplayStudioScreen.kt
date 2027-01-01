package com.example.feature.worship

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.DisplaySettingsEntity
import com.example.core.designsystem.*
import com.example.core.domain.NextPrayerCalculator
import com.example.core.model.*
import com.example.feature.MihrabViewModel
import com.example.feature.PublicDisplaySnapshot
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.NotoSansBengaliFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Sanctuary 3.0 Smart Mosque TV Display Studio:
 * - Aspect-correct 16:9 live preview
 * - Grouped template and clock/notice configuration
 * - Sticky bottom Save + Launch Fullscreen action bar
 */
@Composable
fun DisplayStudioScreen(
    vm: MihrabViewModel,
    onBack: () -> Unit,
    onLaunchFullscreen: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current
    val semantics = LocalMihrabSemantics.current

    val snapshot by vm.publicDisplaySnapshot.collectAsStateWithLifecycle()
    val savedSettings by vm.displaySettings.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var selectedTemplate by remember(savedSettings?.templateCode) {
        mutableStateOf(DisplayTemplate.fromCode(savedSettings?.templateCode ?: DisplayTemplate.SANCTUARY_BOARD.code))
    }
    var use24Hour by remember(savedSettings?.use24Hour) { mutableStateOf(savedSettings?.use24Hour ?: false) }
    var useBanglaDigits by remember(savedSettings?.useBanglaDigits) { mutableStateOf(savedSettings?.useBanglaDigits ?: true) }
    var noticeDurationSec by remember(savedSettings?.noticeDurationSec) { mutableIntStateOf(savedSettings?.noticeDurationSec ?: 10) }
    var darkTheme by remember(savedSettings?.darkTheme) { mutableStateOf(savedSettings?.darkTheme ?: true) }

    val previewSnapshot = remember(snapshot, selectedTemplate, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme) {
        snapshot?.copy(
            settings = DisplaySettingsEntity(
                mosqueId = snapshot?.settings?.mosqueId.orEmpty(),
                templateCode = selectedTemplate.code,
                use24Hour = use24Hour,
                useBanglaDigits = useBanglaDigits,
                noticeDurationSec = noticeDurationSec,
                darkTheme = darkTheme
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            MihrabSubTopBar(
                title = tr("টিভি ডিসপ্লে", "TV Display Studio", "شاشة المسجد"),
                onBack = onBack
            )
        },
        bottomBar = {
            StickyBottomActionBar {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            vm.saveDisplaySettings(selectedTemplate, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) { Text(tr("সংরক্ষণ", "Save", "حفظ")) }

                    PrimaryActionButton(
                        text = tr("পূর্ণ স্ক্রিনে চালু করুন", "Launch Fullscreen", "تشغيل ملء الشاشة"),
                        icon = Icons.Outlined.Tv,
                        loading = busy,
                        onClick = {
                            vm.saveDisplaySettings(selectedTemplate, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme) {
                                onLaunchFullscreen()
                            }
                        },
                        testTag = "launch_fullscreen_display_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("display_studio_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live 16:9 Scaled Preview Card
                previewSnapshot?.let { snap ->
                    item(key = "live_preview") {
                        SanctuaryCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("লাইভ পূর্বরূপ (16:9)", "Live Preview (16:9)", "معاينة حية"), style = MaterialTheme.typography.titleMedium)
                                StatusPill(text = selectedTemplate.label(lang), tone = StatusTone.NEUTRAL)
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                PublicDisplayBoardContent(
                                    snapshot = snap,
                                    currentHm = vm.clock.currentTimeHm(snap.zoneId),
                                    currentDow = vm.clock.currentDayOfWeek(snap.zoneId),
                                    todayLabel = vm.clock.formatDateDisplay(vm.clock.todayIso(snap.zoneId), lang, snap.settings.useBanglaDigits),
                                    activeNoticeIndex = 0,
                                    compactPreview = true,
                                    onRequestExit = null
                                )
                            }
                        }
                    }
                }

                // Template Selector
                item(key = "template_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("ডিসপ্লে টেমপ্লেট", "Display Template", "قالب الشاشة"))
                        SanctuaryGroupPanel {
                            DisplayTemplate.entries.forEachIndexed { idx, tpl ->
                                val selected = selectedTemplate == tpl
                                val subtitle = when (tpl) {
                                    DisplayTemplate.SANCTUARY_BOARD -> tr("শান্ত মিহরাব নকশা — সময়, জামাত ও নোটিশ", "Quiet sanctuary layout for prayer & notices", "تصميم هادئ للمواقيت والإعلانات")
                                    DisplayTemplate.CHRONICLE_LED -> tr("দেয়াল এলইডি ধাঁচ — দূর থেকে স্পষ্ট সংখ্যা", "High-contrast wall LED style for distant reading", "نمط شاشة LED عالية التباين")
                                    DisplayTemplate.EVENT_FOCUS -> tr("খুতবা, তা'লীম ও জানাজার নোটিশে গুরুত্ব", "Highlights approved notices alongside timetable", "يركز على الإعلانات المعتمدة مع المواقيت")
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 60.dp)
                                        .clickable { selectedTemplate = tpl }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("display_tpl_${tpl.code}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            tpl.label(lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                    RadioButton(selected = selected, onClick = { selectedTemplate = tpl })
                                }
                                if (idx < DisplayTemplate.entries.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                                }
                            }
                        }
                    }
                }

                // Display Options
                item(key = "display_options") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = tr("প্রদর্শন সেটিংস", "Display Options", "خيارات العرض"))
                        SanctuaryGroupPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("২৪-ঘণ্টা ঘড়ি", "24-Hour Clock", "ساعة 24"), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = use24Hour, onCheckedChange = { use24Hour = it })
                            }
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("বাংলা সংখ্যা (০১২৩)", "Bangla Numerals", "أرقام بنغالية"), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = useBanglaDigits, onCheckedChange = { useBanglaDigits = it })
                            }
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("অন্ধকার পর্দা (দেয়াল/টিভি)", "Dark Wall/TV Canvas", "خلفية داكنة للشاشة"), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                            }
                            HorizontalDivider(thickness = 1.dp, color = semantics.hairline)
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr("নোটিশ পরিবর্তনের সময়", "Notice Rotation", "مدة تبديل الإعلان"), style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(8, 10, 15, 20).forEach { sec ->
                                        FilterChip(
                                            selected = noticeDurationSec == sec,
                                            onClick = { noticeDurationSec = sec },
                                            label = { Text("${MoneyMath.formatDigits(sec.toString(), lang, useBanglaDigits)} ${tr("সে.", "sec", "ث")}") },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sanitized Public Display Assurance
                item(key = "privacy_note") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(
                                    "পাবলিক ডিসপ্লে সম্পূর্ণ সুরক্ষিত: এখানে কেবল অনুমোদিত নামাজের সময় ও নোটিশ দেখানো হয়। কোনো আর্থিক বা ব্যক্তিগত তথ্য কখনো আসে না।",
                                    "Strictly sanitized public mode: only approved prayer times and public notices appear. Financial or personal data never enters this screen.",
                                    "وضع عرض عام آمن: يعرض فقط المواقيت والإعلانات المعتمدة دون أي بيانات مالية أو شخصية."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fullscreen offline Read-Only Digital Mosque Display Board (TV / Wall Tablet Mode).
 * - Consumes ONLY sanitized PublicDisplaySnapshot.
 * - Keeps screen awake via FLAG_KEEP_SCREEN_ON.
 * - Respects reduced motion for burn-in shift.
 * - Secure Exit: password returns to DisplayStudio via backstack, or Lock & Exit locks session.
 */
@Composable
fun MosqueDisplayBoardScreen(
    vm: MihrabViewModel,
    onExitToAdmin: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val reducedMotion = MihrabMotion.rememberReducedMotion()
    val snapshot by vm.publicDisplaySnapshot.collectAsStateWithLifecycle()

    var showExitGate by remember { mutableStateOf(false) }
    var exitPassword by remember { mutableStateOf("") }
    var exitError by remember { mutableStateOf<String?>(null) }

    BackHandler { showExitGate = true }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val snap = snapshot
    if (snap == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val zone = snap.zoneId
    var currentTime by remember(zone) { mutableStateOf(vm.clock.currentTimeHm(zone)) }
    var currentDow by remember(zone) { mutableIntStateOf(vm.clock.currentDayOfWeek(zone)) }
    var todayLabel by remember(zone, lang, snap.settings.useBanglaDigits) {
        mutableStateOf(vm.clock.formatDateDisplay(vm.clock.todayIso(zone), lang, snap.settings.useBanglaDigits))
    }
    var noticeIdx by remember { mutableIntStateOf(0) }
    var burnInPhase by remember { mutableIntStateOf(0) }

    LaunchedEffect(zone, lang, snap.settings.useBanglaDigits) {
        while (true) {
            currentTime = vm.clock.currentTimeHm(zone)
            currentDow = vm.clock.currentDayOfWeek(zone)
            todayLabel = vm.clock.formatDateDisplay(vm.clock.todayIso(zone), lang, snap.settings.useBanglaDigits)
            withContext(Dispatchers.Default) { delay(15_000L) }
        }
    }

    LaunchedEffect(snap.approvedNotices.size, snap.settings.noticeDurationSec) {
        if (snap.approvedNotices.size > 1) {
            while (true) {
                withContext(Dispatchers.Default) {
                    delay(snap.settings.noticeDurationSec.coerceIn(8, 20) * 1000L)
                }
                noticeIdx = (noticeIdx + 1) % snap.approvedNotices.size
            }
        } else {
            noticeIdx = 0
        }
    }

    // Subtle 2px burn-in shift every 3 minutes — disabled when system reduced motion is enabled
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            while (true) {
                withContext(Dispatchers.Default) { delay(180_000L) }
                burnInPhase = (burnInPhase + 1) % 4
            }
        } else {
            burnInPhase = 0
        }
    }

    val shiftOffset = if (reducedMotion) IntOffset.Zero else when (burnInPhase) {
        1 -> IntOffset(2, 0)
        2 -> IntOffset(2, 2)
        3 -> IntOffset(0, 2)
        else -> IntOffset.Zero
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { shiftOffset }
            .testTag("fullscreen_mosque_display")
    ) {
        PublicDisplayBoardContent(
            snapshot = snap,
            currentHm = currentTime,
            currentDow = currentDow,
            todayLabel = todayLabel,
            activeNoticeIndex = noticeIdx,
            compactPreview = false,
            onRequestExit = {
                exitPassword = ""
                exitError = null
                showExitGate = true
            }
        )
    }

    if (showExitGate) {
        var showExitPassword by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .imePadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            SanctuaryCard(
                modifier = Modifier.widthIn(max = 440.dp),
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    text = tr("ডিসপ্লে বোর্ড থেকে প্রস্থান", "Exit Mosque Display Board", "الخروج من شاشة العرض"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        "ডিসপ্লে স্টুডিওতে ফিরে যেতে পাসওয়ার্ড দিন, অথবা সরাসরি অ্যাপ লক করে বের হন।",
                        "Verify your password to return to Display Studio, or Lock & Exit immediately.",
                        "أدخل كلمة المرور للعودة أو اقفل التطبيق."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMihrabSemantics.current.mutedText
                )
                Spacer(Modifier.height(12.dp))
                InlineErrorBanner(exitError)
                if (!exitError.isNullOrBlank()) Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = exitPassword,
                    onValueChange = { exitPassword = it; exitError = null },
                    label = { Text(tr("আপনার পাসওয়ার্ড", "Your Password", "كلمة المرور")) },
                    visualTransformation = if (showExitPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showExitPassword = !showExitPassword }) {
                            Icon(
                                imageVector = if (showExitPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = tr("পাসওয়ার্ড দেখান/লুকান", "Toggle password visibility")
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("display_exit_password_input")
                )
                Spacer(Modifier.height(14.dp))
                PrimaryActionButton(
                    text = tr("যাচাই করে ফিরে যান", "Verify & Return", "تحقق ورجوع"),
                    enabled = exitPassword.isNotBlank(),
                    testTag = "display_verify_exit_btn",
                    onClick = {
                        vm.verifyCurrentUserPassword(exitPassword) { ok ->
                            if (ok) {
                                showExitGate = false
                                exitPassword = ""
                                onExitToAdmin()
                            } else {
                                exitError = trStatic(lang, "পাসওয়ার্ড সঠিক নয়", "Incorrect password", "كلمة المرور غير صحيحة")
                            }
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showExitGate = false
                            vm.lockApp()
                            onExitToAdmin()
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("display_lock_and_exit_btn")
                    ) { Text(tr("লক ও প্রস্থান", "Lock & Exit", "قفل وخروج")) }
                    TextButton(
                        onClick = { showExitGate = false },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) { Text(tr("থাকুন", "Stay", "بقاء")) }
                }
            }
        }
    }
}

@Composable
private fun PublicDisplayBoardContent(
    snapshot: PublicDisplaySnapshot,
    currentHm: String,
    currentDow: Int,
    todayLabel: String,
    activeNoticeIndex: Int,
    compactPreview: Boolean,
    onRequestExit: (() -> Unit)?
) {
    val lang = LocalAppLanguage.current
    val cfg = snapshot.settings
    val tpl = DisplayTemplate.fromCode(cfg.templateCode)
    val scheduleMap = remember(snapshot.prayerSchedules) { snapshot.prayerSchedules.associateBy { it.prayerCode } }
    val nextPrayer = remember(snapshot.prayerSchedules, currentHm, currentDow) {
        NextPrayerCalculator.resolveNextPrayer(snapshot.prayerSchedules, currentHm, currentDow)
    }
    val activeNotice = snapshot.approvedNotices.getOrNull(activeNoticeIndex.coerceAtLeast(0))

    val formattedNow = MoneyMath.formatTimeDisplay(currentHm, cfg.use24Hour, lang, cfg.useBanglaDigits)
    val pad = if (compactPreview) 10.dp else 24.dp

    // Distinct palette per template & polarity (dedicated high-contrast signage surface)
    val bgColor: Color
    val surfaceColor: Color
    val primaryText: Color
    val mutedText: Color
    val accentColor: Color
    val timeTextColor: Color

    when (tpl) {
        DisplayTemplate.CHRONICLE_LED -> {
            bgColor = Color(0xFF07110E)
            surfaceColor = Color(0xFF0F211B)
            primaryText = Color(0xFFEAF7EF)
            mutedText = Color(0xFF8FB8A4)
            accentColor = Color(0xFFFFC145)
            timeTextColor = Color(0xFF6EF2B0)
        }
        DisplayTemplate.EVENT_FOCUS -> {
            if (cfg.darkTheme) {
                bgColor = Color(0xFF10241E)
                surfaceColor = Color(0xFF18362E)
                primaryText = Color(0xFFF6F4EE)
                mutedText = Color(0xFFB3C4BC)
                accentColor = Color(0xFFD7BA7E)
                timeTextColor = Color(0xFFD7BA7E)
            } else {
                bgColor = Color(0xFFF6F4EE)
                surfaceColor = Color(0xFFFFFFFF)
                primaryText = Color(0xFF182725)
                mutedText = Color(0xFF53645B)
                accentColor = Color(0xFF785A2C)
                timeTextColor = Color(0xFF103B35)
            }
        }
        DisplayTemplate.SANCTUARY_BOARD -> {
            if (cfg.darkTheme) {
                bgColor = Color(0xFF103B35)
                surfaceColor = Color(0xFF164A42)
                primaryText = Color(0xFFF6F4EE)
                mutedText = Color(0xFFC2D4CC)
                accentColor = Color(0xFFD7BA7E)
                timeTextColor = Color(0xFF8FD5BB)
            } else {
                bgColor = Color(0xFFF6F4EE)
                surfaceColor = Color(0xFFFFFFFF)
                primaryText = Color(0xFF182725)
                mutedText = Color(0xFF53645B)
                accentColor = Color(0xFF785A2C)
                timeTextColor = Color(0xFF103B35)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .let { if (!compactPreview) it.windowInsetsPadding(WindowInsets.safeDrawing) else it }
            .padding(pad)
    ) {
        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 8.dp else 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MosqueLogoAvatar(
                        logoPath = snapshot.logoPath,
                        contentDescription = snapshot.mosqueNameBn,
                        size = if (compactPreview) 28.dp else 46.dp,
                        containerColor = surfaceColor,
                        borderColor = accentColor.copy(alpha = 0.45f),
                        archColor = primaryText,
                        accentColor = accentColor
                    )
                    Column {
                        Text(
                            text = localizedMosqueName(snapshot.mosqueNameBn, snapshot.mosqueNameEn, lang),
                            color = primaryText,
                            fontSize = if (compactPreview) 11.sp else 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOf(todayLabel, snapshot.locality).filter { it.isNotBlank() }.joinToString(" • "),
                            color = mutedText,
                            fontSize = if (compactPreview) 9.sp else 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onRequestExit != null) {
                    OutlinedButton(
                        onClick = onRequestExit,
                        border = BorderStroke(1.dp, primaryText.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryText),
                        modifier = Modifier.testTag("display_exit_button")
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = tr("বন্ধ করুন", "Exit Display"), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("বের হন", "Exit", "خروج"))
                    }
                }
            }

            if (tpl == DisplayTemplate.EVENT_FOCUS) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = if (compactPreview) 4.dp else 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formattedNow, color = accentColor, fontSize = if (compactPreview) 18.sp else 44.sp, fontWeight = FontWeight.Bold)
                    if (nextPrayer != null) {
                        Text(
                            "${tr("পরবর্তী", "Next")}: ${nextPrayer.prayerCode.label(lang)} ${MoneyMath.formatTimeDisplay(nextPrayer.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}",
                            color = timeTextColor,
                            fontSize = if (compactPreview) 10.sp else 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    color = surfaceColor,
                    shape = RoundedCornerShape(if (compactPreview) 8.dp else 16.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier.padding(if (compactPreview) 8.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactPreview) 2.dp else 8.dp)
                    ) {
                        Text(
                            text = activeNotice?.title ?: tr("কোনো অনুমোদিত নোটিশ প্রকাশিত নেই", "No active public notice", "لا توجد إعلانات"),
                            color = accentColor,
                            fontSize = if (compactPreview) 11.sp else 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeNotice != null && activeNotice.body.isNotBlank()) {
                            Text(
                                text = activeNotice.body,
                                color = primaryText,
                                fontSize = if (compactPreview) 9.sp else 18.sp,
                                maxLines = if (compactPreview) 2 else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (compactPreview) 4.dp else 10.dp))
                Surface(
                    color = surfaceColor.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(if (compactPreview) 8.dp else 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (compactPreview) 4.dp else 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PrayerCode.entries.take(6).forEach { pCode ->
                            val row = scheduleMap[pCode.code]
                            val isNext = nextPrayer?.prayerCode == pCode && !nextPrayer.isTomorrow
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(pCode.label(lang), color = if (isNext) accentColor else mutedText, fontSize = if (compactPreview) 8.sp else 14.sp)
                                Text(
                                    text = row?.let { MoneyMath.formatTimeDisplay(it.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits) } ?: "—",
                                    color = if (isNext) accentColor else timeTextColor,
                                    fontSize = if (compactPreview) 9.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                val clockFont = if (tpl == DisplayTemplate.CHRONICLE_LED) NotoSansBengaliFamily else null

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = if (compactPreview) 4.dp else 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (compactPreview) 10.dp else 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(0.42f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (compactPreview) 4.dp else 12.dp)
                        ) {
                            Text(
                                text = formattedNow,
                                color = accentColor,
                                fontSize = if (compactPreview) 20.sp else 54.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = clockFont
                            )
                            if (nextPrayer != null) {
                                Text(
                                    text = "${tr("পরবর্তী", "Next")}: ${nextPrayer.prayerCode.label(lang)}",
                                    color = timeTextColor,
                                    fontSize = if (compactPreview) 9.sp else 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (activeNotice != null) {
                                Surface(
                                    color = surfaceColor,
                                    shape = RoundedCornerShape(if (compactPreview) 8.dp else 14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(if (compactPreview) 6.dp else 14.dp)) {
                                        Text(activeNotice.title, color = accentColor, fontSize = if (compactPreview) 9.sp else 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (!compactPreview && activeNotice.body.isNotBlank()) {
                                            Text(activeNotice.body, color = primaryText, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            color = surfaceColor,
                            shape = RoundedCornerShape(if (compactPreview) 10.dp else 18.dp),
                            border = if (tpl == DisplayTemplate.CHRONICLE_LED) BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)) else null,
                            modifier = Modifier.weight(0.58f)
                        ) {
                            Column(
                                modifier = Modifier.padding(if (compactPreview) 8.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compactPreview) 2.dp else 8.dp)
                            ) {
                                val slots = if (compactPreview) PrayerCode.entries.take(5) else PrayerCode.entries
                                slots.forEach { pCode ->
                                    val row = scheduleMap[pCode.code]
                                    val isNext = nextPrayer?.prayerCode == pCode && !nextPrayer.isTomorrow
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isNext) accentColor.copy(alpha = 0.16f) else Color.Transparent,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = if (compactPreview) 4.dp else 8.dp, vertical = if (compactPreview) 1.dp else 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            pCode.label(lang),
                                            color = if (isNext) accentColor else primaryText,
                                            fontSize = if (compactPreview) 9.sp else 20.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (row != null) {
                                                if (compactPreview) {
                                                    MoneyMath.formatTimeDisplay(row.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits)
                                                } else {
                                                    "${tr("আজান", "Adhan")} ${MoneyMath.formatTimeDisplay(row.adhanTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}  |  " +
                                                        "${tr("জামাত", "Jamaat")} ${MoneyMath.formatTimeDisplay(row.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}"
                                                }
                                            } else "—",
                                            color = if (isNext) accentColor else timeTextColor,
                                            fontSize = if (compactPreview) 9.sp else 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = clockFont
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formattedNow, color = accentColor, fontSize = 48.sp, fontWeight = FontWeight.Bold, fontFamily = clockFont)
                    }
                    Surface(
                        color = surfaceColor,
                        shape = RoundedCornerShape(18.dp),
                        border = if (tpl == DisplayTemplate.CHRONICLE_LED) BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrayerCode.entries.forEach { pCode ->
                                val row = scheduleMap[pCode.code]
                                val isNext = nextPrayer?.prayerCode == pCode && !nextPrayer.isTomorrow
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isNext) accentColor.copy(alpha = 0.16f) else Color.Transparent, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pCode.label(lang), color = if (isNext) accentColor else primaryText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (row != null) {
                                            "${tr("আজান", "Adhan")} ${MoneyMath.formatTimeDisplay(row.adhanTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}  |  " +
                                                "${tr("জামাত", "Jamaat")} ${MoneyMath.formatTimeDisplay(row.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}"
                                        } else "—",
                                        color = if (isNext) accentColor else timeTextColor,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = clockFont
                                    )
                                }
                            }
                        }
                    }
                    if (activeNotice != null) {
                        Surface(color = surfaceColor, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(activeNotice.title, color = accentColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (activeNotice.body.isNotBlank()) {
                                    Text(activeNotice.body, color = primaryText, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else {
                        Text(tr("অনুমোদিত অফলাইন মসজিদ ডিসপ্লে বোর্ড", "Approved Offline Mosque Display Board"), color = mutedText, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
