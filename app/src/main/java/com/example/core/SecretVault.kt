package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class VaultEntry(
    val alias: String,
    val scope: String,
    val createdMs: Long,
    val ivBase64: String,
    val cipherBase64: String
) {
    val blindHandle: String get() = "@sec:$alias"
}

/**
 * Hardware-backed blind-handle secret vault using Android Keystore AES-256-GCM.
 * Raw secret bytes are encrypted at rest and never exposed in LLM prompt contexts.
 */
class SecretVault(private val context: Context) {
    private val keyAlias = "kortex_vault_master_aes"
    private val storageFile = File(context.filesDir, "kortex_vault.json")

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    fun listEntries(): List<VaultEntry> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(storageFile.readText())
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                VaultEntry(
                    alias = obj.getString("alias"),
                    scope = obj.optString("scope", "AGENT_TOOL"),
                    createdMs = obj.optLong("createdMs", 0L),
                    ivBase64 = obj.getString("iv"),
                    cipherBase64 = obj.getString("cipher")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun storeSecret(alias: String, secretValue: String, scope: String = "AGENT_TOOL"): Result<VaultEntry> {
        val cleanAlias = alias.trim().lowercase().replace(Regex("""[^a-z0-9_]+"""), "_")
        if (cleanAlias.isBlank() || secretValue.isEmpty()) {
            return Result.failure(IllegalArgumentException("Alias and secret value are required"))
        }
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(secretValue.toByteArray(Charsets.UTF_8))
            val entry = VaultEntry(
                alias = cleanAlias,
                scope = scope,
                createdMs = System.currentTimeMillis(),
                ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP),
                cipherBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            )
            val updated = listEntries().filterNot { it.alias == cleanAlias } + entry
            persist(updated)
            entry
        }
    }

    fun deleteSecret(alias: String) {
        persist(listEntries().filterNot { it.alias == alias })
    }

    fun revealMaskedPreview(entry: VaultEntry): Result<String> = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = Base64.decode(entry.ivBase64, Base64.NO_WRAP)
        val encrypted = Base64.decode(entry.cipherBase64, Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(encrypted), Charsets.UTF_8)
        if (plain.length <= 4) "**** (${plain.length}B)"
        else "${plain.take(2)}${"*".repeat((plain.length - 4).coerceAtMost(12))}${plain.takeLast(2)} (${plain.length}B)"
    }

    private fun persist(entries: List<VaultEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("alias", e.alias)
                    .put("scope", e.scope)
                    .put("createdMs", e.createdMs)
                    .put("iv", e.ivBase64)
                    .put("cipher", e.cipherBase64)
            )
        }
        storageFile.writeText(arr.toString())
    }
}
