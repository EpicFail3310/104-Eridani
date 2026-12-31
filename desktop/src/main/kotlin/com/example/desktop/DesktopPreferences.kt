package com.example.desktop

import com.example.domain.AppThemePreset
import com.example.domain.BaseConverter
import com.example.domain.CustomThemeConfig
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.prefs.Preferences

enum class DesktopThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

interface RadixPreferences {
    fun getSourceBase(default: Int = 10): Int
    fun getTargetBase(default: Int = 6): Int
    fun getSpeedProgress(default: Float = SpeedPreset.FAST.progress): Float
    fun getDelayAfterInputMs(default: Long = MorphSpeedConfig.DEFAULT_DELAY_MS): Long
    fun getEridianMode(default: Boolean = false): Boolean
    fun getThemeMode(default: DesktopThemeMode = DesktopThemeMode.DARK): DesktopThemeMode
    fun getThemePreset(default: AppThemePreset = AppThemePreset.DEFAULT): AppThemePreset = default
    fun getCustomThemeConfig(default: CustomThemeConfig = CustomThemeConfig()): CustomThemeConfig = default
    fun getQwertyBase36(default: Boolean = true): Boolean
    fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        themeMode: DesktopThemeMode,
        isQwertyBase36: Boolean,
        themePreset: AppThemePreset = getThemePreset(),
        customThemeConfig: CustomThemeConfig = getCustomThemeConfig(),
        flush: Boolean = true
    )
}

class JavaRadixPreferences : RadixPreferences {
    private val prefs: Preferences = Preferences.userRoot().node("com/aistudio/eridani104")
    private val flushPending = AtomicBoolean(false)
    private val flushExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "radix-prefs-flush").apply { isDaemon = true }
    }

    override fun getSourceBase(default: Int): Int =
        prefs.getInt(KEY_SOURCE_BASE, default).coerceIn(BaseConverter.MIN_BASE, BaseConverter.MAX_BASE)

    override fun getTargetBase(default: Int): Int =
        prefs.getInt(KEY_TARGET_BASE, default).coerceIn(BaseConverter.MIN_BASE, BaseConverter.MAX_BASE)

    override fun getSpeedProgress(default: Float): Float =
        prefs.getFloat(KEY_SPEED_PROGRESS, default).coerceIn(0f, 1f)

    override fun getDelayAfterInputMs(default: Long): Long =
        prefs.getLong(KEY_DELAY_AFTER_INPUT_MS, default)
            .coerceIn(MorphSpeedConfig.MIN_DELAY_MS, MorphSpeedConfig.MAX_DELAY_MS)

    override fun getEridianMode(default: Boolean): Boolean =
        prefs.getBoolean(KEY_ERIDIAN_MODE, default)

    override fun getThemeMode(default: DesktopThemeMode): DesktopThemeMode {
        val raw = prefs.get(KEY_THEME_MODE, default.name)
        return DesktopThemeMode.entries.firstOrNull { it.name == raw } ?: default
    }

    override fun getThemePreset(default: AppThemePreset): AppThemePreset {
        val raw = prefs.get(KEY_THEME_PRESET, default.id)
        return AppThemePreset.fromId(raw)
    }

    override fun getCustomThemeConfig(default: CustomThemeConfig): CustomThemeConfig =
        CustomThemeConfig(
            primaryArgb = prefs.getLong(KEY_CUSTOM_PRIMARY, default.primaryArgb),
            accentArgb = prefs.getLong(KEY_CUSTOM_ACCENT, default.accentArgb),
            backgroundArgb = prefs.getLong(KEY_CUSTOM_BACKGROUND, default.backgroundArgb)
        )

    override fun getQwertyBase36(default: Boolean): Boolean =
        prefs.getBoolean(KEY_QWERTY_BASE36, default)

    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        themeMode: DesktopThemeMode,
        isQwertyBase36: Boolean,
        themePreset: AppThemePreset,
        customThemeConfig: CustomThemeConfig,
        flush: Boolean
    ) {
        prefs.putInt(KEY_SOURCE_BASE, sourceBase)
        prefs.putInt(KEY_TARGET_BASE, targetBase)
        prefs.putFloat(KEY_SPEED_PROGRESS, speedProgress.coerceIn(0f, 1f))
        prefs.putLong(
            KEY_DELAY_AFTER_INPUT_MS,
            delayAfterInputMs.coerceIn(MorphSpeedConfig.MIN_DELAY_MS, MorphSpeedConfig.MAX_DELAY_MS)
        )
        prefs.putBoolean(KEY_ERIDIAN_MODE, isEridianMode)
        prefs.put(KEY_THEME_MODE, themeMode.name)
        prefs.put(KEY_THEME_PRESET, themePreset.id)
        prefs.putLong(KEY_CUSTOM_PRIMARY, customThemeConfig.primaryArgb)
        prefs.putLong(KEY_CUSTOM_ACCENT, customThemeConfig.accentArgb)
        prefs.putLong(KEY_CUSTOM_BACKGROUND, customThemeConfig.backgroundArgb)
        prefs.putBoolean(KEY_QWERTY_BASE36, isQwertyBase36)
        if (flush && flushPending.compareAndSet(false, true)) {
            flushExecutor.execute {
                flushPending.set(false)
                runCatching { prefs.flush() }
            }
        }
    }

    private companion object {
        const val KEY_SOURCE_BASE = "source_base"
        const val KEY_TARGET_BASE = "target_base"
        const val KEY_SPEED_PROGRESS = "speed_progress"
        const val KEY_DELAY_AFTER_INPUT_MS = "delay_after_input_ms"
        const val KEY_ERIDIAN_MODE = "eridian_mode"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_PRESET = "theme_preset"
        const val KEY_CUSTOM_PRIMARY = "custom_primary"
        const val KEY_CUSTOM_ACCENT = "custom_accent"
        const val KEY_CUSTOM_BACKGROUND = "custom_background"
        const val KEY_QWERTY_BASE36 = "qwerty_base36"
    }
}

class InMemoryRadixPreferences(
    private var source: Int = 10,
    private var target: Int = 6,
    private var speedProgress: Float = SpeedPreset.FAST.progress,
    private var delayAfterInputMs: Long = MorphSpeedConfig.DEFAULT_DELAY_MS,
    private var eridianMode: Boolean = false,
    private var themeMode: DesktopThemeMode = DesktopThemeMode.DARK,
    private var qwertyBase36: Boolean = true,
    private var themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    private var customThemeConfig: CustomThemeConfig = CustomThemeConfig()
) : RadixPreferences {
    override fun getSourceBase(default: Int): Int = source
    override fun getTargetBase(default: Int): Int = target
    override fun getSpeedProgress(default: Float): Float = speedProgress
    override fun getDelayAfterInputMs(default: Long): Long = delayAfterInputMs
    override fun getEridianMode(default: Boolean): Boolean = eridianMode
    override fun getThemeMode(default: DesktopThemeMode): DesktopThemeMode = themeMode
    override fun getThemePreset(default: AppThemePreset): AppThemePreset = themePreset
    override fun getCustomThemeConfig(default: CustomThemeConfig): CustomThemeConfig = customThemeConfig
    override fun getQwertyBase36(default: Boolean): Boolean = qwertyBase36
    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        themeMode: DesktopThemeMode,
        isQwertyBase36: Boolean,
        themePreset: AppThemePreset,
        customThemeConfig: CustomThemeConfig,
        flush: Boolean
    ) {
        this.source = sourceBase
        this.target = targetBase
        this.speedProgress = speedProgress.coerceIn(0f, 1f)
        this.delayAfterInputMs = delayAfterInputMs.coerceIn(
            MorphSpeedConfig.MIN_DELAY_MS,
            MorphSpeedConfig.MAX_DELAY_MS
        )
        this.eridianMode = isEridianMode
        this.themeMode = themeMode
        this.themePreset = themePreset
        this.customThemeConfig = customThemeConfig
        this.qwertyBase36 = isQwertyBase36
    }
}
