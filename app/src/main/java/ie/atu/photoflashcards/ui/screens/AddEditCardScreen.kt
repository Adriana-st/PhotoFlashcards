package ie.atu.photoflashcards.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.CardPhoto
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Screens at least this wide (e.g. a phone in landscape) show the photo and the form side by side
private val TWO_PANE_MIN_WIDTH = 600.dp

/**
 * Add/Edit card screen. This part connects to AddEditCardViewModel;
 * AddEditCardContent below only draws.
 */
@Composable
fun AddEditCardScreen(
    // A photo just handed back by the Camera screen, or null
    newPhotoPath: String?,
    // Called once the new photo has been passed to the ViewModel, so it isn't used twice
    onNewPhotoHandled: () -> Unit,
    onBack: () -> Unit,
    onTakePhoto: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddEditCardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()

    // When the Camera screen returns a photo, give it to the ViewModel
    LaunchedEffect(newPhotoPath) {
        if (newPhotoPath != null) {
            viewModel.onPhotoTaken(newPhotoPath)
            onNewPhotoHandled()
        }
    }

    // When the card has been saved or deleted, go back to the deck.
    // LaunchedEffect runs when isFinished changes, on the main thread, outside of drawing the screen.
    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) onSaved()
    }

    AddEditCardContent(
        uiState = uiState,
        onWordChange = viewModel::onWordChange,
        onMeaningChange = viewModel::onMeaningChange,
        onPronunciationChange = viewModel::onPronunciationChange,
        onSaveClick = viewModel::saveCard,
        // Close (X) leaves without saving
        onCloseClick = onBack,
        onDeleteClick = viewModel::askToDeleteCard,
        onTakePhotoClick = onTakePhoto,
        onRemovePhotoClick = viewModel::removePhoto,
    )

    val card = uiState.existingCard
    if (showDeleteDialog && card != null) {
        DeleteCardDialog(
            word = card.word,
            onConfirm = viewModel::deleteCard,
            onDismiss = viewModel::cancelDelete,
        )
    }
}

/**
 * Draws the card form from an AddEditCardUiState. No ViewModel, so previews and UI tests can use it.
 * Portrait: photo above the form. Wide screens (landscape): photo on the left, form on the right.
 */
@Composable
fun AddEditCardContent(
    uiState: AddEditCardUiState,
    onWordChange: (String) -> Unit,
    onMeaningChange: (String) -> Unit,
    onPronunciationChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onCloseClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onRemovePhotoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isNewCard) "New card" else "Edit card") },
                navigationIcon = {
                    IconButton(onClick = onCloseClick) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Close without saving")
                    }
                },
                actions = {
                    if (!uiState.isNewCard && uiState.existingCard != null) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = "Delete card")
                        }
                    }
                    // Save is disabled until the word and meaning are filled in
                    Button(
                        onClick = onSaveClick,
                        enabled = uiState.form.isValid,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Text("Save")
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            // Editing a card that doesn't exist (e.g. deleted elsewhere)
            !uiState.isNewCard && uiState.existingCard == null ->
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    Text("This card no longer exists.")
                }

            // imePadding: leaves room for the on-screen keyboard, so the fields above it stay reachable
            else -> BoxWithConstraints(Modifier.padding(innerPadding).imePadding()) {
                if (maxWidth >= TWO_PANE_MIN_WIDTH) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        PhotoSection(
                            photoPath = uiState.form.photoPath,
                            onTakePhotoClick = onTakePhotoClick,
                            onRemovePhotoClick = onRemovePhotoClick,
                            modifier = Modifier.width(280.dp),
                        )
                        // The form scrolls on its own, so every field and label can be reached in landscape
                        CardForm(
                            uiState = uiState,
                            onWordChange = onWordChange,
                            onMeaningChange = onMeaningChange,
                            onPronunciationChange = onPronunciationChange,
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PhotoSection(
                            photoPath = uiState.form.photoPath,
                            onTakePhotoClick = onTakePhotoClick,
                            onRemovePhotoClick = onRemovePhotoClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CardForm(
                            uiState = uiState,
                            onWordChange = onWordChange,
                            onMeaningChange = onMeaningChange,
                            onPronunciationChange = onPronunciationChange,
                        )
                    }
                }
            }
        }
    }
}

// The photo area with its buttons: Take photo / Retake, and Remove photo when there is one
@Composable
private fun PhotoSection(
    photoPath: String?,
    onTakePhotoClick: () -> Unit,
    onRemovePhotoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PhotoBox(photoPath, onTakePhotoClick, Modifier.fillMaxWidth().height(200.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onTakePhotoClick) {
                Icon(painterResource(R.drawable.ic_photo_camera), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (photoPath == null) "Take photo" else "Retake")
            }
            // A photo is optional: removing it makes this a text card
            if (photoPath != null) {
                TextButton(onClick = onRemovePhotoClick) { Text("Remove photo") }
            }
        }
    }
}

// Photo area: the card's photo, or a placeholder. Tapping it opens the camera.
@Composable
private fun PhotoBox(photoPath: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        if (photoPath != null) {
            CardPhoto(path = photoPath, contentDescription = "Card photo. Tap to take a new one")
        } else {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Tap to take a photo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// The three text fields, plus card info (edit) or a hint (new)
@Composable
private fun CardForm(
    uiState: AddEditCardUiState,
    onWordChange: (String) -> Unit,
    onMeaningChange: (String) -> Unit,
    onPronunciationChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = uiState.form
    // The label uses the deck's language, e.g. "Spanish word *", because the app works for any language
    val language = uiState.deck?.language

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.word,
            onValueChange = onWordChange,
            label = { Text(if (language == null) "Word *" else "$language word *") },
            singleLine = true,
            // isError: red outline and label. supportingText: the message under the field.
            isError = form.showWordError,
            supportingText = if (form.showWordError) {
                { Text("Enter the word to save this card") }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.meaning,
            onValueChange = onMeaningChange,
            label = { Text("Meaning *") },
            placeholder = { Text("e.g. kettle") },
            singleLine = true,
            isError = form.showMeaningError,
            supportingText = if (form.showMeaningError) {
                { Text("Enter the meaning to save this card") }
            } else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.pronunciation,
            onValueChange = onPronunciationChange,
            label = { Text("Pronunciation (optional)") },
            placeholder = { Text("e.g. lah teh-TEH-rah") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )

        val card = uiState.existingCard
        val deck = uiState.deck
        if (card != null && deck != null) {
            // FlowRow: puts the labels in a row, and wraps them onto a new line if there isn't room
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoLabel("${deck.name} · ${deck.language}")
                InfoLabel("Box ${card.box}")
                InfoLabel("Next review: ${formatDay(card.nextReviewDate)}")
            }
        } else {
            Text(
                text = "Word and meaning are required. A photo is optional.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Small grey label, e.g. "Box 2"
@Composable
private fun InfoLabel(text: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

// Turns a day number (as stored in Card.nextReviewDate) into a short date, e.g. "27 Nov"
private fun formatDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM"))

// "Delete this card?" confirmation
@Composable
private fun DeleteCardDialog(word: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this card?") },
        text = { Text("\"$word\" will be removed permanently. Your progress on this card will be lost.") },
        confirmButton = {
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
private val previewDeck = Deck(1, "Kitchen", "Spanish")
private val previewNew = AddEditCardUiState(isNewCard = true, deck = previewDeck, isLoading = false)
private val previewEdit = AddEditCardUiState(
    isNewCard = false,
    deck = previewDeck,
    existingCard = Card(id = 1, deckId = 1, word = "la tetera", meaning = "kettle", box = 2, nextReviewDate = 20_784),
    form = CardFormState(word = "la tetera", meaning = "kettle", pronunciation = "lah teh-TEH-rah"),
    isLoading = false,
)

@Preview(name = "New card", showBackground = true)
@Composable
private fun NewCardPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        AddEditCardContent(previewNew, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Edit card (dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EditCardDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        AddEditCardContent(previewEdit, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Error", showBackground = true)
@Composable
private fun ErrorPreview() {
    PhotoFlashcardsTheme {
        AddEditCardContent(
            previewNew.copy(form = CardFormState(word = "", wordEdited = true, meaning = "kettle")),
            {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun LandscapePreview() {
    PhotoFlashcardsTheme {
        AddEditCardContent(previewEdit, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
