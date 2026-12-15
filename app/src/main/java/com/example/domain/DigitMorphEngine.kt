package com.example.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

enum class SpeedPreset(val progress: Float) {
    SLOW(0.0f),
    FAST(0.50f),
    TURBO(0.78f),
    HYPER(1.0f);

    companion object {
        fun fromProgress(progress: Float): SpeedPreset? =
            entries.minByOrNull { abs(progress - it.progress) }
                ?.takeIf { abs(progress - it.progress) < 0.06f }
    }
}

enum class DelayPreset(val delayMs: Long) {
    SHORT(100L),
    DEFAULT(400L),
    MEDIUM(650L),
    LONG(1000L);

    companion object {
        fun fromDelayMs(delayMs: Long): DelayPreset? =
            entries.firstOrNull { abs(delayMs - it.delayMs) <= 20L }
    }
}

data class MorphSpeedConfig(
    val cyclingProgress: Float = SpeedPreset.FAST.progress,
    val delayAfterInputMs: Long = DEFAULT_DELAY_MS
) {
    val clampedProgress: Float = cyclingProgress.coerceIn(0f, 1f)
    val initialDelayMs: Long = delayAfterInputMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)

    // Non-linear curve from 130ms (Slow) down to 6ms (Hyper)
    val baseStepMs: Long
        get() = (6f + 124f * (1f - clampedProgress).pow(1.6f)).roundToLong()

    // Same fast length-adjustment cadence for both appearing zeroes and disappearing digits
    val lengthAdjustStepMs: Long
        get() = (baseStepMs * 0.45f).roundToLong().coerceAtLeast(4L)

    // Skip intermediate digits at Turbo and Hyper speeds
    val cycleStride: Int
        get() = when {
            clampedProgress >= 0.90f -> 4
            clampedProgress >= 0.68f -> 2
            else -> 1
        }

    val maxStepsPerDigit: Int
        get() = when {
            clampedProgress >= 0.90f -> 2
            clampedProgress >= 0.68f -> 5
            else -> 10
        }

    // Morph phase duration cap independent of initial input delay
    val maxMorphDurationMs: Long
        get() = (1800f - clampedProgress * 1400f).roundToLong()

    val activeSpeedPreset: SpeedPreset?
        get() = SpeedPreset.fromProgress(clampedProgress)

    val activeDelayPreset: DelayPreset?
        get() = DelayPreset.fromDelayMs(initialDelayMs)

    companion object {
        const val MIN_DELAY_MS = 100L
        const val DEFAULT_DELAY_MS = 400L
        const val MAX_DELAY_MS = 1000L
    }
}

private fun Float.roundToLong(): Long = roundToInt().toLong()

data class MorphFrame(
    val text: String,
    val activeIndex: Int,
    val lockedCount: Int,
    val eridianMask: List<Boolean> = emptyList(),
    val isInitial: Boolean = false,
    val isFinal: Boolean = false,
    val isFastLengthStep: Boolean = false
)

object DigitMorphEngine {

    private data class DigitAction(
        val index: Int,
        val newChar: Char,
        val newEridian: Boolean,
        val lockedCountAfter: Int,
        val isMutation: Boolean
    )

    /**
     * Generates a digit-by-digit left-to-right transformation sequence.
     * - Starts with [startText] verbatim (held for [MorphSpeedConfig.initialDelayMs]).
     * - If [targetText] has more digits than [startText], appends '0's to the back one by one
     *   at [MorphSpeedConfig.lengthAdjustStepMs].
     * - If [targetText] has fewer digits than [startText], removes excess digits one by one
     *   from the last digit to the first at the same [MorphSpeedConfig.lengthAdjustStepMs] speed.
     * - When [targetIsEridian] is true, each human digit flips into Eridian numerology on its
     *   first morph step toward the target digit (or sequentially one by one if values already match).
     * - Skips intermediate digits when [stride] > 1 (Turbo/Hyper speeds).
     */
    fun buildMorphFrames(
        startText: String,
        targetText: String,
        maxStepsPerDigit: Int = 10,
        stride: Int = 1,
        startEridianMask: List<Boolean> = emptyList(),
        targetIsEridian: Boolean = false
    ): List<MorphFrame> {
        if (targetText.isEmpty()) {
            return listOf(
                MorphFrame(
                    text = "",
                    activeIndex = -1,
                    lockedCount = 0,
                    eridianMask = emptyList(),
                    isInitial = true,
                    isFinal = true
                )
            )
        }

        val initial = startText.ifEmpty { targetText }
        val initialMask = List(initial.length) { idx ->
            startEridianMask.getOrElse(idx) { false }
        }
        val targetMask = List(targetText.length) { targetIsEridian }

        if (initial == targetText && initialMask == targetMask) {
            return listOf(
                MorphFrame(
                    text = targetText,
                    activeIndex = -1,
                    lockedCount = targetText.length,
                    eridianMask = targetMask,
                    isInitial = true,
                    isFinal = true
                )
            )
        }

        val frames = mutableListOf<MorphFrame>()
        val working = initial.toMutableList()
        val workingEridian = initialMask.toMutableList()

        // Frame 0: initial number before any transformation begins
        frames += MorphFrame(
            text = working.joinToString(""),
            activeIndex = -1,
            lockedCount = 0,
            eridianMask = workingEridian.toList(),
            isInitial = true,
            isFinal = false
        )

        val isLongSequence = initial.length > 48 || targetText.length > 48
        val effectiveMaxSteps = when {
            targetText.length > 96 -> 1
            targetText.length > 48 -> maxStepsPerDigit.coerceAtMost(3)
            else -> maxStepsPerDigit
        }
        val effectiveStride = if (targetText.length > 48) stride.coerceAtLeast(2) else stride

        // 1. If output needs more digits, add zeroes to the back quickly
        val padAsEridian = targetIsEridian && workingEridian.isNotEmpty() && workingEridian.all { it }
        val padRemaining = targetText.length - working.size
        val padChunk = if (isLongSequence && padRemaining > 24) {
            ((padRemaining + 15) / 16).coerceAtLeast(1)
        } else {
            1
        }
        while (working.size < targetText.length) {
            val addCount = (targetText.length - working.size).coerceAtMost(padChunk)
            repeat(addCount) {
                working.add('0')
                workingEridian.add(padAsEridian)
            }
            frames += MorphFrame(
                text = working.joinToString(""),
                activeIndex = working.lastIndex,
                lockedCount = 0,
                eridianMask = workingEridian.toList(),
                isFastLengthStep = true
            )
        }

        // 2. Plan left-to-right digit transformations
        val excessToRemove = (working.size - targetText.length).coerceAtLeast(0)
        val actions = mutableListOf<DigitAction>()
        for (i in targetText.indices) {
            val goalChar = targetText[i]
            val startChar = working[i]
            val startEridian = workingEridian[i]
            if (startChar != goalChar) {
                val steps = buildCharSteps(
                    from = startChar,
                    to = goalChar,
                    maxStepsPerDigit = effectiveMaxSteps,
                    stride = effectiveStride
                )
                steps.forEachIndexed { idx, ch ->
                    val isLastForDigit = idx == steps.lastIndex
                    val stepEridian = targetIsEridian && ch in '0'..'5'
                    actions += DigitAction(
                        index = i,
                        newChar = ch,
                        newEridian = stepEridian,
                        lockedCountAfter = if (isLastForDigit) i + 1 else i,
                        isMutation = true
                    )
                }
            } else if (startEridian != targetIsEridian) {
                // Digit value matches, but needs sequential human <-> Eridian flip
                actions += DigitAction(
                    index = i,
                    newChar = goalChar,
                    newEridian = targetIsEridian,
                    lockedCountAfter = i,
                    isMutation = true
                )
            } else if (excessToRemove > 0 && !isLongSequence) {
                actions += DigitAction(
                    index = i,
                    newChar = goalChar,
                    newEridian = targetIsEridian,
                    lockedCountAfter = i + 1,
                    isMutation = false
                )
            }
        }

        // 3. Execute digit actions, removing excess digits from last to first
        if (isLongSequence) {
            val shrinkRemaining = working.size - targetText.length
            if (shrinkRemaining > 0) {
                val shrinkChunk = if (shrinkRemaining > 24) {
                    ((shrinkRemaining + 15) / 16).coerceAtLeast(1)
                } else {
                    1
                }
                while (working.size > targetText.length) {
                    val removeCount = (working.size - targetText.length).coerceAtMost(shrinkChunk)
                    repeat(removeCount) {
                        working.removeAt(working.lastIndex)
                        workingEridian.removeAt(workingEridian.lastIndex)
                    }
                    frames += MorphFrame(
                        text = working.joinToString(""),
                        activeIndex = working.lastIndex.coerceAtLeast(0),
                        lockedCount = 0,
                        eridianMask = workingEridian.toList(),
                        isFastLengthStep = true
                    )
                }
            }

            val maxWaves = if (initial == targetText) 28 else 64
            val waveSize = if (actions.size > maxWaves) ((actions.size + maxWaves - 1) / maxWaves) else 1
            var actionIndex = 0
            while (actionIndex < actions.size) {
                val endIndex = (actionIndex + waveSize).coerceAtMost(actions.size)
                var lastAction = actions[actionIndex]
                for (k in actionIndex until endIndex) {
                    val action = actions[k]
                    if (action.index < working.size) {
                        working[action.index] = action.newChar
                        workingEridian[action.index] = action.newEridian
                    }
                    lastAction = action
                }
                val nextText = working.joinToString("")
                val nextMask = workingEridian.toList()
                val prev = frames.last()
                if (nextText != prev.text ||
                    lastAction.lockedCountAfter != prev.lockedCount ||
                    nextMask != prev.eridianMask
                ) {
                    frames += MorphFrame(
                        text = nextText,
                        activeIndex = lastAction.index.coerceAtMost(working.lastIndex.coerceAtLeast(0)),
                        lockedCount = lastAction.lockedCountAfter.coerceAtMost(working.size),
                        eridianMask = nextMask
                    )
                }
                actionIndex = endIndex
            }
        } else {
            var removedOnFirstAction = false
            actions.forEachIndexed { actionIdx, action ->
                if (action.index < working.size) {
                    working[action.index] = action.newChar
                    workingEridian[action.index] = action.newEridian
                }

                if (!action.isMutation && working.size > targetText.length) {
                    // Pure lock checkpoint while shrinking: drop one trailing digit rapidly
                    working.removeAt(working.lastIndex)
                    workingEridian.removeAt(workingEridian.lastIndex)
                    frames += MorphFrame(
                        text = working.joinToString(""),
                        activeIndex = action.index.coerceAtMost(working.lastIndex.coerceAtLeast(0)),
                        lockedCount = action.lockedCountAfter.coerceAtMost(working.size),
                        eridianMask = workingEridian.toList(),
                        isFastLengthStep = true
                    )
                } else {
                    val nextText = working.joinToString("")
                    val nextMask = workingEridian.toList()
                    val prev = frames.last()
                    if (nextText != prev.text ||
                        action.lockedCountAfter != prev.lockedCount ||
                        nextMask != prev.eridianMask
                    ) {
                        frames += MorphFrame(
                            text = nextText,
                            activeIndex = action.index.coerceAtMost(working.lastIndex.coerceAtLeast(0)),
                            lockedCount = action.lockedCountAfter.coerceAtMost(working.size),
                            eridianMask = nextMask
                        )
                    }
                }

                // On the first mutating action when shrinking, rapidly strip remaining excess digits
                // one by one from the last digit to the first at lengthAdjustStepMs.
                if (actionIdx == 0 && !removedOnFirstAction && working.size > targetText.length) {
                    removedOnFirstAction = true
                    while (working.size > targetText.length) {
                        // Leave up to one removal per remaining non-mutating lock checkpoint if any
                        val remainingLockCheckpoints = actions.drop(actionIdx + 1).count { !it.isMutation }
                        if (working.size - targetText.length <= remainingLockCheckpoints) break
                        working.removeAt(working.lastIndex)
                        workingEridian.removeAt(workingEridian.lastIndex)
                        frames += MorphFrame(
                            text = working.joinToString(""),
                            activeIndex = working.lastIndex.coerceAtLeast(0),
                            lockedCount = action.lockedCountAfter.coerceAtMost(working.size),
                            eridianMask = workingEridian.toList(),
                            isFastLengthStep = true
                        )
                    }
                }
            }

            // Safety drain for any remaining excess trailing digits at fast speed
            while (working.size > targetText.length) {
                working.removeAt(working.lastIndex)
                workingEridian.removeAt(workingEridian.lastIndex)
                frames += MorphFrame(
                    text = working.joinToString(""),
                    activeIndex = working.lastIndex.coerceAtLeast(0),
                    lockedCount = targetText.length.coerceAtMost(working.size),
                    eridianMask = workingEridian.toList(),
                    isFastLengthStep = true
                )
            }
        }

        // Mark final frame cleanly (keep last active highlight frame intact when flipping final digit)
        val last = frames.lastOrNull()
        if (last == null ||
            last.text != targetText ||
            last.eridianMask != targetMask ||
            (last.activeIndex >= 0 && last.lockedCount <= last.activeIndex)
        ) {
            frames += MorphFrame(
                text = targetText,
                activeIndex = -1,
                lockedCount = targetText.length,
                eridianMask = targetMask,
                isInitial = false,
                isFinal = true
            )
        } else {
            frames[frames.lastIndex] = last.copy(
                activeIndex = -1,
                lockedCount = targetText.length,
                eridianMask = targetMask,
                isFinal = true
            )
        }

        return frames
    }

    internal fun buildCharSteps(
        from: Char,
        to: Char,
        maxStepsPerDigit: Int = 10,
        stride: Int = 1
    ): List<Char> {
        val fromIdx = BaseConverter.digitValue(from)
        val toIdx = BaseConverter.digitValue(to)
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) {
            return listOf(to)
        }

        val delta = toIdx - fromIdx
        val distance = abs(delta)
        val dir = if (delta > 0) 1 else -1
        val effectiveStride = stride.coerceAtLeast(1)
        val stridedSteps = (distance + effectiveStride - 1) / effectiveStride
        val stepCount = stridedSteps.coerceAtMost(maxStepsPerDigit).coerceAtLeast(1)

        val result = ArrayList<Char>(stepCount)
        if (stridedSteps <= maxStepsPerDigit) {
            for (s in 1..stepCount) {
                val offset = (s * effectiveStride).coerceAtMost(distance)
                val ch = BaseConverter.charForDigit((fromIdx + dir * offset).coerceIn(0, BaseConverter.MAX_BASE - 1))
                if (result.lastOrNull() != ch) {
                    result += ch
                }
            }
        } else {
            for (s in 1..stepCount) {
                val fraction = s.toFloat() / stepCount.toFloat()
                val interpolated = (fromIdx + delta * fraction).roundToInt()
                val ch = BaseConverter.charForDigit(interpolated.coerceIn(0, BaseConverter.MAX_BASE - 1))
                if (result.lastOrNull() != ch) {
                    result += ch
                }
            }
        }
        if (result.lastOrNull() != to) {
            if (result.isNotEmpty()) {
                result[result.lastIndex] = to
            } else {
                result += to
            }
        }
        return result
    }

    fun stepDelayMs(frameCount: Int, speed: MorphSpeedConfig): Long {
        val transitionFrames = (frameCount - 2).coerceAtLeast(1)
        val adaptiveDelay = speed.maxMorphDurationMs / transitionFrames
        return adaptiveDelay.coerceIn(6L, speed.baseStepMs)
    }
}
