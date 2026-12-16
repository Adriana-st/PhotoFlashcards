package ie.atu.photoflashcards.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ie.atu.photoflashcards.R
import ie.atu.photoflashcards.data.CardResult
import ie.atu.photoflashcards.ui.AppViewModelProvider
import ie.atu.photoflashcards.ui.components.countText
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme

/**
 * Results screen: the score of the session that has just finished and where each card moved.
 * This part connects to ResultsViewModel; ResultsContent only draws.
 */
@Composable
fun ResultsScreen(
    onClose: () -> Unit,
    onBackToDecks: () -> Unit,
    viewModel: ResultsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    ResultsContent(uiState = viewModel.uiState, onClose = onClose, onBackToDecks = onBackToDecks)
}

@Composable
fun ResultsContent(
    uiState: ResultsUiState,
    onClose: () -> Unit,
    onBackToDecks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Session complete") },
                navigationIcon = {
                    // Close goes back to the deck
                    IconButton(onClick = onClose) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Close")
                    }
                },
            )
        },
        bottomBar = {
            Button(
                onClick = onBackToDecks,
                modifier = Modifier
                    .fillMaxWidth()
                    // Keep clear of the gesture bar and, in landscape, of the camera cutout at the side
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(16.dp),
            ) {
                Text("Back to decks")
            }
        },
    ) { innerPadding ->
        if (uiState.results.isEmpty()) {
            // e.g. the app was closed by Android while on this screen, so the summary in memory is gone
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No results to show.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { ScoreCard(uiState) }
                item {
                    Text(
                        text = "What happens next",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(uiState.results) { result -> ResultRow(result, uiState.today) }
            }
        }
    }
}

// Score ring (e.g. 6/8) with a short summary next to it
@Composable
private fun ScoreCard(uiState: ResultsUiState) {
    val total = uiState.results.size
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Box: puts the "6/8" text on top of the ring
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { uiState.knewCount.toFloat() / total },
                    modifier = Modifier.size(80.dp),
                    strokeWidth = 8.dp,
                )
                Text("${uiState.knewCount}/$total", style = MaterialTheme.typography.titleLarge)
            }
            Column {
                Text(
                    text = if (uiState.knewCount * 2 >= total) "Nice work!" else "Keep going!",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "You knew ${countText(uiState.knewCount, "card")}. " +
                        "${countText(uiState.missedCount, "card")} will come back tomorrow.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

// One card's move, e.g. "la tetera    Box 2 → 3 · in 4 days"
@Composable
private fun ResultRow(result: CardResult, today: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(result.word, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            text = moveText(result, today),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Sample data for the previews only
private val previewState = ResultsUiState(
    results = listOf(
        CardResult("la tetera", knewIt = true, oldBox = 2, newBox = 3, nextReviewDate = 104),
        CardResult("la taza", knewIt = true, oldBox = 4, newBox = 5, nextReviewDate = 114),
        CardResult("la cuchara", knewIt = false, oldBox = 2, newBox = 1, nextReviewDate = 101),
    ),
    today = 100,
)

@Preview(showBackground = true)
@Composable
private fun ResultsPreview() {
    PhotoFlashcardsTheme(darkTheme = false) {
        ResultsContent(previewState, {}, {})
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ResultsDarkPreview() {
    PhotoFlashcardsTheme(darkTheme = true) {
        ResultsContent(previewState, {}, {})
    }
}
