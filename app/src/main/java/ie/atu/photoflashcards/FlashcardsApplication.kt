package ie.atu.photoflashcards

import android.app.Application
import ie.atu.photoflashcards.data.AppContainer
import ie.atu.photoflashcards.data.AppDataContainer

// Created once when the app starts, before any screen. Holds the app-wide container.
class FlashcardsApplication : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppDataContainer(this)
    }
}