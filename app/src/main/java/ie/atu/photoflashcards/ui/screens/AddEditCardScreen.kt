package ie.atu.photoflashcards.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.ui.navigation.Screen
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

@Composable
fun AddEditCardScreen(
    deckId: Long,
    cardId: Long,
    onBack: () -> Unit,
    onTakePhoto: () -> Unit,
    onSaved: () -> Unit,
) {
    // One screen for both jobs: NEW_CARD (-1) means we are adding, any other ID means editing
    val isNewCard = cardId == Screen.NEW_CARD

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNewCard) "Add card" else "Edit card") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).padding(16.dp)) {
            Text("Deck $deckId, card $cardId")
            Button(onClick = onTakePhoto) { Text("Take photo") }
            Button(onClick = onSaved) { Text("Save") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddCardScreenPreview() {
    PhotoFlashcardsTheme {
        AddEditCardScreen(deckId = 1L, cardId = Screen.NEW_CARD, onBack = {}, onTakePhoto = {}, onSaved = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EditCardScreenPreview() {
    PhotoFlashcardsTheme {
        AddEditCardScreen(deckId = 1L, cardId = 10L, onBack = {}, onTakePhoto = {}, onSaved = {})
    }
}