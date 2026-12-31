package com.example.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * Understated Mihrab pointed-arch & open-register mark (drawn cleanly with Canvas).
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
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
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

@Composable
fun OfflineStatusPill(modifier: Modifier = Modifier) {
    val semantics = LocalMihrabSemantics.current
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(semantics.income)
            )
            Text(
                text = tr("অফলাইনে কাজ চলছে", "Working offline", "العمل دون اتصال"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
            // Allow Latin digits, Bangla digits, Arabic-Indic digits, and single decimal dot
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
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val useBn = LocalUseBanglaDigits.current
    val semantics = LocalMihrabSemantics.current

    val isOutflow = entry.kind in setOf(JournalKind.EXPENSE, JournalKind.PAYROLL, JournalKind.WELFARE_DISBURSEMENT)
    val isReversal = entry.kind == JournalKind.REVERSAL
    val isTransfer = entry.kind == JournalKind.TRANSFER

    val amountColor = when {
        entry.status != JournalStatus.POSTED -> semantics.warning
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
        JournalStatus.SUBMITTED -> semantics.warningContainer
        else -> semantics.expenseContainer
    }
    val statusFg = when (entry.status) {
        JournalStatus.POSTED -> semantics.income
        JournalStatus.SUBMITTED -> semantics.warning
        else -> semantics.expense
    }
    val statusIcon = when (entry.status) {
        JournalStatus.POSTED -> Icons.Outlined.CheckCircle
        JournalStatus.SUBMITTED -> Icons.Outlined.HourglassEmpty
        else -> Icons.Outlined.Cancel
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = entry.memo,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = MoneyMath.formatDigits(entry.localDate, lang, useBn),
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.mutedText
                )
                Text(
                    text = "• ${journalKindLabel(entry.kind, lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantics.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry.receiptNo.isNullOrBlank()) {
                    Text(
                        text = "• ${entry.receiptNo}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (entry.status != JournalStatus.POSTED || entry.personDisplayName.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.status != JournalStatus.POSTED) {
                        StatusPill(
                            text = journalStatusLabel(entry.status, lang),
                            containerColor = statusBg,
                            contentColor = statusFg,
                            icon = statusIcon
                        )
                    }
                    if (entry.personDisplayName.isNotBlank()) {
                        Text(
                            text = entry.personDisplayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = semantics.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Text(
            text = signPrefix + MoneyMath.formatMoney(entry.totalAmountMinor, entry.currencyCode, lang, useBn),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor
        )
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
    SanctuaryCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalMihrabSemantics.current.mutedText
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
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
