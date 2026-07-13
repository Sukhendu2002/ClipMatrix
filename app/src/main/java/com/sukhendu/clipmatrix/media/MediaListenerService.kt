package com.sukhendu.clipmatrix.media

import android.app.Notification
import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.sukhendu.clipmatrix.glyph.ClipMatrixPreferences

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
    private val eligibleNotifications = mutableMapOf<String, Long>()
    private val activeCalls = mutableSetOf<String>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) = updatePlayback()
        override fun onSessionDestroyed() = refreshSessions()
    }
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
        updateControllers(it.orEmpty())
    }
    private val preferencesChanged: () -> Unit = {
        handler.post { refreshSessions() }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationState.onSettingsChanged = ::refreshNotifications
        ClipMatrixPreferences.addListener(preferencesChanged)
        sessionManager.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
        refreshSessions()
        refreshNotifications()
    }

    override fun onNotificationPosted(notification: StatusBarNotification) {
        val callChanged = if (notification.notification.category == Notification.CATEGORY_CALL) {
            activeCalls.add(notification.key)
        } else {
            activeCalls.remove(notification.key)
        }
        if (!isEligible(notification)) {
            val removed = eligibleNotifications.remove(notification.key) != null
            if (removed || callChanged) publishNotifications(interrupt = callChanged)
            return
        }
        val previousPostTime = eligibleNotifications.put(notification.key, notification.postTime)
        NotificationState.update(
            eligibleNotifications.size,
            interrupt = previousPostTime != notification.postTime || callChanged,
            urgent = activeCalls.isNotEmpty(),
        )
    }

    override fun onNotificationRemoved(notification: StatusBarNotification) {
        val changed = eligibleNotifications.remove(notification.key) != null
        val callChanged = activeCalls.remove(notification.key)
        if (changed || callChanged) publishNotifications()
    }

    override fun onListenerDisconnected() {
        NotificationState.onSettingsChanged = null
        ClipMatrixPreferences.removeListener(preferencesChanged)
        eligibleNotifications.clear()
        activeCalls.clear()
        NotificationState.update(0, interrupt = false)
        sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        updateControllers(emptyList())
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        NotificationState.onSettingsChanged = null
        ClipMatrixPreferences.removeListener(preferencesChanged)
        eligibleNotifications.clear()
        activeCalls.clear()
        NotificationState.update(0, interrupt = false)
        sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        updateControllers(emptyList())
        super.onDestroy()
    }

    private fun refreshSessions() {
        updateControllers(runCatching { sessionManager.getActiveSessions(component) }.getOrDefault(emptyList()))
    }

    private fun refreshNotifications() {
        eligibleNotifications.clear()
        activeCalls.clear()
        val notifications = runCatching { activeNotifications.orEmpty() }.getOrDefault(emptyArray())
        notifications
            .filter { it.notification.category == Notification.CATEGORY_CALL }
            .mapTo(activeCalls, StatusBarNotification::getKey)
        notifications
            .filterTo(mutableListOf(), ::isEligible)
            .associateTo(eligibleNotifications) { it.key to it.postTime }
        publishNotifications()
    }

    private fun publishNotifications(interrupt: Boolean = false) {
        NotificationState.update(
            eligibleNotifications.size,
            interrupt = interrupt,
            urgent = activeCalls.isNotEmpty(),
        )
    }

    private fun isEligible(statusBarNotification: StatusBarNotification): Boolean {
        val notification = statusBarNotification.notification
        return NotificationPreferences.enabled(this) &&
            statusBarNotification.packageName in NotificationPreferences.selected(this) &&
            statusBarNotification.packageName != packageName &&
            notification.category != Notification.CATEGORY_TRANSPORT &&
            notification.flags and Notification.FLAG_ONGOING_EVENT == 0 &&
            notification.flags and Notification.FLAG_FOREGROUND_SERVICE == 0 &&
            notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
    }

    private fun updateControllers(active: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(controllerCallback) }
        val musicApps = ClipMatrixPreferences.musicApps(this)
        controllers = active.filter {
            ClipMatrixPreferences.musicEnabled(this) && it.packageName in musicApps
        }
        controllers.forEach { it.registerCallback(controllerCallback, handler) }
        updatePlayback()
    }

    private fun updatePlayback() {
        MusicState.update(controllers.any {
            it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
        })
    }

}
