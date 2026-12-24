package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.AppThemePreset
import com.example.domain.BaseConverter
import com.example.domain.CustomThemeConfig
import com.example.domain.DelayPreset
import com.example.domain.DigitMorphEngine
import com.example.domain.MorphFrame
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface RadixPreferences {
    fun getSourceBase(default: Int = 10): Int
    fun getTargetBase(default: Int = 6): Int
    fun getSpeedProgress(default: Float = SpeedPreset.FAST.progress): Float
    fun getDelayAfterInputMs(default: Long = MorphSpeedConfig.DEFAULT_DELAY_MS): Long
    fun getEridianMode(default: Boolean = false): Boolean
    fun getUseDynamicColor(default: Boolean = true): Boolean
    fun getQwertyBase36(default: Boolean = false): Boolean
    fun getThemeMode(default: AppThemeMode = AppThemeMode.SYSTEM): AppThemeMode = default
    fun getThemePreset(default: AppThemePreset = AppThemePreset.DEFAULT): AppThemePreset = default
    fun getCustomThemeConfig(default: CustomThemeConfig = CustomThemeConfig()): CustomThemeConfig = default
    fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean,
        isQwertyBase36: Boolean,
        themeMode: AppThemeMode = AppThemeMode.SYSTEM,
        themePreset: AppThemePreset = AppThemePreset.DEFAULT,
        customThemeConfig: CustomThemeConfig = CustomThemeConfig()
    )
}

class SharedPrefsRadixPreferences(context: Context) : RadixPreferences {
    private val prefs = context.getSharedPreferences("radix_prefs", Context.MODE_PRIVATE)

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

    override fun getUseDynamicColor(default: Boolean): Boolean =
        prefs.getBoolean(KEY_USE_DYNAMIC_COLOR, default)

    override fun getQwertyBase36(default: Boolean): Boolean =
        prefs.getBoolean(KEY_QWERTY_BASE36, default)

    override fun getThemeMode(default: AppThemeMode): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, default.name)
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: default
    }

    override fun getThemePreset(default: AppThemePreset): AppThemePreset =
        AppThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, default.id))

    override fun getCustomThemeConfig(default: CustomThemeConfig): CustomThemeConfig =
        CustomThemeConfig(
            primaryArgb = prefs.getLong(KEY_CUSTOM_PRIMARY, default.primaryArgb),
            accentArgb = prefs.getLong(KEY_CUSTOM_ACCENT, default.accentArgb),
            backgroundArgb = prefs.getLong(KEY_CUSTOM_BG, default.backgroundArgb)
        )

    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean,
        isQwertyBase36: Boolean,
        themeMode: AppThemeMode,
        themePreset: AppThemePreset,
        customThemeConfig: CustomThemeConfig
    ) {
        prefs.edit()
            .putInt(KEY_SOURCE_BASE, sourceBase)
            .putInt(KEY_TARGET_BASE, targetBase)
            .putFloat(KEY_SPEED_PROGRESS, speedProgress.coerceIn(0f, 1f))
            .putLong(
                KEY_DELAY_AFTER_INPUT_MS,
                delayAfterInputMs.coerceIn(MorphSpeedConfig.MIN_DELAY_MS, MorphSpeedConfig.MAX_DELAY_MS)
            )
            .putBoolean(KEY_ERIDIAN_MODE, isEridianMode)
            .putBoolean(KEY_USE_DYNAMIC_COLOR, useDynamicColor)
            .putBoolean(KEY_QWERTY_BASE36, isQwertyBase36)
            .putString(KEY_THEME_MODE, themeMode.name)
            .putString(KEY_THEME_PRESET, themePreset.id)
            .putLong(KEY_CUSTOM_PRIMARY, customThemeConfig.primaryArgb)
            .putLong(KEY_CUSTOM_ACCENT, customThemeConfig.accentArgb)
            .putLong(KEY_CUSTOM_BG, customThemeConfig.backgroundArgb)
            .apply()
    }

    private companion object {
        const val KEY_SOURCE_BASE = "source_base"
        const val KEY_TARGET_BASE = "target_base"
        const val KEY_SPEED_PROGRESS = "speed_progress"
        const val KEY_DELAY_AFTER_INPUT_MS = "delay_after_input_ms"
        const val KEY_ERIDIAN_MODE = "eridian_mode"
        const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
        const val KEY_QWERTY_BASE36 = "qwerty_base36"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_THEME_PRESET = "theme_preset"
        const val KEY_CUSTOM_PRIMARY = "custom_primary"
        const val KEY_CUSTOM_ACCENT = "custom_accent"
        const val KEY_CUSTOM_BG = "custom_background"
    }
}

class InMemoryRadixPreferences(
    private var source: Int = 10,
    private var target: Int = 6,
    private var speedProgress: Float = SpeedPreset.FAST.progress,
    private var delayAfterInputMs: Long = MorphSpeedConfig.DEFAULT_DELAY_MS,
    private var eridianMode: Boolean = false,
    private var useDynamicColor: Boolean = true,
    private var qwertyBase36: Boolean = false,
    private var themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    private var themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    private var customThemeConfig: CustomThemeConfig = CustomThemeConfig()
) : RadixPreferences {
    override fun getSourceBase(default: Int): Int = source
    override fun getTargetBase(default: Int): Int = target
    override fun getSpeedProgress(default: Float): Float = speedProgress
    override fun getDelayAfterInputMs(default: Long): Long = delayAfterInputMs
    override fun getEridianMode(default: Boolean): Boolean = eridianMode
    override fun getUseDynamicColor(default: Boolean): Boolean = useDynamicColor
    override fun getQwertyBase36(default: Boolean): Boolean = qwertyBase36
    override fun getThemeMode(default: AppThemeMode): AppThemeMode = themeMode
    override fun getThemePreset(default: AppThemePreset): AppThemePreset = themePreset
    override fun getCustomThemeConfig(default: CustomThemeConfig): CustomThemeConfig = customThemeConfig
    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean,
        isQwertyBase36: Boolean,
        themeMode: AppThemeMode,
        themePreset: AppThemePreset,
        customThemeConfig: CustomThemeConfig
    ) {
        this.source = sourceBase
        this.target = targetBase
        this.speedProgress = speedProgress.coerceIn(0f, 1f)
        this.delayAfterInputMs = delayAfterInputMs.coerceIn(
            MorphSpeedConfig.MIN_DELAY_MS,
            MorphSpeedConfig.MAX_DELAY_MS
        )
        this.eridianMode = isEridianMode
        this.useDynamicColor = useDynamicColor
        this.qwertyBase36 = isQwertyBase36
        this.themeMode = themeMode
        this.themePreset = themePreset
        this.customThemeConfig = customThemeConfig
    }
}

enum class BasePickerTarget {
    SOURCE,
    TARGET
}

enum class SettingsTab {
    APPEARANCE,
    SPEED
}

enum class AppTab {
    CONVERTER,
    CALCULATOR
}

data class RadixUiState(
    val sourceBase: Int = 10,
    val targetBase: Int = 6,
    val inputText: String = "",
    val cursorIndex: Int = 0,
    val targetResultText: String = "",
    val displayedOutputText: String = "",
    val displayedEridianMask: List<Boolean> = emptyList(),
    val decimalEquivalent: String = "",
    val activeMorphIndex: Int = -1,
    val lockedDigitCount: Int = 0,
    val isMorphing: Boolean = false,
    val isEridianMode: Boolean = false,
    val isSourceEridianInput: Boolean = false,
    val useDynamicColor: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    val customThemeConfig: CustomThemeConfig = CustomThemeConfig(),
    val isQwertyBase36: Boolean = false,
    val speedConfig: MorphSpeedConfig = MorphSpeedConfig(),
    val showSettings: Boolean = false,
    val selectedAppTab: AppTab = AppTab.CONVERTER,
    val selectedSettingsTab: SettingsTab = SettingsTab.APPEARANCE,
    val activePicker: BasePickerTarget? = null,
    val statusNotice: String? = null
) {
    val isEridianActive: Boolean
        get() = targetBase == 6 && isEridianMode

    val isSourceEridianActive: Boolean
        get() = sourceBase == 6 && isSourceEridianInput

    val copyableOutputText: String
        get() = if (isEridianActive) {
            BaseConverter.formatAsEridian(targetResultText)
        } else {
            targetResultText
        }
}

class RadixViewModel(
    private val prefs: RadixPreferences = InMemoryRadixPreferences()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RadixUiState(
            sourceBase = prefs.getSourceBase(10),
            targetBase = prefs.getTargetBase(6),
            isEridianMode = prefs.getEridianMode(false),
            useDynamicColor = prefs.getUseDynamicColor(true),
            themeMode = prefs.getThemeMode(AppThemeMode.SYSTEM),
            themePreset = prefs.getThemePreset(AppThemePreset.DEFAULT),
            customThemeConfig = prefs.getCustomThemeConfig(CustomThemeConfig()),
            isQwertyBase36 = prefs.getQwertyBase36(false),
            speedConfig = MorphSpeedConfig(
                cyclingProgress = prefs.getSpeedProgress(SpeedPreset.FAST.progress),
                delayAfterInputMs = prefs.getDelayAfterInputMs(MorphSpeedConfig.DEFAULT_DELAY_MS)
            )
        )
    )
    val uiState: StateFlow<RadixUiState> = _uiState.asStateFlow()

    private var morphJob: Job? = null

    fun onDigitTap(digit: Char) {
        val current = _uiState.value
        if (!BaseConverter.isValidCharForBase(digit, current.sourceBase)) return
        val maxLen = BaseConverter.maxInputLengthForBase(current.sourceBase)
        if (current.inputText.length >= maxLen) return

        val cursor = current.cursorIndex.coerceIn(0, current.inputText.length)
        val ch = digit.uppercaseChar()
        val nextInput = current.inputText.substring(0, cursor) + ch + current.inputText.substring(cursor)
        val (startFrom, startMask) = resolveStartForInputChange(current, nextInput)
        updateConversion(
            newInput = nextInput,
            sourceBase = current.sourceBase,
            targetBase = current.targetBase,
            startFrom = startFrom,
            startEridianMask = startMask,
            newCursorIndex = cursor + 1
        )
    }

    fun onBackspace() {
        val current = _uiState.value
        if (current.inputText.isEmpty()) return
        val cursor = current.cursorIndex.coerceIn(0, current.inputText.length)
        if (cursor <= 0) return
        val nextInput = current.inputText.substring(0, cursor - 1) + current.inputText.substring(cursor)
        val (startFrom, startMask) = resolveStartForInputChange(current, nextInput)
        updateConversion(
            newInput = nextInput,
            sourceBase = current.sourceBase,
            targetBase = current.targetBase,
            startFrom = startFrom,
            startEridianMask = startMask,
            newCursorIndex = cursor - 1
        )
    }

    fun onSetCursorIndex(index: Int) {
        _uiState.update {
            it.copy(cursorIndex = index.coerceIn(0, it.inputText.length))
        }
    }

    fun onMoveCursorLeft() {
        _uiState.update {
            val cur = it.cursorIndex.coerceIn(0, it.inputText.length)
            it.copy(cursorIndex = (cur - 1).coerceAtLeast(0))
        }
    }

    fun onMoveCursorRight() {
        _uiState.update {
            val cur = it.cursorIndex.coerceIn(0, it.inputText.length)
            it.copy(cursorIndex = (cur + 1).coerceAtMost(it.inputText.length))
        }
    }

    fun onClear() {
        morphJob?.cancel()
        _uiState.update {
            it.copy(
                inputText = "",
                cursorIndex = 0,
                targetResultText = "",
                displayedOutputText = "",
                displayedEridianMask = emptyList(),
                decimalEquivalent = "",
                activeMorphIndex = -1,
                lockedDigitCount = 0,
                isMorphing = false,
                statusNotice = null
            )
        }
    }

    fun onPaste(rawClipboard: String) {
        val current = _uiState.value
        val trimmed = rawClipboard.trim()
        if (trimmed.isEmpty()) return

        val maxLen = BaseConverter.maxInputLengthForBase(current.sourceBase)
        val senaryResult = if (current.sourceBase == 6) {
            BaseConverter.sanitizeSenaryInput(trimmed)
        } else {
            null
        }
        val sanitizedAll = senaryResult?.digits
            ?: BaseConverter.sanitizeForBase(trimmed, current.sourceBase)

        val cursor = current.cursorIndex.coerceIn(0, current.inputText.length)
        val insertInMiddle = current.inputText.isNotEmpty() && cursor < current.inputText.length
        val available = if (insertInMiddle) (maxLen - current.inputText.length).coerceAtLeast(0) else maxLen
        val sanitizedChunk = sanitizedAll.take(available)

        if (sanitizedAll.isEmpty() || (insertInMiddle && sanitizedChunk.isEmpty())) {
            val msg = if (sanitizedAll.isEmpty()) {
                "No valid Base ${current.sourceBase} digits in clipboard"
            } else {
                "Base ${current.sourceBase} input limit reached ($maxLen digits)"
            }
            _uiState.update { it.copy(statusNotice = msg) }
            return
        }

        val combined = if (insertInMiddle) {
            current.inputText.substring(0, cursor) + sanitizedChunk + current.inputText.substring(cursor)
        } else {
            sanitizedChunk
        }
        val nextCursor = if (insertInMiddle) cursor + sanitizedChunk.length else combined.length

        val notice = when {
            sanitizedAll.length > available ->
                "Trimmed input to Base ${current.sourceBase} limit ($maxLen digits)"
            senaryResult != null ->
                if (senaryResult.hadInvalidChars) {
                    "Filtered invalid characters for Base ${current.sourceBase}"
                } else {
                    null
                }
            sanitizedAll.length < trimmed.length ->
                "Filtered invalid characters for Base ${current.sourceBase}"
            else -> null
        }

        val nextSourceEridian =
            if (current.sourceBase == 6 && senaryResult?.containedEridianSymbols == true) {
                true
            } else {
                current.isSourceEridianInput
            }
        val stateForStart = if (nextSourceEridian != current.isSourceEridianInput) {
            _uiState.update { it.copy(isSourceEridianInput = nextSourceEridian) }
            current.copy(isSourceEridianInput = nextSourceEridian)
        } else {
            current
        }

        val (startFrom, startMask) = resolveStartForInputChange(stateForStart, combined)
        updateConversion(
            newInput = combined,
            sourceBase = current.sourceBase,
            targetBase = current.targetBase,
            startFrom = startFrom,
            startEridianMask = startMask,
            notice = notice,
            newCursorIndex = nextCursor
        )
    }

    fun onOpenBasePicker(target: BasePickerTarget) {
        _uiState.update { it.copy(activePicker = target, statusNotice = null) }
    }

    fun onDismissBasePicker() {
        _uiState.update { it.copy(activePicker = null) }
    }

    fun onOpenSettings(tab: SettingsTab = SettingsTab.APPEARANCE) {
        _uiState.update {
            it.copy(
                showSettings = true,
                selectedSettingsTab = tab
            )
        }
    }

    fun onSelectAppTab(tab: AppTab) {
        _uiState.update { it.copy(selectedAppTab = tab) }
    }

    fun onSelectSettingsTab(tab: SettingsTab) {
        _uiState.update { it.copy(selectedSettingsTab = tab) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun onToggleDynamicColor() {
        val current = _uiState.value
        val next = !current.useDynamicColor
        val nextPreset = if (next) AppThemePreset.DEFAULT else current.themePreset
        val updated = current.copy(useDynamicColor = next, themePreset = nextPreset)
        savePrefs(updated)
        _uiState.update { it.copy(useDynamicColor = next, themePreset = nextPreset) }
    }

    fun onSelectDynamicColor() {
        val current = _uiState.value
        val updated = current.copy(useDynamicColor = true, themePreset = AppThemePreset.DEFAULT)
        savePrefs(updated)
        _uiState.update { it.copy(useDynamicColor = true, themePreset = AppThemePreset.DEFAULT) }
    }

    fun onSelectThemeMode(mode: AppThemeMode) {
        val current = _uiState.value
        val updated = current.copy(themeMode = mode)
        savePrefs(updated)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun onSelectThemePreset(preset: AppThemePreset) {
        val current = _uiState.value
        val nextDynamic = if (preset == AppThemePreset.DEFAULT) false else false
        val updated = current.copy(themePreset = preset, useDynamicColor = nextDynamic)
        savePrefs(updated)
        _uiState.update { it.copy(themePreset = preset, useDynamicColor = nextDynamic) }
    }

    fun onUpdateCustomTheme(config: CustomThemeConfig) {
        val current = _uiState.value
        val updated = current.copy(
            themePreset = AppThemePreset.CUSTOM,
            useDynamicColor = false,
            customThemeConfig = config
        )
        savePrefs(updated)
        _uiState.update {
            it.copy(
                themePreset = AppThemePreset.CUSTOM,
                useDynamicColor = false,
                customThemeConfig = config
            )
        }
    }

    fun onResetCustomTheme() {
        onUpdateCustomTheme(CustomThemeConfig())
    }

    fun onSetQwertyBase36(enabled: Boolean) {
        val current = _uiState.value
        if (current.isQwertyBase36 == enabled) return
        savePrefs(current.copy(isQwertyBase36 = enabled))
        _uiState.update { it.copy(isQwertyBase36 = enabled) }
    }

    fun onSetSourceEridianInput(enabled: Boolean) {
        val current = _uiState.value
        if (current.sourceBase != 6) return
        _uiState.update { it.copy(isSourceEridianInput = enabled) }
    }

    fun onSelectBase(target: BasePickerTarget, newBase: Int) {
        val clamped = newBase.coerceIn(BaseConverter.MIN_BASE, BaseConverter.MAX_BASE)
        val current = _uiState.value

        when (target) {
            BasePickerTarget.SOURCE -> {
                val maxLen = BaseConverter.maxInputLengthForBase(clamped)
                val sanitized = BaseConverter.sanitizeForBase(current.inputText, clamped)
                val filteredInput = sanitized.take(maxLen)
                val notice = if (filteredInput.length < current.inputText.length) {
                    "Adjusted digits to fit Base $clamped"
                } else {
                    null
                }
                val nextSourceEridian = if (clamped == 6) current.isSourceEridianInput else false
                val updatedState = current.copy(
                    sourceBase = clamped,
                    isSourceEridianInput = nextSourceEridian,
                    activePicker = null
                )
                savePrefs(updatedState)
                _uiState.update {
                    it.copy(
                        isSourceEridianInput = nextSourceEridian,
                        activePicker = null
                    )
                }
                val (startFrom, startMask) = resolveStartForInputChange(updatedState, filteredInput)
                updateConversion(
                    newInput = filteredInput,
                    sourceBase = clamped,
                    targetBase = current.targetBase,
                    startFrom = startFrom,
                    startEridianMask = startMask,
                    notice = notice
                )
            }

            BasePickerTarget.TARGET -> {
                savePrefs(current.copy(targetBase = clamped))
                _uiState.update { it.copy(activePicker = null) }
                val startFrom = current.displayedOutputText.ifEmpty { current.inputText }
                val startMask = if (current.displayedOutputText.isNotEmpty()) {
                    current.displayedEridianMask
                } else {
                    List(startFrom.length) { current.isSourceEridianActive }
                }
                updateConversion(
                    newInput = current.inputText,
                    sourceBase = current.sourceBase,
                    targetBase = clamped,
                    startFrom = startFrom,
                    startEridianMask = startMask
                )
            }
        }
    }

    fun onSwapBases() {
        val current = _uiState.value
        val newSource = current.targetBase
        val newTarget = current.sourceBase

        val maxLen = BaseConverter.maxInputLengthForBase(newSource)
        val rawNext = if (current.targetResultText.isNotEmpty()) {
            BaseConverter.sanitizeForBase(current.targetResultText, newSource)
        } else {
            BaseConverter.sanitizeForBase(current.inputText, newSource)
        }
        val nextInput = rawNext.take(maxLen)
        val notice = if (nextInput.length < rawNext.length) {
            "Trimmed input to Base $newSource limit ($maxLen digits)"
        } else {
            null
        }

        val nextSourceEridian = (newSource == 6) && current.isEridianActive
        val nextTargetEridian = if (newTarget == 6) current.isSourceEridianActive else current.isEridianMode

        val updatedState = current.copy(
            sourceBase = newSource,
            targetBase = newTarget,
            isSourceEridianInput = nextSourceEridian,
            isEridianMode = nextTargetEridian
        )
        savePrefs(updatedState)
        _uiState.update {
            it.copy(
                isSourceEridianInput = nextSourceEridian,
                isEridianMode = nextTargetEridian
            )
        }
        val startFrom = current.displayedOutputText.ifEmpty { nextInput }
        val startMask = if (current.displayedOutputText.isNotEmpty()) {
            current.displayedEridianMask
        } else {
            List(startFrom.length) { nextSourceEridian }
        }
        updateConversion(
            newInput = nextInput,
            sourceBase = newSource,
            targetBase = newTarget,
            startFrom = startFrom,
            startEridianMask = startMask,
            notice = notice
        )
    }

    fun onToggleEridianMode() {
        val current = _uiState.value
        if (current.targetBase != 6) return
        val next = !current.isEridianMode
        savePrefs(current.copy(isEridianMode = next))
        _uiState.update { it.copy(isEridianMode = next) }

        if (current.targetResultText.isNotEmpty()) {
            val startText = current.displayedOutputText.ifEmpty { current.targetResultText }
            val startMask = if (current.displayedOutputText.isNotEmpty()) {
                current.displayedEridianMask
            } else {
                List(startText.length) { !next }
            }
            launchMorphAnimation(
                startText = startText,
                targetText = current.targetResultText,
                speed = current.speedConfig,
                startEridianMask = startMask,
                targetIsEridian = next,
                initialDelayOverrideMs = if (startText.length > 48) 0L else null,
                maxStepDelayOverrideMs = if (startText.length > 48) 16L else null
            )
        }
    }

    fun onSelectSpeedPreset(preset: SpeedPreset) {
        val current = _uiState.value
        val nextConfig = current.speedConfig.copy(cyclingProgress = preset.progress)
        savePrefs(current.copy(speedConfig = nextConfig))
        _uiState.update { it.copy(speedConfig = nextConfig) }
        if (current.inputText.isNotEmpty()) {
            replayAnimation()
        }
    }

    fun onSpeedProgressChange(progress: Float) {
        val current = _uiState.value
        val nextConfig = current.speedConfig.copy(cyclingProgress = progress)
        savePrefs(current.copy(speedConfig = nextConfig))
        _uiState.update { it.copy(speedConfig = nextConfig) }
    }

    fun onSelectDelayPreset(preset: DelayPreset) {
        val current = _uiState.value
        val nextConfig = current.speedConfig.copy(delayAfterInputMs = preset.delayMs)
        savePrefs(current.copy(speedConfig = nextConfig))
        _uiState.update { it.copy(speedConfig = nextConfig) }
        if (current.inputText.isNotEmpty()) {
            replayAnimation()
        }
    }

    fun onDelayChange(delayMs: Long) {
        val current = _uiState.value
        val nextConfig = current.speedConfig.copy(delayAfterInputMs = delayMs)
        savePrefs(current.copy(speedConfig = nextConfig))
        _uiState.update { it.copy(speedConfig = nextConfig) }
    }

    fun onSpeedOrDelayChangeFinished() {
        if (_uiState.value.inputText.isNotEmpty()) {
            replayAnimation()
        }
    }

    private fun savePrefs(state: RadixUiState) {
        prefs.save(
            sourceBase = state.sourceBase,
            targetBase = state.targetBase,
            speedProgress = state.speedConfig.clampedProgress,
            delayAfterInputMs = state.speedConfig.initialDelayMs,
            isEridianMode = state.isEridianMode,
            useDynamicColor = state.useDynamicColor,
            isQwertyBase36 = state.isQwertyBase36,
            themeMode = state.themeMode,
            themePreset = state.themePreset,
            customThemeConfig = state.customThemeConfig
        )
    }

    fun replayAnimation() {
        val current = _uiState.value
        if (current.inputText.isEmpty() || current.targetResultText.isEmpty()) return
        launchMorphAnimation(
            startText = current.inputText,
            targetText = current.targetResultText,
            speed = current.speedConfig,
            startEridianMask = List(current.inputText.length) { current.isSourceEridianActive },
            targetIsEridian = current.isEridianActive
        )
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    private fun resolveStartForInputChange(
        current: RadixUiState,
        nextInput: String
    ): Pair<String, List<Boolean>> {
        if (current.displayedOutputText.isEmpty()) {
            return nextInput to List(nextInput.length) { current.isSourceEridianActive }
        }
        if (current.displayedOutputText == current.inputText &&
            nextInput.startsWith(current.displayedOutputText)
        ) {
            val prefixLen = current.displayedOutputText.length
            val prefixMask = List(prefixLen) { idx ->
                current.displayedEridianMask.getOrElse(idx) { current.isSourceEridianActive }
            }
            val suffixMask = List(nextInput.length - prefixLen) { current.isSourceEridianActive }
            return nextInput to (prefixMask + suffixMask)
        }
        return current.displayedOutputText to current.displayedEridianMask
    }

    private fun updateConversion(
        newInput: String,
        sourceBase: Int,
        targetBase: Int,
        startFrom: String,
        startEridianMask: List<Boolean> = emptyList(),
        notice: String? = null,
        newCursorIndex: Int? = null
    ) {
        val result = BaseConverter.convert(newInput, sourceBase, targetBase)
        val resolvedCursor = (newCursorIndex ?: result.inputNormalized.length)
            .coerceIn(0, result.inputNormalized.length)

        _uiState.update {
            it.copy(
                sourceBase = sourceBase,
                targetBase = targetBase,
                inputText = result.inputNormalized,
                cursorIndex = resolvedCursor,
                targetResultText = result.targetText,
                decimalEquivalent = result.decimalText,
                statusNotice = notice
            )
        }

        if (result.targetText.isEmpty()) {
            morphJob?.cancel()
            _uiState.update {
                it.copy(
                    displayedOutputText = "",
                    displayedEridianMask = emptyList(),
                    activeMorphIndex = -1,
                    lockedDigitCount = 0,
                    isMorphing = false
                )
            }
            return
        }

        val stateAfterUpdate = _uiState.value
        launchMorphAnimation(
            startText = startFrom,
            targetText = result.targetText,
            speed = stateAfterUpdate.speedConfig,
            startEridianMask = startEridianMask,
            targetIsEridian = stateAfterUpdate.isEridianActive
        )
    }

    private fun launchMorphAnimation(
        startText: String,
        targetText: String,
        speed: MorphSpeedConfig,
        startEridianMask: List<Boolean> = emptyList(),
        targetIsEridian: Boolean = false,
        initialDelayOverrideMs: Long? = null,
        maxStepDelayOverrideMs: Long? = null
    ) {
        morphJob?.cancel()

        val frames: List<MorphFrame> = DigitMorphEngine.buildMorphFrames(
            startText = startText,
            targetText = targetText,
            maxStepsPerDigit = speed.maxStepsPerDigit,
            stride = speed.cycleStride,
            startEridianMask = startEridianMask,
            targetIsEridian = targetIsEridian
        )

        if (frames.size <= 1) {
            val finalMask = frames.firstOrNull()?.eridianMask
                ?: List(targetText.length) { targetIsEridian }
            _uiState.update {
                it.copy(
                    displayedOutputText = targetText,
                    displayedEridianMask = finalMask,
                    activeMorphIndex = -1,
                    lockedDigitCount = targetText.length,
                    isMorphing = false
                )
            }
            return
        }

        val computedStepDelay = DigitMorphEngine.stepDelayMs(frames.size, speed)
        val stepDelay = maxStepDelayOverrideMs?.let { computedStepDelay.coerceAtMost(it) }
            ?: computedStepDelay
        val initialDelay = initialDelayOverrideMs ?: speed.initialDelayMs

        morphJob = viewModelScope.launch {
            val first = frames.first()
            _uiState.update {
                it.copy(
                    displayedOutputText = first.text,
                    displayedEridianMask = first.eridianMask,
                    activeMorphIndex = first.activeIndex,
                    lockedDigitCount = first.lockedCount,
                    isMorphing = true
                )
            }

            // Pause after input before transforming digits
            if (initialDelay > 0L) {
                delay(initialDelay)
            }

            for (i in 1 until frames.size) {
                val frame = frames[i]
                _uiState.update {
                    it.copy(
                        displayedOutputText = frame.text,
                        displayedEridianMask = frame.eridianMask,
                        activeMorphIndex = frame.activeIndex,
                        lockedDigitCount = frame.lockedCount,
                        isMorphing = !frame.isFinal
                    )
                }
                if (!frame.isFinal) {
                    delay(if (frame.isFastLengthStep) speed.lengthAdjustStepMs else stepDelay)
                }
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RadixViewModel(SharedPrefsRadixPreferences(context.applicationContext)) as T
                }
            }
    }
}
