package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.FeaturedAthletesCatalog
import com.example.data.model.FeaturedTeamsCatalog
import com.example.data.model.MajorEventsCatalog
import com.example.data.model.MatchPlayItem
import com.example.data.model.SportCategory
import com.example.data.model.SportsLeague
import com.example.data.model.TeamMatchOutcome
import com.example.data.model.TeamRecentMatch
import com.example.data.repository.AppUpdateRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.TeamRepository
import com.example.data.repository.WeatherRepository
import com.example.ui.components.LivePlayAction
import com.example.ui.components.classifyPlayAction
import com.example.ui.components.parseTeamAccentColor
import com.example.ui.theme.PulseWidthClass
import com.example.ui.theme.gridColumnsFor
import com.example.ui.theme.widthClassFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
