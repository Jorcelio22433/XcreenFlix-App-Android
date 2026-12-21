package com.xcreenflix.app.data

import java.util.Locale

enum class MediaKind(val label: String) {
    MOVIE("Filme"),
    SERIES("Série"),
    ANIME("Anime"),
    DORAMA("Dorama"),
    NOVELA("Novela"),
    TOKUSATSU("Tokusatsu")
}

enum class SectionStyle {
    STANDARD,
    TOP_TEN
}

data class MediaItem(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val kind: MediaKind,
    val rating: Double,
    val year: String?,
    val originalLanguage: String?,
    val episodeCode: String? = null,
    val episodeLabel: String? = null,
    val episodeStillPath: String? = null,
    val slug: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val audios: List<String> = emptyList()
) {
    val posterUrl: String?
        get() = imageUrl(posterPath, "w500")

    val backdropUrl: String?
        get() = imageUrl(backdropPath, "w1280")
            ?: imageUrl(posterPath, "w780")

    val episodeStillUrl: String?
        get() = imageUrl(episodeStillPath, "w780")
            ?: imageUrl(posterPath, "w500")

    private fun imageUrl(path: String?, size: String): String? {
        val value = path?.takeIf { it.isNotBlank() } ?: return null
        return if (value.startsWith("http://") || value.startsWith("https://")) {
            value
        } else {
            "https://image.tmdb.org/t/p/$size$value"
        }
    }

    val ratingLabel: String
        get() = if (rating > 0.0) String.format(Locale.US, "%.1f", rating) else "—"

    val yearLabel: String
        get() = year ?: "—"
}

data class HomeSectionSpec(
    val id: String,
    val title: String,
    val subtitle: String?,
    val style: SectionStyle = SectionStyle.STANDARD
)

val homeSectionSpecs = listOf(
    HomeSectionSpec(
        id = "ultimos-episodios",
        title = "Últimos Episódios",
        subtitle = "Novos episódios adicionados recentemente"
    ),
    HomeSectionSpec(
        id = "top10-hoje",
        title = "TOP 10 DE HOJE",
        subtitle = "Os mais vistos agora",
        style = SectionStyle.TOP_TEN
    ),
    HomeSectionSpec(
        id = "top10-mais-vistos",
        title = "TOP 10 MAIS VISTOS",
        subtitle = "Os favoritos do público",
        style = SectionStyle.TOP_TEN
    ),
    HomeSectionSpec(
        id = "lancamentos",
        title = "Lançamentos",
        subtitle = "Novidades no catálogo"
    ),
    HomeSectionSpec(
        id = "em-alta",
        title = "Em Alta",
        subtitle = "Em destaque esta semana"
    ),
    HomeSectionSpec(
        id = "series",
        title = "Séries",
        subtitle = "As séries que estão em alta"
    ),
    HomeSectionSpec(
        id = "filmes",
        title = "Filmes",
        subtitle = "Escolhidos para você hoje"
    ),
    HomeSectionSpec(
        id = "animes",
        title = "Animes",
        subtitle = "Ação e aventura do Japão"
    ),
    HomeSectionSpec(
        id = "novelas",
        title = "Novelas",
        subtitle = "Tramas e reviravoltas"
    ),
    HomeSectionSpec(
        id = "doramas",
        title = "Doramas",
        subtitle = "Histórias que prendem do início ao fim"
    )
)


data class SeasonInfo(
    val number: Int,
    val name: String,
    val episodeCount: Int = 0
)

data class CastMember(
    val name: String,
    val character: String? = null,
    val profilePath: String? = null
)

data class MediaDetail(
    val item: MediaItem,
    val genres: List<String> = emptyList(),
    val genreSlugs: List<String> = emptyList(),
    val seasons: List<SeasonInfo> = emptyList(),
    val episodes: List<MediaItem> = emptyList(),
    val certification: String? = null,
    val runtime: Int? = null,
    val tmdbId: String? = null,
    val directors: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList()
)
