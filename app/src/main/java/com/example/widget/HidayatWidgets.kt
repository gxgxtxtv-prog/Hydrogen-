package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.HidayatApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.AdhanCatalog
import com.example.domain.KhatmaPlannerEngine
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerOffsets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PrayerTimesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HidayatWidgetUpdater.updatePrayerWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }
}

class AzkarDailyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HidayatWidgetUpdater.updateAzkarWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }
}

class QuickActionsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HidayatWidgetUpdater.updateQuickHubWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }
}

object HidayatWidgetUpdater {

    private data class WidgetSnapshot(
        val cityName: String,
        val hijriDate: String,
        val nextKey: String,
        val nextName: String,
        val nextTime: String,
        val remainingText: String,
        val preAdhanEnabled: Boolean,
        val preAdhanMinutes: Int,
        val notificationsEnabled: Boolean,
        val muezzinName: String,
        val fajr: String,
        val dhuhr: String,
        val asr: String,
        val maghrib: String,
        val isha: String,
        val lastMushafPage: Int,
        val khatmaActive: Boolean,
        val khatmaPagesToday: Int,
        val khatmaDailyQuota: Int,
        val khatmaStreakDays: Int
    )

    suspend fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val prayerIds = manager.getAppWidgetIds(ComponentName(context, PrayerTimesWidgetProvider::class.java))
        val azkarIds = manager.getAppWidgetIds(ComponentName(context, AzkarDailyWidgetProvider::class.java))
        val quickIds = manager.getAppWidgetIds(ComponentName(context, QuickActionsWidgetProvider::class.java))

        if (prayerIds.isEmpty() && azkarIds.isEmpty() && quickIds.isEmpty()) return
        val snapshot = loadSnapshot(context)
        if (prayerIds.isNotEmpty()) updatePrayerWidgetsWithSnapshot(context, manager, prayerIds, snapshot)
        if (azkarIds.isNotEmpty()) updateAzkarWidgetsWithSnapshot(context, manager, azkarIds, snapshot)
        if (quickIds.isNotEmpty()) updateQuickHubWidgetsWithSnapshot(context, manager, quickIds, snapshot)
    }

    suspend fun updatePrayerWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val snapshot = loadSnapshot(context)
        updatePrayerWidgetsWithSnapshot(context, manager, ids, snapshot)
    }

    suspend fun updateAzkarWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val snapshot = loadSnapshot(context)
        updateAzkarWidgetsWithSnapshot(context, manager, ids, snapshot)
    }

    suspend fun updateQuickHubWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val snapshot = loadSnapshot(context)
        updateQuickHubWidgetsWithSnapshot(context, manager, ids, snapshot)
    }

    fun requestPinWidget(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return manager.requestPinAppWidget(provider, null, null)
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val app = context.applicationContext as? HidayatApplication
        val prefs = app?.preferences
        val city = prefs?.selectedCity?.first() ?: "مكة المكرمة"
        val lat = prefs?.cityLat?.first() ?: 21.4225
        val lon = prefs?.cityLon?.first() ?: 39.8262
        val tz = prefs?.cityTz?.first() ?: 3.0
        val method = prefs?.calcMethod?.first() ?: 0
        val asrMadhab = prefs?.asrMadhab?.first() ?: 0
        val offsets = prefs?.prayerOffsets?.first() ?: PrayerOffsets()
        val preEnabled = prefs?.preAdhanEnabled?.first() ?: true
        val preMins = prefs?.preAdhanMinutes?.first() ?: 10
        val notifEnabled = prefs?.notificationsEnabled?.first() ?: true
        val muezzinId = prefs?.muezzinId?.first() ?: "alafasy"

        val cal = Calendar.getInstance()
        val schedule = PrayerCalculator.calculate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            lat = lat,
            lon = lon,
            tzOffsetHours = tz,
            method = method,
            asrMadhab = asrMadhab,
            offsets = offsets
        )
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val obligatory = listOf(
            Triple("fajr", "الفجر", schedule.fajrMinutes),
            Triple("dhuhr", "الظهر", schedule.dhuhrMinutes),
            Triple("asr", "العصر", schedule.asrMinutes),
            Triple("maghrib", "المغرب", schedule.maghribMinutes),
            Triple("isha", "العشاء", schedule.ishaMinutes)
        )
        val next = obligatory.firstOrNull { it.third > nowMinutes } ?: obligatory.first()
        val remainingMins = if (next.third > nowMinutes) {
            next.third - nowMinutes
        } else {
            (24 * 60 - nowMinutes) + next.third
        }
        val remH = remainingMins / 60
        val remM = remainingMins % 60
        val remainingText = if (remH > 0) {
            String.format(Locale.US, "بعد %d س %02d د", remH, remM)
        } else {
            "بعد $remM دقيقة"
        }

        val lastMushafPage = (prefs?.lastMushafPage?.first() ?: 1).coerceIn(1, 604)
        val khatmaActive = prefs?.khatmaActive?.first() ?: true
        val khatmaTargetDays = (prefs?.khatmaTargetDays?.first() ?: 30).coerceIn(7, 365)
        val rawPagesToday = prefs?.khatmaPagesToday?.first() ?: 0
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        val khatmaTodayDate = prefs?.khatmaTodayDate?.first() ?: ""
        val khatmaPagesToday = if (khatmaTodayDate == todayStr) rawPagesToday else 0
        val khatmaStreakDays = prefs?.khatmaStreakDays?.first() ?: 0
        val khatmaDailyQuota = KhatmaPlannerEngine.calculateDailyQuota(khatmaTargetDays)

        val (hijri, _) = PrayerCalculator.getFormattedDates()
        return WidgetSnapshot(
            cityName = city,
            hijriDate = hijri,
            nextKey = next.first,
            nextName = next.second,
            nextTime = schedule.formatTime(next.third),
            remainingText = remainingText,
            preAdhanEnabled = preEnabled,
            preAdhanMinutes = preMins,
            notificationsEnabled = notifEnabled,
            muezzinName = AdhanCatalog.findMuezzin(muezzinId).nameAr,
            fajr = schedule.formatTime(schedule.fajrMinutes),
            dhuhr = schedule.formatTime(schedule.dhuhrMinutes),
            asr = schedule.formatTime(schedule.asrMinutes),
            maghrib = schedule.formatTime(schedule.maghribMinutes),
            isha = schedule.formatTime(schedule.ishaMinutes),
            lastMushafPage = lastMushafPage,
            khatmaActive = khatmaActive,
            khatmaPagesToday = khatmaPagesToday,
            khatmaDailyQuota = khatmaDailyQuota,
            khatmaStreakDays = khatmaStreakDays
        )
    }

    private fun updatePrayerWidgetsWithSnapshot(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        s: WidgetSnapshot
    ) {
        val statusText = buildString {
            if (s.preAdhanEnabled && s.preAdhanMinutes > 0) {
                append("تنبيه مسبق قبل ${s.preAdhanMinutes} د")
            } else {
                append("تنبيه مسبق معطّل")
            }
            append(" • ")
            append(if (s.notificationsEnabled) s.muezzinName else "الأذان متوقف")
        }

        val openAdhan = createTabPendingIntent(context, "adhan", 1001)
        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)
            views.setTextViewText(R.id.widget_city_name, s.cityName)
            views.setTextViewText(R.id.widget_hijri_date, s.hijriDate)
            views.setTextViewText(R.id.widget_next_prayer_title, "القادمة: ${s.nextName} • ${s.nextTime}")
            views.setTextViewText(R.id.widget_pre_adhan_status, statusText)
            views.setTextViewText(R.id.widget_next_remaining, s.remainingText)

            views.setTextViewText(R.id.widget_time_fajr, s.fajr)
            views.setTextViewText(R.id.widget_time_dhuhr, s.dhuhr)
            views.setTextViewText(R.id.widget_time_asr, s.asr)
            views.setTextViewText(R.id.widget_time_maghrib, s.maghrib)
            views.setTextViewText(R.id.widget_time_isha, s.isha)

            val cols = mapOf(
                "fajr" to R.id.widget_col_fajr,
                "dhuhr" to R.id.widget_col_dhuhr,
                "asr" to R.id.widget_col_asr,
                "maghrib" to R.id.widget_col_maghrib,
                "isha" to R.id.widget_col_isha
            )
            cols.forEach { (key, colId) ->
                val bgRes = if (key == s.nextKey) R.drawable.widget_bg_tile_active else R.drawable.widget_bg_tile
                views.setInt(colId, "setBackgroundResource", bgRes)
            }

            views.setOnClickPendingIntent(R.id.widget_prayer_root, openAdhan)
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun updateAzkarWidgetsWithSnapshot(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        s: WidgetSnapshot
    ) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val (badge, quote, source) = when {
            hour in 4..11 -> Triple(
                "أذكار الصباح وإشراقة اليوم",
                "«أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ»",
                "حصن المسلم • اضغط لمتابعة أذكار الصباح"
            )
            hour in 12..16 -> Triple(
                "آية وتدبّر اليوم",
                "«أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ»",
                "سورة الرعد • آية ٢٨ • اضغط لفتح الأذكار"
            )
            hour in 17..20 -> Triple(
                "أذكار المساء المباركة",
                "«أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ هَذِهِ اللَّيْلَةِ»",
                "حصن المسلم • اضغط لمتابعة أذكار المساء"
            )
            else -> Triple(
                "سكينة الليل وأذكار النوم",
                "«بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا»",
                "حصن المسلم • اضغط لفتح أذكار النوم"
            )
        }
        val openAzkar = createTabPendingIntent(context, "azkar", 1002)
        val liveSource = if (s.khatmaActive) {
            "ورد اليوم: ${s.khatmaPagesToday}/${s.khatmaDailyQuota} ص • سلسلة ${s.khatmaStreakDays} ي • ص ${s.lastMushafPage}"
        } else {
            source
        }
        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_azkar_daily)
            views.setTextViewText(R.id.widget_azkar_badge, badge)
            views.setTextViewText(R.id.widget_azkar_hijri, s.hijriDate)
            views.setTextViewText(R.id.widget_azkar_text, quote)
            views.setTextViewText(R.id.widget_azkar_source, liveSource)
            views.setOnClickPendingIntent(R.id.widget_azkar_root, openAzkar)
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun updateQuickHubWidgetsWithSnapshot(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        s: WidgetSnapshot
    ) {
        val openAdhan = createTabPendingIntent(context, "adhan", 1003)
        val openMushaf = createDeepLinkPendingIntent(
            context,
            "hidayat://open/mushaf?page=${s.lastMushafPage}",
            1004
        )
        val openAzkar = createTabPendingIntent(context, "azkar", 1005)
        val openQibla = createTabPendingIntent(context, "qibla", 1006)

        val headerLine = if (s.khatmaActive && s.khatmaDailyQuota > 0) {
            "${s.nextName} ${s.nextTime} (${s.remainingText}) • ورد ${s.khatmaPagesToday}/${s.khatmaDailyQuota}"
        } else {
            "القادمة: ${s.nextName} • ${s.nextTime} (${s.remainingText})"
        }
        val mushafBtnText = if (s.lastMushafPage > 1) "ص ${s.lastMushafPage}" else "المصحف"

        ids.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_hub)
            views.setTextViewText(R.id.widget_quick_next_prayer, headerLine)
            views.setTextViewText(R.id.widget_btn_mushaf, mushafBtnText)
            views.setOnClickPendingIntent(R.id.widget_btn_adhan, openAdhan)
            views.setOnClickPendingIntent(R.id.widget_btn_mushaf, openMushaf)
            views.setOnClickPendingIntent(R.id.widget_btn_azkar, openAzkar)
            views.setOnClickPendingIntent(R.id.widget_btn_qibla, openQibla)
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun createDeepLinkPendingIntent(
        context: Context,
        uriString: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString), context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createTabPendingIntent(context: Context, tabName: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", tabName)
            if (tabName == "adhan") putExtra("open_adhan", true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
