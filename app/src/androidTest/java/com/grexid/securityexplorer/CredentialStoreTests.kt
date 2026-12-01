package com.grexid.securityexplorer
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grexid.securityexplorer.features.settings.data.AndroidCredentialStore
import java.io.File
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CredentialStoreTests {
    @Test fun encryptedKeySurvivesStoreRecreationAndRemoval() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val name="test-grex-api-credential.json"; val alias="test-grex-api-credential"
        val store=AndroidCredentialStore(context,name,alias)
        val fixture="grx_fixture.not_a_real_api_key"
        try {
            store.remove(); assertFalse(store.isConfigured()); assertNull(store.read())
            store.save(fixture); assertTrue(store.isConfigured())
            assertFalse(File(context.noBackupFilesDir,name).readText().contains(fixture))
            assertTrue(AndroidCredentialStore(context,name,alias).read()==fixture)
            store.remove(); assertNull(store.read()); assertFalse(store.isConfigured())
        } finally { store.remove() }
    }
    @Test fun corruptedSecretFailsWithoutDisplayingItsContents() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val name="test-grex-corrupt.json"; val store=AndroidCredentialStore(context,name,"test-grex-corrupt")
        try {
            File(context.noBackupFilesDir,name).writeText("NOT_VALID_SECRET")
            val error=assertThrows(IllegalStateException::class.java) { store.read() }
            assertFalse(error.message!!.contains("NOT_VALID_SECRET"))
        } finally { store.remove() }
    }
}
