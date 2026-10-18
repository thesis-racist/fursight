package com.thesis.fursight.core.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * @param systemBarsOverDarkContent keeps light status and navigation bar icons
 * for screens that always draw a dark backdrop, such as the login flow.
 */
@Composable
fun AppTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    systemBarsOverDarkContent: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()

    val useDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> systemDark
    }
    val colorScheme = if (useDark) FursightDarkScheme else FursightLightScheme

    val view = LocalView.current
    if (!LocalInspectionMode.current) {
        val lightIcons = useDark || systemBarsOverDarkContent
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !lightIcons
                isAppearanceLightNavigationBars = !lightIcons
            }
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        // Screens that draw their own background without a Surface would
        // otherwise render untinted text as black, which disappears in dark mode.
        CompositionLocalProvider(
            LocalFursightColors provides if (useDark) FursightDarkColors else FursightLightColors,
            LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
