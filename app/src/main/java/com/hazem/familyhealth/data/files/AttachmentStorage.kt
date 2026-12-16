package com.hazem.familyhealth.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max

/** An imported file that is not yet saved with a record. */
data class ImportedFile(
    val fileName: String,
    val mimeType: String,
    val displayName: String,
    val sizeBytes: Long,
)

/**
 * Attachments are copied into the app's private storage (filesDir/attachments), so they
 * survive even if the user deletes the original from the gallery or the phone.
 * Photos are rotated upright, scaled to at most 2000px and saved as WebP
 * (typically 200–500 KB instead of 5–15 MB). PDFs and other files are copied as they are.
 */
class AttachmentStorage(private val context: Context) {

    private val dir = File(context.filesDir, "attachments").apply { mkdirs() }
    private val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
    private val shareDir = File(context.cacheDir, "share").apply { mkdirs() }

    fun file(fileName: String): File = File(dir, fileName)

    fun newCameraUri(): Uri {
        cameraDir.mkdirs()
        val f = File(cameraDir, "doc_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
    }

    suspend fun import(uri: Uri): ImportedFile = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: guessMime(uri)
        val originalName = queryName(uri) ?: "file"
        val result = if (mime.startsWith("image/") && mime != "image/gif") {
            importImage(uri, originalName)
        } else {
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: originalName.substringAfterLast('.', "bin")
            val name = "${UUID.randomUUID()}.$ext"
            val target = File(dir, name)
            resolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Cannot open file" }
                target.outputStream().use { input.copyTo(it) }
            }
            ImportedFile(name, mime, originalName, target.length())
        }
        if (uri.authority == "${context.packageName}.fileprovider") cameraDir.listFiles()?.forEach { it.delete() }
        result
    }

    private fun importImage(uri: Uri, originalName: String): ImportedFile {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0) { "Not an image" }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        var bitmap = resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Could not decode image")

        val rotation = runCatching { resolver.openInputStream(uri).use { ExifInterface(it!!).rotationDegrees } }.getOrDefault(0)
        if (rotation != 0) {
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
        }
        val longest = max(bitmap.width, bitmap.height)
        if (longest > MAX_SIDE) {
            val f = MAX_SIDE.toFloat() / longest
            bitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width * f).toInt(), (bitmap.height * f).toInt(), true)
        }
        val name = "${UUID.randomUUID()}.webp"
        val target = File(dir, name)
        target.outputStream().use { out ->
            @Suppress("DEPRECATION")
            val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            bitmap.compress(format, 80, out)
        }
        val display = originalName.substringBeforeLast('.') + ".webp"
        return ImportedFile(name, "image/webp", display, target.length())
    }

    fun delete(fileName: String) {
        File(dir, fileName).delete()
    }

    fun deleteAll(fileNames: Collection<String>) = fileNames.forEach(::delete)

    /** A content:// URI other apps can read, with a friendly file name. */
    fun shareUri(fileName: String, displayName: String): Uri = shareUri(file(fileName), displayName)

    /** Shares any app file (attachment or generated report) under a friendly name. */
    fun shareUri(source: File, displayName: String): Uri {
        val folder = File(shareDir, source.nameWithoutExtension).apply { mkdirs() }
        val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { source.name }
        val copy = File(folder, safeName)
        if (source.absolutePath != copy.absolutePath) source.copyTo(copy, overwrite = true)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
    }

    /** Attachments by name; generated reports are passed as absolute paths. */
    fun resolve(fileNameOrPath: String): File =
        if (fileNameOrPath.startsWith("/")) File(fileNameOrPath) else file(fileNameOrPath)

    /** Copies an attachment to a location the user picked (Save to phone). */
    suspend fun exportTo(fileName: String, target: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(target).use { out ->
            requireNotNull(out)
            resolve(fileName).inputStream().use { it.copyTo(out) }
        }
    }

    private fun queryName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun guessMime(uri: Uri): String {
        val ext = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    private companion object {
        const val MAX_SIDE = 2000
    }
}
