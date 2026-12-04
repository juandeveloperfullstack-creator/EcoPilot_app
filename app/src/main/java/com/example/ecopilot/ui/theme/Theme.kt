package com.example.ecopilot.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = EcoGreen,
    onPrimary = Color(0xFF07100A),
    primaryContainer = EcoGreenDark,
    onPrimaryContainer = EcoGreenLight,
    secondary = EcoGreenSoft,
    onSecondary = Color(0xFF07100A),
    secondaryContainer = Color(0xFF234532),
    onSecondaryContainer = EcoGreenLight,
    tertiary = EcoGreen,
    background = EcoBackground,
    onBackground = EcoText,
    surface = EcoPanelDark,
    onSurface = EcoText,
    surfaceVariant = EcoPanel,
    onSurfaceVariant = EcoMuted,
    error = EcoError,
    onError = Color(0xFF301111),
    errorContainer = EcoErrorContainer,
    onErrorContainer = EcoOnErrorContainer,
    outline = Color(0xFF718676),
    outlineVariant = EcoBorder
)

private val LightColorScheme = lightColorScheme(
    primary = EcoGreenDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F3DE),
    onPrimaryContainer = Color(0xFF102D1D),
    secondary = EcoGreenDark,
    onSecondary = Color.White,
    tertiary = EcoGreen,
    background = Color(0xFFF4F8F4),
    onBackground = Color(0xFF17231B),
    surface = Color.White,
    onSurface = Color(0xFF17231B),
    surfaceVariant = Color(0xFFE7F0E9),
    onSurfaceVariant = Color(0xFF46564A),
    error = Color(0xFFBA1A1A)
)

private val EcoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EcoPilotTheme(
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
        shapes = EcoShapes,
        content = content
    )
}
