package com.quran.techcsl.telegram

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Opens the app's Telegram presence (update/support channel), preferring the
 * Telegram app itself (via its `tg://resolve` deep link, which opens straight
 * into the chat without a browser hop) and falling back to the public
 * `t.me` web link when Telegram isn't installed.
 *
 * The channel username below is a placeholder — swap [CHANNEL_USERNAME] for
 * the app's real channel once it exists.
 */
object TelegramLinks {

    /** Public @username of the app's update/announcements channel (no "@"). */
    private const val CHANNEL_USERNAME = "myquran_app"

    fun openChannel(context: Context) {
        val deepLink = Uri.parse("tg://resolve?domain=$CHANNEL_USERNAME")
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, deepLink).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            return
        } catch (_: ActivityNotFoundException) {
            // Telegram isn't installed — fall through to the web link.
        }

        val webLink = Uri.parse("https://t.me/$CHANNEL_USERNAME")
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, webLink).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        } catch (_: ActivityNotFoundException) {
            // No browser either — nothing more we can do.
        }
    }
}
