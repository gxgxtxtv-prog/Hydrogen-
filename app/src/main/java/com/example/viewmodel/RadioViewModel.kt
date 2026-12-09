package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.HidayatApplication
import com.example.data.AzkarSeedData
import com.example.data.RadioStation
import com.example.service.RadioPlaybackBus
import com.example.service.RadioService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HidayatApplication
    private val dao = app.database.hidayatDao()
    private val prefs = app.preferences
    private val repository = app.repository

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var controllerListener: Player.Listener? = null
    private var isBindingController: Boolean = false
    @Volatile
    private var isCleared: Boolean = false

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _sleepTimerSeconds = MutableStateFlow<Int?>(null)
    val sleepTimerSeconds: StateFlow<Int?> = _sleepTimerSeconds.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSyncingStations = MutableStateFlow(false)
    val isSyncingStations: StateFlow<Boolean> = _isSyncingStations.asStateFlow()

    private val _syncNotice = MutableStateFlow<String?>(null)
    val syncNotice: StateFlow<String?> = _syncNotice.asStateFlow()

    private var timerJob: Job? = null
    private var pendingAutoPlay: Boolean = false
    private var pendingStation: RadioStation? = null
    private var hasTriggeredInitialSync: Boolean = false
    private var activeStationId: Int = 1
    private var activeFallbackUrls: List<String> = emptyList()
    private var activeFallbackIndex: Int = 0

    private val cairoStreamFallbacks = listOf(
        "https://n0e.radiojar.com/8s5u5tpdtwzuv",
        "https://stream.radiojar.com/8s5u5tpdtwzuv",
        "https://n0a.radiojar.com/8s5u5tpdtwzuv",
        "https://n01.radiojar.com/8s5u5tpdtwzuv",
        "http://n0e.radiojar.com/8s5u5tpdtwzuv",
        "http://stream.radiojar.com/8s5u5tpdtwzuv"
    )

    val stations: StateFlow<List<RadioStation>> = dao.getRadioStations()
        .map { it.ifEmpty { AzkarSeedData.radioStations } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AzkarSeedData.radioStations)

    val filteredStations: StateFlow<List<RadioStation>> = combine(
        stations,
        _searchQuery
    ) { list, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) list
        else list.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.subtitle.contains(trimmed, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AzkarSeedData.radioStations)

    val currentStation: StateFlow<RadioStation> = combine(
        stations,
        prefs.radioStationId
    ) { list, savedId ->
        list.find { it.id == savedId } ?: list.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AzkarSeedData.radioStations.first())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            RadioPlaybackBus.state.collect { bus ->
                if (mediaController == null) {
                    _isPlaying.value = bus.isPlaying
                    _isLoading.value = bus.isBuffering
                    if (bus.isPlaying || bus.isBuffering) {
                        ensureControllerBound()
                    }
                }
            }
        }
    }

    fun openRadioScreen() {
        ensureControllerBound()
        if (!hasTriggeredInitialSync) {
            hasTriggeredInitialSync = true
            syncStationsFromApi(userInitiated = false)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun syncStationsFromApi(userInitiated: Boolean = true) {
        viewModelScope.launch {
            if (userInitiated) {
                _isSyncingStations.value = true
                _syncNotice.value = null
            }
            val result = repository.syncRadiosFromApi(force = userInitiated)
            _isSyncingStations.value = false
            if (userInitiated) {
                result.onSuccess { count ->
                    _syncNotice.value = if (count > 0) "تم تحديث $count إذاعة من البث المباشر" else "القائمة محدّثة"
                }.onFailure {
                    _syncNotice.value = "تعذر تحديث الإذاعات الإضافية، المحطات الأساسية متاحة"
                }
            }
        }
    }

    private fun ensureControllerBound() {
        if (isCleared || mediaController != null || isBindingController) return
        isBindingController = true
        val sessionToken = SessionToken(
            getApplication(),
            ComponentName(getApplication(), RadioService::class.java)
        )
        val future = MediaController.Builder(getApplication(), sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                isBindingController = false
                if (isCleared) {
                    runCatching { MediaController.releaseFuture(future) }
                    return@addListener
                }
                try {
                    val resolved = future.get()
                    if (isCleared) {
                        runCatching { resolved.release() }
                        runCatching { MediaController.releaseFuture(future) }
                        return@addListener
                    }
                    mediaController = resolved
                    setupController()
                } catch (_: Exception) {
                    _isLoading.value = false
                }
            },
            ContextCompat.getMainExecutor(getApplication())
        )
    }

    private fun setupController() {
        val controller = mediaController ?: return
        controllerListener?.let { controller.removeListener(it) }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    _errorMessage.value = null
                    _isLoading.value = false
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _isLoading.value = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    _errorMessage.value = null
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val failedUrl = activeFallbackUrls.getOrNull(activeFallbackIndex) ?: currentStation.value.url
                Log.e("RadioViewModel", "Playback error on $failedUrl: ${error.errorCodeName}", error)
                if (activeFallbackIndex + 1 < activeFallbackUrls.size) {
                    activeFallbackIndex += 1
                    val nextUrl = activeFallbackUrls[activeFallbackIndex]
                    Log.i("RadioViewModel", "Retrying station ${currentStation.value.name} with fallback URL [$activeFallbackIndex]: $nextUrl")
                    playSpecificUrl(currentStation.value, nextUrl, autoPlay = true)
                    return
                }
                _isLoading.value = false
                _isPlaying.value = false
                _errorMessage.value = "تعذر الاتصال بهذه الإذاعة حاليًا، أعد المحاولة أو اختر محطة أخرى"
            }
        }
        controllerListener = listener
        controller.addListener(listener)

        _isPlaying.value = controller.isPlaying
        _isLoading.value = controller.playbackState == Player.STATE_BUFFERING

        if (pendingAutoPlay) {
            pendingAutoPlay = false
            val target = pendingStation ?: currentStation.value
            pendingStation = null
            prepareStation(target, autoPlay = true)
        }
    }

    private fun buildCandidateUrls(station: RadioStation): List<String> {
        val primary = station.url.trim()
        if (station.id == 1 || primary.contains("8s5u5tpdtwzuv")) {
            return cairoStreamFallbacks
        }
        val candidates = mutableListOf(primary)
        if (primary.startsWith("https://")) {
            candidates.add("http://" + primary.removePrefix("https://"))
        } else if (primary.startsWith("http://")) {
            candidates.add("https://" + primary.removePrefix("http://"))
        }
        return candidates.distinct()
    }

    private fun prepareStation(station: RadioStation, autoPlay: Boolean) {
        if (mediaController == null) {
            pendingStation = station
            pendingAutoPlay = autoPlay
            ensureControllerBound()
            return
        }
        activeStationId = station.id
        activeFallbackUrls = buildCandidateUrls(station)
        activeFallbackIndex = 0
        val firstUrl = activeFallbackUrls.firstOrNull() ?: station.url.trim()
        playSpecificUrl(station, firstUrl, autoPlay)
    }

    private fun playSpecificUrl(station: RadioStation, streamUrl: String, autoPlay: Boolean) {
        val controller = mediaController ?: return
        _errorMessage.value = null
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setSubtitle(station.subtitle)
            .build()
        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl.trim())
            .setMediaMetadata(metadata)
            .build()
        controller.setMediaItem(mediaItem)
        controller.prepare()
        if (autoPlay) {
            _isLoading.value = true
            controller.play()
        }
    }

    fun selectStation(station: RadioStation) {
        viewModelScope.launch {
            prefs.setRadioStation(station.id, station.url)
        }
        prepareStation(station, autoPlay = true)
    }

    fun retryCurrentStation() {
        prepareStation(currentStation.value, autoPlay = true)
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller == null) {
            pendingStation = currentStation.value
            pendingAutoPlay = true
            _isLoading.value = true
            ensureControllerBound()
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.mediaItemCount == 0 ||
                controller.playbackState == Player.STATE_IDLE ||
                _errorMessage.value != null
            ) {
                prepareStation(currentStation.value, autoPlay = true)
            } else {
                _isLoading.value = true
                controller.play()
            }
        }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            dao.updateRadioFavorite(station.id, !station.isFavorite)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        timerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _sleepTimerSeconds.value = null
            return
        }
        var remaining = minutes * 60
        _sleepTimerSeconds.value = remaining
        timerJob = viewModelScope.launch {
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _sleepTimerSeconds.value = remaining
            }
            mediaController?.pause()
            _sleepTimerSeconds.value = null
        }
    }

    override fun onCleared() {
        isCleared = true
        super.onCleared()
        timerJob?.cancel()
        controllerListener?.let { l -> mediaController?.removeListener(l) }
        controllerListener = null
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }
}
