package com.xcreenflix.app.data

import android.net.Uri
import com.xcreenflix.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

data class PersonCredits(
    val name: String? = null,
    val photo: String? = null,
    val items: List<MediaItem> = emptyList()
)

data class PedidoItemDetails(
    val item: MediaItem,
    val cast: List<CastMember> = emptyList()
)

private object GenreCatalogCache {
    @Volatile
    var items: List<GenreCard>? = null
}

private val genreLoadMutex = Mutex()

private object EpisodeAudioCache {
    val values = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
}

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
        val response = runCatching {
            xcreenApi.list(list = "top10-hoje", page = 1)
        }.getOrNull()
            ?.takeIf { it.items.isNotEmpty() }
            ?: xcreenApi.list(list = "top10-mais-vistos", page = 1)
        val mapped = response.items
            .mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
            .distinctBy { it.slug ?: it.id }
        val withBackdrop = mapped.filter {
            !it.backdropPath.isNullOrBlank() && it.backdropPath != it.posterPath
        }
        return withBackdrop.take(6)
    }

    fun cachedGenres(): List<GenreCard> = GenreCatalogCache.items.orEmpty()

    suspend fun loadGenres(force: Boolean = false): List<GenreCard> {
        if (!force) {
            GenreCatalogCache.items?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return genreLoadMutex.withLock {
            if (!force) {
                GenreCatalogCache.items?.takeIf { it.isNotEmpty() }?.let { return@withLock it }
            }
            val response = xcreenApi.genres()
            val backdrops = response.cards.orEmpty().mapNotNull { card ->
                val slug = card.href
                    ?.let { href -> runCatching { Uri.parse(href).getQueryParameter("genre") }.getOrNull() }
                    ?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val backdrop = card.backdrop?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                slug to backdrop
            }.toMap()
            val items = response.genres.orEmpty()
                .mapNotNull { genre ->
                    val slug = genre.slug?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = genre.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    GenreCard(
                        slug = slug,
                        name = name,
                        backdropUrl = backdrops[slug]
                    )
                }
                .distinctBy { it.slug }
            if (items.isNotEmpty()) {
                GenreCatalogCache.items = items
            }
            items
        }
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

    suspend fun loadGenrePage(genreSlug: String, page: Int): EpisodesPage {
        val response = xcreenApi.listFiltered(genre = genreSlug, page = page)
        val items = response.items
            .mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
            .filter { !it.posterPath.isNullOrBlank() }
            .distinctBy { it.slug ?: it.id }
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

    suspend fun loadSources(item: MediaItem, season: Int? = null, episode: Int? = null): List<PlaySource> {
        val slug = item.slug?.takeIf { it.isNotBlank() }
            ?: item.id.takeIf { it > 0 }?.toString()
            ?: return emptyList()
        val kind = when (item.kind) {
            MediaKind.MOVIE -> "filmes"
            MediaKind.ANIME -> "animes"
            MediaKind.NOVELA -> "novelas"
            MediaKind.DORAMA -> "doramas"
            MediaKind.SERIES, MediaKind.TOKUSATSU -> "series"
        }
        val response = xcreenApi.sources(
            slug = slug,
            kind = kind,
            tmdb = item.tmdbId?.takeIf { it.isNotBlank() },
            title = item.title.takeIf { it.isNotBlank() },
            year = item.year?.takeIf { it.isNotBlank() },
            season = season?.takeIf { it > 0 },
            episode = episode?.takeIf { it > 0 }
        )
        if (!response.error.isNullOrBlank()) {
            throw IllegalStateException(response.message?.takeIf { it.isNotBlank() } ?: response.error)
        }
        return response.sources
            .mapNotNull { it.toPlaySource() }
            .mapIndexed { index, source -> source.copy(serverIndex = index) }
    }

    suspend fun loadDetails(item: MediaItem, season: Int? = null): MediaDetail {
        val slug = item.slug?.takeIf { it.isNotBlank() }
            ?: item.id.takeIf { it > 0 }?.toString()
            ?: return MediaDetail(item = item)

        val response = loadDetailsResponse(item, slug, season)
        val d = response.item ?: throw IllegalStateException("Detalhes indisponíveis.")

        val tmdbId = d.tmdbId?.takeIf { it.isNotBlank() } ?: item.tmdbId
        val detailItem = MediaItem(
            id = item.id,
            title = d.title?.takeIf { it.isNotBlank() } ?: item.title,
            overview = d.overview?.takeIf { it.isNotBlank() } ?: item.overview,
            posterPath = d.poster?.takeIf { it.isNotBlank() } ?: item.posterPath,
            backdropPath = d.backdrop?.takeIf { it.isNotBlank() } ?: item.backdropPath,
            kind = item.kind,
            rating = d.rating.takeIf { it > 0.0 } ?: item.rating,
            year = d.year?.takeIf { it.isNotBlank() } ?: item.year,
            originalLanguage = item.originalLanguage,
            slug = d.slug?.takeIf { it.isNotBlank() } ?: item.slug,
            seasonNumber = item.seasonNumber,
            episodeNumber = item.episodeNumber,
            audios = d.audios.orEmpty().ifEmpty { item.audios },
            tmdbId = tmdbId
        )

        val episodes = response.episodes.orEmpty().mapNotNull { it.toMediaItem(item.kind) }
        val apiSeasons = d.seasons.orEmpty()
        val seasons = if (apiSeasons.isNotEmpty()) {
            apiSeasons.map { season ->
                SeasonInfo(
                    number = season.number,
                    name = season.name?.takeIf { it.isNotBlank() } ?: "Temporada ${season.number}",
                    episodeCount = season.episodeCount
                )
            }
        } else {
            episodes
                .mapNotNull { it.seasonNumber }
                .distinct()
                .sorted()
                .map { number ->
                    SeasonInfo(
                        number = number,
                        name = "Temporada $number",
                        episodeCount = episodes.count { it.seasonNumber == number }
                    )
                }
        }

        val apiCast = d.castMembers.orEmpty().mapNotNull { member ->
            val name = member.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CastMember(
                id = member.id?.takeIf { it.isNotBlank() },
                slug = member.slug?.takeIf { it.isNotBlank() },
                name = name,
                character = member.character?.takeIf { it.isNotBlank() },
                profilePath = member.photo?.takeIf { it.isNotBlank() }
            )
        }
        val cast = if (apiCast.isNotEmpty()) {
            apiCast
        } else if (tmdbId != null && hasApiKey) {
            runCatching {
                val credits = if (item.kind == MediaKind.MOVIE) {
                    api.movieCredits(id = tmdbId, apiKey = key())
                } else {
                    api.tvCredits(id = tmdbId, apiKey = key())
                }
                credits.cast
                    .mapNotNull { member ->
                        val name = member.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        CastMember(
                            id = member.id.takeIf { it > 0 }?.toString(),
                            slug = slugify(name),
                            name = name,
                            character = member.character?.takeIf { it.isNotBlank() },
                            profilePath = member.profilePath?.takeIf { it.isNotBlank() }
                        )
                    }
                    .take(14)
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        return MediaDetail(
            item = detailItem,
            genres = d.genres.orEmpty().mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } },
            genreSlugs = d.genres.orEmpty().mapNotNull { it.slug?.takeIf { slug -> slug.isNotBlank() } },
            seasons = seasons,
            episodes = episodes,
            certification = d.certification?.takeIf { it.isNotBlank() },
            defaultSeason = response.season?.takeIf { it > 0 }
                ?: seasons.firstOrNull()?.number,
            runtime = d.runtime.takeIf { it > 0 },
            tmdbId = tmdbId,
            directors = d.directors.orEmpty().filter { it.isNotBlank() },
            cast = cast
        )
    }

    suspend fun loadPedidoDetails(item: MediaItem): PedidoItemDetails {
        val tmdbId = item.tmdbId?.takeIf { it.isNotBlank() } ?: item.id.takeIf { it > 0 }?.toString()
        val response = xcreenApi.details(
            slug = item.slug.orEmpty(),
            kind = if (item.kind == MediaKind.MOVIE) "movie" else "series",
            light = 1,
            tmdb = tmdbId
        )
        val d = response.item ?: return PedidoItemDetails(item = item)
        val detail = item.copy(
            title = d.title?.takeIf { it.isNotBlank() } ?: item.title,
            overview = d.overview?.takeIf { it.isNotBlank() } ?: item.overview,
            posterPath = d.poster?.takeIf { it.isNotBlank() } ?: item.posterPath,
            backdropPath = d.backdrop?.takeIf { it.isNotBlank() } ?: item.backdropPath,
            rating = d.rating.takeIf { it > 0.0 } ?: item.rating,
            year = d.year?.takeIf { it.isNotBlank() } ?: item.year,
            slug = d.slug?.takeIf { it.isNotBlank() } ?: item.slug,
            audios = d.audios.orEmpty().ifEmpty { item.audios },
            tmdbId = d.tmdbId?.takeIf { it.isNotBlank() } ?: tmdbId
        )
        val cast = d.castMembers.orEmpty().mapNotNull { member ->
            val name = member.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CastMember(
                id = member.id?.takeIf { it.isNotBlank() },
                slug = member.slug?.takeIf { it.isNotBlank() },
                name = name,
                character = member.character?.takeIf { it.isNotBlank() },
                profilePath = member.photo?.takeIf { it.isNotBlank() }
            )
        }.take(12)
        return PedidoItemDetails(item = detail, cast = cast)
    }

    suspend fun loadRecommendations(
        kind: MediaKind,
        genreSlug: String?,
        page: Int
    ): EpisodesPage {
        val kindParam = when (kind) {
            MediaKind.MOVIE -> "movie"
            MediaKind.SERIES -> "series"
            MediaKind.ANIME -> "anime"
            MediaKind.NOVELA -> "novela"
            MediaKind.DORAMA -> "dorama"
            MediaKind.TOKUSATSU -> "tokusatsu"
        }
        val primary = runCatching {
            xcreenApi.listFiltered(kind = kindParam, genre = genreSlug, page = page)
        }.getOrNull()
        val needsMore = primary == null || primary.items.size < 12
        val fallback = if (needsMore) {
            runCatching {
                xcreenApi.listFiltered(kind = kindParam, page = page)
            }.getOrNull()
        } else {
            null
        }
        val wide = if (needsMore && kind == MediaKind.TOKUSATSU) {
            runCatching {
                xcreenApi.listFiltered(genre = genreSlug, page = page)
            }.getOrNull()
        } else {
            null
        }
        val data = primary ?: fallback ?: wide
            ?: xcreenApi.listFiltered(kind = kindParam, page = page)
        val merged = listOfNotNull(primary, fallback, wide)
            .flatMap { it.items }
            .mapNotNull { it.toMediaItem(kind) }
            .filter { !it.posterPath.isNullOrBlank() }
            .distinctBy { it.slug ?: it.id }
        val items = if (merged.isNotEmpty()) {
            merged
        } else {
            data.items
                .mapNotNull { it.toMediaItem(kind) }
                .filter { !it.posterPath.isNullOrBlank() }
                .distinctBy { it.slug ?: it.id }
        }
        val totalPages = data.totalPages.takeIf { it > 0 }
            ?: ((data.total + 17) / 18).coerceAtLeast(1)
        return EpisodesPage(
            items = items,
            page = page.coerceAtLeast(1),
            totalPages = totalPages
        )
    }

    private suspend fun loadDetailsResponse(
        item: MediaItem,
        slug: String,
        season: Int?
    ): XcreenDetailsResponse {
        val kind = detailsKindQuery(item.kind)
        var lastError: Exception? = null
        val tmdbId = item.tmdbId?.takeIf { it.isNotBlank() }
        if (tmdbId != null) {
            try {
                val response = xcreenApi.details(
                    slug = slug,
                    kind = if (item.kind == MediaKind.MOVIE) "movie" else kind,
                    season = season,
                    tmdb = tmdbId
                )
                if (response.item != null) return response
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        val attempts = listOf(
            Triple(slug, kind, null),
            Triple(slug, kind, 1),
            Triple(slug, null, null),
            Triple(item.id.toString(), kind, null)
        ).distinct()
        for ((attemptSlug, attemptKind, attemptLight) in attempts) {
            try {
                val response = xcreenApi.details(
                    slug = attemptSlug,
                    kind = attemptKind,
                    season = season,
                    light = attemptLight
                )
                if (response.item != null) return response
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Detalhes indisponíveis.")
    }

    suspend fun loadSeasonEpisodes(item: MediaItem, season: Int): List<MediaItem> {
        val slug = item.slug?.takeIf { it.isNotBlank() }
            ?: item.id.takeIf { it > 0 }?.toString()
            ?: return emptyList()
        val response = xcreenApi.details(
            slug = slug,
            kind = if (item.tmdbId != null && item.kind == MediaKind.MOVIE) "movie" else detailsKindQuery(item.kind),
            season = season,
            tmdb = item.tmdbId
        )
        return response.episodes.orEmpty()
            .mapNotNull { it.toMediaItem(item.kind) }
            .distinctBy { it.id }
    }

    suspend fun loadEpisodeAudios(series: MediaItem, season: Int, episode: Int): List<String> {
        val slug = series.slug?.takeIf { it.isNotBlank() }
            ?: series.id.takeIf { it > 0 }?.toString()
            ?: return emptyList()
        val key = "${series.kind}:$slug:$season:$episode"
        EpisodeAudioCache.values[key]?.let { return it }
        val sources = loadSources(series, season, episode)
        val audios = sources
            .flatMap { source -> listOfNotNull(source.audio, source.audioLabel) }
            .mapNotNull { normalizeAudioToken(it) }
            .distinct()
        if (audios.isNotEmpty()) EpisodeAudioCache.values[key] = audios
        return audios
    }

    private fun normalizeAudioToken(raw: String): String? {
        val value = raw.trim().lowercase()
        return when {
            value.startsWith("dub") || value.contains("dubl") -> "dub"
            value.startsWith("leg") || value.startsWith("sub") || value.contains("legend") -> "sub"
            else -> null
        }
    }

    suspend fun loadPersonCredits(person: CastMember): PersonCredits {
        val slug = person.slug?.takeIf { it.isNotBlank() } ?: slugify(person.name)
        if (slug.isBlank()) return PersonCredits()
        val response = xcreenApi.person(
            slug = slug,
            tmdb = person.id?.takeIf { it.isNotBlank() }
        )
        val items = response.items.orEmpty()
            .mapNotNull { it.toMediaItem(MediaKind.MOVIE) }
            .filter { !it.posterPath.isNullOrBlank() && it.slug?.toIntOrNull() != null }
            .distinctBy { it.slug ?: it.id }
        return PersonCredits(
            name = response.person?.name?.takeIf { it.isNotBlank() },
            photo = response.person?.photo?.takeIf { it.isNotBlank() },
            items = items
        )
    }

    private fun slugify(value: String): String {
        val normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
    }

    private fun detailsKindQuery(kind: MediaKind): String = when (kind) {
        MediaKind.MOVIE -> "movie"
        MediaKind.TOKUSATSU -> "series"
        else -> kind.name.lowercase()
    }
}
