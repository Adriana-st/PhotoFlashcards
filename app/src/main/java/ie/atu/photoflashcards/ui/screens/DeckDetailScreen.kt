package ie.atu.photoflashcards.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.CardPhoto
import ie.atu.photoflashcards.ui.components.DeckDialog
import ie.atu.photoflashcards.ui.components.LetterTile
import ie.atu.photoflashcards.ui.components.countText
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import kotlinx.coroutines.launch

// Screens at least this wide (e.g. a phone in landscape) show the summary and the card list side by side
private val TWO_PANE_MIN_WIDTH = 600.dp

/**
 * Deck detail screen: the deck's stats, a Study button and its cards.
 * This part connects to DeckDetailViewModel; DeckDetailContent below only draws.
 */
@Composable
fun DeckDetailScreen(
    onBack: () -> Unit,
    onAddCard: () -> Unit,
    onCardClick: (Long) -> Unit,
    onStudy: () -> Unit,
    viewModel: DeckDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dialogState by viewModel.dialogState.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    val deckDeleted by viewModel.deckDeleted.collectAsStateWithLifecycle()

    // When the deck has been deleted, go back to Home (runs on the main thread when deckDeleted changes)
    LaunchedEffect(deckDeleted) {
        if (deckDeleted) onBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DeckDetailContent(
        uiState = uiState,
        onBack = onBack,
        onStudyClick = onStudy,
        onAddCardClick = onAddCard,
        onCardClick = onCardClick,
        onEditDeckClick = viewModel::openEditDeckDialog,
        onDeleteDeckClick = viewModel::askToDeleteDeck,
        snackbarHostState = snackbarHostState,
    )

    // Edit deck: the same dialog as New deck, with the current values filled in
    if (dialogState.isOpen) {
        DeckDialog(
            title = "Edit deck",
            confirmText = "Save",
            name = dialogState.name,
            language = dialogState.language,
            isValid = dialogState.isValid,
            onNameChange = viewModel::onNameChange,
            onLanguageChange = viewModel::onLanguageChange,
            onConfirm = {
                viewModel.saveDeck()
                scope.launch { snackbarHostState.showSnackbar("Deck updated") }
            },
            onDismiss = viewModel::closeDialog,
        )
    }

    // Delete deck: asks first, because the deck and all its cards are removed for good
    val deck = uiState.deck
    if (showDeleteDialog && deck != null) {
        DeleteDeckDialog(
            deckName = deck.name,
            cardCount = uiState.cards.size,
            onConfirm = viewModel::deleteDeck,
            onDismiss = viewModel::cancelDelete,
        )
    }
}

/**
 * Draws the Deck detail screen from a DeckDetailUiState. No ViewModel, so previews and UI tests can use it.
 * Portrait: one scrolling list. Wide screens (landscape): summary on the left, cards on the right.
 */
@Composable
fun DeckDetailContent(
    uiState: DeckDetailUiState,
    onBack: () -> Unit,
    onStudyClick: () -> Unit,
    onAddCardClick: () -> Unit,
    onCardClick: (Long) -> Unit,
    onEditDeckClick: () -> Unit,
    onDeleteDeckClick: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val deck = uiState.deck
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (deck == null) "" else "${deck.name} · ${deck.language}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = {
                    if (deck != null) {
                        DeckMenu(onEditDeckClick = onEditDeckClick, onDeleteDeckClick = onDeleteDeckClick)
                    }
                },
            )
        },
        floatingActionButton = {
            if (deck != null) {
                ExtendedFloatingActionButton(
                    onClick = onAddCardClick,
                    icon = { Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null) },
                    text = { Text("Add card") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            // Loading: a spinner until the database answers (usually too quick to see)
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            // The deck doesn't exist, e.g. for a moment right after it was deleted
            deck == null -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("This deck no longer exists.")
            }

            else -> BoxWithConstraints(Modifier.padding(innerPadding)) {
                if (maxWidth >= TWO_PANE_MIN_WIDTH) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        DeckSummary(uiState, onStudyClick, Modifier.width(300.dp))
                        CardList(
                            uiState = uiState,
                            showSummary = false,
                            onStudyClick = onStudyClick,
                            onCardClick = onCardClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    CardList(
                        uiState = uiState,
                        showSummary = true,
                        onStudyClick = onStudyClick,
                        onCardClick = onCardClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

// button with Edit deck and Delete deck
@Composable
private fun DeckMenu(onEditDeckClick: () -> Unit, onDeleteDeckClick: () -> Unit) {
    // Whether the menu is open. Only the screen needs this, so it stays here, not in the ViewModel.
    // rememberSaveable: also kept when the phone is rotated.
    var expanded by rememberSaveable { mutableStateOf(false) }

    // Box: the menu opens next to the button it belongs to
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "More options")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Edit deck") },
                onClick = {
                    expanded = false
                    onEditDeckClick()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete deck") },
                onClick = {
                    expanded = false
                    onDeleteDeckClick()
                },
            )
        }
    }
}

// Stats tiles and the Study button
@Composable
private fun DeckSummary(
    uiState: DeckDetailUiState,
    onStudyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // weight(1f) on each: the three tiles share the width equally
            StatTile(value = "${uiState.cards.size}", label = "Cards", modifier = Modifier.weight(1f))
            StatTile(value = "${uiState.dueCount}", label = "Due today", modifier = Modifier.weight(1f))
            StatTile(value = "${uiState.learnedPercent}%", label = "Learned", modifier = Modifier.weight(1f))
        }

        // Disabled when there is nothing to study; the text says why
        val studyText = when {
            uiState.dueCount > 0 -> "Study ${countText(uiState.dueCount, "due card")}"
            uiState.cards.isEmpty() -> "Add cards to start studying"
            else -> "No cards due today"
        }
        Button(
            onClick = onStudyClick,
            enabled = uiState.dueCount > 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(studyText)
        }
    }
}

// One number with a label under it, e.g. "24 / Cards"
@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// The scrolling list of cards. In portrait the summary scrolls with it as the first item.
@Composable
private fun CardList(
    uiState: DeckDetailUiState,
    showSummary: Boolean,
    onStudyClick: () -> Unit,
    onCardClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // Space at the bottom so the Add card button never covers the last card
        contentPadding = PaddingValues(bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showSummary) {
            item { DeckSummary(uiState, onStudyClick) }
        }
        item {
            Text(
                text = "Cards",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (uiState.cards.isEmpty()) {
            item { EmptyCards() }
        } else {
            items(uiState.cards, key = { it.id }) { card ->
                CardRow(card = card, onClick = { onCardClick(card.id) })
            }
        }
    }
}

// One card: its photo (or a letter tile for a text card), word, meaning and its Leitner box
@Composable
private fun CardRow(card: Card, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (card.photoPath != null) {
                CardPhoto(
                    path = card.photoPath,
                    contentDescription = null, // the word next to it already says what it is
                    modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.medium),
                )
            } else {
                LetterTile(card.word)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.word,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            // Small label showing which Leitner box the card is in
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    text = "Box ${card.box}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

// Shown when the deck has no cards yet
@Composable
private fun EmptyCards() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No cards yet", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Tap Add card to create your first card.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

// "Delete this deck?" confirmation
@Composable
private fun DeleteDeckDialog(
    deckName: String,
    cardCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this deck?") },
        text = { Text("\"$deckName\" and its ${countText(cardCount, "card")} will be deleted permanently.") },
        confirmButton = {
            // Red (error colour) because this can't be undone
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// Sample data for the previews only
private val previewState = DeckDetailUiState(
    deck = Deck(1, "Kitchen", "Spanish"),
    cards = listOf(
        Card(id = 1, deckId = 1, word = "la tetera", meaning = "kettle", box = 2, nextReviewDate = 0),
        Card(id = 2, deckId = 1, word = "la taza", meaning = "cup", box = 5, nextReviewDate = 100_000),
        Card(id = 3, deckId = 1, word = "la cuchara", meaning = "spoon", box = 1, nextReviewDate = 0),
    ),
    today = 50_000,
    isLoading = false,
)

@Preview(name = "Light", showBackground = true)
@Composable
private fun DeckDetailLightPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        DeckDetailContent(previewState, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DeckDetailDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        DeckDetailContent(previewState, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun DeckDetailLandscapePreview() {
    PhotoFlashcardsTheme {
        DeckDetailContent(previewState, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "No cards", showBackground = true)
@Composable
private fun DeckDetailEmptyPreview() {
    PhotoFlashcardsTheme {
        DeckDetailContent(previewState.copy(cards = listOf()), {}, {}, {}, {}, {}, {})
    }
}
