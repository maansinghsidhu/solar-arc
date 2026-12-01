package io.appfactory.solararc.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

@Composable
fun SolarArcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> ObservatoryDarkColors
            else -> ParchmentLightColors
        }

    val extras = if (darkTheme) DarkSolarExtras else LightSolarExtras

    CompositionLocalProvider(LocalSolarArcExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SolarArcTypography,
            shapes = SolarArcShapes,
            content = content,
        )
    }
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) = SolarArcTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
