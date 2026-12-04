package com.personalai.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Chat-list timestamp formatting like the mockup: "21:38" today,
 *  "Yesterday", otherwise "Nov 25". */
fun formatChatTime(epochMs: Long, now: Long = System.currentTimeMillis()): String {
    val diff = now - epochMs
    return when {
        TimeUnit.MILLISECONDS.toDays(diff) < 1 &&
            SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(epochMs)) ==
            SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(now)) ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))

        TimeUnit.MILLISECONDS.toDays(diff) < 2L -> "Yesterday"

        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(epochMs))
    }
}

/** "21:38" for message bubbles. */
fun formatMessageTime(epochMs: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
