package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class YouTubeChannelsResponse(
    val items: List<YouTubeChannelItem>? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelItem(
    val id: String = "",
    val snippet: YouTubeChannelSnippet? = null,
    val statistics: YouTubeChannelStats? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelSnippet(
    val title: String = "",
    val customUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeChannelStats(
    val viewCount: String? = null,
    val subscriberCount: String? = null,
    val videoCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchResponse(
    val items: List<YouTubeSearchItem>? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchItem(
    val snippet: YouTubeSearchSnippet? = null
)

@JsonClass(generateAdapter = true)
data class YouTubeSearchSnippet(
    val title: String = ""
)

interface YouTubeDataApiService {
    @GET("youtube/v3/channels")
    suspend fun getChannelById(
        @Query("part") part: String = "snippet,statistics",
        @Query("id") channelId: String,
        @Query("key") apiKey: String
    ): YouTubeChannelsResponse

    @GET("youtube/v3/channels")
    suspend fun getChannelByHandle(
        @Query("part") part: String = "snippet,statistics",
        @Query("forHandle") forHandle: String,
        @Query("key") apiKey: String
    ): YouTubeChannelsResponse

    @GET("youtube/v3/search")
    suspend fun getRecentVideos(
        @Query("part") part: String = "snippet",
        @Query("channelId") channelId: String,
        @Query("order") order: String = "date",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 5,
        @Query("key") apiKey: String
    ): YouTubeSearchResponse
}

class YouTubeApiClient {
    private val service: YouTubeDataApiService by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeDataApiService::class.java)
    }

    suspend fun fetchLiveChannelStats(
        apiKey: String,
        channelIdOrHandle: String
    ): Result<LiveYouTubeStats> = withContext(Dispatchers.IO) {
        try {
            val cleanKey = apiKey.trim()
            val cleanTarget = channelIdOrHandle.trim()
            if (cleanKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("YouTube Data API v3 key is required."))
            }
            if (cleanTarget.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your YouTube @handle or Channel ID (UC...)."))
            }

            val response = if (cleanTarget.startsWith("UC") && cleanTarget.length >= 20) {
                service.getChannelById(channelId = cleanTarget, apiKey = cleanKey)
            } else {
                val handle = if (cleanTarget.startsWith("@")) cleanTarget else "@$cleanTarget"
                service.getChannelByHandle(forHandle = handle, apiKey = cleanKey)
            }

            val item = response.items?.firstOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Channel not found for '$cleanTarget'. Check the @handle or Channel ID."))

            val recentTitles = try {
                service.getRecentVideos(channelId = item.id, apiKey = cleanKey)
                    .items
                    ?.mapNotNull { it.snippet?.title?.takeIf(String::isNotBlank) }
                    .orEmpty()
            } catch (_: Exception) {
                emptyList()
            }

            Result.success(
                LiveYouTubeStats(
                    channelId = item.id,
                    title = item.snippet?.title.orEmpty().ifBlank { cleanTarget },
                    customUrl = item.snippet?.customUrl.orEmpty().ifBlank { cleanTarget },
                    subscribers = item.statistics?.subscriberCount?.toLongOrNull() ?: 0L,
                    views = item.statistics?.viewCount?.toLongOrNull() ?: 0L,
                    videoCount = item.statistics?.videoCount?.toLongOrNull() ?: 0L,
                    recentVideoTitles = recentTitles
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
