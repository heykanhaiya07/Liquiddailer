package com.kanhaiya.liquidglassdialer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    settings: AppSettings, dark: Boolean,
    onChange: (AppSettings) -> Unit,
    onIncomingDemo: () -> Unit,
    onRequestPermissions: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val tc = if (dark) Color.White else Color(0xFF111827)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = tc, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Done") }
        }

        SectionTitle("Dialer Style — ek tap me poora look badlo", tc)
        DialerStyle.entries.forEach { style ->
            StyleRow(style.label, settings.dialerStyle == style, tc, dark) {
                onChange(settings.copy(dialerStyle = style))
                Haptics.tick(context, settings.hapticFeedback)
            }
        }

        SectionTitle("Call UI Style — call screen alag se badlo", tc)
        StyleRow("Dialer style jaisa hi (Follow)", settings.callUiStyle == null, tc, dark) {
            onChange(settings.copy(callUiStyle = null))
        }
        DialerStyle.entries.forEach { style ->
            StyleRow(style.label, settings.callUiStyle == style, tc, dark) {
                onChange(settings.copy(callUiStyle = style))
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onIncomingDemo, Modifier.fillMaxWidth()) {
            Text("Incoming Call Demo dekho")
        }

        // ---------- PERMISSIONS ----------
        SectionTitle("Permissions — saari permissions yahan se do", tc)
        Text("App khulte hi call, contacts, call log, mic, camera aur photo ki " +
            "permissions ek saath mangi jaati hain. Koi reh gayi ho to neeche " +
            "button se dobara maango.",
            color = tc.copy(alpha = 0.65f), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        PermissionStatusRow("Call karna (CALL_PHONE)",
            DialerPermissions.has(context, android.Manifest.permission.CALL_PHONE), tc)
        PermissionStatusRow("Contacts padhna (READ_CONTACTS)",
            DialerPermissions.has(context, android.Manifest.permission.READ_CONTACTS), tc)
        PermissionStatusRow("Call history (READ_CALL_LOG)",
            DialerPermissions.has(context, android.Manifest.permission.READ_CALL_LOG), tc)
        PermissionStatusRow("Mic (RECORD_AUDIO)",
            DialerPermissions.has(context, android.Manifest.permission.RECORD_AUDIO), tc)
        PermissionStatusRow("Camera — contact photo ke liye",
            DialerPermissions.has(context, android.Manifest.permission.CAMERA), tc)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            PermissionStatusRow("Photos (READ_MEDIA_IMAGES)",
                DialerPermissions.has(context, android.Manifest.permission.READ_MEDIA_IMAGES), tc)
            PermissionStatusRow("Notifications (POST_NOTIFICATIONS)",
                DialerPermissions.has(context, android.Manifest.permission.POST_NOTIFICATIONS), tc)
        }
        Button(onClick = onRequestPermissions, Modifier.fillMaxWidth()) {
            Text("Saari Permissions ek saath maango")
        }
        Spacer(Modifier.height(8.dp))
        PermissionStatusRow("Background — battery optimization OFF",
            DialerPermissions.isIgnoringBatteryOptimizations(context), tc)
        Button(
            onClick = { DialerPermissions.openBatteryOptimizationSettings(context) },
            Modifier.fillMaxWidth()
        ) { Text("Background ke liye Battery Permission do") }
        Spacer(Modifier.height(8.dp))
        PermissionStatusRow("Doosri apps ke upar call screen (Overlay)",
            DialerPermissions.canDrawOverlays(context), tc)
        Button(
            onClick = { DialerPermissions.openOverlaySettings(context) },
            Modifier.fillMaxWidth()
        ) { Text("Overlay Permission do") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { DialerPermissions.openAppSettings(context) },
            Modifier.fillMaxWidth()
        ) { Text("App Settings me saari permissions dekho") }

        SectionTitle("T9 Smart Dial — T9 wala keypad", tc)
        Text("T9 ON ho to keypad par naam ke aksharon wale digits dabate hi " +
            "matching contacts upar aa jaate hain. Jaise Rahul ke liye 72 dabao — " +
            "2=ABC, 3=DEF, 4=GHI, 5=JKL, 6=MNO, 7=PQRS, 8=TUV, 9=WXYZ. " +
            "Suggestion par tap = number bhar jayega, call icon = seedha call. " +
            "0 ko der tak dabane par '+' aata hai.",
            color = tc.copy(alpha = 0.65f), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ToggleRow("T9 Smart Dial (naam se contact khojo)", settings.t9Search, tc) {
            onChange(settings.copy(t9Search = it))
        }

        SectionTitle("Appearance — Light / Dark / Auto", tc)
        ThemeMode.entries.forEach { mode ->
            StyleRow(mode.label, settings.themeMode == mode, tc, dark) {
                onChange(settings.copy(themeMode = mode))
            }
        }

        SectionTitle("Effects", tc)
        ToggleRow("Liquid Glass effect", settings.liquidGlass, tc) {
            onChange(settings.copy(liquidGlass = it))
        }
        ToggleRow("Floating Hover (liquid lift + glow)", settings.liquidGlass, tc) {
            onChange(settings.copy(liquidGlass = it))
        }
        ToggleRow("Bouncy effect", settings.bouncyEffect, tc) {
            onChange(settings.copy(bouncyEffect = it))
        }
        ToggleRow("Button Stretch effect (halka stretch, spring-back)", settings.stretchEffect, tc) {
            onChange(settings.copy(stretchEffect = it))
        }
        ToggleRow("Haptic feedback (vibration)", settings.hapticFeedback, tc) {
            onChange(settings.copy(hapticFeedback = it))
        }
        Button(
            onClick = { Haptics.tick(context, true, 60) },
            Modifier.fillMaxWidth()
        ) { Text("Haptic Test") }
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun SectionTitle(text: String, tc: Color) {
    Spacer(Modifier.height(20.dp))
    Text(text, color = tc, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun StyleRow(label: String, selected: Boolean, tc: Color, dark: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .liquidFloat(true)
            .pressStretch(true, true)
            .liquidGlass(RoundedCornerShape(18.dp), dark, if (selected) 0.65f else 0.3f)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tc, modifier = Modifier.weight(1f))
        if (selected) Text("Abhi active hai", color = tc.copy(alpha = 0.65f), fontSize = 12.sp)
        RadioButton(selected, onClick)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean, tc: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tc, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Text(
            if (granted) "✔ Mili hui hai" else "✘ Nahi mili",
            color = if (granted) Color(0xFF22C55E) else Color(0xFFEF4444),
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, tc: Color, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tc, modifier = Modifier.weight(1f))
        Switch(value, onChange)
    }
}
