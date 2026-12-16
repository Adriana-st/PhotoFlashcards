package ie.atu.photoflashcards.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager

// Which motion sensors this phone has. Checked once when the app starts.
// Settings shows it, and the sensor features only switch on when the sensor exists.
data class SensorAvailability(
    val hasProximity: Boolean,
    val hasAccelerometer: Boolean,
) {
    companion object {
        fun from(context: Context): SensorAvailability {
            val sensorManager = context.getSystemService(SensorManager::class.java)
            return SensorAvailability(
                hasProximity = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null,
                hasAccelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
            )
        }
    }
}
