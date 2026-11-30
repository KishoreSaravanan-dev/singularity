package com.example.singularity.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

// Glassmorphism Light Theme
private val GlassLightColorScheme = lightColorScheme(
    primary = GlassPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1BEE7),
    onPrimaryContainer = Color(0xFF4527A0),
    
    secondary = GlassSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00897B),
    
    tertiary = AIAccent,
    onTertiary = Color.White,
    
    background = GlassBackground,
    onBackground = TextPrimary,
    
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassCard,
    onSurfaceVariant = TextSecondary,
    
    outline = GlassCardBorder,
    outlineVariant = Color(0x1A000000),
    
    error = StatusBlocked,
    onError = Color.White
)

@Composable
fun SingularityTheme(
    darkTheme: Boolean = false, // Force light theme for glassmorphism
    dynamicColor: Boolean = false, // Disable dynamic color for consistent glassmorphism
    content: @Composable () -> Unit
) {
    val colorScheme = GlassLightColorScheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = GlassBackground.toArgb()
            window.navigationBarColor = GlassBackground.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}