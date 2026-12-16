package ie.atu.photoflashcards.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// All database operations for decks
@Dao
interface DeckDao {

    // All decks A–Z. Flow: the Home screen updates by itself whenever a deck is added, renamed or deleted
    @Query("SELECT * FROM decks ORDER BY name ASC")
    fun getAllDecks(): Flow<List<Deck>>

    // Every deck A–Z with counts from its cards, for the Home screen.
    // LEFT JOIN keeps decks that have no cards yet (their counts are 0).
    // SUM(CASE ...) counts only the cards that match the condition.
    // COALESCE(..., 0) turns "no cards" (NULL) into 0.
    @Query(
        """
        SELECT decks.*,
            COUNT(cards.id) AS cardCount,
            COALESCE(SUM(CASE WHEN cards.nextReviewDate <= :today THEN 1 ELSE 0 END), 0) AS dueCount,
            COALESCE(SUM(CASE WHEN cards.box >= :learnedBox THEN 1 ELSE 0 END), 0) AS learnedCount
        FROM decks
        LEFT JOIN cards ON cards.deckId = decks.id
        GROUP BY decks.id
        ORDER BY decks.name ASC
        """
    )
    fun getAllDecksWithStats(today: Long, learnedBox: Int): Flow<List<DeckWithStats>>

    // One deck by its id; null if it doesn't exist (e.g. it was just deleted)
    @Query("SELECT * FROM decks WHERE id = :id")
    fun getDeck(id: Long): Flow<Deck?>

    // Returns the new deck's generated id
    @Insert
    suspend fun insert(deck: Deck): Long

    @Update
    suspend fun update(deck: Deck)

    // Its cards are deleted too, because of the CASCADE rule in Card
    @Delete
    suspend fun delete(deck: Deck)
}