package ie.atu.photoflashcards.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.DeckDialog
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import kotlinx.coroutines.launch

// Screens at least this wide (e.g. a phone in landscape) show the Today card and the deck list side by side
private val TWO_PANE_MIN_WIDTH = 600.dp

/**
 * Home screen: today's due cards and the list of decks.
 * This part connects to HomeViewModel; HomeContent below only draws what it is given.
 */
@Composable
fun HomeScreen(
    onDeckClick: (Long) -> Unit,
    onStudyClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    // collectAsStateWithLifecycle: redraws the screen when the state changes,
    // and stops listening while the app is in the background
    val uiState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val dialogState by viewModel.dialogState.collectAsStateWithLifecycle()

    // Shows short messages at the bottom of the screen
    val snackbarHostState = remember { SnackbarHostState() }
    // Showing a snackbar is a suspend function, so a click needs a coroutine scope to start it
    val scope = rememberCoroutineScope()

    HomeContent(
        uiState = uiState,
        onDeckClick = onDeckClick,
        onStudyClick = onStudyClick,
        onSettingsClick = onSettingsClick,
        // viewModel::openAddDeckDialog passes the function itself, like a C# method group
        onNewDeckClick = viewModel::openAddDeckDialog,
        snackbarHostState = snackbarHostState,
    )

    // The dialog is drawn on top of the screen only while it is open
    if (dialogState.isOpen) {
        DeckDialog(
            title = "New deck",
            confirmText = "Create",
            name = dialogState.name,
            language = dialogState.language,
            isValid = dialogState.isValid,
            onNameChange = viewModel::onNameChange,
            onLanguageChange = viewModel::onLanguageChange,
            onConfirm = {
                val name = dialogState.name.trim()
                viewModel.createDeck()
                scope.launch { snackbarHostState.showSnackbar("Deck \"$name\" created") }
            },
            onDismiss = viewModel::closeDialog,
        )
    }
}

/**
 * Draws the Home screen from a HomeUiState. Has no ViewModel, so previews and UI tests can use it directly.
 * Portrait: one scrolling list. Wide screens (landscape): Today card on the left, decks on the right.
 */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onDeckClick: (Long) -> Unit,
    onStudyClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onNewDeckClick: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("My decks") },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewDeckClick,
                // contentDescription = null: the text "New deck" already describes the button
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text("New deck") },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (uiState.decks.isEmpty()) {
            EmptyHome(Modifier.padding(innerPadding))
        } else {
            // BoxWithConstraints tells us how much space there is, so the layout can adapt
            BoxWithConstraints(Modifier.padding(innerPadding)) {
                if (maxWidth >= TWO_PANE_MIN_WIDTH) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TodayCard(uiState, onStudyClick, Modifier.width(280.dp))
                        DeckList(
                            uiState = uiState,
                            showTodayCard = false,
                            onDeckClick = onDeckClick,
                            onStudyClick = onStudyClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    DeckList(
                        uiState = uiState,
                        showTodayCard = true,
                        onDeckClick = onDeckClick,
                        onStudyClick = onStudyClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

// A scrolling list of decks. LazyColumn only draws the rows that are on screen.
@Composable
private fun DeckList(
    uiState: HomeUiState,
    showTodayCard: Boolean,
    onDeckClick: (Long) -> Unit,
    onStudyClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // Extra space at the bottom so the New deck button never covers the last deck
        contentPadding = PaddingValues(bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTodayCard) {
            item { TodayCard(uiState, onStudyClick) }
        }
        item {
            Text(
                text = "All decks",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        // key: lets Compose keep track of each row by its deck id when the list changes
        items(uiState.decks, key = { it.deck.id }) { deckWithStats ->
            DeckRow(
                deckWithStats = deckWithStats,
                onClick = { onDeckClick(deckWithStats.deck.id) },
            )
        }
    }
}

// "Today" card: how many cards are due, and a button to start studying
@Composable
private fun TodayCard(
    uiState: HomeUiState,
    onStudyClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Today", style = MaterialTheme.typography.labelLarge)

            val deckToStudy = uiState.deckToStudy
            if (deckToStudy == null) {
                Text("All caught up", style = MaterialTheme.typography.headlineMedium)
                Text("No cards are due today.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("${countText(uiState.totalDue, "card")} due", style = MaterialTheme.typography.headlineMedium)
                Text(countText(uiState.decksWithDue, "deck"), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { onStudyClick(deckToStudy.id) }) {
                    Text("Study now")
                }
            }
        }
    }
}

// One deck: letter tile, name and language, card counts and a "learned" progress bar
@Composable
private fun DeckRow(
    deckWithStats: DeckWithStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val deck = deckWithStats.deck
    // Card with onClick: the whole card is one button, so it is easy to tap and read by TalkBack
    Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Letter tile: first letter of the deck name
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = deck.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Spacer(Modifier.width(16.dp))
            // weight(1f): the text column takes all the space left after the tile
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${deck.name} · ${deck.language}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis, // long names end with "…" instead of wrapping
                )
                val dueText = if (deckWithStats.dueCount == 0) "none due" else "${deckWithStats.dueCount} due"
                Text(
                    text = "${countText(deckWithStats.cardCount, "card")} · $dueText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { deckWithStats.learnedFraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// Shown when there are no decks yet
@Composable
private fun EmptyHome(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No decks yet", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap New deck to create your first deck, for example \"Kitchen\".",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

// "1 card", "2 cards": adds an "s" unless the count is 1
private fun countText(count: Int, word: String): String =
    if (count == 1) "1 $word" else "$count ${word}s"

// Sample data for the previews only
private val previewState = HomeUiState(
    decks = listOf(
        DeckWithStats(Deck(1, "Kitchen", "Spanish"), cardCount = 24, dueCount = 8, learnedCount = 12),
        DeckWithStats(Deck(2, "Out and about", "Spanish"), cardCount = 12, dueCount = 4, learnedCount = 6),
        DeckWithStats(Deck(3, "Greetings", "Ukrainian"), cardCount = 15, dueCount = 0, learnedCount = 8),
    )
)

@Preview(name = "Light", showBackground = true)
@Composable
private fun HomeLightPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        HomeContent(previewState, onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        HomeContent(previewState, onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
    }
}

@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun HomeLandscapePreview() {
    PhotoFlashcardsTheme {
        HomeContent(previewState, onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    PhotoFlashcardsTheme {
        HomeContent(HomeUiState(), onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
    }
}
