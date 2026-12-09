package com.example

import android.app.AlarmManager
import android.content.ComponentCallbacks2
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.DailyPrayerSchedule
import com.example.domain.DevicePerformanceProfile
import com.example.domain.PrayerCalculator
import com.example.notifications.CompanionSchedulerCoordinator
import com.example.notifications.PrayerAlarmScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerformanceOptimizationsRobolectricTest {

    @Test
    fun preferences_isolate_unrelated_keys_and_skip_duplicate_mushaf_page_reads() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val prefs = app.preferences

        val companionEmissions = AtomicInteger(0)
        val bookmarkEmissions = AtomicInteger(0)

        val job1 = launch {
            prefs.companionSettings.collect { companionEmissions.incrementAndGet() }
        }
        val job2 = launch {
            prefs.mushafBookmarkPages.collect { bookmarkEmissions.incrementAndGet() }
        }

        // Wait for initial emissions
        delay(150)
        val initialCompanion = companionEmissions.get()
        val initialBookmarks = bookmarkEmissions.get()
        assertTrue(initialCompanion >= 1)
        assertTrue(initialBookmarks >= 1)

        // Mutating unrelated keys must NOT cause JSON/CSV flows to re-emit
        prefs.updateTasbihStats(todayCount = 12, totalCount = 120, date = "2026-12-05")
        prefs.setThemeMode(2)
        delay(150)

        assertEquals(initialCompanion, companionEmissions.get())
        assertEquals(initialBookmarks, bookmarkEmissions.get())

        job1.cancel()
        job2.cancel()

        // Duplicate mushaf page reads on same day should be a fast no-op
        prefs.recordMushafPageRead(pageNumber = 42, todayKey = "2026-12-05", yesterdayKey = "2026-12-04")
        val afterFirstRead = prefs.khatmaPagesToday.first()
        prefs.recordMushafPageRead(pageNumber = 42, todayKey = "2026-12-05", yesterdayKey = "2026-12-04")
        val afterSecondRead = prefs.khatmaPagesToday.first()
        assertEquals(afterFirstRead, afterSecondRead)
    }

    @Test
    fun repository_ensureSeeded_is_idempotent_across_repeated_calls() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val dao = app.database.hidayatDao()

        app.repository.ensureSeeded()
        val firstSurahs = dao.getSurahCount()
        val firstCats = dao.getAzkarCategoryCount()
        val firstAzkar = dao.getAzkarCount()
        val firstRadios = dao.getRadioStationCount()

        app.repository.ensureSeeded()
        assertEquals(114, firstSurahs)
        assertTrue(firstCats > 0)
        assertTrue(firstAzkar > 0)
        assertTrue(firstRadios > 0)
        assertEquals(firstSurahs, dao.getSurahCount())
        assertEquals(firstCats, dao.getAzkarCategoryCount())
        assertEquals(firstAzkar, dao.getAzkarCount())
        assertEquals(firstRadios, dao.getRadioStationCount())
    }

    @Test
    fun prayer_and_companion_schedulers_deduplicate_identical_reschedules() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)

        // Let Application.onCreate background init settle, then force initial reschedule
        delay(250)
        app.preferences.setNotificationsEnabled(true)
        PrayerAlarmScheduler.rescheduleFromPreferences(app, force = true)
        assertTrue("Initial forced reschedule must schedule alarms", shadowAlarm.scheduledAlarms.isNotEmpty())

        // Remove alarms directly from AlarmManager without touching scheduler signatures
        shadowAlarm.scheduledAlarms.toList().forEach { alarm ->
            alarm.operation?.let { alarmManager.cancel(it) }
        }
        assertTrue("Test baseline alarms must be empty after direct cancel", shadowAlarm.scheduledAlarms.isEmpty())

        // Unforced calls with identical state must skip work via signature deduplication
        PrayerAlarmScheduler.rescheduleFromPreferences(app, force = false)
        assertTrue("Duplicate unforced PrayerAlarmScheduler reschedule must be skipped", shadowAlarm.scheduledAlarms.isEmpty())

        CompanionSchedulerCoordinator.rescheduleFromPreferences(app, force = false)
        assertTrue("Duplicate unforced CompanionSchedulerCoordinator reschedule must be skipped", shadowAlarm.scheduledAlarms.isEmpty())

        // Forced reschedule bypasses deduplication signature
        PrayerAlarmScheduler.rescheduleFromPreferences(app, force = true)
        assertFalse("Forced reschedule must re-apply alarms", shadowAlarm.scheduledAlarms.isEmpty())
    }

    @Test
    fun prayer_calculator_formatMinutes12_matches_daily_schedule_formatTime() {
        val schedule = DailyPrayerSchedule(
            fajrMinutes = 290,
            sunriseMinutes = 375,
            dhuhrMinutes = 735,
            asrMinutes = 945,
            maghribMinutes = 1105,
            ishaMinutes = 1195
        )
        val samples = listOf(-15, 0, 1, 295, 719, 720, 721, 955, 1439, 1455)
        samples.forEach { minutes ->
            assertEquals(schedule.formatTime(minutes), PrayerCalculator.formatMinutes12(minutes))
        }
    }

    @Test
    fun viewmodels_isolate_one_second_clock_ticks_from_structural_ui_state() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        // Pre-warm Room seed and today's Aladhan cache so background sync does not race during the 2.5s tick window
        app.repository.ensureSeeded()
        app.repository.syncAladhanIfStale(
            lat = app.preferences.cityLat.first(),
            lon = app.preferences.cityLon.first(),
            method = app.preferences.calcMethod.first(),
            school = app.preferences.asrMadhab.first(),
            city = app.preferences.selectedCity.first()
        )

        val dashVm = com.example.viewmodel.DashboardViewModel(app)
        val adhanVm = com.example.viewmodel.AdhanViewModel(app)

        val dashUiCount = AtomicInteger(0)
        val dashClockCount = AtomicInteger(0)
        val adhanUiCount = AtomicInteger(0)
        val adhanClockCount = AtomicInteger(0)

        val j1 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            dashVm.uiState.collect { dashUiCount.incrementAndGet() }
        }
        val j2 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            dashVm.clockState.collect { dashClockCount.incrementAndGet() }
        }
        val j3 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            adhanVm.uiState.collect { adhanUiCount.incrementAndGet() }
        }
        val j4 = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            adhanVm.clockState.collect { adhanClockCount.incrementAndGet() }
        }

        val mainLooper = shadowOf(android.os.Looper.getMainLooper())
        // Wait until initial Room/DataStore/Aladhan/permission emissions settle cleanly
        var lastDashUi = -1
        var lastAdhanUi = -1
        var quietTicks = 0
        for (attempt in 0 until 50) {
            delay(100)
            mainLooper.idleFor(250, java.util.concurrent.TimeUnit.MILLISECONDS)
            val d = dashUiCount.get()
            val a = adhanUiCount.get()
            val ready = dashVm.uiState.value.prayers.isNotEmpty() &&
                adhanVm.uiState.value.prayers.isNotEmpty() &&
                dashClockCount.get() >= 1 &&
                adhanClockCount.get() >= 1
            if (ready && d == lastDashUi && a == lastAdhanUi) {
                quietTicks++
                if (quietTicks >= 6) break
            } else {
                quietTicks = 0
                lastDashUi = d
                lastAdhanUi = a
            }
        }
        assertTrue(dashVm.uiState.value.prayers.isNotEmpty())
        assertTrue(adhanVm.uiState.value.prayers.isNotEmpty())

        val dashUiBaseline = dashUiCount.get()
        val dashClockBaseline = dashClockCount.get()
        val adhanUiBaseline = adhanUiCount.get()
        val adhanClockBaseline = adhanClockCount.get()

        // Advance >= 2.5s wall clock and virtual looper time so 1s clock tickers emit new countdowns
        repeat(25) {
            delay(100)
            mainLooper.idleFor(250, java.util.concurrent.TimeUnit.MILLISECONDS)
        }
        val dashUiDelta = dashUiCount.get() - dashUiBaseline
        val dashClockDelta = dashClockCount.get() - dashClockBaseline
        val adhanUiDelta = adhanUiCount.get() - adhanUiBaseline
        val adhanClockDelta = adhanClockCount.get() - adhanClockBaseline

        j1.cancel(); j2.cancel(); j3.cancel(); j4.cancel()
        mainLooper.idle()

        assertTrue("Dashboard clockState should advance over 2.5s (delta=$dashClockDelta)", dashClockDelta >= 1)
        assertTrue("Adhan clockState should advance over 2.5s (delta=$adhanClockDelta)", adhanClockDelta >= 1)
        assertEquals("Dashboard uiState must not re-emit on 1s clock ticks", 0, dashUiDelta)
        assertEquals("Adhan uiState must not re-emit on 1s clock ticks", 0, adhanUiDelta)
    }

    @Test
    fun device_performance_profile_scales_decode_and_cache_budgets_for_weak_hardware() {
        val androidGo2Gb = DevicePerformanceProfile.evaluate(
            totalRamBytes = 2048L * 1024L * 1024L,
            cpuCores = 4,
            isLowRamDevice = true
        )
        assertTrue(androidGo2Gb.isConstrainedDevice)
        assertEquals(0.08, androidGo2Gb.coilMemoryCachePercent, 0.001)
        assertEquals(960, androidGo2Gb.maxMushafDecodeWidthPx)
        assertEquals(880, androidGo2Gb.maxPdfDecodeWidthPx)
        assertEquals(1, androidGo2Gb.mushafPrefetchAdjacentCount)
        assertEquals(18, androidGo2Gb.maxMushafPageCacheEntries)

        val midWeak4Gb = DevicePerformanceProfile.evaluate(
            totalRamBytes = 3800L * 1024L * 1024L,
            cpuCores = 8,
            isLowRamDevice = false
        )
        assertTrue(midWeak4Gb.isConstrainedDevice)
        assertEquals(0.11, midWeak4Gb.coilMemoryCachePercent, 0.001)
        assertEquals(1120, midWeak4Gb.maxMushafDecodeWidthPx)
        assertEquals(1040, midWeak4Gb.maxPdfDecodeWidthPx)
        assertEquals(1, midWeak4Gb.mushafPrefetchAdjacentCount)

        val weakCpuOnly = DevicePerformanceProfile.evaluate(
            totalRamBytes = 6144L * 1024L * 1024L,
            cpuCores = 4,
            isLowRamDevice = false
        )
        assertTrue(weakCpuOnly.isConstrainedDevice)

        val flagship = DevicePerformanceProfile.evaluate(
            totalRamBytes = 8192L * 1024L * 1024L,
            cpuCores = 8,
            isLowRamDevice = false
        )
        assertFalse(flagship.isConstrainedDevice)
        assertEquals(0.16, flagship.coilMemoryCachePercent, 0.001)
        assertEquals(1360, flagship.maxMushafDecodeWidthPx)
        assertEquals(1280, flagship.maxPdfDecodeWidthPx)
        assertEquals(2, flagship.mushafPrefetchAdjacentCount)
        assertEquals(32, flagship.maxMushafPageCacheEntries)
    }

    @Test
    fun application_onTrimMemory_does_not_throw_and_provides_coil_image_loader() {
        val app = ApplicationProvider.getApplicationContext<HidayatApplication>()
        val loader = app.newImageLoader()
        assertTrue(loader.memoryCache != null)
        @Suppress("DEPRECATION")
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        app.onLowMemory()
    }
}
