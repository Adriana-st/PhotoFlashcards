package ie.atu.photoflashcards.fake

import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.data.FlashcardsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * A pretend repository for unit tests. Keeps decks and cards in memory lists instead of Room,
 * so ViewModel tests run fast on the computer without an emulator.
 * Works like a mock repository in a C# unit test.
 */
class FakeFlashcardsRepository : FlashcardsRepository {

    // MutableStateFlow: like a Room table, anyone watching gets the new list after every change
    private val decks = MutableStateFlow<List<Deck>>(listOf())
    private val cards = MutableStateFlow<List<Card>>(listOf())

    // Gives out ids 1, 2, 3... like Room's autoGenerate
    private var nextDeckId = 1L
    private var nextCardId = 1L

    // Decks

    override fun getAllDecks(): Flow<List<Deck>> =
        decks.map { list -> list.sortedBy { it.name } }

    // Same counts as the SQL query in DeckDao, worked out in Kotlin
    override fun getAllDecksWithStats(today: Long, learnedBox: Int): Flow<List<DeckWithStats>> =
        combine(decks, cards) { deckList, cardList ->
            deckList.sortedBy { it.name }.map { deck ->
                val deckCards = cardList.filter { it.deckId == deck.id }
                DeckWithStats(
                    deck = deck,
                    cardCount = deckCards.size,
                    dueCount = deckCards.count { it.nextReviewDate <= today },
                    learnedCount = deckCards.count { it.box >= learnedBox },
                )
            }
        }

    override fun getDeck(id: Long): Flow<Deck?> =
        decks.map { list -> list.find { it.id == id } }

    override suspend fun insertDeck(deck: Deck): Long {
        val id = nextDeckId++
        decks.update { it + deck.copy(id = id) }
        return id
    }

    override suspend fun updateDeck(deck: Deck) {
        decks.update { list -> list.map { if (it.id == deck.id) deck else it } }
    }

    // Also removes the deck's cards, like the CASCADE rule in Room
    override suspend fun deleteDeck(deck: Deck) {
        decks.update { list -> list.filterNot { it.id == deck.id } }
        cards.update { list -> list.filterNot { it.deckId == deck.id } }
    }

    // Cards

    override fun getCardsForDeck(deckId: Long): Flow<List<Card>> =
        cards.map { list -> list.filter { it.deckId == deckId }.sortedBy { it.word } }

    override fun getCard(id: Long): Flow<Card?> =
        cards.map { list -> list.find { it.id == id } }

    override suspend fun getDueCards(deckId: Long, today: Long): List<Card> =
        cards.value.filter { it.deckId == deckId && it.nextReviewDate <= today }

    override suspend fun countAllDueCards(today: Long): Int =
        cards.value.count { it.nextReviewDate <= today }

    override suspend fun insertCard(card: Card): Long {
        val id = nextCardId++
        cards.update { it + card.copy(id = id) }
        return id
    }

    override suspend fun updateCard(card: Card) {
        cards.update { list -> list.map { if (it.id == card.id) card else it } }
    }

    override suspend fun deleteCard(card: Card) {
        cards.update { list -> list.filterNot { it.id == card.id } }
    }

    override suspend fun resetAllProgress(today: Long) {
        cards.update { list -> list.map { it.copy(box = 1, nextReviewDate = today) } }
    }
}
