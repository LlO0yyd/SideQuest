package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.AccentKey
import com.example.data.model.QuestPriority
import com.example.data.model.ThemeMode

data class SideQuestExtendedColors(
    val isDark: Boolean,
    val gold: Color,
    val onGold: Color,
    val goldBright: Color,
    val goldContainer: Color,
    val functionalBlue: Color,
    val onFunctionalBlue: Color,
    val functionalBlueBright: Color,
    val functionalBlueContainer: Color,
    val onFunctionalBlueContainer: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val ambientBlueGlow: Color,
    val ambientGoldGlow: Color,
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
 * Selects the higher-contrast foreground between [ObsidianBg] and [Color.White]
 * using WCAG relative luminance so dynamic button/badge fills always remain legible.
 */
fun contrastContentColorFor(background: Color): Color {
    val bgLum = background.luminance()
    val darkLum = ObsidianBg.luminance()
    val whiteLum = 1f
    val darkRatio = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    val whiteRatio = (maxOf(bgLum, whiteLum) + 0.05f) / (minOf(bgLum, whiteLum) + 0.05f)
    return if (darkRatio >= whiteRatio) ObsidianBg else Color.White
}

val LocalSideQuestColors = staticCompositionLocalOf {
    SideQuestExtendedColors(
        isDark = true,
        gold = MatteGold,
        onGold = ObsidianBg,
        goldBright = MatteGoldBright,
        goldContainer = MatteGoldContainer,
        functionalBlue = ElectricBlueFill,
        onFunctionalBlue = Color.White,
        functionalBlueBright = ElectricBlueBright,
        functionalBlueContainer = ElectricBlueContainer,
        onFunctionalBlueContainer = ElectricBlueOnContainer,
        glassSurface = ObsidianGlassBase,
        glassElevated = ObsidianGlassElevated,
        glassBorderTop = ObsidianGlassBorderTop,
        glassBorderBottom = ObsidianGlassBorderBottom,
        ambientBlueGlow = ObsidianAmbientBlueGlow,
        ambientGoldGlow = ObsidianAmbientGoldGlow,
        success = SuccessGreen,
        onSuccess = ObsidianBg,
        successContainer = SuccessGreenContainer,
        danger = DangerRed,
        onDanger = ObsidianBg,
        dangerFill = DangerRedSolid,
        onDangerFill = Color.White,
        dangerContainer = DangerRedContainer,
        border = ObsidianBorder,
        cardElevated = ObsidianSurfaceHigh,
        inputSurface = ObsidianInputSurface,
        priorityLow = PriorityLowColor,
        priorityMedium = PriorityMediumColor,
        priorityHigh = PriorityHighColor,
        priorityVeryHigh = PriorityVeryHighColor,
        priorityUrgent = PriorityUrgentColor
    )
}

val LocalAnimationsEnabled = staticCompositionLocalOf { true }

val SideQuestShapes = Shapes(
    extraSmall = RoundedCornerShape(SideQuestRadius.badge),
    small = RoundedCornerShape(SideQuestRadius.control),
    medium = RoundedCornerShape(SideQuestRadius.card),
    large = RoundedCornerShape(SideQuestRadius.panel),
    extraLarge = RoundedCornerShape(SideQuestRadius.hero)
)

private fun darkGlassMatteScheme(accent: AccentPaletteSpec): ColorScheme = darkColorScheme(
    primary = accent.primary,
    onPrimary = accent.onPrimary,
    primaryContainer = accent.container,
    onPrimaryContainer = accent.onContainer,
    secondary = accent.primary,
    onSecondary = accent.onPrimary,
    secondaryContainer = accent.container,
    onSecondaryContainer = accent.onContainer,
    tertiary = accent.bright,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = OffWhitePrimary,
    surface = ObsidianSurface,
    onSurface = OffWhitePrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedSlateGray,
    surfaceContainerLowest = ObsidianSurfaceLowest,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighestContainer,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder.copy(alpha = 0.78f),
    error = DangerRed,
    onError = ObsidianBg,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRedOnContainer
)

private fun lightGlassMatteScheme(accent: AccentPaletteSpec): ColorScheme = lightColorScheme(
    primary = accent.primary,
    onPrimary = accent.onPrimary,
    primaryContainer = accent.container,
    onPrimaryContainer = accent.onContainer,
    secondary = accent.primary,
    onSecondary = accent.onPrimary,
    secondaryContainer = accent.container,
    onSecondaryContainer = accent.onContainer,
    tertiary = accent.bright,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = MatteInk,
    surface = AlabasterSurface,
    onSurface = MatteInk,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = MutedGraphite,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceContainerHigh,
    surfaceContainerHighest = AlabasterSurfaceHighest,
    outline = AlabasterBorder,
    outlineVariant = AlabasterBorder.copy(alpha = 0.85f),
    error = DangerRedLight,
    onError = Color.White,
    errorContainer = DangerRedContainerLight,
    onErrorContainer = DangerRedOnContainerLight
)

@Composable
fun SideQuestTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentKey: AccentKey = AccentKey.QUEST_GOLD,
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
    val rawAccent = accentPaletteFor(accentKey.name, useDark)
    val accentSpec = tween<Color>(durationMillis = if (effectiveAnimations) 240 else 0)
    val animPrimary by animateColorAsState(rawAccent.primary, accentSpec, label = "accent_primary")
    val animOnPrimary by animateColorAsState(rawAccent.onPrimary, accentSpec, label = "accent_on_primary")
    val animBright by animateColorAsState(rawAccent.bright, accentSpec, label = "accent_bright")
    val animContainer by animateColorAsState(rawAccent.container, accentSpec, label = "accent_container")
    val animOnContainer by animateColorAsState(rawAccent.onContainer, accentSpec, label = "accent_on_container")
    val animGlowPrimary by animateColorAsState(rawAccent.ambientPrimaryGlow, accentSpec, label = "accent_glow_1")
    val animGlowSecondary by animateColorAsState(rawAccent.ambientSecondaryGlow, accentSpec, label = "accent_glow_2")

    val accent = AccentPaletteSpec(
        primary = animPrimary,
        onPrimary = animOnPrimary,
        bright = animBright,
        container = animContainer,
        onContainer = animOnContainer,
        ambientPrimaryGlow = animGlowPrimary,
        ambientSecondaryGlow = animGlowSecondary
    )

    val extendedColors = if (useDark) {
        SideQuestExtendedColors(
            isDark = true,
            gold = accent.primary,
            onGold = accent.onPrimary,
            goldBright = accent.bright,
            goldContainer = accent.container,
            functionalBlue = accent.primary,
            onFunctionalBlue = accent.onPrimary,
            functionalBlueBright = accent.bright,
            functionalBlueContainer = accent.container,
            onFunctionalBlueContainer = accent.onContainer,
            glassSurface = ObsidianGlassBase,
            glassElevated = ObsidianGlassElevated,
            glassBorderTop = ObsidianGlassBorderTop,
            glassBorderBottom = ObsidianGlassBorderBottom,
            ambientBlueGlow = accent.ambientPrimaryGlow,
            ambientGoldGlow = accent.ambientSecondaryGlow,
            success = SuccessGreen,
            onSuccess = ObsidianBg,
            successContainer = SuccessGreenContainer,
            danger = DangerRed,
            onDanger = ObsidianBg,
            dangerFill = DangerRedSolid,
            onDangerFill = Color.White,
            dangerContainer = DangerRedContainer,
            border = ObsidianBorder,
            cardElevated = ObsidianSurfaceHigh,
            inputSurface = ObsidianInputSurface,
            priorityLow = PriorityLowColor,
            priorityMedium = PriorityMediumColor,
            priorityHigh = PriorityHighColor,
            priorityVeryHigh = PriorityVeryHighColor,
            priorityUrgent = PriorityUrgentColor
        )
    } else {
        SideQuestExtendedColors(
            isDark = false,
            gold = accent.primary,
            onGold = accent.onPrimary,
            goldBright = accent.bright,
            goldContainer = accent.container,
            functionalBlue = accent.primary,
            onFunctionalBlue = accent.onPrimary,
            functionalBlueBright = accent.bright,
            functionalBlueContainer = accent.container,
            onFunctionalBlueContainer = accent.onContainer,
            glassSurface = AlabasterGlassBase,
            glassElevated = AlabasterGlassElevated,
            glassBorderTop = AlabasterGlassBorderTop,
            glassBorderBottom = AlabasterGlassBorderBottom,
            ambientBlueGlow = accent.ambientPrimaryGlow,
            ambientGoldGlow = accent.ambientSecondaryGlow,
            success = SuccessGreenLight,
            onSuccess = Color.White,
            successContainer = SuccessGreenContainerLight,
            danger = DangerRedLight,
            onDanger = Color.White,
            dangerFill = DangerRedLight,
            onDangerFill = Color.White,
            dangerContainer = DangerRedContainerLight,
            border = AlabasterBorder,
            cardElevated = AlabasterSurfaceHigh,
            inputSurface = AlabasterInputSurface,
            priorityLow = PriorityLowLightColor,
            priorityMedium = PriorityMediumLightColor,
            priorityHigh = PriorityHighLightColor,
            priorityVeryHigh = PriorityVeryHighLightColor,
            priorityUrgent = PriorityUrgentLightColor
        )
    }

    val colorScheme = if (useDark) darkGlassMatteScheme(accent) else lightGlassMatteScheme(accent)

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
