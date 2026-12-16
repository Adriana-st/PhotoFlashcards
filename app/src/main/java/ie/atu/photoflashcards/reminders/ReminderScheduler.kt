package ie.atu.photoflashcards.reminders

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

// How long from now until the next hour:minute. If that time has already passed today, it's tomorrow.
fun delayUntilNext(now: LocalDateTime, hour: Int, minute: Int): Duration {
    var next = now.toLocalDate().atTime(hour, minute)
    if (!next.isAfter(now)) next = next.plusDays(1)
    return Duration.between(now, next)
}

/**
 * Schedules (or cancels) the daily reminder with WorkManager.
 * WorkManager keeps the job even if the app is closed or the phone restarts.
 */
class ReminderScheduler(private val context: Context) {

    fun update(enabled: Boolean, hour: Int, minute: Int) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            // The first run waits until the chosen time; after that it repeats every 24 hours
            .setInitialDelay(delayUntilNext(LocalDateTime.now(), hour, minute))
            // Don't run when the battery is low: a study reminder can wait
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()

        // Unique work: there is only ever one reminder job. CANCEL_AND_REENQUEUE replaces the old one,
        // so a new time takes effect straight away.
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    companion object {
        private const val WORK_NAME = "daily_study_reminder"
    }
}
