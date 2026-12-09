package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.MainActivity
import com.example.R
import com.example.domain.AdhanCacheManager
import com.example.domain.AdhanCatalog
import com.example.domain.AdhanCatalogRepository
import com.example.domain.PreAdhanAudioManager
import com.example.domain.PrayerAlertMode
import com.example.notifications.CompanionAudioManager
import com.example.notifications.PrayerNotificationHelper
import com.example.ui.AdhanAlertLauncher
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AdhanPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlayingDua: Boolean = false,
    val isPreReminder: Boolean = false,
    val showAfterAdhanDuaCard: Boolean = false,
    val activeVoiceId: String = "",
    val prayerKey: String = "",
    val prayerName: String = "",
    val prayerTime: String = "",
    val muezzinName: String = "",
    val sourceLabel: String = "",
    val isPreview: Boolean = false,
    val errorMessage: String? = null
)

object AdhanPlaybackBus {
    private val _state = MutableStateFlow(AdhanPlaybackState())
    val state: StateFlow<AdhanPlaybackState> = _state.asStateFlow()

    internal fun update(newState: AdhanPlaybackState) {
        _state.value = newState
    }

    fun dismissAfterAdhanDuaCard() {
        _state.value = _state.value.copy(showAfterAdhanDuaCard = false)
    }

    internal fun clearAll() {
        _state.value = AdhanPlaybackState()
    }
}

class AdhanAudioService : Service() {

    companion object {
        private const val TAG = "AdhanAudioService"
        const val ACTION_PLAY = "com.example.action.PLAY_ADHAN"
        const val ACTION_PLAY_SHAARAWY_DUA = "com.example.action.PLAY_SHAARAWY_DUA"
        const val ACTION_PLAY_PRE_ADHAN = "com.example.action.PLAY_PRE_ADHAN"
        const val ACTION_STOP = "com.example.action.STOP_ADHAN"

        private const val EXTRA_PRAYER_KEY = "extra_prayer_key"
        private const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        private const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        private const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        private const val EXTRA_ALERT_MODE = "extra_alert_mode"
        private const val EXTRA_VOLUME = "extra_volume"
        private const val EXTRA_RESPECT_SILENT = "extra_respect_silent"
        private const val EXTRA_IS_PREVIEW = "extra_is_preview"
        private const val EXTRA_PLAY_DUA_AFTER = "extra_play_dua_after"
        private const val EXTRA_SHOW_OVERLAY = "extra_show_overlay"
        private const val EXTRA_PRE_MINUTES = "extra_pre_minutes"

        const val LIVE_NOTIFICATION_ID = 4100

        fun startAdhan(
            context: Context,
            prayerName: String,
            prayerTime: String,
            muezzinId: String,
            alertMode: Int,
            volume: Float,
            respectSilentMode: Boolean,
            isPreview: Boolean = false,
            playDuaAfterAdhan: Boolean = false,
            showOverlay: Boolean = !isPreview,
            prayerKey: String = ""
        ) {
            val intent = Intent(context, AdhanAudioService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_PRAYER_KEY, prayerKey)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_PRAYER_TIME, prayerTime)
                putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(EXTRA_ALERT_MODE, alertMode)
                putExtra(EXTRA_VOLUME, volume)
                putExtra(EXTRA_RESPECT_SILENT, respectSilentMode)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
                putExtra(EXTRA_PLAY_DUA_AFTER, playDuaAfterAdhan)
                putExtra(EXTRA_SHOW_OVERLAY, showOverlay)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startPreAdhanReminder(
            context: Context,
            prayerKey: String,
            prayerName: String,
            prayerTime: String,
            preMinutes: Int,
            volume: Float,
            respectSilentMode: Boolean,
            isPreview: Boolean = false,
            showOverlay: Boolean = !isPreview
        ) {
            val intent = Intent(context, AdhanAudioService::class.java).apply {
                action = ACTION_PLAY_PRE_ADHAN
                putExtra(EXTRA_PRAYER_KEY, prayerKey)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_PRAYER_TIME, prayerTime)
                putExtra(EXTRA_PRE_MINUTES, preMinutes)
                putExtra(EXTRA_VOLUME, volume)
                putExtra(EXTRA_RESPECT_SILENT, respectSilentMode)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
                putExtra(EXTRA_SHOW_OVERLAY, showOverlay)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startShaarawyDua(
            context: Context,
            prayerName: String = "دعاء ما بعد الأذان",
            volume: Float = 0.90f
        ) {
            val intent = Intent(context, AdhanAudioService::class.java).apply {
                action = ACTION_PLAY_SHAARAWY_DUA
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_VOLUME, volume)
                putExtra(EXTRA_IS_PREVIEW, true)
                putExtra(EXTRA_RESPECT_SILENT, false)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopAdhan(context: Context) {
            AdhanPlaybackBus.clearAll()
            try {
                context.stopService(Intent(context, AdhanAudioService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var exoPlayer: ExoPlayer? = null
    private var fadeJob: Job? = null
    private var takbirCutoffJob: Job? = null
    private var bufferingTimeoutJob: Job? = null
    private var resolveJob: Job? = null
    private var shaarawyPrecacheJob: Job? = null
    private var serviceWakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent.action == ACTION_STOP) {
            stopAllAudioAndSelf()
            return START_NOT_STICKY
        }

        val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY) ?: ""
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
        val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID) ?: "alafasy"
        val alertModeCode = intent.getIntExtra(EXTRA_ALERT_MODE, PrayerAlertMode.FULL_ADHAN.code)
        val targetVolume = intent.getFloatExtra(EXTRA_VOLUME, 0.90f).coerceIn(0.25f, 1f)
        val respectSilent = intent.getBooleanExtra(EXTRA_RESPECT_SILENT, true)
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val playDuaAfterAdhan = intent.getBooleanExtra(EXTRA_PLAY_DUA_AFTER, false)
        val showOverlay = intent.getBooleanExtra(EXTRA_SHOW_OVERLAY, !isPreview)
        val preMinutes = intent.getIntExtra(EXTRA_PRE_MINUTES, 10)

        PrayerNotificationHelper.ensureChannels(this)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

        if (intent.action == ACTION_PLAY_SHAARAWY_DUA) {
            val duaNotif = buildLiveNotification(
                title = "دعاء ما بعد الأذان",
                subtitle = "بصوت الشيخ محمد متولي الشعراوي",
                bigBody = AdhanCatalog.AFTER_ADHAN_DUA,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = "الشيخ محمد متولي الشعراوي",
                isPreReminder = false,
                preMinutes = 0,
                withFullScreenIntent = showOverlay
            )
            ServiceCompat.startForeground(this, LIVE_NOTIFICATION_ID, duaNotif, fgType)
            acquireWakeLock(120_000L)
            stopCurrentPlayersOnly()
            startShaarawyDuaSequence(
                prayerName = prayerName,
                prayerTime = prayerTime,
                targetVolume = targetVolume,
                useAlarmStream = false,
                isPreview = isPreview
            )
            return START_NOT_STICKY
        }

        if (intent.action == ACTION_PLAY_PRE_ADHAN) {
            val announcementTitle = PreAdhanAudioManager.displayAnnouncementForPrayer(prayerKey, prayerName)
            val preNotif = buildLiveNotification(
                title = announcementTitle,
                subtitle = "تبقى $preMinutes دقيقة على أذان $prayerName ($prayerTime) — استعد وتوضأ",
                bigBody = "$announcementTitle ($prayerTime). حان وقت الاستعداد والوضوء قبل دخول الوقت.",
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = announcementTitle,
                isPreReminder = true,
                preMinutes = preMinutes,
                withFullScreenIntent = showOverlay
            )
            ServiceCompat.startForeground(this, LIVE_NOTIFICATION_ID, preNotif, fgType)
            stopCurrentPlayersOnly()

            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val callActive = !isPreview && CompanionAudioManager.isCallOrVoiceActive(am)
            val ringerBlocked = !isPreview && respectSilent &&
                (am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL) != AudioManager.RINGER_MODE_NORMAL
            if (callActive || ringerBlocked) {
                PrayerNotificationHelper.showPrayerNotification(
                    context = this,
                    prayerName = prayerName,
                    timeText = "تبقى $preMinutes دقيقة على أذان $prayerName ($prayerTime) — استعد وتوضأ",
                    notificationId = 998,
                    isPreReminder = true,
                    prayerKey = prayerKey,
                    withFullScreenOverlay = false
                )
                stopAllAudioAndSelf()
                return START_NOT_STICKY
            }

            acquireWakeLock(35_000L)
            if (showOverlay) {
                AdhanAlertLauncher.launchIfOverlayAllowed(
                    context = this,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    muezzinName = announcementTitle,
                    isPreReminder = true,
                    preMinutes = preMinutes,
                    forceTry = isPreview
                )
            }

            playHumanPreAdhanAudio(
                prayerKey = prayerKey,
                prayerName = prayerName,
                prayerTime = prayerTime,
                preMinutes = preMinutes,
                announcementTitle = announcementTitle,
                targetVolume = targetVolume,
                respectSilent = respectSilent,
                isPreview = isPreview
            )
            return START_NOT_STICKY
        }

        AdhanCatalogRepository.loadPersistedIndex(this)
        val voice = AdhanCatalog.findMuezzin(muezzinId)
        val notification = buildLiveNotification(
            title = "الأذان: $prayerName" + if (prayerTime.isNotBlank()) " • $prayerTime" else "",
            subtitle = "${voice.nameAr} • حيّ على الصلاة، حيّ على الفلاح",
            bigBody = "${voice.nameAr} — حيّ على الصلاة، حيّ على الفلاح.",
            prayerName = prayerName,
            prayerTime = prayerTime,
            muezzinName = voice.nameAr,
            isPreReminder = false,
            preMinutes = 0,
            withFullScreenIntent = showOverlay || !isPreview
        )
        ServiceCompat.startForeground(this, LIVE_NOTIFICATION_ID, notification, fgType)

        // Check phone silent/vibrate mode or active call unless manual preview
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        val callActive = !isPreview && CompanionAudioManager.isCallOrVoiceActive(audioManager)
        val silentBlocked = !isPreview && respectSilent && ringerMode != AudioManager.RINGER_MODE_NORMAL
        if (callActive || silentBlocked) {
            val reason = if (callActive) "مكالمة نشطة" else "الوضع الصامت مفعّل"
            PrayerNotificationHelper.showPrayerNotification(
                context = this,
                prayerName = prayerName,
                timeText = "$prayerTime • $reason",
                notificationId = 4105,
                prayerKey = prayerKey,
                withFullScreenOverlay = false
            )
            stopAllAudioAndSelf()
            return START_NOT_STICKY
        }

        val wakeCeilingMs = if (PrayerAlertMode.fromCode(alertModeCode) == PrayerAlertMode.SHORT_TAKBIR && !playDuaAfterAdhan) {
            45_000L
        } else {
            180_000L
        }
        acquireWakeLock(wakeCeilingMs)

        if (showOverlay) {
            AdhanAlertLauncher.launchIfOverlayAllowed(
                context = this,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = voice.nameAr,
                isPreReminder = false,
                forceTry = isPreview
            )
        }

        stopCurrentPlayersOnly()
        AdhanCacheManager.invalidateLegacyCacheIfNeeded(this)

        val cachedFile = AdhanCacheManager.getCachedFile(this, voice.id)
        val alertMode = PrayerAlertMode.fromCode(alertModeCode)
        val isShortTakbir = alertMode == PrayerAlertMode.SHORT_TAKBIR
        val useAlarmStream = !isPreview && !respectSilent

        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = true,
                isBuffering = cachedFile == null,
                isPlayingDua = false,
                isPreReminder = false,
                showAfterAdhanDuaCard = false,
                activeVoiceId = voice.id,
                prayerKey = prayerKey,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = voice.nameAr,
                sourceLabel = if (cachedFile != null) {
                    if (isShortTakbir) "تكبيرة افتتاحية بصوت الشيخ (أوفلاين) ✓" else "أذان أصلي أوفلاين ✓"
                } else {
                    "جاري تجهيز تسجيل ${voice.nameAr}..."
                },
                isPreview = isPreview
            )
        )

        if (playDuaAfterAdhan && AdhanCacheManager.getCachedShaarawyDuaFile(this) == null) {
            shaarawyPrecacheJob?.cancel()
            shaarawyPrecacheJob = serviceScope.launch(Dispatchers.IO) {
                AdhanCacheManager.precacheShaarawyDua(this@AdhanAudioService)
            }
        }

        resolveJob = serviceScope.launch {
            val resolvedRemoteUrl = when {
                voice.streamUrl.isNotBlank() -> voice.streamUrl
                cachedFile == null -> withTimeoutOrNull(12_000L) {
                    AdhanCatalogRepository.resolveUrlForVoice(this@AdhanAudioService, voice)
                }
                else -> null
            }

            val urls = buildList {
                if (cachedFile != null) add(Uri.fromFile(cachedFile).toString())
                if (!resolvedRemoteUrl.isNullOrBlank()) add(resolvedRemoteUrl)
                if (voice.fallbackUrl.isNotBlank()) add(voice.fallbackUrl)
            }.distinct()

            if (urls.isEmpty()) {
                handleUnplayableAdhan(
                    voiceId = voice.id,
                    prayerKey = prayerKey,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    muezzinName = voice.nameAr,
                    isPreview = isPreview,
                    errorMsg = "لم يتم العثور على تسجيل متاح لـ ${voice.nameAr} حاليًا — تأكد من الإنترنت أو اختر مؤذنًا جاهزًا للتشغيل المباشر"
                )
            } else {
                playMuezzinStreamWithFallback(
                    voiceId = voice.id,
                    urls = urls,
                    index = 0,
                    prayerKey = prayerKey,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    muezzinName = voice.nameAr,
                    isCached = cachedFile != null,
                    isShortTakbir = isShortTakbir,
                    targetVolume = targetVolume,
                    useAlarmStream = useAlarmStream,
                    isPreview = isPreview,
                    playDuaAfterAdhan = playDuaAfterAdhan
                )
            }
        }

        return START_NOT_STICKY
    }

    /**
     * Plays ONLY genuine pre-recorded human audio for the exact prayer ("اقتربت صلاة الفجر/الظهر/العصر/المغرب/العشاء")
     * or falls back cleanly to standard system notification tone — ZERO synthesized music & ZERO AI TTS!
     */
    @OptIn(UnstableApi::class)
    private fun playHumanPreAdhanAudio(
        prayerKey: String,
        prayerName: String,
        prayerTime: String,
        preMinutes: Int,
        announcementTitle: String,
        targetVolume: Float,
        respectSilent: Boolean,
        isPreview: Boolean
    ) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerNormal = (am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL) == AudioManager.RINGER_MODE_NORMAL
        if (!isPreview && respectSilent && !ringerNormal) {
            stopAllAudioAndSelf()
            return
        }

        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = true,
                isBuffering = PreAdhanAudioManager.getCachedAudioFile(this, prayerKey) == null,
                isPlayingDua = false,
                isPreReminder = true,
                showAfterAdhanDuaCard = false,
                activeVoiceId = "pre_$prayerKey",
                prayerKey = prayerKey,
                prayerName = announcementTitle,
                prayerTime = prayerTime,
                muezzinName = announcementTitle,
                sourceLabel = "جاري تجهيز النداء البشري...",
                isPreview = isPreview
            )
        )

        resolveJob = serviceScope.launch {
            val humanFile = PreAdhanAudioManager.getCachedAudioFile(this@AdhanAudioService, prayerKey)
                ?: withTimeoutOrNull(8_000L) {
                    PreAdhanAudioManager.fetchHumanAudioFromArchive(this@AdhanAudioService, prayerKey).getOrNull()
                }

            if (humanFile != null) {
                AdhanPlaybackBus.update(
                    AdhanPlaybackState(
                        isPlaying = true,
                        isBuffering = false,
                        isPlayingDua = false,
                        isPreReminder = true,
                        showAfterAdhanDuaCard = false,
                        activeVoiceId = "pre_$prayerKey",
                        prayerKey = prayerKey,
                        prayerName = announcementTitle,
                        prayerTime = prayerTime,
                        muezzinName = "نداء بشري مسجّل: $announcementTitle",
                        sourceLabel = "ملف صوتي بشري محفوظ ✓",
                        isPreview = isPreview
                    )
                )
                val attrs = AudioAttributes.Builder()
                    .setUsage(if (!isPreview && !respectSilent) C.USAGE_ALARM else C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build()
                val player = ExoPlayer.Builder(this@AdhanAudioService)
                    .setAudioAttributes(attrs, true)
                    .setLoadControl(buildLeanLoadControl())
                    .build()
                exoPlayer = player
                player.volume = targetVolume
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            stopAllAudioAndSelf()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        finishPreAdhanWithSystemNotice(prayerKey, prayerName, prayerTime, preMinutes, announcementTitle, isPreview)
                    }
                })
                player.setMediaItem(MediaItem.fromUri(Uri.fromFile(humanFile)))
                player.prepare()
                player.play()
            } else {
                finishPreAdhanWithSystemNotice(prayerKey, prayerName, prayerTime, preMinutes, announcementTitle, isPreview)
            }
        }
    }

    private fun finishPreAdhanWithSystemNotice(
        prayerKey: String,
        prayerName: String,
        prayerTime: String,
        preMinutes: Int,
        announcementTitle: String,
        isPreview: Boolean
    ) {
        stopCurrentPlayersOnly()
        PrayerNotificationHelper.showPrayerNotification(
            context = this,
            prayerName = prayerName,
            timeText = "تبقى $preMinutes دقيقة على أذان $prayerName ($prayerTime) — استعد وتوضأ",
            notificationId = 998,
            isPreReminder = true,
            prayerKey = prayerKey,
            withFullScreenOverlay = false
        )
        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = false,
                isBuffering = false,
                isPlayingDua = false,
                isPreReminder = true,
                showAfterAdhanDuaCard = false,
                activeVoiceId = "pre_$prayerKey",
                prayerKey = prayerKey,
                prayerName = announcementTitle,
                prayerTime = prayerTime,
                muezzinName = announcementTitle,
                sourceLabel = "إشعار تنبيه اقتراب الصلاة",
                isPreview = isPreview,
                errorMessage = "لا يوجد ملف نداء بشري محفوظ لـ «$announcementTitle» — يمكنك ربط ملف MP3 بشري أو جلبه من الأرشيف في استوديو الأذان"
            )
        )
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @OptIn(UnstableApi::class)
    private fun playMuezzinStreamWithFallback(
        voiceId: String,
        urls: List<String>,
        index: Int,
        prayerKey: String,
        prayerName: String,
        prayerTime: String,
        muezzinName: String,
        isCached: Boolean,
        isShortTakbir: Boolean,
        targetVolume: Float,
        useAlarmStream: Boolean,
        isPreview: Boolean,
        playDuaAfterAdhan: Boolean
    ) {
        if (index >= urls.size) {
            handleUnplayableAdhan(
                voiceId = voiceId,
                prayerKey = prayerKey,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = muezzinName,
                isPreview = isPreview,
                errorMsg = "تعذر تشغيل صوت $muezzinName الآن — تحقق من الإنترنت أو قم بتنزيل الصوت أوفلاين"
            )
            return
        }

        val currentUrl = urls[index]
        val isLocal = currentUrl.startsWith("file://")
        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = true,
                isBuffering = !isLocal,
                isPlayingDua = false,
                isPreReminder = false,
                showAfterAdhanDuaCard = false,
                activeVoiceId = voiceId,
                prayerKey = prayerKey,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = muezzinName,
                sourceLabel = if (isLocal || isCached) "أذان أصلي محفوظ أوفلاين ✓" else "جاري تشغيل صوت المؤذن...",
                isPreview = isPreview
            )
        )

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(if (useAlarmStream) C.USAGE_ALARM else C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14; Mobile) Hidayat/2.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(16_000)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setLoadControl(buildLeanLoadControl())
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        exoPlayer = player

        player.volume = if (isPreview || isLocal) targetVolume else (targetVolume * 0.65f).coerceAtLeast(0.45f)

        bufferingTimeoutJob?.cancel()
        if (!isLocal) {
            bufferingTimeoutJob = serviceScope.launch {
                delay(12_000L)
                if (exoPlayer === player && player.playbackState != Player.STATE_READY) {
                    Log.w(TAG, "Stream timeout for $currentUrl, advancing")
                    stopCurrentPlayersOnly()
                    playMuezzinStreamWithFallback(
                        voiceId = voiceId,
                        urls = urls,
                        index = index + 1,
                        prayerKey = prayerKey,
                        prayerName = prayerName,
                        prayerTime = prayerTime,
                        muezzinName = muezzinName,
                        isCached = isCached,
                        isShortTakbir = isShortTakbir,
                        targetVolume = targetVolume,
                        useAlarmStream = useAlarmStream,
                        isPreview = isPreview,
                        playDuaAfterAdhan = playDuaAfterAdhan
                    )
                }
            }
        }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        bufferingTimeoutJob?.cancel()
                        AdhanPlaybackBus.update(
                            AdhanPlaybackState(
                                isPlaying = true,
                                isBuffering = false,
                                isPlayingDua = false,
                                isPreReminder = false,
                                showAfterAdhanDuaCard = false,
                                activeVoiceId = voiceId,
                                prayerKey = prayerKey,
                                prayerName = prayerName,
                                prayerTime = prayerTime,
                                muezzinName = muezzinName,
                                sourceLabel = when {
                                    isShortTakbir -> "تكبيرة افتتاحية بصوت الشيخ ✓"
                                    isLocal -> "أذان أصلي أوفلاين ✓"
                                    else -> "صوت المؤذن يعمل الآن ✓"
                                },
                                isPreview = isPreview
                            )
                        )
                        if (isPreview) {
                            player.volume = targetVolume
                        } else {
                            startVolumeFadeIn(player, targetVolume)
                        }
                        if (isShortTakbir) {
                            takbirCutoffJob?.cancel()
                            takbirCutoffJob = serviceScope.launch {
                                delay(12_500L)
                                for (step in 1..6) {
                                    delay(250L)
                                    player.volume = (targetVolume * (1f - step / 6f)).coerceAtLeast(0f)
                                }
                                // Detach self-reference before stopCurrentPlayersOnly() so transition/stop is not cancelled mid-call.
                                takbirCutoffJob = null
                                if (playDuaAfterAdhan) {
                                    startShaarawyDuaSequence(
                                        prayerName = prayerName,
                                        prayerTime = prayerTime,
                                        targetVolume = targetVolume,
                                        useAlarmStream = useAlarmStream,
                                        isPreview = isPreview
                                    )
                                } else {
                                    stopAllAudioAndSelf()
                                }
                            }
                        }
                    }

                    Player.STATE_ENDED -> {
                        if (playDuaAfterAdhan) {
                            startShaarawyDuaSequence(
                                prayerName = prayerName,
                                prayerTime = prayerTime,
                                targetVolume = targetVolume,
                                useAlarmStream = useAlarmStream,
                                isPreview = isPreview
                            )
                        } else {
                            stopAllAudioAndSelf()
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "Adhan ExoPlayer error on $currentUrl: ${error.message}")
                bufferingTimeoutJob?.cancel()
                stopCurrentPlayersOnly()
                playMuezzinStreamWithFallback(
                    voiceId = voiceId,
                    urls = urls,
                    index = index + 1,
                    prayerKey = prayerKey,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    muezzinName = muezzinName,
                    isCached = isCached,
                    isShortTakbir = isShortTakbir,
                    targetVolume = targetVolume,
                    useAlarmStream = useAlarmStream,
                    isPreview = isPreview,
                    playDuaAfterAdhan = playDuaAfterAdhan
                )
            }
        })

        player.setMediaItem(MediaItem.fromUri(currentUrl))
        player.prepare()
        player.play()
    }

    private fun startShaarawyDuaSequence(
        prayerName: String,
        prayerTime: String,
        targetVolume: Float,
        useAlarmStream: Boolean,
        isPreview: Boolean
    ) {
        stopCurrentPlayersOnly()
        acquireWakeLock(120_000L)
        val duaNotif = buildLiveNotification(
            title = "دعاء ما بعد الأذان • $prayerName",
            subtitle = "بصوت الشيخ محمد متولي الشعراوي رحمه الله",
            bigBody = "${AdhanCatalog.AFTER_ADHAN_DUA}\n\n${AdhanCatalog.AFTER_ADHAN_VIRTUE}",
            prayerName = prayerName,
            prayerTime = prayerTime,
            muezzinName = "الشيخ محمد متولي الشعراوي",
            isPreReminder = false,
            preMinutes = 0,
            withFullScreenIntent = false
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(LIVE_NOTIFICATION_ID, duaNotif)

        val fastUrls = AdhanCacheManager.resolveShaarawyFastUrls(this)
        val isImmediatelyCached = fastUrls.firstOrNull()?.startsWith("file://") == true

        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = true,
                isBuffering = !isImmediatelyCached,
                isPlayingDua = true,
                isPreReminder = false,
                showAfterAdhanDuaCard = false,
                activeVoiceId = AdhanCatalog.SHAARAWY_DUA_ID,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = "الشيخ محمد متولي الشعراوي",
                sourceLabel = if (isImmediatelyCached) "دعاء الشعراوي أوفلاين ✓" else "جاري تشغيل دعاء الشيخ الشعراوي...",
                isPreview = isPreview
            )
        )

        if (fastUrls.isNotEmpty()) {
            playDuaStreamWithFallback(
                urls = fastUrls,
                index = 0,
                prayerName = prayerName,
                prayerTime = prayerTime,
                targetVolume = targetVolume,
                useAlarmStream = useAlarmStream,
                isPreview = isPreview,
                triedArchiveSearch = false
            )
        } else {
            resolveJob = serviceScope.launch {
                val urls = withTimeoutOrNull(14_000L) {
                    AdhanCacheManager.resolveShaarawyPlayableUrls(this@AdhanAudioService)
                }.orEmpty()

                playDuaStreamWithFallback(
                    urls = urls,
                    index = 0,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    targetVolume = targetVolume,
                    useAlarmStream = useAlarmStream,
                    isPreview = isPreview,
                    triedArchiveSearch = true
                )
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun playDuaStreamWithFallback(
        urls: List<String>,
        index: Int,
        prayerName: String,
        prayerTime: String,
        targetVolume: Float,
        useAlarmStream: Boolean,
        isPreview: Boolean,
        triedArchiveSearch: Boolean = false
    ) {
        if (index >= urls.size) {
            if (!triedArchiveSearch) {
                resolveJob = serviceScope.launch {
                    val deeperUrls = withTimeoutOrNull(14_000L) {
                        AdhanCacheManager.resolveShaarawyPlayableUrls(this@AdhanAudioService)
                    }.orEmpty().filterNot { urls.contains(it) }
                    if (deeperUrls.isNotEmpty()) {
                        playDuaStreamWithFallback(
                            urls = deeperUrls,
                            index = 0,
                            prayerName = prayerName,
                            prayerTime = prayerTime,
                            targetVolume = targetVolume,
                            useAlarmStream = useAlarmStream,
                            isPreview = isPreview,
                            triedArchiveSearch = true
                        )
                    } else {
                        finishDuaPlaybackError(prayerName, prayerTime, isPreview)
                    }
                }
            } else {
                finishDuaPlaybackError(prayerName, prayerTime, isPreview)
            }
            return
        }

        val url = urls[index]
        val isLocal = url.startsWith("file://")
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(if (useAlarmStream) C.USAGE_ALARM else C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14; Mobile) Hidayat/2.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(18_000)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setLoadControl(buildLeanLoadControl())
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        exoPlayer = player
        player.volume = targetVolume

        bufferingTimeoutJob?.cancel()
        if (!isLocal) {
            bufferingTimeoutJob = serviceScope.launch {
                delay(12_000L)
                if (exoPlayer === player && player.playbackState != Player.STATE_READY) {
                    stopCurrentPlayersOnly()
                    playDuaStreamWithFallback(
                        urls = urls,
                        index = index + 1,
                        prayerName = prayerName,
                        prayerTime = prayerTime,
                        targetVolume = targetVolume,
                        useAlarmStream = useAlarmStream,
                        isPreview = isPreview,
                        triedArchiveSearch = triedArchiveSearch
                    )
                }
            }
        }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        bufferingTimeoutJob?.cancel()
                        AdhanPlaybackBus.update(
                            AdhanPlaybackState(
                                isPlaying = true,
                                isBuffering = false,
                                isPlayingDua = true,
                                showAfterAdhanDuaCard = false,
                                activeVoiceId = AdhanCatalog.SHAARAWY_DUA_ID,
                                prayerName = prayerName,
                                prayerTime = prayerTime,
                                muezzinName = "الشيخ محمد متولي الشعراوي",
                                sourceLabel = if (isLocal) "دعاء الشعراوي أوفلاين ✓" else "دعاء الشيخ الشعراوي يعمل الآن ✓",
                                isPreview = isPreview
                            )
                        )
                        // Opportunistically cache Shaarawy Dua in background if streamed online
                        if (!isLocal && AdhanCacheManager.getCachedShaarawyDuaFile(this@AdhanAudioService) == null) {
                            shaarawyPrecacheJob?.cancel()
                            shaarawyPrecacheJob = serviceScope.launch(Dispatchers.IO) {
                                AdhanCacheManager.precacheShaarawyDua(this@AdhanAudioService)
                            }
                        }
                    }

                    Player.STATE_ENDED -> {
                        stopAllAudioAndSelf()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "Shaarawy Dua playback error on $url: ${error.message}")
                bufferingTimeoutJob?.cancel()
                stopCurrentPlayersOnly()
                playDuaStreamWithFallback(
                    urls = urls,
                    index = index + 1,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    targetVolume = targetVolume,
                    useAlarmStream = useAlarmStream,
                    isPreview = isPreview,
                    triedArchiveSearch = triedArchiveSearch
                )
            }
        })

        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()
    }

    private fun finishDuaPlaybackError(
        prayerName: String,
        prayerTime: String,
        isPreview: Boolean
    ) {
        if (isPreview) {
            AdhanPlaybackBus.update(
                AdhanPlaybackState(
                    isPlaying = false,
                    isBuffering = false,
                    isPlayingDua = false,
                    showAfterAdhanDuaCard = false,
                    activeVoiceId = AdhanCatalog.SHAARAWY_DUA_ID,
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    muezzinName = "الشيخ محمد متولي الشعراوي",
                    sourceLabel = "تعذر تشغيل الدعاء",
                    isPreview = true,
                    errorMessage = "تعذر تشغيل تسجيل الشيخ الشعراوي الآن؛ اضغط زر التحميل أوفلاين أو أعد المحاولة مع الإنترنت."
                )
            )
        } else {
            AdhanPlaybackBus.clearAll()
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        releaseWakeLock()
        stopSelf()
    }

    private fun startVolumeFadeIn(player: ExoPlayer, targetVolume: Float) {
        fadeJob?.cancel()
        fadeJob = serviceScope.launch {
            val steps = 10
            val startVol = (targetVolume * 0.55f).coerceAtLeast(0.40f)
            for (step in 1..steps) {
                delay(200L)
                if (exoPlayer !== player) break
                val fraction = step.toFloat() / steps.toFloat()
                player.volume = startVol + (targetVolume - startVol) * fraction
            }
        }
    }

    private fun handleUnplayableAdhan(
        voiceId: String,
        prayerKey: String,
        prayerName: String,
        prayerTime: String,
        muezzinName: String,
        isPreview: Boolean,
        errorMsg: String
    ) {
        stopCurrentPlayersOnly()
        if (!isPreview) {
            PrayerNotificationHelper.showPrayerNotification(
                context = this,
                prayerName = prayerName,
                timeText = "$prayerTime • تنبيه دخول الوقت",
                notificationId = 4106,
                prayerKey = prayerKey,
                withFullScreenOverlay = false
            )
        }
        AdhanPlaybackBus.update(
            AdhanPlaybackState(
                isPlaying = false,
                isBuffering = false,
                isPlayingDua = false,
                isPreReminder = false,
                showAfterAdhanDuaCard = false,
                activeVoiceId = voiceId,
                prayerKey = prayerKey,
                prayerName = prayerName,
                prayerTime = prayerTime,
                muezzinName = muezzinName,
                sourceLabel = "تعذر تشغيل صوت الشيخ",
                isPreview = isPreview,
                errorMessage = errorMsg
            )
        )
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildLiveNotification(
        title: String,
        subtitle: String,
        bigBody: String,
        prayerName: String,
        prayerTime: String,
        muezzinName: String,
        isPreReminder: Boolean,
        preMinutes: Int,
        withFullScreenIntent: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_adhan", true)
        }
        val openPending = PendingIntent.getActivity(
            this,
            51,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertActivityIntent = AdhanAlertLauncher.buildIntent(
            context = this,
            prayerName = prayerName,
            prayerTime = prayerTime,
            muezzinName = muezzinName,
            isPreReminder = isPreReminder,
            preMinutes = preMinutes
        )
        val fullScreenPending = PendingIntent.getActivity(
            this,
            53,
            alertActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdhanAudioService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            52,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, PrayerNotificationHelper.ADHAN_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigBody))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(fullScreenPending)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف الصوت", stopPending)
            .addAction(android.R.drawable.ic_menu_compass, "عرض النافذة", openPending)

        if (withFullScreenIntent) {
            builder.setFullScreenIntent(fullScreenPending, true)
        }
        return builder.build()
    }

    @OptIn(UnstableApi::class)
    private fun buildLeanLoadControl(): DefaultLoadControl =
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(3_000, 12_000, 1_000, 2_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private fun acquireWakeLock(maxDurationMs: Long = 180_000L) {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val lock = serviceWakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hidayat:adhan_service_wake").apply {
                setReferenceCounted(false)
            }.also { serviceWakeLock = it }
            lock.acquire(maxDurationMs)
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (serviceWakeLock?.isHeld == true) {
                serviceWakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            serviceWakeLock = null
        }
    }

    private fun stopCurrentPlayersOnly() {
        resolveJob?.cancel()
        resolveJob = null
        fadeJob?.cancel()
        fadeJob = null
        takbirCutoffJob?.cancel()
        takbirCutoffJob = null
        bufferingTimeoutJob?.cancel()
        bufferingTimeoutJob = null
        try {
            exoPlayer?.stop()
            exoPlayer?.release()
        } catch (_: Exception) {
        } finally {
            exoPlayer = null
        }
    }

    private fun stopAllAudioAndSelf() {
        shaarawyPrecacheJob?.cancel()
        shaarawyPrecacheJob = null
        stopCurrentPlayersOnly()
        releaseWakeLock()
        AdhanPlaybackBus.clearAll()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        shaarawyPrecacheJob?.cancel()
        shaarawyPrecacheJob = null
        stopCurrentPlayersOnly()
        releaseWakeLock()
        AdhanPlaybackBus.clearAll()
        serviceScope.cancel()
        super.onDestroy()
    }
}
