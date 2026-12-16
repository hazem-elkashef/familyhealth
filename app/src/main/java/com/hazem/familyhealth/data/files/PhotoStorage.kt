package com.hazem.familyhealth.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Profile photos live in the app's private storage (filesDir/photos), so they stay
 * even if the user deletes the original from the gallery.
 * Every imported photo is rotated upright, centre-cropped to a square, scaled down
 * and saved as WebP (a few dozen KB instead of several MB).
 */
class PhotoStorage(private val context: Context) {

    private val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
    private val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }

    fun file(name: String?): File? = name?.let { File(photosDir, it) }?.takeIf { it.exists() }

    /** Temporary file the camera app writes into. */
    fun newCameraUri(): Uri {
        cameraDir.mkdirs()
        val file = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /** Imports a picked or captured image and returns the new file name. */
    suspend fun importProfilePhoto(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Not an image" }

        var sample = 1
        while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PROFILE_SIZE) sample *= 2
        val decoded = resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Could not decode image")

        val rotation = runCatching {
            resolver.openInputStream(uri).use { ExifInterface(it!!).rotationDegrees }
        }.getOrDefault(0)

        val upright = if (rotation != 0) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
        } else decoded

        val side = min(upright.width, upright.height)
        val square = Bitmap.createBitmap(upright, (upright.width - side) / 2, (upright.height - side) / 2, side, side)
        val target = min(side, PROFILE_SIZE)
        val scaled = if (side > target) Bitmap.createScaledBitmap(square, target, target, true) else square

        val name = "${UUID.randomUUID()}.webp"
        File(photosDir, name).outputStream().use { out ->
            @Suppress("DEPRECATION")
            val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            scaled.compress(format, 85, out)
        }

        // Clean up the camera's temporary file, if that's where the image came from
        if (uri.authority == "${context.packageName}.fileprovider") {
            cameraDir.listFiles()?.forEach { it.delete() }
        }
        name
    }

    fun delete(name: String?) {
        if (name != null) File(photosDir, name).delete()
    }

    private companion object {
        const val PROFILE_SIZE = 640
    }
}

/** Decodes an image file scaled down so its smaller side is about [targetPx]. */
fun decodeSampled(file: File, targetPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    val smaller = min(bounds.outWidth, bounds.outHeight)
    while (smaller / (sample * 2) >= max(targetPx, 1)) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}
