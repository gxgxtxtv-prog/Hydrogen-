package com.example.domain

import android.os.Build
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import kotlin.math.*

data class CityInfo(
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val tzOffsetHours: Double,
    val recommendedMethod: Int // 0: Umm al-Qura, 1: Egyptian, 2: MWL, 3: ISNA
)

data class PrayerOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
)

data class SacredTimeWindows(
    val imsakMinutes: Int,
    val duhaStartMinutes: Int,
    val duhaEndMinutes: Int,
    val islamicMidnightMinutes: Int,
    val lastThirdStartMinutes: Int,
    val fridayHourStartMinutes: Int,
    val isFriday: Boolean
)

data class MonthlyPrayerDay(
    val dayOfMonth: Int,
    val weekdayAr: String,
    val gregorianShort: String,
    val hijriShort: String,
    val isFriday: Boolean,
    val isToday: Boolean,
    val schedule: DailyPrayerSchedule
)

data class DailyPrayerSchedule(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    fun formatTime(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = m / 60
        val min = m % 60
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (hour24 < 12) "ص" else "م"
        return String.format(Locale.US, "%d:%02d %s", hour12, min, period)
    }

    fun formatTime24(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }

    fun withOffsets(offsets: PrayerOffsets): DailyPrayerSchedule = copy(
        fajrMinutes = fajrMinutes + offsets.fajr,
        sunriseMinutes = sunriseMinutes + offsets.sunrise,
        dhuhrMinutes = dhuhrMinutes + offsets.dhuhr,
        asrMinutes = asrMinutes + offsets.asr,
        maghribMinutes = maghribMinutes + offsets.maghrib,
        ishaMinutes = ishaMinutes + offsets.isha
    )
}

object PrayerCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    val calculationMethods = listOf(
        0 to "أم القرى (مكة المكرمة)",
        1 to "الهيئة المصرية العامة للمساحة",
        2 to "رابطة العالم الإسلامي",
        3 to "الجمعية الإسلامية لأمريكا الشمالية (ISNA)"
    )

    val asrMadhabs = listOf(
        0 to "الجمهور (الشافعي والمالكي والحنبلي)",
        1 to "المذهب الحنفي"
    )

    val curatedCities = listOf(
        CityInfo("مكة المكرمة", "Makkah", "السعودية", 21.4225, 39.8262, 3.0, 0),
        CityInfo("المدينة المنورة", "Madinah", "السعودية", 24.4672, 39.6112, 3.0, 0),
        CityInfo("الرياض", "Riyadh", "السعودية", 24.7136, 46.6753, 3.0, 0),
        CityInfo("جدة", "Jeddah", "السعودية", 21.4858, 39.1925, 3.0, 0),
        CityInfo("القاهرة", "Cairo", "مصر", 30.0444, 31.2357, 2.0, 1),
        CityInfo("الإسكندرية", "Alexandria", "مصر", 31.2001, 29.9187, 2.0, 1),
        CityInfo("دبي", "Dubai", "الإمارات", 25.2048, 55.2708, 4.0, 0),
        CityInfo("أبوظبي", "Abu Dhabi", "الإمارات", 24.4539, 54.3773, 4.0, 0),
        CityInfo("الدوحة", "Doha", "قطر", 25.2854, 51.5310, 3.0, 0),
        CityInfo("الكويت", "Kuwait City", "الكويت", 29.3759, 47.9774, 3.0, 0),
        CityInfo("المنامة", "Manama", "البحرين", 26.2285, 50.5860, 3.0, 0),
        CityInfo("مسقط", "Muscat", "عُمان", 23.5880, 58.3829, 4.0, 0),
        CityInfo("القدس الشريف", "Jerusalem", "فلسطين", 31.7683, 35.2137, 2.0, 1),
        CityInfo("عمّان", "Amman", "الأردن", 31.9454, 35.9284, 3.0, 2),
        CityInfo("بغداد", "Baghdad", "العراق", 33.3152, 44.3661, 3.0, 2),
        CityInfo("دمشق", "Damascus", "سوريا", 33.5138, 36.2765, 3.0, 1),
        CityInfo("بيروت", "Beirut", "لبنان", 33.8938, 35.5018, 2.0, 1),
        CityInfo("صنعاء", "Sanaa", "اليمن", 15.3694, 44.1910, 3.0, 0),
        CityInfo("الرباط", "Rabat", "المغرب", 34.0209, -6.8416, 1.0, 2),
        CityInfo("الدار البيضاء", "Casablanca", "المغرب", 33.5731, -7.5898, 1.0, 2),
        CityInfo("الجزائر", "Algiers", "الجزائر", 36.7538, 3.0588, 1.0, 2),
        CityInfo("تونس", "Tunis", "تونس", 36.8065, 10.1815, 1.0, 2),
        CityInfo("إسطنبول", "Istanbul", "تركيا", 41.0082, 28.9784, 3.0, 2),
        CityInfo("لندن", "London", "المملكة المتحدة", 51.5072, -0.1276, 0.0, 2)
    )

    fun calculate(
        year: Int,
        month: Int, // 1..12
        day: Int,
        lat: Double,
        lon: Double,
        tzOffsetHours: Double,
        method: Int,
        asrMadhab: Int = 0,
        offsets: PrayerOffsets = PrayerOffsets()
    ): DailyPrayerSchedule {
        val jd = julianDate(year, month, day) - lon / (15.0 * 24.0)
        val (decl, eqt) = sunPosition(jd)

        val dhuhrHours = 12.0 + tzOffsetHours - (lon / 15.0) - eqt
        val sunriseHours = dhuhrHours - sunHourAngle(0.8333, lat, decl)
        val sunsetHours = dhuhrHours + sunHourAngle(0.8333, lat, decl)

        val fajrAngle = when (method) {
            0 -> 18.5
            1 -> 19.5
            2 -> 18.0
            else -> 15.0
        }
        val fajrHours = dhuhrHours - sunHourAngle(fajrAngle, lat, decl)

        val shadowFactor = if (asrMadhab == 1) 2.0 else 1.0
        val asrHours = dhuhrHours + asrHourAngle(shadowFactor, lat, decl)

        val ishaHours = when (method) {
            0 -> sunsetHours + 1.5 // Umm al-Qura: 90 min after Maghrib
            1 -> dhuhrHours + sunHourAngle(17.5, lat, decl)
            2 -> dhuhrHours + sunHourAngle(17.0, lat, decl)
            else -> dhuhrHours + sunHourAngle(15.0, lat, decl)
        }

        return DailyPrayerSchedule(
            fajrMinutes = (fajrHours * 60.0).roundToInt(),
            sunriseMinutes = (sunriseHours * 60.0).roundToInt(),
            dhuhrMinutes = (dhuhrHours * 60.0).roundToInt() + 1,
            asrMinutes = (asrHours * 60.0).roundToInt(),
            maghribMinutes = (sunsetHours * 60.0).roundToInt() + 1,
            ishaMinutes = (ishaHours * 60.0).roundToInt()
        ).withOffsets(offsets)
    }

    fun calculateSacredWindows(
        schedule: DailyPrayerSchedule,
        isFriday: Boolean
    ): SacredTimeWindows {
        val nightDuration = ((schedule.fajrMinutes + 1440) - schedule.maghribMinutes).coerceAtLeast(1)
        val islamicMidnight = (schedule.maghribMinutes + nightDuration / 2) % 1440
        val lastThirdStart = (schedule.maghribMinutes + (nightDuration * 2) / 3) % 1440
        return SacredTimeWindows(
            imsakMinutes = ((schedule.fajrMinutes - 10) + 1440) % 1440,
            duhaStartMinutes = schedule.sunriseMinutes + 15,
            duhaEndMinutes = (schedule.dhuhrMinutes - 10).coerceAtLeast(schedule.sunriseMinutes + 20),
            islamicMidnightMinutes = islamicMidnight,
            lastThirdStartMinutes = lastThirdStart,
            fridayHourStartMinutes = (schedule.maghribMinutes - 60).coerceAtLeast(schedule.asrMinutes),
            isFriday = isFriday
        )
    }

    fun calculateMonthlySchedule(
        year: Int,
        month: Int, // 1..12
        lat: Double,
        lon: Double,
        tzOffsetHours: Double,
        method: Int,
        asrMadhab: Int = 0,
        offsets: PrayerOffsets = PrayerOffsets()
    ): List<MonthlyPrayerDay> {
        val todayCal = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val gregMonthsShort = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        return (1..daysInMonth).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val weekday = arabicWeekdays[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
            val isToday = todayCal.get(Calendar.YEAR) == year &&
                (todayCal.get(Calendar.MONTH) + 1) == month &&
                todayCal.get(Calendar.DAY_OF_MONTH) == day
            val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val hijriShort = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val hijri = HijrahDate.from(LocalDate.of(year, month, day))
                val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
                val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
                "$hDay ${hijriMonthsAr.getOrElse(hMonth - 1) { "" }}"
            } else {
                val (_, hMonth, hDay) = gregorianToHijriFallback(year, month, day)
                "$hDay ${hijriMonthsAr.getOrElse(hMonth - 1) { "" }}"
            }
            MonthlyPrayerDay(
                dayOfMonth = day,
                weekdayAr = weekday,
                gregorianShort = "$day ${gregMonthsShort.getOrElse(month - 1) { "" }}",
                hijriShort = hijriShort,
                isFriday = isFriday,
                isToday = isToday,
                schedule = calculate(
                    year = year,
                    month = month,
                    day = day,
                    lat = lat,
                    lon = lon,
                    tzOffsetHours = tzOffsetHours,
                    method = method,
                    asrMadhab = asrMadhab,
                    offsets = offsets
                )
            )
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d

        val ra = deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        return decl to eqt
    }

    private fun sunHourAngle(angle: Double, lat: Double, decl: Double): Double {
        val num = -sin(rad(angle)) - sin(rad(lat)) * sin(rad(decl))
        val den = cos(rad(lat)) * cos(rad(decl))
        val cosVal = (num / den).coerceIn(-1.0, 1.0)
        return deg(acos(cosVal)) / 15.0
    }

    private fun asrHourAngle(factor: Double, lat: Double, decl: Double): Double {
        val angle = -deg(atan(1.0 / (factor + tan(rad(abs(lat - decl))))))
        return sunHourAngle(angle, lat, decl)
    }

    private fun rad(d: Double) = d * PI / 180.0
    private fun deg(r: Double) = r * 180.0 / PI
    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)

    /**
     * Returns Qibla bearing in degrees clockwise from True North (0..360)
     */
    fun calculateQiblaBearing(lat: Double, lon: Double): Double {
        val lat1 = rad(lat)
        val lon1 = rad(lon)
        val lat2 = rad(KAABA_LAT)
        val lon2 = rad(KAABA_LON)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return fixAngle(deg(atan2(y, x)))
    }

    /**
     * Returns great-circle distance to Kaaba in kilometers
     */
    fun calculateDistanceToKaabaKm(lat: Double, lon: Double): Int {
        val r = 6371.0
        val dLat = rad(KAABA_LAT - lat)
        val dLon = rad(KAABA_LON - lon)
        val a = sin(dLat / 2).pow(2) + cos(rad(lat)) * cos(rad(KAABA_LAT)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).roundToInt()
    }

    private val hijriMonthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val arabicWeekdays = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    fun getFormattedDates(): Pair<String, String> {
        val cal = Calendar.getInstance()
        val weekday = arabicWeekdays[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val hijriStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hijri = HijrahDate.from(LocalDate.of(year, month, day))
            val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
            val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
            val hYear = hijri.get(ChronoField.YEAR_OF_ERA)
            val monthName = hijriMonthsAr.getOrElse(hMonth - 1) { "" }
            "$weekday $hDay $monthName $hYear هـ"
        } else {
            val (hYear, hMonth, hDay) = gregorianToHijriFallback(year, month, day)
            val monthName = hijriMonthsAr.getOrElse(hMonth - 1) { "" }
            "$weekday $hDay $monthName $hYear هـ"
        }

        val gregMonthsAr = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        val gregStr = "$day ${gregMonthsAr[month - 1]} $year م"
        return hijriStr to gregStr
    }

    private fun gregorianToHijriFallback(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        val jd = julianDate(year, month, day).toInt()
        val l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val m = (24 * l3) / 709
        val d = l3 - (709 * m) / 24
        val y = 30 * n + j - 30
        return Triple(y, m, d)
    }

    fun formatMinutes12(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = m / 60
        val min = m % 60
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (hour24 < 12) "ص" else "م"
        return String.format(Locale.US, "%d:%02d %s", hour12, min, period)
    }
}
