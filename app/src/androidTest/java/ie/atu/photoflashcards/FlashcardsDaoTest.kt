package ie.atu.photoflashcards

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.CardDao
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckDao
import ie.atu.photoflashcards.data.FlashcardsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

// Tests the DAOs against a real Room database that only exists in memory during each test
@RunWith(AndroidJUnit4::class)
class FlashcardsDaoTest {

    private lateinit var database: FlashcardsDatabase
    private lateinit var deckDao: DeckDao
    private lateinit var cardDao: CardDao

    private val today = LocalDate.now().toEpochDay()

    // Runs before every test: a fresh, empty database
    @Before
    fun createDatabase() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, FlashcardsDatabase::class.java)
            .allowMainThreadQueries() // fine in tests only; the real app never does this
            .build()
        deckDao = database.deckDao()
        cardDao = database.cardDao()
    }

    // Runs after every test
    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertDeck_andReadItBack() = runBlocking {
        val deckId = deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))

        val saved = deckDao.getDeck(deckId).first()
        assertEquals("Kitchen", saved?.name)
        assertEquals("Spanish", saved?.language)
    }

    @Test
    fun getAllDecks_returnsDecksSortedByName() = runBlocking {
        deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))
        deckDao.insert(Deck(name = "Greetings", language = "Ukrainian"))

        val names = deckDao.getAllDecks().first().map { it.name }
        assertEquals(listOf("Greetings", "Kitchen"), names)
    }

    @Test
    fun updateDeck_changesItsName() = runBlocking {
        val deckId = deckDao.insert(Deck(name = "Kitchn", language = "Spanish"))
        val deck = deckDao.getDeck(deckId).first()!!

        deckDao.update(deck.copy(name = "Kitchen"))

        assertEquals("Kitchen", deckDao.getDeck(deckId).first()?.name)
    }

    @Test
    fun insertUpdateAndDeleteCard() = runBlocking {
        val deckId = deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = cardDao.insert(Card(deckId = deckId, word = "la taza", meaning = "cup"))

        // Insert: the card is saved with its default values
        val card = cardDao.getCard(cardId).first()!!
        assertEquals("la taza", card.word)
        assertEquals(1, card.box)
        assertEquals(today, card.nextReviewDate)

        // Update
        cardDao.update(card.copy(meaning = "mug"))
        assertEquals("mug", cardDao.getCard(cardId).first()?.meaning)

        // Delete
        cardDao.delete(card)
        assertNull(cardDao.getCard(cardId).first())
    }

    @Test
    fun deletingDeck_alsoDeletesItsCards() = runBlocking {
        val deckId = deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))
        cardDao.insert(Card(deckId = deckId, word = "la taza", meaning = "cup"))
        cardDao.insert(Card(deckId = deckId, word = "la mesa", meaning = "table"))

        val deck = deckDao.getDeck(deckId).first()!!
        deckDao.delete(deck)

        // CASCADE: the deck's cards are gone too
        assertTrue(cardDao.getCardsForDeck(deckId).first().isEmpty())
    }

    @Test
    fun getDueCards_returnsOnlyCardsDueTodayOrEarlier() = runBlocking {
        val deckId = deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))
        cardDao.insert(Card(deckId = deckId, word = "la taza", meaning = "cup", nextReviewDate = today - 1))   // overdue
        cardDao.insert(Card(deckId = deckId, word = "la mesa", meaning = "table", nextReviewDate = today))     // due today
        cardDao.insert(Card(deckId = deckId, word = "la silla", meaning = "chair", nextReviewDate = today + 3)) // not yet

        val dueWords = cardDao.getDueCards(deckId, today).map { it.word }.sorted()
        assertEquals(listOf("la mesa", "la taza"), dueWords)
    }

    @Test
    fun countAllDueCards_countsAcrossAllDecks() = runBlocking {
        val kitchen = deckDao.insert(Deck(name = "Kitchen", language = "Spanish"))
        val greetings = deckDao.insert(Deck(name = "Greetings", language = "Ukrainian"))
        cardDao.insert(Card(deckId = kitchen, word = "la taza", meaning = "cup"))           // due today
        cardDao.insert(Card(deckId = greetings, word = "привіт", meaning = "hello"))        // due today
        cardDao.insert(Card(deckId = greetings, word = "дякую", meaning = "thank you", nextReviewDate = today + 2))

        assertEquals(2, cardDao.countAllDueCards(today))
    }
}