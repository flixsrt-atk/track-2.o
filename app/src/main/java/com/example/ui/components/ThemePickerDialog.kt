package com.example.ui.components

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppTextScale
import com.example.model.ColorSource
import com.example.model.ThemeBrightnessMode
import com.example.model.ThemePreset
import com.example.model.ThemeSettings
import com.example.ui.theme.M3PrimaryLight
import com.example.ui.theme.argbToHue
import com.example.ui.theme.colorSourceLabel
import com.example.ui.theme.deriveTriSwatchColors
import com.example.ui.theme.formatHexRgb
import com.example.ui.theme.hueToSeedArgb
import com.example.ui.theme.parseHexSeedArgb
import com.example.ui.theme.readSystemWallpaperSeedArgb
import com.example.ui.theme.resolveSeedArgbForSource

/**
 * Circular three-sector color swatch bubble modeled after Fosol's theme picker.
 */
@Composable
fun TriSwatchBubble(
    seedArgb: Int,
    selected: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val tri = remember(seedArgb) { deriveTriSwatchColors(seedArgb) }
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val checkBg = MaterialTheme.colorScheme.primary
    val checkTint = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = ringColor,
                shape = CircleShape,
            )
            .padding(if (selected) 3.dp else 1.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = minOf(this.size.width, this.size.height)
            val topLeft = Offset((this.size.width - d) / 2f, (this.size.height - d) / 2f)
            val arcSize = Size(d, d)

            // Top half
            drawArc(
                color = tri.topHalf,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            // Bottom-left quadrant
            drawArc(
                color = tri.bottomLeft,
                startAngle = 90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            // Bottom-right quadrant
            drawArc(
                color = tri.bottomRight,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(checkBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = checkTint,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun SwatchOptionTile(
    label: String,
    seedArgb: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
    ) {
        TriSwatchBubble(seedArgb = seedArgb, selected = selected, size = 44.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Full Fosol-style heavy Theme & Color Customization Dialog for TakaTrack.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemePickerDialog(
    theme: ThemeSettings,
    onUpdateBrightnessMode: (ThemeBrightnessMode) -> Unit,
    onUpdateColorSource: (ColorSource) -> Unit,
    onUpdateTextScale: (AppTextScale) -> Unit,
    onUpdateMoreExpanded: (Boolean) -> Unit,
    onExtractSeedFromPhoto: (Uri) -> Unit,
    onResetToDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val initialSeed = remember(theme.colorSource) {
        when (val src = theme.colorSource) {
            is ColorSource.Custom -> src.seedArgb
            is ColorSource.Photo -> src.seedArgb
            is ColorSource.Preset -> src.preset.seedArgb
            ColorSource.SystemWallpaper -> readSystemWallpaperSeedArgb(context) ?: M3PrimaryLight.toArgb()
            ColorSource.Default -> M3PrimaryLight.toArgb()
        }
    }

    var hueSlider by remember(initialSeed) { mutableFloatStateOf(argbToHue(initialSeed)) }
    var hexInput by remember(initialSeed) { mutableStateOf(formatHexRgb(initialSeed)) }
    var hexError by remember { mutableStateOf<String?>(null) }

    // Live wallpaper seed listener on API 27+
    var liveWallpaperSeed by remember { mutableStateOf(readSystemWallpaperSeedArgb(context)) }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        DisposableEffect(context) {
            val manager = WallpaperManager.getInstance(context)
            val listener = WallpaperManager.OnColorsChangedListener { colors: WallpaperColors?, which: Int ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    val picked = colors?.primaryColor?.toArgb()
                        ?: colors?.secondaryColor?.toArgb()
                        ?: colors?.tertiaryColor?.toArgb()
                    liveWallpaperSeed = picked
                }
            }
            try {
                manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            } catch (_: Exception) {
            }
            onDispose {
                try {
                    manager.removeOnColorsChangedListener(listener)
                } catch (_: Exception) {
                }
            }
        }
    }

    val photoSeedPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onExtractSeedFromPhoto(uri)
    }

    val activeSeedPreview = when (theme.colorSource) {
        ColorSource.SystemWallpaper -> liveWallpaperSeed ?: M3PrimaryLight.toArgb()
        else -> resolveSeedArgbForSource(theme.colorSource)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme & Colours",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = colorSourceLabel(theme.colorSource),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("theme_picker_close"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close theme customizer")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Live preview banner
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TakaTrackLogo(size = 34.dp, contentDescription = null)
                                Column {
                                    Text(
                                        text = "Live Preview",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${theme.brightnessMode.label} · ${theme.textScale.label} text",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TriSwatchBubble(seedArgb = activeSeedPreview, selected = false, size = 36.dp)
                        }
                    }

                    // 1. Appearance / Brightness Mode
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val followSystem = theme.brightnessMode == ThemeBrightnessMode.FOLLOW_SYSTEM
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onUpdateBrightnessMode(
                                        if (followSystem) ThemeBrightnessMode.LIGHT else ThemeBrightnessMode.FOLLOW_SYSTEM
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Follow System", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Match Android system dark mode",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = followSystem,
                                    onCheckedChange = { checked ->
                                        onUpdateBrightnessMode(
                                            if (checked) ThemeBrightnessMode.FOLLOW_SYSTEM else ThemeBrightnessMode.LIGHT
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_follow_system_switch"),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !followSystem,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            val manualModes = listOf(
                                ThemeBrightnessMode.LIGHT,
                                ThemeBrightnessMode.DARK,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                manualModes.forEachIndexed { idx, mode ->
                                    val icon = when (mode) {
                                        ThemeBrightnessMode.LIGHT -> Icons.Rounded.LightMode
                                        else -> Icons.Rounded.DarkMode
                                    }
                                    SegmentedButton(
                                        selected = theme.brightnessMode == mode,
                                        onClick = { onUpdateBrightnessMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, manualModes.size),
                                        icon = {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier.testTag("theme_mode_${mode.key}"),
                                    ) {
                                        Text(mode.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    // 2. Text Size
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Text Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppTextScale.entries.forEachIndexed { idx, scale ->
                                SegmentedButton(
                                    selected = theme.textScale == scale,
                                    onClick = { onUpdateTextScale(scale) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, AppTextScale.entries.size),
                                    modifier = Modifier.testTag("text_scale_${scale.key}"),
                                ) {
                                    Text(
                                        text = "${scale.label} (${String.format("%.1fx", scale.multiplier)})",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Core Color Palettes (Default + 5 core presets)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Colour Palette", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SwatchOptionTile(
                                label = "Emerald",
                                seedArgb = M3PrimaryLight.toArgb(),
                                selected = theme.colorSource == ColorSource.Default,
                                onClick = { onUpdateColorSource(ColorSource.Default) },
                                testTag = "palette_default",
                            )
                            ThemePreset.corePresets.forEach { preset ->
                                SwatchOptionTile(
                                    label = preset.label,
                                    seedArgb = preset.seedArgb,
                                    selected = theme.colorSource == ColorSource.Preset(preset),
                                    onClick = { onUpdateColorSource(ColorSource.Preset(preset)) },
                                    testTag = "palette_${preset.id}",
                                )
                            }
                        }
                    }

                    // 4. More Colour Options Toggle (Fosol-style)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onUpdateMoreExpanded(!theme.moreColorOptionsExpanded) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "More Colour Options",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "Extra presets, hue slider, hex code, wallpaper & photo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = theme.moreColorOptionsExpanded,
                                onCheckedChange = onUpdateMoreExpanded,
                                modifier = Modifier.testTag("more_color_options_switch"),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = theme.moreColorOptionsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // 6 Extra Presets
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "More Presets",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ThemePreset.extraPresets.forEach { preset ->
                                        SwatchOptionTile(
                                            label = preset.label,
                                            seedArgb = preset.seedArgb,
                                            selected = theme.colorSource == ColorSource.Preset(preset),
                                            onClick = { onUpdateColorSource(ColorSource.Preset(preset)) },
                                            testTag = "palette_${preset.id}",
                                        )
                                    }
                                }
                            }

                            // Rainbow Hue Slider
                            val previewHueArgb = remember(hueSlider) { hueToSeedArgb(hueSlider) }
                            val rainbowBrush = remember {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red,
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Custom Hue (${hueSlider.toInt()}°)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = formatHexRgb(previewHueArgb),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(previewHueArgb))
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .clip(CircleShape)
                                            .background(rainbowBrush),
                                    )
                                    Slider(
                                        value = hueSlider,
                                        onValueChange = { hue ->
                                            hueSlider = hue
                                            val newArgb = hueToSeedArgb(hue)
                                            hexInput = formatHexRgb(newArgb)
                                            hexError = null
                                        },
                                        onValueChangeFinished = {
                                            val newArgb = hueToSeedArgb(hueSlider)
                                            onUpdateColorSource(ColorSource.Custom(newArgb))
                                        },
                                        valueRange = 0f..360f,
                                        colors = SliderDefaults.colors(
                                            activeTrackColor = Color.Transparent,
                                            inactiveTrackColor = Color.Transparent,
                                            thumbColor = Color(previewHueArgb),
                                        ),
                                        modifier = Modifier.testTag("theme_hue_slider"),
                                    )
                                }
                            }

                            // Hex Color Code Input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = hexInput,
                                    onValueChange = {
                                        hexInput = it.uppercase().take(7)
                                        hexError = null
                                    },
                                    label = { Text("Hex Colour (#RRGGBB)") },
                                    singleLine = true,
                                    isError = hexError != null,
                                    supportingText = hexError?.let { err -> { Text(err) } },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            val parsed = parseHexSeedArgb(hexInput)
                                            if (parsed != null) {
                                                hueSlider = argbToHue(parsed)
                                                onUpdateColorSource(ColorSource.Custom(parsed))
                                            } else {
                                                hexError = "Enter a valid 6-digit hex code"
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_hex_input"),
                                )
                                FilledTonalButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        val parsed = parseHexSeedArgb(hexInput)
                                        if (parsed != null) {
                                            hueSlider = argbToHue(parsed)
                                            hexError = null
                                            onUpdateColorSource(ColorSource.Custom(parsed))
                                        } else {
                                            hexError = "Use #RRGGBB format"
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .height(52.dp)
                                        .testTag("theme_hex_apply_button"),
                                ) {
                                    Text("Apply")
                                }
                            }

                            // System Wallpaper Dynamic Option
                            val isWallpaperSelected = theme.colorSource == ColorSource.SystemWallpaper
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isWallpaperSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isWallpaperSelected) 1.5.dp else 1.dp,
                                    color = if (isWallpaperSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onUpdateColorSource(ColorSource.SystemWallpaper) }
                                    .testTag("theme_wallpaper_option"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Wallpaper,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "System Wallpaper",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                "Live Material You dynamic palette"
                                            } else {
                                                "Matches your home screen wallpaper"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TriSwatchBubble(
                                        seedArgb = liveWallpaperSeed ?: M3PrimaryLight.toArgb(),
                                        selected = isWallpaperSelected,
                                        size = 34.dp,
                                    )
                                }
                            }

                            // Extract Palette from Photo (Zero-Permission Photo Picker)
                            val isPhotoSelected = theme.colorSource is ColorSource.Photo
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPhotoSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isPhotoSelected) 1.5.dp else 1.dp,
                                    color = if (isPhotoSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        photoSeedPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("theme_photo_extract_option"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pick Colour from Photo",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = if (theme.colorSource is ColorSource.Photo) {
                                                "Active seed: ${formatHexRgb(theme.colorSource.seedArgb)} (tap to pick another)"
                                            } else {
                                                "Extract dominant vibrant palette from any image"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (theme.colorSource is ColorSource.Photo) {
                                        TriSwatchBubble(
                                            seedArgb = theme.colorSource.seedArgb,
                                            selected = true,
                                            size = 34.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Footer actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onResetToDefault,
                        modifier = Modifier.testTag("theme_reset_default_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("theme_done_button"),
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}
