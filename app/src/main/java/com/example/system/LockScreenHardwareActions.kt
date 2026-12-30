package com.example.system

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Hardware integrations for the iPhone-style Lock Screen preview shortcuts.
 *
 * Uses Android's CameraManager.setTorchMode (API 23+, requires NO runtime CAMERA permission)
 * and standard MediaStore still-image camera intent so no obsolete lock-screen or
 * dangerous permissions are needed.
 */
object LockScreenHardwareActions {

    fun findFlashCameraId(context: Context): String? {
        return runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
            manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    fun hasHardwareTorch(context: Context): Boolean = findFlashCameraId(context) != null

    fun setTorchEnabled(context: Context, enable: Boolean): Boolean {
        val cameraId = findFlashCameraId(context) ?: return false
        return runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            manager.setTorchMode(cameraId, enable)
            true
        }.getOrDefault(false)
    }

    fun launchSystemCamera(context: Context): Boolean {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}

/**
 * Observes real hardware torch state cleanly via [CameraManager.TorchCallback].
 */
@Composable
fun rememberHardwareTorchState(): Pair<Boolean, Boolean> {
    val context = LocalContext.current
    val flashCameraId = remember(context) { LockScreenHardwareActions.findFlashCameraId(context) }
    var isTorchOn by remember { mutableStateOf(false) }

    DisposableEffect(context, flashCameraId) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (manager == null || flashCameraId == null) {
            return@DisposableEffect onDispose {}
        }
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == flashCameraId) {
                    isTorchOn = enabled
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == flashCameraId) {
                    isTorchOn = false
                }
            }
        }
        runCatching {
            manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        }
        onDispose {
            runCatching { manager.unregisterTorchCallback(callback) }
        }
    }

    return Pair(isTorchOn, flashCameraId != null)
}
