package ie.atu.photoflashcards.data

import androidx.room.Embedded

/**
 * A deck together with numbers counted from its cards, for the Home screen.
 * Not a table: Room fills it from the query in DeckDao.getAllDecksWithStats().
 */
data class DeckWithStats(
    // @Embedded: the deck's own columns (id, name, language) go into this Deck object
    @Embedded val deck: Deck,
    val cardCount: Int,
    // Cards due today or earlier
    val dueCount: Int,
    // Cards that have reached LEARNED_BOX
    val learnedCount: Int,
) {
    // Share of learned cards, from 0.0 to 1.0, for the progress bar. A deck with no cards shows 0.
    val learnedFraction: Float
        get() = if (cardCount == 0) 0f else learnedCount.toFloat() / cardCount

    companion object {
        // A card counts as learned once it reaches the last Leitner box
        const val LEARNED_BOX = Leitner.LAST_BOX
    }
}
