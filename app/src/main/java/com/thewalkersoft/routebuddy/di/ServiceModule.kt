package com.thewalkersoft.routebuddy.di

import com.thewalkersoft.routebuddy.domain.service.IRouteOptimizer
import com.thewalkersoft.routebuddy.domain.service.RouteOptimizerService
import com.thewalkersoft.routebuddy.util.ConnectivityObserver
import com.thewalkersoft.routebuddy.util.NetworkConnectivityObserver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module binding services and utility observers to their implementations.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {

    @Binds
    @Singleton
    abstract fun bindRouteOptimizer(impl: RouteOptimizerService): IRouteOptimizer

    @Binds
    @Singleton
    abstract fun bindConnectivityObserver(impl: NetworkConnectivityObserver): ConnectivityObserver
}


