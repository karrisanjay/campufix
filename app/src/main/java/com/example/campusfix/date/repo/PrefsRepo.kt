package com.example.campusfix.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "campusfix_prefs")

/** Small local settings (first-run flag, later: language, biometric opt-in). */
class PrefsRepo(private val context: Context) {

    private val onboardingKey = booleanPreferencesKey("onboarding_done")

    val onboardingDone: Flow<Boolean> =
        context.dataStore.data.map { prefs -> prefs[onboardingKey] ?: false }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { prefs -> prefs[onboardingKey] = true }
    }
}