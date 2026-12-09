package com.eyadmkv.nagham.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val WarmScheme = darkColorScheme(
    primary = Warm.primary,
    onPrimary = Warm.onPrimary,
    primaryContainer = Warm.primaryContainer,
    onPrimaryContainer = Warm.onPrimaryContainer,
    secondary = Warm.secondary,
    onSecondary = Warm.onSecondary,
    secondaryContainer = Warm.secondaryContainer,
    onSecondaryContainer = Warm.onSecondaryContainer,
    tertiary = Warm.tertiary,
    onTertiary = Warm.onTertiary,
    tertiaryContainer = Warm.tertiaryContainer,
    onTertiaryContainer = Warm.onTertiaryContainer,
    background = Warm.surface,
    onBackground = Warm.onSurface,
    surface = Warm.surface,
    onSurface = Warm.onSurface,
    surfaceVariant = Warm.surfaceContainerHigh,
    onSurfaceVariant = Warm.onSurfaceVariant,
    surfaceContainerLowest = Warm.surfaceContainerLowest,
    surfaceContainerLow = Warm.surfaceContainerLow,
    surfaceContainer = Warm.surfaceContainer,
    surfaceContainerHigh = Warm.surfaceContainerHigh,
    surfaceContainerHighest = Warm.surfaceContainerHighest,
    outline = Warm.outline,
    outlineVariant = Warm.outlineVariant,
    error = Warm.error,
    onError = Warm.onError,
)

@Composable
fun NaghamTheme(
    dynamic: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicDarkColorScheme(context)
        dark -> WarmScheme
        else -> WarmScheme
    }
    // Arabic-first: the app is RTL on every device, not only where the locale says so.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = scheme, typography = NaghamTypography, content = content)
    }
}
