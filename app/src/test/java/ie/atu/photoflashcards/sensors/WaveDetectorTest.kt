package ie.atu.photoflashcards.sensors

import org.junit.Assert.assertEquals
import org.junit.Test

// Unit tests for WaveDetector, with made-up proximity readings (cm)
class WaveDetectorTest {

    private var waves = 0
    private val detector = WaveDetector(onWave = { waves++ })

    @Test
    fun farThenNear_isAWave() {
        detector.onReading(5f, maximumRangeCm = 5f) // far (= maximum range)
        detector.onReading(0f, maximumRangeCm = 5f) // hand over the phone
        assertEquals(1, waves)
    }

    @Test
    fun alreadyCoveredAtTheStart_isNotAWave() {
        detector.onReading(0f, maximumRangeCm = 5f)
        assertEquals(0, waves)
    }

    @Test
    fun handStayingOverThePhone_countsOnce_andTheNextWaveCountsAgain() {
        detector.onReading(5f, 5f)
        detector.onReading(0f, 5f)
        detector.onReading(0f, 5f) // still near
        assertEquals(1, waves)

        detector.onReading(5f, 5f) // hand away
        detector.onReading(0f, 5f) // second wave
        assertEquals(2, waves)
    }

    @Test
    fun phoneWithOnlyNearAndFar_works() {
        detector.onReading(1f, maximumRangeCm = 1f)
        detector.onReading(0f, maximumRangeCm = 1f)
        assertEquals(1, waves)
    }
}
