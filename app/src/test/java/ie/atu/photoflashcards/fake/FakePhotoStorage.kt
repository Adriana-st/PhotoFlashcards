package ie.atu.photoflashcards.fake

import ie.atu.photoflashcards.data.PhotoStorage
import java.io.File

// A pretend photo store for unit tests: makes up file names and records which photos were deleted
class FakePhotoStorage : PhotoStorage {
    val deletedPaths = mutableListOf<String>()
    private var count = 0

    override fun newPhotoFile(): File = File("photo_${++count}.jpg")

    override fun delete(path: String?) {
        if (path != null) deletedPaths += path
    }
}
