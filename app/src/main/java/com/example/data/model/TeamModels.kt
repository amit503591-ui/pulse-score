package com.example.data.model

import androidx.compose.runtime.Immutable

enum class TeamMatchOutcome {
    WIN, LOSS, DRAW, SCHEDULED
}

@Immutable
data class FeaturedTeam(
    val name: String,
    val sport: String,
    val category: SportCategory,
    val league: String,
    val country: String,
    val tagline: String
)

@Immutable
data class TeamSearchItem(
    val id: String,
    val name: String,
    val sport: String,
    val league: String,
    val country: String,
    val formedYear: String?,
    val badgeUrl: String?
)

@Immutable
data class TeamRecentMatch(
    val id: String,
    val title: String,
    val league: String,
    val date: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String,
    val awayScore: String,
    val outcome: TeamMatchOutcome
)

@Immutable
data class TeamRecordSummary(
    val played: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val sourceLabel: String,
    val historicalRecordNote: String? = null
) {
    val winPercentage: Int
        get() = if (played > 0) ((wins.toFloat() / played) * 100f).toInt() else 0
}

@Immutable
data class TeamProfile(
    val name: String,
    val sport: String,
    val league: String,
    val country: String,
    val formedYear: String?,
    val stadium: String?,
    val stadiumCapacity: String?,
    val badgeUrl: String?,
    val bannerUrl: String?,
    val subtitle: String,
    val firstMatchFact: String,
    val recordSummary: TeamRecordSummary,
    val recentMatches: List<TeamRecentMatch>,
    val importantFacts: List<ImportantFact>,
    val honours: List<PlayerHonour>,
    val historyParagraphs: List<String>,
    val wikiUrl: String?
)

object FeaturedTeamsCatalog {
    val teams: List<FeaturedTeam> = listOf(
        FeaturedTeam("India national cricket team", "Cricket", SportCategory.CRICKET, "ICC International", "India", "2× ODI World Cup • 2× T20 World Cup Champions"),
        FeaturedTeam("Australia national cricket team", "Cricket", SportCategory.CRICKET, "ICC International", "Australia", "6× ODI World Cup • Test & T20 World Champions"),
        FeaturedTeam("Mumbai Indians", "Cricket", SportCategory.CRICKET, "IPL", "India", "5× IPL Champions • Wankhede Stadium"),
        FeaturedTeam("Chennai Super Kings", "Cricket", SportCategory.CRICKET, "IPL", "India", "5× IPL Champions • Chepauk Fortress"),
        FeaturedTeam("Royal Challengers Bengaluru", "Cricket", SportCategory.CRICKET, "IPL", "India", "M. Chinnaswamy Stadium • Iconic IPL Franchise"),
        FeaturedTeam("Real Madrid", "Football", SportCategory.SOCCER, "La Liga / UCL", "Spain", "15× UEFA Champions League Record Holders"),
        FeaturedTeam("FC Barcelona", "Football", SportCategory.SOCCER, "La Liga / UCL", "Spain", "5× UCL Champions • Camp Nou Heritage"),
        FeaturedTeam("Manchester City", "Football", SportCategory.SOCCER, "Premier League", "England", "Treble Winners • Modern EPL Dynasty"),
        FeaturedTeam("Liverpool", "Football", SportCategory.SOCCER, "Premier League", "England", "6× European Champions • Anfield Legacy"),
        FeaturedTeam("Argentina national football team", "Football", SportCategory.SOCCER, "FIFA International", "Argentina", "3× FIFA World Cup & 16× Copa América Winners"),
        FeaturedTeam("Brazil national football team", "Football", SportCategory.SOCCER, "FIFA International", "Brazil", "5× FIFA World Cup Record Champions"),
        FeaturedTeam("Los Angeles Lakers", "Basketball", SportCategory.BASKETBALL, "NBA", "USA", "17× NBA Championships • Showtime Legacy"),
        FeaturedTeam("Boston Celtics", "Basketball", SportCategory.BASKETBALL, "NBA", "USA", "18× NBA Championships • All-Time Leader"),
        FeaturedTeam("Kansas City Chiefs", "American Football", SportCategory.AMERICAN_FOOTBALL, "NFL", "USA", "Modern Super Bowl Dynasty • Arrowhead"),
        FeaturedTeam("New York Yankees", "Baseball", SportCategory.BASEBALL, "MLB", "USA", "27× World Series Champions • Bronx Bombers"),
        FeaturedTeam("Scuderia Ferrari", "Formula 1", SportCategory.MOTORSPORT, "Formula 1", "Italy", "16× F1 Constructors' World Champions"),
        FeaturedTeam("Montreal Canadiens", "Ice Hockey", SportCategory.HOCKEY, "NHL", "Canada", "24× Stanley Cup Champions • NHL Original Six"),
        FeaturedTeam("New Zealand national rugby union team", "Rugby", SportCategory.RUGBY, "World Rugby", "New Zealand", "All Blacks • 3× Rugby World Cup Champions")
    )
}
