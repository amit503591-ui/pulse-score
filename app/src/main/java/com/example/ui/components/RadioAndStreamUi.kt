package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.RadioPlaybackStatus
import com.example.data.model.RadioPlayerState
import com.example.data.model.RadioStation
import com.example.data.model.SportCategory
import com.example.data.model.StreamLink
import com.example.data.repository.MediaRepository
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.ScoreMonoFontFamily

@Composable
fun RadioMiniPlayerBar(
    playerState: RadioPlayerState,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onStop: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val station = playerState.activeStation ?: return
    val pulseColors = LocalPulseColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .testTag("radio_mini_player"),
        color = pulseColors.cardElevated,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (playerState.status == RadioPlaybackStatus.BUFFERING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = if (playerState.status == RadioPlaybackStatus.PLAYING) {
                            Icons.Rounded.GraphicEq
                        } else {
                            Icons.Rounded.Radio
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusLabel = when (playerState.status) {
                    RadioPlaybackStatus.BUFFERING -> "Connecting live radio..."
                    RadioPlaybackStatus.PLAYING -> "LIVE • ${station.country}"
                    RadioPlaybackStatus.PAUSED -> "Paused • Tap play to resume"
                    RadioPlaybackStatus.ERROR -> playerState.errorMessage ?: "Stream error • Tap retry"
                    RadioPlaybackStatus.IDLE -> ""
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (playerState.status) {
                        RadioPlaybackStatus.ERROR -> MaterialTheme.colorScheme.error
                        RadioPlaybackStatus.PLAYING -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onTogglePlayPause) {
                Icon(
                    imageVector = if (playerState.status == RadioPlaybackStatus.PLAYING) {
                        Icons.Rounded.Pause
                    } else if (playerState.status == RadioPlaybackStatus.ERROR) {
                        Icons.Rounded.Refresh
                    } else {
                        Icons.Rounded.PlayArrow
                    },
                    contentDescription = "Play or pause live radio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (playerState.isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = "Mute or unmute live radio",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onStop) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Stop live radio",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val radioFilterTags = listOf(
    "india" to "India Sports",
    "cricket" to "Cricket",
    "hindi" to "Hindi / AIR",
    "sports" to "All Sports",
    "football" to "Football",
    "soccer" to "Soccer",
    "basketball" to "Basketball",
    "talk" to "Talk Radio"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRadioAndStreamsSheet(
    radioStations: List<RadioStation>,
    isLoadingRadio: Boolean,
    radioError: String?,
    selectedRadioTag: String,
    radioPlayerState: RadioPlayerState,
    eventStreamLinks: List<StreamLink>,
    onSelectTag: (String) -> Unit,
    onSearchStations: (String) -> Unit,
    onRetryLoad: () -> Unit,
    onPlayStation: (RadioStation) -> Unit,
    onStopRadio: () -> Unit,
    onOpenStream: (StreamLink) -> Unit,
    onDismiss: () -> Unit
) {
    val pulseColors = LocalPulseColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var customUrlInput by rememberSaveable { mutableStateOf("") }
    var customUrlError by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "radio_sheet_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "Live Radio & Streams",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "In-app audio commentary & HTTPS video streams",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close live radio sheet")
                    }
                }
            }

            // Custom Third-Party HTTPS Stream Launcher
            item(key = "custom_stream_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = pulseColors.cardSurface,
                    border = BorderStroke(1.dp, pulseColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "PLAY THIRD-PARTY STREAM IN APP",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedTextField(
                            value = customUrlInput,
                            onValueChange = {
                                customUrlInput = it
                                customUrlError = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_stream_url_input"),
                            placeholder = { Text("Paste https:// live stream or broadcast URL") },
                            singleLine = true,
                            isError = customUrlError != null,
                            supportingText = customUrlError?.let { msg -> { Text(msg) } },
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                val normalized = MediaRepository.normalizeUserStreamUrl(customUrlInput)
                                if (normalized != null) {
                                    onOpenStream(
                                        StreamLink(
                                            id = "custom_${normalized.hashCode()}",
                                            title = "Custom Live Stream",
                                            provider = Uri.parse(normalized).host ?: "Third-Party",
                                            url = normalized,
                                            isLive = true,
                                            isVideo = true,
                                            sourceLabel = "Custom Link"
                                        )
                                    )
                                } else {
                                    customUrlError = "Enter a valid HTTPS stream URL (e.g. https://...)"
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("play_custom_stream_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open & Play in App")
                        }
                    }
                }
            }

            // Official / Event Streaming Portals
            val streamsToDisplay = eventStreamLinks.ifEmpty {
                MediaRepository.officialStreamPortalsFor(SportCategory.ALL)
            }
            item(key = "stream_portals_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "LIVE STREAMING PORTALS",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item(key = "stream_portals_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(streamsToDisplay, key = { it.id }) { link ->
                        Surface(
                            modifier = Modifier
                                .width(196.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenStream(link) },
                            shape = RoundedCornerShape(14.dp),
                            color = pulseColors.cardSurface,
                            border = BorderStroke(1.dp, pulseColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = link.sourceLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = link.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${link.provider} • Plays in-app",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item(key = "radio_stations_divider") {
                HorizontalDivider(color = pulseColors.cardBorder)
            }

            // Live Sports Radio Search & Tag Filters
            item(key = "radio_filter_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE SPORTS RADIO STATIONS",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (radioPlayerState.isActive) {
                            TextButton(onClick = onStopRadio) {
                                Text("Stop Audio")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            onSearchStations(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search station (e.g. Akashvani, AIR, Cricket, BBC)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(radioFilterTags, key = { it.first }) { (tag, label) ->
                            val selected = selectedRadioTag == tag && searchQuery.isBlank()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    searchQuery = ""
                                    onSelectTag(tag)
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            if (radioError != null) {
                item(key = "radio_error") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = radioError,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(onClick = onRetryLoad) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            if (isLoadingRadio && radioStations.isEmpty()) {
                item(key = "radio_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (radioStations.isEmpty() && radioError == null) {
                item(key = "radio_empty") {
                    Text(
                        text = "No HTTPS stations matched your filter. Try India Sports, Cricket, or another search query.",
                        modifier = Modifier.padding(vertical = 20.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (radioStations.isNotEmpty()) {
                items(radioStations, key = { it.id }) { station ->
                    val isThisStation = radioPlayerState.activeStation?.streamUrl == station.streamUrl
                    val isPlaying = isThisStation && radioPlayerState.status == RadioPlaybackStatus.PLAYING
                    val isBuffering = isThisStation && radioPlayerState.status == RadioPlaybackStatus.BUFFERING
                    val isIndian = MediaRepository.isIndianStation(station)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayStation(station) }
                            .testTag("radio_station_${station.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isThisStation) MaterialTheme.colorScheme.primaryContainer else pulseColors.cardSurface,
                        border = BorderStroke(
                            width = if (isThisStation) 1.5.dp else 1.dp,
                            color = if (isThisStation) MaterialTheme.colorScheme.primary else pulseColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pulseColors.cardElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!station.faviconUrl.isNullOrBlank()) {
                                    PulseBadgeImage(
                                        url = station.faviconUrl,
                                        contentDescription = station.name,
                                        fallbackText = if (isIndian) "IN" else null,
                                        fallbackTint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Radio,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = station.name,
                                        modifier = Modifier.weight(1f, fill = false),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isIndian) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "INDIA",
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                                val subtitleParts = listOfNotNull(
                                    station.country.takeIf { it.isNotBlank() },
                                    station.bitrateKbps.takeIf { it > 0 }?.let { "${it} kbps" },
                                    station.tags.firstOrNull { !it.equals("india", ignoreCase = true) }
                                        ?: station.tags.firstOrNull()
                                )
                                Text(
                                    text = subtitleParts.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayCircle,
                                    contentDescription = if (isPlaying) "Playing ${station.name}" else "Play ${station.name}",
                                    modifier = Modifier.size(28.dp),
                                    tint = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "radio_sheet_bottom_space") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Sandboxed, HTTPS-only in-app WebView stream player supporting HTML5 fullscreen video playback.
 * Hardened: zero `addJavascriptInterface`, `allowFileAccess = false`, `allowContentAccess = false`,
 * and `MIXED_CONTENT_NEVER_ALLOW`.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppStreamPlayerDialog(
    streamLink: StreamLink,
    onDismiss: () -> Unit,
    onFallbackToAudio: ((StreamLink) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var currentUrl by remember(streamLink.url) { mutableStateOf(streamLink.url) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewGeneration by remember(streamLink.url) { mutableIntStateOf(0) }
    val activeDestroyedFlag = remember(webViewGeneration) { AtomicBoolean(false) }

    BackHandler(enabled = customFullscreenView != null) {
        runCatching { customViewCallback?.onCustomViewHidden() }
        customFullscreenView = null
        customViewCallback = null
    }

    DisposableEffect(lifecycleOwner, webViewGeneration) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            if (activeDestroyedFlag.get()) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { customViewCallback?.onCustomViewHidden() }
            customFullscreenView = null
            customViewCallback = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Player Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("stream_player_close")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close stream player")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = streamLink.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUrl.removePrefix("https://").take(46),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = ScoreMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                loadError = null
                                isLoading = true
                                val wv = webViewRef
                                if (wv != null && !activeDestroyedFlag.get()) {
                                    wv.reload()
                                } else {
                                    webViewGeneration++
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload stream")
                        }
                        IconButton(
                            onClick = {
                                if (MediaRepository.isValidHttpsStreamUrl(currentUrl)) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open stream in browser"
                            )
                        }
                    }
                }

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    key(webViewGeneration) {
                        val instanceDestroyed = activeDestroyedFlag
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                        allowFileAccess = false
                                        allowContentAccess = false
                                        mediaPlaybackRequiresUserGesture = false
                                        setSupportZoom(true)
                                        builtInZoomControls = true
                                        displayZoomControls = false
                                        loadWithOverviewMode = true
                                        useWideViewPort = true
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val nextUrl = request?.url?.toString().orEmpty()
                                            return if (MediaRepository.isValidHttpsStreamUrl(nextUrl)) {
                                                currentUrl = nextUrl
                                                false
                                            } else {
                                                // Block non-HTTPS schemes (http, file, intent, javascript)
                                                true
                                            }
                                        }

                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            isLoading = true
                                            loadError = null
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            isLoading = false
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                isLoading = false
                                                loadError = error?.description?.toString()
                                                    ?: "The stream provider blocked embedded playback or is offline."
                                            }
                                        }

                                        override fun onReceivedHttpError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            errorResponse: WebResourceResponse?
                                        ) {
                                            if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                                isLoading = false
                                                val code = errorResponse?.statusCode ?: 0
                                                loadError = "Stream provider returned HTTP $code. Try opening in browser."
                                            }
                                        }

                                        override fun onReceivedSslError(
                                            view: WebView?,
                                            handler: SslErrorHandler?,
                                            error: SslError?
                                        ) {
                                            // Always cancel untrusted TLS connections; never bypass SSL errors
                                            handler?.cancel()
                                            isLoading = false
                                            loadError = "Secure HTTPS connection could not be verified for this stream."
                                        }

                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?
                                        ): Boolean {
                                            // Prevent host app crash if Chromium renderer crashes or is killed
                                            destroyWebViewSafely(view, instanceDestroyed, crashed = true)
                                            if (webViewRef === view) {
                                                webViewRef = null
                                            }
                                            customFullscreenView = null
                                            customViewCallback = null
                                            isLoading = false
                                            loadError = "Video renderer restarted due to memory pressure. Tap Retry to reload."
                                            return true
                                        }
                                    }
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                            if (view != null) {
                                                customFullscreenView = view
                                                customViewCallback = callback
                                            }
                                        }

                                        override fun onHideCustomView() {
                                            customFullscreenView = null
                                            customViewCallback = null
                                        }
                                    }
                                    if (MediaRepository.isValidHttpsStreamUrl(currentUrl)) {
                                        loadUrl(currentUrl)
                                    } else {
                                        isLoading = false
                                        loadError = "Only valid HTTPS stream links are supported."
                                    }
                                    webViewRef = this
                                }
                            },
                            onRelease = { wv ->
                                destroyWebViewSafely(wv, instanceDestroyed)
                                if (webViewRef === wv) {
                                    webViewRef = null
                                }
                            }
                        )
                    }

                    // Render error overlay AFTER WebView so Retry / Browser / Audio actions stay visible and clickable
                    if (loadError != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Stream Could Not Load In-App",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = loadError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        loadError = null
                                        isLoading = true
                                        val wv = webViewRef
                                        if (wv != null && !activeDestroyedFlag.get()) {
                                            wv.loadUrl(currentUrl)
                                        } else {
                                            webViewGeneration++
                                        }
                                    },
                                    modifier = Modifier.testTag("stream_retry_button")
                                ) {
                                    Text("Retry")
                                }
                                Button(
                                    onClick = {
                                        if (MediaRepository.isValidHttpsStreamUrl(currentUrl)) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("stream_open_browser_button")
                                ) {
                                    Text("Open in Browser")
                                }
                            }
                            if (onFallbackToAudio != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onFallbackToAudio(streamLink.copy(url = currentUrl))
                                    },
                                    modifier = Modifier.testTag("stream_fallback_audio_button")
                                ) {
                                    Icon(Icons.Rounded.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Try as Audio Radio")
                                }
                            }
                        }
                    }

                    customFullscreenView?.let { fsView ->
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    (fsView.parent as? ViewGroup)?.removeView(fsView)
                                    addView(
                                        fsView,
                                        FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
