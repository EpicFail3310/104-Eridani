package com.example

import com.example.domain.BaseConverter
import com.example.domain.DelayPreset
import com.example.domain.DigitMorphEngine
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseConverterAndMorphTest {

    @Test
    fun `decimal 10 converts to 14 in base 6`() {
        val result = BaseConverter.convert("10", sourceBase = 10, targetBase = 6)
        assertEquals("14", result.targetText)
        assertEquals("10", result.decimalText)
    }

    @Test
    fun `arbitrary bases 2 through 36 convert accurately`() {
        assertEquals("11111111", BaseConverter.convert("FF", 16, 2).targetText)
        assertEquals("377", BaseConverter.convert("255", 10, 8).targetText)
        assertEquals("Z", BaseConverter.convert("35", 10, 36).targetText)
        assertEquals("10", BaseConverter.convert("7", 10, 7).targetText)
        assertEquals("100", BaseConverter.convert("169", 10, 13).targetText)
    }

    @Test
    fun `digit validation respects active base`() {
        assertTrue(BaseConverter.isValidCharForBase('5', 6))
        assertFalse(BaseConverter.isValidCharForBase('6', 6))
        assertTrue(BaseConverter.isValidCharForBase('F', 16))
        assertFalse(BaseConverter.isValidCharForBase('G', 16))
        assertTrue(BaseConverter.isValidCharForBase('Z', 36))
    }

    @Test
    fun `morph sequence for 10 to 14 emits exact step by step progression`() {
        val frames = DigitMorphEngine.buildMorphFrames(startText = "10", targetText = "14")
        val texts = frames.map { it.text }
        assertEquals(listOf("10", "11", "12", "13", "14"), texts)
        assertTrue(frames.first().isInitial)
        assertEquals(0, frames.first().lockedCount)
        assertTrue(frames.last().isFinal)
        assertEquals(2, frames.last().lockedCount)
    }

    @Test
    fun `morph sequence transforms digits left to right and locks each reached position`() {
        val frames = DigitMorphEngine.buildMorphFrames(startText = "25", targetText = "41")
        val texts = frames.map { it.text }
        assertEquals(listOf("25", "35", "45", "44", "43", "42", "41"), texts)
        assertEquals(0, frames[0].lockedCount)
        assertEquals(0, frames[1].lockedCount)
        assertEquals(1, frames[2].lockedCount)
        assertEquals(2, frames.last().lockedCount)
    }

    @Test
    fun `morph sequence adds zeroes to the back one by one when output is longer`() {
        val frames = DigitMorphEngine.buildMorphFrames(startText = "9", targetText = "13")
        assertEquals("9", frames[0].text)
        assertEquals("90", frames[1].text)
        assertTrue(frames[1].isFastLengthStep)
        assertEquals("13", frames.last().text)

        val binFrames = DigitMorphEngine.buildMorphFrames(startText = "10", targetText = "1010")
        assertEquals(listOf("10", "100", "1000", "1010"), binFrames.map { it.text })
    }

    @Test
    fun `morph sequence removes excess digits one by one from last to first faster while changing`() {
        val frames = DigitMorphEngine.buildMorphFrames(startText = "1010", targetText = "10")
        assertEquals(listOf("1010", "101", "10"), frames.map { it.text })
        assertTrue(frames[1].isFastLengthStep)

        val longShrink = DigitMorphEngine.buildMorphFrames(startText = "11111", targetText = "31")
        assertEquals("11111", longShrink.first().text)
        assertEquals("31", longShrink.last().text)
        for (i in 1 until longShrink.size) {
            val prevLen = longShrink[i - 1].text.length
            val currLen = longShrink[i].text.length
            assertTrue("Length jumped from $prevLen to $currLen", prevLen - currLen in 0..1)
            if (prevLen > currLen && !longShrink[i].isFinal) {
                assertTrue("Removal frame should run at fast length-adjust speed", longShrink[i].isFastLengthStep)
            }
        }
    }

    @Test
    fun `turbo and hyper presets skip intermediate digits in cycle`() {
        val fast = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val turbo = MorphSpeedConfig(SpeedPreset.TURBO.progress)
        val hyper = MorphSpeedConfig(SpeedPreset.HYPER.progress)

        val fastFrames = DigitMorphEngine.buildMorphFrames(
            startText = "10",
            targetText = "18",
            maxStepsPerDigit = fast.maxStepsPerDigit,
            stride = fast.cycleStride
        )
        val turboFrames = DigitMorphEngine.buildMorphFrames(
            startText = "10",
            targetText = "18",
            maxStepsPerDigit = turbo.maxStepsPerDigit,
            stride = turbo.cycleStride
        )
        val hyperFrames = DigitMorphEngine.buildMorphFrames(
            startText = "10",
            targetText = "18",
            maxStepsPerDigit = hyper.maxStepsPerDigit,
            stride = hyper.cycleStride
        )

        assertEquals(listOf("10", "11", "12", "13", "14", "15", "16", "17", "18"), fastFrames.map { it.text })
        assertEquals(listOf("10", "12", "14", "16", "18"), turboFrames.map { it.text })
        assertEquals(listOf("10", "14", "18"), hyperFrames.map { it.text })
    }

    @Test
    fun `speed presets map to expected slider progress and timings with 400ms default delay`() {
        val slow = MorphSpeedConfig(SpeedPreset.SLOW.progress)
        val fast = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val turbo = MorphSpeedConfig(SpeedPreset.TURBO.progress)
        val hyper = MorphSpeedConfig(SpeedPreset.HYPER.progress)

        assertEquals(SpeedPreset.SLOW, slow.activeSpeedPreset)
        assertEquals(SpeedPreset.FAST, fast.activeSpeedPreset)
        assertEquals(SpeedPreset.TURBO, turbo.activeSpeedPreset)
        assertEquals(SpeedPreset.HYPER, hyper.activeSpeedPreset)
        assertEquals(400L, fast.initialDelayMs)
        assertEquals(DelayPreset.DEFAULT, fast.activeDelayPreset)
        assertTrue(
            slow.baseStepMs > fast.baseStepMs &&
                fast.baseStepMs > turbo.baseStepMs &&
                turbo.baseStepMs > hyper.baseStepMs
        )
        assertTrue(hyper.baseStepMs <= 8L)
        assertTrue(fast.lengthAdjustStepMs < fast.baseStepMs)
    }

    @Test
    fun `per-base input limits accommodate the largest 256-digit base 36 value in every base`() {
        assertEquals(256, BaseConverter.BASE36_MAX_INPUT_LENGTH)
        assertEquals(256, BaseConverter.maxInputLengthForBase(36))
        val maxBase36 = "Z".repeat(BaseConverter.BASE36_MAX_INPUT_LENGTH)

        for (targetBase in BaseConverter.MIN_BASE..BaseConverter.MAX_BASE) {
            val converted = BaseConverter.convert(maxBase36, 36, targetBase).targetText
            val limit = BaseConverter.maxInputLengthForBase(targetBase)
            assertEquals(
                "Limit for base $targetBase should match max base-36 converted length",
                converted.length,
                limit
            )
            assertTrue(limit >= 256)
        }

        val binaryOutput = BaseConverter.convert(maxBase36, 36, 2).targetText
        val frames = DigitMorphEngine.buildMorphFrames(
            startText = maxBase36,
            targetText = binaryOutput
        )
        assertEquals(maxBase36, frames.first().text)
        assertEquals(binaryOutput, frames.last().text)
        assertTrue(frames.last().isFinal)
        assertTrue("Long sequence morph should stay compact (${frames.size} frames)", frames.size <= 140)
    }

    @Test
    fun `eridian morph converts human digit to eridian and steps simultaneously`() {
        val frames = DigitMorphEngine.buildMorphFrames(
            startText = "25",
            targetText = "41",
            targetIsEridian = true
        )
        assertEquals(listOf("25", "35", "45", "44", "43", "42", "41"), frames.map { it.text })
        assertEquals(listOf(false, false), frames[0].eridianMask)
        assertEquals(listOf(true, false), frames[1].eridianMask)
        assertEquals(listOf(true, false), frames[2].eridianMask)
        assertEquals(listOf(true, true), frames[3].eridianMask)
        assertEquals(listOf(true, true), frames.last().eridianMask)
        assertTrue(frames.last().isFinal)
    }

    @Test
    fun `eridian morph flips matching leading digit before cycling remaining digits`() {
        val frames = DigitMorphEngine.buildMorphFrames(
            startText = "10",
            targetText = "14",
            targetIsEridian = true
        )
        assertEquals(listOf("10", "10", "11", "12", "13", "14"), frames.map { it.text })
        assertEquals(listOf(false, false), frames[0].eridianMask)
        assertEquals(listOf(true, false), frames[1].eridianMask)
        assertEquals(listOf(true, true), frames[2].eridianMask)
        assertEquals(listOf(true, true), frames.last().eridianMask)
    }

    @Test
    fun `morphing regular base 6 to eridian shows input first then flips one by one`() {
        val frames = DigitMorphEngine.buildMorphFrames(
            startText = "25",
            targetText = "25",
            targetIsEridian = true
        )
        assertEquals(listOf("25", "25", "25", "25"), frames.map { it.text })
        assertEquals(listOf(false, false), frames[0].eridianMask)
        assertEquals(listOf(true, false), frames[1].eridianMask)
        assertEquals(0, frames[1].activeIndex)
        assertEquals(listOf(true, true), frames[2].eridianMask)
        assertEquals(1, frames[2].activeIndex)
        assertTrue(frames.last().isFinal)
        assertEquals(listOf(true, true), frames.last().eridianMask)
    }

    @Test
    fun `morphing eridian output back to human flips digits one by one`() {
        val frames = DigitMorphEngine.buildMorphFrames(
            startText = "25",
            targetText = "25",
            startEridianMask = listOf(true, true),
            targetIsEridian = false
        )
        assertEquals(listOf("25", "25", "25", "25"), frames.map { it.text })
        assertEquals(listOf(true, true), frames[0].eridianMask)
        assertEquals(listOf(false, true), frames[1].eridianMask)
        assertEquals(0, frames[1].activeIndex)
        assertEquals(listOf(false, false), frames[2].eridianMask)
        assertEquals(1, frames[2].activeIndex)
        assertTrue(frames.last().isFinal)
        assertEquals(listOf(false, false), frames.last().eridianMask)
    }

    @Test
    fun `eridian format and senary paste sanitization round-trip cleanly`() {
        assertEquals("ℓǀVλ+⩝", BaseConverter.formatAsEridian("012345"))
        assertEquals("ǀℓ+", BaseConverter.formatAsEridian("104"))

        val direct = BaseConverter.sanitizeSenaryInput("ℓǀVλ+⩝")
        assertEquals("012345", direct.digits)
        assertTrue(direct.containedEridianSymbols)
        assertFalse(direct.hadInvalidChars)

        val spaced = BaseConverter.sanitizeSenaryInput(" ℓ ǀ V λ + ⩝ ")
        assertEquals("012345", spaced.digits)
        assertTrue(spaced.containedEridianSymbols)
        assertFalse(spaced.hadInvalidChars)

        val variants = BaseConverter.sanitizeSenaryInput("|│∣∀V\u0336Ɐ")
        assertEquals("111555", variants.digits)
        assertTrue(variants.containedEridianSymbols)
        assertFalse(variants.hadInvalidChars)

        val human = BaseConverter.sanitizeSenaryInput("104")
        assertEquals("104", human.digits)
        assertFalse(human.containedEridianSymbols)
        assertFalse(human.hadInvalidChars)

        assertEquals("V", BaseConverter.sanitizeForBase("V", 36))
    }
}

