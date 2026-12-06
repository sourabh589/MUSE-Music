package com.syvra.music.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.syvra.music.data.local.SyvraAppTheme
import com.syvra.music.data.local.UiSurfaceStyle

@Immutable
data class SyvraGlassColors(
    val isDark: Boolean,
    val isMatte: Boolean = false,
    val canvas: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val barFrostedFill: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val borderTopLeft: Color,
    val borderBottomRight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val ambientPrimary: Color,
    val ambientSecondary: Color,
    val danger: Color
)

val LocalSyvraGlass = staticCompositionLocalOf {
    SyvraGlassColors(
        isDark = true,
        canvas = Color(0xFF08070D),
        glassFill = Color(0xFF14121E),
        glassFillElevated = Color(0xFF1D1A2B),
        barFrostedFill = Color(0xF013111D),
        specularTop = Color(0x16FFFFFF),
        specularBottom = Color(0x04FFFFFF),
        borderTopLeft = Color(0x2EFFFFFF),
        borderBottomRight = Color(0x0DFFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFA8A3B8),
        accent = Color(0xFFA855F7),
        ambientPrimary = Color(0xFFA855F7),
        ambientSecondary = Color(0xFFEC4899),
        danger = Color(0xFFF87171)
    )
}

private val SyvraTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

@Composable
fun SyvraTheme(
    appTheme: SyvraAppTheme,
    uiSurfaceStyle: UiSurfaceStyle = UiSurfaceStyle.LIQUID_GLASS,
    customAccentArgb: Long?,
    lightMode: Boolean,
    dynamicAccent: Color?,
    dynamicSecondary: Color?,
    content: @Composable () -> Unit
) {
    val targetAccent = dynamicAccent
        ?: customAccentArgb?.let { Color(it) }
        ?: Color(appTheme.accentHex)
    val targetSecondary = dynamicSecondary ?: Color(appTheme.secondaryHex)

    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 450),
        label = "accent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 450),
        label = "secondary"
    )

    val isMatte = uiSurfaceStyle == UiSurfaceStyle.MATTE_GLASS
    val glassColors = if (!lightMode) {
        val bg = Color(appTheme.bgHex)
        val card = Color(appTheme.cardHex)
        SyvraGlassColors(
            isDark = true,
            isMatte = isMatte,
            canvas = bg,
            glassFill = if (isMatte) card.copy(alpha = 0.96f) else card.copy(alpha = 0.86f),
            glassFillElevated = if (isMatte) card else card.copy(alpha = 0.95f),
            barFrostedFill = if (isMatte) card else card.copy(alpha = 0.94f),
            specularTop = if (isMatte) Color.Transparent else Color(0x14FFFFFF),
            specularBottom = if (isMatte) Color.Transparent else Color(0x03FFFFFF),
            borderTopLeft = if (isMatte) Color(0x1AFFFFFF) else Color(0x2BFFFFFF),
            borderBottomRight = if (isMatte) Color(0x1AFFFFFF) else Color(0x0EFFFFFF),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFA6A8B8),
            accent = animatedAccent,
            ambientPrimary = animatedAccent,
            ambientSecondary = animatedSecondary,
            danger = Color(0xFFF87171)
        )
    } else {
        SyvraGlassColors(
            isDark = false,
            isMatte = isMatte,
            canvas = Color(0xFFF2F4F8),
            glassFill = if (isMatte) Color(0xFFF9FAFC) else Color(0xE8FFFFFF),
            glassFillElevated = if (isMatte) Color.White else Color(0xFAFFFFFF),
            barFrostedFill = if (isMatte) Color.White else Color(0xF5FFFFFF),
            specularTop = if (isMatte) Color.Transparent else Color(0xCCFFFFFF),
            specularBottom = if (isMatte) Color.Transparent else Color(0x77FFFFFF),
            borderTopLeft = if (isMatte) Color(0x1F0F172A) else Color(0xFFFFFFFF),
            borderBottomRight = if (isMatte) Color(0x1F0F172A) else Color(0x26475569),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            accent = animatedAccent,
            ambientPrimary = animatedAccent,
            ambientSecondary = animatedSecondary,
            danger = Color(0xFFDC2626)
        )
    }

    val materialScheme = if (!lightMode) {
        darkColorScheme(
            primary = animatedAccent,
            onPrimary = Color(0xFF09080F),
            background = glassColors.canvas,
            surface = Color(appTheme.cardHex),
            onBackground = glassColors.textPrimary,
            onSurface = glassColors.textPrimary,
            onSurfaceVariant = glassColors.textSecondary
        )
    } else {
        lightColorScheme(
            primary = animatedAccent,
            onPrimary = Color.White,
            background = glassColors.canvas,
            surface = Color.White,
            onBackground = glassColors.textPrimary,
            onSurface = glassColors.textPrimary,
            onSurfaceVariant = glassColors.textSecondary
        )
    }

    CompositionLocalProvider(LocalSyvraGlass provides glassColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = SyvraTypography,
            content = content
        )
    }
}
