package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object PrayerCompanionEngine {
    const val BASE_POST_PRAYER_CODE = 551   // 546..560 (yesterday late / today / tomorrow)
    const val BASE_SNOOZE_CODE = 601        // 601..605
    const val BASE_NEXT_PREP_CODE = 651     // 651..660

    fun buildScheduledAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        params: LocationPrayerParams,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled) return emptyList()

        val occurrences = CompanionScheduleHelper.calculateObligatoryOccurrences(
            nowMillis = nowMillis,
            params = params,
            dayOffsets = -1..1,
            timeZone = timeZone
        )
        val todayKey = CompanionScheduleHelper.formatDateKey(nowMillis, timeZone)
        val fired = runtimeState.firedIdempotencyKeys.toSet()
        val alarms = mutableListOf<ScheduledCompanionAlarm>()

        // 1. Post-prayer check-in reminders (30 minutes after prayer time) + explicit snoozed reminders
        if (settings.postPrayerCheckInEnabled) {
            occurrences.forEach { occ ->
                val enabled = settings.postPrayerPerPrayer[occ.prayer.key] ?: true
                if (!enabled) return@forEach

                val recordKey = "${occ.dateKey}_${occ.prayer.key}"
                val existingRecord = runtimeState.historyByRecordKey[recordKey]
                if (existingRecord != null &&
                    (existingRecord.status == PrayerCheckInStatus.USER_CONFIRMED ||
                        existingRecord.status == PrayerCheckInStatus.SKIPPED)
                ) {
                    return@forEach
                }

                // Active deferred snooze takes precedence over base check-in
                val snoozedAt = existingRecord?.snoozedUntilMillis
                if (existingRecord?.status == PrayerCheckInStatus.DEFERRED && snoozedAt != null) {
                    val snoozeIdKey = "checkin_snooze_${occ.dateKey}_${occ.prayer.key}_${existingRecord.deferCount}"
                    if (snoozedAt > nowMillis && snoozeIdKey !in fired) {
                        alarms.add(
                            ScheduledCompanionAlarm(
                                requestCode = BASE_SNOOZE_CODE + occ.prayer.ordinal,
                                triggerAtMillis = snoozedAt,
                                type = CompanionEventType.POST_PRAYER_CHECKIN,
                                idempotencyKey = snoozeIdKey,
                                dateKey = occ.dateKey,
                                prayerKey = occ.prayer.key,
                                prayerNameAr = occ.prayer.nameAr,
                                prayerTimeFormatted = occ.timeFormatted,
                                prayerTimeMillis = occ.prayerTimeMillis,
                                titleAr = "متابعة صلاة ${occ.prayer.nameAr}",
                                messageAr = "هل صليت صلاة ${occ.prayer.nameAr}؟",
                                shouldPlayAudio = false
                            )
                        )
                    }
                    return@forEach
                }

                val checkInTrigger = occ.prayerTimeMillis +
                    settings.postPrayerDelayMinutes * CompanionScheduleHelper.ONE_MINUTE_MILLIS
                val checkInIdKey = "checkin_${occ.dateKey}_${occ.prayer.key}"
                val dayOffsetBucket = when {
                    occ.dateKey < todayKey -> -1
                    occ.dateKey == todayKey -> 0
                    else -> 1
                }
                val requestCode = BASE_POST_PRAYER_CODE + (dayOffsetBucket * 5) + occ.prayer.ordinal
                if (checkInTrigger > nowMillis &&
                    !settings.isPaused(checkInTrigger) &&
                    checkInIdKey !in fired
                ) {
                    alarms.add(
                        ScheduledCompanionAlarm(
                            requestCode = requestCode,
                            triggerAtMillis = checkInTrigger,
                            type = CompanionEventType.POST_PRAYER_CHECKIN,
                            idempotencyKey = checkInIdKey,
                            dateKey = occ.dateKey,
                            prayerKey = occ.prayer.key,
                            prayerNameAr = occ.prayer.nameAr,
                            prayerTimeFormatted = occ.timeFormatted,
                            prayerTimeMillis = occ.prayerTimeMillis,
                            titleAr = "هل صليت صلاة ${occ.prayer.nameAr}؟",
                            messageAr = "مرّ ${settings.postPrayerDelayMinutes} دقيقة على أذان ${occ.prayer.nameAr} (${occ.timeFormatted}) — سجل تأكيدك",
                            shouldPlayAudio = false
                        )
                    )
                }
            }
        }

        // 2. Next-prayer preparation alarms (30 minutes before prayer time)
        if (settings.nextPrayerPrepEnabled) {
            occurrences.filter { it.dateKey >= todayKey }.forEach { occ ->
                val enabled = settings.nextPrayerPrepPerPrayer[occ.prayer.key] ?: true
                if (!enabled) return@forEach

                val prepTrigger = occ.prayerTimeMillis -
                    settings.nextPrayerPrepLeadMinutes * CompanionScheduleHelper.ONE_MINUTE_MILLIS
                val prepIdKey = "prep_${occ.dateKey}_${occ.prayer.key}"
                val dayBucket = if (occ.dateKey == todayKey) 0 else 1
                val requestCode = BASE_NEXT_PREP_CODE + (dayBucket * 5) + occ.prayer.ordinal
                if (prepTrigger > nowMillis &&
                    !settings.isPaused(prepTrigger) &&
                    prepIdKey !in fired
                ) {
                    alarms.add(
                        ScheduledCompanionAlarm(
                            requestCode = requestCode,
                            triggerAtMillis = prepTrigger,
                            type = CompanionEventType.NEXT_PRAYER_PREP,
                            idempotencyKey = prepIdKey,
                            dateKey = occ.dateKey,
                            prayerKey = occ.prayer.key,
                            prayerNameAr = occ.prayer.nameAr,
                            prayerTimeFormatted = occ.timeFormatted,
                            prayerTimeMillis = occ.prayerTimeMillis,
                            titleAr = "اقترب موعد صلاة ${occ.prayer.nameAr}، استعد لها",
                            messageAr = "موعد صلاة ${occ.prayer.nameAr} الساعة ${occ.timeFormatted} — حان وقت التهيؤ والوضوء",
                            shouldPlayAudio = false
                        )
                    )
                }
            }
        }

        return alarms.sortedBy { it.triggerAtMillis }
    }

    fun confirmPrayer(
        state: CompanionRuntimeState,
        dateKey: String,
        prayer: CompanionPrayer,
        prayerTimeMillis: Long,
        nowMillis: Long,
        dismissBannerKey: String? = null
    ): CompanionRuntimeState {
        val key = "${dateKey}_${prayer.key}"
        val existing = state.historyByRecordKey[key]
        if (existing?.status == PrayerCheckInStatus.USER_CONFIRMED &&
            (dismissBannerKey.isNullOrBlank() || dismissBannerKey in state.dismissedBannerKeys)
        ) {
            return state
        }
        val updatedRecord = PrayerHistoryRecord(
            dateKey = dateKey,
            prayerKey = prayer.key,
            prayerNameAr = prayer.nameAr,
            prayerTimeMillis = if (prayerTimeMillis > 0L) prayerTimeMillis else (existing?.prayerTimeMillis ?: nowMillis),
            status = PrayerCheckInStatus.USER_CONFIRMED,
            deferCount = existing?.deferCount ?: 0,
            snoozedUntilMillis = null,
            updatedAtMillis = nowMillis
        )
        val dismissedKeys = buildList {
            addAll(state.dismissedBannerKeys)
            add("checkin_${dateKey}_${prayer.key}")
            if (existing != null) {
                add("checkin_snooze_${dateKey}_${prayer.key}_${existing.deferCount}")
            }
            if (!dismissBannerKey.isNullOrBlank()) add(dismissBannerKey)
        }.distinct()
        return state.copy(
            historyByRecordKey = state.historyByRecordKey + (key to updatedRecord),
            dismissedBannerKeys = dismissedKeys
        )
    }

    fun canDeferPrayer(
        state: CompanionRuntimeState,
        dateKey: String,
        prayer: CompanionPrayer,
        settings: CompanionSettings
    ): Boolean {
        val existing = state.historyByRecordKey["${dateKey}_${prayer.key}"]
        if (existing?.status == PrayerCheckInStatus.USER_CONFIRMED || existing?.status == PrayerCheckInStatus.SKIPPED) {
            return false
        }
        return (existing?.deferCount ?: 0) < settings.maxDeferralsPerPrayer
    }

    fun deferPrayer(
        state: CompanionRuntimeState,
        dateKey: String,
        prayer: CompanionPrayer,
        prayerTimeMillis: Long,
        snoozeMinutes: Int,
        nowMillis: Long,
        settings: CompanionSettings,
        dismissBannerKey: String? = null
    ): CompanionRuntimeState {
        val key = "${dateKey}_${prayer.key}"
        val existing = state.historyByRecordKey[key]
        // Guard against rapid duplicate clicks on the same notification/banner prompt
        if (existing?.status == PrayerCheckInStatus.DEFERRED &&
            !dismissBannerKey.isNullOrBlank() &&
            dismissBannerKey in state.dismissedBannerKeys
        ) {
            return state
        }
        if (!canDeferPrayer(state, dateKey, prayer, settings)) {
            return skipPrayer(state, dateKey, prayer, prayerTimeMillis, nowMillis, dismissBannerKey)
        }
        val clampedSnooze = snoozeMinutes.coerceIn(5, 30)
        val nextDeferCount = (existing?.deferCount ?: 0) + 1
        val updatedRecord = PrayerHistoryRecord(
            dateKey = dateKey,
            prayerKey = prayer.key,
            prayerNameAr = prayer.nameAr,
            prayerTimeMillis = if (prayerTimeMillis > 0L) prayerTimeMillis else (existing?.prayerTimeMillis ?: nowMillis),
            status = PrayerCheckInStatus.DEFERRED,
            deferCount = nextDeferCount,
            snoozedUntilMillis = nowMillis + clampedSnooze * CompanionScheduleHelper.ONE_MINUTE_MILLIS,
            updatedAtMillis = nowMillis
        )
        val dismissedKeys = buildList {
            addAll(state.dismissedBannerKeys)
            add("checkin_${dateKey}_${prayer.key}")
            if (!dismissBannerKey.isNullOrBlank()) add(dismissBannerKey)
        }.distinct()
        return state.copy(
            historyByRecordKey = state.historyByRecordKey + (key to updatedRecord),
            dismissedBannerKeys = dismissedKeys
        )
    }

    fun cancelDeferredFollowUp(
        state: CompanionRuntimeState,
        dateKey: String,
        prayer: CompanionPrayer,
        nowMillis: Long
    ): CompanionRuntimeState {
        val key = "${dateKey}_${prayer.key}"
        val existing = state.historyByRecordKey[key] ?: return state
        val updated = existing.copy(
            status = PrayerCheckInStatus.UNCONFIRMED,
            snoozedUntilMillis = null,
            updatedAtMillis = nowMillis
        )
        return state.copy(
            historyByRecordKey = state.historyByRecordKey + (key to updated)
        )
    }

    fun skipPrayer(
        state: CompanionRuntimeState,
        dateKey: String,
        prayer: CompanionPrayer,
        prayerTimeMillis: Long,
        nowMillis: Long,
        dismissBannerKey: String? = null
    ): CompanionRuntimeState {
        val key = "${dateKey}_${prayer.key}"
        val existing = state.historyByRecordKey[key]
        val updatedRecord = PrayerHistoryRecord(
            dateKey = dateKey,
            prayerKey = prayer.key,
            prayerNameAr = prayer.nameAr,
            prayerTimeMillis = if (prayerTimeMillis > 0L) prayerTimeMillis else (existing?.prayerTimeMillis ?: nowMillis),
            status = PrayerCheckInStatus.SKIPPED,
            deferCount = existing?.deferCount ?: 0,
            snoozedUntilMillis = null,
            updatedAtMillis = nowMillis
        )
        val dismissedKeys = buildList {
            addAll(state.dismissedBannerKeys)
            add("checkin_${dateKey}_${prayer.key}")
            if (existing != null) {
                add("checkin_snooze_${dateKey}_${prayer.key}_${existing.deferCount}")
            }
            if (!dismissBannerKey.isNullOrBlank()) add(dismissBannerKey)
        }.distinct()
        return state.copy(
            historyByRecordKey = state.historyByRecordKey + (key to updatedRecord),
            dismissedBannerKeys = dismissedKeys
        )
    }

    fun summarizeDay(
        dateKey: String,
        state: CompanionRuntimeState
    ): DailyPrayerSummary {
        val statuses = CompanionPrayer.entries.associate { prayer ->
            val rec = state.historyByRecordKey["${dateKey}_${prayer.key}"]
            prayer.key to (rec?.status ?: PrayerCheckInStatus.UNCONFIRMED)
        }
        return DailyPrayerSummary(
            dateKey = dateKey,
            confirmedCount = statuses.values.count { it == PrayerCheckInStatus.USER_CONFIRMED },
            skippedCount = statuses.values.count { it == PrayerCheckInStatus.SKIPPED },
            deferredCount = statuses.values.count { it == PrayerCheckInStatus.DEFERRED },
            unconfirmedCount = statuses.values.count { it == PrayerCheckInStatus.UNCONFIRMED },
            totalObligatory = CompanionPrayer.entries.size,
            perPrayerStatus = statuses
        )
    }

    fun summarizeWeek(
        nowMillis: Long,
        state: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyPrayerSummary {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val days = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            summarizeDay(fmt.format(cal.time), state)
        }
        return WeeklyPrayerSummary(
            days = days,
            totalConfirmedInWeek = days.sumOf { it.confirmedCount },
            totalPossibleInWeek = 7 * CompanionPrayer.entries.size
        )
    }
}
