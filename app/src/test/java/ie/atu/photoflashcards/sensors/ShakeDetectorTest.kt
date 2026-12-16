package ie.atu.photoflashcards.sensors

import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests for ShakeDetector, with made-up accelerometer readings (m/s^2)
class ShakeDetectorTest {

    private var shakes = 0
    private val detector = ShakeDetector(onShake = { shakes++ })

    @Test
    fun phoneLyingStill_isNotAShake() {
        detector.onReading(0f, 0f, 9.81f, timeMillis = 0)
        assertEquals(0, shakes)
    }

    @Test
    fun strongJerk_isAShake() {
        detector.onReading(30f, 5f, 9.81f, timeMillis = 0) // about 3.3 g
        assertEquals(1, shakes)
    }

    @Test
    fun jerksCloseTogether_countAsOneShake() {
        detector.onReading(30f, 0f, 0f, timeMillis = 0)
        detector.onReading(-30f, 0f, 0f, timeMillis = 200)
        detector.onReading(30f, 0f, 0f, timeMillis = 400)
        assertEquals(1, shakes)

        detector.onReading(30f, 0f, 0f, timeMillis = 1_500) // after the cooldown
        assertEquals(2, shakes)
    }
}
