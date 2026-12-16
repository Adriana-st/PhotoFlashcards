package ie.atu.photoflashcards.sensors

import kotlin.math.sqrt

// Gravity in m/s². A phone lying still reads about this much on the accelerometer.
private const val GRAVITY = 9.81f

/**
 * Decides when the phone has been shaken, from accelerometer readings (in m/s^2).
 */
class ShakeDetector(
    private val onShake: () -> Unit,
    // How strong a shake must be, in g (1 g = gravity). Walking or tilting the phone stays below this.
    private val thresholdG: Float = 2.5f,
    // Shortest time between two shakes, so one shake (several jerks) counts only once
    private val cooldownMillis: Long = 1_000,
) {
    private var lastShakeAt: Long? = null

    fun onReading(x: Float, y: Float, z: Float, timeMillis: Long) {
        // The total force on all three axes, compared with gravity
        val gForce = sqrt(x * x + y * y + z * z) / GRAVITY
        if (gForce < thresholdG) return

        val last = lastShakeAt
        if (last != null && timeMillis - last < cooldownMillis) return

        lastShakeAt = timeMillis
        onShake()
    }
}
