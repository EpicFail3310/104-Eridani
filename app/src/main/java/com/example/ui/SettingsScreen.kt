package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AppThemePreset
import com.example.domain.CustomThemeConfig
import com.example.domain.DelayPreset
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import com.example.ui.components.SpeedSettingsSection
import com.example.ui.components.ThemeModeSelectorCard
import com.example.ui.components.ThemePresetGallery
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRadixColors

@Composable
fun SettingsScreen(
    selectedTab: SettingsTab,
    useDynamicColor: Boolean,
    themeMode: AppThemeMode,
    themePreset: AppThemePreset,
    customThemeConfig: CustomThemeConfig,
    speedConfig: MorphSpeedConfig,
    canReplay: Boolean,
    onSelectTab: (SettingsTab) -> Unit,
    onToggleDynamicColor: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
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
    BackHandler(onBack = onBack)

    val extendedColors = LocalRadixColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = extendedColors.morphHighlight

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_label),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Top tab bar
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

            // Tab detail content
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
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (activeTab) {
                            SettingsTab.APPEARANCE -> {
                                val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                val effectiveDynamic = useDynamicColor &&
                                    themePreset == AppThemePreset.DEFAULT &&
                                    supportsDynamicColor
                                SettingsSectionHeader(
                                    title = stringResource(R.string.settings_appearance_tab),
                                    subtitle = stringResource(R.string.settings_appearance_subtitle)
                                )
                                ThemeModeSelectorCard(
                                    themeMode = themeMode,
                                    onSelectThemeMode = onSelectThemeMode
                                )
                                ThemePresetGallery(
                                    selectedPreset = themePreset,
                                    effectiveDynamic = effectiveDynamic,
                                    themeMode = themeMode,
                                    customConfig = customThemeConfig,
                                    onSelectPreset = onSelectThemePreset,
                                    onUpdateCustomConfig = onUpdateCustomTheme,
                                    onResetCustomConfig = onResetCustomTheme
                                )
                                AppearanceSettingsSection(
                                    useDynamicColor = effectiveDynamic,
                                    onToggleDynamicColor = onToggleDynamicColor
                                )
                            }

                            SettingsTab.SPEED -> {
                                SettingsSectionHeader(
                                    title = stringResource(R.string.settings_speed_tab),
                                    subtitle = stringResource(R.string.settings_speed_subtitle)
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
                    text = stringResource(
                        R.string.app_version_footer,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    ),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("settings_version_text")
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
        Triple(
            SettingsTab.APPEARANCE,
            R.string.settings_appearance_tab,
            Pair(Icons.Rounded.Palette, Icons.Outlined.Palette)
        ),
        Triple(
            SettingsTab.SPEED,
            R.string.settings_speed_tab,
            Pair(Icons.Rounded.Speed, Icons.Outlined.Speed)
        )
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (tab, labelRes, icons) ->
            val selected = selectedTab == tab
            val label = stringResource(labelRes)
            val icon = if (selected) icons.first else icons.second
            SettingsTopTabPill(
                label = label,
                icon = icon,
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_tab_${tab.name.lowercase()}")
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
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
        ),
        modifier = modifier.minimumInteractiveComponentSize()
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
                tint = if (selected) MaterialTheme.colorScheme.primary else contentColor
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    subtitle: String
) {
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
private fun AppearanceSettingsSection(
    useDynamicColor: Boolean,
    onToggleDynamicColor: () -> Unit
) {
    val extendedColors = LocalRadixColors.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveDynamic = useDynamicColor && supportsDynamicColor

    Surface(
        onClick = {
            if (supportsDynamicColor) onToggleDynamicColor()
        },
        enabled = supportsDynamicColor,
        shape = RoundedCornerShape(16.dp),
        color = if (effectiveDynamic) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (effectiveDynamic) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                extendedColors.cardBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("dynamic_color_toggle")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.dynamic_color_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (supportsDynamicColor) {
                        stringResource(R.string.dynamic_color_subtitle)
                    } else {
                        stringResource(R.string.dynamic_color_unsupported)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primary,
                        extendedColors.cardBorder
                    ).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                    CircleShape
                                )
                        )
                    }
                    Text(
                        text = stringResource(
                            if (effectiveDynamic) {
                                R.string.theme_preview_device
                            } else {
                                R.string.theme_preview_original
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            Switch(
                checked = effectiveDynamic,
                onCheckedChange = {
                    if (supportsDynamicColor) onToggleDynamicColor()
                },
                enabled = supportsDynamicColor
            )
        }
    }
}
