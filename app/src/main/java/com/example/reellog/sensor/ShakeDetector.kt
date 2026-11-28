// ShakeDetector.kt
// Wraps Android's SensorManager to detect a shake with the accelerometer.
// How: the accelerometer reports acceleration on x, y and z (m/s²). The length of that vector is about
// 9.81 (gravity) when the phone is still, so (magnitude - gravity) is how hard the phone is being moved.
// Above SHAKE_THRESHOLD counts as a shake; further shakes within 1 second are ignored, so one
// shake gesture (several jolts) only triggers once.
// The screen calls start() when it becomes visible and stop() when it leaves, so the sensor isn't
// running (and using battery) when nobody is looking at the Watchlist.
// Reference: GenAI see prompt (P9) in report
package com.example.reellog.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/** Extra acceleration (beyond gravity), in m/s², needed to count as a shake. About 1.4 g (tuned from 12 so walking doesn't trigger it). */
private const val SHAKE_THRESHOLD = 14f

/** Shakes closer together than this are treated as the same shake. */
private const val SHAKE_COOLDOWN_MILLIS = 1_000L

class ShakeDetector(
    context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {

    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    /** False on devices without an accelerometer; the screen then hides the shake hint. */
    val isAvailable: Boolean get() = accelerometer != null

    private var lastShakeTime = 0L

    /** Starts listening. SENSOR_DELAY_UI (~60 ms between readings) is plenty for a shake and saves battery. */
    fun start() {
        accelerometer?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    /** Stops listening. Safe to call even if start() wasn't. */
    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    /** Called by Android with each new reading (on the main thread). */
    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)
        val acceleration = magnitude - SensorManager.GRAVITY_EARTH

        if (acceleration > SHAKE_THRESHOLD) {
            // elapsedRealtime: a clock that can't jump if the user changes the phone's time.
            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeTime > SHAKE_COOLDOWN_MILLIS) {
                lastShakeTime = now
                onShake()
            }
        }
    }

    /** Required by SensorEventListener; accuracy changes don't matter for shake detection. */
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
