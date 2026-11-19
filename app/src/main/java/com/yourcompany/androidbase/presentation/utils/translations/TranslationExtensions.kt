package com.yourcompany.androidbase.presentation.utils.translations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yourcompany.androidbase.core.translations.TranslationManager
import dagger.hilt.android.EntryPointAccessors

/**
 * Composable that provides [TranslationManager] from Hilt.
 */
@Composable
fun rememberTranslationManager(): TranslationManager {
    val context = LocalContext.current
    return remember {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            TranslationManagerEntryPoint::class.java
        )
        entryPoint.translationManager()
    }
}

/**
 * Extension to get a translated string.
 */
fun TranslationManager.string(key: String, default: String = key): String =
    getTranslation(key, default)
