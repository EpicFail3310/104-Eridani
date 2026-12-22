package com.example.desktop

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.desktop.components.SpeedSettingsSection
import com.example.desktop.components.ThemePresetGallery
import com.example.desktop.theme.JetBrainsMonoFontFamily
import com.example.desktop.theme.LocalRadixColors
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.DelayPreset
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset

@Composable
fun SettingsScreen(
    selectedTab: SettingsTab,
    themeMode: DesktopThemeMode,
    themePreset: AppThemePreset,
    customThemeConfig: CustomThemeConfig,
    speedConfig: MorphSpeedConfig,
    canReplay: Boolean,
    onSelectTab: (SettingsTab) -> Unit,
    onSelectThemeMode: (DesktopThemeMode) -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onUpdateCustomTheme: (CustomThemeConfig) -> Unit,
    onResetCustomTheme: () -> Unit,
    onSelectSpeedPreset: (SpeedPreset) -> Unit,
    onSpeedProgressChange: (Float) -> Unit,
    onSelectDelayPreset: (DelayPreset) -> Unit,
    onDelayChange: (Long) -> Unit,
    onSpeedOrDelayChangeFinished: () -> Unit,
    onReplay: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = extendedColors.morphHighlight

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to primaryColor.copy(alpha = 0.045f),
                            0.45f to primaryColor.copy(alpha = 0.015f),
                            1.0f to Color.Transparent,
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.maxDimension * 0.8f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to accentColor.copy(alpha = 0.035f),
                            0.45f to accentColor.copy(alpha = 0.01f),
                            1.0f to Color.Transparent,
                            center = Offset(size.width * 0.92f, size.height * 0.45f),
                            radius = size.maxDimension * 0.75f
                        )
                    )
                }
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "104 Eridani • Desktop",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                SettingsTopTabBar(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }

            HorizontalDivider(color = extendedColors.cardBorder)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "settingsTabContent"
                ) { activeTab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        when (activeTab) {
                            SettingsTab.APPEARANCE -> {
                                SettingsSectionHeader(
                                    title = "Appearance",
                                    subtitle = "Choose your theme and review keyboard shortcuts"
                                )
                                ThemeModeSection(
                                    themeMode = themeMode,
                                    onSelectThemeMode = onSelectThemeMode
                                )
                                ThemePresetGallery(
                                    selectedPreset = themePreset,
                                    themeMode = themeMode,
                                    customConfig = customThemeConfig,
                                    onSelectPreset = onSelectThemePreset,
                                    onUpdateCustomConfig = onUpdateCustomTheme,
                                    onResetCustomConfig = onResetCustomTheme
                                )
                                KeyboardShortcutsCard()
                            }

                            SettingsTab.SPEED -> {
                                SettingsSectionHeader(
                                    title = "Speed",
                                    subtitle = "Tune digit morph speed and input pause"
                                )
                                SpeedSettingsSection(
                                    speedConfig = speedConfig,
                                    canReplay = canReplay,
                                    onSelectSpeedPreset = onSelectSpeedPreset,
                                    onSpeedProgressChange = onSpeedProgressChange,
                                    onSelectDelayPreset = onSelectDelayPreset,
                                    onDelayChange = onDelayChange,
                                    onSpeedOrDelayChangeFinished = onSpeedOrDelayChangeFinished,
                                    onReplay = {
                                        onReplay()
                                        onBack()
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.65f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Version ${DesktopAppInfo.versionName} (Build ${DesktopAppInfo.versionCode})",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SettingsTopTabBar(
    selectedTab: SettingsTab,
    onSelectTab: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple(SettingsTab.APPEARANCE, "Appearance", Icons.Rounded.Palette to Icons.Outlined.Palette),
        Triple(SettingsTab.SPEED, "Speed", Icons.Rounded.Speed to Icons.Outlined.Speed)
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (tab, label, icons) ->
            val selected = selectedTab == tab
            SettingsTopTabPill(
                label = label,
                icon = if (selected) icons.first else icons.second,
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SettingsTopTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalRadixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeModeSection(
    themeMode: DesktopThemeMode,
    onSelectThemeMode: (DesktopThemeMode) -> Unit
) {
    val extendedColors = LocalRadixColors.current
    val options = listOf(
        Triple(DesktopThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
        Triple(DesktopThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
        Triple(DesktopThemeMode.SYSTEM, "System", Icons.Rounded.Contrast)
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column {
                    Text(
                        text = "Display Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pick Dark, Light, or match your operating system",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (mode, label, icon) ->
                    val selected = mode == themeMode
                    Surface(
                        onClick = { onSelectThemeMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardShortcutsCard() {
    val extendedColors = LocalRadixColors.current
    val shortcuts = listOf(
        "0–9 / A–Z" to "Type digits valid for the active base",
        "+ − × / % ^ √ . ( )" to "Operators, root (or R for base < 28), radix point & parens",
        "Ctrl+D" to "Cycle Fraction / base-imal / Remainder (Calculator)",
        "Enter / =" to "Evaluate & save to history in Calculator tab",
        "Ctrl+1 / Ctrl+2 / Ctrl+Tab" to "Switch between Converter and Calculator tabs",
        "Ctrl+C / Ctrl+V" to "Copy result or paste (supports ℓ ǀ V λ + ⩝)",
        "Backspace" to "Delete last digit or operator",
        "Delete / Esc" to "Clear input (or close dialog / Settings)",
        "Ctrl+R" to "Replay digit morph animation (Converter)",
        "Ctrl+E" to "Toggle Eridian Numerology (when Base is 6)",
        "Ctrl+Shift+S" to "Swap source and target bases (Converter)",
        "Ctrl+," to "Open Settings"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Keyboard Shortcuts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            shortcuts.forEach { (keys, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Text(
                            text = keys,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
