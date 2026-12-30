package com.example.ui.theme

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.model.AppTextScale
import com.example.model.ColorSource
import com.example.model.ThemeBrightnessMode

private val DefaultLightColorScheme = lightColorScheme(
    primary = M3PrimaryLight,
    onPrimary = M3OnPrimaryLight,
    primaryContainer = M3PrimaryContainerLight,
    onPrimaryContainer = M3OnPrimaryContainerLight,
    secondary = M3SecondaryLight,
    onSecondary = M3OnSecondaryLight,
    secondaryContainer = M3SecondaryContainerLight,
    onSecondaryContainer = M3OnSecondaryContainerLight,
    tertiary = M3TertiaryLight,
    onTertiary = M3OnTertiaryLight,
    tertiaryContainer = M3TertiaryContainerLight,
    onTertiaryContainer = M3OnTertiaryContainerLight,
    error = M3ErrorLight,
    onError = M3OnErrorLight,
    errorContainer = M3ErrorContainerLight,
    onErrorContainer = M3OnErrorContainerLight,
    background = M3BackgroundLight,
    onBackground = M3OnBackgroundLight,
    surface = M3SurfaceLight,
    onSurface = M3OnSurfaceLight,
    surfaceVariant = M3SurfaceVariantLight,
    onSurfaceVariant = M3OnSurfaceVariantLight,
    outline = M3OutlineLight,
    outlineVariant = M3OutlineVariantLight,
    surfaceContainerLowest = M3SurfaceContainerLowestLight,
    surfaceContainerLow = M3SurfaceContainerLowLight,
    surfaceContainer = M3SurfaceContainerLight,
    surfaceContainerHigh = M3SurfaceContainerHighLight,
    surfaceContainerHighest = M3SurfaceContainerHighestLight,
)

private val DefaultDarkColorScheme = darkColorScheme(
    primary = M3PrimaryDark,
    onPrimary = M3OnPrimaryDark,
    primaryContainer = M3PrimaryContainerDark,
    onPrimaryContainer = M3OnPrimaryContainerDark,
    secondary = M3SecondaryDark,
    onSecondary = M3OnSecondaryDark,
    secondaryContainer = M3SecondaryContainerDark,
    onSecondaryContainer = M3OnSecondaryContainerDark,
    tertiary = M3TertiaryDark,
    onTertiary = M3OnTertiaryDark,
    tertiaryContainer = M3TertiaryContainerDark,
    onTertiaryContainer = M3OnTertiaryContainerDark,
    error = M3ErrorDark,
    onError = M3OnErrorDark,
    errorContainer = M3ErrorContainerDark,
    onErrorContainer = M3OnErrorContainerDark,
    background = M3BackgroundDark,
    onBackground = M3OnBackgroundDark,
    surface = M3SurfaceDark,
    onSurface = M3OnSurfaceDark,
    surfaceVariant = M3SurfaceVariantDark,
    onSurfaceVariant = M3OnSurfaceVariantDark,
    outline = M3OutlineDark,
    outlineVariant = M3OutlineVariantDark,
    surfaceContainerLowest = M3SurfaceContainerLowestDark,
    surfaceContainerLow = M3SurfaceContainerLowDark,
    surfaceContainer = M3SurfaceContainerDark,
    surfaceContainerHigh = M3SurfaceContainerHighDark,
    surfaceContainerHighest = M3SurfaceContainerHighestDark,
)

val TakaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun resolveUseDarkTheme(brightnessMode: ThemeBrightnessMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (brightnessMode) {
        ThemeBrightnessMode.FOLLOW_SYSTEM -> systemDark
        ThemeBrightnessMode.LIGHT -> false
        ThemeBrightnessMode.DARK -> true
    }
}

@Composable
fun TakaTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorSource: ColorSource = ColorSource.Default,
    textScale: AppTextScale = AppTextScale.NORMAL,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val wallpaperSeed = remember(colorSource) {
        if (colorSource == ColorSource.SystemWallpaper) readSystemWallpaperSeedArgb(context) else null
    }

    val colorScheme = remember(darkTheme, colorSource, wallpaperSeed) {
        when (colorSource) {
            ColorSource.Default -> if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme
            is ColorSource.Preset -> {
                if (darkTheme) buildDarkColorSchemeFromSeed(colorSource.preset.seedArgb)
                else buildLightColorSchemeFromSeed(colorSource.preset.seedArgb)
            }
            is ColorSource.Custom -> {
                if (darkTheme) buildDarkColorSchemeFromSeed(colorSource.seedArgb)
                else buildLightColorSchemeFromSeed(colorSource.seedArgb)
            }
            is ColorSource.Photo -> {
                if (darkTheme) buildDarkColorSchemeFromSeed(colorSource.seedArgb)
                else buildLightColorSchemeFromSeed(colorSource.seedArgb)
            }
            ColorSource.SystemWallpaper -> {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                    }
                    wallpaperSeed != null -> {
                        if (darkTheme) buildDarkColorSchemeFromSeed(wallpaperSeed)
                        else buildLightColorSchemeFromSeed(wallpaperSeed)
                    }
                    else -> if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme
                }
            }
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, textScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * textScale.multiplier,
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TakaTypography,
            shapes = TakaShapes,
            content = content,
        )
    }
}
