package com.peewee.block.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Switch the entire app's color system by changing this single line:
 *   AppPalette.ForestPink    -> Forest green + soft pink (dark)
 *   AppPalette.MidnightGold  -> Midnight navy + warm gold (dark)
 *   AppPalette.WarmTealCoral -> Warm off-white + deep teal + coral (light)
 */
val ACTIVE_PALETTE: AppPalette = AppPalette.ForestPink

enum class AppPalette {
    ForestPink,
    MidnightGold,
    WarmTealCoral
}

data class PaletteTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val error: Color,
    val errorBg: Color
)

// 1. Forest green + soft pink (calm dark)
val ForestPinkTokens = PaletteTokens(
    isDark = true,
    background = Color(0xFF0A1410),
    surface = Color(0xFF12211B),
    surfaceSubtle = Color(0xFF182C24),
    primary = Color(0xFF4FB882),
    onPrimary = Color(0xFF071A11),
    accent = Color(0xFFF09EC4),
    onAccent = Color(0xFF2B0E1D),
    accentContainer = Color(0xFF331B27),
    primaryContainer = Color(0xFF183628),
    onPrimaryContainer = Color(0xFFBFEFD5),
    textPrimary = Color(0xFFF2F7F4),
    textSecondary = Color(0xFFA6BBAE),
    border = Color(0xFF233B30),
    success = Color(0xFF5DC990),
    successBg = Color(0xFF142E22),
    warning = Color(0xFFE7BA6B),
    warningBg = Color(0xFF2D2516),
    error = Color(0xFFEC7A7A),
    errorBg = Color(0xFF311919)
)

// 2. Midnight navy + warm gold (editorial dark)
val MidnightGoldTokens = PaletteTokens(
    isDark = true,
    background = Color(0xFF0C121D),
    surface = Color(0xFF141D2D),
    surfaceSubtle = Color(0xFF1C273A),
    primary = Color(0xFF8AAEE0),
    onPrimary = Color(0xFF0C1829),
    accent = Color(0xFFE1BE7A),
    onAccent = Color(0xFF261C08),
    accentContainer = Color(0xFF2C2416),
    primaryContainer = Color(0xFF1D2E47),
    onPrimaryContainer = Color(0xFFD7E6FB),
    textPrimary = Color(0xFFF3F5F8),
    textSecondary = Color(0xFFA8B3C4),
    border = Color(0xFF263349),
    success = Color(0xFF66C295),
    successBg = Color(0xFF142B24),
    warning = Color(0xFFE1BE7A),
    warningBg = Color(0xFF2D2415),
    error = Color(0xFFE97F7F),
    errorBg = Color(0xFF311A1D)
)

// 3. Warm off-white + deep teal + coral (calm light)
val WarmTealCoralTokens = PaletteTokens(
    isDark = false,
    background = Color(0xFFF6F2EB),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDE7DC),
    primary = Color(0xFF0F5E5A),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFFD65E48),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFFBE7E2),
    primaryContainer = Color(0xFFDCEEEB),
    onPrimaryContainer = Color(0xFF0A3D3A),
    textPrimary = Color(0xFF1D2423),
    textSecondary = Color(0xFF5A6562),
    border = Color(0xFFDDD5C8),
    success = Color(0xFF166948),
    successBg = Color(0xFFDDF0E7),
    warning = Color(0xFF9C6014),
    warningBg = Color(0xFFFAEDD7),
    error = Color(0xFFB7362E),
    errorBg = Color(0xFFF9E2E0)
)

fun paletteTokensFor(palette: AppPalette): PaletteTokens = when (palette) {
    AppPalette.ForestPink -> ForestPinkTokens
    AppPalette.MidnightGold -> MidnightGoldTokens
    AppPalette.WarmTealCoral -> WarmTealCoralTokens
}
