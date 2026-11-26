package com.gullycricket.di

import com.gullycricket.core.ui.LocalMatchTimeFormatter
import com.gullycricket.core.ui.MatchTimeFormatter
import com.gullycricket.domain.common.Clock
import com.gullycricket.domain.common.SystemTimeClock
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The clock that stamps finished matches, and how the Summary shows that time. */
@Module
@InstallIn(SingletonComponent::class)
abstract class SummaryModule {

    @Binds
    abstract fun bindClock(clock: SystemTimeClock): Clock

    @Binds
    abstract fun bindMatchTimeFormatter(formatter: LocalMatchTimeFormatter): MatchTimeFormatter
}
