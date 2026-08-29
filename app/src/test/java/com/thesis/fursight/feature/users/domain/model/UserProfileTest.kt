package com.thesis.fursight.feature.users.domain.model

import com.thesis.fursight.feature.users.domain.model.AuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {
    @Test
    fun `should use email prefix for Google user without display name`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = null,
            avatarUrl = null,
            email = "tristan@example.com",
            authProvider = AuthProvider.GOOGLE
        )

        assertEquals("tristan", profile.getDisplayNameOrDefault())
    }

    @Test
    fun `should use pet owner fallback for email user`() {
        val profile = UserProfile.defaultEmailUser("user-1", "user@example.com")

        assertEquals("Pet Owner", profile.getDisplayNameOrDefault())
        assertFalse(profile.hasAvatar())
    }

    @Test
    fun `should detect nonblank avatar`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = "User",
            avatarUrl = "https://example.com/avatar.jpg",
            email = "user@example.com",
            authProvider = AuthProvider.EMAIL
        )

        assertTrue(profile.hasAvatar())
    }
}
