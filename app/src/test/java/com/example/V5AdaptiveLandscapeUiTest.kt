package com.example

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.service.RadioService
import com.example.ui.QiblaScreen
import com.example.ui.RadioScreen
import com.example.ui.theme.HidayatTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w915dp-h411dp-land")
class V5AdaptiveLandscapeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adaptive_landscape_qibla_and_radio_layouts_render_all_controls_under_130_font_scale() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).declareComponentUnbindable(ComponentName(app, RadioService::class.java))

        var showQibla = true
        lateinit var toggleScreen: (Boolean) -> Unit

        composeRule.setContent {
            val state = remember { mutableStateOf(true) }
            showQibla = state.value
            toggleScreen = { state.value = it }
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = currentDensity.density, fontScale = 1.3f)
            ) {
                HidayatTheme(themeMode = 2) {
                    if (state.value) {
                        QiblaScreen(onNavigateBack = {})
                    } else {
                        RadioScreen(onNavigateBack = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Qibla 2-pane landscape assertions
        composeRule.onNodeWithTag("qibla_back_btn").assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("qibla_gps_btn").assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Radio 2-pane landscape assertions
        composeRule.runOnUiThread { toggleScreen(false) }
        composeRule.waitForIdle()
        assertFalse(showQibla)
        composeRule.onNodeWithTag("radio_back_btn").assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("play_pause_btn").assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_timer_btn").assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_search_input").assertIsDisplayed()
    }
}
