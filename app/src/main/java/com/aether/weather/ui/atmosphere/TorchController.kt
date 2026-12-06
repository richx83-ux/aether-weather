package com.aether.weather.ui.atmosphere

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Short CameraManager torch pulses for storm lightning.
 * Never opens a camera preview; failsafe turns torch off if left on.
 */
class TorchController(context: Context) {
    private val app = context.applicationContext
    private val cameraManager =
        app.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val handler = Handler(Looper.getMainLooper())
    private val failsafeOff = Runnable { setTorch(false) }

    private var flashCameraId: String? = findFlashCameraId()
    private var lit = false

    val hasFlash: Boolean
        get() = flashCameraId != null

    private fun findFlashCameraId(): String? {
        if (!app.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return null
        }
        val cm = cameraManager ?: return null
        return try {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "No flash camera: ${e.message}")
            null
        }
    }

    /** Turn torch on/off. Failsafe auto-off after [maxOnMs] when turning on. */
    fun setTorch(on: Boolean, maxOnMs: Long = 160L) {
        val id = flashCameraId ?: return
        val cm = cameraManager ?: return
        handler.removeCallbacks(failsafeOff)
        if (on == lit) {
            if (on) handler.postDelayed(failsafeOff, maxOnMs)
            return
        }
        try {
            cm.setTorchMode(id, on)
            lit = on
            if (on) handler.postDelayed(failsafeOff, maxOnMs)
        } catch (e: Exception) {
            Log.w(TAG, "Torch failed: ${e.message}")
            lit = false
            try {
                cm.setTorchMode(id, false)
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        handler.removeCallbacks(failsafeOff)
        setTorch(false)
    }

    companion object {
        private const val TAG = "AetherTorch"

        fun deviceHasFlash(context: Context): Boolean {
            return TorchController(context).hasFlash
        }
    }
}
