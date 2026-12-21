package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface EspnApiService {

    @GET("apis/site/v2/sports/{sport}/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("dates") dates: String? = null,
        @Query("limit") limit: Int = 50
    ): EspnScoreboardResponse

    @GET("apis/site/v2/sports/{sport}/{league}/news")
    suspend fun getNews(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("limit") limit: Int = 25
    ): EspnNewsResponse

    @GET("apis/site/v2/sports/{sport}/news")
    suspend fun getSportNews(
        @Path("sport") sport: String,
        @Query("limit") limit: Int = 25
    ): EspnNewsResponse

    @GET("apis/site/v2/sports/cricket/news")
    suspend fun getGlobalCricketNews(
        @Query("region") region: String = "in",
        @Query("lang") lang: String = "en",
        @Query("limit") limit: Int = 25
    ): EspnNewsResponse

    @GET("https://site.web.api.espn.com/apis/site/v2/sports/cricket/news")
    suspend fun getWebCricketNews(
        @Query("region") region: String = "in",
        @Query("lang") lang: String = "en",
        @Query("contentorigin") contentOrigin: String = "espn",
        @Query("limit") limit: Int = 25
    ): EspnNewsResponse

    @GET("apis/site/v2/sports/{sport}/{league}/summary")
    suspend fun getMatchSummary(
        @Path("sport") sport: String,
        @Path("league") league: String,
        @Query("event") eventId: String
    ): EspnSummaryResponse

    @GET("apis/site/v2/sports/cricket/scorepanel")
    suspend fun getCricketScorepanel(): EspnScorepanelResponse

    @GET("https://site.web.api.espn.com/apis/v2/scoreboard/header")
    suspend fun getCricketWebHeaderRaw(
        @Query("sport") sport: String = "cricket",
        @Query("region") region: String = "in",
        @Query("lang") lang: String = "en",
        @Query("contentorigin") contentOrigin: String = "espn",
        @Query("dates") dates: String? = null
    ): ResponseBody

    @GET("https://site.web.api.espn.com/apis/v2/scoreboard/header")
    suspend fun getSportWebHeader(
        @Query("sport") sport: String,
        @Query("league") league: String? = null,
        @Query("lang") lang: String = "en",
        @Query("dates") dates: String? = null
    ): ResponseBody

    @GET("apis/personalized/v2/scoreboard/header")
    suspend fun getCricketPersonalizedHeaderRaw(
        @Query("sport") sport: String = "cricket",
        @Query("region") region: String = "in",
        @Query("lang") lang: String = "en",
        @Query("dates") dates: String? = null
    ): ResponseBody

    @GET("apis/site/v2/sports/cricket/scorepanel")
    suspend fun getCricketScorepanelRaw(
        @Query("lang") lang: String = "en",
        @Query("region") region: String = "in"
    ): ResponseBody

    @GET("https://site.web.api.espn.com/apis/site/v2/sports/cricket/scorepanel")
    suspend fun getCricketWebScorepanelRaw(
        @Query("contentorigin") contentOrigin: String = "espn",
        @Query("lang") lang: String = "en",
        @Query("region") region: String = "in"
    ): ResponseBody

    @GET("https://site.web.api.espn.com/apis/site/v2/sports/cricket/{seriesId}/summary")
    suspend fun getCricketWebSummaryRaw(
        @Path("seriesId") seriesId: String,
        @Query("event") eventId: String,
        @Query("contentorigin") contentOrigin: String = "espn",
        @Query("lang") lang: String = "en",
        @Query("region") region: String = "in"
    ): ResponseBody

    @GET("apis/site/v2/sports/cricket/{seriesId}/summary")
    suspend fun getCricketSiteSummaryRaw(
        @Path("seriesId") seriesId: String,
        @Query("event") eventId: String,
        @Query("lang") lang: String = "en",
        @Query("region") region: String = "in"
    ): ResponseBody

    companion object {
        const val BASE_URL = "https://site.api.espn.com/"

        fun create(): EspnApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()

            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }

            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .header("User-Agent", "PulseScoreAndroid/1.0")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(EspnApiService::class.java)
        }
    }
}
