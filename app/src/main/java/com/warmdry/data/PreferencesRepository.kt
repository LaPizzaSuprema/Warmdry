package com.warmdry.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "warmdry_preferences")

/**
 * Repository para manejar las preferencias de la app con DataStore
 */
class PreferencesRepository(private val context: Context) {

    companion object {
        private val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
    }

    /**
     * Flow que emite true si el disclaimer ha sido aceptado
     */
    val disclaimerAccepted: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[DISCLAIMER_ACCEPTED] ?: false
        }

    /**
     * Marca el disclaimer como aceptado
     */
    suspend fun setDisclaimerAccepted() {
        context.dataStore.edit { preferences ->
            preferences[DISCLAIMER_ACCEPTED] = true
        }
    }

    /**
     * Resetea el disclaimer (para testing)
     */
    suspend fun resetDisclaimer() {
        context.dataStore.edit { preferences ->
            preferences[DISCLAIMER_ACCEPTED] = false
        }
    }
}
