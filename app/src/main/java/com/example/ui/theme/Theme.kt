package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalAppColors = staticCompositionLocalOf { lightAppColors() }
val LocalAppTextStyles = staticCompositionLocalOf { AppTextStyles }
val LocalReduceMotion = staticCompositionLocalOf { false }

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object FileManagerThemeTokens {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val typography: FileManagerTextStyles
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTextStyles.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current
}

@Composable
fun FileManagerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentOption: AccentOption = AccentOption.ORANGE,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val appColors = if (useDark) darkAppColors(accentOption) else lightAppColors(accentOption)

    val m3Scheme = if (useDark) {
        darkColorScheme(
            primary = appColors.accent,
            onPrimary = Color.White,
            secondary = appColors.accent,
            background = appColors.background,
            onBackground = appColors.textPrimary,
            surface = appColors.surface,
            onSurface = appColors.textPrimary,
            surfaceVariant = appColors.surfaceMuted,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.divider,
            error = appColors.destructive,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = appColors.accent,
            onPrimary = Color.White,
            secondary = appColors.accent,
            background = appColors.background,
            onBackground = appColors.textPrimary,
            surface = appColors.surface,
            onSurface = appColors.textPrimary,
            surfaceVariant = appColors.surfaceMuted,
            onSurfaceVariant = appColors.textSecondary,
            outline = appColors.divider,
            error = appColors.destructive,
            onError = Color.White
        )
    }

    CompositionLocalProvider(
        LocalAppColors provides appColors,
        LocalAppTextStyles provides AppTextStyles,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppMaterialTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
