package com.networkanalyzer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_preferences")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_DNS_SERVER = stringPreferencesKey("dns_server")
        private val KEY_SCAN_TYPE = stringPreferencesKey("scan_type")
        private val KEY_SPEED_METHOD = stringPreferencesKey("speed_method")
        private val KEY_LANGUAGE = stringPreferencesKey("language")
    }

    val dnsServer: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DNS_SERVER] ?: "8.8.8.8"
    }

    val scanType: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SCAN_TYPE] ?: "common"
    }

    val speedMethod: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SPEED_METHOD] ?: "direct"
    }

    val language: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LANGUAGE] ?: "system"
    }

    suspend fun setDnsServer(value: String) {
        context.dataStore.edit { prefs -> prefs[KEY_DNS_SERVER] = value }
    }

    suspend fun setScanType(value: String) {
        context.dataStore.edit { prefs -> prefs[KEY_SCAN_TYPE] = value }
    }

    suspend fun setSpeedMethod(value: String) {
        context.dataStore.edit { prefs -> prefs[KEY_SPEED_METHOD] = value }
    }

    suspend fun setLanguage(value: String) {
        context.dataStore.edit { prefs -> prefs[KEY_LANGUAGE] = value }
    }
}
