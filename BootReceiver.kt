package com.kanhaiya.liquidglassdialer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Phone restart hone ke baad milne wala signal.
 * Abhi ye sirf taiyaari ke liye hai — bhavishya me yahan se
 * background kaam (jaise missed-call check) wapas start hoga.
 * RECEIVE_BOOT_COMPLETED permission manifest me di gayi hai.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Phone on hua — kuch turant start nahi karna hai.
        // Call aane par CallService khud start ho jaati hai.
    }
}
