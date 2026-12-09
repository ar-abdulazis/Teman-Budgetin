package com.example.ui.theme

import android.animation.ValueAnimator
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class FinanceSemanticColors(
    val isDark: Boolean,
    val canvas: Color,
    val elevatedSurface: Color,
    val sunkenSurface: Color,
    val highlightEdge: Color,
    val shadowEdge: Color,
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color
)

private val LightSemanticColors = FinanceSemanticColors(
    isDark = false,
    canvas = LightCanvas,
    elevatedSurface = LightSurface,
    sunkenSurface = LightSurfaceVariant,
    highlightEdge = LightHighlight,
    shadowEdge = LightShadow,
    income = LightIncome,
    incomeContainer = LightIncomeBg,
    expense = LightExpense,
    expenseContainer = LightExpenseBg,
    warning = LightWarning,
    warningContainer = LightWarningBg,
    info = LightInfo,
    infoContainer = LightInfoBg
)

private val DarkSemanticColors = FinanceSemanticColors(
    isDark = true,
    canvas = DarkCanvas,
    elevatedSurface = DarkSurface,
    sunkenSurface = DarkSurfaceVariant,
    highlightEdge = DarkHighlight,
    shadowEdge = DarkShadow,
    income = DarkIncome,
    incomeContainer = DarkIncomeBg,
    expense = DarkExpense,
    expenseContainer = DarkExpenseBg,
    warning = DarkWarning,
    warningContainer = DarkWarningBg,
    info = DarkInfo,
    infoContainer = DarkInfoBg
)

val LocalFinanceColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = LightExpense,
    onError = LightOnPrimary,
    errorContainer = LightExpenseBg,
    onErrorContainer = LightExpense
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = DarkExpense,
    onError = DarkOnPrimary,
    errorContainer = DarkExpenseBg,
    onErrorContainer = DarkExpense
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val animatorsEnabled = runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        !animatorsEnabled || scale <= 0f
    }
}

@Composable
fun TemanBudgetinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalFinanceColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
