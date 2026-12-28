package com.rafi.pblocker.core.storage

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey

class IntegrityGuard(private val keyAlias: String = DEFAULT_KEY_ALIAS) {

    fun computeSeal(payload: String): String {
        val data = payload.toByteArray(StandardCharsets.UTF_8)
        return try {
            val key = getOrCreateKey()
            val mac = Mac.getInstance(HMAC_ALGO)
            mac.init(key)
            val digest = mac.doFinal(data)
            "K1:" + Base64.encodeToString(digest, Base64.NO_WRAP)
        } catch (_: Throwable) {
            // Safe fallback for locked Direct-Boot states where Keystore may not be ready
            val fallback = MessageDigest.getInstance("SHA-256").digest(
                (FALLBACK_PREFIX + payload).toByteArray(StandardCharsets.UTF_8)
            )
            "S1:" + Base64.encodeToString(fallback, Base64.NO_WRAP)
        }
    }

    fun verifySeal(payload: String, existingSeal: String?): Boolean {
        if (existingSeal.isNullOrBlank()) return false
        val expected = if (existingSeal.startsWith("S1:")) {
            val fallback = MessageDigest.getInstance("SHA-256").digest(
                (FALLBACK_PREFIX + payload).toByteArray(StandardCharsets.UTF_8)
            )
            "S1:" + Base64.encodeToString(fallback, Base64.NO_WRAP)
        } else {
            computeSeal(payload)
        }
        return MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            existingSeal.toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(false)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val DEFAULT_KEY_ALIAS = "pblocker_integrity_hmac_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val HMAC_ALGO = "HmacSHA256"
        private const val FALLBACK_PREFIX = "com.rafi.pblocker.seal.v1|"
    }
}
