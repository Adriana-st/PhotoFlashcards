package ie.atu.photoflashcards.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ie.atu.photoflashcards.FlashcardsApplication
import java.time.LocalDate

/**
 * The background job WorkManager runs once a day at the reminder time.
 * It shows a notification only when cards are due (ReminderCheck decides).
 * CoroutineWorker: doWork is a suspend function, so it can read the database directly.
 */
class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as FlashcardsApplication).container
        val check = ReminderCheck(container.settingsRepository, container.flashcardsRepository)

        val dueCount = check.cardsToRemindAbout(LocalDate.now().toEpochDay())
        if (dueCount > 0) ReminderNotifier.show(applicationContext, dueCount)
        return Result.success()
    }
}
