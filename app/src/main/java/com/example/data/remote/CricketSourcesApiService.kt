package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class SportsDbDayEventsResponse(
    val events: List<SportsDbCricketEventDto>? = null
)

data class SportsDbCricketEventDto(
    @FlexibleString val idEvent: String? = null,
    @FlexibleString val strEvent: String? = null,
    @FlexibleString val strLeague: String? = null,
    @FlexibleString val strSport: String? = null,
    @FlexibleString val strHomeTeam: String? = null,
    @FlexibleString val strAwayTeam: String? = null,
    @FlexibleString val intHomeScore: String? = null,
    @FlexibleString val intAwayScore: String? = null,
    @FlexibleString val strStatus: String? = null,
    @FlexibleString val strTimestamp: String? = null,
    @FlexibleString val dateEvent: String? = null,
    @FlexibleString val strTime: String? = null,
    @FlexibleString val strVenue: String? = null,
    @FlexibleString val strCountry: String? = null,
    @FlexibleString val strHomeTeamBadge: String? = null,
    @FlexibleString val strAwayTeamBadge: String? = null,
    @FlexibleString val strResult: String? = null
)

data class SportsDbLeagueLookupResponse(
    val leagues: List<SportsDbLeagueDetailDto>? = null
)

data class SportsDbLeagueDetailDto(
    @FlexibleString val idLeague: String? = null,
    @FlexibleString val strLeague: String? = null,
    @FlexibleString val strSport: String? = null,
    @FlexibleString val intFormedYear: String? = null,
    @FlexibleString val strCountry: String? = null,
    @FlexibleString val strDescriptionEN: String? = null,
    @FlexibleString val strTrophy: String? = null,
    @FlexibleString val strBadge: String? = null
)

/**
 * Additional keyless HTTPS Cricket event & tournament metadata source backed by TheSportsDB.
 */
interface CricketSourcesApiService {
    @GET("eventsday.php")
    suspend fun getCricketEventsByDay(
        @Query("d") dateIso: String,
        @Query("s") sport: String = "Cricket"
    ): SportsDbDayEventsResponse

    @GET("eventsnextleague.php")
    suspend fun getNextLeagueEvents(
        @Query("id") leagueId: String
    ): SportsDbDayEventsResponse

    @GET("lookupleague.php")
    suspend fun lookupLeague(
        @Query("id") leagueId: String
    ): SportsDbLeagueLookupResponse

    companion object {
        private const val BASE_URL = "https://www.thesportsdb.com/api/v1/json/3/"

        fun create(): CricketSourcesApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CricketSourcesApiService::class.java)
        }
    }
}
