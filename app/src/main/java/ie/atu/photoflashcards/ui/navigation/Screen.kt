package ie.atu.photoflashcards.ui.navigation

/** Every screen in the app. Only IDs are passed between screens. */
sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Home : Screen("home")
    data object Settings : Screen("settings")
    data object Camera : Screen("camera")

    data object DeckDetail : Screen("deck/{deckId}") {
        fun createRoute(deckId: Long) = "deck/$deckId"
    }

    // cardId = NEW_CARD (-1) means "add a new card".
    data object AddEditCard : Screen("deck/{deckId}/card/{cardId}") {
        fun createRoute(deckId: Long, cardId: Long = NEW_CARD) = "deck/$deckId/card/$cardId"
    }

    data object Study : Screen("study/{deckId}") {
        fun createRoute(deckId: Long) = "study/$deckId"
    }

    data object Results : Screen("results/{deckId}") {
        fun createRoute(deckId: Long) = "results/$deckId"
    }

    companion object {
        const val ARG_DECK_ID = "deckId"
        const val ARG_CARD_ID = "cardId"
        const val NEW_CARD = -1L
        // Key under which the Camera screen hands the new photo's file path back to the card form
        const val RESULT_PHOTO_PATH = "photoPath"
    }
}