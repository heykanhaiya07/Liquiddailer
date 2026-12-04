package com.kanhaiya.liquidglassdialer

import android.content.Context

enum class DialerStyle(val label: String) {
    COLOROS17("ColorOS 17"),
    ORIGINOS7("OriginOS 7"),
    ORIGINOS6("OriginOS 6")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"), DARK("Dark"), SYSTEM("Auto (System)")
}

data class AppSettings(
    val dialerStyle: DialerStyle = DialerStyle.COLOROS17,
    // null = Call UI, Dialer style ko follow karega
    val callUiStyle: DialerStyle? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val liquidGlass: Boolean = true,
    val bouncyEffect: Boolean = true,
    val stretchEffect: Boolean = true,
    val hapticFeedback: Boolean = true,
    // T9 Smart Dial — keypad par digits dabate hi naam se contact khojo
    val t9Search: Boolean = true
) {
    val effectiveCallStyle: DialerStyle get() = callUiStyle ?: dialerStyle
}

data class Contact(
    val id: Long,
    val name: String,
    val number: String,
    val favourite: Boolean = false,
    // Custom profile photo — app ke internal storage me copy ki gayi
    // photo ka path (null = koi photo nahi, naam ka pehla akshar dikhega)
    val photoUri: String? = null
)

/** Number ko ek jaisa key banana — spaces, +91 wagera hata kar sirf last 10 digit. */
fun normalizePhone(number: String): String {
    val digits = number.filter { it.isDigit() }
    return if (digits.length > 10) digits.takeLast(10) else digits
}

enum class CallType { OUTGOING, INCOMING, MISSED }

data class CallLogEntry(
    val id: Long,
    val name: String,
    val number: String,
    val type: CallType,
    val timeLabel: String,
    val durationSec: Int = 0
)

/** Settings ko SharedPreferences me save/load karna — app band hone par bhi yaad rehta hai. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("dialer_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        dialerStyle = runCatching {
            DialerStyle.valueOf(prefs.getString("dialerStyle", "COLOROS17")!!)
        }.getOrDefault(DialerStyle.COLOROS17),
        callUiStyle = prefs.getString("callUiStyle", null)?.let {
            runCatching { DialerStyle.valueOf(it) }.getOrNull()
        },
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString("themeMode", "SYSTEM")!!)
        }.getOrDefault(ThemeMode.SYSTEM),
        liquidGlass = prefs.getBoolean("liquidGlass", true),
        bouncyEffect = prefs.getBoolean("bouncy", true),
        stretchEffect = prefs.getBoolean("stretch", true),
        hapticFeedback = prefs.getBoolean("haptic", true),
        t9Search = prefs.getBoolean("t9Search", true)
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putString("dialerStyle", s.dialerStyle.name)
            .putString("callUiStyle", s.callUiStyle?.name)
            .putString("themeMode", s.themeMode.name)
            .putBoolean("liquidGlass", s.liquidGlass)
            .putBoolean("bouncy", s.bouncyEffect)
            .putBoolean("stretch", s.stretchEffect)
            .putBoolean("haptic", s.hapticFeedback)
            .putBoolean("t9Search", s.t9Search)
            .apply()
    }
}
