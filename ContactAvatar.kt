package com.kanhaiya.liquidglassdialer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Photo (file path ya content uri) ko chhota karke Bitmap me padho. */
private fun decodePhoto(context: android.content.Context, photo: String, maxPx: Int = 320): Bitmap? =
    runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (photo.startsWith("/")) BitmapFactory.decodeFile(photo, opts)
        else context.contentResolver.openInputStream(Uri.parse(photo))?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        var sample = 1
        while (opts.outWidth / sample > maxPx * 2 || opts.outHeight / sample > maxPx * 2) sample *= 2
        val real = BitmapFactory.Options().apply { inSampleSize = sample }
        if (photo.startsWith("/")) BitmapFactory.decodeFile(photo, real)
        else context.contentResolver.openInputStream(Uri.parse(photo))?.use {
            BitmapFactory.decodeStream(it, null, real)
        }
    }.getOrNull()

/**
 * Gol avatar — photo lagi ho to photo, warna naam ka pehla akshar.
 * Contacts, Recents aur Call screen teeno jagah yahi use hota hai.
 */
@Composable
fun ContactAvatar(
    name: String,
    number: String,
    photo: String?,
    size: Dp = 44.dp,
    dark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(photo) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo) {
        bitmap = if (photo.isNullOrBlank()) null
        else withContext(Dispatchers.IO) { decodePhoto(context, photo) }
    }
    val tc = if (dark) Color.White else Color(0xFF111827)
    Box(
        modifier.size(size).liquidGlass(CircleShape, dark, 0.5f),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = name.ifEmpty { number },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Text(
                (name.firstOrNull() ?: number.firstOrNull() ?: '?').toString(),
                color = tc, fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}
