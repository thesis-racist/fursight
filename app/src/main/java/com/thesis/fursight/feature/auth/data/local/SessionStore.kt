package com.thesis.fursight.feature.auth.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SessionStore internal constructor(
    context: Context,
    private val supabaseUrl: String,
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
    fileName: String = DEFAULT_FILE_NAME,
    runLegacyCleanup: Boolean = true
) : SessionManager {
    private val appContext = context.applicationContext
    private val sessionFile = File(appContext.noBackupFilesDir, fileName)
    private val atomicFile = AtomicFile(sessionFile)
    private val fileLock = Any()
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Volatile
    private var persistenceEnabled = sessionFile.exists()

    init {
        if (runLegacyCleanup) {
            removeLegacyPlaintextSessionState()
        }
    }

    fun hasPersistedSession(): Boolean = sessionFile.exists()

    suspend fun setPersistence(
        rememberMe: Boolean,
        currentSession: UserSession?
    ) {
        if (!rememberMe) {
            deleteSession()
            return
        }

        val session = requireNotNull(currentSession) {
            "A current session is required to enable persistence."
        }

        persistenceEnabled = true
        saveSession(session)
    }

    override suspend fun saveSession(session: UserSession) {
        if (!persistenceEnabled) return

        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                writeEncrypted(json.encodeToString(session))
            }
        }
    }

    override suspend fun loadSession(): UserSession? =
        withContext(Dispatchers.IO) {
            if (!sessionFile.exists()) return@withContext null

            synchronized(fileLock) {
                runCatching {
                    json.decodeFromString<UserSession>(readEncrypted())
                }.getOrElse {
                    atomicFile.delete()
                    runCatching(::deleteKey)
                    persistenceEnabled = false
                    null
                }
            }
        }

    override suspend fun deleteSession() {
        persistenceEnabled = false
        withContext(Dispatchers.IO) {
            synchronized(fileLock) {
                atomicFile.delete()
            }
        }
    }

    internal fun encryptedFileForTest(): File = sessionFile

    internal fun deleteKeyForTest() {
        deleteKey()
    }

    private fun deleteKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }
        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }
    }

    private fun writeEncrypted(plaintext: String) {
        sessionFile.parentFile?.mkdirs()

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(ASSOCIATED_DATA)

        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val output = atomicFile.startWrite()

        try {
            val data = DataOutputStream(output)
            data.writeInt(FILE_MAGIC)
            data.writeInt(FILE_VERSION)
            data.writeInt(cipher.iv.size)
            data.write(cipher.iv)
            data.writeInt(ciphertext.size)
            data.write(ciphertext)
            data.flush()
            atomicFile.finishWrite(output)
        } catch (error: Exception) {
            atomicFile.failWrite(output)
            throw error
        }
    }

    private fun readEncrypted(): String {
        DataInputStream(atomicFile.openRead()).use { input ->
            if (input.readInt() != FILE_MAGIC) {
                throw IOException("Invalid session file header.")
            }
            if (input.readInt() != FILE_VERSION) {
                throw IOException("Unsupported session file version.")
            }

            val ivLength = input.readInt()
            if (ivLength !in MIN_IV_LENGTH..MAX_IV_LENGTH) {
                throw IOException("Invalid session IV length.")
            }
            val iv = ByteArray(ivLength).also { input.readFully(it) }

            val ciphertextLength = input.readInt()
            if (ciphertextLength !in 1..MAX_CIPHERTEXT_LENGTH) {
                throw IOException("Invalid session ciphertext length.")
            }
            val ciphertext = ByteArray(ciphertextLength).also { input.readFully(it) }

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            cipher.updateAAD(ASSOCIATED_DATA)

            return cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }

        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let {
            return it
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return keyGenerator.generateKey()
    }

    private fun removeLegacyPlaintextSessionState() {
        runCatching {
            val dataStoreDirectory = File(appContext.filesDir, "datastore")
            dataStoreDirectory.listFiles()
                ?.filter { file ->
                    file.name.startsWith(LEGACY_DATASTORE_FILE_PREFIX)
                }
                ?.forEach(File::delete)

            val legacySettingsKey =
                "${legacySettingsPrefix(supabaseUrl)}-session"
            val legacyCodeVerifierKey =
                "${legacySettingsPrefix(supabaseUrl)}-supabase_code_verifier"
            val sharedPreferencesDirectory =
                File(appContext.applicationInfo.dataDir, "shared_prefs")
            val preferenceNames = buildSet {
                add("${appContext.packageName}_preferences")
                sharedPreferencesDirectory.listFiles()
                    ?.filter { it.extension == "xml" }
                    ?.mapTo(this) { it.nameWithoutExtension }
            }

            preferenceNames.forEach { preferenceName ->
                appContext.getSharedPreferences(
                    preferenceName,
                    Context.MODE_PRIVATE
                ).edit()
                    .remove(legacySettingsKey)
                    .remove(legacyCodeVerifierKey)
                    .apply()
            }
        }
    }

    private fun legacySettingsPrefix(url: String): String =
        "sb-${url.removeSuffix("/")
            .replace('/', '-')
            .replace('.', '-')}"

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val DEFAULT_KEY_ALIAS =
            "fursight_secure_session_key_v1"
        private const val DEFAULT_FILE_NAME = "auth_session_v1.bin"
        private const val LEGACY_DATASTORE_FILE_PREFIX =
            "auth_store.preferences_pb"
        private const val KEY_SIZE_BITS = 256
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val FILE_MAGIC = 0x46535253
        private const val FILE_VERSION = 1
        private const val MIN_IV_LENGTH = 12
        private const val MAX_IV_LENGTH = 32
        private const val MAX_CIPHERTEXT_LENGTH = 512 * 1024
        private val ASSOCIATED_DATA =
            "com.thesis.fursight.auth-session.v1".toByteArray()
    }
}
