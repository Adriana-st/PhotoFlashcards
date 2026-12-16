package ie.atu.photoflashcards.data

// What happened to one card in a study session, for the Results screen
data class CardResult(
    val word: String,
    val knewIt: Boolean,
    val oldBox: Int,
    val newBox: Int,
    val nextReviewDate: Long,
)

/**
 * Keeps the results of the last study session in memory, so the Results screen can show them.
 * One shared object for the whole app (it lives in the app container).
 * Not saved in Room: the cards' new boxes are already saved; this summary is only needed right after the session.
 */
class StudySessionStore {
    var lastResults: List<CardResult> = listOf()
        private set

    fun save(results: List<CardResult>) {
        lastResults = results
    }
}
