package com.example.data.repository

import com.example.data.model.ImportantFact
import com.example.data.model.PlayerHonour
import com.example.data.model.TeamMatchOutcome
import com.example.data.model.TeamProfile
import com.example.data.model.TeamRecentMatch
import com.example.data.model.TeamRecordSummary
import com.example.data.model.TeamSearchItem
import com.example.data.remote.SportsDbTeamDto
import com.example.data.remote.SportsDbTeamEventDto
import com.example.data.remote.TeamApiService
import com.example.data.remote.WikiSummaryResponse
import com.example.data.remote.WikipediaApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class TeamRepository(
    private val teamApi: TeamApiService = TeamApiService.create(),
    private val wikiApi: WikipediaApiService = WikipediaApiService.create()
) {
    private val teamCache = ConcurrentHashMap<String, TeamProfile>()

    suspend fun searchTeams(query: String): List<TeamSearchItem> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return@withContext emptyList()

        val dbResults = runCatching {
            teamApi.searchTeams(cleaned).teams.orEmpty().mapNotNull { dto ->
                val name = dto.strTeam?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null
                TeamSearchItem(
                    id = dto.idTeam ?: name,
                    name = name,
                    sport = dto.strSport?.takeIf { it.isNotBlank() } ?: "Sports",
                    league = dto.strLeague?.takeIf { it.isNotBlank() } ?: "Pro League",
                    country = dto.strCountry.orEmpty(),
                    formedYear = dto.intFormedYear?.takeIf { it.isNotBlank() && it != "0" },
                    badgeUrl = dto.strBadge?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())

        if (dbResults.isNotEmpty()) {
            return@withContext dbResults.distinctBy { it.name.lowercase() }.take(15)
        }

        // Fallback to Wikipedia sports team search
        runCatching {
            wikiApi.searchArticles(query = "$cleaned sports team club").query?.search.orEmpty()
                .mapNotNull { hit ->
                    val title = hit.title?.trim().orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    TeamSearchItem(
                        id = title,
                        name = title,
                        sport = "Sports Team",
                        league = "History & Match Record",
                        country = "",
                        formedYear = null,
                        badgeUrl = null
                    )
                }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchTeamProfile(
        teamName: String,
        sportHint: String? = null,
        badgeHint: String? = null,
        liveRecordHint: String? = null
    ): Result<TeamProfile> = withContext(Dispatchers.IO) {
        val cacheKey = teamName.trim().lowercase()
        teamCache[cacheKey]?.let { cached ->
            if (liveRecordHint.isNullOrBlank()) {
                return@withContext Result.success(cached)
            }
        }

        runCatching {
            coroutineScope {
                val dbDeferred = async {
                    runCatching {
                        val teams = teamApi.searchTeams(teamName).teams.orEmpty()
                        teams.firstOrNull { it.strTeam.equals(teamName, ignoreCase = true) }
                            ?: teams.firstOrNull()
                    }.getOrNull()
                }

                val wikiDeferred = async {
                    fetchBestTeamWikiSummary(teamName, sportHint)
                }

                val dbTeam: SportsDbTeamDto? = dbDeferred.await()
                val wikiPair = wikiDeferred.await()
                val resolvedTitle = wikiPair?.first ?: teamName
                val wikiSummary = wikiPair?.second

                val fullExtractDeferred = async {
                    runCatching {
                        wikiApi.getFullExtract(titles = resolvedTitle)
                            .query?.pages?.values?.firstOrNull()?.extract.orEmpty()
                    }.getOrDefault("")
                }

                val recentMatchesDeferred = async {
                    val id = dbTeam?.idTeam ?: return@async emptyList()
                    val resolvedName = dbTeam.strTeam ?: teamName
                    runCatching {
                        val resp = teamApi.getLastEvents(id)
                        val events = resp.results ?: resp.events.orEmpty()
                        events.mapNotNull { mapEventToRecentMatch(it, resolvedName) }
                    }.getOrDefault(emptyList())
                }

                val fullExtract = fullExtractDeferred.await()
                val recentMatches = recentMatchesDeferred.await()

                val resolvedName = dbTeam?.strTeam?.takeIf { it.isNotBlank() }
                    ?: wikiSummary?.title
                    ?: teamName
                val resolvedSport = dbTeam?.strSport?.takeIf { it.isNotBlank() }
                    ?: sportHint
                    ?: "Sports"
                val resolvedLeague = dbTeam?.strLeague?.takeIf { it.isNotBlank() }
                    ?: "International / Pro"
                val resolvedCountry = dbTeam?.strCountry?.takeIf { it.isNotBlank() }
                    ?: "Global"
                val formedYear = dbTeam?.intFormedYear?.takeIf { it.isNotBlank() && it != "0" }
                    ?: extractFoundedYear(fullExtract)
                val stadium = dbTeam?.strStadium?.takeIf { it.isNotBlank() }
                val capacity = dbTeam?.intStadiumCapacity?.takeIf { it.isNotBlank() && it != "0" }

                val combinedText = listOf(
                    wikiSummary?.extract.orEmpty(),
                    fullExtract,
                    dbTeam?.strDescriptionEN.orEmpty()
                ).filter { it.isNotBlank() }.joinToString("\n")

                val firstMatchFact = extractFirstMatchFact(combinedText, formedYear, resolvedName)
                val historicalRecordNote = extractHistoricalRecordFact(combinedText)
                val recordSummary = computeRecordSummary(
                    recentMatches = recentMatches,
                    liveRecordHint = liveRecordHint,
                    historicalNote = historicalRecordNote
                )

                val honours = PlayerRepository.extractAchievementsFromText(combinedText)
                val paragraphs = PlayerRepository.extractHistoryParagraphs(
                    fullExtract = fullExtract.ifBlank { wikiSummary?.extract.orEmpty() },
                    fallbackBio = dbTeam?.strDescriptionEN.orEmpty()
                )

                val importantFacts = buildTeamImportantFacts(
                    name = resolvedName,
                    sport = resolvedSport,
                    league = resolvedLeague,
                    country = resolvedCountry,
                    formedYear = formedYear,
                    stadium = stadium,
                    stadiumCapacity = capacity,
                    firstMatchFact = firstMatchFact,
                    recordSummary = recordSummary,
                    honours = honours
                )

                val profile = TeamProfile(
                    name = resolvedName,
                    sport = resolvedSport,
                    league = resolvedLeague,
                    country = resolvedCountry,
                    formedYear = formedYear,
                    stadium = stadium,
                    stadiumCapacity = capacity,
                    badgeUrl = dbTeam?.strBadge?.takeIf { it.isNotBlank() }
                        ?: badgeHint
                        ?: wikiSummary?.thumbnail?.source?.takeIf { it.isNotBlank() },
                    bannerUrl = dbTeam?.strBanner?.takeIf { it.isNotBlank() },
                    subtitle = wikiSummary?.description?.takeIf { it.isNotBlank() }
                        ?: "$resolvedSport • $resolvedLeague",
                    firstMatchFact = firstMatchFact,
                    recordSummary = recordSummary,
                    recentMatches = recentMatches,
                    importantFacts = importantFacts,
                    honours = honours,
                    historyParagraphs = paragraphs,
                    wikiUrl = wikiSummary?.content_urls?.mobile?.page ?: wikiSummary?.content_urls?.desktop?.page
                )

                teamCache[cacheKey] = profile
                profile
            }
        }
    }

    private suspend fun fetchBestTeamWikiSummary(
        teamName: String,
        sportHint: String?
    ): Pair<String, WikiSummaryResponse>? {
        val slug = teamName.trim().replace(" ", "_")
        val direct = runCatching { wikiApi.getPageSummary(slug) }.getOrNull()
        if (direct != null && !direct.extract.isNullOrBlank() && direct.description?.contains("disambiguation", ignoreCase = true) != true) {
            return direct.title.orEmpty().ifBlank { teamName } to direct
        }

        val query = listOfNotNull(teamName, sportHint, "team").joinToString(" ")
        val firstHit = runCatching {
            wikiApi.searchArticles(query = query, limit = 3).query?.search?.firstOrNull()?.title
        }.getOrNull() ?: return null

        val hitSummary = runCatching {
            wikiApi.getPageSummary(firstHit.replace(" ", "_"))
        }.getOrNull() ?: return null

        return firstHit to hitSummary
    }

    companion object {
        fun mapEventToRecentMatch(dto: SportsDbTeamEventDto, teamName: String): TeamRecentMatch? {
            val home = dto.strHomeTeam?.trim().orEmpty()
            val away = dto.strAwayTeam?.trim().orEmpty()
            if (home.isBlank() && away.isBlank()) return null

            val homeScoreStr = dto.intHomeScore?.trim().orEmpty()
            val awayScoreStr = dto.intAwayScore?.trim().orEmpty()
            val homeInt = homeScoreStr.toIntOrNull()
            val awayInt = awayScoreStr.toIntOrNull()

            val isHome = home.contains(teamName, ignoreCase = true) ||
                teamName.contains(home, ignoreCase = true)

            val outcome = when {
                homeInt == null || awayInt == null -> TeamMatchOutcome.SCHEDULED
                homeInt == awayInt -> TeamMatchOutcome.DRAW
                isHome && homeInt > awayInt -> TeamMatchOutcome.WIN
                !isHome && awayInt > homeInt -> TeamMatchOutcome.WIN
                else -> TeamMatchOutcome.LOSS
            }

            return TeamRecentMatch(
                id = dto.idEvent ?: "${dto.dateEvent}_${home}_${away}",
                title = dto.strEvent?.takeIf { it.isNotBlank() } ?: "$away at $home",
                league = dto.strLeague.orEmpty(),
                date = dto.dateEvent.orEmpty(),
                homeTeam = home,
                awayTeam = away,
                homeScore = homeScoreStr.ifBlank { "-" },
                awayScore = awayScoreStr.ifBlank { "-" },
                outcome = outcome
            )
        }

        fun computeRecordSummary(
            recentMatches: List<TeamRecentMatch>,
            liveRecordHint: String? = null,
            historicalNote: String? = null
        ): TeamRecordSummary {
            // Try parsing a live season W-L or W-L-D record string like "45-18" or "20-5-3" first if available
            val hintMatch = liveRecordHint?.let {
                Regex("""(\d+)\s*[-–]\s*(\d+)(?:\s*[-–]\s*(\d+))?""").find(it)
            }
            if (hintMatch != null) {
                val w = hintMatch.groupValues[1].toIntOrNull() ?: 0
                val l = hintMatch.groupValues[2].toIntOrNull() ?: 0
                val d = hintMatch.groupValues.getOrNull(3)?.toIntOrNull() ?: 0
                val total = w + l + d
                if (total > 0) {
                    return TeamRecordSummary(
                        played = total,
                        wins = w,
                        losses = l,
                        draws = d,
                        sourceLabel = "Current Season Record",
                        historicalRecordNote = historicalNote
                    )
                }
            }

            val completed = recentMatches.filter { it.outcome != TeamMatchOutcome.SCHEDULED }
            val wins = completed.count { it.outcome == TeamMatchOutcome.WIN }
            val losses = completed.count { it.outcome == TeamMatchOutcome.LOSS }
            val draws = completed.count { it.outcome == TeamMatchOutcome.DRAW }

            return TeamRecordSummary(
                played = completed.size,
                wins = wins,
                losses = losses,
                draws = draws,
                sourceLabel = if (completed.isNotEmpty()) {
                    "Last ${completed.size} Official Matches"
                } else {
                    "Historical Record Overview"
                },
                historicalRecordNote = historicalNote
            )
        }

        fun extractFoundedYear(text: String): String? {
            if (text.isBlank()) return null
            val regex = Regex("""(?:founded|established|formed|created)\s+(?:in\s+)?(18\d{2}|19\d{2}|20\d{2})""", RegexOption.IGNORE_CASE)
            return regex.find(text)?.groupValues?.getOrNull(1)
        }

        fun extractFirstMatchFact(text: String, formedYear: String?, teamName: String): String {
            if (text.isNotBlank()) {
                val sentences = text.replace("\n", " ")
                    .split(Regex("""(?<=[.!?])\s+"""))
                    .map { it.trim() }
                val firstMatchKeywords = listOf(
                    "first match", "first official", "first international", "first test",
                    "inaugural match", "inaugural season", "played their first", "debut match",
                    "first game"
                )
                val matchSentence = sentences.firstOrNull { s ->
                    s.length in 35..240 && firstMatchKeywords.any { kw -> s.contains(kw, ignoreCase = true) }
                }
                if (!matchSentence.isNullOrBlank()) return matchSentence

                val foundedSentence = sentences.firstOrNull { s ->
                    s.length in 35..220 && (s.contains("founded", ignoreCase = true) || s.contains("established", ignoreCase = true))
                }
                if (!foundedSentence.isNullOrBlank()) return foundedSentence
            }

            return if (!formedYear.isNullOrBlank()) {
                "$teamName was officially established in $formedYear and has competed across major domestic and international competitions since its debut era."
            } else {
                "$teamName carries a rich competitive heritage across official league and championship tournaments."
            }
        }

        fun extractHistoricalRecordFact(text: String): String? {
            if (text.isBlank()) return null
            val sentences = text.replace("\n", " ")
                .split(Regex("""(?<=[.!?])\s+"""))
                .map { it.trim() }
            val recordKeywords = listOf(
                "all-time", "won ", "championships", "titles", "record of", "matches won", "win percentage"
            )
            return sentences.firstOrNull { s ->
                s.length in 35..210 && recordKeywords.any { kw -> s.contains(kw, ignoreCase = true) }
            }
        }

        fun buildTeamImportantFacts(
            name: String,
            sport: String,
            league: String,
            country: String,
            formedYear: String?,
            stadium: String?,
            stadiumCapacity: String?,
            firstMatchFact: String,
            recordSummary: TeamRecordSummary,
            honours: List<PlayerHonour>
        ): List<ImportantFact> {
            val facts = mutableListOf<ImportantFact>()

            facts.add(
                ImportantFact(
                    label = "Founded & Origin",
                    value = formedYear?.let { "Est. $it • $country" } ?: "$country • $sport",
                    detail = "Competes in $league"
                )
            )

            facts.add(
                ImportantFact(
                    label = "First Match & Debut Era",
                    value = formedYear ?: "Historic Debut",
                    detail = firstMatchFact
                )
            )

            if (recordSummary.played > 0) {
                facts.add(
                    ImportantFact(
                        label = "Win / Loss Record (${recordSummary.sourceLabel})",
                        value = "${recordSummary.wins}W – ${recordSummary.losses}L" +
                            if (recordSummary.draws > 0) " – ${recordSummary.draws}D" else "",
                        detail = "Win Rate: ${recordSummary.winPercentage}% across ${recordSummary.played} recorded matches" +
                            (recordSummary.historicalRecordNote?.let { " • $it" } ?: "")
                    )
                )
            } else if (!recordSummary.historicalRecordNote.isNullOrBlank()) {
                facts.add(
                    ImportantFact(
                        label = "Competitive Record",
                        value = "Historic Standing",
                        detail = recordSummary.historicalRecordNote
                    )
                )
            }

            if (!stadium.isNullOrBlank()) {
                facts.add(
                    ImportantFact(
                        label = "Home Arena / Stadium",
                        value = stadium,
                        detail = stadiumCapacity?.let { "Official Capacity: $it spectators" }
                            ?: "Primary home venue of $name"
                    )
                )
            }

            if (honours.isNotEmpty()) {
                facts.add(
                    ImportantFact(
                        label = "Major Championships & Honours",
                        value = "${honours.size}+ Key Milestones",
                        detail = honours.first().title
                    )
                )
            }

            return facts
        }
    }
}
