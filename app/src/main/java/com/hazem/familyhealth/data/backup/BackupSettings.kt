package com.hazem.familyhealth.data.backup

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BackupState {
    /** No backup folder chosen yet. */
    NOT_CONNECTED,
    /** Data changed since the last backup (orange cloud). */
    PENDING,
    RUNNING,
    /** Everything is backed up (green cloud). */
    UP_TO_DATE,
    ERROR,
    /** The chosen folder can't be reached any more (deleted, or permission lost): pick it again. */
    NEEDS_FOLDER,
    /** Encryption is on but the key isn't on this phone: the password must be entered again. */
    NEEDS_PASSWORD,
}

data class BackupStatus(
    val state: BackupState,
    val folderName: String? = null,
    val lastBackupAt: Long = 0L,
    val lastSize: Long = 0L,
    val error: String? = null,
)

/**
 * Backup preferences and live status (shared by the backup screen, the home cloud icon and the worker).
 * Backups go to a folder the user picks once (on the phone or in Google Drive) — no Google sign-in or API.
 */
class BackupSettings(context: Context) {
    private val prefs = context.getSharedPreferences("backup", Context.MODE_PRIVATE)

    private val _status = MutableStateFlow(load())
    val status: StateFlow<BackupStatus> = _status.asStateFlow()

    /** Tree URI of the chosen backup folder (persisted permission). */
    val folderUri: String? get() = prefs.getString("folder_uri", null)

    fun setFolder(uri: String, name: String?) {
        prefs.edit().putString("folder_uri", uri).putString("folder_name", name).remove("state").remove("error").apply()
        refresh()
    }

    val encrypted: Boolean get() = prefs.getBoolean("encrypted", false)

    /** True when the data changed after the last successful backup started. */
    val dirty: Boolean get() = prefs.getLong("changed_at", 1L) > prefs.getLong("backed_from", 0L)

    fun markChanged() {
        prefs.edit().putLong("changed_at", System.currentTimeMillis()).apply()
        refresh()
    }

    var state: BackupState?
        get() = prefs.getString("state", null)?.let { runCatching { BackupState.valueOf(it) }.getOrNull() }
        set(v) { prefs.edit().putString("state", v?.name).apply(); refresh() }

    /** [startedAt]: when this backup took its copy of the data (changes after it still count as new). */
    fun markSuccess(size: Long, startedAt: Long) {
        prefs.edit()
            .putLong("last_at", System.currentTimeMillis())
            .putLong("last_size", size)
            .putLong("backed_from", startedAt)
            .remove("error")
            .remove("state")
            .apply()
        refresh()
    }

    /** After a restore the data on the phone equals a backup. */
    fun markRestored() {
        prefs.edit().putLong("backed_from", System.currentTimeMillis()).remove("state").remove("error").apply()
        refresh()
    }

    fun markError(state: BackupState, message: String?) {
        prefs.edit().putString("state", state.name).putString("error", message).apply()
        refresh()
    }

    // ---- encryption keys ----

    fun setPassword(password: CharArray) {
        val salt = BackupCrypto.newSalt()
        val keys = BackupCrypto.deriveKeys(password, salt)
        prefs.edit()
            .putBoolean("encrypted", true)
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("keys", KeyVault.wrap(keys))
            .apply()
        refresh()
    }

    /** Remember keys that were just proven correct by a restore (same password, same salt). */
    fun rememberKeys(keys: ByteArray, salt: ByteArray) {
        prefs.edit()
            .putBoolean("encrypted", true)
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("keys", KeyVault.wrap(keys))
            .apply()
        refresh()
    }

    fun disableEncryption() {
        prefs.edit().putBoolean("encrypted", false).remove("salt").remove("keys").apply()
        refresh()
    }

    /** Keys and salt for encrypting, or null if they're missing on this phone. */
    fun keys(): Pair<ByteArray, ByteArray>? {
        val salt = prefs.getString("salt", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return null
        val keys = prefs.getString("keys", null)?.let(KeyVault::unwrap) ?: return null
        return keys to salt
    }

    private fun load(): BackupStatus {
        val stored = state
        val st = when {
            folderUri == null -> BackupState.NOT_CONNECTED
            stored != null -> stored
            dirty -> BackupState.PENDING
            else -> BackupState.UP_TO_DATE
        }
        return BackupStatus(
            state = st,
            folderName = prefs.getString("folder_name", null),
            lastBackupAt = prefs.getLong("last_at", 0L),
            lastSize = prefs.getLong("last_size", 0L),
            error = prefs.getString("error", null),
        )
    }

    private fun refresh() { _status.value = load() }
}
