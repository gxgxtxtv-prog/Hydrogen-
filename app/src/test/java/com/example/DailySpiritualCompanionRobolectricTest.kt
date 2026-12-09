package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CompanionEventType
import com.example.domain.CompanionSettings
import com.example.domain.ScheduledCompanionAlarm
import com.example.notifications.AndroidCompanionAlarmScheduler
import com.example.notifications.CompanionAudioManager
import com.example.notifications.CompanionNotificationHelper
import com.example.service.AdhanPlaybackBus
import com.example.service.AdhanPlaybackState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailySpiritualCompanionRobolectricTest {

    @After
    fun tearDown() {
        AdhanPlaybackBus.clearAll()
        CompanionAudioManager.stopAudio()
    }

    @Test
    fun android_scheduler_schedules_and_cancels_companion_alarms_without_disturbing_adhan_alarms() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)

        val scheduler = AndroidCompanionAlarmScheduler(context)
        scheduler.cancelAllCompanionAlarms()
        val baselineOtherAlarms = shadowAlarm.scheduledAlarms.size

        val now = System.currentTimeMillis()
        val alarm1 = ScheduledCompanionAlarm(
            requestCode = 701,
            triggerAtMillis = now + 3_600_000L,
            type = CompanionEventType.RECURRING_DHIKR,
            idempotencyKey = "dhikr_test_701",
            dateKey = "2026-06-15",
            titleAr = "ذكر",
            messageAr = "اللهم صلِّ وسلم على نبينا محمد ﷺ",
            shouldPlayAudio = true
        )
        val alarm2 = ScheduledCompanionAlarm(
            requestCode = 551,
            triggerAtMillis = now + 7_200_000L,
            type = CompanionEventType.POST_PRAYER_CHECKIN,
            idempotencyKey = "checkin_2026-06-15_dhuhr",
            dateKey = "2026-06-15",
            prayerKey = "dhuhr",
            prayerNameAr = "الظهر",
            titleAr = "هل صليت صلاة الظهر؟",
            messageAr = "سجل متابعتك",
            shouldPlayAudio = false
        )

        scheduler.scheduleAlarms(listOf(alarm1, alarm2), now)
        assertEquals(baselineOtherAlarms + 2, shadowAlarm.scheduledAlarms.size)

        scheduler.cancelAllCompanionAlarms()
        assertEquals(baselineOtherAlarms, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun notification_helper_creates_channels_and_audio_manager_guards_overlap_and_reports_assets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CompanionNotificationHelper.ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertTrue(nm.getNotificationChannel(CompanionNotificationHelper.CHANNEL_CHECKIN) != null)
        assertTrue(nm.getNotificationChannel(CompanionNotificationHelper.CHANNEL_PREP) != null)
        assertTrue(nm.getNotificationChannel(CompanionNotificationHelper.CHANNEL_DHIKR_AUDIO) != null)

        // Asset honesty check: no bundled res/raw dhikr voice files exist
        val report = CompanionAudioManager.getAudioAssetReport(context)
        assertFalse(report.hasBundledSpokenDhikrAssets)

        // When Adhan audio is playing, companion reminder audio yields cleanly without overlapping
        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = true,
                prayerName = "الفجر",
                muezzinName = "مشاري العفاسي",
                activeVoiceId = "alafasy"
            )
        )
        val played = CompanionAudioManager.playReminderAudio(
            context = context,
            settings = CompanionSettings(respectSilentMode = false),
            label = "ذكر",
            isPreview = false
        )
        assertFalse("Must not overlap active Adhan playback", played)

        // Notification permission denied: showEventNotification safely no-ops without throwing
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        shadowOf(app).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        CompanionNotificationHelper.showEventNotification(
            context = context,
            type = CompanionEventType.POST_PRAYER_CHECKIN,
            idempotencyKey = "checkin_test",
            dateKey = "2026-06-15",
            prayerKey = "fajr",
            prayerTimeMillis = 1_780_000_000_000L,
            adhkarCategoryId = 1,
            title = "هل صليت صلاة الفجر؟",
            body = "تذكير لطيف",
            canSnooze = true
        )
        assertEquals(0, shadowOf(nm).size())
    }

    @Test
    fun phase2_detailed_scheduling_call_guard_ten_slot_registry_and_action_receivers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val now = System.currentTimeMillis()
        val scheduler = AndroidCompanionAlarmScheduler(context)

        // 1. Verify exact vs inexact split + daily midnight refresh alarm
        val exactPrayerAlarm = ScheduledCompanionAlarm(
            requestCode = 651,
            triggerAtMillis = now + 1_800_000L,
            type = CompanionEventType.NEXT_PRAYER_PREP,
            idempotencyKey = "prep_2026-06-15_fajr",
            dateKey = "2026-06-15",
            prayerKey = "fajr",
            prayerNameAr = "الفجر",
            titleAr = "استعد للفجر",
            messageAr = "متبقٍ ٣٠ دقيقة",
            shouldPlayAudio = false
        )
        val inexactDhikrAlarm = ScheduledCompanionAlarm(
            requestCode = 702,
            triggerAtMillis = now + 3_600_000L,
            type = CompanionEventType.RECURRING_DHIKR,
            idempotencyKey = "dhikr_test_702",
            dateKey = "2026-06-15",
            dhikrPhraseId = "salawat",
            titleAr = "ذكر",
            messageAr = "اللهم صلِّ وسلم على نبينا محمد ﷺ",
            shouldPlayAudio = true
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        scheduler.cancelAllCompanionAlarms()
        val baselineOtherAlarms = shadowAlarm.scheduledAlarms.size

        val report = scheduler.scheduleAlarmsDetailed(listOf(exactPrayerAlarm, inexactDhikrAlarm), now, scheduleDailyRefresh = true)
        assertEquals(2, report.totalScheduled)
        assertEquals(if (report.exactAllowedBySystem) 1 else 0, report.exactScheduled)
        assertEquals(if (report.exactAllowedBySystem) 1 else 2, report.inexactScheduled)
        assertEquals(baselineOtherAlarms + 3, shadowAlarm.scheduledAlarms.size)

        // 2. Verify 10-slot audio registry honesty & real Ogg header import/delete roundtrip
        val initialSlots = com.example.domain.CompanionAudioLibrary.inspectAllSlots(context)
        assertEquals(10, initialSlots.size)
        assertTrue(initialSlots.all { !it.isDedicatedAudioReady })

        val sampleOgg = java.io.File(context.cacheDir, "sample_dhikr.ogg").apply {
            val bytes = ByteArray(5_000)
            bytes[0] = 0x4F // O
            bytes[1] = 0x67 // g
            bytes[2] = 0x67 // g
            bytes[3] = 0x53 // S
            writeBytes(bytes)
        }
        kotlinx.coroutines.runBlocking {
            val importRes = CompanionAudioManager.importSlotAudio(
                context,
                "dhikr_salawat",
                android.net.Uri.fromFile(sampleOgg)
            )
            assertTrue(importRes.isSuccess)
        }
        val afterImport = com.example.domain.CompanionAudioLibrary.inspectAllSlots(context)
        assertTrue(afterImport.first { it.spec.id == "dhikr_salawat" }.isDedicatedAudioReady)
        CompanionAudioManager.deleteSlotAudio(context, "dhikr_salawat")
        sampleOgg.delete()

        // 3. Phone call active guard: AudioManager.MODE_IN_CALL blocks reminder audio safely
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audioManager.mode = android.media.AudioManager.MODE_IN_CALL
        val callOutcome = CompanionAudioManager.playReminderAudioWithOutcome(
            context = context,
            settings = CompanionSettings(respectSilentMode = false),
            label = "ذكر",
            isPreview = false
        )
        assertFalse("Must never interrupt an active phone call", callOutcome.started)
        assertTrue(callOutcome.errorMessage.isNotBlank())
        audioManager.mode = android.media.AudioManager.MODE_NORMAL

        // 4. Boot / Timezone / Exact-Alarm permission broadcast receivers execute safely
        val bootReceiver = com.example.notifications.BootAndTimeReceiver()
        listOf(
            android.content.Intent.ACTION_BOOT_COMPLETED,
            android.content.Intent.ACTION_TIMEZONE_CHANGED,
            android.content.Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ).forEach { act ->
            bootReceiver.onReceive(context, android.content.Intent(act))
        }

        // 5. Notification Confirm Action receiver cancels notification cleanly
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val actionReceiver = com.example.notifications.CompanionActionReceiver()
        actionReceiver.onReceive(
            context,
            android.content.Intent(CompanionNotificationHelper.ACTION_CONFIRM_PRAYER).apply {
                putExtra("companion_notif_id", 5101)
                putExtra("companion_date_key", "2026-06-15")
                putExtra("companion_prayer_key", "dhuhr")
                putExtra("companion_prayer_time_millis", now)
                putExtra("companion_idempotency_key", "checkin_2026-06-15_dhuhr")
            }
        )
        assertEquals(0, shadowOf(nm).size())
        scheduler.cancelAllCompanionAlarms()
    }
}
