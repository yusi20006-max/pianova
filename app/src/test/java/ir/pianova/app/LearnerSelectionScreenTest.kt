package ir.pianova.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import ir.pianova.app.domain.family.LearnerAudience
import ir.pianova.app.domain.family.LearnerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnerSelectionScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chooserShowsLearnerNameAvatarAudienceAndSeparateFamilyManagementEntry() {
        var selectedLearnerId: String? = null
        var manageFamilyClicked = false
        val learner = LearnerProfile(
            learnerId = "learner-nora",
            familyId = "family-a",
            displayName = "نورا",
            audience = LearnerAudience.CHILD,
            avatarRef = "🌟",
            createdAtEpochMillis = 1,
            updatedAtEpochMillis = 1
        )

        composeRule.setContent {
            MaterialTheme {
                LearnerSelectionScreen(
                    learners = listOf(learner),
                    lastActiveLearnerId = learner.learnerId,
                    destinationLabel = { "مسیر یادگیری" },
                    onSelectLearner = { selectedLearnerId = it.learnerId },
                    onManageFamily = { manageFamilyClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("نورا").assertIsDisplayed()
        composeRule.onNodeWithText("🌟").assertIsDisplayed()
        composeRule.onNodeWithText("کودک").assertIsDisplayed()
        composeRule.onNodeWithText("مدیریت خانواده و پروفایل‌ها").assertIsDisplayed()
        composeRule.onNodeWithText("انتخاب هنرجو آزاد است و نیازی به رمز یا PIN ندارد.").assertIsDisplayed()
        composeRule.runOnIdle { assertNull(selectedLearnerId) }
        composeRule.onNodeWithText("نورا").performClick()
        composeRule.runOnIdle { assertEquals("learner-nora", selectedLearnerId) }
        composeRule.onNodeWithText("مدیریت خانواده و پروفایل‌ها").performClick()
        composeRule.runOnIdle { assertTrue(manageFamilyClicked) }
    }

    @Test
    fun emptyFamilyStillOffersFamilyManagementWithoutInventingALearner() {
        composeRule.setContent {
            MaterialTheme {
                LearnerSelectionScreen(
                    learners = emptyList(),
                    lastActiveLearnerId = null,
                    destinationLabel = { "مسیر یادگیری" },
                    onSelectLearner = {},
                    onManageFamily = {}
                )
            }
        }

        composeRule.onNodeWithText("هنوز هنرجویی ثبت نشده است.").assertIsDisplayed()
        composeRule.onNodeWithText("مدیریت خانواده و پروفایل‌ها").assertIsDisplayed()
    }

    @Test
    fun emptyFamilyChooserCanScrollInCompactHeight() {
        composeRule.setContent {
            Box(Modifier.height(280.dp)) {
                MaterialTheme {
                    LearnerSelectionScreen(
                        learners = emptyList(),
                        lastActiveLearnerId = null,
                        destinationLabel = { "مسیر یادگیری" },
                        onSelectLearner = {},
                        onManageFamily = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("انتخاب هنرجو آزاد است", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    
    @Test
    fun emptyFamilyChooserRemainsScrollableWithLargeSystemFont() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1.5f)) {
                Box(Modifier.height(280.dp)) {
                    MaterialTheme {
                        LearnerSelectionScreen(
                            learners = emptyList(),
                            lastActiveLearnerId = null,
                            destinationLabel = { "مسیر یادگیری" },
                            onSelectLearner = {},
                            onManageFamily = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("چه کسی امروز پیانو می‌نوازد؟").assertIsDisplayed()
        composeRule.onNodeWithText("مدیریت خانواده و پروفایل‌ها")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("انتخاب هنرجو آزاد است", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }
}
