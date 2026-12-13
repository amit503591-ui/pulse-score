package com.example.data.remote

import com.example.data.model.BattingScoreRow
import com.example.data.model.BowlingScoreRow
import com.example.data.model.CricketInningsScorecard
import com.example.data.model.MatchLeaderItem
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.SportEvent
import com.example.data.model.SportsLeague
import com.example.data.model.TeamCompetitor
import com.example.data.model.TeamStatRow
import com.squareup.moshi.Moshi
import java.util.Locale
import kotlin.math.abs

data class ParsedCricketSummary(
    val event: SportEvent,
    val attendance: Int?,
    val weatherDisplay: String?,
    val weatherTempF: Int?,
    val teamStats: List<TeamStatRow>,
    val keyPlays: List<MatchPlayItem>,
    val leaders: List<MatchLeaderItem>,
    val awayLineup: List<String> = emptyList(),
    val homeLineup: List<String> = emptyList(),
    val cricketScorecards: List<CricketInningsScorecard> = emptyList()
)

/**
 * Defensive untyped JSON parser for ESPN Cricket polymorphic payloads:
 * - `site.web.api.espn.com/apis/v2/scoreboard/header?sport=cricket`
 * - `site.api.espn.com/apis/personalized/v2/scoreboard/header?sport=cricket`
 * - `site.api.espn.com/apis/site/v2/sports/cricket/scorepanel`
 * - `site.web.api.espn.com/apis/site/v2/sports/cricket/{seriesId}/summary?event={id}`
 *
 * Uses Moshi's lenient untyped tree (`Map<*, *>` / `List<*>`) so it works identically on Android
 * and pure JVM unit tests with zero DTO deserialization crashes when ESPN switches between flat
 * and nested JSON shapes (`status` string vs object, flat `competitors` vs `competitions[0]`,
 * string/number/object `score`, or `linescores`).
 */
object CricketJsonParser {

    private val rawAdapter = Moshi.Builder()
        .build()
        .adapter(Any::class.java)
        .lenient()

    fun parseScoreboardJson(
        rawJson: String,
        leagueResolver: (String) -> SportsLeague,
        formatStartTime: (String) -> String
    ): List<SportEvent> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()

        val root = runCatching { rawAdapter.fromJson(trimmed) }.getOrNull().asObj() ?: return emptyList()
        val collected = mutableListOf<SportEvent>()

        // Shape 1: scoreboard/header -> sports[].leagues[].events[]
        root.arr("sports").forEach { sportNode ->
            val sportObj = sportNode.asObj() ?: return@forEach
            sportObj.arr("leagues").forEach { leagueNode ->
                val leagueObj = leagueNode.asObj() ?: return@forEach
                val leagueId = leagueObj.str("id")
                val leagueName = leagueObj.str("name")
                    ?: leagueObj.str("shortName")
                    ?: leagueObj.str("abbreviation")
                    ?: "International Cricket"
                collectEventsArray(
                    eventsArr = leagueObj.arr("events"),
                    seriesId = leagueId,
                    seriesName = leagueName,
                    leagueResolver = leagueResolver,
                    formatStartTime = formatStartTime,
                    target = collected
                )
            }
        }

        // Shape 2: scorepanel -> scores[].events[] and/or scores[].leagues[].events[]
        root.arr("scores").forEach { groupNode ->
            val groupObj = groupNode.asObj() ?: return@forEach
            val groupLeagues = groupObj.arr("leagues")
            val firstLeagueObj = groupLeagues.firstOrNull().asObj()
            val groupLeagueId = firstLeagueObj?.str("id")
            val groupLeagueName = firstLeagueObj?.str("name")
                ?: firstLeagueObj?.str("shortName")
                ?: groupObj.str("name")
                ?: "International Cricket"

            collectEventsArray(
                eventsArr = groupObj.arr("events"),
                seriesId = groupLeagueId,
                seriesName = groupLeagueName,
                leagueResolver = leagueResolver,
                formatStartTime = formatStartTime,
                target = collected
            )

            groupLeagues.forEach { lNode ->
                val lObj = lNode.asObj() ?: return@forEach
                val lId = lObj.str("id") ?: groupLeagueId
                val lName = lObj.str("name") ?: lObj.str("shortName") ?: groupLeagueName
                collectEventsArray(
                    eventsArr = lObj.arr("events"),
                    seriesId = lId,
                    seriesName = lName,
                    leagueResolver = leagueResolver,
                    formatStartTime = formatStartTime,
                    target = collected
                )
            }
        }

        // Shape 3: standard scoreboard -> events[] with optional leagues[0]
        val topEvents = root.arr("events")
        if (topEvents.isNotEmpty()) {
            val topLeagueObj = root.arr("leagues").firstOrNull().asObj()
            collectEventsArray(
                eventsArr = topEvents,
                seriesId = topLeagueObj?.str("id"),
                seriesName = topLeagueObj?.str("name")
                    ?: topLeagueObj?.str("shortName")
                    ?: "International Cricket",
                leagueResolver = leagueResolver,
                formatStartTime = formatStartTime,
                target = collected
            )
        }

        return collected
    }

    fun parseCricketSummaryJson(
        rawJson: String,
        fallbackEvent: SportEvent,
        formatStartTime: (String) -> String
    ): ParsedCricketSummary? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        val root = runCatching { rawAdapter.fromJson(trimmed) }.getOrNull().asObj() ?: return null

        val headerObj = root.obj("header")
        val headerComp = headerObj?.arr("competitions")?.firstOrNull().asObj()
        val headerEventName = headerObj?.str("name") ?: fallbackEvent.name
        val headerShortName = headerObj?.str("shortName") ?: fallbackEvent.shortName
        val headerLeagueId = headerObj?.obj("league")?.str("id") ?: fallbackEvent.rawLeaguePath
        val headerLeagueName = headerObj?.obj("league")?.str("name") ?: fallbackEvent.headlineNote

        val parsedFromHeader = if (headerObj != null && headerComp != null) {
            parseCompetitionNode(
                eventId = headerObj.str("id") ?: fallbackEvent.id,
                eventName = headerEventName,
                eventShortName = headerShortName,
                eventDate = headerComp.str("date") ?: fallbackEvent.startTimeIso,
                node = headerComp,
                parentEvent = headerObj,
                seriesId = headerLeagueId,
                seriesName = headerLeagueName,
                league = fallbackEvent.league,
                formatStartTime = formatStartTime
            )
        } else {
            null
        }

        val gameInfo = root.obj("gameInfo")
        val venueObj = gameInfo?.obj("venue") ?: root.obj("match")?.obj("venue")
        val weatherObj = gameInfo?.obj("weather")

        val matchNote = root.str("matchNote")
            ?: headerObj?.str("gameNote")
            ?: headerComp?.str("statusText")
            ?: headerComp?.arr("notes")?.firstOrNull().asObj()?.str("headline")
            ?: root.obj("match")?.str("statusText")

        val baseEvent = parsedFromHeader ?: fallbackEvent
        val enrichedEvent = baseEvent.copy(
            rawLeaguePath = baseEvent.rawLeaguePath ?: fallbackEvent.rawLeaguePath,
            venueName = baseEvent.venueName
                ?: venueObj?.str("fullName")
                ?: venueObj?.str("name"),
            venueLocation = baseEvent.venueLocation
                ?: buildAddressLocation(venueObj?.obj("address"))
                ?: venueObj?.str("city"),
            statusDetail = matchNote?.takeIf { it.isNotBlank() } ?: baseEvent.statusDetail,
            headlineNote = baseEvent.headlineNote ?: fallbackEvent.headlineNote
        )

        val attendance = gameInfo?.intOrNull("attendance")
            ?: headerComp?.intOrNull("attendance")

        val (awayLineup, homeLineup) = extractCricketLineups(root, enrichedEvent)
        val leaders = extractCricketLeaders(root, enrichedEvent)
        val scorecards = extractCricketScorecards(
            root = root,
            event = enrichedEvent,
            awayLineup = awayLineup,
            homeLineup = homeLineup,
            leaders = leaders
        )

        return ParsedCricketSummary(
            event = enrichedEvent,
            attendance = attendance,
            weatherDisplay = weatherObj?.str("displayValue"),
            weatherTempF = weatherObj?.intOrNull("temperature"),
            teamStats = extractTeamStats(root, enrichedEvent),
            keyPlays = extractCricketPlays(root, enrichedEvent),
            leaders = leaders,
            awayLineup = awayLineup,
            homeLineup = homeLineup,
            cricketScorecards = scorecards
        )
    }

    private fun collectEventsArray(
        eventsArr: List<Any?>,
        seriesId: String?,
        seriesName: String?,
        leagueResolver: (String) -> SportsLeague,
        formatStartTime: (String) -> String,
        target: MutableList<SportEvent>
    ) {
        eventsArr.forEach { evNode ->
            val evObj = evNode.asObj() ?: return@forEach
            val eventId = evObj.str("id") ?: return@forEach
            val eventName = evObj.str("name") ?: evObj.str("shortName").orEmpty()
            val eventShort = evObj.str("shortName") ?: eventName
            val eventDate = evObj.str("date").orEmpty()
            val localSeriesName = evObj.str("leagueName")
                ?: evObj.obj("season")?.str("name")
                ?: seriesName
                ?: eventName
            val localSeriesId = evObj.str("leagueId")
                ?: evObj.obj("league")?.str("id")
                ?: seriesId
            val resolvedLeague = leagueResolver("$localSeriesName $eventName")

            val competitions = evObj.arr("competitions")
            if (competitions.isNotEmpty()) {
                competitions.take(4).forEach { compNode ->
                    val compObj = compNode.asObj() ?: return@forEach
                    val compId = compObj.str("id") ?: eventId
                    parseCompetitionNode(
                        eventId = compId,
                        eventName = eventName,
                        eventShortName = eventShort,
                        eventDate = compObj.str("date") ?: eventDate,
                        node = compObj,
                        parentEvent = evObj,
                        seriesId = localSeriesId,
                        seriesName = localSeriesName,
                        league = resolvedLeague,
                        formatStartTime = formatStartTime
                    )?.let { target.add(it) }
                }
            } else {
                // Header format: competitors & status sit directly on the event object
                parseCompetitionNode(
                    eventId = eventId,
                    eventName = eventName,
                    eventShortName = eventShort,
                    eventDate = eventDate,
                    node = evObj,
                    parentEvent = evObj,
                    seriesId = localSeriesId,
                    seriesName = localSeriesName,
                    league = resolvedLeague,
                    formatStartTime = formatStartTime
                )?.let { target.add(it) }
            }
        }
    }

    private fun parseCompetitionNode(
        eventId: String,
        eventName: String,
        eventShortName: String,
        eventDate: String,
        node: Map<*, *>,
        parentEvent: Map<*, *>,
        seriesId: String?,
        seriesName: String?,
        league: SportsLeague,
        formatStartTime: (String) -> String
    ): SportEvent? {
        val competitorsRaw = node.arr("competitors").ifEmpty { parentEvent.arr("competitors") }
        val compObjects = competitorsRaw.mapNotNull { it.asObj() }
        if (compObjects.size < 2) return null

        val homeObj = compObjects.firstOrNull {
            it.str("homeAway").equals("home", ignoreCase = true)
        } ?: compObjects[0]
        val awayObj = compObjects.firstOrNull {
            it.str("homeAway").equals("away", ignoreCase = true)
        } ?: compObjects.firstOrNull { it !== homeObj } ?: compObjects[1]

        val parsedStatus = extractStatus(
            node = node,
            parentEvent = parentEvent,
            fallbackStart = formatStartTime(eventDate)
        )

        val broadcast = extractBroadcast(node) ?: extractBroadcast(parentEvent)
        val noteSummary = node.str("summary")
            ?: parentEvent.str("summary")
            ?: node.str("note")
            ?: parentEvent.str("note")
            ?: node.arr("notes").firstOrNull().asObj()?.str("headline")
            ?: node.arr("headlines").firstOrNull().asObj()?.let {
                it.str("shortLinkText") ?: it.str("description")
            }

        val awayTeam = parseCompetitor(awayObj, isHome = false)
        val homeTeam = parseCompetitor(homeObj, isHome = true)

        val cleanSeries = seriesName?.takeIf {
            it.isNotBlank() && !it.equals("International Cricket", ignoreCase = true)
        }
        val headlineNote = when {
            !noteSummary.isNullOrBlank() && !cleanSeries.isNullOrBlank() &&
                !noteSummary.contains(cleanSeries, ignoreCase = true) -> "$cleanSeries • $noteSummary"
            !noteSummary.isNullOrBlank() -> noteSummary
            !cleanSeries.isNullOrBlank() -> cleanSeries
            else -> null
        }

        val venueObj = node.obj("venue") ?: parentEvent.obj("venue")
        val venueName = venueObj?.str("fullName")
            ?: venueObj?.str("name")
            ?: parentEvent.str("location")
        val venueLocation = buildAddressLocation(venueObj?.obj("address"))
            ?: venueObj?.str("city")

        return SportEvent(
            id = eventId,
            league = league,
            name = eventName.ifBlank { "${awayTeam.name} vs ${homeTeam.name}" },
            shortName = eventShortName.ifBlank { "${awayTeam.abbreviation} vs ${homeTeam.abbreviation}" },
            startTimeIso = eventDate,
            formattedStartTime = formatStartTime(eventDate),
            state = parsedStatus.state,
            statusDetail = parsedStatus.detail,
            statusShortDetail = parsedStatus.shortDetail,
            displayClock = parsedStatus.displayClock,
            period = parsedStatus.period,
            awayTeam = awayTeam,
            homeTeam = homeTeam,
            venueName = venueName,
            venueLocation = venueLocation,
            broadcast = broadcast,
            headlineNote = headlineNote,
            rawLeaguePath = seriesId
        )
    }

    private data class ParsedStatus(
        val state: MatchState,
        val detail: String,
        val shortDetail: String,
        val displayClock: String,
        val period: Int
    )

    private fun extractStatus(
        node: Map<*, *>,
        parentEvent: Map<*, *>,
        fallbackStart: String
    ): ParsedStatus {
        val fullStatusObj = node.obj("fullStatus") ?: parentEvent.obj("fullStatus")
        val statusObj = node.obj("status") ?: parentEvent.obj("status") ?: fullStatusObj
        val statusTypeObj = fullStatusObj?.obj("type") ?: statusObj?.obj("type")

        val rawStateString = statusTypeObj?.str("state")
            ?: node.str("status") // ESPN header sometimes has `"status": "in" | "pre" | "post"`
            ?: parentEvent.str("status")
            ?: statusObj?.str("state")
            ?: ""

        val completed = statusTypeObj?.bool("completed") == true
        val lowerState = rawStateString.lowercase(Locale.US)
        val descLower = (statusTypeObj?.str("description")
            ?: statusTypeObj?.str("detail")
            ?: "").lowercase(Locale.US)

        val state = when {
            lowerState == "in" || lowerState == "live" || lowerState == "inprogress" -> MatchState.LIVE
            lowerState == "post" || lowerState == "final" || lowerState == "result" || completed -> MatchState.FINAL
            lowerState == "pre" || lowerState == "scheduled" -> MatchState.UPCOMING
            descLower.contains("live") || descLower.contains("in progress") || descLower.contains("day ") ||
                descLower.contains("session") || descLower.contains("innings break") ||
                descLower.contains("stumps") || descLower.contains("tea") || descLower.contains("lunch") ||
                descLower.contains("rain") || descLower.contains("need ") -> MatchState.LIVE
            descLower.contains("won by") || descLower.contains("drawn") || descLower.contains("tied") ||
                descLower.contains("no result") || descLower.contains("abandoned") || descLower.contains("final") -> MatchState.FINAL
            else -> MatchState.UPCOMING
        }

        val summaryText = node.str("summary")
            ?: parentEvent.str("summary")
            ?: node.str("statusText")
            ?: parentEvent.str("statusText")

        val detail = summaryText
            ?: statusTypeObj?.str("detail")
            ?: statusTypeObj?.str("description")
            ?: statusObj?.str("summary")
            ?: fallbackStart

        val shortDetail = statusTypeObj?.str("shortDetail")
            ?: statusTypeObj?.str("detail")
            ?: summaryText
            ?: statusTypeObj?.str("description")
            ?: when (state) {
                MatchState.LIVE -> "LIVE"
                MatchState.FINAL -> "FINAL"
                MatchState.UPCOMING -> fallbackStart
            }

        val displayClock = fullStatusObj?.str("displayClock") ?: statusObj?.str("displayClock").orEmpty()
        val period = fullStatusObj?.intOrNull("period") ?: statusObj?.intOrNull("period") ?: 0

        return ParsedStatus(
            state = state,
            detail = detail,
            shortDetail = shortDetail,
            displayClock = displayClock,
            period = period
        )
    }

    private fun parseCompetitor(obj: Map<*, *>, isHome: Boolean): TeamCompetitor {
        val teamObj = obj.obj("team")
        val displayName = teamObj?.str("displayName")
            ?: obj.str("displayName")
            ?: teamObj?.str("name")
            ?: obj.str("name")
            ?: teamObj?.str("shortDisplayName")
            ?: obj.str("shortDisplayName")
            ?: "TBD"

        val shortName = teamObj?.str("shortDisplayName")
            ?: obj.str("shortDisplayName")
            ?: teamObj?.str("name")
            ?: obj.str("name")
            ?: displayName

        val abbreviation = teamObj?.str("abbreviation")
            ?: obj.str("abbreviation")
            ?: deriveAbbreviation(shortName)

        val logoUrl = teamObj?.str("logo")
            ?: obj.str("logo")
            ?: teamObj?.arr("logos")?.firstOrNull().asObj()?.str("href")
            ?: obj.arr("logos").firstOrNull().asObj()?.str("href")

        val lineScores = extractLineScores(obj)
        val rawScore = extractScoreString(obj, lineScores)

        val record = obj.str("record")
            ?: obj.arr("records").firstOrNull().asObj()?.str("summary")
            ?: ""

        return TeamCompetitor(
            id = obj.str("id") ?: teamObj?.str("id") ?: abbreviation,
            name = displayName,
            shortName = shortName,
            abbreviation = abbreviation,
            logoUrl = logoUrl,
            score = rawScore,
            record = record,
            isHome = isHome,
            isWinner = obj.bool("winner") == true,
            accentHex = teamObj?.str("color") ?: obj.str("color"),
            lineScores = lineScores
        )
    }

    private fun extractScoreString(obj: Map<*, *>, lineScores: List<String>): String {
        val raw = obj["score"]
        val parsedDirect = when (raw) {
            null -> null
            is String -> raw.trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            is Number -> formatNumber(raw)
            is Map<*, *> -> raw.str("displayValue") ?: raw.str("value")
            else -> raw.toString().trim().takeIf { it.isNotBlank() }
        }
        if (!parsedDirect.isNullOrBlank()) return parsedDirect
        if (lineScores.isNotEmpty()) return lineScores.joinToString(" & ")
        return "-"
    }

    private fun extractLineScores(obj: Map<*, *>): List<String> {
        return obj.arr("linescores").mapNotNull { itemNode ->
            val item = itemNode.asObj() ?: return@mapNotNull null
            item.str("displayValue")
                ?: item.str("score")
                ?: buildCricketInningScore(item)
        }
    }

    private fun buildCricketInningScore(item: Map<*, *>): String? {
        val runs = item.intOrNull("runs") ?: item.intOrNull("value") ?: return null
        val wickets = item.intOrNull("wickets")
        val overs = item.str("overs")
            ?: item.doubleOrNull("overs")?.let { o ->
                if (o > 0.0) String.format(Locale.US, "%.1f", o).removeSuffix(".0") else null
            }
        val base = if (wickets != null && wickets in 0..9) "$runs/$wickets" else runs.toString()
        return if (!overs.isNullOrBlank()) "$base ($overs ov)" else base
    }

    private fun extractBroadcast(obj: Map<*, *>): String? {
        obj.str("broadcast")?.let { return it }
        obj.arr("broadcasts").forEach { bNode ->
            val b = bNode.asObj() ?: return@forEach
            b.str("name")?.let { return it }
            b.str("shortName")?.let { return it }
            b.arr("names").firstOrNull()?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        obj.arr("geoBroadcasts").firstOrNull().asObj()
            ?.obj("media")?.str("shortName")?.let { return it }
        return null
    }

    private fun extractTeamStats(root: Map<*, *>, event: SportEvent): List<TeamStatRow> {
        val boxTeams = root.obj("boxscore")?.arr("teams").orEmpty().mapNotNull { it.asObj() }
        if (boxTeams.size >= 2) {
            val awayBox = boxTeams.firstOrNull {
                it.str("homeAway").equals("away", ignoreCase = true) ||
                    it.obj("team")?.str("id") == event.awayTeam.id
            } ?: boxTeams[0]
            val homeBox = boxTeams.firstOrNull {
                it.str("homeAway").equals("home", ignoreCase = true) ||
                    it.obj("team")?.str("id") == event.homeTeam.id
            } ?: boxTeams[1]

            val awayMap = linkedMapOf<String, String>()
            val homeMap = linkedMapOf<String, String>()
            awayBox.arr("statistics").forEach { sNode ->
                val s = sNode.asObj() ?: return@forEach
                val key = s.str("label") ?: s.str("name") ?: return@forEach
                val value = s.str("displayValue") ?: return@forEach
                awayMap[key] = value
            }
            homeBox.arr("statistics").forEach { sNode ->
                val s = sNode.asObj() ?: return@forEach
                val key = s.str("label") ?: s.str("name") ?: return@forEach
                val value = s.str("displayValue") ?: return@forEach
                homeMap[key] = value
            }

            val rows = awayMap.keys.intersect(homeMap.keys).take(12).mapNotNull { key ->
                val aVal = awayMap[key] ?: return@mapNotNull null
                val hVal = homeMap[key] ?: return@mapNotNull null
                buildTeamStatRow(key, aVal, hVal)
            }
            if (rows.isNotEmpty()) return rows
        }

        // Fallback: derive Cricket Innings Summary rows (Runs, Wickets, Overs, Run Rate, Extras)
        val innings = root.arr("innings").ifEmpty { root.obj("match")?.arr("innings").orEmpty() }
            .mapNotNull { it.asObj() }
        if (innings.size >= 2) {
            val awayInning = innings[0]
            val homeInning = innings[1]
            val derived = mutableListOf<TeamStatRow>()
            val metrics = listOf(
                "Total Runs" to "runs",
                "Wickets Lost" to "wickets",
                "Overs Faced" to "overs",
                "Run Rate" to "runRate",
                "Extras" to "extras"
            )
            metrics.forEach { (label, key) ->
                val aVal = awayInning.str(key)
                val hVal = homeInning.str(key)
                if (aVal != null && hVal != null) {
                    derived.add(buildTeamStatRow(label, aVal, hVal))
                }
            }
            if (derived.isNotEmpty()) return derived
        }

        return emptyList()
    }

    private fun buildTeamStatRow(label: String, awayVal: String, homeVal: String): TeamStatRow {
        val awayNum = parseLeadingNumber(awayVal)
        val homeNum = parseLeadingNumber(homeVal)
        val total = abs(awayNum) + abs(homeNum)
        val awayFrac = if (total > 0f) (abs(awayNum) / total).coerceIn(0.08f, 0.92f) else 0.5f
        return TeamStatRow(
            label = label.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() },
            awayValue = awayVal,
            homeValue = homeVal,
            awayFraction = awayFrac,
            homeFraction = 1f - awayFrac
        )
    }

    private fun extractCricketPlays(root: Map<*, *>, event: SportEvent): List<MatchPlayItem> {
        val plays = mutableListOf<MatchPlayItem>()

        // 1. ESPN Cricket `commentary` array or `commentary.items`
        val commentaryNode = root["commentary"]
        val commentaryArr = when (commentaryNode) {
            is List<*> -> commentaryNode
            is Map<*, *> -> commentaryNode.arr("items")
            else -> emptyList()
        }
        commentaryArr.take(30).forEachIndexed { idx, node ->
            val item = node.asObj() ?: return@forEachIndexed
            val text = item.str("text") ?: item.str("shortText") ?: item.str("description") ?: return@forEachIndexed
            val over = item.obj("over")?.str("overs")
                ?: item.str("over")
                ?: item.obj("clock")?.str("displayValue")
                ?: ""
            val isBoundaryOrWicket = item.bool("scoringPlay") == true ||
                item.bool("isFour") == true ||
                item.bool("isSix") == true ||
                item.bool("isWicket") == true ||
                text.contains("FOUR", ignoreCase = true) ||
                text.contains("SIX", ignoreCase = true) ||
                text.contains("OUT", ignoreCase = true)
            plays.add(
                MatchPlayItem(
                    id = item.str("id") ?: "cm_$idx",
                    clock = if (over.isNotBlank()) "Ov $over" else "",
                    periodLabel = item.obj("inning")?.str("description") ?: event.league.shortLabel,
                    text = stripHtmlTags(text),
                    scoreSummary = item.str("scoreValue") ?: item.str("shortScore"),
                    isScoringPlay = isBoundaryOrWicket
                )
            )
        }

        // 2. Standard ESPN `keyEvents`, `scoringPlays`, `plays`, or `recentOvers`
        if (plays.isEmpty()) {
            val candidateArrays = listOf(
                root.arr("keyEvents"),
                root.arr("scoringPlays"),
                root.arr("plays"),
                root.obj("recentOvers")?.arr("items").orEmpty()
            )
            for (arr in candidateArrays) {
                if (arr.isEmpty()) continue
                arr.takeLast(25).reversed().forEachIndexed { idx, pNode ->
                    val p = pNode.asObj() ?: return@forEachIndexed
                    val text = p.str("text") ?: p.str("shortText") ?: p.str("description") ?: return@forEachIndexed
                    val clock = p.obj("clock")?.str("displayValue") ?: p.str("over").orEmpty()
                    val periodLabel = p.obj("period")?.str("displayValue")
                        ?: p.obj("period")?.intOrNull("number")?.let { "Inn $it" }
                        ?: event.league.shortLabel
                    val awayScore = p.str("awayScore")
                    val homeScore = p.str("homeScore")
                    val scoreSummary = if (!awayScore.isNullOrBlank() && !homeScore.isNullOrBlank()) {
                        "${event.awayTeam.abbreviation} $awayScore - $homeScore ${event.homeTeam.abbreviation}"
                    } else null
                    plays.add(
                        MatchPlayItem(
                            id = p.str("id") ?: "pl_$idx",
                            clock = clock,
                            periodLabel = periodLabel,
                            text = stripHtmlTags(text),
                            scoreSummary = scoreSummary,
                            isScoringPlay = p.bool("scoringPlay") == true
                        )
                    )
                }
                if (plays.isNotEmpty()) break
            }
        }

        // 3. Fallback: Match status summary item
        if (plays.isEmpty() && event.statusDetail.isNotBlank()) {
            plays.add(
                MatchPlayItem(
                    id = "status_${event.id}",
                    clock = event.formattedStartTime,
                    periodLabel = event.league.shortLabel,
                    text = event.statusDetail,
                    scoreSummary = if (event.state != MatchState.UPCOMING) {
                        "${event.awayTeam.abbreviation} ${event.awayTeam.score} • ${event.homeTeam.abbreviation} ${event.homeTeam.score}"
                    } else null,
                    isScoringPlay = event.state == MatchState.LIVE
                )
            )
        }

        return plays
    }

    private fun extractCricketLeaders(root: Map<*, *>, event: SportEvent): List<MatchLeaderItem> {
        val leaders = mutableListOf<MatchLeaderItem>()

        root.arr("leaders").forEach { teamNode ->
            val teamGroup = teamNode.asObj() ?: return@forEach
            val teamAbbr = teamGroup.obj("team")?.str("abbreviation").orEmpty()
            teamGroup.arr("leaders").take(3).forEach { catNode ->
                val catObj = catNode.asObj() ?: return@forEach
                val catName = catObj.str("shortDisplayName") ?: catObj.str("displayName") ?: "Leader"
                val top = catObj.arr("leaders").firstOrNull().asObj() ?: return@forEach
                val athlete = top.obj("athlete") ?: return@forEach
                val name = athlete.str("displayName") ?: athlete.str("shortName") ?: return@forEach
                leaders.add(
                    MatchLeaderItem(
                        category = catName,
                        playerName = name,
                        position = athlete.obj("position")?.str("abbreviation").orEmpty(),
                        teamAbbreviation = teamAbbr,
                        statLine = top.str("displayValue").orEmpty(),
                        headshotUrl = athlete.obj("headshot")?.str("href")
                    )
                )
            }
        }

        if (leaders.isEmpty()) {
            root.arr("matchcards").forEach { cardNode ->
                val card = cardNode.asObj() ?: return@forEach
                val headline = card.str("headline") ?: "Match Performer"
                card.arr("playerDetails").take(2).forEach { pNode ->
                    val player = pNode.asObj() ?: return@forEach
                    val name = player.str("playerName") ?: player.str("name") ?: return@forEach
                    val stat = listOfNotNull(
                        player.str("runs")?.let { r ->
                            val b = player.str("ballsFaced")
                            if (b != null) "$r ($b)" else r
                        },
                        player.str("wickets")?.let { w ->
                            val r = player.str("runsConceded")
                            if (r != null) "$w/$r" else "$w wkts"
                        },
                        player.str("summary")
                    ).firstOrNull().orEmpty()
                    leaders.add(
                        MatchLeaderItem(
                            category = headline,
                            playerName = name,
                            position = player.str("role").orEmpty(),
                            teamAbbreviation = player.str("teamAbbreviation") ?: event.homeTeam.abbreviation,
                            statLine = stat,
                            headshotUrl = player.str("headshot")
                        )
                    )
                }
            }
        }

        return leaders.distinctBy { "${it.category}_${it.playerName}" }.take(8)
    }

    private fun extractCricketLineups(root: Map<*, *>, event: SportEvent): Pair<List<String>, List<String>> {
        val awayNames = linkedSetOf<String>()
        val homeNames = linkedSetOf<String>()

        fun targetSetFor(teamObj: Map<*, *>?, homeAwayHint: String?, teamAbbrHint: String?, fallbackIndex: Int): MutableSet<String> {
            val id = teamObj?.str("id")
            val abbr = teamObj?.str("abbreviation") ?: teamAbbrHint
            return when {
                homeAwayHint.equals("home", ignoreCase = true) -> homeNames
                homeAwayHint.equals("away", ignoreCase = true) -> awayNames
                id != null && id == event.homeTeam.id -> homeNames
                id != null && id == event.awayTeam.id -> awayNames
                abbr != null && abbr.equals(event.homeTeam.abbreviation, ignoreCase = true) -> homeNames
                abbr != null && abbr.equals(event.awayTeam.abbreviation, ignoreCase = true) -> awayNames
                fallbackIndex % 2 == 0 -> awayNames
                else -> homeNames
            }
        }

        // 1. ESPN Cricket `rosters` array
        root.arr("rosters").forEachIndexed { idx, rNode ->
            val rObj = rNode.asObj() ?: return@forEachIndexed
            val target = targetSetFor(rObj.obj("team"), rObj.str("homeAway"), null, idx)
            val entries = rObj.arr("roster").ifEmpty { rObj.arr("athletes") }
            entries.forEach { pNode ->
                val pObj = pNode.asObj() ?: return@forEach
                val athlete = pObj.obj("athlete") ?: pObj
                val name = athlete.str("displayName") ?: athlete.str("fullName") ?: athlete.str("shortName")
                if (!name.isNullOrBlank()) target.add(name)
            }
        }

        // 2. `boxscore.players` batting/bowling tables
        root.obj("boxscore")?.arr("players")?.forEachIndexed { idx, pGroupNode ->
            val pGroup = pGroupNode.asObj() ?: return@forEachIndexed
            val target = targetSetFor(pGroup.obj("team"), pGroup.str("homeAway"), null, idx)
            pGroup.arr("statistics").forEach { statNode ->
                val statObj = statNode.asObj() ?: return@forEach
                statObj.arr("athletes").forEach { aNode ->
                    val aObj = aNode.asObj() ?: return@forEach
                    val athlete = aObj.obj("athlete") ?: aObj
                    val name = athlete.str("displayName") ?: athlete.str("shortName")
                    if (!name.isNullOrBlank()) target.add(name)
                }
            }
        }

        // 3. `matchcards` active batters / bowlers
        root.arr("matchcards").forEachIndexed { idx, cardNode ->
            val card = cardNode.asObj() ?: return@forEachIndexed
            card.arr("playerDetails").forEach { pNode ->
                val pObj = pNode.asObj() ?: return@forEach
                val name = pObj.str("playerName") ?: pObj.str("name") ?: return@forEach
                val target = targetSetFor(null, null, pObj.str("teamAbbreviation"), idx)
                target.add(name)
            }
        }

        return awayNames.toList().take(15) to homeNames.toList().take(15)
    }

    private fun extractCricketScorecards(
        root: Map<*, *>,
        event: SportEvent,
        awayLineup: List<String>,
        homeLineup: List<String>,
        leaders: List<MatchLeaderItem>
    ): List<CricketInningsScorecard> {
        val scorecards = mutableListOf<CricketInningsScorecard>()

        // Source 1: `scorecard.innings`, `innings`, or `match.innings`
        val inningsList = root.obj("scorecard")?.arr("innings").orEmpty()
            .ifEmpty { root.arr("innings") }
            .ifEmpty { root.obj("match")?.arr("innings").orEmpty() }
            .mapNotNull { it.asObj() }

        inningsList.forEachIndexed { idx, inn ->
            val teamObj = inn.obj("team")
            val teamName = teamObj?.str("displayName")
                ?: teamObj?.str("name")
                ?: inn.str("teamName")
                ?: inn.str("title")
                ?: inn.str("description")
                ?: if (idx % 2 == 0) event.awayTeam.shortName else event.homeTeam.shortName
            val teamAbbr = teamObj?.str("abbreviation")
                ?: inn.str("teamAbbreviation")
                ?: deriveAbbreviation(teamName)
            val title = inn.str("description")
                ?: inn.str("title")
                ?: "$teamName Innings ${idx + 1}"

            val battingRaw = inn.arr("batting")
                .ifEmpty { inn.arr("batsmen") }
                .ifEmpty { inn.arr("batters") }
                .ifEmpty { inn.arr("battingScorecard") }
            val battingRows = battingRaw.mapNotNull { bNode ->
                parseBattingRow(bNode.asObj() ?: return@mapNotNull null)
            }

            val bowlingRaw = inn.arr("bowling")
                .ifEmpty { inn.arr("bowlers") }
                .ifEmpty { inn.arr("bowlingScorecard") }
            val bowlingRows = bowlingRaw.mapNotNull { bNode ->
                parseBowlingRow(bNode.asObj() ?: return@mapNotNull null)
            }

            val runs = inn.str("runs") ?: inn.str("score")
            val wickets = inn.str("wickets")
            val totalScore = inn.str("total")
                ?: inn.str("displayScore")
                ?: if (runs != null && wickets != null) "$runs/$wickets" else runs ?: "-"
            val overs = inn.str("overs")?.let { if (it.contains("ov", true)) it else "$it ov" }.orEmpty()
            val runRate = inn.str("runRate")
                ?: computeRunRate(runs?.toIntOrNull(), inn.str("overs"))
                ?: ""
            val extras = extractExtrasString(inn)
            val fow = extractFallOfWickets(inn)
            val dnb = extractDidNotBat(inn)

            if (battingRows.isNotEmpty() || bowlingRows.isNotEmpty() || totalScore != "-") {
                scorecards.add(
                    CricketInningsScorecard(
                        id = "inn_${idx}_${teamAbbr}",
                        title = title,
                        teamAbbr = teamAbbr,
                        totalScore = totalScore,
                        overs = overs,
                        runRate = runRate,
                        extras = extras,
                        battingRows = battingRows,
                        bowlingRows = bowlingRows,
                        fallOfWickets = fow,
                        didNotBat = dnb
                    )
                )
            }
        }

        // Source 2: `boxscore.players` (ESPN's standard boxscore table format for batting & bowling)
        if (scorecards.isEmpty()) {
            val playerGroups = root.obj("boxscore")?.arr("players").orEmpty().mapNotNull { it.asObj() }
            val battingByTeam = linkedMapOf<String, Pair<String, List<BattingScoreRow>>>()
            val bowlingByTeam = linkedMapOf<String, Pair<String, List<BowlingScoreRow>>>()
            val teamOrder = mutableListOf<Triple<String, String, String>>() // id, name, abbr

            playerGroups.forEachIndexed { idx, group ->
                val tObj = group.obj("team")
                val tId = tObj?.str("id") ?: "t_$idx"
                val tName = tObj?.str("displayName") ?: tObj?.str("shortDisplayName") ?: tObj?.str("name")
                    ?: if (idx % 2 == 0) event.awayTeam.shortName else event.homeTeam.shortName
                val tAbbr = tObj?.str("abbreviation") ?: deriveAbbreviation(tName)
                if (teamOrder.none { it.first == tId }) {
                    teamOrder.add(Triple(tId, tName, tAbbr))
                }

                group.arr("statistics").forEach { statNode ->
                    val statObj = statNode.asObj() ?: return@forEach
                    val statName = (statObj.str("name") ?: statObj.str("text") ?: "").lowercase(Locale.US)
                    val labels = statObj.arr("labels").ifEmpty { statObj.arr("names") }
                        .mapNotNull { it?.toString()?.trim()?.uppercase(Locale.US) }
                    val isBatting = statName.contains("bat") || labels.any { it == "4S" || it == "6S" || it == "SR" || it == "BF" }
                    val isBowling = statName.contains("bowl") || labels.any { it == "O" || it == "OV" || it == "ECON" || it == "W" }

                    if (isBatting && !isBowling) {
                        val rows = statObj.arr("athletes").mapNotNull { aNode ->
                            parseBoxscoreBattingRow(aNode.asObj() ?: return@mapNotNull null, labels)
                        }
                        if (rows.isNotEmpty()) battingByTeam[tId] = tName to rows
                    } else if (isBowling) {
                        val rows = statObj.arr("athletes").mapNotNull { aNode ->
                            parseBoxscoreBowlingRow(aNode.asObj() ?: return@mapNotNull null, labels)
                        }
                        if (rows.isNotEmpty()) bowlingByTeam[tId] = tName to rows
                    }
                }
            }

            teamOrder.forEachIndexed { idx, (tId, tName, tAbbr) ->
                val batRows = battingByTeam[tId]?.second.orEmpty()
                // Opponent's bowling attacks this team's innings
                val oppId = teamOrder.firstOrNull { it.first != tId }?.first
                val bowlRows = if (oppId != null) bowlingByTeam[oppId]?.second.orEmpty() else emptyList()
                val teamComp = if (tId == event.homeTeam.id || tAbbr.equals(event.homeTeam.abbreviation, true)) {
                    event.homeTeam
                } else {
                    event.awayTeam
                }
                if (batRows.isNotEmpty() || bowlRows.isNotEmpty()) {
                    val lineup = if (teamComp.isHome) homeLineup else awayLineup
                    val battedSet = batRows.map { it.playerName.lowercase(Locale.US) }.toSet()
                    val dnb = lineup.filter { it.lowercase(Locale.US) !in battedSet }
                    scorecards.add(
                        CricketInningsScorecard(
                            id = "box_${idx}_$tAbbr",
                            title = "$tName Innings",
                            teamAbbr = tAbbr,
                            totalScore = teamComp.score,
                            overs = "",
                            runRate = "",
                            extras = "",
                            battingRows = batRows,
                            bowlingRows = bowlRows,
                            didNotBat = dnb
                        )
                    )
                }
            }
        }

        // Source 3: Live `matchcards` + team scorelines + Playing XI synthesis so scorecard is never blank
        if (scorecards.isEmpty()) {
            val synthesized = synthesizeLiveCricketScorecards(root, event, awayLineup, homeLineup, leaders)
            scorecards.addAll(synthesized)
        }

        return scorecards
    }

    private fun parseBattingRow(obj: Map<*, *>): BattingScoreRow? {
        val athlete = obj.obj("athlete") ?: obj.obj("player")
        val name = athlete?.str("displayName")
            ?: athlete?.str("shortName")
            ?: obj.str("playerName")
            ?: obj.str("batsmanName")
            ?: obj.str("name")
            ?: return null
        val runs = obj.str("runs") ?: obj.str("r") ?: obj.str("score") ?: "0"
        val balls = obj.str("balls") ?: obj.str("ballsFaced") ?: obj.str("b") ?: "0"
        val fours = obj.str("fours") ?: obj.str("4s") ?: obj.str("foursHit") ?: "0"
        val sixes = obj.str("sixes") ?: obj.str("6s") ?: obj.str("sixesHit") ?: "0"
        val rawDismissal = obj.str("dismissal")
            ?: obj.str("outText")
            ?: obj.str("shortText")
            ?: obj.str("howOut")
            ?: obj.str("status")
            ?: ""
        val isNotOut = obj.bool("isNotOut") == true ||
            obj.bool("notOut") == true ||
            rawDismissal.contains("not out", ignoreCase = true) ||
            rawDismissal.contains("batting", ignoreCase = true) ||
            rawDismissal.isBlank()
        val dismissal = rawDismissal.ifBlank { if (isNotOut) "not out" else "out" }
        val sr = obj.str("strikeRate") ?: obj.str("sr") ?: computeStrikeRate(runs, balls)

        return BattingScoreRow(
            playerName = name,
            dismissal = dismissal,
            runs = runs,
            balls = balls,
            fours = fours,
            sixes = sixes,
            strikeRate = sr,
            isNotOut = isNotOut
        )
    }

    private fun parseBowlingRow(obj: Map<*, *>): BowlingScoreRow? {
        val athlete = obj.obj("athlete") ?: obj.obj("player")
        val name = athlete?.str("displayName")
            ?: athlete?.str("shortName")
            ?: obj.str("playerName")
            ?: obj.str("bowlerName")
            ?: obj.str("name")
            ?: return null
        val overs = obj.str("overs") ?: obj.str("o") ?: "0"
        val maidens = obj.str("maidens") ?: obj.str("m") ?: "0"
        val runs = obj.str("runs") ?: obj.str("runsConceded") ?: obj.str("conceded") ?: obj.str("r") ?: "0"
        val wickets = obj.str("wickets") ?: obj.str("w") ?: "0"
        val econ = obj.str("economy") ?: obj.str("economyRate") ?: obj.str("econ") ?: computeEconomy(runs, overs)

        return BowlingScoreRow(
            playerName = name,
            overs = overs,
            maidens = maidens,
            runs = runs,
            wickets = wickets,
            economy = econ
        )
    }

    private fun parseBoxscoreBattingRow(obj: Map<*, *>, labels: List<String>): BattingScoreRow? {
        val athlete = obj.obj("athlete") ?: return null
        val name = athlete.str("displayName") ?: athlete.str("shortName") ?: return null
        val stats = obj.arr("stats").map { it?.toString()?.trim().orEmpty() }
        if (stats.isEmpty()) return null
        fun col(vararg keys: String): String? {
            val idx = labels.indexOfFirst { lbl -> keys.any { k -> lbl.equals(k, ignoreCase = true) } }
            return if (idx in stats.indices) stats[idx].takeIf { it.isNotBlank() } else null
        }
        val runs = col("R", "RUNS") ?: stats.getOrNull(0) ?: "0"
        val balls = col("B", "BF", "BALLS") ?: stats.getOrNull(1) ?: "0"
        val fours = col("4S", "4") ?: stats.getOrNull(2) ?: "0"
        val sixes = col("6S", "6") ?: stats.getOrNull(3) ?: "0"
        val sr = col("SR", "S/R") ?: stats.getOrNull(4) ?: computeStrikeRate(runs, balls)
        val dismissal = obj.str("dismissal") ?: obj.str("status") ?: col("OUT", "STATUS") ?: "batting"
        val isNotOut = dismissal.contains("not out", true) || dismissal.contains("batting", true)
        return BattingScoreRow(
            playerName = name,
            dismissal = dismissal,
            runs = runs,
            balls = balls,
            fours = fours,
            sixes = sixes,
            strikeRate = sr,
            isNotOut = isNotOut
        )
    }

    private fun parseBoxscoreBowlingRow(obj: Map<*, *>, labels: List<String>): BowlingScoreRow? {
        val athlete = obj.obj("athlete") ?: return null
        val name = athlete.str("displayName") ?: athlete.str("shortName") ?: return null
        val stats = obj.arr("stats").map { it?.toString()?.trim().orEmpty() }
        if (stats.isEmpty()) return null
        fun col(vararg keys: String): String? {
            val idx = labels.indexOfFirst { lbl -> keys.any { k -> lbl.equals(k, ignoreCase = true) } }
            return if (idx in stats.indices) stats[idx].takeIf { it.isNotBlank() } else null
        }
        val overs = col("O", "OV", "OVERS") ?: stats.getOrNull(0) ?: "0"
        val maidens = col("M", "MDNS", "MAIDENS") ?: stats.getOrNull(1) ?: "0"
        val runs = col("R", "RUNS") ?: stats.getOrNull(2) ?: "0"
        val wickets = col("W", "WKTS", "WICKETS") ?: stats.getOrNull(3) ?: "0"
        val econ = col("ECON", "ER", "EC") ?: stats.getOrNull(4) ?: computeEconomy(runs, overs)
        return BowlingScoreRow(
            playerName = name,
            overs = overs,
            maidens = maidens,
            runs = runs,
            wickets = wickets,
            economy = econ
        )
    }

    private fun synthesizeLiveCricketScorecards(
        root: Map<*, *>,
        event: SportEvent,
        awayLineup: List<String>,
        homeLineup: List<String>,
        leaders: List<MatchLeaderItem>
    ): List<CricketInningsScorecard> {
        val activeBatters = mutableListOf<Pair<String, BattingScoreRow>>()
        val activeBowlers = mutableListOf<Pair<String, BowlingScoreRow>>()

        root.arr("matchcards").forEach { cardNode ->
            val card = cardNode.asObj() ?: return@forEach
            val headline = (card.str("headline") ?: "").lowercase(Locale.US)
            card.arr("playerDetails").forEach { pNode ->
                val p = pNode.asObj() ?: return@forEach
                val name = p.str("playerName") ?: p.str("name") ?: return@forEach
                val abbr = p.str("teamAbbreviation") ?: ""
                val hasBat = p.str("runs") != null || p.str("ballsFaced") != null || headline.contains("bat")
                val hasBowl = p.str("wickets") != null || p.str("overs") != null || headline.contains("bowl")
                if (hasBowl && !hasBat) {
                    val o = p.str("overs") ?: "-"
                    val r = p.str("runsConceded") ?: p.str("runs") ?: "0"
                    val w = p.str("wickets") ?: "0"
                    activeBowlers.add(
                        abbr to BowlingScoreRow(
                            playerName = name,
                            overs = o,
                            maidens = p.str("maidens") ?: "0",
                            runs = r,
                            wickets = w,
                            economy = p.str("economyRate") ?: computeEconomy(r, o)
                        )
                    )
                } else if (hasBat) {
                    val r = p.str("runs") ?: "0"
                    val b = p.str("ballsFaced") ?: p.str("balls") ?: "0"
                    activeBatters.add(
                        abbr to BattingScoreRow(
                            playerName = name,
                            dismissal = p.str("status") ?: "at crease",
                            runs = r,
                            balls = b,
                            fours = p.str("fours") ?: "-",
                            sixes = p.str("sixes") ?: "-",
                            strikeRate = p.str("strikeRate") ?: computeStrikeRate(r, b),
                            isNotOut = true
                        )
                    )
                }
            }
        }

        // Also enrich from leaders if matchcards were empty
        if (activeBatters.isEmpty() && activeBowlers.isEmpty()) {
            leaders.forEach { leader ->
                val catLower = leader.category.lowercase(Locale.US)
                if (catLower.contains("bowl") || catLower.contains("wicket")) {
                    val parts = leader.statLine.split("/")
                    activeBowlers.add(
                        leader.teamAbbreviation to BowlingScoreRow(
                            playerName = leader.playerName,
                            overs = "-",
                            maidens = "-",
                            runs = parts.getOrNull(1)?.filter { it.isDigit() } ?: "-",
                            wickets = parts.getOrNull(0)?.filter { it.isDigit() } ?: leader.statLine,
                            economy = "-"
                        )
                    )
                } else {
                    val runsDigits = leader.statLine.substringBefore("(").filter { it.isDigit() }.ifBlank { leader.statLine }
                    val ballsDigits = leader.statLine.substringAfter("(", "").substringBefore(")").filter { it.isDigit() }.ifBlank { "-" }
                    activeBatters.add(
                        leader.teamAbbreviation to BattingScoreRow(
                            playerName = leader.playerName,
                            dismissal = leader.category,
                            runs = runsDigits,
                            balls = ballsDigits,
                            fours = "-",
                            sixes = "-",
                            strikeRate = computeStrikeRate(runsDigits, ballsDigits),
                            isNotOut = event.state == MatchState.LIVE
                        )
                    )
                }
            }
        }

        val teams = listOf(
            Triple(event.awayTeam, awayLineup, 0),
            Triple(event.homeTeam, homeLineup, 1)
        )

        return teams.mapNotNull { (team, lineup, idx) ->
            val teamBatters = activeBatters
                .filter { it.first.isBlank() && idx == 0 || it.first.equals(team.abbreviation, true) }
                .map { it.second }
            val oppAbbr = if (idx == 0) event.homeTeam.abbreviation else event.awayTeam.abbreviation
            val oppBowlers = activeBowlers
                .filter { it.first.equals(oppAbbr, true) || (it.first.isBlank() && idx == 0) }
                .map { it.second }
            val hasAnyScore = team.score != "-" && team.score.isNotBlank()
            if (!hasAnyScore && teamBatters.isEmpty() && lineup.isEmpty()) return@mapNotNull null

            val battedNames = teamBatters.map { it.playerName.lowercase(Locale.US) }.toSet()
            val dnb = lineup.filter { it.lowercase(Locale.US) !in battedNames }
            val extractedOvers = Regex("\\(([^)]*ov[^)]*)\\)", RegexOption.IGNORE_CASE)
                .find(team.score)?.groupValues?.getOrNull(1).orEmpty()
            val cleanTotal = team.score.substringBefore("(").trim().ifBlank { team.score }

            CricketInningsScorecard(
                id = "synth_${idx}_${team.abbreviation}",
                title = "${team.shortName} Innings",
                teamAbbr = team.abbreviation,
                totalScore = cleanTotal,
                overs = extractedOvers,
                runRate = "",
                extras = "",
                battingRows = teamBatters,
                bowlingRows = oppBowlers,
                didNotBat = dnb
            )
        }
    }

    private fun extractExtrasString(inn: Map<*, *>): String {
        val raw = inn["extras"]
        return when (raw) {
            is String -> raw.trim()
            is Number -> formatNumber(raw)
            is Map<*, *> -> {
                val total = raw.str("total") ?: raw.str("runs") ?: raw.str("value") ?: "0"
                val breakdown = listOfNotNull(
                    raw.str("byes")?.takeIf { it != "0" }?.let { "b $it" },
                    raw.str("legByes")?.takeIf { it != "0" }?.let { "lb $it" },
                    raw.str("wides")?.takeIf { it != "0" }?.let { "w $it" },
                    raw.str("noBalls")?.takeIf { it != "0" }?.let { "nb $it" },
                    raw.str("penalties")?.takeIf { it != "0" }?.let { "p $it" }
                )
                if (breakdown.isNotEmpty()) "$total (${breakdown.joinToString(", ")})" else total
            }
            else -> ""
        }
    }

    private fun extractFallOfWickets(inn: Map<*, *>): List<String> {
        val rawList = inn.arr("fallOfWickets").ifEmpty { inn.arr("fow") }
        return rawList.mapNotNull { node ->
            when (node) {
                is String -> node.trim().takeIf { it.isNotBlank() }
                is Map<*, *> -> {
                    val wicketNum = node.str("wicketNumber") ?: node.str("wicket")
                    val runs = node.str("runs") ?: node.str("score")
                    val player = node.obj("athlete")?.str("shortName")
                        ?: node.obj("athlete")?.str("displayName")
                        ?: node.str("playerName")
                        ?: node.str("batsmanName")
                    val over = node.str("overs") ?: node.str("over")
                    val scorePart = if (runs != null && wicketNum != null) "$runs/$wicketNum" else runs ?: node.str("text")
                    if (scorePart.isNullOrBlank()) null
                    else listOfNotNull(scorePart, player?.let { "($it${over?.let { o -> ", $o ov" }.orEmpty()})" })
                        .joinToString(" ")
                }
                else -> null
            }
        }
    }

    private fun extractDidNotBat(inn: Map<*, *>): List<String> {
        val rawList = inn.arr("didNotBat").ifEmpty { inn.arr("dnb") }
        return rawList.mapNotNull { node ->
            when (node) {
                is String -> node.trim().takeIf { it.isNotBlank() }
                is Map<*, *> -> node.obj("athlete")?.str("displayName")
                    ?: node.str("displayName")
                    ?: node.str("playerName")
                    ?: node.str("name")
                else -> null
            }
        }
    }

    private fun computeStrikeRate(runs: String, balls: String): String {
        val r = runs.toDoubleOrNull() ?: return "-"
        val b = balls.toDoubleOrNull() ?: return "-"
        if (b <= 0.0) return "0.0"
        return String.format(Locale.US, "%.1f", (r / b) * 100.0)
    }

    private fun computeEconomy(runs: String, overs: String): String {
        val r = runs.toDoubleOrNull() ?: return "-"
        val decimalOvers = parseOversToDecimal(overs) ?: return "-"
        if (decimalOvers <= 0.0) return "-"
        return String.format(Locale.US, "%.2f", r / decimalOvers)
    }

    private fun computeRunRate(runs: Int?, overs: String?): String? {
        if (runs == null || overs.isNullOrBlank()) return null
        val decimalOvers = parseOversToDecimal(overs) ?: return null
        if (decimalOvers <= 0.0) return null
        return String.format(Locale.US, "%.2f", runs.toDouble() / decimalOvers)
    }

    private fun parseOversToDecimal(raw: String): Double? {
        val cleaned = raw.trim().substringBefore(" ")
        val parts = cleaned.split(".")
        val completed = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val balls = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return completed + (balls.coerceIn(0, 5) / 6.0)
    }

    private fun buildAddressLocation(address: Map<*, *>?): String? {
        if (address == null) return null
        val parts = listOfNotNull(
            address.str("city"),
            address.str("state") ?: address.str("country")
        )
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun deriveAbbreviation(name: String): String {
        val parts = name.split(" ").filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            parts.take(3).map { it.first().uppercaseChar() }.joinToString("")
        } else {
            name.take(3).uppercase(Locale.US).ifBlank { "TBD" }
        }
    }

    private fun parseLeadingNumber(raw: String): Float {
        val cleaned = raw.trim().replace("%", "")
        val slashPart = cleaned.substringBefore("-").substringBefore("/")
        return slashPart.toFloatOrNull() ?: 0f
    }

    private fun stripHtmlTags(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), "").replace("&amp;", "&").trim()
    }

    private fun formatNumber(num: Number): String {
        val d = num.toDouble()
        return if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
    }

    private fun Any?.asObj(): Map<*, *>? = this as? Map<*, *>

    private fun Map<*, *>.obj(key: String): Map<*, *>? = this[key] as? Map<*, *>

    private fun Map<*, *>.arr(key: String): List<Any?> = (this[key] as? List<*>) ?: emptyList()

    private fun Map<*, *>.str(key: String): String? {
        return when (val value = this[key]) {
            is String -> value.trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            is Number -> formatNumber(value)
            else -> null
        }
    }

    private fun Map<*, *>.intOrNull(key: String): Int? {
        return when (val value = this[key]) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun Map<*, *>.doubleOrNull(key: String): Double? {
        return when (val value = this[key]) {
            is Number -> value.toDouble()
            is String -> value.trim().toDoubleOrNull()
            else -> null
        }
    }

    private fun Map<*, *>.bool(key: String): Boolean? {
        return when (val value = this[key]) {
            is Boolean -> value
            is String -> value.toBooleanStrictOrNull()
            else -> null
        }
    }
}
