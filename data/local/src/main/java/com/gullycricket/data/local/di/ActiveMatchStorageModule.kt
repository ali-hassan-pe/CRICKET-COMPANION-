package com.gullycricket.data.local.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.gullycricket.data.local.activematch.ActiveMatchSerializer
import com.gullycricket.data.local.activematch.StoredActiveMatch
import com.gullycricket.domain.common.IoDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object ActiveMatchStorageModule {

    private const val ACTIVE_MATCH_FILE = "active_match.json"

    @Provides
    @Singleton
    fun provideActiveMatchDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): DataStore<StoredActiveMatch> = DataStoreFactory.create(
        serializer = ActiveMatchSerializer,
        // A damaged file can't be repaired, so start again with no unfinished match.
        corruptionHandler = ReplaceFileCorruptionHandler { ActiveMatchSerializer.defaultValue },
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.dataStoreFile(ACTIVE_MATCH_FILE) }
    )
}
