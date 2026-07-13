package com.sukhendu.clipmatrix.media

import android.content.Context
import androidx.core.content.edit

internal object NotificationPreferences {
    private const val PREFS = "notification_preferences"
    private const val ENABLED = "enabled"
    private const val PACKAGES = "packages"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putBoolean(ENABLED, enabled) }
        NotificationState.onSettingsChanged?.invoke()
    }

    fun selected(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(PACKAGES, emptySet())
            .orEmpty()
            .toSet()

    fun save(context: Context, packages: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { putStringSet(PACKAGES, packages) }
        NotificationState.onSettingsChanged?.invoke()
    }
}

internal object NotificationState {
    var count = 0
        private set
    var urgent = false
        private set
    var onChange: ((count: Int, interrupt: Boolean, urgent: Boolean) -> Unit)? = null
    var onSettingsChanged: (() -> Unit)? = null

    fun update(value: Int, interrupt: Boolean, urgent: Boolean = false) {
        val changed = count != value || this.urgent != urgent
        count = value
        this.urgent = urgent
        if (changed || interrupt) onChange?.invoke(value, interrupt, urgent)
    }

}
