package ie.atu.photoflashcards.data

import android.content.Context

// Holds the objects the whole app shares
interface AppContainer {
    val flashcardsRepository: FlashcardsRepository
    val studySessionStore: StudySessionStore
}

// The real container: builds the repository on top of the Room database
class AppDataContainer(private val context: Context) : AppContainer {

    // by lazy: created the first time it's used, then reused
    override val flashcardsRepository: FlashcardsRepository by lazy {
        val database = FlashcardsDatabase.getDatabase(context)
        OfflineFlashcardsRepository(database.deckDao(), database.cardDao())
    }

    // One store for the whole app, so Study can hand its results to the Results screen
    override val studySessionStore: StudySessionStore = StudySessionStore()
}