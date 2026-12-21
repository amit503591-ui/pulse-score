package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

data class RadioBrowserStationDto(
    @FlexibleString val stationuuid: String? = null,
    @FlexibleString val name: String? = null,
    @FlexibleString val url: String? = null,
    @FlexibleString val url_resolved: String? = null,
    @FlexibleString val favicon: String? = null,
    @FlexibleString val tags: String? = null,
    @FlexibleString val country: String? = null,
    @FlexibleString val countrycode: String? = null,
    @FlexibleString val language: String? = null,
    @FlexibleString val codec: String? = null,
    val bitrate: Int? = null,
    val votes: Int? = null,
    val hls: Int? = null
)

/**
 * Keyless HTTPS client for the community Radio Browser API to fetch real live sports radio streams.
 * Supports multiple public mirror hosts (`de1`, `at1`, `nl1`, `all`) for high availability.
 */
interface RadioBrowserApiService {
    @GET
    suspend fun searchStations(
        @Url fullUrl: String,
        @Query("tag") tag: String = "sports",
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 35
    ): List<RadioBrowserStationDto>

    @GET
    suspend fun searchStationsByCountry(
        @Url fullUrl: String,
        @Query("countrycode") countryCode: String,
        @Query("tag") tag: String? = null,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 35
    ): List<RadioBrowserStationDto>

    @GET
    suspend fun searchStationsByLanguage(
        @Url fullUrl: String,
        @Query("language") language: String,
        @Query("tag") tag: String? = null,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 30
    ): List<RadioBrowserStationDto>

    @GET
    suspend fun searchStationsByName(
        @Url fullUrl: String,
        @Query("name") name: String,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 30
    ): List<RadioBrowserStationDto>

    companion object {
        val MIRROR_ENDPOINTS = listOf(
            "https://de1.api.radio-browser.info/json/stations/search",
            "https://at1.api.radio-browser.info/json/stations/search",
            "https://nl1.api.radio-browser.info/json/stations/search",
            "https://all.api.radio-browser.info/json/stations/search"
        )

        fun create(): RadioBrowserApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("User-Agent", "PulseScoreAndroid/1.0")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(req)
                }
                .build()
            return Retrofit.Builder()
                .baseUrl("https://de1.api.radio-browser.info/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(RadioBrowserApiService::class.java)
        }
    }
}
