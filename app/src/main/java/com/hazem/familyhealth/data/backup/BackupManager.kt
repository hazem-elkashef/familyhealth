package com.hazem.familyhealth.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hazem.familyhealth.FamilyHealthApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backs up everything (database, profile photos, attachments) as one file into a folder the user
 * picked once (on the phone or in Google Drive, through Android's file picker). Automatic backup runs
 * once a week, only if the data changed; the newest [KEEP] backups are kept.
 */
class BackupManager(private val context: Context, val settings: BackupSettings) {

    private val app get() = context.applicationContext as FamilyHealthApp
    private val lock = Mutex()

    @Volatile var restoring = false
        private set

    // ---------------- folder ----------------

    /** Remembers the folder the user picked and keeps access to it after restarts. */
    fun setFolder(tree: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.takePersistableUriPermission(tree, flags) }
        settings.setFolder(tree.toString(), folderName(tree))
        applySchedule()
    }

    private fun folderName(tree: Uri): String? = runCatching {
        val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        context.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    // ---------------- scheduling ----------------

    /** Called whenever data changes: only marks it, the weekly job does the work. */
    fun onDataChanged() {
        if (restoring) return
        settings.markChanged()
    }

    /** Backup right now (cloud icon / button), even if nothing changed. */
    fun backupNow() {
        if (settings.folderUri == null) return
        settings.state = BackupState.RUNNING
        val work = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInputData(workDataOf(KEY_FORCE to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.REPLACE, work)
    }

    /** Weekly automatic backup (skipped when nothing changed). */
    fun applySchedule() {
        val wm = WorkManager.getInstance(context)
        if (settings.folderUri == null) {
            wm.cancelUniqueWork(WORK_PERIODIC)
        } else {
            val work = PeriodicWorkRequestBuilder<BackupWorker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            wm.enqueueUniquePeriodicWork(WORK_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, work)
        }
    }

    // ---------------- backup ----------------

    /** Runs one backup now (used by the worker). */
    suspend fun runBackup(force: Boolean): Result<Unit> = lock.withLock {
        if (restoring) return Result.success(Unit)
        val tree = settings.folderUri?.let(Uri::parse) ?: return Result.success(Unit)
        if (!force && !settings.dirty) return Result.success(Unit)
        settings.state = BackupState.RUNNING
        val startedAt = System.currentTimeMillis()
        val work = File(context.cacheDir, "backup_out").apply { deleteRecursively(); mkdirs() }
        try {
            val zip = File(work, "data.zip")
            writeArchive(zip)
            val out = File(work, "backup.fhb")
            if (settings.encrypted) {
                val (keys, salt) = settings.keys() ?: run {
                    settings.markError(BackupState.NEEDS_PASSWORD, null)
                    return Result.failure(IllegalStateException("password"))
                }
                BackupCrypto.encrypt(zip, out, keys, salt)
            } else {
                BackupCrypto.writePlain(zip, out)
            }
            zip.delete()
            withContext(Dispatchers.IO) { writeToFolder(tree, out) }
            settings.markSuccess(out.length(), startedAt)
            Result.success(Unit)
        } catch (e: FolderMissingException) {
            settings.markError(BackupState.NEEDS_FOLDER, null)
            Result.failure(e)
        } catch (e: Exception) {
            settings.markError(BackupState.ERROR, e.message)
            Result.failure(e)
        } finally {
            work.deleteRecursively()
        }
    }

    /** Copies [file] into the folder with a dated name, then deletes all but the newest [KEEP] backups. */
    private fun writeToFolder(tree: Uri, file: File) {
        val resolver = context.contentResolver
        val dirId = try { DocumentsContract.getTreeDocumentId(tree) } catch (e: Exception) { throw FolderMissingException() }
        val dir = DocumentsContract.buildDocumentUriUsingTree(tree, dirId)
        val name = PREFIX + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.US)) + EXT
        val doc = try {
            DocumentsContract.createDocument(resolver, dir, "application/octet-stream", name)
        } catch (e: SecurityException) { throw FolderMissingException() } catch (e: FileNotFoundException) { throw FolderMissingException() }
            ?: throw FolderMissingException()
        try {
            resolver.openOutputStream(doc, "w")!!.use { o -> file.inputStream().use { it.copyTo(o, 256 * 1024) } }
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, doc) }
            throw e
        }
        // Keep only the newest backups (names sort by date)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, dirId)
        val found = mutableListOf<Pair<String, String>>() // name to documentId
        resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val n = c.getString(1) ?: continue
                if (n.startsWith(PREFIX) && n.endsWith(EXT)) found += n to c.getString(0)
            }
        }
        found.sortedByDescending { it.first }.drop(KEEP).forEach { (_, id) ->
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
        }
    }

    /** Database (consistent copy) + photos + attachments + a small manifest, zipped. */
    private suspend fun writeArchive(zip: File) = withContext(Dispatchers.IO) {
        val db = app.database
        // Flush the write-ahead log into the main file so one file holds everything
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val dbFile = context.getDatabasePath(DB_NAME)
        ZipOutputStream(zip.outputStream().buffered(256 * 1024)).use { z ->
            z.setLevel(Deflater.BEST_SPEED)
            val manifest = JSONObject()
                .put("app", "FamilyHealth")
                .put("format", 1)
                .put("createdAt", System.currentTimeMillis())
                .put("dbVersion", db.openHelper.readableDatabase.version)
            z.putNextEntry(ZipEntry("manifest.json")); z.write(manifest.toString().toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("db/$DB_NAME")); dbFile.inputStream().use { it.copyTo(z) }; z.closeEntry()
            for (folder in listOf("photos", "attachments")) {
                File(context.filesDir, folder).listFiles()?.filter { it.isFile }?.forEach { f ->
                    z.putNextEntry(ZipEntry("$folder/${f.name}")); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
                }
            }
        }
    }

    // ---------------- restore ----------------

    /** Name and size of a backup file the user picked. */
    fun fileInfo(uri: Uri): Pair<String, Long> {
        var name = "backup"; var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) { name = c.getString(0) ?: name; size = if (c.isNull(1)) 0L else c.getLong(1) }
        }
        return name to size
    }

    /** Copies the picked backup file into the cache; returns the local file (still encrypted if it was). */
    suspend fun copyIn(uri: Uri): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        val f = File(dir, "backup.fhb")
        context.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { i.copyTo(it, 256 * 1024) } }
        f
    }

    fun isEncrypted(file: File) = BackupCrypto.isEncrypted(file)

    /**
     * Replaces all local data with the backup. Throws [WrongPasswordException] for a wrong
     * password. On success the app must restart (the database was swapped underneath it).
     */
    suspend fun restore(file: File, password: CharArray?) = withContext(Dispatchers.IO) {
        lock.withLock {
            val dir = file.parentFile!!
            var keys: ByteArray? = null
            var salt: ByteArray? = null
            if (BackupCrypto.isEncrypted(file)) {
                salt = BackupCrypto.readSalt(file)
                keys = BackupCrypto.deriveKeys(requireNotNull(password) { "Password needed" }, salt)
            }
            val zip = File(dir, "data.zip")
            BackupCrypto.decrypt(file, zip, keys)
            file.delete()

            // Unpack into a staging folder first; only touch real data once it's all there
            val staging = File(dir, "staging").apply { deleteRecursively(); mkdirs() }
            ZipInputStream(zip.inputStream().buffered(256 * 1024)).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    val name = e.name
                    if (e.isDirectory || name.contains("..") || name.startsWith("/")) continue
                    val target = File(staging, name).apply { parentFile?.mkdirs() }
                    target.outputStream().use { z.copyTo(it) }
                }
            }
            zip.delete()
            val manifest = File(staging, "manifest.json")
            val stagedDb = File(staging, "db/$DB_NAME")
            if (!manifest.exists() || !stagedDb.exists()) throw IOException("Not a FamilyHealth backup")

            restoring = true
            WorkManager.getInstance(context).cancelAllWork()
            app.database.close()
            val dbFile = context.getDatabasePath(DB_NAME)
            listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }
            stagedDb.copyTo(dbFile, overwrite = true)
            for (folder in listOf("photos", "attachments")) {
                val live = File(context.filesDir, folder)
                live.deleteRecursively()
                File(staging, folder).takeIf { it.exists() }?.copyRecursively(live, overwrite = true) ?: live.mkdirs()
            }
            staging.deleteRecursively()

            if (keys != null && salt != null) settings.rememberKeys(keys, salt) else settings.disableEncryption()
            settings.markRestored()
        }
    }

    /** Starts the app again from scratch (after a restore). */
    fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (intent != null) context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }

    companion object {
        const val PREFIX = "FamilyHealth_backup_"
        const val EXT = ".fhb"
        /** How many backups to keep in the folder. */
        const val KEEP = 2
        const val KEY_FORCE = "force"
        const val DB_NAME = "familyhealth.db"
        private const val WORK_NOW = "backup_now"
        private const val WORK_PERIODIC = "backup_periodic"
    }
}

class FolderMissingException : Exception("Backup folder not reachable")

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = (applicationContext as FamilyHealthApp).backupManager
        val r = manager.runBackup(force = inputData.getBoolean(BackupManager.KEY_FORCE, false))
        return if (r.isSuccess) Result.success() else Result.failure()
    }
}
