package com.example.util

import java.util.Locale
import kotlin.math.roundToLong

object Formatters {

    fun formatBytes(bytes: Long?, estimated: Boolean = false): String {
        if (bytes == null || bytes <= 0L) return "Size N/A"
        val prefix = if (estimated) "~" else ""
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%s%.2f GB", prefix, bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%s%.1f MB", prefix, bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%s%.0f KB", prefix, bytes / kb)
            else -> "$prefix$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Double): String {
        if (bytesPerSec <= 0.0) return "0 KB/s"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytesPerSec >= mb -> String.format(Locale.US, "%.2f MB/s", bytesPerSec / mb)
            bytesPerSec >= kb -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / kb)
            else -> "${bytesPerSec.roundToLong()} B/s"
        }
    }

    fun formatEta(seconds: Long?): String {
        if (seconds == null || seconds < 0L) return "--:--"
        val hours = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return when {
            hours > 0L -> String.format(Locale.US, "%dh %02dm", hours, mins)
            mins > 0L -> String.format(Locale.US, "%02d:%02d left", mins, secs)
            else -> String.format(Locale.US, "00:%02d left", secs)
        }
    }

    fun formatDuration(seconds: Long?): String {
        if (seconds == null || seconds <= 0L) return ""
        val hours = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun sanitizeFileName(raw: String, maxLength: Int = 64): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
        val base = if (cleaned.isBlank()) "ClipPulse_Media" else cleaned
        return if (base.length > maxLength) base.take(maxLength).trim() else base
    }
}
