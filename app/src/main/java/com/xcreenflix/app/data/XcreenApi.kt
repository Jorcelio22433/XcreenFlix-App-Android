package com.xcreenflix.app.data

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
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
    @SerializedName("audios_checked") val audiosChecked: Boolean? = null,
    @SerializedName("available_at") val availableAt: String? = null,
    @SerializedName("content") val content: XcreenContentDto? = null
)

data class XcreenGenreDto(
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("name") val name: String? = null
)

data class XcreenGenreCardDto(
    @SerializedName("href") val href: String? = null,
    @SerializedName("backdrop") val backdrop: String? = null
)

data class XcreenGenresResponse(
    @SerializedName("type") val type: String? = null,
    @SerializedName("genres") val genres: List<XcreenGenreDto>? = null,
    @SerializedName("cards") val cards: List<XcreenGenreCardDto>? = null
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


data class XcreenSourceDto(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("external") val external: String? = null,
    @SerializedName("play") val play: String? = null,
    @SerializedName("embed") val embed: String? = null,
    @SerializedName("server") val server: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("quality") val quality: String? = null,
    @SerializedName("audio") val audio: String? = null,
    @SerializedName("audio_label") val audioLabel: String? = null,
    @SerializedName("language") val language: String? = null,
    @SerializedName("format") val format: String? = null,
    @SerializedName("type") val type: String? = null
) {
    fun toPlaySource(): PlaySource? {
        fun isHttp(value: String?): Boolean {
            return value != null && (value.startsWith("http://") || value.startsWith("https://"))
        }
        val link = listOf(url, play, embed).firstOrNull { isHttp(it) } ?: return null
        val direct = listOf(external, play, url).firstOrNull { isHttp(it) }
        return PlaySource(
            url = link,
            server = server?.takeIf { it.isNotBlank() },
            quality = quality?.takeIf { it.isNotBlank() },
            audio = audio?.takeIf { it.isNotBlank() },
            audioLabel = (audioLabel ?: language)?.takeIf { it.isNotBlank() },
            format = (format ?: type)?.takeIf { it.isNotBlank() },
            externalUrl = direct
        )
    }
}

data class XcreenSourcesResponse(
    @SerializedName("title") val title: String? = null,
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("sources") val sources: List<XcreenSourceDto> = emptyList(),
    @SerializedName("error") val error: String? = null,
    @SerializedName("message") val message: String? = null
)

data class PlaySource(
    val url: String,
    val server: String? = null,
    val quality: String? = null,
    val audio: String? = null,
    val audioLabel: String? = null,
    val format: String? = null,
    val externalUrl: String? = null,
    val serverIndex: Int = 0
)

data class PedidoHistoryDto(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String
)

data class PedidoRequestDto(
    @SerializedName("message") val message: String,
    @SerializedName("history") val history: List<PedidoHistoryDto> = emptyList(),
    @SerializedName("limit") val limit: Int = 6,
    @SerializedName("offset") val offset: Int = 0,
    @SerializedName("skip_reply") val skipReply: Boolean = false
)

data class PedidoItemDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("tmdb_id") val tmdbId: String? = null,
    @SerializedName("media_type") val mediaType: String? = null,
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("rating") val rating: Double = 0.0,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("backdrop") val backdrop: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("audios") val audios: List<String> = emptyList()
) {
    fun toMediaItem(): MediaItem? {
        val displayTitle = title?.takeIf { it.isNotBlank() } ?: return null
        val type = (kind ?: mediaType).orEmpty().lowercase()
        val mediaKind = if (type == "movie" || type == "filme") MediaKind.MOVIE else MediaKind.SERIES
        return MediaItem(
            id = id?.toIntOrNull() ?: displayTitle.hashCode(),
            title = displayTitle,
            overview = overview.orEmpty(),
            posterPath = poster?.takeIf { it.isNotBlank() },
            backdropPath = backdrop?.takeIf { it.isNotBlank() } ?: poster?.takeIf { it.isNotBlank() },
            kind = mediaKind,
            rating = rating,
            year = year?.toString(),
            originalLanguage = null,
            slug = slug?.takeIf { it.isNotBlank() },
            audios = audios,
            tmdbId = tmdbId?.takeIf { it.isNotBlank() } ?: id?.takeIf { it.isNotBlank() }
        )
    }
}

data class PedidoPersonDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("tmdb_id") val tmdbId: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("photo") val photo: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("character") val character: String? = null
) {
    fun toCastMember(): CastMember? {
        val displayName = name?.takeIf { it.isNotBlank() } ?: return null
        return CastMember(
            id = (tmdbId ?: id)?.takeIf { it.isNotBlank() },
            slug = slug?.takeIf { it.isNotBlank() },
            name = displayName,
            character = (role ?: character)?.takeIf { it.isNotBlank() },
            profilePath = photo?.takeIf { it.isNotBlank() }
        )
    }
}

data class PedidoResponseDto(
    @SerializedName("reply") val reply: String? = null,
    @SerializedName("intent") val intent: String? = null,
    @SerializedName("items") val items: List<PedidoItemDto> = emptyList(),
    @SerializedName("people") val people: List<PedidoPersonDto> = emptyList(),
    @SerializedName("total") val total: Int = 0,
    @SerializedName("has_more") val hasMore: Boolean = false,
    @SerializedName("error") val error: String? = null,
    @SerializedName("detail") val detail: String? = null
)

data class PedidoProvidersDto(
    @SerializedName("smartplay") val smartplay: Boolean = false,
    @SerializedName("hyper") val hyper: Boolean = false
)

data class PedidoAvailabilityDto(
    @SerializedName("available") val available: Boolean = false,
    @SerializedName("providers") val providers: PedidoProvidersDto? = null,
    @SerializedName("source_count") val sourceCount: Int = 0,
    @SerializedName("tmdb_id") val tmdbId: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("error") val error: String? = null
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
        audios = audios,
        audiosChecked = audiosChecked == true,
        availableAt = if (episode != null) this.availableAt else null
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

    @GET("api/genres")
    suspend fun genres(): XcreenGenresResponse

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
        @Query("check_audio") checkAudio: Int? = null,
        @Query("noaudios") noaudios: Int? = null,
        @Query("tmdb") tmdb: String? = null
    ): XcreenDetailsResponse

    @GET("api/sources")
    suspend fun sources(
        @Query("slug") slug: String? = null,
        @Query("kind") kind: String? = null,
        @Query("tmdb") tmdb: String? = null,
        @Query("title") title: String? = null,
        @Query("year") year: String? = null,
        @Query("season") season: Int? = null,
        @Query("episode") episode: Int? = null
    ): XcreenSourcesResponse

    @GET("api/availability")
    suspend fun availability(
        @Query("tmdb") tmdb: String? = null,
        @Query("kind") kind: String? = null,
        @Query("title") title: String? = null,
        @Query("year") year: String? = null,
        @Query("season") season: Int? = null,
        @Query("episode") episode: Int? = null
    ): PedidoAvailabilityDto

    @POST("api/requests")
    suspend fun pedir(@Body request: PedidoRequestDto): PedidoResponseDto
}

internal object XcreenClient {
    val api: XcreenApi by lazy {
        val client = okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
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
