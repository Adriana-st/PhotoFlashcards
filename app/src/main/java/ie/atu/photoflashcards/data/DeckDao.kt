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