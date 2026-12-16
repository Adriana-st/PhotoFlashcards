package ie.atu.photoflashcards

import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Leitner
import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests for the Leitner box rules.
class LeitnerTest {

    private val today = 1_000L

    private fun cardInBox(box: Int) = Card(id = 1, deckId = 1, word = "la taza", meaning = "cup", box = box)

    @Test
    fun knewIt_movesUpOneBox_andWaitsLonger() {
        val result = Leitner.review(cardInBox(2), knewIt = true, today = today)
        assertEquals(3, result.box)
        assertEquals(today + 4, result.nextReviewDate) // box 3 = in 4 days
    }

    @Test
    fun didNotKnow_goesBackToBoxOne_dueTomorrow() {
        val result = Leitner.review(cardInBox(4), knewIt = false, today = today)
        assertEquals(1, result.box)
        assertEquals(today + 1, result.nextReviewDate)
    }

    @Test
    fun lastBox_staysInLastBox() {
        val result = Leitner.review(cardInBox(Leitner.LAST_BOX), knewIt = true, today = today)
        assertEquals(Leitner.LAST_BOX, result.box)
        assertEquals(today + 14, result.nextReviewDate)
    }

    @Test
    fun review_keepsTheRestOfTheCard() {
        val card = cardInBox(1).copy(photoPath = "cup.jpg", pronunciation = "lah TAH-thah")
        val result = Leitner.review(card, knewIt = true, today = today)
        assertEquals(card.copy(box = 2, nextReviewDate = today + 2), result)
    }
}
