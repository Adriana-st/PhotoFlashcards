package ie.atu.photoflashcards.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ie.atu.photoflashcards.MainActivity
import ie.atu.photoflashcards.R

// The text of the reminder, e.g. "You have 3 cards to review"
fun reminderText(dueCount: Int): String =
    if (dueCount == 1) "You have 1 card to review" else "You have $dueCount cards to review"

/**
 * Shows the daily study reminder as a notification.
 * Android 8+ needs a notification channel; the user can turn the channel off in the phone's settings.
 */
object ReminderNotifier {

    private const val CHANNEL_ID = "study_reminders"
    private const val NOTIFICATION_ID = 1

    // Safe to call every time the app starts: creating a channel that already exists does nothing
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A daily reminder when cards are due"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    // Whether the app may show notifications (permission on Android 13+, and not turned off by the user)
    fun canNotify(context: Context): Boolean {
        val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun show(context: Context, dueCount: Int) {
        // Checked right here as well, so a missing permission never crashes the worker
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        // Tapping the notification opens the app
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Time to study")
            .setContentText(reminderText(dueCount))
            .setContentIntent(openApp)
            .setAutoCancel(true) // disappears when tapped
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
