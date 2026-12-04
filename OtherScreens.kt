package com.kanhaiya.liquidglassdialer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun RecentsScreen(
    logs: List<CallLogEntry>, dark: Boolean,
    photoForNumber: (String) -> String?,
    onCallNumber: (String, String) -> Unit
) {
    val tc = if (dark) Color.White else Color(0xFF111827)
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Recents", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = tc)
        Spacer(Modifier.height(12.dp))
        if (logs.isEmpty()) {
            Text("Abhi koi call history nahi hai. Keypad se pehli call karo!",
                color = tc.copy(alpha = 0.6f))
        }
        LazyColumn {
            items(logs) { log ->
                Row(
                    Modifier.fillMaxWidth()
                        .liquidFloat(true)
                        .liquidGlass(shape = RoundedCornerShape(20.dp), dark = dark, alpha = 0.35f)
                        .clickable { onCallNumber(log.number, log.name) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Contact ki custom photo (agar lagi hai) yahan bhi dikhegi
                    ContactAvatar(log.name, log.number, photoForNumber(log.number), 44.dp, dark)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(log.name.ifEmpty { log.number }, color = tc, fontWeight = FontWeight.Medium)
                        Text("${log.number} • ${log.timeLabel}", color = tc.copy(alpha = 0.6f), fontSize = 13.sp)
                    }
                    Icon(
                        when (log.type) {
                            CallType.OUTGOING -> Icons.Filled.CallMade
                            CallType.INCOMING -> Icons.Filled.CallReceived
                            CallType.MISSED -> Icons.Filled.CallMissed
                        },
                        null,
                        tint = if (log.type == CallType.MISSED) Color.Red else tc.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Filled.Call, "Call", tint = Color(0xFF22C55E))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
fun ContactsScreen(
    contacts: List<Contact>, dark: Boolean,
    onAdd: (String, String) -> Unit,
    onToggleFav: (Contact) -> Unit,
    onCallContact: (Contact) -> Unit,
    onPhotoFromGallery: (Contact, Uri) -> Unit,
    onPhotoFromCamera: (Contact, String) -> Unit,
    onRemovePhoto: (Contact) -> Unit
) {
    val context = LocalContext.current
    val tc = if (dark) Color.White else Color(0xFF111827)
    var showAdd by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // Kis contact ke liye photo menu khula hai
    var photoTarget by remember { mutableStateOf<Contact?>(null) }
    // Camera ki pending file (photo kheenchne ke baad yahi path save hoga)
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    // Gallery / Photo Picker — Android ka naya photo picker, purane
    // phones par gallery khulta hai. Alag se storage permission ki
    // zaroorat nahi padti, phir bhi READ_MEDIA_IMAGES manifest me hai.
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTarget
        if (uri != null && target != null) onPhotoFromGallery(target, uri)
        photoTarget = null
    }
    // Camera — seedha photo kheecho aur contact par lagao
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val target = photoTarget
        val path = pendingCameraPath
        if (success && target != null && path != null) onPhotoFromCamera(target, path)
        pendingCameraPath = null
        photoTarget = null
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && photoTarget != null) {
            val (uri, path) = createCameraCapture(context)
            pendingCameraPath = path
            cameraLauncher.launch(uri)
        } else photoTarget = null
    }

    fun launchCamera() {
        if (DialerPermissions.has(context, android.Manifest.permission.CAMERA)) {
            val (uri, path) = createCameraCapture(context)
            pendingCameraPath = path
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val filtered = contacts.filter {
        it.name.contains(query, true) || it.number.contains(query)
    }.sortedWith(compareByDescending<Contact> { it.favourite }.thenBy { it.name })

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Contacts", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = tc, modifier = Modifier.weight(1f))
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.PersonAdd, "Add contact", tint = tc)
            }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("Search contacts") }, singleLine = true)
        Spacer(Modifier.height(6.dp))
        Text("Kisi contact ki photo par tap karo — gallery ya camera se uski apni profile photo lag jayegi.",
            color = tc.copy(alpha = 0.55f), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty())
            Text("Koi contact nahi mila. + se naya contact add karo.",
                color = tc.copy(alpha = 0.6f))
        LazyColumn {
            items(filtered) { c ->
                Row(
                    Modifier.fillMaxWidth()
                        .liquidFloat(true)
                        .liquidGlass(shape = RoundedCornerShape(20.dp), dark = dark, alpha = 0.35f)
                        .clickable { onCallContact(c) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Photo par tap = photo badlo; baaki row par tap = call
                    Box(Modifier.clickable { photoTarget = c }) {
                        ContactAvatar(c.name, c.number, c.photoUri, 48.dp, dark)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = tc, fontWeight = FontWeight.Medium)
                        Text(c.number, color = tc.copy(alpha = 0.6f), fontSize = 13.sp)
                    }
                    IconButton(onClick = { photoTarget = c }) {
                        Icon(Icons.Filled.PhotoCamera, "Profile photo lagao",
                            tint = tc.copy(alpha = 0.6f))
                    }
                    IconButton(onClick = { onToggleFav(c) }) {
                        Icon(
                            if (c.favourite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            "Favourite",
                            tint = if (c.favourite) Color(0xFFF59E0B) else tc.copy(alpha = 0.5f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(100.dp))
    }

    // Photo chunne ka menu — Gallery / Camera / Hatao
    if (photoTarget != null) {
        val target = photoTarget!!
        PhotoOptionsDialog(
            title = target.name.ifEmpty { target.number },
            photo = target.photoUri,
            number = target.number,
            dark = dark,
            hasPhoto = target.photoUri != null,
            onGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCamera = { launchCamera() },
            onRemove = { onRemovePhoto(target); photoTarget = null },
            onDismiss = { photoTarget = null }
        )
    }
    if (showAdd) AddContactDialog({ showAdd = false }) { n, num ->
        onAdd(n, num); showAdd = false
    }
}

@Composable
private fun PhotoOptionsDialog(
    title: String,
    photo: String?,
    number: String,
    dark: Boolean,
    hasPhoto: Boolean,
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { ContactAvatar(title, number, photo, 56.dp, dark) },
        title = { Text(title) },
        text = {
            Column {
                Text("Is contact ki profile photo kahan se lagayein?")
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onGallery, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PhotoLibrary, null)
                    Spacer(Modifier.width(10.dp))
                    Text("Gallery se photo chuno")
                }
                TextButton(onClick = onCamera, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PhotoCamera, null)
                    Spacer(Modifier.width(10.dp))
                    Text("Camera se photo kheecho")
                }
                if (hasPhoto) {
                    TextButton(onClick = onRemove, Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Delete, null)
                        Spacer(Modifier.width(10.dp))
                        Text("Photo hata do")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddContactDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Naya Contact") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Naam") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(number, { number = it }, label = { Text("Number") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Text("Contact banne ke baad uski photo par tap karke profile photo laga sakte ho.",
                    fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank() && number.isNotBlank()) onSave(name, number) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
