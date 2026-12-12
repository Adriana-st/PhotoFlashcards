package ie.atu.photoflashcards.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// One deck of cards, for example "Kitchen" in Spanish. Stored in the "decks" table.
@Entity(tableName = "decks")
data class Deck(
    // id = 0 tells Room "no id yet": Room generates the real id (1, 2, 3...) when the deck is inserted
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    // The language the user is learning in this deck, typed in by the user
    val language: String,
)