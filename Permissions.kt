package com.kanhaiya.liquidglassdialer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Saari permissions ek jagah.
 *
 * Do tarah ki permissions hoti hain:
 * 1) Runtime permissions — app chalte time popup se mangi jaati hain
 *    (call, contacts, call log, mic, notifications...).
 * 2) Special permissions — popup nahi aata, user ko Settings page par
 *    jaakar deni hoti hain (battery optimization off, dusri apps ke
 *    upar dikhna). Inke liye neeche seedha Settings kholne wale
 *    function diye hain.
 */
object DialerPermissions {

    /** App start hote hi mangi jaane wali runtime permissions. */
    fun runtimePermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.RECORD_AUDIO,
            // Contact par photo lagane ke liye camera
            Manifest.permission.CAMERA
        )
        // Gallery / photo permission — Android version ke hisaab se naam badalta hai
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.READ_MEDIA_IMAGES
        } else {
            list += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            list += Manifest.permission.ANSWER_PHONE_CALLS
            list += Manifest.permission.READ_PHONE_NUMBERS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.POST_NOTIFICATIONS
        }
        return list.toTypedArray()
    }

    fun has(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasAllRuntime(context: Context): Boolean =
        runtimePermissions().all { has(context, it) }

    fun missingRuntime(context: Context): Array<String> =
        runtimePermissions().filter { !has(context, it) }.toTypedArray()

    // ---------- Special: Background / Battery ----------
    /** true = app battery optimization se bahar hai, background me nahi marega. */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Battery optimization band karne wala system page kholo. */
    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + context.packageName)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    // ---------- Special: Doosri apps ke upar dikhna (overlay) ----------
    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    fun openOverlaySettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + context.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    /** App ki system Settings page — permission wapas dene / lene ke liye. */
    fun openAppSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + context.packageName)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

/** READ_CONTACTS permission ho to phone ke asli contacts padho. */
fun loadDeviceContacts(context: Context): List<Contact> {
    if (!DialerPermissions.has(context, Manifest.permission.READ_CONTACTS)) return emptyList()
    val result = mutableListOf<Contact>()
    runCatching {
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(
            uri, projection, null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val seen = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIdx) ?: continue
                val number = cursor.getString(numIdx) ?: continue
                val key = name + "|" + number.replace(" ", "")
                if (!seen.add(key)) continue
                result += Contact(
                    id = if (idIdx >= 0) cursor.getLong(idIdx) else result.size.toLong(),
                    name = name, number = number
                )
            }
        }
    }
    return result
}

/** READ_CALL_LOG permission ho to phone ki asli call history padho. */
fun loadDeviceCallLog(context: Context, limit: Int = 100): List<CallLogEntry> {
    if (!DialerPermissions.has(context, Manifest.permission.READ_CALL_LOG)) return emptyList()
    val result = mutableListOf<CallLogEntry>()
    runCatching {
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI, projection, null, null,
            CallLog.Calls.DATE + " DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
            val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
            val fmt = java.text.SimpleDateFormat("hh:mm a, dd MMM", java.util.Locale.getDefault())
            while (cursor.moveToNext() && result.size < limit) {
                val number = cursor.getString(numIdx) ?: continue
                val type = when (cursor.getInt(typeIdx)) {
                    CallLog.Calls.INCOMING_TYPE -> CallType.INCOMING
                    CallLog.Calls.MISSED_TYPE -> CallType.MISSED
                    else -> CallType.OUTGOING
                }
                result += CallLogEntry(
                    id = cursor.getLong(idIdx),
                    name = cursor.getString(nameIdx) ?: "",
                    number = number,
                    type = type,
                    timeLabel = fmt.format(java.util.Date(cursor.getLong(dateIdx))),
                    durationSec = cursor.getInt(durIdx)
                )
            }
        }
    }
    return result
}
