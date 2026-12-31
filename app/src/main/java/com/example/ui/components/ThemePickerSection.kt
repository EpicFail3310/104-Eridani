package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.ThemeColorMath
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors
import com.example.ui.theme.OxaniumFontFamily

@Composable
fun ThemeModeSelectorCard(
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val options = listOf(
        Triple(AppThemeMode.DARK, R.string.theme_mode_dark, Icons.Rounded.DarkMode),
        Triple(AppThemeMode.LIGHT, R.string.theme_mode_light, Icons.Rounded.LightMode),
        Triple(AppThemeMode.SYSTEM, R.string.theme_mode_system, Icons.Rounded.Contrast)
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.theme_brightness_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            SlidingSegmentedBar(
                itemCount = options.size,
                selectedIndex = options.indexOfFirst { it.first == themeMode }.coerceAtLeast(0),
                onSelect = { idx -> onSelectThemeMode(options[idx].first) },
                height = 42.dp,
                cornerRadius = 12.dp,
                innerPadding = 3.dp,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                indicatorColor = MaterialTheme.colorScheme.primary,
                indicatorElevation = 1.5.dp,
                dividerColor = extendedColors.cardBorder.copy(alpha = 0.45f),
                showDividers = false,
                enforceMinTouchTarget = false,
                itemTestTag = { idx -> "theme_mode_${options[idx].first.name.lowercase()}" },
                itemContent = { idx, isSelected, contentColor ->
                    val (_, labelRes, icon) = options[idx]
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentColor
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            color = contentColor
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePresetGallery(
    selectedPreset: AppThemePreset,
    effectiveDynamic: Boolean,
    supportsDynamicColor: Boolean,
    themeMode: AppThemeMode,
    customConfig: CustomThemeConfig,
    showCustomEditor: Boolean = selectedPreset == AppThemePreset.CUSTOM,
    onSelectPreset: (AppThemePreset) -> Unit,
    onSelectDynamicColor: () -> Unit,
    onUpdateCustomConfig: (CustomThemeConfig) -> Unit,
    onResetCustomConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.color_themes_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        val entries = buildList<AppThemePreset?> {
            AppThemePreset.entries.forEach { preset ->
                add(preset)
                if (preset == AppThemePreset.DEFAULT) {
                    add(null) // Device dynamic wallpaper card directly after 104 Classic
                }
            }
        }
        val rows = entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { preset ->
                        if (preset == null) {
                            DeviceThemeCard(
                                supportsDynamicColor = supportsDynamicColor,
                                isDark = isDark,
                                selected = effectiveDynamic,
                                onClick = {
                                    if (supportsDynamicColor) onSelectDynamicColor()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("theme_preset_device")
                            )
                        } else {
                            val isSelected = selectedPreset == preset &&
                                !(preset == AppThemePreset.DEFAULT && effectiveDynamic)
                            ThemePresetCard(
                                preset = preset,
                                isDark = isDark,
                                customConfig = customConfig,
                                selected = isSelected,
                                onClick = { onSelectPreset(preset) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("theme_preset_${preset.id}")
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        AnimatedVisibility(visible = showCustomEditor) {
            CustomThemeEditorCard(
                config = customConfig,
                isDark = isDark,
                onUpdateConfig = onUpdateCustomConfig,
                onReset = onResetCustomConfig
            )
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: AppThemePreset,
    isDark: Boolean,
    customConfig: CustomThemeConfig,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = preset.resolvePalette(isDark = isDark, customConfig = customConfig)
    val bgColor = Color(tokens.background)
    val surfaceColor = Color(tokens.surfaceContainerHigh)
    val primaryColor = Color(tokens.primary)
    val accentColor = Color(tokens.tertiary)
    val inkColor = Color(tokens.onBackground)
    val mutedColor = Color(tokens.onSurfaceVariant)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color(tokens.cardBorder)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(surfaceColor)
                            .border(1.dp, inkColor.copy(alpha = 0.25f), CircleShape)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = Color(tokens.onPrimary)
                        )
                    }
                } else if (preset == AppThemePreset.CUSTOM) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = primaryColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.inspiration,
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DeviceThemeCard(
    supportsDynamicColor: Boolean,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dynamicScheme = remember(supportsDynamicColor, isDark, context) {
        if (supportsDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }
    val previewScheme = dynamicScheme ?: MaterialTheme.colorScheme
    val bgColor = previewScheme.background
    val primaryColor = previewScheme.primary
    val accentColor = previewScheme.tertiary
    val surfaceColor = previewScheme.surfaceVariant
    val inkColor = previewScheme.onBackground
    val mutedColor = previewScheme.onSurfaceVariant
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else previewScheme.outlineVariant

    Surface(
        onClick = onClick,
        enabled = supportsDynamicColor,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(surfaceColor)
                            .border(1.dp, inkColor.copy(alpha = 0.25f), CircleShape)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = previewScheme.onPrimary
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.device_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (supportsDynamicColor) inkColor else mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        if (supportsDynamicColor) R.string.device_theme_subtitle
                        else R.string.device_theme_unsupported
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomThemeEditorCard(
    config: CustomThemeConfig,
    isDark: Boolean,
    onUpdateConfig: (CustomThemeConfig) -> Unit,
    onReset: () -> Unit
) {
    val extendedColors = LocalRadixColors.current
    val preview = ThemeColorMath.buildCustomPalette(config, isDark)
    val primaryHsl = remember(config.primaryArgb) { ThemeColorMath.rgbToHsl(config.primaryArgb) }
    val accentHsl = remember(config.accentArgb) { ThemeColorMath.rgbToHsl(config.accentArgb) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_theme_editor")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.custom_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("custom_theme_reset")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.custom_theme_reset),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            // Live mini preview card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(preview.background),
                border = BorderStroke(1.dp, Color(preview.cardBorder)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Base 6 • Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(preview.onSurfaceVariant)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "104",
                                fontFamily = OxaniumFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(preview.primary)
                            )
                            Text(
                                text = "40",
                                fontFamily = OxaniumFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(preview.tertiary)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(preview.primary)
                    ) {
                        Text(
                            text = "=",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(preview.onPrimary),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            ColorHueEditor(
                label = stringResource(R.string.custom_primary_label),
                colorArgb = config.primaryArgb,
                hue = primaryHsl[0],
                saturation = primaryHsl[1].coerceAtLeast(0.75f),
                lightness = primaryHsl[2].coerceIn(0.50f, 0.72f),
                onColorChange = { next -> onUpdateConfig(config.copy(primaryArgb = next)) },
                testTagPrefix = "custom_primary"
            )

            ColorHueEditor(
                label = stringResource(R.string.custom_accent_label),
                colorArgb = config.accentArgb,
                hue = accentHsl[0],
                saturation = accentHsl[1].coerceAtLeast(0.75f),
                lightness = accentHsl[2].coerceIn(0.52f, 0.74f),
                onColorChange = { next -> onUpdateConfig(config.copy(accentArgb = next)) },
                testTagPrefix = "custom_accent"
            )

            // Background tone selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.custom_background_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomThemeConfig.BACKGROUND_PRESETS.forEach { (label, bgArgb) ->
                        val selected = (config.backgroundArgb and 0xFFFFFFL) == (bgArgb and 0xFFFFFFL)
                        val displayBgArgb = ThemeColorMath.resolveCustomBackground(bgArgb, isDark)
                        val labelColor = Color(ThemeColorMath.bestOnColor(displayBgArgb))
                        Surface(
                            onClick = { onUpdateConfig(config.copy(backgroundArgb = bgArgb)) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(displayBgArgb),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorHueEditor(
    label: String,
    colorArgb: Long,
    hue: Float,
    saturation: Float,
    lightness: Float,
    onColorChange: (Long) -> Unit,
    testTagPrefix: String
) {
    var hexText by remember { mutableStateOf(ThemeColorMath.argbToHex(colorArgb)) }
    val rainbow = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF5E5E),
                Color(0xFFFFB84D),
                Color(0xFFE6FF5E),
                Color(0xFF5EFF9C),
                Color(0xFF56D0FF),
                Color(0xFF7FA6FF),
                Color(0xFFC47AFF),
                Color(0xFFFF5EB5),
                Color(0xFFFF5E5E)
            )
        )
    }

    LaunchedEffect(colorArgb) {
        val currentParsed = ThemeColorMath.parseHexColor(hexText)
        if (currentParsed != colorArgb) {
            hexText = ThemeColorMath.argbToHex(colorArgb)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(colorArgb))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f), CircleShape)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedTextField(
                value = hexText,
                onValueChange = { raw ->
                    val cleaned = raw.take(7)
                    hexText = cleaned
                    ThemeColorMath.parseHexColor(cleaned)?.let { parsed ->
                        onColorChange(parsed)
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                modifier = Modifier
                    .widthIn(min = 104.dp, max = 140.dp)
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_hex")
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(rainbow)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
            )

            Slider(
                value = hue,
                onValueChange = { newHue ->
                    onColorChange(ThemeColorMath.hslToArgb(newHue, saturation, lightness))
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(colorArgb),
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_hue_slider")
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CustomThemeConfig.QUICK_SWATCHES.forEach { swatch ->
                val selected = (colorArgb and 0xFFFFFFL) == (swatch and 0xFFFFFFL)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            if (selected) 2.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                            CircleShape
                        )
                        .clickable { onColorChange(swatch) }
                )
            }
        }
    }
}
