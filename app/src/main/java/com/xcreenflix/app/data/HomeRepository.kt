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

data class EpisodesPage(
    val items: List<MediaItem>,
    val page: Int,
    val totalPages: Int
)

class HomeRepository(
    private val api: TmdbApi = TmdbClient.api,
    private val xcreenApi: XcreenApi = XcreenClient.api,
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

    suspend fun loadHero(): List<MediaItem> {
        val results = api.trendingWeek(key()).results
        val mapped = results.mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
        val withArt = mapped.filter { !it.backdropPath.isNullOrBlank() }
        val source = withArt.ifEmpty { mapped.filter { !it.posterPath.isNullOrBlank() } }
        return source.distinctBy { it.id }.take(7)
    }

    suspend fun loadSection(spec: HomeSectionSpec): List<MediaItem> {
        val fallbackKind = when (spec.id) {
            "series" -> MediaKind.SERIES
            "animes" -> MediaKind.ANIME
            "novelas" -> MediaKind.NOVELA
            "doramas" -> MediaKind.DORAMA
            else -> MediaKind.MOVIE
        }

        val items = xcreenApi.list(list = spec.id, page = 1)
            .items
            .mapNotNull { it.toMediaItem(fallbackKind) }
            .filter { !it.posterPath.isNullOrBlank() }
            .distinctBy { it.id }

        return if (spec.style == SectionStyle.TOP_TEN) items.take(10) else items.take(18)
    }

    suspend fun loadEpisodesPage(page: Int): EpisodesPage =
        loadListPage(listId = "ultimos-episodios", page = page)

    suspend fun loadListPage(listId: String, page: Int): EpisodesPage {
        val fallbackKind = when (listId) {
            "series" -> MediaKind.SERIES
            "animes" -> MediaKind.ANIME
            "novelas" -> MediaKind.NOVELA
            "doramas" -> MediaKind.DORAMA
            else -> MediaKind.MOVIE
        }
        val response = xcreenApi.list(list = listId, page = page)
        val items = response.items
            .mapNotNull { it.toMediaItem(fallbackKind) }
            .filter { !it.episodeStillPath.isNullOrBlank() || !it.posterPath.isNullOrBlank() }
            .distinctBy { it.id }
        val totalPages = response.totalPages.takeIf { it > 0 }
            ?: ((response.total + 17) / 18).coerceAtLeast(1)
        return EpisodesPage(
            items = items,
            page = page.coerceAtLeast(1),
            totalPages = totalPages
        )
    }

    suspend fun search(query: String, page: Int): EpisodesPage {
        val response = xcreenApi.search(query = query, page = page)
        val items = response.items
            .mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
            .filter { !it.posterPath.isNullOrBlank() }
            .distinctBy { it.id }
        val totalPages = response.totalPages.takeIf { it > 0 }
            ?: ((response.total + 17) / 18).coerceAtLeast(1)
        return EpisodesPage(
            items = items,
            page = page.coerceAtLeast(1),
            totalPages = totalPages
        )
    }
}
