package com.grexid.securityexplorer.features.settings.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import com.grexid.securityexplorer.core.network.ApiCredential
import com.grexid.securityexplorer.core.network.validateApiKey
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class AndroidCredentialStore(context: Context, fileName: String = "grex-api-credential-v1.json", private val alias: String = "grexid-api-v1") : ApiCredential {
    private val file = AtomicFile(File(context.noBackupFilesDir, fileName))
    fun isConfigured(): Boolean = file.baseFile.exists()
    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create) { "Vuelve a configurar la clave API en Ajustes." }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }
    @Synchronized override fun read(): String? {
        if (!isConfigured()) return null
        try {
            require(file.baseFile.length() < 65_536)
            val data = JSONObject(file.openRead().bufferedReader().use { it.readText() })
            require(data.getInt("version") == 1)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, Base64.decode(data.getString("iv"), Base64.NO_WRAP)))
            return String(cipher.doFinal(Base64.decode(data.getString("ciphertext"), Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) { throw IllegalStateException("No se pudo leer la clave guardada. Configúrala de nuevo en Ajustes.") }
    }
    @Synchronized fun save(value: String) {
        val validated = validateApiKey(value)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(true))
        val data = JSONObject().put("version", 1)
            .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .put("ciphertext", Base64.encodeToString(cipher.doFinal(validated.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP))
        val output = file.startWrite()
        try { output.write(data.toString().toByteArray(Charsets.UTF_8)); file.finishWrite(output) }
        catch (failure: Exception) { file.failWrite(output); throw failure }
    }
    @Synchronized fun remove() {
        file.delete()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null); if (containsAlias(alias)) deleteEntry(alias) }
    }
}
