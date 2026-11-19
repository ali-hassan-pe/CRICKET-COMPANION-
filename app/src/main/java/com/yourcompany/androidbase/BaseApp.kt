package com.yourcompany.androidbase

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import com.yourcompany.androidbase.core.datastore.AppDataStore
import javax.inject.Inject

@HiltAndroidApp
class BaseApp : Application() {

    @Inject
    lateinit var appDataStore: AppDataStore

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        CoroutineScope(Dispatchers.IO).launch {
            if (appDataStore.getLanguageSync() == null) {
                appDataStore.setLanguage(java.util.Locale.getDefault().language.take(2).ifEmpty { "en" })
            }
        }
    }
}
