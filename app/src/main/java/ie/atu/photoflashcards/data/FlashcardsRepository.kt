package ie.atu.photoflashcards.data

import kotlinx.coroutines.flow.Flow

// Everything the app can do with decks and cards. ViewModels only see this interface,
// so tests can swap in a fake repository without a real database.
interface FlashcardsRepository {
    // Decks
    fun getAllDecks(): Flow<List<Deck>>
    fun getAllDecksWithStats(today: Long, learnedBox: Int): Flow<List<DeckWithStats>>
    fun getDeck(id: Long): Flow<Deck?>
    suspend fun insertDeck(deck: Deck): Long
    suspend fun updateDeck(deck: Deck)
    suspend fun deleteDeck(deck: Deck)

    // Cards
    fun getCardsForDeck(deckId: Long): Flow<List<Card>>
    fun getCard(id: Long): Flow<Card?>
    suspend fun getDueCards(deckId: Long, today: Long): List<Card>
    suspend fun countAllDueCards(today: Long): Int
    suspend fun insertCard(card: Card): Long
    suspend fun updateCard(card: Card)
    suspend fun deleteCard(card: Card)
    suspend fun resetAllProgress(today: Long)
}