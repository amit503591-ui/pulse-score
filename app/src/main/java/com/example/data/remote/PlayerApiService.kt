package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// TheSportsDB Free Public REST API DTOs
data class SportsDbPlayerSearchResponse(
    val player: List<SportsDbPlayerDto>? = null
)

data class SportsDbPlayerDto(
    @FlexibleString val idPlayer: String? = null,
    val strPlayer: String? = null,
    val strNationality: String? = null,
    val strTeam: String? = null,
    val strSport: String? = null,
    val dateBorn: String? = null,
    val strBirthLocation: String? = null,
    val strHeight: String? = null,
    val strWeight: String? = null,
    val strPosition: String? = null,
    @FlexibleString val strNumber: String? = null,
    val strThumb: String? = null,
    val strCutout: String? = null,
    val strDescriptionEN: String? = null
)

data class SportsDbHonoursResponse(
    val honours: List<SportsDbHonourDto>? = null
)

data class SportsDbHonourDto(
    val strHonour: String? = null,
    @FlexibleString val strSeason: String? = null,
    val strTeam: String? = null
)

data class SportsDbFormerTeamsResponse(
    val formertems: List<SportsDbFormerTeamDto>? = null,
    val formerteams: List<SportsDbFormerTeamDto>? = null
)

data class SportsDbFormerTeamDto(
    val strFormerTeam: String? = null,
    @FlexibleString val strJoined: String? = null,
    @FlexibleString val strDeparted: String? = null,
    val strMoveType: String? = null,
    val strBadge: String? = null
)

data class SportsDbMilestonesResponse(
    val milestones: List<SportsDbMilestoneDto>? = null
)

data class SportsDbMilestoneDto(
    val strMilestone: String? = null,
    val dateMilestone: String? = null
)

// Wikipedia Public REST API DTOs
data class WikiSummaryResponse(
    val title: String? = null,
    val description: String? = null,
    val extract: String? = null,
    val thumbnail: WikiImageDto? = null,
    val originalimage: WikiImageDto? = null,
    val content_urls: WikiContentUrlsDto? = null
)

data class WikiImageDto(
    val source: String? = null
)

data class WikiContentUrlsDto(
    val mobile: WikiUrlPageDto? = null,
    val desktop: WikiUrlPageDto? = null
)

data class WikiUrlPageDto(
    val page: String? = null
)

data class WikiSearchApiResponse(
    val query: WikiSearchQueryDto? = null
)

data class WikiSearchQueryDto(
    val search: List<WikiSearchHitDto>? = null,
    val pages: Map<String, WikiPageExtractDto>? = null
)

data class WikiSearchHitDto(
    val title: String? = null,
    val snippet: String? = null
)

data class WikiPageExtractDto(
    val title: String? = null,
    val extract: String? = null,
    val thumbnail: WikiImageDto? = null
)

interface TheSportsDbApiService {
    @GET("api/v1/json/3/searchplayers.php")
    suspend fun searchPlayers(@Query("p") playerName: String): SportsDbPlayerSearchResponse

    @GET("api/v1/json/3/lookuphonours.php")
    suspend fun lookupHonours(@Query("id") playerId: String): SportsDbHonoursResponse

    @GET("api/v1/json/3/lookupformerteams.php")
    suspend fun lookupFormerTeams(@Query("id") playerId: String): SportsDbFormerTeamsResponse

    @GET("api/v1/json/3/lookupmilestones.php")
    suspend fun lookupMilestones(@Query("id") playerId: String): SportsDbMilestonesResponse

    companion object {
        fun create(): TheSportsDbApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.thesportsdb.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TheSportsDbApiService::class.java)
        }
    }
}

interface WikipediaApiService {
    @GET("api/rest_v1/page/summary/{title}")
    suspend fun getPageSummary(@Path("title") title: String): WikiSummaryResponse

    @GET("w/api.php")
    suspend fun searchArticles(
        @Query("action") action: String = "query",
        @Query("list") list: String = "search",
        @Query("srsearch") query: String,
        @Query("srlimit") limit: Int = 5,
        @Query("format") format: String = "json"
    ): WikiSearchApiResponse

    @GET("w/api.php")
    suspend fun getFullExtract(
        @Query("action") action: String = "query",
        @Query("prop") prop: String = "extracts|pageimages",
        @Query("explaintext") explainText: Boolean = true,
        @Query("exchars") maxChars: Int = 4800,
        @Query("pithumbsize") thumbSize: Int = 600,
        @Query("titles") titles: String,
        @Query("redirects") redirects: Int = 1,
        @Query("format") format: String = "json"
    ): WikiSearchApiResponse

    companion object {
        fun create(): WikipediaApiService {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("User-Agent", "PulseScoreAndroid/1.0 (https://github.com)")
                        .build()
                    chain.proceed(req)
                }
                .build()
            return Retrofit.Builder()
                .baseUrl("https://en.wikipedia.org/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WikipediaApiService::class.java)
        }
    }
}
