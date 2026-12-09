package com.example

import com.example.domain.CompanionClock
import com.example.domain.CompanionDhikrCatalog
import com.example.domain.CompanionEventCoordinator
import com.example.domain.CompanionEventType
import com.example.domain.CompanionPrayer
import com.example.domain.CompanionRuntimeState
import com.example.domain.CompanionScheduleHelper
import com.example.domain.CompanionSettings
import com.example.domain.CompanionStateCodec
import com.example.domain.DhikrAudioChoice
import com.example.domain.HidayatDeepLinkDestination
import com.example.domain.HidayatDeepLinkParser
import com.example.domain.IslamicAudioReminderEngine
import com.example.domain.LocationPrayerParams
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerCheckInStatus
import com.example.domain.PrayerCompanionEngine
import com.example.domain.PrayerOffsets
import com.example.domain.ScheduledCompanionAlarm
import com.example.domain.CompanionAlarmSchedulerPort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DailySpiritualCompanionTest {

    private class FakeCompanionClock(var currentMillis: Long) : CompanionClock {
        override fun nowMillis(): Long = currentMillis
        fun advanceMinutes(minutes: Int) {
            currentMillis += minutes * 60_000L
        }
    }

    private class FakeCompanionScheduler(
        var exactAllowed: Boolean = true
    ) : CompanionAlarmSchedulerPort {
        var scheduled: List<ScheduledCompanionAlarm> = emptyList()
        var cancelledAllCount: Int = 0

        override fun canScheduleExactAlarms(): Boolean = exactAllowed

        override fun scheduleAlarms(alarms: List<ScheduledCompanionAlarm>, nowMillis: Long) {
            scheduled = alarms.filter { it.triggerAtMillis > nowMillis }
        }

        override fun cancelAllCompanionAlarms() {
            cancelledAllCount++
            scheduled = emptyList()
        }
    }

    private fun utcTime(year: Int, month: Int, day: Int, hour: Int, minute: Int, tz: TimeZone = TimeZone.getTimeZone("Asia/Riyadh")): Long {
        return Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private val makkahParams = LocationPrayerParams(
        lat = 21.4225,
        lon = 39.8262,
        tzOffsetHours = 3.0,
        calcMethod = 0,
        asrMadhab = 0,
        offsets = PrayerOffsets()
    )

    private val riyadhTz: TimeZone = TimeZone.getTimeZone("Asia/Riyadh")

    @Test
    fun hourly_dhikr_scheduler_respects_interval_active_hours_days_and_quiet_hours() {
        val clock = FakeCompanionClock(utcTime(2026, 6, 15, 9, 15, riyadhTz))
        val settings = CompanionSettings(
            dhikrEnabled = true,
            dhikrIntervalMinutes = 60,
            selectedDhikrPhraseId = "salawat",
            dhikrActiveStartMinute = 7 * 60,
            dhikrActiveEndMinute = 21 * 60,
            quietHoursEnabled = true,
            quietStartMinute = 22 * 60,
            quietEndMinute = 5 * 60
        )

        val alarms = IslamicAudioReminderEngine.buildRecurringDhikrAlarms(
            nowMillis = clock.nowMillis(),
            settings = settings,
            runtimeState = CompanionRuntimeState(),
            timeZone = riyadhTz,
            maxSlots = 12
        )

        assertTrue(alarms.isNotEmpty())
        assertEquals(CompanionDhikrCatalog.findPhrase("salawat").textAr, alarms.first().messageAr)

        val firstCal = Calendar.getInstance(riyadhTz).apply { timeInMillis = alarms.first().triggerAtMillis }
        assertEquals(10, firstCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, firstCal.get(Calendar.MINUTE))

        // Verify none fall outside 07:00..21:00 or inside quiet hours 22:00..05:00
        alarms.forEach { alarm ->
            val (mod, _) = CompanionScheduleHelper.minuteOfDayAndWeekday(alarm.triggerAtMillis, riyadhTz)
            assertTrue("Minute $mod should be in active window", mod in (7 * 60)..(21 * 60))
            assertFalse("Minute $mod must not be in quiet hours", settings.isInQuietHours(mod))
        }
    }

    @Test
    fun pre_prayer_audio_schedules_15_minutes_before_dynamic_prayer_times_and_supports_per_prayer_toggle() {
        val now = utcTime(2026, 6, 15, 3, 0, riyadhTz)
        val schedule = PrayerCalculator.calculate(2026, 6, 15, makkahParams.lat, makkahParams.lon, 3.0, 0)
        val settings = CompanionSettings(
            prePrayerAudioEnabled = true,
            prePrayerLeadMinutes = 15,
            prePrayerPerPrayer = mapOf(
                "fajr" to true,
                "dhuhr" to false, // Disabled individually
                "asr" to true,
                "maghrib" to true,
                "isha" to true
            ),
            quietHoursEnabled = false
        )

        val alarms = IslamicAudioReminderEngine.buildPrePrayerAudioAlarms(
            nowMillis = now,
            settings = settings,
            params = makkahParams,
            runtimeState = CompanionRuntimeState(),
            timeZone = riyadhTz
        )

        val todayAlarms = alarms.filter { it.dateKey == "2026-06-15" }
        assertEquals(4, todayAlarms.size) // fajr, asr, maghrib, isha (dhuhr disabled)
        assertFalse(todayAlarms.any { it.prayerKey == "dhuhr" })

        val fajrAlarm = todayAlarms.first { it.prayerKey == "fajr" }
        val expectedFajrPreMillis = utcTime(2026, 6, 15, 0, 0, riyadhTz) + (schedule.fajrMinutes - 15) * 60_000L
        assertEquals(expectedFajrPreMillis, fajrAlarm.triggerAtMillis)
    }

    @Test
    fun post_prayer_checkin_30m_after_prayer_and_confirm_snooze_skip_and_unconfirmed_states() {
        val schedule = PrayerCalculator.calculate(2026, 6, 15, makkahParams.lat, makkahParams.lon, 3.0, 0)
        val dayStart = utcTime(2026, 6, 15, 0, 0, riyadhTz)
        val dhuhrMillis = dayStart + schedule.dhuhrMinutes * 60_000L
        val settings = CompanionSettings(postPrayerDelayMinutes = 30, maxDeferralsPerPrayer = 1)

        // 1. Before +30 min: no check-in banner yet
        val beforeDelay = dhuhrMillis + 25 * 60_000L
        val bannerEarly = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = beforeDelay,
            settings = settings,
            params = makkahParams,
            runtimeState = CompanionRuntimeState(),
            timeZone = riyadhTz
        )
        assertNull(bannerEarly)

        // 2. At +30 min: check-in banner surfaces and default status in summary is UNCONFIRMED
        val dueTime = dhuhrMillis + 30 * 60_000L
        var runtime = CompanionRuntimeState()
        val bannerDue = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = dueTime,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )
        assertNotNull(bannerDue)
        assertEquals(CompanionEventType.POST_PRAYER_CHECKIN, bannerDue!!.type)
        assertEquals("dhuhr", bannerDue.prayerKey)
        assertTrue(bannerDue.canSnooze)

        // Unanswered check-in stays UNCONFIRMED (never marked missed)
        val unconfirmedSummary = PrayerCompanionEngine.summarizeDay("2026-06-15", runtime)
        assertEquals(0, unconfirmedSummary.confirmedCount)
        assertEquals(PrayerCheckInStatus.UNCONFIRMED, unconfirmedSummary.perPrayerStatus["dhuhr"])

        // 3. Defer ("سأصلي بعد قليل") by 15m -> DEFERRED, canSnooze becomes false after max 1 deferral
        runtime = PrayerCompanionEngine.deferPrayer(
            state = runtime,
            dateKey = "2026-06-15",
            prayer = CompanionPrayer.DHUHR,
            prayerTimeMillis = dhuhrMillis,
            snoozeMinutes = 15,
            nowMillis = dueTime,
            settings = settings,
            dismissBannerKey = bannerDue.idempotencyKey
        )
        assertEquals(PrayerCheckInStatus.DEFERRED, runtime.historyByRecordKey["2026-06-15_dhuhr"]?.status)
        assertFalse(PrayerCompanionEngine.canDeferPrayer(runtime, "2026-06-15", CompanionPrayer.DHUHR, settings))

        // While snoozed (at +10m of snooze), no active banner shown
        assertNull(
            CompanionEventCoordinator.resolveActiveBanner(
                nowMillis = dueTime + 10 * 60_000L,
                settings = settings,
                params = makkahParams,
                runtimeState = runtime,
                timeZone = riyadhTz
            )
        )

        // After 15m snooze expires, follow-up banner returns with canSnooze = false
        val followUpBanner = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = dueTime + 16 * 60_000L,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )
        assertNotNull(followUpBanner)
        assertEquals("dhuhr", followUpBanner!!.prayerKey)
        assertFalse(followUpBanner.canSnooze)

        // 4. Confirm ("نعم، صليت") marks USER_CONFIRMED and updates daily summary strictly
        runtime = PrayerCompanionEngine.confirmPrayer(
            state = runtime,
            dateKey = "2026-06-15",
            prayer = CompanionPrayer.DHUHR,
            prayerTimeMillis = dhuhrMillis,
            nowMillis = dueTime + 17 * 60_000L,
            dismissBannerKey = followUpBanner.idempotencyKey
        )
        val confirmedSummary = PrayerCompanionEngine.summarizeDay("2026-06-15", runtime)
        assertEquals(1, confirmedSummary.confirmedCount)
        assertEquals(PrayerCheckInStatus.USER_CONFIRMED, confirmedSummary.perPrayerStatus["dhuhr"])

        // Pending check-in alarms for confirmed dhuhr must no longer be scheduled
        val remainingAlarms = PrayerCompanionEngine.buildScheduledAlarms(
            nowMillis = dueTime + 17 * 60_000L,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )
        assertFalse(remainingAlarms.any { it.type == CompanionEventType.POST_PRAYER_CHECKIN && it.dateKey == "2026-06-15" && it.prayerKey == "dhuhr" })

        // 5. Skip Asr -> marks SKIPPED explicitly and is NOT counted as confirmed
        val asrMillis = dayStart + schedule.asrMinutes * 60_000L
        runtime = PrayerCompanionEngine.skipPrayer(
            state = runtime,
            dateKey = "2026-06-15",
            prayer = CompanionPrayer.ASR,
            prayerTimeMillis = asrMillis,
            nowMillis = asrMillis + 31 * 60_000L
        )
        val finalSummary = PrayerCompanionEngine.summarizeDay("2026-06-15", runtime)
        assertEquals(1, finalSummary.confirmedCount)
        assertEquals(1, finalSummary.skippedCount)
        assertEquals(PrayerCheckInStatus.SKIPPED, finalSummary.perPrayerStatus["asr"])
    }

    @Test
    fun next_prayer_prep_prioritizes_over_unconfirmed_checkin_without_deleting_history_and_crosses_midnight_to_fajr() {
        val todaySched = PrayerCalculator.calculate(2026, 6, 15, makkahParams.lat, makkahParams.lon, 3.0, 0)
        val tomorrowSched = PrayerCalculator.calculate(2026, 6, 16, makkahParams.lat, makkahParams.lon, 3.0, 0)

        val day15Start = utcTime(2026, 6, 15, 0, 0, riyadhTz)
        val day16Start = utcTime(2026, 6, 16, 0, 0, riyadhTz)
        val isha15Millis = day15Start + todaySched.ishaMinutes * 60_000L
        val fajr16Millis = day16Start + tomorrowSched.fajrMinutes * 60_000L
        val settings = CompanionSettings(nextPrayerPrepLeadMinutes = 30, postPrayerDelayMinutes = 30)

        // Scenario A: 20 mins before tomorrow's Fajr -> Prep for Fajr must surface cleanly across midnight
        val preFajrNow = fajr16Millis - 20 * 60_000L
        val prepBanner = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = preFajrNow,
            settings = settings,
            params = makkahParams,
            runtimeState = CompanionRuntimeState(),
            timeZone = riyadhTz
        )
        assertNotNull(prepBanner)
        assertEquals(CompanionEventType.NEXT_PRAYER_PREP, prepBanner!!.type)
        assertEquals("2026-06-16", prepBanner.dateKey)
        assertEquals("fajr", prepBanner.prayerKey)

        // Scenario B: Simultaneous older unconfirmed Asr check-in AND approaching Maghrib prep -> Prep wins banner without deleting Asr record
        val asrMillis = day15Start + todaySched.asrMinutes * 60_000L
        val maghribMillis = day15Start + todaySched.maghribMinutes * 60_000L
        // Test right after Asr check-in window overlaps with Maghrib - 20m prep
        val overlapTime = maghribMillis - 20 * 60_000L
        val runtime = CompanionRuntimeState()
        val winner = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = overlapTime,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )
        assertNotNull(winner)
        assertEquals(CompanionEventType.NEXT_PRAYER_PREP, winner!!.type)
        assertEquals("maghrib", winner.prayerKey)

        // Scenario C: User actively interacting with Asr check-in -> coordinator must NOT yank banner away!
        val asrBanner = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = asrMillis + 31 * 60_000L,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )!!
        val protected = CompanionEventCoordinator.resolveActiveBanner(
            nowMillis = overlapTime,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            currentlyDisplayed = asrBanner,
            isUserInteracting = true,
            timeZone = riyadhTz
        )
        assertEquals(asrBanner.idempotencyKey, protected?.idempotencyKey)

        // Scenario D: Late-night Isha check-in crossing 00:00 retains original prayer dateKey 2026-06-15
        val afterMidnightNow = day16Start + 5 * 60_000L
        if (afterMidnightNow - (isha15Millis + 30 * 60_000L) in 0L..(3L * 3_600_000L)) {
            val ishaCheckIn = CompanionEventCoordinator.resolveActiveBanner(
                nowMillis = afterMidnightNow,
                settings = settings,
                params = makkahParams,
                runtimeState = runtime,
                timeZone = riyadhTz
            )
            assertEquals("2026-06-15", ishaCheckIn?.dateKey)
            assertEquals("isha", ishaCheckIn?.prayerKey)
        }
    }

    @Test
    fun duplicate_prevention_stale_backlog_suppression_recalculation_and_exact_fallback() {
        val now = utcTime(2026, 6, 15, 10, 0, riyadhTz)
        val settings = CompanionSettings()
        var runtime = CompanionRuntimeState()

        val scheduled = CompanionEventCoordinator.collectAllScheduledAlarms(
            nowMillis = now,
            settings = settings,
            params = makkahParams,
            runtimeState = runtime,
            timeZone = riyadhTz
        )
        // Unique request codes and idempotency keys
        assertEquals(scheduled.size, scheduled.map { it.requestCode }.toSet().size)
        assertEquals(scheduled.size, scheduled.map { it.idempotencyKey }.toSet().size)

        val targetAlarm = scheduled.first()
        // Same event fires once, second fire with same idempotencyKey is rejected
        assertTrue(
            CompanionEventCoordinator.shouldFireAlarm(
                alarmType = targetAlarm.type,
                idempotencyKey = targetAlarm.idempotencyKey,
                scheduledTriggerAtMillis = targetAlarm.triggerAtMillis,
                nowMillis = targetAlarm.triggerAtMillis + 5_000L,
                dateKey = targetAlarm.dateKey,
                prayerKey = targetAlarm.prayerKey,
                settings = settings,
                runtimeState = runtime,
                timeZone = riyadhTz
            )
        )
        runtime = CompanionEventCoordinator.markFired(runtime, targetAlarm.idempotencyKey)
        assertFalse(
            CompanionEventCoordinator.shouldFireAlarm(
                alarmType = targetAlarm.type,
                idempotencyKey = targetAlarm.idempotencyKey,
                scheduledTriggerAtMillis = targetAlarm.triggerAtMillis,
                nowMillis = targetAlarm.triggerAtMillis + 10_000L,
                dateKey = targetAlarm.dateKey,
                prayerKey = targetAlarm.prayerKey,
                settings = settings,
                runtimeState = runtime,
                timeZone = riyadhTz
            )
        )

        // Stale alarm 5 hours old (after device powered off / clock jump) must NOT fire a flood backlog
        assertFalse(
            CompanionEventCoordinator.shouldFireAlarm(
                alarmType = CompanionEventType.RECURRING_DHIKR,
                idempotencyKey = "dhikr_2026-06-15_540",
                scheduledTriggerAtMillis = now - 5L * 3_600_000L,
                nowMillis = now,
                dateKey = "2026-06-15",
                prayerKey = "",
                settings = settings,
                runtimeState = CompanionRuntimeState(),
                timeZone = riyadhTz
            )
        )

        // Location / Timezone recalculation shifts alarm trigger times cleanly
        val cairoParams = LocationPrayerParams(lat = 30.0444, lon = 31.2357, tzOffsetHours = 2.0, calcMethod = 1)
        val cairoTz = TimeZone.getTimeZone("Africa/Cairo")
        val cairoAlarms = CompanionEventCoordinator.collectAllScheduledAlarms(
            nowMillis = now,
            settings = settings,
            params = cairoParams,
            runtimeState = CompanionRuntimeState(),
            timeZone = cairoTz
        )
        val makkahDhuhr = scheduled.first { it.type == CompanionEventType.PRE_PRAYER_AUDIO && it.prayerKey == "dhuhr" }
        val cairoDhuhr = cairoAlarms.first { it.type == CompanionEventType.PRE_PRAYER_AUDIO && it.prayerKey == "dhuhr" }
        assertTrue(makkahDhuhr.triggerAtMillis != cairoDhuhr.triggerAtMillis)

        // Exact alarm unavailable fallback via Scheduler port still schedules all valid alarms safely
        val fakeScheduler = FakeCompanionScheduler(exactAllowed = false)
        assertFalse(fakeScheduler.canScheduleExactAlarms())
        fakeScheduler.scheduleAlarms(cairoAlarms, now)
        assertEquals(cairoAlarms.size, fakeScheduler.scheduled.size)

        // Pause window & quiet hours suppress events cleanly
        val pausedSettings = settings.copy(pauseUntilMillis = now + 2L * 3_600_000L)
        assertNull(
            CompanionEventCoordinator.resolveActiveBanner(
                nowMillis = now + 60_000L,
                settings = pausedSettings,
                params = makkahParams,
                runtimeState = CompanionRuntimeState(),
                timeZone = riyadhTz
            )
        )
    }

    @Test
    fun companion_codec_roundtrip_clamping_and_deeplink_parsing() {
        val original = CompanionSettings(
            dhikrIntervalMinutes = 60,
            selectedDhikrPhraseId = "istighfar",
            dhikrAudioChoice = DhikrAudioChoice.CACHED_OR_CUSTOM,
            quietHoursEnabled = true,
            quietStartMinute = 23 * 60,
            quietEndMinute = 5 * 60
        )
        val json = CompanionStateCodec.encodeSettings(original)
        val decoded = CompanionStateCodec.decodeSettings(json)
        assertEquals(original.selectedDhikrPhraseId, decoded.selectedDhikrPhraseId)
        assertEquals(original.dhikrAudioChoice, decoded.dhikrAudioChoice)
        assertEquals(original.quietStartMinute, decoded.quietStartMinute)

        // Out-of-bounds interval safely clamped
        val clamped = CompanionStateCodec.decodeSettings("""{"dhikrIntervalMinutes":2,"maxDeferralsPerPrayer":99}""")
        assertEquals(15, clamped.dhikrIntervalMinutes)
        assertEquals(3, clamped.maxDeferralsPerPrayer)

        assertEquals(HidayatDeepLinkDestination.CompanionCenter, HidayatDeepLinkParser.parse("hidayat://companion"))
        assertEquals(HidayatDeepLinkDestination.CompanionCenter, HidayatDeepLinkParser.parse("hidayat://open/audio_reminders"))
    }

    @Test
    fun phase2_event_collision_arbitration_delivery_policy_and_repeated_tap_idempotency() {
        val schedule = PrayerCalculator.calculate(2026, 6, 15, makkahParams.lat, makkahParams.lon, 3.0, 0)
        val dayStart = utcTime(2026, 6, 15, 0, 0, riyadhTz)
        val asrMillis = dayStart + schedule.asrMinutes * 60_000L

        // 1. Both prePrayerLeadMinutes and nextPrayerPrepLeadMinutes = 30m -> must consolidate onto 1 alarm preserving audio
        val sameLeadSettings = CompanionSettings(
            prePrayerAudioEnabled = true,
            prePrayerLeadMinutes = 30,
            nextPrayerPrepEnabled = true,
            nextPrayerPrepLeadMinutes = 30,
            dhikrEnabled = true,
            dhikrIntervalMinutes = 15,
            quietHoursEnabled = false
        )
        val now = asrMillis - 45 * 60_000L
        val alarms = CompanionEventCoordinator.collectAllScheduledAlarms(
            nowMillis = now,
            settings = sameLeadSettings,
            params = makkahParams,
            runtimeState = CompanionRuntimeState(),
            timeZone = riyadhTz
        )

        val asrPreOrPrepAtLead = alarms.filter {
            it.dateKey == "2026-06-15" &&
                it.prayerKey == "asr" &&
                (it.type == CompanionEventType.NEXT_PRAYER_PREP || it.type == CompanionEventType.PRE_PRAYER_AUDIO)
        }
        assertEquals("Same-minute PREP & PRE_AUDIO for Asr must consolidate into 1 alarm", 1, asrPreOrPrepAtLead.size)
        assertEquals(CompanionEventType.NEXT_PRAYER_PREP, asrPreOrPrepAtLead.first().type)
        assertTrue("Consolidated PREP must retain shouldPlayAudio=true", asrPreOrPrepAtLead.first().shouldPlayAudio)

        // 2. Recurring dhikr alarms must yield within +-5m of prayer times or higher priority events, and use INEXACT policy
        val dhikrAlarms = alarms.filter { it.type == CompanionEventType.RECURRING_DHIKR }
        dhikrAlarms.forEach { d ->
            assertEquals(com.example.domain.CompanionAlarmDeliveryPolicy.INEXACT_BATTERY_FRIENDLY, d.deliveryPolicy)
            assertFalse(
                "Dhikr must not trigger within 5m of Asr prayer",
                kotlin.math.abs(d.triggerAtMillis - asrMillis) <= 5L * 60_000L
            )
        }
        assertEquals(
            com.example.domain.CompanionAlarmDeliveryPolicy.EXACT_PRAYER_WINDOW,
            asrPreOrPrepAtLead.first().deliveryPolicy
        )

        // 3. Repeated rapid tap on DEFER with the same prompt key stays DEFERRED cleanly instead of escalating to SKIPPED
        var runtime = CompanionRuntimeState()
        val promptKey = "checkin_2026-06-15_asr"
        val checkInTime = asrMillis + 30 * 60_000L
        runtime = PrayerCompanionEngine.deferPrayer(
            state = runtime,
            dateKey = "2026-06-15",
            prayer = CompanionPrayer.ASR,
            prayerTimeMillis = asrMillis,
            snoozeMinutes = 15,
            nowMillis = checkInTime,
            settings = sameLeadSettings,
            dismissBannerKey = promptKey
        )
        runtime = PrayerCompanionEngine.deferPrayer(
            state = runtime,
            dateKey = "2026-06-15",
            prayer = CompanionPrayer.ASR,
            prayerTimeMillis = asrMillis,
            snoozeMinutes = 15,
            nowMillis = checkInTime + 1_000L,
            settings = sameLeadSettings,
            dismissBannerKey = promptKey
        )
        assertEquals(PrayerCheckInStatus.DEFERRED, runtime.historyByRecordKey["2026-06-15_asr"]?.status)
    }

    @Test
    fun phase2_ten_slot_audio_library_and_diagnostic_telemetry_codec() {
        val slots = com.example.domain.CompanionAudioLibrary.allSlots
        assertEquals(10, slots.size)
        assertEquals(
            setOf(
                "dhikr_salawat",
                "dhikr_istighfar",
                "dhikr_tasbih",
                "adhkar_morning",
                "adhkar_evening",
                "prep_fajr",
                "prep_dhuhr",
                "prep_asr",
                "prep_maghrib",
                "prep_isha"
            ),
            slots.map { it.id }.toSet()
        )
        assertEquals(
            "adhkar_morning",
            com.example.domain.CompanionAudioLibrary.resolveSlotIdForEvent(
                eventType = CompanionEventType.DAILY_ADHKAR,
                adhkarCategoryId = 1
            )
        )
        assertEquals(
            "prep_fajr",
            com.example.domain.CompanionAudioLibrary.resolveSlotIdForEvent(
                eventType = CompanionEventType.PRE_PRAYER_AUDIO,
                prayerKey = "fajr"
            )
        )

        var state = CompanionRuntimeState()
        state = CompanionEventCoordinator.recordSchedulingTelemetry(state, "EXACT_MODE", 1_780_000_000_000L, "")
        state = CompanionEventCoordinator.recordExecutionTelemetry(
            state = state,
            eventType = "POST_PRAYER_CHECKIN",
            titleAr = "متابعة العصر",
            nowMillis = 1_780_000_060_000L,
            outcomeAr = "تم العرض ✓"
        )
        state = CompanionEventCoordinator.recordAudioTelemetry(state, 1_780_000_060_000L, "اختبار خطأ", false)

        val decoded = CompanionStateCodec.decodeRuntimeState(CompanionStateCodec.encodeRuntimeState(state))
        assertEquals("EXACT_MODE", decoded.lastSchedulingMode)
        assertEquals("POST_PRAYER_CHECKIN", decoded.lastExecutedEventType)
        assertEquals("تم العرض ✓", decoded.lastExecutedOutcome)
        assertEquals("اختبار خطأ", decoded.lastAudioError)
    }
}
