package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.HidayatApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.PreAdhanAudioManager
import com.example.domain.PrayerAlertMode
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerOffsets
import com.example.service.AdhanAudioService
import com.example.ui.AdhanAlertLauncher
import com.example.widget.HidayatWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AdhanScheduleConfig(
    val lat: Double,
    val lon: Double,
    val tz: Double,
    val method: Int,
    val asrMadhab: Int = 0,
    val offsets: PrayerOffsets = PrayerOffsets(),
    val preAdhanEnabled: Boolean = true,
    val preAdhanMinutes: Int = 10,
    val perPrayerModes: Map<String, Int> = emptyMap(),
    val muezzinId: String = "alafasy",
    val perPrayerMuezzins: Map<String, String> = emptyMap(),
    val overlayPopupEnabled: Boolean = true
)

object PrayerNotificationHelper {
    const val CHANNEL_ID = "hidayat_prayers"
    const val PRE_ADHAN_CHANNEL_ID = "hidayat_pre_adhan"
    const val ADHAN_CHANNEL_ID = "hidayat_adhan_live"
    private const val CHANNEL_NAME = "تنبيهات الصلاة والأوقات"
    private const val PRE_ADHAN_CHANNEL_NAME = "تنبيه اقتراب الصلاة (ما قبل الأذان)"
    private const val ADHAN_CHANNEL_NAME = "الأذان المباشر"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات دخول وقت الصلاة والشروق والصلاة الصامتة"
                enableVibration(true)
            }
            manager.createNotificationChannel(alertChannel)

            val preSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val preChannel = NotificationChannel(
                PRE_ADHAN_CHANNEL_ID,
                PRE_ADHAN_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيه مسبق قبل دخول وقت الصلاة بالمدة التي تحددها"
                setSound(preSound, null)
                enableVibration(true)
            }
            manager.createNotificationChannel(preChannel)

            val adhanChannel = NotificationChannel(
                ADHAN_CHANNEL_ID,
                ADHAN_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تشغيل صوت الأذان وإشعار دعاء ما بعد الأذان"
                setSound(null, null)
                enableVibration(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(adhanChannel)
        }
    }

    fun ensureChannel(context: Context) = ensureChannels(context)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
        return nm.canUseFullScreenIntent()
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun showPrayerNotification(
        context: Context,
        prayerName: String,
        timeText: String,
        notificationId: Int,
        isPreReminder: Boolean = false,
        prayerKey: String = "",
        withFullScreenOverlay: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_adhan", true)
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isPreReminder) PRE_ADHAN_CHANNEL_ID else CHANNEL_ID
        val title = if (isPreReminder) {
            PreAdhanAudioManager.displayAnnouncementForPrayer(prayerKey, prayerName)
        } else {
            "حان الآن وقت $prayerName"
        }
        val body = if (isPreReminder) {
            timeText
        } else {
            "الوقت: $timeText • حيّ على الصلاة، حيّ على الفلاح"
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)

        if (withFullScreenOverlay) {
            val fsIntent = AdhanAlertLauncher.buildIntent(
                context = context,
                prayerName = prayerName,
                prayerTime = timeText,
                muezzinName = title,
                isPreReminder = isPreReminder
            )
            val fsPending = PendingIntent.getActivity(
                context,
                notificationId + 1000,
                fsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fsPending, true)
        }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    fun showTestNotification(context: Context) {
        showPrayerNotification(context, "الظهر (تنبيه تجريبي)", "تنبيهات الأذان التلقائية مفعلة بنجاح", 999)
    }

    fun showTestPreAdhanNotification(
        context: Context,
        prayerKey: String,
        prayerName: String,
        prayerTime: String,
        preMinutes: Int
    ) {
        showPrayerNotification(
            context = context,
            prayerName = prayerName,
            timeText = "تبقى $preMinutes دقيقة على أذان $prayerName ($prayerTime) — استعد وتوضأ",
            notificationId = 998,
            isPreReminder = true,
            prayerKey = prayerKey,
            withFullScreenOverlay = true
        )
    }
}

object PrayerAlarmScheduler {
    private val todayPrayerCodes = mapOf(
        "fajr" to 101,
        "dhuhr" to 102,
        "asr" to 103,
        "maghrib" to 104,
        "isha" to 105,
        "sunrise" to 106
    )

    private val todayPreCodes = mapOf(
        "fajr" to 201,
        "dhuhr" to 202,
        "asr" to 203,
        "maghrib" to 204,
        "isha" to 205
    )

    private val tomorrowPrayerCodes = mapOf(
        "fajr" to 301,
        "dhuhr" to 302,
        "asr" to 303,
        "maghrib" to 304,
        "isha" to 305,
        "sunrise" to 306
    )

    private val tomorrowPreCodes = mapOf(
        "fajr" to 401,
        "dhuhr" to 402,
        "asr" to 403,
        "maghrib" to 404,
        "isha" to 405
    )

    private const val DAILY_REFRESH_CODE = 900
    private val rescheduleMutex = Mutex()
    @Volatile
    private var lastAppliedSignature: String? = null

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleForToday(
        context: Context,
        lat: Double,
        lon: Double,
        tz: Double,
        method: Int
    ) {
        scheduleAll(
            context = context,
            config = AdhanScheduleConfig(lat = lat, lon = lon, tz = tz, method = method)
        )
    }

    fun scheduleAll(context: Context, config: AdhanScheduleConfig) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nowMillis = System.currentTimeMillis()
        val useExact = canScheduleExact(context)

        scheduleForDayOffset(context, alarmManager, config, dayOffset = 0, nowMillis = nowMillis, useExact = useExact, prayerCodes = todayPrayerCodes, preCodes = todayPreCodes)
        scheduleForDayOffset(context, alarmManager, config, dayOffset = 1, nowMillis = nowMillis, useExact = useExact, prayerCodes = tomorrowPrayerCodes, preCodes = tomorrowPreCodes)

        // Daily midnight safety refresh (00:05)
        val refreshCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val refreshIntent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("event_type", "daily_refresh")
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            DAILY_REFRESH_CODE,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrCompat(context, alarmManager, refreshCal.timeInMillis, refreshPending, useExact, isAlarmClock = false)
    }

    private fun scheduleForDayOffset(
        context: Context,
        alarmManager: AlarmManager,
        config: AdhanScheduleConfig,
        dayOffset: Int,
        nowMillis: Long,
        useExact: Boolean,
        prayerCodes: Map<String, Int>,
        preCodes: Map<String, Int>
    ) {
        val dayCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val schedule = PrayerCalculator.calculate(
            year = dayCal.get(Calendar.YEAR),
            month = dayCal.get(Calendar.MONTH) + 1,
            day = dayCal.get(Calendar.DAY_OF_MONTH),
            lat = config.lat,
            lon = config.lon,
            tzOffsetHours = config.tz,
            method = config.method,
            asrMadhab = config.asrMadhab,
            offsets = config.offsets
        )

        val items = listOf(
            Triple("fajr", "الفجر", schedule.fajrMinutes),
            Triple("sunrise", "الشروق", schedule.sunriseMinutes),
            Triple("dhuhr", "الظهر", schedule.dhuhrMinutes),
            Triple("asr", "العصر", schedule.asrMinutes),
            Triple("maghrib", "المغرب", schedule.maghribMinutes),
            Triple("isha", "العشاء", schedule.ishaMinutes)
        )

        items.forEach { (key, name, mins) ->
            val modeCode = config.perPrayerModes[key]
                ?: if (key == "sunrise") PrayerAlertMode.SILENT.code else PrayerAlertMode.FULL_ADHAN.code
            val effectiveMuezzin = config.perPrayerMuezzins[key]?.takeIf { it.isNotBlank() } ?: config.muezzinId
            val mainCode = prayerCodes[key] ?: return@forEach
            val targetCal = buildTargetCalendarForDay(dayCal, mins)

            if (modeCode == PrayerAlertMode.OFF.code || targetCal.timeInMillis <= nowMillis) {
                if (modeCode == PrayerAlertMode.OFF.code) {
                    cancelCode(context, alarmManager, mainCode)
                }
            } else {
                val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
                    putExtra("event_type", "adhan")
                    putExtra("prayer_key", key)
                    putExtra("prayer_name", name)
                    putExtra("prayer_time", schedule.formatTime(mins))
                    putExtra("alert_mode", modeCode)
                    putExtra("muezzin_id", effectiveMuezzin)
                    putExtra("notification_id", mainCode)
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    mainCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val useAlarmClock = modeCode == PrayerAlertMode.FULL_ADHAN.code || modeCode == PrayerAlertMode.SHORT_TAKBIR.code
                scheduleExactOrCompat(context, alarmManager, targetCal.timeInMillis, pending, useExact, isAlarmClock = useAlarmClock)
            }

            // Pre-Adhan reminder for the 5 obligatory prayers — ALSO uses setAlarmClock for zero Doze delay!
            val preCode = preCodes[key]
            if (preCode != null) {
                val preCal = buildTargetCalendarForDay(dayCal, mins - config.preAdhanMinutes)
                if (!config.preAdhanEnabled || config.preAdhanMinutes <= 0 || modeCode == PrayerAlertMode.OFF.code) {
                    cancelCode(context, alarmManager, preCode)
                } else if (preCal.timeInMillis > nowMillis) {
                    val preIntent = Intent(context, PrayerReminderReceiver::class.java).apply {
                        putExtra("event_type", "pre_adhan")
                        putExtra("prayer_key", key)
                        putExtra("prayer_name", name)
                        putExtra("prayer_time", schedule.formatTime(mins))
                        putExtra("pre_minutes", config.preAdhanMinutes)
                        putExtra("notification_id", preCode)
                    }
                    val prePending = PendingIntent.getBroadcast(
                        context,
                        preCode,
                        preIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleExactOrCompat(context, alarmManager, preCal.timeInMillis, prePending, useExact, isAlarmClock = true)
                }
            }
        }
    }

    private fun buildTargetCalendarForDay(baseDay: Calendar, minuteOfDay: Int): Calendar {
        return (baseDay.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, minuteOfDay)
        }
    }

    private fun scheduleExactOrCompat(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pending: PendingIntent,
        useExact: Boolean,
        isAlarmClock: Boolean
    ) {
        if (useExact) {
            try {
                if (isAlarmClock) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        50,
                        Intent(context, MainActivity::class.java).apply { putExtra("open_adhan", true) },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pending)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
                return
            } catch (_: SecurityException) {
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
    }

    private fun cancelCode(context: Context, alarmManager: AlarmManager, code: Int) {
        val intent = Intent(context, PrayerReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun cancelAll(context: Context) {
        lastAppliedSignature = null
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val allCodes = todayPrayerCodes.values +
            todayPreCodes.values +
            tomorrowPrayerCodes.values +
            tomorrowPreCodes.values +
            listOf(DAILY_REFRESH_CODE)
        allCodes.forEach { code ->
            cancelCode(context, alarmManager, code)
        }
    }

    suspend fun rescheduleFromPreferences(
        context: Context,
        force: Boolean = false
    ) {
        rescheduleMutex.withLock {
            val app = context.applicationContext as? HidayatApplication ?: return@withLock
            val prefs = app.preferences
            val enabled = prefs.notificationsEnabled.first()
            val exactAllowed = canScheduleExact(context)
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val appIdentity = System.identityHashCode(app)

            if (!enabled) {
                val disabledSig = "$appIdentity|$dayKey|off"
                if (force || lastAppliedSignature != disabledSig) {
                    cancelAll(context)
                    lastAppliedSignature = disabledSig
                }
                CompanionSchedulerCoordinator.rescheduleFromPreferences(context, force = force)
                return@withLock
            }

        val config = AdhanScheduleConfig(
            lat = prefs.cityLat.first(),
            lon = prefs.cityLon.first(),
            tz = prefs.cityTz.first(),
            method = prefs.calcMethod.first(),
            asrMadhab = prefs.asrMadhab.first(),
            offsets = prefs.prayerOffsets.first(),
            preAdhanEnabled = prefs.preAdhanEnabled.first(),
            preAdhanMinutes = prefs.preAdhanMinutes.first(),
            perPrayerModes = prefs.prayerAlertModes.first(),
            muezzinId = prefs.muezzinId.first(),
            perPrayerMuezzins = prefs.perPrayerMuezzins.first(),
            overlayPopupEnabled = prefs.adhanOverlayEnabled.first()
        )
        val signature = "$appIdentity|$dayKey|$exactAllowed|$config"
        if (force || lastAppliedSignature != signature) {
            PrayerNotificationHelper.ensureChannels(context)
            scheduleAll(context = context, config = config)
            lastAppliedSignature = signature
            HidayatWidgetUpdater.updateAllWidgets(context)
        }
            CompanionSchedulerCoordinator.rescheduleFromPreferences(context, force = force)
        }
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val eventType = intent.getStringExtra("event_type") ?: "adhan"
        val prayerKey = intent.getStringExtra("prayer_key") ?: "dhuhr"
        val name = intent.getStringExtra("prayer_name") ?: "الصلاة"
        val time = intent.getStringExtra("prayer_time") ?: ""
        val id = intent.getIntExtra("notification_id", 101)
        val alertMode = intent.getIntExtra("alert_mode", PrayerAlertMode.FULL_ADHAN.code)
        val preMinutes = intent.getIntExtra("pre_minutes", 10)
        val fallbackMuezzin = intent.getStringExtra("muezzin_id") ?: "alafasy"

        val app = context.applicationContext as? HidayatApplication
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = try {
            powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hidayat:adhan_wake")?.apply {
                acquire(15_000L)
            }
        } catch (_: Exception) {
            null
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app?.preferences
                val overlayEnabled = prefs?.adhanOverlayEnabled?.first() ?: true
                val volume = prefs?.adhanVolume?.first() ?: 0.90f
                val respectSilent = prefs?.respectSilentMode?.first() ?: true

                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val callActive = CompanionAudioManager.isCallOrVoiceActive(audioManager)
                val silentBlocked = respectSilent &&
                    (audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL) != AudioManager.RINGER_MODE_NORMAL

                when (eventType) {
                    "daily_refresh" -> Unit
                    "pre_adhan" -> {
                        if (callActive || silentBlocked) {
                            PrayerNotificationHelper.showPrayerNotification(
                                context = context,
                                prayerName = name,
                                timeText = "تبقى $preMinutes دقيقة على أذان $name ($time) — استعد وتوضأ",
                                notificationId = id,
                                isPreReminder = true,
                                prayerKey = prayerKey,
                                withFullScreenOverlay = false
                            )
                        } else {
                            AdhanAudioService.startPreAdhanReminder(
                                context = context,
                                prayerKey = prayerKey,
                                prayerName = name,
                                prayerTime = time,
                                preMinutes = preMinutes,
                                volume = volume,
                                respectSilentMode = respectSilent,
                                isPreview = false,
                                showOverlay = overlayEnabled
                            )
                        }
                    }
                    else -> {
                        val perPrayerMap = prefs?.perPrayerMuezzins?.first().orEmpty()
                        val effectiveMuezzin = perPrayerMap[prayerKey]?.takeIf { it.isNotBlank() }
                            ?: prefs?.muezzinId?.first()
                            ?: fallbackMuezzin
                        val playDuaAfterAdhan = prefs?.adhanDuaEnabled?.first() ?: false

                        if (alertMode == PrayerAlertMode.FULL_ADHAN.code || alertMode == PrayerAlertMode.SHORT_TAKBIR.code) {
                            if (callActive || silentBlocked) {
                                val reason = if (callActive) "مكالمة نشطة" else "الوضع الصامت مفعّل"
                                PrayerNotificationHelper.showPrayerNotification(
                                    context = context,
                                    prayerName = name,
                                    timeText = "$time • $reason",
                                    notificationId = id,
                                    prayerKey = prayerKey,
                                    withFullScreenOverlay = false
                                )
                            } else {
                                AdhanAudioService.startAdhan(
                                    context = context,
                                    prayerName = name,
                                    prayerTime = time,
                                    muezzinId = effectiveMuezzin,
                                    alertMode = alertMode,
                                    volume = volume,
                                    respectSilentMode = respectSilent,
                                    isPreview = false,
                                    playDuaAfterAdhan = playDuaAfterAdhan,
                                    showOverlay = overlayEnabled,
                                    prayerKey = prayerKey
                                )
                            }
                        } else if (alertMode == PrayerAlertMode.SILENT.code) {
                            PrayerNotificationHelper.showPrayerNotification(
                                context = context,
                                prayerName = name,
                                timeText = time,
                                notificationId = id,
                                prayerKey = prayerKey,
                                withFullScreenOverlay = overlayEnabled && !callActive
                            )
                        }
                    }
                }

                PrayerAlarmScheduler.rescheduleFromPreferences(context, force = true)
            } finally {
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {
                }
                pendingResult?.finish()
            }
        }
    }
}

class BootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    PrayerAlarmScheduler.rescheduleFromPreferences(context, force = true)
                    HidayatWidgetUpdater.updateAllWidgets(context)
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }
}
