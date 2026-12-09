package com.example

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-port")
class V5RotationAndAdaptiveContinuityTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun p0_full_quran_and_mushaf_rotation_sequence_preserves_route_reader_muallim_and_back_navigation() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val launchIntent = Intent(app, MainActivity::class.java)
        try {
            ActivityScenario.launch<MainActivity>(launchIntent).use { scenario ->
                composeRule.waitForIdle()

                // 1. Starts in Portrait Home
                composeRule.onNodeWithTag("floating_sanctuary_dock").assertIsDisplayed()
                composeRule.onNodeWithTag("dashboard_city_chip").assertIsDisplayed()

                // 2. Navigate to Quran tab
                composeRule.onNodeWithTag("nav_quran").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()
                composeRule.onNodeWithTag("quran_tab_mushaf").assertIsDisplayed()

                // 3. Switch Hub index tab to Juz so we verify QuranViewModel SavedStateHandle continuity
                composeRule.onNodeWithTag("quran_tab_juz").performClick()
                composeRule.waitForIdle()

                // 4. Open Mushaf reader & turn on Muallim mode
                composeRule.onNodeWithTag("quran_tab_mushaf").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("mushaf_book_pager").assertIsDisplayed()
                composeRule.onNodeWithTag("mushaf_muallim_toggle").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("muallim_control_deck").assertIsDisplayed()

                // 5. Rotate to Landscape (w915dp-h411dp): MUST stay inside Mushaf reader + Muallim (NOT reset to Home!)
                RuntimeEnvironment.setQualifiers("w915dp-h411dp-land")
                scenario.recreate()
                composeRule.waitForIdle()

                composeRule.onNodeWithTag("mushaf_book_pager").assertIsDisplayed()
                composeRule.onNodeWithTag("muallim_control_deck").assertIsDisplayed()
                composeRule.onNodeWithTag("mushaf_back_btn").assertIsDisplayed()
                    .assertWidthIsAtLeast(48.dp)
                    .assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("mushaf_muallim_toggle").assertIsDisplayed()
                composeRule.onNodeWithTag("mushaf_edition_toggle").assertIsDisplayed()
                assertTrue(
                    "Home dashboard must NOT be rendered while rotated inside Mushaf reader",
                    composeRule.onAllNodesWithTag("dashboard_city_chip").fetchSemanticsNodes().isEmpty()
                )

                // 6. Rotate back to Portrait (w411dp-h915dp): MUST stay inside Mushaf reader
                RuntimeEnvironment.setQualifiers("w411dp-h915dp-port")
                scenario.recreate()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("mushaf_book_pager").assertIsDisplayed()
                composeRule.onNodeWithTag("muallim_control_deck").assertIsDisplayed()

                // 7. Close Mushaf back to Quran Hub -> verify JUZ tab stayed preserved, then switch to SURAHS and rotate Hub Landscape <-> Portrait
                composeRule.onNodeWithTag("mushaf_back_btn").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("quran_tab_mushaf").assertIsDisplayed()
                composeRule.onNodeWithText("الجزء 1").assertIsDisplayed()

                composeRule.onNodeWithTag("quran_tab_surahs").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()

                RuntimeEnvironment.setQualifiers("w915dp-h411dp-land")
                scenario.recreate()
                composeRule.waitForIdle()

                // In wide Landscape, NavigationRail displays all 5 destinations without clipping + 2-pane Hub displays
                composeRule.onNodeWithTag("nav_home").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("nav_adhan").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("nav_quran").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("nav_library").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("nav_azkar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()
                composeRule.onNodeWithTag("quran_tab_mushaf").assertIsDisplayed()

                RuntimeEnvironment.setQualifiers("w411dp-h915dp-port")
                scenario.recreate()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()

                // 8. System Back from Quran Hub returns cleanly to Home tab
                scenario.onActivity { activity ->
                    activity.onBackPressedDispatcher.onBackPressed()
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("dashboard_city_chip").assertIsDisplayed()
            }
        } finally {
            RuntimeEnvironment.setQualifiers("w411dp-h915dp-port")
        }
    }

    @Test
    fun rotation_preserves_all_other_tabs_and_does_not_retrigger_launch_intent_extra() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val launchIntent = Intent(app, MainActivity::class.java).apply {
            putExtra("open_tab", "adhan")
        }
        try {
            ActivityScenario.launch<MainActivity>(launchIntent).use { scenario ->
                composeRule.waitForIdle()
                // Initially honors intent extra -> Adhan tab
                composeRule.onNodeWithTag("floating_sanctuary_dock").assertIsDisplayed()

                // User switches to Azkar -> opens Tasbih -> rotates to Landscape -> stays on Azkar Tasbih!
                composeRule.onNodeWithTag("nav_azkar").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("tab_tasbih").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("tasbih_tap_btn").assertIsDisplayed()

                RuntimeEnvironment.setQualifiers("w915dp-h411dp-land")
                scenario.recreate()
                composeRule.waitForIdle()

                // Launch intent extra ("open_tab" = "adhan") must NOT hijack back to Adhan,
                // and selectedTab = Tasbih must be preserved in 2-pane landscape layout!
                composeRule.onNodeWithTag("tasbih_tap_btn").assertIsDisplayed()
                composeRule.onNodeWithTag("tasbih_reset_btn")
                    .assertIsDisplayed()
                    .assertHeightIsAtLeast(48.dp)

                // User switches to Library -> rotates to Portrait -> stays on Library!
                composeRule.onNodeWithTag("nav_library").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_kids_storybook_world_card").assertIsDisplayed()

                RuntimeEnvironment.setQualifiers("w411dp-h915dp-port")
                scenario.recreate()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("open_kids_storybook_world_card").assertIsDisplayed()
                composeRule.onNodeWithTag("library_back_btn").assertIsDisplayed()
            }
        } finally {
            RuntimeEnvironment.setQualifiers("w411dp-h915dp-port")
        }
    }
}
