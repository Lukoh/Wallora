package com.goforer.wallora.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.goforer.wallora.core.model.ThemeMode

private val WalloraDarkColors = darkColorScheme(
    primary = Color(0xFF93AAFF),
    onPrimary = Color(0xFF0A1D64),
    primaryContainer = Color(0xFF23377C),
    onPrimaryContainer = Color(0xFFDEE2FF),
    secondary = Color(0xFF66DBCA),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF005048),
    onSecondaryContainer = Color(0xFF84F8E6),
    tertiary = Color(0xFFE9B3FF),
    background = Color(0xFF0F111A),
    surface = Color(0xFF151824),
)

private val WalloraLightColors = lightColorScheme(
    primary = Color(0xFF3A5199),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE2FF),
    onPrimaryContainer = Color(0xFF001257),
    secondary = Color(0xFF006A60),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF84F8E6),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFF7A4996),
    background = Color(0xFFF9F9FF),
    surface = Color(0xFFFFFFFF),
)

@Composable
fun WalloraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    spacing: WalloraSpacing = WalloraSpacing(),
    shapes: WalloraShapes = WalloraShapes(),
    colors: WalloraColors = WalloraColors(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> WalloraDarkColors
        else -> WalloraLightColors
    }

    CompositionLocalProvider(
        LocalWalloraSpacing provides spacing,
        LocalWalloraShapes provides shapes,
        LocalWalloraColors provides colors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
