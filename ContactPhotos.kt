package com.kanhaiya.liquidglassdialer

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Har contact ki custom profile photo yahan sambhali jaati hai.
 *
 * Gallery se chuni photo ka original URI kuch time baad expire ho
 * sakta hai, isliye photo ko app ke apne internal folder
 * (files/contact_photos/) me COPY karke rakhte hain — photo hamesha
 * bani rehti hai, app band karke kholne par bhi.
 *
 * Kaunsi photo kis number ki hai, ye SharedPreferences me
 * number (normalized) -> file path ke roop me save hota hai.
 * Isi liye photo Contacts, Recents aur Call screen — teeno jagah
 * dikhti hai, chahe contact phone se aaya ho ya app me banaya ho.
 */
class ContactPhotoStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("contact_photos", Context.MODE_PRIVATE)

    /** Saari saved photos: normalized number -> file path */
    fun loadAll(): Map<String, String> =
        prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()

    fun photoFor(number: String): String? = prefs.getString(normalizePhone(number), null)

    fun save(number: String, path: String) {
        prefs.edit().putString(normalizePhone(number), path).apply()
    }

    fun remove(number: String) {
        val old = photoFor(number)
        prefs.edit().remove(normalizePhone(number)).apply()
        if (old != null) runCatching { File(old).delete() }
    }
}

private fun photosDir(context: Context): File =
    File(context.filesDir, "contact_photos").apply { mkdirs() }

/** Gallery se mili photo (content URI) ko internal storage me copy karo. */
fun copyGalleryPhotoToInternal(context: Context, number: String, source: Uri): String? =
    runCatching {
        val file = File(photosDir(context), "contact_" + normalizePhone(number) + ".jpg")
        context.contentResolver.openInputStream(source)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        } ?: return null
        file.absolutePath
    }.getOrNull()

/**
 * Camera ke liye khaali file + uska Uri banao.
 * Pair(Uri, absolutePath) — photo kheechnne ke baad path seedha
 * ContactPhotoStore me save ho jayega.
 */
fun createCameraCapture(context: Context): Pair<Uri, String> {
    val file = File(photosDir(context), "camera_" + System.currentTimeMillis() + ".jpg")
    val uri = FileProvider.getUriForFile(
        context, context.packageName + ".fileprovider", file
    )
    return uri to file.absolutePath
}
