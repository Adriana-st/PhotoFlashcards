package ie.atu.photoflashcards.ui.navigation

import androidx.compose.runtime.Composable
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

// The app's navigation graph: every screen, its route, and where each button leads
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {

    // Reused by every route that has a {deckId} in it
    val deckIdArgument = navArgument(Screen.ARG_DECK_ID) { type = NavType.LongType }

    // Starts on Home. Onboarding will become the start on first launch once DataStore is added.
    NavHost(navController = navController, startDestination = Screen.Home.route) {

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onGetStarted = {
                    // Remove Onboarding from the back stack, so Back on Home closes the app
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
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
                deckId = deckId,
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
            val deckId = backStackEntry.arguments?.getLong(Screen.ARG_DECK_ID) ?: 0L
            val cardId = backStackEntry.arguments?.getLong(Screen.ARG_CARD_ID) ?: Screen.NEW_CARD
            AddEditCardScreen(
                deckId = deckId,
                cardId = cardId,
                onBack = { navController.popBackStack() },
                onTakePhoto = { navController.navigate(Screen.Camera.route) },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Screen.Camera.route) {
            CameraScreen(onBack = { navController.popBackStack() })
        }

        composable(route = Screen.Study.route, arguments = listOf(deckIdArgument)) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong(Screen.ARG_DECK_ID) ?: 0L
            StudyScreen(
                deckId = deckId,
                onBack = { navController.popBackStack() },
                onFinished = {
                    // Replace Study with Results, so Back from Results goes to the deck, not the finished session
                    navController.navigate(Screen.Results.createRoute(deckId)) {
                        popUpTo(Screen.Study.route) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.Results.route, arguments = listOf(deckIdArgument)) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong(Screen.ARG_DECK_ID) ?: 0L
            ResultsScreen(
                deckId = deckId,
                onDone = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}