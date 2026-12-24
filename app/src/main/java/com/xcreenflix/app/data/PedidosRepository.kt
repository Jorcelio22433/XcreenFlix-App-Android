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
}
