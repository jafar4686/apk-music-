package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var mediaSession: MediaSession
    private var artworkJob: Job? = null

    private var cachedArtKey: String? = null
    private var cachedArtBitmap: Bitmap? = null

    private var lastTitle: String = ""
    private var lastArtist: String = ""
    private var lastAlbum: String = ""
    private var lastDurationMs: Long = 0L
    private var lastPositionMs: Long = 0L
    private var lastSpeed: Float = 1f
    private var lastIsPlaying: Boolean = false
    private var lastArtUri: String? = null
    private var lastCoverResId: Int = 0

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSession(this, "AsdMusicMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    PlaybackControllerBridge.onPlay?.invoke()
                        ?: PlaybackControllerBridge.onTogglePlayPause?.invoke()
                }

                override fun onPause() {
                    PlaybackControllerBridge.onPause?.invoke()
                        ?: PlaybackControllerBridge.onTogglePlayPause?.invoke()
                }

                override fun onSkipToNext() {
                    PlaybackControllerBridge.onNext?.invoke()
                }

                override fun onSkipToPrevious() {
                    PlaybackControllerBridge.onPrevious?.invoke()
                }

                override fun onStop() {
                    PlaybackControllerBridge.onStop?.invoke()
                    deactivateAndStop()
                }

                override fun onSeekTo(pos: Long) {
                    PlaybackControllerBridge.onSeekTo?.invoke(pos.coerceAtLeast(0L))
                }
            })
            isActive = true
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                deactivateAndStop()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                PlaybackControllerBridge.onTogglePlayPause?.invoke()
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                PlaybackControllerBridge.onNext?.invoke()
                return START_NOT_STICKY
            }
            ACTION_PREVIOUS -> {
                PlaybackControllerBridge.onPrevious?.invoke()
                return START_NOT_STICKY
            }
            ACTION_STOP_PLAYBACK -> {
                PlaybackControllerBridge.onStop?.invoke()
                deactivateAndStop()
                return START_NOT_STICKY
            }
            else -> {
                lastTitle = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
                lastArtist = intent?.getStringExtra(EXTRA_ARTIST) ?: "Playing"
                lastAlbum = intent?.getStringExtra(EXTRA_ALBUM) ?: getString(R.string.app_name)
                lastDurationMs = intent?.getLongExtra(EXTRA_DURATION_MS, 0L) ?: 0L
                lastPositionMs = intent?.getLongExtra(EXTRA_POSITION_MS, 0L) ?: 0L
                lastSpeed = intent?.getFloatExtra(EXTRA_SPEED, 1f) ?: 1f
                lastIsPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true
                lastArtUri = intent?.getStringExtra(EXTRA_ART_URI)
                lastCoverResId = intent?.getIntExtra(EXTRA_COVER_RES_ID, 0) ?: 0

                if (!mediaSession.isActive) {
                    mediaSession.isActive = true
                }

                val artKey = "${lastArtUri.orEmpty()}|$lastCoverResId"
                if (artKey != cachedArtKey) {
                    // Push immediately with cached/no art to satisfy startForeground timing, then refresh with decoded art
                    pushMediaStateAndNotification(cachedArtBitmap)
                    loadArtworkAsync(artKey, lastArtUri, lastCoverResId)
                } else {
                    pushMediaStateAndNotification(cachedArtBitmap)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun pushMediaStateAndNotification(artwork: Bitmap?) {
        updateMediaSession(artwork)
        val notification = buildMediaNotification(artwork)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateMediaSession(artwork: Bitmap?) {
        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, lastTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, lastArtist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, lastAlbum)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, lastTitle)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, lastArtist)

        if (lastDurationMs > 0L) {
            metadataBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, lastDurationMs)
        }
        if (artwork != null) {
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, artwork)
        }
        mediaSession.setMetadata(metadataBuilder.build())

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SEEK_TO

        val stateCode = if (lastIsPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                stateCode,
                lastPositionMs.coerceAtLeast(0L),
                if (lastIsPlaying) lastSpeed.coerceIn(0.5f, 2.0f) else 0f
            )
            .build()
        mediaSession.setPlaybackState(playbackState)
    }

    private fun buildMediaNotification(artwork: Bitmap?): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_PREVIOUS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_STOP_PLAYBACK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseLabel = if (lastIsPlaying) "Pause" else "Play"
        val playPauseIcon = if (lastIsPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID).setColorized(true)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(lastTitle)
            .setContentText(lastArtist)
            .setSubText(lastAlbum.takeIf { it.isNotBlank() && it != lastArtist })
            .setContentIntent(openAppIntent)
            .setDeleteIntent(stopIntent)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(lastIsPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setStyle(mediaStyle)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    toggleIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopIntent
                ).build()
            )

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        return builder.build()
    }

    private fun loadArtworkAsync(artKey: String, artUriString: String?, coverResId: Int) {
        artworkJob?.cancel()
        artworkJob = serviceScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeScaledArtwork(artUriString, coverResId)
            }
            if (artKey == "${lastArtUri.orEmpty()}|$lastCoverResId") {
                cachedArtKey = artKey
                cachedArtBitmap = bitmap
                if (mediaSession.isActive) {
                    updateMediaSession(bitmap)
                    val manager = getSystemService(NotificationManager::class.java)
                    manager?.notify(NOTIFICATION_ID, buildMediaNotification(bitmap))
                }
            }
        }
    }

    private fun decodeScaledArtwork(artUriString: String?, coverResId: Int): Bitmap? {
        val targetPx = 256
        val fromUri = if (!artUriString.isNullOrBlank()) {
            try {
                val uri = Uri.parse(artUriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        if (fromUri != null) return scaleBitmap(fromUri, targetPx)

        val fallbackRes = if (coverResId != 0) coverResId else R.drawable.ic_asd_music_logo_1794679656890
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, fallbackRes, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(resources, fallbackRes, decodeOpts)?.let { scaleBitmap(it, targetPx) }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (width > reqSize || height > reqSize) {
            val halfW = width / 2
            val halfH = height / 2
            while ((halfW / inSampleSize) >= reqSize && (halfH / inSampleSize) >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleBitmap(src: Bitmap, maxSize: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxSize || largest <= 0) return src
        val ratio = maxSize.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun deactivateAndStop() {
        artworkJob?.cancel()
        if (::mediaSession.isInitialized) {
            val stopped = PlaybackState.Builder()
                .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                .build()
            mediaSession.setPlaybackState(stopped)
            mediaSession.isActive = false
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ASD MUSIC Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media player controls on notification shade and lock screen"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        if (::mediaSession.isInitialized) {
            mediaSession.isActive = false
            mediaSession.release()
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "asd_music_playback"
        const val NOTIFICATION_ID = 4801
        const val ACTION_UPDATE = "com.example.action.UPDATE"
        const val ACTION_TOGGLE = "com.example.action.TOGGLE"
        const val ACTION_NEXT = "com.example.action.NEXT"
        const val ACTION_PREVIOUS = "com.example.action.PREVIOUS"
        const val ACTION_STOP_PLAYBACK = "com.example.action.STOP_PLAYBACK"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_SERVICE"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_ALBUM = "extra_album"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_SPEED = "extra_speed"
        const val EXTRA_ART_URI = "extra_art_uri"
        const val EXTRA_COVER_RES_ID = "extra_cover_res_id"
    }
}

object PlaybackControllerBridge {
    var onPlay: (() -> Unit)? = null
    var onPause: (() -> Unit)? = null
    var onTogglePlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeekTo: ((Long) -> Unit)? = null
    var onStop: (() -> Unit)? = null
}
