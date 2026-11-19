package com.yourcompany.androidbase.presentation.utils.translations

import com.yourcompany.androidbase.core.translations.TranslationManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TranslationManagerEntryPoint {
    fun translationManager(): TranslationManager
}
