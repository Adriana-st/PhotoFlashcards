package ie.atu.photoflashcards

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import ie.atu.photoflashcards.reminders.ReminderWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Runs the real ReminderWorker once on the device, without waiting for WorkManager's schedule.
// TestListenableWorkerBuilder builds the worker directly, so doWork() can be called straight away.
@RunWith(AndroidJUnit4::class)
class ReminderWorkerTest {

    @Test
    fun reminderWorker_finishesSuccessfully() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<ReminderWorker>(context).build()

        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.success(), result)
    }
}
