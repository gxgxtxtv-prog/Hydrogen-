package com.example.domain

interface CompanionClock {
    fun nowMillis(): Long
}

object SystemCompanionClock : CompanionClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}

enum class CompanionPrayer(
    val key: String,
    val nameAr: String
) {
    FAJR("fajr", "الفجر"),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء");

    companion object {
        fun fromKey(key: String?): CompanionPrayer? = entries.firstOrNull { it.key == key }
    }
}

enum class PrayerCheckInStatus(val labelAr: String) {
    UNCONFIRMED("بانتظار التأكيد"),
    DEFERRED("مؤجلة بعد قليل"),
    USER_CONFIRMED("تم التأكيد"),
    SKIPPED("تم التخطي")
}

enum class CompanionEventType(val basePriority: Int) {
    NEXT_PRAYER_PREP(4),
    POST_PRAYER_CHECKIN(3),
    PRE_PRAYER_AUDIO(2),
    DAILY_ADHKAR(1),
    RECURRING_DHIKR(0)
}

enum class CompanionAlarmDeliveryPolicy(val labelAr: String, val usesExactAlarmWhenAllowed: Boolean) {
    EXACT_PRAYER_WINDOW("دقيق لوقت الصلاة (setExactAndAllowWhileIdle)", true),
    INEXACT_BATTERY_FRIENDLY("مرن موفر للطاقة (setAndAllowWhileIdle)", false)
}

enum class DhikrAudioChoice(val id: String, val labelAr: String) {
    SYSTEM_CHIME("system_chime", "نغمة التنبيه الهادئة (متوفرة على الجهاز)"),
    CACHED_OR_CUSTOM("cached_or_custom", "ملف صوتي مستورد من الجهاز"),
    SILENT_BANNER("silent_banner", "تنبيه صامت بدون صوت")
}

data class DhikrPhraseOption(
    val id: String,
    val textAr: String,
    val categoryLabelAr: String
)

object CompanionDhikrCatalog {
    val phrases = listOf(
        DhikrPhraseOption(
            id = "salawat",
            textAr = "اللهم صلِّ وسلم على نبينا محمد ﷺ",
            categoryLabelAr = "الصلاة على النبي ﷺ"
        ),
        DhikrPhraseOption(
            id = "istighfar",
            textAr = "أستغفر الله العظيم وأتوب إليه",
            categoryLabelAr = "الاستغفار"
        ),
        DhikrPhraseOption(
            id = "tasbih",
            textAr = "سبحان الله وبحمده، سبحان الله العظيم",
            categoryLabelAr = "التسبيح والتحميد"
        ),
        DhikrPhraseOption(
            id = "hawqala",
            textAr = "لا حول ولا قوة إلا بالله العلي العظيم",
            categoryLabelAr = "الحوقلة"
        )
    )

    fun findPhrase(id: String): DhikrPhraseOption =
        phrases.firstOrNull { it.id == id } ?: phrases.first()
}

data class DailyAdhkarSlotConfig(
    val id: String,
    val titleAr: String,
    val messageAr: String,
    val categoryId: Int,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
)

data class CompanionSettings(
    val companionMasterEnabled: Boolean = true,
    // A. Recurring dhikr audio & text reminders
    val dhikrEnabled: Boolean = true,
    val dhikrIntervalMinutes: Int = 60,
    val selectedDhikrPhraseId: String = "salawat",
    val dhikrAudioChoice: DhikrAudioChoice = DhikrAudioChoice.SYSTEM_CHIME,
    val dhikrActiveStartMinute: Int = 7 * 60,   // 07:00
    val dhikrActiveEndMinute: Int = 22 * 60,    // 22:00
    val dhikrActiveDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // Calendar.SUNDAY..SATURDAY
    // B. Pre-prayer audio reminders (15 minutes default)
    val prePrayerAudioEnabled: Boolean = true,
    val prePrayerLeadMinutes: Int = 15,
    val prePrayerPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    // C. Post-prayer check-in reminders (30 minutes default)
    val postPrayerCheckInEnabled: Boolean = true,
    val postPrayerDelayMinutes: Int = 30,
    val maxDeferralsPerPrayer: Int = 1,
    val defaultSnoozeMinutes: Int = 15,
    val postPrayerPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    // D. Next-prayer preparation reminders (30 minutes default)
    val nextPrayerPrepEnabled: Boolean = true,
    val nextPrayerPrepLeadMinutes: Int = 30,
    val nextPrayerPrepPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    // E. Daily Adhkar schedules
    val morningAdhkarEnabled: Boolean = true,
    val morningAdhkarMinuteOfDay: Int = 6 * 60 + 30,
    val eveningAdhkarEnabled: Boolean = true,
    val eveningAdhkarMinuteOfDay: Int = 17 * 60,
    val sleepAdhkarEnabled: Boolean = false,
    val sleepAdhkarMinuteOfDay: Int = 22 * 60 + 15,
    // F. Audio & interruption policy
    val reminderVolume: Float = 0.80f,
    val respectSilentMode: Boolean = true,
    val hasCustomDhikrAudio: Boolean = false,
    // G. Quiet hours
    val quietHoursEnabled: Boolean = true,
    val quietStartMinute: Int = 23 * 60,        // 23:00
    val quietEndMinute: Int = 5 * 60,           // 05:00
    // H. Temporary pause
    val pauseUntilMillis: Long = 0L
) {
    fun isPaused(nowMillis: Long): Boolean = pauseUntilMillis > nowMillis

    fun isInQuietHours(minuteOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((quietStartMinute % 1440) + 1440) % 1440
        val end = ((quietEndMinute % 1440) + 1440) % 1440
        return if (start == end) false
        else if (start < end) m in start until end
        else m >= start || m < end
    }

    fun isWithinDhikrActiveWindow(minuteOfDay: Int, dayOfWeek: Int): Boolean {
        if (!dhikrActiveDays.contains(dayOfWeek)) return false
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((dhikrActiveStartMinute % 1440) + 1440) % 1440
        val end = ((dhikrActiveEndMinute % 1440) + 1440) % 1440
        return if (start <= end) m in start..end else (m >= start || m <= end)
    }

    fun adhkarSlots(): List<DailyAdhkarSlotConfig> = listOf(
        DailyAdhkarSlotConfig(
            id = "morning_adhkar",
            titleAr = "أذكار الصباح",
            messageAr = "وقت أذكار الصباح المباركة — حصّن يومك بذكر الله",
            categoryId = 1,
            enabled = morningAdhkarEnabled,
            hour = (morningAdhkarMinuteOfDay / 60).coerceIn(0, 23),
            minute = (morningAdhkarMinuteOfDay % 60).coerceIn(0, 59)
        ),
        DailyAdhkarSlotConfig(
            id = "evening_adhkar",
            titleAr = "أذكار المساء",
            messageAr = "وقت أذكار المساء — طمأنينة وسكينة لبقية يومك",
            categoryId = 2,
            enabled = eveningAdhkarEnabled,
            hour = (eveningAdhkarMinuteOfDay / 60).coerceIn(0, 23),
            minute = (eveningAdhkarMinuteOfDay % 60).coerceIn(0, 59)
        ),
        DailyAdhkarSlotConfig(
            id = "sleep_adhkar",
            titleAr = "أذكار النوم",
            messageAr = "لا تنسَ أذكار النوم قبل الخلود للراحة",
            categoryId = 4,
            enabled = sleepAdhkarEnabled,
            hour = (sleepAdhkarMinuteOfDay / 60).coerceIn(0, 23),
            minute = (sleepAdhkarMinuteOfDay % 60).coerceIn(0, 59)
        )
    )
}

data class PrayerHistoryRecord(
    val dateKey: String,          // YYYY-MM-DD of the prayer's scheduled day
    val prayerKey: String,
    val prayerNameAr: String,
    val prayerTimeMillis: Long,
    val status: PrayerCheckInStatus = PrayerCheckInStatus.UNCONFIRMED,
    val deferCount: Int = 0,
    val snoozedUntilMillis: Long? = null,
    val updatedAtMillis: Long = 0L
) {
    val recordKey: String get() = "${dateKey}_${prayerKey}"
}

data class CompanionRuntimeState(
    val historyByRecordKey: Map<String, PrayerHistoryRecord> = emptyMap(),
    val firedIdempotencyKeys: List<String> = emptyList(),
    val dismissedBannerKeys: List<String> = emptyList(),
    // Non-sensitive internal field diagnostics telemetry
    val lastExecutedEventType: String = "",
    val lastExecutedEventTitle: String = "",
    val lastExecutedEventAtMillis: Long = 0L,
    val lastExecutedOutcome: String = "",
    val lastSchedulingError: String = "",
    val lastSchedulingMode: String = "",
    val lastSchedulingUpdatedAtMillis: Long = 0L,
    val lastAudioError: String = "",
    val lastAudioEventAtMillis: Long = 0L,
    val lastAudioPlaybackMillis: Long = 0L
)

data class ScheduledCompanionAlarm(
    val requestCode: Int,
    val triggerAtMillis: Long,
    val type: CompanionEventType,
    val idempotencyKey: String,
    val dateKey: String,
    val prayerKey: String = "",
    val prayerNameAr: String = "",
    val prayerTimeFormatted: String = "",
    val prayerTimeMillis: Long = 0L,
    val adhkarSlotId: String = "",
    val adhkarCategoryId: Int = 1,
    val dhikrPhraseId: String = "",
    val titleAr: String,
    val messageAr: String,
    val shouldPlayAudio: Boolean,
    val deliveryPolicy: CompanionAlarmDeliveryPolicy = if (
        type == CompanionEventType.RECURRING_DHIKR || type == CompanionEventType.DAILY_ADHKAR
    ) {
        CompanionAlarmDeliveryPolicy.INEXACT_BATTERY_FRIENDLY
    } else {
        CompanionAlarmDeliveryPolicy.EXACT_PRAYER_WINDOW
    }
)

data class CompanionSurfaceEvent(
    val idempotencyKey: String,
    val type: CompanionEventType,
    val dateKey: String,
    val prayerKey: String?,
    val prayerNameAr: String?,
    val prayerTimeMillis: Long?,
    val titleAr: String,
    val messageAr: String,
    val remainingMillis: Long? = null,
    val canSnooze: Boolean = false,
    val adhkarCategoryId: Int? = null
)

data class DailyPrayerSummary(
    val dateKey: String,
    val confirmedCount: Int,
    val skippedCount: Int,
    val deferredCount: Int,
    val unconfirmedCount: Int,
    val totalObligatory: Int = 5,
    val perPrayerStatus: Map<String, PrayerCheckInStatus> = emptyMap()
)

data class WeeklyPrayerSummary(
    val days: List<DailyPrayerSummary>,
    val totalConfirmedInWeek: Int,
    val totalPossibleInWeek: Int = 35
)

interface CompanionAlarmSchedulerPort {
    fun canScheduleExactAlarms(): Boolean
    fun scheduleAlarms(alarms: List<ScheduledCompanionAlarm>, nowMillis: Long)
    fun cancelAllCompanionAlarms()
}
