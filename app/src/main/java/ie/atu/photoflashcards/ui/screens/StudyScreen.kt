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
fun StudyScreen(
    deckId: Long,
    onBack: () -> Unit,
    onFinished: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Study") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).padding(16.dp)) {
            Text("Studying deck $deckId")
            // Later: show the card, reveal the answer, "I knew it" / "Not yet"
            Button(onClick = onFinished) { Text("Finish session") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StudyScreenPreview() {
    PhotoFlashcardsTheme {
        StudyScreen(deckId = 1L, onBack = {}, onFinished = {})
    }
}