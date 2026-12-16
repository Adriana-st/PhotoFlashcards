package ie.atu.photoflashcards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.MainViewModel
import ie.atu.photoflashcards.ui.navigation.AppNavHost
import ie.atu.photoflashcards.ui.navigation.Screen
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

class MainActivity : ComponentActivity() {

    // by viewModels: the Activity's ViewModel, made by the app's factory. Kept across rotation.
    private val viewModel: MainViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            // Draw nothing until the settings are loaded, so the app never flashes the wrong theme or screen
            settings?.let { loaded ->
                // The Theme setting decides light or dark; System follows the phone
                val darkTheme = when (loaded.theme) {
                    ThemeSetting.SYSTEM -> isSystemInDarkTheme()
                    ThemeSetting.LIGHT -> false
                    ThemeSetting.DARK -> true
                }
                // Decided once at start-up: Onboarding on the very first launch, Home after that.
                // remember: keeps this choice, so finishing onboarding doesn't rebuild the navigation.
                val startDestination = remember {
                    if (loaded.onboardingSeen) Screen.Home.route else Screen.Onboarding.route
                }
                PhotoFlashcardsTheme(darkTheme = darkTheme) {
                    AppNavHost(startDestination = startDestination)
                }
            }
        }
    }
}
