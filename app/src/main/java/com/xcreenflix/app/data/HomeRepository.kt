package com.xcreenflix.app.data

import com.xcreenflix.app.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

private object TmdbClient {
    val api: TmdbApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApi::class.java)
    }
}

class HomeRepository(
    private val api: TmdbApi = TmdbClient.api,
    private val apiKey: String = BuildConfig.TMDB_API_KEY.trim()
) {
    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    private fun key(): String {
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "Configure a chave do TMDB em local.properties (TMDB_API_KEY=...)."
            )
        }
        return apiKey
    }

    suspend fun loadOnboardingBackdrops(): List<String> {
        if (!hasApiKey) return emptyList()
        val k = key()

        val ironMan = runCatching {
            val paths = api.movieImages(1726, k).backdrops
                .sortedByDescending { it.voteAverage }
                .mapNotNull { it.filePath }
            (listOf("/cyecB7godJ6kNHGONFjUyVN9OX5.jpg") + paths)
                .distinct()
                .take(1)
        }.getOrDefault(emptyList())

        val trending = runCatching {
            api.trendingWeek(k).results
                .mapNotNull { it.backdropPath }
                .distinct()
                .take(3)
        }.getOrDefault(emptyList())

        return (ironMan + trending).distinct().take(4)
    }

    suspend fun loadHero(): List<MediaItem> {
        val results = api.trendingWeek(key()).results
        val mapped = results.mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
        val withArt = mapped.filter { !it.backdropPath.isNullOrBlank() }
        val source = withArt.ifEmpty { mapped.filter { !it.posterPath.isNullOrBlank() } }
        return source.distinctBy { it.id }.take(7)
    }

    suspend fun loadSection(spec: HomeSectionSpec): List<MediaItem> {
        val k = key()
        val (dtos, fallbackKind) = when (spec.id) {
            "top10" -> api.trendingDay(k).results to MediaKind.MOVIE
            "movies" -> api.popularMovies(k).results to MediaKind.MOVIE
            "series" -> api.popularTv(k).results to MediaKind.SERIES
            "now_playing" -> api.nowPlayingMovies(k).results to MediaKind.MOVIE
            "top_rated" -> api.topRatedMovies(k).results to MediaKind.MOVIE
            "animes" -> api.discoverTv(
                apiKey = k,
                withGenres = "16",
                originalLanguage = "ja",
                sortBy = "popularity.desc"
            ).results to MediaKind.ANIME
            "doramas" -> api.discoverTv(
                apiKey = k,
                withGenres = "18",
                originalLanguage = "ko",
                sortBy = "popularity.desc"
            ).results to MediaKind.DORAMA
            "novelas" -> api.discoverTv(
                apiKey = k,
                withGenres = "10766",
                originalLanguage = null,
                sortBy = "popularity.desc"
            ).results to MediaKind.NOVELA
            "turkish" -> api.discoverTv(
                apiKey = k,
                withGenres = "18",
                originalLanguage = "tr",
                sortBy = "popularity.desc"
            ).results to MediaKind.SERIES
            else -> emptyList<MediaDto>() to MediaKind.MOVIE
        }

        val items = dtos
            .mapNotNull { it.toMediaItem(fallbackKind) }
            .filter { !it.posterPath.isNullOrBlank() }
            .distinctBy { it.id }

        return if (spec.style == SectionStyle.TOP_TEN) items.take(10) else items.take(18)
    }
}
