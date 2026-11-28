package com.fetchstore.shahid.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.fetchstore.shahid.app.domain.ThemeMode

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = BrandOnPrimaryContainer,
    secondary = BrandSecondary,
    onSecondary = BrandOnSecondary,
    secondaryContainer = BrandSecondaryContainer,
    onSecondaryContainer = BrandOnSecondaryContainer,
    tertiary = BrandTertiary,
    tertiaryContainer = BrandTertiaryContainer,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    secondaryContainer = DarkSecondaryContainer,
    tertiary = BrandTertiaryContainer,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant
)

private val DuskColors = darkColorScheme(
    primary = DuskPrimary,
    onPrimary = BrandOnPrimaryContainer,
    primaryContainer = DuskPrimaryContainer,
    onPrimaryContainer = BrandPrimaryContainer,
    secondary = DarkSecondary,
    secondaryContainer = DarkSecondaryContainer,
    tertiary = BrandTertiaryContainer,
    background = DuskBackground,
    surface = DuskSurface,
    surfaceVariant = DuskSurfaceVariant
)

@Composable
fun FetchStoreTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.DUSK, ThemeMode.AMOLED -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        themeMode == ThemeMode.DUSK -> DuskColors
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (themeMode == ThemeMode.AMOLED) {
                dynamic.copy(
                    background = AmoledBlack,
                    surface = AmoledBlack,
                    surfaceContainerLowest = AmoledBlack,
                    surfaceContainerLow = AmoledSurface,
                    surfaceContainer = AmoledSurface
                )
            } else {
                dynamic
            }
        }
        themeMode == ThemeMode.AMOLED -> DarkColors.copy(
            background = AmoledBlack,
            surface = AmoledBlack,
            surfaceContainerLowest = AmoledBlack,
            surfaceContainerLow = AmoledSurface,
            surfaceContainer = AmoledSurface
        )
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FetchStoreTypography,
        content = content
    )
}
