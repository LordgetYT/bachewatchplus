package com.pecheverriam.bachewatch.ui.theme

import android.app.Activity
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
    primary = MoradoClaro,
    secondary = MoradoPrimario,
    tertiary = AmarilloAcento,
    background = TextoOscuro,
    surface = Color(0xFF212121),
    onPrimary = TextoOscuro,
    onSecondary = Color.White,
    onTertiary = TextoOscuro,
    onBackground = CremaFondo,
    onSurface = CremaFondo
)

private val LightColorScheme = lightColorScheme(
    primary = MoradoPrimario,
    secondary = MoradoClaro,
    tertiary = AmarilloAcento,
    background = CremaFondo,
    surface = BlancoSuperficie,
    onPrimary = Color.White,
    onSecondary = TextoOscuro,
    onTertiary = TextoOscuro,
    onBackground = TextoOscuro,
    onSurface = TextoOscuro
)

@Composable
fun BacheWatchTheme(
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