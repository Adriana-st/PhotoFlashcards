package ie.atu.photoflashcards.reminders

import ie.atu.photoflashcards.data.FlashcardsRepository
import ie.atu.photoflashcards.data.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Decides what the daily reminder should say: how many cards are due today.
 * 0 means no reminder (switched off in Settings, or nothing is due).
 * Kept apart from ReminderWorker so unit tests can check it with fake repositories.
 */
class ReminderCheck(
    private val settingsRepository: SettingsRepository,
    private val flashcardsRepository: FlashcardsRepository,
) {
    suspend fun cardsToRemindAbout(today: Long): Int {
        // The user may have switched the reminder off since it was scheduled
        if (!settingsRepository.settings.first().reminderEnabled) return 0
        return flashcardsRepository.countAllDueCards(today)
    }
}
