package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ads.AdsterraConfig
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
import com.example.data.remote.RadioBrowserStationDto
import com.example.data.repository.AppUpdateRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.TeamRepository
import com.example.data.repository.WeatherRepository
import com.example.data.repository.classifyCricketLeague
import com.example.ui.components.normalizeImageUrl
import com.example.games.BlackjackEngine
import com.example.games.BlackjackPhase
import com.example.games.CardSuit
import com.example.games.ChessColor
import com.example.games.ChessEngine
import com.example.games.ChessMove
import com.example.games.ChessStatus
import com.example.games.ConnectFourEngine
import com.example.games.ConnectFourStatus
import com.example.games.Direction2048
import com.example.games.FreeCellEngine
import com.example.games.FreeCellSelection
import com.example.games.Game2048Engine
import com.example.games.MemoryMatchEngine
import com.example.games.MemoryStatus
import com.example.games.MinesweeperDifficulty
import com.example.games.MinesweeperEngine
import com.example.games.MinesweeperStatus
import com.example.games.PlayingCard
import com.example.games.SlidingPuzzleEngine
import com.example.games.SnakeDirection
import com.example.games.SnakeEngine
import com.example.games.SnakeStatus
import com.example.games.SolitaireEngine
import com.example.games.SpiderDifficulty
import com.example.games.SpiderSolitaireEngine
import com.example.games.SpiderState
import com.example.games.SudokuDifficulty
import com.example.games.SudokuEngine
import com.example.ui.components.CricketFieldPreset
import com.example.ui.components.FieldPlayerRole
import com.example.ui.components.LivePlayAction
import com.example.ui.components.buildTacticalPlayers2D
import com.example.ui.components.classifyPlayAction
import com.example.ui.components.detectScoreUpdateAction
import com.example.ui.components.findTouchedPlayer2D
import com.example.ui.components.parseCricketScore
import com.example.ui.components.parseTeamAccentColor
import com.example.ui.components.resolveCricketShotTarget
import com.example.ui.theme.PulseWidthClass
import com.example.ui.theme.gridColumnsFor
import com.example.ui.theme.widthClassFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun cricketDetailedScorecardParsesBattingBowlingExtrasAndFow() {
        val sampleEvent = CricketJsonParser.parseScoreboardJson(
            rawJson = """
                {
                  "sports": [{
                    "leagues": [{
                      "id": "8048",
                      "name": "IPL Cricket",
                      "events": [{
                        "id": "9991",
                        "name": "MI vs CSK",
                        "shortName": "MI vs CSK",
                        "date": "2026-04-12T14:00:00Z",
                        "status": "in",
                        "competitors": [
                          { "id": "1", "homeAway": "home", "displayName": "Mumbai Indians", "abbreviation": "MI", "score": "188/4 (18.4 ov)" },
                          { "id": "2", "homeAway": "away", "displayName": "Chennai Super Kings", "abbreviation": "CSK", "score": "195/6 (20.0 ov)" }
                        ]
                      }]
                    }]
                  }]
                }
            """.trimIndent(),
            leagueResolver = { SportsLeague.IPL },
            formatStartTime = { "7:30 PM" }
        ).first()

        val summaryJson = """
            {
              "innings": [
                {
                  "team": { "displayName": "Chennai Super Kings", "abbreviation": "CSK" },
                  "description": "CSK 1st Innings",
                  "runs": 195,
                  "wickets": 6,
                  "overs": "20.0",
                  "extras": { "total": 11, "wides": 7, "legByes": 4 },
                  "batting": [
                    { "playerName": "Ruturaj Gaikwad", "dismissal": "c Rohit b Bumrah", "runs": 68, "balls": 42, "fours": 7, "sixes": 3 },
                    { "playerName": "MS Dhoni", "dismissal": "not out", "runs": 32, "balls": 14, "fours": 2, "sixes": 3, "isNotOut": true }
                  ],
                  "bowling": [
                    { "playerName": "Jasprit Bumrah", "overs": "4.0", "maidens": 0, "runs": 24, "wickets": 3 }
                  ],
                  "fallOfWickets": [
                    { "wicketNumber": 1, "runs": 82, "playerName": "Gaikwad", "overs": "9.4" }
                  ],
                  "didNotBat": ["Matheesha Pathirana"]
                }
              ]
            }
        """.trimIndent()

        val parsed = CricketJsonParser.parseCricketSummaryJson(summaryJson, sampleEvent) { "7:30 PM" }
        assertNotNull(parsed)
        assertEquals(1, parsed!!.cricketScorecards.size)
        val card = parsed.cricketScorecards.first()
        assertEquals("CSK", card.teamAbbr)
        assertEquals("195/6", card.totalScore)
        assertEquals("20.0 ov", card.overs)
        assertTrue(card.extras.contains("11"))
        assertEquals(2, card.battingRows.size)
        assertEquals("Ruturaj Gaikwad", card.battingRows[0].playerName)
        assertEquals("161.9", card.battingRows[0].strikeRate)
        assertTrue(card.battingRows[1].isNotOut)
        assertEquals(1, card.bowlingRows.size)
        assertEquals("Jasprit Bumrah", card.bowlingRows[0].playerName)
        assertEquals("6.00", card.bowlingRows[0].economy)
        assertEquals(1, card.fallOfWickets.size)
        assertEquals(listOf("Matheesha Pathirana"), card.didNotBat)
    }

    @Test
    fun blackjackEvaluatesSoftAndHardAcesAndResolvesHands() {
        val soft21 = listOf(
            PlayingCard(CardSuit.SPADES, 1, true),
            PlayingCard(CardSuit.HEARTS, 13, true)
        )
        assertEquals(21, BlackjackEngine.evaluateHand(soft21))
        assertTrue(BlackjackEngine.isBlackjack(soft21))

        val adjustedAce = listOf(
            PlayingCard(CardSuit.SPADES, 1, true),
            PlayingCard(CardSuit.CLUBS, 9, true),
            PlayingCard(CardSuit.DIAMONDS, 8, true)
        )
        assertEquals(18, BlackjackEngine.evaluateHand(adjustedAce))

        val dealt = BlackjackEngine.deal(BlackjackEngine.newTable(Random(7)), Random(7))
        assertEquals(2, dealt.playerHand.size)
        assertEquals(2, dealt.dealerHand.size)
        val finished = if (dealt.phase == BlackjackPhase.PLAYER_TURN) {
            BlackjackEngine.stand(dealt, Random(7))
        } else {
            dealt
        }
        assertEquals(BlackjackPhase.ROUND_OVER, finished.phase)
    }

    @Test
    fun freeCellDeals52UniqueCardsAndSupportsFreeCellMoves() {
        val state = FreeCellEngine.newGame(Random(55))
        val all = state.tableau.flatten()
        assertEquals(52, all.size)
        assertEquals(52, all.map { it.suit to it.rank }.toSet().size)
        assertEquals(8, state.tableau.size)
        assertEquals(4, state.emptyFreeCellCount)

        val col0Last = state.tableau[0].lastIndex
        val movedToCell = FreeCellEngine.moveToFreeCell(
            state,
            FreeCellSelection.Tableau(0, col0Last),
            0
        )
        assertNotNull(movedToCell)
        assertEquals(3, movedToCell!!.emptyFreeCellCount)
        assertEquals(state.tableau[0].last(), movedToCell.freeCells[0])
    }

    @Test
    fun spiderSolitaireDeals104CardsAndAutoClearsCompletedKingToAceRun() {
        val state = SpiderSolitaireEngine.newGame(SpiderDifficulty.ONE_SUIT, Random(88))
        val totalCards = state.stock.size + state.tableau.sumOf { it.size }
        assertEquals(104, totalCards)
        assertEquals(50, state.stock.size)
        assertEquals(5, state.dealsRemaining)

        val dealt = SpiderSolitaireEngine.dealRowFromStock(state)
        assertNotNull(dealt)
        assertEquals(40, dealt!!.stock.size)
        assertEquals(4, dealt.dealsRemaining)

        // Verify automatic K -> A same-suit run clearing
        val fullRun = (13 downTo 1).map { r -> PlayingCard(CardSuit.SPADES, r, faceUp = true) }
        val almostDone = SpiderState(
            difficulty = SpiderDifficulty.ONE_SUIT,
            stock = emptyList(),
            tableau = listOf(fullRun) + List(9) { emptyList() },
            completedRuns = 0
        )
        val cleared = SpiderSolitaireEngine.clearCompletedRuns(almostDone)
        assertEquals(1, cleared.completedRuns)
        assertTrue(cleared.tableau[0].isEmpty())
        assertEquals(600, cleared.score)
    }

    @Test
    fun adsterraConfigBuildsExact320x50HttpsBannerHtml() {
        assertEquals("4cb4dd95ecfd628476c9ae184274fbca", AdsterraConfig.BANNER_KEY)
        assertEquals(320, AdsterraConfig.BANNER_WIDTH)
        assertEquals(50, AdsterraConfig.BANNER_HEIGHT)
        assertEquals("https://bicea.org/22/4cb4dd95ecfd628476c9ae184274fbca", AdsterraConfig.SCRIPT_URL)

        val html = AdsterraConfig.buildBannerHtml()
        assertTrue(html.contains("'key' : '4cb4dd95ecfd628476c9ae184274fbca'"))
        assertTrue(html.contains("'format' : 'iframe'"))
        assertTrue(html.contains("'height' : 50"))
        assertTrue(html.contains("'width' : 320"))
        assertTrue(html.contains("src=\"https://bicea.org/22/4cb4dd95ecfd628476c9ae184274fbca\""))

        com.example.ads.AdsterraWebViewHealth.resetForTest()
        assertFalse(com.example.ads.AdsterraWebViewHealth.shouldDisableBannerWebViews())
        com.example.ads.AdsterraWebViewHealth.recordRendererCrash()
        assertFalse(com.example.ads.AdsterraWebViewHealth.shouldDisableBannerWebViews())
        com.example.ads.AdsterraWebViewHealth.recordRendererCrash()
        assertTrue(com.example.ads.AdsterraWebViewHealth.shouldDisableBannerWebViews())
        com.example.ads.AdsterraWebViewHealth.resetForTest()
    }

    @Test
    fun cricketClassifierSeparatesU19AndLocalClubMatches() {
        assertEquals(SportsLeague.U19_CRICKET, classifyCricketLeague("ICC Under-19 Cricket World Cup"))
        assertEquals(SportsLeague.U19_CRICKET, classifyCricketLeague("India U19 vs Australia U-19"))
        assertEquals(SportsLeague.CLUB_CRICKET, classifyCricketLeague("Mumbai District Club Championship"))
        assertEquals(SportsLeague.CLUB_CRICKET, classifyCricketLeague("Vijay Hazare Trophy"))
        assertEquals(SportsLeague.CLUB_CRICKET, classifyCricketLeague("Local Premier Cricket Academy Cup"))
        assertEquals(SportsLeague.IPL, classifyCricketLeague("Indian Premier League 2026"))
        assertEquals(SportsLeague.WPL_CRICKET, classifyCricketLeague("Women's Premier League"))
        assertEquals(SportsLeague.TEST_CRICKET, classifyCricketLeague("The Ashes Test Series"))
        assertEquals(SportsLeague.T20_INTERNATIONAL, classifyCricketLeague("India vs England T20I"))
    }

    @Test
    fun cricketScoreDeltaParserDetectsSixFourWicketAndRunsFor2DField() {
        val parsed = parseCricketScore("142/3 (16.4 ov)")
        assertNotNull(parsed)
        assertEquals(142, parsed!!.runs)
        assertEquals(3, parsed.wickets)
        assertEquals(16.4f, parsed.overs!!, 0.01f)

        val six = detectScoreUpdateAction("142/3 (16.4)", "148/3 (16.5)", "IND", SportCategory.CRICKET)
        assertEquals(LivePlayAction.BIG_SIX_OR_HOMERUN, six!!.action)
        assertEquals(6, six.runsDelta)

        val four = detectScoreUpdateAction("148/3", "152/3", "IND", SportCategory.CRICKET)
        assertEquals(LivePlayAction.BOUNDARY_FOUR, four!!.action)
        assertEquals(4, four.runsDelta)

        val wicket = detectScoreUpdateAction("152/3", "152/4", "IND", SportCategory.CRICKET)
        assertEquals(LivePlayAction.WICKET_OR_SAVE, wicket!!.action)
        assertEquals(1, wicket.wicketsDelta)

        val single = detectScoreUpdateAction("152/4", "153/4", "IND", SportCategory.CRICKET)
        assertEquals(LivePlayAction.OPEN_PLAY_RALLY, single!!.action)
        assertEquals(1, single.runsDelta)

        assertNull(detectScoreUpdateAction("153/4", "153/4", "IND", SportCategory.CRICKET))
    }

    @Test
    fun minesweeperKeepsFirstTapSafeAndSupportsFlagging() {
        val initial = MinesweeperEngine.newGame(MinesweeperDifficulty.EASY)
        val afterFirstTap = MinesweeperEngine.revealOrFlag(initial, 3, 3, Random(42))
        assertTrue(afterFirstTap.generated)
        assertEquals(MinesweeperStatus.PLAYING, afterFirstTap.status)
        assertTrue(afterFirstTap.cells[3 * 8 + 3].isRevealed)
        assertFalse(afterFirstTap.cells[3 * 8 + 3].isMine)

        val flagMode = MinesweeperEngine.toggleFlagMode(initial)
        val flagged = MinesweeperEngine.revealOrFlag(flagMode, 0, 0)
        assertTrue(flagged.cells[0].isFlagged)
        assertEquals(9, flagged.minesRemaining)
    }

    @Test
    fun connectFourDetectsFourInARowAndAiBlocksImmediateWin() {
        var state = ConnectFourEngine.newGame()
        // Player 1 stacks 3 vertical in column 0; AI must block column 0
        state = ConnectFourEngine.dropDisc(state, 0) // P1 (5,0)
        state = ConnectFourEngine.dropDisc(state, 3) // P2
        state = ConnectFourEngine.dropDisc(state, 0) // P1 (4,0)
        state = ConnectFourEngine.dropDisc(state, 4) // P2
        state = ConnectFourEngine.dropDisc(state, 0) // P1 (3,0)
        assertEquals(0, ConnectFourEngine.chooseAiColumn(state))

        // Verify vertical win detection for P1
        var winState = ConnectFourEngine.newGame()
        repeat(3) {
            winState = ConnectFourEngine.dropDisc(winState, 1) // P1
            winState = ConnectFourEngine.dropDisc(winState, 2) // P2
        }
        winState = ConnectFourEngine.dropDisc(winState, 1) // P1 4th vertical disc
        assertEquals(ConnectFourStatus.P1_WON, winState.status)
        assertEquals(4, winState.winningCells.size)
    }

    @Test
    fun snakeWrapsWallsBlocksReverseAndScoresOnFood() {
        val start = SnakeEngine.newGame(gridSize = 10, wrapWalls = true, random = Random(5))
        val reversed = SnakeEngine.changeDirection(start, SnakeDirection.LEFT)
        assertEquals(SnakeDirection.RIGHT, reversed.direction)

        val running = start.copy(
            status = SnakeStatus.RUNNING,
            food = com.example.games.GridPoint(start.snake.first().x + 1, start.snake.first().y)
        )
        val ate = SnakeEngine.step(running, Random(5))
        assertEquals(1, ate.score)
        assertEquals(start.snake.size + 1, ate.snake.size)

        val edge = start.copy(
            status = SnakeStatus.RUNNING,
            wrapWalls = true,
            snake = listOf(com.example.games.GridPoint(9, 2), com.example.games.GridPoint(8, 2)),
            direction = SnakeDirection.RIGHT
        )
        val wrapped = SnakeEngine.step(edge, Random(5))
        assertEquals(0, wrapped.snake.first().x)
        assertEquals(SnakeStatus.RUNNING, wrapped.status)
    }

    @Test
    fun memoryMatchFlipsMatchesAndCompletesGame() {
        var state = MemoryMatchEngine.newGame(Random(12))
        assertEquals(16, state.cards.size)
        assertEquals(8, state.totalPairs)

        val pairs = state.cards.withIndex().groupBy { it.value.pairId }
        for ((_, group) in pairs) {
            state = MemoryMatchEngine.flipCard(state, group[0].index)
            state = MemoryMatchEngine.flipCard(state, group[1].index)
        }
        assertEquals(MemoryStatus.WON, state.status)
        assertEquals(8, state.matchedPairs)
        assertEquals(8, state.moves)
    }

    @Test
    fun imageUrlNormalizerUpgradesHttpAndProtocolRelativeAndRejectsInvalid() {
        assertEquals("https://a.espncdn.com/logo.png", normalizeImageUrl("http://a.espncdn.com/logo.png"))
        assertEquals("https://a.espncdn.com/photo.jpg", normalizeImageUrl("//a.espncdn.com/photo.jpg"))
        assertEquals("https://example.com/img.png", normalizeImageUrl("  https://example.com/img.png  "))
        assertNull(normalizeImageUrl(""))
        assertNull(normalizeImageUrl("   "))
        assertNull(normalizeImageUrl("javascript:alert(1)"))
        assertNull(normalizeImageUrl("file:///etc/passwd"))
        assertNull(normalizeImageUrl("not a url"))
    }

    @Test
    fun mediaRepositoryValidatesHttpsStreamsAndFiltersRadioStations() {
        assertTrue(MediaRepository.isValidHttpsStreamUrl("https://stream.bbc.co.uk/live.mp3"))
        assertFalse(MediaRepository.isValidHttpsStreamUrl("http://insecure.example.com/live.mp3"))
        assertFalse(MediaRepository.isValidHttpsStreamUrl("javascript:alert(1)"))
        assertFalse(MediaRepository.isValidHttpsStreamUrl("intent://evil/#Intent;end"))

        assertEquals(
            "https://example.com/live",
            MediaRepository.normalizeUserStreamUrl("http://example.com/live")
        )
        assertEquals(
            "https://live.example.com/watch",
            MediaRepository.normalizeUserStreamUrl("live.example.com/watch")
        )
        assertNull(MediaRepository.normalizeUserStreamUrl("javascript:void(0)"))

        val stations = MediaRepository.mapAndFilterPlayableHttpsStations(
            listOf(
                RadioBrowserStationDto(
                    stationuuid = "1",
                    name = "Good Sports FM",
                    url_resolved = "https://radio.example.com/sports.mp3",
                    tags = "sports,cricket",
                    country = "UK",
                    bitrate = 128,
                    votes = 500
                ),
                RadioBrowserStationDto(
                    stationuuid = "2",
                    name = "Insecure AM",
                    url_resolved = "http://radio.example.com/insecure.mp3",
                    country = "US",
                    bitrate = 64,
                    votes = 999
                ),
                RadioBrowserStationDto(
                    stationuuid = "3",
                    name = "Playlist Stream",
                    url_resolved = "https://radio.example.com/list.pls",
                    country = "IN",
                    bitrate = 128,
                    votes = 100
                )
            )
        )
        assertEquals(1, stations.size)
        assertEquals("Good Sports FM", stations.first().name)
        assertEquals(listOf("sports", "cricket"), stations.first().tags)

        val cricketPortals = MediaRepository.officialStreamPortalsFor(SportCategory.CRICKET)
        assertTrue(cricketPortals.isNotEmpty())
        assertTrue(cricketPortals.all { MediaRepository.isValidHttpsStreamUrl(it.url) })
        assertTrue(cricketPortals.any { it.url.contains("newsonair.gov.in") })
        assertTrue(cricketPortals.any { it.url.contains("bcci.tv") })
    }

    @Test
    fun indianSportsRadioAndErrorHandlingWorkCorrectly() {
        // Every curated Indian Akashvani channel must use strict HTTPS
        val curated = MediaRepository.curatedIndianRadioStations
        assertTrue(curated.size >= 5)
        assertTrue(curated.all { MediaRepository.isValidHttpsStreamUrl(it.streamUrl) })
        assertTrue(curated.all { MediaRepository.isIndianStation(it) })

        // Verify fallback from HTTP url_resolved to HTTPS url recovers valid station
        val recovered = MediaRepository.mapAndFilterPlayableHttpsStations(
            listOf(
                RadioBrowserStationDto(
                    stationuuid = "in_fb_1",
                    name = "Akashvani Sports Test",
                    url = "https://stream.example.in/live.m3u8",
                    url_resolved = "http://stream.example.in/live.m3u8",
                    countrycode = "IN",
                    tags = "sports,cricket",
                    bitrate = 96,
                    votes = 200
                )
            )
        )
        assertEquals(1, recovered.size)
        assertEquals("https://stream.example.in/live.m3u8", recovered.first().streamUrl)
        assertEquals("India", recovered.first().country)

        // Ranking puts Indian stations ahead when preferIndian = true and deduplicates by URL
        val global = com.example.data.model.RadioStation(
            id = "uk_1",
            name = "UK Sports FM",
            country = "United Kingdom",
            tags = listOf("sports"),
            streamUrl = "https://uk.example.com/live.mp3",
            faviconUrl = null,
            bitrateKbps = 128,
            votes = 5000
        )
        val india = com.example.data.model.RadioStation(
            id = "in_1",
            name = "India Cricket FM",
            country = "India",
            tags = listOf("cricket", "india"),
            streamUrl = "https://in.example.com/live.m3u8",
            faviconUrl = null,
            bitrateKbps = 64,
            votes = 100
        )
        val ranked = MediaRepository.mergeAndRankStations(
            apiStations = listOf(global, india),
            curatedStations = listOf(india),
            preferIndian = true
        )
        assertEquals(2, ranked.size)
        assertEquals("in_1", ranked.first().id)

        // Direct audio stream detection
        assertTrue(MediaRepository.isDirectAudioStreamUrl("https://radio.example.in/cricket.mp3"))
        assertTrue(MediaRepository.isDirectAudioStreamUrl("https://radio.example.in/feed.aac?token=1"))
        assertFalse(MediaRepository.isDirectAudioStreamUrl("https://www.bcci.tv/videos"))
        assertFalse(MediaRepository.isDirectAudioStreamUrl("http://radio.example.in/cricket.mp3"))

        // Human-readable MediaPlayer error mapping
        assertTrue(
            com.example.media.SportsRadioPlayer.describeMediaError(
                android.media.MediaPlayer.MEDIA_ERROR_UNKNOWN,
                android.media.MediaPlayer.MEDIA_ERROR_TIMED_OUT
            ).contains("timed out", ignoreCase = true)
        )
        assertTrue(
            com.example.media.SportsRadioPlayer.describeMediaError(
                android.media.MediaPlayer.MEDIA_ERROR_UNKNOWN,
                android.media.MediaPlayer.MEDIA_ERROR_IO
            ).contains("network", ignoreCase = true)
        )
    }
}
