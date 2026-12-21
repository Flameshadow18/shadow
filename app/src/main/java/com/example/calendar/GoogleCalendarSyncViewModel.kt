package com.example.calendar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.StudySessionEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import com.example.ui.bible.BibleReadingItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class GoogleCalendarAgendaUiState(
    val isConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val syncFamilyWorship: Boolean = true,
    val syncPersonalStudy: Boolean = true,
    val syncBibleReading: Boolean = true,
    val lastSyncedAtMillis: Long = 0L,
    val lastPushedCount: Int = 0,
    val lastImportedCount: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val externalEventsByDate: Map<String, List<SyncedGoogleCalendarEvent>> = emptyMap(),
    val pendingConsentRequest: IntentSenderRequest? = null
)

class GoogleCalendarSyncViewModel(
    private val prefs: GoogleCalendarSyncPrefs,
    private val repository: GoogleCalendarSyncRepository = GoogleCalendarSyncRepository()
) : ViewModel() {

    private companion object {
        const val TAG = "GoogleCalSyncVM"
    }

    private data class SyncCallParams(
        val displayYear: Int,
        val displayMonthZero: Int,
        val familySessions: List<StudySessionEntity>,
        val personalSessions: List<StudySessionEntity>,
        val bibleReadings: List<BibleReadingItem>,
        val pushChanges: Boolean
    )

    private val _uiState = MutableStateFlow(initialStateFromPrefs())
    val uiState: StateFlow<GoogleCalendarAgendaUiState> = _uiState.asStateFlow()

    private var pendingSyncParams: SyncCallParams? = null
    private var lastAutoSyncAtMillis: Long = 0L

    private fun initialStateFromPrefs(): GoogleCalendarAgendaUiState {
        val cfg = prefs.load()
        return GoogleCalendarAgendaUiState(
            isConnected = cfg.isConnected,
            autoSyncEnabled = cfg.autoSyncEnabled,
            syncFamilyWorship = cfg.syncFamilyWorship,
            syncPersonalStudy = cfg.syncPersonalStudy,
            syncBibleReading = cfg.syncBibleReading,
            lastSyncedAtMillis = cfg.lastSyncedAtMillis,
            lastPushedCount = cfg.lastPushedCount,
            lastImportedCount = cfg.lastImportedCount
        )
    }

    fun connectOrSyncNow(
        context: Context,
        displayYear: Int,
        displayMonthZero: Int,
        familySessions: List<StudySessionEntity>,
        personalSessions: List<StudySessionEntity>,
        bibleReadings: List<BibleReadingItem>
    ) {
        if (_uiState.value.isSyncing) return
        val params = SyncCallParams(
            displayYear = displayYear,
            displayMonthZero = displayMonthZero,
            familySessions = familySessions,
            personalSessions = personalSessions,
            bibleReadings = bibleReadings,
            pushChanges = true
        )
        pendingSyncParams = params
        startAuthorizationAndSync(context, params, showUserMessages = true)
    }

    fun syncForMonthIfConnected(
        context: Context,
        displayYear: Int,
        displayMonthZero: Int,
        familySessions: List<StudySessionEntity>,
        personalSessions: List<StudySessionEntity>,
        bibleReadings: List<BibleReadingItem>,
        pushChanges: Boolean = prefs.load().autoSyncEnabled
    ) {
        val cfg = prefs.load()
        if (!cfg.isConnected || _uiState.value.isSyncing) return
        val now = System.currentTimeMillis()
        if (pushChanges && now - lastAutoSyncAtMillis < 12_000L && _uiState.value.externalEventsByDate.isNotEmpty()) {
            return
        }
        val params = SyncCallParams(
            displayYear = displayYear,
            displayMonthZero = displayMonthZero,
            familySessions = familySessions,
            personalSessions = personalSessions,
            bibleReadings = bibleReadings,
            pushChanges = pushChanges
        )
        pendingSyncParams = params
        startAuthorizationAndSync(context, params, showUserMessages = false)
    }

    fun onConsentLaunched() {
        _uiState.update { it.copy(pendingConsentRequest = null) }
    }

    fun onConsentResult(
        context: Context,
        resultCode: Int,
        data: Intent?,
        displayYear: Int,
        displayMonthZero: Int,
        familySessions: List<StudySessionEntity>,
        personalSessions: List<StudySessionEntity>,
        bibleReadings: List<BibleReadingItem>
    ) {
        val lang = LanguagePreferences.getLanguage(context)
        val params = pendingSyncParams ?: SyncCallParams(
            displayYear = displayYear,
            displayMonthZero = displayMonthZero,
            familySessions = familySessions,
            personalSessions = personalSessions,
            bibleReadings = bibleReadings,
            pushChanges = true
        )
        pendingSyncParams = null

        if (resultCode != Activity.RESULT_OK) {
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    pendingConsentRequest = null,
                    errorMessage = txt(
                        "Autorisation Google Agenda annulée.",
                        "Google Calendar authorization cancelled.",
                        "Autorización de Google Calendar cancelada.",
                        lang
                    )
                )
            }
            return
        }

        when (val outcome = GoogleCalendarAuthManager.parseResolutionResult(context, data, lang)) {
            is CalendarTokenOutcome.Authorized -> {
                executeSyncWithToken(
                    context = context,
                    accessToken = outcome.accessToken,
                    params = params,
                    lang = lang,
                    showUserMessages = true
                )
            }
            is CalendarTokenOutcome.Cancelled -> {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        pendingConsentRequest = null,
                        errorMessage = outcome.message
                    )
                }
            }
            is CalendarTokenOutcome.Error -> {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        pendingConsentRequest = null,
                        errorMessage = outcome.message
                    )
                }
            }
            is CalendarTokenOutcome.NeedsResolution -> {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        pendingConsentRequest = outcome.intentSenderRequest
                    )
                }
            }
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        val updated = prefs.save { it.copy(autoSyncEnabled = enabled) }
        _uiState.update { it.copy(autoSyncEnabled = updated.autoSyncEnabled) }
    }

    fun setSyncFamilyWorship(enabled: Boolean) {
        val updated = prefs.save { it.copy(syncFamilyWorship = enabled) }
        _uiState.update { it.copy(syncFamilyWorship = updated.syncFamilyWorship) }
    }

    fun setSyncPersonalStudy(enabled: Boolean) {
        val updated = prefs.save { it.copy(syncPersonalStudy = enabled) }
        _uiState.update { it.copy(syncPersonalStudy = updated.syncPersonalStudy) }
    }

    fun setSyncBibleReading(enabled: Boolean) {
        val updated = prefs.save { it.copy(syncBibleReading = enabled) }
        _uiState.update { it.copy(syncBibleReading = updated.syncBibleReading) }
    }

    fun disconnect(lang: AppLanguage = LanguagePreferences.currentLanguage) {
        val updated = prefs.disconnect()
        _uiState.update {
            it.copy(
                isConnected = updated.isConnected,
                isSyncing = false,
                lastSyncedAtMillis = 0L,
                lastPushedCount = 0,
                lastImportedCount = 0,
                externalEventsByDate = emptyMap(),
                errorMessage = null,
                statusMessage = txt(
                    "Synchronisation Google Agenda déconnectée.",
                    "Google Calendar sync disconnected.",
                    "Sincronización con Google Calendar desconectada.",
                    lang
                )
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun startAuthorizationAndSync(
        context: Context,
        params: SyncCallParams,
        showUserMessages: Boolean
    ) {
        val lang = LanguagePreferences.getLanguage(context)
        _uiState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            try {
                when (val authOutcome = GoogleCalendarAuthManager.authorizeCalendarAccess(context, lang)) {
                    is CalendarTokenOutcome.Authorized -> {
                        executeSyncWithToken(
                            context = context,
                            accessToken = authOutcome.accessToken,
                            params = params,
                            lang = lang,
                            showUserMessages = showUserMessages
                        )
                    }
                    is CalendarTokenOutcome.NeedsResolution -> {
                        if (showUserMessages) {
                            _uiState.update {
                                it.copy(
                                    isSyncing = false,
                                    pendingConsentRequest = authOutcome.intentSenderRequest
                                )
                            }
                        } else {
                            // Ne pas interrompre la navigation avec un dialogue inattendu lors d'une synchro auto en arrière-plan
                            _uiState.update { it.copy(isSyncing = false) }
                        }
                    }
                    is CalendarTokenOutcome.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                isSyncing = false,
                                errorMessage = if (showUserMessages) authOutcome.message else null
                            )
                        }
                    }
                    is CalendarTokenOutcome.Error -> {
                        _uiState.update {
                            it.copy(
                                isSyncing = false,
                                errorMessage = if (showUserMessages) authOutcome.message else null
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Calendar auth initiation failed", e)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = if (showUserMessages) e.localizedMessage else null
                    )
                }
            }
        }
    }

    private fun executeSyncWithToken(
        context: Context,
        accessToken: String,
        params: SyncCallParams,
        lang: AppLanguage,
        showUserMessages: Boolean
    ) {
        _uiState.update { it.copy(isSyncing = true, pendingConsentRequest = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val syncConfig = prefs.load()
                val scheduleConfig = GoogleCalendarSyncRepository.loadScheduleConfig(context)
                val result = repository.syncWithGoogleCalendar(
                    accessToken = accessToken,
                    displayYear = params.displayYear,
                    displayMonthZero = params.displayMonthZero,
                    syncConfig = syncConfig,
                    scheduleConfig = scheduleConfig,
                    familySessions = params.familySessions,
                    personalSessions = params.personalSessions,
                    bibleReadings = params.bibleReadings,
                    lang = lang,
                    pushChanges = params.pushChanges
                )
                lastAutoSyncAtMillis = result.syncedAtMillis
                val pushedTotal = result.createdCount + result.updatedCount
                val savedCfg = prefs.save {
                    it.copy(
                        isConnected = true,
                        lastSyncedAtMillis = result.syncedAtMillis,
                        lastPushedCount = pushedTotal,
                        lastImportedCount = result.externalCount
                    )
                }
                val summaryMsg = if (showUserMessages) {
                    txt(
                        "Google Agenda synchronisé : ${result.createdCount} ajouté(s), ${result.updatedCount} mis à jour, ${result.externalCount} événement(s) importé(s).",
                        "Google Calendar synced: ${result.createdCount} added, ${result.updatedCount} updated, ${result.externalCount} event(s) imported.",
                        "Google Calendar sincronizado: ${result.createdCount} añadido(s), ${result.updatedCount} actualizado(s), ${result.externalCount} evento(s) importado(s).",
                        lang
                    )
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        isConnected = savedCfg.isConnected,
                        isSyncing = false,
                        lastSyncedAtMillis = savedCfg.lastSyncedAtMillis,
                        lastPushedCount = savedCfg.lastPushedCount,
                        lastImportedCount = savedCfg.lastImportedCount,
                        externalEventsByDate = result.externalEventsByDate,
                        statusMessage = summaryMsg,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                Log.e(TAG, "Google Calendar API HTTP ${e.code()}", e)
                val msg = when (e.code()) {
                    401, 403 -> txt(
                        "Accès Google Agenda refusé ou expiré. Reconnectez Google Agenda.",
                        "Google Calendar access denied or expired. Reconnect Google Calendar.",
                        "Acceso a Google Calendar denegado o expirado. Vuelve a conectar Google Calendar.",
                        lang
                    )
                    else -> txt(
                        "Erreur Google Agenda (HTTP ${e.code()}).",
                        "Google Calendar error (HTTP ${e.code()}).",
                        "Error de Google Calendar (HTTP ${e.code()}).",
                        lang
                    )
                }
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = if (showUserMessages) msg else null
                    )
                }
            } catch (e: IOException) {
                Log.w(TAG, "Network error syncing Google Calendar", e)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = if (showUserMessages) {
                            txt(
                                "Connexion réseau requise pour synchroniser Google Agenda.",
                                "Network connection required to sync Google Calendar.",
                                "Se requiere conexión de red para sincronizar Google Calendar.",
                                lang
                            )
                        } else null
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error syncing Google Calendar", e)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = if (showUserMessages) {
                            e.localizedMessage ?: txt(
                                "Échec de la synchronisation Google Agenda.",
                                "Google Calendar sync failed.",
                                "Error al sincronizar Google Calendar.",
                                lang
                            )
                        } else null
                    )
                }
            }
        }
    }
}

class GoogleCalendarSyncViewModelFactory(
    private val context: Context,
    private val uid: String = "default"
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GoogleCalendarSyncViewModel::class.java)) {
            return GoogleCalendarSyncViewModel(
                prefs = GoogleCalendarSyncPrefs(context.applicationContext, uid)
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
