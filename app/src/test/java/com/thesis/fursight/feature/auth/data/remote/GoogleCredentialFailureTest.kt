package com.thesis.fursight.feature.auth.data.remote

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialUnknownException
import com.thesis.fursight.feature.auth.data.local.SessionStore
import com.thesis.fursight.feature.auth.data.repository.DefaultAuthRepository
import com.thesis.fursight.feature.auth.domain.model.AuthFailure
import io.github.jan.supabase.auth.exception.AuthRestException
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Credential Manager reports an offline transport failure as a
 * [androidx.credentials.exceptions.GetCredentialException] subtype. Those extend plain
 * [Exception] and carry no [IOException] cause, so the repository's cause-chain check cannot
 * classify them and the user would see the generic Google fallback instead of the offline
 * message. [toCredentialFailure] converts them to an [IOException] so the shared
 * [AuthFailure.NetworkUnavailable] mapping applies.
 */
class GoogleCredentialFailureTest {

    private val offline: () -> Boolean = { false }
    private val online: () -> Boolean = { true }

    @Test
    fun `offline credential exception becomes an IO failure`() {
        val converted = GetCredentialCustomException(
            type = "androidx.credentials.TYPE_UNKNOWN",
            errorMessage = "Unknown error"
        ).toCredentialFailure(offline)

        assertTrue(converted is IOException)
    }

    @Test
    fun `offline unknown credential exception becomes an IO failure`() {
        val converted = GetCredentialUnknownException(
            "Unknown error"
        ).toCredentialFailure(offline)

        assertTrue(converted is IOException)
    }

    @Test
    fun `online credential exception is passed through untouched`() {
        val original = GetCredentialCustomException(
            type = "androidx.credentials.TYPE_UNKNOWN",
            errorMessage = "Unknown error"
        )

        val converted = original.toCredentialFailure(online)

        assertSame(original, converted)
    }

    @Test
    fun `cancellation is never reclassified even when offline`() {
        val cancellation = CancellationException("cancelled")

        val converted = cancellation.toCredentialFailure(offline)

        assertSame(cancellation, converted)
    }

    @Test
    fun `user cancellation is never reclassified even when offline`() {
        val cancellation = GetCredentialCancellationException()

        val converted = cancellation.toCredentialFailure(offline)

        assertSame(cancellation, converted)
        assertFalse(converted is IOException)
    }

    @Test
    fun `offline credential failure maps to network unavailable`() = runTest {
        val googleSignInManager = mockk<GoogleSignInManager>()
        val activity = mockk<android.app.Activity>()
        val converted = GetCredentialCustomException(
            type = "androidx.credentials.TYPE_UNKNOWN",
            errorMessage = "Unknown error"
        ).toCredentialFailure(offline)
        coEvery { googleSignInManager.signIn(activity) } returns Result.failure(converted)

        val repository = DefaultAuthRepository(
            authDataSource = mockk(relaxed = true),
            sessionStore = mockk<SessionStore>(relaxed = true),
            googleSignInManager = googleSignInManager
        )

        val result = repository.signInWithGoogle(activity)

        assertTrue(
            "Expected NetworkUnavailable but was ${result.exceptionOrNull()}",
            result.exceptionOrNull() is AuthFailure.NetworkUnavailable
        )
    }

    @Test
    fun `dismissed picker maps to cancelled whether online or offline`() = runTest {
        for (networkCheck in listOf(online, offline)) {
            val googleSignInManager = mockk<GoogleSignInManager>()
            val activity = mockk<android.app.Activity>()
            val converted = GetCredentialCancellationException().toCredentialFailure(networkCheck)
            coEvery { googleSignInManager.signIn(activity) } returns Result.failure(converted)

            val repository = DefaultAuthRepository(
                authDataSource = mockk(relaxed = true),
                sessionStore = mockk<SessionStore>(relaxed = true),
                googleSignInManager = googleSignInManager
            )

            val result = repository.signInWithGoogle(activity)

            assertTrue(
                "Expected Cancelled but was ${result.exceptionOrNull()}",
                result.exceptionOrNull() is AuthFailure.Cancelled
            )
        }
    }

    @Test
    fun `sign in diagnostic reports supabase error code and status without message`() {
        val failure = AuthRestException(
            errorCode = "bad_jwt",
            message = "token for person@example.com rejected",
            statusCode = 403
        )

        val diagnostic = failure.toSignInDiagnostic()

        assertTrue(diagnostic, diagnostic.contains("code=bad_jwt"))
        assertTrue(diagnostic, diagnostic.contains("status=403"))
        assertFalse(diagnostic, diagnostic.contains("@"))
        assertFalse(diagnostic, diagnostic.contains("rejected"))
    }

    @Test
    fun `sign in diagnostic for other failures is the class name only`() {
        val diagnostic = IllegalStateException("person@example.com").toSignInDiagnostic()

        assertEquals("IllegalStateException", diagnostic)
    }
}