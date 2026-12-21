package com.example.data.model

data class StreamLink(
    val id: String,
    val title: String,
    val provider: String,
    val url: String,
    val isLive: Boolean = false,
    val isVideo: Boolean = true,
    val sourceLabel: String = "Third-Party"
)

data class RadioStation(
    val id: String,
    val name: String,
    val country: String,
    val tags: List<String>,
    val streamUrl: String,
    val faviconUrl: String?,
    val bitrateKbps: Int,
    val votes: Int
)

enum class RadioPlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR
}

data class RadioPlayerState(
    val status: RadioPlaybackStatus = RadioPlaybackStatus.IDLE,
    val activeStation: RadioStation? = null,
    val isMuted: Boolean = false,
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = activeStation != null && status != RadioPlaybackStatus.IDLE
}
