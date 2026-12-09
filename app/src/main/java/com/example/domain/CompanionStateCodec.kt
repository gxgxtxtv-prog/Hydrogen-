package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

@JsonClass(generateAdapter = true)
data class CompanionSettingsJson(
    val companionMasterEnabled: Boolean = true,
    val dhikrEnabled: Boolean = true,
    val dhikrIntervalMinutes: Int = 60,
    val selectedDhikrPhraseId: String = "salawat",
    val dhikrAudioChoice: String = DhikrAudioChoice.SYSTEM_CHIME.name,
    val dhikrActiveStartMinute: Int = 420,
    val dhikrActiveEndMinute: Int = 1320,
    val dhikrActiveDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val prePrayerAudioEnabled: Boolean = true,
    val prePrayerLeadMinutes: Int = 15,
    val prePrayerPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    val postPrayerCheckInEnabled: Boolean = true,
    val postPrayerDelayMinutes: Int = 30,
    val maxDeferralsPerPrayer: Int = 1,
    val defaultSnoozeMinutes: Int = 15,
    val postPrayerPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    val nextPrayerPrepEnabled: Boolean = true,
    val nextPrayerPrepLeadMinutes: Int = 30,
    val nextPrayerPrepPerPrayer: Map<String, Boolean> = CompanionPrayer.entries.associate { it.key to true },
    val morningAdhkarEnabled: Boolean = true,
    val morningAdhkarMinuteOfDay: Int = 390,
    val eveningAdhkarEnabled: Boolean = true,
    val eveningAdhkarMinuteOfDay: Int = 1020,
    val sleepAdhkarEnabled: Boolean = false,
    val sleepAdhkarMinuteOfDay: Int = 1335,
    val reminderVolume: Float = 0.80f,
    val respectSilentMode: Boolean = true,
    val hasCustomDhikrAudio: Boolean = false,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinute: Int = 1380,
    val quietEndMinute: Int = 300,
    val pauseUntilMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PrayerHistoryRecordJson(
    val dateKey: String,
    val prayerKey: String,
    val prayerNameAr: String,
    val prayerTimeMillis: Long,
    val status: String,
    val deferCount: Int = 0,
    val snoozedUntilMillis: Long? = null,
    val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CompanionRuntimeStateJson(
    val history: List<PrayerHistoryRecordJson> = emptyList(),
    val firedIdempotencyKeys: List<String> = emptyList(),
    val dismissedBannerKeys: List<String> = emptyList(),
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

object CompanionStateCodec {
    private val moshi = Moshi.Builder().build()
    private val settingsAdapter = moshi.adapter(CompanionSettingsJson::class.java)
    private val runtimeAdapter = moshi.adapter(CompanionRuntimeStateJson::class.java)

    fun encodeSettings(settings: CompanionSettings): String {
        val dto = CompanionSettingsJson(
            companionMasterEnabled = settings.companionMasterEnabled,
            dhikrEnabled = settings.dhikrEnabled,
            dhikrIntervalMinutes = settings.dhikrIntervalMinutes,
            selectedDhikrPhraseId = settings.selectedDhikrPhraseId,
            dhikrAudioChoice = settings.dhikrAudioChoice.name,
            dhikrActiveStartMinute = settings.dhikrActiveStartMinute,
            dhikrActiveEndMinute = settings.dhikrActiveEndMinute,
            dhikrActiveDays = settings.dhikrActiveDays.sorted(),
            prePrayerAudioEnabled = settings.prePrayerAudioEnabled,
            prePrayerLeadMinutes = settings.prePrayerLeadMinutes,
            prePrayerPerPrayer = settings.prePrayerPerPrayer,
            postPrayerCheckInEnabled = settings.postPrayerCheckInEnabled,
            postPrayerDelayMinutes = settings.postPrayerDelayMinutes,
            maxDeferralsPerPrayer = settings.maxDeferralsPerPrayer,
            defaultSnoozeMinutes = settings.defaultSnoozeMinutes,
            postPrayerPerPrayer = settings.postPrayerPerPrayer,
            nextPrayerPrepEnabled = settings.nextPrayerPrepEnabled,
            nextPrayerPrepLeadMinutes = settings.nextPrayerPrepLeadMinutes,
            nextPrayerPrepPerPrayer = settings.nextPrayerPrepPerPrayer,
            morningAdhkarEnabled = settings.morningAdhkarEnabled,
            morningAdhkarMinuteOfDay = settings.morningAdhkarMinuteOfDay,
            eveningAdhkarEnabled = settings.eveningAdhkarEnabled,
            eveningAdhkarMinuteOfDay = settings.eveningAdhkarMinuteOfDay,
            sleepAdhkarEnabled = settings.sleepAdhkarEnabled,
            sleepAdhkarMinuteOfDay = settings.sleepAdhkarMinuteOfDay,
            reminderVolume = settings.reminderVolume,
            respectSilentMode = settings.respectSilentMode,
            hasCustomDhikrAudio = settings.hasCustomDhikrAudio,
            quietHoursEnabled = settings.quietHoursEnabled,
            quietStartMinute = settings.quietStartMinute,
            quietEndMinute = settings.quietEndMinute,
            pauseUntilMillis = settings.pauseUntilMillis
        )
        return settingsAdapter.toJson(dto)
    }

    fun decodeSettings(raw: String): CompanionSettings {
        if (raw.isBlank()) return CompanionSettings()
        val dto = runCatching { settingsAdapter.fromJson(raw) }.getOrNull() ?: return CompanionSettings()
        val defaultPrayerMap = CompanionPrayer.entries.associate { it.key to true }
        return CompanionSettings(
            companionMasterEnabled = dto.companionMasterEnabled,
            dhikrEnabled = dto.dhikrEnabled,
            dhikrIntervalMinutes = dto.dhikrIntervalMinutes.coerceIn(15, 360),
            selectedDhikrPhraseId = dto.selectedDhikrPhraseId.ifBlank { "salawat" },
            dhikrAudioChoice = runCatching { DhikrAudioChoice.valueOf(dto.dhikrAudioChoice) }
                .getOrDefault(DhikrAudioChoice.SYSTEM_CHIME),
            dhikrActiveStartMinute = dto.dhikrActiveStartMinute.coerceIn(0, 1439),
            dhikrActiveEndMinute = dto.dhikrActiveEndMinute.coerceIn(0, 1439),
            dhikrActiveDays = dto.dhikrActiveDays.filter { it in 1..7 }.toSet().ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) },
            prePrayerAudioEnabled = dto.prePrayerAudioEnabled,
            prePrayerLeadMinutes = dto.prePrayerLeadMinutes.coerceIn(5, 45),
            prePrayerPerPrayer = defaultPrayerMap + dto.prePrayerPerPrayer,
            postPrayerCheckInEnabled = dto.postPrayerCheckInEnabled,
            postPrayerDelayMinutes = dto.postPrayerDelayMinutes.coerceIn(10, 90),
            maxDeferralsPerPrayer = dto.maxDeferralsPerPrayer.coerceIn(0, 3),
            defaultSnoozeMinutes = dto.defaultSnoozeMinutes.coerceIn(5, 30),
            postPrayerPerPrayer = defaultPrayerMap + dto.postPrayerPerPrayer,
            nextPrayerPrepEnabled = dto.nextPrayerPrepEnabled,
            nextPrayerPrepLeadMinutes = dto.nextPrayerPrepLeadMinutes.coerceIn(10, 60),
            nextPrayerPrepPerPrayer = defaultPrayerMap + dto.nextPrayerPrepPerPrayer,
            morningAdhkarEnabled = dto.morningAdhkarEnabled,
            morningAdhkarMinuteOfDay = dto.morningAdhkarMinuteOfDay.coerceIn(0, 1439),
            eveningAdhkarEnabled = dto.eveningAdhkarEnabled,
            eveningAdhkarMinuteOfDay = dto.eveningAdhkarMinuteOfDay.coerceIn(0, 1439),
            sleepAdhkarEnabled = dto.sleepAdhkarEnabled,
            sleepAdhkarMinuteOfDay = dto.sleepAdhkarMinuteOfDay.coerceIn(0, 1439),
            reminderVolume = dto.reminderVolume.coerceIn(0.1f, 1.0f),
            respectSilentMode = dto.respectSilentMode,
            hasCustomDhikrAudio = dto.hasCustomDhikrAudio,
            quietHoursEnabled = dto.quietHoursEnabled,
            quietStartMinute = dto.quietStartMinute.coerceIn(0, 1439),
            quietEndMinute = dto.quietEndMinute.coerceIn(0, 1439),
            pauseUntilMillis = dto.pauseUntilMillis.coerceAtLeast(0L)
        )
    }

    fun encodeRuntimeState(state: CompanionRuntimeState): String {
        val records = state.historyByRecordKey.values
            .sortedByDescending { it.prayerTimeMillis }
            .take(280) // ~56 days of 5 obligatory prayers
            .map {
                PrayerHistoryRecordJson(
                    dateKey = it.dateKey,
                    prayerKey = it.prayerKey,
                    prayerNameAr = it.prayerNameAr,
                    prayerTimeMillis = it.prayerTimeMillis,
                    status = it.status.name,
                    deferCount = it.deferCount,
                    snoozedUntilMillis = it.snoozedUntilMillis,
                    updatedAtMillis = it.updatedAtMillis
                )
            }
        val dto = CompanionRuntimeStateJson(
            history = records,
            firedIdempotencyKeys = state.firedIdempotencyKeys.takeLast(200),
            dismissedBannerKeys = state.dismissedBannerKeys.takeLast(120),
            lastExecutedEventType = state.lastExecutedEventType,
            lastExecutedEventTitle = state.lastExecutedEventTitle,
            lastExecutedEventAtMillis = state.lastExecutedEventAtMillis,
            lastExecutedOutcome = state.lastExecutedOutcome,
            lastSchedulingError = state.lastSchedulingError,
            lastSchedulingMode = state.lastSchedulingMode,
            lastSchedulingUpdatedAtMillis = state.lastSchedulingUpdatedAtMillis,
            lastAudioError = state.lastAudioError,
            lastAudioEventAtMillis = state.lastAudioEventAtMillis,
            lastAudioPlaybackMillis = state.lastAudioPlaybackMillis
        )
        return runtimeAdapter.toJson(dto)
    }

    fun decodeRuntimeState(raw: String): CompanionRuntimeState {
        if (raw.isBlank()) return CompanionRuntimeState()
        val dto = runCatching { runtimeAdapter.fromJson(raw) }.getOrNull() ?: return CompanionRuntimeState()
        val map = linkedMapOf<String, PrayerHistoryRecord>()
        dto.history.forEach { rec ->
            val status = runCatching { PrayerCheckInStatus.valueOf(rec.status) }
                .getOrDefault(PrayerCheckInStatus.UNCONFIRMED)
            val model = PrayerHistoryRecord(
                dateKey = rec.dateKey,
                prayerKey = rec.prayerKey,
                prayerNameAr = rec.prayerNameAr,
                prayerTimeMillis = rec.prayerTimeMillis,
                status = status,
                deferCount = rec.deferCount.coerceAtLeast(0),
                snoozedUntilMillis = rec.snoozedUntilMillis,
                updatedAtMillis = rec.updatedAtMillis
            )
            map[model.recordKey] = model
        }
        return CompanionRuntimeState(
            historyByRecordKey = map,
            firedIdempotencyKeys = dto.firedIdempotencyKeys.distinct(),
            dismissedBannerKeys = dto.dismissedBannerKeys.distinct(),
            lastExecutedEventType = dto.lastExecutedEventType,
            lastExecutedEventTitle = dto.lastExecutedEventTitle,
            lastExecutedEventAtMillis = dto.lastExecutedEventAtMillis,
            lastExecutedOutcome = dto.lastExecutedOutcome,
            lastSchedulingError = dto.lastSchedulingError,
            lastSchedulingMode = dto.lastSchedulingMode,
            lastSchedulingUpdatedAtMillis = dto.lastSchedulingUpdatedAtMillis,
            lastAudioError = dto.lastAudioError,
            lastAudioEventAtMillis = dto.lastAudioEventAtMillis,
            lastAudioPlaybackMillis = dto.lastAudioPlaybackMillis
        )
    }
}
