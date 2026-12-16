package ie.atu.photoflashcards.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.sensors.StudySensorEffect
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.CardPhoto
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

// Screens at least this wide (e.g. a phone in landscape) show the prompt and the answer side by side
private val TWO_PANE_MIN_WIDTH = 600.dp

/**
 * Study screen: one due card at a time. The user sees the prompt, reveals the answer,
 * then says whether they knew it. This part connects to StudyViewModel; StudyContent only draws.
 */
@Composable
fun StudyScreen(
    onBack: () -> Unit,
    onFinished: () -> Unit,
    viewModel: StudyViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // When the last answer has been saved, go to Results (runs on the main thread when isFinished changes)
    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) onFinished()
    }

    // Wave over the phone to reveal, shake to shuffle (only registered when switched on)
    StudySensorEffect(
        waveEnabled = uiState.waveToReveal,
        shakeEnabled = uiState.shakeToShuffle,
        onWave = viewModel::onWave,
        onShake = viewModel::onShake,
    )

    StudyContent(
        uiState = uiState,
        onClose = onBack,
        onRevealClick = viewModel::revealAnswer,
        onShuffleClick = viewModel::shuffle,
        onAnswer = viewModel::answer,
    )
}

/**
 * Draws the study session from a StudyUiState. No ViewModel, so previews and UI tests can use it.
 * The buttons sit in the bottom bar, so they are always on screen, also in landscape.
 */
@Composable
fun StudyContent(
    uiState: StudyUiState,
    onClose: () -> Unit,
    onRevealClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onAnswer: (knewIt: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val deck = uiState.deck
    val card = uiState.currentCard

    // A short message after each shuffle, so a shake gives visible feedback
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.shuffleCount) {
        if (uiState.shuffleCount > 0) snackbarHostState.showSnackbar("Cards shuffled")
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (deck == null) "Study" else "${deck.name} · ${deck.language}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    // Leaving early is fine: every answer so far is already saved
                    IconButton(onClick = onClose) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "End session")
                    }
                },
                actions = {
                    if (card != null) {
                        // e.g. "1 / 8"
                        Text(
                            text = "${uiState.currentIndex + 1} / ${uiState.cards.size}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (card != null) {
                StudyButtons(uiState, onRevealClick, onShuffleClick, onAnswer)
            }
        },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            LinearProgressIndicator(progress = { uiState.progress }, modifier = Modifier.fillMaxWidth())
            when {
                // Loading, or saving the last answer before Results opens
                uiState.isLoading || (card == null && uiState.cards.isNotEmpty()) ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

                card == null -> NothingDue(onClose)

                else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    if (maxWidth >= TWO_PANE_MIN_WIDTH) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            PromptBox(card, Modifier.weight(1f).fillMaxSize())
                            AnswerArea(
                                card = card,
                                language = deck?.language,
                                isAnswerShown = uiState.isAnswerShown,
                                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            PromptBox(card, Modifier.fillMaxWidth().height(280.dp))
                            AnswerArea(card, deck?.language, uiState.isAnswerShown, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

// The prompt the user has to answer: the card's photo, or its meaning for a text card
@Composable
private fun PromptBox(card: Card, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        if (card.photoPath != null) {
            CardPhoto(path = card.photoPath, contentDescription = "Photo of the object to name")
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                Text(
                    text = card.meaning,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// Before reveal: the question. After reveal: the word, with its pronunciation and meaning.
@Composable
private fun AnswerArea(card: Card, language: String?, isAnswerShown: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isAnswerShown) {
            Text(card.word, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            // e.g. "lah teh-TEH-rah · kettle"; listOfNotNull skips a missing pronunciation
            Text(
                text = listOfNotNull(card.pronunciation, card.meaning).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = if (language == null) "What is the word?" else "What is this in $language?",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// Bottom buttons: Shuffle / Reveal answer before the reveal, Didn't know / Knew it after it
@Composable
private fun StudyButtons(
    uiState: StudyUiState,
    onRevealClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onAnswer: (knewIt: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Keep clear of the gesture bar and, in landscape, of the camera cutout at the side
            // (a plain bottom bar isn't moved away from them automatically)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!uiState.isAnswerShown) SensorHint(uiState)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.isAnswerShown) {
                OutlinedButton(onClick = { onAnswer(false) }, modifier = Modifier.weight(1f)) { Text("Didn't know") }
                Button(onClick = { onAnswer(true) }, modifier = Modifier.weight(1f)) { Text("Knew it") }
            } else {
                // Shuffling only makes sense when at least two cards are left
                OutlinedButton(onClick = onShuffleClick, enabled = uiState.cardsLeft > 1) { Text("Shuffle") }
                Button(onClick = onRevealClick, modifier = Modifier.weight(1f)) { Text("Reveal answer") }
            }
        }
    }
}

// Tells the user about the sensor shortcuts that are switched on, e.g. "Wave over the phone to reveal · Shake to shuffle"
@Composable
private fun SensorHint(uiState: StudyUiState) {
    val hints = listOfNotNull(
        "Wave over the phone to reveal".takeIf { uiState.waveToReveal },
        "Shake to shuffle".takeIf { uiState.shakeToShuffle && uiState.cardsLeft > 1 },
    )
    if (hints.isEmpty()) return
    Text(
        text = hints.joinToString(" · "),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

// Shown when the deck has no cards due
@Composable
private fun NothingDue(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Nothing to study right now", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = "All cards in this deck are done for today. Come back when they are due.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onBack) { Text("Back to deck") }
    }
}

// Sample data for the previews only
private val previewState = StudyUiState(
    deck = Deck(1, "Kitchen", "Spanish"),
    cards = listOf(
        Card(id = 1, deckId = 1, word = "la tetera", meaning = "kettle", pronunciation = "lah teh-TEH-rah"),
        Card(id = 2, deckId = 1, word = "la taza", meaning = "cup"),
    ),
    isLoading = false,
    waveToReveal = true,
    shakeToShuffle = true,
)

@Preview(name = "Question", showBackground = true)
@Composable
private fun StudyQuestionPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        StudyContent(previewState, {}, {}, {}, {})
    }
}

@Preview(name = "Answer (dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StudyAnswerPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        StudyContent(previewState.copy(isAnswerShown = true), {}, {}, {}, {})
    }
}

@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun StudyLandscapePreview() {
    PhotoFlashcardsTheme {
        StudyContent(previewState.copy(isAnswerShown = true), {}, {}, {}, {})
    }
}
