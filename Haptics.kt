package com.kanhaiya.liquidglassdialer

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Chhota haptic helper — key press, tab switch, call connect/end par halka vibration. */
object Haptics {
    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    fun tick(context: Context, enabled: Boolean, ms: Long = 18) {
        if (!enabled) return
        runCatching {
            vibrator(context)?.vibrate(
                VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    fun ringPattern(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            vibrator(context)?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 120, 120, 120), -1)
            )
        }
    }
}
