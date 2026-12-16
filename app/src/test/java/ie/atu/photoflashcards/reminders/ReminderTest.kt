package ie.atu.photoflashcards.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

// Unit tests for the reminder's timing and text (no WorkManager or Android needed)
class ReminderTest {

    private val morning = LocalDateTime.of(2026, 12, 16, 9, 30)

    @Test
    fun reminderLaterToday_waitsUntilThen() {
        assertEquals(Duration.ofHours(9).plusMinutes(30), delayUntilNext(morning, hour = 19, minute = 0))
    }

    @Test
    fun reminderTimeAlreadyPassed_waitsUntilTomorrow() {
        assertEquals(Duration.ofHours(23), delayUntilNext(morning, hour = 8, minute = 30))
    }

    @Test
    fun reminderTimeIsRightNow_waitsAFullDay() {
        assertEquals(Duration.ofDays(1), delayUntilNext(morning, hour = 9, minute = 30))
    }

    @Test
    fun text_usesSingularForOneCard() {
        assertEquals("You have 1 card to review", reminderText(1))
        assertEquals("You have 5 cards to review", reminderText(5))
    }
}
