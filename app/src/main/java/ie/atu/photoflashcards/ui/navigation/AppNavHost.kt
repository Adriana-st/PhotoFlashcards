package ie.atu.photoflashcards.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ie.atu.photoflashcards.ui.screens.AddEditCardScreen
import ie.atu.photoflashcards.ui.screens.CameraScreen
import ie.atu.photoflashcards.ui.screens.DeckDetailScreen
import ie.atu.photoflashcards.ui.screens.HomeScreen
import ie.atu.photoflashcards.ui.screens.OnboardingScreen
import ie.atu.photoflashcards.ui.screens.ResultsScreen
import ie.atu.photoflashcards.ui.screens.SettingsScreen
import ie.atu.photoflashcards.ui.screens.StudyScreen

// The app's navigation graph: every screen, its route, and where each button leads.
// startDestination: Onboarding on the very first launch, Home after that (MainActivity decides).
@Composable
fun AppNavHost(
    startDestination: String = Screen.Home.route,
    navController: NavHostController = rememberNavController(),
) {

    // Reused by every route that has a {deckId} in it
    val deckIdArgument = navArgument(Screen.ARG_DECK_ID) { type = NavType.LongType }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onGetStarted = {
                    // Clear the whole back stack and start fresh on Home, so Back on Home closes the app.
                    // (Onboarding can also be opened from Settings, so it isn't always the first screen.)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onDeckClick = { deckId -> navController.navigate(Screen.DeckDetail.createRoute(deckId)) },
                onStudyClick = { deckId -> navController.navigate(Screen.Study.createRoute(deckId)) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(route = Screen.DeckDetail.route, arguments = listOf(deckIdArgument)) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong(Screen.ARG_DECK_ID) ?: 0L
            DeckDetailScreen(
                onBack = { navController.popBackStack() },
                onAddCard = { navController.navigate(Screen.AddEditCard.createRoute(deckId)) },
                onCardClick = { cardId -> navController.navigate(Screen.AddEditCard.createRoute(deckId, cardId)) },
                onStudy = { navController.navigate(Screen.Study.createRoute(deckId)) }
            )
        }

        composable(
            route = Screen.AddEditCard.route,
            arguments = listOf(
                deckIdArgument,
                navArgument(Screen.ARG_CARD_ID) { type = NavType.LongType }
            )
        ) { backStackEntry ->
            // A photo handed back by the Camera screen arrives in this screen's back stack entry.
            // getStateFlow: watch it, so the form gets the photo as soon as the Camera screen closes.
            val newPhotoPath by backStackEntry.savedStateHandle
                .getStateFlow<String?>(Screen.RESULT_PHOTO_PATH, null)
                .collectAsStateWithLifecycle()
            // The ViewModel reads deckId and cardId itself, from its own SavedStateHandle
            AddEditCardScreen(
                newPhotoPath = newPhotoPath,
                onNewPhotoHandled = { backStackEntry.savedStateHandle[Screen.RESULT_PHOTO_PATH] = null },
                onBack = { navController.popBackStack() },
                onTakePhoto = { navController.navigate(Screen.Camera.route) },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(
                onBack = { navController.popBackStack() },
                onPhotoTaken = { path ->
                    // Hand the photo to the screen below (the card form) through its back stack entry, then go back
                    navController.previousBackStackEntry?.savedStateHandle?.set(Screen.RESULT_PHOTO_PATH, path)
                    navController.popBackStack()
                },
            )
        }

        composable(route = Screen.Study.route, arguments = listOf(deckIdArgument)) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong(Screen.ARG_DECK_ID) ?: 0L
            StudyScreen(
                onBack = { navController.popBackStack() },
                onFinished = {
                    // Replace Study with Results, so Back from Results goes to the deck, not the finished session
                    navController.navigate(Screen.Results.createRoute(deckId)) {
                        popUpTo(Screen.Study.route) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.Results.route, arguments = listOf(deckIdArgument)) {
            ResultsScreen(
                // Close: back to the deck (Study was already removed from the back stack)
                onClose = { navController.popBackStack() },
                // Back to decks: straight to Home, removing the deck screen too
                onBackToDecks = { navController.popBackStack(Screen.Home.route, inclusive = false) },
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onShowIntroduction = { navController.navigate(Screen.Onboarding.route) },
            )
        }
    }
}