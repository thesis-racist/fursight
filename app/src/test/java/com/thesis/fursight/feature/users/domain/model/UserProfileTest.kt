package com.thesis.fursight.feature.users.domain.model

import com.thesis.fursight.feature.users.domain.model.AuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {
    @Test
    fun `should return empty display name for Google user without one`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = null,
            avatarUrl = null,
            email = "tristan@example.com",
            authProvider = AuthProvider.GOOGLE
        )

        assertEquals("", profile.getDisplayNameOrDefault())
    }

    @Test
    fun `should return empty display name for email user without one`() {
        val profile = UserProfile.defaultEmailUser("user-1", "user@example.com")

        assertEquals("", profile.getDisplayNameOrDefault())
        assertFalse(profile.hasAvatar())
    }

    @Test
    fun `should use stored display name for email user`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = "Tristan Cruz",
            avatarUrl = null,
            email = "tristan@example.com",
            authProvider = AuthProvider.EMAIL
        )

        assertEquals("Tristan Cruz", profile.getDisplayNameOrDefault())
    }

    @Test
    fun `should treat whitespace only display name as unset`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = "   ",
            avatarUrl = null,
            email = "user@example.com",
            authProvider = AuthProvider.EMAIL
        )

        assertEquals("", profile.getDisplayNameOrDefault())
    }

    @Test
    fun `should return empty display name when name and email are both absent`() {
        val profile = UserProfile(
            id = "user-1",
            displayName = null,
            avatarUrl = null,
            email = null,
            authProvider = AuthProvider.EMAIL
        )

        assertEquals("", profile.getDisplayNameOrDefault())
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
