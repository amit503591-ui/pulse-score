package com.example.data.model

enum class SportCategory(val label: String) {
    ALL("All Sports"),
    CRICKET("Cricket"),
    SOCCER("Football"),
    AMERICAN_FOOTBALL("NFL / CFB"),
    BASKETBALL("Basketball"),
    BASEBALL("Baseball"),
    TENNIS("Tennis"),
    HOCKEY("Hockey"),
    MOTORSPORT("F1 Racing"),
    COMBAT("UFC / MMA"),
    GOLF("Golf"),
    RUGBY("Rugby")
}

enum class SportsLeague(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val sportPath: String,
    val leaguePath: String,
    val category: SportCategory,
    val defaultPinned: Boolean
) {
    IPL(
        id = "ipl",
        displayName = "IPL Cricket",
        shortLabel = "IPL",
        sportPath = "cricket",
        leaguePath = "8048",
        category = SportCategory.CRICKET,
        defaultPinned = true
    ),
    ICC_CRICKET(
        id = "icc_cricket",
        displayName = "Int'l Cricket",
        shortLabel = "Cricket",
        sportPath = "cricket",
        leaguePath = "8039",
        category = SportCategory.CRICKET,
        defaultPinned = true
    ),
    T20_INTERNATIONAL(
        id = "t20i",
        displayName = "T20 International",
        shortLabel = "T20I",
        sportPath = "cricket",
        leaguePath = "8604",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    BBL_CRICKET(
        id = "bbl",
        displayName = "Big Bash League",
        shortLabel = "BBL",
        sportPath = "cricket",
        leaguePath = "8044",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    TEST_CRICKET(
        id = "test_cricket",
        displayName = "Test Cricket & Ashes",
        shortLabel = "Tests",
        sportPath = "cricket",
        leaguePath = "8038",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    WPL_CRICKET(
        id = "wpl",
        displayName = "Women's Cricket",
        shortLabel = "WPL",
        sportPath = "cricket",
        leaguePath = "21206",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    U19_CRICKET(
        id = "u19_cricket",
        displayName = "Under-19 Cricket",
        shortLabel = "U19",
        sportPath = "cricket",
        leaguePath = "8039",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    CLUB_CRICKET(
        id = "club_cricket",
        displayName = "Local & Club Cricket",
        shortLabel = "Club",
        sportPath = "cricket",
        leaguePath = "8039",
        category = SportCategory.CRICKET,
        defaultPinned = false
    ),
    PREMIER_LEAGUE(
        id = "epl",
        displayName = "Premier League",
        shortLabel = "EPL",
        sportPath = "soccer",
        leaguePath = "eng.1",
        category = SportCategory.SOCCER,
        defaultPinned = true
    ),
    CHAMPIONS_LEAGUE(
        id = "ucl",
        displayName = "Champions League",
        shortLabel = "UCL",
        sportPath = "soccer",
        leaguePath = "uefa.champions",
        category = SportCategory.SOCCER,
        defaultPinned = true
    ),
    LA_LIGA(
        id = "laliga",
        displayName = "La Liga",
        shortLabel = "LaLiga",
        sportPath = "soccer",
        leaguePath = "esp.1",
        category = SportCategory.SOCCER,
        defaultPinned = false
    ),
    SERIE_A(
        id = "seriea",
        displayName = "Serie A",
        shortLabel = "Serie A",
        sportPath = "soccer",
        leaguePath = "ita.1",
        category = SportCategory.SOCCER,
        defaultPinned = false
    ),
    BUNDESLIGA(
        id = "bundesliga",
        displayName = "Bundesliga",
        shortLabel = "Bundesliga",
        sportPath = "soccer",
        leaguePath = "ger.1",
        category = SportCategory.SOCCER,
        defaultPinned = false
    ),
    MLS(
        id = "mls",
        displayName = "MLS",
        shortLabel = "MLS",
        sportPath = "soccer",
        leaguePath = "usa.1",
        category = SportCategory.SOCCER,
        defaultPinned = false
    ),
    NBA(
        id = "nba",
        displayName = "NBA",
        shortLabel = "NBA",
        sportPath = "basketball",
        leaguePath = "nba",
        category = SportCategory.BASKETBALL,
        defaultPinned = true
    ),
    WNBA(
        id = "wnba",
        displayName = "WNBA",
        shortLabel = "WNBA",
        sportPath = "basketball",
        leaguePath = "wnba",
        category = SportCategory.BASKETBALL,
        defaultPinned = false
    ),
    NFL(
        id = "nfl",
        displayName = "NFL",
        shortLabel = "NFL",
        sportPath = "football",
        leaguePath = "nfl",
        category = SportCategory.AMERICAN_FOOTBALL,
        defaultPinned = true
    ),
    NCAAF(
        id = "ncaaf",
        displayName = "College Football",
        shortLabel = "NCAAF",
        sportPath = "football",
        leaguePath = "college-football",
        category = SportCategory.AMERICAN_FOOTBALL,
        defaultPinned = false
    ),
    MLB(
        id = "mlb",
        displayName = "MLB Baseball",
        shortLabel = "MLB",
        sportPath = "baseball",
        leaguePath = "mlb",
        category = SportCategory.BASEBALL,
        defaultPinned = true
    ),
    NHL(
        id = "nhl",
        displayName = "NHL Hockey",
        shortLabel = "NHL",
        sportPath = "hockey",
        leaguePath = "nhl",
        category = SportCategory.HOCKEY,
        defaultPinned = false
    ),
    ATP_TENNIS(
        id = "atp",
        displayName = "ATP Tennis",
        shortLabel = "ATP",
        sportPath = "tennis",
        leaguePath = "atp",
        category = SportCategory.TENNIS,
        defaultPinned = false
    ),
    WTA_TENNIS(
        id = "wta",
        displayName = "WTA Tennis",
        shortLabel = "WTA",
        sportPath = "tennis",
        leaguePath = "wta",
        category = SportCategory.TENNIS,
        defaultPinned = false
    ),
    FORMULA_1(
        id = "f1",
        displayName = "Formula 1",
        shortLabel = "F1",
        sportPath = "racing",
        leaguePath = "f1",
        category = SportCategory.MOTORSPORT,
        defaultPinned = false
    ),
    UFC(
        id = "ufc",
        displayName = "UFC / MMA",
        shortLabel = "UFC",
        sportPath = "mma",
        leaguePath = "ufc",
        category = SportCategory.COMBAT,
        defaultPinned = false
    ),
    PGA_GOLF(
        id = "pga",
        displayName = "PGA Golf",
        shortLabel = "PGA",
        sportPath = "golf",
        leaguePath = "pga",
        category = SportCategory.GOLF,
        defaultPinned = false
    ),
    RUGBY(
        id = "rugby",
        displayName = "Rugby Union",
        shortLabel = "Rugby",
        sportPath = "rugby",
        leaguePath = "267979",
        category = SportCategory.RUGBY,
        defaultPinned = false
    );

    companion object {
        fun fromId(id: String): SportsLeague? = entries.find { it.id == id }
        val defaultPinnedIds: Set<String> = entries.filter { it.defaultPinned }.map { it.id }.toSet()
    }
}

enum class MatchState {
    LIVE, UPCOMING, FINAL
}

data class TeamCompetitor(
    val id: String,
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val logoUrl: String?,
    val score: String,
    val record: String,
    val isHome: Boolean,
    val isWinner: Boolean,
    val accentHex: String?,
    val lineScores: List<String>
)

data class SportEvent(
    val id: String,
    val league: SportsLeague,
    val name: String,
    val shortName: String,
    val startTimeIso: String,
    val formattedStartTime: String,
    val state: MatchState,
    val statusDetail: String,
    val statusShortDetail: String,
    val displayClock: String,
    val period: Int,
    val awayTeam: TeamCompetitor,
    val homeTeam: TeamCompetitor,
    val venueName: String?,
    val venueLocation: String?,
    val broadcast: String?,
    val headlineNote: String?,
    val rawLeaguePath: String? = null,
    val streamLinks: List<StreamLink> = emptyList()
)

data class NewsArticle(
    val id: String,
    val league: SportsLeague,
    val headline: String,
    val description: String,
    val publishedIso: String,
    val relativeTime: String,
    val byline: String,
    val imageUrl: String?,
    val webUrl: String?,
    val tags: List<String>
)

data class TeamStatRow(
    val label: String,
    val awayValue: String,
    val homeValue: String,
    val awayFraction: Float,
    val homeFraction: Float
)

data class MatchPlayItem(
    val id: String,
    val clock: String,
    val periodLabel: String,
    val text: String,
    val scoreSummary: String?,
    val isScoringPlay: Boolean
)

data class MatchLeaderItem(
    val category: String,
    val playerName: String,
    val position: String,
    val teamAbbreviation: String,
    val statLine: String,
    val headshotUrl: String?
)

data class VenueWeather(
    val locationName: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val windSpeedKmh: Double,
    val humidityPercent: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean
) {
    val temperatureF: Int
        get() = ((temperatureC * 9.0 / 5.0) + 32.0).toInt()
}

data class BattingScoreRow(
    val playerName: String,
    val dismissal: String,
    val runs: String,
    val balls: String,
    val fours: String,
    val sixes: String,
    val strikeRate: String,
    val isNotOut: Boolean = false
)

data class BowlingScoreRow(
    val playerName: String,
    val overs: String,
    val maidens: String,
    val runs: String,
    val wickets: String,
    val economy: String
)

data class CricketInningsScorecard(
    val id: String,
    val title: String,
    val teamAbbr: String,
    val totalScore: String,
    val overs: String,
    val runRate: String,
    val extras: String,
    val battingRows: List<BattingScoreRow>,
    val bowlingRows: List<BowlingScoreRow>,
    val fallOfWickets: List<String> = emptyList(),
    val didNotBat: List<String> = emptyList()
)

data class PlayerBoxscoreRow(
    val playerName: String,
    val position: String,
    val stats: List<String>,
    val isStarter: Boolean = false
)

data class PlayerBoxscoreTable(
    val id: String,
    val teamName: String,
    val teamAbbr: String,
    val categoryTitle: String,
    val headers: List<String>,
    val rows: List<PlayerBoxscoreRow>
)

data class MatchDetail(
    val event: SportEvent,
    val attendance: Int?,
    val venueWeather: VenueWeather?,
    val teamStats: List<TeamStatRow>,
    val keyPlays: List<MatchPlayItem>,
    val leaders: List<MatchLeaderItem>,
    val awayLineup: List<String> = emptyList(),
    val homeLineup: List<String> = emptyList(),
    val cricketScorecards: List<CricketInningsScorecard> = emptyList(),
    val playerBoxscores: List<PlayerBoxscoreTable> = emptyList()
)

data class ApiEndpointHealth(
    val league: SportsLeague,
    val endpointUrl: String,
    val isHealthy: Boolean,
    val latencyMs: Long,
    val itemCount: Int,
    val lastError: String?
)

enum class DateFilterOption(val offsetDays: Int) {
    YESTERDAY(-1),
    TODAY(0),
    TOMORROW(1)
}

data class GameHighScores(
    val cricketBestRuns: Int = 0,
    val penaltyBestGoals: Int = 0,
    val basketballBestScore: Int = 0,
    val best2048Score: Int = 0,
    val bestPuzzleMoves: Int = 0,
    val sudokuWins: Int = 0,
    val chessWins: Int = 0,
    val solitaireWins: Int = 0,
    val blackjackWins: Int = 0,
    val freeCellWins: Int = 0,
    val spiderWins: Int = 0,
    val minesweeperWins: Int = 0,
    val connectFourWins: Int = 0,
    val snakeBestScore: Int = 0,
    val memoryBestMoves: Int = 0
)
