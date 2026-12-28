package com.peewee.block.authentication

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

data class PinStatusSnapshot(
    val hasPin: Boolean,
    val failedAttempts: Int,
    val lockoutSecondsLeft: Long,
    val recoveryHoursLeft: Long,
    val keystoreAvailable: Boolean
)

class PinSecurityManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("peewee_pin_secure_v2", Context.MODE_PRIVATE)

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "peewee_block_pin_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val DAY_MS = 86_400_000L
        private const val GCM_TAG_BITS = 128

        private const val KEY_SALT = "salt_b64"
        private const val KEY_WRAPPED_HASH = "wrapped_hash_b64"
        private const val KEY_IV = "iv_b64"
        private const val KEY_FAILS = "fail_count"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until_elapsed"
        private const val KEY_REQ_AT = "recovery_req_elapsed"
        private const val KEY_BOOT_COUNT = "recovery_boot_count"
    }

    fun hasPin(): Boolean = prefs.contains(KEY_WRAPPED_HASH) && prefs.contains(KEY_SALT)

    fun isKeystoreReady(): Boolean = runCatching { getOrCreateSecretKey() != null }.getOrDefault(false)

    fun snapshot(): PinStatusSnapshot {
        val lockout = lockoutSecondsLeft()
        val hours = recoveryHoursLeft()
        return PinStatusSnapshot(
            hasPin = hasPin(),
            failedAttempts = prefs.getInt(KEY_FAILS, 0),
            lockoutSecondsLeft = lockout,
            recoveryHoursLeft = hours,
            keystoreAvailable = isKeystoreReady()
        )
    }

    fun createOrResetPin(pin: String): Boolean {
        if (pin.length < 6 || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val (iv, encrypted) = encryptWithKeystore(hash) ?: return false
        prefs.edit()
            .putString(KEY_SALT, encode(salt))
            .putString(KEY_IV, encode(iv))
            .putString(KEY_WRAPPED_HASH, encode(encrypted))
            .putInt(KEY_FAILS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .remove(KEY_REQ_AT)
            .remove(KEY_BOOT_COUNT)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        if (!hasPin() || lockoutSecondsLeft() > 0L) return false
        val salt = decode(prefs.getString(KEY_SALT, null)) ?: return false
        val iv = decode(prefs.getString(KEY_IV, null)) ?: return false
        val wrapped = decode(prefs.getString(KEY_WRAPPED_HASH, null)) ?: return false
        val expectedHash = decryptWithKeystore(iv, wrapped) ?: return false
        val candidateHash = pbkdf2(pin, salt)
        val matched = MessageDigest.isEqual(candidateHash, expectedHash)
        if (matched) {
            prefs.edit()
                .putInt(KEY_FAILS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
        } else {
            registerFailure()
        }
        return matched
    }

    fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        return createOrResetPin(newPin)
    }

    private fun registerFailure() {
        val nextFails = prefs.getInt(KEY_FAILS, 0) + 1
        val lockoutMs = when {
            nextFails >= 7 -> 15 * 60_000L
            nextFails >= 5 -> 5 * 60_000L
            nextFails >= 3 -> 30_000L
            else -> 0L
        }
        val until = if (lockoutMs > 0L) SystemClock.elapsedRealtime() + lockoutMs else 0L
        prefs.edit()
            .putInt(KEY_FAILS, nextFails)
            .putLong(KEY_LOCKOUT_UNTIL, until)
            .apply()
    }

    fun lockoutSecondsLeft(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        if (until <= 0L) return 0L
        val now = SystemClock.elapsedRealtime()
        if (now >= until) {
            prefs.edit().putLong(KEY_LOCKOUT_UNTIL, 0L).apply()
            return 0L
        }
        return (until - now + 999L) / 1000L
    }

    private fun bootCount(): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    fun startRecoveryTimer() {
        prefs.edit()
            .putLong(KEY_REQ_AT, SystemClock.elapsedRealtime())
            .putInt(KEY_BOOT_COUNT, bootCount())
            .apply()
    }

    fun cancelRecoveryTimer() {
        prefs.edit()
            .remove(KEY_REQ_AT)
            .remove(KEY_BOOT_COUNT)
            .apply()
    }

    /** Returns hours remaining in 24h recovery, 0 if completed, or -1 if inactive. Reboot resets timer. */
    fun recoveryHoursLeft(): Long {
        if (!prefs.contains(KEY_REQ_AT)) return -1L
        val savedBoot = prefs.getInt(KEY_BOOT_COUNT, 0)
        if (savedBoot != bootCount()) {
            startRecoveryTimer()
        }
        val elapsed = SystemClock.elapsedRealtime() - prefs.getLong(KEY_REQ_AT, 0L)
        val remaining = DAY_MS - elapsed
        return if (remaining <= 0L) 0L else (remaining + 3_599_999L) / 3_600_000L
    }

    fun clearAllPinData() {
        prefs.edit().clear().apply()
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS))
            .encoded

    private fun getOrCreateSecretKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()

    private fun encryptWithKeystore(plain: ByteArray): Pair<ByteArray, ByteArray>? = runCatching {
        val key = getOrCreateSecretKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain)
        iv to ciphertext
    }.getOrNull()

    private fun decryptWithKeystore(iv: ByteArray, ciphertext: ByteArray): ByteArray? = runCatching {
        val key = getOrCreateSecretKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(ciphertext)
    }.getOrNull()

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(raw: String?): ByteArray? = if (raw.isNullOrBlank()) null else runCatching {
        Base64.decode(raw, Base64.NO_WRAP)
    }.getOrNull()
}
