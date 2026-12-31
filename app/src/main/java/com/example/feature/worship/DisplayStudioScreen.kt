package com.example.feature.worship

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import kotlinx.coroutines.delay

/**
 * Smart Mosque Display Studio: configure 3 distinct offline wall/TV display templates,
 * preview with live approved prayer schedule & notices, persist to Room, and launch fullscreen mode.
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
        topBar = {
            MihrabSubTopBar(
                title = tr("স্মার্ট মসজিদ ডিসপ্লে স্টুডিও", "Smart Mosque Display Studio"),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        CenteredResponsiveContainer(maxWidth = 760.dp, modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("display_studio_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "privacy_note") {
                    SanctuaryCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                tr(
                                    "সম্পূর্ণ নিরাপদ পাবলিক ডিসপ্লে: কেবল অনুমোদিত নামাজের সময়সূচি ও পাবলিক নোটিশ দেখানো হয়। কোনো হিসাব, দাতা বা গোপনীয় তথ্য কখনো ডিসপ্লেতে আসে না।",
                                    "Strictly sanitized public display: shows only approved prayer timetable and public notices. Zero financial, donor, or private records ever touch this mode."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Live Scaled Preview Card
                previewSnapshot?.let { snap ->
                    item(key = "live_preview") {
                        SanctuaryCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("লাইভ পূর্বরূপ", "Live Preview"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    text = selectedTemplate.label(lang),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                PublicDisplayBoardContent(
                                    snapshot = snap,
                                    currentHm = vm.clock.currentTimeHm(snap.zoneId),
                                    todayLabel = vm.clock.formatDateDisplay(vm.clock.todayIso(snap.zoneId), lang, snap.settings.useBanglaDigits),
                                    activeNoticeIndex = 0,
                                    compactPreview = true,
                                    onRequestExit = null
                                )
                            }
                        }
                    }
                }

                // Template Selector (3 distinct mosque templates)
                item(key = "template_selector") {
                    SanctuaryCard {
                        Text(tr("১. ডিসপ্লে টেমপ্লেট বাছাই করুন", "1. Choose Display Template"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        DisplayTemplate.entries.forEach { tpl ->
                            val selected = selectedTemplate == tpl
                            val subtitle = when (tpl) {
                                DisplayTemplate.SANCTUARY_BOARD -> tr("শান্ত মিহরাব নকশা — সময়, জামাত ও অনুমোদিত নোটিশ", "Quiet architectural sanctuary layout for prayer & notices")
                                DisplayTemplate.CHRONICLE_LED -> tr("মসজিদ দেয়াল এলইডি ধাঁচ — দূর থেকে পড়ার মতো স্পষ্ট সংখ্যা", "High-contrast wall LED clock style for distant legibility")
                                DisplayTemplate.EVENT_FOCUS -> tr("খুতবা, তা'লীম ও জানাজার নোটিশে বিশেষ গুরুত্ব", "Highlights approved mosque notices alongside timetable")
                            }
                            Surface(
                                onClick = { selectedTemplate = tpl },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .defaultMinSize(minHeight = 56.dp)
                                    .testTag("display_tpl_${tpl.code}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.label(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                                    }
                                    if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Display Options
                item(key = "display_options") {
                    SanctuaryCard {
                        Text(tr("২. সময় ও নোটিশ প্রদর্শন সেটিংস", "2. Clock & Notice Settings"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("২৪-ঘণ্টা ঘড়ি ব্যবহার করুন", "Use 24-Hour Clock"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = use24Hour, onCheckedChange = { use24Hour = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("বাংলা সংখ্যা (০১২৩)", "Show Bangla Numerals"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = useBanglaDigits, onCheckedChange = { useBanglaDigits = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("অন্ধকার পর্দা (মসজিদের দেয়াল/টিভি উপযোগী)", "Dark Sanctuary Canvas (Wall/TV)"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tr("নোটিশ পরিবর্তনের সময়", "Notice Rotation Interval"), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(8, 10, 15, 20).forEach { sec ->
                                FilterChip(
                                    selected = noticeDurationSec == sec,
                                    onClick = { noticeDurationSec = sec },
                                    label = { Text("${MoneyMath.formatDigits(sec.toString(), lang, useBanglaDigits)} ${tr("সে.", "sec")}") },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }

                // Actions: Save & Launch Fullscreen
                item(key = "launch_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                vm.saveDisplaySettings(selectedTemplate, use24Hour, useBanglaDigits, noticeDurationSec, darkTheme)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) { Text(tr("সংরক্ষণ", "Save")) }

                        PrimaryActionButton(
                            text = tr("পূর্ণ স্ক্রিনে চালু করুন", "Launch Fullscreen Display"),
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
        }
    }
}

/**
 * Fullscreen offline Read-Only Digital Mosque Display Board (TV / Wall Tablet Mode).
 * - Consumes ONLY sanitized PublicDisplaySnapshot.
 * - Keeps screen awake cleanly via FLAG_KEEP_SCREEN_ON.
 * - Applies subtle OLED/LCD burn-in shift every 3 minutes.
 * - Secure Exit (P2-17): requires current user password to return to admin shell OR immediate Lock & Exit.
 */
@Composable
fun MosqueDisplayBoardScreen(
    vm: MihrabViewModel,
    onExitToAdmin: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val snapshot by vm.publicDisplaySnapshot.collectAsStateWithLifecycle()

    var showExitGate by remember { mutableStateOf(false) }
    var exitPassword by remember { mutableStateOf("") }
    var exitError by remember { mutableStateOf<String?>(null) }

    BackHandler { showExitGate = true }

    // Keep screen awake ONLY while fullscreen display board is active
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
    var todayLabel by remember(zone, lang, snap.settings.useBanglaDigits) {
        mutableStateOf(vm.clock.formatDateDisplay(vm.clock.todayIso(zone), lang, snap.settings.useBanglaDigits))
    }
    var noticeIdx by remember { mutableIntStateOf(0) }
    var burnInPhase by remember { mutableIntStateOf(0) }

    LaunchedEffect(zone, lang, snap.settings.useBanglaDigits) {
        while (true) {
            currentTime = vm.clock.currentTimeHm(zone)
            todayLabel = vm.clock.formatDateDisplay(vm.clock.todayIso(zone), lang, snap.settings.useBanglaDigits)
            delay(15_000L)
        }
    }

    LaunchedEffect(snap.approvedNotices.size, snap.settings.noticeDurationSec) {
        if (snap.approvedNotices.size > 1) {
            while (true) {
                delay(snap.settings.noticeDurationSec.coerceIn(8, 20) * 1000L)
                noticeIdx = (noticeIdx + 1) % snap.approvedNotices.size
            }
        } else {
            noticeIdx = 0
        }
    }

    // Subtle 2px burn-in pixel shift every 3 minutes
    LaunchedEffect(Unit) {
        while (true) {
            delay(180_000L)
            burnInPhase = (burnInPhase + 1) % 4
        }
    }

    val shiftOffset = when (burnInPhase) {
        1 -> IntOffset(2, 0)
        2 -> IntOffset(2, 2)
        3 -> IntOffset(0, 2)
        else -> IntOffset(0, 0)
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

    // P2-17 Secure Exit Gate: never drops directly into an unlocked admin screen without verification
    if (showExitGate) {
        AlertDialog(
            onDismissRequest = { showExitGate = false },
            title = { Text(tr("ডিসপ্লে বোর্ড থেকে প্রস্থান", "Exit Mosque Display Board")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr(
                            "অ্যাডমিন প্যানেলে ফিরে যেতে আপনার পাসওয়ার্ড দিন, অথবা সরাসরি লক করে প্রস্থান করুন।",
                            "Verify your password to return to the admin shell, or Lock & Exit immediately."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    InlineErrorBanner(exitError)
                    OutlinedTextField(
                        value = exitPassword,
                        onValueChange = { exitPassword = it; exitError = null },
                        label = { Text(tr("আপনার পাসওয়ার্ড", "Your Password")) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("display_exit_password_input")
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showExitGate = false
                            vm.lockApp()
                            onExitToAdmin()
                        },
                        modifier = Modifier.testTag("display_lock_and_exit_btn")
                    ) { Text(tr("লক করে বের হন", "Lock & Exit")) }

                    Button(
                        enabled = exitPassword.isNotBlank(),
                        onClick = {
                            vm.verifyCurrentUserPassword(exitPassword) { ok ->
                                if (ok) {
                                    showExitGate = false
                                    exitPassword = ""
                                    onExitToAdmin()
                                } else {
                                    exitError = trStatic(lang, "পাসওয়ার্ড সঠিক নয়", "Incorrect password")
                                }
                            }
                        },
                        modifier = Modifier.testTag("display_verify_exit_btn")
                    ) { Text(tr("ফিরে যান", "Return")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitGate = false }) { Text(tr("বাতিল", "Stay")) }
            }
        )
    }
}

@Composable
private fun PublicDisplayBoardContent(
    snapshot: PublicDisplaySnapshot,
    currentHm: String,
    todayLabel: String,
    activeNoticeIndex: Int,
    compactPreview: Boolean,
    onRequestExit: (() -> Unit)?
) {
    val lang = LocalAppLanguage.current
    val cfg = snapshot.settings
    val tpl = DisplayTemplate.fromCode(cfg.templateCode)
    val scheduleMap = remember(snapshot.prayerSchedules) { snapshot.prayerSchedules.associateBy { it.prayerCode } }
    val activeNotice = snapshot.approvedNotices.getOrNull(activeNoticeIndex.coerceAtLeast(0))

    val formattedNow = MoneyMath.formatTimeDisplay(currentHm, cfg.use24Hour, lang, cfg.useBanglaDigits)
    val pad = if (compactPreview) 12.dp else 24.dp

    // Distinct palette per template & polarity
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
                bgColor = Color(0xFF132220)
                surfaceColor = Color(0xFF1C322E)
                primaryText = Color(0xFFF6F4EE)
                mutedText = Color(0xFFB3C4BC)
                accentColor = Color(0xFFD6BA7E)
                timeTextColor = Color(0xFFD6BA7E)
            } else {
                bgColor = Color(0xFFF7F5ED)
                surfaceColor = Color(0xFFFFFFFF)
                primaryText = Color(0xFF162520)
                mutedText = Color(0xFF56665F)
                accentColor = Color(0xFF9D783C)
                timeTextColor = Color(0xFF155A46)
            }
        }
        DisplayTemplate.SANCTUARY_BOARD -> {
            if (cfg.darkTheme) {
                bgColor = Color(0xFF0E241E)
                surfaceColor = Color(0xFF16352D)
                primaryText = Color(0xFFF6F4EE)
                mutedText = Color(0xFFAEC0B7)
                accentColor = Color(0xFFD3BA82)
                timeTextColor = Color(0xFF9CE0BC)
            } else {
                bgColor = Color(0xFFF6F3E8)
                surfaceColor = Color(0xFFFFFFFF)
                primaryText = Color(0xFF152620)
                mutedText = Color(0xFF52635B)
                accentColor = Color(0xFF9D783C)
                timeTextColor = Color(0xFF155A46)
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
        val isLandscape = maxWidth > maxHeight && !compactPreview

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Mosque Identity + Clock (in Landscape / Event Focus) + Exit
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
                        size = if (compactPreview) 32.dp else 48.dp,
                        containerColor = surfaceColor,
                        borderColor = accentColor.copy(alpha = 0.45f),
                        archColor = primaryText,
                        accentColor = accentColor
                    )
                    Column {
                        Text(
                            text = if (lang == AppLanguage.ENGLISH) snapshot.mosqueNameEn else snapshot.mosqueNameBn,
                            color = primaryText,
                            fontSize = if (compactPreview) 13.sp else 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOf(todayLabel, snapshot.locality).filter { it.isNotBlank() }.joinToString(" • "),
                            color = mutedText,
                            fontSize = if (compactPreview) 10.sp else 14.sp,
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
                        Text(tr("বের হন", "Exit"))
                    }
                }
            }

            if (tpl == DisplayTemplate.EVENT_FOCUS) {
                // EVENT_FOCUS emphasizes approved mosque notice + compact clock & prayer strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = if (compactPreview) 6.dp else 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedNow,
                        color = accentColor,
                        fontSize = if (compactPreview) 22.sp else 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("মসজিদ ঘোষণা ও সময়সূচি", "Mosque Notice & Schedule"),
                        color = mutedText,
                        fontSize = if (compactPreview) 10.sp else 16.sp
                    )
                }

                Surface(
                    color = surfaceColor,
                    shape = RoundedCornerShape(if (compactPreview) 10.dp else 18.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier.padding(if (compactPreview) 10.dp else 22.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactPreview) 4.dp else 10.dp)
                    ) {
                        Text(
                            text = activeNotice?.title ?: tr("কোনো অনুমোদিত নোটিশ প্রকাশিত নেই", "No active public notice published"),
                            color = accentColor,
                            fontSize = if (compactPreview) 13.sp else 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeNotice != null && activeNotice.body.isNotBlank()) {
                            Text(
                                text = activeNotice.body,
                                color = primaryText,
                                fontSize = if (compactPreview) 10.sp else 18.sp,
                                maxLines = if (compactPreview) 2 else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (compactPreview) 6.dp else 12.dp))
                // Compact timetable strip
                Surface(
                    color = surfaceColor.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(if (compactPreview) 10.dp else 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = if (compactPreview) 6.dp else 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PrayerCode.entries.take(6).forEach { pCode ->
                            val row = scheduleMap[pCode.code]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(pCode.label(lang), color = mutedText, fontSize = if (compactPreview) 9.sp else 14.sp)
                                Text(
                                    text = row?.let { MoneyMath.formatTimeDisplay(it.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits) } ?: "—",
                                    color = timeTextColor,
                                    fontSize = if (compactPreview) 10.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // SANCTUARY_BOARD & CHRONICLE_LED (Adaptive Portrait or Landscape split)
                val clockFont = if (tpl == DisplayTemplate.CHRONICLE_LED) NotoSansBengaliFamily else null

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(0.42f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = formattedNow,
                                color = accentColor,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = clockFont
                            )
                            if (activeNotice != null) {
                                Surface(
                                    color = surfaceColor,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(activeNotice.title, color = accentColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                        if (activeNotice.body.isNotBlank()) {
                                            Text(activeNotice.body, color = primaryText, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            color = surfaceColor,
                            shape = RoundedCornerShape(18.dp),
                            border = if (tpl == DisplayTemplate.CHRONICLE_LED) BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)) else null,
                            modifier = Modifier.weight(0.58f)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrayerCode.entries.forEach { pCode ->
                                    val row = scheduleMap[pCode.code]
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(pCode.label(lang), color = primaryText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (row != null) {
                                                "${tr("আজান", "Adhan")} ${MoneyMath.formatTimeDisplay(row.adhanTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}  |  " +
                                                    "${tr("জামাত", "Jamaat")} ${MoneyMath.formatTimeDisplay(row.jamaatTime, cfg.use24Hour, lang, cfg.useBanglaDigits)}"
                                            } else "—",
                                            color = timeTextColor,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = clockFont
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Portrait / Compact Preview
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formattedNow,
                            color = accentColor,
                            fontSize = if (compactPreview) 24.sp else 48.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = clockFont
                        )
                    }

                    Surface(
                        color = surfaceColor,
                        shape = RoundedCornerShape(if (compactPreview) 10.dp else 18.dp),
                        border = if (tpl == DisplayTemplate.CHRONICLE_LED) BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(if (compactPreview) 10.dp else 20.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compactPreview) 3.dp else 10.dp)
                        ) {
                            val listToShow = if (compactPreview) PrayerCode.entries.take(5) else PrayerCode.entries
                            listToShow.forEach { pCode ->
                                val row = scheduleMap[pCode.code]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pCode.label(lang),
                                        color = primaryText,
                                        fontSize = if (compactPreview) 11.sp else 20.sp,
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
                                        color = timeTextColor,
                                        fontSize = if (compactPreview) 11.sp else 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = clockFont
                                    )
                                }
                            }
                        }
                    }

                    if (activeNotice != null) {
                        Surface(
                            color = surfaceColor,
                            shape = RoundedCornerShape(if (compactPreview) 8.dp else 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(if (compactPreview) 8.dp else 16.dp)) {
                                Text(
                                    text = activeNotice.title,
                                    color = accentColor,
                                    fontSize = if (compactPreview) 11.sp else 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!compactPreview && activeNotice.body.isNotBlank()) {
                                    Text(activeNotice.body, color = primaryText, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else if (!compactPreview) {
                        Text(
                            tr("অনুমোদিত অফলাইন মসজিদ ডিসপ্লে বোর্ড", "Approved Offline Mosque Display Board"),
                            color = mutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
