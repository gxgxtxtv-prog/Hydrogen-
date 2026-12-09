package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.HidayatApplication
import com.example.MainActivity
import com.example.R
import com.example.data.PrayerProgress
import com.example.domain.CompanionAlarmDeliveryPolicy
import com.example.domain.CompanionAlarmSchedulerPort
import com.example.domain.CompanionEventCoordinator
import com.example.domain.CompanionEventType
import com.example.domain.CompanionPrayer
import com.example.domain.LocationPrayerParams
import com.example.domain.PrayerCompanionEngine
import com.example.domain.ScheduledCompanionAlarm
import com.example.widget.HidayatWidgetUpdater
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object CompanionNotificationHelper {
    const val CHANNEL_CHECKIN = "hidayat_companion_checkin"
    const val CHANNEL_PREP = "hidayat_companion_prep"
    const val CHANNEL_DHIKR_AUDIO = "hidayat_dhikr_audio"

    const val ACTION_CONFIRM_PRAYER = "com.example.action.COMPANION_CONFIRM_PRAYER"
    const val ACTION_SNOOZE_10 = "com.example.action.COMPANION_SNOOZE_10"
    const val ACTION_SNOOZE_15 = "com.example.action.COMPANION_SNOOZE_15"
    const val ACTION_SKIP_PRAYER = "com.example.action.COMPANION_SKIP_PRAYER"
    const val ACTION_DISMISS_NOTIFICATION = "com.example.action.COMPANION_DISMISS_NOTIF"

    private const val EXTRA_NOTIF_ID = "companion_notif_id"
    private const val EXTRA_DATE_KEY = "companion_date_key"
    private const val EXTRA_PRAYER_KEY = "companion_prayer_key"
    private const val EXTRA_PRAYER_TIME_MILLIS = "companion_prayer_time_millis"
    private const val EXTRA_IDEMPOTENCY_KEY = "companion_idempotency_key"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val checkinChannel = NotificationChannel(
                CHANNEL_CHECKIN,
                "متابعة أداء الصلاة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "متابعة لطيفة بعد وقت الصلاة لتأكيد أو تأجيل التذكير"
                enableVibration(true)
            }
            val prepChannel = NotificationChannel(
                CHANNEL_PREP,
                "الاستعداد للصلاة القادمة",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير مسبق قبل دخول وقت الصلاة للتهيؤ والوضوء"
                enableVibration(true)
            }
            val dhikrChannel = NotificationChannel(
                CHANNEL_DHIKR_AUDIO,
                "الأذكار الدورية والتذكيرات الصوتية",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير الصلاة على النبي ﷺ وأذكار الصباح والمساء والتنبيهات الصوتية"
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(checkinChannel)
            nm.createNotificationChannel(prepChannel)
            nm.createNotificationChannel(dhikrChannel)
        }
    }

    fun notificationIdFor(
        type: CompanionEventType,
        prayerKey: String,
        adhkarCategoryId: Int
    ): Int {
        val ordinal = CompanionPrayer.fromKey(prayerKey)?.ordinal ?: 0
        return when (type) {
            CompanionEventType.POST_PRAYER_CHECKIN -> 5100 + ordinal
            CompanionEventType.NEXT_PRAYER_PREP -> 5200 + ordinal
            CompanionEventType.PRE_PRAYER_AUDIO -> 5300 + ordinal
            CompanionEventType.RECURRING_DHIKR -> 5400
            CompanionEventType.DAILY_ADHKAR -> 5500 + adhkarCategoryId
        }
    }

    fun showEventNotification(
        context: Context,
        type: CompanionEventType,
        idempotencyKey: String,
        dateKey: String,
        prayerKey: String,
        prayerTimeMillis: Long,
        adhkarCategoryId: Int,
        title: String,
        body: String,
        canSnooze: Boolean
    ) {
        if (!PrayerNotificationHelper.hasNotificationPermission(context)) return
        ensureChannels(context)

        val notifId = notificationIdFor(type, prayerKey, adhkarCategoryId)
        val channelId = when (type) {
            CompanionEventType.POST_PRAYER_CHECKIN -> CHANNEL_CHECKIN
            CompanionEventType.NEXT_PRAYER_PREP -> CHANNEL_PREP
            CompanionEventType.PRE_PRAYER_AUDIO,
            CompanionEventType.RECURRING_DHIKR,
            CompanionEventType.DAILY_ADHKAR -> CHANNEL_DHIKR_AUDIO
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            when (type) {
                CompanionEventType.NEXT_PRAYER_PREP -> putExtra("open_tab", "adhan")
                CompanionEventType.DAILY_ADHKAR -> putExtra("open_tab", "azkar")
                CompanionEventType.RECURRING_DHIKR,
                CompanionEventType.PRE_PRAYER_AUDIO -> putExtra("open_tab", "companion_center")
                CompanionEventType.POST_PRAYER_CHECKIN -> putExtra("open_tab", "home")
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (type == CompanionEventType.POST_PRAYER_CHECKIN) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        if (type == CompanionEventType.POST_PRAYER_CHECKIN && prayerKey.isNotBlank()) {
            builder.addAction(
                0,
                "نعم، صليت",
                buildActionPendingIntent(
                    context = context,
                    action = ACTION_CONFIRM_PRAYER,
                    requestCode = notifId * 10 + 1,
                    notifId = notifId,
                    dateKey = dateKey,
                    prayerKey = prayerKey,
                    prayerTimeMillis = prayerTimeMillis,
                    idempotencyKey = idempotencyKey
                )
            )
            if (canSnooze) {
                builder.addAction(
                    0,
                    "بعد ١٥ د",
                    buildActionPendingIntent(
                        context = context,
                        action = ACTION_SNOOZE_15,
                        requestCode = notifId * 10 + 2,
                        notifId = notifId,
                        dateKey = dateKey,
                        prayerKey = prayerKey,
                        prayerTimeMillis = prayerTimeMillis,
                        idempotencyKey = idempotencyKey
                    )
                )
            }
            builder.addAction(
                0,
                "تخطي",
                buildActionPendingIntent(
                    context = context,
                    action = ACTION_SKIP_PRAYER,
                    requestCode = notifId * 10 + 3,
                    notifId = notifId,
                    dateKey = dateKey,
                    prayerKey = prayerKey,
                    prayerTimeMillis = prayerTimeMillis,
                    idempotencyKey = idempotencyKey
                )
            )
        } else if (type == CompanionEventType.NEXT_PRAYER_PREP) {
            builder.addAction(
                0,
                "تجاهل",
                buildActionPendingIntent(
                    context = context,
                    action = ACTION_DISMISS_NOTIFICATION,
                    requestCode = notifId * 10 + 4,
                    notifId = notifId,
                    dateKey = dateKey,
                    prayerKey = prayerKey,
                    prayerTimeMillis = prayerTimeMillis,
                    idempotencyKey = idempotencyKey
                )
            )
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }

    private fun buildActionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        notifId: Int,
        dateKey: String,
        prayerKey: String,
        prayerTimeMillis: Long,
        idempotencyKey: String
    ): PendingIntent {
        val intent = Intent(context, CompanionActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_NOTIF_ID, notifId)
            putExtra(EXTRA_DATE_KEY, dateKey)
            putExtra(EXTRA_PRAYER_KEY, prayerKey)
            putExtra(EXTRA_PRAYER_TIME_MILLIS, prayerTimeMillis)
            putExtra(EXTRA_IDEMPOTENCY_KEY, idempotencyKey)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    suspend fun syncRoomPrayerProgress(
        app: HidayatApplication,
        dateKey: String,
        prayerKey: String,
        isDone: Boolean
    ) {
        val dao = app.database.hidayatDao()
        val existing = dao.getPrayerProgressForDate(dateKey).first() ?: PrayerProgress(date = dateKey)
        val updated = when (prayerKey) {
            "fajr" -> existing.copy(fajrDone = isDone)
            "dhuhr" -> existing.copy(dhuhrDone = isDone)
            "asr" -> existing.copy(asrDone = isDone)
            "maghrib" -> existing.copy(maghribDone = isDone)
            "isha" -> existing.copy(ishaDone = isDone)
            else -> return
        }
        dao.insertPrayerProgress(updated)
    }
}

data class CompanionSchedulingReport(
    val totalScheduled: Int,
    val exactScheduled: Int,
    val inexactScheduled: Int,
    val exactAllowedBySystem: Boolean,
    val usedSecurityFallback: Boolean,
    val errorMessage: String = ""
) {
    fun summaryModeLabel(): String = when {
        totalScheduled == 0 -> "لا توجد تنبيهات مجدولة حاليًا"
        usedSecurityFallback -> "وضع احتياطي (SecurityException -> Inexact)"
        exactAllowedBySystem && exactScheduled > 0 ->
            "دقيق للصلوات ($exactScheduled Exact) + مرن للأذكار ($inexactScheduled Inexact)"
        else ->
            "مرن موفر للطاقة ($inexactScheduled Inexact — صلاحية Exact غير مفعلة)"
    }
}

class AndroidCompanionAlarmScheduler(
    private val context: Context
) : CompanionAlarmSchedulerPort {

    companion object {
        const val ACTION_DAILY_COMPANION_REFRESH = "COMPANION_DAILY_REFRESH"
        const val COMPANION_DAILY_REFRESH_CODE = 799

        // Complete reserved range for Companion notifications (strictly disjoint from Adhan 101..405 & 900)
        private val ALL_COMPANION_REQUEST_CODES: List<Int> =
            (501..515).toList() +
                (546..560).toList() +
                (601..605).toList() +
                (651..660).toList() +
                (701..712).toList() +
                (721..726).toList() +
                listOf(COMPANION_DAILY_REFRESH_CODE)
    }

    override fun canScheduleExactAlarms(): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleAlarms(alarms: List<ScheduledCompanionAlarm>, nowMillis: Long) {
        scheduleAlarmsDetailed(alarms, nowMillis, scheduleDailyRefresh = false)
    }

    fun scheduleAlarmsDetailed(
        alarms: List<ScheduledCompanionAlarm>,
        nowMillis: Long,
        scheduleDailyRefresh: Boolean = true
    ): CompanionSchedulingReport {
        cancelAllCompanionAlarms()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactAllowed = canScheduleExactAlarms()
        var exactCount = 0
        var inexactCount = 0
        var securityFallback = false
        var lastErr = ""

        val futureAlarms = alarms.filter { it.triggerAtMillis > nowMillis }
        futureAlarms.forEach { alarm ->
            val intent = Intent(context, CompanionReminderReceiver::class.java).apply {
                putExtra("event_type", alarm.type.name)
                putExtra("idempotency_key", alarm.idempotencyKey)
                putExtra("scheduled_at", alarm.triggerAtMillis)
                putExtra("date_key", alarm.dateKey)
                putExtra("prayer_key", alarm.prayerKey)
                putExtra("prayer_name", alarm.prayerNameAr)
                putExtra("prayer_time_fmt", alarm.prayerTimeFormatted)
                putExtra("prayer_time_millis", alarm.prayerTimeMillis)
                putExtra("adhkar_category_id", alarm.adhkarCategoryId)
                putExtra("dhikr_phrase_id", alarm.dhikrPhraseId)
                putExtra("title_ar", alarm.titleAr)
                putExtra("message_ar", alarm.messageAr)
                putExtra("should_play_audio", alarm.shouldPlayAudio)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                alarm.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val wantsExact = alarm.deliveryPolicy == CompanionAlarmDeliveryPolicy.EXACT_PRAYER_WINDOW
            if (wantsExact && exactAllowed) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.triggerAtMillis, pending)
                    exactCount++
                    return@forEach
                } catch (se: SecurityException) {
                    securityFallback = true
                    lastErr = "تم استخدام الجدولة المرنة بسبب قيود النظام: ${se.message ?: "SecurityException"}"
                } catch (t: Throwable) {
                    lastErr = t.message ?: "خطأ في جدولة المنبه الدقيق"
                }
            }
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.triggerAtMillis, pending)
                inexactCount++
            } catch (t: Throwable) {
                lastErr = t.message ?: "تعذر جدولة التنبيه المرن"
            }
        }

        if (scheduleDailyRefresh) {
            val refreshCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 7)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val refreshIntent = Intent(context, CompanionReminderReceiver::class.java).apply {
                putExtra("event_type", ACTION_DAILY_COMPANION_REFRESH)
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                COMPANION_DAILY_REFRESH_CODE,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, refreshCal.timeInMillis, refreshPending)
            }
        }

        return CompanionSchedulingReport(
            totalScheduled = exactCount + inexactCount,
            exactScheduled = exactCount,
            inexactScheduled = inexactCount,
            exactAllowedBySystem = exactAllowed,
            usedSecurityFallback = securityFallback,
            errorMessage = lastErr
        )
    }

    override fun cancelAllCompanionAlarms() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ALL_COMPANION_REQUEST_CODES.forEach { code ->
            val intent = Intent(context, CompanionReminderReceiver::class.java)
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
    }
}

object CompanionSchedulerCoordinator {
    private val rescheduleMutex = Mutex()
    @Volatile
    private var lastAppliedSignature: String? = null

    suspend fun rescheduleFromPreferences(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        force: Boolean = false
    ) {
        rescheduleMutex.withLock {
            val app = context.applicationContext as? HidayatApplication ?: return@withLock
            val prefs = app.preferences
            val settings = prefs.companionSettings.first()
            val scheduler = AndroidCompanionAlarmScheduler(context)
            val exactAllowed = scheduler.canScheduleExactAlarms()
            val appIdentity = System.identityHashCode(app)
            val dayKey = com.example.domain.CompanionScheduleHelper.formatDateKey(nowMillis)

            if (!settings.companionMasterEnabled) {
                val disabledSig = "$appIdentity|$dayKey|disabled"
                if (!force && lastAppliedSignature == disabledSig) return@withLock
                scheduler.cancelAllCompanionAlarms()
                lastAppliedSignature = disabledSig
                prefs.updateCompanionRuntimeState {
                    CompanionEventCoordinator.recordSchedulingTelemetry(
                        state = it,
                        mode = "رفيق الذكر متوقف (تم إلغاء التنبيهات)",
                        nowMillis = nowMillis,
                        errorMessage = ""
                    )
                }
                return@withLock
            }

        val runtimeState = prefs.companionRuntimeState.first()
        val params = LocationPrayerParams(
            lat = prefs.cityLat.first(),
            lon = prefs.cityLon.first(),
            tzOffsetHours = prefs.cityTz.first(),
            calcMethod = prefs.calcMethod.first(),
            asrMadhab = prefs.asrMadhab.first(),
            offsets = prefs.prayerOffsets.first()
        )
        val signature = buildString {
            append(appIdentity).append('|')
            append(dayKey).append('|')
            append(exactAllowed).append('|')
            append(settings.hashCode()).append('|')
            append(params.hashCode()).append('|')
            append(runtimeState.historyByRecordKey.hashCode()).append('|')
            append(runtimeState.firedIdempotencyKeys.size)
        }
            if (!force && lastAppliedSignature == signature) return@withLock

            CompanionNotificationHelper.ensureChannels(context)
            val alarms = CompanionEventCoordinator.collectAllScheduledAlarms(
                nowMillis = nowMillis,
                settings = settings,
                params = params,
                runtimeState = runtimeState
            )
            val report = scheduler.scheduleAlarmsDetailed(alarms, nowMillis, scheduleDailyRefresh = true)
            lastAppliedSignature = signature
            prefs.updateCompanionRuntimeState {
                CompanionEventCoordinator.recordSchedulingTelemetry(
                    state = it,
                    mode = report.summaryModeLabel(),
                    nowMillis = nowMillis,
                    errorMessage = report.errorMessage
                )
            }
        }
    }
}

class CompanionReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val typeName = intent.getStringExtra("event_type") ?: return
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = try {
            powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hidayat:companion_wake")?.apply {
                acquire(15_000L)
            }
        } catch (_: Exception) {
            null
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val nowMillis = System.currentTimeMillis()
                if (typeName == AndroidCompanionAlarmScheduler.ACTION_DAILY_COMPANION_REFRESH) {
                    val app = context.applicationContext as? HidayatApplication
                    app?.preferences?.updateCompanionRuntimeState {
                        CompanionEventCoordinator.recordExecutionTelemetry(
                            state = it,
                            eventType = "DAILY_REFRESH",
                            titleAr = "التحديث اليومي لجدول التذكيرات",
                            nowMillis = nowMillis,
                            outcomeAr = "تم تحديث جدول اليوم بنجاح ✓"
                        )
                    }
                    CompanionSchedulerCoordinator.rescheduleFromPreferences(context, nowMillis, force = true)
                    return@launch
                }

                val eventType = runCatching { CompanionEventType.valueOf(typeName) }.getOrNull() ?: return@launch
                val idempotencyKey = intent.getStringExtra("idempotency_key") ?: return@launch
                val scheduledAt = intent.getLongExtra("scheduled_at", 0L)
                val dateKey = intent.getStringExtra("date_key") ?: ""
                val prayerKey = intent.getStringExtra("prayer_key") ?: ""
                val prayerTimeMillis = intent.getLongExtra("prayer_time_millis", 0L)
                val adhkarCategoryId = intent.getIntExtra("adhkar_category_id", 1)
                val dhikrPhraseId = intent.getStringExtra("dhikr_phrase_id") ?: ""
                val titleAr = intent.getStringExtra("title_ar") ?: "هداية"
                val messageAr = intent.getStringExtra("message_ar") ?: ""
                val shouldPlayAudio = intent.getBooleanExtra("should_play_audio", false)

                val app = context.applicationContext as? HidayatApplication ?: return@launch
                val prefs = app.preferences
                val settings = prefs.companionSettings.first()
                val runtime = prefs.companionRuntimeState.first()

                val decision = CompanionEventCoordinator.evaluateAlarmFireDecision(
                    alarmType = eventType,
                    idempotencyKey = idempotencyKey,
                    scheduledTriggerAtMillis = scheduledAt,
                    nowMillis = nowMillis,
                    dateKey = dateKey,
                    prayerKey = prayerKey,
                    settings = settings,
                    runtimeState = runtime
                )
                if (decision.allowed) {
                    val canSnooze = if (eventType == CompanionEventType.POST_PRAYER_CHECKIN) {
                        CompanionPrayer.fromKey(prayerKey)?.let { p ->
                            PrayerCompanionEngine.canDeferPrayer(runtime, dateKey, p, settings)
                        } ?: false
                    } else false

                    val hasNotifPerm = PrayerNotificationHelper.hasNotificationPermission(context)
                    CompanionNotificationHelper.showEventNotification(
                        context = context,
                        type = eventType,
                        idempotencyKey = idempotencyKey,
                        dateKey = dateKey,
                        prayerKey = prayerKey,
                        prayerTimeMillis = prayerTimeMillis,
                        adhkarCategoryId = adhkarCategoryId,
                        title = titleAr,
                        body = messageAr,
                        canSnooze = canSnooze
                    )

                    var audioNote = ""
                    var audioErr = ""
                    var audioPlayed = false
                    if (shouldPlayAudio) {
                        val outcome = CompanionAudioManager.playReminderAudioWithOutcome(
                            context = context,
                            settings = settings,
                            prayerKey = prayerKey,
                            label = titleAr,
                            isPreview = false,
                            eventType = eventType,
                            phraseId = dhikrPhraseId.ifBlank { settings.selectedDhikrPhraseId },
                            adhkarCategoryId = adhkarCategoryId
                        )
                        audioPlayed = outcome.started
                        audioNote = outcome.statusMessage
                        audioErr = outcome.errorMessage
                    }

                    val outcomeSummary = buildString {
                        append(if (hasNotifPerm) "تم عرض الإشعار ✓" else "صلاحية الإشعارات مرفوضة ✗")
                        if (shouldPlayAudio && audioNote.isNotBlank()) {
                            append(" • ")
                            append(audioNote)
                        }
                    }

                    prefs.updateCompanionRuntimeState { cur ->
                        val marked = CompanionEventCoordinator.markFired(cur, idempotencyKey)
                        val withExec = CompanionEventCoordinator.recordExecutionTelemetry(
                            state = marked,
                            eventType = eventType.name,
                            titleAr = titleAr,
                            nowMillis = nowMillis,
                            outcomeAr = outcomeSummary
                        )
                        if (shouldPlayAudio) {
                            CompanionEventCoordinator.recordAudioTelemetry(
                                state = withExec,
                                nowMillis = nowMillis,
                                errorMessage = audioErr,
                                playedSuccessfully = audioPlayed
                            )
                        } else {
                            withExec
                        }
                    }
                } else {
                    prefs.updateCompanionRuntimeState { cur ->
                        CompanionEventCoordinator.recordExecutionTelemetry(
                            state = cur,
                            eventType = eventType.name,
                            titleAr = titleAr,
                            nowMillis = nowMillis,
                            outcomeAr = decision.reasonAr
                        )
                    }
                }
                CompanionSchedulerCoordinator.rescheduleFromPreferences(context, nowMillis, force = true)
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

class CompanionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra("companion_notif_id", -1)
        if (notifId > 0) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }

        val dateKey = intent.getStringExtra("companion_date_key") ?: ""
        val prayerKey = intent.getStringExtra("companion_prayer_key") ?: ""
        val prayerTimeMillis = intent.getLongExtra("companion_prayer_time_millis", 0L)
        val idempotencyKey = intent.getStringExtra("companion_idempotency_key") ?: ""

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? HidayatApplication ?: return@launch
                val prefs = app.preferences
                val nowMillis = System.currentTimeMillis()
                val settings = prefs.companionSettings.first()
                val prayer = CompanionPrayer.fromKey(prayerKey)

                when (action) {
                    CompanionNotificationHelper.ACTION_CONFIRM_PRAYER -> if (prayer != null && dateKey.isNotBlank()) {
                        prefs.updateCompanionRuntimeState { state ->
                            val confirmed = PrayerCompanionEngine.confirmPrayer(
                                state = state,
                                dateKey = dateKey,
                                prayer = prayer,
                                prayerTimeMillis = prayerTimeMillis,
                                nowMillis = nowMillis,
                                dismissBannerKey = idempotencyKey
                            )
                            CompanionEventCoordinator.recordExecutionTelemetry(
                                state = confirmed,
                                eventType = "NOTIFICATION_ACTION_CONFIRM",
                                titleAr = "تأكيد صلاة ${prayer.nameAr} من الإشعار",
                                nowMillis = nowMillis,
                                outcomeAr = "تم تسجيل «نعم، صليت» ومزامنة السجل اليومي ✓"
                            )
                        }
                        CompanionNotificationHelper.syncRoomPrayerProgress(app, dateKey, prayer.key, true)
                    }
                    CompanionNotificationHelper.ACTION_SNOOZE_10,
                    CompanionNotificationHelper.ACTION_SNOOZE_15 -> if (prayer != null && dateKey.isNotBlank()) {
                        val snoozeMins = if (action == CompanionNotificationHelper.ACTION_SNOOZE_10) 10 else 15
                        prefs.updateCompanionRuntimeState { state ->
                            val deferred = PrayerCompanionEngine.deferPrayer(
                                state = state,
                                dateKey = dateKey,
                                prayer = prayer,
                                prayerTimeMillis = prayerTimeMillis,
                                snoozeMinutes = snoozeMins,
                                nowMillis = nowMillis,
                                settings = settings,
                                dismissBannerKey = idempotencyKey
                            )
                            CompanionEventCoordinator.recordExecutionTelemetry(
                                state = deferred,
                                eventType = "NOTIFICATION_ACTION_SNOOZE",
                                titleAr = "تأجيل متابعة ${prayer.nameAr}",
                                nowMillis = nowMillis,
                                outcomeAr = "تم تأجيل التذكير $snoozeMins دقيقة ✓"
                            )
                        }
                    }
                    CompanionNotificationHelper.ACTION_SKIP_PRAYER -> if (prayer != null && dateKey.isNotBlank()) {
                        prefs.updateCompanionRuntimeState { state ->
                            val skipped = PrayerCompanionEngine.skipPrayer(
                                state = state,
                                dateKey = dateKey,
                                prayer = prayer,
                                prayerTimeMillis = prayerTimeMillis,
                                nowMillis = nowMillis,
                                dismissBannerKey = idempotencyKey
                            )
                            CompanionEventCoordinator.recordExecutionTelemetry(
                                state = skipped,
                                eventType = "NOTIFICATION_ACTION_SKIP",
                                titleAr = "تخطي متابعة ${prayer.nameAr}",
                                nowMillis = nowMillis,
                                outcomeAr = "تم التخطي بناءً على اختيار المستخدم"
                            )
                        }
                    }
                    CompanionNotificationHelper.ACTION_DISMISS_NOTIFICATION -> if (idempotencyKey.isNotBlank()) {
                        prefs.updateCompanionRuntimeState { state ->
                            CompanionEventCoordinator.dismissBanner(state, idempotencyKey)
                        }
                    }
                }

                CompanionSchedulerCoordinator.rescheduleFromPreferences(context, nowMillis, force = true)
                HidayatWidgetUpdater.updateAllWidgets(context)
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
