package com.xcreenflix.app.data

import java.util.Locale

enum class MediaKind(val label: String) {
    MOVIE("Filme"),
    SERIES("Série"),
    ANIME("Anime"),
    DORAMA("Dorama"),
    NOVELA("Novela")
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
    val originalLanguage: String?
) {
    val posterUrl: String?
        get() = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropUrl: String?
        get() = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" }
            ?: posterPath?.let { "https://image.tmdb.org/t/p/w780$it" }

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
        id = "top10",
        title = "Top 10 Hoje",
        subtitle = "Os mais vistos agora",
        style = SectionStyle.TOP_TEN
    ),
    HomeSectionSpec(
        id = "movies",
        title = "Filmes Populares",
        subtitle = "Escolhidos para você hoje"
    ),
    HomeSectionSpec(
        id = "series",
        title = "Séries Imperdíveis",
        subtitle = "As séries que estão em alta"
    ),
    HomeSectionSpec(
        id = "now_playing",
        title = "Acabou de Chegar",
        subtitle = "Filmes em cartaz"
    ),
    HomeSectionSpec(
        id = "animes",
        title = "Animes em Destaque",
        subtitle = "Ação e aventura do Japão"
    ),
    HomeSectionSpec(
        id = "doramas",
        title = "Doramas para Maratonar",
        subtitle = "Histórias que prendem do início ao fim"
    ),
    HomeSectionSpec(
        id = "novelas",
        title = "Novelas em Destaque",
        subtitle = "Tramas e reviravoltas"
    ),
    HomeSectionSpec(
        id = "top_rated",
        title = "Aclamados",
        subtitle = "Notas altas e crítica"
    ),
    HomeSectionSpec(
        id = "turkish",
        title = "Romances Turcos",
        subtitle = "Drama e paixão da Turquia"
    )
)
