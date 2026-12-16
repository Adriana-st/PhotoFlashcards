package ie.atu.photoflashcards.data

import kotlinx.coroutines.flow.Flow

// The real repository: passes every request to the Room DAOs ("offline" = data stays on the phone)
class OfflineFlashcardsRepository(
    private val deckDao: DeckDao,
    private val cardDao: CardDao,
) : FlashcardsRepository {

    override fun getAllDecks(): Flow<List<Deck>> = deckDao.getAllDecks()
    override fun getAllDecksWithStats(today: Long, learnedBox: Int): Flow<List<DeckWithStats>> =
        deckDao.getAllDecksWithStats(today, learnedBox)
    override fun getDeck(id: Long): Flow<Deck?> = deckDao.getDeck(id)
    override suspend fun insertDeck(deck: Deck): Long = deckDao.insert(deck)
    override suspend fun updateDeck(deck: Deck) = deckDao.update(deck)
    override suspend fun deleteDeck(deck: Deck) = deckDao.delete(deck)

    override fun getCardsForDeck(deckId: Long): Flow<List<Card>> = cardDao.getCardsForDeck(deckId)
    override fun getCard(id: Long): Flow<Card?> = cardDao.getCard(id)
    override suspend fun getDueCards(deckId: Long, today: Long): List<Card> = cardDao.getDueCards(deckId, today)
    override suspend fun countAllDueCards(today: Long): Int = cardDao.countAllDueCards(today)
    override suspend fun insertCard(card: Card): Long = cardDao.insert(card)
    override suspend fun updateCard(card: Card) = cardDao.update(card)
    override suspend fun deleteCard(card: Card) = cardDao.delete(card)
    override suspend fun resetAllProgress(today: Long) = cardDao.resetAllProgress(today)
}