package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.compat.OreoCompat
import com.example.service.WhatsAppNotificationListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL

data class ExternalMediaState(
    val trackTitle: String = "",
    val artist: String = "",
    val sourceAppLabel: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val albumArt: ImageBitmap? = null,
    val albumArtUri: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val canSeek: Boolean = false
) {
    val displayTitle: String
        get() = when {
            trackTitle.isNotBlank() -> trackTitle
            isPlaying -> "Music Playing"
            else -> "My Music"
        }

    val displaySubtitle: String
        get() = when {
            artist.isNotBlank() && sourceAppLabel.isNotBlank() -> "$artist • $sourceAppLabel"
            artist.isNotBlank() -> artist
            sourceAppLabel.isNotBlank() -> sourceAppLabel
            isPlaying -> "Audio active • Tap controls to control"
            !hasNotificationAccess -> "Grant Track Info for cover art & full controls"
            else -> "Tap Play to resume your music app"
        }
}

object ExternalMediaControllerBridge {

    private const val SEEK_STEP_MS = 10_000L
    private const val MAX_ARTWORK_PX = 168

    @Volatile
    private var lastExternalPackage: String? = null

    @Volatile
    private var lastControllerRef: WeakReference<MediaController>? = null

    @Volatile
    private var cachedArtKey: String = ""

    @Volatile
    private var cachedArtBitmap: ImageBitmap? = null

    fun observeMediaState(context: Context): Flow<ExternalMediaState> = callbackFlow {
        val appContext = context.applicationContext
        val mainHandler = Handler(Looper.getMainLooper())
        val msm = try {
            appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        } catch (_: Exception) {
            null
        }
        val listenerComponent = ComponentName(appContext, WhatsAppNotificationListenerService::class.java)

        var attachedController: MediaController? = null
        var attachedCallback: MediaController.Callback? = null

        fun detachControllerCallback() {
            val ctrl = attachedController
            val cb = attachedCallback
            if (ctrl != null && cb != null) {
                try {
                    ctrl.unregisterCallback(cb)
                } catch (_: Exception) {
                }
            }
            attachedController = null
            attachedCallback = null
        }

        fun emitAndSyncCallback() {
            val controller = if (safeHasNotificationAccess(appContext)) {
                findBestExternalController(appContext)
            } else {
                null
            }

            if (controller != null && controller.sessionToken != attachedController?.sessionToken) {
                detachControllerCallback()
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        trySend(readStateFromController(appContext, controller, safeHasNotificationAccess(appContext)))
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        trySend(readStateFromController(appContext, controller, safeHasNotificationAccess(appContext)))
                    }

                    override fun onSessionDestroyed() {
                        if (attachedController?.sessionToken == controller.sessionToken) {
                            detachControllerCallback()
                            lastControllerRef = null
                        }
                        trySend(readCurrentMediaState(appContext))
                    }
                }
                try {
                    controller.registerCallback(cb, mainHandler)
                    attachedController = controller
                    attachedCallback = cb
                } catch (_: Exception) {
                }
            } else if (controller == null && attachedController != null) {
                detachControllerCallback()
            }

            trySend(readCurrentMediaState(appContext))
        }

        val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener {
            emitAndSyncCallback()
        }

        var sessionsListenerRegistered = false
        if (msm != null && safeHasNotificationAccess(appContext)) {
            WhatsAppNotificationListenerService.requestRebindCompat(appContext)
            try {
                msm.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
                sessionsListenerRegistered = true
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        emitAndSyncCallback()

        val watchdogJob = launch {
            while (isActive) {
                delay(1500L)
                if (!sessionsListenerRegistered && msm != null && safeHasNotificationAccess(appContext)) {
                    WhatsAppNotificationListenerService.requestRebindCompat(appContext)
                    try {
                        msm.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
                        sessionsListenerRegistered = true
                    } catch (_: Exception) {
                    }
                }
                emitAndSyncCallback()
            }
        }

        awaitClose {
            watchdogJob.cancel()
            detachControllerCallback()
            if (sessionsListenerRegistered && msm != null) {
                try {
                    msm.removeOnActiveSessionsChangedListener(sessionsListener)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun readCurrentMediaState(context: Context): ExternalMediaState {
        val hasAccess = safeHasNotificationAccess(context)
        val controller = if (hasAccess) findBestExternalController(context) else null
        if (controller != null) {
            return readStateFromController(context, controller, hasAccess)
        }

        val audioActive = try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.isMusicActive == true
        } catch (_: Exception) {
            false
        }

        return ExternalMediaState(
            trackTitle = "",
            artist = "",
            sourceAppLabel = "",
            packageName = "",
            isPlaying = audioActive,
            hasActiveSession = audioActive,
            hasNotificationAccess = hasAccess
        )
    }

    private fun readStateFromController(
        context: Context,
        controller: MediaController,
        hasAccess: Boolean
    ): ExternalMediaState {
        val metadata = try {
            controller.metadata
        } catch (_: Exception) {
            null
        }
        val playbackState = try {
            controller.playbackState
        } catch (_: Exception) {
            null
        }

        val title = metadata?.let {
            it.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: it.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        }.orEmpty().trim()
        val artist = metadata?.let {
            it.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: it.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: it.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        }.orEmpty().trim()
        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val artUri = metadata?.let {
            it.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: it.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: it.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        }.orEmpty().trim()

        val artKey = "${controller.packageName}|$title|$artist|$artUri"
        val resolvedArt = resolveMetadataArtwork(context, metadata, artUri, artKey)

        val appLabel = resolveAppLabel(context, controller.packageName)
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING ||
            stateCode == PlaybackState.STATE_BUFFERING
        val extrapolatedPositionMs = if (playbackState != null) {
            computeExtrapolatedPositionMs(
                basePositionMs = playbackState.position,
                playbackSpeed = playbackState.playbackSpeed,
                lastUpdateElapsedMs = playbackState.lastPositionUpdateTime,
                isPlaying = stateCode == PlaybackState.STATE_PLAYING,
                nowElapsedMs = SystemClock.elapsedRealtime()
            )
        } else {
            0L
        }
        val actions = playbackState?.actions ?: 0L
        val canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L ||
            (playbackState != null && playbackState.position >= 0L)

        return ExternalMediaState(
            trackTitle = title,
            artist = artist,
            sourceAppLabel = appLabel,
            packageName = controller.packageName.orEmpty(),
            isPlaying = isPlaying,
            hasActiveSession = true,
            hasNotificationAccess = hasAccess,
            albumArt = resolvedArt,
            albumArtUri = artUri,
            positionMs = extrapolatedPositionMs,
            durationMs = durationMs,
            canSeek = canSeek
        )
    }

    fun togglePlayPause(context: Context): ExternalMediaState {
        val controller = resolveActionController(context)
        if (controller != null) {
            try {
                val state = controller.playbackState?.state
                val isPlaying = state == PlaybackState.STATE_PLAYING ||
                    state == PlaybackState.STATE_BUFFERING
                if (isPlaying) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
                return readCurrentMediaState(context)
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        return readCurrentMediaState(context)
    }

    fun skipToNext(context: Context): ExternalMediaState {
        val controller = resolveActionController(context)
        if (controller != null) {
            try {
                controller.transportControls.skipToNext()
                return readCurrentMediaState(context)
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        return readCurrentMediaState(context)
    }

    fun skipToPrevious(context: Context): ExternalMediaState {
        val controller = resolveActionController(context)
        if (controller != null) {
            try {
                controller.transportControls.skipToPrevious()
                return readCurrentMediaState(context)
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        return readCurrentMediaState(context)
    }

    fun rewind10Seconds(context: Context): ExternalMediaState {
        val controller = resolveActionController(context)
        if (controller != null) {
            try {
                val playbackState = controller.playbackState
                val actions = playbackState?.actions ?: 0L
                val canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L ||
                    (playbackState != null && playbackState.position >= 0L)
                if (canSeek && playbackState != null) {
                    val livePos = computeExtrapolatedPositionMs(
                        basePositionMs = playbackState.position,
                        playbackSpeed = playbackState.playbackSpeed,
                        lastUpdateElapsedMs = playbackState.lastPositionUpdateTime,
                        isPlaying = playbackState.state == PlaybackState.STATE_PLAYING,
                        nowElapsedMs = SystemClock.elapsedRealtime()
                    )
                    val target = computeRewindTargetMs(livePos, SEEK_STEP_MS)
                    controller.transportControls.seekTo(target)
                    return readCurrentMediaState(context)
                }
                if ((actions and PlaybackState.ACTION_REWIND) != 0L) {
                    controller.transportControls.rewind()
                    return readCurrentMediaState(context)
                }
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_REWIND)
        return readCurrentMediaState(context)
    }

    fun forward10Seconds(context: Context): ExternalMediaState {
        val controller = resolveActionController(context)
        if (controller != null) {
            try {
                val playbackState = controller.playbackState
                val actions = playbackState?.actions ?: 0L
                val durationMs = controller.metadata
                    ?.getLong(MediaMetadata.METADATA_KEY_DURATION)
                    ?.coerceAtLeast(0L)
                    ?: 0L
                val canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L ||
                    (playbackState != null && playbackState.position >= 0L)
                if (canSeek && playbackState != null) {
                    val livePos = computeExtrapolatedPositionMs(
                        basePositionMs = playbackState.position,
                        playbackSpeed = playbackState.playbackSpeed,
                        lastUpdateElapsedMs = playbackState.lastPositionUpdateTime,
                        isPlaying = playbackState.state == PlaybackState.STATE_PLAYING,
                        nowElapsedMs = SystemClock.elapsedRealtime()
                    )
                    val target = computeForwardTargetMs(livePos, durationMs, SEEK_STEP_MS)
                    controller.transportControls.seekTo(target)
                    return readCurrentMediaState(context)
                }
                if ((actions and PlaybackState.ACTION_FAST_FORWARD) != 0L) {
                    controller.transportControls.fastForward()
                    return readCurrentMediaState(context)
                }
            } catch (_: Exception) {
            }
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
        return readCurrentMediaState(context)
    }

    suspend fun loadArtworkBitmapFromUri(context: Context, uriString: String): ImageBitmap? {
        if (uriString.isBlank()) return null
        if (uriString == cachedArtKey && cachedArtBitmap != null) {
            return cachedArtBitmap
        }
        return withContext(Dispatchers.IO) {
            try {
                val rawBitmap = if (uriString.startsWith("http://", ignoreCase = true) ||
                    uriString.startsWith("https://", ignoreCase = true)
                ) {
                    val conn = (URL(uriString).openConnection() as? HttpURLConnection)?.apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                        doInput = true
                    } ?: return@withContext null
                    try {
                        conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    } finally {
                        conn.disconnect()
                    }
                } else {
                    decodeLocalUriBitmap(context, uriString)
                }
                val scaled = rawBitmap?.let { scaleArtworkBitmap(it) }?.asImageBitmap()
                if (scaled != null) {
                    cachedArtKey = uriString
                    cachedArtBitmap = scaled
                }
                scaled
            } catch (_: Exception) {
                null
            }
        }
    }

    internal fun computeExtrapolatedPositionMs(
        basePositionMs: Long,
        playbackSpeed: Float,
        lastUpdateElapsedMs: Long,
        isPlaying: Boolean,
        nowElapsedMs: Long
    ): Long {
        if (basePositionMs <= 0L && !isPlaying) return 0L
        val safeBase = basePositionMs.coerceAtLeast(0L)
        if (!isPlaying || lastUpdateElapsedMs <= 0L) return safeBase
        val delta = (nowElapsedMs - lastUpdateElapsedMs).coerceAtLeast(0L)
        val effectiveSpeed = if (playbackSpeed > 0f) playbackSpeed else 1.0f
        return (safeBase + (delta * effectiveSpeed).toLong()).coerceAtLeast(0L)
    }

    internal fun computeRewindTargetMs(currentPositionMs: Long, stepMs: Long = SEEK_STEP_MS): Long {
        return (currentPositionMs - stepMs).coerceAtLeast(0L)
    }

    internal fun computeForwardTargetMs(
        currentPositionMs: Long,
        durationMs: Long,
        stepMs: Long = SEEK_STEP_MS
    ): Long {
        val raw = (currentPositionMs.coerceAtLeast(0L) + stepMs).coerceAtLeast(0L)
        return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
    }

    private fun resolveMetadataArtwork(
        context: Context,
        metadata: MediaMetadata?,
        artUri: String,
        artKey: String
    ): ImageBitmap? {
        if (metadata == null) return null
        val embeddedBitmap = try {
            metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        } catch (_: Exception) {
            null
        }
        if (embeddedBitmap != null) {
            if (artKey == cachedArtKey && cachedArtBitmap != null) {
                return cachedArtBitmap
            }
            val scaled = scaleArtworkBitmap(embeddedBitmap).asImageBitmap()
            cachedArtKey = artKey
            cachedArtBitmap = scaled
            return scaled
        }

        if (artUri.isNotBlank() &&
            !artUri.startsWith("http://", ignoreCase = true) &&
            !artUri.startsWith("https://", ignoreCase = true)
        ) {
            if (artUri == cachedArtKey && cachedArtBitmap != null) {
                return cachedArtBitmap
            }
            val localBitmap = decodeLocalUriBitmap(context, artUri)
            if (localBitmap != null) {
                val scaled = scaleArtworkBitmap(localBitmap).asImageBitmap()
                cachedArtKey = artUri
                cachedArtBitmap = scaled
                return scaled
            }
        }
        return if (artUri.isNotBlank() && artUri == cachedArtKey) cachedArtBitmap else null
    }

    private fun decodeLocalUriBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleArtworkBitmap(bitmap: Bitmap): Bitmap {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        if (w <= MAX_ARTWORK_PX && h <= MAX_ARTWORK_PX) return bitmap
        val ratio = MAX_ARTWORK_PX.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun resolveActionController(context: Context): MediaController? {
        val active = if (safeHasNotificationAccess(context)) {
            findBestExternalController(context)
        } else {
            null
        }
        if (active != null) return active
        return lastControllerRef?.get()
    }

    private fun safeHasNotificationAccess(context: Context): Boolean {
        return try {
            OreoCompat.isNotificationListenerEnabled(context)
        } catch (_: Exception) {
            false
        }
    }

    private fun findBestExternalController(context: Context): MediaController? {
        return try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                ?: return null
            val listenerComponent = ComponentName(
                context,
                WhatsAppNotificationListenerService::class.java
            )
            val sessions = msm.getActiveSessions(listenerComponent)
                .filter { it.packageName != context.packageName }
            if (sessions.isEmpty()) {
                return null
            }

            val selected = sessions.firstOrNull { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PLAYING ||
                    state == PlaybackState.STATE_BUFFERING ||
                    state == PlaybackState.STATE_FAST_FORWARDING ||
                    state == PlaybackState.STATE_REWINDING ||
                    state == PlaybackState.STATE_SKIPPING_TO_NEXT ||
                    state == PlaybackState.STATE_SKIPPING_TO_PREVIOUS
            } ?: lastExternalPackage?.let { rememberedPkg ->
                sessions.firstOrNull { it.packageName == rememberedPkg }
            } ?: sessions.firstOrNull { controller ->
                val state = controller.playbackState?.state
                state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_STOPPED
            } ?: sessions.firstOrNull { controller ->
                controller.metadata != null
            } ?: sessions.firstOrNull()

            if (selected != null) {
                lastExternalPackage = selected.packageName
                lastControllerRef = WeakReference(selected)
            }
            selected
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val downTime = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(downTime, downTime + 25L, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Exception) {
        }
    }

    private fun resolveAppLabel(context: Context, packageName: String?): String {
        if (packageName.isNullOrBlank()) return ""
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
