package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// SideQuest Minimalist Glassmorphism Palette — Dark Mode (#0B0D11 Matte + #C9A45C Matte Gold + Restrained Electric Blue)
val ObsidianBg = Color(0xFF0B0D11)
val ObsidianSurface = Color(0xFF14171F)
val ObsidianSurfaceLowest = Color(0xFF080A0D)
val ObsidianSurfaceHigh = Color(0xFF1B1F29)
val ObsidianSurfaceHighest = Color(0xFF232836)
val ObsidianSurfaceHighestContainer = Color(0xFF2B3142)
val ObsidianInputSurface = Color(0xFF161A23)
val ObsidianBorder = Color(0xFF282D3B)

// Translucent Glass Tokens (Dark Mode)
val ObsidianGlassBase = Color(0xCC151923)      // ~80% charcoal glass for floating HUD/dashboard panels
val ObsidianGlassElevated = Color(0xE01A1F2B)  // ~88% frosted glass for dialogs, drawer & overlays
val ObsidianGlassBorderTop = Color(0x2EFFFFFF) // Subtle specular top-edge catchlight
val ObsidianGlassBorderBottom = Color(0x0EFFFFFF)
val ObsidianAmbientBlueGlow = Color(0x242563EB) // Restrained floating-menu depth aura (upper-right)
val ObsidianAmbientGoldGlow = Color(0x18C9A45C) // Restrained warm RPG undertone (lower-left)

// Matte Gold Accents — RPG Progression, Levels, XP, Achievements (Dark Mode)
val MatteGold = Color(0xFFC9A45C)
val MatteGoldBright = Color(0xFFDFBE7A)
val MatteGoldContainer = Color(0xFF241E13)
val MatteGoldOnContainer = Color(0xFFE7CA8C)

// Restrained Electric Blue — Functional States, Active Filters, Pending Tags, Focus (Dark Mode)
val ElectricBlueFunctional = Color(0xFF3B82F6)
val ElectricBlueBright = Color(0xFF60A5FA)
val ElectricBlueFill = Color(0xFF2563EB)
val ElectricBlueContainer = Color(0xFF13223A)
val ElectricBlueOnContainer = Color(0xFF93C5FD)

// Typography Neutrals (Dark Mode)
val OffWhitePrimary = Color(0xFFF4F4F0)
val MutedSlateGray = Color(0xFF9CA3AF)

// Semantic Feedback (Dark Mode)
val SuccessGreen = Color(0xFF4EBA7D)
val SuccessGreenContainer = Color(0xFF10281B)
val DangerRed = Color(0xFFE56B6B)
val DangerRedSolid = Color(0xFFB83227)
val DangerRedContainer = Color(0xFF2E1416)
val DangerRedOnContainer = Color(0xFFFFB8B8)

// Priority Tier Colors (Dark Mode — distinct, WCAG AA on ObsidianSurface)
val PriorityLowColor = Color(0xFF7CA7E8)
val PriorityMediumColor = Color(0xFF5CB884)
val PriorityHighColor = Color(0xFFC9A45C)
val PriorityVeryHighColor = Color(0xFFE08E5A)
val PriorityUrgentColor = Color(0xFFE56B6B)

// Light Mode Palette — Crisp Matte Slate-Alabaster + Antique Bronze-Gold + Restrained Cobalt
val AlabasterBg = Color(0xFFF4F5F7)
val AlabasterSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceLow = Color(0xFFFAFBFD)
val AlabasterInputSurface = Color(0xFFF8F9FB)
val AlabasterSurfaceHigh = Color(0xFFECEEF2)
val AlabasterSurfaceContainerHigh = Color(0xFFE4E7ED)
val AlabasterSurfaceHighest = Color(0xFFDADEE6)
val AlabasterBorder = Color(0xFFD1D6E0)

// Translucent Glass Tokens (Light Mode)
val AlabasterGlassBase = Color(0xD9FFFFFF)      // ~85% frosted white glass
val AlabasterGlassElevated = Color(0xEDFFFFFF)  // ~93% modal glass
val AlabasterGlassBorderTop = Color(0xFFFFFFFF)
val AlabasterGlassBorderBottom = Color(0xFFC9D0DC)
val AlabasterAmbientBlueGlow = Color(0x162563EB)
val AlabasterAmbientGoldGlow = Color(0x149C7622)

val MatteInk = Color(0xFF111318)
val MutedGraphite = Color(0xFF5A6270)

// Matte Gold (Light Mode — WCAG AA on white & frosted alabaster)
val MatteGoldLight = Color(0xFF7C5B16)
val MatteGoldBrightLight = Color(0xFF684A0D)
val MatteGoldContainerLight = Color(0xFFF5EEDB)
val MatteGoldOnContainerLight = Color(0xFF573D09)

// Restrained Electric Blue (Light Mode — WCAG AA >= 4.5:1)
val ElectricBlueLight = Color(0xFF1D4ED8)
val ElectricBlueBrightLight = Color(0xFF1E40AF)
val ElectricBlueContainerLight = Color(0xFFE8F0FE)
val ElectricBlueOnContainerLight = Color(0xFF1E3A8A)

// Semantic Feedback (Light Mode)
val SuccessGreenLight = Color(0xFF176939)
val SuccessGreenContainerLight = Color(0xFFE3F2EA)
val DangerRedLight = Color(0xFFB83227)
val DangerRedContainerLight = Color(0xFFFBEDEC)
val DangerRedOnContainerLight = Color(0xFF7A1C14)

// Priority Tier Colors (Light Mode — deep matte ink tones, WCAG AA)
val PriorityLowLightColor = Color(0xFF28559A)
val PriorityMediumLightColor = Color(0xFF1E6A42)
val PriorityHighLightColor = Color(0xFF7C5B16)
val PriorityVeryHighLightColor = Color(0xFF9E4418)
val PriorityUrgentLightColor = Color(0xFFB83227)

/**
 * Calibrated dark and light glassmorphism accent palette tokens guaranteeing >= 4.5:1
 * WCAG AA legibility on fills, containers, and text/icon highlights.
 */
data class AccentPaletteSpec(
    val primary: Color,
    val onPrimary: Color,
    val bright: Color,
    val container: Color,
    val onContainer: Color,
    val ambientPrimaryGlow: Color,
    val ambientSecondaryGlow: Color
)

fun accentPaletteFor(keyName: String, isDark: Boolean): AccentPaletteSpec = when (keyName) {
    "ELECTRIC_BLUE" -> if (isDark) {
        AccentPaletteSpec(
            primary = ElectricBlueFill,
            onPrimary = Color.White,
            bright = ElectricBlueBright,
            container = ElectricBlueContainer,
            onContainer = ElectricBlueOnContainer,
            ambientPrimaryGlow = Color(0x262563EB),
            ambientSecondaryGlow = Color(0x1660A5FA)
        )
    } else {
        AccentPaletteSpec(
            primary = ElectricBlueLight,
            onPrimary = Color.White,
            bright = ElectricBlueBrightLight,
            container = ElectricBlueContainerLight,
            onContainer = ElectricBlueOnContainerLight,
            ambientPrimaryGlow = Color(0x181D4ED8),
            ambientSecondaryGlow = Color(0x103B82F6)
        )
    }

    "ARCANE_CYAN" -> if (isDark) {
        AccentPaletteSpec(
            primary = Color(0xFF19B5C9),
            onPrimary = ObsidianBg,
            bright = Color(0xFF67E8F9),
            container = Color(0xFF0F252C),
            onContainer = Color(0xFFA5F3FC),
            ambientPrimaryGlow = Color(0x2419B5C9),
            ambientSecondaryGlow = Color(0x1467E8F9)
        )
    } else {
        AccentPaletteSpec(
            primary = Color(0xFF0E7490),
            onPrimary = Color.White,
            bright = Color(0xFF155E75),
            container = Color(0xFFE0F5F9),
            onContainer = Color(0xFF0E4A5C),
            ambientPrimaryGlow = Color(0x160E7490),
            ambientSecondaryGlow = Color(0x100891B2)
        )
    }

    "EMERALD_SAGE" -> if (isDark) {
        AccentPaletteSpec(
            primary = Color(0xFF34B883),
            onPrimary = ObsidianBg,
            bright = Color(0xFF6EE7B7),
            container = Color(0xFF10281E),
            onContainer = Color(0xFFA7F3D0),
            ambientPrimaryGlow = Color(0x2434B883),
            ambientSecondaryGlow = Color(0x146EE7B7)
        )
    } else {
        AccentPaletteSpec(
            primary = Color(0xFF047857),
            onPrimary = Color.White,
            bright = Color(0xFF065F46),
            container = Color(0xFFE2F5EC),
            onContainer = Color(0xFF064E3B),
            ambientPrimaryGlow = Color(0x16047857),
            ambientSecondaryGlow = Color(0x1010B981)
        )
    }

    "ROYAL_VIOLET" -> if (isDark) {
        AccentPaletteSpec(
            primary = Color(0xFF9579F7),
            onPrimary = ObsidianBg,
            bright = Color(0xFFC4B5FD),
            container = Color(0xFF201936),
            onContainer = Color(0xFFDDD6FE),
            ambientPrimaryGlow = Color(0x267C3AED),
            ambientSecondaryGlow = Color(0x16A78BFA)
        )
    } else {
        AccentPaletteSpec(
            primary = Color(0xFF6D28D9),
            onPrimary = Color.White,
            bright = Color(0xFF5B21B6),
            container = Color(0xFFEFEAFE),
            onContainer = Color(0xFF4C1D95),
            ambientPrimaryGlow = Color(0x166D28D9),
            ambientSecondaryGlow = Color(0x108B5CF6)
        )
    }

    "CRIMSON_EMBER" -> if (isDark) {
        AccentPaletteSpec(
            primary = Color(0xFFC42B3E),
            onPrimary = Color.White,
            bright = Color(0xFFFCA5A5),
            container = Color(0xFF2D1419),
            onContainer = Color(0xFFFECDD3),
            ambientPrimaryGlow = Color(0x24C42B3E),
            ambientSecondaryGlow = Color(0x14FB7185)
        )
    } else {
        AccentPaletteSpec(
            primary = Color(0xFFB82336),
            onPrimary = Color.White,
            bright = Color(0xFF991B2C),
            container = Color(0xFFFCEAEF),
            onContainer = Color(0xFF7F1D29),
            ambientPrimaryGlow = Color(0x16B82336),
            ambientSecondaryGlow = Color(0x10E11D48)
        )
    }

    else -> if (isDark) { // QUEST_GOLD default
        AccentPaletteSpec(
            primary = MatteGold,
            onPrimary = ObsidianBg,
            bright = MatteGoldBright,
            container = MatteGoldContainer,
            onContainer = MatteGoldOnContainer,
            ambientPrimaryGlow = ObsidianAmbientBlueGlow,
            ambientSecondaryGlow = ObsidianAmbientGoldGlow
        )
    } else {
        AccentPaletteSpec(
            primary = MatteGoldLight,
            onPrimary = Color.White,
            bright = MatteGoldBrightLight,
            container = MatteGoldContainerLight,
            onContainer = MatteGoldOnContainerLight,
            ambientPrimaryGlow = AlabasterAmbientBlueGlow,
            ambientSecondaryGlow = AlabasterAmbientGoldGlow
        )
    }
}

