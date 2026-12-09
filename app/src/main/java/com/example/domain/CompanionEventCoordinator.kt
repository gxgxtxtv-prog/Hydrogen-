package com.example.domain

import java.util.TimeZone

object CompanionEventCoordinator {
    // Stale thresholds so reboot / clock forward never replays a flood of old reminders
    private const val STALE_CHECKIN_WINDOW_MILLIS = 3L * 60L * 60_000L
    private const val STALE_DHIKR_WINDOW_MILLIS = 20L * 60_000L
    private const val STALE_PREP_WINDOW_MILLIS = 30L * 60_000L

    // Collision guard windows
    private const val DHIKR_PRAYER_GUARD_MILLIS = 5L * 60_000L
    private const val PREP_PRE_MERGE_MILLIS = 2L * 60_000L

    data class AlarmFireDecision(
        val allowed: Boolean,
        val reasonAr: String
    )

    fun collectAllScheduledAlarms(
        nowMillis: Long,
        settings: CompanionSettings,
        params: LocationPrayerParams,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ScheduledCompanionAlarm> {
        if (!settings.companionMasterEnabled) return emptyList()

        val audioAlarms = IslamicAudioReminderEngine.buildScheduledAlarms(
            nowMillis = nowMillis,
            settings = settings,
            params = params,
            runtimeState = runtimeState,
            timeZone = timeZone
        )
        val companionAlarms = PrayerCompanionEngine.buildScheduledAlarms(
            nowMillis = nowMillis,
            settings = settings,
            params = params,
            runtimeState = runtimeState,
            timeZone = timeZone
        )

        val prayerTimes = CompanionScheduleHelper.calculateObligatoryOccurrences(
            nowMillis = nowMillis,
            params = params,
            dayOffsets = 0..1,
            timeZone = timeZone
        ).map { it.prayerTimeMillis }

        // 1. Consolidate PRE_PRAYER_AUDIO and NEXT_PRAYER_PREP when both land within +-2m for same prayer
        val preAudioAlarms = audioAlarms.filter { it.type == CompanionEventType.PRE_PRAYER_AUDIO }
        val prepAlarms = companionAlarms.filter { it.type == CompanionEventType.NEXT_PRAYER_PREP }

        val suppressedPreKeys = mutableSetOf<String>()
        val consolidatedPreps = prepAlarms.map { prep ->
            val overlappingPre = preAudioAlarms.firstOrNull { pre ->
                pre.dateKey == prep.dateKey &&
                    pre.prayerKey == prep.prayerKey &&
                    kotlin.math.abs(pre.triggerAtMillis - prep.triggerAtMillis) <= PREP_PRE_MERGE_MILLIS
            }
            if (overlappingPre != null) {
                suppressedPreKeys.add(overlappingPre.idempotencyKey)
                prep.copy(shouldPlayAudio = overlappingPre.shouldPlayAudio)
            } else {
                prep
            }
        }

        val otherHighPriority = (
            companionAlarms.filter { it.type != CompanionEventType.NEXT_PRAYER_PREP } +
                consolidatedPreps +
                audioAlarms.filter {
                    it.type != CompanionEventType.RECURRING_DHIKR &&
                        it.idempotencyKey !in suppressedPreKeys
                }
            ).filter { it.triggerAtMillis > nowMillis }

        // 2. Yield RECURRING_DHIKR if it collides within +-5 minutes of any prayer time or higher-priority event
        val highAnchorTimes = otherHighPriority.map { it.triggerAtMillis } + prayerTimes
        val filteredDhikr = audioAlarms.filter { alarm ->
            alarm.type == CompanionEventType.RECURRING_DHIKR &&
                alarm.triggerAtMillis > nowMillis &&
                highAnchorTimes.none { anchor ->
                    kotlin.math.abs(alarm.triggerAtMillis - anchor) <= DHIKR_PRAYER_GUARD_MILLIS
                }
        }

        // 3. Merge & deduplicate by idempotencyKey and requestCode, prioritizing higher basePriority
        val combined = (otherHighPriority + filteredDhikr)
            .sortedWith(
                compareBy<ScheduledCompanionAlarm> { it.triggerAtMillis }
                    .thenByDescending { it.type.basePriority }
            )

        val seenKeys = mutableSetOf<String>()
        val seenCodes = mutableSetOf<Int>()
        return combined.filter { alarm ->
            seenKeys.add(alarm.idempotencyKey) && seenCodes.add(alarm.requestCode)
        }
    }

    /**
     * Evaluates whether a fired alarm should execute now, or be suppressed/deduplicated,
     * returning both the boolean decision and a non-sensitive diagnostic explanation.
     */
    fun evaluateAlarmFireDecision(
        alarmType: CompanionEventType,
        idempotencyKey: String,
        scheduledTriggerAtMillis: Long,
        nowMillis: Long,
        dateKey: String,
        prayerKey: String,
        settings: CompanionSettings,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): AlarmFireDecision {
        if (!settings.companionMasterEnabled) {
            return AlarmFireDecision(false, "الميزة متوقفة من الإعدادات")
        }
        if (settings.isPaused(nowMillis)) {
            return AlarmFireDecision(false, "ضمن فترة الإيقاف المؤقت")
        }
        if (idempotencyKey in runtimeState.firedIdempotencyKeys) {
            return AlarmFireDecision(false, "تم منع التكرار لنفس الحدث")
        }

        val ageMillis = nowMillis - scheduledTriggerAtMillis
        val maxStale = when (alarmType) {
            CompanionEventType.POST_PRAYER_CHECKIN -> STALE_CHECKIN_WINDOW_MILLIS
            CompanionEventType.NEXT_PRAYER_PREP -> STALE_PREP_WINDOW_MILLIS
            CompanionEventType.PRE_PRAYER_AUDIO -> STALE_PREP_WINDOW_MILLIS
            CompanionEventType.RECURRING_DHIKR -> STALE_DHIKR_WINDOW_MILLIS
            CompanionEventType.DAILY_ADHKAR -> 60L * 60_000L
        }
        if (ageMillis > maxStale) {
            return AlarmFireDecision(false, "تم تجاهل منبه متأخر قديم لتفادي التكدس")
        }

        if (alarmType == CompanionEventType.POST_PRAYER_CHECKIN && prayerKey.isNotBlank() && dateKey.isNotBlank()) {
            val rec = runtimeState.historyByRecordKey["${dateKey}_${prayerKey}"]
            if (rec?.status == PrayerCheckInStatus.USER_CONFIRMED || rec?.status == PrayerCheckInStatus.SKIPPED) {
                return AlarmFireDecision(false, "الصلاة مؤكدة أو متخطاة مسبقًا")
            }
        }

        if (alarmType == CompanionEventType.RECURRING_DHIKR ||
            alarmType == CompanionEventType.DAILY_ADHKAR
        ) {
            val (mod, _) = CompanionScheduleHelper.minuteOfDayAndWeekday(nowMillis, timeZone)
            if (settings.isInQuietHours(mod)) {
                return AlarmFireDecision(false, "تم التجاهل: ضمن ساعات الهدوء")
            }
        }

        return AlarmFireDecision(true, "تم التنفيذ بنجاح ✓")
    }

    fun shouldFireAlarm(
        alarmType: CompanionEventType,
        idempotencyKey: String,
        scheduledTriggerAtMillis: Long,
        nowMillis: Long,
        dateKey: String,
        prayerKey: String,
        settings: CompanionSettings,
        runtimeState: CompanionRuntimeState,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean = evaluateAlarmFireDecision(
        alarmType = alarmType,
        idempotencyKey = idempotencyKey,
        scheduledTriggerAtMillis = scheduledTriggerAtMillis,
        nowMillis = nowMillis,
        dateKey = dateKey,
        prayerKey = prayerKey,
        settings = settings,
        runtimeState = runtimeState,
        timeZone = timeZone
    ).allowed

    fun markFired(state: CompanionRuntimeState, idempotencyKey: String): CompanionRuntimeState {
        if (idempotencyKey in state.firedIdempotencyKeys) return state
        return state.copy(firedIdempotencyKeys = (state.firedIdempotencyKeys + idempotencyKey).takeLast(200))
    }

    fun recordExecutionTelemetry(
        state: CompanionRuntimeState,
        eventType: String,
        titleAr: String,
        nowMillis: Long,
        outcomeAr: String
    ): CompanionRuntimeState = state.copy(
        lastExecutedEventType = eventType,
        lastExecutedEventTitle = titleAr.take(80),
        lastExecutedEventAtMillis = nowMillis,
        lastExecutedOutcome = outcomeAr.take(120)
    )

    fun recordSchedulingTelemetry(
        state: CompanionRuntimeState,
        mode: String,
        nowMillis: Long,
        errorMessage: String = ""
    ): CompanionRuntimeState = state.copy(
        lastSchedulingMode = mode,
        lastSchedulingUpdatedAtMillis = nowMillis,
        lastSchedulingError = errorMessage.take(140)
    )

    fun recordAudioTelemetry(
        state: CompanionRuntimeState,
        nowMillis: Long,
        errorMessage: String = "",
        playedSuccessfully: Boolean = false
    ): CompanionRuntimeState = state.copy(
        lastAudioError = errorMessage.take(140),
        lastAudioEventAtMillis = nowMillis,
        lastAudioPlaybackMillis = if (playedSuccessfully) nowMillis else state.lastAudioPlaybackMillis
    )

    fun dismissBanner(state: CompanionRuntimeState, idempotencyKey: String): CompanionRuntimeState {
        if (idempotencyKey in state.dismissedBannerKeys) return state
        return state.copy(dismissedBannerKeys = (state.dismissedBannerKeys + idempotencyKey).takeLast(120))
    }

    /**
     * Resolves at most ONE highest-priority active in-app companion banner so UI never shows
     * competing surfaces or interrupts an active user prompt unless expired/superseded.
     */
    fun resolveActiveBanner(
        nowMillis: Long,
        settings: CompanionSettings,
        params: LocationPrayerParams,
        runtimeState: CompanionRuntimeState,
        currentlyDisplayed: CompanionSurfaceEvent? = null,
        isUserInteracting: Boolean = false,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CompanionSurfaceEvent? {
        if (!settings.companionMasterEnabled || settings.isPaused(nowMillis)) return null

        // Never interrupt an active user interaction while current banner is still valid
        if (isUserInteracting && currentlyDisplayed != null) {
            val prayerStatus = currentlyDisplayed.prayerKey?.let { pk ->
                runtimeState.historyByRecordKey["${currentlyDisplayed.dateKey}_$pk"]?.status
            }
            val alreadyResolved = prayerStatus == PrayerCheckInStatus.USER_CONFIRMED ||
                prayerStatus == PrayerCheckInStatus.SKIPPED
            if (!alreadyResolved && currentlyDisplayed.idempotencyKey !in runtimeState.dismissedBannerKeys) {
                return currentlyDisplayed
            }
        }

        val occurrences = CompanionScheduleHelper.calculateObligatoryOccurrences(
            nowMillis = nowMillis,
            params = params,
            dayOffsets = -1..1,
            timeZone = timeZone
        )
        val candidates = mutableListOf<CompanionSurfaceEvent>()
        val dismissed = runtimeState.dismissedBannerKeys.toSet()

        // Candidate 1: Next-Prayer Preparation (within [prayerTime - leadMinutes .. prayerTime))
        if (settings.nextPrayerPrepEnabled) {
            val nextOcc = occurrences.firstOrNull { it.prayerTimeMillis > nowMillis }
            if (nextOcc != null && (settings.nextPrayerPrepPerPrayer[nextOcc.prayer.key] ?: true)) {
                val leadMillis = settings.nextPrayerPrepLeadMinutes * CompanionScheduleHelper.ONE_MINUTE_MILLIS
                val remaining = nextOcc.prayerTimeMillis - nowMillis
                if (remaining in 1L..leadMillis) {
                    val key = "prep_${nextOcc.dateKey}_${nextOcc.prayer.key}"
                    if (key !in dismissed) {
                        candidates.add(
                            CompanionSurfaceEvent(
                                idempotencyKey = key,
                                type = CompanionEventType.NEXT_PRAYER_PREP,
                                dateKey = nextOcc.dateKey,
                                prayerKey = nextOcc.prayer.key,
                                prayerNameAr = nextOcc.prayer.nameAr,
                                prayerTimeMillis = nextOcc.prayerTimeMillis,
                                titleAr = "اقترب موعد صلاة ${nextOcc.prayer.nameAr}، استعد لها",
                                messageAr = "موعد الأذان الساعة ${nextOcc.timeFormatted} • متبقٍ ${CompanionScheduleHelper.formatDurationRemainingArabic(remaining)}",
                                remainingMillis = remaining,
                                canSnooze = false
                            )
                        )
                    }
                }
            }
        }

        // Candidate 2: Due Post-Prayer Check-In (most recent passed prayer whose check-in delay elapsed and isn't confirmed/skipped/snoozed into future)
        if (settings.postPrayerCheckInEnabled) {
            val checkInDelayMillis = settings.postPrayerDelayMinutes * CompanionScheduleHelper.ONE_MINUTE_MILLIS
            val duePastPrayers = occurrences
                .filter { occ ->
                    val enabled = settings.postPrayerPerPrayer[occ.prayer.key] ?: true
                    val dueAt = occ.prayerTimeMillis + checkInDelayMillis
                    enabled && nowMillis >= dueAt && (nowMillis - dueAt) <= STALE_CHECKIN_WINDOW_MILLIS
                }
                .sortedByDescending { it.prayerTimeMillis }

            for (occ in duePastPrayers) {
                val rec = runtimeState.historyByRecordKey["${occ.dateKey}_${occ.prayer.key}"]
                if (rec?.status == PrayerCheckInStatus.USER_CONFIRMED || rec?.status == PrayerCheckInStatus.SKIPPED) {
                    continue
                }
                if (rec?.status == PrayerCheckInStatus.DEFERRED) {
                    val snoozeUntil = rec.snoozedUntilMillis ?: 0L
                    if (nowMillis < snoozeUntil) continue
                    val snoozeKey = "checkin_snooze_${occ.dateKey}_${occ.prayer.key}_${rec.deferCount}"
                    if (snoozeKey !in dismissed) {
                        candidates.add(
                            CompanionSurfaceEvent(
                                idempotencyKey = snoozeKey,
                                type = CompanionEventType.POST_PRAYER_CHECKIN,
                                dateKey = occ.dateKey,
                                prayerKey = occ.prayer.key,
                                prayerNameAr = occ.prayer.nameAr,
                                prayerTimeMillis = occ.prayerTimeMillis,
                                titleAr = "متابعة صلاة ${occ.prayer.nameAr}",
                                messageAr = "هل صليت صلاة ${occ.prayer.nameAr}؟ (موعدها ${occ.timeFormatted})",
                                canSnooze = PrayerCompanionEngine.canDeferPrayer(runtimeState, occ.dateKey, occ.prayer, settings)
                            )
                        )
                        break
                    }
                } else {
                    val baseKey = "checkin_${occ.dateKey}_${occ.prayer.key}"
                    if (baseKey !in dismissed) {
                        candidates.add(
                            CompanionSurfaceEvent(
                                idempotencyKey = baseKey,
                                type = CompanionEventType.POST_PRAYER_CHECKIN,
                                dateKey = occ.dateKey,
                                prayerKey = occ.prayer.key,
                                prayerNameAr = occ.prayer.nameAr,
                                prayerTimeMillis = occ.prayerTimeMillis,
                                titleAr = "هل صليت صلاة ${occ.prayer.nameAr}؟",
                                messageAr = "أذان ${occ.prayer.nameAr} كان الساعة ${occ.timeFormatted} — تأكيدك يحفظ متابعتك اليومية",
                                canSnooze = PrayerCompanionEngine.canDeferPrayer(runtimeState, occ.dateKey, occ.prayer, settings)
                            )
                        )
                        break
                    }
                }
            }
        }

        if (candidates.isEmpty()) return null

        // Priority: NEXT_PRAYER_PREP > POST_PRAYER_CHECKIN (without deleting unconfirmed history!)
        return candidates.maxByOrNull { it.type.basePriority }
    }
}
