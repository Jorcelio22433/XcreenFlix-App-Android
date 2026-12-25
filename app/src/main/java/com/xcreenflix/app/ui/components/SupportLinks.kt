package com.xcreenflix.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

const val TELEGRAM_SUPPORT_URL = "https://t.me/+n4pWgnSYpfI0NDhk"

fun openTelegramSupport(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_SUPPORT_URL))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "Não foi possível abrir o Telegram.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
