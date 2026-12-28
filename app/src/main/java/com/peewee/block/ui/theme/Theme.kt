package com.peewee.block.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalAppTokens = staticCompositionLocalOf { ForestPinkTokens }

object AppTheme {
    val tokens: PaletteTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTokens.current
}

@Composable
fun PeeweeBlockTheme(
    palette: AppPalette = ACTIVE_PALETTE,
    content: @Composable () -> Unit
) {
    val tokens = paletteTokensFor(palette)
    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.accentContainer,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.warning,
            onTertiary = tokens.background,
            tertiaryContainer = tokens.warningBg,
            onTertiaryContainer = tokens.warning,
            error = tokens.error,
            onError = tokens.background,
            errorContainer = tokens.errorBg,
            onErrorContainer = tokens.error,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceSubtle,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.border
        )
    } else {
        lightColorScheme(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.accentContainer,
            onSecondaryContainer = tokens.textPrimary,
            tertiary = tokens.warning,
            onTertiary = tokens.surface,
            tertiaryContainer = tokens.warningBg,
            onTertiaryContainer = tokens.warning,
            error = tokens.error,
            onError = tokens.surface,
            errorContainer = tokens.errorBg,
            onErrorContainer = tokens.error,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceSubtle,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.border
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !tokens.isDark
            insetsController.isAppearanceLightNavigationBars = !tokens.isDark
        }
    }

    CompositionLocalProvider(LocalAppTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
