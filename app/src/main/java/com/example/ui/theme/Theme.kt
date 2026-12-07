package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val OctaDarkColorScheme = darkColorScheme(
    primary = NightSkyBlue,
    onPrimary = NightSkyBlueDeep,
    primaryContainer = NightBlueContainer,
    onPrimaryContainer = NightBlueOnContainer,
    secondary = NightAzure,
    onSecondary = NightAzureDeep,
    secondaryContainer = NightAzureContainer,
    onSecondaryContainer = NightAzureOnContainer,
    tertiary = NightIceBlue,
    onTertiary = NightSkyBlueDeep,
    tertiaryContainer = NightIceContainer,
    onTertiaryContainer = NightIceOnContainer,
    background = ObsidianBg,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF234585),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorOnContainerDark
)

private val OctaLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFC8DDFF),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorOnContainerLight
)

val OctaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class AppThemeMode(val label: String, val description: String) {
    LIGHT("Biru Putih (Default)", "Tampilan putih bersih dengan aksen biru khas Octa 808"),
    DARK("Biru Malam", "Tampilan gelap biru tua dengan aksen biru terang"),
    SYSTEM("Ikuti Sistem", "Menyesuaikan tema perangkat Android secara otomatis")
}

@Composable
fun OctaTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val targetLightBars = !useDark
        var lastLightBars by remember { mutableStateOf(true) }
        LaunchedEffect(view, targetLightBars) {
            if (targetLightBars == lastLightBars) return@LaunchedEffect
            lastLightBars = targetLightBars
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            if (controller.isAppearanceLightStatusBars != targetLightBars) {
                controller.isAppearanceLightStatusBars = targetLightBars
            }
            if (controller.isAppearanceLightNavigationBars != targetLightBars) {
                controller.isAppearanceLightNavigationBars = targetLightBars
            }
        }
    }

    MaterialTheme(
        colorScheme = if (useDark) OctaDarkColorScheme else OctaLightColorScheme,
        typography = OctaTypography,
        shapes = OctaShapes,
        content = content
    )
}
