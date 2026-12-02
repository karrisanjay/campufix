package com.example.campusfix.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "campusfix_prefs")

class PrefsRepo(private val context: Context) {

    private val onboardingKey = booleanPreferencesKey("onboarding_done")
    private val biometricKey = booleanPreferencesKey("biometric_enabled")


    val onboardingDone: Flow<Boolean> =
        context.dataStore.data.map { it[onboardingKey] ?: false }

    val biometricEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[biometricKey] ?: false }


    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[onboardingKey] = true }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[biometricKey] = enabled }
    }

    private fun draftKey(uid: String) = stringPreferencesKey("ticket_draft_json_$uid")

    fun draftJson(uid: String): Flow<String?> =
        context.dataStore.data.map { it[draftKey(uid)] }

    suspend fun saveDraftJson(uid: String, json: String?) {
        context.dataStore.edit { prefs ->
            val key = draftKey(uid)
            if (json == null) prefs.remove(key) else prefs[key] = json
        }
    }
}