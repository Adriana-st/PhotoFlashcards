package ie.atu.photoflashcards.ui

import ie.atu.photoflashcards.fake.FakePhotoStorage
import ie.atu.photoflashcards.ui.screens.CameraViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Unit tests for CameraViewModel (the camera itself needs a real device, so it isn't part of these tests)
class CameraViewModelTest {

    private val photoStorage = FakePhotoStorage()
    private val viewModel = CameraViewModel(photoStorage)

    @Test
    fun capturedPhoto_isShownForReview() {
        viewModel.onPhotoCaptured("photo_1.jpg")
        assertEquals("photo_1.jpg", viewModel.capturedPhotoPath.value)
    }

    @Test
    fun retake_deletesThePhoto_andGoesBackToThePreview() {
        viewModel.onPhotoCaptured("photo_1.jpg")

        viewModel.retake()

        assertNull(viewModel.capturedPhotoPath.value)
        assertEquals(listOf("photo_1.jpg"), photoStorage.deletedPaths)
    }
}
