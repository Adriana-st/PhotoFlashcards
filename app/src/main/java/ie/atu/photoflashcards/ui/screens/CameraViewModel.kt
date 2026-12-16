package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import ie.atu.photoflashcards.data.PhotoStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * ViewModel for the Camera screen. Holds the photo that was just taken while the user decides
 * "Use this photo?", so the decision survives rotation. The camera itself lives in the screen.
 */
class CameraViewModel(private val photoStorage: PhotoStorage) : ViewModel() {

    // Path of the photo being reviewed; null while the live preview is showing
    private val _capturedPhotoPath = MutableStateFlow<String?>(null)
    val capturedPhotoPath: StateFlow<String?> = _capturedPhotoPath.asStateFlow()

    // true once the user chose "Use photo", so the file must be kept
    private var photoUsed = false

    fun newPhotoFile(): File = photoStorage.newPhotoFile()

    fun onPhotoCaptured(path: String) {
        _capturedPhotoPath.value = path
    }

    // Throws the photo away and goes back to the live preview
    fun retake() {
        photoStorage.delete(_capturedPhotoPath.value)
        _capturedPhotoPath.value = null
    }

    fun usePhoto() {
        photoUsed = true
    }

    // Called when the user leaves the Camera screen for good.
    // A photo that was taken but not used would never be shown, so delete it.
    override fun onCleared() {
        if (!photoUsed) photoStorage.delete(_capturedPhotoPath.value)
    }
}
