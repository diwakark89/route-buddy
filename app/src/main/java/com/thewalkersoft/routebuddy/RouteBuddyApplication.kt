package com.thewalkersoft.routebuddy

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point for Hilt dependency injection.
 * Registered in AndroidManifest.xml via android:name=".RouteBuddyApplication".
 */
@HiltAndroidApp
class RouteBuddyApplication : Application()

