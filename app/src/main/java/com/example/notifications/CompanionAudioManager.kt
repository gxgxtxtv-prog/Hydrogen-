package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.example.domain.AdhanCacheManager
import com.example.domain.CompanionAudioLibrary
import com.example.domain.CompanionAudioSlotStatus
import com.example.domain.CompanionAudioSourceKind
import com.example.domain.CompanionEventType
import com.example.domain.CompanionSettings
import com.example.domain.DhikrAudioChoice
import com.example.domain.PreAdhanAudioManager
import com.example.service.AdhanPlaybackBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CompanionAudioUiState(
    val isPlaying: Boolean = false,
    val playingLabel: String = "",
    val playingSlotId: String = "",
    val lastStatusMessage: String? = null,
    val lastErrorMessage: String? = null
)

data class CompanionAudioAssetReport(
    val hasBundledSpokenDhikrAssets: Boolean,
    val hasCustomDhikrAudio: Boolean,
    val cachedPrePrayerCount: Int,
    val systemNotificationToneAvailable: Boolean,
    val readyDedicatedSlotCount: Int = 0,
    val totalLibrarySlotCount: Int = CompanionAudioLibrary.allSlots.size
)

data class AudioPlaybackOutcome(
    val started: Boolean,
    val statusMessage: String,
    val errorMessage: String = ""
)

object CompanionAudioManager {
    private const val AUDIO_COOLDOWN_MILLIS = 10_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _uiState = MutableStateFlow(CompanionAudioUiState())
    val uiState: StateFlow<CompanionAudioUiState> = _uiState.asStateFlow()

    private var activePlayer: MediaPlayer? = null
    private var activeFocusRequest: AudioFocusRequest? = null
    private var activeFocusAudioManager: AudioManager? = null
    private var legacyFocusListener: AudioManager.OnAudioFocusChangeListener? = null
    private var watchdogJob: Job? = null
    private var lastNonPreviewStartedAtMillis: Long = 0L

    private fun companionAudioDir(context: Context): File =
        File(context.filesDir, "companion_audio").apply { if (!exists()) mkdirs() }

    fun getCustomDhikrAudioFile(context: Context): File? {
        val file = File(companionAudioDir(context), "custom_dhikr.audio")
        return if (AdhanCacheManager.isValidAudioFile(file)) file else null
    }

    fun getAudioAssetReport(context: Context): CompanionAudioAssetReport {
        val systemUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val slotStatuses = CompanionAudioLibrary.inspectAllSlots(context)
        return CompanionAudioAssetReport(
            hasBundledSpokenDhikrAssets = slotStatuses.any { it.sourceKind == CompanionAudioSourceKind.BUNDLED_RAW },
            hasCustomDhikrAudio = getCustomDhikrAudioFile(context) != null,
            cachedPrePrayerCount = PreAdhanAudioManager.getReadyPrayerKeys(context).size,
            systemNotificationToneAvailable = systemUri != null,
            readyDedicatedSlotCount = slotStatuses.count { it.isDedicatedAudioReady },
            totalLibrarySlotCount = slotStatuses.size
        )
    }

    fun getSlotStatuses(context: Context): List<CompanionAudioSlotStatus> =
        CompanionAudioLibrary.inspectAllSlots(context)

    suspend fun importCustomDhikrAudio(context: Context, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = companionAudioDir(context)
                val target = File(dir, "custom_dhikr.audio")
                val tmp = File(dir, "custom_dhikr.tmp")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف الصوتي المختار"))

                if (!AdhanCacheManager.isValidAudioFile(tmp)) {
                    tmp.delete()
                    return@withContext Result.failure(
                        IllegalStateException("الملف المختار غير مدعوم كملف صوتي صالح (MP3 / M4A / OGG / WAV)")
                    )
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                Result.success(target)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    suspend fun importSlotAudio(context: Context, slotId: String, sourceUri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val spec = CompanionAudioLibrary.findSlotById(slotId)
                    ?: return@withContext Result.failure(IllegalArgumentException("تصنيف صوتي غير معروف"))
                val dir = CompanionAudioLibrary.slotsDir(context)
                val target = File(dir, "${spec.id}.audio")
                val tmp = File(dir, "${spec.id}.tmp")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف الصوتي المختار"))

                if (!AdhanCacheManager.isValidAudioFile(tmp)) {
                    tmp.delete()
                    return@withContext Result.failure(
                        IllegalStateException("الملف المختار غير مدعوم كملف صوتي صالح (OGG / M4A / MP3 / WAV)")
                    )
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                Result.success(target)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    fun deleteSlotAudio(context: Context, slotId: String) {
        val cleanId = slotId.replace(Regex("[^a-zA-Z0-9_]"), "")
        if (cleanId.isNotBlank()) {
            File(CompanionAudioLibrary.slotsDir(context), "$cleanId.audio").delete()
        }
    }

    fun deleteCustomDhikrAudio(context: Context) {
        File(companionAudioDir(context), "custom_dhikr.audio").delete()
    }

    fun isCallOrVoiceActive(audioManager: AudioManager?): Boolean {
        if (audioManager == null) return false
        return audioManager.mode == AudioManager.MODE_IN_CALL ||
            audioManager.mode == AudioManager.MODE_IN_COMMUNICATION ||
            audioManager.mode == AudioManager.MODE_RINGTONE
    }

    fun playReminderAudio(
        context: Context,
        settings: CompanionSettings,
        prayerKey: String = "",
        label: String,
        isPreview: Boolean = false,
        eventType: CompanionEventType? = null,
        phraseId: String = settings.selectedDhikrPhraseId,
        adhkarCategoryId: Int = 0,
        explicitSlotId: String? = null
    ): Boolean {
        return playReminderAudioWithOutcome(
            context = context,
            settings = settings,
            prayerKey = prayerKey,
            label = label,
            isPreview = isPreview,
            eventType = eventType,
            phraseId = phraseId,
            adhkarCategoryId = adhkarCategoryId,
            explicitSlotId = explicitSlotId
        ).started
    }

    fun playReminderAudioWithOutcome(
        context: Context,
        settings: CompanionSettings,
        prayerKey: String = "",
        label: String,
        isPreview: Boolean = false,
        eventType: CompanionEventType? = null,
        phraseId: String = settings.selectedDhikrPhraseId,
        adhkarCategoryId: Int = 0,
        explicitSlotId: String? = null
    ): AudioPlaybackOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        if (!isPreview && AdhanPlaybackBus.state.value.isPlaying) {
            val msg = "تم تأجيل نغمة التذكير لعدم التداخل مع تشغيل الأذان الحالي"
            _uiState.value = _uiState.value.copy(lastStatusMessage = msg, lastErrorMessage = msg)
            return AudioPlaybackOutcome(false, msg, msg)
        }

        if (!isPreview && isCallOrVoiceActive(audioManager)) {
            val msg = "توجد مكالمة هاتفية أو صوتية نشطة — اكتفي بالإشعار النصي دون مقاطعة"
            _uiState.value = _uiState.value.copy(lastStatusMessage = msg, lastErrorMessage = msg)
            return AudioPlaybackOutcome(false, msg, msg)
        }

        if (!isPreview && settings.respectSilentMode && audioManager != null &&
            audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
        ) {
            val msg = "الجهاز في الوضع الصامت / الاهتزاز — اكتفي بالإشعار النصي فقط"
            _uiState.value = _uiState.value.copy(lastStatusMessage = msg, lastErrorMessage = null)
            return AudioPlaybackOutcome(false, msg, "")
        }

        if (!isPreview && settings.dhikrAudioChoice == DhikrAudioChoice.SILENT_BANNER) {
            return AudioPlaybackOutcome(false, "وضع التنبيه الصامت مفعل", "")
        }

        val now = System.currentTimeMillis()
        if (!isPreview && (_uiState.value.isPlaying || (now - lastNonPreviewStartedAtMillis) < AUDIO_COOLDOWN_MILLIS)) {
            val msg = "تم منع تداخل صوتين متقاربين في نفس اللحظة"
            _uiState.value = _uiState.value.copy(lastStatusMessage = msg, lastErrorMessage = msg)
            return AudioPlaybackOutcome(false, msg, msg)
        }

        val resolvedSlotId = explicitSlotId
            ?: CompanionAudioLibrary.resolveSlotIdForEvent(
                eventType = eventType,
                phraseId = phraseId,
                adhkarCategoryId = adhkarCategoryId,
                prayerKey = prayerKey
            )

        val resolvedSource = resolveAudioUri(
            context = context,
            settings = settings,
            prayerKey = prayerKey,
            slotId = resolvedSlotId,
            allowSystemFallback = !(isPreview && explicitSlotId != null && settings.dhikrAudioChoice == DhikrAudioChoice.SILENT_BANNER)
        )

        if (resolvedSource == null) {
            val msg = "لا تتوفر نغمة صالحة حاليًا؛ أضف ملفًا صوتيًا محليًا أو فعّل نغمة النظام"
            _uiState.value = _uiState.value.copy(
                isPlaying = false,
                playingSlotId = "",
                lastStatusMessage = msg,
                lastErrorMessage = msg
            )
            return AudioPlaybackOutcome(false, msg, msg)
        }

        if (!isPreview) {
            lastNonPreviewStartedAtMillis = now
        }

        scope.launch {
            startPlaybackInternal(
                context = context,
                sourceUri = resolvedSource.first,
                volume = settings.reminderVolume.coerceIn(0.1f, 1.0f),
                label = label,
                slotId = resolvedSlotId.orEmpty(),
                sourceTag = resolvedSource.second
            )
        }
        return AudioPlaybackOutcome(
            started = true,
            statusMessage = "تشغيل: $label (${resolvedSource.second})"
        )
    }

    private fun resolveAudioUri(
        context: Context,
        settings: CompanionSettings,
        prayerKey: String,
        slotId: String?,
        allowSystemFallback: Boolean
    ): Pair<Uri, String>? {
        if (!slotId.isNullOrBlank()) {
            CompanionAudioLibrary.getSlotCustomFile(context, slotId)?.let {
                return Uri.fromFile(it) to "ملف مخصص للتصنيف"
            }
            val spec = CompanionAudioLibrary.findSlotById(slotId)
            val effectivePrayerKey = spec?.prayerKey ?: prayerKey
            if (effectivePrayerKey.isNotBlank()) {
                PreAdhanAudioManager.getCachedAudioFile(context, effectivePrayerKey)?.let {
                    return Uri.fromFile(it) to "نداء بشري محفوظ"
                }
            }
            if (spec != null) {
                val rawId = CompanionAudioLibrary.getBundledRawResId(context, spec)
                if (rawId != 0) {
                    return Uri.parse("android.resource://${context.packageName}/$rawId") to "تسجيل مدمج"
                }
            }
        }

        if (prayerKey.isNotBlank()) {
            PreAdhanAudioManager.getCachedAudioFile(context, prayerKey)?.let {
                return Uri.fromFile(it) to "نداء بشري محفوظ"
            }
        }
        if (settings.dhikrAudioChoice == DhikrAudioChoice.CACHED_OR_CUSTOM) {
            getCustomDhikrAudioFile(context)?.let {
                return Uri.fromFile(it) to "ملف مخصص عام"
            }
        }
        if (allowSystemFallback) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let {
                return it to "نغمة النظام الاحتياطية"
            }
        }
        return getCustomDhikrAudioFile(context)?.let { Uri.fromFile(it) to "ملف مخصص عام" }
    }

    private fun startPlaybackInternal(
        context: Context,
        sourceUri: Uri,
        volume: Float,
        label: String,
        slotId: String,
        sourceTag: String
    ) {
        stopAudio()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val focusGranted = requestTransientFocus(audioManager, attrs)
        if (!focusGranted) {
            val err = "تعذر الحصول على التركيز الصوتي (قد يكون هناك صوت أو مكالمة أخرى)"
            _uiState.value = _uiState.value.copy(
                isPlaying = false,
                playingSlotId = "",
                lastStatusMessage = err,
                lastErrorMessage = err
            )
            return
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(context, sourceUri)
                setVolume(volume, volume)
                setOnPreparedListener { player ->
                    if (activePlayer === player) {
                        runCatching { player.start() }.onFailure {
                            _uiState.value = CompanionAudioUiState(
                                isPlaying = false,
                                playingLabel = "",
                                playingSlotId = "",
                                lastStatusMessage = "تعذر بدء تشغيل الصوت",
                                lastErrorMessage = "تعذر بدء تشغيل الصوت: ${it.message ?: ""}".trim()
                            )
                            stopAudio(preserveMessage = true)
                        }
                    }
                }
                setOnCompletionListener {
                    stopAudio()
                }
                setOnErrorListener { _, what, extra ->
                    val errMsg = "تعذر تشغيل الملف الصوتي (رمز $what/$extra)"
                    _uiState.value = CompanionAudioUiState(
                        isPlaying = false,
                        playingLabel = "",
                        playingSlotId = "",
                        lastStatusMessage = errMsg,
                        lastErrorMessage = errMsg
                    )
                    stopAudio(preserveMessage = true)
                    true
                }
                prepareAsync()
            }
            activePlayer = mp
            _uiState.value = CompanionAudioUiState(
                isPlaying = true,
                playingLabel = label,
                playingSlotId = slotId,
                lastStatusMessage = "جاري تشغيل: $label ($sourceTag)",
                lastErrorMessage = null
            )
            watchdogJob = scope.launch {
                delay(45_000L) // Strict ceiling prevents runaway background playback
                stopAudio()
            }
        } catch (t: Throwable) {
            releaseFocus(audioManager)
            val errMsg = "تعذر تجهيز تشغيل الصوت: ${t.message ?: "خطأ غير متوقع"}"
            _uiState.value = CompanionAudioUiState(
                isPlaying = false,
                playingLabel = "",
                playingSlotId = "",
                lastStatusMessage = errMsg,
                lastErrorMessage = errMsg
            )
        }
    }

    private fun requestTransientFocus(audioManager: AudioManager, attrs: AudioAttributes): Boolean {
        val listener = AudioManager.OnAudioFocusChangeListener { focusChange ->
            if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
            ) {
                stopAudio()
            }
        }
        activeFocusAudioManager = audioManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(listener)
                .build()
            activeFocusRequest = req
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            legacyFocusListener = listener
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                listener,
                AudioManager.STREAM_NOTIFICATION,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun releaseFocus(audioManager: AudioManager? = activeFocusAudioManager) {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { req ->
                runCatching { am.abandonAudioFocusRequest(req) }
            }
            activeFocusRequest = null
        } else {
            legacyFocusListener?.let { l ->
                @Suppress("DEPRECATION")
                runCatching { am.abandonAudioFocus(l) }
            }
            legacyFocusListener = null
        }
        activeFocusAudioManager = null
    }

    fun stopAudio(preserveMessage: Boolean = false) {
        watchdogJob?.cancel()
        watchdogJob = null
        runCatching {
            activePlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        activePlayer = null
        releaseFocus()
        val prevStatus = if (preserveMessage) _uiState.value.lastStatusMessage else null
        val prevErr = if (preserveMessage) _uiState.value.lastErrorMessage else null
        _uiState.value = CompanionAudioUiState(
            isPlaying = false,
            playingLabel = "",
            playingSlotId = "",
            lastStatusMessage = prevStatus,
            lastErrorMessage = prevErr
        )
    }
}
