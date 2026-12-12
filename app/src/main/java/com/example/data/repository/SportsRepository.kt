package com.example.data.repository

import com.example.data.model.ApiEndpointHealth
import com.example.data.model.DateFilterOption
import com.example.data.model.MatchDetail
import com.example.data.model.MatchLeaderItem
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.NewsArticle
import com.example.data.model.SportCategory
import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.data.model.TeamCompetitor
import com.example.data.model.TeamStatRow
import com.example.data.remote.CricketJsonParser
import com.example.data.remote.CricketSourcesApiService
import com.example.data.remote.EspnApiService
import com.example.data.remote.EspnCompetitionDto
import com.example.data.remote.EspnCompetitorDto
import com.example.data.remote.EspnEventDto
import com.example.data.remote.SportsDbCricketEventDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class ScoreboardFetchResult(
    val events: List<SportEvent>,
    val health: List<ApiEndpointHealth>,
    val fetchedAtFormatted: String,
    val anySucceeded: Boolean,
    val errorMessage: String?
)

data class NewsFetchResult(
    val articles: List<NewsArticle>,
    val fetchedAtFormatted: String,
    val anySucceeded: Boolean,
    val errorMessage: String?
)

class SportsRepository(
    private val api: EspnApiService = EspnApiService.create(),
    private val weatherRepository: WeatherRepository = WeatherRepository(),
    private val cricketSourcesApi: CricketSourcesApiService = CricketSourcesApiService.create()
) {

    suspend fun fetchScoreboards(
        leagues: List<SportsLeague>,
        dateFilter: DateFilterOption
    ): ScoreboardFetchResult = withContext(Dispatchers.IO) {
        val dateParam = buildDateQueryParam(dateFilter.offsetDays)
        val isoDateParam = buildIsoDateParam(dateFilter.offsetDays)
        val nonCricketLeagues = leagues.filter { it.category != SportCategory.CRICKET }
        val cricketLeagues = leagues.filter { it.category == SportCategory.CRICKET }
        val includesCricket = cricketLeagues.isNotEmpty()

        val (nonCricketResults, cricketResults) = coroutineScope {
            val nonCricketDeferred = nonCricketLeagues.map { league ->
                async {
                    val startNs = System.nanoTime()
                    val url = "${EspnApiService.BASE_URL}apis/site/v2/sports/${league.sportPath}/${league.leaguePath}/scoreboard?dates=$dateParam"
                    try {
                        val response = api.getScoreboard(
                            sport = league.sportPath,
                            league = league.leaguePath,
                            dates = dateParam
                        )
                        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                        val mapped = response.events.orEmpty().flatMap { dto ->
                            mapEventDtos(dto, league)
                        }
                        Triple(
                            mapped,
                            ApiEndpointHealth(
                                league = league,
                                endpointUrl = url,
                                isHealthy = true,
                                latencyMs = elapsedMs,
                                itemCount = mapped.size,
                                lastError = null
                            ),
                            true
                        )
                    } catch (e: Exception) {
                        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                        Triple(
                            emptyList<SportEvent>(),
                            ApiEndpointHealth(
                                league = league,
                                endpointUrl = url,
                                isHealthy = false,
                                latencyMs = elapsedMs,
                                itemCount = 0,
                                lastError = e.localizedMessage ?: "Network request failed"
                            ),
                            false
                        )
                    }
                }
            }

            // For Cricket, query ESPN's live global header + personalized header + web/site scorepanel + TheSportsDB.
            // Passing null dates on TODAY ensures live multi-day Tests and cross-timezone ODIs/T20s always appear.
            val cricketDateParam = if (dateFilter == DateFilterOption.TODAY) null else dateParam
            val cricketDeferred = if (includesCricket) {
                listOf(
                    async { fetchEspnCricketWebHeader(cricketDateParam) },
                    async { fetchEspnCricketPersonalizedHeader(cricketDateParam) },
                    async { fetchEspnCricketScorepanelRaw() },
                    async { fetchTheSportsDbCricketEvents(isoDateParam) }
                )
            } else {
                emptyList()
            }

            nonCricketDeferred.awaitAll() to cricketDeferred.awaitAll()
        }

        val nonCricketEvents = nonCricketResults.flatMap { it.first }
            .distinctBy { "${it.league.id}_${it.id}" }

        // Deduplicate Cricket events preferring LIVE + non-empty scores + rich ESPN series metadata
        val rawCricketEvents = cricketResults.flatMap { it.first }
        val dedupedCricket = deduplicateCricketEvents(rawCricketEvents)
        val filteredCricket = if (cricketLeagues.size == 1 && cricketLeagues.first() != SportsLeague.ICC_CRICKET) {
            val requested = cricketLeagues.first()
            val exactMatches = dedupedCricket.filter { it.league == requested }
            // If the selected franchise/format has active games, show them; otherwise keep global live cricket visible
            exactMatches.ifEmpty { dedupedCricket }
        } else {
            dedupedCricket
        }

        val allEvents = (nonCricketEvents + filteredCricket)
            .sortedWith(
                compareBy<SportEvent> {
                    when (it.state) {
                        MatchState.LIVE -> 0
                        MatchState.UPCOMING -> 1
                        MatchState.FINAL -> 2
                    }
                }.thenBy { it.startTimeIso }
            )

        val combinedResults = nonCricketResults + cricketResults
        val healthList = combinedResults.map { it.second }
        val anySucceeded = combinedResults.any { it.third }
        val errorMsg = if (!anySucceeded) {
            healthList.firstOrNull { it.lastError != null }?.lastError
                ?: "Unable to reach live sports API. Check your internet connection."
        } else {
            null
        }

        ScoreboardFetchResult(
            events = allEvents,
            health = healthList,
            fetchedAtFormatted = formatCurrentTime(),
            anySucceeded = anySucceeded,
            errorMessage = errorMsg
        )
    }

    private fun deduplicateCricketEvents(events: List<SportEvent>): List<SportEvent> {
        if (events.isEmpty()) return emptyList()

        // Rank richer/live ESPN entries ahead of sparse entries before deduplication
        val prioritized = events.sortedWith(
            compareByDescending<SportEvent> { ev ->
                var score = 0
                if (ev.state == MatchState.LIVE) score += 100
                if (ev.state == MatchState.FINAL) score += 40
                if (!ev.id.startsWith("tsdb_")) score += 30
                if (!ev.rawLeaguePath.isNullOrBlank()) score += 20
                if (ev.awayTeam.score != "-" && ev.awayTeam.score.isNotBlank()) score += 15
                if (ev.homeTeam.score != "-" && ev.homeTeam.score.isNotBlank()) score += 15
                if (!ev.headlineNote.isNullOrBlank()) score += 5
                score
            }
        )

        val seenIds = mutableSetOf<String>()
        val seenMatchups = mutableSetOf<String>()
        val result = mutableListOf<SportEvent>()

        for (ev in prioritized) {
            if (!seenIds.add(ev.id)) continue
            val awayNorm = ev.awayTeam.name.lowercase(Locale.US).filter { it.isLetterOrDigit() }
            val homeNorm = ev.homeTeam.name.lowercase(Locale.US).filter { it.isLetterOrDigit() }
            val matchupKey = if (awayNorm.isNotBlank() && homeNorm.isNotBlank()) {
                val datePrefix = ev.startTimeIso.take(10)
                listOf(awayNorm, homeNorm).sorted().joinToString("_vs_") + "_$datePrefix"
            } else {
                ev.id
            }
            if (seenMatchups.add(matchupKey)) {
                result.add(ev)
            }
        }
        return result
    }

    private suspend fun fetchEspnCricketWebHeader(
        dateParam: String?
    ): Triple<List<SportEvent>, ApiEndpointHealth, Boolean> {
        val startNs = System.nanoTime()
        val url = "https://site.web.api.espn.com/apis/v2/scoreboard/header?sport=cricket&region=in" +
            if (dateParam != null) "&dates=$dateParam" else ""
        return try {
            val rawJson = api.getCricketWebHeaderRaw(dates = dateParam).use { it.string() }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val mapped = CricketJsonParser.parseScoreboardJson(
                rawJson = rawJson,
                leagueResolver = ::resolveCricketLeagueByName,
                formatStartTime = ::formatEventStartTime
            )
            Triple(
                mapped,
                ApiEndpointHealth(
                    league = SportsLeague.ICC_CRICKET,
                    endpointUrl = url,
                    isHealthy = true,
                    latencyMs = elapsedMs,
                    itemCount = mapped.size,
                    lastError = null
                ),
                true
            )
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            Triple(
                emptyList(),
                ApiEndpointHealth(
                    league = SportsLeague.ICC_CRICKET,
                    endpointUrl = url,
                    isHealthy = false,
                    latencyMs = elapsedMs,
                    itemCount = 0,
                    lastError = e.localizedMessage ?: "ESPN Cricket live header unavailable"
                ),
                false
            )
        }
    }

    private suspend fun fetchEspnCricketPersonalizedHeader(
        dateParam: String?
    ): Triple<List<SportEvent>, ApiEndpointHealth, Boolean> {
        val startNs = System.nanoTime()
        val url = "${EspnApiService.BASE_URL}apis/personalized/v2/scoreboard/header?sport=cricket&region=in" +
            if (dateParam != null) "&dates=$dateParam" else ""
        return try {
            val rawJson = api.getCricketPersonalizedHeaderRaw(dates = dateParam).use { it.string() }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val mapped = CricketJsonParser.parseScoreboardJson(
                rawJson = rawJson,
                leagueResolver = ::resolveCricketLeagueByName,
                formatStartTime = ::formatEventStartTime
            )
            Triple(
                mapped,
                ApiEndpointHealth(
                    league = SportsLeague.IPL,
                    endpointUrl = url,
                    isHealthy = true,
                    latencyMs = elapsedMs,
                    itemCount = mapped.size,
                    lastError = null
                ),
                true
            )
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            Triple(
                emptyList(),
                ApiEndpointHealth(
                    league = SportsLeague.IPL,
                    endpointUrl = url,
                    isHealthy = false,
                    latencyMs = elapsedMs,
                    itemCount = 0,
                    lastError = e.localizedMessage ?: "ESPN Personalized Cricket header unavailable"
                ),
                false
            )
        }
    }

    private suspend fun fetchEspnCricketScorepanelRaw(): Triple<List<SportEvent>, ApiEndpointHealth, Boolean> {
        val startNs = System.nanoTime()
        val url = "${EspnApiService.BASE_URL}apis/site/v2/sports/cricket/scorepanel"
        return try {
            val rawJson = runCatching {
                api.getCricketWebScorepanelRaw().use { it.string() }
            }.getOrElse {
                api.getCricketScorepanelRaw().use { it.string() }
            }
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val mapped = CricketJsonParser.parseScoreboardJson(
                rawJson = rawJson,
                leagueResolver = ::resolveCricketLeagueByName,
                formatStartTime = ::formatEventStartTime
            )
            Triple(
                mapped,
                ApiEndpointHealth(
                    league = SportsLeague.TEST_CRICKET,
                    endpointUrl = url,
                    isHealthy = true,
                    latencyMs = elapsedMs,
                    itemCount = mapped.size,
                    lastError = null
                ),
                true
            )
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            Triple(
                emptyList(),
                ApiEndpointHealth(
                    league = SportsLeague.TEST_CRICKET,
                    endpointUrl = url,
                    isHealthy = false,
                    latencyMs = elapsedMs,
                    itemCount = 0,
                    lastError = e.localizedMessage ?: "ESPN Cricket Scorepanel unavailable"
                ),
                false
            )
        }
    }

    private suspend fun fetchTheSportsDbCricketEvents(
        isoDate: String
    ): Triple<List<SportEvent>, ApiEndpointHealth, Boolean> {
        val startNs = System.nanoTime()
        val url = "https://www.thesportsdb.com/api/v1/json/3/eventsday.php?d=$isoDate&s=Cricket"
        return try {
            val response = cricketSourcesApi.getCricketEventsByDay(isoDate, "Cricket")
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val mapped = response.events.orEmpty().mapNotNull { dto ->
                mapSportsDbCricketEvent(dto)
            }
            Triple(
                mapped,
                ApiEndpointHealth(
                    league = SportsLeague.T20_INTERNATIONAL,
                    endpointUrl = url,
                    isHealthy = true,
                    latencyMs = elapsedMs,
                    itemCount = mapped.size,
                    lastError = null
                ),
                true
            )
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            Triple(
                emptyList(),
                ApiEndpointHealth(
                    league = SportsLeague.T20_INTERNATIONAL,
                    endpointUrl = url,
                    isHealthy = false,
                    latencyMs = elapsedMs,
                    itemCount = 0,
                    lastError = e.localizedMessage ?: "TheSportsDB Cricket feed unavailable"
                ),
                false
            )
        }
    }

    private fun resolveCricketLeagueByName(name: String): SportsLeague {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.contains("indian premier") || lower.contains(" ipl") || lower.startsWith("ipl") -> SportsLeague.IPL
            lower.contains("big bash") || lower.contains("bbl") -> SportsLeague.BBL_CRICKET
            lower.contains("women") || lower.contains("wpl") -> SportsLeague.WPL_CRICKET
            lower.contains("ashes") || lower.contains("test") || lower.contains("ranji") || lower.contains("sheffield") || lower.contains("county") -> SportsLeague.TEST_CRICKET
            lower.contains("t20") || lower.contains("twenty20") || lower.contains("psl") || lower.contains("sa20") || lower.contains("cpl") || lower.contains("hundred") -> SportsLeague.T20_INTERNATIONAL
            else -> SportsLeague.ICC_CRICKET
        }
    }

    private fun mapSportsDbCricketEvent(dto: SportsDbCricketEventDto): SportEvent? {
        val homeName = dto.strHomeTeam?.trim().orEmpty()
        val awayName = dto.strAwayTeam?.trim().orEmpty()
        if (homeName.isBlank() || awayName.isBlank()) return null

        val leagueName = dto.strLeague?.trim().orEmpty().ifBlank { "Global Cricket" }
        val league = resolveCricketLeagueByName(leagueName)
        val rawStatus = dto.strStatus?.trim().orEmpty()
        val lowerStatus = rawStatus.lowercase(Locale.US)

        val state = when {
            lowerStatus.contains("live") || lowerStatus.contains("in progress") || lowerStatus.contains("innings") -> MatchState.LIVE
            lowerStatus.contains("ft") || lowerStatus.contains("finished") || lowerStatus.contains("completed") ||
                (!dto.intHomeScore.isNullOrBlank() && !dto.intAwayScore.isNullOrBlank()) -> MatchState.FINAL
            else -> MatchState.UPCOMING
        }

        val homeScore = dto.intHomeScore?.takeIf { it.isNotBlank() } ?: "-"
        val awayScore = dto.intAwayScore?.takeIf { it.isNotBlank() } ?: "-"
        val homeInt = homeScore.toIntOrNull()
        val awayInt = awayScore.toIntOrNull()

        val iso = dto.strTimestamp?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(dto.dateEvent, dto.strTime?.takeIf { it.isNotBlank() })
                .joinToString("T")
                .ifBlank { "" }

        return SportEvent(
            id = "tsdb_${dto.idEvent ?: "${homeName}_${awayName}".hashCode()}",
            league = league,
            name = dto.strEvent?.takeIf { it.isNotBlank() } ?: "$awayName vs $homeName",
            shortName = "${shortCode(awayName)} vs ${shortCode(homeName)}",
            startTimeIso = iso,
            formattedStartTime = if (iso.isNotBlank()) formatEventStartTime(iso) else "Scheduled",
            state = state,
            statusDetail = dto.strResult?.takeIf { it.isNotBlank() }
                ?: rawStatus.takeIf { it.isNotBlank() }
                ?: leagueName,
            statusShortDetail = rawStatus.takeIf { it.isNotBlank() }
                ?: when (state) {
                    MatchState.LIVE -> "LIVE"
                    MatchState.FINAL -> "FINAL"
                    MatchState.UPCOMING -> "Scheduled"
                },
            displayClock = "",
            period = 0,
            awayTeam = TeamCompetitor(
                id = "tsdb_a_${awayName.hashCode()}",
                name = awayName,
                shortName = awayName,
                abbreviation = shortCode(awayName),
                logoUrl = dto.strAwayTeamBadge,
                score = awayScore,
                record = "",
                isHome = false,
                isWinner = state == MatchState.FINAL && awayInt != null && homeInt != null && awayInt > homeInt,
                accentHex = null,
                lineScores = emptyList()
            ),
            homeTeam = TeamCompetitor(
                id = "tsdb_h_${homeName.hashCode()}",
                name = homeName,
                shortName = homeName,
                abbreviation = shortCode(homeName),
                logoUrl = dto.strHomeTeamBadge,
                score = homeScore,
                record = "",
                isHome = true,
                isWinner = state == MatchState.FINAL && awayInt != null && homeInt != null && homeInt > awayInt,
                accentHex = null,
                lineScores = emptyList()
            ),
            venueName = dto.strVenue?.takeIf { it.isNotBlank() },
            venueLocation = dto.strCountry?.takeIf { it.isNotBlank() },
            broadcast = "TheSportsDB",
            headlineNote = "TheSportsDB Cricket • $leagueName"
        )
    }

    private fun shortCode(teamName: String): String {
        val parts = teamName.split(" ").filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            parts.take(3).map { it.first().uppercaseChar() }.joinToString("")
        } else {
            teamName.take(3).uppercase(Locale.US)
        }
    }

    suspend fun fetchNews(leagues: List<SportsLeague>): NewsFetchResult = withContext(Dispatchers.IO) {
        val targetLeagues = leagues.ifEmpty { listOf(SportsLeague.NBA, SportsLeague.NFL, SportsLeague.PREMIER_LEAGUE) }
        val includesCricket = targetLeagues.any { it.category == SportCategory.CRICKET }
        val nonCricketNewsLeagues = targetLeagues.filter { it.category != SportCategory.CRICKET }

        val newsResults = coroutineScope {
            val standardJobs = nonCricketNewsLeagues.map { league ->
                async {
                    try {
                        val response = api.getNews(
                            sport = league.sportPath,
                            league = league.leaguePath,
                            limit = 16
                        )
                        Pair(mapNewsArticles(response.articles.orEmpty(), league), true)
                    } catch (_: Exception) {
                        Pair(emptyList<NewsArticle>(), false)
                    }
                }
            }

            val cricketNewsJobs = if (includesCricket) {
                val primaryCricketLeague = targetLeagues.firstOrNull { it.category == SportCategory.CRICKET }
                    ?: SportsLeague.ICC_CRICKET
                listOf(
                    async {
                        try {
                            val response = api.getGlobalCricketNews(limit = 20)
                            Pair(mapNewsArticles(response.articles.orEmpty(), primaryCricketLeague), true)
                        } catch (_: Exception) {
                            Pair(emptyList<NewsArticle>(), false)
                        }
                    }
                )
            } else {
                emptyList()
            }

            (standardJobs + cricketNewsJobs).awaitAll()
        }

        val deduped = newsResults.flatMap { it.first }
            .distinctBy { it.headline.lowercase(Locale.US) }
            .sortedByDescending { parseIsoTimestamp(it.publishedIso) ?: 0L }

        val anySucceeded = newsResults.any { it.second }
        NewsFetchResult(
            articles = deduped,
            fetchedAtFormatted = formatCurrentTime(),
            anySucceeded = anySucceeded,
            errorMessage = if (!anySucceeded) "Could not fetch sports news feed." else null
        )
    }

    private fun mapNewsArticles(
        dtos: List<com.example.data.remote.EspnArticleDto>,
        league: SportsLeague
    ): List<NewsArticle> {
        return dtos.mapIndexedNotNull { idx, dto ->
            val headline = dto.headline?.trim().orEmpty()
            if (headline.isBlank()) return@mapIndexedNotNull null
            val id = dto.id
                ?: dto.dataSourceIdentifier
                ?: "${league.id}_${headline.hashCode()}_$idx"
            val published = dto.published ?: dto.lastModified.orEmpty()
            val bestImage = dto.images.orEmpty()
                .firstOrNull { !it.url.isNullOrBlank() }?.url
            val tags = dto.categories.orEmpty()
                .mapNotNull { it.description?.trim() }
                .filter { it.isNotBlank() && it.length <= 28 }
                .distinct()
                .take(4)

            NewsArticle(
                id = id,
                league = league,
                headline = headline,
                description = dto.description?.trim().orEmpty(),
                publishedIso = published,
                relativeTime = formatRelativeTime(published),
                byline = dto.byline?.trim().takeUnless { it.isNullOrBlank() }
                    ?: "${league.displayName} Wire",
                imageUrl = bestImage,
                webUrl = dto.links?.web?.href,
                tags = tags
            )
        }
    }

    suspend fun fetchMatchDetail(fallbackEvent: SportEvent): Result<MatchDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (fallbackEvent.id.startsWith("tsdb_")) {
                    val venueWeather = weatherRepository.fetchWeatherForEvent(
                        event = fallbackEvent,
                        fallbackDisplayCondition = null,
                        fallbackTempF = null
                    )
                    return@runCatching MatchDetail(
                        event = fallbackEvent,
                        attendance = null,
                        venueWeather = venueWeather,
                        teamStats = emptyList(),
                        keyPlays = listOfNotNull(
                            fallbackEvent.statusDetail.takeIf { it.isNotBlank() }?.let { status ->
                                MatchPlayItem(
                                    id = "tsdb_status",
                                    clock = fallbackEvent.formattedStartTime,
                                    periodLabel = fallbackEvent.league.shortLabel,
                                    text = status,
                                    scoreSummary = "${fallbackEvent.awayTeam.abbreviation} ${fallbackEvent.awayTeam.score} - ${fallbackEvent.homeTeam.score} ${fallbackEvent.homeTeam.abbreviation}",
                                    isScoringPlay = false
                                )
                            }
                        ),
                        leaders = emptyList()
                    )
                }

                if (fallbackEvent.league.category == SportCategory.CRICKET) {
                    return@runCatching fetchCricketMatchDetail(fallbackEvent)
                }

                val summary = api.getMatchSummary(
                    sport = fallbackEvent.league.sportPath,
                    league = fallbackEvent.league.leaguePath,
                    eventId = fallbackEvent.id
                )

                val headerComp = summary.header?.competitions?.firstOrNull()
                val updatedEvent = if (headerComp != null) {
                    mapCompetitionToEvent(
                        eventId = fallbackEvent.id,
                        eventName = fallbackEvent.name,
                        eventShortName = fallbackEvent.shortName,
                        eventDate = headerComp.date ?: fallbackEvent.startTimeIso,
                        competition = headerComp,
                        league = fallbackEvent.league
                    ) ?: fallbackEvent
                } else {
                    fallbackEvent
                }

                // Extract venue info from gameInfo if missing in header
                val enrichedEvent = updatedEvent.copy(
                    venueName = updatedEvent.venueName ?: summary.gameInfo?.venue?.fullName,
                    venueLocation = updatedEvent.venueLocation ?: buildVenueLocation(summary.gameInfo?.venue?.address)
                )

                // Map team stats side-by-side
                val boxTeams = summary.boxscore?.teams.orEmpty()
                val awayBox = boxTeams.firstOrNull {
                    it.homeAway.equals("away", ignoreCase = true) || it.team?.id == enrichedEvent.awayTeam.id
                } ?: boxTeams.getOrNull(0)
                val homeBox = boxTeams.firstOrNull {
                    it.homeAway.equals("home", ignoreCase = true) || it.team?.id == enrichedEvent.homeTeam.id
                } ?: boxTeams.getOrNull(1)

                val awayStatsMap = awayBox?.statistics.orEmpty()
                    .filter { !it.label.isNullOrBlank() || !it.name.isNullOrBlank() }
                    .associateBy { it.label ?: it.name.orEmpty() }
                val homeStatsMap = homeBox?.statistics.orEmpty()
                    .filter { !it.label.isNullOrBlank() || !it.name.isNullOrBlank() }
                    .associateBy { it.label ?: it.name.orEmpty() }

                val teamStats = awayStatsMap.keys.intersect(homeStatsMap.keys)
                    .take(12)
                    .mapNotNull { statKey ->
                        val awayVal = awayStatsMap[statKey]?.displayValue ?: return@mapNotNull null
                        val homeVal = homeStatsMap[statKey]?.displayValue ?: return@mapNotNull null
                        val awayNum = parseLeadingNumber(awayVal)
                        val homeNum = parseLeadingNumber(homeVal)
                        val total = abs(awayNum) + abs(homeNum)
                        val awayFrac = if (total > 0f) (abs(awayNum) / total).coerceIn(0.08f, 0.92f) else 0.5f
                        val homeFrac = 1f - awayFrac
                        TeamStatRow(
                            label = formatStatLabel(statKey),
                            awayValue = awayVal,
                            homeValue = homeVal,
                            awayFraction = awayFrac,
                            homeFraction = homeFrac
                        )
                    }

                // Map scoring plays / key events / recent plays
                val rawScoringPlays = summary.scoringPlays.orEmpty()
                val rawKeyEvents = summary.keyEvents.orEmpty()
                val rawPlays = summary.plays.orEmpty()

                val keyPlays = when {
                    rawKeyEvents.isNotEmpty() -> rawKeyEvents.mapIndexedNotNull { idx, ev ->
                        val text = ev.text ?: ev.shortText ?: return@mapIndexedNotNull null
                        MatchPlayItem(
                            id = ev.id ?: "ke_$idx",
                            clock = ev.clock?.displayValue.orEmpty(),
                            periodLabel = ev.period?.displayValue ?: ev.period?.number?.let { "P$it" }.orEmpty(),
                            text = text,
                            scoreSummary = null,
                            isScoringPlay = ev.scoringPlay == true
                        )
                    }.reversed()

                    rawScoringPlays.isNotEmpty() -> rawScoringPlays.mapIndexedNotNull { idx, play ->
                        val text = play.text ?: play.shortText ?: return@mapIndexedNotNull null
                        val scoreSummary = if (!play.awayScore.isNullOrBlank() && !play.homeScore.isNullOrBlank()) {
                            "${enrichedEvent.awayTeam.abbreviation} ${play.awayScore} - ${play.homeScore} ${enrichedEvent.homeTeam.abbreviation}"
                        } else {
                            null
                        }
                        MatchPlayItem(
                            id = play.id ?: "sp_$idx",
                            clock = play.clock?.displayValue.orEmpty(),
                            periodLabel = play.period?.displayValue ?: play.period?.number?.let { "Q$it" }.orEmpty(),
                            text = text,
                            scoreSummary = scoreSummary,
                            isScoringPlay = true
                        )
                    }.reversed()

                    rawPlays.isNotEmpty() -> rawPlays.takeLast(25).reversed().mapIndexedNotNull { idx, play ->
                        val text = play.text ?: play.shortText ?: return@mapIndexedNotNull null
                        val scoreSummary = if (!play.awayScore.isNullOrBlank() && !play.homeScore.isNullOrBlank()) {
                            "${enrichedEvent.awayTeam.abbreviation} ${play.awayScore} - ${play.homeScore} ${enrichedEvent.homeTeam.abbreviation}"
                        } else {
                            null
                        }
                        MatchPlayItem(
                            id = play.id ?: "pl_$idx",
                            clock = play.clock?.displayValue.orEmpty(),
                            periodLabel = play.period?.displayValue ?: play.period?.number?.let { "Q$it" }.orEmpty(),
                            text = text,
                            scoreSummary = scoreSummary,
                            isScoringPlay = play.scoringPlay == true
                        )
                    }

                    else -> emptyList()
                }

                // Map top leaders
                val leaders = summary.leaders.orEmpty().flatMap { teamGroup ->
                    val teamAbbr = teamGroup.team?.abbreviation.orEmpty()
                    teamGroup.leaders.orEmpty().take(3).mapNotNull { cat ->
                        val top = cat.leaders?.firstOrNull() ?: return@mapNotNull null
                        val athlete = top.athlete ?: return@mapNotNull null
                        MatchLeaderItem(
                            category = cat.shortDisplayName ?: cat.displayName ?: "Leader",
                            playerName = athlete.displayName ?: athlete.shortName ?: return@mapNotNull null,
                            position = athlete.position?.abbreviation.orEmpty(),
                            teamAbbreviation = teamAbbr,
                            statLine = top.displayValue.orEmpty(),
                            headshotUrl = athlete.headshot?.href
                        )
                    }
                }.take(8)

                val venueWeather = weatherRepository.fetchWeatherForEvent(
                    event = enrichedEvent,
                    fallbackDisplayCondition = summary.gameInfo?.weather?.displayValue,
                    fallbackTempF = summary.gameInfo?.weather?.temperature
                )

                val awayLeaderNames = leaders
                    .filter { it.teamAbbreviation.equals(enrichedEvent.awayTeam.abbreviation, ignoreCase = true) }
                    .map { it.playerName }
                    .distinct()
                val homeLeaderNames = leaders
                    .filter { it.teamAbbreviation.equals(enrichedEvent.homeTeam.abbreviation, ignoreCase = true) }
                    .map { it.playerName }
                    .distinct()

                MatchDetail(
                    event = enrichedEvent,
                    attendance = summary.gameInfo?.attendance ?: headerComp?.attendance,
                    venueWeather = venueWeather,
                    teamStats = teamStats,
                    keyPlays = keyPlays,
                    leaders = leaders,
                    awayLineup = awayLeaderNames,
                    homeLineup = homeLeaderNames
                )
            }
        }

    private suspend fun fetchCricketMatchDetail(fallbackEvent: SportEvent): MatchDetail {
        val candidateSeriesIds = listOfNotNull(
            fallbackEvent.rawLeaguePath?.takeIf { it.isNotBlank() },
            fallbackEvent.league.leaguePath
        ).distinct()

        for (seriesId in candidateSeriesIds) {
            val rawJson = runCatching {
                api.getCricketWebSummaryRaw(seriesId = seriesId, eventId = fallbackEvent.id).use { it.string() }
            }.getOrNull() ?: runCatching {
                api.getCricketSiteSummaryRaw(seriesId = seriesId, eventId = fallbackEvent.id).use { it.string() }
            }.getOrNull()

            if (!rawJson.isNullOrBlank()) {
                val parsed = CricketJsonParser.parseCricketSummaryJson(
                    rawJson = rawJson,
                    fallbackEvent = fallbackEvent,
                    formatStartTime = ::formatEventStartTime
                )
                if (parsed != null) {
                    val venueWeather = weatherRepository.fetchWeatherForEvent(
                        event = parsed.event,
                        fallbackDisplayCondition = parsed.weatherDisplay,
                        fallbackTempF = parsed.weatherTempF?.toDouble()
                    )
                    return MatchDetail(
                        event = parsed.event,
                        attendance = parsed.attendance,
                        venueWeather = venueWeather,
                        teamStats = parsed.teamStats,
                        keyPlays = parsed.keyPlays,
                        leaders = parsed.leaders,
                        awayLineup = parsed.awayLineup,
                        homeLineup = parsed.homeLineup
                    )
                }
            }
        }

        // Graceful live fallback: poll global ESPN Cricket header to refresh live score even if summary 404s
        val refreshedFromHeader = runCatching {
            val headerJson = api.getCricketWebHeaderRaw(dates = null).use { it.string() }
            CricketJsonParser.parseScoreboardJson(
                rawJson = headerJson,
                leagueResolver = ::resolveCricketLeagueByName,
                formatStartTime = ::formatEventStartTime
            ).firstOrNull { it.id == fallbackEvent.id }
        }.getOrNull() ?: fallbackEvent

        val venueWeather = weatherRepository.fetchWeatherForEvent(
            event = refreshedFromHeader,
            fallbackDisplayCondition = null,
            fallbackTempF = null
        )

        return MatchDetail(
            event = refreshedFromHeader,
            attendance = null,
            venueWeather = venueWeather,
            teamStats = emptyList(),
            keyPlays = listOfNotNull(
                refreshedFromHeader.statusDetail.takeIf { it.isNotBlank() }?.let { status ->
                    MatchPlayItem(
                        id = "cricket_status_${refreshedFromHeader.id}",
                        clock = refreshedFromHeader.formattedStartTime,
                        periodLabel = refreshedFromHeader.league.shortLabel,
                        text = status,
                        scoreSummary = if (refreshedFromHeader.state != MatchState.UPCOMING) {
                            "${refreshedFromHeader.awayTeam.abbreviation} ${refreshedFromHeader.awayTeam.score} • ${refreshedFromHeader.homeTeam.abbreviation} ${refreshedFromHeader.homeTeam.score}"
                        } else null,
                        isScoringPlay = refreshedFromHeader.state == MatchState.LIVE
                    )
                }
            ),
            leaders = emptyList()
        )
    }

    private fun mapEventDtos(dto: EspnEventDto, league: SportsLeague): List<SportEvent> {
        val groupedCompetitions = dto.groupings.orEmpty()
            .flatMap { it.competitions.orEmpty() }
        val directCompetitions = dto.competitions.orEmpty()
        val allCompetitions = if (groupedCompetitions.isNotEmpty()) {
            groupedCompetitions.take(18)
        } else {
            directCompetitions.take(6)
        }
        return allCompetitions.mapNotNull { comp ->
            val cleanId = comp.id ?: dto.id ?: return@mapNotNull null
            mapCompetitionToEvent(
                eventId = cleanId,
                eventName = dto.name.orEmpty(),
                eventShortName = dto.shortName.orEmpty(),
                eventDate = comp.date ?: dto.date.orEmpty(),
                competition = comp,
                league = league
            )
        }
    }

    private fun mapCompetitionToEvent(
        eventId: String,
        eventName: String,
        eventShortName: String,
        eventDate: String,
        competition: EspnCompetitionDto,
        league: SportsLeague
    ): SportEvent? {
        val competitors = competition.competitors.orEmpty()
        if (competitors.size < 2) return null

        val sortedCompetitors = if (competitors.size > 2) {
            competitors.sortedBy { it.order ?: Int.MAX_VALUE }
        } else {
            competitors
        }

        val homeDto = sortedCompetitors.firstOrNull { it.homeAway.equals("home", ignoreCase = true) }
            ?: sortedCompetitors[0]
        val awayDto = sortedCompetitors.firstOrNull { it.homeAway.equals("away", ignoreCase = true) }
            ?: sortedCompetitors.firstOrNull { it !== homeDto }
            ?: sortedCompetitors[1]

        val statusType = competition.status?.type
        val state = when (statusType?.state?.lowercase(Locale.US)) {
            "in" -> MatchState.LIVE
            "post" -> MatchState.FINAL
            else -> if (statusType?.completed == true) MatchState.FINAL else MatchState.UPCOMING
        }

        val broadcast = competition.broadcasts.orEmpty()
            .flatMap { it.names.orEmpty() }
            .firstOrNull { it.isNotBlank() }
            ?: competition.geoBroadcasts.orEmpty()
                .mapNotNull { it.media?.shortName }
                .firstOrNull { it.isNotBlank() }

        val headlineNote = competition.headlines.orEmpty()
            .mapNotNull { it.shortLinkText ?: it.description }
            .firstOrNull { it.isNotBlank() }
            ?: if (competitors.size > 2 && eventName.isNotBlank()) eventName else null

        return SportEvent(
            id = eventId,
            league = league,
            name = eventName,
            shortName = eventShortName,
            startTimeIso = eventDate,
            formattedStartTime = formatEventStartTime(eventDate),
            state = state,
            statusDetail = statusType?.detail ?: statusType?.description ?: formatEventStartTime(eventDate),
            statusShortDetail = statusType?.shortDetail ?: statusType?.detail ?: formatEventStartTime(eventDate),
            displayClock = competition.status?.displayClock.orEmpty(),
            period = competition.status?.period ?: 0,
            awayTeam = mapCompetitor(awayDto, isHome = false),
            homeTeam = mapCompetitor(homeDto, isHome = true),
            venueName = competition.venue?.fullName,
            venueLocation = buildVenueLocation(competition.venue?.address),
            broadcast = broadcast,
            headlineNote = headlineNote
        )
    }

    private fun mapCompetitor(dto: EspnCompetitorDto, isHome: Boolean): TeamCompetitor {
        val team = dto.team
        val athlete = dto.athlete
        val displayName = team?.displayName
            ?: team?.shortDisplayName
            ?: athlete?.displayName
            ?: athlete?.fullName
            ?: "TBD"
        val shortName = team?.shortDisplayName
            ?: athlete?.shortName
            ?: displayName
        val abbr = team?.abbreviation
            ?: shortName.split(" ").lastOrNull()?.take(3)?.uppercase(Locale.US)
            ?: "TBD"
        val logo = team?.logo
            ?: team?.logos?.firstOrNull()?.href
            ?: athlete?.headshot?.href
            ?: athlete?.flag?.href
        val record = dto.records.orEmpty()
            .firstOrNull { it.type.equals("total", ignoreCase = true) || it.name.equals("overall", ignoreCase = true) }
            ?.summary
            ?: dto.records.orEmpty().firstOrNull()?.summary
            ?: dto.order?.takeIf { it > 0 }?.let { "Pos #$it" }
            ?: ""

        val lineScores = dto.linescores.orEmpty().mapNotNull { ls ->
            ls.displayValue ?: ls.value?.let { v ->
                if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
            }
        }

        return TeamCompetitor(
            id = dto.id ?: team?.id.orEmpty(),
            name = displayName,
            shortName = shortName,
            abbreviation = abbr,
            logoUrl = logo,
            score = dto.score ?: "-",
            record = record,
            isHome = isHome,
            isWinner = dto.winner == true,
            accentHex = team?.color,
            lineScores = lineScores
        )
    }

    private fun buildVenueLocation(address: com.example.data.remote.EspnAddressDto?): String? {
        if (address == null) return null
        val parts = listOfNotNull(
            address.city?.takeIf { it.isNotBlank() },
            address.state?.takeIf { it.isNotBlank() } ?: address.country?.takeIf { it.isNotBlank() }
        )
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun buildDateQueryParam(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        return fmt.format(cal.time)
    }

    private fun buildIsoDateParam(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    private fun formatCurrentTime(): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return fmt.format(Date())
    }

    private fun parseIsoTimestamp(iso: String): Long? {
        if (iso.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    private fun formatEventStartTime(iso: String): String {
        val millis = parseIsoTimestamp(iso) ?: return "Scheduled"
        val outFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return outFmt.format(Date(millis))
    }

    private fun formatRelativeTime(iso: String): String {
        val millis = parseIsoTimestamp(iso) ?: return "Just now"
        val diffMinutes = ((System.currentTimeMillis() - millis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMinutes < 1L -> "Just now"
            diffMinutes < 60L -> "${diffMinutes}m ago"
            diffMinutes < 1440L -> "${diffMinutes / 60L}h ago"
            else -> "${diffMinutes / 1440L}d ago"
        }
    }

    private fun parseLeadingNumber(raw: String): Float {
        val cleaned = raw.trim().replace("%", "")
        val slashPart = cleaned.substringBefore("-").substringBefore("/")
        return slashPart.toFloatOrNull() ?: 0f
    }

    private fun formatStatLabel(raw: String): String {
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
    }
}
