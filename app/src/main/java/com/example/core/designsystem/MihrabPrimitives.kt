package com.example.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.database.JournalEntryEntity
import com.example.core.model.JournalKind
import com.example.core.model.JournalStatus
import com.example.core.model.MoneyMath
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMihrabSemantics
import com.example.ui.theme.LocalUseBanglaDigits

/**
 * Original Mihrab Sanctuary pointed-arch & open-register architectural emblem.
 */
@Composable
fun MihrabArchMark(
    modifier: Modifier = Modifier,
    archColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = LocalMihrabSemantics.current.brassAccent
) {
    Canvas(modifier = modifier.defaultMinSize(minWidth = 30.dp, minHeight = 30.dp)) {
        val w = size.width
        val h = size.height
        val outerStroke = (w * 0.08f).coerceAtLeast(2f)
        val innerStroke = (w * 0.055f).coerceAtLeast(1.4f)

        val outerArch = Path().apply {
            moveTo(w * 0.20f, h * 0.78f)
            lineTo(w * 0.20f, h * 0.48f)
            cubicTo(w * 0.20f, h * 0.28f, w * 0.36f, h * 0.17f, w * 0.50f, h * 0.10f)
            cubicTo(w * 0.64f, h * 0.17f, w * 0.80f, h * 0.28f, w * 0.80f, h * 0.48f)
            lineTo(w * 0.80f, h * 0.78f)
        }
        drawPath(
            path = outerArch,
            color = archColor,
            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
        )

        val innerArch = Path().apply {
            moveTo(w * 0.32f, h * 0.78f)
            lineTo(w * 0.32f, h * 0.52f)
            cubicTo(w * 0.32f, h * 0.38f, w * 0.42f, h * 0.30f, w * 0.50f, h * 0.25f)
            cubicTo(w * 0.58f, h * 0.30f, w * 0.68f, h * 0.38f, w * 0.68f, h * 0.52f)
            lineTo(w * 0.68f, h * 0.78f)
        }
        drawPath(
            path = innerArch,
            color = accentColor,
            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
        )

        val lightDiamond = Path().apply {
            moveTo(w * 0.50f, h * 0.39f)
            lineTo(w * 0.55f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.57f)
            lineTo(w * 0.45f, h * 0.48f)
            close()
        }
        drawPath(path = lightDiamond, color = archColor)

        val plinthPath = Path().apply {
            moveTo(w * 0.14f, h * 0.86f)
            lineTo(w * 0.86f, h * 0.86f)
        }
        drawPath(
            path = plinthPath,
            color = accentColor,
            style = Stroke(width = innerStroke * 1.15f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Subtle architectural pointed mihrab outline rendered on the signature prayer hero.
 * Restrained thin linework; never interferes with text legibility.
 */
@Composable
fun SanctuaryHeroArchBackdrop(
    modifier: Modifier = Modifier,
    lineColor: Color = LocalMihrabSemantics.current.heroAccent.copy(alpha = 0.28f),
    archColor: Color? = null
) {
    val effectiveLineColor = archColor ?: lineColor
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = 1.6.dp.toPx()
        val archWidth = (h * 0.92f).coerceAtMost(w * 0.46f)
        val cx = w - archWidth * 0.52f
        val left = cx - archWidth * 0.44f
        val right = cx + archWidth * 0.44f
        val bottom = h * 0.98f
        val springY = h * 0.44f
        val apexY = h * 0.10f

        val outer = Path().apply {
            moveTo(left, bottom)
            lineTo(left, springY)
            cubicTo(left, h * 0.24f, cx - archWidth * 0.16f, h * 0.16f, cx, apexY)
            cubicTo(cx + archWidth * 0.16f, h * 0.16f, right, h * 0.24f, right, springY)
            lineTo(right, bottom)
        }
        drawPath(path = outer, color = effectiveLineColor, style = Stroke(width = strokePx, cap = StrokeCap.Round))

        val inset = archWidth * 0.13f
        val inner = Path().apply {
            moveTo(left + inset, bottom)
            lineTo(left + inset, springY + inset * 0.4f)
            cubicTo(left + inset, h * 0.30f, cx - archWidth * 0.10f, h * 0.24f, cx, apexY + inset * 0.95f)
            cubicTo(cx + archWidth * 0.10f, h * 0.24f, right - inset, h * 0.30f, right - inset, springY + inset * 0.4f)
            lineTo(right - inset, bottom)
        }
        drawPath(path = inner, color = effectiveLineColor.copy(alpha = effectiveLineColor.alpha * 0.65f), style = Stroke(width = strokePx * 0.75f, cap = StrokeCap.Round))

        drawLine(
            color = effectiveLineColor.copy(alpha = effectiveLineColor.alpha * 0.55f),
            start = Offset(left - inset * 0.5f, bottom - strokePx),
            end = Offset(right + inset * 0.5f, bottom - strokePx),
            strokeWidth = strokePx * 0.85f
        )
    }
}

/**
 * Selective Sanctuary surface panel (used sparingly for hero/summary/form blocks, never around every list row).
 */
@Composable
fun SanctuaryCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    val shape = RoundedCornerShape(16.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, semantics.hairline),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, semantics.hairline),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Flat grouped list container with subtle 1dp hairline border and zero nested card clutter.
 */
@Composable
fun SanctuaryGroupPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, semantics.hairline),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Standard flat grouped row (adaptive height >= 60dp, hairline separated inside SanctuaryGroupPanel).
 */
@Composable
fun SanctuaryListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = MaterialTheme.colorScheme.primary,
    leading: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingTextColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val semantics = LocalMihrabSemantics.current
    val rowMod = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 60.dp)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = 16.dp, vertical = 12.dp)

    Row(
        modifier = rowMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leading != null) {
            leading()
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingIconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = trailingTextColor
            )
        }
        if (showChevron && onClick != null) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = semantics.mutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Sticky bottom CTA bar for full-screen editors; lifts cleanly above keyboard and navigation insets.
 */
@Composable
fun StickyBottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = semantics.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun StickyBottomActionBar(
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryIcon: ImageVector? = null,
    primaryLoading: Boolean = false,
    primaryEnabled: Boolean = true,
    primaryTestTag: String = "primary_action_button",
    secondaryLabel: String? = null,
    secondaryTestTag: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    StickyBottomActionBar(modifier = modifier) {
        if (secondaryLabel != null && onSecondaryClick != null) {
            OutlinedButton(
                onClick = onSecondaryClick,
                enabled = !primaryLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .let { if (secondaryTestTag != null) it.testTag(secondaryTestTag) else it }
            ) {
                Text(secondaryLabel)
            }
        }
        PrimaryActionButton(
            text = primaryLabel,
            onClick = onPrimaryClick,
            enabled = primaryEnabled,
            loading = primaryLoading,
            icon = primaryIcon,
            testTag = primaryTestTag,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MihrabSubTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalMihrabSemantics.current.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("nav_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("পেছনে যান", "Back", "رجوع")
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val semantics = LocalMihrabSemantics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantics.mutedText
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

enum class StatusTone { SUCCESS, POSITIVE, DANGER, CRITICAL, WARNING, ATTENTION, NEUTRAL, PRIMARY }

@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val semantics = LocalMihrabSemantics.current
    val (bg, fg) = when (tone) {
        StatusTone.SUCCESS, StatusTone.POSITIVE -> semantics.incomeContainer to semantics.income
        StatusTone.DANGER, StatusTone.CRITICAL -> semantics.expenseContainer to semantics.expense
        StatusTone.WARNING, StatusTone.ATTENTION -> semantics.warningContainer to semantics.warning
        StatusTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        StatusTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to semantics.mutedText
    }
    StatusPill(text = text, containerColor = bg, contentColor = fg, modifier = modifier, icon = icon)
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Truthful local-storage indicator (never mimics network/cloud status).
 */
@Composable
fun OfflineStatusPill(modifier: Modifier = Modifier) {
    val semantics = LocalMihrabSemantics.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Phone,
            contentDescription = null,
            tint = semantics.mutedText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = tr("লোকাল ডাটাবেস", "On-device ledger", "سجل محلي على الجهاز"),
            style = MaterialTheme.typography.labelSmall,
            color = semantics.mutedText
        )
    }
}

@Composable
fun AmountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    currencyCode: String = "BDT",
    isError: Boolean = false,
    supportingText: String? = null
) {
    val symbol = MoneyMath.currencySymbol(currencyCode)
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered = input.filter { ch ->
                ch in '0'..'9' || ch in '০'..'৯' || ch in '٠'..'٩' || ch == '.' || ch == ','
            }
            onValueChange(filtered)
        },
        label = { Text(label) },
        leadingIcon = {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        singleLine = true,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun LedgerEntryRow(
    entry: JournalEntryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val isOutflow = entry.kind in setOf(JournalKind.EXPENSE, JournalKind.PAYROLL, JournalKind.WELFARE_DISBURSEMENT)
    val isReversal = entry.kind == JournalKind.REVERSAL
    val isTransfer = entry.kind == JournalKind.TRANSFER

    val amountColor = when {
        entry.status == JournalStatus.SUBMITTED || entry.status == JournalStatus.RETURNED -> semantics.warning
        entry.status == JournalStatus.REJECTED -> semantics.expense
        isReversal -> semantics.mutedText
        isTransfer -> MaterialTheme.colorScheme.secondary
        isOutflow -> semantics.expense
        else -> semantics.income
    }
    val signPrefix = when {
        isReversal || isTransfer -> ""
        isOutflow -> "- "
        else -> "+ "
    }
    val statusBg = when (entry.status) {
        JournalStatus.POSTED -> semantics.incomeContainer
        JournalStatus.SUBMITTED, JournalStatus.RETURNED -> semantics.warningContainer
        else -> semantics.expenseContainer
    }
    val statusFg = when (entry.status) {
        JournalStatus.POSTED -> semantics.income
        JournalStatus.SUBMITTED, JournalStatus.RETURNED -> semantics.warning
        else -> semantics.expense
    }
    val statusIcon = when (entry.status) {
        JournalStatus.POSTED -> Icons.Outlined.CheckCircle
        JournalStatus.SUBMITTED -> Icons.Outlined.HourglassEmpty
        JournalStatus.RETURNED -> Icons.Outlined.Edit
        else -> Icons.Outlined.Cancel
    }

    val metaText = buildList {
        if (showDate) add(MoneyMath.formatDigits(entry.localDate, lang, useBn))
        add(journalKindLabel(entry.kind, lang))
        if (entry.personDisplayName.isNotBlank()) add(entry.personDisplayName)
        else if (!entry.receiptNo.isNullOrBlank()) add(entry.receiptNo)
    }.joinToString(" • ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = entry.memo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall,
                color = semantics.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.status != JournalStatus.POSTED) {
                StatusPill(
                    text = journalStatusLabel(entry.status, lang),
                    containerColor = statusBg,
                    contentColor = statusFg,
                    icon = statusIcon
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = signPrefix + MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBn),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = amountColor
            )
            Text(
                text = paymentMethodLabel(entry.paymentMethod, lang),
                style = MaterialTheme.typography.labelSmall,
                color = semantics.mutedText
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, semantics.hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = semantics.mutedText
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String = "primary_action_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun InlineErrorBanner(message: String?, modifier: Modifier = Modifier) {
    if (message.isNullOrBlank()) return
    val semantics = LocalMihrabSemantics.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = semantics.expenseContainer,
        contentColor = semantics.expense,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun UnsavedChangesDialog(
    onDiscard: () -> Unit,
    onKeepEditing: (() -> Unit)? = null,
    onStay: (() -> Unit)? = null
) {
    val stayHandler = onKeepEditing ?: onStay ?: {}
    AlertDialog(
        onDismissRequest = stayHandler,
        title = { Text(tr("অসংরক্ষিত পরিবর্তন বাতিল করবেন?", "Discard unsaved changes?", "تجاهل التغييرات غير المحفوظة؟")) },
        text = {
            Text(
                tr(
                    "আপনার লেখা তথ্য এখনো সংরক্ষিত হয়নি। পেছনে গেলে পরিবর্তনগুলো হারিয়ে যাবে।",
                    "Your changes have not been saved yet. Going back will discard them.",
                    "لم يتم حفظ التغييرات بعد. الرجوع سيؤدي إلى فقدانها."
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onDiscard,
                colors = ButtonDefaults.buttonColors(containerColor = LocalMihrabSemantics.current.expense)
            ) {
                Text(tr("বাতিল করুন", "Discard", "تجاهل"))
            }
        },
        dismissButton = {
            TextButton(onClick = stayHandler) {
                Text(tr("লেখা চালিয়ে যান", "Keep Editing", "متابعة التحرير"))
            }
        }
    )
}

data class PickerOption(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val trailing: String = ""
)

/**
 * Accessible searchable bottom-sheet selector for Members, Accounts, Funds, and Terms.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchablePickerSheet(
    title: String,
    options: List<PickerOption>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    noneOptionLabel: String? = null,
    onSelectNone: (() -> Unit)? = null
) {
    val semantics = LocalMihrabSemantics.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        if (query.isBlank()) options
        else options.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            if (options.size > 5) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("খুঁজুন...", "Search...", "بحث...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                if (noneOptionLabel != null && onSelectNone != null) {
                    item(key = "none_option") {
                        val sel = selectedId == null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { onSelectNone(); onDismiss() }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(noneOptionLabel, style = MaterialTheme.typography.bodyLarge)
                            if (sel) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        HorizontalDivider(color = semantics.hairline)
                    }
                }
                items(filtered, key = { it.id }) { opt ->
                    val sel = selectedId == opt.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable { onSelect(opt.id); onDismiss() }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opt.title, style = MaterialTheme.typography.bodyLarge, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                            if (opt.subtitle.isNotBlank()) {
                                Text(opt.subtitle, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
                            }
                        }
                        if (opt.trailing.isNotBlank()) {
                            Text(
                                text = opt.trailing,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        if (sel) Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(color = semantics.hairline)
                }
            }
        }
    }
}

@Composable
fun PickerTriggerField(
    label: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    testTag: String? = null
) {
    val semantics = LocalMihrabSemantics.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = semantics.mutedText)
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, semantics.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .let { if (testTag != null) it.testTag(testTag) else it }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = semantics.mutedText)
            }
        }
        if (!supportingText.isNullOrBlank()) {
            Text(text = supportingText, style = MaterialTheme.typography.bodySmall, color = semantics.mutedText)
        }
    }
}

@Composable
fun PickerTriggerField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    testTag: String? = null
) {
    PickerTriggerField(
        label = label,
        valueText = value.ifBlank { placeholder },
        onClick = onClick,
        modifier = modifier,
        supportingText = supportingText,
        testTag = testTag
    )
}

@Composable
fun CenteredResponsiveContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 720.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
