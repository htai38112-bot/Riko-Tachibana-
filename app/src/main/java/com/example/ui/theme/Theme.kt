package com.example.ui.theme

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

private val GeometricDarkColorScheme = darkColorScheme(
    primary = GeometricPrimaryLight,
    onPrimary = GeometricPrimaryDark,
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = GeometricPrimaryContainer,
    secondary = GeometricSecondaryLight,
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = GeometricSecondaryContainer,
    tertiary = GeometricTertiaryLight,
    onTertiary = Color(0xFF00363D),
    tertiaryContainer = Color(0xFF004E58),
    onTertiaryContainer = GeometricTertiaryContainer,
    background = GeometricBackgroundDark,
    onBackground = TextPrimaryDark,
    surface = GeometricSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = GeometricSurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = GeometricOutlineLight,
    outlineVariant = Color(0xFF43474E),
    error = GeometricErrorDark,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = GeometricErrorContainer
)

private val GeometricLightColorScheme = lightColorScheme(
    primary = GeometricPrimary,
    onPrimary = Color.White,
    primaryContainer = GeometricPrimaryContainer,
    onPrimaryContainer = GeometricOnPrimaryContainer,
    secondary = GeometricSecondary,
    onSecondary = Color.White,
    secondaryContainer = GeometricSecondaryContainer,
    onSecondaryContainer = GeometricOnSecondaryContainer,
    tertiary = GeometricTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GeometricTertiaryContainer,
    onTertiaryContainer = GeometricOnTertiaryContainer,
    background = GeometricBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = GeometricSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFEEF2F8),
    onSurfaceVariant = TextSecondaryLight,
    outline = GeometricOutlineLight,
    outlineVariant = GeometricOutlineVariantLight,
    error = GeometricErrorLight,
    onError = Color.White,
    errorContainer = GeometricErrorContainer,
    onErrorContainer = GeometricOnErrorContainer
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep consistent Geometric Balance styling
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> GeometricDarkColorScheme
        else -> GeometricLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

