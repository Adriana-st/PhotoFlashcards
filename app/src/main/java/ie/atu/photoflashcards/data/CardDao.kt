package ie.atu.photoflashcards.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// All database operations for cards
@Dao
interface CardDao {

    // All cards in one deck, A–Z, for the Deck detail screen
    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY word ASC")
    fun getCardsForDeck(deckId: Long): Flow<List<Card>>

    // One card by its id, for the Edit card screen
    @Query("SELECT * FROM cards WHERE id = :id")
    fun getCard(id: Long): Flow<Card?>

    // Cards in a deck that are due today or earlier, for Study.
    // A one-off list (not Flow), so cards don't disappear mid-session as their dates are updated.
    @Query("SELECT * FROM cards WHERE deckId = :deckId AND nextReviewDate <= :today")
    suspend fun getDueCards(deckId: Long, today: Long): List<Card>

    // How many cards are due across all decks, for the daily reminder
    @Query("SELECT COUNT(*) FROM cards WHERE nextReviewDate <= :today")
    suspend fun countAllDueCards(today: Long): Int

    // Sends every card back to box 1, due today (Settings > Reset all study progress)
    @Query("UPDATE cards SET box = 1, nextReviewDate = :today")
    suspend fun resetAllProgress(today: Long)

    @Insert
    suspend fun insert(card: Card): Long

    @Update
    suspend fun update(card: Card)

    @Delete
    suspend fun delete(card: Card)
}