package com.hazem.familyhealth.data.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.File
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class WrongPasswordException : Exception("Wrong backup password or damaged file")

/**
 * Backup file format:
 *  plain:     "FHB0" | zip
 *  encrypted: "FHB1" | salt(16) | iv(16) | AES-256-CTR(zip) | HMAC-SHA256(32)
 *
 * The key comes from the backup password (PBKDF2, 150k rounds), never from the app PIN.
 * Encrypt-then-MAC with CTR streams any size without loading the file into memory,
 * and the MAC is checked before anything is decrypted.
 */
object BackupCrypto {
    private val MAGIC_PLAIN = "FHB0".toByteArray()
    private val MAGIC_ENC = "FHB1".toByteArray()
    private const val ITERATIONS = 150_000
    private const val BUFFER = 64 * 1024

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    /** 64 bytes: first half encrypts, second half authenticates. */
    fun deriveKeys(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 512)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.also { spec.clearPassword() }
    }

    fun isEncrypted(file: File): Boolean = file.inputStream().use { ins ->
        val head = ByteArray(4)
        ins.read(head) == 4 && head.contentEquals(MAGIC_ENC)
    }

    fun readSalt(file: File): ByteArray = DataInputStream(file.inputStream()).use { ins ->
        ins.skipBytes(4)
        ByteArray(16).also { ins.readFully(it) }
    }

    fun writePlain(zip: File, out: File) {
        out.outputStream().use { o ->
            o.write(MAGIC_PLAIN)
            zip.inputStream().use { it.copyTo(o, BUFFER) }
        }
    }

    fun encrypt(zip: File, out: File, keys: ByteArray, salt: ByteArray) {
        val iv = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/CTR/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(keys, 0, 32, "AES"), IvParameterSpec(iv))
        }
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(keys, 32, 32, "HmacSHA256")) }
        out.outputStream().buffered(BUFFER).use { o ->
            val header = MAGIC_ENC + salt + iv
            o.write(header); mac.update(header)
            zip.inputStream().use { ins ->
                val buf = ByteArray(BUFFER)
                while (true) {
                    val n = ins.read(buf); if (n < 0) break
                    val enc = cipher.update(buf, 0, n) ?: continue
                    o.write(enc); mac.update(enc)
                }
            }
            cipher.doFinal()?.let { if (it.isNotEmpty()) { o.write(it); mac.update(it) } }
            o.write(mac.doFinal())
        }
    }

    /** Opens the archive inside a backup file; throws [WrongPasswordException] if the MAC doesn't match. */
    fun decrypt(file: File, out: File, keys: ByteArray?) {
        if (!isEncrypted(file)) {
            file.inputStream().use { ins -> ins.skip(4); out.outputStream().use { ins.copyTo(it, BUFFER) } }
            return
        }
        requireNotNull(keys) { "Password needed" }
        val total = file.length()
        val headerLen = 4 + 16 + 16
        val bodyLen = total - headerLen - 32
        if (bodyLen < 0) throw WrongPasswordException()

        // 1) authenticate everything first
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(keys, 32, 32, "HmacSHA256")) }
        val expected = ByteArray(32)
        BufferedInputStream(file.inputStream(), BUFFER).use { ins ->
            copyRange(ins, total - 32) { b, n -> mac.update(b, 0, n) }
            DataInputStream(ins).readFully(expected)
        }
        if (!MessageDigest.isEqual(mac.doFinal(), expected)) throw WrongPasswordException()

        // 2) then decrypt
        DataInputStream(BufferedInputStream(file.inputStream(), BUFFER)).use { ins ->
            ins.skipBytes(4 + 16)
            val iv = ByteArray(16).also { ins.readFully(it) }
            val cipher = Cipher.getInstance("AES/CTR/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(keys, 0, 32, "AES"), IvParameterSpec(iv))
            }
            out.outputStream().buffered(BUFFER).use { o ->
                copyRange(ins, bodyLen) { b, n -> cipher.update(b, 0, n)?.let(o::write) }
                cipher.doFinal()?.let(o::write)
            }
        }
    }

    private inline fun copyRange(ins: InputStream, length: Long, sink: (ByteArray, Int) -> Unit) {
        val buf = ByteArray(BUFFER)
        var left = length
        while (left > 0) {
            val n = ins.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
            if (n < 0) throw WrongPasswordException()
            sink(buf, n)
            left -= n
        }
    }
}

/**
 * Keeps the derived backup keys on the device so automatic backups can run without
 * asking for the password. They are wrapped with a key that never leaves Android Keystore.
 */
object KeyVault {
    private const val ALIAS = "familyhealth_backup_wrap"

    private fun wrappingKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    fun wrap(secret: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrappingKey()) }
        val out = cipher.iv + cipher.doFinal(secret)
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun unwrap(stored: String): ByteArray? = runCatching {
        val all = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(128, all, 0, 12))
        }
        cipher.doFinal(all, 12, all.size - 12)
    }.getOrNull()
}
