package ie.atu.photoflashcards.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// The app's database: two tables (decks, cards). Version 1 = the first structure.
@Database(entities = [Deck::class, Card::class], version = 1, exportSchema = true)
abstract class FlashcardsDatabase : RoomDatabase() {

    // Room generates these, giving access to the queries
    abstract fun deckDao(): DeckDao
    abstract fun cardDao(): CardDao

    companion object {
        // The one shared database instance. @Volatile: every thread sees the latest value straight away.
        @Volatile
        private var instance: FlashcardsDatabase? = null

        // Returns the existing database, or creates it the first time it's needed
        fun getDatabase(context: Context): FlashcardsDatabase {
            return instance ?: synchronized(this) {
                Room.databaseBuilder(context, FlashcardsDatabase::class.java, "flashcards_database")
                    .build()
                    .also { instance = it }
            }
        }
    }
}