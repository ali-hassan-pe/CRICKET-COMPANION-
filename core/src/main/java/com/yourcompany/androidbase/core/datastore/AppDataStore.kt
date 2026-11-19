package com.yourcompany.androidbase.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore(name = "androidbase_datastore")

/**
 * Minimal DataStore for template. Extend with your own keys when building real features.
 */
class AppDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val SAMPLE_KEY = stringPreferencesKey("sample_key")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val sampleValue: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SAMPLE_KEY]
    }

    val language: Flow<String?> = context.dataStore.data.map { prefs -> prefs[LANGUAGE] }

    suspend fun setSampleValue(value: String) {
        context.dataStore.edit { it[SAMPLE_KEY] = value }
    }

    suspend fun setLanguage(value: String) {
        context.dataStore.edit { it[LANGUAGE] = value }
    }

    fun getLanguageSync(): String? = runBlocking {
        context.dataStore.data.map { it[LANGUAGE] }.first()
    }
}
