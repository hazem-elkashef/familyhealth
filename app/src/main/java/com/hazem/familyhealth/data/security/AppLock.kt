package com.hazem.familyhealth.data.security

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AutoLock(val millis: Long) {
    IMMEDIATELY(0L),
    ONE_MINUTE(60_000L),
    FIVE_MINUTES(5 * 60_000L),
}

sealed interface UnlockResult {
    data object Success : UnlockResult
    data class Wrong(val attemptsLeft: Int) : UnlockResult
    data class LockedOut(val secondsLeft: Int) : UnlockResult
}

/**
 * App lock: PIN (4–6 digits), fingerprint / face, auto-lock and screen privacy.
 *
 * The PIN itself is never stored: only a salted PBKDF2 hash.
 * Auto-lock: leaving with Home / Recents or turning the screen off starts the timer.
 * Short trips to other apps the app opened itself (camera, gallery, share, WhatsApp)
 * only lock after [EXTERNAL_GRACE_MS], so picking a photo doesn't ask for the PIN again.
 */
class AppLock(private val context: Context) {

    private val prefs = context.getSharedPreferences("app_lock", Context.MODE_PRIVATE)

    private val _locked = MutableStateFlow(isPinSet)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _screenSecure = MutableStateFlow(prefs.getBoolean(KEY_SECURE, false))
    val screenSecure: StateFlow<Boolean> = _screenSecure.asStateFlow()

    /** Bumped on every settings change so screens can refresh. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private var stoppedAt: Long? = null
    private var userLeft = false

    /**
     * عدد عمليات «اختيار من خارج التطبيق» الشغالة (منتقي جهات الاتصال، الكاميرا، المعرض، الملفات).
     * وهي شغالة مينفعش القفل يتفعّل لما نرجع، لأن الرجوع ده جزء من نفس الجلسة مش خروج من التطبيق.
     */
    private var externalFlow = 0

    // ---------------- settings ----------------

    val isPinSet: Boolean get() = prefs.contains(KEY_HASH)
    val pinLength: Int get() = prefs.getInt(KEY_LENGTH, 4)

    var biometricEnabled: Boolean
        get() = isPinSet && prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) { prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply(); _version.value++ }

    var autoLock: AutoLock
        get() = runCatching { AutoLock.valueOf(prefs.getString(KEY_AUTO, null) ?: "") }.getOrDefault(AutoLock.IMMEDIATELY)
        set(value) { prefs.edit().putString(KEY_AUTO, value.name).apply(); _version.value++ }

    var screenSecureEnabled: Boolean
        get() = _screenSecure.value
        set(value) { prefs.edit().putBoolean(KEY_SECURE, value).apply(); _screenSecure.value = value; _version.value++ }

    fun biometricAvailable(): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    fun setPin(pin: String) {
        require(pin.length in 4..6 && pin.all(Char::isDigit))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
            .putInt(KEY_LENGTH, pin.length)
            .putInt(KEY_FAILS, 0)
            .remove(KEY_LOCKOUT)
            .apply()
        _version.value++
    }

    fun removePin() {
        prefs.edit().remove(KEY_HASH).remove(KEY_SALT).remove(KEY_LENGTH).remove(KEY_BIOMETRIC).remove(KEY_FAILS).remove(KEY_LOCKOUT).apply()
        _locked.value = false
        _version.value++
    }

    // ---------------- unlocking ----------------

    /** Checks the PIN without unlocking (used before changing or removing it). */
    fun verify(pin: String): UnlockResult {
        lockoutSecondsLeft().takeIf { it > 0 }?.let { return UnlockResult.LockedOut(it) }
        val salt = prefs.getString(KEY_SALT, null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return UnlockResult.Success
        val stored = prefs.getString(KEY_HASH, null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return UnlockResult.Success
        if (MessageDigest.isEqual(stored, hash(pin, salt))) {
            prefs.edit().putInt(KEY_FAILS, 0).remove(KEY_LOCKOUT).apply()
            return UnlockResult.Success
        }
        val fails = prefs.getInt(KEY_FAILS, 0) + 1
        return if (fails >= MAX_ATTEMPTS) {
            // Each further lockout doubles the wait: 30s, 60s, 120s …
            val rounds = prefs.getInt(KEY_ROUNDS, 0)
            val wait = 30_000L shl rounds.coerceAtMost(5)
            prefs.edit().putInt(KEY_FAILS, 0).putInt(KEY_ROUNDS, rounds + 1)
                .putLong(KEY_LOCKOUT, System.currentTimeMillis() + wait).apply()
            UnlockResult.LockedOut((wait / 1000).toInt())
        } else {
            prefs.edit().putInt(KEY_FAILS, fails).apply()
            UnlockResult.Wrong(MAX_ATTEMPTS - fails)
        }
    }

    fun unlockWithPin(pin: String): UnlockResult = verify(pin).also {
        if (it == UnlockResult.Success) unlock()
    }

    /** After a successful fingerprint / face check. */
    fun unlock() {
        prefs.edit().putInt(KEY_ROUNDS, 0).putInt(KEY_FAILS, 0).remove(KEY_LOCKOUT).apply()
        _locked.value = false
    }

    fun lockoutSecondsLeft(): Int {
        val until = prefs.getLong(KEY_LOCKOUT, 0L)
        val left = until - System.currentTimeMillis()
        return if (left > 0) ((left + 999) / 1000).toInt() else 0
    }

    // ---------------- auto-lock (called by MainActivity) ----------------

    fun beginExternalFlow() {
        externalFlow++
    }

    fun endExternalFlow() {
        externalFlow = (externalFlow - 1).coerceAtLeast(0)
        if (externalFlow == 0) {
            // الرجوع من الاختيار نفسه ما يحسبش خروجًا من التطبيق
            stoppedAt = null
            userLeft = false
        }
    }

    fun onUserLeaveHint() {
        if (externalFlow > 0) return
        userLeft = true
        // Lock right away so the Recents preview already shows the lock screen
        if (isPinSet && autoLock == AutoLock.IMMEDIATELY) _locked.value = true
    }

    fun onScreenOff() {
        userLeft = true
        if (stoppedAt == null) stoppedAt = SystemClock.elapsedRealtime()
        if (isPinSet && autoLock == AutoLock.IMMEDIATELY) _locked.value = true
    }

    fun onStop(changingConfigurations: Boolean) {
        if (changingConfigurations) return
        stoppedAt = SystemClock.elapsedRealtime()
    }

    fun onStart() {
        if (externalFlow > 0) { stoppedAt = null; userLeft = false; return }
        val since = stoppedAt ?: return
        val away = SystemClock.elapsedRealtime() - since
        val limit = if (userLeft) autoLock.millis else maxOf(autoLock.millis, EXTERNAL_GRACE_MS)
        if (isPinSet && away >= limit) _locked.value = true
        stoppedAt = null
        userLeft = false
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.also { spec.clearPassword() }
    }

    private companion object {
        const val KEY_HASH = "pin_hash"
        const val KEY_SALT = "pin_salt"
        const val KEY_LENGTH = "pin_length"
        const val KEY_BIOMETRIC = "biometric"
        const val KEY_AUTO = "auto_lock"
        const val KEY_SECURE = "screen_secure"
        const val KEY_FAILS = "failed_attempts"
        const val KEY_ROUNDS = "lockout_rounds"
        const val KEY_LOCKOUT = "lockout_until"
        const val MAX_ATTEMPTS = 5
        const val ITERATIONS = 60_000
        const val EXTERNAL_GRACE_MS = 3 * 60_000L
    }
}
