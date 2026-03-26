package com.thewalkersoft.routebuddy.di

import com.thewalkersoft.routebuddy.domain.service.IRouteOptimizer
import com.thewalkersoft.routebuddy.domain.service.RouteOptimizerService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt module binding the route optimizer abstraction to its Nearest Neighbor implementation.
 *
 * Dependency Inversion: ViewModels depend on [IRouteOptimizer], not [RouteOptimizerService].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {

    @Binds
    abstract fun bindRouteOptimizer(impl: RouteOptimizerService): IRouteOptimizer
}

