package com.thesis.fursight.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

// Every Material 3 role is set explicitly. Unset roles fall back to the
// Material baseline purple palette, which leaks into chips, segmented buttons,
// text fields and surface containers.

internal val FursightLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0B7F73),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFF1EA),
    onPrimaryContainer = Color(0xFF00302A),
    inversePrimary = Color(0xFF6ED8C6),

    secondary = Color(0xFF4A6460),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCEBE7),
    onSecondaryContainer = Color(0xFF0B201D),

    tertiary = Color(0xFF5B50B4),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E5FB),
    onTertiaryContainer = Color(0xFF1C1458),

    background = Color(0xFFF4F7F8),
    onBackground = Color(0xFF0E1A20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0E1A20),
    surfaceVariant = Color(0xFFE4EBED),
    onSurfaceVariant = Color(0xFF4A5A62),
    surfaceTint = Color(0xFF0B7F73),
    inverseSurface = Color(0xFF243138),
    inverseOnSurface = Color(0xFFEDF3F4),

    error = Color(0xFFC53A36),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE4E1),
    onErrorContainer = Color(0xFF4D0C0A),

    outline = Color(0xFFA9B6BC),
    outlineVariant = Color(0xFFDDE5E8),
    scrim = Color(0xFF000000),

    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD9E1E3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FAFA),
    surfaceContainer = Color(0xFFEFF4F5),
    surfaceContainerHigh = Color(0xFFE9EFF0),
    surfaceContainerHighest = Color(0xFFE2E9EB)
)

internal val FursightDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF5FD3C1),
    onPrimary = Color(0xFF00342D),
    primaryContainer = Color(0xFF104A43),
    onPrimaryContainer = Color(0xFFB8F0E5),
    inversePrimary = Color(0xFF0B7F73),

    secondary = Color(0xFFA9CBC5),
    onSecondary = Color(0xFF14332F),
    secondaryContainer = Color(0xFF213B3C),
    onSecondaryContainer = Color(0xFFCBE8E2),

    tertiary = Color(0xFFBFB6FF),
    onTertiary = Color(0xFF2A206E),
    tertiaryContainer = Color(0xFF332D66),
    onTertiaryContainer = Color(0xFFE5E0FF),

    background = Color(0xFF0A1520),
    onBackground = Color(0xFFE5ECF1),
    surface = Color(0xFF12202E),
    onSurface = Color(0xFFE5ECF1),
    surfaceVariant = Color(0xFF1C2D3D),
    onSurfaceVariant = Color(0xFFA6B6C3),
    surfaceTint = Color(0xFF5FD3C1),
    inverseSurface = Color(0xFFE5ECF1),
    inverseOnSurface = Color(0xFF1B2833),

    error = Color(0xFFFF9389),
    onError = Color(0xFF5A1310),
    errorContainer = Color(0xFF5E1F1C),
    onErrorContainer = Color(0xFFFFDAD5),

    outline = Color(0xFF5B6F80),
    outlineVariant = Color(0xFF263749),
    scrim = Color(0xFF000000),

    surfaceBright = Color(0xFF2A3B4C),
    surfaceDim = Color(0xFF0A1520),
    surfaceContainerLowest = Color(0xFF07111A),
    surfaceContainerLow = Color(0xFF0F1C29),
    surfaceContainer = Color(0xFF152433),
    surfaceContainerHigh = Color(0xFF1B2B3B),
    surfaceContainerHighest = Color(0xFF223446)
)

/**
 * Status colors that Material 3 has no role for. Each accent has a tonal
 * container and an on-container color tuned for the active light or dark scheme.
 */
@Immutable
data class FursightColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val attention: Color,
    val attentionContainer: Color,
    val onAttentionContainer: Color,
    val neutral: Color,
    val danger: Color,
    val onDanger: Color,
    /** Text and icons drawn over pet photos and photo scrims. */
    val onImage: Color,
    /** Deep tone used at the bottom of photo scrims so text stays legible. */
    val imageScrim: Color
)

internal val FursightLightColors = FursightColors(
    isDark = false,
    success = Color(0xFF1C7A4A),
    successContainer = Color(0xFFDDF3E6),
    onSuccessContainer = Color(0xFF0A3B21),
    warning = Color(0xFF8D5B00),
    warningContainer = Color(0xFFFBEBCB),
    onWarningContainer = Color(0xFF3D2700),
    info = Color(0xFF5B50B4),
    infoContainer = Color(0xFFECE9FC),
    onInfoContainer = Color(0xFF1C1458),
    attention = Color(0xFFB4473A),
    attentionContainer = Color(0xFFFBE5E0),
    onAttentionContainer = Color(0xFF47130C),
    neutral = Color(0xFF5E6E78),
    danger = Color(0xFFC53A36),
    onDanger = Color(0xFFFFFFFF),
    onImage = Color(0xFFFFFFFF),
    imageScrim = Color(0xFF07202A)
)

internal val FursightDarkColors = FursightColors(
    isDark = true,
    success = Color(0xFF72D39C),
    successContainer = Color(0xFF15382A),
    onSuccessContainer = Color(0xFFBEF0D3),
    warning = Color(0xFFF0C067),
    warningContainer = Color(0xFF3A2E12),
    onWarningContainer = Color(0xFFFCE2B0),
    info = Color(0xFFBFB6FF),
    infoContainer = Color(0xFF2B2757),
    onInfoContainer = Color(0xFFE5E0FF),
    attention = Color(0xFFFF9C8A),
    attentionContainer = Color(0xFF45211B),
    onAttentionContainer = Color(0xFFFFDAD2),
    neutral = Color(0xFF9AABB8),
    danger = Color(0xFFE5534B),
    onDanger = Color(0xFFFFFFFF),
    onImage = Color(0xFFFFFFFF),
    imageScrim = Color(0xFF06131C)
)

val LocalFursightColors = staticCompositionLocalOf { FursightLightColors }

object FursightTheme {
    val colors: FursightColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFursightColors.current
}

/** A soft tonal fill of [tint] over [surface], for icon badges and status pills. */
fun tintedContainer(tint: Color, surface: Color, alpha: Float = 0.14f): Color =
    tint.copy(alpha = alpha).compositeOver(surface)

@Composable
@ReadOnlyComposable
fun tintedSurface(tint: Color, alpha: Float = 0.14f): Color =
    tintedContainer(tint, MaterialTheme.colorScheme.surface, alpha)
