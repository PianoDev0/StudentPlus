package cz.jonas.bakaplus.data.edupage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
data class EdupageDirectSession(
    val edumeno: String = "",
    val eduheslo: String = "",
    val edupage: String = "",
    val userid: String = "",
    val typ: String = "Student",
    val loggedChild: String? = null,
    val esid: String = "",
    val edid: String = "",
    val deviceId: String = "",
    val deviceName: String = "Android",
    val expiryMs: Long = 0L,
    val displayName: String = "",
    val className: String = "",
    val baseUrl: String = ""
)

/**
 * Stores direct phone-only EduPage sessions encrypted with an Android Keystore AES/GCM key.
 * Keys are strictly scoped per central accountId and never hold backend polling ESIDs.
 */
class EdupageSessionStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun get(accountId: String): EdupageDirectSession? {
        if (accountId.isBlank()) return null
        val encoded = prefs.getString(keyFor(accountId), null) ?: return null
        return runCatching {
            val plain = decrypt(encoded)
            json.decodeFromString(EdupageDirectSession.serializer(), plain)
        }.getOrNull()
    }

    fun put(accountId: String, session: EdupageDirectSession) {
        if (accountId.isBlank()) return
        runCatching {
            val raw = json.encodeToString(EdupageDirectSession.serializer(), session)
            val encrypted = encrypt(raw)
            prefs.edit().putString(keyFor(accountId), encrypted).apply()
        }
    }

    fun remove(accountId: String) {
        if (accountId.isBlank()) return
        prefs.edit().remove(keyFor(accountId)).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    fun markMigrationAttempted(accountId: String, timestampMs: Long) {
        if (accountId.isBlank()) return
        prefs.edit().putLong("mig_ts_${accountId.hashCode()}", timestampMs).apply()
    }

    fun clearMigrationAttempt(accountId: String) {
        if (accountId.isBlank()) return
        prefs.edit().remove("mig_ts_${accountId.hashCode()}").apply()
    }

    fun lastMigrationAttemptMs(accountId: String): Long {
        if (accountId.isBlank()) return 0L
        return prefs.getLong("mig_ts_${accountId.hashCode()}", 0L)
    }

    fun getReadMessageIds(accountId: String): Set<String> {
        if (accountId.isBlank()) return emptySet()
        return prefs.getStringSet("read_ids_${accountId.hashCode()}", emptySet())?.toSet() ?: emptySet()
    }

    fun addReadMessageId(accountId: String, messageId: String) {
        if (accountId.isBlank() || messageId.isBlank()) return
        val key = "read_ids_${accountId.hashCode()}"
        val next = (prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()).apply {
            add(messageId)
        }
        prefs.edit().putStringSet(key, next).apply()
    }

    private fun keyFor(accountId: String): String = "sess_${accountId}"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ct.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ct = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    companion object {
        private const val PREFS_NAME = "EdupageDirectSessions"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "studentplus_edupage_direct_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
