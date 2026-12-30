package com.coderming.minevraphone.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.coderming.minevraphone.data.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = HyperGreen,
    onPrimary = Color.White,
    primaryContainer = HyperGreenSoft,
    onPrimaryContainer = HyperGreenDeep,
    secondary = HyperGreenDark,
    onSecondary = Color.White,
    secondaryContainer = HyperGreenMist,
    onSecondaryContainer = HyperGreenDeep,
    tertiary = HyperGreenLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightBackground,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceElevated,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = CallDeclineRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = HyperGreen,
    onPrimary = Color.White,
    primaryContainer = HyperGreenTintDark,
    onPrimaryContainer = HyperGreenLight,
    secondary = HyperGreenDark,
    onSecondary = Color.White,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = HyperGreenLight,
    tertiary = HyperGreenLight,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkBackground,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceContainer,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = CallDeclineRed,
    onError = Color.White
)

val MinevraShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MinevraPhoneTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    forceDarkStatusIcons: Boolean? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val useLightIcons = forceDarkStatusIcons ?: darkTheme
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useLightIcons
                    isAppearanceLightNavigationBars = !useLightIcons
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MinevraTypography,
        shapes = MinevraShapes,
        content = content
    )
}
