package com.example.data.remote

import com.squareup.moshi.FromJson
import com.squareup.moshi.JsonQualifier
import com.squareup.moshi.JsonReader
import com.squareup.moshi.ToJson

@Retention(AnnotationRetention.RUNTIME)
@JsonQualifier
annotation class FlexibleString

class FlexibleStringAdapter {
    @FromJson
    @FlexibleString
    fun fromJson(reader: JsonReader): String? {
        return when (reader.peek()) {
            JsonReader.Token.NULL -> {
                reader.nextNull<Unit>()
                null
            }
            JsonReader.Token.STRING -> reader.nextString()
            JsonReader.Token.NUMBER -> reader.nextString()
            JsonReader.Token.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                null
            }
        }
    }

    @ToJson
    fun toJson(@FlexibleString value: String?): String? = value
}

data class EspnScoreboardResponse(
    val events: List<EspnEventDto>? = null
)

data class EspnScorepanelResponse(
    val scores: List<EspnScorepanelGroupDto>? = null
)

data class EspnScorepanelGroupDto(
    val leagues: List<EspnScorepanelLeagueDto>? = null,
    val events: List<EspnEventDto>? = null
)

data class EspnScorepanelLeagueDto(
    @FlexibleString val id: String? = null,
    val name: String? = null,
    val abbreviation: String? = null
)

data class EspnEventDto(
    @FlexibleString val id: String? = null,
    val date: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val competitions: List<EspnCompetitionDto>? = null,
    val groupings: List<EspnGroupingDto>? = null,
    val links: List<EspnLinkDto>? = null
)

data class EspnLinkDto(
    val href: String? = null,
    val text: String? = null,
    val shortText: String? = null,
    val rel: List<String>? = null
)

data class EspnGroupingDto(
    val competitions: List<EspnCompetitionDto>? = null
)

data class EspnCompetitionDto(
    @FlexibleString val id: String? = null,
    val date: String? = null,
    val attendance: Int? = null,
    val venue: EspnVenueDto? = null,
    val competitors: List<EspnCompetitorDto>? = null,
    val status: EspnStatusDto? = null,
    val broadcasts: List<EspnBroadcastDto>? = null,
    val geoBroadcasts: List<EspnGeoBroadcastDto>? = null,
    val headlines: List<EspnEventHeadlineDto>? = null,
    val links: List<EspnLinkDto>? = null
)

data class EspnVenueDto(
    val fullName: String? = null,
    val address: EspnAddressDto? = null
)

data class EspnAddressDto(
    val city: String? = null,
    val state: String? = null,
    val country: String? = null
)

data class EspnCompetitorDto(
    @FlexibleString val id: String? = null,
    val homeAway: String? = null,
    val winner: Boolean? = null,
    val order: Int? = null,
    @FlexibleString val score: String? = null,
    val team: EspnTeamDto? = null,
    val athlete: EspnCompetitorAthleteDto? = null,
    val records: List<EspnRecordDto>? = null,
    val linescores: List<EspnLineScoreDto>? = null
)

data class EspnCompetitorAthleteDto(
    val displayName: String? = null,
    val fullName: String? = null,
    val shortName: String? = null,
    val flag: EspnLogoDto? = null,
    val headshot: EspnLogoDto? = null
)

data class EspnTeamDto(
    @FlexibleString val id: String? = null,
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val abbreviation: String? = null,
    val color: String? = null,
    val logo: String? = null,
    val logos: List<EspnLogoDto>? = null
)

data class EspnLogoDto(
    val href: String? = null
)

data class EspnRecordDto(
    val name: String? = null,
    val type: String? = null,
    val summary: String? = null
)

data class EspnLineScoreDto(
    val value: Double? = null,
    @FlexibleString val displayValue: String? = null
)

data class EspnStatusDto(
    val displayClock: String? = null,
    val period: Int? = null,
    val type: EspnStatusTypeDto? = null
)

data class EspnStatusTypeDto(
    val state: String? = null,
    val completed: Boolean? = null,
    val description: String? = null,
    val detail: String? = null,
    val shortDetail: String? = null
)

data class EspnBroadcastDto(
    val names: List<String>? = null
)

data class EspnGeoBroadcastDto(
    val media: EspnMediaDto? = null
)

data class EspnMediaDto(
    val shortName: String? = null
)

data class EspnEventHeadlineDto(
    val shortLinkText: String? = null,
    val description: String? = null
)

// News Endpoint DTOs
data class EspnNewsResponse(
    val header: String? = null,
    val articles: List<EspnArticleDto>? = null
)

data class EspnArticleDto(
    @FlexibleString val id: String? = null,
    @FlexibleString val dataSourceIdentifier: String? = null,
    val headline: String? = null,
    val description: String? = null,
    val published: String? = null,
    val lastModified: String? = null,
    val byline: String? = null,
    val images: List<EspnArticleImageDto>? = null,
    val links: EspnArticleLinksDto? = null,
    val categories: List<EspnArticleCategoryDto>? = null
)

data class EspnArticleImageDto(
    val url: String? = null,
    val caption: String? = null
)

data class EspnArticleLinksDto(
    val web: EspnWebLinkDto? = null
)

data class EspnWebLinkDto(
    val href: String? = null
)

data class EspnArticleCategoryDto(
    val description: String? = null,
    val type: String? = null
)

// Match Summary Endpoint DTOs
data class EspnSummaryResponse(
    val boxscore: EspnBoxscoreDto? = null,
    val gameInfo: EspnGameInfoDto? = null,
    val header: EspnSummaryHeaderDto? = null,
    val scoringPlays: List<EspnPlayDto>? = null,
    val plays: List<EspnPlayDto>? = null,
    val keyEvents: List<EspnKeyEventDto>? = null,
    val leaders: List<EspnTeamLeadersGroupDto>? = null,
    val rosters: List<EspnRosterTeamDto>? = null
)

data class EspnSummaryHeaderDto(
    @FlexibleString val id: String? = null,
    val competitions: List<EspnCompetitionDto>? = null
)

data class EspnGameInfoDto(
    val venue: EspnVenueDto? = null,
    val attendance: Int? = null,
    val weather: EspnWeatherDto? = null
)

data class EspnWeatherDto(
    val displayValue: String? = null,
    val temperature: Double? = null
)

data class EspnBoxscoreDto(
    val teams: List<EspnBoxscoreTeamDto>? = null,
    val players: List<EspnBoxscorePlayerGroupDto>? = null
)

data class EspnBoxscoreTeamDto(
    val team: EspnTeamDto? = null,
    val homeAway: String? = null,
    val statistics: List<EspnTeamStatDto>? = null
)

data class EspnTeamStatDto(
    val name: String? = null,
    val displayValue: String? = null,
    val label: String? = null
)

data class EspnBoxscorePlayerGroupDto(
    val team: EspnTeamDto? = null,
    val statistics: List<EspnBoxscoreStatCategoryDto>? = null
)

data class EspnBoxscoreStatCategoryDto(
    val name: String? = null,
    val text: String? = null,
    val labels: List<String>? = null,
    val names: List<String>? = null,
    val athletes: List<EspnBoxscoreAthleteRowDto>? = null
)

data class EspnBoxscoreAthleteRowDto(
    val athlete: EspnAthleteDto? = null,
    val starter: Boolean? = null,
    val didNotPlay: Boolean? = null,
    val stats: List<String>? = null
)

data class EspnRosterTeamDto(
    val homeAway: String? = null,
    val team: EspnTeamDto? = null,
    val roster: List<EspnRosterPlayerDto>? = null
)

data class EspnRosterPlayerDto(
    val starter: Boolean? = null,
    @FlexibleString val jersey: String? = null,
    val athlete: EspnAthleteDto? = null,
    val position: EspnPositionDto? = null,
    val stats: List<EspnTeamStatDto>? = null
)

data class EspnPlayDto(
    @FlexibleString val id: String? = null,
    val text: String? = null,
    val shortText: String? = null,
    val clock: EspnClockDto? = null,
    val period: EspnPeriodDto? = null,
    @FlexibleString val homeScore: String? = null,
    @FlexibleString val awayScore: String? = null,
    val scoringPlay: Boolean? = null
)

data class EspnKeyEventDto(
    @FlexibleString val id: String? = null,
    val text: String? = null,
    val shortText: String? = null,
    val clock: EspnClockDto? = null,
    val period: EspnPeriodDto? = null,
    val scoringPlay: Boolean? = null
)

data class EspnClockDto(
    val displayValue: String? = null
)

data class EspnPeriodDto(
    val number: Int? = null,
    val displayValue: String? = null
)

data class EspnTeamLeadersGroupDto(
    val team: EspnTeamDto? = null,
    val leaders: List<EspnLeaderCategoryDto>? = null
)

data class EspnLeaderCategoryDto(
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val leaders: List<EspnLeaderEntryDto>? = null
)

data class EspnLeaderEntryDto(
    val displayValue: String? = null,
    val athlete: EspnAthleteDto? = null
)

data class EspnAthleteDto(
    val displayName: String? = null,
    val shortName: String? = null,
    val headshot: EspnLogoDto? = null,
    val position: EspnPositionDto? = null
)

data class EspnPositionDto(
    val abbreviation: String? = null
)
