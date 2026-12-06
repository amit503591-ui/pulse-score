package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class SportsDbTeamsResponse(
    val teams: List<SportsDbTeamDto>? = null
)

data class SportsDbTeamDto(
    @FlexibleString val idTeam: String? = null,
    @FlexibleString val strTeam: String? = null,
    @FlexibleString val strSport: String? = null,
    @FlexibleString val strLeague: String? = null,
    @FlexibleString val intFormedYear: String? = null,
    @FlexibleString val strStadium: String? = null,
    @FlexibleString val intStadiumCapacity: String? = null,
    @FlexibleString val strLocation: String? = null,
    @FlexibleString val strCountry: String? = null,
    @FlexibleString val strBadge: String? = null,
    @FlexibleString val strBanner: String? = null,
    @FlexibleString val strDescriptionEN: String? = null
)

data class SportsDbTeamEventsResponse(
    val results: List<SportsDbTeamEventDto>? = null,
    val events: List<SportsDbTeamEventDto>? = null
)

data class SportsDbTeamEventDto(
    @FlexibleString val idEvent: String? = null,
    @FlexibleString val strEvent: String? = null,
    @FlexibleString val strLeague: String? = null,
    @FlexibleString val strHomeTeam: String? = null,
    @FlexibleString val strAwayTeam: String? = null,
    @FlexibleString val intHomeScore: String? = null,
    @FlexibleString val intAwayScore: String? = null,
    @FlexibleString val dateEvent: String? = null
)

interface TeamApiService {
    @GET("searchteams.php")
    suspend fun searchTeams(@Query("t") teamName: String): SportsDbTeamsResponse

    @GET("eventslast.php")
    suspend fun getLastEvents(@Query("id") teamId: String): SportsDbTeamEventsResponse

    @GET("eventsnext.php")
    suspend fun getNextEvents(@Query("id") teamId: String): SportsDbTeamEventsResponse

    companion object {
        private const val BASE_URL = "https://www.thesportsdb.com/api/v1/json/3/"

        fun create(): TeamApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()

            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TeamApiService::class.java)
        }
    }
}
