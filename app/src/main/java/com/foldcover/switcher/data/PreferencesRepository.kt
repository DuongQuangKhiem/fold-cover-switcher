package com.foldcover.switcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fold_cover_prefs")

data class UserSettings(
    val preferredCoverStateId: Int? = null,
    val backend: ExecutionBackend = ExecutionBackend.AUTO,
    val isCoverForced: Boolean = false,
    val showSafetyNotification: Boolean = true,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val PREFERRED_COVER_STATE_ID = intPreferencesKey("preferred_cover_state_id")
        val EXECUTION_BACKEND = stringPreferencesKey("execution_backend")
        val IS_COVER_FORCED = booleanPreferencesKey("is_cover_forced")
        val SHOW_SAFETY_NOTIFICATION = booleanPreferencesKey("show_safety_notification")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val backendName = prefs[Keys.EXECUTION_BACKEND]
        val backend = ExecutionBackend.entries.firstOrNull { it.name == backendName }
            ?: ExecutionBackend.AUTO

        UserSettings(
            preferredCoverStateId = prefs[Keys.PREFERRED_COVER_STATE_ID],
            backend = backend,
            isCoverForced = prefs[Keys.IS_COVER_FORCED] ?: false,
            showSafetyNotification = prefs[Keys.SHOW_SAFETY_NOTIFICATION] ?: true,
        )
    }

    suspend fun getSnapshot(): UserSettings = settingsFlow.first()

    suspend fun setPreferredCoverStateId(stateId: Int?) {
        context.dataStore.edit { prefs ->
            if (stateId == null) {
                prefs.remove(Keys.PREFERRED_COVER_STATE_ID)
            } else {
                prefs[Keys.PREFERRED_COVER_STATE_ID] = stateId
            }
        }
    }

    suspend fun setBackend(backend: ExecutionBackend) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXECUTION_BACKEND] = backend.name
        }
    }

    suspend fun setCoverForced(forced: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_COVER_FORCED] = forced
        }
    }

    suspend fun setShowSafetyNotification(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_SAFETY_NOTIFICATION] = show
        }
    }
}
