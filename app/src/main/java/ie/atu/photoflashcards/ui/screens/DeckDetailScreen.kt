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
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

@Composable
fun DeckDetailScreen(
    deckId: Long,
    onBack: () -> Unit,
    onAddCard: () -> Unit,
    onCardClick: (Long) -> Unit,
    onStudy: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deck $deckId") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).padding(16.dp)) {
            Button(onClick = onStudy) { Text("Study") }
            Button(onClick = onAddCard) { Text("Add card") }
            Button(onClick = { onCardClick(10L) }) { Text("Edit test card 10") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeckDetailScreenPreview() {
    PhotoFlashcardsTheme {
        DeckDetailScreen(deckId = 1L, onBack = {}, onAddCard = {}, onCardClick = {}, onStudy = {})
    }
}