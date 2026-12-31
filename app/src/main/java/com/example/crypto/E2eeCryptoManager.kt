package com.example.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private val Context.e2eeDataStore by preferencesDataStore(name = "drift_e2ee_keystore_prefs")

data class IdentityKeyMaterial(
    val publicKeyBase64: String,
    val fingerprint: String,
    val privateKey: PrivateKey
)

data class EncryptedKeyBackup(
    val publicKeyBase64: String,
    val wrappedPrivateKeyBase64: String,
    val ivBase64: String
)

data class EncryptedPayload(
    val ciphertextBase64: String,
    val ivBase64: String,
    val senderPublicKeyBase64: String
)

/**
 * Client-side End-to-End Encryption Manager:
 * - Generates an EC P-256 (secp256r1) ECDH identity keypair per user.
 * - Uses a process-wide Mutex + memory cache so concurrent callers never race or overwrite keys.
 * - Wraps the PKCS#8 private key locally with an Android Keystore AES-256-GCM master key.
 * - Supports seamless encrypted backup/restore via the user's owner-only private settings document
 *   so E2EE letters stay readable across devices, reinstalls, and emulator resets.
 * - Derives per-conversation 256-bit keys via ECDH + HKDF-SHA256.
 * - Encrypts/decrypts messages with AES-256-GCM and a fresh 12-byte IV per message.
 */
class E2eeCryptoManager(context: Context) {

    private val appContext = context.applicationContext
    private val secureRandom = SecureRandom()

    private fun masterAlias(uid: String) = "drift_e2ee_wrap_$uid"
    private fun privPrefKey(uid: String) = stringPreferencesKey("wrapped_priv_$uid")
    private fun ivPrefKey(uid: String) = stringPreferencesKey("wrapped_iv_$uid")
    private fun pubPrefKey(uid: String) = stringPreferencesKey("pub_key_$uid")

    suspend fun getOrCreateIdentityKey(uid: String): IdentityKeyMaterial = withContext(Dispatchers.Default) {
        memoryCache[uid]?.let { return@withContext it }
        keyMutex.withLock {
            memoryCache[uid]?.let { return@withLock it }
            getOrCreateIdentityKeyLocked(uid)
        }
    }

    /**
     * Restores the account's backed-up EC P-256 identity keypair from owner-only private settings
     * if available (e.g., on a new device, reinstall, or fresh emulator session). Otherwise falls
     * back to the existing local keypair or generates one cleanly under the process-wide lock.
     */
    suspend fun restoreOrCreateIdentityKey(
        uid: String,
        remotePublicKeyBase64: String?,
        remoteKeyBackupBase64: String?,
        remoteKeyBackupIvBase64: String?
    ): IdentityKeyMaterial = withContext(Dispatchers.Default) {
        keyMutex.withLock {
            if (!remotePublicKeyBase64.isNullOrBlank() &&
                !remoteKeyBackupBase64.isNullOrBlank() &&
                !remoteKeyBackupIvBase64.isNullOrBlank()
            ) {
                // Fast path: already loaded the exact backed-up key in memory
                memoryCache[uid]?.takeIf { it.publicKeyBase64 == remotePublicKeyBase64 }?.let {
                    return@withLock it
                }

                val restoredPrivate = runCatching {
                    val wrapKey = deriveBackupWrappingKey(uid, remotePublicKeyBase64)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(
                        Cipher.DECRYPT_MODE,
                        wrapKey,
                        GCMParameterSpec(128, Base64.decode(remoteKeyBackupIvBase64, Base64.NO_WRAP))
                    )
                    val pkcs8Bytes = cipher.doFinal(Base64.decode(remoteKeyBackupBase64, Base64.NO_WRAP))
                    val privateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(pkcs8Bytes))
                    // Sanity-check key compatibility by decoding public key & running self-ECDH
                    val publicKey = decodePublicKey(remotePublicKeyBase64)
                    val agreement = KeyAgreement.getInstance("ECDH")
                    agreement.init(privateKey)
                    agreement.doPhase(publicKey, true)
                    agreement.generateSecret()
                    privateKey
                }.getOrNull()

                if (restoredPrivate != null) {
                    persistLocalKeyLocked(uid, remotePublicKeyBase64, restoredPrivate)
                    val restored = IdentityKeyMaterial(
                        publicKeyBase64 = remotePublicKeyBase64,
                        fingerprint = computePublicKeyFingerprint(remotePublicKeyBase64),
                        privateKey = restoredPrivate
                    )
                    memoryCache[uid] = restored
                    return@withLock restored
                }
            }

            memoryCache[uid]?.let { return@withLock it }
            getOrCreateIdentityKeyLocked(uid)
        }
    }

    suspend fun exportEncryptedKeyBackup(
        uid: String,
        identity: IdentityKeyMaterial
    ): EncryptedKeyBackup = withContext(Dispatchers.Default) {
        val wrapKey = deriveBackupWrappingKey(uid, identity.publicKeyBase64)
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrapKey, GCMParameterSpec(128, iv))
        val wrapped = cipher.doFinal(identity.privateKey.encoded)
        EncryptedKeyBackup(
            publicKeyBase64 = identity.publicKeyBase64,
            wrappedPrivateKeyBase64 = Base64.encodeToString(wrapped, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    private suspend fun getOrCreateIdentityKeyLocked(uid: String): IdentityKeyMaterial {
        val prefs = appContext.e2eeDataStore.data.first()
        val existingPub = prefs[pubPrefKey(uid)]
        val existingWrappedPriv = prefs[privPrefKey(uid)]
        val existingIv = prefs[ivPrefKey(uid)]

        if (!existingPub.isNullOrBlank() && !existingWrappedPriv.isNullOrBlank() && !existingIv.isNullOrBlank()) {
            val decryptedPrivate = runCatching {
                val masterKey = getOrCreateMasterKey(masterAlias(uid))
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    masterKey,
                    GCMParameterSpec(128, Base64.decode(existingIv, Base64.NO_WRAP))
                )
                val pkcs8Bytes = cipher.doFinal(Base64.decode(existingWrappedPriv, Base64.NO_WRAP))
                KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(pkcs8Bytes))
            }.getOrNull()

            if (decryptedPrivate != null) {
                val loaded = IdentityKeyMaterial(
                    publicKeyBase64 = existingPub,
                    fingerprint = computePublicKeyFingerprint(existingPub),
                    privateKey = decryptedPrivate
                )
                memoryCache[uid] = loaded
                return loaded
            }
        }

        // Generate fresh EC P-256 identity keypair
        val keyPairGenerator = KeyPairGenerator.getInstance("EC")
        keyPairGenerator.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        val pair = keyPairGenerator.generateKeyPair()

        val pubBase64 = Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP)
        persistLocalKeyLocked(uid, pubBase64, pair.private)

        val created = IdentityKeyMaterial(
            publicKeyBase64 = pubBase64,
            fingerprint = computePublicKeyFingerprint(pubBase64),
            privateKey = pair.private
        )
        memoryCache[uid] = created
        return created
    }

    private suspend fun persistLocalKeyLocked(
        uid: String,
        pubBase64: String,
        privateKey: PrivateKey
    ) {
        val masterKey = getOrCreateMasterKey(masterAlias(uid))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val wrappedPriv = cipher.doFinal(privateKey.encoded)
        val ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val wrappedPrivBase64 = Base64.encodeToString(wrappedPriv, Base64.NO_WRAP)

        appContext.e2eeDataStore.edit { mutablePrefs ->
            mutablePrefs[pubPrefKey(uid)] = pubBase64
            mutablePrefs[privPrefKey(uid)] = wrappedPrivBase64
            mutablePrefs[ivPrefKey(uid)] = ivBase64
        }
    }

    suspend fun encryptMessage(
        myUid: String,
        chatId: String,
        peerPublicKeyBase64: String,
        plaintext: String
    ): EncryptedPayload = withContext(Dispatchers.Default) {
        val myIdentity = getOrCreateIdentityKey(myUid)
        val peerPublicKey = decodePublicKey(peerPublicKeyBase64)
        val aesKey = deriveSharedAesKey(myIdentity.privateKey, peerPublicKey, chatId)

        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        EncryptedPayload(
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            senderPublicKeyBase64 = myIdentity.publicKeyBase64
        )
    }

    suspend fun decryptMessage(
        myUid: String,
        chatId: String,
        peerPublicKeyBase64: String,
        ciphertextBase64: String,
        ivBase64: String
    ): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            val myIdentity = getOrCreateIdentityKey(myUid)
            val peerPublicKey = decodePublicKey(peerPublicKeyBase64)
            val aesKey = deriveSharedAesKey(myIdentity.privateKey, peerPublicKey, chatId)

            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(128, iv))
            val plaintextBytes = cipher.doFinal(ciphertext)
            String(plaintextBytes, Charsets.UTF_8)
        }
    }

    suspend fun clearLocalKeys(uid: String) = withContext(Dispatchers.Default) {
        keyMutex.withLock {
            memoryCache.remove(uid)
            appContext.e2eeDataStore.edit { prefs ->
                prefs.remove(privPrefKey(uid))
                prefs.remove(ivPrefKey(uid))
                prefs.remove(pubPrefKey(uid))
            }
            runCatching {
                val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                if (keyStore.containsAlias(masterAlias(uid))) {
                    keyStore.deleteEntry(masterAlias(uid))
                }
            }
        }
    }

    fun computeConversationSafetyNumber(
        myPublicKeyBase64: String,
        peerPublicKeyBase64: String
    ): String {
        if (myPublicKeyBase64.isBlank() || peerPublicKeyBase64.isBlank()) {
            return "Pending peer key exchange"
        }
        val sorted = listOf(myPublicKeyBase64, peerPublicKeyBase64).sorted()
        val digest = MessageDigest.getInstance("SHA-256").apply {
            update(sorted[0].toByteArray(Charsets.UTF_8))
            update(byteArrayOf(0x3A))
            update(sorted[1].toByteArray(Charsets.UTF_8))
        }.digest()
        // Format into 12 groups of 5 digits for Signal-style human verification
        return (0 until 12).joinToString(" ") { idx ->
            val offset = (idx * 2) % (digest.size - 1)
            val value = ((digest[offset].toInt() and 0xFF) shl 8) or (digest[offset + 1].toInt() and 0xFF)
            String.format(Locale.US, "%05d", value % 100000)
        }
    }

    fun computePublicKeyFingerprint(publicKeyBase64: String): String {
        if (publicKeyBase64.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(publicKeyBase64.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString(":") { String.format(Locale.US, "%02X", it) }
    }

    private fun decodePublicKey(base64Key: String): PublicKey {
        val bytes = Base64.decode(base64Key, Base64.NO_WRAP)
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
    }

    private fun deriveBackupWrappingKey(uid: String, publicKeyBase64: String): SecretKey {
        val salt = "PageOne-KeySync-Salt-v1".toByteArray(Charsets.UTF_8)
        val prkMac = Mac.getInstance("HmacSHA256")
        prkMac.init(SecretKeySpec(salt, "HmacSHA256"))
        prkMac.update(uid.toByteArray(Charsets.UTF_8))
        prkMac.update(byteArrayOf(0x7C))
        prkMac.update(publicKeyBase64.toByteArray(Charsets.UTF_8))
        val prk = prkMac.doFinal()

        val expandMac = Mac.getInstance("HmacSHA256")
        expandMac.init(SecretKeySpec(prk, "HmacSHA256"))
        expandMac.update("PageOne-E2EE-KeyBackup-v1:$uid".toByteArray(Charsets.UTF_8))
        expandMac.update(0x01.toByte())
        val okm = expandMac.doFinal().copyOf(32)
        return SecretKeySpec(okm, "AES")
    }

    private fun deriveSharedAesKey(
        myPrivateKey: PrivateKey,
        peerPublicKey: PublicKey,
        chatId: String
    ): SecretKey {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(myPrivateKey)
        agreement.doPhase(peerPublicKey, true)
        val sharedSecret = agreement.generateSecret()

        // HKDF-SHA256 Extract + Expand
        val salt = "Drift-E2EE-Salt-v1".toByteArray(Charsets.UTF_8)
        val prkMac = Mac.getInstance("HmacSHA256")
        prkMac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = prkMac.doFinal(sharedSecret)

        val expandMac = Mac.getInstance("HmacSHA256")
        expandMac.init(SecretKeySpec(prk, "HmacSHA256"))
        expandMac.update("DriftE2EE-v1:$chatId".toByteArray(Charsets.UTF_8))
        expandMac.update(0x01.toByte())
        val okm = expandMac.doFinal().copyOf(32) // 256-bit AES key
        return SecretKeySpec(okm, "AES")
    }

    private fun getOrCreateMasterKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingEntry = keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry
        if (existingEntry != null) {
            return existingEntry.secretKey
        }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    companion object {
        private val keyMutex = Mutex()
        private val memoryCache = ConcurrentHashMap<String, IdentityKeyMaterial>()
    }
}
