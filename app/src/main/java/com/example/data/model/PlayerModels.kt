package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class ImportantFact(
    val label: String,
    val value: String,
    val detail: String = ""
)

@Immutable
data class FeaturedAthlete(
    val name: String,
    val sport: String,
    val category: SportCategory,
    val country: String,
    val tagline: String
)

@Immutable
data class PlayerSearchItem(
    val id: String,
    val name: String,
    val sport: String,
    val team: String,
    val nationality: String,
    val position: String,
    val thumbUrl: String?
)

@Immutable
data class PlayerHonour(
    val title: String,
    val season: String,
    val team: String
)

@Immutable
data class PlayerTeamHistory(
    val teamName: String,
    val joined: String,
    val departed: String,
    val moveType: String,
    val badgeUrl: String?
)

@Immutable
data class PlayerMilestone(
    val title: String,
    val date: String
)

@Immutable
data class PlayerProfile(
    val name: String,
    val sport: String,
    val currentTeam: String,
    val nationality: String,
    val position: String,
    val jerseyNumber: String?,
    val birthDate: String?,
    val birthPlace: String?,
    val height: String?,
    val weight: String?,
    val portraitUrl: String?,
    val subtitle: String,
    val lifeStory: String,
    val earlyLifeAndCareer: List<String>,
    val importantFacts: List<ImportantFact>,
    val honours: List<PlayerHonour>,
    val teamHistory: List<PlayerTeamHistory>,
    val milestones: List<PlayerMilestone>,
    val wikiUrl: String?
)

object FeaturedAthletesCatalog {
    val legends: List<FeaturedAthlete> = listOf(
        FeaturedAthlete("Virat Kohli", "Cricket", SportCategory.CRICKET, "India", "Modern Batting Icon • IPL & World Cup Winner"),
        FeaturedAthlete("MS Dhoni", "Cricket", SportCategory.CRICKET, "India", "Captain Cool • 3 ICC Trophies & 5 IPL Titles"),
        FeaturedAthlete("Sachin Tendulkar", "Cricket", SportCategory.CRICKET, "India", "100 International Centuries • Cricket Legend"),
        FeaturedAthlete("Rohit Sharma", "Cricket", SportCategory.CRICKET, "India", "Hitman • 5 IPL Titles & T20 World Cup Captain"),
        FeaturedAthlete("Lionel Messi", "Football", SportCategory.SOCCER, "Argentina", "8× Ballon d'Or • FIFA World Cup Champion"),
        FeaturedAthlete("Cristiano Ronaldo", "Football", SportCategory.SOCCER, "Portugal", "All-Time Top Scorer • 5× UCL Champion"),
        FeaturedAthlete("Kylian Mbappé", "Football", SportCategory.SOCCER, "France", "World Cup Winner & Golden Boot Striker"),
        FeaturedAthlete("LeBron James", "Basketball", SportCategory.BASKETBALL, "USA", "NBA All-Time Scoring Leader • 4× Champion"),
        FeaturedAthlete("Stephen Curry", "Basketball", SportCategory.BASKETBALL, "USA", "Greatest Shooter • 4× NBA Champion"),
        FeaturedAthlete("Michael Jordan", "Basketball", SportCategory.BASKETBALL, "USA", "6× NBA Finals MVP • Basketball Icon"),
        FeaturedAthlete("Tom Brady", "American Football", SportCategory.AMERICAN_FOOTBALL, "USA", "7× Super Bowl Champion Quarterback"),
        FeaturedAthlete("Patrick Mahomes", "American Football", SportCategory.AMERICAN_FOOTBALL, "USA", "3× Super Bowl MVP • NFL Superstar"),
        FeaturedAthlete("Shohei Ohtani", "Baseball", SportCategory.BASEBALL, "Japan", "Two-Way MLB MVP & 50-50 History Maker"),
        FeaturedAthlete("Novak Djokovic", "Tennis", SportCategory.TENNIS, "Serbia", "24× Grand Slam Singles Champion"),
        FeaturedAthlete("Roger Federer", "Tennis", SportCategory.TENNIS, "Switzerland", "20× Grand Slam Legend • 8× Wimbledon"),
        FeaturedAthlete("Lewis Hamilton", "Formula 1", SportCategory.MOTORSPORT, "United Kingdom", "7× F1 World Champion • 100+ GP Wins"),
        FeaturedAthlete("Max Verstappen", "Formula 1", SportCategory.MOTORSPORT, "Netherlands", "Multi-Time F1 World Champion"),
        FeaturedAthlete("Tiger Woods", "Golf", SportCategory.GOLF, "USA", "15× Major Golf Champion"),
        FeaturedAthlete("Jon Jones", "UFC / MMA", SportCategory.COMBAT, "USA", "Two-Division UFC World Champion"),
        FeaturedAthlete("Wayne Gretzky", "Ice Hockey", SportCategory.HOCKEY, "Canada", "The Great One • NHL All-Time Points Leader")
    )
}
