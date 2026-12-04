package com.kanhaiya.liquidglassdialer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DialerApp() }
    }
}

private enum class Tab(val label: String) { RECENTS("Recents"), KEYPAD("Keypad"), CONTACTS("Contacts") }

@Composable
fun DialerApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val photoStore = remember { ContactPhotoStore(context) }
    var settings by remember { mutableStateOf(store.load()) }
    fun update(s: AppSettings) { settings = s; store.save(s) }

    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val theme = styleTheme(settings.dialerStyle, dark)

    var tab by remember { mutableStateOf(Tab.KEYPAD) }
    var showSettings by remember { mutableStateOf(false) }
    var number by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(listOf<Contact>()) }
    var logs by remember { mutableStateOf(listOf<CallLogEntry>()) }
    // Har number ki custom profile photo: normalized number -> file path
    var photoMap by remember { mutableStateOf(photoStore.loadAll()) }
    // null = koi call nahi chal rahi
    var activeCall by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    fun photoFor(num: String): String? = photoMap[normalizePhone(num)]

    /** Permission milne ke baad phone ke asli contacts + call log load karo,
     *  aur har contact par uski saved custom photo lagao. */
    fun reloadFromDevice() {
        val deviceContacts = loadDeviceContacts(context)
        if (deviceContacts.isNotEmpty()) {
            val localOnly = contacts.filter { lc ->
                deviceContacts.none { normalizePhone(it.number) == normalizePhone(lc.number) }
            }
            contacts = (deviceContacts + localOnly).map {
                it.copy(photoUri = photoFor(it.number))
            }
        } else {
            contacts = contacts.map { it.copy(photoUri = photoFor(it.number)) }
        }
        val deviceLogs = loadDeviceCallLog(context)
        if (deviceLogs.isNotEmpty()) logs = deviceLogs
    }

    // ---- Saari runtime permissions ek saath mangna (call, contacts,
    //      call log, mic, camera, photos, notifications) ----
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { reloadFromDevice() }

    fun requestAllPermissions() {
        val missing = DialerPermissions.missingRuntime(context)
        if (missing.isNotEmpty()) permissionLauncher.launch(missing)
        else reloadFromDevice()
    }

    // App pehli baar khulte hi permissions maango + data load karo
    LaunchedEffect(Unit) { requestAllPermissions() }

    fun startCall(name: String, num: String, incoming: Boolean = false) {
        if (num.isBlank()) return
        activeCall = Triple(name, num, incoming)
        // Call ke dauraan background service — app background me mara nahi jayega
        CallService.start(context, name, num)
    }

    fun realCallIntent(num: String) {
        // CALL_PHONE permission ho to seedha asli call (ACTION_CALL),
        // warna system dialer khulega (ACTION_DIAL — bina permission ke)
        runCatching {
            if (DialerPermissions.has(context, Manifest.permission.CALL_PHONE)) {
                context.startActivity(
                    Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num)))
                )
            } else {
                context.startActivity(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(num)))
                )
            }
        }
    }

    // ---- Contact photo lagana / hatana ----
    fun setGalleryPhoto(contact: Contact, uri: Uri) {
        val path = copyGalleryPhotoToInternal(context, contact.number, uri) ?: return
        photoStore.save(contact.number, path)
        photoMap = photoStore.loadAll()
        contacts = contacts.map {
            if (normalizePhone(it.number) == normalizePhone(contact.number)) it.copy(photoUri = path) else it
        }
    }
    fun setCameraPhoto(contact: Contact, path: String) {
        photoStore.save(contact.number, path)
        photoMap = photoStore.loadAll()
        contacts = contacts.map {
            if (normalizePhone(it.number) == normalizePhone(contact.number)) it.copy(photoUri = path) else it
        }
    }
    fun removePhoto(contact: Contact) {
        photoStore.remove(contact.number)
        photoMap = photoStore.loadAll()
        contacts = contacts.map {
            if (normalizePhone(it.number) == normalizePhone(contact.number)) it.copy(photoUri = null) else it
        }
    }

    Box(Modifier.fillMaxSize().background(theme.wallpaper)) {
        if (activeCall != null) {
            val (n, num, incoming) = activeCall!!
            CallScreen(n, num, incoming, settings, photoUri = photoFor(num)) { dur, missed ->
                CallService.stop(context)
                val label = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                logs = listOf(
                    CallLogEntry(
                        System.currentTimeMillis(), n, num,
                        when { missed -> CallType.MISSED; incoming -> CallType.INCOMING; else -> CallType.OUTGOING },
                        label, dur
                    )
                ) + logs
                activeCall = null
            }
        } else if (showSettings) {
            SettingsScreen(settings, dark, ::update,
                onIncomingDemo = { showSettings = false; startCall("Demo Call", "98765 43210", true) },
                onRequestPermissions = { requestAllPermissions() },
                onClose = { showSettings = false })
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(settings.dialerStyle.label,
                        color = if (dark) Color.White else Color(0xFF111827),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        update(settings.copy(themeMode =
                            if (dark) ThemeMode.LIGHT else ThemeMode.DARK))
                    }) {
                        Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            "Theme badlo", tint = if (dark) Color.White else Color(0xFF111827))
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, "Settings",
                            tint = if (dark) Color.White else Color(0xFF111827))
                    }
                }
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.RECENTS -> RecentsScreen(logs, dark, ::photoFor) { num, n ->
                            number = num; tab = Tab.KEYPAD
                        }
                        Tab.KEYPAD -> KeypadScreen(
                            number = number,
                            onNumberChange = { number = it },
                            settings = settings, theme = theme, dark = dark,
                            contacts = contacts,
                            onSelectContact = { c ->
                                // T9 suggestion tap = uska number keypad me bhar do
                                number = c.number.filter { it.isDigit() || it == '+' }
                            },
                            onCallContact = { c ->
                                // T9 suggestion ke call icon = seedha usi ko call
                                startCall(c.name, c.number)
                                realCallIntent(c.number)
                            }
                        ) {
                            // Bada Call button: T9 naam-match ho to top suggestion
                            // ko call, warna jo number dial kiya hai usi ko call
                            val top = if (settings.t9Search) t9Search(contacts, number, 1).firstOrNull() else null
                            val callTop = top != null &&
                                (top.matchedBy == T9MatchBy.NAME_WORD_START || top.matchedBy == T9MatchBy.NAME_CONTAINS) &&
                                normalizePhone(top.contact.number) != normalizePhone(number)
                            if (callTop) {
                                startCall(top!!.contact.name, top.contact.number)
                                realCallIntent(top.contact.number)
                            } else {
                                startCall("", number)
                                realCallIntent(number)
                            }
                        }
                        Tab.CONTACTS -> ContactsScreen(contacts, dark,
                            onAdd = { n, num ->
                                contacts = contacts + Contact(System.currentTimeMillis(), n, num)
                            },
                            onToggleFav = { c ->
                                contacts = contacts.map { if (it.id == c.id) it.copy(favourite = !it.favourite) else it }
                            },
                            onCallContact = { c -> startCall(c.name, c.number) },
                            onPhotoFromGallery = { c, uri -> setGalleryPhoto(c, uri) },
                            onPhotoFromCamera = { c, path -> setCameraPhoto(c, path) },
                            onRemovePhoto = { c -> removePhoto(c) })
                    }
                }
            }
            FloatingNavBar(tab, settings, dark) { tab = it }
        }
    }
}

@Composable
private fun BoxScope.FloatingNavBar(
    tab: Tab, settings: AppSettings, dark: Boolean, onSelect: (Tab) -> Unit
) {
    val context = LocalContext.current
    val tabs = Tab.entries
    val index = tabs.indexOf(tab)
    val pillOffset by animateDpAsState(
        targetValue = (86 * index).dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "pillSlide"
    )
    Box(
        Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 22.dp)
            .liquidFloat(settings.liquidGlass)
            .liquidGlass(RoundedCornerShape(40.dp), dark, 0.55f)
            .padding(8.dp)
    ) {
        Box(Modifier.offset(x = pillOffset).size(width = 78.dp, height = 52.dp)
            .background(if (dark) Color.White.copy(0.28f) else Color.White.copy(0.85f),
                RoundedCornerShape(30.dp)))
        Row {
            tabs.forEach { t ->
                val selected = t == tab
                val tc = if (dark) Color.White else Color(0xFF111827)
                Column(
                    Modifier.width(86.dp)
                        .pressStretch(settings.bouncyEffect, settings.stretchEffect)
                        .clickable {
                            Haptics.tick(context, settings.hapticFeedback)
                            onSelect(t)
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        when (t) {
                            Tab.RECENTS -> Icons.Filled.History
                            Tab.KEYPAD -> Icons.Filled.Dialpad
                            Tab.CONTACTS -> Icons.Filled.Contacts
                        },
                        t.label, tint = tc.copy(alpha = if (selected) 1f else 0.55f)
                    )
                    Text(t.label, color = tc.copy(alpha = if (selected) 1f else 0.55f),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
