package ie.atu.photoflashcards.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

@Composable
fun ResultsScreen(
    deckId: Long,
    onDone: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Session complete") }
            )
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).padding(16.dp)) {
            Text("Results for deck $deckId")
            // Later: how many cards you knew, and when the next review is
            Button(onClick = onDone) { Text("Back to deck") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ResultsScreenPreview() {
    PhotoFlashcardsTheme {
        ResultsScreen(deckId = 1L, onDone = {})
    }
}
