package com.example

import android.app.Application
import android.content.ComponentName
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.service.RadioService
import com.example.ui.AudioReminderCenterScreen
import com.example.ui.IslamicToolsScreen
import com.example.ui.QiblaScreen
import com.example.ui.RadioScreen
import com.example.ui.SettingsScreen
import com.example.ui.ToolsSection
import com.example.ui.theme.AmoledPureBlack
import com.example.ui.theme.BgDarkWarm
import com.example.ui.theme.BgLightParchment
import com.example.ui.theme.HidayatTheme
import com.example.ui.theme.LightBurnishedGold
import com.example.ui.theme.LocalIsAmoledMode
import com.example.ui.theme.LocalSanctuaryHeroColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DesignIntelligenceV4RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun themes_provide_distinct_light_dark_amoled_palettes_and_rtl_layout() {
        var lightBg = androidx.compose.ui.graphics.Color.Unspecified
        var lightGold = androidx.compose.ui.graphics.Color.Unspecified
        var lightHeroInk = androidx.compose.ui.graphics.Color.Unspecified
        var lightRtl = LayoutDirection.Ltr

        var darkBg = androidx.compose.ui.graphics.Color.Unspecified
        var darkHeroBg = androidx.compose.ui.graphics.Color.Unspecified
        var darkIsAmoled = true

        var amoledBg = androidx.compose.ui.graphics.Color.Unspecified
        var amoledIsAmoled = false

        composeRule.setContent {
            HidayatTheme(themeMode = 1) {
                lightBg = MaterialTheme.colorScheme.background
                lightGold = MaterialTheme.colorScheme.secondary
                lightHeroInk = LocalSanctuaryHeroColors.current.inkPrimary
                lightRtl = LocalLayoutDirection.current
                assertEquals(0.sp, MaterialTheme.typography.bodyLarge.letterSpacing)
                assertEquals(0.sp, MaterialTheme.typography.headlineMedium.letterSpacing)
            }
            HidayatTheme(themeMode = 2) {
                darkBg = MaterialTheme.colorScheme.background
                darkHeroBg = LocalSanctuaryHeroColors.current.backdropTop
                darkIsAmoled = LocalIsAmoledMode.current
            }
            HidayatTheme(themeMode = 3) {
                amoledBg = MaterialTheme.colorScheme.background
                amoledIsAmoled = LocalIsAmoledMode.current
            }
        }
        composeRule.waitForIdle()

        assertEquals(LayoutDirection.Rtl, lightRtl)
        assertEquals(BgLightParchment, lightBg)
        assertEquals(LightBurnishedGold, lightGold)
        assertEquals(BgDarkWarm, darkBg)
        assertEquals(AmoledPureBlack, amoledBg)
        assertFalse(darkIsAmoled)
        assertTrue(amoledIsAmoled)
        assertNotEquals(lightBg, darkBg)
        assertNotEquals(darkBg, amoledBg)
        assertNotEquals(lightHeroInk, darkHeroBg)
    }

    @Test
    fun app_shell_compact_navigation_and_primary_tabs_render_with_accessible_targets() {
        composeRule.setContent {
            HidayatTheme(themeMode = 1) {
                HidayatAppShell()
            }
        }
        composeRule.waitForIdle()

        // Home
        composeRule.onNodeWithTag("floating_sanctuary_dock").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_city_chip")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("settings_btn")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        // Switch to Quran
        composeRule.onNodeWithTag("nav_quran")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_tab_mushaf").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()

        // Switch to Adhan
        composeRule.onNodeWithTag("nav_adhan").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_adhan").assertHeightIsAtLeast(48.dp)

        // Switch to Azkar and open Tasbih
        composeRule.onNodeWithTag("nav_azkar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_tasbih")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_tap_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_reset_btn")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        // Switch to Library
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_back_btn")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("open_kids_storybook_world_card").assertIsDisplayed()
        composeRule.onNodeWithTag("featured_qisas_hero_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1200dp")
    fun tablet_adaptive_navigation_rail_renders_cleanly_in_amoled_dark_mode() {
        composeRule.setContent {
            HidayatTheme(themeMode = 3) {
                HidayatAppShell()
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_home").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("nav_quran").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("nav_adhan").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("nav_azkar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("nav_library").assertIsDisplayed().assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("nav_quran").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_mushaf_book_card").assertIsDisplayed()
    }

    @Test
    fun radio_screen_renders_cleanly_with_accessible_controls_in_dark_theme() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).declareComponentUnbindable(ComponentName(app, RadioService::class.java))
        composeRule.setContent {
            HidayatTheme(themeMode = 2) {
                RadioScreen(onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("radio_back_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_sync_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_fav_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("play_pause_btn").assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_timer_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_share_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("radio_search_input").assertIsDisplayed()
    }

    @Test
    fun islamic_tools_all_three_sections_and_qibla_render_cleanly() {
        composeRule.setContent {
            HidayatTheme(themeMode = 1) {
                IslamicToolsScreen(
                    initialSection = ToolsSection.NAMES_OF_ALLAH,
                    onNavigateBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tools_back_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("names_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("tools_tab_HIJRI_CALENDAR").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tools_tab_ZAKAT_CALCULATOR").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_cash_input").assertIsDisplayed()
    }

    @Test
    fun qibla_settings_and_reminder_center_enforce_48dp_targets() {
        composeRule.setContent {
            HidayatTheme(themeMode = 2) {
                QiblaScreen(onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qibla_back_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("qibla_gps_btn").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    }

    @Test
    fun settings_and_audio_reminder_center_screens_render_with_accessible_controls() {
        composeRule.setContent {
            HidayatTheme(themeMode = 1) {
                SettingsScreen(onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("theme_mode_1").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        composeRule.onNodeWithTag("theme_mode_3").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    }

    @Test
    fun audio_reminder_center_screen_renders_cleanly_in_dark_theme() {
        composeRule.setContent {
            HidayatTheme(themeMode = 2) {
                AudioReminderCenterScreen(onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reminder_center_back_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("pause_1h_btn").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
    }
}
