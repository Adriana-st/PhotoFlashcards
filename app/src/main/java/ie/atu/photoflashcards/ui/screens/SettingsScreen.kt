package ie.atu.photoflashcards.ui.screens

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.data.UserSettings
import ie.atu.photoflashcards.reminders.ReminderNotifier
import ie.atu.photoflashcards.sensors.SensorAvailability
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Settings screen. This part connects to SettingsViewModel; SettingsContent only draws.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onShowIntroduction: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showResetDialog by viewModel.showResetDialog.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Whether the app may show notifications. Checked again every time the screen comes back,
    // e.g. after the user turned notifications on in the phone's settings.
    var notificationsAllowed by remember { mutableStateOf(ReminderNotifier.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = ReminderNotifier.canNotify(context)
        onPauseOrDispose { }
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = ReminderNotifier.canNotify(context)
    }

    SettingsContent(
        uiState = uiState,
        onBack = onBack,
        onThemeChange = viewModel::setTheme,
        onReminderEnabledChange = { enabled ->
            viewModel.setReminderEnabled(enabled)
            // Switching the reminder on is when notifications are needed, so ask now (Android 13+)
            if (enabled && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onReminderTimeChange = viewModel::setReminderTime,
        onWaveToRevealChange = viewModel::setWaveToReveal,
        onShakeToShuffleChange = viewModel::setShakeToShuffle,
        onResetProgressClick = viewModel::askToResetProgress,
        onShowIntroductionClick = onShowIntroduction,
        snackbarHostState = snackbarHostState,
        notificationsAllowed = notificationsAllowed,
        // Opens this app's notification page in the phone's settings. Used after the user said no,
        // because Android then stops showing the permission question.
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
    )

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = viewModel::cancelReset,
            title = { Text("Reset all study progress?") },
            text = { Text("Every card goes back to Box 1 and is due today. Your decks and cards are kept.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetProgress()
                        scope.launch { snackbarHostState.showSnackbar("Study progress reset") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelReset) { Text("Cancel") } },
        )
    }
}

/**
 * Draws Settings from a SettingsUiState. No ViewModel, so previews and UI tests can use it.
 * One scrolling column, kept to a readable width on wide (landscape) screens.
 */
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeSetting) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (hour: Int, minute: Int) -> Unit,
    onWaveToRevealChange: (Boolean) -> Unit,
    onShakeToShuffleChange: (Boolean) -> Unit,
    onResetProgressClick: () -> Unit,
    onShowIntroductionClick: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    notificationsAllowed: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
) {
    val settings = uiState.settings
    val sensors = uiState.sensors
    // Whether the time picker is open. Only the screen needs this; rememberSaveable keeps it on rotation.
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionTitle("Appearance")
                Text("Theme", style = MaterialTheme.typography.bodyLarge)
                ThemeSelector(selected = settings.theme, onSelect = onThemeChange)

                SectionTitle("Daily reminder")
                SwitchRow(
                    title = "Remind me to study",
                    subtitle = "Sent once a day, only when cards are due",
                    checked = settings.reminderEnabled,
                    onCheckedChange = onReminderEnabledChange,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reminder time", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    // e.g. 19:00. "%02d": always two digits
                    TextButton(onClick = { showTimePicker = true }, enabled = settings.reminderEnabled) {
                        Text(String.format(Locale.ROOT, "%02d:%02d", settings.reminderHour, settings.reminderMinute))
                    }
                }
                // The reminder is on but Android won't let the app show it
                if (settings.reminderEnabled && !notificationsAllowed) {
                    Text(
                        text = "Notifications are off for Photo Flashcards, so the reminder can't be shown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onOpenNotificationSettings) { Text("Turn on notifications") }
                }

                SectionTitle("Sensors")
                // A switch only works when the phone has that sensor; the subtitle says which it is
                SwitchRow(
                    title = "Wave to reveal",
                    subtitle = "Proximity sensor · " + if (sensors.hasProximity) "available" else "not available on this device",
                    checked = settings.waveToReveal && sensors.hasProximity,
                    enabled = sensors.hasProximity,
                    onCheckedChange = onWaveToRevealChange,
                )
                SwitchRow(
                    title = "Shake to shuffle",
                    subtitle = "Accelerometer · " + if (sensors.hasAccelerometer) "available" else "not available on this device",
                    checked = settings.shakeToShuffle && sensors.hasAccelerometer,
                    enabled = sensors.hasAccelerometer,
                    onCheckedChange = onShakeToShuffleChange,
                )

                SectionTitle("Data")
                TextButton(onClick = onResetProgressClick) { Text("Reset all study progress") }
                TextButton(onClick = onShowIntroductionClick) { Text("Show the introduction again") }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
            onConfirm = { hour, minute ->
                showTimePicker = false
                onReminderTimeChange(hour, minute)
            },
            onDismiss = { showTimePicker = false },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp),
    )
}

// System / Light / Dark as one row of connected buttons; exactly one is selected
@Composable
private fun ThemeSelector(selected: ThemeSetting, onSelect: (ThemeSetting) -> Unit) {
    val options = listOf(ThemeSetting.SYSTEM to "System", ThemeSetting.LIGHT to "Light", ThemeSetting.DARK to "Dark")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (theme, label) ->
            SegmentedButton(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                // itemShape: rounds only the outer corners of the first and last button
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(label)
            }
        }
    }
}

// A setting with a title, a subtitle and a switch.
// toggleable(): the whole row is one switch for tapping and for TalkBack, not just the small switch.
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // onCheckedChange = null: the row above handles the tap
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

// Clock dialog for choosing the reminder time (24-hour)
@OptIn(ExperimentalMaterial3Api::class) // TimePicker is still marked experimental in Material 3
@Composable
private fun ReminderTimeDialog(
    hour: Int,
    minute: Int,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder time") },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private val previewState = SettingsUiState(
    settings = UserSettings(theme = ThemeSetting.SYSTEM),
    sensors = SensorAvailability(hasProximity = true, hasAccelerometer = false),
)

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        SettingsContent(previewState, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        SettingsContent(previewState, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
    }
}
