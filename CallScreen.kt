package com.kanhaiya.liquidglassdialer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Call screen — outgoing + incoming, style ke hisaab se badalta hai. */
@Composable
fun CallScreen(
    name: String, number: String, incoming: Boolean,
    settings: AppSettings,
    photoUri: String? = null,
    onEnd: (durationSec: Int, missed: Boolean) -> Unit
) {
    val context = LocalContext.current
    val theme = styleTheme(settings.effectiveCallStyle, dark = true)
    var connected by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var hold by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (incoming) Haptics.ringPattern(context, settings.hapticFeedback)
        else { delay(1200); connected = true; Haptics.tick(context, settings.hapticFeedback, 40) }
    }
    LaunchedEffect(connected, hold) {
        while (connected && !hold) { delay(1000); seconds++ }
    }

    Column(
        Modifier.fillMaxSize().background(theme.wallpaper)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(50.dp))
        // Ringing / profile avatar — contact ki custom photo lagi ho
        // to wahi badi gol photo dikhegi, warna naam ka pehla akshar
        Box(Modifier.liquidFloat(true)) {
            ContactAvatar(name, number, photoUri, 110.dp, dark = true)
        }
        Spacer(Modifier.height(18.dp))
        Text(name.ifEmpty { number }, fontSize = 28.sp,
            color = Color.White, fontWeight = FontWeight.SemiBold)
        Text(
            when {
                incoming && !connected -> "Incoming call…"
                hold -> "On hold"
                connected -> "%02d:%02d".format(seconds / 60, seconds % 60)
                else -> "Calling…"
            },
            color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp
        )
        Spacer(Modifier.weight(1f))

        if (connected) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                CallControl("Mute", Icons.Filled.MicOff, muted) { muted = !muted }
                CallControl("Speaker", Icons.Filled.VolumeUp, speaker) { speaker = !speaker }
                CallControl("Hold", Icons.Filled.Pause, hold) { hold = !hold }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                CallControl("Video", Icons.Filled.Videocam, false) {}
                CallControl("Bluetooth", Icons.Filled.Bluetooth, false) {}
                CallControl("Keypad", Icons.Filled.Dialpad, false) {}
            }
            Spacer(Modifier.height(28.dp))
        }

        if (incoming && !connected) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EndButton(Color(0xFFEF4444)) {
                    onEnd(0, true) // Decline = missed call
                }
                Box(
                    Modifier.size(78.dp)
                        .liquidFloat(true)
                        .pressStretch(true, true)
                        .background(theme.callGreen, CircleShape)
                        .clickable {
                            connected = true
                            Haptics.tick(context, settings.hapticFeedback, 40)
                        },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Call, "Accept", tint = Color.White, modifier = Modifier.size(34.dp)) }
            }
        } else {
            EndButton(Color(0xFFEF4444)) {
                Haptics.tick(context, settings.hapticFeedback, 40)
                onEnd(seconds, false)
            }
        }
        Spacer(Modifier.height(36.dp))
    }
}

@Composable
private fun EndButton(color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).liquidFloat(true).pressStretch(true, true)
            .background(color, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Filled.CallEnd, "End call", tint = Color.White, modifier = Modifier.size(32.dp)) }
}

@Composable
private fun CallControl(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean, onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(62.dp).liquidFloat(true).pressStretch(true, true)
                .liquidGlass(CircleShape, true, if (active) 0.85f else 0.4f)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { Icon(icon, label, tint = Color.White) }
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}
