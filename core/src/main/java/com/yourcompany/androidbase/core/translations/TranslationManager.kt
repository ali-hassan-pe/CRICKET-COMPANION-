package com.yourcompany.androidbase.core.translations

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads translations from JSON files in assets/translations/.
 * Expects files: en.json, and optionally other locale codes (e.g. nl.json).
 * Language preference is stored in AppDataStore; fallback is system locale then "en".
 */
@Singleton
class TranslationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appDataStore: com.yourcompany.androidbase.core.datastore.AppDataStore
) {
    private val cache = mutableMapOf<String, JSONObject>()
    private val translationsDir = "translations"
    private val defaultLanguage = "en"

    init {
        loadFromAssets()
    }

    private fun loadFromAssets() {
        try {
            val files = context.assets.list(translationsDir)?.toList().orEmpty()
            files.filter { it.endsWith(".json") }.forEach { fileName ->
                val langCode = fileName.removeSuffix(".json")
                context.assets.open("$translationsDir/$fileName").use { input ->
                    val json = input.bufferedReader().readText()
                    cache[langCode] = JSONObject(json)
                }
            }
        } catch (e: Exception) {
            // No translations or read error; cache stays empty
        }
    }

    /**
     * Returns the translation for [key], or [default] if not found.
     * Uses current language from DataStore, then system locale, then "en".
     */
    fun getTranslation(key: String, default: String = key): String {
        val lang = appDataStore.getLanguageSync()
            ?: Locale.getDefault().language.take(2).ifEmpty { defaultLanguage }
        return cache[lang]?.optString(key, default) ?: cache[defaultLanguage]?.optString(key, default) ?: default
    }

    suspend fun setLanguage(languageCode: String) {
        appDataStore.setLanguage(languageCode)
    }
}
