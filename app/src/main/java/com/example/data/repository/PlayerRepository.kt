package com.example.data.repository

import com.example.data.model.ImportantFact
import com.example.data.model.PlayerHonour
import com.example.data.model.PlayerMilestone
import com.example.data.model.PlayerProfile
import com.example.data.model.PlayerSearchItem
import com.example.data.model.PlayerTeamHistory
import com.example.data.remote.SportsDbPlayerDto
import com.example.data.remote.TheSportsDbApiService
import com.example.data.remote.WikipediaApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class PlayerRepository(
    private val sportsDb: TheSportsDbApiService = TheSportsDbApiService.create(),
    private val wikiApi: WikipediaApiService = WikipediaApiService.create()
) {
    private val profileCache = ConcurrentHashMap<String, PlayerProfile>()

    suspend fun searchPlayers(query: String): List<PlayerSearchItem> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return@withContext emptyList()

        val dbDeferred = runCatching {
            sportsDb.searchPlayers(cleaned).player.orEmpty().mapNotNull { dto ->
                val name = dto.strPlayer?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null
                PlayerSearchItem(
                    id = dto.idPlayer ?: name,
                    name = name,
                    sport = dto.strSport?.takeIf { it.isNotBlank() } ?: "Sports",
                    team = dto.strTeam?.takeIf { it.isNotBlank() && !it.startsWith("_") } ?: "Pro Athlete",
                    nationality = dto.strNationality.orEmpty(),
                    position = dto.strPosition.orEmpty(),
                    thumbUrl = dto.strCutout?.takeIf { it.isNotBlank() } ?: dto.strThumb?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())

        if (dbDeferred.isNotEmpty()) {
            return@withContext dbDeferred.distinctBy { it.name.lowercase() }.take(15)
        }

        // Fallback to Wikipedia athlete search if TheSportsDB returned empty
        runCatching {
            wikiApi.searchArticles(query = "$cleaned athlete sport player").query?.search.orEmpty()
                .mapNotNull { hit ->
                    val title = hit.title?.trim().orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    PlayerSearchItem(
                        id = title,
                        name = title,
                        sport = "Athlete",
                        team = "Biography & Achievements",
                        nationality = "",
                        position = "",
                        thumbUrl = null
                    )
                }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPlayerProfile(
        playerName: String,
        sportHint: String? = null,
        portraitHint: String? = null
    ): Result<PlayerProfile> = withContext(Dispatchers.IO) {
        val cacheKey = playerName.trim().lowercase()
        profileCache[cacheKey]?.let { return@withContext Result.success(it) }

        runCatching {
            coroutineScope {
                val sportsDbDeferred = async {
                    runCatching {
                        val players = sportsDb.searchPlayers(playerName).player.orEmpty()
                        players.firstOrNull { it.strPlayer.equals(playerName, ignoreCase = true) }
                            ?: players.firstOrNull()
                    }.getOrNull()
                }

                val wikiSummaryDeferred = async {
                    fetchBestWikiSummary(playerName, sportHint)
                }

                val dbPlayer: SportsDbPlayerDto? = sportsDbDeferred.await()
                val wikiTitleAndSummary = wikiSummaryDeferred.await()
                val resolvedTitle = wikiTitleAndSummary?.first ?: playerName
                val wikiSummary = wikiTitleAndSummary?.second

                val fullExtractDeferred = async {
                    runCatching {
                        wikiApi.getFullExtract(titles = resolvedTitle)
                            .query?.pages?.values?.firstOrNull()?.extract.orEmpty()
                    }.getOrDefault("")
                }

                val honoursDeferred = async {
                    val id = dbPlayer?.idPlayer ?: return@async emptyList()
                    runCatching {
                        sportsDb.lookupHonours(id).honours.orEmpty().mapNotNull { h ->
                            val title = h.strHonour?.trim().orEmpty()
                            if (title.isBlank()) return@mapNotNull null
                            PlayerHonour(
                                title = title,
                                season = h.strSeason?.trim().orEmpty(),
                                team = h.strTeam?.trim().orEmpty()
                            )
                        }
                    }.getOrDefault(emptyList())
                }

                val teamsDeferred = async {
                    val id = dbPlayer?.idPlayer ?: return@async emptyList()
                    runCatching {
                        val resp = sportsDb.lookupFormerTeams(id)
                        val list = resp.formerteams ?: resp.formertems.orEmpty()
                        list.mapNotNull { t ->
                            val teamName = t.strFormerTeam?.trim().orEmpty()
                            if (teamName.isBlank()) return@mapNotNull null
                            PlayerTeamHistory(
                                teamName = teamName,
                                joined = t.strJoined?.trim().orEmpty(),
                                departed = t.strDeparted?.trim().orEmpty(),
                                moveType = t.strMoveType?.trim().orEmpty(),
                                badgeUrl = t.strBadge?.takeIf { it.isNotBlank() }
                            )
                        }
                    }.getOrDefault(emptyList())
                }

                val milestonesDeferred = async {
                    val id = dbPlayer?.idPlayer ?: return@async emptyList()
                    runCatching {
                        sportsDb.lookupMilestones(id).milestones.orEmpty().mapNotNull { m ->
                            val title = m.strMilestone?.trim().orEmpty()
                            if (title.isBlank()) return@mapNotNull null
                            PlayerMilestone(
                                title = title,
                                date = m.dateMilestone?.trim().orEmpty()
                            )
                        }
                    }.getOrDefault(emptyList())
                }

                val fullExtract = fullExtractDeferred.await()
                val dbHonours = honoursDeferred.await()
                val dbTeams = teamsDeferred.await()
                val dbMilestones = milestonesDeferred.await()

                val combinedBio = when {
                    !wikiSummary?.extract.isNullOrBlank() -> wikiSummary?.extract.orEmpty()
                    !dbPlayer?.strDescriptionEN.isNullOrBlank() -> dbPlayer?.strDescriptionEN.orEmpty()
                    fullExtract.isNotBlank() -> fullExtract.take(900)
                    else -> "Biography details are currently unavailable for $playerName."
                }

                val narrativeParagraphs = extractHistoryParagraphs(
                    fullExtract = fullExtract,
                    fallbackBio = dbPlayer?.strDescriptionEN.orEmpty()
                )

                val finalHonours = if (dbHonours.isNotEmpty()) {
                    dbHonours.distinctBy { "${it.title}_${it.season}" }.take(25)
                } else {
                    extractAchievementsFromText(fullExtract.ifBlank { combinedBio })
                }

                val finalMilestones = if (dbMilestones.isNotEmpty()) {
                    dbMilestones.take(15)
                } else {
                    extractMilestonesFromText(fullExtract.ifBlank { combinedBio })
                }

                val cleanTeam = dbPlayer?.strTeam
                    ?.takeIf { it.isNotBlank() && !it.startsWith("_") }
                    ?: "International / Pro"

                val portrait = dbPlayer?.strCutout?.takeIf { it.isNotBlank() }
                    ?: dbPlayer?.strThumb?.takeIf { it.isNotBlank() }
                    ?: wikiSummary?.thumbnail?.source?.takeIf { it.isNotBlank() }
                    ?: wikiSummary?.originalimage?.source?.takeIf { it.isNotBlank() }
                    ?: portraitHint

                val resolvedName = dbPlayer?.strPlayer?.takeIf { it.isNotBlank() } ?: wikiSummary?.title ?: playerName
                val resolvedSport = dbPlayer?.strSport?.takeIf { it.isNotBlank() } ?: sportHint ?: "Sports"
                val resolvedNationality = dbPlayer?.strNationality?.takeIf { it.isNotBlank() } ?: "International"
                val resolvedPosition = dbPlayer?.strPosition?.takeIf { it.isNotBlank() } ?: "Athlete"
                val resolvedBirthDate = dbPlayer?.dateBorn?.takeIf { it.isNotBlank() }
                val resolvedBirthPlace = dbPlayer?.strBirthLocation?.takeIf { it.isNotBlank() }

                val facts = buildImportantFacts(
                    sport = resolvedSport,
                    currentTeam = cleanTeam,
                    nationality = resolvedNationality,
                    position = resolvedPosition,
                    birthDate = resolvedBirthDate,
                    birthPlace = resolvedBirthPlace,
                    honours = finalHonours,
                    teamHistory = dbTeams,
                    milestones = finalMilestones,
                    bioText = fullExtract.ifBlank { combinedBio }
                )

                val profile = PlayerProfile(
                    name = resolvedName,
                    sport = resolvedSport,
                    currentTeam = cleanTeam,
                    nationality = resolvedNationality,
                    position = resolvedPosition,
                    jerseyNumber = dbPlayer?.strNumber?.takeIf { it.isNotBlank() && it != "0" },
                    birthDate = resolvedBirthDate,
                    birthPlace = resolvedBirthPlace,
                    height = dbPlayer?.strHeight?.takeIf { it.isNotBlank() && it != "0" },
                    weight = dbPlayer?.strWeight?.takeIf { it.isNotBlank() && it != "0" },
                    portraitUrl = portrait,
                    subtitle = wikiSummary?.description?.takeIf { it.isNotBlank() }
                        ?: "$resolvedPosition • $cleanTeam",
                    lifeStory = combinedBio,
                    earlyLifeAndCareer = narrativeParagraphs,
                    importantFacts = facts,
                    honours = finalHonours,
                    teamHistory = dbTeams,
                    milestones = finalMilestones,
                    wikiUrl = wikiSummary?.content_urls?.mobile?.page ?: wikiSummary?.content_urls?.desktop?.page
                )

                profileCache[cacheKey] = profile
                profile
            }
        }
    }

    private suspend fun fetchBestWikiSummary(
        playerName: String,
        sportHint: String?
    ): Pair<String, com.example.data.remote.WikiSummaryResponse>? {
        val directSlug = playerName.trim().replace(" ", "_")
        val direct = runCatching { wikiApi.getPageSummary(directSlug) }.getOrNull()
        if (direct != null && !direct.extract.isNullOrBlank() && direct.description?.contains("disambiguation", ignoreCase = true) != true) {
            return direct.title.orEmpty().ifBlank { playerName } to direct
        }

        val searchQuery = listOfNotNull(playerName, sportHint).joinToString(" ")
        val firstHitTitle = runCatching {
            wikiApi.searchArticles(query = searchQuery, limit = 3).query?.search?.firstOrNull()?.title
        }.getOrNull() ?: return null

        val hitSummary = runCatching {
            wikiApi.getPageSummary(firstHitTitle.replace(" ", "_"))
        }.getOrNull() ?: return null

        return firstHitTitle to hitSummary
    }

    companion object {
        fun extractHistoryParagraphs(fullExtract: String, fallbackBio: String): List<String> {
            val source = fullExtract.ifBlank { fallbackBio }
            if (source.isBlank()) return emptyList()
            return source.split("\n")
                .map { it.trim() }
                .filter { line ->
                    line.length >= 60 && !line.startsWith("==")
                }
                .distinct()
                .take(8)
        }

        fun extractAchievementsFromText(text: String): List<PlayerHonour> {
            if (text.isBlank()) return emptyList()
            val keywords = listOf(
                "won", "champion", "world cup", "mvp", "award", "trophy", "title", "medal",
                "record", "ballon d'or", "grand slam", "ipl", "super bowl", "golden boot",
                "padma", "arjuna", "khel ratna", "hall of fame", "all-star", "championship"
            )
            val yearRegex = Regex("""\b(19\d{2}|20\d{2})\b""")
            val sentences = text.replace("\n", " ")
                .split(Regex("""(?<=[.!?])\s+"""))
                .map { it.trim() }
                .filter { s ->
                    s.length in 30..210 && keywords.any { kw -> s.contains(kw, ignoreCase = true) }
                }
                .distinct()
                .take(10)

            return sentences.map { sentence ->
                val year = yearRegex.find(sentence)?.value.orEmpty()
                PlayerHonour(
                    title = sentence,
                    season = year,
                    team = "Career Highlight"
                )
            }
        }

        fun extractMilestonesFromText(text: String): List<PlayerMilestone> {
            if (text.isBlank()) return emptyList()
            val yearRegex = Regex("""\b(19\d{2}|20\d{2})\b""")
            val milestoneWords = listOf("debut", "born", "joined", "drafted", "signed", "retired", "captain", "first", "became", "surpassed")
            return text.replace("\n", " ")
                .split(Regex("""(?<=[.!?])\s+"""))
                .map { it.trim() }
                .filter { s ->
                    s.length in 35..195 && yearRegex.containsMatchIn(s) &&
                        milestoneWords.any { w -> s.contains(w, ignoreCase = true) }
                }
                .distinct()
                .take(8)
                .map { s ->
                    PlayerMilestone(
                        title = s,
                        date = yearRegex.find(s)?.value ?: "History"
                    )
                }
        }

        fun buildImportantFacts(
            sport: String,
            currentTeam: String,
            nationality: String,
            position: String,
            birthDate: String?,
            birthPlace: String?,
            honours: List<PlayerHonour>,
            teamHistory: List<PlayerTeamHistory>,
            milestones: List<PlayerMilestone>,
            bioText: String
        ): List<ImportantFact> {
            val list = mutableListOf<ImportantFact>()

            if (!birthDate.isNullOrBlank() || !birthPlace.isNullOrBlank()) {
                list.add(
                    ImportantFact(
                        label = "Origin & Birth",
                        value = listOfNotNull(birthDate, birthPlace).joinToString(" • "),
                        detail = "Represents $nationality in $sport"
                    )
                )
            } else {
                list.add(
                    ImportantFact(
                        label = "Nationality & Discipline",
                        value = "$nationality • $sport",
                        detail = "Role: $position"
                    )
                )
            }

            if (honours.isNotEmpty()) {
                val topHonour = honours.first()
                list.add(
                    ImportantFact(
                        label = "Major Honours Recorded",
                        value = "${honours.size}+ Achievements",
                        detail = listOf(topHonour.title, topHonour.season).filter { it.isNotBlank() }.joinToString(" • ")
                    )
                )
            }

            if (teamHistory.isNotEmpty()) {
                val firstClub = teamHistory.last()
                val clubNames = (listOf(currentTeam) + teamHistory.map { it.teamName })
                    .filter { it.isNotBlank() && it != "International / Pro" }
                    .distinct()
                    .take(4)
                list.add(
                    ImportantFact(
                        label = "Club & Team Journey",
                        value = "${clubNames.size} Notable Teams",
                        detail = if (firstClub.joined.isNotBlank()) {
                            "Started at ${firstClub.teamName} (${firstClub.joined}) • ${clubNames.joinToString(", ")}"
                        } else {
                            clubNames.joinToString(" • ")
                        }
                    )
                )
            }

            val debutSentence = bioText.replace("\n", " ")
                .split(Regex("""(?<=[.!?])\s+"""))
                .firstOrNull { s ->
                    s.length in 35..180 && (s.contains("debut", ignoreCase = true) || s.contains("first match", ignoreCase = true))
                }
            if (!debutSentence.isNullOrBlank()) {
                val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(debutSentence)?.value ?: "Career Start"
                list.add(
                    ImportantFact(
                        label = "Debut & Early Breakthrough",
                        value = year,
                        detail = debutSentence.trim()
                    )
                )
            } else if (milestones.isNotEmpty()) {
                val m = milestones.first()
                list.add(
                    ImportantFact(
                        label = "Key Career Milestone",
                        value = m.date.ifBlank { "Historic" },
                        detail = m.title
                    )
                )
            }

            val recordSentence = bioText.replace("\n", " ")
                .split(Regex("""(?<=[.!?])\s+"""))
                .firstOrNull { s ->
                    s.length in 35..190 && (
                        s.contains("record", ignoreCase = true) ||
                            s.contains("all-time", ignoreCase = true) ||
                            s.contains("only player", ignoreCase = true) ||
                            s.contains("first player", ignoreCase = true)
                        )
                }
            if (!recordSentence.isNullOrBlank()) {
                list.add(
                    ImportantFact(
                        label = "Historic Record",
                        value = "Hallmark Fact",
                        detail = recordSentence.trim()
                    )
                )
            }

            return list.distinctBy { it.label }.take(6)
        }
    }
}
