package com.thesis.fursight.feature.auth.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.jan.supabase.auth.user.UserSession
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStoreInstrumentedTest {
    @Test
    fun encryptedRememberedSessionUsesNoBackupStorage() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val suffix = UUID.randomUUID().toString()
        val store = SessionStore(
            context = context,
            supabaseUrl = "https://example.supabase.co",
            keyAlias = "fursight_test_session_$suffix",
            fileName = "session-$suffix.bin",
            runLegacyCleanup = false
        )
        val session = UserSession(
            accessToken = "access-token-secret",
            refreshToken = "refresh-token-secret",
            expiresIn = 3_600,
            tokenType = "bearer"
        )

        try {
            store.saveSession(session)
            assertFalse(store.encryptedFileForTest().exists())

            store.setPersistence(true, session)

            val encryptedFile = store.encryptedFileForTest()
            val rawBytes = encryptedFile.readBytes().toString(Charsets.ISO_8859_1)
            assertEquals(context.noBackupFilesDir, encryptedFile.parentFile)
            assertTrue(encryptedFile.exists())
            assertFalse(rawBytes.contains(session.accessToken))
            assertFalse(rawBytes.contains(session.refreshToken))

            val restored = store.loadSession()
            assertEquals(session.accessToken, restored?.accessToken)
            assertEquals(session.refreshToken, restored?.refreshToken)

            store.setPersistence(false, null)
            assertFalse(encryptedFile.exists())
            assertFalse(store.hasPersistedSession())
        } finally {
            store.deleteSession()
            store.deleteKeyForTest()
        }
    }
}
