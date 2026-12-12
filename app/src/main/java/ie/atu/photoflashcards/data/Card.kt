package ie.atu.photoflashcards.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

// One flashcard. Stored in the "cards" table; every card belongs to one deck.
@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = Deck::class,
            parentColumns = ["id"],        // Deck.id
            childColumns = ["deckId"],     // Card.deckId
            onDelete = ForeignKey.CASCADE  // deleting a deck deletes its cards too
        )
    ],
    // Index on deckId: lets the database find a deck's cards quickly, without checking every card
    indices = [Index("deckId")]
)
data class Card(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deckId: Long,
    // The word in the language being learned
    val word: String,
    // The meaning in the user's own language
    val meaning: String,
    val pronunciation: String? = null,
    // Path to the photo file in the app's storage; null for a text card
    val photoPath: String? = null,
    // Leitner box: every card starts in box 1
    val box: Int = 1,
    // Day the card is next due, as a day number (LocalDate.toEpochDay()); new cards are due today
    val nextReviewDate: Long = LocalDate.now().toEpochDay(),
)