package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.model.MatchLeaderItem
import com.example.data.model.MatchPlayItem
import com.example.data.model.SportCategory
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class LivePlayAction {
    OPEN_PLAY_RALLY,
    GOAL_OR_SCORE,
    BOUNDARY_FOUR,
    BIG_SIX_OR_HOMERUN,
    WICKET_OR_SAVE,
    THREE_POINT_OR_DUNK,
    SET_PIECE_SHOT,
    WARMUP_DRILL,
    FULL_TIME_CELEBRATION
}

enum class CricketFieldPreset(val label: String) {
    POWERPLAY("Powerplay"),
    ATTACKING("Attacking"),
    DEATH_OVERS("Death Overs")
}

enum class FieldPlayerRole {
    BATTER_STRIKER,
    BATTER_NON_STRIKER,
    BOWLER,
    WICKETKEEPER,
    FIELDER,
    GOALKEEPER,
    OUTFIELD
}

data class TacticalPlayer2D(
    val id: Int,
    val isHome: Boolean,
    val playerName: String,
    val isRealName: Boolean,
    val positionLabel: String,
    val shortTag: String,
    val jerseyNumber: Int,
    val role: FieldPlayerRole,
    val x: Float,       // 0f..1f normalized field width
    val y: Float,       // 0f..1f normalized field height
    val baseX: Float,
    val baseY: Float,
    val phase: Float = 0f,
    val statLine: String? = null
)

data class ShotTrail2D(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Color,
    val badge: String,
    val isLofted: Boolean
)

data class Confetti3D(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float
)

data class WeatherParticle(
    var x: Float,
    var y: Float,
    val speed: Float
)

data class CricketShotTarget(
    val endX: Float,
    val endY: Float,
    val zoneName: String
)

fun parseTeamAccentColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6) return fallback
    return runCatching {
        val rgb = cleaned.toLong(16)
        Color(
            red = ((rgb shr 16) and 0xFF).toInt(),
            green = ((rgb shr 8) and 0xFF).toInt(),
            blue = (rgb and 0xFF).toInt()
        )
    }.getOrDefault(fallback)
}

fun classifyPlayAction(play: MatchPlayItem, category: SportCategory): LivePlayAction {
    val text = play.text.lowercase()
    return when {
        text.contains("six") || text.contains("6 runs") || text.contains("home run") || text.contains("homer") ->
            LivePlayAction.BIG_SIX_OR_HOMERUN
        text.contains("wicket") || text.contains("bowled") || text.contains("caught") || text.contains("lbw") ||
            text.contains("stumped") || text.contains("run out") ||
            text.contains("save") || text.contains("blocked") || text.contains("interception") || text.contains("strikeout") ->
            LivePlayAction.WICKET_OR_SAVE
        text.contains("four") || text.contains("4 runs") || text.contains("boundary") ->
            LivePlayAction.BOUNDARY_FOUR
        text.contains("three point") || text.contains("3-pt") || text.contains("3pt") || text.contains("dunk") || text.contains("alley oop") ->
            LivePlayAction.THREE_POINT_OR_DUNK
        text.contains("penalty") || text.contains("free kick") || text.contains("corner") || text.contains("free throw") ->
            LivePlayAction.SET_PIECE_SHOT
        play.isScoringPlay || text.contains("goal") || text.contains("touchdown") || text.contains("scores") ->
            LivePlayAction.GOAL_OR_SCORE
        else -> when (category) {
            SportCategory.CRICKET -> LivePlayAction.OPEN_PLAY_RALLY
            SportCategory.BASKETBALL -> LivePlayAction.THREE_POINT_OR_DUNK
            else -> LivePlayAction.OPEN_PLAY_RALLY
        }
    }
}

data class ParsedCricketScore(
    val runs: Int,
    val wickets: Int,
    val overs: Float? = null
)

data class ScoreUpdateEvent(
    val action: LivePlayAction,
    val stamp: String,
    val label: String,
    val runsDelta: Int = 0,
    val wicketsDelta: Int = 0
)

/**
 * Parses common cricket score formats such as "142/3", "142-3", "142/3 (16.4)", "142", or "185/10 ov".
 * Returns null if the string is blank, "-", or does not contain a valid leading integer run total.
 */
fun parseCricketScore(raw: String): ParsedCricketScore? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == "-") return null
    // If multiple innings exist (e.g. "210 & 84/2"), inspect the latest innings segment.
    val segment = trimmed.substringAfterLast('&').trim()
    val mainMatch = Regex("""(\d+)(?:\s*[/-]\s*(\d+))?""").find(segment) ?: return null
    val runs = mainMatch.groupValues[1].toIntOrNull() ?: return null
    val wickets = mainMatch.groupValues[2].toIntOrNull() ?: 0
    val oversMatch = Regex("""\(?\s*(\d+\.\d+)\s*(?:ov|overs)?\s*\)?""", RegexOption.IGNORE_CASE)
        .find(segment.removeRange(mainMatch.range))
    val overs = oversMatch?.groupValues?.get(1)?.toFloatOrNull()
    return ParsedCricketScore(runs = runs, wickets = wickets, overs = overs)
}

/**
 * Detects the exact live gameplay reaction to trigger on the 2D field when a team's score string updates.
 */
fun detectScoreUpdateAction(
    prevScore: String,
    newScore: String,
    teamAbbr: String,
    category: SportCategory
): ScoreUpdateEvent? {
    val cleanNew = newScore.trim()
    if (cleanNew.isEmpty() || cleanNew == "-" || cleanNew == prevScore.trim()) return null

    if (category == SportCategory.CRICKET) {
        val prev = parseCricketScore(prevScore)
        val curr = parseCricketScore(cleanNew) ?: return null
        if (prev == null) {
            return ScoreUpdateEvent(
                action = LivePlayAction.OPEN_PLAY_RALLY,
                stamp = "$teamAbbr $cleanNew",
                label = "LIVE SCORE • $teamAbbr $cleanNew"
            )
        }
        val wicketDiff = curr.wickets - prev.wickets
        val runDiff = curr.runs - prev.runs
        return when {
            wicketDiff > 0 -> ScoreUpdateEvent(
                action = LivePlayAction.WICKET_OR_SAVE,
                stamp = "WICKET! $cleanNew",
                label = "LIVE WICKET • $teamAbbr $cleanNew",
                runsDelta = runDiff.coerceAtLeast(0),
                wicketsDelta = wicketDiff
            )
            runDiff >= 6 -> ScoreUpdateEvent(
                action = LivePlayAction.BIG_SIX_OR_HOMERUN,
                stamp = if (runDiff == 6) "SIX! +6" else "+$runDiff RUNS!",
                label = "LIVE UPDATE • $teamAbbr $cleanNew (+$runDiff)",
                runsDelta = runDiff
            )
            runDiff in 4..5 -> ScoreUpdateEvent(
                action = LivePlayAction.BOUNDARY_FOUR,
                stamp = "FOUR! +$runDiff",
                label = "LIVE BOUNDARY • $teamAbbr $cleanNew (+$runDiff)",
                runsDelta = runDiff
            )
            runDiff in 1..3 -> ScoreUpdateEvent(
                action = LivePlayAction.OPEN_PLAY_RALLY,
                stamp = "+$runDiff ${if (runDiff == 1) "RUN" else "RUNS"}",
                label = "LIVE UPDATE • $teamAbbr $cleanNew (+$runDiff)",
                runsDelta = runDiff
            )
            curr.overs != prev.overs -> ScoreUpdateEvent(
                action = LivePlayAction.OPEN_PLAY_RALLY,
                stamp = "LIVE • $cleanNew",
                label = "NEW BALL • $teamAbbr $cleanNew"
            )
            else -> ScoreUpdateEvent(
                action = LivePlayAction.OPEN_PLAY_RALLY,
                stamp = "$teamAbbr $cleanNew",
                label = "LIVE UPDATE • $teamAbbr $cleanNew"
            )
        }
    }

    val prevNum = Regex("""\d+""").find(prevScore)?.value?.toIntOrNull()
    val currNum = Regex("""\d+""").find(cleanNew)?.value?.toIntOrNull()
    val diff = if (prevNum != null && currNum != null) currNum - prevNum else 0

    return when (category) {
        SportCategory.BASKETBALL -> {
            val stamp = when (diff) {
                3 -> "SWISH! +3 PTS"
                2 -> "BUCKET! +2 PTS"
                1 -> "FREE THROW! +1"
                else -> "$teamAbbr $cleanNew"
            }
            ScoreUpdateEvent(
                action = if (diff >= 2) LivePlayAction.THREE_POINT_OR_DUNK else LivePlayAction.GOAL_OR_SCORE,
                stamp = stamp,
                label = "LIVE UPDATE • $teamAbbr $cleanNew",
                runsDelta = diff.coerceAtLeast(0)
            )
        }
        SportCategory.BASEBALL -> ScoreUpdateEvent(
            action = if (diff >= 2) LivePlayAction.BIG_SIX_OR_HOMERUN else LivePlayAction.GOAL_OR_SCORE,
            stamp = if (diff > 0) "RUN! +$diff" else "$teamAbbr $cleanNew",
            label = "LIVE UPDATE • $teamAbbr $cleanNew",
            runsDelta = diff.coerceAtLeast(0)
        )
        SportCategory.AMERICAN_FOOTBALL -> {
            val stamp = when (diff) {
                6, 7 -> "TOUCHDOWN! +$diff"
                3 -> "FIELD GOAL! +3"
                else -> if (diff > 0) "$teamAbbr +$diff" else "$teamAbbr $cleanNew"
            }
            ScoreUpdateEvent(
                action = LivePlayAction.GOAL_OR_SCORE,
                stamp = stamp,
                label = "LIVE UPDATE • $teamAbbr $cleanNew",
                runsDelta = diff.coerceAtLeast(0)
            )
        }
        else -> ScoreUpdateEvent(
            action = LivePlayAction.GOAL_OR_SCORE,
            stamp = if (diff > 0) "GOAL! $teamAbbr" else "$teamAbbr $cleanNew",
            label = "LIVE UPDATE • $teamAbbr $cleanNew",
            runsDelta = diff.coerceAtLeast(0)
        )
    }
}

/**
 * Extracts real player names mentioned in live commentary (e.g., "Bumrah to Head, FOUR").
 */
fun extractMentionedPlayersFromPlays(keyPlays: List<MatchPlayItem>): List<String> {
    val found = linkedSetOf<String>()
    val regex = Regex("""\b([A-Z][a-z]{2,15}(?:\s+[A-Z][a-z]{2,15})?)\s+(?:to|drives|smashes|hits|pulls|cuts|bowls|catches|scores|shoots|passes)\b""")
    keyPlays.take(15).forEach { play ->
        regex.findAll(play.text).forEach { match ->
            val candidate = match.groupValues[1].trim()
            if (candidate.lowercase() !in setOf("the", "and", "over", "ball", "wide", "full", "short", "good", "match", "india", "australia", "england")) {
                found.add(candidate)
            }
        }
    }
    return found.toList()
}

/**
 * Maps real cricket shot commentary to an authentic 2D angle & distance on the oval.
 * Striker stands at bottom of the central pitch (0.50, 0.59); bowler runs from top (0.50, 0.36).
 * Off-side for a right-handed batter is LEFT (x < 0.50); Leg-side is RIGHT (x > 0.50).
 */
fun resolveCricketShotTarget(
    commentary: String,
    isSix: Boolean,
    isFour: Boolean,
    fallbackIndex: Int
): CricketShotTarget {
    val lower = commentary.lowercase()
    val (angleDeg, zoneName) = when {
        lower.contains("third man") || lower.contains("slip") || lower.contains("edge") -> 225f to "Third Man"
        lower.contains("point") || lower.contains("cut") || lower.contains("gully") -> 185f to "Backward Point"
        lower.contains("extra cover") || lower.contains("cover") || lower.contains("drive") -> 152f to "Extra Cover"
        lower.contains("long-off") || lower.contains("long off") || lower.contains("mid-off") -> 115f to "Long-Off"
        lower.contains("straight") || lower.contains("sightscreen") -> 90f to "Straight Down Ground"
        lower.contains("long-on") || lower.contains("long on") || lower.contains("mid-on") -> 65f to "Long-On"
        lower.contains("midwicket") || lower.contains("mid-wicket") || lower.contains("cow corner") || lower.contains("slog") -> 32f to "Deep Mid-Wicket"
        lower.contains("square leg") || lower.contains("pull") || lower.contains("hook") -> 355f to "Deep Square Leg"
        lower.contains("fine leg") || lower.contains("scoop") || lower.contains("ramp") || lower.contains("sweep") -> 318f to "Fine Leg"
        else -> {
            val presets = listOf(
                152f to "Extra Cover",
                32f to "Deep Mid-Wicket",
                65f to "Long-On",
                185f to "Deep Point",
                115f to "Long-Off",
                355f to "Square Leg",
                318f to "Fine Leg",
                225f to "Third Man"
            )
            presets[fallbackIndex % presets.size]
        }
    }

    val radius = when {
        isSix -> 0.455f     // Clears the 0.405 boundary rope cleanly!
        isFour -> 0.402f    // Reaches the white boundary rope
        else -> 0.255f      // Inside/just past the 30-yard inner circle for 1-2 runs
    }

    val rad = Math.toRadians(angleDeg.toDouble())
    val endX = (0.50f + (cos(rad) * radius).toFloat()).coerceIn(0.05f, 0.95f)
    val endY = (0.50f - (sin(rad) * radius * 0.94f).toFloat()).coerceIn(0.05f, 0.95f)
    return CricketShotTarget(endX = endX, endY = endY, zoneName = zoneName)
}

/**
 * Returns authentic 2D coordinates (x, y) and position names for all 11 Cricket fielders
 * for each tactical field preset (Powerplay, Attacking, Death Overs).
 */
fun cricketFieldingCoordinates(preset: CricketFieldPreset): List<Triple<String, String, Offset>> {
    return when (preset) {
        CricketFieldPreset.POWERPLAY -> listOf(
            Triple("Bowler", "BWL", Offset(0.50f, 0.34f)),
            Triple("Wicketkeeper", "WK", Offset(0.50f, 0.67f)),
            Triple("1st Slip", "SLIP", Offset(0.42f, 0.66f)),
            Triple("Point", "PNT", Offset(0.28f, 0.56f)),
            Triple("Cover", "CVR", Offset(0.29f, 0.43f)),
            Triple("Mid-Off", "M-OFF", Offset(0.40f, 0.33f)),
            Triple("Mid-On", "M-ON", Offset(0.60f, 0.33f)),
            Triple("Mid-Wicket", "M-WKT", Offset(0.71f, 0.44f)),
            Triple("Square Leg", "SQ-LG", Offset(0.72f, 0.58f)),
            Triple("Fine Leg (Deep)", "FN-LG", Offset(0.76f, 0.78f)),
            Triple("Third Man (Deep)", "3RD", Offset(0.24f, 0.78f))
        )

        CricketFieldPreset.ATTACKING -> listOf(
            Triple("Bowler", "BWL", Offset(0.50f, 0.34f)),
            Triple("Wicketkeeper", "WK", Offset(0.50f, 0.66f)),
            Triple("1st Slip", "SLP1", Offset(0.43f, 0.66f)),
            Triple("2nd Slip", "SLP2", Offset(0.37f, 0.64f)),
            Triple("Gully", "GLY", Offset(0.31f, 0.60f)),
            Triple("Cover Point", "CVR", Offset(0.27f, 0.47f)),
            Triple("Mid-Off", "M-OFF", Offset(0.39f, 0.34f)),
            Triple("Mid-On", "M-ON", Offset(0.61f, 0.34f)),
            Triple("Short Mid-Wicket", "SMW", Offset(0.67f, 0.48f)),
            Triple("Short Leg", "SH-LG", Offset(0.58f, 0.60f)),
            Triple("Deep Fine Leg", "FN-LG", Offset(0.76f, 0.77f))
        )

        CricketFieldPreset.DEATH_OVERS -> listOf(
            Triple("Bowler", "BWL", Offset(0.50f, 0.34f)),
            Triple("Wicketkeeper", "WK", Offset(0.50f, 0.67f)),
            Triple("Deep Point", "D-PNT", Offset(0.14f, 0.56f)),
            Triple("Deep Extra Cover", "D-CVR", Offset(0.18f, 0.34f)),
            Triple("Long-Off", "L-OFF", Offset(0.34f, 0.14f)),
            Triple("Long-On", "L-ON", Offset(0.66f, 0.14f)),
            Triple("Deep Mid-Wicket", "D-MW", Offset(0.84f, 0.36f)),
            Triple("Deep Square Leg", "D-SQL", Offset(0.86f, 0.57f)),
            Triple("Short Third Man", "3RD", Offset(0.36f, 0.72f)),
            Triple("Short Fine Leg", "S-FL", Offset(0.65f, 0.71f)),
            Triple("Cover Ring", "CVR", Offset(0.33f, 0.46f))
        )
    }
}

/**
 * Builds the full 2D tactical squad with real match player names (when available from lineups,
 * leaders, or live commentary) and authentic sport positions.
 */
fun buildTacticalPlayers2D(
    category: SportCategory,
    awayAbbr: String,
    homeAbbr: String,
    awayLineup: List<String>,
    homeLineup: List<String>,
    leaders: List<MatchLeaderItem>,
    keyPlays: List<MatchPlayItem>,
    cricketPreset: CricketFieldPreset = CricketFieldPreset.POWERPLAY,
    homeBatting: Boolean = true
): List<TacticalPlayer2D> {
    val leaderStats = leaders.associateBy { it.playerName.lowercase() }
    val commentaryNames = extractMentionedPlayersFromPlays(keyPlays)

    val awayRealNames = (
        awayLineup +
            leaders.filter { it.teamAbbreviation.equals(awayAbbr, ignoreCase = true) }.map { it.playerName } +
            commentaryNames.filterIndexed { idx, _ -> idx % 2 == 1 }
        ).distinct()

    val homeRealNames = (
        homeLineup +
            leaders.filter { it.teamAbbreviation.equals(homeAbbr, ignoreCase = true) }.map { it.playerName } +
            commentaryNames.filterIndexed { idx, _ -> idx % 2 == 0 }
        ).distinct()

    fun resolveName(isHome: Boolean, slotIndex: Int, fallbackPos: String): Pair<String, Boolean> {
        val pool = if (isHome) homeRealNames else awayRealNames
        val teamTag = if (isHome) homeAbbr else awayAbbr
        return if (slotIndex < pool.size) {
            pool[slotIndex] to true
        } else {
            "$teamTag $fallbackPos" to false
        }
    }

    fun statFor(name: String): String? = leaderStats[name.lowercase()]?.let { "${it.category}: ${it.statLine}" }

    return when (category) {
        SportCategory.CRICKET -> {
            val fieldingIsHome = !homeBatting
            val battingIsHome = homeBatting
            val fieldSpots = cricketFieldingCoordinates(cricketPreset)
            val list = mutableListOf<TacticalPlayer2D>()

            fieldSpots.forEachIndexed { idx, (posName, shortTag, coord) ->
                val role = when (idx) {
                    0 -> FieldPlayerRole.BOWLER
                    1 -> FieldPlayerRole.WICKETKEEPER
                    else -> FieldPlayerRole.FIELDER
                }
                val (name, isReal) = resolveName(fieldingIsHome, idx, posName)
                list.add(
                    TacticalPlayer2D(
                        id = idx,
                        isHome = fieldingIsHome,
                        playerName = name,
                        isRealName = isReal,
                        positionLabel = posName,
                        shortTag = shortTag,
                        jerseyNumber = idx + 1,
                        role = role,
                        x = coord.x,
                        y = coord.y,
                        baseX = coord.x,
                        baseY = coord.y,
                        phase = idx * 0.55f,
                        statLine = statFor(name)
                    )
                )
            }

            // 2 Batters on the 22-yard pitch
            val (strikerName, strikerReal) = resolveName(battingIsHome, 0, "Striker")
            val (nonStrikerName, nonStrikerReal) = resolveName(battingIsHome, 1, "Non-Striker")
            list.add(
                TacticalPlayer2D(
                    id = 11,
                    isHome = battingIsHome,
                    playerName = strikerName,
                    isRealName = strikerReal,
                    positionLabel = "Striker (Batting)",
                    shortTag = "BAT1",
                    jerseyNumber = 18,
                    role = FieldPlayerRole.BATTER_STRIKER,
                    x = 0.50f,
                    y = 0.595f,
                    baseX = 0.50f,
                    baseY = 0.595f,
                    phase = 1.2f,
                    statLine = statFor(strikerName)
                )
            )
            list.add(
                TacticalPlayer2D(
                    id = 12,
                    isHome = battingIsHome,
                    playerName = nonStrikerName,
                    isRealName = nonStrikerReal,
                    positionLabel = "Non-Striker (Crease)",
                    shortTag = "BAT2",
                    jerseyNumber = 45,
                    role = FieldPlayerRole.BATTER_NON_STRIKER,
                    x = 0.535f,
                    y = 0.415f,
                    baseX = 0.535f,
                    baseY = 0.415f,
                    phase = 2.4f,
                    statLine = statFor(nonStrikerName)
                )
            )
            list
        }

        SportCategory.BASKETBALL -> {
            val awaySpots = listOf(
                Triple("Point Guard", "PG", Offset(0.36f, 0.50f)),
                Triple("Shooting Guard", "SG", Offset(0.27f, 0.24f)),
                Triple("Small Forward", "SF", Offset(0.27f, 0.76f)),
                Triple("Power Forward", "PF", Offset(0.18f, 0.36f)),
                Triple("Center", "C", Offset(0.18f, 0.64f))
            )
            val homeSpots = listOf(
                Triple("Point Guard", "PG", Offset(0.64f, 0.50f)),
                Triple("Shooting Guard", "SG", Offset(0.73f, 0.24f)),
                Triple("Small Forward", "SF", Offset(0.73f, 0.76f)),
                Triple("Power Forward", "PF", Offset(0.82f, 0.36f)),
                Triple("Center", "C", Offset(0.82f, 0.64f))
            )
            buildTwoTeamRoster(awaySpots, homeSpots, ::resolveName, ::statFor)
        }

        SportCategory.BASEBALL -> {
            val list = mutableListOf<TacticalPlayer2D>()
            val fieldSpots = listOf(
                Triple("Pitcher", "P", Offset(0.50f, 0.60f)),
                Triple("Catcher", "C", Offset(0.50f, 0.85f)),
                Triple("1st Base", "1B", Offset(0.68f, 0.62f)),
                Triple("2nd Base", "2B", Offset(0.60f, 0.46f)),
                Triple("Shortstop", "SS", Offset(0.40f, 0.46f)),
                Triple("3rd Base", "3B", Offset(0.32f, 0.62f)),
                Triple("Left Field", "LF", Offset(0.22f, 0.28f)),
                Triple("Center Field", "CF", Offset(0.50f, 0.18f)),
                Triple("Right Field", "RF", Offset(0.78f, 0.28f))
            )
            fieldSpots.forEachIndexed { idx, (pos, tag, pt) ->
                val (name, isReal) = resolveName(!homeBatting, idx, pos)
                list.add(
                    TacticalPlayer2D(
                        id = idx,
                        isHome = !homeBatting,
                        playerName = name,
                        isRealName = isReal,
                        positionLabel = pos,
                        shortTag = tag,
                        jerseyNumber = idx + 1,
                        role = if (idx == 0) FieldPlayerRole.BOWLER else FieldPlayerRole.FIELDER,
                        x = pt.x, y = pt.y, baseX = pt.x, baseY = pt.y,
                        phase = idx * 0.5f,
                        statLine = statFor(name)
                    )
                )
            }
            val (batName, batReal) = resolveName(homeBatting, 0, "Batter")
            list.add(
                TacticalPlayer2D(
                    id = 9, isHome = homeBatting, playerName = batName, isRealName = batReal,
                    positionLabel = "At Bat (Home Plate)", shortTag = "BAT", jerseyNumber = 99,
                    role = FieldPlayerRole.BATTER_STRIKER, x = 0.47f, y = 0.80f, baseX = 0.47f, baseY = 0.80f,
                    phase = 1f, statLine = statFor(batName)
                )
            )
            list
        }

        else -> {
            // Soccer / Football / Hockey / Rugby — full 2D top-down 11v11 tactical formation
            val awaySpots = listOf(
                Triple("Goalkeeper", "GK", Offset(0.08f, 0.50f)),
                Triple("Left Back", "LB", Offset(0.22f, 0.18f)),
                Triple("Center Back", "CB", Offset(0.20f, 0.39f)),
                Triple("Center Back", "CB", Offset(0.20f, 0.61f)),
                Triple("Right Back", "RB", Offset(0.22f, 0.82f)),
                Triple("Left Midfielder", "LM", Offset(0.35f, 0.25f)),
                Triple("Central Midfielder", "CM", Offset(0.34f, 0.50f)),
                Triple("Right Midfielder", "RM", Offset(0.35f, 0.75f)),
                Triple("Left Winger", "LW", Offset(0.46f, 0.22f)),
                Triple("Striker", "ST", Offset(0.47f, 0.50f)),
                Triple("Right Winger", "RW", Offset(0.46f, 0.78f))
            )
            val homeSpots = listOf(
                Triple("Goalkeeper", "GK", Offset(0.92f, 0.50f)),
                Triple("Right Back", "RB", Offset(0.78f, 0.18f)),
                Triple("Center Back", "CB", Offset(0.80f, 0.39f)),
                Triple("Center Back", "CB", Offset(0.80f, 0.61f)),
                Triple("Left Back", "LB", Offset(0.78f, 0.82f)),
                Triple("Right Midfielder", "RM", Offset(0.65f, 0.25f)),
                Triple("Central Midfielder", "CM", Offset(0.66f, 0.50f)),
                Triple("Left Midfielder", "LM", Offset(0.65f, 0.75f)),
                Triple("Right Winger", "RW", Offset(0.54f, 0.22f)),
                Triple("Striker", "ST", Offset(0.53f, 0.50f)),
                Triple("Left Winger", "LW", Offset(0.54f, 0.78f))
            )
            buildTwoTeamRoster(awaySpots, homeSpots, ::resolveName, ::statFor)
        }
    }
}

private fun buildTwoTeamRoster(
    awaySpots: List<Triple<String, String, Offset>>,
    homeSpots: List<Triple<String, String, Offset>>,
    resolveName: (Boolean, Int, String) -> Pair<String, Boolean>,
    statFor: (String) -> String?
): List<TacticalPlayer2D> {
    val result = mutableListOf<TacticalPlayer2D>()
    awaySpots.forEachIndexed { idx, (pos, tag, pt) ->
        val (name, isReal) = resolveName(false, idx, pos)
        result.add(
            TacticalPlayer2D(
                id = idx,
                isHome = false,
                playerName = name,
                isRealName = isReal,
                positionLabel = pos,
                shortTag = tag,
                jerseyNumber = idx + 1,
                role = if (tag == "GK") FieldPlayerRole.GOALKEEPER else FieldPlayerRole.OUTFIELD,
                x = pt.x, y = pt.y, baseX = pt.x, baseY = pt.y,
                phase = idx * 0.6f,
                statLine = statFor(name)
            )
        )
    }
    homeSpots.forEachIndexed { idx, (pos, tag, pt) ->
        val (name, isReal) = resolveName(true, idx, pos)
        result.add(
            TacticalPlayer2D(
                id = 100 + idx,
                isHome = true,
                playerName = name,
                isRealName = isReal,
                positionLabel = pos,
                shortTag = tag,
                jerseyNumber = idx + 1,
                role = if (tag == "GK") FieldPlayerRole.GOALKEEPER else FieldPlayerRole.OUTFIELD,
                x = pt.x, y = pt.y, baseX = pt.x, baseY = pt.y,
                phase = idx * 0.6f + 1.5f,
                statLine = statFor(name)
            )
        )
    }
    return result
}

/**
 * Pure hit-testing helper for finger taps on the 2D field (in normalized 0f..1f coordinates).
 */
fun findTouchedPlayer2D(
    tapNormX: Float,
    tapNormY: Float,
    players: List<TacticalPlayer2D>,
    maxRadius: Float = 0.085f
): TacticalPlayer2D? {
    var best: TacticalPlayer2D? = null
    var bestDist = maxRadius
    for (p in players) {
        val d = hypot(p.x - tapNormX, p.y - tapNormY)
        if (d < bestDist) {
            bestDist = d
            best = p
        }
    }
    return best
}
