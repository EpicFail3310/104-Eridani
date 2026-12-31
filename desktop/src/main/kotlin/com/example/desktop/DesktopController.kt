package com.example.desktop

import com.example.domain.AppThemePreset
import com.example.domain.BaseConverter
import com.example.domain.CustomThemeConfig
import com.example.domain.DelayPreset
import com.example.domain.DigitMorphEngine
import com.example.domain.MorphFrame
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BasePickerTarget {
    SOURCE,
    TARGET
}

enum class AppTab {
    CONVERTER,
    CALCULATOR
}

enum class SettingsTab {
    APPEARANCE,
    SPEED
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
    val themeMode: DesktopThemeMode = DesktopThemeMode.DARK,
    val themePreset: AppThemePreset = AppThemePreset.DEFAULT,
    val customThemeConfig: CustomThemeConfig = CustomThemeConfig(),
    val isQwertyBase36: Boolean = true,
    val speedConfig: MorphSpeedConfig = MorphSpeedConfig(),
    val showSettings: Boolean = false,
    val selectedSettingsTab: SettingsTab = SettingsTab.APPEARANCE,
    val selectedAppTab: AppTab = AppTab.CONVERTER,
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

class DesktopRadixController(
    private val scope: CoroutineScope,
    private val prefs: RadixPreferences = JavaRadixPreferences()
) {
    private val _uiState = MutableStateFlow(
        RadixUiState(
            sourceBase = prefs.getSourceBase(10),
            targetBase = prefs.getTargetBase(6),
            isEridianMode = prefs.getEridianMode(false),
            themeMode = prefs.getThemeMode(DesktopThemeMode.DARK),
            themePreset = prefs.getThemePreset(AppThemePreset.DEFAULT),
            customThemeConfig = prefs.getCustomThemeConfig(CustomThemeConfig()),
            isQwertyBase36 = prefs.getQwertyBase36(true),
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
        val resolved = if (current.sourceBase == 6) {
            val senary = BaseConverter.sanitizeSenaryInput(digit.toString())
            if (senary.digits.length == 1 && !senary.hadInvalidChars) {
                if (senary.containedEridianSymbols && !current.isSourceEridianInput) {
                    _uiState.update { it.copy(isSourceEridianInput = true) }
                }
                senary.digits[0]
            } else {
                digit
            }
        } else {
            digit
        }

        if (!BaseConverter.isValidCharForBase(resolved, current.sourceBase)) return
        val maxLen = BaseConverter.maxInputLengthForBase(current.sourceBase)
        if (current.inputText.length >= maxLen) return

        val stateNow = _uiState.value
        val cursor = stateNow.cursorIndex.coerceIn(0, stateNow.inputText.length)
        val ch = resolved.uppercaseChar()
        val nextInput = stateNow.inputText.substring(0, cursor) + ch + stateNow.inputText.substring(cursor)
        val (startFrom, startMask) = resolveStartForInputChange(stateNow, nextInput)
        updateConversion(
            newInput = nextInput,
            sourceBase = stateNow.sourceBase,
            targetBase = stateNow.targetBase,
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

    fun onSelectSettingsTab(tab: SettingsTab) {
        _uiState.update { it.copy(selectedSettingsTab = tab) }
    }

    fun onSelectAppTab(tab: AppTab) {
        _uiState.update { it.copy(selectedAppTab = tab, activePicker = null) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun onSelectThemeMode(mode: DesktopThemeMode) {
        val current = _uiState.value
        savePrefs(current.copy(themeMode = mode))
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun onSelectThemePreset(preset: AppThemePreset) {
        val current = _uiState.value
        savePrefs(current.copy(themePreset = preset))
        _uiState.update { it.copy(themePreset = preset) }
    }

    fun onUpdateCustomTheme(config: CustomThemeConfig) {
        val current = _uiState.value
        val updated = current.copy(
            themePreset = AppThemePreset.CUSTOM,
            customThemeConfig = config
        )
        savePrefs(updated)
        _uiState.update {
            it.copy(
                themePreset = AppThemePreset.CUSTOM,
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
        savePrefs(current.copy(speedConfig = nextConfig), flush = false)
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
        savePrefs(current.copy(speedConfig = nextConfig), flush = false)
        _uiState.update { it.copy(speedConfig = nextConfig) }
    }

    fun onSpeedOrDelayChangeFinished() {
        savePrefs(_uiState.value, flush = true)
        if (_uiState.value.inputText.isNotEmpty()) {
            replayAnimation()
        }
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

    private fun savePrefs(state: RadixUiState, flush: Boolean = true) {
        prefs.save(
            sourceBase = state.sourceBase,
            targetBase = state.targetBase,
            speedProgress = state.speedConfig.clampedProgress,
            delayAfterInputMs = state.speedConfig.initialDelayMs,
            isEridianMode = state.isEridianMode,
            themeMode = state.themeMode,
            isQwertyBase36 = state.isQwertyBase36,
            themePreset = state.themePreset,
            customThemeConfig = state.customThemeConfig,
            flush = flush
        )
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

        morphJob = scope.launch {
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
}
