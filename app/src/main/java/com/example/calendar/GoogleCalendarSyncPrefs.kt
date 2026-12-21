package com.example.calendar

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GoogleCalendarSyncConfig(
    val isConnected: Boolean = false,
    val connectedEmail: String = "",
    val autoSyncEnabled: Boolean = true,
    val syncFamilyWorship: Boolean = true,
    val syncPersonalStudy: Boolean = true,
    val syncBibleReading: Boolean = true,
    val lastSyncedAtMillis: Long = 0L,
    val lastPushedCount: Int = 0,
    val lastImportedCount: Int = 0
)

class GoogleCalendarSyncPrefs(
    context: Context,
    private val uid: String = "default"
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "google_calendar_sync_prefs",
        Context.MODE_PRIVATE
    )

    private fun k(suffix: String): String = "${uid}_$suffix"

    private val _configFlow = MutableStateFlow(load())
    val configFlow: StateFlow<GoogleCalendarSyncConfig> = _configFlow.asStateFlow()

    fun load(): GoogleCalendarSyncConfig = GoogleCalendarSyncConfig(
        isConnected = prefs.getBoolean(k("connected"), false),
        connectedEmail = prefs.getString(k("email"), "") ?: "",
        autoSyncEnabled = prefs.getBoolean(k("auto_sync"), true),
        syncFamilyWorship = prefs.getBoolean(k("sync_family"), true),
        syncPersonalStudy = prefs.getBoolean(k("sync_personal"), true),
        syncBibleReading = prefs.getBoolean(k("sync_bible"), true),
        lastSyncedAtMillis = prefs.getLong(k("last_synced_ms"), 0L),
        lastPushedCount = prefs.getInt(k("last_pushed"), 0),
        lastImportedCount = prefs.getInt(k("last_imported"), 0)
    )

    fun save(transform: (GoogleCalendarSyncConfig) -> GoogleCalendarSyncConfig): GoogleCalendarSyncConfig {
        val updated = transform(load())
        prefs.edit()
            .putBoolean(k("connected"), updated.isConnected)
            .putString(k("email"), updated.connectedEmail)
            .putBoolean(k("auto_sync"), updated.autoSyncEnabled)
            .putBoolean(k("sync_family"), updated.syncFamilyWorship)
            .putBoolean(k("sync_personal"), updated.syncPersonalStudy)
            .putBoolean(k("sync_bible"), updated.syncBibleReading)
            .putLong(k("last_synced_ms"), updated.lastSyncedAtMillis)
            .putInt(k("last_pushed"), updated.lastPushedCount)
            .putInt(k("last_imported"), updated.lastImportedCount)
            .apply()
        _configFlow.value = updated
        return updated
    }

    fun disconnect(): GoogleCalendarSyncConfig = save {
        it.copy(
            isConnected = false,
            lastSyncedAtMillis = 0L,
            lastPushedCount = 0,
            lastImportedCount = 0
        )
    }
}
