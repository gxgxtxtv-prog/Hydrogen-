package com.example

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.example.data.KidsStoryCatalog
import com.example.domain.KidsAgeGroup
import com.example.domain.KidsIllustrationCoverageAudit
import com.example.ui.kids.CurlPhysicsCalculator
import com.example.ui.kids.CurlTurnDirection
import com.example.ui.kids.KidsLibraryScreen
import android.os.Looper
import com.example.ui.theme.HidayatTheme
import com.example.viewmodel.KidsStoryViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KidsStorybookEngineRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun curl_physics_calculator_enforces_drag_thresholds_fling_and_bounded_paths() {
        // Slow short drag must snap back cleanly (do not turn page)
        assertFalse(
            CurlPhysicsCalculator.shouldCommitTurn(
                direction = CurlTurnDirection.NEXT_RTL,
                progress = 0.20f,
                velocityX = -120f
            )
        )
        // Past threshold commits smoothly
        assertTrue(
            CurlPhysicsCalculator.shouldCommitTurn(
                direction = CurlTurnDirection.NEXT_RTL,
                progress = 0.30f,
                velocityX = -40f
            )
        )
        // Fast fling commits even on short horizontal pull
        assertTrue(
            CurlPhysicsCalculator.shouldCommitTurn(
                direction = CurlTurnDirection.NEXT_RTL,
                progress = 0.08f,
                velocityX = -650f
            )
        )
        assertTrue(
            CurlPhysicsCalculator.shouldCommitTurn(
                direction = CurlTurnDirection.PREV_RTL,
                progress = 0.08f,
                velocityX = 650f
            )
        )
        assertFalse(
            CurlPhysicsCalculator.shouldCommitTurn(
                direction = CurlTurnDirection.NONE,
                progress = 0.90f,
                velocityX = -900f
            )
        )

        val dragNext = CurlPhysicsCalculator.computeDragProgress(
            direction = CurlTurnDirection.NEXT_RTL,
            accumulatedDx = -340f,
            containerWidthPx = 800f
        )
        assertEquals(0.5f, dragNext, 0.01f)

        val axis = CurlPhysicsCalculator.computeFoldAxis(
            width = 800f,
            touchYFraction = 0.72f,
            progress = 0.45f,
            direction = CurlTurnDirection.NEXT_RTL
        )
        val topClip = Path()
        val backFlap = Path()
        val shadow = Path()
        CurlPhysicsCalculator.populateCurlPaths(
            width = 800f,
            height = 1200f,
            axis = axis,
            direction = CurlTurnDirection.NEXT_RTL,
            outTopSheetClip = topClip,
            outBackFlap = backFlap,
            outShadowBand = shadow
        )
        assertFalse(topClip.isEmpty)
        assertFalse(backFlap.isEmpty)
        assertFalse(shadow.isEmpty)
        assertTrue(topClip.getBounds().width > 0f)
        assertTrue(backFlap.getBounds().width > 0f)
    }

    @Test
    fun kids_library_shelves_inspection_and_book_opening_ritual_flow() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val vm = KidsStoryViewModel(app)
        vm.openKidsSection()

        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                KidsLibraryScreen(
                    onNavigateBack = {},
                    kidsViewModel = vm
                )
            }
        }
        composeRule.waitForIdle()

        // Scroll LazyColumn to search field and filter to locate Nuh's cloth-bound book directly
        composeRule.onNodeWithTag("kids_library_lazy_column").performScrollToKey("search_and_filters")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_search_input").performTextInput("نوح")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kids_library_lazy_column").performScrollToNode(
            hasTestTag("kids_book_card_kids_prophet_03_nuh")
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_book_card_kids_prophet_03_nuh").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Upright cover inspection dialog should display Start Reading CTA
        composeRule.onNodeWithTag("kids_detail_start_reading_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Wait through 3D cover opening ritual into actual printed book reader viewport
        composeRule.mainClock.advanceTimeBy(650)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kids_page_curl_viewport").assertIsDisplayed()
        composeRule.onNodeWithTag("kids_next_page_btn").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("kids_prev_page_btn").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun kids_reader_page_curl_swipe_buttons_zoom_bookmark_and_learning_suite_persist() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val vm = KidsStoryViewModel(app)
        vm.openKidsSection(targetBookId = "kids_prophet_03_nuh")

        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                KidsLibraryScreen(
                    onNavigateBack = {},
                    kidsViewModel = vm
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, vm.readerState.value.currentPageIndex)

        // Tap artwork to verify full-screen zoom dialog opens & closes cleanly
        composeRule.onNodeWithTag("kids_page_artwork_0").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_zoom_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("kids_zoom_close_btn").performClick()
        composeRule.waitForIdle()

        // Turn next via curl controller button
        composeRule.onNodeWithTag("kids_next_page_btn").performClick()
        composeRule.mainClock.advanceTimeBy(450)
        composeRule.waitForIdle()
        assertEquals(1, vm.readerState.value.currentPageIndex)

        // Turn next via realistic horizontal touch swipe
        composeRule.onNodeWithTag("kids_page_curl_viewport").performTouchInput {
            swipeLeft(
                startX = centerX + (width * 0.34f),
                endX = centerX - (width * 0.34f),
                durationMillis = 160
            )
        }
        composeRule.mainClock.advanceTimeBy(450)
        composeRule.waitForIdle()
        assertEquals(2, vm.readerState.value.currentPageIndex)

        // Turn back via opposite horizontal touch swipe
        composeRule.onNodeWithTag("kids_page_curl_viewport").performTouchInput {
            swipeRight(
                startX = centerX - (width * 0.34f),
                endX = centerX + (width * 0.34f),
                durationMillis = 160
            )
        }
        composeRule.mainClock.advanceTimeBy(450)
        composeRule.waitForIdle()
        assertEquals(1, vm.readerState.value.currentPageIndex)

        // Bookmark page & verify DataStore persistence without deadlocking MainLooper
        composeRule.onNodeWithTag("kids_reader_bookmark_btn").performClick()
        val mainLooper = shadowOf(Looper.getMainLooper())
        var bookmarkSaved = false
        for (attempt in 0 until 40) {
            mainLooper.idle()
            composeRule.waitForIdle()
            val list = runBlocking { withTimeout(1000) { app.preferences.kidsBookmarks.first() } }
            if (list.any { it.bookId == "kids_prophet_03_nuh" }) {
                bookmarkSaved = true
                break
            }
            Thread.sleep(50)
        }
        assertTrue("Expected bookmark for kids_prophet_03_nuh to persist in DataStore", bookmarkSaved)

        composeRule.onNodeWithTag("kids_reader_age_${KidsAgeGroup.AGE_10_12.name.lowercase()}").performClick()
        composeRule.waitForIdle()
        assertEquals(KidsAgeGroup.AGE_10_12, vm.readerState.value.selectedAgeGroup)
        assertEquals(0, vm.readerState.value.currentPageIndex)

        // Advance directly to end-of-book interactive Learning Suite
        val totalPages = vm.readerState.value.totalStoryPages
        vm.goToPage(totalPages)
        composeRule.waitForIdle()
        assertTrue(vm.readerState.value.isLearningSuiteScreen)

        composeRule.onNodeWithTag("kids_complete_activity_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(vm.readerState.value.isPracticalActivityCompleted)

        // Verify DataStore actually persisted completed progress & resolved age group across sessions
        var persistedRecord: com.example.domain.KidsReadingProgressRecord? = null
        for (attempt in 0 until 40) {
            mainLooper.idle()
            composeRule.waitForIdle()
            val rec = runBlocking { withTimeout(1000) { app.preferences.kidsProgressMap.first() } }["kids_prophet_03_nuh"]
            if (rec?.activityCompleted == true) {
                persistedRecord = rec
                break
            }
            Thread.sleep(50)
        }
        assertEquals(KidsAgeGroup.AGE_10_12.name, persistedRecord?.ageGroupName)
        assertEquals(true, persistedRecord?.activityCompleted)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun compact_320dp_phone_renders_wooden_shelves_and_reader_controls_without_clipping() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val vm = KidsStoryViewModel(app)
        vm.openKidsSection("kids_prophet_06_ibrahim")

        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                KidsLibraryScreen(onNavigateBack = {}, kidsViewModel = vm)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kids_reader_back_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("kids_page_curl_viewport").assertIsDisplayed()
        composeRule.onNodeWithTag("kids_next_page_btn").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("kids_prev_page_btn").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h1200dp")
    fun tablet_840dp_renders_four_book_wooden_shelves_and_coverage_plaque_cleanly() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val vm = KidsStoryViewModel(app)
        vm.openKidsSection()

        val coverage = KidsIllustrationCoverageAudit.analyze(KidsStoryCatalog.books)
        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                KidsLibraryScreen(onNavigateBack = {}, kidsViewModel = vm)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("خزانة الحكايات المصورة").assertIsDisplayed()
        assertTrue(coverage.booksWithRasterCover >= 11)
        composeRule.onNodeWithTag("kids_age_chip_${KidsAgeGroup.AGE_4_6.name.lowercase()}").assertIsDisplayed()
        composeRule.onNodeWithTag("kids_book_card_kids_prophet_01_adam").assertIsDisplayed()
    }

    @Test
    fun kids_reader_displays_verse_explanation_glossary_curiosity_prompt_equal_age_pages_and_tts_toggle() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val vm = KidsStoryViewModel(app)
        vm.openKidsSection(targetBookId = "kids_prophet_03_nuh")

        composeRule.setContent {
            HidayatTheme(themeMode = 0) {
                KidsLibraryScreen(onNavigateBack = {}, kidsViewModel = vm)
            }
        }
        composeRule.waitForIdle()

        val pages7to9 = vm.readerState.value.totalStoryPages
        assertTrue("Expected multi-page Nuh story (>= 4 pages)", pages7to9 >= 4)

        // Lazy TTS toggle must handle click safely even without a device TTS service
        composeRule.onNodeWithTag("kids_tts_toggle_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // "يعني إيه؟" explanation card and tappable glossary chip on Page 0
        composeRule.onNodeWithTag("kids_verse_explanation_0").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("kids_glossary_chip_0_0").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_glossary_meaning_0").performScrollTo().assertIsDisplayed()

        // Advance to Page 1 which holds the inline curiosity prompt ("تفتكر إيه؟")
        composeRule.onNodeWithTag("kids_next_page_btn").performClick()
        composeRule.mainClock.advanceTimeBy(450)
        composeRule.waitForIdle()
        assertEquals(1, vm.readerState.value.currentPageIndex)

        composeRule.onNodeWithTag("kids_prompt_opt_1_0").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kids_prompt_feedback_1").performScrollTo().assertIsDisplayed()

        // Switching to AGE_4_6 and AGE_10_12 must preserve identical story event/page count
        composeRule.onNodeWithTag("kids_reader_age_${KidsAgeGroup.AGE_4_6.name.lowercase()}").performClick()
        composeRule.waitForIdle()
        assertEquals(pages7to9, vm.readerState.value.totalStoryPages)

        composeRule.onNodeWithTag("kids_reader_age_${KidsAgeGroup.AGE_10_12.name.lowercase()}").performClick()
        composeRule.waitForIdle()
        assertEquals(pages7to9, vm.readerState.value.totalStoryPages)
    }
}
