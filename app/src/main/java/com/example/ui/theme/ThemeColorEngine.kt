package com.example.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.model.ColorSource
import com.example.model.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Three-tone palette preview bubble mirroring the Fosol theme picker design.
 */
data class TriSwatchColors(
    val topHalf: Color,
    val bottomLeft: Color,
    val bottomRight: Color,
)

private const val MIN_CONTRAST_RATIO = 4.55

private fun argbFromHsl(hue: Float, sat: Float, light: Float): Int {
    val normHue = ((hue % 360f) + 360f) % 360f
    return ColorUtils.HSLToColor(
        floatArrayOf(normHue, sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f))
    )
}

private fun hslFromArgb(argb: Int): FloatArray {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    return hsl
}

private fun enforceOnColorContrastLight(bgArgb: Int, preferredArgb: Int): Int {
    val whiteRatio = ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), bgArgb)
    val darkRatio = ColorUtils.calculateContrast(0xFF101614.toInt(), bgArgb)
    if (ColorUtils.calculateContrast(preferredArgb, bgArgb) >= MIN_CONTRAST_RATIO) return preferredArgb
    return if (whiteRatio >= darkRatio) 0xFFFFFFFF.toInt() else 0xFF101614.toInt()
}

private fun enforceOnColorContrastDark(bgArgb: Int, preferredArgb: Int): Int {
    if (ColorUtils.calculateContrast(preferredArgb, bgArgb) >= MIN_CONTRAST_RATIO) return preferredArgb
    val darkRatio = ColorUtils.calculateContrast(0xFF0A100D.toInt(), bgArgb)
    val whiteRatio = ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), bgArgb)
    return if (darkRatio >= whiteRatio) 0xFF0A100D.toInt() else 0xFFFFFFFF.toInt()
}

private fun ensureContainerContrast(containerArgb: Int, baseOnArgb: Int, darkMode: Boolean): Int {
    if (ColorUtils.calculateContrast(baseOnArgb, containerArgb) >= MIN_CONTRAST_RATIO) return baseOnArgb
    val hsl = hslFromArgb(baseOnArgb)
    var light = hsl[2]
    val step = if (darkMode) 0.05f else -0.05f
    repeat(16) {
        light = (light + step).coerceIn(0.05f, 0.96f)
        val candidate = argbFromHsl(hsl[0], hsl[1], light)
        if (ColorUtils.calculateContrast(candidate, containerArgb) >= MIN_CONTRAST_RATIO) {
            return candidate
        }
    }
    return if (darkMode) 0xFFF2F7F4.toInt() else 0xFF0E1412.toInt()
}

/**
 * Generates an accessible Material 3 Light ColorScheme from any ARGB seed color,
 * preserving WCAG AA (>= 4.55:1) contrast on primary/secondary/tertiary & containers.
 */
fun buildLightColorSchemeFromSeed(seedArgb: Int): ColorScheme {
    val hsl = hslFromArgb(seedArgb)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.30f, 0.70f)

    val primary = argbFromHsl(hue, sat, 0.29f)
    val onPrimary = enforceOnColorContrastLight(primary, 0xFFFFFFFF.toInt())
    val primaryContainer = argbFromHsl(hue, (sat * 0.85f).coerceIn(0.26f, 0.68f), 0.90f)
    val onPrimaryContainer = ensureContainerContrast(
        primaryContainer,
        argbFromHsl(hue, sat, 0.14f),
        darkMode = false,
    )

    val secHue = (hue + 30f) % 360f
    val secSat = (sat * 0.62f).coerceIn(0.20f, 0.48f)
    val secondary = argbFromHsl(secHue, secSat, 0.34f)
    val onSecondary = enforceOnColorContrastLight(secondary, 0xFFFFFFFF.toInt())
    val secondaryContainer = argbFromHsl(secHue, (secSat * 0.9f).coerceIn(0.18f, 0.45f), 0.90f)
    val onSecondaryContainer = ensureContainerContrast(
        secondaryContainer,
        argbFromHsl(secHue, secSat, 0.16f),
        darkMode = false,
    )

    val tertHue = (hue + 60f) % 360f
    val tertSat = (sat * 0.72f).coerceIn(0.22f, 0.56f)
    val tertiary = argbFromHsl(tertHue, tertSat, 0.33f)
    val onTertiary = enforceOnColorContrastLight(tertiary, 0xFFFFFFFF.toInt())
    val tertiaryContainer = argbFromHsl(tertHue, (tertSat * 0.85f).coerceIn(0.20f, 0.52f), 0.90f)
    val onTertiaryContainer = ensureContainerContrast(
        tertiaryContainer,
        argbFromHsl(tertHue, tertSat, 0.16f),
        darkMode = false,
    )

    val background = ColorUtils.blendARGB(0xFFF8FAF7.toInt(), primary, 0.025f)
    val surface = background
    val surfaceLowest = 0xFFFFFFFF.toInt()
    val surfaceLow = ColorUtils.blendARGB(0xFFF8FAF7.toInt(), primary, 0.045f)
    val surfaceContainer = ColorUtils.blendARGB(0xFFF8FAF7.toInt(), primary, 0.075f)
    val surfaceHigh = ColorUtils.blendARGB(0xFFF8FAF7.toInt(), primary, 0.105f)
    val surfaceHighest = ColorUtils.blendARGB(0xFFF8FAF7.toInt(), primary, 0.135f)
    val surfaceVariant = ColorUtils.blendARGB(0xFFE5EAE6.toInt(), primary, 0.12f)
    val outline = ColorUtils.blendARGB(0xFFC2D4C5.toInt(), primary, 0.24f)
    val outlineVariant = ColorUtils.blendARGB(0xFFD5DED7.toInt(), primary, 0.14f)

    val onSurface = ColorUtils.blendARGB(0xFF141B18.toInt(), primary, 0.06f)
    val onSurfaceVariant = ColorUtils.blendARGB(0xFF3E4A44.toInt(), primary, 0.12f)
    val inverseSurface = ColorUtils.blendARGB(0xFF28312D.toInt(), primary, 0.12f)
    val inverseOnSurface = 0xFFF2F6F3.toInt()
    val inversePrimary = argbFromHsl(hue, (sat * 0.85f).coerceIn(0.32f, 0.72f), 0.74f)

    return lightColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        onTertiary = Color(onTertiary),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(onTertiaryContainer),
        error = M3ErrorLight,
        onError = M3OnErrorLight,
        errorContainer = M3ErrorContainerLight,
        onErrorContainer = M3OnErrorContainerLight,
        background = Color(background),
        onBackground = Color(onSurface),
        surface = Color(surface),
        onSurface = Color(onSurface),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        inverseSurface = Color(inverseSurface),
        inverseOnSurface = Color(inverseOnSurface),
        inversePrimary = Color(inversePrimary),
        surfaceContainerLowest = Color(surfaceLowest),
        surfaceContainerLow = Color(surfaceLow),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceHigh),
        surfaceContainerHighest = Color(surfaceHighest),
    )
}

/**
 * Generates an accessible Material 3 Dark ColorScheme from any ARGB seed color,
 * matching Fosol's deep tinted surface ramp and WCAG AA contrast checks.
 */
fun buildDarkColorSchemeFromSeed(seedArgb: Int): ColorScheme {
    val hsl = hslFromArgb(seedArgb)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0.30f, 0.74f)
    val surfaceSat = (sat * 0.24f).coerceIn(0.08f, 0.18f)

    val primary = argbFromHsl(hue, (sat * 0.92f).coerceIn(0.34f, 0.74f), 0.72f)
    val onPrimary = enforceOnColorContrastDark(primary, argbFromHsl(hue, sat, 0.11f))
    val primaryContainer = argbFromHsl(hue, (sat * 0.78f).coerceIn(0.28f, 0.62f), 0.16f)
    val onPrimaryContainer = ensureContainerContrast(
        primaryContainer,
        argbFromHsl(hue, (sat * 0.85f).coerceIn(0.30f, 0.75f), 0.86f),
        darkMode = true,
    )

    val secHue = (hue + 30f) % 360f
    val secSat = (sat * 0.58f).coerceIn(0.18f, 0.48f)
    val secondary = argbFromHsl(secHue, secSat, 0.74f)
    val onSecondary = enforceOnColorContrastDark(secondary, argbFromHsl(secHue, secSat, 0.12f))
    val secondaryContainer = argbFromHsl(secHue, (secSat * 0.8f).coerceIn(0.16f, 0.40f), 0.20f)
    val onSecondaryContainer = ensureContainerContrast(
        secondaryContainer,
        argbFromHsl(secHue, secSat, 0.88f),
        darkMode = true,
    )

    val tertHue = (hue + 60f) % 360f
    val tertSat = (sat * 0.68f).coerceIn(0.20f, 0.54f)
    val tertiary = argbFromHsl(tertHue, tertSat, 0.76f)
    val onTertiary = enforceOnColorContrastDark(tertiary, argbFromHsl(tertHue, tertSat, 0.12f))
    val tertiaryContainer = argbFromHsl(tertHue, (tertSat * 0.78f).coerceIn(0.16f, 0.42f), 0.20f)
    val onTertiaryContainer = ensureContainerContrast(
        tertiaryContainer,
        argbFromHsl(tertHue, tertSat, 0.88f),
        darkMode = true,
    )

    val canvas = argbFromHsl(hue, surfaceSat, 0.055f)
    val surface = argbFromHsl(hue, surfaceSat, 0.098f)
    val surfaceLowest = argbFromHsl(hue, surfaceSat, 0.042f)
    val surfaceLow = argbFromHsl(hue, surfaceSat, 0.125f)
    val surfaceContainer = argbFromHsl(hue, surfaceSat, 0.155f)
    val surfaceHigh = argbFromHsl(hue, surfaceSat, 0.185f)
    val surfaceHighest = argbFromHsl(hue, surfaceSat, 0.215f)
    val outline = argbFromHsl(hue, surfaceSat, 0.265f)
    val outlineVariant = argbFromHsl(hue, surfaceSat, 0.20f)
    val surfaceVariant = argbFromHsl(hue, surfaceSat, 0.21f)

    val onSurface = argbFromHsl(hue, (surfaceSat * 0.5f).coerceIn(0.04f, 0.12f), 0.90f)
    val onSurfaceVariant = argbFromHsl(hue, (surfaceSat * 0.6f).coerceIn(0.06f, 0.16f), 0.74f)
    val inverseSurface = argbFromHsl(hue, (surfaceSat * 0.4f).coerceIn(0.04f, 0.10f), 0.90f)
    val inverseOnSurface = argbFromHsl(hue, surfaceSat, 0.12f)
    val inversePrimary = argbFromHsl(hue, sat, 0.31f)

    return darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        onTertiary = Color(onTertiary),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(onTertiaryContainer),
        error = M3ErrorDark,
        onError = M3OnErrorDark,
        errorContainer = M3ErrorContainerDark,
        onErrorContainer = M3OnErrorContainerDark,
        background = Color(canvas),
        onBackground = Color(onSurface),
        surface = Color(surface),
        onSurface = Color(onSurface),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        inverseSurface = Color(inverseSurface),
        inverseOnSurface = Color(inverseOnSurface),
        inversePrimary = Color(inversePrimary),
        surfaceContainerLowest = Color(surfaceLowest),
        surfaceContainerLow = Color(surfaceLow),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceHigh),
        surfaceContainerHighest = Color(surfaceHighest),
    )
}

/**
 * Derives the three-sector swatch preview matching Fosol's circular palette bubbles.
 */
fun deriveTriSwatchColors(seedArgb: Int): TriSwatchColors {
    val hsl = hslFromArgb(seedArgb)
    val hue = hsl[0]
    val sat = hsl[1]
    return TriSwatchColors(
        topHalf = Color(argbFromHsl(hue, sat.coerceIn(0.28f, 0.85f), 0.75f)),
        bottomLeft = Color(argbFromHsl(hue, (sat * 0.55f).coerceIn(0.18f, 0.45f), 0.17f)),
        bottomRight = Color(argbFromHsl((hue + 40f) % 360f, (sat * 0.85f).coerceIn(0.24f, 0.80f), 0.82f)),
    )
}

fun resolveSeedArgbForSource(source: ColorSource): Int = when (source) {
    ColorSource.Default -> M3PrimaryLight.toArgb()
    is ColorSource.Preset -> source.preset.seedArgb
    is ColorSource.Custom -> source.seedArgb
    is ColorSource.Photo -> source.seedArgb
    ColorSource.SystemWallpaper -> M3PrimaryLight.toArgb()
}

fun parseHexSeedArgb(raw: String): Int? {
    val trimmed = raw.trim().removePrefix("#")
    if (trimmed.length != 6) return null
    return try {
        val rgb = trimmed.toInt(16)
        (0xFF shl 24) or (rgb and 0x00FFFFFF)
    } catch (_: NumberFormatException) {
        null
    }
}

fun formatHexRgb(argb: Int): String =
    String.format("#%06X", argb and 0x00FFFFFF)

fun hueToSeedArgb(hue: Float): Int =
    argbFromHsl(((hue % 360f) + 360f) % 360f, 0.65f, 0.46f)

fun argbToHue(argb: Int): Float =
    hslFromArgb(argb)[0]

fun readSystemWallpaperSeedArgb(context: Context): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return try {
        val manager = WallpaperManager.getInstance(context)
        val colors = manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        colors?.primaryColor?.toArgb()
            ?: colors?.secondaryColor?.toArgb()
            ?: colors?.tertiaryColor?.toArgb()
    } catch (_: Exception) {
        null
    }
}

/**
 * Zero-dependency pure-Kotlin dominant vibrant color extractor from a user-selected photo.
 * Downsamples the bitmap to ~64px and scores quantized HSV hue buckets for vibrancy and frequency.
 */
suspend fun extractSeedFromPhotoUri(context: Context, uri: Uri): Int? = withContext(Dispatchers.IO) {
    try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (maxDim <= 0) return@withContext null

        var sampleSize = 1
        while (maxDim / sampleSize > 96) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@withContext null

        try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            val bucketCount = 36 // 10-degree hue bins
            val bucketScores = FloatArray(bucketCount)
            val bucketR = FloatArray(bucketCount)
            val bucketG = FloatArray(bucketCount)
            val bucketB = FloatArray(bucketCount)
            val bucketWeights = FloatArray(bucketCount)
            val hsv = FloatArray(3)

            var fallbackWeight = 0f
            var fallbackR = 0f
            var fallbackG = 0f
            var fallbackB = 0f

            for (px in pixels) {
                val a = (px ushr 24) and 0xFF
                if (a < 180) continue
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                fallbackR += r
                fallbackG += g
                fallbackB += b
                fallbackWeight += 1f

                ColorUtils.RGBToHSL(r, g, b, hsv)
                val sat = hsv[1]
                val light = hsv[2]
                // Skip near-black, near-white, and desaturated grays for primary vibrant scoring
                if (light < 0.12f || light > 0.90f || sat < 0.16f) continue

                val bin = (((hsv[0] % 360f) + 360f) % 360f / 10f).toInt().coerceIn(0, bucketCount - 1)
                val lightAffinity = 1f - abs(light - 0.48f) * 1.6f
                val weight = (sat * sat + 0.15f) * lightAffinity.coerceAtLeast(0.1f)
                bucketScores[bin] += weight
                bucketR[bin] += r * weight
                bucketG[bin] += g * weight
                bucketB[bin] += b * weight
                bucketWeights[bin] += weight
            }

            var bestBin = -1
            var bestScore = 0f
            for (i in 0 until bucketCount) {
                if (bucketScores[i] > bestScore) {
                    bestScore = bucketScores[i]
                    bestBin = i
                }
            }

            if (bestBin >= 0 && bucketWeights[bestBin] > 0f) {
                val w = bucketWeights[bestBin]
                val r = (bucketR[bestBin] / w).roundToInt().coerceIn(0, 255)
                val g = (bucketG[bestBin] / w).roundToInt().coerceIn(0, 255)
                val b = (bucketB[bestBin] / w).roundToInt().coerceIn(0, 255)
                (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            } else if (fallbackWeight > 0f) {
                val r = (fallbackR / fallbackWeight).roundToInt().coerceIn(0, 255)
                val g = (fallbackG / fallbackWeight).roundToInt().coerceIn(0, 255)
                val b = (fallbackB / fallbackWeight).roundToInt().coerceIn(0, 255)
                (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            } else {
                null
            }
        } finally {
            bitmap.recycle()
        }
    } catch (_: Exception) {
        null
    }
}

fun presetDisplayLabel(preset: ThemePreset): String = preset.label

fun colorSourceLabel(source: ColorSource): String = when (source) {
    ColorSource.Default -> "Emerald (Default)"
    is ColorSource.Preset -> source.preset.label
    is ColorSource.Custom -> "Custom ${formatHexRgb(source.seedArgb)}"
    is ColorSource.Photo -> "Photo ${formatHexRgb(source.seedArgb)}"
    ColorSource.SystemWallpaper -> "System Wallpaper"
}
