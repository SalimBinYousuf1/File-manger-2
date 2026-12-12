package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AccentOption(val label: String, val lightColor: Color, val darkColor: Color) {
    ORANGE("Orange", Color(0xFFFF9500), Color(0xFFFF9F0A)),
    BLUE("Blue", Color(0xFF2F7BF6), Color(0xFF409CFF)),
    GREEN("Green", Color(0xFF2DBE60), Color(0xFF30D158)),
    PURPLE("Purple", Color(0xFF7C5CF5), Color(0xFF9E8CFF))
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val searchFieldFill: Color,
    val fieldSoft: Color,
    val selectedRow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textSecondaryAccessible: Color,
    val textTertiary: Color,
    val divider: Color,
    val accent: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val accentSoft: Color,
    val accentTint: Color,
    val toggleOff: Color,
    val destructive: Color,
    val folderYellow: Color,
    val folderYellowBottom: Color,
    val folderYellowDark: Color,
    val typeImage: Color,
    val typeImageGreen: Color,
    val typeVideo: Color,
    val typeVideoBlue: Color,
    val typeVideoRed: Color,
    val typeDocument: Color,
    val typePdf: Color,
    val typeAudio: Color,
    val typeApps: Color,
    val typeSpreadsheet: Color,
    val typeArchive: Color,
    val typeOther: Color,
    val typeBlack: Color,
    val scrimDim: Color,
    val pillDark: Color,
    val wavePrimary: Color,
    val waveAccent: Color
)

fun lightAppColors(accentOption: AccentOption = AccentOption.ORANGE): AppColors {
    val accent = accentOption.lightColor
    val gradStart = when (accentOption) {
        AccentOption.ORANGE -> Color(0xFFFFA640)
        AccentOption.BLUE -> Color(0xFF5296FF)
        AccentOption.GREEN -> Color(0xFF48D57A)
        AccentOption.PURPLE -> Color(0xFF967AFF)
    }
    val gradEnd = when (accentOption) {
        AccentOption.ORANGE -> Color(0xFFFF8200)
        AccentOption.BLUE -> Color(0xFF1F66E0)
        AccentOption.GREEN -> Color(0xFF23A851)
        AccentOption.PURPLE -> Color(0xFF6747E0)
    }
    val soft = if (accentOption == AccentOption.ORANGE) Color(0xFFFFF1DF) else accent.copy(alpha = 0.12f)
    val selected = if (accentOption == AccentOption.ORANGE) Color(0xFFFFF0E0) else accent.copy(alpha = 0.12f)
    return AppColors(
        isDark = false,
        background = Color(0xFFF2F2F7),
        surface = Color(0xFFFFFFFF),
        surfaceMuted = Color(0xFFE9E9EE),
        searchFieldFill = Color(0xFFE9E9EE),
        fieldSoft = Color(0xFFF2F2F6),
        selectedRow = selected,
        textPrimary = Color(0xFF0B0B0F),
        textSecondary = Color(0xFF8A8A93),
        textSecondaryAccessible = Color(0xFF6E6E78),
        textTertiary = Color(0xFFB9B9C2),
        divider = Color(0xFFE4E4EA),
        accent = accent,
        accentGradientStart = gradStart,
        accentGradientEnd = gradEnd,
        accentSoft = soft,
        accentTint = soft,
        toggleOff = Color(0xFFE5E5EA),
        destructive = Color(0xFFFF3B30),
        folderYellow = Color(0xFFFFCB45),
        folderYellowBottom = Color(0xFFF7AE1C),
        folderYellowDark = Color(0xFFF5A623),
        typeImage = Color(0xFFFF9500),
        typeImageGreen = Color(0xFF2DBE60),
        typeVideo = Color(0xFF7C5CF5),
        typeVideoBlue = Color(0xFF2F7BF6),
        typeVideoRed = Color(0xFFFF3B30),
        typeDocument = Color(0xFF2F7BF6),
        typePdf = Color(0xFFFF9500),
        typeAudio = Color(0xFF7B5CFA),
        typeApps = Color(0xFF2DBE60),
        typeSpreadsheet = Color(0xFF2DBE60),
        typeArchive = Color(0xFF8A8A93),
        typeOther = Color(0xFF8A8A93),
        typeBlack = Color(0xFF0B0B0F),
        scrimDim = Color(0x66000000),
        pillDark = Color(0xD92B3550),
        wavePrimary = Color(0x99FFFFFF),
        waveAccent = Color(0x59E5E5EA)
    )
}

fun darkAppColors(accentOption: AccentOption = AccentOption.ORANGE): AppColors {
    val accent = accentOption.darkColor
    val gradStart = when (accentOption) {
        AccentOption.ORANGE -> Color(0xFFFFA640)
        AccentOption.BLUE -> Color(0xFF5296FF)
        AccentOption.GREEN -> Color(0xFF48D57A)
        AccentOption.PURPLE -> Color(0xFF967AFF)
    }
    val gradEnd = when (accentOption) {
        AccentOption.ORANGE -> Color(0xFFFF8200)
        AccentOption.BLUE -> Color(0xFF1F66E0)
        AccentOption.GREEN -> Color(0xFF23A851)
        AccentOption.PURPLE -> Color(0xFF6747E0)
    }
    val selected = if (accentOption == AccentOption.ORANGE) Color(0xFF3A2A17) else accent.copy(alpha = 0.22f)
    return AppColors(
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF1C1C1E),
        surfaceMuted = Color(0xFF2C2C2E),
        searchFieldFill = Color(0xFF2C2C2E),
        fieldSoft = Color(0xFF1C1C1E),
        selectedRow = selected,
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF8E8E93),
        textSecondaryAccessible = Color(0xFFA0A0A8),
        textTertiary = Color(0xFF48484A),
        divider = Color(0xFF38383A),
        accent = accent,
        accentGradientStart = gradStart,
        accentGradientEnd = gradEnd,
        accentSoft = selected,
        accentTint = selected,
        toggleOff = Color(0xFF39393D),
        destructive = Color(0xFFFF453A),
        folderYellow = Color(0xFFFFCB45),
        folderYellowBottom = Color(0xFFF7AE1C),
        folderYellowDark = Color(0xFFF5A623),
        typeImage = Color(0xFFFF9500),
        typeImageGreen = Color(0xFF2DBE60),
        typeVideo = Color(0xFF7C5CF5),
        typeVideoBlue = Color(0xFF2F7BF6),
        typeVideoRed = Color(0xFFFF3B30),
        typeDocument = Color(0xFF2F7BF6),
        typePdf = Color(0xFFFF9500),
        typeAudio = Color(0xFF7B5CFA),
        typeApps = Color(0xFF2DBE60),
        typeSpreadsheet = Color(0xFF2DBE60),
        typeArchive = Color(0xFF8E8E93),
        typeOther = Color(0xFF8E8E93),
        typeBlack = Color(0xFFFFFFFF),
        scrimDim = Color(0x66000000),
        pillDark = Color(0xD92B3550),
        wavePrimary = Color(0x991C1C1E),
        waveAccent = Color(0x591C1C1E)
    )
}
