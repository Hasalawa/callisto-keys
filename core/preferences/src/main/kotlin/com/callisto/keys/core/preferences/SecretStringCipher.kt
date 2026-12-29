package com.callisto.keys.core.preferences

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.callisto.keys.core.common.CallistoLogger
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SecretStringCipher"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "callisto_keys_secret_v1"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_IV_LENGTH_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val ENCRYPTED_PREFIX = "enc:v1:"

/**
 * Encrypts sensitive user-configured strings (e.g., optional GIF API key) at rest.
 */
interface SecretStringCipher {
    fun encrypt(plainText: String): String
    fun decrypt(stored: String): String

    companion object {
        const val PREFIX = ENCRYPTED_PREFIX
    }
}

/**
 * Pure-JVM pass-through implementation used strictly in unit tests where AndroidKeyStore is absent.
 */
object NoOpSecretStringCipher : SecretStringCipher {
    override fun encrypt(plainText: String): String = plainText
    override fun decrypt(stored: String): String = stored
}

/**
 * Android Keystore-backed AES-256-GCM cipher.
 *
 * - Keys are generated inside hardware/OS-backed AndroidKeyStore and never stored alongside ciphertext.
 * - Legacy unencrypted values (missing `enc:v1:` prefix) are returned safely on read and upgraded on write.
 * - Corrupted ciphertext or invalidated keys fail closed (returning `""`) without crashing the IME.
 */
@Singleton
class AndroidKeystoreSecretCipher @Inject constructor(
    private val logger: CallistoLogger,
) : SecretStringCipher {

    @Synchronized
    override fun encrypt(plainText: String): String {
        val trimmed = plainText.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val secretKey = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.onFailure { error ->
            logger.warn(TAG, "Failed encrypting secret string with AndroidKeyStore", error)
        }.getOrDefault("")
    }

    @Synchronized
    override fun decrypt(stored: String): String {
        if (stored.isBlank()) return ""
        if (!stored.startsWith(ENCRYPTED_PREFIX)) {
            // Legacy plaintext entry; preserved for backward compatibility until next save.
            return stored.trim()
        }
        return runCatching {
            val encoded = stored.removePrefix(ENCRYPTED_PREFIX)
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH_BYTES) return ""
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val cipherBytes = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val secretKey = getExistingKey() ?: return ""
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.onFailure { error ->
            logger.warn(TAG, "Failed decrypting secret string; key may be invalidated or value corrupted", error)
        }.getOrDefault("")
    }

    private fun getExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
