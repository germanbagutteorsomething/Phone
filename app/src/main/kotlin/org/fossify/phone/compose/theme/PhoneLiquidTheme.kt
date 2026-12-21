package org.fossify.phone.compose.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.phone.R
import org.fossify.phone.extensions.config

private val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

private val BodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
)

@Immutable
data class PhoneThemeColors(
    val isDark: Boolean,
    val background: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outlineVariant: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderHighlight: Color,
    val glassBorderSubtle: Color,
    val incomingCall: Color = Color(0xFF2ECC71),
    val outgoingCall: Color = Color(0xFF38BDF8),
    val missedCall: Color = Color(0xFFFF4D6D),
    val danger: Color = Color(0xFFEF4444),
    val fontScale: Float = 1f,
)

val LocalPhoneColors = staticCompositionLocalOf {
    PhoneThemeColors(
        isDark = true,
        background = Color(0xFF0A101B),
        textPrimary = Color(0xFFF3F6FB),
        textSecondary = Color(0xFFA8B3C5),
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF06131F),
        primaryContainer = Color(0xFF133854),
        onPrimaryContainer = Color(0xFFC7E7FF),
        secondaryContainer = Color(0xFF1C2B3F),
        onSecondaryContainer = Color(0xFFD6E3FF),
        surfaceContainerLowest = Color(0xFF060A12),
        surfaceContainerLow = Color(0xFF0F1726),
        surfaceContainer = Color(0xFF141F32),
        surfaceContainerHigh = Color(0xFF1B2940),
        surfaceContainerHighest = Color(0xFF233452),
        outlineVariant = Color(0x38FFFFFF),
        glassSurface = Color(0x9E1B2940),
        glassSurfaceElevated = Color(0xB8233452),
        glassBorderHighlight = Color(0x4DFFFFFF),
        glassBorderSubtle = Color(0x1FFFFFFF),
    )
}

fun Context.readPhoneThemeColors(): PhoneThemeColors {
    val bgInt = getProperBackgroundColor()
    val textInt = getProperTextColor()
    val primaryInt = getProperPrimaryColor()
    val bgLum = ColorUtils.calculateLuminance(bgInt)
    val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val isDark = bgLum < 0.45 || (bgLum == 0.0 && isSystemDark)

    val onPrimaryInt = if (ColorUtils.calculateLuminance(primaryInt) > 0.5) {
        android.graphics.Color.BLACK
    } else {
        android.graphics.Color.WHITE
    }

    val fontScale = when (config.fontSize) {
        FONT_SIZE_SMALL -> 0.88f
        FONT_SIZE_LARGE -> 1.12f
        FONT_SIZE_EXTRA_LARGE -> 1.24f
        else -> 1f
    }

    val primaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, primaryInt, 0.28f))
    } else {
        Color(ColorUtils.blendARGB(0xFFFFFFFF.toInt(), primaryInt, 0.20f))
    }

    val onPrimaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(0xFFFFFFFF.toInt(), primaryInt, 0.75f))
    } else {
        Color(ColorUtils.blendARGB(0xFF000000.toInt(), primaryInt, 0.85f))
    }

    val secondaryContainer = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFF4B607E.toInt(), 0.35f))
    } else {
        Color(ColorUtils.blendARGB(0xFFFFFFFF.toInt(), 0xFF5B718E.toInt(), 0.16f))
    }

    val onSecondaryContainer = if (isDark) Color(0xFFD6E3FF) else Color(0xFF13253B)

    val surfaceContainerLowest = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFF000000.toInt(), 0.35f))
    } else {
        Color(0xFFFFFFFF)
    }

    val surfaceContainerLow = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFFFFFFFF.toInt(), 0.04f))
    } else {
        Color(ColorUtils.blendARGB(bgInt, 0xFF000000.toInt(), 0.03f))
    }

    val surfaceContainer = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFFFFFFFF.toInt(), 0.08f))
    } else {
        Color(ColorUtils.blendARGB(bgInt, 0xFF000000.toInt(), 0.06f))
    }

    val surfaceContainerHigh = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFFFFFFFF.toInt(), 0.13f))
    } else {
        Color(ColorUtils.blendARGB(bgInt, 0xFF000000.toInt(), 0.09f))
    }

    val surfaceContainerHighest = if (isDark) {
        Color(ColorUtils.blendARGB(bgInt, 0xFFFFFFFF.toInt(), 0.19f))
    } else {
        Color(ColorUtils.blendARGB(bgInt, 0xFF000000.toInt(), 0.14f))
    }

    val outlineVariant = if (isDark) Color(0x38FFFFFF) else Color(0x2E000000)

    val glassSurface = if (isDark) surfaceContainerHigh.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.82f)
    val glassSurfaceElevated = if (isDark) surfaceContainerHighest.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.94f)
    val glassBorderHighlight = if (isDark) Color(0x52FFFFFF) else Color(0x8AFFFFFF)
    val glassBorderSubtle = if (isDark) Color(0x24FFFFFF) else Color(0x1F000000)

    return PhoneThemeColors(
        isDark = isDark,
        background = Color(bgInt),
        textPrimary = Color(textInt),
        textSecondary = Color(textInt).copy(alpha = 0.68f),
        primary = Color(primaryInt),
        onPrimary = Color(onPrimaryInt),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outlineVariant = outlineVariant,
        glassSurface = glassSurface,
        glassSurfaceElevated = glassSurfaceElevated,
        glassBorderHighlight = glassBorderHighlight,
        glassBorderSubtle = glassBorderSubtle,
        fontScale = fontScale,
    )
}

private val PhoneShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(38.dp),
)

@Composable
fun PhoneLiquidTheme(
    themeVersion: Int = 0,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val phoneColors = androidx.compose.runtime.remember(themeVersion) {
        context.readPhoneThemeColors()
    }

    val colorScheme = if (phoneColors.isDark) {
        darkColorScheme(
            primary = phoneColors.primary,
            onPrimary = phoneColors.onPrimary,
            primaryContainer = phoneColors.primaryContainer,
            onPrimaryContainer = phoneColors.onPrimaryContainer,
            secondaryContainer = phoneColors.secondaryContainer,
            onSecondaryContainer = phoneColors.onSecondaryContainer,
            background = phoneColors.background,
            onBackground = phoneColors.textPrimary,
            surface = phoneColors.surfaceContainer,
            onSurface = phoneColors.textPrimary,
            surfaceVariant = phoneColors.surfaceContainerHigh,
            onSurfaceVariant = phoneColors.textSecondary,
            surfaceContainerLowest = phoneColors.surfaceContainerLowest,
            surfaceContainerLow = phoneColors.surfaceContainerLow,
            surfaceContainer = phoneColors.surfaceContainer,
            surfaceContainerHigh = phoneColors.surfaceContainerHigh,
            surfaceContainerHighest = phoneColors.surfaceContainerHighest,
            outlineVariant = phoneColors.outlineVariant,
            error = phoneColors.danger,
        )
    } else {
        lightColorScheme(
            primary = phoneColors.primary,
            onPrimary = phoneColors.onPrimary,
            primaryContainer = phoneColors.primaryContainer,
            onPrimaryContainer = phoneColors.onPrimaryContainer,
            secondaryContainer = phoneColors.secondaryContainer,
            onSecondaryContainer = phoneColors.onSecondaryContainer,
            background = phoneColors.background,
            onBackground = phoneColors.textPrimary,
            surface = phoneColors.surfaceContainer,
            onSurface = phoneColors.textPrimary,
            surfaceVariant = phoneColors.surfaceContainerHigh,
            onSurfaceVariant = phoneColors.textSecondary,
            surfaceContainerLowest = phoneColors.surfaceContainerLowest,
            surfaceContainerLow = phoneColors.surfaceContainerLow,
            surfaceContainer = phoneColors.surfaceContainer,
            surfaceContainerHigh = phoneColors.surfaceContainerHigh,
            surfaceContainerHighest = phoneColors.surfaceContainerHighest,
            outlineVariant = phoneColors.outlineVariant,
            error = phoneColors.danger,
        )
    }

    val scale = phoneColors.fontScale
    val typography = Typography(
        displaySmall = TextStyle(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (32 * scale).sp,
            lineHeight = (38 * scale).sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (24 * scale).sp,
            lineHeight = (30 * scale).sp,
            letterSpacing = (-0.3).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20 * scale).sp,
            lineHeight = (26 * scale).sp,
            letterSpacing = (-0.2).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16 * scale).sp,
            lineHeight = (22 * scale).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15 * scale).sp,
            lineHeight = (21 * scale).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * scale).sp,
            lineHeight = (19 * scale).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13 * scale).sp,
            lineHeight = (16 * scale).sp,
        ),
        labelSmall = TextStyle(
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * scale).sp,
            lineHeight = (14 * scale).sp,
        ),
    )

    CompositionLocalProvider(LocalPhoneColors provides phoneColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = PhoneShapes,
            typography = typography,
            content = content,
        )
    }
}
