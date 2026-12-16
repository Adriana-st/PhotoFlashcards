package ie.atu.photoflashcards.data

/**
 * The Leitner box system for spaced repetition.
 * Every card is in a box from 1 to 5. Knowing a card moves it up one box; not knowing it sends it back to box 1.
 * The higher the box, the longer until the card is shown again.
 */
object Leitner {
    const val FIRST_BOX = 1
    const val LAST_BOX = 5

    // Days until the next review for a card that has just moved into each box
    private val reviewIntervals = mapOf(1 to 1, 2 to 2, 3 to 4, 4 to 7, 5 to 14)

    fun daysUntilReview(box: Int): Int = reviewIntervals.getValue(box)

    // Returns the card after one answer: its new box and its new review date.
    // copy() keeps everything else (id, word, photo...) the same.
    fun review(card: Card, knewIt: Boolean, today: Long): Card {
        // minOf: a card already in the last box stays there
        val newBox = if (knewIt) minOf(card.box + 1, LAST_BOX) else FIRST_BOX
        return card.copy(box = newBox, nextReviewDate = today + daysUntilReview(newBox))
    }
}
