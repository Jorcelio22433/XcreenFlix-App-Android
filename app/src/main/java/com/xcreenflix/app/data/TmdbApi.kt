package com.xcreenflix.app.data

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class TmdbPagedResponse<T>(
    @SerializedName("page") val page: Int = 1,
    @SerializedName("results") val results: List<T> = emptyList(),
    @SerializedName("total_pages") val totalPages: Int = 0,
    @SerializedName("total_results") val totalResults: Int = 0
)

data class MediaDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("original_title") val originalTitle: String? = null,
    @SerializedName("original_name") val originalName: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("media_type") val mediaType: String? = null,
    @SerializedName("vote_average") val voteAverage: Double = 0.0,
    @SerializedName("vote_count") val voteCount: Int = 0,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("original_language") val originalLanguage: String? = null
)

fun MediaDto.toMediaItem(fallbackKind: MediaKind = MediaKind.MOVIE): MediaItem? {
    if (mediaType == "person") return null

    val kind = when (mediaType) {
        "tv" -> MediaKind.SERIES
        "movie" -> MediaKind.MOVIE
        else -> fallbackKind
    }

    val displayTitle = title?.takeIf { it.isNotBlank() }
        ?: name?.takeIf { it.isNotBlank() }
        ?: originalTitle?.takeIf { it.isNotBlank() }
        ?: originalName?.takeIf { it.isNotBlank() }
        ?: return null

    val date = releaseDate?.takeIf { it.isNotBlank() } ?: firstAirDate
    val year = date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

    return MediaItem(
        id = id,
        title = displayTitle,
        overview = overview.orEmpty(),
        posterPath = posterPath,
        backdropPath = backdropPath,
        kind = kind,
        rating = voteAverage,
        year = year,
        originalLanguage = originalLanguage
    )
}

data class TmdbCastDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("character") val character: String? = null,
    @SerializedName("profile_path") val profilePath: String? = null
)

data class TmdbCreditsResponse(
    @SerializedName("cast") val cast: List<TmdbCastDto> = emptyList()
)

interface TmdbApi {
    @GET("trending/all/week")
    suspend fun trendingWeek(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("trending/all/day")
    suspend fun trendingDay(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("movie/popular")
    suspend fun popularMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("tv/popular")
    suspend fun popularTv(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("movie/now_playing")
    suspend fun nowPlayingMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("movie/top_rated")
    suspend fun topRatedMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("discover/tv")
    suspend fun discoverTv(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("with_genres") withGenres: String? = null,
        @Query("with_original_language") originalLanguage: String? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): TmdbPagedResponse<MediaDto>

    @GET("movie/{id}/credits")
    suspend fun movieCredits(
        @Path("id") id: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbCreditsResponse

    @GET("tv/{id}/credits")
    suspend fun tvCredits(
        @Path("id") id: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbCreditsResponse
}
