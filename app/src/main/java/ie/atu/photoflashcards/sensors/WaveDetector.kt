package ie.atu.photoflashcards.sensors

import kotlin.math.min

/**
 * Decides when a hand has waved over the proximity sensor (at the top of the screen).
 * The sensor gives a distance in cm. Many phones only report 0 (near) or their maximum range (far).
 * A wave is a change from far to near. The first reading only sets the starting state,
 * so a phone that is already covered (e.g. lying face down) doesn't count as a wave.
 */
class WaveDetector(private val onWave: () -> Unit) {

    // null until the first reading arrives
    private var wasNear: Boolean? = null

    fun onReading(distanceCm: Float, maximumRangeCm: Float) {
        val isNear = distanceCm < min(maximumRangeCm, NEAR_CM)
        if (wasNear == false && isNear) onWave()
        wasNear = isNear
    }

    companion object {
        // Anything closer than this counts as a hand over the phone
        const val NEAR_CM = 5f
    }
}
