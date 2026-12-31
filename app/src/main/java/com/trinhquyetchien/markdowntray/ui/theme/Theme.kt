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
import androidx.compose.ui.res.colorResource
import com.trinhquyetchien.markdowntray.R
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Composable
private fun trayDarkColorScheme() = darkColorScheme(
    primary = colorResource(R.color.tray_primary_dark),
    onPrimary = colorResource(R.color.tray_on_primary_dark),
    primaryContainer = colorResource(R.color.tray_primary_container_dark),
    onPrimaryContainer = colorResource(R.color.tray_on_primary_container_dark),
    secondary = colorResource(R.color.tray_secondary_dark),
    onSecondary = colorResource(R.color.tray_on_secondary_dark),
    secondaryContainer = colorResource(R.color.tray_secondary_container_dark),
    onSecondaryContainer = colorResource(R.color.tray_on_secondary_container_dark),
    tertiary = colorResource(R.color.tray_tertiary_dark),
    onTertiary = colorResource(R.color.tray_on_tertiary_dark),
    tertiaryContainer = colorResource(R.color.tray_tertiary_container_dark),
    onTertiaryContainer = colorResource(R.color.tray_on_tertiary_container_dark),
    error = colorResource(R.color.tray_error_dark),
    onError = colorResource(R.color.tray_on_error_dark),
    errorContainer = colorResource(R.color.tray_error_container_dark),
    onErrorContainer = colorResource(R.color.tray_on_error_container_dark),
    surface = colorResource(R.color.tray_surface_dark),
    surfaceDim = colorResource(R.color.tray_surface_dim_dark),
    surfaceContainerLowest = colorResource(R.color.tray_surface_lowest_dark),
    surfaceContainerLow = colorResource(R.color.tray_surface_low_dark),
    surfaceContainer = colorResource(R.color.tray_surface_container_dark),
    surfaceContainerHigh = colorResource(R.color.tray_surface_high_dark),
    surfaceBright = colorResource(R.color.tray_surface_bright_dark),
    surfaceContainerHighest = colorResource(R.color.tray_surface_highest_dark),
    onSurface = colorResource(R.color.tray_ink_dark),
    surfaceVariant = colorResource(R.color.tray_card_dark),
    onSurfaceVariant = colorResource(R.color.tray_muted_dark),
    background = colorResource(R.color.tray_background_dark),
    onBackground = colorResource(R.color.tray_ink_dark),
    outline = colorResource(R.color.tray_outline_dark),
    outlineVariant = colorResource(R.color.tray_outline_dark)
)

@Composable
private fun trayLightColorScheme() = lightColorScheme(
    primary = colorResource(R.color.tray_primary_light),
    onPrimary = colorResource(R.color.tray_on_primary_light),
    primaryContainer = colorResource(R.color.tray_primary_container_light),
    onPrimaryContainer = colorResource(R.color.tray_on_primary_container_light),
    secondary = colorResource(R.color.tray_secondary_light),
    onSecondary = colorResource(R.color.tray_on_secondary_light),
    secondaryContainer = colorResource(R.color.tray_secondary_container_light),
    onSecondaryContainer = colorResource(R.color.tray_on_secondary_container_light),
    tertiary = colorResource(R.color.tray_tertiary_light),
    onTertiary = colorResource(R.color.tray_on_tertiary_light),
    tertiaryContainer = colorResource(R.color.tray_tertiary_container_light),
    onTertiaryContainer = colorResource(R.color.tray_on_tertiary_container_light),
    error = colorResource(R.color.tray_error_light),
    onError = colorResource(R.color.tray_on_error_light),
    errorContainer = colorResource(R.color.tray_error_container_light),
    onErrorContainer = colorResource(R.color.tray_on_error_container_light),
    surface = colorResource(R.color.tray_surface_light),
    surfaceDim = colorResource(R.color.tray_surface_dim_light),
    surfaceContainerLowest = colorResource(R.color.tray_surface_lowest_light),
    surfaceContainerLow = colorResource(R.color.tray_surface_low_light),
    surfaceContainer = colorResource(R.color.tray_surface_container_light),
    surfaceContainerHigh = colorResource(R.color.tray_surface_high_light),
    surfaceBright = colorResource(R.color.tray_surface_bright_light),
    surfaceContainerHighest = colorResource(R.color.tray_surface_highest_light),
    onSurface = colorResource(R.color.tray_ink_light),
    surfaceVariant = colorResource(R.color.tray_card_light),
    onSurfaceVariant = colorResource(R.color.tray_muted_light),
    background = colorResource(R.color.tray_background_light),
    onBackground = colorResource(R.color.tray_ink_light),
    outline = colorResource(R.color.tray_outline_light),
    outlineVariant = colorResource(R.color.tray_outline_light)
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
    val colorScheme = if (darkTheme) trayDarkColorScheme() else trayLightColorScheme()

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
