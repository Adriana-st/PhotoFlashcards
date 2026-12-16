package ie.atu.photoflashcards.sensors

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Listens to the proximity sensor and the accelerometer while the Study screen is open.
 * The listener is registered when the screen resumes and removed when it pauses or closes,
 * so the sensors don't run (and use battery) while the app is in the background.
 * A sensor is only registered when its setting is on and the phone has it.
 */
@Composable
fun StudySensorEffect(
    waveEnabled: Boolean,
    shakeEnabled: Boolean,
    onWave: () -> Unit,
    onShake: () -> Unit,
) {
    val context = LocalContext.current
    // rememberUpdatedState: the listener always calls the newest lambdas without registering again
    val currentOnWave by rememberUpdatedState(onWave)
    val currentOnShake by rememberUpdatedState(onShake)

    // Runs on every resume; onPauseOrDispose runs on pause and when the screen leaves.
    // The keys: if a setting changes, it unregisters and registers again with the new settings.
    LifecycleResumeEffect(waveEnabled, shakeEnabled) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val waveDetector = WaveDetector(onWave = { currentOnWave() })
        val shakeDetector = ShakeDetector(onShake = { currentOnShake() })

        // One listener for both sensors. Android calls it on the main thread.
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_PROXIMITY ->
                        waveDetector.onReading(event.values[0], event.sensor.maximumRange)
                    Sensor.TYPE_ACCELEROMETER ->
                        // event.timestamp is in nanoseconds, the detector wants milliseconds
                        shakeDetector.onReading(event.values[0], event.values[1], event.values[2], event.timestamp / 1_000_000)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }

        if (sensorManager != null) {
            if (waveEnabled) {
                sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
                    sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
                }
            }
            if (shakeEnabled) {
                // SENSOR_DELAY_UI: often enough to catch a quick shake
                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
        }

        onPauseOrDispose { sensorManager?.unregisterListener(listener) }
    }
}
