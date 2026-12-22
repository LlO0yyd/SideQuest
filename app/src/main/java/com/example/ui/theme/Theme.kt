package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentKey
import com.example.data.model.QuestPriority
import com.example.data.model.ThemeMode

data class SideQuestExtendedColors(
    val gold: Color,
    val onGold: Color,
    val goldBright: Color,
    val goldContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerFill: Color,
    val onDangerFill: Color,
    val dangerContainer: Color,
    val border: Color,
    val cardElevated: Color,
    val inputSurface: Color,
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityVeryHigh: Color,
    val priorityUrgent: Color
) {
    fun priorityColor(priority: QuestPriority): Color = when (priority) {
        QuestPriority.LOW -> priorityLow
        QuestPriority.MEDIUM -> priorityMedium
        QuestPriority.HIGH -> priorityHigh
        QuestPriority.VERY_HIGH -> priorityVeryHigh
        QuestPriority.URGENT -> priorityUrgent
    }
}

/**
 * Selects the higher-contrast foreground between [CharcoalBg] and [Color.White]
 * using WCAG relative luminance so dynamic button fills always remain legible.
 */
fun contrastContentColorFor(background: Color): Color {
    val bgLum = background.luminance()
    val darkLum = CharcoalBg.luminance()
    val whiteLum = 1f
    val darkRatio = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    val whiteRatio = (maxOf(bgLum, whiteLum) + 0.05f) / (minOf(bgLum, whiteLum) + 0.05f)
    return if (darkRatio >= whiteRatio) CharcoalBg else Color.White
}

val LocalSideQuestColors = staticCompositionLocalOf {
    SideQuestExtendedColors(
        gold = QuestGold,
        onGold = CharcoalBg,
        goldBright = QuestGoldBright,
        goldContainer = QuestGoldContainer,
        success = SuccessGreen,
        onSuccess = CharcoalBg,
        successContainer = SuccessGreenContainer,
        danger = DangerRed,
        onDanger = CharcoalBg,
        dangerFill = DangerRedSolid,
        onDangerFill = Color.White,
        dangerContainer = DangerRedContainer,
        border = CharcoalBorder,
        cardElevated = CharcoalSurfaceHigh,
        inputSurface = CharcoalInputSurface,
        priorityLow = PriorityLowColor,
        priorityMedium = PriorityMediumColor,
        priorityHigh = PriorityHighColor,
        priorityVeryHigh = PriorityVeryHighColor,
        priorityUrgent = PriorityUrgentColor
    )
}

val LocalAnimationsEnabled = staticCompositionLocalOf { true }

val SideQuestShapes = Shapes(
    small = RoundedCornerShape(SideQuestRadius.control),
    medium = RoundedCornerShape(SideQuestRadius.input),
    large = RoundedCornerShape(SideQuestRadius.panel),
    extraLarge = RoundedCornerShape(SideQuestRadius.hero)
)

private fun accentColor(accentKey: AccentKey, dark: Boolean): Color = when (accentKey) {
    AccentKey.ELECTRIC_BLUE -> if (dark) ElectricBlue else ElectricBlueLight
    AccentKey.QUEST_GOLD -> if (dark) QuestGold else QuestGoldLight
    AccentKey.ARCANE_CYAN -> if (dark) ArcaneCyan else ArcaneCyanLight
    AccentKey.CRIMSON_EMBER -> if (dark) CrimsonEmber else CrimsonEmberLight
}

private fun darkAccentOnContainer(accentKey: AccentKey): Color = when (accentKey) {
    AccentKey.ELECTRIC_BLUE -> ElectricBlueSoft
    AccentKey.QUEST_GOLD -> QuestGoldBright
    AccentKey.ARCANE_CYAN -> ArcaneCyanSoft
    AccentKey.CRIMSON_EMBER -> CrimsonEmberSoft
}

private fun darkScheme(accentKey: AccentKey): ColorScheme {
    val primary = accentColor(accentKey, dark = true)
    return darkColorScheme(
        primary = primary,
        onPrimary = CharcoalBg,
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = darkAccentOnContainer(accentKey),
        secondary = QuestGold,
        onSecondary = CharcoalBg,
        secondaryContainer = QuestGoldContainer,
        onSecondaryContainer = QuestGoldBright,
        tertiary = ArcaneCyan,
        onTertiary = CharcoalBg,
        background = CharcoalBg,
        onBackground = WarmIvory,
        surface = CharcoalSurface,
        onSurface = WarmIvory,
        surfaceVariant = CharcoalSurfaceHigh,
        onSurfaceVariant = MutedParchment,
        surfaceContainerLowest = CharcoalSurfaceLowest,
        surfaceContainerLow = CharcoalSurface,
        surfaceContainer = CharcoalSurfaceHigh,
        surfaceContainerHigh = CharcoalSurfaceHighest,
        surfaceContainerHighest = CharcoalSurfaceHighestContainer,
        outline = CharcoalBorder,
        outlineVariant = CharcoalBorder.copy(alpha = 0.55f),
        error = DangerRed,
        onError = CharcoalBg,
        errorContainer = DangerRedContainer,
        onErrorContainer = DangerRedOnContainer
    )
}

private fun lightScheme(accentKey: AccentKey): ColorScheme {
    val primary = accentColor(accentKey, dark = false)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.14f),
        onPrimaryContainer = primary,
        secondary = QuestGoldLight,
        onSecondary = Color.White,
        secondaryContainer = QuestGoldContainerLight,
        onSecondaryContainer = QuestGoldOnContainerLight,
        tertiary = ArcaneCyanLight,
        onTertiary = Color.White,
        background = ParchmentLightBg,
        onBackground = CharcoalInk,
        surface = ParchmentLightSurface,
        onSurface = CharcoalInk,
        surfaceVariant = ParchmentLightSurfaceHigh,
        onSurfaceVariant = MutedInk,
        surfaceContainerLowest = ParchmentLightSurface,
        surfaceContainerLow = ParchmentLightSurfaceLow,
        surfaceContainer = ParchmentLightSurfaceHigh,
        surfaceContainerHigh = ParchmentLightSurfaceContainerHigh,
        surfaceContainerHighest = ParchmentLightSurfaceHighest,
        outline = ParchmentLightBorder,
        outlineVariant = ParchmentLightBorder.copy(alpha = 0.65f),
        error = DangerRedLight,
        onError = Color.White,
        errorContainer = DangerRedContainerLight,
        onErrorContainer = DangerRedOnContainerLight
    )
}

@Composable
fun SideQuestTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentKey: AccentKey = AccentKey.ELECTRIC_BLUE,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val systemAnimatorScale = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
    }
    val effectiveAnimations = animationsEnabled && systemAnimatorScale > 0f

    val extendedColors = if (useDark) {
        SideQuestExtendedColors(
            gold = QuestGold,
            onGold = CharcoalBg,
            goldBright = QuestGoldBright,
            goldContainer = QuestGoldContainer,
            success = SuccessGreen,
            onSuccess = CharcoalBg,
            successContainer = SuccessGreenContainer,
            danger = DangerRed,
            onDanger = CharcoalBg,
            dangerFill = DangerRedSolid,
            onDangerFill = Color.White,
            dangerContainer = DangerRedContainer,
            border = CharcoalBorder,
            cardElevated = CharcoalSurfaceHigh,
            inputSurface = CharcoalInputSurface,
            priorityLow = PriorityLowColor,
            priorityMedium = PriorityMediumColor,
            priorityHigh = PriorityHighColor,
            priorityVeryHigh = PriorityVeryHighColor,
            priorityUrgent = PriorityUrgentColor
        )
    } else {
        SideQuestExtendedColors(
            gold = QuestGoldLight,
            onGold = Color.White,
            goldBright = QuestGoldBrightLight,
            goldContainer = QuestGoldContainerLight,
            success = SuccessGreenLight,
            onSuccess = Color.White,
            successContainer = SuccessGreenContainerLight,
            danger = DangerRedLight,
            onDanger = Color.White,
            dangerFill = DangerRedLight,
            onDangerFill = Color.White,
            dangerContainer = DangerRedContainerLight,
            border = ParchmentLightBorder,
            cardElevated = ParchmentLightSurfaceHigh,
            inputSurface = ParchmentLightInputSurface,
            priorityLow = PriorityLowLightColor,
            priorityMedium = PriorityMediumLightColor,
            priorityHigh = PriorityHighLightColor,
            priorityVeryHigh = PriorityVeryHighLightColor,
            priorityUrgent = PriorityUrgentLightColor
        )
    }

    val colorScheme = if (useDark) darkScheme(accentKey) else lightScheme(accentKey)

    CompositionLocalProvider(
        LocalSideQuestColors provides extendedColors,
        LocalAnimationsEnabled provides effectiveAnimations
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SideQuestTypography,
            shapes = SideQuestShapes,
            content = content
        )
    }
}
