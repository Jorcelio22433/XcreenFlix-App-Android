package com.xcreenflix.app.data

object PedidosRepository {
    suspend fun ask(
        message: String,
        history: List<PedidoHistoryDto>,
        limit: Int = 6
    ): PedidoResponseDto = XcreenClient.api.pedir(
        PedidoRequestDto(
            message = message,
            history = history,
            limit = limit
        )
    )

    suspend fun availability(item: MediaItem): PedidoAvailabilityDto {
        val isMovie = item.kind == MediaKind.MOVIE
        val tmdb = item.tmdbId?.takeIf { it.isNotBlank() } ?: item.id.takeIf { it > 0 }?.toString()
        return XcreenClient.api.availability(
            tmdb = tmdb,
            kind = if (isMovie) "movie" else "series",
            title = item.title,
            year = item.year,
            season = if (isMovie) null else 1,
            episode = if (isMovie) null else 1
        )
    }
}
