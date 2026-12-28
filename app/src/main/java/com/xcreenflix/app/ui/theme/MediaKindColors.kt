package com.xcreenflix.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.xcreenflix.app.data.MediaKind

fun MediaKind.tint(): Color = when (this) {
    MediaKind.MOVIE -> Color(0xFF8FD16A)
    MediaKind.SERIES -> Color(0xFF6DB6E6)
    MediaKind.ANIME -> Color(0xFFB7C4FF)
    MediaKind.DORAMA -> Color(0xFFB6A6E8)
    MediaKind.NOVELA -> Color(0xFFC79BFF)
    MediaKind.TOKUSATSU -> Color(0xFF6FD6C2)
}
