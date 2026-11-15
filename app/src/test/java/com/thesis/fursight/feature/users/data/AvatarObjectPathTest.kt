package com.thesis.fursight.feature.users.data

import com.thesis.fursight.feature.users.data.remote.avatarObjectPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AvatarObjectPathTest {
    private val base = "https://example.supabase.co/storage/v1/object/public/avatars/"

    @Test
    fun `the object path is the file inside the avatars bucket`() {
        assertEquals("user-1_1700.jpg", avatarObjectPath("${base}user-1_1700.jpg", "user-1"))
        assertEquals("user-1_1700.jpg", avatarObjectPath("${base}user-1_1700.jpg?t=1", "user-1"))
    }

    @Test
    fun `another user's file, a nested path or a Google photo is never deleted`() {
        assertNull(avatarObjectPath("${base}user-2_1700.jpg", "user-1"))
        assertNull(avatarObjectPath("${base}user-1_x/../user-2_1.jpg", "user-1"))
        assertNull(avatarObjectPath("https://lh3.googleusercontent.com/a/photo", "user-1"))
    }
}
