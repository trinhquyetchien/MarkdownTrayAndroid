package com.trinhquyetchien.markdowntray.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    surface = PureSurfaceDark,
    surfaceDim = androidx.compose.ui.graphics.Color(0xFF101713),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF0E1511),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF202C24),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFF29352D),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF334037),
    surfaceBright = androidx.compose.ui.graphics.Color(0xFF3D4B42),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF3D4B42),

    onSurface = TextPrimaryDark,
    surfaceVariant = PureCardDark,
    onSurfaceVariant = TextSecondaryDark,
    background = PureBackgroundDark,
    onBackground = TextPrimaryDark,
    outline = PureBorderDark,
    outlineVariant = PureBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = EmeraldOnPrimaryLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = SlateOnSecondaryLight,
    secondaryContainer = SlateSecondaryContainerLight,
    onSecondaryContainer = SlateOnSecondaryContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = AmberOnTertiaryLight,
    tertiaryContainer = AmberTertiaryContainerLight,
    onTertiaryContainer = AmberOnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    surface = PureSurfaceLight,
    surfaceDim = androidx.compose.ui.graphics.Color(0xFFF7F7F2),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFFE9EEE5),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFFE3E9DF),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFDCE3D8),
    surfaceBright = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFFD8DED7),

    onSurface = TextPrimaryLight,
    surfaceVariant = PureCardLight,
    onSurfaceVariant = TextSecondaryLight,
    background = PureBackgroundLight,
    onBackground = TextPrimaryLight,
    outline = PureBorderLight,
    outlineVariant = PureBorderLight
)

private val MarkdownTrayShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
)

@Composable
fun MarkdownTrayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Keep the reference palette stable across wallpaper changes.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.statusBarColor = colorScheme.surface.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = colorScheme.background.toArgb()
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MarkdownTrayShapes,
        content = content
    )
}
