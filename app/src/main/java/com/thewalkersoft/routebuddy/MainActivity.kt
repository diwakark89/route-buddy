package com.thewalkersoft.routebuddy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.thewalkersoft.routebuddy.data.repository.UserPreferencesRepository
import com.thewalkersoft.routebuddy.ui.screen.MainScreen
import com.thewalkersoft.routebuddy.ui.theme.RouteBuddyTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RouteBuddyTheme {
                MainScreen(
                    userPreferencesRepository = userPreferencesRepository
                )
            }
        }
    }
}
