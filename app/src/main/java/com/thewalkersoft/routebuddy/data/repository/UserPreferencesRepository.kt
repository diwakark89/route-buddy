package com.thewalkersoft.routebuddy.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thewalkersoft.routebuddy.domain.model.Point
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

/**
 * Repository for user preferences backed by Jetpack DataStore.
 *
 * Single Responsibility: FTUE/onboarding preference management.
 * Interface Segregation: separate from stop/geocoding repositories.
 */
@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        // Origin keys (TASK-004)
        val ORIGIN_LAT   = doublePreferencesKey("origin_lat")
        val ORIGIN_LNG   = doublePreferencesKey("origin_lng")
        val ORIGIN_LABEL = stringPreferencesKey("origin_label")
    }

    /** Emits true on very first app launch, false afterward. */
    val isFirstLaunch: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_FIRST_LAUNCH] ?: true
    }

    /** Mark onboarding as completed. */
    suspend fun setOnboardingComplete() {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_FIRST_LAUNCH] = false
        }
    }

    // ── Origin persistence (TASK-005, TASK-006, TASK-007) ───────────────

    /** Persist all three origin keys atomically (TASK-005). */
    suspend fun saveOrigin(point: Point) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ORIGIN_LAT]   = point.lat
            prefs[Keys.ORIGIN_LNG]   = point.lng
            prefs[Keys.ORIGIN_LABEL] = point.label
        }
    }

    /**
     * Return the persisted origin, or null if any key is absent (TASK-006).
     */
    suspend fun getOrigin(): Point? {
        val prefs = context.dataStore.data.first()
        val lat   = prefs[Keys.ORIGIN_LAT]   ?: return null
        val lng   = prefs[Keys.ORIGIN_LNG]   ?: return null
        val label = prefs[Keys.ORIGIN_LABEL] ?: return null
        return Point(lat = lat, lng = lng, label = label)
    }

    /** Remove all three origin keys atomically (TASK-007). */
    suspend fun clearOrigin() {
        context.dataStore.edit { prefs ->
            prefs -= Keys.ORIGIN_LAT
            prefs -= Keys.ORIGIN_LNG
            prefs -= Keys.ORIGIN_LABEL
        }
    }
}
