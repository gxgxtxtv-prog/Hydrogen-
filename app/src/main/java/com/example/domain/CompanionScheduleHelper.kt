package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class LocationPrayerParams(
    val lat: Double = 21.4225,
    val lon: Double = 39.8262,
    val tzOffsetHours: Double = 3.0,
    val calcMethod: Int = 0,
    val asrMadhab: Int = 0,
    val offsets: PrayerOffsets = PrayerOffsets()
)

data class ObligatoryPrayerOccurrence(
    val dateKey: String,
    val prayer: CompanionPrayer,
    val prayerTimeMillis: Long,
    val minuteOfDay: Int,
    val timeFormatted: String
)

object CompanionScheduleHelper {
    const val ONE_MINUTE_MILLIS = 60_000L

    fun formatDateKey(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis))
    }

    fun buildCalendarAtStartOfDay(
        nowMillis: Long,
        dayOffset: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Calendar {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
    }

    fun calculateObligatoryOccurrences(
        nowMillis: Long,
        params: LocationPrayerParams,
        dayOffsets: IntRange = -1..1,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<ObligatoryPrayerOccurrence> {
        val out = mutableListOf<ObligatoryPrayerOccurrence>()
        for (offset in dayOffsets) {
            val dayCal = buildCalendarAtStartOfDay(nowMillis, offset, timeZone)
            val year = dayCal.get(Calendar.YEAR)
            val month = dayCal.get(Calendar.MONTH) + 1
            val day = dayCal.get(Calendar.DAY_OF_MONTH)
            val dateKey = formatDateKey(dayCal.timeInMillis, timeZone)
            val schedule = PrayerCalculator.calculate(
                year = year,
                month = month,
                day = day,
                lat = params.lat,
                lon = params.lon,
                tzOffsetHours = params.tzOffsetHours,
                method = params.calcMethod,
                asrMadhab = params.asrMadhab,
                offsets = params.offsets
            )
            val slots = listOf(
                CompanionPrayer.FAJR to schedule.fajrMinutes,
                CompanionPrayer.DHUHR to schedule.dhuhrMinutes,
                CompanionPrayer.ASR to schedule.asrMinutes,
                CompanionPrayer.MAGHRIB to schedule.maghribMinutes,
                CompanionPrayer.ISHA to schedule.ishaMinutes
            )
            slots.forEach { (prayer, minuteOfDay) ->
                val targetCal = (dayCal.clone() as Calendar).apply {
                    add(Calendar.MINUTE, minuteOfDay)
                }
                out.add(
                    ObligatoryPrayerOccurrence(
                        dateKey = dateKey,
                        prayer = prayer,
                        prayerTimeMillis = targetCal.timeInMillis,
                        minuteOfDay = minuteOfDay,
                        timeFormatted = schedule.formatTime(minuteOfDay)
                    )
                )
            }
        }
        return out.sortedBy { it.prayerTimeMillis }
    }

    fun minuteOfDayAndWeekday(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Int, Int> {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val mod = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val weekday = cal.get(Calendar.DAY_OF_WEEK)
        return mod to weekday
    }

    fun formatDurationRemainingArabic(remainingMillis: Long): String {
        val totalMinutes = ((remainingMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0 && mins > 0 -> "$hours س و$mins د"
            hours > 0 -> "$hours ساعة"
            else -> "$mins دقيقة"
        }
    }
}
