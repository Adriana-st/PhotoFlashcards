package ie.atu.photoflashcards.ui

import ie.atu.photoflashcards.data.CardResult
import ie.atu.photoflashcards.ui.screens.moveText
import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests for the "what happens next" text on the Results screen
class MoveTextTest {

    private val today = 100L

    @Test
    fun knewIt_showsTheBoxChange() {
        val result = CardResult("la tetera", knewIt = true, oldBox = 2, newBox = 3, nextReviewDate = today + 4)
        assertEquals("Box 2 → 3 · in 4 days", moveText(result, today))
    }

    @Test
    fun didNotKnow_showsBackToBoxOneTomorrow() {
        val result = CardResult("la cuchara", knewIt = false, oldBox = 3, newBox = 1, nextReviewDate = today + 1)
        assertEquals("Back to Box 1 · tomorrow", moveText(result, today))
    }

    @Test
    fun lastBox_says_stays() {
        val result = CardResult("la taza", knewIt = true, oldBox = 5, newBox = 5, nextReviewDate = today + 14)
        assertEquals("Stays in Box 5 · in 14 days", moveText(result, today))
    }
}
