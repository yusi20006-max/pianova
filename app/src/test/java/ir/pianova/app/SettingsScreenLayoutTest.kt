package ir.pianova.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsScreenLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsRemainScrollableOnCompactWidthWithLargeFontScale() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.5f)) {
                Box(Modifier.width(320.dp).height(360.dp)) {
                    MaterialTheme {
                        SettingsScreen(
                            onAboutClick = {},
                            onBackupClick = {},
                            midiDevices = emptyList(),
                            onMidiRefresh = {},
                            onMidiDeviceSelected = {},
                            audioOutputRouteStatus = "داخلی",
                            onBluetoothAudioSettings = {},
                            initialVolume = 0.7f,
                            initialLabelMode = 0,
                            initialFirstMidi = 60,
                            initialFontScaleMultiplier = 1f,
                            onFontScaleChanged = {},
                            onPracticePreferencesChanged = { _, _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("تنظیمات").assertIsDisplayed()
        composeRule.onNodeWithText("MIDI و اتصال پیانو")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("درباره Pianova و نسخه نصب‌شده")
            .performScrollTo()
            .assertIsDisplayed()
    }
    @Test
    fun fontScaleSettingIsVisibleAndSelectable() {
        var selectedScale = 1f
        composeRule.setContent {
            MaterialTheme {
                SettingsScreen(
                    onAboutClick = {},
                    onBackupClick = {},
                    midiDevices = emptyList(),
                    onMidiRefresh = {},
                    onMidiDeviceSelected = {},
                    audioOutputRouteStatus = "داخلی",
                    onBluetoothAudioSettings = {},
                    initialVolume = 0.7f,
                    initialLabelMode = 0,
                    initialFirstMidi = 60,
                    initialFontScaleMultiplier = selectedScale,
                    onFontScaleChanged = { selectedScale = it },
                    onPracticePreferencesChanged = { _, _, _ -> }
                )
            }
        }
        composeRule.onNodeWithText("اندازه متن برنامه").assertIsDisplayed()
        composeRule.onNodeWithText("بزرگ").performClick()
        composeRule.runOnIdle { assertEquals(1.15f, selectedScale, 0.001f) }
    }
    @Test
    fun settingsRemainScrollableInLandscapeHeight() {
        composeRule.setContent {
            Box(Modifier.width(640.dp).height(320.dp)) {
                MaterialTheme {
                    SettingsScreen(
                        onAboutClick = {},
                        onBackupClick = {},
                        midiDevices = emptyList(),
                        onMidiRefresh = {},
                        onMidiDeviceSelected = {},
                        audioOutputRouteStatus = "داخلی",
                        onBluetoothAudioSettings = {},
                        initialVolume = 0.7f,
                        initialLabelMode = 0,
                        initialFirstMidi = 60,
                        initialFontScaleMultiplier = 1f,
                        onFontScaleChanged = {},
                        onPracticePreferencesChanged = { _, _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithText("تنظیمات").assertIsDisplayed()
        composeRule.onNodeWithText("درباره Pianova و نسخه نصب‌شده")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
