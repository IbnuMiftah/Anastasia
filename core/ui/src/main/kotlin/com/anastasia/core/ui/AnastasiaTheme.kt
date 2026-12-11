package com.anastasia.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Immutable
data class AnastasiaColors(
    val isDark: Boolean,
    val canvas: Color,
    val backdropGlowTop: Color,
    val backdropGlowBottom: Color,
    val glassFill: Color,
    val glassSheetFill: Color,
    val glassSheenTop: Color,
    val glassSheenBottom: Color,
    val borderHairline: Color,
    val borderLuminous: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val primaryFill: Color,
    val primaryOnFill: Color,
    val badgeFill: Color,
    val badgeText: Color,
    val highlightSelection: Color,
    val destructive: Color,
)

object AnastasiaSpacing {
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Screen = 16.dp
    val Large = 20.dp
    val ExtraLarge = 24.dp
}

object AnastasiaRadii {
    val Button = 10.dp
    val Input = 12.dp
    val Card = 16.dp
    val Sheet = 24.dp
    val Pill = 999.dp
}

private object PaletteHex {
    // Light mode (shadcn/ui Zinc porcelain + Liquid Glass)
    const val LIGHT_CANVAS = 0xFFF7F7F8L
    const val LIGHT_GLOW_TOP = 0xFFE8EEF7L
    const val LIGHT_GLOW_BOTTOM = 0xFFF4EFE6L
    const val LIGHT_GLASS_FILL = 0xB8FFFFFFL
    const val LIGHT_SHEET_FILL = 0xE6FFFFFFL
    const val LIGHT_SHEEN_TOP = 0xCCFFFFFFL
    const val LIGHT_SHEEN_BOTTOM = 0x1AFFFFFFL
    const val LIGHT_BORDER = 0xFFE4E4E7L
    const val LIGHT_BORDER_LUMINOUS = 0xE6FFFFFFL
    const val LIGHT_TEXT_PRIMARY = 0xFF09090BL
    const val LIGHT_TEXT_MUTED = 0xFF71717AL
    const val LIGHT_PRIMARY_FILL = 0xFF18181BL
    const val LIGHT_PRIMARY_ON_FILL = 0xFFFAFAFAL
    const val LIGHT_BADGE_FILL = 0xCCF4F4F5L
    const val LIGHT_BADGE_TEXT = 0xFF27272AL
    const val LIGHT_HIGHLIGHT = 0x33D97706L
    const val LIGHT_DESTRUCTIVE = 0xFFDC2626L

    // Dark mode (shadcn/ui Zinc obsidian + Liquid Glass)
    const val DARK_CANVAS = 0xFF09090BL
    const val DARK_GLOW_TOP = 0xFF171B26L
    const val DARK_GLOW_BOTTOM = 0xFF18161FL
    const val DARK_GLASS_FILL = 0xB318181BL
    const val DARK_SHEET_FILL = 0xE0141417L
    const val DARK_SHEEN_TOP = 0x1FFFFFFFL
    const val DARK_SHEEN_BOTTOM = 0x05FFFFFFL
    const val DARK_BORDER = 0xFF27272AL
    const val DARK_BORDER_LUMINOUS = 0x2EFFFFFFL
    const val DARK_TEXT_PRIMARY = 0xFFFAFAFAL
    const val DARK_TEXT_MUTED = 0xFFA1A1AAL
    const val DARK_PRIMARY_FILL = 0xFFFAFAFAL
    const val DARK_PRIMARY_ON_FILL = 0xFF09090BL
    const val DARK_BADGE_FILL = 0xCC27272AL
    const val DARK_BADGE_TEXT = 0xFFE4E4E7L
    const val DARK_HIGHLIGHT = 0x4DF59E0BL
    const val DARK_DESTRUCTIVE = 0xFFF87171L
}

private object TypeScale {
    const val HEADLINE_SP = 22
    const val HEADLINE_LINE_SP = 28
    const val TITLE_MEDIUM_SP = 16
    const val TITLE_MEDIUM_LINE_SP = 22
    const val TITLE_SMALL_SP = 14
    const val TITLE_SMALL_LINE_SP = 20
    const val BODY_LARGE_SP = 18
    const val BODY_LARGE_LINE_SP = 30
    const val BODY_MEDIUM_SP = 14
    const val BODY_MEDIUM_LINE_SP = 21
    const val BODY_SMALL_SP = 12
    const val BODY_SMALL_LINE_SP = 18
    const val LABEL_MEDIUM_SP = 12
    const val LABEL_MEDIUM_LINE_SP = 16
}

private val LightAnastasiaColors =
    AnastasiaColors(
        isDark = false,
        canvas = Color(PaletteHex.LIGHT_CANVAS),
        backdropGlowTop = Color(PaletteHex.LIGHT_GLOW_TOP),
        backdropGlowBottom = Color(PaletteHex.LIGHT_GLOW_BOTTOM),
        glassFill = Color(PaletteHex.LIGHT_GLASS_FILL),
        glassSheetFill = Color(PaletteHex.LIGHT_SHEET_FILL),
        glassSheenTop = Color(PaletteHex.LIGHT_SHEEN_TOP),
        glassSheenBottom = Color(PaletteHex.LIGHT_SHEEN_BOTTOM),
        borderHairline = Color(PaletteHex.LIGHT_BORDER),
        borderLuminous = Color(PaletteHex.LIGHT_BORDER_LUMINOUS),
        textPrimary = Color(PaletteHex.LIGHT_TEXT_PRIMARY),
        textMuted = Color(PaletteHex.LIGHT_TEXT_MUTED),
        primaryFill = Color(PaletteHex.LIGHT_PRIMARY_FILL),
        primaryOnFill = Color(PaletteHex.LIGHT_PRIMARY_ON_FILL),
        badgeFill = Color(PaletteHex.LIGHT_BADGE_FILL),
        badgeText = Color(PaletteHex.LIGHT_BADGE_TEXT),
        highlightSelection = Color(PaletteHex.LIGHT_HIGHLIGHT),
        destructive = Color(PaletteHex.LIGHT_DESTRUCTIVE),
    )

private val DarkAnastasiaColors =
    AnastasiaColors(
        isDark = true,
        canvas = Color(PaletteHex.DARK_CANVAS),
        backdropGlowTop = Color(PaletteHex.DARK_GLOW_TOP),
        backdropGlowBottom = Color(PaletteHex.DARK_GLOW_BOTTOM),
        glassFill = Color(PaletteHex.DARK_GLASS_FILL),
        glassSheetFill = Color(PaletteHex.DARK_SHEET_FILL),
        glassSheenTop = Color(PaletteHex.DARK_SHEEN_TOP),
        glassSheenBottom = Color(PaletteHex.DARK_SHEEN_BOTTOM),
        borderHairline = Color(PaletteHex.DARK_BORDER),
        borderLuminous = Color(PaletteHex.DARK_BORDER_LUMINOUS),
        textPrimary = Color(PaletteHex.DARK_TEXT_PRIMARY),
        textMuted = Color(PaletteHex.DARK_TEXT_MUTED),
        primaryFill = Color(PaletteHex.DARK_PRIMARY_FILL),
        primaryOnFill = Color(PaletteHex.DARK_PRIMARY_ON_FILL),
        badgeFill = Color(PaletteHex.DARK_BADGE_FILL),
        badgeText = Color(PaletteHex.DARK_BADGE_TEXT),
        highlightSelection = Color(PaletteHex.DARK_HIGHLIGHT),
        destructive = Color(PaletteHex.DARK_DESTRUCTIVE),
    )

private val AnastasiaTypography =
    Typography(
        headlineSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = TypeScale.HEADLINE_SP.sp,
                lineHeight = TypeScale.HEADLINE_LINE_SP.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = TypeScale.TITLE_MEDIUM_SP.sp,
                lineHeight = TypeScale.TITLE_MEDIUM_LINE_SP.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = TypeScale.TITLE_SMALL_SP.sp,
                lineHeight = TypeScale.TITLE_SMALL_LINE_SP.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = TypeScale.BODY_LARGE_SP.sp,
                lineHeight = TypeScale.BODY_LARGE_LINE_SP.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = TypeScale.BODY_MEDIUM_SP.sp,
                lineHeight = TypeScale.BODY_MEDIUM_LINE_SP.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = TypeScale.BODY_SMALL_SP.sp,
                lineHeight = TypeScale.BODY_SMALL_LINE_SP.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = TypeScale.LABEL_MEDIUM_SP.sp,
                lineHeight = TypeScale.LABEL_MEDIUM_LINE_SP.sp,
            ),
    )

private val LocalAnastasiaColors = staticCompositionLocalOf { LightAnastasiaColors }

object AnastasiaTheme {
    val colors: AnastasiaColors
        @Composable
        get() = LocalAnastasiaColors.current
}

@Composable
fun AnastasiaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val palette = if (darkTheme) DarkAnastasiaColors else LightAnastasiaColors
    val materialScheme =
        if (darkTheme) {
            darkColorScheme(
                primary = palette.primaryFill,
                onPrimary = palette.primaryOnFill,
                background = palette.canvas,
                onBackground = palette.textPrimary,
                surface = palette.glassFill,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.badgeFill,
                onSurfaceVariant = palette.textMuted,
                outline = palette.borderHairline,
                error = palette.destructive,
            )
        } else {
            lightColorScheme(
                primary = palette.primaryFill,
                onPrimary = palette.primaryOnFill,
                background = palette.canvas,
                onBackground = palette.textPrimary,
                surface = palette.glassFill,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.badgeFill,
                onSurfaceVariant = palette.textMuted,
                outline = palette.borderHairline,
                error = palette.destructive,
            )
        }

    CompositionLocalProvider(LocalAnastasiaColors provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AnastasiaTypography,
            content = content,
        )
    }
}
