package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class GitHubReleaseDto(
    @FlexibleString val tag_name: String? = null,
    @FlexibleString val name: String? = null,
    @FlexibleString val body: String? = null,
    @FlexibleString val html_url: String? = null,
    @FlexibleString val published_at: String? = null,
    val draft: Boolean? = null,
    val prerelease: Boolean? = null,
    val assets: List<GitHubAssetDto>? = null
)

data class GitHubAssetDto(
    @FlexibleString val name: String? = null,
    @FlexibleString val browser_download_url: String? = null,
    val size: Long? = null,
    @FlexibleString val content_type: String? = null
)

interface GitHubReleaseApiService {
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GitHubReleaseDto

    @GET("repos/{owner}/{repo}/releases")
    suspend fun getReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 5
    ): List<GitHubReleaseDto>

    companion object {
        private const val BASE_URL = "https://api.github.com/"

        fun create(): GitHubReleaseApiService {
            val moshi = Moshi.Builder()
                .add(FlexibleStringAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()

            val headersInterceptor = Interceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "PulseScore-Android-App")
                    .build()
                chain.proceed(req)
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(headersInterceptor)
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GitHubReleaseApiService::class.java)
        }
    }
}
