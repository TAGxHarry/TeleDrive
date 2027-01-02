package com.teledrive.app.data

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CryptoVault {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "teledrive_vault_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "enc:v1:"
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    fun encryptString(plain: String): String {
        if (plain.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            plain
        }
    }

    fun decryptString(stored: String): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(PREFIX)) return stored
        return try {
            val raw = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            if (raw.size <= IV_LEN) return ""
            val iv = raw.copyOfRange(0, IV_LEN)
            val cipherText = raw.copyOfRange(IV_LEN, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Throwable) {
            ""
        }
    }

    fun getOrCreateTdlibDbKey(prefs: SharedPreferences): ByteArray {
        val existingEnc = prefs.getString("tdlib_db_key_v1", null)
        if (!existingEnc.isNullOrBlank()) {
            val dec = decryptString(existingEnc)
            if (dec.isNotBlank()) {
                return try {
                    Base64.decode(dec, Base64.NO_WRAP)
                } catch (_: Throwable) {
                    ByteArray(0)
                }
            }
        }
        val keyBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val encoded = Base64.encodeToString(keyBytes, Base64.NO_WRAP)
        prefs.edit().putString("tdlib_db_key_v1", encryptString(encoded)).apply()
        return keyBytes
    }

    private val BIDI_AND_CONTROL_REGEX = Regex("[\\u0000-\\u001F\\u007F\\u202A-\\u202E\\u2066-\\u2069]")

    fun sanitizeInput(raw: String, maxLen: Int = 400, allowNewlines: Boolean = false): String {
        val cleaned = raw.replace(BIDI_AND_CONTROL_REGEX) { m ->
            if (allowNewlines && (m.value == "\n" || m.value == "\r")) m.value else ""
        }.trim()
        return if (cleaned.length > maxLen) cleaned.substring(0, maxLen) else cleaned
    }

    fun sanitizeFileName(raw: String): String {
        val noCtrl = raw.replace(BIDI_AND_CONTROL_REGEX, "")
        val base = java.io.File(noCtrl.replace('\\', '/')).name
            .replace("..", "_")
            .replace("[", "_")
            .replace("]", "_")
            .trim()
        val safe = if (base.isBlank() || base == "." || base == "..") "file_${System.currentTimeMillis()}" else base
        return if (safe.length > 180) safe.substring(0, 180) else safe
    }

    private const val VAULT_MAGIC = "TDV1"
    private const val PBKDF2_ITERATIONS = 100_000

    private fun deriveVaultKey(password: String, salt: ByteArray): javax.crypto.spec.SecretKeySpec {
        val factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        return javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
    }

    private fun savePrefHash(prefs: SharedPreferences, key: String, secret: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveVaultKey(secret, salt).encoded
        val payload = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + Base64.encodeToString(hash, Base64.NO_WRAP)
        prefs.edit().putString(key, encryptString(payload)).apply()
    }

    private fun verifyPrefHash(prefs: SharedPreferences, key: String, secret: String): Boolean {
        val stored = decryptString(prefs.getString(key, "") ?: "")
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val actual = deriveVaultKey(secret, salt).encoded
            java.security.MessageDigest.isEqual(expected, actual)
        } catch (_: Throwable) {
            false
        }
    }

    fun saveVaultPassword(prefs: SharedPreferences, password: String) =
        savePrefHash(prefs, "vault_pw_hash_v1", password)

    fun hasVaultPassword(prefs: SharedPreferences): Boolean =
        !prefs.getString("vault_pw_hash_v1", null).isNullOrBlank()

    fun exportVaultPasswordHash(prefs: SharedPreferences): String? {
        val dec = decryptString(prefs.getString("vault_pw_hash_v1", "") ?: "")
        return dec.takeIf { it.contains(":") }
    }

    fun importVaultPasswordHash(prefs: SharedPreferences, payload: String) {
        if (payload.contains(":")) {
            prefs.edit().putString("vault_pw_hash_v1", encryptString(payload)).apply()
        }
    }

    fun verifyVaultPassword(prefs: SharedPreferences, password: String): Boolean =
        verifyPrefHash(prefs, "vault_pw_hash_v1", password)

    fun saveAppLockPin(prefs: SharedPreferences, pin: String) =
        savePrefHash(prefs, "app_lock_pin_hash_v1", pin)

    fun hasAppLockPin(prefs: SharedPreferences): Boolean =
        !prefs.getString("app_lock_pin_hash_v1", null).isNullOrBlank()

    fun exportAppLockPinHash(prefs: SharedPreferences): String? {
        val dec = decryptString(prefs.getString("app_lock_pin_hash_v1", "") ?: "")
        return dec.takeIf { it.contains(":") }
    }

    fun importAppLockPinHash(prefs: SharedPreferences, payload: String) {
        if (payload.contains(":")) {
            prefs.edit().putString("app_lock_pin_hash_v1", encryptString(payload)).apply()
        }
    }

    fun clearAppLockPin(prefs: SharedPreferences) {
        prefs.edit().remove("app_lock_pin_hash_v1").apply()
    }

    fun verifyAppLockPin(prefs: SharedPreferences, pin: String): Boolean =
        verifyPrefHash(prefs, "app_lock_pin_hash_v1", pin)

    fun encryptVaultFile(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        password: String,
        originalName: String
    ) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveVaultKey(password, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))

        output.write(VAULT_MAGIC.toByteArray(Charsets.US_ASCII))
        output.write(salt)
        output.write(iv)

        val nameBytes = sanitizeFileName(originalName).toByteArray(Charsets.UTF_8)
        val lenBytes = java.nio.ByteBuffer.allocate(4).putInt(nameBytes.size).array()
        javax.crypto.CipherOutputStream(output, cipher).use { cos ->
            cos.write(lenBytes)
            cos.write(nameBytes)
            val buf = ByteArray(64 * 1024)
            while (true) {
                val r = input.read(buf)
                if (r <= 0) break
                cos.write(buf, 0, r)
            }
        }
    }

    fun decryptVaultFile(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        password: String
    ): String? {
        return try {
            val magic = ByteArray(4)
            if (input.read(magic) != 4 || String(magic, Charsets.US_ASCII) != VAULT_MAGIC) return null
            val salt = ByteArray(16)
            val iv = ByteArray(12)
            if (input.read(salt) != 16 || input.read(iv) != 12) return null

            val key = deriveVaultKey(password, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))

            javax.crypto.CipherInputStream(input, cipher).use { cis ->
                val lenBytes = ByteArray(4)
                var readLen = 0
                while (readLen < 4) {
                    val r = cis.read(lenBytes, readLen, 4 - readLen)
                    if (r < 0) return null
                    readLen += r
                }
                val nameLen = java.nio.ByteBuffer.wrap(lenBytes).int
                if (nameLen <= 0 || nameLen > 1024) return null
                val nameBytes = ByteArray(nameLen)
                var readName = 0
                while (readName < nameLen) {
                    val r = cis.read(nameBytes, readName, nameLen - readName)
                    if (r < 0) return null
                    readName += r
                }
                val originalName = sanitizeFileName(String(nameBytes, Charsets.UTF_8))
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val r = cis.read(buf)
                    if (r < 0) break
                    if (r > 0) output.write(buf, 0, r)
                }
                originalName
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun encryptVaultString(plain: String, password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveVaultKey(password, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val out = ByteArray(16 + 12 + enc.size)
        System.arraycopy(salt, 0, out, 0, 16)
        System.arraycopy(iv, 0, out, 16, 12)
        System.arraycopy(enc, 0, out, 28, enc.size)
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decryptVaultString(b64: String, password: String): String? {
        return try {
            val raw = Base64.decode(b64, Base64.NO_WRAP)
            if (raw.size <= 28) return null
            val salt = raw.copyOfRange(0, 16)
            val iv = raw.copyOfRange(16, 28)
            val enc = raw.copyOfRange(28, raw.size)
            val key = deriveVaultKey(password, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(enc), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }
}
