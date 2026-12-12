package com.anastasia.core.ui

import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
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
    val ink: Color,
    val muted: Color,
    val soft: Color,
    val line: Color,
    val dockInactive: Color,
    val glassWash: Color,
    val highlightSelection: Color,
    val heroBackground: Color,
    val heroScrimStart: Color,
    val heroScrimMid: Color,
    val heroButtonFill: Color,
    val paper: Color,
    val night: Color,
    val destructive: Color,
    val jacketPalette: List<Color>,
)

object AnastasiaSpacing {
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Screen = 22.dp
    val Large = 24.dp
}

object AnastasiaRadii {
    val JacketSmall = 4.dp
    val Jacket = 7.dp
    val Tile = 17.dp
    val Hero = 25.dp
    val Sheet = 32.dp
    val Pill = 100.dp
}

private const val EASE_CONTROL_X1 = 0.2f
private const val EASE_CONTROL_Y1 = 0.78f
private const val EASE_CONTROL_X2 = 0.22f

object AnastasiaMotion {
    val Ease = CubicBezierEasing(EASE_CONTROL_X1, EASE_CONTROL_Y1, EASE_CONTROL_X2, 1f)
}

object AnastasiaFonts {
    val Roman: FontFamily = FontFamily(Font(R.font.newsreader))
    val Sans: FontFamily =
        FontFamily(
            Font(R.font.inter),
            Font(R.font.inter5, FontWeight.Medium),
            Font(R.font.inter6, FontWeight.SemiBold),
        )
}

private object PaletteHex {
    const val LIGHT_INK = 0xFF101012L
    const val LIGHT_MUTED = 0xFF727278L
    const val LIGHT_SOFT = 0xFFF4F4F5L
    const val LIGHT_DOCK_INACTIVE = 0xFF59595EL
    const val LIGHT_GLASS_WASH = 0xFFF5F5F7L
    const val LIGHT_HIGHLIGHT = 0xFFFFE3A3L
    const val LIGHT_DESTRUCTIVE = 0xFFDC2626L

    const val DARK_INK = 0xFFF7F7F8L
    const val DARK_MUTED = 0xFFAAA9B1L
    const val DARK_SOFT = 0xFF1A1A1DL
    const val DARK_DOCK_INACTIVE = 0xFFC2C2C6L
    const val DARK_GLASS_WASH = 0xFF1C1C20L
    const val DARK_HIGHLIGHT = 0xFF6E562DL
    const val DARK_DESTRUCTIVE = 0xFFEF4444L

    const val HERO_BG = 0xFF0B1E29L
    const val HERO_SCRIM_START = 0xFF051C2BL
    const val HERO_SCRIM_MID = 0xFF061C29L
    const val HERO_BTN = 0xFF132631L

    const val JACKET_PINE = 0xFF395C51L
    const val JACKET_SLATE = 0xFF30586EL
    const val JACKET_PLUM = 0xFF80505BL
    const val JACKET_DEEP = 0xFF24454DL
    const val JACKET_OCHRE = 0xFF6C4F3DL
    const val JACKET_INDIGO = 0xFF343B59L
}

private val SharedJacketPalette =
    listOf(
        Color(PaletteHex.JACKET_PINE),
        Color(PaletteHex.JACKET_SLATE),
        Color(PaletteHex.JACKET_PLUM),
        Color(PaletteHex.JACKET_DEEP),
        Color(PaletteHex.JACKET_OCHRE),
        Color(PaletteHex.JACKET_INDIGO),
    )

private val LightAnastasiaColors =
    AnastasiaColors(
        isDark = false,
        canvas = Color.White,
        ink = Color(PaletteHex.LIGHT_INK),
        muted = Color(PaletteHex.LIGHT_MUTED),
        soft = Color(PaletteHex.LIGHT_SOFT),
        line = Color(PaletteHex.LIGHT_INK).copy(alpha = 0.105f),
        dockInactive = Color(PaletteHex.LIGHT_DOCK_INACTIVE),
        glassWash = Color(PaletteHex.LIGHT_GLASS_WASH),
        highlightSelection = Color(PaletteHex.LIGHT_HIGHLIGHT),
        heroBackground = Color(PaletteHex.HERO_BG),
        heroScrimStart = Color(PaletteHex.HERO_SCRIM_START),
        heroScrimMid = Color(PaletteHex.HERO_SCRIM_MID),
        heroButtonFill = Color(PaletteHex.HERO_BTN),
        paper = Color.White,
        night = Color.Black,
        destructive = Color(PaletteHex.LIGHT_DESTRUCTIVE),
        jacketPalette = SharedJacketPalette,
    )

private val DarkAnastasiaColors =
    AnastasiaColors(
        isDark = true,
        canvas = Color.Black,
        ink = Color(PaletteHex.DARK_INK),
        muted = Color(PaletteHex.DARK_MUTED),
        soft = Color(PaletteHex.DARK_SOFT),
        line = Color(PaletteHex.DARK_INK).copy(alpha = 0.105f),
        dockInactive = Color(PaletteHex.DARK_DOCK_INACTIVE),
        glassWash = Color(PaletteHex.DARK_GLASS_WASH),
        highlightSelection = Color(PaletteHex.DARK_HIGHLIGHT),
        heroBackground = Color(PaletteHex.HERO_BG),
        heroScrimStart = Color(PaletteHex.HERO_SCRIM_START),
        heroScrimMid = Color(PaletteHex.HERO_SCRIM_MID),
        heroButtonFill = Color(PaletteHex.HERO_BTN),
        paper = Color.White,
        night = Color.Black,
        destructive = Color(PaletteHex.DARK_DESTRUCTIVE),
        jacketPalette = SharedJacketPalette,
    )

private val AnastasiaTypography =
    Typography(
        headlineSmall =
            TextStyle(
                fontFamily = AnastasiaFonts.Roman,
                fontWeight = FontWeight.Normal,
                fontSize = 30.sp,
                lineHeight = 33.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = AnastasiaFonts.Sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = AnastasiaFonts.Sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = AnastasiaFonts.Roman,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp,
                lineHeight = 31.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = AnastasiaFonts.Sans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = AnastasiaFonts.Sans,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = AnastasiaFonts.Sans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
    )

val LocalAnastasiaColors = staticCompositionLocalOf { LightAnastasiaColors }
val LocalGlassBackdrop = staticCompositionLocalOf<GraphicsLayer?> { null }
val LocalStillPreview = staticCompositionLocalOf { false }

object AnastasiaTheme {
    val colors: AnastasiaColors
        @Composable get() = LocalAnastasiaColors.current
}

@Composable
fun AnastasiaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    stillPreview: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val palette = if (isDark) DarkAnastasiaColors else LightAnastasiaColors
    val materialScheme =
        if (isDark) {
            darkColorScheme(
                primary = palette.ink,
                onPrimary = palette.canvas,
                background = palette.canvas,
                surface = palette.soft,
                onBackground = palette.ink,
                onSurface = palette.ink,
                error = palette.destructive,
            )
        } else {
            lightColorScheme(
                primary = palette.ink,
                onPrimary = palette.canvas,
                background = palette.canvas,
                surface = palette.soft,
                onBackground = palette.ink,
                onSurface = palette.ink,
                error = palette.destructive,
            )
        }

    CompositionLocalProvider(
        LocalAnastasiaColors provides palette,
        LocalStillPreview provides stillPreview,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AnastasiaTypography,
            content = content,
        )
    }
}
