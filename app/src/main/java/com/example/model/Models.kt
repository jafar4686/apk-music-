package com.example.model

import androidx.annotation.DrawableRes

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class TrackFilter {
    ALL,
    FAVORITES,
    MOST_PLAYED
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "ASD Studio",
    val durationMs: Long = 0L,
    val uriString: String,
    val albumArtUri: String? = null,
    @DrawableRes val coverResId: Int? = null,
    val playCount: Int = 0,
    val isSample: Boolean = false
)

data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val isStopped: Boolean = true,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val isFullPlayerVisible: Boolean = false
)

data class PlaybackPositionState(
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L
)

data class SoundSettings(
    val playbackSpeed: Float = 1.0f,
    val autoPlayNext: Boolean = true
)

enum class DownloadSource {
    INSTAGRAM,
    TIKTOK,
    YOUTUBE,
    TELEGRAM,
    DIRECT_URL
}

enum class DownloadStatus {
    QUEUED,
    RESOLVING,
    DOWNLOADING,
    WAITING_NETWORK,
    PAUSED,
    COMPLETED,
    FAILED
}

enum class DownloadFilter {
    ALL,
    ACTIVE,
    PAUSED,
    COMPLETED
}

data class DownloadTask(
    val id: String,
    val sourceUrl: String,
    val resolvedUrl: String? = null,
    val sourceType: DownloadSource = DownloadSource.DIRECT_URL,
    val title: String,
    val artist: String = "ASD Downloads",
    val localFilePath: String? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val segmentCount: Int = 1,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val retryCount: Int = 0,
    val errorMessage: String? = null,
    val addedTrackId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else if (status == DownloadStatus.COMPLETED) {
            1f
        } else {
            0f
        }

    val isActive: Boolean
        get() = status == DownloadStatus.QUEUED ||
            status == DownloadStatus.RESOLVING ||
            status == DownloadStatus.DOWNLOADING

    val isInFlightOrWaiting: Boolean
        get() = isActive || status == DownloadStatus.WAITING_NETWORK
}

data class DownloadPreferences(
    val maxParallelDownloads: Int = 3,
    val wifiOnly: Boolean = false,
    val autoResumeOnReconnect: Boolean = true,
    val customExtractorApiUrl: String = ""
)

data class DownloadSummary(
    val activeCount: Int = 0,
    val queuedCount: Int = 0,
    val waitingCount: Int = 0,
    val completedCount: Int = 0,
    val combinedSpeedBytesPerSec: Long = 0L
) {
    val badgeCount: Int
        get() = activeCount + queuedCount + waitingCount
}

data class TopDownloadBannerState(
    val id: Long = 0L,
    val title: String,
    val subtitle: String,
    val progressFraction: Float? = null,
    val isCompleted: Boolean = false,
    val isError: Boolean = false,
    val badgeCount: Int = 0
)

sealed class AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState()
    data object PermissionRequired : AppUpdateDownloadState()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long
    ) : AppUpdateDownloadState() {
        val progressFraction: Float?
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }
    data object Installing : AppUpdateDownloadState()
    data class Error(val message: String) : AppUpdateDownloadState()
}

data class MusicPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

data class LyricLine(
    val timeMs: Long? = null,
    val text: String
)

private val LRC_TIME_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.,](\d{1,3}))?]""")

fun parseLyrics(raw: String): List<LyricLine> {
    if (raw.isBlank()) return emptyList()
    val parsed = mutableListOf<LyricLine>()
    var hasAnyTimestamp = false

    raw.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEach
        val matches = LRC_TIME_REGEX.findAll(trimmed).toList()
        if (matches.isNotEmpty()) {
            hasAnyTimestamp = true
            val content = LRC_TIME_REGEX.replace(trimmed, "").trim()
            if (content.isNotEmpty()) {
                matches.forEach { m ->
                    val min = m.groupValues[1].toLongOrNull() ?: 0L
                    val sec = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = m.groupValues[3]
                    val ms = when (fracStr.length) {
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        3 -> fracStr.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    parsed.add(LyricLine(timeMs = (min * 60_000L) + (sec * 1000L) + ms, text = content))
                }
            }
        } else {
            parsed.add(LyricLine(timeMs = null, text = trimmed))
        }
    }

    return if (hasAnyTimestamp) {
        parsed.sortedBy { it.timeMs ?: Long.MAX_VALUE }
    } else {
        parsed
    }
}

fun formatLrcTimestamp(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "[%02d:%02d]".format(minutes, seconds)
}

