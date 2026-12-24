package com.example

import com.example.domain.DelayPreset
import com.example.domain.MorphSpeedConfig
import com.example.domain.SpeedPreset
import com.example.ui.BasePickerTarget
import com.example.ui.InMemoryRadixPreferences
import com.example.ui.RadixViewModel
import com.example.ui.SettingsTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RadixViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `typing 10 from empty or matching output repeats 10 first then morphs to 14, while diverged output morphs from 14`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                speedProgress = speed.clampedProgress
            )
        )

        vm.onDigitTap('1')
        advanceUntilIdle()
        assertEquals("1", vm.uiState.value.displayedOutputText)

        // Output ("1") matches input ("1"), so tapping '0' repeats "10" first, then morphs 11..14
        val observedFrames = mutableListOf<String>()
        vm.onDigitTap('0')

        testDispatcher.scheduler.runCurrent()
        observedFrames += vm.uiState.value.displayedOutputText
        advanceTimeBy(speed.initialDelayMs - 20)
        assertEquals("10", vm.uiState.value.displayedOutputText)

        advanceTimeBy(21)
        observedFrames += vm.uiState.value.displayedOutputText

        repeat(6) {
            advanceTimeBy(speed.baseStepMs)
            val text = vm.uiState.value.displayedOutputText
            if (observedFrames.lastOrNull() != text) {
                observedFrames += text
            }
        }
        advanceUntilIdle()

        assertEquals(listOf("10", "11", "12", "13", "14"), observedFrames)
        assertFalse(vm.uiState.value.isMorphing)
        assertEquals("14", vm.uiState.value.targetResultText)

        // Output ("14") now differs from input ("10"), so tapping '5' starts from "14"
        vm.onDigitTap('5')
        testDispatcher.scheduler.runCurrent()
        assertEquals("14", vm.uiState.value.displayedOutputText)
        advanceUntilIdle()
        assertEquals("253", vm.uiState.value.displayedOutputText)

        // Erasing digits one by one back to empty and re-typing "25" mirrors "25" first
        vm.onBackspace()
        advanceUntilIdle()
        vm.onBackspace()
        advanceUntilIdle()
        vm.onBackspace()
        advanceUntilIdle()
        assertEquals("", vm.uiState.value.displayedOutputText)

        vm.onDigitTap('2')
        advanceUntilIdle()
        vm.onDigitTap('5')
        testDispatcher.scheduler.runCurrent()
        assertEquals("25", vm.uiState.value.displayedOutputText)
        advanceUntilIdle()
        assertEquals("41", vm.uiState.value.displayedOutputText)
    }

    @Test
    fun `interrupting an active morph after clear continues from current displayed output`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                speedProgress = speed.clampedProgress
            )
        )

        // Clear input, enter '9' (base 6 = "13"), let it start morphing past initial delay
        vm.onClear()
        vm.onDigitTap('9')
        testDispatcher.scheduler.runCurrent()
        assertEquals("9", vm.uiState.value.displayedOutputText)

        // Advance into morphing (past initialDelayMs + 2 steps so output is mid-morph, e.g. "80")
        advanceTimeBy(speed.initialDelayMs + speed.lengthAdjustStepMs + speed.baseStepMs + 1)
        val midMorphOutput = vm.uiState.value.displayedOutputText
        assertTrue(vm.uiState.value.isMorphing)
        assertTrue(midMorphOutput != "9")

        // Input '5' while morphing: should keep midMorphOutput at frame 0, NOT snap back to "95"
        vm.onDigitTap('5')
        testDispatcher.scheduler.runCurrent()
        assertEquals(midMorphOutput, vm.uiState.value.displayedOutputText)

        advanceUntilIdle()
        assertEquals("235", vm.uiState.value.displayedOutputText)
    }

    @Test
    fun `changing target base starts morph from existing output value instead of input`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                speedProgress = speed.clampedProgress
            )
        )

        vm.onDigitTap('1')
        vm.onDigitTap('0')
        advanceUntilIdle()
        assertEquals("14", vm.uiState.value.displayedOutputText)

        // Change target base from 6 to 8 (10 in base 8 = 12). Should start at "14", NOT "10"
        val observedFrames = mutableListOf<String>()
        vm.onSelectBase(BasePickerTarget.TARGET, 8)
        testDispatcher.scheduler.runCurrent()
        observedFrames += vm.uiState.value.displayedOutputText

        advanceTimeBy(speed.initialDelayMs + 1)
        observedFrames += vm.uiState.value.displayedOutputText

        repeat(4) {
            advanceTimeBy(speed.baseStepMs)
            val text = vm.uiState.value.displayedOutputText
            if (observedFrames.lastOrNull() != text) {
                observedFrames += text
            }
        }
        advanceUntilIdle()

        assertEquals(listOf("14", "13", "12"), observedFrames)
        assertEquals("12", vm.uiState.value.targetResultText)
    }

    @Test
    fun `speed tab in settings updates cycling speed and delay after input independently`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences())
        assertEquals(400L, vm.uiState.value.speedConfig.initialDelayMs)
        assertEquals(DelayPreset.DEFAULT, vm.uiState.value.speedConfig.activeDelayPreset)

        vm.onOpenSettings(SettingsTab.SPEED)
        assertTrue(vm.uiState.value.showSettings)
        assertEquals(SettingsTab.SPEED, vm.uiState.value.selectedSettingsTab)

        vm.onSelectSpeedPreset(SpeedPreset.HYPER)
        assertEquals(SpeedPreset.HYPER, vm.uiState.value.speedConfig.activeSpeedPreset)
        assertEquals(400L, vm.uiState.value.speedConfig.initialDelayMs)

        vm.onSelectDelayPreset(DelayPreset.SHORT)
        assertEquals(100L, vm.uiState.value.speedConfig.initialDelayMs)
        assertEquals(DelayPreset.SHORT, vm.uiState.value.speedConfig.activeDelayPreset)

        vm.onSelectDelayPreset(DelayPreset.LONG)
        assertEquals(1000L, vm.uiState.value.speedConfig.initialDelayMs)
        assertEquals(DelayPreset.LONG, vm.uiState.value.speedConfig.activeDelayPreset)
        assertEquals(SpeedPreset.HYPER, vm.uiState.value.speedConfig.activeSpeedPreset)

        vm.onSpeedProgressChange(0.35f)
        assertEquals(0.35f, vm.uiState.value.speedConfig.clampedProgress, 0.001f)

        vm.onDelayChange(225L)
        assertEquals(225L, vm.uiState.value.speedConfig.initialDelayMs)

        vm.onDismissSettings()
        assertFalse(vm.uiState.value.showSettings)
    }

    @Test
    fun `swapping bases converts using target output and updates base pair`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 10, target = 6))
        vm.onDigitTap('1')
        vm.onDigitTap('0')
        advanceUntilIdle()
        assertEquals("14", vm.uiState.value.targetResultText)

        vm.onSwapBases()
        advanceUntilIdle()

        assertEquals(6, vm.uiState.value.sourceBase)
        assertEquals(10, vm.uiState.value.targetBase)
        assertEquals("14", vm.uiState.value.inputText)
        assertEquals("10", vm.uiState.value.targetResultText)
    }

    @Test
    fun `switching to narrower source base filters out invalid digits`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 16, target = 10))
        vm.onDigitTap('F')
        vm.onDigitTap('9')
        vm.onDigitTap('1')
        advanceUntilIdle()

        vm.onSelectBase(BasePickerTarget.SOURCE, 2)
        advanceUntilIdle()

        assertEquals("1", vm.uiState.value.inputText)
        assertTrue(vm.uiState.value.statusNotice != null)
    }

    @Test
    fun `selecting custom base 23 works accurately`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 10, target = 23))
        vm.onDigitTap('4')
        vm.onDigitTap('6')
        advanceUntilIdle()

        assertEquals("20", vm.uiState.value.targetResultText)
    }

    @Test
    fun `eridian mode toggles when target base is 6 and deactivates on other bases`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 10, target = 6))
        assertFalse(vm.uiState.value.isEridianActive)

        vm.onToggleEridianMode()
        assertTrue(vm.uiState.value.isEridianMode)
        assertTrue(vm.uiState.value.isEridianActive)

        // Switching target base to 8 turns off active Eridian rendering
        vm.onSelectBase(BasePickerTarget.TARGET, 8)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isEridianActive)

        // Switching back to base 6 restores Eridian rendering
        vm.onSelectBase(BasePickerTarget.TARGET, 6)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEridianActive)
    }

    @Test
    fun `max base 36 output can be entered back into base 2 without hitting 24-char cap`() = runTest {
        val prefs = InMemoryRadixPreferences(source = 36, target = 2)
        val vm = RadixViewModel(prefs)
        val maxBase36 = "Z".repeat(com.example.domain.BaseConverter.BASE36_MAX_INPUT_LENGTH)

        vm.onPaste(maxBase36)
        advanceUntilIdle()
        val binaryOutput = vm.uiState.value.targetResultText
        assertTrue(binaryOutput.length > 100)

        vm.onClear()
        vm.onSelectBase(BasePickerTarget.SOURCE, 2)
        vm.onSelectBase(BasePickerTarget.TARGET, 36)
        advanceUntilIdle()

        vm.onPaste(binaryOutput)
        advanceUntilIdle()
        assertEquals(binaryOutput, vm.uiState.value.inputText)
        assertEquals(maxBase36, vm.uiState.value.targetResultText)
    }

    @Test
    fun `full screen settings opens on appearance tab switches tabs and toggles dynamic color`() = runTest {
        val prefs = InMemoryRadixPreferences(useDynamicColor = true)
        val vm = RadixViewModel(prefs)

        assertTrue(vm.uiState.value.useDynamicColor)
        vm.onOpenSettings()
        assertTrue(vm.uiState.value.showSettings)
        assertEquals(SettingsTab.APPEARANCE, vm.uiState.value.selectedSettingsTab)

        vm.onSelectSettingsTab(SettingsTab.SPEED)
        assertEquals(SettingsTab.SPEED, vm.uiState.value.selectedSettingsTab)

        vm.onSelectSettingsTab(SettingsTab.APPEARANCE)
        assertEquals(SettingsTab.APPEARANCE, vm.uiState.value.selectedSettingsTab)

        vm.onToggleDynamicColor()
        assertFalse(vm.uiState.value.useDynamicColor)
        assertFalse(prefs.getUseDynamicColor())

        vm.onSelectThemePreset(com.example.domain.AppThemePreset.INTERSTELLAR)
        assertEquals(com.example.domain.AppThemePreset.INTERSTELLAR, vm.uiState.value.themePreset)
        assertFalse(vm.uiState.value.useDynamicColor)

        vm.onSelectDynamicColor()
        assertTrue(vm.uiState.value.useDynamicColor)
        assertTrue(prefs.getUseDynamicColor())
        assertEquals(com.example.domain.AppThemePreset.DEFAULT, vm.uiState.value.themePreset)

        vm.onDismissSettings()
        assertFalse(vm.uiState.value.showSettings)
    }

    @Test
    fun `source eridian input activates on base 6 and preserves eridian across base swaps`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 6, target = 10))
        assertFalse(vm.uiState.value.isSourceEridianActive)

        vm.onSetSourceEridianInput(true)
        assertTrue(vm.uiState.value.isSourceEridianActive)

        vm.onDigitTap('2')
        vm.onDigitTap('5')
        advanceUntilIdle()
        assertEquals("17", vm.uiState.value.targetResultText)

        // Swapping moves senary Eridian input to target Base 6 Eridian output
        vm.onSwapBases()
        advanceUntilIdle()
        assertEquals(10, vm.uiState.value.sourceBase)
        assertEquals(6, vm.uiState.value.targetBase)
        assertFalse(vm.uiState.value.isSourceEridianActive)
        assertTrue(vm.uiState.value.isEridianActive)
        assertEquals("25", vm.uiState.value.targetResultText)

        // Switching source away from 6 disables source Eridian input
        vm.onSetSourceEridianInput(true) // no-op on Base 10
        assertFalse(vm.uiState.value.isSourceEridianActive)
    }

    @Test
    fun `qwerty base 36 setting selects and persists`() = runTest {
        val prefs = InMemoryRadixPreferences(qwertyBase36 = false)
        val vm = RadixViewModel(prefs)

        assertFalse(vm.uiState.value.isQwertyBase36)
        vm.onSetQwertyBase36(true)
        assertTrue(vm.uiState.value.isQwertyBase36)
        assertTrue(prefs.getQwertyBase36())

        vm.onSetQwertyBase36(false)
        assertFalse(vm.uiState.value.isQwertyBase36)
        assertFalse(prefs.getQwertyBase36())
    }

    @Test
    fun `toggling eridian mode on regular base 6 output flips digits sequentially`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                speedProgress = speed.clampedProgress
            )
        )
        vm.onDigitTap('1')
        vm.onDigitTap('0')
        advanceUntilIdle()
        assertEquals("14", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)

        vm.onToggleEridianMode()
        testDispatcher.scheduler.runCurrent()
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)
        assertTrue(vm.uiState.value.isMorphing)

        advanceTimeBy(speed.initialDelayMs + 1)
        assertEquals(listOf(true, false), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.baseStepMs)
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isMorphing)
    }

    @Test
    fun `converting regular base 6 to eridian shows input first then flips one by one`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 6,
                target = 6,
                speedProgress = speed.clampedProgress,
                eridianMode = true
            )
        )

        vm.onPaste("25")
        testDispatcher.scheduler.runCurrent()
        assertEquals("25", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.initialDelayMs + 1)
        assertEquals(listOf(true, false), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.baseStepMs)
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isMorphing)
    }

    @Test
    fun `appending and deleting digits in base 6 to eridian keeps converted prefix eridian`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 6,
                target = 6,
                speedProgress = speed.clampedProgress,
                eridianMode = true
            )
        )

        vm.onDigitTap('2')
        advanceUntilIdle()
        assertEquals("2", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(true), vm.uiState.value.displayedEridianMask)

        // Appending human '5' keeps '2' as Eridian and adds '5' as human on the back
        vm.onDigitTap('5')
        testDispatcher.scheduler.runCurrent()
        assertEquals("25", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(true, false), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.initialDelayMs + 1)
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isMorphing)

        // Deleting '5' does not snap '2' back to human
        vm.onBackspace()
        testDispatcher.scheduler.runCurrent()
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertEquals("2", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(true), vm.uiState.value.displayedEridianMask)
    }

    @Test
    fun `appending and deleting digits from eridian to human keeps converted prefix human`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 6,
                target = 6,
                speedProgress = speed.clampedProgress,
                eridianMode = false
            )
        )
        vm.onSetSourceEridianInput(true)

        vm.onDigitTap('2')
        advanceUntilIdle()
        assertEquals("2", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(false), vm.uiState.value.displayedEridianMask)

        // Appending Eridian '5' keeps '2' as human and adds '5' as Eridian on the back
        vm.onDigitTap('5')
        testDispatcher.scheduler.runCurrent()
        assertEquals("25", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(false, true), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.initialDelayMs + 1)
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isMorphing)

        // Deleting '5' does not snap '2' back to Eridian
        vm.onBackspace()
        testDispatcher.scheduler.runCurrent()
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertEquals("2", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(false), vm.uiState.value.displayedEridianMask)
    }

    @Test
    fun `toggling eridian mode off on eridian base 6 output morphs digits sequentially to human`() = runTest {
        val speed = MorphSpeedConfig(SpeedPreset.FAST.progress)
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                speedProgress = speed.clampedProgress,
                eridianMode = true
            )
        )
        vm.onDigitTap('1')
        vm.onDigitTap('0')
        advanceUntilIdle()
        assertEquals("14", vm.uiState.value.displayedOutputText)
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)

        vm.onToggleEridianMode()
        testDispatcher.scheduler.runCurrent()
        assertEquals(listOf(true, true), vm.uiState.value.displayedEridianMask)
        assertTrue(vm.uiState.value.isMorphing)

        advanceTimeBy(speed.initialDelayMs + 1)
        assertEquals(listOf(false, true), vm.uiState.value.displayedEridianMask)

        advanceTimeBy(speed.baseStepMs)
        assertEquals(listOf(false, false), vm.uiState.value.displayedEridianMask)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isMorphing)
    }

    @Test
    fun `copying eridian output returns eridian symbols and pasting them into base 6 decodes and activates eridian input`() = runTest {
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 10,
                target = 6,
                eridianMode = true
            )
        )
        vm.onPaste("40")
        advanceUntilIdle()
        assertEquals("104", vm.uiState.value.targetResultText)
        assertEquals("ǀℓ+", vm.uiState.value.copyableOutputText)

        // Switching Eridian mode off returns human Base 6 text for copying
        vm.onToggleEridianMode()
        advanceUntilIdle()
        assertEquals("104", vm.uiState.value.copyableOutputText)

        // Pasting Eridian symbols in Base 6 (even from 0-5 tab) decodes and activates Eridian input
        vm.onClear()
        vm.onSelectBase(BasePickerTarget.SOURCE, 6)
        vm.onSelectBase(BasePickerTarget.TARGET, 10)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSourceEridianActive)

        vm.onPaste("ǀℓ+⩝")
        advanceUntilIdle()
        assertEquals("1045", vm.uiState.value.inputText)
        assertTrue(vm.uiState.value.isSourceEridianActive)
        assertEquals("245", vm.uiState.value.targetResultText)
        assertEquals(null, vm.uiState.value.statusNotice)
    }

    @Test
    fun `toggling eridian mode on and off for large base 6 output starts immediately and finishes quickly`() = runTest {
        val speed = MorphSpeedConfig(
            cyclingProgress = SpeedPreset.SLOW.progress,
            delayAfterInputMs = DelayPreset.LONG.delayMs
        )
        val vm = RadixViewModel(
            InMemoryRadixPreferences(
                source = 6,
                target = 6,
                speedProgress = speed.clampedProgress,
                delayAfterInputMs = speed.initialDelayMs,
                eridianMode = false
            )
        )
        val longSenary = "123450".repeat(80) // 480 digits
        vm.onPaste(longSenary)
        advanceUntilIdle()
        assertEquals(longSenary, vm.uiState.value.displayedOutputText)
        assertTrue(vm.uiState.value.displayedEridianMask.all { !it })

        // Toggling Eridian ON should bypass the 1000ms initial delay and flip across waves quickly
        vm.onToggleEridianMode()
        testDispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.isMorphing)
        assertTrue(vm.uiState.value.displayedEridianMask.any { it })

        advanceTimeBy(600L)
        assertFalse(vm.uiState.value.isMorphing)
        assertTrue(vm.uiState.value.displayedEridianMask.all { it })

        // Toggling Eridian OFF should also start immediately and complete rapidly
        vm.onToggleEridianMode()
        testDispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.isMorphing)
        assertTrue(vm.uiState.value.displayedEridianMask.any { !it })

        advanceTimeBy(600L)
        assertFalse(vm.uiState.value.isMorphing)
        assertTrue(vm.uiState.value.displayedEridianMask.all { !it })
    }

    @Test
    fun `mid-input cursor supports inserting, deleting, pasting, and arrow stepping`() = runTest {
        val vm = RadixViewModel(InMemoryRadixPreferences(source = 10, target = 16))
        vm.onPaste("1234")
        advanceUntilIdle()
        assertEquals(4, vm.uiState.value.cursorIndex)

        // Move cursor left twice to between 2 and 3, then insert '9'
        vm.onMoveCursorLeft()
        vm.onMoveCursorLeft()
        assertEquals(2, vm.uiState.value.cursorIndex)

        vm.onDigitTap('9')
        advanceUntilIdle()
        assertEquals("12934", vm.uiState.value.inputText)
        assertEquals(3, vm.uiState.value.cursorIndex)

        // Backspace removes '9' at cursor
        vm.onBackspace()
        advanceUntilIdle()
        assertEquals("1234", vm.uiState.value.inputText)
        assertEquals(2, vm.uiState.value.cursorIndex)

        // Paste in the middle inserts at cursor rather than overwriting everything
        vm.onPaste("00")
        advanceUntilIdle()
        assertEquals("120034", vm.uiState.value.inputText)
        assertEquals(4, vm.uiState.value.cursorIndex)

        // Moving right clamps at end and left clamps at 0
        vm.onSetCursorIndex(99)
        assertEquals(6, vm.uiState.value.cursorIndex)
        vm.onSetCursorIndex(-5)
        assertEquals(0, vm.uiState.value.cursorIndex)
    }
}


