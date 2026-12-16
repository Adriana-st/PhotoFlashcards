package ie.atu.photoflashcards.data

import java.io.File

// Where card photos are kept. An interface, so ViewModel tests can use a fake that doesn't touch real files.
interface PhotoStorage {
    // A new, empty file for the camera to save the next photo into
    fun newPhotoFile(): File

    // Deletes a photo file; does nothing when the path is null (a card without a photo)
    fun delete(path: String?)
}

/**
 * Keeps photos in the app's private folder (files/photos). Other apps can't see them,
 * no storage permission is needed, and Android removes them when the app is uninstalled.
 */
class FilePhotoStorage(private val folder: File) : PhotoStorage {

    override fun newPhotoFile(): File {
        folder.mkdirs() // creates the folder the first time
        // The time in milliseconds makes every file name different
        return File(folder, "card_${System.currentTimeMillis()}.jpg")
    }

    override fun delete(path: String?) {
        if (path != null) File(path).delete()
    }
}
