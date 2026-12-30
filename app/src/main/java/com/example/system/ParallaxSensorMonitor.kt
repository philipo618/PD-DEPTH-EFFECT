package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext

/**
 * Checks whether the user enabled Android's system reduced-motion setting
 * (animator duration scale == 0).
 */
fun isSystemReducedMotionEnabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale <= 0.01f
    } catch (_: Exception) {
        false
    }
}

/**
 * Lifecycle-aware subtle parallax sensor offset provider.
 * Uses DisplayManager for screen rotation remapping and unregisters immediately when disabled
 * or when leaving the active preview screen to avoid draining battery.
 */
@Composable
fun rememberParallaxOffset(
    enabled: Boolean,
    respectReducedMotion: Boolean = true,
): State<Offset> {
    val context = LocalContext.current
    val offsetState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(context, enabled, respectReducedMotion) {
        if (!enabled || (respectReducedMotion && isSystemReducedMotionEnabled(context))) {
            offsetState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            offsetState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.values.size < 2) return
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0

                val rawX = when (rotation) {
                    Surface.ROTATION_90 -> -event.values[1]
                    Surface.ROTATION_180 -> -event.values[0]
                    Surface.ROTATION_270 -> event.values[1]
                    else -> event.values[0]
                }
                val rawY = when (rotation) {
                    Surface.ROTATION_90 -> event.values[0]
                    Surface.ROTATION_180 -> -event.values[1]
                    Surface.ROTATION_270 -> -event.values[0]
                    else -> event.values[1]
                }

                val targetX = (-rawX / 4.2f).coerceIn(-1f, 1f)
                val targetY = ((rawY - 6.0f) / 4.2f).coerceIn(-1f, 1f)

                smoothX += (targetX - smoothX) * 0.14f
                smoothY += (targetY - smoothY) * 0.14f
                offsetState.value = Offset(smoothX, smoothY)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return offsetState
}
