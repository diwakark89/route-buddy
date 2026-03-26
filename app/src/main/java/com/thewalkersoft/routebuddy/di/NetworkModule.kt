package com.thewalkersoft.routebuddy.di

import com.thewalkersoft.routebuddy.data.remote.api.GeocodingApi
import com.thewalkersoft.routebuddy.data.remote.interceptor.RateLimitInterceptor
import com.thewalkersoft.routebuddy.data.repository.GeocodingRepository
import com.thewalkersoft.routebuddy.data.repository.GeocodingRepositoryImpl
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

/**
 * Hilt module providing network dependencies (OkHttp, Retrofit, Moshi, API interfaces).
 *
 * Single Responsibility: network object-graph wiring only.
 * NFR-2 (#27): only outbound call is LocationIQ geocoding.
 * NFR-3 (#28): [RateLimitInterceptor] enforces free-tier compliance.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val LOCATIONIQ_BASE_URL = "https://us1.locationiq.com/"

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(RateLimitInterceptor())
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl(LOCATIONIQ_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideGeocodingApi(retrofit: Retrofit): GeocodingApi {
        return retrofit.create(GeocodingApi::class.java)
    }
}

/**
 * Binds geocoding repository abstraction to implementation.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class GeocodingBindsModule {

    @Binds
    abstract fun bindGeocodingRepository(impl: GeocodingRepositoryImpl): GeocodingRepository
}

