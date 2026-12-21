package com.example.data.repository

import com.example.data.model.RadioStation
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.StreamLink
import com.example.data.remote.RadioBrowserApiService
import com.example.data.remote.RadioBrowserStationDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class MediaRepository(
    private val radioApi: RadioBrowserApiService = RadioBrowserApiService.create()
) {

    suspend fun fetchLiveSportsRadio(
        tag: String = "sports",
        query: String = ""
    ): Result<List<RadioStation>> = withContext(Dispatchers.IO) {
        val cleanedQuery = query.trim()
        val normalizedTag = tag.trim().lowercase(Locale.US).ifBlank { "sports" }
        var lastError: Throwable? = null

        for (endpoint in RadioBrowserApiService.MIRROR_ENDPOINTS) {
            try {
                val rawList: List<RadioBrowserStationDto> = when {
                    cleanedQuery.length >= 2 -> {
                        radioApi.searchStationsByName(fullUrl = endpoint, name = cleanedQuery)
                    }
                    normalizedTag == TAG_INDIA || normalizedTag == "india_sports" -> {
                        val inSports = runCatching {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = "sports", limit = 30)
                        }.getOrDefault(emptyList())
                        val inCricket = runCatching {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = "cricket", limit = 25)
                        }.getOrDefault(emptyList())
                        val inNews = runCatching {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = "news", limit = 25)
                        }.getOrDefault(emptyList())
                        if (inSports.isEmpty() && inCricket.isEmpty() && inNews.isEmpty()) {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = null, limit = 40)
                        } else {
                            inCricket + inSports + inNews
                        }
                    }
                    normalizedTag == TAG_HINDI -> {
                        val hindiNews = runCatching {
                            radioApi.searchStationsByLanguage(fullUrl = endpoint, language = "hindi", tag = "news", limit = 25)
                        }.getOrDefault(emptyList())
                        val hindiSports = runCatching {
                            radioApi.searchStationsByLanguage(fullUrl = endpoint, language = "hindi", tag = "sports", limit = 20)
                        }.getOrDefault(emptyList())
                        val hindiGeneral = if (hindiNews.isEmpty() && hindiSports.isEmpty()) {
                            radioApi.searchStationsByLanguage(fullUrl = endpoint, language = "hindi", tag = null, limit = 30)
                        } else {
                            emptyList()
                        }
                        hindiSports + hindiNews + hindiGeneral
                    }
                    normalizedTag == "cricket" -> {
                        val globalCricket = runCatching {
                            radioApi.searchStations(fullUrl = endpoint, tag = "cricket", limit = 30)
                        }.getOrDefault(emptyList())
                        val indiaSports = runCatching {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = "sports", limit = 20)
                        }.getOrDefault(emptyList())
                        globalCricket + indiaSports
                    }
                    normalizedTag == "sports" -> {
                        val globalSports = runCatching {
                            radioApi.searchStations(fullUrl = endpoint, tag = "sports", limit = 35)
                        }.getOrDefault(emptyList())
                        val indiaSports = runCatching {
                            radioApi.searchStationsByCountry(fullUrl = endpoint, countryCode = "IN", tag = "sports", limit = 20)
                        }.getOrDefault(emptyList())
                        globalSports + indiaSports
                    }
                    else -> {
                        radioApi.searchStations(fullUrl = endpoint, tag = normalizedTag)
                    }
                }

                val filtered = mapAndFilterPlayableHttpsStations(rawList)
                val curated = matchingCuratedIndianStations(tag = normalizedTag, query = cleanedQuery)
                val merged = mergeAndRankStations(
                    apiStations = filtered,
                    curatedStations = curated,
                    preferIndian = normalizedTag == TAG_INDIA ||
                        normalizedTag == "india_sports" ||
                        normalizedTag == TAG_HINDI ||
                        normalizedTag == "cricket"
                )
                if (merged.isNotEmpty() || cleanedQuery.isNotEmpty()) {
                    return@withContext Result.success(merged)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        // Fall back gracefully to verified official HTTPS Indian Akashvani streams if API mirrors are unreachable
        val curatedFallback = matchingCuratedIndianStations(tag = normalizedTag, query = cleanedQuery)
        if (curatedFallback.isNotEmpty()) {
            return@withContext Result.success(curatedFallback)
        }
        Result.failure(lastError ?: IllegalStateException("Live sports radio servers are unreachable."))
    }

    companion object {
        const val TAG_INDIA = "india"
        const val TAG_HINDI = "hindi"

        private val UNSUPPORTED_PLAYLIST_EXT = listOf(".pls", ".asx", ".xspf", ".ram")
        private val DIRECT_AUDIO_EXT = listOf(".mp3", ".aac", ".ogg", ".opus", ".m4a", ".wav", ".flac")

        /**
         * Verified official HTTPS Akashvani (All India Radio / Prasar Bharati) HLS audio streams
         * sourced from public Prasar Bharati CDN mappings. Only HTTPS URLs are included to keep
         * `usesCleartextTraffic="false"` strictly enforced.
         */
        val curatedIndianRadioStations: List<RadioStation> = listOf(
            RadioStation(
                id = "in_air_news_24x7",
                name = "Akashvani Live News 24x7 (AIR)",
                country = "India",
                tags = listOf("india", "news", "sports", "hindi"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio002/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 1200
            ),
            RadioStation(
                id = "in_air_fm_gold",
                name = "Akashvani FM Gold Delhi (AIR)",
                country = "India",
                tags = listOf("india", "sports", "hindi", "talk"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio005/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 1150
            ),
            RadioStation(
                id = "in_air_vividh_bharati",
                name = "Akashvani Vividh Bharati (AIR)",
                country = "India",
                tags = listOf("india", "hindi", "cricket", "talk"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio001/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 1100
            ),
            RadioStation(
                id = "in_air_fm_rainbow",
                name = "Akashvani FM Rainbow Delhi (AIR)",
                country = "India",
                tags = listOf("india", "hindi", "sports", "talk"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio004/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 950
            ),
            RadioStation(
                id = "in_air_indraprastha",
                name = "Akashvani Indraprastha Delhi (AIR)",
                country = "India",
                tags = listOf("india", "cricket", "news", "hindi"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio030/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 900
            ),
            RadioStation(
                id = "in_air_raagam",
                name = "Akashvani Raagam (AIR)",
                country = "India",
                tags = listOf("india", "hindi", "talk"),
                streamUrl = "https://air.pc.cdn.bitgravity.com/air/live/pbaudio139/playlist.m3u8",
                faviconUrl = null,
                bitrateKbps = 64,
                votes = 700
            )
        )

        fun isIndianStation(station: RadioStation): Boolean {
            if (station.country.contains("india", ignoreCase = true)) return true
            if (station.name.contains("akashvani", ignoreCase = true) ||
                station.name.contains("all india radio", ignoreCase = true) ||
                station.name.contains("vividh bharati", ignoreCase = true)
            ) return true
            return station.tags.any {
                it.equals("india", ignoreCase = true) ||
                    it.equals("indian", ignoreCase = true) ||
                    it.equals("akashvani", ignoreCase = true) ||
                    it.equals("hindi", ignoreCase = true)
            }
        }

        fun matchingCuratedIndianStations(tag: String, query: String): List<RadioStation> {
            val cleanedQuery = query.trim().lowercase(Locale.US)
            if (cleanedQuery.isNotEmpty()) {
                return curatedIndianRadioStations.filter { station ->
                    station.name.lowercase(Locale.US).contains(cleanedQuery) ||
                        station.country.lowercase(Locale.US).contains(cleanedQuery) ||
                        station.tags.any { it.lowercase(Locale.US).contains(cleanedQuery) } ||
                        (cleanedQuery.contains("air") && station.name.contains("AIR")) ||
                        (cleanedQuery.contains("cricket") && station.tags.contains("cricket"))
                }
            }
            val normalizedTag = tag.trim().lowercase(Locale.US)
            return when (normalizedTag) {
                TAG_INDIA, "india_sports", TAG_HINDI -> curatedIndianRadioStations
                "cricket" -> curatedIndianRadioStations.filter {
                    it.tags.contains("cricket") || it.tags.contains("sports")
                }
                "sports", "talk" -> curatedIndianRadioStations.filter {
                    it.tags.contains("sports") || it.tags.contains("news") || it.tags.contains("talk")
                }.take(4)
                else -> emptyList()
            }
        }

        fun mergeAndRankStations(
            apiStations: List<RadioStation>,
            curatedStations: List<RadioStation>,
            preferIndian: Boolean
        ): List<RadioStation> {
            val combined = (curatedStations + apiStations).distinctBy { it.streamUrl.lowercase(Locale.US) }
            return combined.sortedWith(
                compareByDescending<RadioStation> { preferIndian && isIndianStation(it) }
                    .thenByDescending { it.tags.any { tag -> tag.equals("cricket", true) || tag.equals("sports", true) } }
                    .thenByDescending { it.bitrateKbps >= 64 }
                    .thenByDescending { it.votes }
            )
        }

        /**
         * Accepts only valid HTTPS URLs to comply with `usesCleartextTraffic="false"` and prevent
         * `javascript:`, `file:`, `intent:`, or `http://` links inside the in-app player.
         */
        fun isValidHttpsStreamUrl(rawUrl: String?): Boolean {
            val cleaned = rawUrl?.trim().orEmpty()
            if (!cleaned.startsWith("https://", ignoreCase = true)) return false
            if (cleaned.contains(" ") || cleaned.length < 12) return false
            val hostPart = cleaned.substring(8).substringBefore("/").substringBefore("?")
            return hostPart.contains(".") && hostPart.length >= 4
        }

        fun isDirectAudioStreamUrl(rawUrl: String?): Boolean {
            if (!isValidHttpsStreamUrl(rawUrl)) return false
            val pathPart = rawUrl!!.trim().lowercase(Locale.US).substringBefore("?").substringBefore("#")
            return DIRECT_AUDIO_EXT.any { pathPart.endsWith(it) }
        }

        fun normalizeUserStreamUrl(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> "https://${trimmed.substring(7)}"
                trimmed.startsWith("//") -> "https:$trimmed"
                !trimmed.contains("://") && trimmed.contains(".") -> "https://$trimmed"
                else -> return null
            }
            return if (isValidHttpsStreamUrl(withScheme)) withScheme else null
        }

        private fun isPlayableHttpsCandidate(url: String?): Boolean {
            if (!isValidHttpsStreamUrl(url)) return false
            val lowerUrl = url!!.trim().lowercase(Locale.US)
            return UNSUPPORTED_PLAYLIST_EXT.none { lowerUrl.contains(it) }
        }

        fun mapAndFilterPlayableHttpsStations(raw: List<RadioBrowserStationDto>): List<RadioStation> {
            return raw.mapNotNull { dto ->
                val name = dto.name?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null

                // Check url_resolved first, then fall back to url if url_resolved downgraded to HTTP or playlist format
                val candidateUrl = listOf(dto.url_resolved, dto.url)
                    .mapNotNull { it?.trim() }
                    .firstOrNull { isPlayableHttpsCandidate(it) }
                    ?: return@mapNotNull null

                val tags = dto.tags.orEmpty()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && it.length <= 24 }
                    .distinct()
                    .take(4)

                val favicon = dto.favicon?.trim()?.takeIf { isValidHttpsStreamUrl(it) }
                val countryLabel = dto.country?.trim().orEmpty()
                    .ifBlank { if (dto.countrycode.equals("IN", ignoreCase = true)) "India" else "International" }

                RadioStation(
                    id = dto.stationuuid?.takeIf { it.isNotBlank() } ?: "${name}_${candidateUrl.hashCode()}",
                    name = name,
                    country = countryLabel,
                    tags = tags,
                    streamUrl = candidateUrl,
                    faviconUrl = favicon,
                    bitrateKbps = dto.bitrate ?: 0,
                    votes = dto.votes ?: 0
                )
            }
                .distinctBy { it.streamUrl.lowercase(Locale.US) }
                .sortedWith(compareByDescending<RadioStation> { it.bitrateKbps >= 64 }.thenByDescending { it.votes })
        }

        /**
         * Returns verified, legal, official HTTPS sports web portals where free live streams or
         * live match radio/video feeds are hosted, tailored to the match's sport category.
         */
        fun officialStreamPortalsFor(category: SportCategory): List<StreamLink> {
            val common = listOf(
                StreamLink(
                    id = "portal_newsonair",
                    title = "Akashvani Live Radio (AIR)",
                    provider = "NewsOnAIR India",
                    url = "https://newsonair.gov.in/",
                    isLive = true,
                    isVideo = false,
                    sourceLabel = "Official India"
                ),
                StreamLink(
                    id = "portal_bbc_sport",
                    title = "BBC Sport Live & Radio",
                    provider = "BBC Sport",
                    url = "https://www.bbc.com/sport",
                    isLive = true,
                    isVideo = true,
                    sourceLabel = "Official Portal"
                ),
                StreamLink(
                    id = "portal_youtube_live",
                    title = "YouTube Live Sports",
                    provider = "YouTube",
                    url = "https://www.youtube.com/results?search_query=live+sports+stream",
                    isLive = true,
                    isVideo = true,
                    sourceLabel = "Third-Party"
                )
            )
            val sportSpecific = when (category) {
                SportCategory.CRICKET -> listOf(
                    StreamLink(
                        id = "portal_bcci",
                        title = "BCCI Official Cricket",
                        provider = "BCCI",
                        url = "https://www.bcci.tv/",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official India"
                    ),
                    StreamLink(
                        id = "portal_hotstar_sports",
                        title = "JioHotstar Live Sports",
                        provider = "JioHotstar",
                        url = "https://www.hotstar.com/in/sports",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official India"
                    ),
                    StreamLink(
                        id = "portal_fancode",
                        title = "FanCode Live Sports",
                        provider = "FanCode",
                        url = "https://www.fancode.com/",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official India"
                    ),
                    StreamLink(
                        id = "portal_icc_tv",
                        title = "ICC.tv Live Cricket",
                        provider = "ICC",
                        url = "https://www.icc-cricket.com/videos",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official Portal"
                    ),
                    StreamLink(
                        id = "portal_espncricinfo",
                        title = "ESPNcricinfo Live",
                        provider = "ESPNcricinfo",
                        url = "https://www.espncricinfo.com/live-cricket-score",
                        isLive = true,
                        isVideo = false,
                        sourceLabel = "Official Portal"
                    )
                )
                SportCategory.SOCCER -> listOf(
                    StreamLink(
                        id = "portal_fifa_plus",
                        title = "FIFA+ Live Football",
                        provider = "FIFA+",
                        url = "https://www.plus.fifa.com/en/showcase/live-matches",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official Portal"
                    ),
                    StreamLink(
                        id = "portal_fancode_football",
                        title = "FanCode Football",
                        provider = "FanCode",
                        url = "https://www.fancode.com/",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official India"
                    )
                )
                SportCategory.BASKETBALL -> listOf(
                    StreamLink(
                        id = "portal_fiba_youtube",
                        title = "FIBA Live Basketball",
                        provider = "FIBA",
                        url = "https://www.youtube.com/@FIBA/streams",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official Portal"
                    )
                )
                SportCategory.TENNIS -> listOf(
                    StreamLink(
                        id = "portal_atp_live",
                        title = "ATP Tour Live & Video",
                        provider = "ATP Tour",
                        url = "https://www.atptour.com/en/video",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official Portal"
                    )
                )
                else -> listOf(
                    StreamLink(
                        id = "portal_olympics",
                        title = "Olympics Live Channel",
                        provider = "Olympics.com",
                        url = "https://olympics.com/en/sport-events/",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official Portal"
                    ),
                    StreamLink(
                        id = "portal_hotstar_all",
                        title = "JioHotstar Live Sports",
                        provider = "JioHotstar",
                        url = "https://www.hotstar.com/in/sports",
                        isLive = true,
                        isVideo = true,
                        sourceLabel = "Official India"
                    )
                )
            }
            return (sportSpecific + common).distinctBy { it.url }
        }

        fun streamLinksForEvent(event: SportEvent): List<StreamLink> {
            val apiLinks = event.streamLinks.filter { isValidHttpsStreamUrl(it.url) }
            val portals = officialStreamPortalsFor(event.league.category)
            return (apiLinks + portals).distinctBy { it.url }
        }
    }
}
