package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.model.RadioPlaybackStatus
import com.example.data.model.RadioPlayerState
import com.example.data.model.RadioStation
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lightweight, lifecycle-safe in-app HTTPS live sports radio player backed by Android MediaPlayer.
 * Zero extra native dependencies; handles MP3, AAC, Icecast, Shoutcast, and HTTPS HLS streams.
 */
class SportsRadioPlayer(
    private val context: Context? = null
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(RadioPlayerState())
    val state: StateFlow<RadioPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var prepared = false
    private var sessionId = 0L
    private var prepareJob: Job? = null
    private var timeoutJob: Job? = null

    fun playStation(station: RadioStation) {
        if (!MediaRepository.isValidHttpsStreamUrl(station.streamUrl)) {
            _state.update {
                it.copy(
                    status = RadioPlaybackStatus.ERROR,
                    activeStation = station,
                    errorMessage = "Only secure HTTPS radio stream URLs are supported."
                )
            }
            return
        }

        val current = _state.value
        if (current.activeStation?.streamUrl == station.streamUrl &&
            current.status == RadioPlaybackStatus.PAUSED &&
            prepared
        ) {
            runCatching {
                mediaPlayer?.start()
                _state.update { it.copy(status = RadioPlaybackStatus.PLAYING, errorMessage = null) }
            }.onFailure {
                startFreshStream(station)
            }
            return
        }
        startFreshStream(station)
    }

    private fun startFreshStream(station: RadioStation) {
        val currentSession = ++sessionId
        cancelTimers()
        releaseInternalAsync()
        prepared = false

        _state.value = RadioPlayerState(
            status = RadioPlaybackStatus.BUFFERING,
            activeStation = station,
            isMuted = _state.value.isMuted,
            errorMessage = null
        )

        // Fail fast instead of leaving the spinner stuck indefinitely on unreachable streams
        timeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (sessionId == currentSession && _state.value.status == RadioPlaybackStatus.BUFFERING && !prepared) {
                releaseInternalAsync()
                _state.update {
                    it.copy(
                        status = RadioPlaybackStatus.ERROR,
                        errorMessage = "Connection timed out. Try another live station."
                    )
                }
            }
        }

        prepareJob = scope.launch {
            val player = MediaPlayer()
            val setupResult = withContext(Dispatchers.IO) {
                runCatching {
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    if (context != null) {
                        player.setDataSource(
                            context,
                            Uri.parse(station.streamUrl),
                            STREAM_REQUEST_HEADERS
                        )
                    } else {
                        player.setDataSource(station.streamUrl)
                    }
                    player
                }
            }

            if (sessionId != currentSession) {
                releaseSafelyAsync(player)
                return@launch
            }

            setupResult.onFailure { err ->
                cancelTimers()
                releaseSafelyAsync(player)
                _state.update {
                    it.copy(
                        status = RadioPlaybackStatus.ERROR,
                        errorMessage = err.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                            ?: "Could not connect to radio stream."
                    )
                }
            }.onSuccess { readyPlayer ->
                mediaPlayer = readyPlayer
                readyPlayer.setOnPreparedListener { mp ->
                    if (sessionId != currentSession || mediaPlayer !== mp) return@setOnPreparedListener
                    timeoutJob?.cancel()
                    prepared = true
                    val vol = if (_state.value.isMuted) 0f else 1f
                    runCatching {
                        mp.setVolume(vol, vol)
                        mp.start()
                        _state.update {
                            it.copy(status = RadioPlaybackStatus.PLAYING, errorMessage = null)
                        }
                    }.onFailure {
                        prepared = false
                        releaseInternalAsync()
                        _state.update {
                            it.copy(
                                status = RadioPlaybackStatus.ERROR,
                                errorMessage = "Audio playback failed to start. Try another station."
                            )
                        }
                    }
                }
                readyPlayer.setOnInfoListener { mp, what, _ ->
                    if (sessionId != currentSession || mediaPlayer !== mp) return@setOnInfoListener false
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START ->
                            _state.update {
                                if (it.status == RadioPlaybackStatus.PLAYING) {
                                    it.copy(status = RadioPlaybackStatus.BUFFERING)
                                } else it
                            }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END ->
                            _state.update {
                                if (it.status == RadioPlaybackStatus.BUFFERING && prepared) {
                                    it.copy(status = RadioPlaybackStatus.PLAYING)
                                } else it
                            }
                    }
                    false
                }
                readyPlayer.setOnErrorListener { mp, what, extra ->
                    if (sessionId != currentSession || mediaPlayer !== mp) return@setOnErrorListener true
                    cancelTimers()
                    releaseInternalAsync()
                    _state.update {
                        it.copy(
                            status = RadioPlaybackStatus.ERROR,
                            errorMessage = describeMediaError(what, extra)
                        )
                    }
                    true
                }
                readyPlayer.setOnCompletionListener { mp ->
                    if (sessionId != currentSession || mediaPlayer !== mp) return@setOnCompletionListener
                    prepared = false
                    _state.update {
                        it.copy(
                            status = RadioPlaybackStatus.PAUSED,
                            errorMessage = "Live feed ended. Tap play to reconnect."
                        )
                    }
                }
                runCatching {
                    readyPlayer.prepareAsync()
                }.onFailure { err ->
                    cancelTimers()
                    releaseInternalAsync()
                    _state.update {
                        it.copy(
                            status = RadioPlaybackStatus.ERROR,
                            errorMessage = err.localizedMessage?.takeIf { msg -> msg.isNotBlank() }
                                ?: "Failed to prepare radio stream."
                        )
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        val station = current.activeStation ?: return
        val mp = mediaPlayer
        when (current.status) {
            RadioPlaybackStatus.PLAYING -> {
                runCatching { mp?.pause() }
                _state.update { it.copy(status = RadioPlaybackStatus.PAUSED) }
            }
            RadioPlaybackStatus.PAUSED -> {
                if (mp != null && prepared) {
                    runCatching {
                        mp.start()
                        _state.update { it.copy(status = RadioPlaybackStatus.PLAYING, errorMessage = null) }
                    }.onFailure { startFreshStream(station) }
                } else {
                    startFreshStream(station)
                }
            }
            RadioPlaybackStatus.ERROR -> startFreshStream(station)
            RadioPlaybackStatus.BUFFERING, RadioPlaybackStatus.IDLE -> Unit
        }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        val vol = if (nextMuted) 0f else 1f
        runCatching { mediaPlayer?.setVolume(vol, vol) }
        _state.update { it.copy(isMuted = nextMuted) }
    }

    fun stop() {
        sessionId++
        cancelTimers()
        releaseInternalAsync()
        prepared = false
        _state.value = RadioPlayerState()
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun cancelTimers() {
        prepareJob?.cancel()
        prepareJob = null
        timeoutJob?.cancel()
        timeoutJob = null
    }

    private fun releaseInternalAsync() {
        val mp = mediaPlayer
        mediaPlayer = null
        prepared = false
        if (mp != null) {
            releaseSafelyAsync(mp)
        }
    }

    private fun releaseSafelyAsync(mp: MediaPlayer) {
        runCatching { mp.setOnPreparedListener(null) }
        runCatching { mp.setOnErrorListener(null) }
        runCatching { mp.setOnInfoListener(null) }
        runCatching { mp.setOnCompletionListener(null) }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    companion object {
        const val CONNECT_TIMEOUT_MS = 15_000L

        private val STREAM_REQUEST_HEADERS = mapOf(
            "User-Agent" to "PulseScoreAndroid/1.0",
            "Icy-MetaData" to "0"
        )

        fun describeMediaError(what: Int, extra: Int): String {
            return when (extra) {
                MediaPlayer.MEDIA_ERROR_TIMED_OUT -> "Stream timed out. Try another live station."
                MediaPlayer.MEDIA_ERROR_IO -> "Network error reaching stream. Check connection or retry."
                MediaPlayer.MEDIA_ERROR_MALFORMED -> "Stream playlist format invalid. Try another station."
                MediaPlayer.MEDIA_ERROR_UNSUPPORTED -> "Unsupported audio codec on this device."
                else -> when (what) {
                    MediaPlayer.MEDIA_ERROR_SERVER_DIED -> "Audio engine reset. Tap retry to reconnect."
                    else -> "Stream unavailable right now. Try another live station."
                }
            }
        }
    }
}
