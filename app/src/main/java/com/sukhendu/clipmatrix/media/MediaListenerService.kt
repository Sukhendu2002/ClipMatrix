package com.sukhendu.clipmatrix.media

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

internal object MusicState {
    var playing = false
        private set
    var onChange: (() -> Unit)? = null

    fun update(value: Boolean) {
        if (playing == value) return
        playing = value
        onChange?.invoke()
    }
}

class MediaListenerService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private val component by lazy { ComponentName(this, javaClass) }
    private val sessionManager by lazy { getSystemService(MediaSessionManager::class.java) }
    private var controllers = emptyList<MediaController>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) = updatePlayback()
        override fun onSessionDestroyed() = refreshSessions()
    }
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
        updateControllers(it.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        sessionManager.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        updateControllers(emptyList())
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        updateControllers(emptyList())
        super.onDestroy()
    }

    private fun refreshSessions() {
        updateControllers(runCatching { sessionManager.getActiveSessions(component) }.getOrDefault(emptyList()))
    }

    private fun updateControllers(active: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(controllerCallback) }
        controllers = active.filter { it.packageName in MUSIC_APPS }
        controllers.forEach { it.registerCallback(controllerCallback, handler) }
        updatePlayback()
    }

    private fun updatePlayback() {
        MusicState.update(controllers.any {
            it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
        })
    }

    private companion object {
        val MUSIC_APPS = setOf("com.google.android.apps.youtube.music", "com.spotify.music")
    }
}
