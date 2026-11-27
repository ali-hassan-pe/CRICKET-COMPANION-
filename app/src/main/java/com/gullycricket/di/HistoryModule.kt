package com.gullycricket.di

import com.gullycricket.core.ui.LocalMatchDayFormatter
import com.gullycricket.core.ui.MatchDayFormatter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** How Match History shows when each match finished ("Today, 4:45 PM"). */
@Module
@InstallIn(SingletonComponent::class)
abstract class HistoryModule {

    @Binds
    abstract fun bindMatchDayFormatter(formatter: LocalMatchDayFormatter): MatchDayFormatter
}
