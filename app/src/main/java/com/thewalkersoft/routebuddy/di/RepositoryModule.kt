package com.thewalkersoft.routebuddy.di

import com.thewalkersoft.routebuddy.data.repository.StopRepository
import com.thewalkersoft.routebuddy.data.repository.StopRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt module binding repository abstractions to their implementations.
 *
 * Dependency Inversion: binds [StopRepository] interface to [StopRepositoryImpl].
 * Open/Closed: new repositories can be added as new @Binds methods.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindStopRepository(impl: StopRepositoryImpl): StopRepository
}

