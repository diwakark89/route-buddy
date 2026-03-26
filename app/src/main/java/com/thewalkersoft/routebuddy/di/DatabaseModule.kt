package com.thewalkersoft.routebuddy.di

import android.content.Context
import androidx.room.Room
import com.thewalkersoft.routebuddy.data.local.dao.StopDao
import com.thewalkersoft.routebuddy.data.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module providing Room database and DAO singletons.
 *
 * Single Responsibility: database object-graph wiring only.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "routebuddy_database"
        ).build()
    }

    @Provides
    fun provideStopDao(database: AppDatabase): StopDao {
        return database.stopDao()
    }
}

