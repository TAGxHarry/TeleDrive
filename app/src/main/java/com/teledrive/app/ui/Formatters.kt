package com.teledrive.app.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return when {
        mb >= 1000.0 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
    }
}

fun formatSpeed(bytesPerSec: Long): String {
    val mbPerSec = bytesPerSec / (1024.0 * 1024.0)
    return if (mbPerSec >= 0.1) {
        String.format(Locale.US, "%.1f MB/s", mbPerSec)
    } else {
        String.format(Locale.US, "%.0f KB/s", (bytesPerSec / 1024.0).coerceAtLeast(0.0))
    }
}

fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val sdf = SimpleDateFormat("dd MMM · HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(epochSeconds * 1000L))
}

fun formatFullDateTime(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Unknown"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(epochSeconds * 1000L))
}
