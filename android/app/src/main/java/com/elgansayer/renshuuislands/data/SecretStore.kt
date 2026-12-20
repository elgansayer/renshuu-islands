package com.elgansayer.renshuuislands.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Provider API keys, encrypted with an Android Keystore AES-GCM key. Never exported, logged or
 * included in backups. Deleting the app (or Reset) destroys them.
 */
class SecretStore(context: Context) {
    private val file = File(context.noBackupFilesDir, "secrets.properties")
    private val lock = Any()

    private fun key(): SecretKey {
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

    private fun readAll(): java.util.Properties = java.util.Properties().apply { if (file.exists()) file.inputStream().use { load(it) } }

    fun get(name: String): String? = synchronized(lock) {
        val blob = readAll().getProperty(name) ?: return null
        return try {
            val bytes = Base64.decode(blob, Base64.NO_WRAP)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12))
            String(c.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun put(name: String, value: String?) = synchronized(lock) {
        val p = readAll()
        if (value.isNullOrBlank()) p.remove(name) else {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, key())
            val out = c.iv + c.doFinal(value.trim().toByteArray(Charsets.UTF_8))
            p.setProperty(name, Base64.encodeToString(out, Base64.NO_WRAP))
        }
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.outputStream().use { p.store(it, null) }
        tmp.renameTo(file)
    }

    fun has(name: String): Boolean = get(name) != null

    fun clear() = synchronized(lock) { file.delete() }

    companion object {
        private const val ALIAS = "renshuu_provider_keys"
        val NAMES = listOf("geminiKey", "azureKey", "openaiKey", "elevenKey")
    }
}
