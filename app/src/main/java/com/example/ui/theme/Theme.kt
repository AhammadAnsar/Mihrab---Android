package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeMode

@Immutable
data class MihrabSemanticColors(
    val brassAccent: Color,
    val brassText: Color,
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val mutedText: Color,
    val hairline: Color,
    val heroBg: Color,
    val heroOnPrimary: Color,
    val heroMuted: Color,
    val heroAccent: Color
)

private val LightSemanticColors = MihrabSemanticColors(
    brassAccent = SanctuaryBrassLight,
    brassText = SanctuaryBrassTextLight,
    income = SanctuaryIncomeLight,
    incomeContainer = SanctuaryIncomeBgLight,
    expense = SanctuaryExpenseLight,
    expenseContainer = SanctuaryExpenseBgLight,
    warning = SanctuaryWarningLight,
    warningContainer = SanctuaryWarningBgLight,
    mutedText = SanctuaryMutedLight,
    hairline = SanctuaryOutlineLight,
    heroBg = SanctuaryHeroBgLight,
    heroOnPrimary = SanctuaryHeroOnPrimaryLight,
    heroMuted = SanctuaryHeroMutedLight,
    heroAccent = SanctuaryHeroAccentLight
)

private val DarkSemanticColors = MihrabSemanticColors(
    brassAccent = SanctuaryBrassDark,
    brassText = SanctuaryBrassTextDark,
    income = SanctuaryIncomeDark,
    incomeContainer = SanctuaryIncomeBgDark,
    expense = SanctuaryExpenseDark,
    expenseContainer = SanctuaryExpenseBgDark,
    warning = SanctuaryWarningDark,
    warningContainer = SanctuaryWarningBgDark,
    mutedText = SanctuaryMutedDark,
    hairline = SanctuaryOutlineDark,
    heroBg = SanctuaryHeroBgDark,
    heroOnPrimary = SanctuaryHeroOnPrimaryDark,
    heroMuted = SanctuaryHeroMutedDark,
    heroAccent = SanctuaryHeroAccentDark
)

val LocalMihrabSemantics = staticCompositionLocalOf { LightSemanticColors }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BANGLA }
val LocalUseBanglaDigits = staticCompositionLocalOf { true }
val LocalEasyMode = staticCompositionLocalOf { false }

private val MihrabLightColorScheme = lightColorScheme(
    primary = SanctuaryPrimaryLight,
    onPrimary = SanctuaryOnPrimaryLight,
    primaryContainer = SanctuaryPrimaryContainerLight,
    onPrimaryContainer = SanctuaryOnPrimaryContainerLight,
    secondary = SanctuarySecondaryLight,
    onSecondary = SanctuaryOnSecondaryLight,
    secondaryContainer = SanctuarySecondaryContainerLight,
    onSecondaryContainer = SanctuaryTextLight,
    tertiary = SanctuaryBrassLight,
    onTertiary = SanctuaryTextLight,
    background = SanctuaryCanvasLight,
    onBackground = SanctuaryTextLight,
    surface = SanctuarySurfaceLight,
    onSurface = SanctuaryTextLight,
    surfaceVariant = SanctuarySurfaceVariantLight,
    onSurfaceVariant = SanctuaryMutedLight,
    outline = SanctuaryOutlineLight,
    outlineVariant = SanctuaryOutlineLight,
    error = SanctuaryExpenseLight,
    onError = Color.White,
    errorContainer = SanctuaryExpenseBgLight,
    onErrorContainer = SanctuaryExpenseLight
)

private val MihrabDarkColorScheme = darkColorScheme(
    primary = SanctuaryPrimaryDark,
    onPrimary = SanctuaryOnPrimaryDark,
    primaryContainer = SanctuaryPrimaryContainerDark,
    onPrimaryContainer = SanctuaryOnPrimaryContainerDark,
    secondary = SanctuarySecondaryDark,
    onSecondary = SanctuaryOnSecondaryDark,
    secondaryContainer = SanctuarySecondaryContainerDark,
    onSecondaryContainer = SanctuaryTextDark,
    tertiary = SanctuaryBrassDark,
    onTertiary = SanctuaryCanvasDark,
    background = SanctuaryCanvasDark,
    onBackground = SanctuaryTextDark,
    surface = SanctuarySurfaceDark,
    onSurface = SanctuaryTextDark,
    surfaceVariant = SanctuarySurfaceVariantDark,
    onSurfaceVariant = SanctuaryMutedDark,
    outline = SanctuaryOutlineDark,
    outlineVariant = SanctuaryOutlineDark,
    error = SanctuaryExpenseDark,
    onError = SanctuaryCanvasDark,
    errorContainer = SanctuaryExpenseBgDark,
    onErrorContainer = SanctuaryExpenseDark
)

private val MihrabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MihrabTheme(
    language: AppLanguage = AppLanguage.BANGLA,
    useBanglaDigits: Boolean = true,
    easyMode: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) MihrabDarkColorScheme else MihrabLightColorScheme
    val semantics = if (isDark) DarkSemanticColors else LightSemanticColors
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalMihrabSemantics provides semantics,
        LocalAppLanguage provides language,
        LocalUseBanglaDigits provides useBanglaDigits,
        LocalEasyMode provides easyMode,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMihrabTypography(language, easyMode),
            shapes = MihrabShapes,
            content = content
        )
    }
}
