package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.KidsStoryCatalog
import com.example.domain.HidayatBackupCodec
import com.example.domain.HidayatBackupPayload
import com.example.domain.StoryCompletionStatus
import com.example.service.AdhanPlaybackBus
import com.example.service.AdhanPlaybackState
import com.example.ui.AdhanAlertOverlayScreen
import com.example.ui.AdhanTodayTab
import com.example.ui.theme.HidayatTheme
import com.example.viewmodel.AdhanClockState
import com.example.viewmodel.AdhanUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AdhanOverlayAndLifecycleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() {
        AdhanPlaybackBus.clearAll()
    }

    @Test
    fun adhan_overlay_auto_dismisses_when_playback_finishes_and_never_shows_shaarawy_replay() {
        var playbackState by mutableStateOf(
            AdhanPlaybackState(
                isPlaying = true,
                isBuffering = false,
                isPlayingDua = false,
                showAfterAdhanDuaCard = false,
                prayerKey = "dhuhr",
                prayerName = "الظهر",
                prayerTime = "12:05",
                muezzinName = "مشاري راشد العفاسي",
                sourceLabel = "صوت المؤذن يعمل الآن ✓"
            )
        )
        var dismissCount = 0

        composeRule.setContent {
            HidayatTheme(themeMode = 2) {
                AdhanAlertOverlayScreen(
                    playback = playbackState,
                    fallbackPrayerName = "الظهر",
                    fallbackPrayerTime = "12:05",
                    fallbackMuezzinName = "مشاري راشد العفاسي",
                    fallbackIsPreReminder = false,
                    fallbackPreMinutes = 0,
                    onStopAndClose = { dismissCount++ },
                    onOpenMainAdhan = {},
                    onDismiss = { dismissCount++ }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("overlay_stop_adhan_btn").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("overlay_shaarawy_btn").fetchSemanticsNodes().size)
        assertEquals(0, dismissCount)

        // Simulate Adhan service completing playback cleanly and clearing bus
        playbackState = AdhanPlaybackState()
        composeRule.waitForIdle()

        assertEquals(1, dismissCount)
        assertEquals(0, composeRule.onAllNodesWithTag("overlay_shaarawy_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("سماع دعاء الشيخ الشعراوي").fetchSemanticsNodes().size)
    }

    @Test
    fun silent_visual_overlay_remains_open_until_user_dismisses_and_has_no_shaarawy_replay() {
        var dismissCount = 0
        composeRule.setContent {
            HidayatTheme(themeMode = 2) {
                AdhanAlertOverlayScreen(
                    playback = AdhanPlaybackState(),
                    fallbackPrayerName = "العصر",
                    fallbackPrayerTime = "03:30",
                    fallbackMuezzinName = "تنبيه صامت",
                    fallbackIsPreReminder = false,
                    fallbackPreMinutes = 0,
                    onStopAndClose = { dismissCount++ },
                    onOpenMainAdhan = {},
                    onDismiss = { dismissCount++ }
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(0, dismissCount)
        composeRule.onNodeWithText("إغلاق النافذة").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("overlay_shaarawy_btn").fetchSemanticsNodes().size)
    }

    @Test
    fun adhan_today_tab_does_not_render_shaarawy_audio_or_download_buttons() {
        val clockFlow = MutableStateFlow(AdhanClockState())
        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                AdhanTodayTab(
                    uiState = AdhanUiState(),
                    clockStateFlow = clockFlow,
                    onDetectGps = {},
                    onCycleAlertMode = {},
                    onOpenPrayerMuezzinPicker = {},
                    onToggleDone = {},
                    onTogglePhrase = {},
                    onToggleDua = {},
                    onResetResponder = {},
                    onToggleLiveTest = {},
                    onOpenStudio = {}
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("play_shaarawy_dua_btn").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("download_shaarawy_today_btn").fetchSemanticsNodes().size)
    }

    @Test
    fun adhan_dua_enabled_defaults_to_false_across_preferences_and_backup_codec() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationContext as HidayatApplication
        assertFalse(HidayatBackupPayload().adhanDuaEnabled)

        val decoded = HidayatBackupCodec.decode("""{"app":"Hidayat","schemaVersion":1}""").getOrThrow()
        assertFalse(decoded.adhanDuaEnabled)

        assertFalse(app.preferences.adhanDuaEnabled.first())
    }

    @Test
    fun upgraded_prophets_from_part2_are_wired_as_complete_multi_chapter_books() {
        val upgradedIds = listOf(
            "kids_prophet_18_sulayman",
            "kids_prophet_19_ilyas",
            "kids_prophet_21_yunus",
            "kids_prophet_22_zakariyya",
            "kids_prophet_23_yahya",
            "kids_prophet_24_isa"
        )
        upgradedIds.forEach { id ->
            val book = KidsStoryCatalog.findBook(id)
            assertTrue("Expected $id to exist", book != null)
            assertEquals("Expected $id to be COMPLETE", StoryCompletionStatus.COMPLETE, book!!.status)
        }
    }
}
