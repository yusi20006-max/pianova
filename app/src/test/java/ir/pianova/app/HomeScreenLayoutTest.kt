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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardActionsRemainReachableOnCompactWidthWithLargeFontScale() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.5f)) {
                Box(Modifier.width(320.dp).height(360.dp)) {
                    MaterialTheme {
                        HomeScreen(
                            onContinue = {},
                            onPractice = {},
                            onLibrary = {},
                            onProgress = {},
                            onLearningPaths = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("از همین‌جا شروع کن").assertIsDisplayed()
        composeRule.onNodeWithText("انتخاب مسیر و سطح")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("پیشرفت من")
            .performScrollTo()
            .assertIsDisplayed()
    }
    @Test
    fun dashboardRemainsScrollableInLandscapeHeight() {
        composeRule.setContent {
            Box(Modifier.width(640.dp).height(320.dp)) {
                MaterialTheme {
                    HomeScreen(
                        onContinue = {},
                        onPractice = {},
                        onLibrary = {},
                        onProgress = {},
                        onLearningPaths = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("از همین‌جا شروع کن").assertIsDisplayed()
        composeRule.onNodeWithText("پیشرفت من").performScrollTo().assertIsDisplayed()
    }
}
