package com.campusquest.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB2BF),
    onPrimary = IkcuBurgundyDark,
    primaryContainer = IkcuBurgundyContainerDark,
    onPrimaryContainer = IkcuBurgundyLight,
    secondary = SlateNavyDark,
    onSecondary = Color(0xFF0E2538),
    secondaryContainer = SlateNavyContainerDark,
    onSecondaryContainer = SlateNavyLight,
    tertiary = WarmAmberDark,
    onTertiary = Color(0xFF3E2400),
    tertiaryContainer = WarmAmberContainerDark,
    onTertiaryContainer = WarmAmberLight,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = CrimsonErrorDark,
    onError = Color(0xFF690005),
    errorContainer = CrimsonErrorContainerDark,
    onErrorContainer = CrimsonErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = IkcuBurgundy,
    onPrimary = Color.White,
    primaryContainer = IkcuBurgundyLight,
    onPrimaryContainer = IkcuBurgundyDark,
    secondary = SlateNavy,
    onSecondary = Color.White,
    secondaryContainer = SlateNavyLight,
    onSecondaryContainer = Color(0xFF0F263A),
    tertiary = WarmAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberLight,
    onTertiaryContainer = Color(0xFF3A2100),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun CampusQuestTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
