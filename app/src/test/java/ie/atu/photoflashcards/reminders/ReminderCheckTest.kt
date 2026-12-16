package ie.atu.photoflashcards.reminders

import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.UserSettings
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.fake.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests for ReminderCheck: when the daily reminder is sent, and how many cards it mentions
class ReminderCheckTest {

    private val today = 100L
    private val cards = FakeFlashcardsRepository()

    private suspend fun addCards() {
        val deckId = cards.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        cards.insertCard(Card(deckId = deckId, word = "la taza", meaning = "cup", nextReviewDate = today))      // due
        cards.insertCard(Card(deckId = deckId, word = "el vaso", meaning = "glass", nextReviewDate = today - 3)) // overdue
        cards.insertCard(Card(deckId = deckId, word = "la mesa", meaning = "table", nextReviewDate = today + 2)) // not yet
    }

    @Test
    fun reminderOn_countsDueAndOverdueCards() = runTest {
        addCards()
        val check = ReminderCheck(FakeSettingsRepository(UserSettings(reminderEnabled = true)), cards)
        assertEquals(2, check.cardsToRemindAbout(today))
    }

    @Test
    fun reminderOff_sendsNothing() = runTest {
        addCards()
        val check = ReminderCheck(FakeSettingsRepository(UserSettings(reminderEnabled = false)), cards)
        assertEquals(0, check.cardsToRemindAbout(today))
    }

    @Test
    fun nothingDue_sendsNothing() = runTest {
        val check = ReminderCheck(FakeSettingsRepository(), cards)
        assertEquals(0, check.cardsToRemindAbout(today))
    }
}
