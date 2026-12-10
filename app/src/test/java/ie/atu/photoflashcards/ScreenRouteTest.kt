package ie.atu.photoflashcards

import ie.atu.photoflashcards.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

// Checks that each route helper builds the exact string NavHost expects
class ScreenRouteTest {

    @Test
    fun deckDetailRoute_containsDeckId() {
        assertEquals("deck/5", Screen.DeckDetail.createRoute(5L))
    }

    @Test
    fun addCardRoute_usesNewCardId() {
        // No cardId given, so it should default to NEW_CARD (-1)
        assertEquals("deck/3/card/-1", Screen.AddEditCard.createRoute(3L))
    }

    @Test
    fun editCardRoute_containsBothIds() {
        assertEquals("deck/3/card/42", Screen.AddEditCard.createRoute(3L, 42L))
    }

    @Test
    fun studyAndResultsRoutes_containDeckId() {
        assertEquals("study/7", Screen.Study.createRoute(7L))
        assertEquals("results/7", Screen.Results.createRoute(7L))
    }
}