package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import ie.atu.photoflashcards.data.CardResult
import ie.atu.photoflashcards.data.StudySessionStore
import java.time.LocalDate

// What the Results screen shows
data class ResultsUiState(
    val results: List<CardResult> = listOf(),
    val today: Long = 0,
) {
    val knewCount: Int
        get() = results.count { it.knewIt }

    val missedCount: Int
        get() = results.count { !it.knewIt }
}

// ViewModel for the Results screen: reads the summary of the session that has just finished
class ResultsViewModel(sessionStore: StudySessionStore) : ViewModel() {
    // Read once: the session is over, so the results don't change
    val uiState = ResultsUiState(
        results = sessionStore.lastResults,
        today = LocalDate.now().toEpochDay(),
    )
}

// Describes where a card went, e.g. "Box 2 → 3 · in 4 days" or "Back to Box 1 · tomorrow"
fun moveText(result: CardResult, today: Long): String {
    val days = result.nextReviewDate - today
    val whenText = if (days == 1L) "tomorrow" else "in $days days"
    return when {
        !result.knewIt -> "Back to Box ${result.newBox} · $whenText"
        result.newBox == result.oldBox -> "Stays in Box ${result.newBox} · $whenText"
        else -> "Box ${result.oldBox} → ${result.newBox} · $whenText"
    }
}
