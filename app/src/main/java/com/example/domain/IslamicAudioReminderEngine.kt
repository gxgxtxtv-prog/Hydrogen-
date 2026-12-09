package com.example.domain

import java.util.Calendar
import java.util.TimeZone

object IslamicAudioReminderEngine {
    const val BASE_PRE_PRAYER_CODE = 501       // 501..515
    const val BASE_RECURRING_DHIKR_CODE = 701  // 701..712
    const val BASE_DAILY_ADHKAR_CODE = 721     // 721..726

    fun buildScheduledAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        params: LocationPrayerParams,
        runtimeState: CompanionRuntimeState = CompanionRuntimeState(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled) return emptyList()

        val result = mutableListOf<ScheduledCompanionAlarm>()
        result += buildPrePrayerAudioAlarms(nowMillis, settings, params, runtimeState, timeZone)
        result += buildRecurringDhikrAlarms(nowMillis, settings, runtimeState, timeZone)
        result += buildDailyAdhkarAlarms(nowMillis, settings, runtimeState, timeZone)
        return result.sortedBy { it.triggerAtMillis }
    }

    fun buildPrePrayerAudioAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        params: LocationPrayerParams,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled || !settings.prePrayerAudioEnabled) return emptyList()

        val todayKey = CompanionScheduleHelper.formatDateKey(nowMillis, timeZone)
        val occurrences = CompanionScheduleHelper.calculateObligatoryOccurrences(
            nowMillis = nowMillis,
            params = params,
            dayOffsets = 0..1,
            timeZone = timeZone
        )
        val fired = runtimeState.firedIdempotencyKeys.toSet()

        return occurrences.mapNotNull { occ ->
            val enabledForPrayer = settings.prePrayerPerPrayer[occ.prayer.key] ?: true
            if (!enabledForPrayer) return@mapNotNull null

            val triggerAt = occ.prayerTimeMillis - settings.prePrayerLeadMinutes * CompanionScheduleHelper.ONE_MINUTE_MILLIS
            if (triggerAt <= nowMillis || settings.isPaused(triggerAt)) return@mapNotNull null

            val (mod, _) = CompanionScheduleHelper.minuteOfDayAndWeekday(triggerAt, timeZone)
            val idKey = "pre_audio_${occ.dateKey}_${occ.prayer.key}"
            if (idKey in fired) return@mapNotNull null

            val dayBucket = if (occ.dateKey == todayKey) 0 else 1
            val requestCode = BASE_PRE_PRAYER_CODE + (dayBucket * 5) + occ.prayer.ordinal

            val playAudio = settings.dhikrAudioChoice != DhikrAudioChoice.SILENT_BANNER &&
                !settings.isInQuietHours(mod)

            ScheduledCompanionAlarm(
                requestCode = requestCode,
                triggerAtMillis = triggerAt,
                type = CompanionEventType.PRE_PRAYER_AUDIO,
                idempotencyKey = idKey,
                dateKey = occ.dateKey,
                prayerKey = occ.prayer.key,
                prayerNameAr = occ.prayer.nameAr,
                prayerTimeFormatted = occ.timeFormatted,
                prayerTimeMillis = occ.prayerTimeMillis,
                titleAr = "اقترب موعد صلاة ${occ.prayer.nameAr}، استعد للصلاة",
                messageAr = "تبقى ${settings.prePrayerLeadMinutes} دقيقة على أذان ${occ.prayer.nameAr} (${occ.timeFormatted})",
                shouldPlayAudio = playAudio
            )
        }
    }

    fun buildRecurringDhikrAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault(),
        maxSlots: Int = 12
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled || !settings.dhikrEnabled) return emptyList()

        val intervalMillis = settings.dhikrIntervalMinutes.coerceIn(15, 360) * CompanionScheduleHelper.ONE_MINUTE_MILLIS
        val phrase = CompanionDhikrCatalog.findPhrase(settings.selectedDhikrPhraseId)
        val fired = runtimeState.firedIdempotencyKeys.toSet()

        // Align first candidate cleanly to interval grid relative to start of day so scheduling is deterministic
        val startOfToday = CompanionScheduleHelper.buildCalendarAtStartOfDay(nowMillis, 0, timeZone).timeInMillis
        val elapsedSinceMidnight = (nowMillis - startOfToday).coerceAtLeast(0L)
        val firstStepIndex = (elapsedSinceMidnight / intervalMillis) + 1L
        var candidateMillis = startOfToday + firstStepIndex * intervalMillis
        val horizonMillis = nowMillis + 24L * 60L * 60_000L

        val alarms = mutableListOf<ScheduledCompanionAlarm>()
        while (candidateMillis <= horizonMillis && alarms.size < maxSlots) {
            if (!settings.isPaused(candidateMillis)) {
                val (mod, weekday) = CompanionScheduleHelper.minuteOfDayAndWeekday(candidateMillis, timeZone)
                if (settings.isWithinDhikrActiveWindow(mod, weekday) && !settings.isInQuietHours(mod)) {
                    val dateKey = CompanionScheduleHelper.formatDateKey(candidateMillis, timeZone)
                    val idKey = "dhikr_${dateKey}_$mod"
                    if (idKey !in fired) {
                        val playAudio = settings.dhikrAudioChoice != DhikrAudioChoice.SILENT_BANNER
                        alarms.add(
                            ScheduledCompanionAlarm(
                                requestCode = BASE_RECURRING_DHIKR_CODE + alarms.size,
                                triggerAtMillis = candidateMillis,
                                type = CompanionEventType.RECURRING_DHIKR,
                                idempotencyKey = idKey,
                                dateKey = dateKey,
                                dhikrPhraseId = phrase.id,
                                titleAr = "ذكر الله يطمئن القلب",
                                messageAr = phrase.textAr,
                                shouldPlayAudio = playAudio,
                                deliveryPolicy = CompanionAlarmDeliveryPolicy.INEXACT_BATTERY_FRIENDLY
                            )
                        )
                    }
                }
            }
            candidateMillis += intervalMillis
        }
        return alarms
    }

    fun buildDailyAdhkarAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled) return emptyList()
        val slots = settings.adhkarSlots().filter { it.enabled }
        if (slots.isEmpty()) return emptyList()

        val fired = runtimeState.firedIdempotencyKeys.toSet()
        val alarms = mutableListOf<ScheduledCompanionAlarm>()
        var codeOffset = 0
        for (dayOffset in 0..1) {
            val dayStart = CompanionScheduleHelper.buildCalendarAtStartOfDay(nowMillis, dayOffset, timeZone)
            val dateKey = CompanionScheduleHelper.formatDateKey(dayStart.timeInMillis, timeZone)
            slots.forEach { slot ->
                val triggerCal = (dayStart.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, slot.hour)
                    set(Calendar.MINUTE, slot.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val triggerAt = triggerCal.timeInMillis
                val (mod, _) = CompanionScheduleHelper.minuteOfDayAndWeekday(triggerAt, timeZone)
                val idKey = "adhkar_${slot.id}_$dateKey"
                if (triggerAt > nowMillis &&
                    !settings.isPaused(triggerAt) &&
                    !settings.isInQuietHours(mod) &&
                    idKey !in fired &&
                    codeOffset < 6
                ) {
                    alarms.add(
                        ScheduledCompanionAlarm(
                            requestCode = BASE_DAILY_ADHKAR_CODE + codeOffset,
                            triggerAtMillis = triggerAt,
                            type = CompanionEventType.DAILY_ADHKAR,
                            idempotencyKey = idKey,
                            dateKey = dateKey,
                            adhkarSlotId = slot.id,
                            adhkarCategoryId = slot.categoryId,
                            titleAr = slot.titleAr,
                            messageAr = slot.messageAr,
                            shouldPlayAudio = settings.dhikrAudioChoice != DhikrAudioChoice.SILENT_BANNER
                        )
                    )
                    codeOffset++
                }
            }
        }
        return alarms
    }
}
