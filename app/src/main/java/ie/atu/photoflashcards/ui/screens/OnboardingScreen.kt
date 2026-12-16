package ie.atu.photoflashcards.ui.screens

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.reminders.ReminderNotifier
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

/**
 * Onboarding: what the app does, shown on the very first launch (and from Settings).
 * This part connects to OnboardingViewModel; OnboardingContent only draws.
 */
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val isFinished by viewModel.isFinished.collectAsStateWithLifecycle()

    // Once "seen" is saved, go to Home
    LaunchedEffect(isFinished) {
        if (isFinished) onGetStarted()
    }

    val context = LocalContext.current
    // Asks for notification permission (Android 13+). Whatever the answer, onboarding then finishes.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.finishOnboarding()
    }

    OnboardingContent(
        onGetStartedClick = {
            // The daily reminder is on by default, so this is when notifications are first needed
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderNotifier.canNotify(context)) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.finishOnboarding()
            }
        },
    )
}

@Composable
fun OnboardingContent(onGetStartedClick: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Illustration area
                Surface(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_image),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Text("Learn words from the world around you", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Snap photos of everyday things, turn them into flashcards in any language, " +
                        "and review them at the right time so they stick.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FeatureRow(R.drawable.ic_photo_camera, "Photograph objects to create cards")
                FeatureRow(R.drawable.ic_pan_tool, "Wave over the screen to reveal answers")
                FeatureRow(R.drawable.ic_notifications, "Get a daily reminder when cards are due")
                Button(onClick = onGetStartedClick, modifier = Modifier.fillMaxWidth()) {
                    Text("Get started")
                }
                Text(
                    text = "Camera and notification access is asked for only when you first need it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// An icon with one line of text
@Composable
private fun FeatureRow(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        OnboardingContent(onGetStartedClick = {})
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        OnboardingContent(onGetStartedClick = {})
    }
}
