package ir.pianova.app

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PianoScreenAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun playableCanvasKeyboardExposesAnAccessibleDescription() {
        composeRule.setContent {
            MaterialTheme {
                PianoPlayableKeys(
                    firstMidi = 60,
                    labelMode = 0,
                    enabled = true,
                    onNoteOn = { _, _ -> true },
                    onNoteOff = {},
                    modifier = Modifier.width(320.dp).height(140.dp)
                )
            }
        }

        composeRule.onNodeWithContentDescription("صفحه‌کلید پیانو", substring = true)
            .assertIsDisplayed()
    }
}
