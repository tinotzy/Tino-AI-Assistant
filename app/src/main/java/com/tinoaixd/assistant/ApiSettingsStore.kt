package com.tinoaixd.assistant

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the user's provider settings locally. The API key is encrypted with
 * an AES-GCM key held by Android Keystore and is never written as plaintext.
 */
object ApiSettingsStore {
    private const val PREFS = "tino_ai_private_settings"
    private const val KEY_ALIAS = "tino_user_api_key_v1"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_MODEL = "model"
    private const val KEY_CIPHER = "encrypted_api_key"
    private const val KEY_IV = "api_key_iv"

    private fun prefs(context: android.content.Context) =
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)

    fun provider(context: android.content.Context): String =
        prefs(context).getString(KEY_PROVIDER, "OpenAI") ?: "OpenAI"

    fun model(context: android.content.Context): String =
        prefs(context).getString(KEY_MODEL, "gpt-4o-mini") ?: "gpt-4o-mini"

    fun apiKey(context: android.content.Context): String? {
        val p = prefs(context)
        val cipherText = p.getString(KEY_CIPHER, null) ?: return null
        val ivText = p.getString(KEY_IV, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(ivText, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun save(context: android.content.Context, provider: String, model: String, apiKey: String) {
        require(apiKey.isNotBlank()) { "API Key tidak boleh kosong." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = Base64.encodeToString(cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        prefs(context).edit()
            .putString(KEY_PROVIDER, provider)
            .putString(KEY_MODEL, model)
            .putString(KEY_CIPHER, encrypted)
            .putString(KEY_IV, iv)
            .apply()
    }

    fun remove(context: android.content.Context) {
        prefs(context).edit().remove(KEY_CIPHER).remove(KEY_IV).apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
