package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.CricketFactsCatalog
import com.example.data.model.FeaturedAthletesCatalog
import com.example.data.model.FeaturedTeamsCatalog
import com.example.data.model.MajorEventsCatalog
import com.example.data.model.MatchPlayItem
import com.example.data.model.MatchState
import com.example.data.model.SportCategory
import com.example.data.model.SportsLeague
import com.example.data.model.TeamMatchOutcome
import com.example.data.model.TeamRecentMatch
import com.example.data.remote.CricketJsonParser
import com.example.data.repository.AppUpdateRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.TeamRepository
import com.example.data.repository.WeatherRepository
import com.example.games.CardSuit
import com.example.games.ChessColor
import com.example.games.ChessEngine
import com.example.games.ChessMove
import com.example.games.ChessStatus
import com.example.games.Direction2048
import com.example.games.Game2048Engine
import com.example.games.PlayingCard
import com.example.games.SlidingPuzzleEngine
import com.example.games.SolitaireEngine
import com.example.games.SudokuDifficulty
import com.example.games.SudokuEngine
import com.example.ui.components.CricketFieldPreset
import com.example.ui.components.FieldPlayerRole
import com.example.ui.components.LivePlayAction
import com.example.ui.components.buildTacticalPlayers2D
import com.example.ui.components.classifyPlayAction
import com.example.ui.components.findTouchedPlayer2D
import com.example.ui.components.parseTeamAccentColor
import com.example.ui.components.resolveCricketShotTarget
import com.example.ui.theme.PulseWidthClass
import com.example.ui.theme.gridColumnsFor
import com.example.ui.theme.widthClassFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {

    @Test
    fun weatherCodesMapToReadableLabels() {
        assertEquals("Clear Sky", WeatherRepository.mapWmoWeatherCode(0))
        assertEquals("Rain", WeatherRepository.mapWmoWeatherCode(63))
        assertEquals("Thunderstorm", WeatherRepository.mapWmoWeatherCode(95))
    }

    @Test
    fun teamHexColorParsesAndFallsBackSafely() {
        val fallback = Color(0xFF00C853)
        val parsed = parseTeamAccentColor("552583", fallback)
        assertEquals(Color(0xFF552583), parsed)
        assertEquals(fallback, parseTeamAccentColor("invalid", fallback))
        assertEquals(fallback, parseTeamAccentColor(null, fallback))
    }

    @Test
    fun playClassifierDetectsSportActionsCorrectly() {
        val cricketSix = MatchPlayItem("1", "18.4", "1st", "Kohli smashes a huge six over long-on!", "162/3", true)
        assertEquals(LivePlayAction.BIG_SIX_OR_HOMERUN, classifyPlayAction(cricketSix, SportCategory.CRICKET))

        val soccerSave = MatchPlayItem("2", "72'", "2H", "Brilliant diving save by the goalkeeper!", null, false)
        assertEquals(LivePlayAction.WICKET_OR_SAVE, classifyPlayAction(soccerSave, SportCategory.SOCCER))

        val nbaThree = MatchPlayItem("3", "2:10", "Q4", "Curry makes 27-foot three point jumper", "108-104", true)
        assertEquals(LivePlayAction.THREE_POINT_OR_DUNK, classifyPlayAction(nbaThree, SportCategory.BASKETBALL))
    }

    @Test
    fun allDefaultPinnedLeaguesExist() {
        assertTrue(SportsLeague.defaultPinnedIds.contains(SportsLeague.IPL.id))
        assertTrue(SportsLeague.defaultPinnedIds.contains(SportsLeague.PREMIER_LEAGUE.id))
        assertTrue(SportsLeague.entries.size >= 20)
    }

    @Test
    fun featuredAthletesCatalogCoversMajorSports() {
        val legends = FeaturedAthletesCatalog.legends
        assertTrue(legends.size >= 20)
        assertTrue(legends.any { it.category == SportCategory.CRICKET })
        assertTrue(legends.any { it.category == SportCategory.SOCCER })
        assertTrue(legends.any { it.category == SportCategory.BASKETBALL })
        assertTrue(legends.any { it.category == SportCategory.BASEBALL })
    }

    @Test
    fun playerBiographyExtractorFindsAchievementsAndMilestones() {
        val sampleBio = """
            Born in 1988, he made his international debut in 2008 against Sri Lanka.
            He won the ICC Cricket World Cup in 2011 and received the Padma Shri award in 2017.
            He became captain of the Test side in 2014 and set a modern scoring record.
        """.trimIndent()

        val achievements = PlayerRepository.extractAchievementsFromText(sampleBio)
        assertTrue(achievements.isNotEmpty())
        assertTrue(achievements.any { it.season == "2011" })

        val milestones = PlayerRepository.extractMilestonesFromText(sampleBio)
        assertTrue(milestones.isNotEmpty())
        assertTrue(milestones.any { it.date == "1988" || it.date == "2014" })

        val paragraphs = PlayerRepository.extractHistoryParagraphs(sampleBio, "")
        assertTrue(paragraphs.size >= 2)

        val facts = PlayerRepository.buildImportantFacts(
            sport = "Cricket",
            currentTeam = "India",
            nationality = "India",
            position = "Batsman",
            birthDate = "1988-11-05",
            birthPlace = "Delhi",
            honours = achievements,
            teamHistory = emptyList(),
            milestones = milestones,
            bioText = sampleBio
        )
        assertTrue(facts.size >= 3)
    }

    @Test
    fun teamHistoryComputesWinLossDrawAndFirstMatch() {
        val matches = listOf(
            TeamRecentMatch("1", "A vs B", "EPL", "2026-01-01", "Real Madrid", "Sevilla", "3", "1", TeamMatchOutcome.WIN),
            TeamRecentMatch("2", "C vs A", "EPL", "2026-01-08", "Valencia", "Real Madrid", "2", "2", TeamMatchOutcome.DRAW),
            TeamRecentMatch("3", "A vs D", "EPL", "2026-01-15", "Real Madrid", "Atletico", "0", "1", TeamMatchOutcome.LOSS)
        )
        val summary = TeamRepository.computeRecordSummary(matches)
        assertEquals(3, summary.played)
        assertEquals(1, summary.wins)
        assertEquals(1, summary.losses)
        assertEquals(1, summary.draws)

        val seasonHintSummary = TeamRepository.computeRecordSummary(emptyList(), liveRecordHint = "42-15")
        assertEquals(57, seasonHintSummary.played)
        assertEquals(42, seasonHintSummary.wins)
        assertEquals(15, seasonHintSummary.losses)

        val firstMatch = TeamRepository.extractFirstMatchFact(
            "Founded in 1902, the club played its first official match on 13 May 1902 against Barcelona.",
            "1902",
            "Real Madrid"
        )
        assertTrue(firstMatch.contains("1902"))
        assertTrue(FeaturedTeamsCatalog.teams.size >= 15)
    }

    @Test
    fun upcomingWorldEventsIncludeFifaWorldCupAndAdaptiveGridWorks() {
        val fifa = MajorEventsCatalog.events.firstOrNull { it.id == "fifa_wc_2026" }
        assertTrue(fifa != null)
        assertTrue(fifa!!.editionNumber.contains("23rd"))
        assertTrue(fifa.hostLocation.contains("USA"))
        assertTrue(fifa.keyFacts.size >= 4)

        assertEquals(PulseWidthClass.COMPACT, widthClassFor(412.dp))
        assertEquals(PulseWidthClass.MEDIUM, widthClassFor(700.dp))
        assertEquals(PulseWidthClass.EXPANDED, widthClassFor(1080.dp))
        assertEquals(1, gridColumnsFor(412.dp))
        assertEquals(2, gridColumnsFor(700.dp))
        assertEquals(3, gridColumnsFor(1080.dp))
    }

    @Test
    fun appUpdateVersionComparisonAndUrlTrustCheck() {
        assertTrue(AppUpdateRepository.isNewerVersion("1.0", "v1.1"))
        assertTrue(AppUpdateRepository.isNewerVersion("1.0", "1.0.1"))
        assertTrue(AppUpdateRepository.isNewerVersion("1.9", "v1.10.0"))
        assertFalse(AppUpdateRepository.isNewerVersion("1.0", "v1.0"))
        assertFalse(AppUpdateRepository.isNewerVersion("2.0", "v1.9.9"))

        assertTrue(
            AppUpdateRepository.isTrustedGitHubUrl(
                "https://github.com/amit503591-ui/pulse-score/releases/download/v1.1/app-release.apk"
            )
        )
        assertFalse(AppUpdateRepository.isTrustedGitHubUrl("http://github.com/amit503591-ui/pulse-score/releases"))
        assertFalse(AppUpdateRepository.isTrustedGitHubUrl("https://evil.example.com/fake.apk"))
        assertEquals("12.5 MB", AppUpdateRepository.formatFileSize(13_107_200L))
    }

    @Test
    fun cricketSourcesEventsAndFactsCatalogAreExpanded() {
        val cricketLeagues = SportsLeague.entries.filter { it.category == SportCategory.CRICKET }
        assertTrue(cricketLeagues.size >= 6)
        assertTrue(cricketLeagues.any { it == SportsLeague.BBL_CRICKET })
        assertTrue(cricketLeagues.any { it == SportsLeague.TEST_CRICKET })
        assertTrue(cricketLeagues.any { it == SportsLeague.T20_INTERNATIONAL })

        val cricketMajorEvents = MajorEventsCatalog.events.filter { it.category == SportCategory.CRICKET }
        assertTrue(cricketMajorEvents.size >= 7)
        assertTrue(cricketMajorEvents.any { it.id == "the_ashes_2027" })
        assertTrue(cricketMajorEvents.any { it.id == "icc_wtc_2027" })
        assertTrue(CricketFactsCatalog.facts.size >= 15)
    }

    @Test
    fun game2048MergesCorrectlyAndSupportsUndo() {
        val (merged4, gain4) = Game2048Engine.compressAndMerge(listOf(2, 2, 2, 2))
        assertEquals(listOf(4, 4, 0, 0), merged4)
        assertEquals(8, gain4)

        val (mergedMixed, gainMixed) = Game2048Engine.compressAndMerge(listOf(2, 0, 2, 4))
        assertEquals(listOf(4, 4, 0, 0), mergedMixed)
        assertEquals(4, gainMixed)

        val start = Game2048Engine.newGame(Random(42))
        assertEquals(2, start.board.count { it > 0 })
        val after = Game2048Engine.move(start, Direction2048.LEFT, Random(42))
        if (after.canUndo) {
            val undone = Game2048Engine.undo(after)
            assertEquals(start.board, undone.board)
        }
    }

    @Test
    fun slidingPuzzleGeneratesSolvableBoardsAndSlides() {
        val puzzle3 = SlidingPuzzleEngine.newGame(3, Random(7))
        assertTrue(SlidingPuzzleEngine.isSolvable(puzzle3.tiles, 3))
        assertFalse(puzzle3.isSolved)

        val puzzle4 = SlidingPuzzleEngine.newGame(4, Random(11))
        assertTrue(SlidingPuzzleEngine.isSolvable(puzzle4.tiles, 4))
        assertFalse(puzzle4.isSolved)

        val oneAway = SlidingPuzzleEngine.solvedBoard(3).toMutableList().apply {
            this[8] = 8
            this[7] = 0
        }
        val state = com.example.games.SlidingPuzzleState(gridSize = 3, tiles = oneAway)
        val solved = SlidingPuzzleEngine.tapTile(state, 8)
        assertTrue(solved.isSolved)
        assertEquals(1, solved.moves)
    }

    @Test
    fun sudokuGeneratesValidSolutionAndDetectsConflicts() {
        val game = SudokuEngine.newGame(SudokuDifficulty.MEDIUM, Random(99))
        assertTrue(SudokuEngine.isBoardValidAndComplete(game.solution))
        assertEquals(0, SudokuEngine.findConflicts(game.values).size)

        val hinted = SudokuEngine.applyHint(game)
        assertEquals(1, hinted.hintsUsed)
        assertEquals(0, SudokuEngine.findConflicts(hinted.values).size)
    }

    @Test
    fun chessEngineGeneratesLegalOpeningsFoolsMateAndAiMove() {
        var chess = ChessEngine.initialState()
        assertEquals(20, ChessEngine.allLegalMoves(chess).size)

        // Fool's Mate: 1. f3 e5 2. g4 Qh4#
        chess = ChessEngine.applyMove(chess, ChessMove(53, 45)) // f2-f3
        chess = ChessEngine.applyMove(chess, ChessMove(12, 28)) // e7-e5
        chess = ChessEngine.applyMove(chess, ChessMove(54, 38)) // g2-g4
        chess = ChessEngine.applyMove(chess, ChessMove(3, 39))  // Qd8-h4#
        assertEquals(ChessStatus.CHECKMATE, chess.status)
        assertEquals(ChessColor.BLACK, chess.winner)

        // AI responds cleanly from opening position
        val opening = ChessEngine.applyMove(ChessEngine.initialState(), ChessMove(52, 36)) // e2-e4
        val aiReply = ChessEngine.chooseAiMove(opening)
        assertNotNull(aiReply)
        assertTrue(ChessEngine.allLegalMoves(opening).contains(aiReply))
    }

    @Test
    fun solitaireDeals52UniqueCardsAndValidatesRules() {
        val game = SolitaireEngine.newGame(Random(123))
        val allCards = game.stock + game.tableau.flatten()
        assertEquals(52, allCards.size)
        assertEquals(52, allCards.map { it.suit to it.rank }.toSet().size)
        assertEquals(24, game.stock.size)

        val drawn = SolitaireEngine.drawFromStock(game)
        assertEquals(23, drawn.stock.size)
        assertEquals(1, drawn.waste.size)

        val aceSpades = PlayingCard(CardSuit.SPADES, 1, faceUp = true)
        assertTrue(SolitaireEngine.canPlaceOnFoundation(aceSpades, emptyList()))
        val redSix = PlayingCard(CardSuit.HEARTS, 6, faceUp = true)
        val blackSeven = PlayingCard(CardSuit.CLUBS, 7, faceUp = true)
        assertTrue(SolitaireEngine.canPlaceOnTableau(redSix, listOf(blackSeven)))
        assertFalse(SolitaireEngine.canPlaceOnTableau(blackSeven, listOf(redSix)))
    }

    @Test
    fun cricketJsonParserHandlesPolymorphicHeaderAndScorepanelPayloads() {
        val headerJson = """
            {
              "sports": [
                {
                  "leagues": [
                    {
                      "id": "1448335",
                      "name": "India vs Australia T20I Series",
                      "events": [
                        {
                          "id": "1448341",
                          "name": "India vs Australia, 3rd T20I",
                          "shortName": "IND vs AUS",
                          "date": "2026-12-12T13:30:00Z",
                          "status": "in",
                          "summary": "IND need 18 runs in 12 balls",
                          "fullStatus": {
                            "type": {
                              "state": "in",
                              "completed": false,
                              "shortDetail": "IND 172/4 (18.0 ov)"
                            }
                          },
                          "competitors": [
                            {
                              "id": "6",
                              "homeAway": "home",
                              "displayName": "India",
                              "abbreviation": "IND",
                              "score": "172/4 (18.0 ov)",
                              "winner": false
                            },
                            {
                              "id": "2",
                              "homeAway": "away",
                              "displayName": "Australia",
                              "abbreviation": "AUS",
                              "score": "189/7 (20 ov)",
                              "winner": false
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val events = CricketJsonParser.parseScoreboardJson(
            rawJson = headerJson,
            leagueResolver = { SportsLeague.T20_INTERNATIONAL },
            formatStartTime = { "7:00 PM" }
        )

        assertEquals(1, events.size)
        val liveMatch = events.first()
        assertEquals("1448341", liveMatch.id)
        assertEquals("1448335", liveMatch.rawLeaguePath)
        assertEquals(MatchState.LIVE, liveMatch.state)
        assertEquals("172/4 (18.0 ov)", liveMatch.homeTeam.score)
        assertEquals("189/7 (20 ov)", liveMatch.awayTeam.score)
        assertEquals("IND need 18 runs in 12 balls", liveMatch.statusDetail)

        val summaryJson = """
            {
              "matchNote": "India need 12 runs from 10 balls",
              "innings": [
                { "runs": 189, "wickets": 7, "overs": "20.0", "runRate": "9.45", "extras": 8 },
                { "runs": 178, "wickets": 4, "overs": "18.2", "runRate": "9.70", "extras": 6 }
              ],
              "commentary": [
                {
                  "id": "ball_1",
                  "over": { "overs": "18.2" },
                  "text": "SIX! Slog-swept high over deep midwicket!",
                  "isSix": true,
                  "shortScore": "178/4"
                }
              ],
              "matchcards": [
                {
                  "headline": "Top Batter",
                  "playerDetails": [
                    { "playerName": "Suryakumar Yadav", "runs": "74", "ballsFaced": "41", "teamAbbreviation": "IND" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val summary = CricketJsonParser.parseCricketSummaryJson(
            rawJson = summaryJson,
            fallbackEvent = liveMatch,
            formatStartTime = { "7:00 PM" }
        )
        assertNotNull(summary)
        assertEquals("India need 12 runs from 10 balls", summary!!.event.statusDetail)
        assertTrue(summary.teamStats.size >= 4)
        assertEquals(1, summary.keyPlays.size)
        assertTrue(summary.keyPlays.first().isScoringPlay)
        assertEquals("Suryakumar Yadav", summary.leaders.first().playerName)
        assertEquals("74 (41)", summary.leaders.first().statLine)
    }

    @Test
    fun tactical2DCricketFieldPlacesAllPlayersSupportsTouchLookupAndShots() {
        val cricketPlayers = buildTacticalPlayers2D(
            category = SportCategory.CRICKET,
            awayAbbr = "AUS",
            homeAbbr = "IND",
            awayLineup = listOf("Pat Cummins", "Alex Carey", "Steve Smith", "Glenn Maxwell"),
            homeLineup = listOf("Virat Kohli", "Rohit Sharma"),
            leaders = emptyList(),
            keyPlays = emptyList(),
            cricketPreset = CricketFieldPreset.POWERPLAY,
            homeBatting = true
        )

        // 11 fielding positions (Bowler + WK + 9 fielders) + 2 batters = 13 active players on oval
        assertEquals(13, cricketPlayers.size)
        val striker = cricketPlayers.first { it.role == FieldPlayerRole.BATTER_STRIKER }
        assertEquals("Virat Kohli", striker.playerName)
        assertTrue(striker.isRealName)

        val bowler = cricketPlayers.first { it.role == FieldPlayerRole.BOWLER }
        assertEquals("Pat Cummins", bowler.playerName)

        // Touching the striker's exact 2D spot returns Virat Kohli
        val touched = findTouchedPlayer2D(striker.x, striker.y, cricketPlayers)
        assertNotNull(touched)
        assertEquals("Virat Kohli", touched!!.playerName)
        assertEquals("Striker (Batting)", touched.positionLabel)

        // Four vs Six classification and shot trajectory distance check
        val fourPlay = MatchPlayItem("f1", "12.3", "1st", "Kohli drives through extra cover for FOUR!", "112/1", true)
        assertEquals(LivePlayAction.BOUNDARY_FOUR, classifyPlayAction(fourPlay, SportCategory.CRICKET))

        val sixTarget = resolveCricketShotTarget("Smashed over deep mid-wicket for SIX!", isSix = true, isFour = false, fallbackIndex = 0)
        val fourTarget = resolveCricketShotTarget("Driven through extra cover for FOUR!", isSix = false, isFour = true, fallbackIndex = 0)
        assertEquals("Deep Mid-Wicket", sixTarget.zoneName)
        assertEquals("Extra Cover", fourTarget.zoneName)
        val sixDist = kotlin.math.hypot(sixTarget.endX - 0.50f, sixTarget.endY - 0.50f)
        val fourDist = kotlin.math.hypot(fourTarget.endX - 0.50f, fourTarget.endY - 0.50f)
        assertTrue(sixDist > fourDist)
    }
}
