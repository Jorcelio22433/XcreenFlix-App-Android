package com.xcreenflix.app.data

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class XcreenListResponse(
    @SerializedName("title") val title: String? = null,
    @SerializedName("page") val page: Int = 1,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 1,
    @SerializedName("has_more") val hasMore: Boolean = false,
    @SerializedName("total_items") val totalItems: Int = 0,
    @SerializedName("items") val items: List<XcreenItemDto> = emptyList()
)

data class XcreenItemDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("rating") val rating: Double = 0.0,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("backdrop") val backdrop: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("season_number") val seasonNumber: Int? = null,
    @SerializedName("episode_number") val episodeNumber: Int? = null,
    @SerializedName("still") val still: String? = null,
    @SerializedName("audios") val audios: List<String> = emptyList(),
    @SerializedName("content") val content: XcreenContentDto? = null
)

data class XcreenGenreDto(
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("name") val name: String? = null
)

data class XcreenSeasonDto(
    @SerializedName("number") val number: Int = 1,
    @SerializedName("name") val name: String? = null,
    @SerializedName("episode_count") val episodeCount: Int = 0
)

data class XcreenCastDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("character") val character: String? = null,
    @SerializedName("photo") val photo: String? = null
)

data class XcreenPersonDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("photo") val photo: String? = null
)

data class XcreenPersonResponse(
    @SerializedName("person") val person: XcreenPersonDto? = null,
    @SerializedName("items") val items: List<XcreenItemDto>? = null
)

data class XcreenDetailsItemDto(
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("year") val year: String? = null,
    @SerializedName("rating") val rating: Double = 0.0,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("backdrop") val backdrop: String? = null,
    @SerializedName("certification") val certification: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("tagline") val tagline: String? = null,
    @SerializedName("genres") val genres: List<XcreenGenreDto>? = null,
    @SerializedName("seasons") val seasons: List<XcreenSeasonDto>? = null,
    @SerializedName("tmdb") val tmdbId: String? = null,
    @SerializedName("seasons_count") val seasonsCount: Int = 0,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int = 0,
    @SerializedName("runtime") val runtime: Int = 0,
    @SerializedName("audios") val audios: List<String>? = null,
    @SerializedName("directors") val directors: List<String>? = null,
    @SerializedName("castMembers") val castMembers: List<XcreenCastDto>? = null
)

data class XcreenDetailsResponse(
    @SerializedName("type") val type: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("item") val item: XcreenDetailsItemDto? = null,
    @SerializedName("season") val season: Int? = null,
    @SerializedName("episodes") val episodes: List<XcreenItemDto>? = null
)

data class XcreenContentDto(
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("poster") val poster: String? = null
)

fun XcreenItemDto.toMediaItem(fallbackKind: MediaKind): MediaItem? {
    val episode = content
    val kindValue = episode?.kind ?: kind
    val mediaKind = when (kindValue?.lowercase()) {
        "movie" -> MediaKind.MOVIE
        "series" -> MediaKind.SERIES
        "anime" -> MediaKind.ANIME
        "novela" -> MediaKind.NOVELA
        "dorama" -> MediaKind.DORAMA
        "tokusatsu", "tokusatsus" -> MediaKind.TOKUSATSU
        else -> fallbackKind
    }

    val displayTitle = episode?.title?.takeIf { it.isNotBlank() }
        ?: title?.takeIf { it.isNotBlank() }
        ?: name?.takeIf { it.isNotBlank() }
        ?: return null

    val mediaId = id?.toIntOrNull()
        ?: (episode?.slug ?: slug)?.toIntOrNull()
        ?: displayTitle.hashCode()

    return MediaItem(
        id = mediaId,
        title = displayTitle,
        overview = overview.orEmpty(),
        posterPath = episode?.poster ?: poster ?: still,
        backdropPath = backdrop ?: still ?: episode?.poster,
        kind = mediaKind,
        rating = rating,
        year = if (episode != null) code else year?.toString(),
        originalLanguage = null,
        episodeCode = if (episode != null) code else null,
        episodeLabel = if (episode != null) {
            if (seasonNumber != null && episodeNumber != null) {
                "EP ${seasonNumber}x${episodeNumber}"
            } else {
                code?.takeIf { it.isNotBlank() }?.let { "EP $it" }
            }
        } else null,
        episodeStillPath = if (episode != null) still ?: episode.poster ?: poster else null,
        slug = episode?.slug?.takeIf { it.isNotBlank() } ?: slug?.takeIf { it.isNotBlank() },
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        audios = audios
    )
}

interface XcreenApi {
    @GET("api/list")
    suspend fun list(
        @Query("list") list: String,
        @Query("page") page: Int = 1
    ): XcreenListResponse

    @GET("api/list")
    suspend fun listFiltered(
        @Query("kind") kind: String? = null,
        @Query("genre") genre: String? = null,
        @Query("page") page: Int = 1
    ): XcreenListResponse

    @GET("api/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("page") page: Int = 1
    ): XcreenListResponse

    @GET("api/person")
    suspend fun person(
        @Query("slug") slug: String,
        @Query("tmdb") tmdb: String? = null
    ): XcreenPersonResponse

    @GET("api/details")
    suspend fun details(
        @Query("slug") slug: String,
        @Query("kind") kind: String? = null,
        @Query("season") season: Int? = null,
        @Query("light") light: Int? = null,
        @Query("noaudios") noaudios: Int? = null
    ): XcreenDetailsResponse
}

internal object XcreenClient {
    val api: XcreenApi by lazy {
        val client = okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://xcreen-flix-api.vercel.app/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(XcreenApi::class.java)
    }
}
