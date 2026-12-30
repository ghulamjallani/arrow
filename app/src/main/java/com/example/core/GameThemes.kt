package com.example.core

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class GameThemePalette(
    val id: String,
    val name: String,
    val price: Int,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val boardBackground: Color,
    val boardGridDot: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val error: Color,
    val arrowColors: List<Color>,
    val isColorblindFriendly: Boolean = false
)

object GameThemes {

    val classicLight = GameThemePalette(
        id = "classic_bw",
        name = "Classic Minimal",
        price = 0,
        isDark = false,
        background = Color(0xFFFAFAF7),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEFEEE9),
        boardBackground = Color(0xFFF4F3EE),
        boardGridDot = Color(0xFFD9D8D2),
        primaryText = Color(0xFF202124),
        secondaryText = Color(0xFF737373),
        accent = Color(0xFF3568D4),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF32965D),
        error = Color(0xFFD94B4B),
        arrowColors = listOf(Color(0xFF202124))
    )

    val midnightDark = GameThemePalette(
        id = "midnight_dark",
        name = "Midnight Dark",
        price = 0,
        isDark = true,
        background = Color(0xFF15171B),
        surface = Color(0xFF1E2127),
        surfaceVariant = Color(0xFF23262B),
        boardBackground = Color(0xFF1B1E24),
        boardGridDot = Color(0xFF2E333B),
        primaryText = Color(0xFFF1F1F1),
        secondaryText = Color(0xFF9EA4B0),
        accent = Color(0xFF7398EF),
        onAccent = Color(0xFF0E1525),
        success = Color(0xFF4FB87C),
        error = Color(0xFFEC6B6B),
        arrowColors = listOf(Color(0xFFF1F1F1))
    )

    val oceanBlue = GameThemePalette(
        id = "ocean_blue",
        name = "Ocean Blue",
        price = 120,
        isDark = false,
        background = Color(0xFFF2F6FA),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE3ECF5),
        boardBackground = Color(0xFFEAF1F8),
        boardGridDot = Color(0xFFC7D8E8),
        primaryText = Color(0xFF14283D),
        secondaryText = Color(0xFF56708A),
        accent = Color(0xFF1B6CA8),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF228B6E),
        error = Color(0xFFD1495B),
        arrowColors = listOf(Color(0xFF14283D), Color(0xFF1B6CA8), Color(0xFF2C7DA0))
    )

    val forestGreen = GameThemePalette(
        id = "forest_green",
        name = "Forest Green",
        price = 140,
        isDark = false,
        background = Color(0xFFF4F7F3),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE4ECE2),
        boardBackground = Color(0xFFECF2EA),
        boardGridDot = Color(0xFFC9D9C6),
        primaryText = Color(0xFF1F3022),
        secondaryText = Color(0xFF5B6E5E),
        accent = Color(0xFF2E7D4F),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF2E7D4F),
        error = Color(0xFFC94A4A),
        arrowColors = listOf(Color(0xFF1F3022), Color(0xFF2E7D4F), Color(0xFF4C6A4D))
    )

    val pastel = GameThemePalette(
        id = "pastel",
        name = "Soft Pastel",
        price = 160,
        isDark = false,
        background = Color(0xFFFAF6F4),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF1EAE6),
        boardBackground = Color(0xFFF5EFEA),
        boardGridDot = Color(0xFFE0D5CE),
        primaryText = Color(0xFF332E2C),
        secondaryText = Color(0xFF7B716C),
        accent = Color(0xFF5B7DB1),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF4E9A76),
        error = Color(0xFFD36B6B),
        arrowColors = listOf(
            Color(0xFF4F6D9A),
            Color(0xFFC46D6D),
            Color(0xFF5E9375),
            Color(0xFFC68B59),
            Color(0xFF6B7B8C)
        )
    )

    val neonArcade = GameThemePalette(
        id = "neon_arcade",
        name = "Arcade Dark",
        price = 220,
        isDark = true,
        background = Color(0xFF111317),
        surface = Color(0xFF191D24),
        surfaceVariant = Color(0xFF222731),
        boardBackground = Color(0xFF151920),
        boardGridDot = Color(0xFF2A313E),
        primaryText = Color(0xFFF4F6FA),
        secondaryText = Color(0xFF919BAC),
        accent = Color(0xFF2DD4BF),
        onAccent = Color(0xFF0A1F1C),
        success = Color(0xFF34D399),
        error = Color(0xFFFB7185),
        arrowColors = listOf(
            Color(0xFF2DD4BF),
            Color(0xFFF59E0B),
            Color(0xFF60A5FA),
            Color(0xFFFB7185),
            Color(0xFFA3E635)
        )
    )

    val woodenBoard = GameThemePalette(
        id = "wooden",
        name = "Warm Wood",
        price = 240,
        isDark = false,
        background = Color(0xFFF4EDE2),
        surface = Color(0xFFFCF8F2),
        surfaceVariant = Color(0xFFE7DAC6),
        boardBackground = Color(0xFFEBDFCC),
        boardGridDot = Color(0xFFD1BF9F),
        primaryText = Color(0xFF33261A),
        secondaryText = Color(0xFF705D49),
        accent = Color(0xFF8C5A2B),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF3A7D44),
        error = Color(0xFFB84339),
        arrowColors = listOf(Color(0xFF3E2C1E), Color(0xFF6E4728), Color(0xFF4F463D))
    )

    val retro = GameThemePalette(
        id = "retro",
        name = "Retro Print",
        price = 200,
        isDark = false,
        background = Color(0xFFF3EFE6),
        surface = Color(0xFFFAF7F0),
        surfaceVariant = Color(0xFFE5DFD1),
        boardBackground = Color(0xFFEAE4D6),
        boardGridDot = Color(0xFFCBC3B0),
        primaryText = Color(0xFF242320),
        secondaryText = Color(0xFF68645B),
        accent = Color(0xFFC85A32),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF2F7A5E),
        error = Color(0xFFB83B3B),
        arrowColors = listOf(Color(0xFF264653), Color(0xFFC85A32), Color(0xFF2A9D8F), Color(0xFFB58328))
    )

    val monochrome = GameThemePalette(
        id = "monochrome",
        name = "Ink Mono",
        price = 100,
        isDark = false,
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF7F7F7),
        surfaceVariant = Color(0xFFEEEEEE),
        boardBackground = Color(0xFFF5F5F5),
        boardGridDot = Color(0xFFD4D4D4),
        primaryText = Color(0xFF111111),
        secondaryText = Color(0xFF666666),
        accent = Color(0xFF111111),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF2E7D4F),
        error = Color(0xFFC63B3B),
        arrowColors = listOf(Color(0xFF111111))
    )

    val colorful = GameThemePalette(
        id = "colorful",
        name = "Colorful Flow",
        price = 180,
        isDark = false,
        background = Color(0xFFFAFAF7),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEFEEE9),
        boardBackground = Color(0xFFF3F2EC),
        boardGridDot = Color(0xFFD7D6CE),
        primaryText = Color(0xFF202124),
        secondaryText = Color(0xFF6C6F75),
        accent = Color(0xFF3568D4),
        onAccent = Color(0xFFFFFFFF),
        success = Color(0xFF32965D),
        error = Color(0xFFD94B4B),
        arrowColors = listOf(
            Color(0xFF0072B2), // Okabe-Ito colorblind-safe palette
            Color(0xFFD55E00),
            Color(0xFF009E73),
            Color(0xFF2B2D42),
            Color(0xFFC48600),
            Color(0xFF3568D4)
        ),
        isColorblindFriendly = true
    )

    val all: List<GameThemePalette> = listOf(
        classicLight,
        midnightDark,
        oceanBlue,
        forestGreen,
        pastel,
        neonArcade,
        woodenBoard,
        retro,
        monochrome,
        colorful
    )

    fun byId(id: String): GameThemePalette = all.firstOrNull { it.id == id } ?: classicLight

    fun resolve(themeId: String, themeMode: ThemeMode, systemDark: Boolean, highContrast: Boolean): GameThemePalette {
        val chosen = byId(themeId)
        val palette = when (themeMode) {
            ThemeMode.SYSTEM -> if (systemDark && !chosen.isDark && chosen.id == "classic_bw") midnightDark else chosen
            ThemeMode.DARK -> if (!chosen.isDark && chosen.id == "classic_bw") midnightDark else chosen
            ThemeMode.LIGHT -> if (chosen.isDark && chosen.id == "midnight_dark") classicLight else chosen
        }
        return if (highContrast) {
            if (palette.isDark) {
                palette.copy(
                    background = Color(0xFF0B0C0E),
                    boardBackground = Color(0xFF101216),
                    primaryText = Color(0xFFFFFFFF),
                    secondaryText = Color(0xFFD0D4DC),
                    arrowColors = listOf(Color(0xFFFFFFFF))
                )
            } else {
                palette.copy(
                    background = Color(0xFFFFFFFF),
                    boardBackground = Color(0xFFF6F6F6),
                    primaryText = Color(0xFF000000),
                    secondaryText = Color(0xFF3A3A3A),
                    arrowColors = listOf(Color(0xFF000000))
                )
            }
        } else {
            palette
        }
    }
}
