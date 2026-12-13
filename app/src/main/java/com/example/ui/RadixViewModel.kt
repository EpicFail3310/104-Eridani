package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.BaseConverter
import com.example.domain.DelayPreset
import com.example.domain.DigitMorphEngine
import com.example.domain.MorphFrame
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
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
    fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean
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

    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean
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
            .apply()
    }

    private companion object {
        const val KEY_SOURCE_BASE = "source_base"
        const val KEY_TARGET_BASE = "target_base"
        const val KEY_SPEED_PROGRESS = "speed_progress"
        const val KEY_DELAY_AFTER_INPUT_MS = "delay_after_input_ms"
        const val KEY_ERIDIAN_MODE = "eridian_mode"
        const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
    }
}

class InMemoryRadixPreferences(
    private var source: Int = 10,
    private var target: Int = 6,
    private var speedProgress: Float = SpeedPreset.FAST.progress,
    private var delayAfterInputMs: Long = MorphSpeedConfig.DEFAULT_DELAY_MS,
    private var eridianMode: Boolean = false,
    private var useDynamicColor: Boolean = true
) : RadixPreferences {
    override fun getSourceBase(default: Int): Int = source
    override fun getTargetBase(default: Int): Int = target
    override fun getSpeedProgress(default: Float): Float = speedProgress
    override fun getDelayAfterInputMs(default: Long): Long = delayAfterInputMs
    override fun getEridianMode(default: Boolean): Boolean = eridianMode
    override fun getUseDynamicColor(default: Boolean): Boolean = useDynamicColor
    override fun save(
        sourceBase: Int,
        targetBase: Int,
        speedProgress: Float,
        delayAfterInputMs: Long,
        isEridianMode: Boolean,
        useDynamicColor: Boolean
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
    }
}

enum class BasePickerTarget {
    SOURCE,
    TARGET
}

data class RadixUiState(
    val sourceBase: Int = 10,
    val targetBase: Int = 6,
    val inputText: String = "",
    val targetResultText: String = "",
    val displayedOutputText: String = "",
    val decimalEquivalent: String = "",
    val activeMorphIndex: Int = -1,
    val lockedDigitCount: Int = 0,
    val isMorphing: Boolean = false,
    val isEridianMode: Boolean = false,
    val useDynamicColor: Boolean = true,
    val speedConfig: MorphSpeedConfig = MorphSpeedConfig(),
    val showSpeedSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val activePicker: BasePickerTarget? = null,
    val statusNotice: String? = null
) {
    val isEridianActive: Boolean
        get() = targetBase == 6 && isEridianMode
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

        val nextInput = current.inputText + digit.uppercaseChar()
        val startFrom = resolveStartTextForInputChange(current, nextInput)
        updateConversion(nextInput, current.sourceBase, current.targetBase, startFrom = startFrom)
    }

    fun onBackspace() {
        val current = _uiState.value
        if (current.inputText.isEmpty()) return
        val nextInput = current.inputText.dropLast(1)
        val startFrom = resolveStartTextForInputChange(current, nextInput)
        updateConversion(nextInput, current.sourceBase, current.targetBase, startFrom = startFrom)
    }

    fun onClear() {
        morphJob?.cancel()
        _uiState.update {
            it.copy(
                inputText = "",
                targetResultText = "",
                displayedOutputText = "",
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
        val sanitizedAll = BaseConverter.sanitizeForBase(trimmed, current.sourceBase)
        val sanitized = sanitizedAll.take(maxLen)

        if (sanitized.isEmpty()) {
            _uiState.update {
                it.copy(statusNotice = "No valid Base ${current.sourceBase} digits in clipboard")
            }
            return
        }

        val notice = when {
            sanitizedAll.length > maxLen ->
                "Trimmed input to Base ${current.sourceBase} limit ($maxLen digits)"
            sanitized.length < trimmed.length ->
                "Filtered invalid characters for Base ${current.sourceBase}"
            else -> null
        }
        val startFrom = resolveStartTextForInputChange(current, sanitized)
        updateConversion(
            newInput = sanitized,
            sourceBase = current.sourceBase,
            targetBase = current.targetBase,
            startFrom = startFrom,
            notice = notice
        )
    }

    fun onOpenBasePicker(target: BasePickerTarget) {
        _uiState.update { it.copy(activePicker = target, statusNotice = null) }
    }

    fun onDismissBasePicker() {
        _uiState.update { it.copy(activePicker = null) }
    }

    fun onOpenSpeedSheet() {
        _uiState.update { it.copy(showSpeedSheet = true) }
    }

    fun onDismissSpeedSheet() {
        _uiState.update { it.copy(showSpeedSheet = false) }
    }

    fun onOpenSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = true) }
    }

    fun onDismissSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = false) }
    }

    fun onToggleDynamicColor() {
        val current = _uiState.value
        val next = !current.useDynamicColor
        savePrefs(current.copy(useDynamicColor = next))
        _uiState.update { it.copy(useDynamicColor = next) }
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
                savePrefs(current.copy(sourceBase = clamped))
                _uiState.update { it.copy(activePicker = null) }
                val startFrom = resolveStartTextForInputChange(current, filteredInput)
                updateConversion(
                    newInput = filteredInput,
                    sourceBase = clamped,
                    targetBase = current.targetBase,
                    startFrom = startFrom,
                    notice = notice
                )
            }

            BasePickerTarget.TARGET -> {
                savePrefs(current.copy(targetBase = clamped))
                _uiState.update { it.copy(activePicker = null) }
                val startFrom = current.displayedOutputText.ifEmpty { current.inputText }
                updateConversion(
                    newInput = current.inputText,
                    sourceBase = current.sourceBase,
                    targetBase = clamped,
                    startFrom = startFrom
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

        savePrefs(current.copy(sourceBase = newSource, targetBase = newTarget))
        val startFrom = current.displayedOutputText.ifEmpty { nextInput }
        updateConversion(
            newInput = nextInput,
            sourceBase = newSource,
            targetBase = newTarget,
            startFrom = startFrom,
            notice = notice
        )
    }

    fun onToggleEridianMode() {
        val current = _uiState.value
        if (current.targetBase != 6) return
        val next = !current.isEridianMode
        savePrefs(current.copy(isEridianMode = next))
        _uiState.update { it.copy(isEridianMode = next) }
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
            useDynamicColor = state.useDynamicColor
        )
    }

    fun replayAnimation() {
        val current = _uiState.value
        if (current.inputText.isEmpty() || current.targetResultText.isEmpty()) return
        launchMorphAnimation(
            startText = current.inputText,
            targetText = current.targetResultText,
            speed = current.speedConfig
        )
    }

    fun clearStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    private fun resolveStartTextForInputChange(current: RadixUiState, nextInput: String): String {
        val shouldMirror = current.displayedOutputText.isEmpty() ||
            current.displayedOutputText == current.inputText
        return if (shouldMirror) nextInput else current.displayedOutputText
    }

    private fun updateConversion(
        newInput: String,
        sourceBase: Int,
        targetBase: Int,
        startFrom: String,
        notice: String? = null
    ) {
        val result = BaseConverter.convert(newInput, sourceBase, targetBase)

        _uiState.update {
            it.copy(
                sourceBase = sourceBase,
                targetBase = targetBase,
                inputText = result.inputNormalized,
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
                    activeMorphIndex = -1,
                    lockedDigitCount = 0,
                    isMorphing = false
                )
            }
            return
        }

        launchMorphAnimation(
            startText = startFrom,
            targetText = result.targetText,
            speed = _uiState.value.speedConfig
        )
    }

    private fun launchMorphAnimation(
        startText: String,
        targetText: String,
        speed: MorphSpeedConfig
    ) {
        morphJob?.cancel()

        val frames: List<MorphFrame> = DigitMorphEngine.buildMorphFrames(
            startText = startText,
            targetText = targetText,
            maxStepsPerDigit = speed.maxStepsPerDigit,
            stride = speed.cycleStride
        )

        if (frames.size <= 1) {
            _uiState.update {
                it.copy(
                    displayedOutputText = targetText,
                    activeMorphIndex = -1,
                    lockedDigitCount = targetText.length,
                    isMorphing = false
                )
            }
            return
        }

        val stepDelay = DigitMorphEngine.stepDelayMs(frames.size, speed)

        morphJob = viewModelScope.launch {
            val first = frames.first()
            _uiState.update {
                it.copy(
                    displayedOutputText = first.text,
                    activeMorphIndex = first.activeIndex,
                    lockedDigitCount = first.lockedCount,
                    isMorphing = true
                )
            }

            // Pause after input before transforming digits
            delay(speed.initialDelayMs)

            for (i in 1 until frames.size) {
                val frame = frames[i]
                _uiState.update {
                    it.copy(
                        displayedOutputText = frame.text,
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
