package com.yourcompany.androidbase.data.remote.di

import com.yourcompany.androidbase.data.remote.repository.sample.SampleRepositoryImpl
import com.yourcompany.androidbase.domain.repository.sample.SampleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSampleRepository(impl: SampleRepositoryImpl): SampleRepository
}
