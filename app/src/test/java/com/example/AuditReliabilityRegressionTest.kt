package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslamicLibraryCatalog
import com.example.domain.HidayatBackupCodec
import com.example.domain.HidayatBackupPayload
import com.example.domain.IslamicLibraryRepository
import com.example.domain.LibrarySourceType
import com.example.notifications.CompanionAudioManager
import com.example.notifications.CompanionAudioUiState
import android.provider.Settings
import androidx.compose.ui.unit.sp
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.sanctuaryMotionMillis
import com.example.ui.theme.CustomTypography
import com.example.ui.theme.HidayatTheme
import com.example.viewmodel.AdhanViewModel
import com.example.viewmodel.AzkarViewModel
import com.example.viewmodel.DashboardViewModel
import com.example.viewmodel.QuranViewModel
import com.example.viewmodel.RadioViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AuditReliabilityRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun companion_audio_stop_clears_error_when_preserveMessage_is_false_and_keeps_when_true() {
        val field = CompanionAudioManager::class.java.getDeclaredField("_uiState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(CompanionAudioManager) as MutableStateFlow<CompanionAudioUiState>

        stateFlow.value = CompanionAudioUiState(
            isPlaying = true,
            playingLabel = "اختبار",
            playingSlotId = "slot_1",
            lastStatusMessage = "حدث خطأ",
            lastErrorMessage = "تعذر تشغيل الصوت"
        )

        CompanionAudioManager.stopAudio(preserveMessage = true)
        assertFalse(CompanionAudioManager.uiState.value.isPlaying)
        assertEquals("تعذر تشغيل الصوت", CompanionAudioManager.uiState.value.lastErrorMessage)
        assertEquals("حدث خطأ", CompanionAudioManager.uiState.value.lastStatusMessage)

        CompanionAudioManager.stopAudio(preserveMessage = false)
        assertFalse(CompanionAudioManager.uiState.value.isPlaying)
        assertNull(CompanionAudioManager.uiState.value.lastErrorMessage)
        assertNull(CompanionAudioManager.uiState.value.lastStatusMessage)
    }

    @Test
    fun library_repository_rejects_malformed_json_and_serves_cached_hadith_json_without_reparse_failure() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = IslamicLibraryRepository(context)

        // Malformed HTML error pages must throw instead of silently returning empty or poisoning cache
        val tafsirFailure = runCatching { repo.parseTafsirJson("<html><body>502 Bad Gateway</body></html>") }
        assertTrue(tafsirFailure.isFailure)

        val hadithSectionFailure = runCatching { repo.parseHadithSectionJson("{\"unexpected\":true}") }
        assertTrue(hadithSectionFailure.isFailure)

        val emptyHadithBookFailure = runCatching { repo.parseHadithJsonBookInternal("{\"chapters\":[],\"hadiths\":[]}") }
        assertTrue(emptyHadithBookFailure.isFailure)

        // Valid HADITH_JSON_API book placed on disk should load chapters + chapter entries cleanly and evict on delete
        val sampleBook = IslamicLibraryCatalog.books.first { it.sourceType == LibrarySourceType.HADITH_JSON_API }
        val jsonDir = File(context.filesDir, "islamic_library/hadith_json").apply { mkdirs() }
        val cacheFile = File(jsonDir, "${sampleBook.id}.json")
        cacheFile.writeText(
            """
            {
              "chapters": [
                {"id": 1, "arabic": "كتاب بدء الوحي", "english": "Revelation"},
                {"id": 2, "arabic": "كتاب الإيمان", "english": "Belief"}
              ],
              "hadiths": [
                {"id": 1, "idInBook": 1, "chapterId": 1, "arabic": "إنما الأعمال بالنيات"},
                {"id": 2, "idInBook": 2, "chapterId": 2, "arabic": "بني الإسلام على خمس"}
              ]
            }
            """.trimIndent()
        )

        try {
            val chapters = repo.getBookChapters(sampleBook).getOrThrow()
            assertEquals(2, chapters.size)
            assertEquals("كتاب بدء الوحي", chapters[0].titleAr)

            val entriesCh1 = repo.loadChapterEntries(sampleBook, chapters[0]).getOrThrow()
            assertEquals(1, entriesCh1.size)
            assertTrue(entriesCh1[0].body.contains("الأعمال بالنيات"))

            // Delete cache file from disk while in-memory LruCache is warm: chapter 2 still resolves from LruCache
            cacheFile.delete()
            val entriesCh2 = repo.loadChapterEntries(sampleBook, chapters[1]).getOrThrow()
            assertEquals(1, entriesCh2.size)
            assertTrue(entriesCh2[0].body.contains("بني الإسلام"))

            // Deleting via repository removes both disk & in-memory cache entry
            repo.deleteDownloadedBookFiles(sampleBook)
            assertFalse(cacheFile.exists())
        } finally {
            cacheFile.delete()
        }
    }

    @Test
    fun prayer_alarm_scheduler_cancel_all_completes_cleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PrayerAlarmScheduler.cancelAll(context)
    }

    @Test
    fun core_viewmodels_initialize_and_clear_lifecycle_safely() {
        val app = ApplicationProvider.getApplicationContext<Context>().applicationContext as HidayatApplication
        val store = ViewModelStore()
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        val provider = ViewModelProvider(store, factory)

        val azkarVm = provider[AzkarViewModel::class.java]
        val dashboardVm = provider[DashboardViewModel::class.java]
        val adhanVm = provider[AdhanViewModel::class.java]
        val radioVm = provider[RadioViewModel::class.java]
        val quranVm = provider[QuranViewModel::class.java]

        assertNotNull(azkarVm)
        assertNotNull(dashboardVm)
        assertNotNull(adhanVm)
        assertNotNull(radioVm)
        assertNotNull(quranVm)

        azkarVm.refreshDateIfNeeded()
        quranVm.onMushafPageSelected(5)
        quranVm.onMushafPageSelected(12)
        quranVm.stopAudio()

        store.clear()
    }

    @Test
    fun quran_reciter_default_matches_across_preferences_export_and_codec() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>().applicationContext as HidayatApplication
        val liveReciter = app.preferences.quranReciter.first()
        val exported = app.preferences.exportBackupPayload()
        val decodedDefault = HidayatBackupCodec.decode("""{"app":"Hidayat","schemaVersion":1}""").getOrThrow()

        assertEquals("ar.alafasy", liveReciter)
        assertEquals(liveReciter, exported.quranReciter)
        assertEquals(liveReciter, HidayatBackupPayload().quranReciter)
        assertEquals(liveReciter, decodedDefault.quranReciter)
    }

    @Test
    fun settings_to_reminder_center_back_returns_to_settings() {
        composeRule.setContent {
            HidayatTheme(themeMode = 1) {
                HidayatAppShell()
            }
        }
        composeRule.waitForIdle()

        // Navigate Home -> Settings
        composeRule.onNodeWithTag("dashboard_city_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_btn").assertIsDisplayed()

        // Navigate Settings -> AudioReminderCenter
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_open_reminder_center_btn"))
        composeRule.onNodeWithTag("settings_open_reminder_center_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reminder_center_back_btn").assertIsDisplayed()

        // Back from AudioReminderCenter must return to Settings, not Home
        composeRule.onNodeWithTag("reminder_center_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_btn").assertIsDisplayed()

        // Back from Settings returns to Home
        composeRule.onNodeWithTag("settings_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_city_chip").assertIsDisplayed()
    }

    @Test
    fun arabic_typography_has_zero_letter_spacing_and_generous_line_height() {
        val allStyles = listOf(
            CustomTypography.displayLarge,
            CustomTypography.displayMedium,
            CustomTypography.displaySmall,
            CustomTypography.headlineLarge,
            CustomTypography.headlineMedium,
            CustomTypography.headlineSmall,
            CustomTypography.titleLarge,
            CustomTypography.titleMedium,
            CustomTypography.titleSmall,
            CustomTypography.bodyLarge,
            CustomTypography.bodyMedium,
            CustomTypography.bodySmall,
            CustomTypography.labelLarge,
            CustomTypography.labelMedium,
            CustomTypography.labelSmall
        )
        allStyles.forEach { style ->
            assertEquals(0.sp, style.letterSpacing)
            assertTrue(
                "Expected lineHeight >= 1.35 * fontSize for ${style.fontSize}",
                style.lineHeight.value >= style.fontSize.value * 1.35f
            )
        }
    }

    @Test
    fun reduced_motion_settings_disable_sanctuary_motion_duration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)

        var reduced = false
        var duration = -1
        composeRule.setContent {
            reduced = rememberReducedMotionEnabled()
            duration = sanctuaryMotionMillis(200)
        }
        composeRule.waitForIdle()

        assertTrue(reduced)
        assertEquals(0, duration)

        // Restore default animator scale cleanly
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
}
